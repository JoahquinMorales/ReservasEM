package cl.duoc.reservasem

import cl.duoc.reservasem.model.AccionChatInteractiva
import cl.duoc.reservasem.model.CanchaModel
import cl.duoc.reservasem.model.ContextoConversacion
import cl.duoc.reservasem.model.MotorChatbotReservas
import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.model.UsuarioModel
import cl.duoc.reservasem.network.CondicionClimaTactico
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatbotMotorTest {

    private val canchasPrueba = listOf(
        CanchaModel(1, "Cancha de Fútbol Principal (Estadio Militar)", "Cancha", 44, false, ""),
        CanchaModel(5, "Gimnasio Polideportivo Central", "Gimnasio", 120, false, ""),
        CanchaModel(7, "Canchas de Tenis Arcilla (Sector Norte)", "Cancha", 12, false, ""),
        CanchaModel(4, "Piscina Olímpica Temperada", "Piscina", 50, true, "Calderas")
    )

    private val reservasPrueba = listOf(
        ReservaModel(
            id = 10,
            canchaId = 1,
            nombreCancha = "Cancha de Fútbol Principal (Estadio Militar)",
            correoUsuario = "cadete@escuelamilitar.cl",
            nombreSolicitante = "Cadete Rojas",
            tipoSolicitante = "Cadete Escuela Militar",
            diaSemana = "Martes",
            bloqueHorario = "16:15 - 17:45",
            motivoActividad = "Entrenamiento",
            estado = "PENDIENTE",
            fecha = "2026-12-01",
            folio = "EM-2026-0010",
            codigoPase = "EM-PASE-010-1234"
        )
    )

    private val usuariosPrueba = listOf(
        UsuarioModel(
            id = 7,
            correo = "nuevo@fedachi.cl",
            contrasena = "123456",
            nombre = "Delegado FEDACHI",
            rol = "USUARIO",
            tipoSolicitante = "Federación Deportiva",
            estadoCuenta = "PENDIENTE"
        )
    )

    private val climaLluvia = CondicionClimaTactico(
        temperaturaTexto = "11°C",
        estadoDescripcion = "Lluvia fuerte",
        condicionOperacional = "ALERTA CLIMÁTICA",
        vientoTexto = "38 km/h",
        esAptoParaAireLibre = false,
        iconoClima = "🌧️"
    )

    @Test
    fun climaAdverso_recomiendaRecintoTechadoYOfreceReserva() {
        val resp = MotorChatbotReservas.responder(
            consulta = "¿Cómo está el clima para jugar afuera?",
            esAdmin = false,
            nombreUsuario = "Cadete",
            correoUsuario = "cadete@escuelamilitar.cl",
            tipoSolicitante = "Cadete Escuela Militar",
            canchas = canchasPrueba,
            reservas = emptyList(),
            usuarios = usuariosPrueba,
            climaActual = climaLluvia
        )

        assertTrue(resp.texto.contains("11°C"))
        assertTrue(resp.texto.contains("Gimnasio Polideportivo Central"))
        val accion = resp.accionInteractiva as? AccionChatInteractiva.ConfirmarReservaRapida
        assertNotNull(accion)
        assertEquals(5, accion!!.canchaId)
    }

    @Test
    fun reservaExteriorConLluvia_ofreceAlternativaTechadaSecundaria() {
        val resp = MotorChatbotReservas.responder(
            consulta = "Quiero reservar fútbol hoy en la tarde",
            esAdmin = false,
            nombreUsuario = "Cadete",
            correoUsuario = "cadete@escuelamilitar.cl",
            tipoSolicitante = "Cadete Escuela Militar",
            canchas = canchasPrueba,
            reservas = emptyList(),
            usuarios = usuariosPrueba,
            climaActual = climaLluvia
        )

        val principal = resp.accionInteractiva as? AccionChatInteractiva.ConfirmarReservaRapida
        val alternativa = resp.accionSecundariaInteractiva as? AccionChatInteractiva.ConfirmarReservaRapida
        assertNotNull(principal)
        assertNotNull(alternativa)
        assertEquals(1, principal!!.canchaId)
        assertEquals(5, alternativa!!.canchaId)
    }

    @Test
    fun comandoSincronizarServidor_retornaAccionSincronizacion() {
        val resp = MotorChatbotReservas.responder(
            consulta = "Sincronizar con el servidor",
            esAdmin = true,
            nombreUsuario = "Oficial",
            correoUsuario = "admin@escuelamilitar.cl",
            tipoSolicitante = "Oficial Escuela Militar",
            canchas = canchasPrueba,
            reservas = reservasPrueba,
            usuarios = usuariosPrueba,
            servidorEnLinea = true
        )

        assertTrue(resp.accionInteractiva is AccionChatInteractiva.SincronizarServidorChat)
        assertTrue(resp.texto.contains("Spring Boot"))
    }

    @Test
    fun cadeteCancelarReserva_retornaAccionCancelarConReservaActiva() {
        val resp = MotorChatbotReservas.responder(
            consulta = "Quiero cancelar mi reserva de fútbol",
            esAdmin = false,
            nombreUsuario = "Cadete",
            correoUsuario = "cadete@escuelamilitar.cl",
            tipoSolicitante = "Cadete Escuela Militar",
            canchas = canchasPrueba,
            reservas = reservasPrueba,
            usuarios = usuariosPrueba
        )

        val accion = resp.accionInteractiva as? AccionChatInteractiva.CancelarReservaChat
        assertNotNull(accion)
        assertEquals(10, accion!!.reservaId)
    }

    @Test
    fun recomendadorPorAforo_filtraCanchasConCapacidadSuficiente() {
        val resp = MotorChatbotReservas.responder(
            consulta = "Somos 60 personas, ¿qué cancha sirve hoy?",
            esAdmin = false,
            nombreUsuario = "Cadete",
            correoUsuario = "cadete@escuelamilitar.cl",
            tipoSolicitante = "Cadete Escuela Militar",
            canchas = canchasPrueba,
            reservas = emptyList(),
            usuarios = usuariosPrueba
        )

        val accion = resp.accionInteractiva as? AccionChatInteractiva.ConfirmarReservaRapida
        assertNotNull(accion)
        assertEquals(5, accion!!.canchaId) // Solo el Gimnasio (120) soporta 60 personas
        assertEquals(60, accion.cantidadAsistentes)
    }

    @Test
    fun memoriaDeContexto_resuelveRecintoDelTurnoAnterior() {
        val turno1 = MotorChatbotReservas.responder(
            consulta = "¿Cómo está el tenis?",
            esAdmin = false,
            nombreUsuario = "Cadete",
            correoUsuario = "cadete@escuelamilitar.cl",
            tipoSolicitante = "Cadete Escuela Militar",
            canchas = canchasPrueba,
            reservas = emptyList(),
            usuarios = usuariosPrueba
        )
        val contextoGuardado = turno1.nuevoContexto ?: ContextoConversacion()
        assertEquals(7, contextoGuardado.ultimaCanchaId)

        val turno2 = MotorChatbotReservas.responder(
            consulta = "Resérvalo mañana en la tarde",
            esAdmin = false,
            nombreUsuario = "Cadete",
            correoUsuario = "cadete@escuelamilitar.cl",
            tipoSolicitante = "Cadete Escuela Militar",
            canchas = canchasPrueba,
            reservas = emptyList(),
            usuarios = usuariosPrueba,
            contexto = contextoGuardado
        )

        val accion = turno2.accionInteractiva as? AccionChatInteractiva.ConfirmarReservaRapida
        assertNotNull(accion)
        assertEquals(7, accion!!.canchaId)
        assertTrue(accion.bloqueHorario in listOf("14:30 - 16:00", "16:15 - 17:45"))
    }

    @Test
    fun adminAprobarPendienteUnica_ofreceAprobarYRechazar() {
        val resp = MotorChatbotReservas.responder(
            consulta = "Aprobar solicitudes pendientes",
            esAdmin = true,
            nombreUsuario = "Oficial",
            correoUsuario = "admin@escuelamilitar.cl",
            tipoSolicitante = "Oficial",
            canchas = canchasPrueba,
            reservas = reservasPrueba,
            usuarios = usuariosPrueba
        )

        assertTrue(resp.accionInteractiva is AccionChatInteractiva.AprobarReservaChat)
        assertTrue(resp.accionSecundariaInteractiva is AccionChatInteractiva.RechazarReservaChat)
    }

    @Test
    fun adminRechazarConMotivo_extraeMotivoCorrectamente() {
        val resp = MotorChatbotReservas.responder(
            consulta = "Rechazar solicitud de fútbol por ceremonia oficial",
            esAdmin = true,
            nombreUsuario = "Oficial",
            correoUsuario = "admin@escuelamilitar.cl",
            tipoSolicitante = "Oficial",
            canchas = canchasPrueba,
            reservas = reservasPrueba,
            usuarios = usuariosPrueba
        )

        val accion = resp.accionInteractiva as? AccionChatInteractiva.RechazarReservaChat
        assertNotNull(accion)
        assertEquals(10, accion!!.reservaId)
        assertEquals("Ceremonia oficial", accion.motivo)
    }

    @Test
    fun adminConfirmarUsuariosPendientes_ofreceAccionDirecta() {
        val resp = MotorChatbotReservas.responder(
            consulta = "Confirmar usuarios pendientes",
            esAdmin = true,
            nombreUsuario = "Oficial",
            correoUsuario = "admin@escuelamilitar.cl",
            tipoSolicitante = "Oficial",
            canchas = canchasPrueba,
            reservas = reservasPrueba,
            usuarios = usuariosPrueba
        )

        val accion = resp.accionInteractiva as? AccionChatInteractiva.AprobarUsuarioChat
        assertNotNull(accion)
        assertEquals(7, accion!!.usuarioId)
    }

    @Test
    fun adminMantencionPorVozOTexto_extraeMotivoYAlternaEstado() {
        val resp = MotorChatbotReservas.responder(
            consulta = "Poner en mantención fútbol por lluvia intensa",
            esAdmin = true,
            nombreUsuario = "Oficial",
            correoUsuario = "admin@escuelamilitar.cl",
            tipoSolicitante = "Oficial",
            canchas = canchasPrueba,
            reservas = reservasPrueba,
            usuarios = usuariosPrueba
        )

        val accion = resp.accionInteractiva as? AccionChatInteractiva.CambiarMantencionCanchaChat
        assertNotNull(accion)
        assertEquals(1, accion!!.canchaId)
        assertTrue(accion.activarMantencion)
        assertEquals("Lluvia intensa", accion.motivo)
    }
}
