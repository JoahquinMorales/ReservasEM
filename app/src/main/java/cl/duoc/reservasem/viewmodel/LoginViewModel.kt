package cl.duoc.reservasem.viewmodel

import android.content.Context
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.reservasem.DeportesApplication
import cl.duoc.reservasem.model.ErroresFormularioAuth
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.model.LoginUiState
import cl.duoc.reservasem.model.UsuarioModel
import cl.duoc.reservasem.model.Validadores
import cl.duoc.reservasem.repository.DeportesRepository
import cl.duoc.reservasem.repository.PreferenciasRepository
import cl.duoc.reservasem.ui.components.iniciarFlujoGoogleSignIn
import cl.duoc.reservasem.utils.BiometriaHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(
    private val deportesRepository: DeportesRepository,
    private val preferenciasRepository: PreferenciasRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onCorreoChange(nuevoCorreo: String) {
        _uiState.update { state ->
            state.copy(
                correo = nuevoCorreo,
                sugerirCrearCuenta = false,
                mensajeExito = null,
                errores = state.errores.copy(
                    correoError = Validadores.validarCorreo(nuevoCorreo),
                    generalError = null
                )
            )
        }
    }

    fun onClaveChange(nuevaClave: String) {
        _uiState.update { state ->
            state.copy(
                clave = nuevaClave,
                mensajeExito = null,
                errores = state.errores.copy(
                    claveError = Validadores.validarClave(nuevaClave),
                    generalError = null
                )
            )
        }
    }

    fun onNombreRegistroChange(nuevoNombre: String) {
        _uiState.update { state ->
            state.copy(
                nombreRegistro = nuevoNombre,
                mensajeExito = null,
                errores = state.errores.copy(
                    nombreError = Validadores.validarNombre(nuevoNombre),
                    generalError = null
                )
            )
        }
    }

    fun onGrupoInstitucionChange(nuevoGrupoId: String) {
        val grupo = Horarios.obtenerGrupoPorId(nuevoGrupoId)
        val entidadPorDefecto = when (nuevoGrupoId) {
            "MILITAR_EM" -> "Escuela Militar del Libertador Bernardo O'Higgins"
            "COLEGIO_EDUCACION" -> "Colegio / Institución Educativa en Convenio"
            "BENEFICENCIA_FUNDACION" -> "Fundación de Beneficencia / Acción Social"
            else -> "Federación / Entidad Deportiva en Convenio"
        }
        _uiState.update { state ->
            val tipoBase = if (nuevoGrupoId == "MILITAR_EM" && state.rolSeleccionado == "ADMIN") {
                "Oficial Escuela Militar"
            } else {
                grupo.tipos.firstOrNull() ?: "Cadete Escuela Militar"
            }
            state.copy(
                grupoInstitucionId = nuevoGrupoId,
                tipoSolicitanteRegistro = tipoBase,
                nombreEntidadInstitucion = entidadPorDefecto,
                errores = state.errores.copy(entidadError = null, generalError = null)
            )
        }
    }

    fun onTipoSolicitanteChange(tipo: String) {
        _uiState.update { it.copy(tipoSolicitanteRegistro = tipo) }
    }

    fun onNombreEntidadChange(entidad: String) {
        _uiState.update { state ->
            state.copy(
                nombreEntidadInstitucion = entidad,
                errores = state.errores.copy(
                    entidadError = Validadores.validarEntidadInstitucion(entidad),
                    generalError = null
                )
            )
        }
    }

    fun seleccionarRol(rol: String) {
        val rolNormalizado = cl.duoc.reservasem.model.FabricaRoles.normalizarCodigo(rol)
        _uiState.update { state ->
            val (grupo, tipoActualizado) = when (rolNormalizado) {
                "ADMIN" -> "MILITAR_EM" to "Oficial Escuela Militar"
                "INSTRUCTOR" -> "MILITAR_EM" to "Profesor / Instructor Militar"
                "EXTERNO" -> "COLEGIO_EDUCACION" to "Colegio / Establecimiento Escolar"
                else -> "MILITAR_EM" to "Cadete Escuela Militar"
            }
            state.copy(
                rolSeleccionado = rolNormalizado,
                grupoInstitucionId = grupo,
                tipoSolicitanteRegistro = tipoActualizado,
                errores = ErroresFormularioAuth(),
                sugerirCrearCuenta = false,
                mensajeExito = null
            )
        }
    }

    fun alternarModoRegistro(activarRegistro: Boolean) {
        _uiState.update {
            it.copy(
                modoRegistro = activarRegistro,
                errores = ErroresFormularioAuth(),
                sugerirCrearCuenta = false,
                mensajeExito = null
            )
        }
    }

    fun autocompletarCredencialesPorRol(rol: String) {
        when (cl.duoc.reservasem.model.FabricaRoles.normalizarCodigo(rol)) {
            "ADMIN" -> _uiState.update {
                it.copy(
                    correo = "admin@escuelamilitar.cl",
                    clave = "admin_2026",
                    rolSeleccionado = "ADMIN",
                    grupoInstitucionId = "MILITAR_EM",
                    modoRegistro = false,
                    mensajeExito = null,
                    errores = ErroresFormularioAuth()
                )
            }
            "INSTRUCTOR" -> _uiState.update {
                it.copy(
                    correo = "profesor.atletismo@escuelamilitar.cl",
                    clave = "profe_1234",
                    rolSeleccionado = "INSTRUCTOR",
                    grupoInstitucionId = "MILITAR_EM",
                    modoRegistro = false,
                    mensajeExito = null,
                    errores = ErroresFormularioAuth()
                )
            }
            "EXTERNO" -> _uiState.update {
                it.copy(
                    correo = "deportes.colegio@alcazar.cl",
                    clave = "colegio_2026",
                    rolSeleccionado = "EXTERNO",
                    grupoInstitucionId = "COLEGIO_EDUCACION",
                    modoRegistro = false,
                    mensajeExito = null,
                    errores = ErroresFormularioAuth()
                )
            }
            else -> _uiState.update {
                it.copy(
                    correo = "cadete@escuelamilitar.cl",
                    clave = "cadete_1234",
                    rolSeleccionado = "CADETE",
                    grupoInstitucionId = "MILITAR_EM",
                    modoRegistro = false,
                    mensajeExito = null,
                    errores = ErroresFormularioAuth()
                )
            }
        }
    }

    fun autocompletarCredencialesDemo(esAdmin: Boolean) {
        autocompletarCredencialesPorRol(if (esAdmin) "ADMIN" else "CADETE")
    }

    fun abrirDialogoRecuperar() {
        _uiState.update { state ->
            state.copy(
                mostrarDialogoRecuperar = true,
                correoRecuperacion = state.correo,
                nuevaClaveRecuperacion = "",
                confirmarClaveRecuperacion = "",
                errorRecuperacion = null
            )
        }
    }

    fun cerrarDialogoRecuperar() {
        _uiState.update {
            it.copy(
                mostrarDialogoRecuperar = false,
                errorRecuperacion = null,
                recuperandoClave = false
            )
        }
    }

    fun onCorreoRecuperacionChange(valor: String) {
        _uiState.update { it.copy(correoRecuperacion = valor, errorRecuperacion = null) }
    }

    fun onNuevaClaveRecuperacionChange(valor: String) {
        _uiState.update { it.copy(nuevaClaveRecuperacion = valor, errorRecuperacion = null) }
    }

    fun onConfirmarClaveRecuperacionChange(valor: String) {
        _uiState.update { it.copy(confirmarClaveRecuperacion = valor, errorRecuperacion = null) }
    }

    fun ejecutarRecuperacionContrasena() {
        val actual = _uiState.value
        val errorCorreo = Validadores.validarCorreo(actual.correoRecuperacion)
        if (errorCorreo != null) {
            _uiState.update { it.copy(errorRecuperacion = errorCorreo) }
            return
        }
        val errorClave = Validadores.validarClave(actual.nuevaClaveRecuperacion)
        if (errorClave != null) {
            _uiState.update { it.copy(errorRecuperacion = errorClave) }
            return
        }
        if (actual.nuevaClaveRecuperacion != actual.confirmarClaveRecuperacion) {
            _uiState.update { it.copy(errorRecuperacion = "Las contraseñas no coinciden.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(recuperandoClave = true, errorRecuperacion = null) }
            val resultado = deportesRepository.recuperarContrasenaConBackend(
                correo = actual.correoRecuperacion,
                nuevaContrasena = actual.nuevaClaveRecuperacion
            )
            resultado.fold(
                onSuccess = { msg ->
                    _uiState.update {
                        it.copy(
                            recuperandoClave = false,
                            mostrarDialogoRecuperar = false,
                            correo = actual.correoRecuperacion.trim().lowercase(),
                            clave = "",
                            mensajeExito = msg,
                            errores = ErroresFormularioAuth()
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            recuperandoClave = false,
                            errorRecuperacion = error.message ?: "No se pudo restablecer la contraseña."
                        )
                    }
                }
            )
        }
    }

    fun autocompletarDemoPorSector(grupoId: String) {
        when (grupoId) {
            "MILITAR_EM" -> _uiState.update {
                it.copy(
                    grupoInstitucionId = "MILITAR_EM",
                    tipoSolicitanteRegistro = "Cadete Escuela Militar",
                    nombreEntidadInstitucion = "Escuela Militar (1ra Compañía)",
                    correo = "cadete@escuelamilitar.cl",
                    clave = "cadete_1234",
                    rolSeleccionado = "USUARIO",
                    errores = ErroresFormularioAuth()
                )
            }
            "COLEGIO_EDUCACION" -> _uiState.update {
                it.copy(
                    grupoInstitucionId = "COLEGIO_EDUCACION",
                    tipoSolicitanteRegistro = "Colegio / Establecimiento Escolar",
                    nombreEntidadInstitucion = "Colegio Alcázar de Las Condes",
                    correo = "deportes.colegio@alcazar.cl",
                    clave = "colegio_2026",
                    rolSeleccionado = "USUARIO",
                    errores = ErroresFormularioAuth()
                )
            }
            "BENEFICENCIA_FUNDACION" -> _uiState.update {
                it.copy(
                    grupoInstitucionId = "BENEFICENCIA_FUNDACION",
                    tipoSolicitanteRegistro = "Fundación / Institución de Beneficencia",
                    nombreEntidadInstitucion = "Fundación Beneficencia Teletón / Señoras del Ejército",
                    correo = "convenio@beneficencia.cl",
                    clave = "social_2026",
                    rolSeleccionado = "USUARIO",
                    errores = ErroresFormularioAuth()
                )
            }
            "FEDERACION_EXTERNA" -> _uiState.update {
                it.copy(
                    grupoInstitucionId = "FEDERACION_EXTERNA",
                    tipoSolicitanteRegistro = "Federación / Asociación Deportiva Nacional",
                    nombreEntidadInstitucion = "Federación Atlética de Chile (FEDACHI)",
                    correo = "torneos@fedachi.cl",
                    clave = "deporte_2026",
                    rolSeleccionado = "USUARIO",
                    errores = ErroresFormularioAuth()
                )
            }
        }
    }

    fun iniciarSesion() {
        val actual = _uiState.value
        val errorCorreo = Validadores.validarCorreo(actual.correo)
        val errorClave = Validadores.validarClave(actual.clave)

        if (errorCorreo != null || errorClave != null) {
            _uiState.update {
                it.copy(
                    errores = ErroresFormularioAuth(
                        correoError = errorCorreo,
                        claveError = errorClave
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensajeExito = null) }
            val resultado = deportesRepository.autenticarUsuarioConBackend(actual.correo, actual.clave)
            resultado.fold(
                onSuccess = { usuarioAutenticado ->
                    preferenciasRepository.guardarSesion(
                        correo = usuarioAutenticado.correo,
                        nombre = usuarioAutenticado.nombre,
                        rol = usuarioAutenticado.rol,
                        tipoSolicitante = usuarioAutenticado.tipoSolicitante
                    )
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            loginExitoso = true,
                            rolSeleccionado = cl.duoc.reservasem.model.FabricaRoles.normalizarCodigo(usuarioAutenticado.rol)
                        )
                    }
                },
                onFailure = { error ->
                    val sugerirAlta = error is NoSuchElementException ||
                        (error.message?.contains("inválidas", ignoreCase = true) == true)
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            sugerirCrearCuenta = sugerirAlta,
                            errores = ErroresFormularioAuth(
                                generalError = error.message ?: "No se pudo iniciar sesión."
                            )
                        )
                    }
                }
            )
        }
    }

    fun registrarNuevoUsuario() {
        val actual = _uiState.value
        val errorNombre = Validadores.validarNombre(actual.nombreRegistro)
        val errorEntidad = Validadores.validarEntidadInstitucion(actual.nombreEntidadInstitucion)
        val errorCorreo = Validadores.validarCorreo(actual.correo)
        val errorClave = Validadores.validarClave(actual.clave)

        if (errorNombre != null || errorEntidad != null || errorCorreo != null || errorClave != null) {
            _uiState.update {
                it.copy(
                    errores = ErroresFormularioAuth(
                        nombreError = errorNombre,
                        entidadError = errorEntidad,
                        correoError = errorCorreo,
                        claveError = errorClave
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensajeExito = null) }
            val etiquetaEstamentoEInstitucion =
                "${actual.tipoSolicitanteRegistro} • ${actual.nombreEntidadInstitucion.trim()}"

            val nuevoUsuario = UsuarioModel(
                correo = actual.correo.trim().lowercase(),
                contrasena = actual.clave,
                nombre = actual.nombreRegistro.trim(),
                rol = actual.rolSeleccionado,
                tipoSolicitante = etiquetaEstamentoEInstitucion,
                estadoCuenta = "APROBADO"
            )
            val resultado = deportesRepository.registrarUsuarioConBackend(nuevoUsuario)
            resultado.fold(
                onSuccess = { registro ->
                    val guardado = registro.usuario
                    preferenciasRepository.guardarSesion(
                        correo = guardado.correo,
                        nombre = guardado.nombre,
                        rol = guardado.rol,
                        tipoSolicitante = guardado.tipoSolicitante
                    )
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            modoRegistro = false,
                            mensajeExito = registro.mensaje,
                            loginExitoso = true,
                            errores = ErroresFormularioAuth()
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            errores = ErroresFormularioAuth(
                                generalError = error.message ?: "Error al registrar la cuenta."
                            )
                        )
                    }
                }
            )
        }
    }

    fun iniciarSesionGoogle(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true) }
            iniciarFlujoGoogleSignIn(
                context = context,
                onCredencialObtenida = { correoGoogle, nombreGoogle ->
                    autenticarConGoogleEnRoom(correoGoogle, nombreGoogle)
                },
                onRequiereFallbackEvaluador = {
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            mostrarDialogoEvaluadorGoogle = true
                        )
                    }
                }
            )
        }
    }

    fun mostrarDialogoEvaluadorGoogle(mostrar: Boolean) {
        _uiState.update { it.copy(mostrarDialogoEvaluadorGoogle = mostrar) }
    }

    fun autenticarConGoogleEnRoom(correo: String, nombre: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mostrarDialogoEvaluadorGoogle = false) }
            val rol = _uiState.value.rolSeleccionado
            val usuario = deportesRepository.autenticarORegistrarConGoogle(
                correo = correo,
                nombre = nombre,
                rolSolicitado = rol
            )
            preferenciasRepository.guardarSesion(
                correo = usuario.correo,
                nombre = usuario.nombre,
                rol = usuario.rol,
                tipoSolicitante = usuario.tipoSolicitante
            )
            _uiState.update { it.copy(cargando = false, loginExitoso = true) }
        }
    }

    fun iniciarSesionConBiometria(context: Context, activity: FragmentActivity?) {
        if (activity == null) {
            _uiState.update {
                it.copy(
                    errores = ErroresFormularioAuth(
                        generalError = "No se pudo vincular la actividad para la autenticación biométrica."
                    )
                )
            }
            return
        }

        val (puede, motivo) = BiometriaHelper.puedeAutenticar(context)
        if (!puede) {
            _uiState.update {
                it.copy(
                    errores = ErroresFormularioAuth(
                        generalError = "Biometría no disponible: $motivo."
                    )
                )
            }
            return
        }

        BiometriaHelper.autenticar(
            activity = activity,
            titulo = "Acceso Biométrico • Reservas EM",
            subtitulo = "Confirme su huella o credencial para ingresar",
            onExito = {
                viewModelScope.launch {
                    val actual = _uiState.value
                    val ultimoCorreo = preferenciasRepository.ultimoCorreoFlow.first()
                    val correoObjetivo = when {
                        actual.correo.isNotBlank() -> actual.correo.trim()
                        ultimoCorreo.isNotBlank() -> ultimoCorreo
                        actual.rolSeleccionado == "ADMIN" -> "admin@escuelamilitar.cl"
                        else -> "cadete@escuelamilitar.cl"
                    }

                    val usuario = deportesRepository.buscarUsuarioPorCorreo(correoObjetivo)
                    if (usuario != null) {
                        if (usuario.estadoCuenta.uppercase() == "RECHAZADO") {
                            _uiState.update {
                                it.copy(
                                    errores = ErroresFormularioAuth(
                                        generalError = "Acceso denegado por administración para la cuenta $correoObjetivo."
                                    )
                                )
                            }
                            return@launch
                        }

                        preferenciasRepository.guardarSesion(
                            correo = usuario.correo,
                            nombre = usuario.nombre,
                            rol = usuario.rol,
                            tipoSolicitante = usuario.tipoSolicitante
                        )
                        _uiState.update {
                            it.copy(
                                cargando = false,
                                loginExitoso = true,
                                rolSeleccionado = usuario.rol
                            )
                        }
                    } else {
                        val rolDefecto = if (correoObjetivo.contains("admin")) "ADMIN" else "USUARIO"
                        val nombreDefecto = if (rolDefecto == "ADMIN") "Oficial Administrador EM" else "Cadete Escuela Militar"
                        val estamento = if (rolDefecto == "ADMIN") "Oficial Escuela Militar" else "Cadete Escuela Militar"
                        preferenciasRepository.guardarSesion(
                            correo = correoObjetivo,
                            nombre = nombreDefecto,
                            rol = rolDefecto,
                            tipoSolicitante = estamento
                        )
                        _uiState.update {
                            it.copy(
                                cargando = false,
                                loginExitoso = true,
                                rolSeleccionado = rolDefecto
                            )
                        }
                    }
                }
            },
            onError = { mensajeError ->
                _uiState.update {
                    it.copy(
                        errores = ErroresFormularioAuth(
                            generalError = mensajeError
                        )
                    )
                }
            }
        )
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = (this[APPLICATION_KEY] as DeportesApplication)
                LoginViewModel(
                    deportesRepository = app.deportesRepository,
                    preferenciasRepository = app.preferenciasRepository
                )
            }
        }
    }
}
