package cl.duoc.reservasem.notifications

import cl.duoc.reservasem.model.ReservaModel

data class TransicionEstadoReserva(
    val reserva: ReservaModel,
    val estadoAnterior: String,
    val estadoNuevo: String
)

data class ResultadoDeteccionCadete(
    val transicionesNotificables: List<TransicionEstadoReserva>,
    val estadosActualizados: Map<String, String>
)

data class ResultadoDeteccionAdmin(
    val nuevasReservasNotificables: List<ReservaModel>,
    val foliosActualizados: Set<String>
)

/**
 * Motor puro de detección de cambios para notificaciones sin duplicados.
 * - Cadete: notifica solo cuando un folio pasa de PENDIENTE -> APROBADA o RECHAZADA.
 * - Admin: notifica solo cuando aparecen folios que no estaban registrados previamente.
 */
object DetectorCambiosReservas {

    private val ESTADOS_FINALES_CADETE = setOf("APROBADA", "RECHAZADA")

    fun detectarTransicionesCadete(
        estadosPrevios: Map<String, String>,
        reservasActuales: List<ReservaModel>
    ): ResultadoDeteccionCadete {
        val previosNormalizados = estadosPrevios
            .mapKeys { it.key.trim().uppercase() }
            .mapValues { it.value.trim().uppercase() }
            .toMutableMap()

        val transiciones = mutableListOf<TransicionEstadoReserva>()

        for (reserva in reservasActuales) {
            val folio = reserva.folioUnico().trim().uppercase()
            if (folio.isBlank()) continue

            val estadoActual = reserva.estado.trim().uppercase()
            val estadoAnterior = previosNormalizados[folio]

            if (estadoAnterior == "PENDIENTE" && estadoActual in ESTADOS_FINALES_CADETE) {
                transiciones.add(
                    TransicionEstadoReserva(
                        reserva = reserva,
                        estadoAnterior = estadoAnterior,
                        estadoNuevo = estadoActual
                    )
                )
            }
            previosNormalizados[folio] = estadoActual
        }

        return ResultadoDeteccionCadete(
            transicionesNotificables = transiciones,
            estadosActualizados = previosNormalizados
        )
    }

    fun detectarNuevasReservasAdmin(
        foliosVistosPrevios: Set<String>,
        syncAdminInicializada: Boolean,
        reservasActuales: List<ReservaModel>
    ): ResultadoDeteccionAdmin {
        val vistosNormalizados = foliosVistosPrevios
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .toMutableSet()

        val nuevas = mutableListOf<ReservaModel>()

        for (reserva in reservasActuales) {
            val folio = reserva.folioUnico().trim().uppercase()
            if (folio.isBlank()) continue

            if (folio !in vistosNormalizados) {
                val esPendiente = reserva.estado.trim().equals("PENDIENTE", ignoreCase = true)
                if (syncAdminInicializada || esPendiente) {
                    nuevas.add(reserva)
                }
                vistosNormalizados.add(folio)
            }
        }

        return ResultadoDeteccionAdmin(
            nuevasReservasNotificables = nuevas,
            foliosActualizados = vistosNormalizados
        )
    }

    fun serializarMapaEstados(mapa: Map<String, String>): String {
        return mapa.entries
            .filter { it.key.isNotBlank() && it.value.isNotBlank() }
            .joinToString(separator = "|") { "${it.key.trim().uppercase()}=${it.value.trim().uppercase()}" }
    }

    fun deserializarMapaEstados(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return raw.split("|")
            .mapNotNull { par ->
                val idx = par.indexOf('=')
                if (idx <= 0 || idx >= par.lastIndex) null
                else par.substring(0, idx).trim().uppercase() to par.substring(idx + 1).trim().uppercase()
            }
            .toMap()
    }

    fun serializarConjuntoFolios(folios: Set<String>): String {
        return folios
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .sorted()
            .joinToString(separator = "|")
    }

    fun deserializarConjuntoFolios(raw: String): Set<String> {
        if (raw.isBlank()) return emptySet()
        return raw.split("|")
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .toSet()
    }
}
