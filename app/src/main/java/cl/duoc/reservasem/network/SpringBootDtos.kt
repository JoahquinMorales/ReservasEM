package cl.duoc.reservasem.network

import cl.duoc.reservasem.BuildConfig
import com.google.gson.annotations.SerializedName

/**
 * DTOs para la comunicación bidireccional con el microservicio backend en Spring Boot.
 */
data class LoginRequestDto(
    @SerializedName("correo") val correo: String,
    @SerializedName("contrasena") val contrasena: String
)

data class RegisterRequestDto(
    @SerializedName("correo") val correo: String,
    @SerializedName("contrasena") val contrasena: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("rol") val rol: String = "USUARIO",
    @SerializedName("tipoSolicitante") val tipoSolicitante: String = "Cadete Escuela Militar"
)

data class UsuarioDto(
    @SerializedName("id") val id: Int,
    @SerializedName("correo") val correo: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("rol") val rol: String,
    @SerializedName("tipoSolicitante") val tipoSolicitante: String,
    @SerializedName("estadoCuenta") val estadoCuenta: String = "APROBADO"
)

data class AuthResponseDto(
    @SerializedName("token") val token: String,
    @SerializedName("usuario") val usuario: UsuarioDto,
    @SerializedName("mensaje") val mensaje: String
)

data class RecuperarContrasenaRequestDto(
    @SerializedName("correo") val correo: String,
    @SerializedName("nuevaContrasena") val nuevaContrasena: String
)

data class RecuperarContrasenaResponseDto(
    @SerializedName("mensaje") val mensaje: String,
    @SerializedName("usuario") val usuario: UsuarioDto? = null
)

data class ActualizarPerfilRequestDto(
    @SerializedName("correo") val correo: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("tipoSolicitante") val tipoSolicitante: String,
    @SerializedName("nuevaContrasena") val nuevaContrasena: String? = null
)

data class CanchaDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("tipo") val tipo: String,
    @SerializedName("ubicacion") val ubicacion: String,
    @SerializedName("capacidad") val capacidad: Int,
    @SerializedName("enMantencion") val enMantencion: Boolean,
    @SerializedName("motivoMantencion") val motivoMantencion: String = ""
)

data class ReservaDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("canchaId") val canchaId: Int,
    @SerializedName("fecha") val fecha: String,
    @SerializedName("bloqueHorario") val bloqueHorario: String,
    @SerializedName("rutSolicitante") val rutSolicitante: String = "",
    @SerializedName("nombreSolicitante") val nombreSolicitante: String,
    @SerializedName("correoSolicitante") val correoSolicitante: String,
    @SerializedName("tipoInstitucion") val tipoInstitucion: String,
    @SerializedName("motivo") val motivo: String,
    @SerializedName("estado") val estado: String = "PENDIENTE",
    @SerializedName("codigoPase") val codigoPase: String = "",
    @SerializedName("folio") val folio: String = "",
    @SerializedName("nombreCancha") val nombreCancha: String = "",
    @SerializedName("diaSemana") val diaSemana: String = "",
    @SerializedName("motivoRechazo") val motivoRechazo: String = "",
    @SerializedName("cantidadAsistentes") val cantidadAsistentes: Int = 1,
    @SerializedName("implementosSolicitados") val implementosSolicitados: String = "",
    @SerializedName("estadoAsistencia") val estadoAsistencia: String = "PENDIENTE",
    @SerializedName("horaCheckIn") val horaCheckIn: String = ""
)

data class ActualizarEstadoReservaDto(
    @SerializedName("estado") val estado: String,
    @SerializedName("observacion") val observacion: String = ""
)

data class SincronizacionResponseDto(
    @SerializedName("servidor") val servidor: String = "Spring Boot Microservice v1.0",
    @SerializedName("mensaje") val mensaje: String,
    @SerializedName("reservasProcesadas") val reservasProcesadas: Int,
    @SerializedName("timestamp") val timestamp: Long = System.currentTimeMillis()
)

data class EstadoMicroservicio(
    val conectado: Boolean = false,
    val url: String = BuildConfig.BASE_URL,
    val mensaje: String = "Pendiente de sincronización",
    val ultimaSincronizacion: String = "No registrada"
)
