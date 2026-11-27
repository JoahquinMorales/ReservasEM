package cl.duoc.reservasem

import cl.duoc.reservasem.model.Validadores
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadoresTest {

    @Test
    fun validarNombre_conNombreValido_retornaNull() {
        val error = Validadores.validarNombre("Cadete Ignacio Silva")
        assertNull(error)
    }

    @Test
    fun validarNombre_conTextoVacio_retornaMensajeError() {
        val error = Validadores.validarNombre("   ")
        assertNotNull(error)
        assertEquals("El grado y nombre del solicitante es obligatorio", error)
    }

    @Test
    fun validarNombre_conMenosDe3Caracteres_retornaMensajeError() {
        val error = Validadores.validarNombre("Al")
        assertNotNull(error)
        assertEquals("Ingrese un nombre válido (mínimo 3 caracteres)", error)
    }

    @Test
    fun validarCorreo_conCorreoInstitucionalValido_retornaNull() {
        val error1 = Validadores.validarCorreo("cadete@escuelamilitar.cl")
        val error2 = Validadores.validarCorreo("admin@escuelamilitar.cl")
        val error3 = Validadores.validarCorreo("profesor.atletismo@escuelamilitar.cl")
        assertNull(error1)
        assertNull(error2)
        assertNull(error3)
    }

    @Test
    fun validarCorreo_conFormatoInvalido_retornaMensajeError() {
        val errorSinArroba = Validadores.validarCorreo("cadete.escuelamilitar.cl")
        val errorSinDominio = Validadores.validarCorreo("cadete@")
        val errorVacio = Validadores.validarCorreo("")

        assertNotNull(errorSinArroba)
        assertNotNull(errorSinDominio)
        assertNotNull(errorVacio)
        assertEquals("El correo electrónico institucional es obligatorio", errorVacio)
    }

    @Test
    fun validarClave_conClaveSegura_retornaNull() {
        val error1 = Validadores.validarClave("admin_2026")
        val error2 = Validadores.validarClave("cadete123")
        assertNull(error1)
        assertNull(error2)
    }

    @Test
    fun validarClave_conMenosDe5Caracteres_retornaMensajeError() {
        val error = Validadores.validarClave("1234")
        assertNotNull(error)
        assertEquals("La contraseña debe tener más de 4 caracteres (mínimo 5)", error)
    }

    @Test
    fun validarClave_sinNumerosNiSimbolos_retornaMensajeError() {
        val error = Validadores.validarClave("clavesincifras")
        assertNotNull(error)
        assertEquals("Debe incluir al menos un número o carácter especial (ej: _)", error)
    }

    @Test
    fun validarMotivo_conTextoValido_retornaNull() {
        val error = Validadores.validarMotivo("Entrenamiento de tiro y acondicionamiento")
        assertNull(error)
    }

    @Test
    fun validarMotivo_conTextoVacio_retornaMensajeError() {
        val error = Validadores.validarMotivo("")
        assertNotNull(error)
        assertEquals("El motivo o actividad deportiva no puede quedar vacío", error)
    }

    @Test
    fun validarMotivoMantencion_cuandoEstaEnMantencionYVacio_retornaError() {
        val errorVacio = Validadores.validarMotivoMantencion(enMantencion = true, motivo = "")
        assertNotNull(errorVacio)
        assertEquals("Debe especificar el motivo técnico para bloquear el recinto", errorVacio)
    }

    @Test
    fun validarMotivoMantencion_cuandoNoEstaEnMantencion_retornaNull() {
        val error = Validadores.validarMotivoMantencion(enMantencion = false, motivo = "")
        assertNull(error)
    }

    @Test
    fun validarIntegrantes_conDotacionValida_retornaNull() {
        val error = Validadores.validarIntegrantes("11")
        assertNull(error)
    }

    @Test
    fun validarIntegrantes_conMenosDeDos_retornaError() {
        val error = Validadores.validarIntegrantes("1")
        assertNotNull(error)
        assertEquals("La escuadra debe contar con al menos 2 integrantes", error)
    }

    @Test
    fun validarIntegrantes_conTextoNoNumerico_retornaError() {
        val error = Validadores.validarIntegrantes("once")
        assertNotNull(error)
        assertEquals("Ingrese un número entero válido", error)
    }

    @Test
    fun validarTerminos_conAceptacion_retornaNull() {
        assertNull(Validadores.validarTerminos(true))
        assertNotNull(Validadores.validarTerminos(false))
    }
}
