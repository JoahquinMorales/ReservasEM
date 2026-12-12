package cl.duoc.reservasem

import cl.duoc.reservasem.model.UsuarioModel
import cl.duoc.reservasem.repository.DeportesRepository
import cl.duoc.reservasem.repository.PreferenciasRepository
import cl.duoc.reservasem.viewmodel.LoginViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var deportesRepository: DeportesRepository
    private lateinit var preferenciasRepository: PreferenciasRepository
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        deportesRepository = mockk(relaxed = true)
        preferenciasRepository = mockk(relaxed = true)
        viewModel = LoginViewModel(deportesRepository, preferenciasRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun seleccionarRolYAutocompletarDemo_soportaCuatroRoles() {
        viewModel.autocompletarCredencialesPorRol("ADMIN")
        assertEquals("ADMIN", viewModel.uiState.value.rolSeleccionado)
        assertEquals("admin@escuelamilitar.cl", viewModel.uiState.value.correo)

        viewModel.autocompletarCredencialesPorRol("INSTRUCTOR")
        assertEquals("INSTRUCTOR", viewModel.uiState.value.rolSeleccionado)
        assertEquals("profesor.atletismo@escuelamilitar.cl", viewModel.uiState.value.correo)

        viewModel.autocompletarCredencialesPorRol("EXTERNO")
        assertEquals("EXTERNO", viewModel.uiState.value.rolSeleccionado)
        assertEquals("deportes.colegio@alcazar.cl", viewModel.uiState.value.correo)

        viewModel.autocompletarCredencialesPorRol("CADETE")
        assertEquals("CADETE", viewModel.uiState.value.rolSeleccionado)
        assertEquals("cadete@escuelamilitar.cl", viewModel.uiState.value.correo)
    }

    @Test
    fun iniciarSesion_conCamposInvalidos_muestraErroresSinLlamarRepositorio() = runTest {
        viewModel.onCorreoChange("correo_malo")
        viewModel.onClaveChange("123")
        viewModel.iniciarSesion()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errores.correoError)
        assertNotNull(viewModel.uiState.value.errores.claveError)
        assertFalse(viewModel.uiState.value.loginExitoso)
        coVerify(exactly = 0) { deportesRepository.autenticarUsuarioConBackend(any(), any()) }
    }

    @Test
    fun iniciarSesion_exitoso_guardaSesionYActualizaRol() = runTest {
        val usuario = UsuarioModel(
            id = 3,
            correo = "profesor.atletismo@escuelamilitar.cl",
            contrasena = "profe_1234",
            nombre = "Prof. Carlos Valdivia",
            rol = "INSTRUCTOR",
            tipoSolicitante = "Profesor Militar"
        )
        coEvery {
            deportesRepository.autenticarUsuarioConBackend("profesor.atletismo@escuelamilitar.cl", "profe_1234")
        } returns Result.success(usuario)

        viewModel.onCorreoChange("profesor.atletismo@escuelamilitar.cl")
        viewModel.onClaveChange("profe_1234")
        viewModel.iniciarSesion()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.loginExitoso)
        assertEquals("INSTRUCTOR", viewModel.uiState.value.rolSeleccionado)
        coVerify {
            preferenciasRepository.guardarSesion(
                correo = "profesor.atletismo@escuelamilitar.cl",
                nombre = "Prof. Carlos Valdivia",
                rol = "INSTRUCTOR",
                tipoSolicitante = "Profesor Militar"
            )
        }
    }

    @Test
    fun iniciarSesion_credencialesInvalidas_muestraErrorYSugiereCrearCuenta() = runTest {
        coEvery {
            deportesRepository.autenticarUsuarioConBackend(any(), any())
        } returns Result.failure(IllegalArgumentException("Credenciales inválidas"))

        viewModel.onCorreoChange("desconocido@escuelamilitar.cl")
        viewModel.onClaveChange("clave_123")
        viewModel.iniciarSesion()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.loginExitoso)
        assertTrue(viewModel.uiState.value.sugerirCrearCuenta)
        assertEquals("Credenciales inválidas", viewModel.uiState.value.errores.generalError)
    }

    @Test
    fun registrarNuevoUsuario_exitoso_iniciaSesionYGuardaPreferencias() = runTest {
        val usuarioCreado = UsuarioModel(
            id = 20,
            correo = "nuevo.externo@colegio.cl",
            contrasena = "clave_2026",
            nombre = "Coordinador Nuevo",
            rol = "EXTERNO",
            tipoSolicitante = "Colegio / Establecimiento Escolar • Colegio Prueba"
        )
        coEvery { deportesRepository.registrarUsuarioConBackend(any()) } returns Result.success(
            DeportesRepository.ResultadoRegistroUsuario(
                usuario = usuarioCreado,
                guardadoEnServidor = true,
                mensaje = "Cuenta registrada exitosamente"
            )
        )

        viewModel.alternarModoRegistro(true)
        viewModel.seleccionarRol("EXTERNO")
        viewModel.onNombreEntidadChange("Colegio Prueba")
        viewModel.onNombreRegistroChange("Coordinador Nuevo")
        viewModel.onCorreoChange("nuevo.externo@colegio.cl")
        viewModel.onClaveChange("clave_2026")
        viewModel.registrarNuevoUsuario()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.loginExitoso)
        assertEquals("Cuenta registrada exitosamente", viewModel.uiState.value.mensajeExito)
        coVerify { preferenciasRepository.guardarSesion(any(), any(), "EXTERNO", any()) }
    }

    @Test
    fun recuperarContrasena_clavesNoCoinciden_retornaErrorValidacion() = runTest {
        viewModel.abrirDialogoRecuperar()
        viewModel.onCorreoRecuperacionChange("cadete@escuelamilitar.cl")
        viewModel.onNuevaClaveRecuperacionChange("nuevaClave1")
        viewModel.onConfirmarClaveRecuperacionChange("otraClave2")
        viewModel.ejecutarRecuperacionContrasena()
        advanceUntilIdle()

        assertEquals("Las contraseñas no coinciden.", viewModel.uiState.value.errorRecuperacion)
        assertTrue(viewModel.uiState.value.mostrarDialogoRecuperar)
    }

    @Test
    fun recuperarContrasena_exitoso_cierraDialogoYMuestraMensajeExito() = runTest {
        coEvery {
            deportesRepository.recuperarContrasenaConBackend("cadete@escuelamilitar.cl", "nuevaClave9")
        } returns Result.success("Contraseña restablecida exitosamente.")

        viewModel.abrirDialogoRecuperar()
        viewModel.onCorreoRecuperacionChange("cadete@escuelamilitar.cl")
        viewModel.onNuevaClaveRecuperacionChange("nuevaClave9")
        viewModel.onConfirmarClaveRecuperacionChange("nuevaClave9")
        viewModel.ejecutarRecuperacionContrasena()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.mostrarDialogoRecuperar)
        assertNull(viewModel.uiState.value.errorRecuperacion)
        assertEquals("Contraseña restablecida exitosamente.", viewModel.uiState.value.mensajeExito)
    }
}
