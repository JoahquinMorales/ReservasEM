package cl.duoc.reservasem.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notificaciones")
data class NotificacionModel(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val correoDestino: String, // correo específico, "TODOS" o "ADMIN"
    val titulo: String,
    val mensaje: String,
    val tipo: String = "RESERVA", // RESERVA, MANTENCION, LISTA_ESPERA, RECORDATORIO, TORNEO
    val leida: Boolean = false,
    val fechaHora: String = "",
    val reservaId: Int? = null
)
