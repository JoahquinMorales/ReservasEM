package cl.duoc.reservasem

import android.content.Context
import cl.duoc.reservasem.model.CanchaModel
import cl.duoc.reservasem.model.UsuarioModel
import cl.duoc.reservasem.repository.DeportesRepository
import cl.duoc.reservasem.repository.PreferenciasRepository
import cl.duoc.reservasem.viewmodel.AdminViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var deportesRepository: DeportesRepository
    private lateinit var preferenciasRepository: PreferenciasRepository
    private lateinit var viewModel: AdminViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = mockk(relaxed = true)
        deportesRepository = mockk(relaxed = true)
        preferenciasRepository = mockk(relaxed = true)

        every { deportesRepository.todasLasCanchas } returns flowOf(emptyList())
        every { deportesRepository.todasLasReservas } returns flowOf(emptyList())
        every { deportesRepository.todosLosUsuarios } returns flowOf(emptyList())
        every { deportesRepository.todosLosEventos } returns flowOf(emptyList())
        every { deportesRepository.todaLaListaEspera } returns flowOf(emptyList())
        every { deportesRepository.todosLosPartidos } returns flowOf(emptyList())

        viewModel = AdminViewModel(context, deportesRepository, preferenciasRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun confirmarYRechazarYEliminarUsuario_delegaEnRepositorio() = runTest {
        val usuario = UsuarioModel(
            id = 4,
            correo = "aspirante@escuelamilitar.cl",
            contrasena = "clave_123",
            nombre = "Cadete Aspirante",
            rol = "CADETE",
            tipoSolicitante = "Cadete",
            estadoCuenta = "PENDIENTE"
        )

        viewModel.confirmarUsuario(usuario)
        viewModel.rechazarUsuario(usuario)
        viewModel.eliminarUsuario(4)
        advanceUntilIdle()

        coVerify { deportesRepository.actualizarUsuario(match { it.id == 4 && it.estadoCuenta == "APROBADO" }) }
        coVerify { deportesRepository.actualizarUsuario(match { it.id == 4 && it.estadoCuenta == "RECHAZADO" }) }
        coVerify { deportesRepository.eliminarUsuario(4) }
    }

    @Test
    fun guardarEstadoCanchaValidado_enMantencionSinMotivo_bloqueaPorValidacion() = runTest {
        val cancha = CanchaModel(1, "Estadio Militar", "Cancha", 44, false, "")
        var callbackEjecutado = false

        viewModel.inicializarEdicionCancha(cancha)
        viewModel.onEnMantencionChange(true)
        viewModel.onMotivoMantencionChange("")
        viewModel.guardarEstadoCanchaValidado(cancha) { callbackEjecutado = true }
        advanceUntilIdle()

        assertNotNull(viewModel.editarCanchaState.value.motivoError)
        assertFalse(callbackEjecutado)
        coVerify(exactly = 0) { deportesRepository.actualizarEstadoCancha(any()) }
    }

    @Test
    fun guardarEstadoCanchaValidado_conMotivoValido_guardaYEjecutaCallback() = runTest {
        val cancha = CanchaModel(1, "Estadio Militar", "Cancha", 44, false, "")
        coEvery { deportesRepository.actualizarEstadoCancha(any()) } returns emptyList()
        var callbackEjecutado = false

        viewModel.inicializarEdicionCancha(cancha)
        viewModel.onEnMantencionChange(true)
        viewModel.onMotivoMantencionChange("Mantención de iluminación LED")
        viewModel.guardarEstadoCanchaValidado(cancha) { callbackEjecutado = true }
        advanceUntilIdle()

        assertNull(viewModel.editarCanchaState.value.motivoError)
        assertTrue(viewModel.editarCanchaState.value.guardadoExito)
        assertTrue(callbackEjecutado)
        coVerify {
            deportesRepository.actualizarEstadoCancha(
                match { it.id == 1 && it.enMantencion && it.motivoMantencion == "Mantención de iluminación LED" }
            )
        }
    }
}
