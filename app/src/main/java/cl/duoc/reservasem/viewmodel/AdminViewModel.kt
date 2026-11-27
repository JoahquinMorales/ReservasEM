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
import cl.duoc.reservasem.model.CrearEventoErrores
import cl.duoc.reservasem.model.CrearEventoUiState
import cl.duoc.reservasem.model.EditarCanchaUiState
import cl.duoc.reservasem.model.EstadisticaCategoriaModel
import cl.duoc.reservasem.model.EstadisticaDiaModel
import cl.duoc.reservasem.model.EstadisticaSectorModel
import cl.duoc.reservasem.model.EventoModel
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.model.ListaEsperaModel
import cl.duoc.reservasem.model.NotificacionModel
import cl.duoc.reservasem.model.PartidoTorneoModel
import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.model.ResumenOperativoModel
import cl.duoc.reservasem.model.UsuarioModel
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AdminViewModel(
    private val appContext: Context,
    private val deportesRepository: DeportesRepository,
    private val preferenciasRepository: PreferenciasRepository
) : ViewModel() {

    val canchas: StateFlow<List<CanchaModel>> = deportesRepository.todasLasCanchas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reservas: StateFlow<List<ReservaModel>> = deportesRepository.todasLasReservas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val usuarios: StateFlow<List<UsuarioModel>> = deportesRepository.todosLosUsuarios
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val eventos: StateFlow<List<EventoModel>> = deportesRepository.todosLosEventos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val listaEspera: StateFlow<List<ListaEsperaModel>> = deportesRepository.todaLaListaEspera
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val partidos: StateFlow<List<PartidoTorneoModel>> = deportesRepository.todosLosPartidos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _crearEventoState = MutableStateFlow(CrearEventoUiState())
    val crearEventoState: StateFlow<CrearEventoUiState> = _crearEventoState.asStateFlow()

    private val _editarCanchaState = MutableStateFlow(EditarCanchaUiState())
    val editarCanchaState: StateFlow<EditarCanchaUiState> = _editarCanchaState.asStateFlow()

    private val _estadoSincronizacion = MutableStateFlow<cl.duoc.reservasem.network.SincronizacionResponseDto?>(null)
    val estadoSincronizacion: StateFlow<cl.duoc.reservasem.network.SincronizacionResponseDto?> = _estadoSincronizacion.asStateFlow()

    private val _servidorEnLinea = MutableStateFlow<Boolean?>(null)
    val servidorEnLinea: StateFlow<Boolean?> = _servidorEnLinea.asStateFlow()

    private val _sincronizando = MutableStateFlow(false)
    val sincronizando: StateFlow<Boolean> = _sincronizando.asStateFlow()

    fun refrescarReservasDesdeServidor(silencioso: Boolean = false) {
        viewModelScope.launch {
            if (!silencioso) {
                _sincronizando.value = true
            }
            val (foliosPrevios, inicializada) = prepararBaselineFoliosAdmin()
            val resultado = deportesRepository.descargarYActualizarReservasDesdeServidor()
            deportesRepository.sincronizarUsuariosDesdeServidor()
            if (!silencioso) {
                _sincronizando.value = false
            }
            procesarResultadoSyncAdmin(resultado, foliosPrevios, inicializada)
        }
    }

    fun refrescarUsuariosDesdeServidor() {
        viewModelScope.launch {
            deportesRepository.sincronizarUsuariosDesdeServidor()
        }
    }

    fun sincronizarConSpringBoot() {
        viewModelScope.launch {
            _sincronizando.value = true
            val (foliosPrevios, inicializada) = prepararBaselineFoliosAdmin()
            val resultado = deportesRepository.sincronizarConSpringBoot()
            deportesRepository.sincronizarUsuariosDesdeServidor()
            _sincronizando.value = false
            procesarResultadoSyncAdmin(resultado, foliosPrevios, inicializada)
        }
    }

    private suspend fun prepararBaselineFoliosAdmin(): Pair<Set<String>, Boolean> {
        val (guardados, inicializada) = preferenciasRepository.obtenerFoliosVistosAdmin()
        if (inicializada) {
            return guardados to true
        }
        val localesPrevios = deportesRepository.obtenerTodasLasReservasSnapshot()
            .map { it.folioUnico().trim().uppercase() }
            .filter { it.isNotBlank() }
            .toSet()
        return (guardados + localesPrevios) to false
    }

    private suspend fun procesarResultadoSyncAdmin(
        resultado: Result<cl.duoc.reservasem.network.SincronizacionResponseDto>,
        foliosPrevios: Set<String>,
        inicializada: Boolean
    ) {
        resultado.fold(
            onSuccess = { resp ->
                val conectado = !resp.mensaje.contains("Modo Offline", ignoreCase = true) &&
                    !resp.mensaje.contains("desconectado", ignoreCase = true)
                _servidorEnLinea.value = conectado
                _estadoSincronizacion.value = resp

                if (conectado) {
                    val actuales = deportesRepository.obtenerTodasLasReservasSnapshot()
                    val deteccion = DetectorCambiosReservas.detectarNuevasReservasAdmin(
                        foliosVistosPrevios = foliosPrevios,
                        syncAdminInicializada = inicializada,
                        reservasActuales = actuales
                    )
                    preferenciasRepository.guardarFoliosVistosAdmin(deteccion.foliosActualizados)

                    if (deteccion.nuevasReservasNotificables.isNotEmpty()) {
                        val notifHabilitadas = preferenciasRepository.sesionFlow.first().notificacionesActivas
                        if (notifHabilitadas) {
                            ReservasNotificationManager.notificarNuevasReservasAdmin(
                                context = appContext,
                                nuevasReservas = deteccion.nuevasReservasNotificables
                            )
                        }
                        deteccion.nuevasReservasNotificables.forEach { nueva ->
                            deportesRepository.registrarNotificacion(
                                NotificacionModel(
                                    correoDestino = "admin@escuelamilitar.cl",
                                    titulo = "Nueva Solicitud • ${nueva.nombreCancha}",
                                    mensaje = "${nueva.nombreSolicitante} solicitó ${nueva.fechaVisible()} (${nueva.bloqueHorario}) • Folio ${nueva.folioUnico()}.",
                                    tipo = "RESERVA",
                                    reservaId = nueva.id
                                )
                            )
                        }
                    }
                }
            },
            onFailure = {
                _servidorEnLinea.value = false
                _estadoSincronizacion.value = cl.duoc.reservasem.network.SincronizacionResponseDto(
                    mensaje = "Modo Offline: Mostrando reservas locales de Room.",
                    reservasProcesadas = reservas.value.size
                )
            }
        )
    }

    val resumenOperativo: StateFlow<ResumenOperativoModel> = combine(
        canchas,
        reservas,
        usuarios,
        eventos,
        listaEspera
    ) { listaCanchas, listaReservas, listaUsuarios, listaEventos, espera ->
        ResumenOperativoModel(
            totalCanchas = listaCanchas.size,
            canchasOperativas = listaCanchas.count { !it.enMantencion },
            canchasEnMantencion = listaCanchas.count { it.enMantencion },
            totalReservas = listaReservas.size,
            reservasPendientes = listaReservas.count { it.estado == "PENDIENTE" },
            reservasAprobadas = listaReservas.count { it.estado == "APROBADA" },
            reservasRechazadas = listaReservas.count { it.estado == "RECHAZADA" },
            totalUsuariosRegistrados = listaUsuarios.size,
            usuariosPendientesAprobacion = listaUsuarios.count { it.estadoCuenta == "PENDIENTE" },
            totalEventosActivos = listaEventos.size,
            reservasConCheckIn = listaReservas.count { it.estadoAsistencia == "ASISTIO" },
            reservasNoShow = listaReservas.count { it.estadoAsistencia == "NO_SHOW" },
            personasEnListaEspera = espera.count { it.estado == "EN_ESPERA" }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ResumenOperativoModel()
    )

    val estadisticasPorCategoria: StateFlow<List<EstadisticaCategoriaModel>> = combine(
        canchas,
        reservas
    ) { listaCanchas, listaReservas ->
        val mapaCategorias = listaCanchas.associate { it.id to it.categoria }
        listaReservas
            .groupBy { mapaCategorias[it.canchaId] ?: "General" }
            .map { (cat, items) -> EstadisticaCategoriaModel(cat, items.size) }
            .sortedByDescending { it.cantidadSolicitudes }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val estadisticasPorDia: StateFlow<List<EstadisticaDiaModel>> = combine(
        reservas,
        canchas
    ) { listaReservas, _ ->
        val activas = listaReservas.filter { it.estado != "RECHAZADA" }
        Horarios.diasHabiles.map { dia ->
            EstadisticaDiaModel(
                dia = dia,
                cantidad = activas.count { it.diaSemana.equals(dia, ignoreCase = true) }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val estadisticasPorSector: StateFlow<List<EstadisticaSectorModel>> = combine(
        reservas,
        canchas
    ) { listaReservas, _ ->
        val grupos = listaReservas.groupingBy {
            Horarios.detectarGrupoDeTipo(it.tipoSolicitante).tituloGrupo.substringBefore("(").trim()
        }.eachCount()
        grupos.map { (sector, count) -> EstadisticaSectorModel(sector, count) }
            .sortedByDescending { it.cantidad }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ================= GESTIÓN DE RESERVAS + NOTIFICACIONES =================
    fun aprobarReserva(reserva: ReservaModel) {
        viewModelScope.launch {
            val aprobada = reserva.copy(estado = "APROBADA", motivoRechazo = "")
            val resultadoSync = deportesRepository.actualizarEstadoReservaEnServidor(
                reserva = reserva,
                nuevoEstado = "APROBADA",
                observacion = ""
            )
            resultadoSync.onSuccess { resp ->
                _servidorEnLinea.value = !resp.mensaje.contains("Modo Offline", ignoreCase = true)
                _estadoSincronizacion.value = resp
            }
            NotificadorReservas.programarRecordatorioReserva(appContext, aprobada)
            val titulo = "Reserva Aprobada • ${reserva.nombreCancha}"
            val mensaje = "Tu solicitud del ${reserva.fechaVisible()} (${reserva.bloqueHorario}) fue autorizada. Presenta tu comprobante en guardia."
            deportesRepository.registrarNotificacion(
                NotificacionModel(
                    correoDestino = reserva.correoUsuario,
                    titulo = titulo,
                    mensaje = mensaje,
                    tipo = "RESERVA",
                    reservaId = reserva.id
                )
            )
            NotificadorReservas.mostrarNotificacion(appContext, titulo, mensaje, 2000 + reserva.id)
        }
    }

    fun rechazarReserva(reserva: ReservaModel, motivo: String) {
        viewModelScope.launch {
            val motivoFinal = motivo.trim().ifBlank { "No autorizada por jefatura de deportes" }
            val resultadoSync = deportesRepository.actualizarEstadoReservaEnServidor(
                reserva = reserva,
                nuevoEstado = "RECHAZADA",
                observacion = motivoFinal
            )
            resultadoSync.onSuccess { resp ->
                _servidorEnLinea.value = !resp.mensaje.contains("Modo Offline", ignoreCase = true)
                _estadoSincronizacion.value = resp
            }
            NotificadorReservas.cancelarRecordatorioReserva(appContext, reserva.id)

            val titulo = "Reserva Rechazada • ${reserva.nombreCancha}"
            val mensaje = "Tu solicitud del ${reserva.fechaVisible()} (${reserva.bloqueHorario}) no fue aprobada. Motivo: $motivoFinal"
            deportesRepository.registrarNotificacion(
                NotificacionModel(
                    correoDestino = reserva.correoUsuario,
                    titulo = titulo,
                    mensaje = mensaje,
                    tipo = "RESERVA",
                    reservaId = reserva.id
                )
            )
            NotificadorReservas.mostrarNotificacion(appContext, titulo, mensaje, 2500 + reserva.id)

            val notificados = deportesRepository.notificarListaEsperaPorBloqueLiberado(
                canchaId = reserva.canchaId,
                nombreCancha = reserva.nombreCancha,
                fecha = reserva.fecha,
                diaSemana = reserva.diaSemana,
                bloqueHorario = reserva.bloqueHorario
            )
            if (notificados.isNotEmpty()) {
                NotificadorReservas.mostrarNotificacion(
                    appContext,
                    "¡Cupo Liberado! • ${reserva.nombreCancha}",
                    "Se avisó a ${notificados.size} usuario(s) en lista de espera para ${reserva.fechaVisible()} (${reserva.bloqueHorario}).",
                    3500 + reserva.id
                )
            }
        }
    }

    // ================= CONTROL DE ASISTENCIA / CHECK-IN / IMPLEMENTOS =================
    fun registrarCheckIn(reserva: ReservaModel) {
        viewModelScope.launch {
            deportesRepository.registrarCheckIn(reserva)
        }
    }

    fun marcarNoShow(reserva: ReservaModel) {
        viewModelScope.launch {
            deportesRepository.marcarNoShow(reserva)
        }
    }

    fun alternarImplementosDevueltos(reserva: ReservaModel) {
        viewModelScope.launch {
            deportesRepository.alternarImplementosDevueltos(reserva)
        }
    }

    // ================= GESTIÓN Y CONFIRMACIÓN DE USUARIOS =================
    fun confirmarUsuario(usuario: UsuarioModel) {
        viewModelScope.launch {
            deportesRepository.actualizarUsuario(usuario.copy(estadoCuenta = "APROBADO"))
        }
    }

    fun rechazarUsuario(usuario: UsuarioModel) {
        viewModelScope.launch {
            deportesRepository.actualizarUsuario(usuario.copy(estadoCuenta = "RECHAZADO"))
        }
    }

    fun eliminarUsuario(idUsuario: Int) {
        viewModelScope.launch {
            deportesRepository.eliminarUsuario(idUsuario)
        }
    }

    // ================= EDITAR CANCHA / MANTENCIÓN =================
    fun inicializarEdicionCancha(cancha: CanchaModel) {
        _editarCanchaState.value = EditarCanchaUiState(
            canchaId = cancha.id,
            enMantencion = cancha.enMantencion,
            motivoMantencion = cancha.motivoMantencion,
            motivoError = null,
            guardadoExito = false
        )
    }

    fun onEnMantencionChange(activo: Boolean) {
        _editarCanchaState.update { state ->
            state.copy(
                enMantencion = activo,
                motivoError = Validadores.validarMotivoMantencion(activo, state.motivoMantencion)
            )
        }
    }

    fun onMotivoMantencionChange(motivo: String) {
        _editarCanchaState.update { state ->
            state.copy(
                motivoMantencion = motivo,
                motivoError = Validadores.validarMotivoMantencion(state.enMantencion, motivo)
            )
        }
    }

    fun guardarEstadoCanchaValidado(cancha: CanchaModel, onExito: () -> Unit) {
        val actual = _editarCanchaState.value
        val error = Validadores.validarMotivoMantencion(actual.enMantencion, actual.motivoMantencion)
        if (error != null) {
            _editarCanchaState.update { it.copy(motivoError = error) }
            return
        }
        viewModelScope.launch {
            val actualizada = cancha.copy(
                enMantencion = actual.enMantencion,
                motivoMantencion = if (actual.enMantencion) actual.motivoMantencion.trim() else ""
            )
            val afectadas = deportesRepository.actualizarEstadoCancha(actualizada)
            if (afectadas.isNotEmpty()) {
                NotificadorReservas.mostrarNotificacion(
                    appContext,
                    "Alerta Mantención • ${cancha.nombre}",
                    "Se notificó a ${afectadas.size} reserva(s) afectada(s) por bloqueo de mantención.",
                    4000 + cancha.id
                )
            }
            _editarCanchaState.update { it.copy(guardadoExito = true) }
            onExito()
        }
    }

    fun alternarMantencionCancha(cancha: CanchaModel, enMantencion: Boolean, motivo: String) {
        viewModelScope.launch {
            val actualizada = cancha.copy(
                enMantencion = enMantencion,
                motivoMantencion = if (enMantencion) {
                    motivo.trim().ifBlank { "Mantención técnica programada" }
                } else ""
            )
            val afectadas = deportesRepository.actualizarEstadoCancha(actualizada)
            if (afectadas.isNotEmpty()) {
                NotificadorReservas.mostrarNotificacion(
                    appContext,
                    "Alerta Mantención • ${cancha.nombre}",
                    "Se notificó a ${afectadas.size} reserva(s) afectada(s).",
                    4100 + cancha.id
                )
            }
        }
    }

    // ================= CREAR EVENTO / TORNEO + FIXTURE =================
    fun onTituloEventoChange(titulo: String) {
        _crearEventoState.update { state ->
            state.copy(
                titulo = titulo,
                errores = state.errores.copy(tituloError = Validadores.validarTituloEvento(titulo))
            )
        }
    }

    fun onDisciplinaEventoChange(disciplina: String) {
        _crearEventoState.update { state ->
            state.copy(
                disciplina = disciplina,
                errores = state.errores.copy(disciplinaError = Validadores.validarDisciplina(disciplina))
            )
        }
    }

    fun onRecintoEventoChange(recinto: String) {
        _crearEventoState.update { state ->
            state.copy(
                recinto = recinto,
                errores = state.errores.copy(recintoError = Validadores.validarRecinto(recinto))
            )
        }
    }

    fun onCanchaEventoChange(cancha: CanchaModel) {
        _crearEventoState.update { state ->
            state.copy(
                canchaId = cancha.id,
                recinto = cancha.nombre,
                errores = state.errores.copy(recintoError = null)
            )
        }
    }

    fun onFechaIsoEventoChange(fechaIso: String) {
        _crearEventoState.update { state ->
            val fechaLegible = "${Horarios.formatearFechaCorta(fechaIso)} • ${state.bloqueHorario}"
            state.copy(
                fechaIso = fechaIso,
                fecha = fechaLegible,
                errores = state.errores.copy(fechaError = null)
            )
        }
    }

    fun onBloqueEventoChange(bloque: String) {
        _crearEventoState.update { state ->
            val fechaLegible = "${Horarios.formatearFechaCorta(state.fechaIso)} • $bloque"
            state.copy(
                bloqueHorario = bloque,
                fecha = fechaLegible,
                errores = state.errores.copy(fechaError = null)
            )
        }
    }

    fun onFechaEventoChange(fecha: String) {
        _crearEventoState.update { state ->
            state.copy(
                fecha = fecha,
                errores = state.errores.copy(fechaError = Validadores.validarFechaHora(fecha))
            )
        }
    }

    fun onOrganizadorEventoChange(organizador: String) {
        _crearEventoState.update { state ->
            state.copy(
                organizador = organizador,
                errores = state.errores.copy(organizadorError = Validadores.validarOrganizador(organizador))
            )
        }
    }

    fun onCupoEquiposEventoChange(cupo: Int) {
        _crearEventoState.update { it.copy(cupoMaximoEquipos = cupo.coerceIn(2, 32)) }
    }

    fun onBloquearRecintoEventoChange(bloquear: Boolean) {
        _crearEventoState.update { it.copy(bloquearRecintoAutomaticamente = bloquear) }
    }

    fun validarYPublicarEvento(onExito: () -> Unit) {
        val actual = _crearEventoState.value
        val nuevosErrores = CrearEventoErrores(
            tituloError = Validadores.validarTituloEvento(actual.titulo),
            disciplinaError = Validadores.validarDisciplina(actual.disciplina),
            recintoError = Validadores.validarRecinto(actual.recinto),
            fechaError = Validadores.validarFechaHora(actual.fecha),
            organizadorError = Validadores.validarOrganizador(actual.organizador)
        )
        val esValido = listOfNotNull(
            nuevosErrores.tituloError,
            nuevosErrores.disciplinaError,
            nuevosErrores.recintoError,
            nuevosErrores.fechaError,
            nuevosErrores.organizadorError
        ).isEmpty()

        if (!esValido) {
            _crearEventoState.update { it.copy(errores = nuevosErrores) }
            return
        }

        viewModelScope.launch {
            deportesRepository.crearEventoConBloqueo(
                evento = EventoModel(
                    titulo = actual.titulo.trim(),
                    disciplina = actual.disciplina.trim(),
                    recinto = actual.recinto.trim(),
                    fecha = actual.fecha.trim(),
                    organizador = actual.organizador.trim(),
                    estado = "INSCRIPCIONES ABIERTAS",
                    canchaId = actual.canchaId,
                    fechaIso = actual.fechaIso,
                    bloqueHorario = actual.bloqueHorario,
                    cupoMaximoEquipos = actual.cupoMaximoEquipos
                ),
                bloquearRecinto = actual.bloquearRecintoAutomaticamente
            )
            NotificadorReservas.mostrarNotificacion(
                appContext,
                "Nuevo Torneo Publicado • ${actual.titulo.trim()}",
                "${actual.recinto} (${actual.fecha})${if (actual.bloquearRecintoAutomaticamente) " • Recinto reservado automáticamente." else ""}",
                4500
            )
            _crearEventoState.value = CrearEventoUiState()
            onExito()
        }
    }

    fun agregarPartidoTorneo(
        eventoId: Int,
        ronda: String,
        local: String,
        visitante: String,
        horario: String
    ) {
        if (local.isBlank() || visitante.isBlank()) return
        viewModelScope.launch {
            deportesRepository.crearPartido(
                PartidoTorneoModel(
                    eventoId = eventoId,
                    ronda = ronda.trim().ifBlank { "Fecha Oficial" },
                    equipoLocal = local.trim(),
                    equipoVisitante = visitante.trim(),
                    horario = horario.trim().ifBlank { "Por confirmar" },
                    estado = "PROGRAMADO"
                )
            )
        }
    }

    fun actualizarResultadoPartido(
        partido: PartidoTorneoModel,
        golesLocal: Int,
        golesVisitante: Int
    ) {
        viewModelScope.launch {
            deportesRepository.actualizarPartido(
                partido.copy(
                    marcadorLocal = golesLocal.coerceAtLeast(0),
                    marcadorVisitante = golesVisitante.coerceAtLeast(0),
                    estado = "FINALIZADO"
                )
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = (this[APPLICATION_KEY] as DeportesApplication)
                AdminViewModel(
                    appContext = app.applicationContext,
                    deportesRepository = app.deportesRepository,
                    preferenciasRepository = app.preferenciasRepository
                )
            }
        }
    }
}
