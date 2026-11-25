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
import cl.duoc.reservasem.notifications.NotificadorReservas
import cl.duoc.reservasem.repository.DeportesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ResultadoEscaneoQr(
    val codigoLeido: String,
    val reserva: ReservaModel?,
    val mensajeEstado: String
)

class AdminViewModel(
    private val appContext: Context,
    private val deportesRepository: DeportesRepository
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

    private val _resultadoEscaneoQr = MutableStateFlow<ResultadoEscaneoQr?>(null)
    val resultadoEscaneoQr: StateFlow<ResultadoEscaneoQr?> = _resultadoEscaneoQr.asStateFlow()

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
            deportesRepository.actualizarReserva(aprobada)
            NotificadorReservas.programarRecordatorioReserva(appContext, aprobada)
            val titulo = "Reserva Aprobada • ${reserva.nombreCancha}"
            val mensaje = "Tu solicitud del ${reserva.fechaVisible()} (${reserva.bloqueHorario}) fue autorizada. Presenta tu Pase QR en guardia."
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
            val rechazada = reserva.copy(
                estado = "RECHAZADA",
                motivoRechazo = motivoFinal
            )
            deportesRepository.actualizarReserva(rechazada)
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

    // ================= ESCÁNER QR / GUARDIA / CHECK-IN / IMPLEMENTOS =================
    fun validarCodigoQr(codigo: String) {
        val limpio = codigo.trim()
        if (limpio.isBlank()) return
        viewModelScope.launch {
            val encontrada = deportesRepository.buscarReservaPorCodigoPase(limpio)
            _resultadoEscaneoQr.value = if (encontrada != null) {
                val msg = when {
                    encontrada.estado == "RECHAZADA" -> "ACCESO DENEGADO: Esta reserva fue rechazada."
                    encontrada.estadoAsistencia == "ASISTIO" -> "CHECK-IN YA REGISTRADO a las ${encontrada.horaCheckIn} hrs."
                    encontrada.estado == "APROBADA" -> "ACCESO HABILITADO • Pase válido para ${encontrada.cantidadAsistentes} personas."
                    else -> "PASE PROVISORIO (PENDIENTE V°B°) • Requiere aprobación de mando."
                }
                ResultadoEscaneoQr(limpio, encontrada, msg)
            } else {
                ResultadoEscaneoQr(
                    codigoLeido = limpio,
                    reserva = null,
                    mensajeEstado = "Código no encontrado en la base de datos de reservas."
                )
            }
        }
    }

    fun limpiarEscaneoQr() {
        _resultadoEscaneoQr.value = null
    }

    fun registrarCheckIn(reserva: ReservaModel) {
        viewModelScope.launch {
            val actualizada = deportesRepository.registrarCheckIn(reserva)
            _resultadoEscaneoQr.value = ResultadoEscaneoQr(
                codigoLeido = actualizada.codigoPaseEfectivo(),
                reserva = actualizada,
                mensajeEstado = "✔ CHECK-IN CONFIRMADO a las ${actualizada.horaCheckIn} hrs."
            )
        }
    }

    fun marcarNoShow(reserva: ReservaModel) {
        viewModelScope.launch {
            val actualizada = deportesRepository.marcarNoShow(reserva)
            if (_resultadoEscaneoQr.value?.reserva?.id == reserva.id) {
                _resultadoEscaneoQr.value = ResultadoEscaneoQr(
                    codigoLeido = actualizada.codigoPaseEfectivo(),
                    reserva = actualizada,
                    mensajeEstado = "Marcado como NO-SHOW (inasistencia registrada)."
                )
            }
        }
    }

    fun alternarImplementosDevueltos(reserva: ReservaModel) {
        viewModelScope.launch {
            val actualizada = deportesRepository.alternarImplementosDevueltos(reserva)
            if (_resultadoEscaneoQr.value?.reserva?.id == reserva.id) {
                _resultadoEscaneoQr.update { it?.copy(reserva = actualizada) }
            }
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
                    deportesRepository = app.deportesRepository
                )
            }
        }
    }
}
