package cl.duoc.reservasem.network

import retrofit2.Response
import retrofit2.http.*

/**
 * Endpoints REST del microservicio backend en Spring Boot (flujo bidireccional completo).
 */
interface SpringBootApiServicio {

    @POST("api/v1/auth/login")
    suspend fun autenticar(
        @Body solicitud: LoginRequestDto
    ): Response<AuthResponseDto>

    @POST("api/v1/auth/register")
    suspend fun registrar(
        @Body solicitud: RegisterRequestDto
    ): Response<AuthResponseDto>

    @POST("api/v1/auth/recuperar")
    suspend fun recuperarContrasena(
        @Body solicitud: RecuperarContrasenaRequestDto
    ): Response<RecuperarContrasenaResponseDto>

    @PUT("api/v1/auth/perfil")
    suspend fun actualizarPerfil(
        @Body solicitud: ActualizarPerfilRequestDto
    ): Response<UsuarioDto>

    @GET("api/v1/auth/usuarios")
    suspend fun listarUsuarios(): Response<List<UsuarioDto>>

    @GET("api/v1/canchas")
    suspend fun listarCanchas(): Response<List<CanchaDto>>

    @PATCH("api/v1/canchas/{id}/mantencion")
    suspend fun actualizarMantencionCancha(
        @Path("id") id: Int,
        @Query("enMantencion") enMantencion: Boolean,
        @Query("motivoMantencion") motivoMantencion: String = ""
    ): Response<CanchaDto>

    @GET("api/v1/reservas")
    suspend fun listarReservas(
        @Query("correo") correo: String? = null,
        @Query("rut") rut: String? = null,
        @Query("estado") estado: String? = null
    ): Response<List<ReservaDto>>

    @POST("api/v1/reservas")
    suspend fun crearOActualizarReserva(
        @Body reserva: ReservaDto
    ): Response<ReservaDto>

    @POST("api/v1/reservas/sincronizar")
    suspend fun sincronizarReservas(
        @Body reservas: List<ReservaDto>
    ): Response<SincronizacionResponseDto>

    @PATCH("api/v1/reservas/{folio}/estado")
    suspend fun actualizarEstadoReserva(
        @Path("folio") folio: String,
        @Body solicitud: ActualizarEstadoReservaDto
    ): Response<ReservaDto>

    @GET("api/v1/reservas/usuario/{correo}")
    suspend fun listarReservasPorUsuario(
        @Path("correo") correo: String
    ): Response<List<ReservaDto>>

    @GET("actuator/health")
    suspend fun verificarSalud(): Response<Map<String, Any>>

    // En SpringBootApiServicio
    @DELETE("api/v1/reservas/{folio}")
    suspend fun eliminarReserva(@Path("folio") folio: String): retrofit2.Response<Unit>

    @DELETE("api/v1/auth/usuarios/{id}")
    suspend fun eliminarUsuarioAuth(
        @Path("id") id: Long,
        @Query("eliminadoPor") eliminadoPor: String = "admin"
    ): Response<Unit>
}
