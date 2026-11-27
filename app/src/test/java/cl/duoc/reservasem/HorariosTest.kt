package cl.duoc.reservasem

import cl.duoc.reservasem.model.Horarios
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HorariosTest {

    @Test
    fun bloquesOficiales_contieneSieteBloquesReglamentarios() {
        assertEquals(7, Horarios.bloquesOficiales.size)
        assertTrue(Horarios.bloquesOficiales.contains("08:00 - 09:30"))
        assertTrue(Horarios.bloquesOficiales.contains("16:15 - 17:45"))
        assertTrue(Horarios.bloquesOficiales.contains("19:00 - 20:30"))
    }

    @Test
    fun diasHabiles_contieneCincoDiasLaborables() {
        assertEquals(5, Horarios.diasHabiles.size)
        assertEquals(listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes"), Horarios.diasHabiles)
    }

    @Test
    fun hoyHabil_nuncaEsFinDeSemana() {
        val fecha = Horarios.hoyHabil()
        assertFalse(fecha.dayOfWeek == DayOfWeek.SATURDAY)
        assertFalse(fecha.dayOfWeek == DayOfWeek.SUNDAY)
    }

    @Test
    fun diaSemanaDeFecha_traduceCorrectamenteAEspanol() {
        val lunes = LocalDate.of(2026, 11, 23)
        val viernes = LocalDate.of(2026, 11, 27)
        assertEquals("Lunes", Horarios.diaSemanaDeFecha(lunes))
        assertEquals("Viernes", Horarios.diaSemanaDeFecha(viernes))
    }

    @Test
    fun sumarSemanas_calculaFechaCorrectamente() {
        val fechaBase = "2026-11-23"
        val fechaMasDosSemanas = Horarios.sumarSemanas(fechaBase, 2)
        assertEquals("2026-12-07", fechaMasDosSemanas)
    }

    @Test
    fun obtenerGrupoPorId_retornaGrupoCorrectoOFallback() {
        val grupoMilitar = Horarios.obtenerGrupoPorId("MILITAR_EM")
        assertEquals("Dotación Escuela Militar (Interno)", grupoMilitar.tituloGrupo)

        val fallback = Horarios.obtenerGrupoPorId("GRUPO_INEXISTENTE")
        assertNotNull(fallback)
        assertEquals("MILITAR_EM", fallback.idGrupo)
    }

    @Test
    fun detectarGrupoDeTipo_reconoceCategoriasDeInstitucion() {
        val grupoCadete = Horarios.detectarGrupoDeTipo("Cadete Escuela Militar")
        assertEquals("MILITAR_EM", grupoCadete.idGrupo)

        val grupoColegio = Horarios.detectarGrupoDeTipo("Colegio Alcázar")
        assertEquals("COLEGIO_EDUCACION", grupoColegio.idGrupo)

        val grupoFundacion = Horarios.detectarGrupoDeTipo("Fundación Teletón")
        assertEquals("BENEFICENCIA_FUNDACION", grupoFundacion.idGrupo)

        val grupoFederacion = Horarios.detectarGrupoDeTipo("Federación Atlética")
        assertEquals("FEDERACION_EXTERNA", grupoFederacion.idGrupo)
    }
}
