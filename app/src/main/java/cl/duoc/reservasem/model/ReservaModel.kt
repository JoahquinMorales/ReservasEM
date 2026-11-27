package cl.duoc.reservasem.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.math.abs

@Entity(tableName = "reservas")
data class ReservaModel(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val canchaId: Int,
    val nombreCancha: String,
    val correoUsuario: String,
    val nombreSolicitante: String,
    val tipoSolicitante: String,
    val diaSemana: String,
    val bloqueHorario: String,
    val motivoActividad: String,
    val estado: String = "PENDIENTE",
    val motivoRechazo: String = "",
    val tieneCredencial: Boolean = false,
    // Campos operativos: Fecha real, Folio único, aforo, nómina, implementos, asistencia y recurrencia
    val fecha: String = "", // Formato ISO yyyy-MM-dd
    val codigoPase: String = "",
    val cantidadAsistentes: Int = 1,
    val nominaParticipantes: String = "", // Líneas "Nombre | RUT"
    val implementosSolicitados: String = "", // Separados por coma
    val implementosDevueltos: Boolean = false,
    val estadoAsistencia: String = "PENDIENTE", // PENDIENTE, ASISTIO, NO_SHOW
    val horaCheckIn: String = "",
    val esRecurrente: Boolean = false,
    val serieRecurrenciaId: String = "",
    val folio: String = ""
) {
    fun folioUnico(): String = folio.ifBlank { "FOLIO-EM-${id.toString().padStart(4, '0')}" }

    fun codigoPaseEfectivo(): String {
        if (codigoPase.isNotBlank()) return codigoPase
        val hash = abs("$id-$canchaId-$correoUsuario-$diaSemana-$bloqueHorario".hashCode())
        val sufijo = (hash % 9000 + 1000)
        return "EM-PASE-${id.toString().padStart(3, '0')}-$sufijo"
    }

    fun fechaVisible(): String {
        return if (fecha.isNotBlank()) {
            Horarios.formatearFechaCorta(fecha)
        } else {
            diaSemana
        }
    }

    fun listaImplementos(): List<String> {
        return implementosSolicitados
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    fun listaParticipantes(): List<String> {
        return nominaParticipantes
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }
}
