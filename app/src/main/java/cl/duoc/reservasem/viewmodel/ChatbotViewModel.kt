package cl.duoc.reservasem.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.reservasem.DeportesApplication
import cl.duoc.reservasem.model.AccionChatInteractiva
import cl.duoc.reservasem.model.CanchaModel
import cl.duoc.reservasem.model.ContextoConversacion
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.model.ListaEsperaModel
import cl.duoc.reservasem.model.MensajeChat
import cl.duoc.reservasem.model.MotorChatbotReservas
import cl.duoc.reservasem.model.NotificacionModel
import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.model.SesionActivaUiState
import cl.duoc.reservasem.model.SugerenciaRapida
import cl.duoc.reservasem.model.UsuarioModel
import cl.duoc.reservasem.navigation.Rutas
import cl.duoc.reservasem.network.CondicionClimaTactico
import cl.duoc.reservasem.notifications.NotificadorReservas
import cl.duoc.reservasem.repository.DeportesRepository
import cl.duoc.reservasem.repository.PreferenciasRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatbotUiState(
    val mensajes: List<MensajeChat> = emptyList(),
    val sugerencias: List<SugerenciaRapida> = emptyList(),
    val esAdmin: Boolean = false,
    val nombreUsuario: String = "",
    val tipoSolicitante: String = "",
    val escribiendo: Boolean = false,
    val climaActual: CondicionClimaTactico? = null,
    val servidorEnLinea: Boolean? = null
)

