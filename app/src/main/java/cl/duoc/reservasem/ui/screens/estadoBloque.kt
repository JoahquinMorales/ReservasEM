package cl.duoc.reservasem.ui.screens

import cl.duoc.reservasem.model.ReservaModel

data class EstadoBloqueHorario(
    val ocupado: Boolean,
    val descripcion: String,
    val reserva: ReservaModel? = null
)

fun obtenerEstadoBloque(
    reservas: List<ReservaModel>,
    dia: String,
    bloque: String,
    fechaIso: String = "",
    canchaId: Int? = null
): EstadoBloqueHorario {
    val coincidencia = reservas.firstOrNull { r ->
        val coincideCancha = canchaId == null || r.canchaId == canchaId
        val coincideFecha = if (fechaIso.isNotBlank() && r.fecha.isNotBlank()) {
            r.fecha == fechaIso
        } else {
            r.diaSemana.equals(dia, ignoreCase = true)
        }
        coincideCancha &&
            coincideFecha &&
            r.bloqueHorario == bloque &&
            r.estado != "RECHAZADA"
    }
    return if (coincidencia != null) {
        EstadoBloqueHorario(
            ocupado = true,
            descripcion = "${coincidencia.nombreCancha} • ${coincidencia.nombreSolicitante}",
            reserva = coincidencia
        )
    } else {
        EstadoBloqueHorario(
            ocupado = false,
            descripcion = "Disponible para reservar ahora",
            reserva = null
        )
    }
}
