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
    val escribiendo: Boolean = false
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

    init {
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

                if (clavePerfil != clavePerfilInicializado && (canchas.isNotEmpty() || _uiState.value.mensajes.isEmpty())) {
                    clavePerfilInicializado = clavePerfil
                    val bienvenida = MotorChatbotReservas.generarBienvenida(
                        esAdmin = esAdmin,
                        nombreUsuario = sesion.nombre,
                        tipoSolicitante = sesion.tipoSolicitante,
                        canchas = canchas,
                        reservas = reservas,
                        usuarios = usuarios
                    ).copy(id = siguienteId())

                    _uiState.value = ChatbotUiState(
                        mensajes = listOf(bienvenida),
                        sugerencias = MotorChatbotReservas.sugerenciasParaPerfil(esAdmin),
                        esAdmin = esAdmin,
                        nombreUsuario = sesion.nombre,
                        tipoSolicitante = sesion.tipoSolicitante,
                        escribiendo = false
                    )
                } else if (_uiState.value.mensajes.size == 1 && canchas.isNotEmpty()) {
                    val bienvenidaActualizada = MotorChatbotReservas.generarBienvenida(
                        esAdmin = esAdmin,
                        nombreUsuario = sesion.nombre,
                        tipoSolicitante = sesion.tipoSolicitante,
                        canchas = canchas,
                        reservas = reservas,
                        usuarios = usuarios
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
            delay(200)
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
                usuarios = usuariosFlow.value
            )

            val mensajeBot = MensajeChat(
                id = siguienteId(),
                texto = respuesta.texto,
                esDelUsuario = false,
                accionRuta = respuesta.accionRuta,
                accionTexto = respuesta.accionTexto,
                accionInteractiva = respuesta.accionInteractiva
            )

            _uiState.update { actual ->
                actual.copy(
                    mensajes = actual.mensajes + mensajeBot,
                    escribiendo = false
                )
            }
        }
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
                            cantidadAsistentes = 10
                        )
                    )
                    res.fold(
                        onSuccess = { creada ->
                            if (sesion.notificacionesActivas) {
                                NotificadorReservas.programarRecordatorioReserva(appContext, creada)
                                NotificadorReservas.mostrarNotificacion(
                                    appContext,
                                    "Reserva creada vía Asistente",
                                    "${creada.nombreCancha} • ${creada.fechaVisible()} (${creada.bloqueHorario})",
                                    6000 + creada.id
                                )
                            }
                            agregarRespuestaBot(
                                texto = "¡Listo! Reservé ${creada.nombreCancha} para el ${creada.fechaVisible()} (${creada.bloqueHorario}).\nFolio Pase QR: ${creada.codigoPase}",
                                accionRuta = Rutas.detalleReserva(creada.id),
                                accionTexto = "VER MI PASE QR"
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
                        texto = "¡Te anoté en la Lista de Espera para ${accion.nombreCancha} (${Horarios.formatearFechaCorta(accion.fechaIso)} • ${accion.bloqueHorario})! Te avisaremos si se libera.",
                        accionRuta = Rutas.MIS_RESERVAS,
                        accionTexto = "VER MIS RESERVAS"
                    )
                }

                is AccionChatInteractiva.AprobarReservaChat -> {
                    val reserva = deportesRepository.obtenerReservaPorId(accion.reservaId)
                    if (reserva != null) {
                        val aprobada = reserva.copy(estado = "APROBADA", motivoRechazo = "")
                        deportesRepository.actualizarReserva(aprobada)
                        deportesRepository.registrarNotificacion(
                            NotificacionModel(
                                correoDestino = reserva.correoUsuario,
                                titulo = "Reserva Aprobada • ${reserva.nombreCancha}",
                                mensaje = "Tu solicitud del ${reserva.fechaVisible()} (${reserva.bloqueHorario}) fue autorizada.",
                                tipo = "RESERVA",
                                reservaId = reserva.id
                            )
                        )
                        agregarRespuestaBot(
                            texto = "✔ Reserva #${reserva.id} (${reserva.nombreCancha}) aprobada y notificada al solicitante.",
                            accionRuta = Rutas.SOLICITUDES_ADMIN,
                            accionTexto = "VER SOLICITUDES"
                        )
                    }
                }

                is AccionChatInteractiva.AprobarTodasPendientesChat -> {
                    val pendientes = reservasFlow.value.filter { it.estado == "PENDIENTE" }
                    pendientes.forEach { r ->
                        val aprobada = r.copy(estado = "APROBADA", motivoRechazo = "")
                        deportesRepository.actualizarReserva(aprobada)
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
                        texto = "✔ Se aprobaron ${pendientes.size} solicitud(es) pendiente(s) y se enviaron los avisos correspondientes.",
                        accionRuta = Rutas.HOME_ADMIN,
                        accionTexto = "IR AL PANEL ADMIN"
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
        val bienvenida = MotorChatbotReservas.generarBienvenida(
            esAdmin = esAdmin,
            nombreUsuario = sesion.nombre,
            tipoSolicitante = sesion.tipoSolicitante,
            canchas = canchasFlow.value,
            reservas = reservasFlow.value,
            usuarios = usuariosFlow.value
        ).copy(id = siguienteId())

        _uiState.update {
            it.copy(
                mensajes = listOf(bienvenida),
                sugerencias = MotorChatbotReservas.sugerenciasParaPerfil(esAdmin),
                escribiendo = false
            )
        }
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
