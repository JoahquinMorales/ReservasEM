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
import cl.duoc.reservasem.network.RetrofitCliente
import cl.duoc.reservasem.network.SpringBootApiServicio

class DeportesRepository(
    private val appDao: AppDao,
    private val apiServicio: SpringBootApiServicio = RetrofitCliente.springBootService
) {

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

    // ================= USUARIOS Y AUTENTICACIÓN (BACKEND + RESPALDO OFFLINE ROOM) =================
    data class ResultadoRegistroUsuario(
        val usuario: UsuarioModel,
        val guardadoEnServidor: Boolean,
        val mensaje: String
    )

    suspend fun autenticarUsuario(correo: String, contrasena: String): UsuarioModel? {
        return appDao.validarLogin(correo.trim(), contrasena)
    }

    suspend fun buscarUsuarioPorCorreo(correo: String): UsuarioModel? {
        return appDao.buscarUsuarioPorCorreo(correo.trim())
    }

    suspend fun buscarUsuarioPorId(id: Int): UsuarioModel? {
        return appDao.buscarUsuarioPorId(id)
    }

    private fun extraerMensajeErrorServidor(rawBody: String?, fallback: String): String {
        if (rawBody.isNullOrBlank()) return fallback
        return runCatching {
            org.json.JSONObject(rawBody).optString("error").ifBlank { fallback }
        }.getOrDefault(fallback)
    }

    private suspend fun upsertUsuarioLocalDesdeServidor(
        dto: cl.duoc.reservasem.network.UsuarioDto,
        contrasenaLocal: String? = null
    ): UsuarioModel {
        val correoLimpio = dto.correo.trim().lowercase()
        val existente = appDao.buscarUsuarioPorCorreo(correoLimpio)
        return if (existente != null) {
            val actualizado = existente.copy(
                correo = correoLimpio,
                contrasena = contrasenaLocal ?: existente.contrasena,
                nombre = dto.nombre.ifBlank { existente.nombre },
                rol = dto.rol.ifBlank { existente.rol },
                tipoSolicitante = dto.tipoSolicitante.ifBlank { existente.tipoSolicitante },
                estadoCuenta = dto.estadoCuenta.ifBlank { existente.estadoCuenta }
            )
            appDao.actualizarUsuario(actualizado)
            actualizado
        } else {
            val nuevo = UsuarioModel(
                correo = correoLimpio,
                contrasena = contrasenaLocal ?: "backend_sync_user",
                nombre = dto.nombre.ifBlank { correoLimpio.substringBefore("@") },
                rol = dto.rol.ifBlank { "USUARIO" },
                tipoSolicitante = dto.tipoSolicitante.ifBlank { "Cadete Escuela Militar" },
                estadoCuenta = dto.estadoCuenta.ifBlank { "APROBADO" }
            )
            val idNuevo = appDao.insertarUsuario(nuevo).toInt()
            nuevo.copy(id = idNuevo)
        }
    }

    /**
     * Registra una nueva cuenta en el backend central (POST /api/v1/auth/register) con respaldo en Room.
     * - Si el servidor responde 409/400, devuelve error claro sin duplicar localmente.
     * - Si no hay conexión, guarda respaldo local en Room (Offline-First).
     */
    suspend fun registrarUsuarioConBackend(usuario: UsuarioModel): Result<ResultadoRegistroUsuario> {
        val correoLimpio = usuario.correo.trim().lowercase()
        val solicitud = cl.duoc.reservasem.network.RegisterRequestDto(
            correo = correoLimpio,
            contrasena = usuario.contrasena,
            nombre = usuario.nombre.trim(),
            rol = usuario.rol.trim().uppercase().ifBlank { "USUARIO" },
            tipoSolicitante = usuario.tipoSolicitante.trim().ifBlank { "Cadete Escuela Militar" }
        )

        val intentoServidor = runCatching {
            apiServicio.registrar(solicitud)
        }

        intentoServidor.onSuccess { respuesta ->
            when {
                respuesta.isSuccessful && respuesta.body() != null -> {
                    val body = respuesta.body()!!
                    val guardadoLocal = upsertUsuarioLocalDesdeServidor(
                        dto = body.usuario,
                        contrasenaLocal = usuario.contrasena
                    )
                    return Result.success(
                        ResultadoRegistroUsuario(
                            usuario = guardadoLocal,
                            guardadoEnServidor = true,
                            mensaje = body.mensaje.ifBlank { "Cuenta creada y sincronizada en el servidor central." }
                        )
                    )
                }
                respuesta.code() == 409 -> {
                    val msg = extraerMensajeErrorServidor(
                        respuesta.errorBody()?.string(),
                        "El correo '$correoLimpio' ya se encuentra registrado en el servidor."
                    )
                    return Result.failure(IllegalArgumentException(msg))
                }
                respuesta.code() in 400..499 -> {
                    val msg = extraerMensajeErrorServidor(
                        respuesta.errorBody()?.string(),
                        "Datos de registro inválidos (HTTP ${respuesta.code()})."
                    )
                    return Result.failure(IllegalArgumentException(msg))
                }
                else -> {
                    // Error 5xx del servidor -> caer a respaldo offline
                }
            }
        }

        // Respaldo Offline-First en Room si el servidor no responde
        return registrarUsuario(usuario.copy(correo = correoLimpio)).map { local ->
            ResultadoRegistroUsuario(
                usuario = local,
                guardadoEnServidor = false,
                mensaje = "Sin conexión al servidor. Cuenta creada localmente en modo Offline-First."
            )
        }
    }

    /**
     * Autentica contra el backend central (POST /api/v1/auth/login) para que cuentas creadas
     * en otro dispositivo puedan iniciar sesión inmediatamente, con respaldo Offline-First en Room.
     */
    suspend fun autenticarUsuarioConBackend(correo: String, contrasena: String): Result<UsuarioModel> {
        val correoLimpio = correo.trim().lowercase()
        val intentoServidor = runCatching {
            apiServicio.autenticar(
                cl.duoc.reservasem.network.LoginRequestDto(
                    correo = correoLimpio,
                    contrasena = contrasena
                )
            )
        }

        intentoServidor.onSuccess { respuesta ->
            when {
                respuesta.isSuccessful && respuesta.body() != null -> {
                    val usuarioLocal = upsertUsuarioLocalDesdeServidor(
                        dto = respuesta.body()!!.usuario,
                        contrasenaLocal = contrasena
                    )
                    return Result.success(usuarioLocal)
                }
                respuesta.code() == 401 -> {
                    val msg = extraerMensajeErrorServidor(
                        respuesta.errorBody()?.string(),
                        "Credenciales inválidas para $correoLimpio."
                    )
                    return Result.failure(IllegalArgumentException(msg))
                }
                respuesta.code() == 403 -> {
                    val msg = extraerMensajeErrorServidor(
                        respuesta.errorBody()?.string(),
                        "Acceso denegado para la cuenta $correoLimpio."
                    )
                    return Result.failure(SecurityException(msg))
                }
                else -> {
                    // Error 5xx -> intentar respaldo offline local
                }
            }
        }

        // Respaldo Offline-First en Room cuando el servidor está desconectado
        val usuarioLocalPorCorreo = appDao.buscarUsuarioPorCorreo(correoLimpio)
            ?: return Result.failure(
                NoSuchElementException("Sin conexión al servidor y la cuenta '$correoLimpio' no existe en respaldo local.")
            )

        val autenticadoLocal = appDao.validarLogin(correoLimpio, contrasena)
            ?: return Result.failure(
                IllegalArgumentException("Contraseña incorrecta para $correoLimpio (modo Offline).")
            )

        if (autenticadoLocal.estadoCuenta.equals("PENDIENTE", ignoreCase = true)) {
            return Result.failure(
                SecurityException("Su cuenta ($correoLimpio) se encuentra PENDIENTE de confirmación.")
            )
        }
        if (autenticadoLocal.estadoCuenta.equals("RECHAZADO", ignoreCase = true)) {
            return Result.failure(
                SecurityException("El acceso de la cuenta ($correoLimpio) fue denegado por Jefatura de Deportes.")
            )
        }
        return Result.success(autenticadoLocal)
    }

    /**
     * Recupera / restablece la contraseña contra el microservicio (POST /api/v1/auth/recuperar)
     * y actualiza el respaldo local en Room (Offline-First).
     */
    suspend fun recuperarContrasenaConBackend(correo: String, nuevaContrasena: String): Result<String> {
        val correoLimpio = correo.trim().lowercase()
        val intentoServidor = runCatching {
            apiServicio.recuperarContrasena(
                cl.duoc.reservasem.network.RecuperarContrasenaRequestDto(
                    correo = correoLimpio,
                    nuevaContrasena = nuevaContrasena
                )
            )
        }

        intentoServidor.onSuccess { respuesta ->
            when {
                respuesta.isSuccessful -> {
                    val existente = appDao.buscarUsuarioPorCorreo(correoLimpio)
                    if (existente != null) {
                        appDao.actualizarUsuario(existente.copy(contrasena = nuevaContrasena))
                    } else {
                        respuesta.body()?.usuario?.let { dto ->
                            upsertUsuarioLocalDesdeServidor(dto, contrasenaLocal = nuevaContrasena)
                        }
                    }
                    val mensaje = respuesta.body()?.mensaje
                        ?: "Contraseña restablecida y sincronizada con el servidor central."
                    return Result.success(mensaje)
                }
                respuesta.code() == 404 -> {
                    val msg = extraerMensajeErrorServidor(
                        respuesta.errorBody()?.string(),
                        "No existe una cuenta registrada con el correo $correoLimpio."
                    )
                    return Result.failure(NoSuchElementException(msg))
                }
                respuesta.code() in 400..499 -> {
                    val msg = extraerMensajeErrorServidor(
                        respuesta.errorBody()?.string(),
                        "No se pudo restablecer la contraseña (HTTP ${respuesta.code()})."
                    )
                    return Result.failure(IllegalArgumentException(msg))
                }
            }
        }

        // Respaldo Offline-First en Room
        val existenteLocal = appDao.buscarUsuarioPorCorreo(correoLimpio)
            ?: return Result.failure(
                NoSuchElementException("No se encontró ninguna cuenta local ni remota con el correo $correoLimpio.")
            )
        if (existenteLocal.estadoCuenta.equals("RECHAZADO", ignoreCase = true)) {
            return Result.failure(SecurityException("La cuenta se encuentra rechazada por Jefatura de Deportes."))
        }
        appDao.actualizarUsuario(existenteLocal.copy(contrasena = nuevaContrasena))
        return Result.success("Contraseña restablecida localmente en modo Offline-First.")
    }

    /**
     * Actualiza los datos del perfil (nombre, estamento y contraseña opcional) en el microservicio
     * (PUT /api/v1/auth/perfil) y en Room local.
     */
    suspend fun actualizarPerfilConBackend(
        correo: String,
        nuevoNombre: String,
        nuevoTipoSolicitante: String,
        nuevaContrasena: String? = null
    ): Result<UsuarioModel> {
        val correoLimpio = correo.trim().lowercase()
        val claveOpcional = nuevaContrasena?.trim()?.takeIf { it.isNotBlank() }

        val intentoServidor = runCatching {
            apiServicio.actualizarPerfil(
                cl.duoc.reservasem.network.ActualizarPerfilRequestDto(
                    correo = correoLimpio,
                    nombre = nuevoNombre.trim(),
                    tipoSolicitante = nuevoTipoSolicitante.trim(),
                    nuevaContrasena = claveOpcional
                )
            )
        }

        intentoServidor.onSuccess { respuesta ->
            when {
                respuesta.isSuccessful && respuesta.body() != null -> {
                    val actualizado = upsertUsuarioLocalDesdeServidor(
                        dto = respuesta.body()!!,
                        contrasenaLocal = claveOpcional
                    )
                    return Result.success(actualizado)
                }
                respuesta.code() in 400..499 -> {
                    val msg = extraerMensajeErrorServidor(
                        respuesta.errorBody()?.string(),
                        "No se pudo actualizar el perfil (HTTP ${respuesta.code()})."
                    )
                    return Result.failure(IllegalArgumentException(msg))
                }
            }
        }

        // Respaldo Offline-First en Room
        val existenteLocal = appDao.buscarUsuarioPorCorreo(correoLimpio)
            ?: return Result.failure(
                NoSuchElementException("No se encontró el usuario $correoLimpio para actualizar perfil.")
            )
        val actualizadoLocal = existenteLocal.copy(
            nombre = nuevoNombre.trim(),
            tipoSolicitante = nuevoTipoSolicitante.trim(),
            contrasena = claveOpcional ?: existenteLocal.contrasena
        )
        appDao.actualizarUsuario(actualizadoLocal)
        return Result.success(actualizadoLocal)
    }

    suspend fun sincronizarUsuariosDesdeServidor(): Result<Int> {
        return runCatching {
            val resp = apiServicio.listarUsuarios()
            if (resp.isSuccessful && resp.body() != null) {
                val remotos = resp.body()!!
                remotos.forEach { upsertUsuarioLocalDesdeServidor(it) }
                remotos.size
            } else {
                0
            }
        }
    }

    suspend fun obtenerTodasLasReservasSnapshot(): List<ReservaModel> {
        return appDao.obtenerTodasLasReservasDirecto()
    }

    suspend fun obtenerReservasDirectoPorCorreo(correo: String): List<ReservaModel> {
        val correoLimpio = correo.trim()
        val todas = appDao.obtenerTodasLasReservasDirecto()
        return if (correoLimpio.isBlank()) todas
        else todas.filter { it.correoUsuario.equals(correoLimpio, ignoreCase = true) }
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
        android.util.Log.e("Usuarios", "Entro a eliminarUsuario con id=$idUsuario")
        try {
            val respuesta = apiServicio.eliminarUsuarioAuth(id = idUsuario.toLong())
            if (!respuesta.isSuccessful) {
                android.util.Log.e(
                    "Usuarios",
                    "DELETE usuario $idUsuario falló con HTTP ${respuesta.code()}"
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("Usuarios", "Error al eliminar usuario $idUsuario en backend", e)
        }
        appDao.eliminarUsuarioPorId(usuarioId = idUsuario)
    }

    // ================= CANCHAS =================
    suspend fun obtenerCanchaPorId(canchaId: Int): CanchaModel? {
        return appDao.obtenerCanchaPorId(canchaId)
    }

    suspend fun actualizarEstadoCancha(cancha: CanchaModel): List<ReservaModel> {
        try {
            val respuesta = apiServicio.actualizarMantencionCancha(
                id = cancha.id,
                enMantencion = cancha.enMantencion,
                motivoMantencion = cancha.motivoMantencion
            )
            if (!respuesta.isSuccessful) {
                android.util.Log.e(
                    "Mantencion",
                    "PATCH cancha ${cancha.id} falló con HTTP ${respuesta.code()}"
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("Mantencion", "Error de red al enviar PATCH mantencion", e)
        }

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
        val folioGenerado = reserva.folio.ifBlank { generarFolioGlobal() }
        val reservaConFecha = reserva.copy(
            fecha = fechaEfectiva,
            folio = folioGenerado
        )
        val idGenerado = appDao.insertarReserva(reservaConFecha).toInt()
        val conId = reservaConFecha.copy(id = idGenerado)
        val codigoFinal = conId.codigoPaseEfectivo()
        val finalGuardada = conId.copy(codigoPase = codigoFinal)
        appDao.actualizarReserva(finalGuardada)

        // Sincronización inmediata al servidor (Offline-First: si falla la red, queda guardada en Room)
        enviarReservaIndividualAlServidor(finalGuardada)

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
        val actualizada = reserva.copy(
            fecha = fechaEfectiva,
            folio = reserva.folioUnico()
        )
        appDao.actualizarReserva(actualizada)
        enviarReservaIndividualAlServidor(actualizada)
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
        val folioEfectivo = reserva.folio.ifBlank { reserva.folioUnico() }
        appDao.eliminarReserva(reserva)

        if (folioEfectivo.isNotBlank()) {
            runCatching {
                cl.duoc.reservasem.network.RetrofitCliente.springBootService
                    .eliminarReserva(folioEfectivo)
            }
        }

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

    // ================= INTEGRACIÓN API EXTERNA (CLIMA OPEN-METEO) =================
    suspend fun consultarClimaOperacional(): Result<cl.duoc.reservasem.network.CondicionClimaTactico> {
        return runCatching {
            val respuesta = cl.duoc.reservasem.network.RetrofitCliente.climaService.consultarClimaActual()
            if (respuesta.isSuccessful && respuesta.body() != null) {
                val actual = respuesta.body()!!.actual
                val temp = actual?.temperatura ?: 21.0
                val viento = actual?.velocidadViento ?: 10.0
                val precipitacion = actual?.precipitacion ?: 0.0
                val (descClima, emoji) = cl.duoc.reservasem.network.RetrofitCliente.interpretarCodigoClima(actual?.codigoClima)

                val esApto = precipitacion < 1.0 && viento < 35.0
                val condicionOp = when {
                    precipitacion > 2.0 -> "ALERTA: LLUVIA ACTIVA (SUSPENDER CANCHAS ABIERTAS)"
                    viento >= 35.0 -> "PRECAUCIÓN: VIENTO FUERTE EN POLÍGONOS"
                    temp >= 33.0 -> "ALERTA TÉRMICA: HIDRATACIÓN OBLIGATORIA"
                    else -> "CONDICIONES OPERACIONALES ÓPTIMAS"
                }

                cl.duoc.reservasem.network.CondicionClimaTactico(
                    temperaturaTexto = "${temp.toInt()}°C",
                    estadoDescripcion = descClima,
                    condicionOperacional = condicionOp,
                    vientoTexto = "${viento.toInt()} km/h",
                    esAptoParaAireLibre = esApto,
                    iconoClima = emoji
                )
            } else {
                cl.duoc.reservasem.network.CondicionClimaTactico(
                    temperaturaTexto = "22°C",
                    estadoDescripcion = "Nubosidad parcial",
                    condicionOperacional = "CONDICIONES OPERACIONALES ÓPTIMAS (Modo Respaldo)",
                    vientoTexto = "12 km/h",
                    esAptoParaAireLibre = true,
                    iconoClima = "🌤️"
                )
            }
        }.recover {
            cl.duoc.reservasem.network.CondicionClimaTactico(
                temperaturaTexto = "21°C",
                estadoDescripcion = "Información meteorológica local",
                condicionOperacional = "OPERATIVO SIN NOVEDAD",
                vientoTexto = "8 km/h",
                esAptoParaAireLibre = true,
                iconoClima = "☀️"
            )
        }
    }

    // ================= INTEGRACIÓN MICROSERVICIO SPRING BOOT (BIDIRECCIONAL + OFFLINE-FIRST) =================
    private fun generarFolioGlobal(): String =
        "FOLIO-EM-${UUID.randomUUID().toString().take(8).uppercase()}"

    private fun ReservaModel.aDto(): cl.duoc.reservasem.network.ReservaDto {
        return cl.duoc.reservasem.network.ReservaDto(
            id = id,
            canchaId = canchaId,
            fecha = fecha,
            bloqueHorario = bloqueHorario,
            rutSolicitante = "",
            nombreSolicitante = nombreSolicitante,
            correoSolicitante = correoUsuario,
            tipoInstitucion = tipoSolicitante,
            motivo = motivoActividad,
            estado = estado,
            codigoPase = codigoPaseEfectivo(),
            folio = folioUnico(),
            nombreCancha = nombreCancha,
            diaSemana = diaSemana,
            motivoRechazo = motivoRechazo,
            cantidadAsistentes = cantidadAsistentes,
            implementosSolicitados = implementosSolicitados,
            estadoAsistencia = estadoAsistencia,
            horaCheckIn = horaCheckIn
        )
    }

    private suspend fun asegurarFolioPersistido(reserva: ReservaModel): ReservaModel {
        if (reserva.folio.isNotBlank()) return reserva
        val actualizada = reserva.copy(
            folio = reserva.folioUnico(),
            codigoPase = reserva.codigoPaseEfectivo()
        )
        appDao.actualizarReserva(actualizada)
        return actualizada
    }

    private suspend fun upsertReservaDesdeServidor(dto: cl.duoc.reservasem.network.ReservaDto) {
        val folioRemoto = dto.folio.trim()
        val existente = when {
            folioRemoto.isNotBlank() -> appDao.obtenerReservaPorFolio(folioRemoto)
            else -> null
        } ?: dto.codigoPase.trim().takeIf { it.isNotBlank() }?.let {
            appDao.obtenerReservaPorCodigoPase(it)
        } ?: run {
            val regexLegacy = Regex("FOLIO-EM-0*(\\d+)", RegexOption.IGNORE_CASE)
            val idLegacy = regexLegacy.matchEntire(folioRemoto)?.groupValues?.getOrNull(1)?.toIntOrNull()
            idLegacy?.let { appDao.obtenerReservaPorId(it) }?.takeIf {
                it.correoUsuario.equals(dto.correoSolicitante, ignoreCase = true) &&
                    it.canchaId == dto.canchaId &&
                    it.bloqueHorario == dto.bloqueHorario
            }
        }

        val nombreCanchaFinal = dto.nombreCancha.ifBlank {
            appDao.obtenerCanchaPorId(dto.canchaId)?.nombre ?: existente?.nombreCancha ?: "Recinto #${dto.canchaId}"
        }
        val diaSemanaFinal = dto.diaSemana.ifBlank {
            Horarios.parsearFechaIso(dto.fecha)?.let { Horarios.diaSemanaDeFecha(it) }
                ?: existente?.diaSemana
                ?: "Lunes"
        }
        val estadoNormalizado = dto.estado.trim().uppercase().ifBlank { "PENDIENTE" }

        if (existente != null) {
            val fusionada = existente.copy(
                canchaId = dto.canchaId,
                nombreCancha = nombreCanchaFinal,
                correoUsuario = dto.correoSolicitante.ifBlank { existente.correoUsuario },
                nombreSolicitante = dto.nombreSolicitante.ifBlank { existente.nombreSolicitante },
                tipoSolicitante = dto.tipoInstitucion.ifBlank { existente.tipoSolicitante },
                diaSemana = diaSemanaFinal,
                bloqueHorario = dto.bloqueHorario.ifBlank { existente.bloqueHorario },
                motivoActividad = dto.motivo.ifBlank { existente.motivoActividad },
                estado = estadoNormalizado,
                motivoRechazo = dto.motivoRechazo,
                fecha = dto.fecha.ifBlank { existente.fecha },
                codigoPase = dto.codigoPase.ifBlank { existente.codigoPaseEfectivo() },
                cantidadAsistentes = if (dto.cantidadAsistentes > 0) dto.cantidadAsistentes else existente.cantidadAsistentes,
                implementosSolicitados = dto.implementosSolicitados.ifBlank { existente.implementosSolicitados },
                estadoAsistencia = dto.estadoAsistencia.ifBlank { existente.estadoAsistencia },
                horaCheckIn = dto.horaCheckIn.ifBlank { existente.horaCheckIn },
                folio = folioRemoto.ifBlank { existente.folioUnico() }
            )
            appDao.actualizarReserva(fusionada)
        } else {
            val nuevaLocal = ReservaModel(
                canchaId = dto.canchaId,
                nombreCancha = nombreCanchaFinal,
                correoUsuario = dto.correoSolicitante,
                nombreSolicitante = dto.nombreSolicitante,
                tipoSolicitante = dto.tipoInstitucion.ifBlank { "Cadete Escuela Militar" },
                diaSemana = diaSemanaFinal,
                bloqueHorario = dto.bloqueHorario,
                motivoActividad = dto.motivo,
                estado = estadoNormalizado,
                motivoRechazo = dto.motivoRechazo,
                fecha = dto.fecha,
                codigoPase = dto.codigoPase,
                cantidadAsistentes = dto.cantidadAsistentes.coerceAtLeast(1),
                implementosSolicitados = dto.implementosSolicitados,
                estadoAsistencia = dto.estadoAsistencia.ifBlank { "PENDIENTE" },
                horaCheckIn = dto.horaCheckIn,
                folio = folioRemoto.ifBlank { generarFolioGlobal() }
            )
            val idNuevo = appDao.insertarReserva(nuevaLocal).toInt()
            val guardada = nuevaLocal.copy(id = idNuevo)
            if (guardada.codigoPase.isBlank()) {
                appDao.actualizarReserva(guardada.copy(codigoPase = guardada.codigoPaseEfectivo()))
            }
        }
    }

    /**
     * Envía una reserva recién creada o reprogramada al servidor (best-effort Offline-First).
     * Nunca lanza excepciones: si no hay conexión, permanece guardada en Room.
     */
    suspend fun enviarReservaIndividualAlServidor(reserva: ReservaModel): Result<cl.duoc.reservasem.network.ReservaDto> {
        return runCatching {
            val conFolio = asegurarFolioPersistido(reserva)
            val respuesta = cl.duoc.reservasem.network.RetrofitCliente.springBootService
                .crearOActualizarReserva(conFolio.aDto())
            if (respuesta.isSuccessful && respuesta.body() != null) {
                val cuerpo = respuesta.body()!!
                upsertReservaDesdeServidor(cuerpo)
                cuerpo
            } else {
                throw IllegalStateException("Servidor respondió HTTP ${respuesta.code()}")
            }
        }
    }

    /**
     * Actualiza el estado de una reserva (APROBADA / RECHAZADA / PENDIENTE) localmente en Room
     * y lo envía al backend mediante PATCH /api/v1/reservas/{folio}/estado.
     */
    suspend fun actualizarEstadoReservaEnServidor(
        reserva: ReservaModel,
        nuevoEstado: String,
        observacion: String = ""
    ): Result<cl.duoc.reservasem.network.SincronizacionResponseDto> {
        val conFolio = asegurarFolioPersistido(reserva)
        val estadoNormalizado = nuevoEstado.trim().uppercase()
        val actualizadaLocal = conFolio.copy(
            estado = estadoNormalizado,
            motivoRechazo = if (estadoNormalizado == "RECHAZADA") observacion.trim() else ""
        )
        appDao.actualizarReserva(actualizadaLocal)

        return runCatching {
            val api = cl.duoc.reservasem.network.RetrofitCliente.springBootService
            val respuesta = api.actualizarEstadoReserva(
                folio = actualizadaLocal.folioUnico(),
                solicitud = cl.duoc.reservasem.network.ActualizarEstadoReservaDto(
                    estado = estadoNormalizado,
                    observacion = observacion.trim()
                )
            )
            when {
                respuesta.isSuccessful && respuesta.body() != null -> {
                    upsertReservaDesdeServidor(respuesta.body()!!)
                    cl.duoc.reservasem.network.SincronizacionResponseDto(
                        mensaje = "Estado $estadoNormalizado sincronizado en servidor central (${actualizadaLocal.folioUnico()}).",
                        reservasProcesadas = 1
                    )
                }
                respuesta.code() == 404 -> {
                    // Si el folio aún no existía en el servidor (creado offline), lo creamos con su estado final
                    val upsertResp = api.crearOActualizarReserva(actualizadaLocal.aDto())
                    if (upsertResp.isSuccessful && upsertResp.body() != null) {
                        upsertReservaDesdeServidor(upsertResp.body()!!)
                        cl.duoc.reservasem.network.SincronizacionResponseDto(
                            mensaje = "Reserva ${actualizadaLocal.folioUnico()} registrada y marcada como $estadoNormalizado en el servidor.",
                            reservasProcesadas = 1
                        )
                    } else {
                        cl.duoc.reservasem.network.SincronizacionResponseDto(
                            mensaje = "Modo Offline: Servidor respondió HTTP ${upsertResp.code()}. Cambio guardado en Room.",
                            reservasProcesadas = 1
                        )
                    }
                }
                else -> {
                    cl.duoc.reservasem.network.SincronizacionResponseDto(
                        mensaje = "Modo Offline: Servidor respondió HTTP ${respuesta.code()}. Cambio guardado localmente en Room.",
                        reservasProcesadas = 1
                    )
                }
            }
        }.recover { excepcion ->
            cl.duoc.reservasem.network.SincronizacionResponseDto(
                mensaje = "Modo Offline: Cambio guardado en Room (${excepcion.localizedMessage ?: "sin conexión"}). Se sincronizará al reconectar.",
                reservasProcesadas = 1
            )
        }
    }

    /**
     * Descarga reservas actualizadas desde GET /api/v1/reservas y actualiza Room (Offline-First).
     */
    suspend fun descargarYActualizarReservasDesdeServidor(
        correo: String? = null
    ): Result<cl.duoc.reservasem.network.SincronizacionResponseDto> {
        return runCatching {
            val correoLimpio = correo?.trim()?.ifBlank { null }
            val respuesta = cl.duoc.reservasem.network.RetrofitCliente.springBootService
                .listarReservas(correo = correoLimpio)
            if (respuesta.isSuccessful && respuesta.body() != null) {
                val remotas = respuesta.body()!!
                remotas.forEach { upsertReservaDesdeServidor(it) }
                cl.duoc.reservasem.network.SincronizacionResponseDto(
                    mensaje = "Conectado al servidor central: ${remotas.size} reserva(s) actualizadas.",
                    reservasProcesadas = remotas.size
                )
            } else {
                val totalLocales = appDao.contarReservas()
                cl.duoc.reservasem.network.SincronizacionResponseDto(
                    mensaje = "Modo Offline: Servidor respondió HTTP ${respuesta.code()}. Mostrando $totalLocales reservas locales.",
                    reservasProcesadas = totalLocales
                )
            }
        }.recover { excepcion ->
            val totalLocales = runCatching { appDao.contarReservas() }.getOrDefault(0)
            cl.duoc.reservasem.network.SincronizacionResponseDto(
                mensaje = "Modo Offline (${excepcion.localizedMessage ?: "servidor inaccesible"}). Mostrando $totalLocales reservas locales en Room.",
                reservasProcesadas = totalLocales
            )
        }
    }

    /**
     * Sincronización bidireccional completa:
     * 1) Envía reservas locales al servidor (POST /api/v1/reservas/sincronizar con upsert por folio).
     * 2) Descarga el estado actualizado desde el servidor (GET /api/v1/reservas) y actualiza Room.
     */
    suspend fun sincronizarConSpringBoot(
        correo: String? = null
    ): Result<cl.duoc.reservasem.network.SincronizacionResponseDto> {
        return runCatching {
            val correoLimpio = correo?.trim()?.ifBlank { null }
            val localesRaw = appDao.obtenerTodasLasReservasDirecto().let { todas ->
                if (correoLimpio != null) {
                    todas.filter { it.correoUsuario.equals(correoLimpio, ignoreCase = true) }
                } else {
                    todas
                }
            }
            val localesConFolio = localesRaw.map { asegurarFolioPersistido(it) }
            val dtos = localesConFolio.map { it.aDto() }

            val api = cl.duoc.reservasem.network.RetrofitCliente.springBootService
            val pushResp = api.sincronizarReservas(dtos)
            if (!pushResp.isSuccessful) {
                return@runCatching cl.duoc.reservasem.network.SincronizacionResponseDto(
                    mensaje = "Modo Offline: Servidor respondió HTTP ${pushResp.code()}. Datos resguardados en Room.",
                    reservasProcesadas = dtos.size
                )
            }

            val pullResp = api.listarReservas(correo = correoLimpio)
            if (pullResp.isSuccessful && pullResp.body() != null) {
                val remotas = pullResp.body()!!
                remotas.forEach { upsertReservaDesdeServidor(it) }
                cl.duoc.reservasem.network.SincronizacionResponseDto(
                    servidor = pushResp.body()?.servidor ?: "ReservasEM Spring Boot Backend",
                    mensaje = "Sincronización bidireccional exitosa (${dtos.size} enviadas • ${remotas.size} actualizadas).",
                    reservasProcesadas = remotas.size
                )
            } else {
                pushResp.body() ?: cl.duoc.reservasem.network.SincronizacionResponseDto(
                    mensaje = "Reservas enviadas al servidor (${dtos.size}).",
                    reservasProcesadas = dtos.size
                )
            }
        }.recover { excepcion ->
            val totalLocales = runCatching { appDao.contarReservas() }.getOrDefault(0)
            cl.duoc.reservasem.network.SincronizacionResponseDto(
                mensaje = "Servidor desconectado (${excepcion.localizedMessage ?: "timeout/offline"}). Modo Offline-First activo: $totalLocales reservas en Room.",
                reservasProcesadas = totalLocales
            )
        }
    }

    suspend fun verificarSaludSpringBoot(): Boolean {
        return runCatching {
            val resp = cl.duoc.reservasem.network.RetrofitCliente.springBootService.verificarSalud()
            resp.isSuccessful
        }.getOrDefault(false)
    }
}
