package cl.duoc.reservasem

import cl.duoc.reservasem.model.SesionActivaUiState
import cl.duoc.reservasem.model.UsuarioModel
import cl.duoc.reservasem.repository.DeportesRepository
import cl.duoc.reservasem.repository.PreferenciasRepository
import cl.duoc.reservasem.viewmodel.AppViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
class AppViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var preferenciasRepository: PreferenciasRepository
    private lateinit var deportesRepository: DeportesRepository
    private lateinit var sesionFlow: MutableStateFlow<SesionActivaUiState>
    private lateinit var mantencionFlow: MutableStateFlow<Boolean>

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        preferenciasRepository = mockk(relaxed = true)
        deportesRepository = mockk(relaxed = true)
        sesionFlow = MutableStateFlow(
            SesionActivaUiState(
                sesionIniciada = true,
                correo = "cadete@escuelamilitar.cl",
                nombre = "Cadete Ignacio Rojas",
                rol = "CADETE",
                tipoSolicitante = "Cadete Escuela Militar • 1ra Compañía"
            )
        )
        mantencionFlow = MutableStateFlow(false)
        every { preferenciasRepository.sesionFlow } returns sesionFlow
        every { preferenciasRepository.modoMantencionFlow } returns mantencionFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun init_cargaSesionYPueblaBaseDeDatos() = runTest {
        val viewModel = AppViewModel(preferenciasRepository, deportesRepository)
        advanceUntilIdle()

        assertFalse(viewModel.estaCargandoSesion.value)
        assertEquals(false, viewModel.modoMantencionActivo.value)
        coVerify { deportesRepository.poblarBaseDatosInicialSiVacia() }
    }

    @Test
    fun actualizarPerfilUsuario_exitoso_sincronizaRepositorioYSesion() = runTest {
        val usuarioActualizado = UsuarioModel(
            id = 2,
            correo = "cadete@escuelamilitar.cl",
            contrasena = "nueva_clave9",
            nombre = "Cadete 4to Año Ignacio",
            rol = "CADETE",
            tipoSolicitante = "Cadete Escuela Militar • 3ra Compañía"
        )
        coEvery {
            deportesRepository.actualizarPerfilConBackend(
                correo = "cadete@escuelamilitar.cl",
                nuevoNombre = "Cadete 4to Año Ignacio",
                nuevoTipoSolicitante = "Cadete Escuela Militar • 3ra Compañía",
                nuevaContrasena = "nueva_clave9"
            )
        } returns Result.success(usuarioActualizado)

        val viewModel = AppViewModel(preferenciasRepository, deportesRepository)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.sesionState.collect()
        }
        advanceUntilIdle()

        viewModel.actualizarPerfilUsuario(
            nuevoNombre = "Cadete 4to Año Ignacio",
            nuevoTipoSolicitante = "Cadete Escuela Militar • 3ra Compañía",
            nuevaContrasena = "nueva_clave9"
        )
        advanceUntilIdle()

        assertNull(viewModel.errorPerfil.value)
        assertNotNull(viewModel.mensajePerfil.value)
        coVerify {
            preferenciasRepository.guardarSesion(
                correo = "cadete@escuelamilitar.cl",
                nombre = "Cadete 4to Año Ignacio",
                rol = "CADETE",
                tipoSolicitante = "Cadete Escuela Militar • 3ra Compañía"
            )
        }
        collectJob.cancel()
    }

    @Test
    fun actualizarPerfilUsuario_conNombreCorto_rechazaPorValidacion() = runTest {
        val viewModel = AppViewModel(preferenciasRepository, deportesRepository)
        advanceUntilIdle()

        viewModel.actualizarPerfilUsuario("Ab", "Escuela Militar", "")
        advanceUntilIdle()

        assertNotNull(viewModel.errorPerfil.value)
        coVerify(exactly = 0) { deportesRepository.actualizarPerfilConBackend(any(), any(), any(), any()) }
    }

    @Test
    fun alternarPreferenciasYCerrarSesion_invocaPreferenciasRepository() = runTest {
        val viewModel = AppViewModel(preferenciasRepository, deportesRepository)
        advanceUntilIdle()

        viewModel.cambiarModoOscuro(true)
        viewModel.cambiarNotificaciones(false)
        viewModel.cambiarBiometria(true)
        viewModel.alternarModoMantencion()
        viewModel.cerrarSesion()
        advanceUntilIdle()

        assertTrue(viewModel.modoMantencionActivo.value == true)
        coVerify { preferenciasRepository.cambiarModoOscuro(true) }
        coVerify { preferenciasRepository.cambiarNotificaciones(false) }
        coVerify { preferenciasRepository.cambiarBiometria(true) }
        coVerify { preferenciasRepository.guardarModoMantencion(true) }
        coVerify { preferenciasRepository.cerrarSesion() }
    }
}
