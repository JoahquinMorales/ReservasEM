package cl.duoc.reservasem.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "eventos")
data class EventoModel(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val titulo: String,
    val disciplina: String,
    val recinto: String,
    val fecha: String,
    val organizador: String,
    val estado: String = "PROGRAMADO",
    val canchaId: Int = 0,
    val fechaIso: String = "",
    val bloqueHorario: String = "",
    val cupoMaximoEquipos: Int = 8
)

@Entity(tableName = "equipos")
data class EquipoModel(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nombreEquipo: String,
    val compania: String,
    val capitan: String,
    val disciplina: String,
    val integrantes: Int,
    val eventoId: Int = 0
)

@Entity(tableName = "partidos_torneo")
data class PartidoTorneoModel(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val eventoId: Int,
    val ronda: String,
    val equipoLocal: String,
    val equipoVisitante: String,
    val marcadorLocal: Int? = null,
    val marcadorVisitante: Int? = null,
    val estado: String = "PROGRAMADO", // PROGRAMADO, FINALIZADO
    val horario: String = ""
)
