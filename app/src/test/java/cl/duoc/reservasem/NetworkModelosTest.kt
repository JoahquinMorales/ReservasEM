package cl.duoc.reservasem

import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.network.ActualizarEstadoReservaDto
import cl.duoc.reservasem.network.CondicionClimaTactico
import cl.duoc.reservasem.network.ReservaDto
import cl.duoc.reservasem.network.RetrofitCliente
import cl.duoc.reservasem.network.SincronizacionResponseDto
import org.junit.Assert.*
import org.junit.Test

class NetworkModelosTest {

    @Test
    fun testMapeoCodigoClimaDespejado() {
        val (desc, emoji) = RetrofitCliente.interpretarCodigoClima(0)
        assertEquals("Despejado", desc)
        assertEquals("☀️", emoji)
    }

    @Test
    fun testMapeoCodigoClimaLluvia() {
        val (desc, emoji) = RetrofitCliente.interpretarCodigoClima(61)
        assertTrue(desc.contains("Lluvia", ignoreCase = true))
        assertEquals("🌧️", emoji)
    }

    @Test
    fun testMapeoCodigoClimaTormenta() {
        val (desc, emoji) = RetrofitCliente.interpretarCodigoClima(95)
        assertEquals("Tormenta eléctrica", desc)
        assertEquals("⛈️", emoji)
    }

    @Test
    fun testCondicionClimaTacticoValoresPorDefecto() {
        val clima = CondicionClimaTactico()
        assertEquals("--°C", clima.temperaturaTexto)
        assertTrue(clima.esAptoParaAireLibre)
        assertEquals("OPERATIVO", clima.condicionOperacional)
    }

    @Test
    fun testMapeoReservaModelAReservaDto() {
        val model = ReservaModel(
            id = 42,
            canchaId = 2,
            nombreCancha = "Pista Atlética",
            correoUsuario = "cadete@escuelamilitar.cl",
            nombreSolicitante = "Cadete Pérez",
            tipoSolicitante = "Cadete",
            diaSemana = "Lunes",
            bloqueHorario = "15:00 - 16:30",
            motivoActividad = "Entrenamiento de fondo",
            estado = "APROBADA",
            fecha = "2026-12-01"
        )

        val dto = ReservaDto(
            id = model.id,
            canchaId = model.canchaId,
            fecha = model.fecha,
            bloqueHorario = model.bloqueHorario,
            rutSolicitante = "",
            nombreSolicitante = model.nombreSolicitante,
            correoSolicitante = model.correoUsuario,
            tipoInstitucion = model.tipoSolicitante,
            motivo = model.motivoActividad,
            estado = model.estado,
            codigoPase = model.codigoPaseEfectivo(),
            folio = model.folioUnico()
        )

        assertEquals(42, dto.id)
        assertEquals("FOLIO-EM-0042", dto.folio)
        assertTrue(dto.codigoPase.startsWith("EM-PASE-"))
        assertEquals("APROBADA", dto.estado)
    }

    @Test
    fun testFolioGlobalPersonalizadoRespetaIdentificadorUnico() {
        val model = ReservaModel(
            id = 5,
            canchaId = 1,
            nombreCancha = "Estadio Escuela Militar",
            correoUsuario = "cadete@escuelamilitar.cl",
            nombreSolicitante = "Cadete Soto",
            tipoSolicitante = "Cadete Escuela Militar",
            diaSemana = "Martes",
            bloqueHorario = "16:30 - 18:00",
            motivoActividad = "Práctica de fútbol",
            folio = "FOLIO-EM-A1B2C3D4"
        )
        assertEquals("FOLIO-EM-A1B2C3D4", model.folioUnico())
    }

    @Test
    fun testActualizarEstadoReservaDtoConstruccion() {
        val patch = ActualizarEstadoReservaDto(
            estado = "RECHAZADA",
            observacion = "Cancha reservada para ceremonia institucional"
        )
        assertEquals("RECHAZADA", patch.estado)
        assertEquals("Cancha reservada para ceremonia institucional", patch.observacion)
    }

    @Test
    fun testRegisterRequestDtoYUsuarioDtoConstruccion() {
        val reg = cl.duoc.reservasem.network.RegisterRequestDto(
            correo = "nuevo@escuelamilitar.cl",
            contrasena = "clave_2026",
            nombre = "Cadete Prueba",
            rol = "USUARIO",
            tipoSolicitante = "Cadete Escuela Militar"
        )
        val usuario = cl.duoc.reservasem.network.UsuarioDto(
            id = 10,
            correo = reg.correo,
            nombre = reg.nombre,
            rol = reg.rol,
            tipoSolicitante = reg.tipoSolicitante
        )
        assertEquals("nuevo@escuelamilitar.cl", reg.correo)
        assertEquals("APROBADO", usuario.estadoCuenta)
    }

    @Test
    fun testSincronizacionResponseDtoValoresPorDefecto() {
        val resp = SincronizacionResponseDto(
            mensaje = "Sincronización exitosa",
            reservasProcesadas = 12
        )
        assertEquals("Spring Boot Microservice v1.0", resp.servidor)
        assertEquals(12, resp.reservasProcesadas)
    }
}
