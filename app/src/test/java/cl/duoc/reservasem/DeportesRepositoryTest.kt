package cl.duoc.reservasem

import cl.duoc.reservasem.data.AppDao
import cl.duoc.reservasem.model.CanchaModel
import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.model.UsuarioModel
import cl.duoc.reservasem.network.AuthResponseDto
import cl.duoc.reservasem.network.CanchaDto
import cl.duoc.reservasem.network.RecuperarContrasenaResponseDto
import cl.duoc.reservasem.network.SpringBootApiServicio
import cl.duoc.reservasem.network.UsuarioDto
import cl.duoc.reservasem.repository.DeportesRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class DeportesRepositoryTest {

    private lateinit var appDao: AppDao
    private lateinit var apiServicio: SpringBootApiServicio
    private lateinit var repository: DeportesRepository

    private val usuarioDemo = UsuarioModel(
        id = 2,
        correo = "cadete@escuelamilitar.cl",
        contrasena = "cadete_1234",
        nombre = "Cadete Ignacio Rojas",
        rol = "CADETE",
        tipoSolicitante = "Cadete Escuela Militar",
        estadoCuenta = "APROBADO"
    )

    @Before
    fun setUp() {
        appDao = mockk(relaxed = true)
        apiServicio = mockk(relaxed = true)

        every { appDao.obtenerTodasLasCanchas() } returns flowOf(emptyList())
        every { appDao.obtenerTodasLasReservas() } returns flowOf(emptyList())
        every { appDao.obtenerTodosLosUsuarios() } returns flowOf(emptyList())
        every { appDao.obtenerTodosLosEventos() } returns flowOf(emptyList())
        every { appDao.obtenerTodosLosEquipos() } returns flowOf(emptyList())
        every { appDao.obtenerTodaLaListaEspera() } returns flowOf(emptyList())
        every { appDao.obtenerTodasLasNotificaciones() } returns flowOf(emptyList())
        every { appDao.obtenerTodosLosPartidos() } returns flowOf(emptyList())

        repository = DeportesRepository(appDao = appDao, apiServicio = apiServicio)
    }

    @Test
    fun autenticarUsuarioConBackend_onlineExitoso_sincronizaEnRoom() = runTest {
        val dto = UsuarioDto(
            id = 2,
            correo = "cadete@escuelamilitar.cl",
            nombre = "Cadete Ignacio Rojas",
            rol = "CADETE",
            tipoSolicitante = "Cadete Escuela Militar",
            estadoCuenta = "APROBADO"
        )
        coEvery { apiServicio.autenticar(any()) } returns Response.success(
            AuthResponseDto("token-123", dto, "OK")
        )
        coEvery { appDao.buscarUsuarioPorCorreo("cadete@escuelamilitar.cl") } returns usuarioDemo

        val resultado = repository.autenticarUsuarioConBackend("cadete@escuelamilitar.cl", "cadete_1234")

        assertTrue(resultado.isSuccess)
        assertEquals("CADETE", resultado.getOrThrow().rol)
        coVerify { appDao.actualizarUsuario(any()) }
    }

    @Test
    fun autenticarUsuarioConBackend_sinConexion_usaRespaldoOfflineRoom() = runTest {
        coEvery { apiServicio.autenticar(any()) } throws IOException("Sin red")
        coEvery { appDao.buscarUsuarioPorCorreo("cadete@escuelamilitar.cl") } returns usuarioDemo
        coEvery { appDao.validarLogin("cadete@escuelamilitar.cl", "cadete_1234") } returns usuarioDemo

        val resultado = repository.autenticarUsuarioConBackend("cadete@escuelamilitar.cl", "cadete_1234")

        assertTrue(resultado.isSuccess)
        assertEquals("Cadete Ignacio Rojas", resultado.getOrThrow().nombre)
    }

    @Test
    fun autenticarUsuarioConBackend_http401_retornaErrorCredenciales() = runTest {
        val errorBody = """{"error":"Credenciales inválidas"}""".toResponseBody("application/json".toMediaType())
        coEvery { apiServicio.autenticar(any()) } returns Response.error(401, errorBody)

        val resultado = repository.autenticarUsuarioConBackend("cadete@escuelamilitar.cl", "malaclave")

        assertTrue(resultado.isFailure)
        assertTrue(resultado.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun registrarUsuarioConBackend_onlineExitoso_guardaLocalYRemoto() = runTest {
        val dto = UsuarioDto(
            id = 10,
            correo = "nuevo@escuelamilitar.cl",
            nombre = "Instructor Nuevo",
            rol = "INSTRUCTOR",
            tipoSolicitante = "Profesor Militar",
            estadoCuenta = "APROBADO"
        )
        coEvery { apiServicio.registrar(any()) } returns Response.success(
            AuthResponseDto("tok", dto, "Registrado en servidor")
        )
        coEvery { appDao.buscarUsuarioPorCorreo("nuevo@escuelamilitar.cl") } returns null
        coEvery { appDao.insertarUsuario(any()) } returns 10L

        val res = repository.registrarUsuarioConBackend(
            usuarioDemo.copy(id = 0, correo = "nuevo@escuelamilitar.cl", rol = "INSTRUCTOR")
        )

        assertTrue(res.isSuccess)
        assertTrue(res.getOrThrow().guardadoEnServidor)
        assertEquals("INSTRUCTOR", res.getOrThrow().usuario.rol)
    }

    @Test
    fun registrarUsuarioConBackend_sinConexion_creaEnModoOffline() = runTest {
        coEvery { apiServicio.registrar(any()) } throws IOException("Timeout")
        coEvery { appDao.buscarUsuarioPorCorreo("offline@escuelamilitar.cl") } returns null
        coEvery { appDao.insertarUsuario(any()) } returns 11L

        val res = repository.registrarUsuarioConBackend(
            usuarioDemo.copy(id = 0, correo = "offline@escuelamilitar.cl")
        )

        assertTrue(res.isSuccess)
        assertEquals(false, res.getOrThrow().guardadoEnServidor)
    }

    @Test
    fun recuperarContrasenaConBackend_onlineExitoso_actualizaRoom() = runTest {
        coEvery { apiServicio.recuperarContrasena(any()) } returns Response.success(
            RecuperarContrasenaResponseDto("Contraseña restablecida en servidor", null)
        )
        coEvery { appDao.buscarUsuarioPorCorreo("cadete@escuelamilitar.cl") } returns usuarioDemo

        val res = repository.recuperarContrasenaConBackend("cadete@escuelamilitar.cl", "nuevaClave99")

        assertTrue(res.isSuccess)
        coVerify { appDao.actualizarUsuario(match { it.contrasena == "nuevaClave99" }) }
    }

    @Test
    fun recuperarContrasenaConBackend_offline_actualizaRoomLocal() = runTest {
        coEvery { apiServicio.recuperarContrasena(any()) } throws IOException("Sin red")
        coEvery { appDao.buscarUsuarioPorCorreo("cadete@escuelamilitar.cl") } returns usuarioDemo

        val res = repository.recuperarContrasenaConBackend("cadete@escuelamilitar.cl", "offline99")

        assertTrue(res.isSuccess)
        assertTrue(res.getOrThrow().contains("Offline-First"))
        coVerify { appDao.actualizarUsuario(match { it.contrasena == "offline99" }) }
    }

    @Test
    fun actualizarPerfilConBackend_online_actualizaNombreYEstamento() = runTest {
        val dtoActualizado = UsuarioDto(
            id = 2,
            correo = "cadete@escuelamilitar.cl",
            nombre = "Cadete Mayor Ignacio",
            rol = "CADETE",
            tipoSolicitante = "Cadete Escuela Militar • 2da Compañía",
            estadoCuenta = "APROBADO"
        )
        coEvery { apiServicio.actualizarPerfil(any()) } returns Response.success(dtoActualizado)
        coEvery { appDao.buscarUsuarioPorCorreo("cadete@escuelamilitar.cl") } returns usuarioDemo

        val res = repository.actualizarPerfilConBackend(
            correo = "cadete@escuelamilitar.cl",
            nuevoNombre = "Cadete Mayor Ignacio",
            nuevoTipoSolicitante = "Cadete Escuela Militar • 2da Compañía"
        )

        assertTrue(res.isSuccess)
        assertEquals("Cadete Mayor Ignacio", res.getOrThrow().nombre)
        coVerify { appDao.actualizarUsuario(match { it.nombre == "Cadete Mayor Ignacio" }) }
    }

    @Test
    fun eliminarUsuario_enviaDeleteAlBackendYEliminaEnRoom() = runTest {
        coEvery { apiServicio.eliminarUsuarioAuth(id = 7L, eliminadoPor = any()) } returns Response.success(Unit)

        repository.eliminarUsuario(7)

        coVerify { apiServicio.eliminarUsuarioAuth(id = 7L, eliminadoPor = any()) }
        coVerify { appDao.eliminarUsuarioPorId(7) }
    }

    @Test
    fun actualizarEstadoCancha_enMantencion_enviaPatchYNotificaReservasActivas() = runTest {
        val cancha = CanchaModel(
            id = 3,
            nombre = "Pista Atlética",
            categoria = "Pista",
            capacidad = 80,
            enMantencion = true,
            motivoMantencion = "Reparación pista"
        )
        val reservaAfectada = ReservaModel(
            id = 50,
            canchaId = 3,
            nombreCancha = "Pista Atlética",
            correoUsuario = "cadete@escuelamilitar.cl",
            nombreSolicitante = "Cadete Ignacio",
            tipoSolicitante = "Cadete",
            diaSemana = "Lunes",
            bloqueHorario = "08:00 - 09:30",
            motivoActividad = "Trote",
            estado = "PENDIENTE"
        )
        coEvery { apiServicio.actualizarMantencionCancha(3, true, "Reparación pista") } returns Response.success(
            CanchaDto(3, "Pista Atlética", "Pista", "Estadio", 80, true, "Reparación pista")
        )
        coEvery { appDao.obtenerReservasActivasDeCancha(3) } returns listOf(reservaAfectada)

        val afectadas = repository.actualizarEstadoCancha(cancha)

        assertEquals(1, afectadas.size)
        coVerify { apiServicio.actualizarMantencionCancha(3, true, "Reparación pista") }
        coVerify { appDao.actualizarCancha(cancha) }
        coVerify {
            appDao.insertarNotificacion(match { it.tipo == "MANTENCION" && it.reservaId == 50 })
        }
    }

    @Test
    fun poblarBaseDatosInicialSiVacia_insertaDatosCuandoEstaVacia() = runTest {
        coEvery { appDao.contarUsuarios() } returns 0
        coEvery { appDao.contarCanchas() } returns 0
        coEvery { appDao.contarReservas() } returns 0
        coEvery { appDao.contarEventos() } returns 0
        coEvery { appDao.contarPartidos() } returns 0
        coEvery { appDao.contarNotificaciones() } returns 0

        repository.poblarBaseDatosInicialSiVacia()

        coVerify { appDao.insertarUsuariosIniciales(any()) }
        coVerify { appDao.insertarCanchas(any()) }
        coVerify { appDao.insertarReservasIniciales(any()) }
        coVerify { appDao.insertarEventosIniciales(any()) }
    }
}
