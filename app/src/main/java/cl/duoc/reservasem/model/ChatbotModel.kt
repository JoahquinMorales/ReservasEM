package cl.duoc.reservasem.model

import cl.duoc.reservasem.navigation.Rutas
import cl.duoc.reservasem.network.CondicionClimaTactico
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class AccionChatInteractiva {
    data class ConfirmarReservaRapida(
        val canchaId: Int,
        val nombreCancha: String,
        val fechaIso: String,
        val diaSemana: String,
        val bloqueHorario: String,
        val cantidadAsistentes: Int = 10,
        val motivo: String = "Reserva rápida vía Asistente"
    ) : AccionChatInteractiva()

    data class UnirseListaEsperaChat(
        val canchaId: Int,
        val nombreCancha: String,
        val fechaIso: String,
        val diaSemana: String,
        val bloqueHorario: String
    ) : AccionChatInteractiva()

    data class CancelarReservaChat(
        val reservaId: Int,
        val nombreCancha: String,
        val resumenHorario: String
    ) : AccionChatInteractiva()

    data class AprobarReservaChat(
        val reservaId: Int,
        val etiqueta: String
    ) : AccionChatInteractiva()

    data class RechazarReservaChat(
        val reservaId: Int,
        val etiqueta: String,
        val motivo: String = "Rechazada desde Asistente de Mando"
    ) : AccionChatInteractiva()

    data class AprobarTodasPendientesChat(
        val cantidad: Int
    ) : AccionChatInteractiva()

    data class AprobarUsuarioChat(
        val usuarioId: Int,
        val nombreUsuario: String
    ) : AccionChatInteractiva()

    data class AprobarTodosUsuariosPendientesChat(
        val cantidad: Int
    ) : AccionChatInteractiva()

    data class CambiarMantencionCanchaChat(
        val canchaId: Int,
        val nombreCancha: String,
        val activarMantencion: Boolean,
        val motivo: String = ""
    ) : AccionChatInteractiva()

    data object SincronizarServidorChat : AccionChatInteractiva()
}

/**
 * Memoria conversacional ligera para resolver referencias entre turnos
 * (ej: "¿Está libre el tenis?" -> "Resérvalo mañana en la tarde").
 */
data class ContextoConversacion(
    val ultimaCanchaId: Int? = null,
    val ultimoDiaSemana: String? = null,
    val ultimaFechaIso: String? = null,
    val ultimoBloqueHorario: String? = null,
    val ultimaCantidadPersonas: Int? = null,
    val ultimaReservaId: Int? = null
)

data class MensajeChat(
    val id: Long,
    val texto: String,
    val esDelUsuario: Boolean,
    val hora: String = horaActual(),
    val accionRuta: String? = null,
    val accionTexto: String? = null,
    val accionInteractiva: AccionChatInteractiva? = null,
    val accionSecundariaInteractiva: AccionChatInteractiva? = null,
    val accionEjecutada: Boolean = false
)

data class SugerenciaRapida(
    val etiqueta: String,
    val consulta: String
)

data class RespuestaChatbot(
    val texto: String,
    val accionRuta: String? = null,
    val accionTexto: String? = null,
    val accionInteractiva: AccionChatInteractiva? = null,
    val accionSecundariaInteractiva: AccionChatInteractiva? = null,
    val nuevoContexto: ContextoConversacion? = null,
    val sugerenciasDinamicas: List<SugerenciaRapida>? = null
)

/**
 * Contrato del motor de reglas del chatbot de ReservasEM.
 */
interface ChatbotProvider {
    fun responder(
        consulta: String,
        esAdmin: Boolean,
        nombreUsuario: String,
        correoUsuario: String,
        tipoSolicitante: String,
        canchas: List<CanchaModel>,
        reservas: List<ReservaModel>,
        usuarios: List<UsuarioModel>,
        climaActual: CondicionClimaTactico? = null,
        servidorEnLinea: Boolean? = null,
        contexto: ContextoConversacion = ContextoConversacion()
    ): RespuestaChatbot
}

private fun horaActual(): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}

/**
 * Chatbot basado en reglas con acciones directas, memoria de conversación,
 * consulta de clima Open-Meteo y sincronización bidireccional con Spring Boot.
 */
object MotorChatbotReservas : ChatbotProvider {

    private val bloquesManana = listOf("08:00 - 09:30", "09:45 - 11:15", "11:30 - 13:00")
    private val bloquesTarde = listOf("14:30 - 16:00", "16:15 - 17:45")
    private val bloquesNoche = listOf("18:00 - 19:30", "19:00 - 20:30")

    fun esRecintoTechado(cancha: CanchaModel): Boolean {
        val texto = normalizar("${cancha.nombre} ${cancha.categoria}")
        return coincideAlguno(
            texto,
            "gimnasio", "sala", "poligono", "piscina", "cubierto", "temperada", "techado", "esgrima", "musculacion"
        )
    }

    fun sugerenciasParaPerfil(esAdmin: Boolean): List<SugerenciaRapida> {
        return if (esAdmin) {
            listOf(
                SugerenciaRapida("Resumen hoy", "Dame el resumen operativo de hoy"),
                SugerenciaRapida("Aprobar pendientes", "Aprobar solicitudes pendientes"),
                SugerenciaRapida("Confirmar usuarios", "Confirmar usuarios pendientes"),
                SugerenciaRapida("Clima campus", "¿Cómo está el clima en el campus?"),
                SugerenciaRapida("Sincronizar", "Sincronizar con el servidor"),
                SugerenciaRapida("Mantención", "¿Qué recintos están en mantención?")
            )
        } else {
            listOf(
                SugerenciaRapida("Clima hoy", "¿Cómo está el clima para jugar afuera?"),
                SugerenciaRapida("Reservar Fútbol", "Quiero reservar fútbol hoy en la tarde"),
                SugerenciaRapida("¿Qué hay libre?", "Somos 12 personas, ¿qué cancha hay libre hoy?"),
                SugerenciaRapida("Mi próxima reserva", "¿Cuál es mi próxima reserva y mi pase?"),
                SugerenciaRapida("Cancelar reserva", "Quiero cancelar mi reserva"),
                SugerenciaRapida("Sincronizar", "Sincronizar con el servidor")
            )
        }
    }

