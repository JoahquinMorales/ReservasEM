package cl.duoc.reservasem

import cl.duoc.reservasem.model.ReservaModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReservaModelTest {

    @Test
    fun codigoPaseEfectivo_cuandoCodigoPaseExiste_retornaCodigoAsignado() {
        val reserva = ReservaModel(
            id = 1,
            canchaId = 2,
            nombreCancha = "Gimnasio Techado",
            nombreSolicitante = "Cadete Silva",
            correoUsuario = "cadete@escuelamilitar.cl",
            tipoSolicitante = "Cadete Escuela Militar",
            diaSemana = "Martes",
            bloqueHorario = "16:15 - 17:45",
            motivoActividad = "Acondicionamiento físico",
            codigoPase = "EM-PASE-042-9999"
        )

        assertEquals("EM-PASE-042-9999", reserva.codigoPaseEfectivo())
    }

    @Test
    fun codigoPaseEfectivo_cuandoCodigoPaseEstaVacio_generaFormatoEstandar() {
        val reserva = ReservaModel(
            id = 5,
            canchaId = 3,
            nombreCancha = "Piscina Olímpica",
            nombreSolicitante = "Cadete Morales",
            correoUsuario = "cadete@escuelamilitar.cl",
            tipoSolicitante = "Cadete Escuela Militar",
            diaSemana = "Miércoles",
            bloqueHorario = "11:30 - 13:00",
            motivoActividad = "Natación utilitaria",
            codigoPase = ""
        )

        val generado = reserva.codigoPaseEfectivo()
        assertTrue(generado.startsWith("EM-PASE-005-"))
        assertEquals(16, generado.length)
    }

    @Test
    fun fechaVisible_cuandoFechaEstaVacia_retornaDiaSemana() {
        val reserva = ReservaModel(
            id = 2,
            canchaId = 1,
            nombreCancha = "Estadio",
            nombreSolicitante = "Cadete Perez",
            correoUsuario = "perez@escuelamilitar.cl",
            tipoSolicitante = "Cadete",
            diaSemana = "Jueves",
            bloqueHorario = "08:00 - 09:30",
            motivoActividad = "Fútbol",
            fecha = ""
        )

        assertEquals("Jueves", reserva.fechaVisible())
    }

    @Test
    fun fechaVisible_cuandoFechaEsIso_retornaFormatoCorto() {
        val reserva = ReservaModel(
            id = 3,
            canchaId = 1,
            nombreCancha = "Estadio",
            nombreSolicitante = "Cadete Perez",
            correoUsuario = "perez@escuelamilitar.cl",
            tipoSolicitante = "Cadete",
            diaSemana = "Lunes",
            bloqueHorario = "08:00 - 09:30",
            motivoActividad = "Fútbol",
            fecha = "2026-11-23"
        )

        val visible = reserva.fechaVisible()
        assertTrue(visible.contains("23"))
        assertTrue(visible.contains("nov", ignoreCase = true))
    }
}
