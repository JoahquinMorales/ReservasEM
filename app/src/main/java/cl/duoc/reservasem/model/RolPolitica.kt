package cl.duoc.reservasem.model

import cl.duoc.reservasem.navigation.Rutas

/**
 * Resultado polimórfico de la evaluación de reglas de negocio según el rol del usuario.
 */
data class ResultadoEvaluacionRol(
    val permitido: Boolean,
    val mensajeReglamentario: String? = null,
    val aprobacionPrioritaria: Boolean = false
)

/**
 * Clase base abstracta (POO: Abstracción + Herencia + Polimorfismo) que define
 * los privilegios, restricciones de recintos y reglas operativas de los 4 roles
 * institucionales de ReservasEM.
 */
abstract class PerfilRolUsuario {
    abstract val codigoRol: String
    abstract val nombreVisible: String
    abstract val descripcionPrivilegios: String

    open val puedeAprobarReservas: Boolean = false
    open val puedeGestionarCanchas: Boolean = false
    open val puedeGestionarUsuarios: Boolean = false
    open val puedeCrearEventos: Boolean = false
    open val puedeVerReportes: Boolean = false
    open val puedeReservarRecurrente: Boolean = false
    open val limiteSemanasRecurrencia: Int = 1
    open val prioridadAprobacion: Int = 1

    /**
     * Ruta inicial de navegación resuelta polimórficamente según rol.
     */
    open fun rutaInicio(): String = Rutas.HOME_CADETE

    /**
     * Evalúa si el rol actual está autorizado para reservar un recinto y recurrencia dados.
     */
    open fun evaluarReserva(
        cancha: CanchaModel,
        semanasSolicitadas: Int
    ): ResultadoEvaluacionRol {
        if (cancha.enMantencion) {
            return ResultadoEvaluacionRol(
                permitido = false,
                mensajeReglamentario = "Recinto bloqueado por mantención: ${cancha.motivoMantencion.ifBlank { "Sin detalle" }}"
            )
        }
        if (semanasSolicitadas > limiteSemanasRecurrencia) {
            return ResultadoEvaluacionRol(
                permitido = false,
                mensajeReglamentario = "El rol $nombreVisible permite un máximo de $limiteSemanasRecurrencia semana(s) por solicitud."
            )
        }
        return ResultadoEvaluacionRol(permitido = true)
    }

    /**
     * Lista legible de permisos del rol para mostrar en Perfil y Login.
     */
    abstract fun permisosResumen(): List<String>

    protected fun esRecintoTacticoRestringido(cancha: CanchaModel): Boolean {
        val categoria = cancha.categoria.lowercase()
        val nombre = cancha.nombre.lowercase()
        return categoria.contains("polígono") ||
            categoria.contains("poligono") ||
            nombre.contains("polígono") ||
            nombre.contains("tiro") ||
            nombre.contains("pentatlón") ||
            nombre.contains("pentatlon") ||
            nombre.contains("obstáculos")
    }
}

/**
 * Rol 1: Oficial Administrador (Jefatura de Deportes EM).
 * Control total de recintos, solicitudes, usuarios, torneos y reportes.
 */
class RolOficialAdmin : PerfilRolUsuario() {
    override val codigoRol: String = "ADMIN"
    override val nombreVisible: String = "Oficial Administrador"
    override val descripcionPrivilegios: String = "Control total de reservas, usuarios, mantención de canchas, eventos y reportes."
    override val puedeAprobarReservas: Boolean = true
    override val puedeGestionarCanchas: Boolean = true
    override val puedeGestionarUsuarios: Boolean = true
    override val puedeCrearEventos: Boolean = true
    override val puedeVerReportes: Boolean = true
    override val puedeReservarRecurrente: Boolean = true
    override val limiteSemanasRecurrencia: Int = 4
    override val prioridadAprobacion: Int = 4

    override fun rutaInicio(): String = Rutas.HOME_ADMIN

    override fun evaluarReserva(cancha: CanchaModel, semanasSolicitadas: Int): ResultadoEvaluacionRol {
        val base = super.evaluarReserva(cancha, semanasSolicitadas)
        return if (base.permitido) base.copy(aprobacionPrioritaria = true) else base
    }

    override fun permisosResumen(): List<String> = listOf(
        "Aprobar o rechazar solicitudes de reserva",
        "Habilitar o bloquear canchas por mantención",
        "Gestionar, aprobar y eliminar cuentas de usuarios",
        "Crear torneos institucionales y exportar reportes"
    )
}

/**
 * Rol 2: Profesor / Instructor Militar.
 * Puede organizar torneos/eventos, reservar todos los recintos tácticos y agendar recurrencias hasta 4 semanas.
 */