    fun generarBienvenida(
        esAdmin: Boolean,
        nombreUsuario: String,
        tipoSolicitante: String,
        canchas: List<CanchaModel>,
        reservas: List<ReservaModel>,
        usuarios: List<UsuarioModel>,
        climaActual: CondicionClimaTactico? = null,
        servidorEnLinea: Boolean? = null
    ): MensajeChat {
        val saludoNombre = nombreUsuario.ifBlank {
            if (esAdmin) "Oficial Administrador" else "Usuario"
        }

        val lineaClima = climaActual?.let {
            val estadoAireLibre = if (it.esAptoParaAireLibre) "Apto aire libre" else "Alerta exterior (prefiere techados)"
            "• Clima campus: ${it.iconoClima} ${it.temperaturaTexto} (${it.estadoDescripcion}) — $estadoAireLibre"
        }
        val lineaServidor = when (servidorEnLinea) {
            true -> "• Servidor Spring Boot: En línea (sincronización activa)"
            false -> "• Servidor Spring Boot: Modo Offline-First (respaldo Room)"
            null -> null
        }

        val texto = if (esAdmin) {
            val pendientes = reservas.count { it.estado.equals("PENDIENTE", ignoreCase = true) }
            val usuariosPendientes = usuarios.count { it.estadoCuenta.equals("PENDIENTE", ignoreCase = true) }
            val enMantencion = canchas.count { it.enMantencion }
            buildString {
                appendLine("¡A sus órdenes, $saludoNombre!")
                appendLine("Soy tu Asistente de Mando conectado al servidor y a meteorología en vivo.")
                appendLine()
                appendLine("Estado en vivo:")
                appendLine("• Solicitudes pendientes: $pendientes")
                appendLine("• Usuarios por confirmar: $usuariosPendientes")
                appendLine("• Recintos en mantención: $enMantencion de ${canchas.size}")
                if (lineaClima != null) appendLine(lineaClima)
                if (lineaServidor != null) appendLine(lineaServidor)
                appendLine()
                append("Puedes decirme «Aprobar pendientes», «Poner en mantención fútbol por lluvia», «Confirmar usuarios» o usar el micrófono.")
            }
        } else {
            val operativas = canchas.count { !it.enMantencion }
            val grupo = Horarios.detectarGrupoDeTipo(tipoSolicitante.ifBlank { "Cadete Escuela Militar" })
            buildString {
                appendLine("¡Hola, $saludoNombre!")
                appendLine("Soy tu Asistente de Reservas (${grupo.tituloGrupo.substringBefore("(").trim()}).")
                appendLine()
                appendLine("• Recintos operativos hoy: $operativas de ${canchas.size}")
                if (lineaClima != null) appendLine(lineaClima)
                if (lineaServidor != null) appendLine(lineaServidor)
                appendLine()
                append("Pídeme con texto o voz: «Reservar fútbol mañana en la tarde», «Somos 14 personas, ¿qué hay libre?», «Cancelar mi reserva» o «¿Cómo está el clima?». ")
            }.trim()
        }

        return MensajeChat(
            id = System.currentTimeMillis(),
            texto = texto,
            esDelUsuario = false
        )
    }

    override fun responder(
        consulta: String,
        esAdmin: Boolean,
        nombreUsuario: String,
        correoUsuario: String,
        tipoSolicitante: String,
        canchas: List<CanchaModel>,
        reservas: List<ReservaModel>,
        usuarios: List<UsuarioModel>,
        climaActual: CondicionClimaTactico?,
        servidorEnLinea: Boolean?,
        contexto: ContextoConversacion
    ): RespuestaChatbot {
        val q = normalizar(consulta)
        if (q.isBlank()) {
            return RespuestaChatbot("Escribe o dicta una consulta, o selecciona una de las opciones rápidas.")
        }

        if (coincideAlguno(q, "hola", "buenos dias", "buenas tardes", "buenas noches", "hey") && q.length <= 24) {
            return RespuestaChatbot(
                texto = if (esAdmin) {
                    "¡Saludos, ${nombreUsuario.ifBlank { "Oficial" }}! Puedo aprobar o rechazar solicitudes sincronizadas con Spring Boot, confirmar usuarios, activar mantención o consultar el clima."
                } else {
                    "¡Hola, ${nombreUsuario.ifBlank { "Usuario" }}! Escríbeme o díctame qué cancha, día y horario necesitas (ej: «Reservar tenis mañana en la tarde») o pregunta por el clima y recintos libres."
                },
                sugerenciasDinamicas = sugerenciasParaPerfil(esAdmin)
            )
        }

        if (coincideAlguno(q, "gracias", "muchas gracias", "genial", "perfecto", "vale", "excelente") && q.length <= 28) {
            return RespuestaChatbot(
                texto = if (esAdmin) {
                    "¡A sus órdenes! Avísame si necesitas gestionar otra solicitud, usuario o recinto."
                } else {
                    "¡Con gusto! Que disfrutes tu entrenamiento en la Escuela Militar."
                },
                sugerenciasDinamicas = sugerenciasParaPerfil(esAdmin)
            )
        }

        // 1. Consulta o acción de sincronización / estado del servidor Spring Boot (ambos roles)
        if (coincideAlguno(q, "sincronizar", "sincroniza", "servidor", "spring", "backend", "conexion", "actualizar datos", "traer cambios")) {
            return responderSincronizacionServidor(servidorEnLinea, esAdmin)
        }

        // 2. Consulta de clima / meteorología / recintos techados (ambos roles)
        if (coincideAlguno(q, "clima", "tiempo", "lluvia", "llueve", "viento", "temperatura", "pronostico", "tormenta", "afuera", "aire libre", "techado", "techados", "cubierto", "cubiertos") &&
            !coincideAlguno(q, "mantencion", "bloquear")
        ) {
            return responderClimaYRecintos(q, canchas, reservas, climaActual, esAdmin, contexto)
        }

        val canchasMencionadas = buscarCanchasEnConsulta(q, canchas)
        val canchaDesdeContexto = resolverCanchaDeContexto(q, canchas, contexto)
        val canchasEfectivas = if (canchasMencionadas.isNotEmpty()) canchasMencionadas else listOfNotNull(canchaDesdeContexto)
        val cantidadPersonas = extraerCantidadPersonas(q) ?: contexto.ultimaCantidadPersonas

        // 3. MODO ADMIN: Acciones directas de mantención o rechazo por lenguaje natural
        if (esAdmin) {
            val esPonerMantencion = coincideAlguno(q, "poner en mantencion", "activar mantencion", "bloquear", "cerrar cancha", "cerrar recinto", "dejar en mantencion", "pasar a mantencion")
            val esQuitarMantencion = coincideAlguno(q, "quitar mantencion", "sacar de mantencion", "habilitar", "reabrir", "abrir cancha", "abrir recinto", "desbloquear")

            if ((esPonerMantencion || esQuitarMantencion) && canchasEfectivas.isNotEmpty()) {
                val objetivo = canchasEfectivas.first()
                val motivo = extraerMotivo(consulta, esPonerMantencion)
                return construirAccionMantencion(objetivo, activarMantencion = esPonerMantencion, motivo = motivo, contexto = contexto)
            }

            if (coincideAlguno(q, "rechazar", "denegar")) {
                return responderRechazarReservaAdmin(consulta, canchasEfectivas.firstOrNull(), reservas, contexto)
            }
        }

        // 4. MODO CADETE: Cancelación directa de reserva desde el chat
        if (!esAdmin && coincideAlguno(q, "cancelar", "anular", "eliminar reserva", "borrar reserva", "dar de baja")) {
            return responderCancelarReservaCadete(correoUsuario, canchasEfectivas.firstOrNull(), reservas, contexto)
        }

        // 5. MODO CADETE: Recomendador inteligente por cantidad de personas o disponibilidad inmediata
        val pideRecomendacionPorAforo = !esAdmin && (
            extraerCantidadPersonas(q) != null && canchasMencionadas.isEmpty() ||
                coincideAlguno(q, "que hay libre", "que cancha sirve", "recomienda", "sugiere", "donde podemos jugar", "canchas libres ahora", "libre hoy", "libre manana")
            )
        if (pideRecomendacionPorAforo) {
            return responderRecomendadorInteligente(
                q = q,
                personas = cantidadPersonas,
                canchas = canchas,
                reservas = reservas,
                climaActual = climaActual,
                contexto = contexto
            )
        }

        // 6. MODO CADETE: Reserva directa en 1 toque (soporta memoria de contexto!)
        val intencionReservar = coincideAlguno(
            q,
            "reservar", "reservalo", "reservala", "quiero", "agendar", "agendalo", "agendala",
            "pedir", "apartar", "solicitar", "separar"
        )
        val esSeguimientoTemporal = canchaDesdeContexto != null &&
            canchasMencionadas.isEmpty() &&
            (detectarDiaExplicito(q) != null || detectarBloqueEnConsulta(q) != null || detectarFranjaHoraria(q) != null)

        if (!esAdmin && canchasEfectivas.isNotEmpty() && (intencionReservar || esSeguimientoTemporal)) {
            return construirAccionReservaDirecta(
                q = q,
                cancha = canchasEfectivas.first(),
                todasLasCanchas = canchas,
                reservas = reservas,
                climaActual = climaActual,
                cantidadPersonas = cantidadPersonas ?: 10,
                contexto = contexto
            )
        }

        // 7. Consulta específica sobre un recinto mencionado
        if (canchasMencionadas.isNotEmpty() && !coincideAlguno(q, "como reservo", "paso a paso", "mis reservas")) {
            return responderPorRecintos(canchasMencionadas, reservas, climaActual, esAdmin, contexto)
        }

        // 8. Flujos generales según rol
        return if (esAdmin) {
            responderModoAdmin(q, canchas, reservas, usuarios, climaActual, contexto)
        } else {
            responderModoCadete(q, correoUsuario, tipoSolicitante, canchas, reservas, climaActual, contexto)
        }
    }

    private fun responderSincronizacionServidor(
        servidorEnLinea: Boolean?,
        esAdmin: Boolean
    ): RespuestaChatbot {
        val estadoTexto = when (servidorEnLinea) {
            true -> "El microservicio Spring Boot responde correctamente (HTTP 200 OK)."
            false -> "Actualmente el servidor Spring Boot no responde (estás operando en modo Offline-First con Room)."
            null -> "Puedo verificar la conexión y sincronizar tus reservas con el backend Spring Boot ahora mismo."
        }
        return RespuestaChatbot(
            texto = buildString {
                appendLine("Estado de Sincronización:")
                appendLine("• $estadoTexto")
                append("Toca el botón de abajo para subir cambios locales y descargar actualizaciones de otros dispositivos.")
            },
            accionInteractiva = AccionChatInteractiva.SincronizarServidorChat,
            sugerenciasDinamicas = if (esAdmin) {
                listOf(
                    SugerenciaRapida("Aprobar pendientes", "Aprobar solicitudes pendientes"),
                    SugerenciaRapida("Resumen hoy", "Dame el resumen operativo de hoy"),
                    SugerenciaRapida("Clima campus", "¿Cómo está el clima en el campus?")
                )
            } else {
                listOf(
                    SugerenciaRapida("Mi próxima reserva", "¿Cuál es mi próxima reserva y mi pase?"),
                    SugerenciaRapida("Clima hoy", "¿Cómo está el clima?"),
                    SugerenciaRapida("¿Qué hay libre?", "¿Qué cancha hay libre hoy?")
                )
            }
        )
    }

    private fun responderClimaYRecintos(
        q: String,
        canchas: List<CanchaModel>,
        reservas: List<ReservaModel>,
        climaActual: CondicionClimaTactico?,
        esAdmin: Boolean,
        contexto: ContextoConversacion
    ): RespuestaChatbot {
        val techadosOperativos = canchas.filter { esRecintoTechado(it) && !it.enMantencion }
        val pideSoloTechados = coincideAlguno(q, "techado", "techados", "cubierto", "cubiertos")

        val diaObjetivo = detectarDiaEnConsulta(q, contexto)
        val fechaIso = Horarios.proximaFechaParaDia(diaObjetivo)
        val bloquePreferido = detectarBloqueOFranjaLibre(q, techadosOperativos.firstOrNull()?.id ?: -1, fechaIso, diaObjetivo, reservas)

        val cabeceraClima = if (climaActual != null) {
            buildString {
                appendLine("${climaActual.iconoClima} Meteorología Campus Escuela Militar (Open-Meteo):")
                appendLine("• Temperatura: ${climaActual.temperaturaTexto} • Viento: ${climaActual.vientoTexto}")
                appendLine("• Condición: ${climaActual.estadoDescripcion} (${climaActual.condicionOperacional})")
                if (climaActual.esAptoParaAireLibre) {
                    appendLine("• Recomendación: Condiciones favorables para canchas al aire libre y recintos techados.")
                } else {
                    appendLine("• ⚠️ Alerta exterior: Se recomienda priorizar recintos techados hoy.")
                }
            }
        } else {
            "No pude obtener el reporte de Open-Meteo en este instante (modo offline). Aun así puedes consultar recintos techados operativos:\n"
        }

        val mostrarTechados = pideSoloTechados || climaActual?.esAptoParaAireLibre == false
        val textoFinal = buildString {
            append(cabeceraClima)
            if (mostrarTechados) {
                appendLine()
                if (techadosOperativos.isEmpty()) {
                    append("Actualmente no hay recintos techados operativos.")
                } else {
                    appendLine("Recintos techados operativos (${techadosOperativos.size}):")
                    techadosOperativos.take(4).forEach { c ->
                        appendLine("• ${c.nombre} (Aforo ${c.capacidad})")
                    }
                }
            }
        }.trim()

        val mejorTechado = techadosOperativos.firstOrNull { c ->
            encontrarPrimerBloqueLibre(c.id, fechaIso, diaObjetivo, reservas) != null
        }

        val accionTechado = if (!esAdmin && mostrarTechados && mejorTechado != null) {
            val bloque = bloquePreferido
                ?: encontrarPrimerBloqueLibre(mejorTechado.id, fechaIso, diaObjetivo, reservas)
                ?: Horarios.bloquesOficiales.first()
            AccionChatInteractiva.ConfirmarReservaRapida(
                canchaId = mejorTechado.id,
                nombreCancha = mejorTechado.nombre,
                fechaIso = fechaIso,
                diaSemana = diaObjetivo,
                bloqueHorario = bloque,
                cantidadAsistentes = (contexto.ultimaCantidadPersonas ?: 10).coerceAtMost(mejorTechado.capacidad),
                motivo = "Reserva en recinto techado vía Asistente"
            )
        } else {
            null
        }

        val nuevoCtx = if (mejorTechado != null) {
            contexto.copy(
                ultimaCanchaId = mejorTechado.id,
                ultimoDiaSemana = diaObjetivo,
                ultimaFechaIso = fechaIso
            )
        } else {
            contexto
        }

        return RespuestaChatbot(
            texto = textoFinal,
            accionRuta = if (esAdmin) Rutas.INSTALACIONES_ADMIN else Rutas.HOME_CADETE,
            accionTexto = if (esAdmin) "CONTROL DE RECINTOS" else "VER TODOS LOS RECINTOS",
            accionInteractiva = accionTechado,
            nuevoContexto = nuevoCtx,
            sugerenciasDinamicas = if (esAdmin) {
                listOf(
                    SugerenciaRapida("Mantención Fútbol", "Poner en mantención fútbol por lluvia"),
                    SugerenciaRapida("Resumen hoy", "Dame el resumen operativo de hoy"),
                    SugerenciaRapida("Aprobar pendientes", "Aprobar solicitudes pendientes")
                )
            } else {
                listOf(
                    SugerenciaRapida("Recintos techados", "¿Qué recintos techados hay disponibles?"),
                    SugerenciaRapida("Reservar Gimnasio", "Reservar gimnasio hoy en la tarde"),
                    SugerenciaRapida("Reservar Fútbol", "Reservar fútbol hoy en la tarde")
                )
            }
        )
    }

    private fun responderCancelarReservaCadete(
        correoUsuario: String,
        canchaFiltro: CanchaModel?,
        reservas: List<ReservaModel>,
        contexto: ContextoConversacion
    ): RespuestaChatbot {
        val misActivas = reservas
            .filter {
                (correoUsuario.isBlank() || it.correoUsuario.equals(correoUsuario, ignoreCase = true)) &&
                    !it.estado.equals("RECHAZADA", ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<ReservaModel> { it.estado.equals("PENDIENTE", ignoreCase = true) }
                    .thenByDescending { it.id }
            )

        if (misActivas.isEmpty()) {
            return RespuestaChatbot(
                texto = "No tienes reservas activas para cancelar en este momento.",
                accionRuta = Rutas.NUEVA_RESERVA,
                accionTexto = "CREAR NUEVA RESERVA",
                sugerenciasDinamicas = sugerenciasParaPerfil(esAdmin = false)
            )
        }

        val objetivo = when {
            canchaFiltro != null -> misActivas.firstOrNull { it.canchaId == canchaFiltro.id }
            contexto.ultimaReservaId != null -> misActivas.firstOrNull { it.id == contexto.ultimaReservaId } ?: misActivas.first()
            else -> misActivas.first()
        }

        if (objetivo == null) {
            val disponiblesTxt = misActivas.take(3).joinToString("\n") {
                "• ${it.nombreCancha} — ${it.fechaVisible()} (${it.bloqueHorario}) [${it.estado}]"
            }
            return RespuestaChatbot(
                texto = "No encontré una reserva tuya en ${canchaFiltro?.nombre}. Tus reservas activas son:\n$disponiblesTxt",
                accionRuta = Rutas.MIS_RESERVAS,
                accionTexto = "ABRIR MIS RESERVAS"
            )
        }

        val resumen = "${objetivo.fechaVisible()} • ${objetivo.bloqueHorario}"
        return RespuestaChatbot(
            texto = buildString {
                appendLine("Encontré esta reserva lista para cancelar:")
                appendLine("• Recinto: ${objetivo.nombreCancha}")
                appendLine("• Horario: $resumen (${objetivo.estado})")
                appendLine("• Folio: ${objetivo.folioUnico()}")
                append("Si confirmas, se eliminará en tu teléfono y en el servidor central Spring Boot, liberando el cupo.")
            },
            accionRuta = Rutas.MIS_RESERVAS,
            accionTexto = "VER TODAS MIS RESERVAS",
            accionInteractiva = AccionChatInteractiva.CancelarReservaChat(
                reservaId = objetivo.id,
                nombreCancha = objetivo.nombreCancha,
                resumenHorario = resumen
            ),
            nuevoContexto = contexto.copy(
                ultimaCanchaId = objetivo.canchaId,
                ultimaReservaId = objetivo.id
            ),
            sugerenciasDinamicas = listOf(
                SugerenciaRapida("Mis reservas", "Ver mis reservas"),
                SugerenciaRapida("Nueva reserva", "¿Qué cancha hay libre hoy?"),
                SugerenciaRapida("Sincronizar", "Sincronizar con el servidor")
            )
        )
    }

    private fun responderRecomendadorInteligente(
        q: String,
        personas: Int?,
        canchas: List<CanchaModel>,
        reservas: List<ReservaModel>,
        climaActual: CondicionClimaTactico?,
        contexto: ContextoConversacion
    ): RespuestaChatbot {
        val diaObjetivo = detectarDiaEnConsulta(q, contexto)
        val fechaIso = Horarios.proximaFechaParaDia(diaObjetivo)
        val franja = detectarFranjaHoraria(q)
        val bloqueExplicito = detectarBloqueEnConsulta(q)
        val climaAdverso = climaActual?.esAptoParaAireLibre == false
        val soloTechados = coincideAlguno(q, "techado", "cubierto", "lluvia")

        val candidatas = canchas
            .filter { !it.enMantencion }
            .filter { personas == null || it.capacidad >= personas }
            .filter { !soloTechados || esRecintoTechado(it) }
            .mapNotNull { cancha ->
                val bloqueLibre = when {
                    bloqueExplicito != null -> if (estaOcupado(cancha.id, fechaIso, diaObjetivo, bloqueExplicito, reservas)) null else bloqueExplicito
                    franja != null -> franja.firstOrNull { !estaOcupado(cancha.id, fechaIso, diaObjetivo, it, reservas) }
                    else -> encontrarPrimerBloqueLibre(cancha.id, fechaIso, diaObjetivo, reservas)
                }
                if (bloqueLibre != null) cancha to bloqueLibre else null
            }
            .sortedWith(
                compareByDescending<Pair<CanchaModel, String>> { climaAdverso && esRecintoTechado(it.first) }
                    .thenBy { if (personas != null) it.first.capacidad - personas else 0 }
            )

        if (candidatas.isEmpty()) {
            val detalleAforo = personas?.let { " para $it personas" } ?: ""
            return RespuestaChatbot(
                texto = "No encontré recintos operativos con bloques libres el ${Horarios.formatearFechaCorta(fechaIso)}$detalleAforo. Puedes revisar otros días en el calendario de horarios.",
                accionRuta = Rutas.CALENDARIO,
                accionTexto = "EXPLORAR HORARIOS",
                sugerenciasDinamicas = listOf(
                    SugerenciaRapida("Probar mañana", "Somos ${personas ?: 10} personas, ¿qué hay libre mañana?"),
                    SugerenciaRapida("Ver recintos", "¿Qué recintos están disponibles?"),
                    SugerenciaRapida("Ver horarios", "¿Cuáles son los bloques horarios?")
                )
            )
        }

        val (mejorCancha, mejorBloque) = candidatas.first()
        val aforoReserva = (personas ?: 10).coerceIn(1, mejorCancha.capacidad)
        val etiquetaPersonas = personas?.let { " para $it personas" } ?: ""

        val texto = buildString {
            appendLine("Mejores opciones disponibles el ${Horarios.formatearFechaCorta(fechaIso)} ($diaObjetivo)$etiquetaPersonas:")
            if (climaAdverso) {
                appendLine("⚠️ Prioricé recintos techados por condición climática (${climaActual.estadoDescripcion}).")
            }
            candidatas.take(4).forEach { (cancha, bloque) ->
                val tipoIcono = if (esRecintoTechado(cancha)) "🏠 Techado" else "🌤️ Exterior"
                appendLine("• ${cancha.nombre} (Aforo ${cancha.capacidad} • $tipoIcono) → Libre $bloque")
            }
            appendLine()
            append("Toca abajo para reservar «${mejorCancha.nombre}» al instante:")
        }.trim()

        return RespuestaChatbot(
            texto = texto,
            accionRuta = Rutas.CALENDARIO,
            accionTexto = "VER TODOS LOS HORARIOS",
            accionInteractiva = AccionChatInteractiva.ConfirmarReservaRapida(
                canchaId = mejorCancha.id,
                nombreCancha = mejorCancha.nombre,
                fechaIso = fechaIso,
                diaSemana = diaObjetivo,
                bloqueHorario = mejorBloque,
                cantidadAsistentes = aforoReserva,
                motivo = if (personas != null) "Actividad grupal ($aforoReserva personas) vía Asistente" else "Reserva rápida vía Asistente"
            ),
            nuevoContexto = contexto.copy(
                ultimaCanchaId = mejorCancha.id,
                ultimoDiaSemana = diaObjetivo,
                ultimaFechaIso = fechaIso,
                ultimoBloqueHorario = mejorBloque,
                ultimaCantidadPersonas = personas
            ),
            sugerenciasDinamicas = listOf(
                SugerenciaRapida("Probar mañana", "¿Qué hay libre mañana?"),
                SugerenciaRapida("En la tarde", "En la tarde"),
                SugerenciaRapida("Ver clima", "¿Cómo está el clima?")
            )
        )
    }

    private fun construirAccionReservaDirecta(
        q: String,
        cancha: CanchaModel,
        todasLasCanchas: List<CanchaModel>,
        reservas: List<ReservaModel>,
        climaActual: CondicionClimaTactico?,
        cantidadPersonas: Int,
        contexto: ContextoConversacion
    ): RespuestaChatbot {
        if (cancha.enMantencion) {
            return RespuestaChatbot(
                texto = "${cancha.nombre} está actualmente en mantención (${cancha.motivoMantencion.ifBlank { "bloqueo técnico" }}). ¿Quieres explorar otros recintos operativos?",
                accionRuta = Rutas.HOME_CADETE,
                accionTexto = "VER RECINTOS DISPONIBLES",
                nuevoContexto = contexto.copy(ultimaCanchaId = cancha.id),
                sugerenciasDinamicas = listOf(
                    SugerenciaRapida("¿Qué hay libre?", "¿Qué cancha hay libre hoy?"),
                    SugerenciaRapida("Recintos techados", "¿Qué recintos techados están disponibles?")
                )
            )
        }

        if (cantidadPersonas > cancha.capacidad) {
            return responderRecomendadorInteligente(
                q = q,
                personas = cantidadPersonas,
                canchas = todasLasCanchas,
                reservas = reservas,
                climaActual = climaActual,
                contexto = contexto
            ).let { recomendado ->
                recomendado.copy(
                    texto = "⚠️ ${cancha.nombre} tiene aforo máximo de ${cancha.capacidad} personas (pediste $cantidadPersonas).\n\n${recomendado.texto}"
                )
            }
        }

        val diaDetectado = detectarDiaEnConsulta(q, contexto)
        val fechaIso = Horarios.proximaFechaParaDia(diaDetectado)
        val bloqueDetectado = detectarBloqueOFranjaLibre(q, cancha.id, fechaIso, diaDetectado, reservas)
            ?: encontrarPrimerBloqueLibre(cancha.id, fechaIso, diaDetectado, reservas)
            ?: Horarios.bloquesOficiales.first()

        val ocupado = estaOcupado(cancha.id, fechaIso, diaDetectado, bloqueDetectado, reservas)
        val nuevoCtx = contexto.copy(
            ultimaCanchaId = cancha.id,
            ultimoDiaSemana = diaDetectado,
            ultimaFechaIso = fechaIso,
            ultimoBloqueHorario = bloqueDetectado,
            ultimaCantidadPersonas = cantidadPersonas
        )

        if (ocupado) {
            val bloqueAlternativo = encontrarPrimerBloqueLibre(cancha.id, fechaIso, diaDetectado, reservas)
            val accionAlternativa = bloqueAlternativo?.let { libre ->
                AccionChatInteractiva.ConfirmarReservaRapida(
                    canchaId = cancha.id,
                    nombreCancha = cancha.nombre,
                    fechaIso = fechaIso,
                    diaSemana = diaDetectado,
                    bloqueHorario = libre,
                    cantidadAsistentes = cantidadPersonas
                )
            }
            return RespuestaChatbot(
                texto = buildString {
                    appendLine("${cancha.nombre} ya está reservada el ${Horarios.formatearFechaCorta(fechaIso)} ($bloqueDetectado).")
                    if (bloqueAlternativo != null) {
                        appendLine("💡 También queda libre el bloque $bloqueAlternativo ese mismo día.")
                    }
                    append("Puedes anotarte en la Lista de Espera o tomar el horario alternativo:")
                },
                accionInteractiva = AccionChatInteractiva.UnirseListaEsperaChat(
                    canchaId = cancha.id,
                    nombreCancha = cancha.nombre,
                    fechaIso = fechaIso,
                    diaSemana = diaDetectado,
                    bloqueHorario = bloqueDetectado
                ),
                accionSecundariaInteractiva = accionAlternativa,
                nuevoContexto = nuevoCtx,
                sugerenciasDinamicas = listOf(
                    SugerenciaRapida("Probar mañana", "Resérvalo mañana"),
                    SugerenciaRapida("En la tarde", "En la tarde"),
                    SugerenciaRapida("Otros recintos", "¿Qué hay libre hoy?")
                )
            )
        }

        // Verificar alerta climática si es cancha exterior
        val advertenciaClima = if (!esRecintoTechado(cancha) && climaActual?.esAptoParaAireLibre == false) {
            "\n⚠️ Clima adverso (${climaActual.iconoClima} ${climaActual.estadoDescripcion}): te dejo abajo una alternativa techada por si prefieres resguardo."
        } else {
            ""
        }

        val techadoAlternativo = if (advertenciaClima.isNotEmpty()) {
            todasLasCanchas
                .firstOrNull { esRecintoTechado(it) && !it.enMantencion && it.capacidad >= cantidadPersonas && !estaOcupado(it.id, fechaIso, diaDetectado, bloqueDetectado, reservas) }
                ?.let { alt ->
                    AccionChatInteractiva.ConfirmarReservaRapida(
                        canchaId = alt.id,
                        nombreCancha = alt.nombre,
                        fechaIso = fechaIso,
                        diaSemana = diaDetectado,
                        bloqueHorario = bloqueDetectado,
                        cantidadAsistentes = cantidadPersonas,
                        motivo = "Alternativa techada por clima vía Asistente"
                    )
                }
        } else {
            null
        }

        return RespuestaChatbot(
            texto = buildString {
                appendLine("¡Buenas noticias! ${cancha.nombre} está disponible:")
                appendLine("• Fecha: ${Horarios.formatearFechaCorta(fechaIso)} ($diaDetectado)")
                appendLine("• Bloque: $bloqueDetectado • Asistentes: $cantidadPersonas")
                if (advertenciaClima.isNotEmpty()) appendLine(advertenciaClima)
                append("Toca el botón de abajo para confirmar la reserva y sincronizarla con el servidor:")
            },
            accionInteractiva = AccionChatInteractiva.ConfirmarReservaRapida(
                canchaId = cancha.id,
                nombreCancha = cancha.nombre,
                fechaIso = fechaIso,
                diaSemana = diaDetectado,
                bloqueHorario = bloqueDetectado,
                cantidadAsistentes = cantidadPersonas
            ),
            accionSecundariaInteractiva = techadoAlternativo,
            nuevoContexto = nuevoCtx,
            sugerenciasDinamicas = listOf(
                SugerenciaRapida("Cambiar a mañana", "Mejor mañana"),
                SugerenciaRapida("En la tarde", "En la tarde"),
                SugerenciaRapida("Ver clima", "¿Cómo está el clima?")
            )
        )
    }

    private fun construirAccionMantencion(
        cancha: CanchaModel,
        activarMantencion: Boolean,
        motivo: String,
        contexto: ContextoConversacion
    ): RespuestaChatbot {
        val nuevoCtx = contexto.copy(ultimaCanchaId = cancha.id)
        if (activarMantencion && cancha.enMantencion) {
            return RespuestaChatbot(
                texto = "${cancha.nombre} ya se encuentra en mantención (${cancha.motivoMantencion.ifBlank { "bloqueo activo" }}). ¿Deseas habilitarla nuevamente?",
                accionInteractiva = AccionChatInteractiva.CambiarMantencionCanchaChat(
                    canchaId = cancha.id,
                    nombreCancha = cancha.nombre,
                    activarMantencion = false
                ),
                nuevoContexto = nuevoCtx
            )
        }
        if (!activarMantencion && !cancha.enMantencion) {
            return RespuestaChatbot(
                texto = "${cancha.nombre} ya está 100% operativa y disponible para reservas.",
                accionRuta = Rutas.editarCancha(cancha.id),
                accionTexto = "EDITAR RECINTO",
                nuevoContexto = nuevoCtx
            )
        }

        val motivoEfectivo = if (activarMantencion) {
            motivo.ifBlank { "Mantención preventiva activada desde Asistente" }
        } else {
            ""
        }

        return RespuestaChatbot(
            texto = if (activarMantencion) {
                "Confirma para pasar a MANTENCIÓN «${cancha.nombre}».\n• Motivo: $motivoEfectivo\nSe bloqueará para nuevas reservas y se notificará a quienes tengan reservas activas."
            } else {
                "Confirma para HABILITAR «${cancha.nombre}» y dejarla nuevamente disponible para reservas."
            },
            accionInteractiva = AccionChatInteractiva.CambiarMantencionCanchaChat(
                canchaId = cancha.id,
                nombreCancha = cancha.nombre,
                activarMantencion = activarMantencion,
                motivo = motivoEfectivo
            ),
            nuevoContexto = nuevoCtx,
            sugerenciasDinamicas = listOf(
                SugerenciaRapida("Ver mantención", "¿Qué recintos están en mantención?"),
                SugerenciaRapida("Resumen hoy", "Dame el resumen operativo de hoy"),
                SugerenciaRapida("Aprobar pendientes", "Aprobar solicitudes pendientes")
            )
        )
    }

    private fun responderRechazarReservaAdmin(
        consultaOriginal: String,
        canchaFiltro: CanchaModel?,
        reservas: List<ReservaModel>,
        contexto: ContextoConversacion
    ): RespuestaChatbot {
        val pendientes = reservas.filter { it.estado.equals("PENDIENTE", ignoreCase = true) }
        if (pendientes.isEmpty()) {
            return RespuestaChatbot(
                texto = "No hay solicitudes pendientes para rechazar en este momento.",
                accionRuta = Rutas.SOLICITUDES_ADMIN,
                accionTexto = "VER SOLICITUDES"
            )
        }

        val objetivo = when {
            canchaFiltro != null -> pendientes.firstOrNull { it.canchaId == canchaFiltro.id } ?: pendientes.first()
            contexto.ultimaReservaId != null -> pendientes.firstOrNull { it.id == contexto.ultimaReservaId } ?: pendientes.first()
            else -> pendientes.first()
        }

        val motivo = extraerMotivo(consultaOriginal, esMantencion = false)
            .ifBlank { "Conflicto de programación institucional" }

        return RespuestaChatbot(
            texto = buildString {
                appendLine("Solicitud lista para RECHAZAR:")
                appendLine("• #${objetivo.id} • ${objetivo.nombreCancha}")
                appendLine("• Solicitante: ${objetivo.nombreSolicitante}")
                appendLine("• Horario: ${objetivo.fechaVisible()} (${objetivo.bloqueHorario})")
                appendLine("• Motivo: $motivo")
                append("Confirma abajo (se sincronizará con Spring Boot y avisará al solicitante):")
            },
            accionInteractiva = AccionChatInteractiva.RechazarReservaChat(
                reservaId = objetivo.id,
                etiqueta = "RECHAZAR RESERVA #${objetivo.id}",
                motivo = motivo
            ),
            accionSecundariaInteractiva = AccionChatInteractiva.AprobarReservaChat(
                reservaId = objetivo.id,
                etiqueta = "APROBAR RESERVA #${objetivo.id}"
            ),
            nuevoContexto = contexto.copy(
                ultimaCanchaId = objetivo.canchaId,
                ultimaReservaId = objetivo.id
            )
        )
    }

    private fun responderModoCadete(
        q: String,
        correoUsuario: String,
        tipoSolicitante: String,
        canchas: List<CanchaModel>,
        reservas: List<ReservaModel>,
        climaActual: CondicionClimaTactico?,
        contexto: ContextoConversacion
    ): RespuestaChatbot {
        val misReservas = reservas.filter {
            correoUsuario.isBlank() || it.correoUsuario.equals(correoUsuario, ignoreCase = true)
        }.sortedByDescending { it.id }

        return when {
            coincideAlguno(q, "proxima reserva", "siguiente reserva", "comprobante", "folio", "pase", "credencial", "ingreso", "entrar", "guardia") -> {
                val proxima = misReservas.firstOrNull { it.estado.equals("APROBADA", ignoreCase = true) }
                    ?: misReservas.firstOrNull { it.estado.equals("PENDIENTE", ignoreCase = true) }
                if (proxima == null) {
                    RespuestaChatbot(
                        texto = "No tienes reservas activas aún. Cuando crees una, aquí verás tu Folio y Pase Digital Militar listo para presentar en guardia.",
                        accionRuta = Rutas.NUEVA_RESERVA,
                        accionTexto = "CREAR MI PRIMERA RESERVA",
                        sugerenciasDinamicas = listOf(
                            SugerenciaRapida("¿Qué hay libre?", "¿Qué cancha hay libre hoy?"),
                            SugerenciaRapida("Reservar Fútbol", "Reservar fútbol hoy en la tarde")
                        )
                    )
                } else {
                    RespuestaChatbot(
                        texto = buildString {
                            appendLine("Tu próxima reserva activa:")
                            appendLine("• Recinto: ${proxima.nombreCancha}")
                            appendLine("• Fecha y Bloque: ${proxima.fechaVisible()} (${proxima.bloqueHorario})")
                            appendLine("• Estado: ${proxima.estado}")
                            appendLine("• Folio: ${proxima.folioUnico()}")
                            append("• Pase Guardia: ${proxima.codigoPaseEfectivo()}")
                        },
                        accionRuta = Rutas.detalleReserva(proxima.id),
                        accionTexto = "ABRIR COMPROBANTE DIGITAL",
                        accionInteractiva = if (proxima.estado.equals("PENDIENTE", ignoreCase = true)) {
                            AccionChatInteractiva.CancelarReservaChat(
                                reservaId = proxima.id,
                                nombreCancha = proxima.nombreCancha,
                                resumenHorario = "${proxima.fechaVisible()} • ${proxima.bloqueHorario}"
                            )
                        } else {
                            null
                        },
                        nuevoContexto = contexto.copy(
                            ultimaCanchaId = proxima.canchaId,
                            ultimaReservaId = proxima.id
                        ),
                        sugerenciasDinamicas = listOf(
                            SugerenciaRapida("Sincronizar", "Sincronizar con el servidor"),
                            SugerenciaRapida("Ver clima", "¿Cómo está el clima?"),
                            SugerenciaRapida("Cancelar reserva", "Cancelar mi reserva")
                        )
                    )
                }
            }

            coincideAlguno(q, "como reserv", "nueva reserva", "hacer una reserva", "solicitar", "paso a paso", "reservar") -> {
                RespuestaChatbot(
                    texto = buildString {
                        appendLine("Reservar es súper simple:")
                        appendLine("1. Escríbeme o díctame por voz: «Reservar tenis mañana en la tarde».")
                        appendLine("2. O indícame tu grupo: «Somos 16 personas, ¿qué cancha sirve hoy?».")
                        append("3. Confirma en 1 toque y se sincroniza directo con el servidor central.")
                    }.trim(),
                    accionRuta = Rutas.NUEVA_RESERVA,
                    accionTexto = "IR A NUEVA RESERVA",
                    sugerenciasDinamicas = listOf(
                        SugerenciaRapida("Reservar Fútbol", "Quiero reservar fútbol hoy en la tarde"),
                        SugerenciaRapida("Somos 14 personas", "Somos 14 personas, ¿qué cancha sirve hoy?"),
                        SugerenciaRapida("Clima hoy", "¿Cómo está el clima?")
                    )
                )
            }

            coincideAlguno(q, "mis reservas", "mi reserva", "estado", "aprobada", "pendiente", "rechazada") -> {
                val resumen = if (misReservas.isEmpty()) {
                    "Aún no tienes reservas registradas. ¿Quieres crear tu primera reserva ahora?"
                } else {
                    val aprobadas = misReservas.count { it.estado == "APROBADA" }
                    val pendientes = misReservas.count { it.estado == "PENDIENTE" }
                    val ultimas = misReservas.take(3).joinToString("\n") {
                        "• ${it.nombreCancha} (${it.fechaVisible()} ${it.bloqueHorario}) — ${it.estado}"
                    }
                    buildString {
                        appendLine("Tienes ${misReservas.size} reserva(s): $aprobadas aprobada(s) y $pendientes pendiente(s).")
                        appendLine()
                        append(ultimas)
                    }
                }
                RespuestaChatbot(
                    texto = resumen,
                    accionRuta = if (misReservas.isEmpty()) Rutas.NUEVA_RESERVA else Rutas.MIS_RESERVAS,
                    accionTexto = if (misReservas.isEmpty()) "CREAR RESERVA" else "ABRIR MIS RESERVAS",
                    accionInteractiva = AccionChatInteractiva.SincronizarServidorChat,
                    nuevoContexto = contexto.copy(ultimaReservaId = misReservas.firstOrNull()?.id),
                    sugerenciasDinamicas = listOf(
                        SugerenciaRapida("Ver mi pase", "Dame mi folio y pase"),
                        SugerenciaRapida("Cancelar reserva", "Quiero cancelar mi reserva"),
                        SugerenciaRapida("Nueva reserva", "¿Qué hay libre hoy?")
                    )
                )
            }

            coincideAlguno(q, "reprogram", "cambiar hora", "cambiar dia") -> {
                RespuestaChatbot(
                    texto = "Desde «Mis Reservas» puedes reprogramar fecha/hora en reservas no aprobadas o cancelar aquí mismo diciendo «Cancelar mi reserva».",
                    accionRuta = Rutas.MIS_RESERVAS,
                    accionTexto = "IR A MIS RESERVAS"
                )
            }

            coincideAlguno(q, "lista de espera", "espera", "cupo", "ocupado") -> {
                RespuestaChatbot(
                    texto = "Si el horario que buscas está ocupado, puedes anotarte en la Lista de Espera en 1 toque desde Horarios o desde este chat. Si alguien cancela, te notificamos al instante.",
                    accionRuta = Rutas.CALENDARIO,
                    accionTexto = "VER HORARIOS Y LISTA DE ESPERA"
                )
            }

            coincideAlguno(q, "implemento", "balon", "peto", "equipo deportivo", "nomina", "invitado", "aforo") -> {
                RespuestaChatbot(
                    texto = "Al crear una reserva puedes seleccionar la cantidad exacta de asistentes (validada contra el aforo del recinto), pedir implementos deportivos (balones, petos, conos, cronómetro) y agregar la nómina de participantes con RUT.",
                    accionRuta = Rutas.NUEVA_RESERVA,
                    accionTexto = "CREAR RESERVA"
                )
            }

            coincideAlguno(q, "horario", "bloque", "hora", "lunes", "martes", "miercoles", "jueves", "viernes", "disponibilidad", "calendario", "manana", "tarde") -> {
                val diaConsultado = detectarDiaExplicito(q)
                val texto = if (diaConsultado != null) {
                    val fechaIso = Horarios.proximaFechaParaDia(diaConsultado)
                    val ocupados = reservas
                        .filter {
                            it.estado != "RECHAZADA" &&
                                (if (it.fecha.isNotBlank()) it.fecha == fechaIso else it.diaSemana.equals(diaConsultado, ignoreCase = true))
                        }
                        .map { it.bloqueHorario }
                        .toSet()
                    val libres = Horarios.bloquesOficiales.filterNot { it in ocupados }
                    buildString {
                        appendLine("Disponibilidad para el $diaConsultado (${Horarios.formatearFechaCorta(fechaIso)}):")
                        if (libres.isNotEmpty()) {
                            append("• Bloques 100% libres: ${libres.joinToString(", ")}")
                        } else {
                            append("• Hay actividad en todos los bloques, pero varios recintos siguen libres en Horarios.")
                        }
                    }.trim()
                } else {
                    buildString {
                        appendLine("Bloques oficiales de 90 minutos (Lunes a Viernes):")
                        Horarios.bloquesOficiales.forEach { appendLine("• $it") }
                    }.trim()
                }
                RespuestaChatbot(
                    texto = texto,
                    accionRuta = Rutas.CALENDARIO,
                    accionTexto = "VER HORARIOS POR RECINTO",
                    nuevoContexto = if (diaConsultado != null) contexto.copy(ultimoDiaSemana = diaConsultado, ultimaFechaIso = Horarios.proximaFechaParaDia(diaConsultado)) else contexto
                )
            }

            coincideAlguno(q, "recinto", "cancha", "instalacion", "disponible", "libre", "mantencion", "abiert") -> {
                val operativas = canchas.filter { !it.enMantencion }
                val enMantencion = canchas.filter { it.enMantencion }
                val ejemplos = operativas.take(6).joinToString("\n") {
                    val tipo = if (esRecintoTechado(it)) "Techado" else "Exterior"
                    "• ${it.nombre} (Aforo ${it.capacidad} • $tipo)"
                }
                RespuestaChatbot(
                    texto = buildString {
                        appendLine("Recintos disponibles hoy: ${operativas.size} de ${canchas.size}.")
                        if (climaActual != null) {
                            appendLine("Clima actual: ${climaActual.iconoClima} ${climaActual.temperaturaTexto} (${climaActual.estadoDescripcion}).")
                        }
                        appendLine(ejemplos)
                        if (enMantencion.isNotEmpty()) {
                            appendLine()
                            append("En mantención (${enMantencion.size}): ${enMantencion.joinToString(", ") { it.nombre }}.")
                        }
                    }.trim(),
                    accionRuta = Rutas.HOME_CADETE,
                    accionTexto = "VER TODOS LOS RECINTOS",
                    sugerenciasDinamicas = listOf(
                        SugerenciaRapida("Recintos techados", "¿Qué recintos techados hay disponibles?"),
                        SugerenciaRapida("Somos 16 personas", "Somos 16 personas, ¿qué cancha sirve hoy?"),
                        SugerenciaRapida("Reservar Fútbol", "Reservar fútbol hoy en la tarde")
                    )
                )
            }

            coincideAlguno(q, "torneo", "evento", "equipo", "escuadra", "competencia", "fixture", "partido") -> {
                RespuestaChatbot(
                    texto = "En «Torneos» puedes ver campeonatos activos, consultar resultados y fixture en vivo e inscribir tu escuadra directamente en cada torneo.",
                    accionRuta = Rutas.EVENTOS,
                    accionTexto = "VER TORNEOS Y FIXTURE"
                )
            }

            coincideAlguno(q, "institucion", "colegio", "beneficencia", "federacion", "convenio", "sector", "estamento") -> {
                val grupoActual = Horarios.detectarGrupoDeTipo(tipoSolicitante.ifBlank { "Cadete Escuela Militar" })
                RespuestaChatbot(
                    texto = "Tu sector activo es «${grupoActual.tituloGrupo}». Al reservar se aplica automáticamente tu perfil institucional.",
                    accionRuta = Rutas.NUEVA_RESERVA,
                    accionTexto = "RESERVAR AHORA"
                )
            }

            else -> {
                RespuestaChatbot(
                    texto = buildString {
                        appendLine("Puedo ayudarte con texto o voz a:")
                        appendLine("• Reservar en 1 toque (ej: «Reservar fútbol mañana en la tarde»)")
                        appendLine("• Recomendar recintos por grupo (ej: «Somos 14 personas, ¿qué hay libre?»)")
                        appendLine("• Consultar el clima (Open-Meteo) y sugerir recintos techados")
                        appendLine("• Ver tu pase/folio, cancelar reservas y sincronizar con Spring Boot")
                    }.trim(),
                    sugerenciasDinamicas = sugerenciasParaPerfil(esAdmin = false)
                )
            }
        }
    }

    private fun responderModoAdmin(
        q: String,
        canchas: List<CanchaModel>,
        reservas: List<ReservaModel>,
        usuarios: List<UsuarioModel>,
        climaActual: CondicionClimaTactico?,
        contexto: ContextoConversacion
    ): RespuestaChatbot {
        val pendientes = reservas.filter { it.estado.equals("PENDIENTE", ignoreCase = true) }
        val aprobadas = reservas.filter { it.estado.equals("APROBADA", ignoreCase = true) }
        val usuariosPendientes = usuarios.filter { it.estadoCuenta.equals("PENDIENTE", ignoreCase = true) }
        val enMantencion = canchas.filter { it.enMantencion }

        return when {
            coincideAlguno(q, "check in", "checkin", "asistencia", "guardia", "presentismo") -> {
                RespuestaChatbot(
                    texto = "Puedes revisar y registrar el Check-In de las reservas aprobadas desde la Gestión de Solicitudes o la Ficha de Detalle de cada reserva.",
                    accionRuta = Rutas.SOLICITUDES_ADMIN,
                    accionTexto = "GESTIÓN DE SOLICITUDES"
                )
            }

            coincideAlguno(q, "usuario", "confirmar", "alta", "dotacion", "registro", "cuenta") -> {
                if (usuariosPendientes.isEmpty()) {
                    RespuestaChatbot(
                        texto = "No hay cuentas nuevas esperando confirmación. Total registrados: ${usuarios.size}.",
                        accionRuta = Rutas.USUARIOS_ADMIN,
                        accionTexto = "VER DOTACIÓN"
                    )
                } else if (usuariosPendientes.size == 1) {
                    val u = usuariosPendientes.first()
                    RespuestaChatbot(
                        texto = "Hay 1 usuario esperando confirmación:\n• ${u.nombre}\n• Correo: ${u.correo}\n• Perfil: ${u.tipoSolicitante}\n\nPuedes aprobar su cuenta ahora mismo:",
                        accionRuta = Rutas.USUARIOS_ADMIN,
                        accionTexto = "GESTIONAR USUARIOS",
                        accionInteractiva = AccionChatInteractiva.AprobarUsuarioChat(
                            usuarioId = u.id,
                            nombreUsuario = u.nombre
                        )
                    )
                } else {
                    val lista = usuariosPendientes.take(4).joinToString("\n") {
                        "• ${it.nombre} (${it.correo})"
                    }
                    RespuestaChatbot(
                        texto = "Hay ${usuariosPendientes.size} usuarios por confirmar:\n$lista\n\nPuedes aprobarlos todos en 1 toque o gestionarlos individualmente:",
                        accionRuta = Rutas.USUARIOS_ADMIN,
                        accionTexto = "GESTIONAR USUARIOS",
                        accionInteractiva = AccionChatInteractiva.AprobarTodosUsuariosPendientesChat(usuariosPendientes.size)
                    )
                }
            }

            coincideAlguno(q, "aprobar", "pendiente", "solicitud", "visto bueno") -> {
                if (pendientes.isEmpty()) {
                    RespuestaChatbot(
                        texto = "No hay solicitudes pendientes de aprobación en este momento. Puedes sincronizar con el servidor para verificar si llegaron nuevas desde otros celulares.",
                        accionRuta = Rutas.SOLICITUDES_ADMIN,
                        accionTexto = "VER TODAS LAS SOLICITUDES",
                        accionInteractiva = AccionChatInteractiva.SincronizarServidorChat
                    )
                } else if (pendientes.size == 1) {
                    val unica = pendientes.first()
                    RespuestaChatbot(
                        texto = "Hay 1 solicitud pendiente:\n• ${unica.nombreCancha} — ${unica.nombreSolicitante} (${unica.fechaVisible()} ${unica.bloqueHorario})\n\nPuedes aprobarla o rechazarla aquí mismo (con sincronización Spring Boot):",
                        accionInteractiva = AccionChatInteractiva.AprobarReservaChat(
                            reservaId = unica.id,
                            etiqueta = "APROBAR RESERVA #${unica.id}"
                        ),
                        accionSecundariaInteractiva = AccionChatInteractiva.RechazarReservaChat(
                            reservaId = unica.id,
                            etiqueta = "RECHAZAR RESERVA #${unica.id}",
                            motivo = "Rechazada por Oficial de Guardia"
                        ),
                        nuevoContexto = contexto.copy(
                            ultimaCanchaId = unica.canchaId,
                            ultimaReservaId = unica.id
                        )
                    )
                } else {
                    val lista = pendientes.take(4).joinToString("\n") {
                        "• #${it.id} ${it.nombreCancha} — ${it.nombreSolicitante} (${it.fechaVisible()} ${it.bloqueHorario})"
                    }
                    RespuestaChatbot(
                        texto = "Hay ${pendientes.size} solicitudes esperando V°B°:\n$lista\n\nPuedes aprobarlas todas con sincronización inmediata o revisarlas una por una:",
                        accionRuta = Rutas.SOLICITUDES_ADMIN,
                        accionTexto = "REVISAR UNA POR UNA",
                        accionInteractiva = AccionChatInteractiva.AprobarTodasPendientesChat(pendientes.size),
                        nuevoContexto = contexto.copy(ultimaReservaId = pendientes.first().id),
                        sugerenciasDinamicas = listOf(
                            SugerenciaRapida("Rechazar primera", "Rechazar solicitud por tope de horario"),
                            SugerenciaRapida("Resumen hoy", "Dame el resumen operativo de hoy"),
                            SugerenciaRapida("Sincronizar", "Sincronizar con el servidor")
                        )
                    )
                }
            }

            coincideAlguno(q, "resumen", "hoy", "estado general", "panel", "mando", "panorama") -> {
                val asistencias = reservas.count { it.estadoAsistencia == "ASISTIO" }
                RespuestaChatbot(
                    texto = buildString {
                        appendLine("Resumen Operativo en Vivo:")
                        appendLine("• Recintos: ${canchas.size - enMantencion.size} operativos / ${enMantencion.size} en mantención")
                        appendLine("• Reservas: ${pendientes.size} pendientes, ${aprobadas.size} aprobadas ($asistencias Check-In)")
                        appendLine("• Usuarios por confirmar: ${usuariosPendientes.size}")
                        if (climaActual != null) {
                            append("• Clima: ${climaActual.iconoClima} ${climaActual.temperaturaTexto} (${climaActual.condicionOperacional})")
                        }
                    }.trim(),
                    accionRuta = if (pendientes.isNotEmpty()) Rutas.SOLICITUDES_ADMIN else Rutas.HOME_ADMIN,
                    accionTexto = if (pendientes.isNotEmpty()) "REVISAR PENDIENTES" else "IR AL PUESTO DE MANDO",
                    accionInteractiva = when {
                        pendientes.isNotEmpty() -> AccionChatInteractiva.AprobarTodasPendientesChat(pendientes.size)
                        usuariosPendientes.isNotEmpty() -> AccionChatInteractiva.AprobarTodosUsuariosPendientesChat(usuariosPendientes.size)
                        else -> AccionChatInteractiva.SincronizarServidorChat
                    },
                    sugerenciasDinamicas = listOf(
                        SugerenciaRapida("Aprobar pendientes", "Aprobar solicitudes pendientes"),
                        SugerenciaRapida("Confirmar usuarios", "Confirmar usuarios pendientes"),
                        SugerenciaRapida("Sincronizar", "Sincronizar con el servidor")
                    )
                )
            }

            coincideAlguno(q, "mantencion", "bloquear", "recinto", "cancha", "instalacion") -> {
                val detalle = if (enMantencion.isEmpty()) {
                    "Las ${canchas.size} instalaciones están 100% operativas.\nTip: puedes escribir «Poner en mantención fútbol por lluvia» para bloquear un recinto al instante."
                } else {
                    val lista = enMantencion.joinToString("\n") {
                        "• ${it.nombre}: ${it.motivoMantencion.ifBlank { "Mantención programada" }}"
                    }
                    "Recintos en mantención (${enMantencion.size}):\n$lista\n\nTip: puedes escribir «Habilitar ${enMantencion.first().nombre.substringBefore(" ")}» o usar el botón abajo."
                }
                val accionHabilitar = enMantencion.firstOrNull()?.let { primera ->
                    AccionChatInteractiva.CambiarMantencionCanchaChat(
                        canchaId = primera.id,
                        nombreCancha = primera.nombre,
                        activarMantencion = false
                    )
                }
                RespuestaChatbot(
                    texto = detalle,
                    accionRuta = Rutas.INSTALACIONES_ADMIN,
                    accionTexto = "CONTROL DE RECINTOS",
                    accionInteractiva = accionHabilitar,
                    nuevoContexto = contexto.copy(ultimaCanchaId = enMantencion.firstOrNull()?.id)
                )
            }

            coincideAlguno(q, "estadistica", "reporte", "demanda", "pdf", "csv", "exportar", "ocupacion") -> {
                val activas = reservas.filter { it.estado != "RECHAZADA" }
                val diaPico = activas.groupingBy { it.diaSemana }.eachCount().maxByOrNull { it.value }
                RespuestaChatbot(
                    texto = buildString {
                        appendLine("Indicadores rápidos:")
                        appendLine("• Reservas activas: ${activas.size}")
                        if (diaPico != null) appendLine("• Día peak: ${diaPico.key} (${diaPico.value})")
                        append("En Reportes puedes ver gráficos y exportar el informe en PDF o CSV.")
                    }.trim(),
                    accionRuta = Rutas.REPORTES,
                    accionTexto = "ABRIR REPORTES Y EXPORTAR"
                )
            }

            coincideAlguno(q, "torneo", "evento", "competencia", "campeonato", "crear") -> {
                RespuestaChatbot(
                    texto = "Puedes crear un torneo oficial con bloqueo automático del recinto y gestionar su fixture y resultados desde Torneos.",
                    accionRuta = Rutas.CREAR_EVENTO,
                    accionTexto = "CREAR TORNEO OFICIAL"
                )
            }

            else -> {
                RespuestaChatbot(
                    texto = buildString {
                        appendLine("En Modo Administrador puedo ayudarte (con texto o voz) a:")
                        appendLine("• «Aprobar pendientes» o «Rechazar solicitud por motivo» (sincronizado con Spring Boot)")
                        appendLine("• «Confirmar usuarios» nuevos directamente en 1 toque")
                        appendLine("• «Poner en mantención fútbol por lluvia» o «Habilitar piscina»")
                        appendLine("• Consultar el clima del campus y sincronizar el servidor")
                    }.trim(),
                    sugerenciasDinamicas = sugerenciasParaPerfil(esAdmin = true)
                )
            }
        }
    }

    private fun responderPorRecintos(
        encontradas: List<CanchaModel>,
        reservas: List<ReservaModel>,
        climaActual: CondicionClimaTactico?,
        esAdmin: Boolean,
        contexto: ContextoConversacion
    ): RespuestaChatbot {
        val lineas = encontradas.take(3).joinToString("\n\n") { cancha ->
            val activas = reservas.filter { it.canchaId == cancha.id && it.estado != "RECHAZADA" }
            val tipoTxt = if (esRecintoTechado(cancha)) "Techado" else "Al aire libre"
            val estadoTxt = if (cancha.enMantencion) {
                "EN MANTENCIÓN (${cancha.motivoMantencion.ifBlank { "Bloqueo técnico" }})"
            } else {
                "DISPONIBLE ($tipoTxt)"
            }
            val reservasTxt = if (activas.isEmpty()) {
                "Sin reservas ocupadas."
            } else {
                "Ocupada en: ${activas.take(2).joinToString(", ") { "${it.fechaVisible()} ${it.bloqueHorario}" }}."
            }
            "• ${cancha.nombre} (Aforo ${cancha.capacidad})\n  Estado: $estadoTxt • $reservasTxt"
        }

        val primera = encontradas.first()
        val nuevoCtx = contexto.copy(ultimaCanchaId = primera.id)

        if (!esAdmin && !primera.enMantencion) {
            val diaHoy = Horarios.diaSemanaDeFecha(Horarios.hoyHabil())
            val fechaIso = Horarios.fechaHoyHabilIso()
            val bloqueLibre = encontrarPrimerBloqueLibre(primera.id, fechaIso, diaHoy, reservas)
            val avisoClima = if (!esRecintoTechado(primera) && climaActual?.esAptoParaAireLibre == false) {
                "\n⚠️ Aviso clima: ${climaActual.iconoClima} ${climaActual.estadoDescripcion}."
            } else {
                ""
            }
            if (bloqueLibre != null) {
                return RespuestaChatbot(
                    texto = "$lineas$avisoClima\n\n¿Quieres reservar ${primera.nombre} el ${Horarios.formatearFechaCorta(fechaIso)} ($bloqueLibre)?",
                    accionRuta = Rutas.fichaCancha(primera.id),
                    accionTexto = "VER FICHA DEL RECINTO",
                    accionInteractiva = AccionChatInteractiva.ConfirmarReservaRapida(
                        canchaId = primera.id,
                        nombreCancha = primera.nombre,
                        fechaIso = fechaIso,
                        diaSemana = diaHoy,
                        bloqueHorario = bloqueLibre,
                        cantidadAsistentes = (contexto.ultimaCantidadPersonas ?: 10).coerceAtMost(primera.capacidad)
                    ),
                    nuevoContexto = nuevoCtx.copy(ultimoDiaSemana = diaHoy, ultimaFechaIso = fechaIso, ultimoBloqueHorario = bloqueLibre),
                    sugerenciasDinamicas = listOf(
                        SugerenciaRapida("Reservar mañana", "Resérvalo mañana"),
                        SugerenciaRapida("En la tarde", "Resérvalo hoy en la tarde"),
                        SugerenciaRapida("Ver clima", "¿Cómo está el clima?")
                    )
                )
            }
        }

        return if (esAdmin) {
            RespuestaChatbot(
                texto = lineas,
                accionRuta = Rutas.editarCancha(primera.id),
                accionTexto = "EDITAR RECINTO",
                accionInteractiva = AccionChatInteractiva.CambiarMantencionCanchaChat(
                    canchaId = primera.id,
                    nombreCancha = primera.nombre,
                    activarMantencion = !primera.enMantencion,
                    motivo = if (!primera.enMantencion) "Mantención programada desde Asistente" else ""
                ),
                nuevoContexto = nuevoCtx,
                sugerenciasDinamicas = listOf(
                    SugerenciaRapida("Resumen hoy", "Dame el resumen operativo de hoy"),
                    SugerenciaRapida("Aprobar pendientes", "Aprobar solicitudes pendientes"),
                    SugerenciaRapida("Ver mantención", "¿Qué recintos están en mantención?")
                )
            )
        } else {
            RespuestaChatbot(
                texto = lineas,
                accionRuta = Rutas.fichaCancha(primera.id),
                accionTexto = "VER FICHA DEL RECINTO",
                nuevoContexto = nuevoCtx
            )
        }
    }

    // ==================== UTILIDADES DE NLP Y CONTEXTO ====================

    private fun resolverCanchaDeContexto(
        q: String,
        canchas: List<CanchaModel>,
        contexto: ContextoConversacion
    ): CanchaModel? {
        val id = contexto.ultimaCanchaId ?: return null
        val usaReferenciaContextual = coincideAlguno(
            q,
            "reservalo", "reservala", "agendalo", "agendala", "ese", "esa", "mismo", "misma",
            "ponlo", "ponla", "habilitalo", "habilitala", "bloquealo", "bloqueala", "cancelala", "cancelalo",
            "mejor manana", "y manana", "en la tarde", "en la manana", "en la noche", "pasado manana"
        ) || detectarDiaExplicito(q) != null || detectarBloqueEnConsulta(q) != null
        return if (usaReferenciaContextual) canchas.firstOrNull { it.id == id } else null
    }

    private fun detectarDiaExplicito(q: String): String? {
        if ("pasado manana" in q) {
            val fecha = Horarios.hoyHabil().plusDays(2)
            val dia = Horarios.diaSemanaDeFecha(fecha)
            return if (dia in Horarios.diasHabiles) dia else "Lunes"
        }
        if ("manana" in q && !q.contains("en la manana") && !q.contains("de la manana") && !q.contains("por la manana")) {
            val manana = Horarios.hoyHabil().plusDays(1)
            val dia = Horarios.diaSemanaDeFecha(manana)
            return if (dia in Horarios.diasHabiles) dia else "Lunes"
        }
        if ("hoy" in q || "ahora" in q) {
            return Horarios.diaSemanaDeFecha(Horarios.hoyHabil())
        }
        return Horarios.diasHabiles.firstOrNull { normalizar(it) in q }
    }

    private fun detectarDiaEnConsulta(q: String, contexto: ContextoConversacion = ContextoConversacion()): String {
        return detectarDiaExplicito(q)
            ?: contexto.ultimoDiaSemana
            ?: Horarios.diaSemanaDeFecha(Horarios.hoyHabil())
    }

    private fun detectarFranjaHoraria(q: String): List<String>? {
        return when {
            coincideAlguno(q, "en la manana", "por la manana", "de la manana", "temprano", "bloque am") -> bloquesManana
            coincideAlguno(q, "en la noche", "tarde noche", "ultima hora", "ultimo bloque") -> bloquesNoche
            coincideAlguno(q, "en la tarde", "por la tarde", "de la tarde", "despues de almuerzo", "bloque pm") -> bloquesTarde
            else -> null
        }
    }

    private fun detectarBloqueEnConsulta(q: String): String? {
        val directo = Horarios.bloquesOficiales.firstOrNull { bloque ->
            val horaInicio = bloque.substringBefore("-").trim()
            val horaCorta = horaInicio.substringBefore(":").trimStart('0')
            q.contains(horaInicio) || q.contains("$horaCorta:") || q.contains("a las $horaCorta")
        }
        if (directo != null) return directo

        // Heurística conversacional para horas en formato 12h (ej: "a las 4", "a las 6", "a las 7")
        val regexHora = Regex("(?:a las|las)\\s+(\\d{1,2})(?!\\d)")
        val horaNum = regexHora.find(q)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: return null
        return when (horaNum) {
            8 -> "08:00 - 09:30"
            9, 10 -> "09:45 - 11:15"
            11, 12 -> "11:30 - 13:00"
            2, 14, 15 -> "14:30 - 16:00"
            4, 16, 17 -> "16:15 - 17:45"
            6, 18 -> "18:00 - 19:30"
            7, 19, 20 -> "19:00 - 20:30"
            else -> null
        }
    }

    private fun detectarBloqueOFranjaLibre(
        q: String,
        canchaId: Int,
        fechaIso: String,
        diaSemana: String,
        reservas: List<ReservaModel>
    ): String? {
        detectarBloqueEnConsulta(q)?.let { return it }
        val franja = detectarFranjaHoraria(q) ?: return null
        return franja.firstOrNull { !estaOcupado(canchaId, fechaIso, diaSemana, it, reservas) } ?: franja.first()
    }

    private fun extraerCantidadPersonas(q: String): Int? {
        val patrones = listOf(
            Regex("(?:somos|para|grupo de|con|aforo(?: de)?)\\s+(\\d{1,3})"),
            Regex("(\\d{1,3})\\s+(?:personas|persona|cadetes|jugadores|alumnos|asistentes|integrantes)")
        )
        for (regex in patrones) {
            val match = regex.find(q)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (match != null && match in 1..200) return match
        }
        return null
    }

    private fun extraerMotivo(consultaOriginal: String, esMantencion: Boolean): String {
        val regex = Regex("(?i)(?:por|motivo:?|debido a)\\s+(.+)$")
        val encontrado = regex.find(consultaOriginal.trim())?.groupValues?.getOrNull(1)?.trim().orEmpty()
        if (encontrado.isNotBlank()) {
            return encontrado.replaceFirstChar { it.uppercase() }
        }
        return if (esMantencion) "Mantención preventiva" else ""
    }

    private fun estaOcupado(
        canchaId: Int,
        fechaIso: String,
        diaSemana: String,
        bloqueHorario: String,
        reservas: List<ReservaModel>
    ): Boolean {
        return reservas.any { r ->
            r.canchaId == canchaId &&
                r.bloqueHorario == bloqueHorario &&
                !r.estado.equals("RECHAZADA", ignoreCase = true) &&
                (if (r.fecha.isNotBlank()) r.fecha == fechaIso else r.diaSemana.equals(diaSemana, ignoreCase = true))
        }
    }

    private fun encontrarPrimerBloqueLibre(
        canchaId: Int,
        fechaIso: String,
        diaSemana: String,
        reservas: List<ReservaModel>
    ): String? {
        return Horarios.bloquesOficiales.firstOrNull { bloque ->
            !estaOcupado(canchaId, fechaIso, diaSemana, bloque, reservas)
        }
    }

    private fun buscarCanchasEnConsulta(q: String, canchas: List<CanchaModel>): List<CanchaModel> {
        val sinonimos = mapOf(
            "futbolito" to "futbolito",
            "baby" to "futbolito",
            "futbol" to "futbol",
            "estadio" to "futbol",
            "rugby" to "rugby",
            "tenis" to "tenis",
            "arcilla" to "tenis",
            "piscina" to "piscina",
            "natacion" to "piscina",
            "nadar" to "piscina",
            "polideportivo" to "gimnasio",
            "gimnasio" to "gimnasio",
            "gym" to "musculacion",
            "pesas" to "musculacion",
            "musculacion" to "musculacion",
            "pista" to "pista",
            "atletica" to "atletica",
            "atletismo" to "atletica",
            "correr" to "atletica",
            "basquetbol" to "basquet",
            "basquet" to "basquet",
            "basket" to "basquet",
            "voleibol" to "voleibol",
            "voley" to "voleibol",
            "esgrima" to "esgrima",
            "combate" to "esgrima",
            "picadero" to "picadero",
            "ecuestre" to "ecuestre",
            "equitacion" to "ecuestre",
            "caballo" to "ecuestre",
            "poligono" to "poligono",
            "tiro" to "poligono",
            "disparo" to "poligono",
            "pentatlon" to "pentatlon",
            "obstaculos" to "pentatlon"
        )

        for ((clave, objetivo) in sinonimos) {
            if (clave in q) {
                val matches = canchas.filter {
                    val n = normalizar("${it.nombre} ${it.categoria}")
                    n.contains(objetivo)
                }
                if (matches.isNotEmpty()) return matches
            }
        }

        return canchas.filter { cancha ->
            val nombreNorm = normalizar(cancha.nombre)
            nombreNorm.length >= 5 && q.contains(nombreNorm)
        }
    }

    private fun coincideAlguno(texto: String, vararg patrones: String): Boolean {
        return patrones.any { texto.contains(it) }
    }

    private fun normalizar(texto: String): String {
        val sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return sinAcentos.lowercase(Locale.getDefault()).trim()
    }
}