class ChatbotViewModel(
    private val appContext: Context,
    private val deportesRepository: DeportesRepository,
    preferenciasRepository: PreferenciasRepository
) : ViewModel() {

    private val sesionFlow: StateFlow<SesionActivaUiState> = preferenciasRepository.sesionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SesionActivaUiState())

    private val canchasFlow: StateFlow<List<CanchaModel>> = deportesRepository.todasLasCanchas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val reservasFlow: StateFlow<List<ReservaModel>> = deportesRepository.todasLasReservas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val usuariosFlow: StateFlow<List<UsuarioModel>> = deportesRepository.todosLosUsuarios
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(ChatbotUiState())
    val uiState: StateFlow<ChatbotUiState> = _uiState.asStateFlow()

    private var clavePerfilInicializado: String? = null
    private var contadorId = 1L
    private var contextoConversacion = ContextoConversacion()

    init {
        actualizarTelemetriaEnSegundoPlano()

        viewModelScope.launch {
            combine(
                sesionFlow,
                canchasFlow,
                reservasFlow,
                usuariosFlow
            ) { sesion, canchas, reservas, usuarios ->
                Quad(sesion, canchas, reservas, usuarios)
            }.collect { (sesion, canchas, reservas, usuarios) ->
                val esAdmin = sesion.rol.equals("ADMIN", ignoreCase = true)
                val clavePerfil = "${sesion.rol}|${sesion.correo}|${sesion.tipoSolicitante}"
                val clima = _uiState.value.climaActual
                val servidor = _uiState.value.servidorEnLinea

                if (clavePerfil != clavePerfilInicializado && (canchas.isNotEmpty() || _uiState.value.mensajes.isEmpty())) {
                    clavePerfilInicializado = clavePerfil
                    contextoConversacion = ContextoConversacion()
                    val bienvenida = MotorChatbotReservas.generarBienvenida(
                        esAdmin = esAdmin,
                        nombreUsuario = sesion.nombre,
                        tipoSolicitante = sesion.tipoSolicitante,
                        canchas = canchas,
                        reservas = reservas,
                        usuarios = usuarios,
                        climaActual = clima,
                        servidorEnLinea = servidor
                    ).copy(id = siguienteId())

                    _uiState.update {
                        it.copy(
                            mensajes = listOf(bienvenida),
                            sugerencias = MotorChatbotReservas.sugerenciasParaPerfil(esAdmin),
                            esAdmin = esAdmin,
                            nombreUsuario = sesion.nombre,
                            tipoSolicitante = sesion.tipoSolicitante,
                            escribiendo = false
                        )
                    }
                } else if (_uiState.value.mensajes.size == 1 && canchas.isNotEmpty()) {
                    val bienvenidaActualizada = MotorChatbotReservas.generarBienvenida(
                        esAdmin = esAdmin,
                        nombreUsuario = sesion.nombre,
                        tipoSolicitante = sesion.tipoSolicitante,
                        canchas = canchas,
                        reservas = reservas,
                        usuarios = usuarios,
                        climaActual = clima,
                        servidorEnLinea = servidor
                    ).copy(id = _uiState.value.mensajes.first().id)

                    _uiState.update {
                        it.copy(
                            mensajes = listOf(bienvenidaActualizada),
                            sugerencias = MotorChatbotReservas.sugerenciasParaPerfil(esAdmin),
                            esAdmin = esAdmin,
                            nombreUsuario = sesion.nombre,
                            tipoSolicitante = sesion.tipoSolicitante
                        )
                    }
                }
            }
        }
    }

    private fun actualizarTelemetriaEnSegundoPlano() {
        viewModelScope.launch {
            val clima = deportesRepository.consultarClimaOperacional().getOrNull()
            val servidorOk = deportesRepository.verificarSaludSpringBoot()
            _uiState.update { actual ->
                val mensajesActualizados = if (actual.mensajes.size == 1 && canchasFlow.value.isNotEmpty()) {
                    val sesion = sesionFlow.value
                    val esAdmin = sesion.rol.equals("ADMIN", ignoreCase = true)
                    listOf(
                        MotorChatbotReservas.generarBienvenida(
                            esAdmin = esAdmin,
                            nombreUsuario = sesion.nombre,
                            tipoSolicitante = sesion.tipoSolicitante,
                            canchas = canchasFlow.value,
                            reservas = reservasFlow.value,
                            usuarios = usuariosFlow.value,
                            climaActual = clima ?: actual.climaActual,
                            servidorEnLinea = servidorOk
                        ).copy(id = actual.mensajes.first().id)
                    )
                } else {
                    actual.mensajes
                }
                actual.copy(
                    mensajes = mensajesActualizados,
                    climaActual = clima ?: actual.climaActual,
                    servidorEnLinea = servidorOk
                )
            }
        }
    }

    fun enviarMensaje(texto: String) {
        val limpio = texto.trim()
        if (limpio.isBlank()) return

        val mensajeUsuario = MensajeChat(
            id = siguienteId(),
            texto = limpio,
            esDelUsuario = true
        )

        _uiState.update { actual ->
            actual.copy(
                mensajes = actual.mensajes + mensajeUsuario,
                escribiendo = true
            )
        }

        viewModelScope.launch {
            val lower = limpio.lowercase()
            val pideClima = listOf("clima", "lluv", "viento", "tiemp", "temperatur", "afuera", "techad", "cubiert", "pronostic")
                .any { lower.contains(it) }
            val pideServidor = listOf("sincroniz", "servidor", "spring", "backend", "conexion", "actualiz")
                .any { lower.contains(it) }

            var climaUsado = _uiState.value.climaActual
            var servidorUsado = _uiState.value.servidorEnLinea

            if (pideClima || climaUsado == null) {
                deportesRepository.consultarClimaOperacional().getOrNull()?.let { nuevoClima ->
                    climaUsado = nuevoClima
                    _uiState.update { it.copy(climaActual = nuevoClima) }
                }
            }
            if (pideServidor || servidorUsado == null) {
                val salud = deportesRepository.verificarSaludSpringBoot()
                servidorUsado = salud
                _uiState.update { it.copy(servidorEnLinea = salud) }
            }

            if (!pideClima && !pideServidor) {
                delay(180)
            }

            val sesion = sesionFlow.value
            val esAdmin = sesion.rol.equals("ADMIN", ignoreCase = true)
            val respuesta = MotorChatbotReservas.responder(
                consulta = limpio,
                esAdmin = esAdmin,
                nombreUsuario = sesion.nombre,
                correoUsuario = sesion.correo,
                tipoSolicitante = sesion.tipoSolicitante,
                canchas = canchasFlow.value,
                reservas = reservasFlow.value,
                usuarios = usuariosFlow.value,
                climaActual = climaUsado,
                servidorEnLinea = servidorUsado,
                contexto = contextoConversacion
            )

            respuesta.nuevoContexto?.let { contextoConversacion = it }

            val mensajeBot = MensajeChat(
                id = siguienteId(),
                texto = respuesta.texto,
                esDelUsuario = false,
                accionRuta = respuesta.accionRuta,
                accionTexto = respuesta.accionTexto,
                accionInteractiva = respuesta.accionInteractiva,
                accionSecundariaInteractiva = respuesta.accionSecundariaInteractiva
            )

            _uiState.update { actual ->
                actual.copy(
                    mensajes = actual.mensajes + mensajeBot,
                    sugerencias = respuesta.sugerenciasDinamicas ?: actual.sugerencias,
                    escribiendo = false
                )
            }
        }
    }

    fun notificarAvisoVoz(mensaje: String) {
        agregarRespuestaBot(texto = mensaje)
    }

    fun ejecutarAccionInteractiva(mensajeId: Long, accion: AccionChatInteractiva) {
        marcarAccionEjecutada(mensajeId)
        val sesion = sesionFlow.value

        viewModelScope.launch {
            when (accion) {
                is AccionChatInteractiva.ConfirmarReservaRapida -> {
                    val correo = sesion.correo.ifBlank { "cadete@escuelamilitar.cl" }
                    val nombre = sesion.nombre.ifBlank { "Usuario Institucional" }
                    val tipo = sesion.tipoSolicitante.ifBlank { "Cadete Escuela Militar" }
                    val cancha = deportesRepository.obtenerCanchaPorId(accion.canchaId)
                    val aforoSeguro = if (cancha != null) {
                        accion.cantidadAsistentes.coerceIn(1, cancha.capacidad)
                    } else {
                        accion.cantidadAsistentes.coerceAtLeast(1)
                    }

                    val res = deportesRepository.crearReservaValidada(
                        ReservaModel(
                            canchaId = accion.canchaId,
                            nombreCancha = accion.nombreCancha,
                            correoUsuario = correo,
                            nombreSolicitante = nombre,
                            tipoSolicitante = tipo,
                            diaSemana = accion.diaSemana,
                            bloqueHorario = accion.bloqueHorario,
                            motivoActividad = accion.motivo,
                            estado = "PENDIENTE",
                            tieneCredencial = true,
                            fecha = accion.fechaIso,
                            cantidadAsistentes = aforoSeguro
                        )
                    )
                    res.fold(
                        onSuccess = { creada ->
                            contextoConversacion = contextoConversacion.copy(
                                ultimaCanchaId = creada.canchaId,
                                ultimaReservaId = creada.id
                            )
                            if (sesion.notificacionesActivas) {
                                NotificadorReservas.programarRecordatorioReserva(appContext, creada)
                                NotificadorReservas.mostrarNotificacion(
                                    appContext,
                                    "Reserva creada vía Asistente",
                                    "${creada.nombreCancha} • ${creada.fechaVisible()} (${creada.bloqueHorario})",
                                    6000 + creada.id
                                )
                            }
                            val servidorOk = deportesRepository.verificarSaludSpringBoot()
                            _uiState.update { it.copy(servidorEnLinea = servidorOk) }
                            val notaSync = if (servidorOk) {
                                "Sincronizada en vivo con Spring Boot."
                            } else {
                                "Guardada en Room (Offline-First)."
                            }
                            agregarRespuestaBot(
                                texto = "✔ ¡Listo! Reservé ${creada.nombreCancha} para el ${creada.fechaVisible()} (${creada.bloqueHorario}) — $aforoSeguro asistente(s).\n• Folio: ${creada.folioUnico()}\n• Pase Guardia: ${creada.codigoPaseEfectivo()}\n• Estado red: $notaSync",
                                accionRuta = Rutas.detalleReserva(creada.id),
                                accionTexto = "VER COMPROBANTE"
                            )
                        },
                        onFailure = { err ->
                            agregarRespuestaBot(
                                texto = "No pude completar la reserva: ${err.message}",
                                accionRuta = Rutas.CALENDARIO,
                                accionTexto = "VER OTROS HORARIOS"
                            )
                        }
                    )
                }

                is AccionChatInteractiva.UnirseListaEsperaChat -> {
                    val correo = sesion.correo.ifBlank { "cadete@escuelamilitar.cl" }
                    val nombre = sesion.nombre.ifBlank { "Usuario Institucional" }
                    val tipo = sesion.tipoSolicitante.ifBlank { "Cadete Escuela Militar" }
                    deportesRepository.unirseAListaEspera(
                        ListaEsperaModel(
                            canchaId = accion.canchaId,
                            nombreCancha = accion.nombreCancha,
                            fecha = accion.fechaIso,
                            diaSemana = accion.diaSemana,
                            bloqueHorario = accion.bloqueHorario,
                            correoUsuario = correo,
                            nombreSolicitante = nombre,
                            tipoSolicitante = tipo
                        )
                    )
                    agregarRespuestaBot(
                        texto = "✔ Te anoté en la Lista de Espera para ${accion.nombreCancha} (${Horarios.formatearFechaCorta(accion.fechaIso)} • ${accion.bloqueHorario}). Te avisaremos al instante si se libera.",
                        accionRuta = Rutas.MIS_RESERVAS,
                        accionTexto = "VER MIS RESERVAS"
                    )
                }

                is AccionChatInteractiva.CancelarReservaChat -> {
                    val reserva = deportesRepository.obtenerReservaPorId(accion.reservaId)
                    if (reserva != null) {
                        val notificados = deportesRepository.eliminarReserva(reserva)
                        val extraLista = if (notificados.isNotEmpty()) {
                            "\n• Se notificó a ${notificados.size} persona(s) en Lista de Espera."
                        } else {
                            ""
                        }
                        agregarRespuestaBot(
                            texto = "✔ Reserva cancelada y eliminada (${reserva.nombreCancha} • ${reserva.fechaVisible()} ${reserva.bloqueHorario}).\nEl horario fue liberado en Room y notificado al servidor Spring Boot.$extraLista",
                            accionRuta = Rutas.MIS_RESERVAS,
                            accionTexto = "VER MIS RESERVAS"
                        )
                    } else {
                        agregarRespuestaBot("Esa reserva ya no figura activa en el sistema.")
                    }
                }

                is AccionChatInteractiva.AprobarReservaChat -> {
                    val reserva = deportesRepository.obtenerReservaPorId(accion.reservaId)
                    if (reserva != null) {
                        val resultadoSync = deportesRepository.actualizarEstadoReservaEnServidor(
                            reserva = reserva,
                            nuevoEstado = "APROBADA"
                        )
                        deportesRepository.registrarNotificacion(
                            NotificacionModel(
                                correoDestino = reserva.correoUsuario,
                                titulo = "Reserva Aprobada • ${reserva.nombreCancha}",
                                mensaje = "Tu solicitud del ${reserva.fechaVisible()} (${reserva.bloqueHorario}) fue autorizada.",
                                tipo = "RESERVA",
                                reservaId = reserva.id
                            )
                        )
                        val detalleSync = resultadoSync.getOrNull()?.mensaje ?: "Actualizada en modo Offline-First."
                        agregarRespuestaBot(
                            texto = "✔ Reserva #${reserva.id} (${reserva.nombreCancha}) APROBADA y notificada al solicitante.\n• $detalleSync",
                            accionRuta = Rutas.SOLICITUDES_ADMIN,
                            accionTexto = "VER SOLICITUDES"
                        )
                    }
                }

                is AccionChatInteractiva.RechazarReservaChat -> {
                    val reserva = deportesRepository.obtenerReservaPorId(accion.reservaId)
                    if (reserva != null) {
                        val resultadoSync = deportesRepository.actualizarEstadoReservaEnServidor(
                            reserva = reserva,
                            nuevoEstado = "RECHAZADA",
                            observacion = accion.motivo
                        )
                        deportesRepository.registrarNotificacion(
                            NotificacionModel(
                                correoDestino = reserva.correoUsuario,
                                titulo = "Reserva Rechazada • ${reserva.nombreCancha}",
                                mensaje = "Tu solicitud del ${reserva.fechaVisible()} (${reserva.bloqueHorario}) fue rechazada. Motivo: ${accion.motivo}.",
                                tipo = "RESERVA",
                                reservaId = reserva.id
                            )
                        )
                        val detalleSync = resultadoSync.getOrNull()?.mensaje ?: "Actualizada en modo Offline-First."
                        agregarRespuestaBot(
                            texto = "✖ Reserva #${reserva.id} (${reserva.nombreCancha}) RECHAZADA.\n• Motivo: ${accion.motivo}\n• $detalleSync",
                            accionRuta = Rutas.SOLICITUDES_ADMIN,
                            accionTexto = "VER SOLICITUDES"
                        )
                    }
                }

                is AccionChatInteractiva.AprobarTodasPendientesChat -> {
                    val pendientes = reservasFlow.value.filter { it.estado.equals("PENDIENTE", ignoreCase = true) }
                    var sincronizadas = 0
                    pendientes.forEach { r ->
                        val sync = deportesRepository.actualizarEstadoReservaEnServidor(
                            reserva = r,
                            nuevoEstado = "APROBADA"
                        )
                        if (sync.isSuccess && sync.getOrNull()?.mensaje?.contains("sincronizado", ignoreCase = true) == true) {
                            sincronizadas++
                        }
                        deportesRepository.registrarNotificacion(
                            NotificacionModel(
                                correoDestino = r.correoUsuario,
                                titulo = "Reserva Aprobada • ${r.nombreCancha}",
                                mensaje = "Tu solicitud del ${r.fechaVisible()} (${r.bloqueHorario}) fue autorizada.",
                                tipo = "RESERVA",
                                reservaId = r.id
                            )
                        )
                    }
                    agregarRespuestaBot(
                        texto = "✔ Se aprobaron ${pendientes.size} solicitud(es) pendiente(s) ($sincronizadas sincronizada(s) en vivo con Spring Boot) y se notificó a cada solicitante.",
                        accionRuta = Rutas.HOME_ADMIN,
                        accionTexto = "IR AL PANEL ADMIN"
                    )
                }

                is AccionChatInteractiva.AprobarUsuarioChat -> {
                    val usuario = deportesRepository.buscarUsuarioPorId(accion.usuarioId)
                    if (usuario != null) {
                        deportesRepository.actualizarUsuario(usuario.copy(estadoCuenta = "APROBADO"))
                        agregarRespuestaBot(
                            texto = "✔ Cuenta de «${usuario.nombre}» (${usuario.correo}) confirmada y habilitada para reservar.",
                            accionRuta = Rutas.USUARIOS_ADMIN,
                            accionTexto = "VER USUARIOS"
                        )
                    }
                }

                is AccionChatInteractiva.AprobarTodosUsuariosPendientesChat -> {
                    val pendientes = usuariosFlow.value.filter { it.estadoCuenta.equals("PENDIENTE", ignoreCase = true) }
                    pendientes.forEach { u ->
                        deportesRepository.actualizarUsuario(u.copy(estadoCuenta = "APROBADO"))
                    }
                    agregarRespuestaBot(
                        texto = "✔ Se confirmaron ${pendientes.size} cuenta(s) de usuario pendiente(s).",
                        accionRuta = Rutas.USUARIOS_ADMIN,
                        accionTexto = "VER DOTACIÓN"
                    )
                }

                is AccionChatInteractiva.CambiarMantencionCanchaChat -> {
                    val cancha = deportesRepository.obtenerCanchaPorId(accion.canchaId)
                    if (cancha != null) {
                        val actualizada = cancha.copy(
                            enMantencion = accion.activarMantencion,
                            motivoMantencion = if (accion.activarMantencion) accion.motivo else ""
                        )
                        val afectadas = deportesRepository.actualizarEstadoCancha(actualizada)
                        val textoResultado = if (accion.activarMantencion) {
                            "✔ «${cancha.nombre}» puesta en MANTENCIÓN (${accion.motivo}).\n• Reservas activas notificadas: ${afectadas.size}."
                        } else {
                            "✔ «${cancha.nombre}» HABILITADA nuevamente y disponible para reservas."
                        }
                        agregarRespuestaBot(
                            texto = textoResultado,
                            accionRuta = Rutas.INSTALACIONES_ADMIN,
                            accionTexto = "CONTROL DE RECINTOS"
                        )
                    }
                }

                is AccionChatInteractiva.SincronizarServidorChat -> {
                    val esAdmin = sesion.rol.equals("ADMIN", ignoreCase = true)
                    val filtroCorreo = if (esAdmin) null else sesion.correo.ifBlank { null }
                    val resultado = deportesRepository.sincronizarConSpringBoot(correo = filtroCorreo)
                    val usuariosSync = if (esAdmin) {
                        deportesRepository.sincronizarUsuariosDesdeServidor().getOrNull()
                    } else {
                        null
                    }
                    val servidorOk = deportesRepository.verificarSaludSpringBoot()
                    _uiState.update { it.copy(servidorEnLinea = servidorOk) }

                    val mensajeSync = resultado.getOrNull()?.mensaje ?: "Sincronización finalizada en modo Offline-First."
                    val extraUsuarios = usuariosSync?.let { "\n• Usuarios sincronizados: $it." } ?: ""
                    agregarRespuestaBot(
                        texto = "${if (servidorOk) "🟢" else "🟠"} $mensajeSync$extraUsuarios",
                        accionRuta = if (esAdmin) Rutas.SOLICITUDES_ADMIN else Rutas.MIS_RESERVAS,
                        accionTexto = if (esAdmin) "VER SOLICITUDES" else "VER MIS RESERVAS"
                    )
                }
            }
        }
    }

    private fun marcarAccionEjecutada(mensajeId: Long) {
        _uiState.update { actual ->
            actual.copy(
                mensajes = actual.mensajes.map {
                    if (it.id == mensajeId) it.copy(accionEjecutada = true) else it
                }
            )
        }
    }

    private fun agregarRespuestaBot(
        texto: String,
        accionRuta: String? = null,
        accionTexto: String? = null
    ) {
        val msg = MensajeChat(
            id = siguienteId(),
            texto = texto,
            esDelUsuario = false,
            accionRuta = accionRuta,
            accionTexto = accionTexto
        )
        _uiState.update { it.copy(mensajes = it.mensajes + msg) }
    }

    fun reiniciarChat() {
        val sesion = sesionFlow.value
        val esAdmin = sesion.rol.equals("ADMIN", ignoreCase = true)
        contextoConversacion = ContextoConversacion()
        val bienvenida = MotorChatbotReservas.generarBienvenida(
            esAdmin = esAdmin,
            nombreUsuario = sesion.nombre,
            tipoSolicitante = sesion.tipoSolicitante,
            canchas = canchasFlow.value,
            reservas = reservasFlow.value,
            usuarios = usuariosFlow.value,
            climaActual = _uiState.value.climaActual,
            servidorEnLinea = _uiState.value.servidorEnLinea
        ).copy(id = siguienteId())

        _uiState.update {
            it.copy(
                mensajes = listOf(bienvenida),
                sugerencias = MotorChatbotReservas.sugerenciasParaPerfil(esAdmin),
                escribiendo = false
            )
        }
        actualizarTelemetriaEnSegundoPlano()
    }

    private fun siguienteId(): Long {
        contadorId += 1
        return System.currentTimeMillis() + contadorId
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as DeportesApplication
                ChatbotViewModel(
                    appContext = app.applicationContext,
                    deportesRepository = app.deportesRepository,
                    preferenciasRepository = app.preferenciasRepository
                )
            }
        }
    }
}