class RolInstructor : PerfilRolUsuario() {
    override val codigoRol: String = "INSTRUCTOR"
    override val nombreVisible: String = "Instructor / Profesor"
    override val descripcionPrivilegios: String = "Entrenamiento de ramas deportivas, creación de eventos y reservas recurrentes (hasta 4 semanas)."
    override val puedeCrearEventos: Boolean = true
    override val puedeReservarRecurrente: Boolean = true
    override val limiteSemanasRecurrencia: Int = 4
    override val prioridadAprobacion: Int = 3

    override fun evaluarReserva(cancha: CanchaModel, semanasSolicitadas: Int): ResultadoEvaluacionRol {
        val base = super.evaluarReserva(cancha, semanasSolicitadas)
        return if (base.permitido) base.copy(aprobacionPrioritaria = true) else base
    }

    override fun permisosResumen(): List<String> = listOf(
        "Reservar los 14 recintos incluyendo áreas tácticas",
        "Programar sesiones recurrentes hasta 4 semanas",
        "Crear y coordinar eventos o torneos de rama",
        "Prioridad alta en validación de solicitudes"
    )
}

/**
 * Rol 3: Cadete de la Escuela Militar.
 * Puede reservar recintos deportivos, inscribir equipos en torneos y agendar hasta 2 semanas recurrentes.
 */
class RolCadete : PerfilRolUsuario() {
    override val codigoRol: String = "CADETE"
    override val nombreVisible: String = "Cadete EM"
    override val descripcionPrivilegios: String = "Reservas de entrenamiento personal/compañía (hasta 2 semanas) e inscripción de equipos."
    override val puedeReservarRecurrente: Boolean = true
    override val limiteSemanasRecurrencia: Int = 2
    override val prioridadAprobacion: Int = 2

    override fun permisosResumen(): List<String> = listOf(
        "Solicitar reservas en recintos habilitados",
        "Agendar recurrencia hasta 2 semanas seguidas",
        "Inscribir escuadras y equipos en torneos EM",
        "Acceder a pase digital, lista de espera y chatbot"
    )
}

/**
 * Rol 4: Institución Externa / Convenio (Colegios, Fundaciones, Federaciones).
 * Acceso a reserva única (1 semana) y restricción en recintos tácticos de uso exclusivo militar.
 */
class RolExternoConvenio : PerfilRolUsuario() {
    override val codigoRol: String = "EXTERNO"
    override val nombreVisible: String = "Convenio Externo"
    override val descripcionPrivilegios: String = "Acceso por convenio a recintos deportivos estándar (reserva única, sujeto a aprobación)."
    override val puedeReservarRecurrente: Boolean = false
    override val limiteSemanasRecurrencia: Int = 1
    override val prioridadAprobacion: Int = 1

    override fun evaluarReserva(cancha: CanchaModel, semanasSolicitadas: Int): ResultadoEvaluacionRol {
        if (esRecintoTacticoRestringido(cancha)) {
            return ResultadoEvaluacionRol(
                permitido = false,
                mensajeReglamentario = "Acceso restringido: '${cancha.nombre}' es exclusivo para dotación militar (Cadetes, Instructores y Oficiales)."
            )
        }
        return super.evaluarReserva(cancha, semanasSolicitadas)
    }

    override fun permisosResumen(): List<String> = listOf(
        "Solicitar reserva única en recintos deportivos habilitados",
        "Recintos tácticos (Polígono/Pentatlón) restringidos a dotación EM",
        "Seguimiento de aprobación y pase de ingreso institucional",
        "Acceso a consulta climática y chatbot operativo"
    )
}

/**
 * Fábrica centralizada para resolver instancias polimórficas de PerfilRolUsuario.
 */
object FabricaRoles {
    fun normalizarCodigo(rol: String?): String {
        return when (rol?.trim()?.uppercase()) {
            "ADMIN" -> "ADMIN"
            "INSTRUCTOR", "PROFESOR" -> "INSTRUCTOR"
            "EXTERNO", "CONVENIO" -> "EXTERNO"
            "CADETE", "USUARIO", "", null -> "CADETE"
            else -> "CADETE"
        }
    }

    fun obtenerPerfil(rol: String?): PerfilRolUsuario {
        return when (normalizarCodigo(rol)) {
            "ADMIN" -> RolOficialAdmin()
            "INSTRUCTOR" -> RolInstructor()
            "EXTERNO" -> RolExternoConvenio()
            else -> RolCadete()
        }
    }

    fun todosLosRoles(): List<PerfilRolUsuario> = listOf(
        RolCadete(),
        RolInstructor(),
        RolExternoConvenio(),
        RolOficialAdmin()
    )
}
