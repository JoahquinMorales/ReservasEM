package cl.duoc.reservasem.repository

import cl.duoc.reservasem.data.AppDao
import cl.duoc.reservasem.data.DatosDemostracion
import cl.duoc.reservasem.model.CanchaModel
import cl.duoc.reservasem.model.EquipoModel
import cl.duoc.reservasem.model.EventoModel
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.model.ListaEsperaModel
import cl.duoc.reservasem.model.NotificacionModel
import cl.duoc.reservasem.model.PartidoTorneoModel
import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.model.UsuarioModel
import kotlinx.coroutines.flow.Flow
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

class DeportesRepository(private val appDao: AppDao) {

    val todasLasCanchas: Flow<List<CanchaModel>> = appDao.obtenerTodasLasCanchas()
    val todasLasReservas: Flow<List<ReservaModel>> = appDao.obtenerTodasLasReservas()
    val todosLosUsuarios: Flow<List<UsuarioModel>> = appDao.obtenerTodosLosUsuarios()
    val todosLosEventos: Flow<List<EventoModel>> = appDao.obtenerTodosLosEventos()
    val todosLosEquipos: Flow<List<EquipoModel>> = appDao.obtenerTodosLosEquipos()
    val todaLaListaEspera: Flow<List<ListaEsperaModel>> = appDao.obtenerTodaLaListaEspera()
    val todasLasNotificaciones: Flow<List<NotificacionModel>> = appDao.obtenerTodasLasNotificaciones()
    val todosLosPartidos: Flow<List<PartidoTorneoModel>> = appDao.obtenerTodosLosPartidos()

    suspend fun poblarBaseDatosInicialSiVacia() {
        if (appDao.contarUsuarios() == 0) {
            appDao.insertarUsuariosIniciales(DatosDemostracion.usuariosIniciales)
        }
        if (appDao.contarCanchas() == 0) {
            appDao.insertarCanchas(DatosDemostracion.canchasOficiales)
        }
        if (appDao.contarReservas() == 0) {
            appDao.insertarReservasIniciales(DatosDemostracion.reservasIniciales)
        }
        if (appDao.contarEventos() == 0) {
            appDao.insertarEventosIniciales(DatosDemostracion.eventosIniciales)
            appDao.insertarEquiposIniciales(DatosDemostracion.equiposIniciales)
        }
        if (appDao.contarPartidos() == 0) {
            appDao.insertarPartidosIniciales(DatosDemostracion.partidosIniciales)
        }
        if (appDao.contarNotificaciones() == 0) {
            appDao.insertarNotificacionesIniciales(DatosDemostracion.notificacionesIniciales)
        }
    }

    // ================= USUARIOS Y AUTENTICACIÓN =================
    suspend fun autenticarUsuario(correo: String, contrasena: String): UsuarioModel? {
        return appDao.validarLogin(correo.trim(), contrasena)
    }

    suspend fun buscarUsuarioPorCorreo(correo: String): UsuarioModel? {
        return appDao.buscarUsuarioPorCorreo(correo.trim())
    }

    suspend fun buscarUsuarioPorId(id: Int): UsuarioModel? {
        return appDao.buscarUsuarioPorId(id)
    }

