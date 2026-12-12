package cl.duoc.reservasem

import cl.duoc.reservasem.model.CanchaModel
import cl.duoc.reservasem.model.FabricaRoles
import cl.duoc.reservasem.model.PerfilRolUsuario
import cl.duoc.reservasem.model.RolCadete
import cl.duoc.reservasem.model.RolExternoConvenio
import cl.duoc.reservasem.model.RolInstructor
import cl.duoc.reservasem.model.RolOficialAdmin
import cl.duoc.reservasem.navigation.Rutas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RolPoliticaTest {

    private val canchaEstandar = CanchaModel(
        id = 1,
        nombre = "Cancha de Fútbol Principal",
        categoria = "Cancha",
        capacidad = 44,
        enMantencion = false,
        motivoMantencion = ""
    )

    private val canchaTactica = CanchaModel(
        id = 9,
        nombre = "Polígono de Tiro Deportivo Cubierto",
        categoria = "Polígono",
        capacidad = 20,
        enMantencion = false,
        motivoMantencion = ""
    )

    private val canchaMantencion = canchaEstandar.copy(
        enMantencion = true,
        motivoMantencion = "Mantención de césped"
    )

    @Test
    fun fabricaRoles_retornaLosCuatroRolesPolimorficos() {
        val roles: List<PerfilRolUsuario> = FabricaRoles.todosLosRoles()
        assertEquals(4, roles.size)
        assertTrue(FabricaRoles.obtenerPerfil("ADMIN") is RolOficialAdmin)
        assertTrue(FabricaRoles.obtenerPerfil("INSTRUCTOR") is RolInstructor)
        assertTrue(FabricaRoles.obtenerPerfil("CADETE") is RolCadete)
        assertTrue(FabricaRoles.obtenerPerfil("EXTERNO") is RolExternoConvenio)
        // Compatibilidad con rol histórico USUARIO
        assertTrue(FabricaRoles.obtenerPerfil("USUARIO") is RolCadete)
    }

    @Test
    fun rolAdmin_tienePrivilegiosCompletosYRutaAdmin() {
        val admin = FabricaRoles.obtenerPerfil("ADMIN")
        assertEquals(Rutas.HOME_ADMIN, admin.rutaInicio())
        assertTrue(admin.puedeAprobarReservas)
        assertTrue(admin.puedeGestionarCanchas)
        assertTrue(admin.puedeGestionarUsuarios)
        assertTrue(admin.puedeCrearEventos)
        assertTrue(admin.puedeVerReportes)
        val eval = admin.evaluarReserva(canchaTactica, 4)
        assertTrue(eval.permitido)
        assertTrue(eval.aprobacionPrioritaria)
    }

    @Test
    fun rolInstructor_puedeCrearEventosYReservarRecintoTacticoHasta4Semanas() {
        val instructor = FabricaRoles.obtenerPerfil("INSTRUCTOR")
        assertEquals(Rutas.HOME_CADETE, instructor.rutaInicio())
        assertTrue(instructor.puedeCrearEventos)
        assertFalse(instructor.puedeAprobarReservas)
        assertFalse(instructor.puedeGestionarUsuarios)
        val eval = instructor.evaluarReserva(canchaTactica, 4)
        assertTrue(eval.permitido)
        assertTrue(eval.aprobacionPrioritaria)
    }

    @Test
    fun rolCadete_permiteHasta2SemanasYRechaza4Semanas() {
        val cadete = FabricaRoles.obtenerPerfil("CADETE")
        assertFalse(cadete.puedeCrearEventos)
        assertTrue(cadete.evaluarReserva(canchaEstandar, 2).permitido)
        val evalExcedida = cadete.evaluarReserva(canchaEstandar, 4)
        assertFalse(evalExcedida.permitido)
        assertNotNull(evalExcedida.mensajeReglamentario)
    }

    @Test
    fun rolExterno_restringeRecintoTacticoYRecurrencia() {
        val externo = FabricaRoles.obtenerPerfil("EXTERNO")
        assertFalse(externo.puedeReservarRecurrente)
        assertTrue(externo.evaluarReserva(canchaEstandar, 1).permitido)

        val evalTactica = externo.evaluarReserva(canchaTactica, 1)
        assertFalse(evalTactica.permitido)
        assertTrue(evalTactica.mensajeReglamentario!!.contains("restringido", ignoreCase = true))

        val evalRecurrente = externo.evaluarReserva(canchaEstandar, 2)
        assertFalse(evalRecurrente.permitido)
    }

    @Test
    fun todosLosRoles_bloqueanCanchaEnMantencion() {
        FabricaRoles.todosLosRoles().forEach { rol ->
            val eval = rol.evaluarReserva(canchaMantencion, 1)
            assertFalse("Rol ${rol.codigoRol} debe rechazar cancha en mantención", eval.permitido)
            assertTrue(rol.permisosResumen().isNotEmpty())
        }
    }
}
