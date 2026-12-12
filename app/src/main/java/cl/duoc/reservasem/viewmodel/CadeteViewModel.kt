package cl.duoc.reservasem.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.reservasem.DeportesApplication
import cl.duoc.reservasem.model.CanchaModel
import cl.duoc.reservasem.model.CrearEquipoErrores
import cl.duoc.reservasem.model.CrearEquipoUiState
import cl.duoc.reservasem.model.EquipoModel
import cl.duoc.reservasem.model.EventoModel
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.model.ListaEsperaModel
import cl.duoc.reservasem.model.NotificacionModel
import cl.duoc.reservasem.model.NuevaReservaErrores
import cl.duoc.reservasem.model.NuevaReservaUiState
import cl.duoc.reservasem.model.PartidoTorneoModel
import cl.duoc.reservasem.model.ReprogramarReservaUiState
import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.model.SesionActivaUiState
import cl.duoc.reservasem.model.Validadores
import cl.duoc.reservasem.notifications.DetectorCambiosReservas
import cl.duoc.reservasem.notifications.NotificadorReservas
import cl.duoc.reservasem.notifications.ReservasNotificationManager
import cl.duoc.reservasem.repository.DeportesRepository
import cl.duoc.reservasem.repository.PreferenciasRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CadeteViewModel(
    private val appContext: Context,
    private val deportesRepository: DeportesRepository,
    private val preferenciasRepository: PreferenciasRepository
) : ViewModel() {

    val canchas: StateFlow<List<CanchaModel>> = deportesRepository.todasLasCanchas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todasLasReservas: StateFlow<List<ReservaModel>> = deportesRepository.todasLasReservas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val eventos: StateFlow<List<EventoModel>> = deportesRepository.todosLosEventos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val equipos: StateFlow<List<EquipoModel>> = deportesRepository.todosLosEquipos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val partidos: StateFlow<List<PartidoTorneoModel>> = deportesRepository.todosLosPartidos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val listaEspera: StateFlow<List<ListaEsperaModel>> = deportesRepository.todaLaListaEspera
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todasLasNotificaciones: StateFlow<List<NotificacionModel>> = deportesRepository.todasLasNotificaciones
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _busquedaTexto = MutableStateFlow("")
    val busquedaTexto: StateFlow<String> = _busquedaTexto.asStateFlow()

    private val _categoriaSeleccionada = MutableStateFlow("Todas")
    val categoriaSeleccionada: StateFlow<String> = _categoriaSeleccionada.asStateFlow()

    private val _nuevaReservaState = MutableStateFlow(NuevaReservaUiState())
    val nuevaReservaState: StateFlow<NuevaReservaUiState> = _nuevaReservaState.asStateFlow()

    private val _crearEquipoState = MutableStateFlow(CrearEquipoUiState())
    val crearEquipoState: StateFlow<CrearEquipoUiState> = _crearEquipoState.asStateFlow()

    val sesionActiva: StateFlow<SesionActivaUiState> = preferenciasRepository.sesionFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SesionActivaUiState())

    private val _reprogramarState = MutableStateFlow(ReprogramarReservaUiState())
    val reprogramarState: StateFlow<ReprogramarReservaUiState> = _reprogramarState.asStateFlow()

    val misNotificaciones: StateFlow<List<NotificacionModel>> = combine(
        todasLasNotificaciones,
        sesionActiva
    ) { notifs, sesion ->
        if (sesion.rol.equals("ADMIN", ignoreCase = true)) {
            notifs
        } else {
            notifs.filter {
                it.correoDestino.equals("TODOS", ignoreCase = true) ||
                    sesion.correo.isBlank() ||
                    it.correoDestino.equals(sesion.correo, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notificacionesNoLeidas: StateFlow<Int> = combine(
        misNotificaciones,
        sesionActiva
    ) { lista, _ ->
        lista.count { !it.leida }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _climaActual = MutableStateFlow(cl.duoc.reservasem.network.CondicionClimaTactico())
    val climaActual: StateFlow<cl.duoc.reservasem.network.CondicionClimaTactico> = _climaActual.asStateFlow()

    private val _sincronizandoReservas = MutableStateFlow(false)
    val sincronizandoReservas: StateFlow<Boolean> = _sincronizandoReservas.asStateFlow()

    private val _mensajeSyncServidor = MutableStateFlow<String?>(null)
    val mensajeSyncServidor: StateFlow<String?> = _mensajeSyncServidor.asStateFlow()

    private val _servidorEnLinea = MutableStateFlow<Boolean?>(null)
    val servidorEnLinea: StateFlow<Boolean?> = _servidorEnLinea.asStateFlow()

    fun refrescarMisReservasDesdeServidor(
        correo: String? = null,
        silencioso: Boolean = false
    ) {
        val correoFiltro = (correo ?: sesionActiva.value.correo).trim().ifBlank { null }
        viewModelScope.launch {
            if (!silencioso) {
                _sincronizandoReservas.value = true
            }

            // 1. Captura estados previos persistidos + reservas locales actuales antes de descargar cambios
            val estadosPrevios = if (correoFiltro != null) {
                val guardados = preferenciasRepository.obtenerEstadosConocidosCadete(correoFiltro).toMutableMap()
                val localesPrevias = deportesRepository.obtenerReservasDirectoPorCorreo(correoFiltro)
                localesPrevias.forEach { r ->
                    val folio = r.folioUnico().trim().uppercase()
                    if (folio.isNotBlank() && folio !in guardados) {
                        guardados[folio] = r.estado.trim().uppercase()
                    }
                }
                guardados
            } else {
                emptyMap()
            }

            val resultado = deportesRepository.sincronizarConSpringBoot(correo = correoFiltro)
            if (!silencioso) {
                _sincronizandoReservas.value = false
            }

            resultado.fold(
                onSuccess = { resp ->
                    val conectado = !resp.mensaje.contains("Modo Offline", ignoreCase = true) &&
                        !resp.mensaje.contains("desconectado", ignoreCase = true)
                    _servidorEnLinea.value = conectado
                    _mensajeSyncServidor.value = resp.mensaje

                    // 2. Detecta transiciones PENDIENTE -> APROBADA / RECHAZADA sin duplicar avisos
                    if (correoFiltro != null) {
                        val actuales = deportesRepository.obtenerReservasDirectoPorCorreo(correoFiltro)
                        val deteccion = DetectorCambiosReservas.detectarTransicionesCadete(
                            estadosPrevios = estadosPrevios,
                            reservasActuales = actuales
                        )
                        preferenciasRepository.guardarEstadosConocidosCadete(
                            correo = correoFiltro,
                            estados = deteccion.estadosActualizados
                        )

                        deteccion.transicionesNotificables.forEach { transicion ->
                            val r = transicion.reserva
                            if (sesionActiva.value.notificacionesActivas) {
                                ReservasNotificationManager.notificarCambioEstadoCadete(appContext, transicion)
                                if (transicion.estadoNuevo == "APROBADA") {
                                    NotificadorReservas.programarRecordatorioReserva(appContext, r)
                                } else if (transicion.estadoNuevo == "RECHAZADA") {
                                    NotificadorReservas.cancelarRecordatorioReserva(appContext, r.id)
                                }
                            }
                            val titulo = if (transicion.estadoNuevo == "APROBADA") {
                                "Reserva Aprobada • ${r.nombreCancha}"
                            } else {
                                "Reserva Rechazada • ${r.nombreCancha}"
                            }
                            val detalle = if (transicion.estadoNuevo == "APROBADA") {
                                "Folio ${r.folioUnico()} (${r.fechaVisible()} • ${r.bloqueHorario}) fue autorizada por Jefatura de Deportes."
                            } else {
                                "Folio ${r.folioUnico()} (${r.fechaVisible()} • ${r.bloqueHorario}) fue rechazada.${if (r.motivoRechazo.isNotBlank()) " Motivo: ${r.motivoRechazo}" else ""}"
                            }
                            deportesRepository.registrarNotificacion(
                                NotificacionModel(
                                    correoDestino = correoFiltro,
                                    titulo = titulo,
                                    mensaje = detalle,
                                    tipo = "RESERVA",
                                    reservaId = r.id
                                )
                            )
                        }
                    }
                },
                onFailure = {
                    _servidorEnLinea.value = false
                    _mensajeSyncServidor.value = "Sin conexión al servidor. Mostrando datos locales."
                }
            )
        }
    }

    init {
        consultarClimaActual()
        viewModelScope.launch {
            preferenciasRepository.sesionFlow.collect { sesion ->
                if (sesion.sesionIniciada && sesion.correo.isNotBlank()) {
                    val tipoVerificado = sesion.tipoSolicitante.ifBlank { "Cadete Escuela Militar" }
                    val nombreVerificado = sesion.nombre.ifBlank { sesion.correo.substringBefore("@") }
                    _nuevaReservaState.update { actual ->
                        actual.copy(
                            nombreSolicitante = nombreVerificado,
                            correoSolicitante = sesion.correo,
                            tipoSolicitante = tipoVerificado,
                            errores = actual.errores.copy(
                                nombreSolicitanteError = null,
                                correoSolicitanteError = null
                            )
                        )
                    }
                    _crearEquipoState.update { actual ->
                        actual.copy(capitan = nombreVerificado)
                    }
                } else {
                    _nuevaReservaState.update { actual ->
                        actual.copy(
                            nombreSolicitante = "",
                            correoSolicitante = "",
                            tipoSolicitante = "Cadete Escuela Militar",
                            motivoActividad = "",
                            errores = NuevaReservaErrores()
                        )
                    }
                }
            }
        }
    }

    fun actualizarBusqueda(texto: String) {
        _busquedaTexto.value = texto
    }

    fun seleccionarCategoria(categoria: String) {
        _categoriaSeleccionada.value = categoria
    }

    fun preseleccionarCancha(cancha: CanchaModel) {
        _nuevaReservaState.update { state ->
            state.copy(
                canchaSeleccionadaId = cancha.id,
                nombreCanchaSeleccionada = cancha.nombre,
                capacidadMaximaCancha = cancha.capacidad,
                cantidadAsistentes = state.cantidadAsistentes.coerceIn(1, cancha.capacidad.coerceAtLeast(1)),
                reservaGuardadaExito = false,
                mensajeEstado = null,
                errores = state.errores.copy(conflictoHorarioError = null, asistentesError = null)
            )
        }
    }

    // ================= FORMULARIO CENTRALIZADO: NUEVA RESERVA =================
    fun onNombreSolicitanteChange(nombre: String) {
        if (tieneSesionAutenticada()) return
        _nuevaReservaState.update { state ->
            state.copy(
                nombreSolicitante = nombre,
                errores = state.errores.copy(
                    nombreSolicitanteError = Validadores.validarNombre(nombre)
                )
            )
        }
    }

    fun onCorreoSolicitanteChange(correo: String) {
        if (tieneSesionAutenticada()) return
        _nuevaReservaState.update { state ->
            state.copy(
                correoSolicitante = correo,
                errores = state.errores.copy(
                    correoSolicitanteError = Validadores.validarCorreo(correo)
                )
            )
        }
    }

    fun onTipoSolicitanteChange(tipo: String) {
        if (tieneSesionAutenticada()) return
        _nuevaReservaState.update { it.copy(tipoSolicitante = tipo) }
    }

    private fun tieneSesionAutenticada(): Boolean {
        val sesion = sesionActiva.value
        return sesion.sesionIniciada && sesion.correo.isNotBlank()
    }

    fun consultarClimaActual() {
        viewModelScope.launch {
            deportesRepository.consultarClimaOperacional()
                .onSuccess { _climaActual.value = it }
        }
    }

    fun onFechaChange(fechaIso: String) {
        val fechaParsed = Horarios.parsearFechaIso(fechaIso)
        val dia = if (fechaParsed != null) Horarios.diaSemanaDeFecha(fechaParsed) else _nuevaReservaState.value.diaSemana
        _nuevaReservaState.update { state ->
            state.copy(
                fecha = fechaIso,
                diaSemana = dia,
                errores = state.errores.copy(conflictoHorarioError = null)
            )
        }
    }

    fun onDiaSemanaChange(dia: String) {
        val fechaParaDia = Horarios.proximaFechaParaDia(dia)
        _nuevaReservaState.update { state ->
            state.copy(
                diaSemana = dia,
                fecha = fechaParaDia,
                errores = state.errores.copy(conflictoHorarioError = null)
            )
        }
    }

    fun onBloqueHorarioChange(bloque: String) {
        _nuevaReservaState.update { state ->
            state.copy(
                bloqueHorario = bloque,
                errores = state.errores.copy(conflictoHorarioError = null)
            )
        }
    }

    fun onMotivoChange(motivo: String) {
        _nuevaReservaState.update { state ->
            state.copy(
                motivoActividad = motivo,
                errores = state.errores.copy(
                    motivoError = Validadores.validarMotivo(motivo)
                )
            )
        }
    }

    fun onCantidadAsistentesChange(cantidad: Int) {
        val maxCap = _nuevaReservaState.value.capacidadMaximaCancha.coerceAtLeast(1)
        val ajustado = cantidad.coerceIn(1, maxCap)
        _nuevaReservaState.update { state ->
            state.copy(
                cantidadAsistentes = ajustado,
                errores = state.errores.copy(asistentesError = null)
            )
        }
    }

    fun agregarParticipanteNomina(nombre: String, rut: String) {
        val nom = nombre.trim()
        val r = rut.trim()
        if (nom.isBlank()) return
        val entrada = if (r.isNotBlank()) "$nom | $r" else nom
        _nuevaReservaState.update { state ->
            state.copy(nominaParticipantes = state.nominaParticipantes + entrada)
        }
    }

    fun eliminarParticipanteNomina(index: Int) {
        _nuevaReservaState.update { state ->
            state.copy(
                nominaParticipantes = state.nominaParticipantes.filterIndexed { i, _ -> i != index }
            )
        }
    }

    fun alternarImplemento(implemento: String) {
        _nuevaReservaState.update { state ->
            val nuevoSet = if (implemento in state.implementosSeleccionados) {
                state.implementosSeleccionados - implemento
            } else {
                state.implementosSeleccionados + implemento
            }
            state.copy(implementosSeleccionados = nuevoSet)
        }
    }

    fun onSemanasRecurrenciaChange(semanas: Int) {
        _nuevaReservaState.update { it.copy(semanasRecurrencia = semanas.coerceIn(1, 4)) }
    }

    fun marcarCredencialCapturada(capturada: Boolean) {
        _nuevaReservaState.update { state ->
            state.copy(
                tieneCredencialCapturada = capturada,
                errores = state.errores.copy(credencialError = null)
            )
        }
    }

    fun validarFormularioReserva(): Boolean {
        val actual = _nuevaReservaState.value
        val errorAsistentes = if (actual.cantidadAsistentes < 1 || actual.cantidadAsistentes > actual.capacidadMaximaCancha) {
            "Asistentes debe estar entre 1 y ${actual.capacidadMaximaCancha}"
        } else null

        val nuevosErrores = NuevaReservaErrores(
            nombreSolicitanteError = Validadores.validarNombre(actual.nombreSolicitante),
            correoSolicitanteError = Validadores.validarCorreo(actual.correoSolicitante),
            motivoError = Validadores.validarMotivo(actual.motivoActividad),
            asistentesError = errorAsistentes
        )
        val esValido = nuevosErrores.nombreSolicitanteError == null &&
            nuevosErrores.correoSolicitanteError == null &&
            nuevosErrores.motivoError == null &&
            nuevosErrores.asistentesError == null

        _nuevaReservaState.update { it.copy(errores = nuevosErrores) }
        return esValido
    }

    fun confirmarYGuardarReserva(onExito: (ReservaModel) -> Unit) {
        if (!validarFormularioReserva()) return

        val actual = _nuevaReservaState.value
        val sesion = sesionActiva.value
        val correoFinal = if (tieneSesionAutenticada()) sesion.correo.trim() else actual.correoSolicitante.trim()
        val nombreFinal = if (tieneSesionAutenticada()) {
            sesion.nombre.ifBlank { sesion.correo.substringBefore("@") }.trim()
        } else {
            actual.nombreSolicitante.trim()
        }
        val tipoFinal = if (tieneSesionAutenticada()) {
            sesion.tipoSolicitante.ifBlank { "Cadete Escuela Militar" }
        } else {
            actual.tipoSolicitante
        }

        viewModelScope.launch {
            val perfilRol = cl.duoc.reservasem.model.FabricaRoles.obtenerPerfil(sesion.rol)
            val canchaObjetivo = deportesRepository.obtenerCanchaPorId(actual.canchaSeleccionadaId)
            if (canchaObjetivo != null) {
                val evaluacion = perfilRol.evaluarReserva(
                    cancha = canchaObjetivo,
                    semanasSolicitadas = actual.semanasRecurrencia
                )
                if (!evaluacion.permitido) {
                    _nuevaReservaState.update {
                        it.copy(
                            errores = it.errores.copy(
                                conflictoHorarioError = evaluacion.mensajeReglamentario
                                    ?: "Reserva no permitida para el rol ${perfilRol.nombreVisible}."
                            )
                        )
                    }
                    return@launch
                }
            }

            val nuevaBase = ReservaModel(
                canchaId = actual.canchaSeleccionadaId,
                nombreCancha = actual.nombreCanchaSeleccionada,
                correoUsuario = correoFinal,
                nombreSolicitante = nombreFinal,
                tipoSolicitante = tipoFinal,
                diaSemana = actual.diaSemana,
                bloqueHorario = actual.bloqueHorario,
                motivoActividad = actual.motivoActividad.trim(),
                estado = "PENDIENTE",
                tieneCredencial = actual.tieneCredencialCapturada,
                fecha = actual.fecha.ifBlank { Horarios.proximaFechaParaDia(actual.diaSemana) },
                cantidadAsistentes = actual.cantidadAsistentes,
                nominaParticipantes = actual.nominaParticipantes.joinToString("\n"),
                implementosSolicitados = actual.implementosSeleccionados.joinToString(", ")
            )

            val resultado = deportesRepository.crearReservasRecurrentes(
                reservaBase = nuevaBase,
                semanas = actual.semanasRecurrencia
            )
            resultado.fold(
                onSuccess = { creadas ->
                    val primera = creadas.first()
                    // Registra el estado inicial PENDIENTE en DataStore para detectar futuras aprobaciones/rechazos
                    creadas.forEach { creada ->
                        preferenciasRepository.registrarEstadoInicialReservaCadete(
                            correo = correoFinal,
                            folio = creada.folioUnico(),
                            estado = creada.estado
                        )
                    }
                    if (sesion.notificacionesActivas) {
                        creadas.forEach { NotificadorReservas.programarRecordatorioReserva(appContext, it) }
                        NotificadorReservas.mostrarNotificacion(
                            context = appContext,
                            titulo = "Solicitud enviada • ${primera.nombreCancha}",
                            mensaje = if (creadas.size > 1) {
                                "Se registraron ${creadas.size} reservas semanales (${primera.bloqueHorario}). Tu comprobante ya está disponible."
                            } else {
                                "Reserva para el ${primera.fechaVisible()} (${primera.bloqueHorario}) registrada con folio ${primera.codigoPase}."
                            },
                            notifId = 1000 + primera.id
                        )
                    }
                    deportesRepository.registrarNotificacion(
                        NotificacionModel(
                            correoDestino = correoFinal,
                            titulo = "Reserva Registrada • ${primera.nombreCancha}",
                            mensaje = "Folio ${primera.codigoPase} (${primera.fechaVisible()} • ${primera.bloqueHorario}). Esperando V°B° de administración.",
                            tipo = "RESERVA",
                            reservaId = primera.id
                        )
                    )
                    _nuevaReservaState.update { state ->
                        state.copy(
                            motivoActividad = "",
                            nominaParticipantes = emptyList(),
                            implementosSeleccionados = emptySet(),
                            semanasRecurrencia = 1,
                            reservaGuardadaExito = true,
                            mensajeEstado = if (creadas.size > 1) {
                                "Se crearon ${creadas.size} reservas recurrentes exitosamente."
                            } else {
                                "Solicitud registrada exitosamente."
                            },
                            errores = NuevaReservaErrores()
                        )
                    }
                    onExito(primera)
                },
                onFailure = { error ->
                    _nuevaReservaState.update { state ->
                        state.copy(
                            mensajeEstado = error.message,
                            errores = state.errores.copy(conflictoHorarioError = error.message)
                        )
                    }
                }
            )
        }
    }

    // ================= LISTA DE ESPERA =================
    fun unirseAListaEsperaDirecto(
        cancha: CanchaModel,
        fechaIso: String,
        diaSemana: String,
        bloqueHorario: String,
        motivo: String = "Solicitud en lista de espera",
        cantidadAsistentes: Int = 10,
        onExito: (String) -> Unit
    ) {
        val sesion = sesionActiva.value
        val correo = sesion.correo.ifBlank { "cadete@escuelamilitar.cl" }
        val nombre = sesion.nombre.ifBlank { "Solicitante EM" }
        val tipo = sesion.tipoSolicitante.ifBlank { "Cadete Escuela Militar" }

        viewModelScope.launch {
            deportesRepository.unirseAListaEspera(
                ListaEsperaModel(
                    canchaId = cancha.id,
                    nombreCancha = cancha.nombre,
                    fecha = fechaIso,
                    diaSemana = diaSemana,
                    bloqueHorario = bloqueHorario,
                    correoUsuario = correo,
                    nombreSolicitante = nombre,
                    tipoSolicitante = tipo,
                    motivoActividad = motivo.ifBlank { "Actividad Deportiva" },
                    cantidadAsistentes = cantidadAsistentes.coerceIn(1, cancha.capacidad.coerceAtLeast(1))
                )
            )
            deportesRepository.registrarNotificacion(
                NotificacionModel(
                    correoDestino = correo,
                    titulo = "En Lista de Espera • ${cancha.nombre}",
                    mensaje = "Te avisaremos automáticamente si se libera el bloque $bloqueHorario del ${Horarios.formatearFechaCorta(fechaIso)}.",
                    tipo = "LISTA_ESPERA"
                )
            )
            onExito("Te anotaste en la lista de espera para ${cancha.nombre} (${Horarios.formatearFechaCorta(fechaIso)} • $bloqueHorario).")
        }
    }

    fun salirDeListaEspera(item: ListaEsperaModel) {
        viewModelScope.launch {
            deportesRepository.eliminarDeListaEspera(item)
        }
    }

    // ================= REPROGRAMAR Y CANCELAR =================
    fun inicializarReprogramacion(reserva: ReservaModel) {
        val fechaInicial = reserva.fecha.ifBlank { Horarios.proximaFechaParaDia(reserva.diaSemana) }
        _reprogramarState.value = ReprogramarReservaUiState(
            reservaId = reserva.id,
            nuevaFecha = fechaInicial,
            nuevoDia = reserva.diaSemana,
            nuevoBloque = reserva.bloqueHorario,
            nuevoMotivo = reserva.motivoActividad,
            motivoError = null,
            conflictoError = null,
            guardadoExito = false
        )
    }

    fun onReprogramarFechaChange(fechaIso: String) {
        val parsed = Horarios.parsearFechaIso(fechaIso)
        val dia = if (parsed != null) Horarios.diaSemanaDeFecha(parsed) else _reprogramarState.value.nuevoDia
        _reprogramarState.update { it.copy(nuevaFecha = fechaIso, nuevoDia = dia, conflictoError = null) }
    }

    fun onReprogramarDiaChange(dia: String) {
        _reprogramarState.update {
            it.copy(
                nuevoDia = dia,
                nuevaFecha = Horarios.proximaFechaParaDia(dia),
                conflictoError = null
            )
        }
    }

    fun onReprogramarBloqueChange(bloque: String) {
        _reprogramarState.update { it.copy(nuevoBloque = bloque, conflictoError = null) }
    }

    fun onReprogramarMotivoChange(motivo: String) {
        _reprogramarState.update {
            it.copy(
                nuevoMotivo = motivo,
                motivoError = Validadores.validarMotivo(motivo)
            )
        }
    }

    fun validarYGuardarReprogramacion(onExito: () -> Unit) {
        val actual = _reprogramarState.value
        val errorMotivo = Validadores.validarMotivo(actual.nuevoMotivo)
        if (errorMotivo != null) {
            _reprogramarState.update { it.copy(motivoError = errorMotivo) }
            return
        }

        viewModelScope.launch {
            val original = deportesRepository.obtenerReservaPorId(actual.reservaId) ?: return@launch
            val actualizada = original.copy(
                fecha = actual.nuevaFecha,
                diaSemana = actual.nuevoDia,
                bloqueHorario = actual.nuevoBloque,
                motivoActividad = actual.nuevoMotivo.trim(),
                estado = "PENDIENTE"
            )
            val res = deportesRepository.reprogramarReservaValidada(actualizada)
            res.fold(
                onSuccess = { guardada ->
                    if (sesionActiva.value.notificacionesActivas) {
                        NotificadorReservas.programarRecordatorioReserva(appContext, guardada)
                    }
                    _reprogramarState.update { it.copy(guardadoExito = true) }
                    onExito()
                },
                onFailure = { err ->
                    _reprogramarState.update { it.copy(conflictoError = err.message) }
                }
            )
        }
    }

    fun cancelarReserva(reserva: ReservaModel) {
        viewModelScope.launch {
            NotificadorReservas.cancelarRecordatorioReserva(appContext, reserva.id)
            val notificados = deportesRepository.eliminarReserva(reserva)
            if (notificados.isNotEmpty() && sesionActiva.value.notificacionesActivas) {
                NotificadorReservas.mostrarNotificacion(
                    context = appContext,
                    titulo = "¡Cupo Liberado! • ${reserva.nombreCancha}",
                    mensaje = "El bloque ${reserva.bloqueHorario} (${reserva.fechaVisible()}) ahora está disponible para la lista de espera.",
                    notifId = 3000 + reserva.id
                )
            }
        }
    }

    // ================= NOTIFICACIONES =================
    fun marcarNotificacionLeida(id: Int) {
        viewModelScope.launch {
            deportesRepository.marcarNotificacionLeida(id)
        }
    }

    fun marcarTodasNotificacionesLeidas() {
        viewModelScope.launch {
            deportesRepository.marcarTodasNotificacionesLeidas()
        }
    }

    // ================= CREAR EQUIPO / ESCUADRA =================
    fun preseleccionarEventoParaEquipo(evento: EventoModel) {
        _crearEquipoState.update { state ->
            state.copy(
                eventoId = evento.id,
                disciplina = evento.disciplina
            )
        }
    }

    fun onEventoEquipoChange(eventoId: Int) {
        val evento = eventos.value.find { it.id == eventoId }
        _crearEquipoState.update { state ->
            state.copy(
                eventoId = eventoId,
                disciplina = evento?.disciplina ?: state.disciplina
            )
        }
    }

    fun onNombreEquipoChange(nombre: String) {
        _crearEquipoState.update { state ->
            state.copy(
                nombreEquipo = nombre,
                errores = state.errores.copy(nombreEquipoError = Validadores.validarNombreEquipo(nombre))
            )
        }
    }

    fun onCompaniaEquipoChange(compania: String) {
        _crearEquipoState.update { state ->
            state.copy(
                compania = compania,
                errores = state.errores.copy(companiaError = Validadores.validarCompania(compania))
            )
        }
    }

    fun onCapitanEquipoChange(capitan: String) {
        _crearEquipoState.update { state ->
            state.copy(
                capitan = capitan,
                errores = state.errores.copy(capitanError = Validadores.validarNombre(capitan))
            )
        }
    }

    fun onDisciplinaEquipoChange(disciplina: String) {
        _crearEquipoState.update { state ->
            state.copy(
                disciplina = disciplina,
                errores = state.errores.copy(disciplinaError = Validadores.validarDisciplina(disciplina))
            )
        }
    }

    fun onIntegrantesEquipoChange(integrantes: String) {
        val soloDigitos = integrantes.filter { it.isDigit() }
        _crearEquipoState.update { state ->
            state.copy(
                integrantes = soloDigitos,
                errores = state.errores.copy(integrantesError = Validadores.validarIntegrantes(soloDigitos))
            )
        }
    }

    fun validarYRegistrarEquipo(onExito: () -> Unit) {
        val actual = _crearEquipoState.value
        val nuevosErrores = CrearEquipoErrores(
            nombreEquipoError = Validadores.validarNombreEquipo(actual.nombreEquipo),
            companiaError = Validadores.validarCompania(actual.compania),
            capitanError = Validadores.validarNombre(actual.capitan),
            disciplinaError = Validadores.validarDisciplina(actual.disciplina),
            integrantesError = Validadores.validarIntegrantes(actual.integrantes)
        )
        val esValido = listOfNotNull(
            nuevosErrores.nombreEquipoError,
            nuevosErrores.companiaError,
            nuevosErrores.capitanError,
            nuevosErrores.disciplinaError,
            nuevosErrores.integrantesError
        ).isEmpty()

        if (!esValido) {
            _crearEquipoState.update { it.copy(errores = nuevosErrores) }
            return
        }

        viewModelScope.launch {
            deportesRepository.crearEquipo(
                EquipoModel(
                    nombreEquipo = actual.nombreEquipo.trim(),
                    compania = actual.compania.trim(),
                    capitan = actual.capitan.trim(),
                    disciplina = actual.disciplina.trim(),
                    integrantes = actual.integrantes.toIntOrNull() ?: 11,
                    eventoId = actual.eventoId
                )
            )
            val capitanActual = sesionActiva.value.nombre
            _crearEquipoState.value = CrearEquipoUiState(capitan = capitanActual)
            onExito()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = (this[APPLICATION_KEY] as DeportesApplication)
                CadeteViewModel(
                    appContext = app.applicationContext,
                    deportesRepository = app.deportesRepository,
                    preferenciasRepository = app.preferenciasRepository
                )
            }
        }
    }
}