    suspend fun registrarUsuario(usuario: UsuarioModel): Result<UsuarioModel> {
        return try {
            val existente = appDao.buscarUsuarioPorCorreo(usuario.correo.trim())
            if (existente != null) {
                Result.failure(IllegalArgumentException("El correo ya se encuentra registrado en el sistema."))
            } else {
                val idGenerado = appDao.insertarUsuario(usuario.copy(correo = usuario.correo.trim()))
                Result.success(usuario.copy(id = idGenerado.toInt()))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun autenticarORegistrarConGoogle(
        correo: String,
        nombre: String,
        rolSolicitado: String
    ): UsuarioModel {
        val correoLimpio = correo.trim().lowercase()
        val existente = appDao.buscarUsuarioPorCorreo(correoLimpio)
        if (existente != null) {
            return existente
        }
        val nuevoUsuario = UsuarioModel(
            correo = correoLimpio,
            contrasena = "google_oauth_login",
            nombre = nombre.ifBlank { correoLimpio.substringBefore("@") },
            rol = rolSolicitado,
            tipoSolicitante = if (rolSolicitado == "ADMIN") "Oficial Escuela Militar" else "Cadete Escuela Militar"
        )
        val id = appDao.insertarUsuario(nuevoUsuario)
        return nuevoUsuario.copy(id = id.toInt())
    }

    suspend fun actualizarUsuario(usuario: UsuarioModel) {
        appDao.actualizarUsuario(usuario)
    }

    suspend fun eliminarUsuario(idUsuario: Int) {
        appDao.eliminarUsuarioPorId(idUsuario)
    }

    // ================= CANCHAS =================
    suspend fun obtenerCanchaPorId(canchaId: Int): CanchaModel? {
        return appDao.obtenerCanchaPorId(canchaId)
    }

    suspend fun actualizarEstadoCancha(cancha: CanchaModel): List<ReservaModel> {
        appDao.actualizarCancha(cancha)
        if (cancha.enMantencion) {
            val afectadas = appDao.obtenerReservasActivasDeCancha(cancha.id)
            afectadas.forEach { r ->
                appDao.insertarNotificacion(
                    NotificacionModel(
                        correoDestino = r.correoUsuario,
                        titulo = "Recinto en Mantención • ${cancha.nombre}",
                        mensaje = "Tu reserva del ${r.fechaVisible()} (${r.bloqueHorario}) puede verse afectada. Motivo: ${cancha.motivoMantencion.ifBlank { "Mantención programada" }}.",
                        tipo = "MANTENCION",
                        fechaHora = Horarios.ahoraFormateado(),
                        reservaId = r.id
                    )
                )
            }
            return afectadas
        }
        return emptyList()
    }

    // ================= RESERVAS =================
    fun obtenerReservasDeUsuario(correo: String): Flow<List<ReservaModel>> {
        return appDao.obtenerReservasPorUsuario(correo)
    }

    suspend fun obtenerReservaPorId(reservaId: Int): ReservaModel? {
        return appDao.obtenerReservaPorId(reservaId)
    }

    suspend fun buscarReservaPorCodigoPase(codigoEntrada: String): ReservaModel? {
        val limpio = codigoEntrada.trim().uppercase()
        if (limpio.isBlank()) return null

        val directa = appDao.obtenerReservaPorCodigoPase(limpio)
        if (directa != null) return directa

        // Permite validar también por número de folio o código EM-PASE-001-XXXX
        val regexId = Regex("EM-PASE-0*(\\d+)(?:-\\d+)?")
        val idExtraido = regexId.find(limpio)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: limpio.toIntOrNull()
        if (idExtraido != null) {
            return appDao.obtenerReservaPorId(idExtraido)
        }
        return null
    }

    suspend fun crearReservaValidada(reserva: ReservaModel): Result<ReservaModel> {
        val cancha = appDao.obtenerCanchaPorId(reserva.canchaId)
        if (cancha != null && cancha.enMantencion) {
            return Result.failure(
                IllegalStateException("El recinto '${cancha.nombre}' está en mantención: ${cancha.motivoMantencion}")
            )
        }
        if (cancha != null && reserva.cantidadAsistentes > cancha.capacidad) {
            return Result.failure(
                IllegalArgumentException("La cantidad de asistentes (${reserva.cantidadAsistentes}) supera el aforo máximo (${cancha.capacidad}).")
            )
        }
        val fechaEfectiva = reserva.fecha.ifBlank { Horarios.proximaFechaParaDia(reserva.diaSemana) }
        val choques = appDao.contarReservasEnBloque(
            canchaId = reserva.canchaId,
            fecha = fechaEfectiva,
            dia = reserva.diaSemana,
            bloque = reserva.bloqueHorario
        )
        if (choques > 0) {
            return Result.failure(
                IllegalStateException("El bloque ${reserva.bloqueHorario} del ${Horarios.formatearFechaCorta(fechaEfectiva)} ya está reservado.")
            )
        }
        val reservaConFecha = reserva.copy(fecha = fechaEfectiva)
        val idGenerado = appDao.insertarReserva(reservaConFecha).toInt()
        val conId = reservaConFecha.copy(id = idGenerado)
        val codigoFinal = conId.codigoPaseEfectivo()
        val finalGuardada = conId.copy(codigoPase = codigoFinal)
        appDao.actualizarReserva(finalGuardada)
        return Result.success(finalGuardada)
    }

    suspend fun crearReservasRecurrentes(
        reservaBase: ReservaModel,
        semanas: Int
    ): Result<List<ReservaModel>> {
        if (semanas <= 1) {
            return crearReservaValidada(reservaBase).map { listOf(it) }
        }
        val serieId = "REC-${UUID.randomUUID().toString().take(6).uppercase()}"
        val fechaInicial = reservaBase.fecha.ifBlank { Horarios.proximaFechaParaDia(reservaBase.diaSemana) }
        val creadas = mutableListOf<ReservaModel>()
        var ultimoError: Throwable? = null

        for (i in 0 until semanas) {
            val fechaSemana = Horarios.sumarSemanas(fechaInicial, i)
            val intento = reservaBase.copy(
                fecha = fechaSemana,
                esRecurrente = true,
                serieRecurrenciaId = serieId
            )
            val res = crearReservaValidada(intento)
            res.onSuccess { creadas.add(it) }
                .onFailure { ultimoError = it }
        }

        return if (creadas.isNotEmpty()) {
            Result.success(creadas)
        } else {
            Result.failure(ultimoError ?: IllegalStateException("No se pudo crear ninguna reserva en la serie."))
        }
    }

    suspend fun reprogramarReservaValidada(reserva: ReservaModel): Result<ReservaModel> {
        val fechaEfectiva = reserva.fecha.ifBlank { Horarios.proximaFechaParaDia(reserva.diaSemana) }
        val choques = appDao.contarReservasEnBloqueExcluyendo(
            canchaId = reserva.canchaId,
            excluirId = reserva.id,
            fecha = fechaEfectiva,
            dia = reserva.diaSemana,
            bloque = reserva.bloqueHorario
        )
        if (choques > 0) {
            return Result.failure(
                IllegalStateException("El bloque ${reserva.bloqueHorario} del ${Horarios.formatearFechaCorta(fechaEfectiva)} ya está ocupado.")
            )
        }
        val actualizada = reserva.copy(fecha = fechaEfectiva)
        appDao.actualizarReserva(actualizada)
        return Result.success(actualizada)
    }

    suspend fun actualizarReserva(reserva: ReservaModel) {
        appDao.actualizarReserva(reserva)
    }

    suspend fun registrarCheckIn(reserva: ReservaModel): ReservaModel {
        val horaActual = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        val actualizada = reserva.copy(
            estado = "APROBADA",
            estadoAsistencia = "ASISTIO",
            horaCheckIn = horaActual
        )
        appDao.actualizarReserva(actualizada)
        return actualizada
    }

    suspend fun marcarNoShow(reserva: ReservaModel): ReservaModel {
        val actualizada = reserva.copy(estadoAsistencia = "NO_SHOW")
        appDao.actualizarReserva(actualizada)
        return actualizada
    }

    suspend fun alternarImplementosDevueltos(reserva: ReservaModel): ReservaModel {
        val actualizada = reserva.copy(implementosDevueltos = !reserva.implementosDevueltos)
        appDao.actualizarReserva(actualizada)
        return actualizada
    }

    suspend fun eliminarReserva(reserva: ReservaModel): List<ListaEsperaModel> {
        appDao.eliminarReserva(reserva)
        return notificarListaEsperaPorBloqueLiberado(
            canchaId = reserva.canchaId,
            nombreCancha = reserva.nombreCancha,
            fecha = reserva.fecha,
            diaSemana = reserva.diaSemana,
            bloqueHorario = reserva.bloqueHorario
        )
    }

    // ================= LISTA DE ESPERA =================
    suspend fun unirseAListaEspera(item: ListaEsperaModel): Long {
        val conFecha = item.copy(fechaRegistro = Horarios.ahoraFormateado())
        return appDao.insertarListaEspera(conFecha)
    }

    suspend fun eliminarDeListaEspera(item: ListaEsperaModel) {
        appDao.eliminarListaEspera(item)
    }

    suspend fun notificarListaEsperaPorBloqueLiberado(
        canchaId: Int,
        nombreCancha: String,
        fecha: String,
        diaSemana: String,
        bloqueHorario: String
    ): List<ListaEsperaModel> {
        val esperando = appDao.obtenerEsperandoParaBloque(canchaId, fecha, diaSemana, bloqueHorario)
        esperando.forEach { persona ->
            appDao.actualizarListaEspera(persona.copy(estado = "NOTIFICADO"))
            appDao.insertarNotificacion(
                NotificacionModel(
                    correoDestino = persona.correoUsuario,
                    titulo = "¡Cupo Liberado! • $nombreCancha",
                    mensaje = "Se liberó el bloque $bloqueHorario del ${Horarios.formatearFechaCorta(fecha.ifBlank { diaSemana })}. Reserva ahora antes de que se ocupe.",
                    tipo = "LISTA_ESPERA",
                    fechaHora = Horarios.ahoraFormateado()
                )
            )
        }
        return esperando
    }

    // ================= NOTIFICACIONES =================
    suspend fun registrarNotificacion(notificacion: NotificacionModel) {
        appDao.insertarNotificacion(
            notificacion.copy(fechaHora = notificacion.fechaHora.ifBlank { Horarios.ahoraFormateado() })
        )
    }

    suspend fun marcarNotificacionLeida(id: Int) {
        appDao.marcarNotificacionLeida(id)
    }

    suspend fun marcarTodasNotificacionesLeidas() {
        appDao.marcarTodasNotificacionesLeidas()
    }

    // ================= EVENTOS, EQUIPOS Y PARTIDOS =================
    suspend fun crearEventoConBloqueo(evento: EventoModel, bloquearRecinto: Boolean) {
        val idEvento = appDao.insertarEvento(evento).toInt()
        if (bloquearRecinto && evento.canchaId > 0 && evento.bloqueHorario.isNotBlank()) {
            val fechaIso = evento.fechaIso.ifBlank { Horarios.fechaHoyHabilIso() }
            val fechaParsed = Horarios.parsearFechaIso(fechaIso)
            val diaSemana = if (fechaParsed != null) Horarios.diaSemanaDeFecha(fechaParsed) else "Viernes"
            val choques = appDao.contarReservasEnBloque(
                canchaId = evento.canchaId,
                fecha = fechaIso,
                dia = diaSemana,
                bloque = evento.bloqueHorario
            )
            if (choques == 0) {
                val reservaTorneo = ReservaModel(
                    canchaId = evento.canchaId,
                    nombreCancha = evento.recinto,
                    correoUsuario = "admin@escuelamilitar.cl",
                    nombreSolicitante = evento.organizador,
                    tipoSolicitante = "Comisión Organizadora de Torneo Oficial",
                    diaSemana = diaSemana,
                    bloqueHorario = evento.bloqueHorario,
                    motivoActividad = "TORNEO OFICIAL: ${evento.titulo}",
                    estado = "APROBADA",
                    tieneCredencial = true,
                    fecha = fechaIso,
                    cantidadAsistentes = 30
                )
                val idRes = appDao.insertarReserva(reservaTorneo).toInt()
                val finalRes = reservaTorneo.copy(id = idRes)
                appDao.actualizarReserva(finalRes.copy(codigoPase = finalRes.codigoPaseEfectivo()))
            }
        }
        appDao.insertarNotificacion(
            NotificacionModel(
                correoDestino = "TODOS",
                titulo = "Nuevo Torneo • ${evento.titulo}",
                mensaje = "Disciplina: ${evento.disciplina} en ${evento.recinto} (${evento.fecha}). Inscripciones abiertas.",
                tipo = "TORNEO",
                fechaHora = Horarios.ahoraFormateado(),
                reservaId = idEvento
            )
        )
    }

    suspend fun crearEvento(evento: EventoModel) {
        crearEventoConBloqueo(evento, bloquearRecinto = false)
    }

    suspend fun crearEquipo(equipo: EquipoModel) {
        appDao.insertarEquipo(equipo)
    }

    suspend fun crearPartido(partido: PartidoTorneoModel) {
        appDao.insertarPartido(partido)
    }

    suspend fun actualizarPartido(partido: PartidoTorneoModel) {
        appDao.actualizarPartido(partido)
    }
}
