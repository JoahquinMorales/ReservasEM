package cl.duoc.reservasem

import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.notifications.DetectorCambiosReservas
import org.junit.Assert.*
import org.junit.Test

class DetectorCambiosReservasTest {

    private fun crearReserva(folio: String, estado: String, motivoRechazo: String = ""): ReservaModel {
        return ReservaModel(
            id = 1,
            canchaId = 1,
            nombreCancha = "Estadio Militar",
            correoUsuario = "cadete@escuelamilitar.cl",
            nombreSolicitante = "Cadete Prueba",
            tipoSolicitante = "Cadete Escuela Militar",
            diaSemana = "Martes",
            bloqueHorario = "16:15 - 17:45",
            motivoActividad = "Entrenamiento",
            estado = estado,
            motivoRechazo = motivoRechazo,
            fecha = "2026-12-01",
            folio = folio
        )
    }

    @Test
    fun cadeteNotificaSoloAlTransicionarDePendienteAAprobadaSinDuplicar() {
        val estadosIniciales = mapOf("FOLIO-EM-1001" to "PENDIENTE")
        val reservasAprobadas = listOf(crearReserva("FOLIO-EM-1001", "APROBADA"))

        // Primer refresco: detecta PENDIENTE -> APROBADA
        val primeraDeteccion = DetectorCambiosReservas.detectarTransicionesCadete(
            estadosPrevios = estadosIniciales,
            reservasActuales = reservasAprobadas
        )
        assertEquals(1, primeraDeteccion.transicionesNotificables.size)
        assertEquals("PENDIENTE", primeraDeteccion.transicionesNotificables[0].estadoAnterior)
        assertEquals("APROBADA", primeraDeteccion.transicionesNotificables[0].estadoNuevo)
        assertEquals("APROBADA", primeraDeteccion.estadosActualizados["FOLIO-EM-1001"])

        // Segundo refresco con el mismo estado: NO debe duplicar notificación
        val segundaDeteccion = DetectorCambiosReservas.detectarTransicionesCadete(
            estadosPrevios = primeraDeteccion.estadosActualizados,
            reservasActuales = reservasAprobadas
        )
        assertTrue(segundaDeteccion.transicionesNotificables.isEmpty())
    }

    @Test
    fun cadeteNotificaAlTransicionarDePendienteARechazadaYNoNotificaAntiguas() {
        val estadosIniciales = mapOf("FOLIO-EM-2001" to "PENDIENTE")
        val reservas = listOf(
            crearReserva("FOLIO-EM-2001", "RECHAZADA", "Cancha en ceremonia"),
            crearReserva("FOLIO-EM-OLD9", "APROBADA") // Ya aprobada sin estado previo
        )

        val deteccion = DetectorCambiosReservas.detectarTransicionesCadete(
            estadosPrevios = estadosIniciales,
            reservasActuales = reservas
        )
        assertEquals(1, deteccion.transicionesNotificables.size)
        assertEquals("FOLIO-EM-2001", deteccion.transicionesNotificables[0].reserva.folioUnico())
        assertEquals("RECHAZADA", deteccion.transicionesNotificables[0].estadoNuevo)
        assertEquals("APROBADA", deteccion.estadosActualizados["FOLIO-EM-OLD9"])
    }

    @Test
    fun adminNotificaSoloReservasNuevasYSinDuplicarEnRefrescosPosteriores() {
        val foliosPrevios = setOf("FOLIO-EM-0001", "FOLIO-EM-0002")
        val primeraCarga = listOf(
            crearReserva("FOLIO-EM-0001", "APROBADA"),
            crearReserva("FOLIO-EM-0002", "PENDIENTE"),
            crearReserva("FOLIO-EM-NEW1", "PENDIENTE"),
            crearReserva("FOLIO-EM-HIST", "APROBADA")
        )

        // Primera sincronización (inicializada = false): notifica solo PENDIENTE nueva, ignora histórica APROBADA
        val primera = DetectorCambiosReservas.detectarNuevasReservasAdmin(
            foliosVistosPrevios = foliosPrevios,
            syncAdminInicializada = false,
            reservasActuales = primeraCarga
        )
        assertEquals(1, primera.nuevasReservasNotificables.size)
        assertEquals("FOLIO-EM-NEW1", primera.nuevasReservasNotificables[0].folioUnico())
        assertTrue("FOLIO-EM-NEW1" in primera.foliosActualizados)
        assertTrue("FOLIO-EM-HIST" in primera.foliosActualizados)

        // Segundo refresco con la misma lista: 0 notificaciones duplicadas
        val segunda = DetectorCambiosReservas.detectarNuevasReservasAdmin(
            foliosVistosPrevios = primera.foliosActualizados,
            syncAdminInicializada = true,
            reservasActuales = primeraCarga
        )
        assertTrue(segunda.nuevasReservasNotificables.isEmpty())

        // Tercer refresco cuando llega otra reserva nueva desde un celular estudiante
        val terceraCarga = primeraCarga + crearReserva("FOLIO-EM-NEW2", "PENDIENTE")
        val tercera = DetectorCambiosReservas.detectarNuevasReservasAdmin(
            foliosVistosPrevios = segunda.foliosActualizados,
            syncAdminInicializada = true,
            reservasActuales = terceraCarga
        )
        assertEquals(1, tercera.nuevasReservasNotificables.size)
        assertEquals("FOLIO-EM-NEW2", tercera.nuevasReservasNotificables[0].folioUnico())
    }

    @Test
    fun serializacionYDeserializacionDeEstadosYFoliosEsConsistente() {
        val mapa = mapOf("folio-em-1" to "pendiente", "FOLIO-EM-2" to "APROBADA")
        val mapaRaw = DetectorCambiosReservas.serializarMapaEstados(mapa)
        val mapaRecuperado = DetectorCambiosReservas.deserializarMapaEstados(mapaRaw)
        assertEquals(mapOf("FOLIO-EM-1" to "PENDIENTE", "FOLIO-EM-2" to "APROBADA"), mapaRecuperado)

        val folios = setOf("folio-a", "FOLIO-B")
        val foliosRaw = DetectorCambiosReservas.serializarConjuntoFolios(folios)
        val foliosRecuperados = DetectorCambiosReservas.deserializarConjuntoFolios(foliosRaw)
        assertEquals(setOf("FOLIO-A", "FOLIO-B"), foliosRecuperados)
    }
}
