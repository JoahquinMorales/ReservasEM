package cl.duoc.reservasem.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lista_espera")
data class ListaEsperaModel(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val canchaId: Int,
    val nombreCancha: String,
    val fecha: String, // yyyy-MM-dd
    val diaSemana: String,
    val bloqueHorario: String,
    val correoUsuario: String,
    val nombreSolicitante: String,
    val tipoSolicitante: String,
    val motivoActividad: String = "Actividad Deportiva",
    val cantidadAsistentes: Int = 1,
    val estado: String = "EN_ESPERA", // EN_ESPERA, NOTIFICADO, CONVERTIDA
    val fechaRegistro: String = ""
)
