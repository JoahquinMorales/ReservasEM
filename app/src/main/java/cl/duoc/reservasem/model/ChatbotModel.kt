package cl.duoc.reservasem.model

import cl.duoc.reservasem.navigation.Rutas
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
        val motivo: String = "Reserva rápida vía Asistente"
    ) : AccionChatInteractiva()

    data class UnirseListaEsperaChat(
        val canchaId: Int,
        val nombreCancha: String,
        val fechaIso: String,
        val diaSemana: String,
        val bloqueHorario: String
    ) : AccionChatInteractiva()

    data class AprobarReservaChat(
        val reservaId: Int,
        val etiqueta: String
    ) : AccionChatInteractiva()

    data class AprobarTodasPendientesChat(
        val cantidad: Int
    ) : AccionChatInteractiva()
}

data class MensajeChat(
    val id: Long,
    val texto: String,
    val esDelUsuario: Boolean,
    val hora: String = horaActual(),
    val accionRuta: String? = null,
    val accionTexto: String? = null,
    val accionInteractiva: AccionChatInteractiva? = null,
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
    val accionInteractiva: AccionChatInteractiva? = null
)

/**
 * Interfaz extensible para motor conversacional (offline por defecto, extensible a IA en la nube u on-device).
 */
interface AsistenteIAProvider {
    fun responder(
        consulta: String,
        esAdmin: Boolean,
        nombreUsuario: String,
        correoUsuario: String,
        tipoSolicitante: String,
        canchas: List<CanchaModel>,
        reservas: List<ReservaModel>,
        usuarios: List<UsuarioModel>
    ): RespuestaChatbot
}

private fun horaActual(): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}

/**
 * Motor local inteligente con acciones directas para ReservasEM.
 * Se adapta al perfil activo (Usuario vs Oficial Administrador), consulta Room en tiempo real
 * y permite reservar, anotarse en lista de espera o aprobar solicitudes en 1 toque dentro del chat.
 */
object MotorChatbotReservas : AsistenteIAProvider {

    fun sugerenciasParaPerfil(esAdmin: Boolean): List<SugerenciaRapida> {
        return if (esAdmin) {
            listOf(
                SugerenciaRapida("Resumen hoy", "Dame el resumen operativo de hoy"),
                SugerenciaRapida("Aprobar pendientes", "Aprobar solicitudes pendientes"),
                SugerenciaRapida("Validar QR Guardia", "¿Cómo escaneo un pase QR?"),
                SugerenciaRapida("Confirmar usuarios", "¿Hay usuarios por confirmar?"),
                SugerenciaRapida("Mantención", "¿Qué recintos están en mantención?"),
                SugerenciaRapida("Reportes PDF/CSV", "Ver estadísticas de reservas")
            )
        } else {
            listOf(
                SugerenciaRapida("Reservar Fútbol hoy", "Quiero reservar fútbol hoy a las 16:15"),
                SugerenciaRapida("Recintos libres", "¿Qué recintos están disponibles?"),
                SugerenciaRapida("Horarios", "¿Cuáles son los bloques horarios?"),
                SugerenciaRapida("Mi Pase QR", "¿Cómo veo mis reservas y mi pase QR?"),
                SugerenciaRapida("Torneos", "Ver torneos y equipos"),
                SugerenciaRapida("¿Cómo reservo?", "¿Cómo hago una reserva paso a paso?")
            )
        }
    }

    fun generarBienvenida(
        esAdmin: Boolean,
        nombreUsuario: String,
        tipoSolicitante: String,
        canchas: List<CanchaModel>,
        reservas: List<ReservaModel>,
        usuarios: List<UsuarioModel>
    ): MensajeChat {
        val saludoNombre = nombreUsuario.ifBlank {
            if (esAdmin) "Oficial Administrador" else "Usuario"
        }

        val texto = if (esAdmin) {
            val pendientes = reservas.count { it.estado.equals("PENDIENTE", ignoreCase = true) }
            val usuariosPendientes = usuarios.count { it.estadoCuenta.equals("PENDIENTE", ignoreCase = true) }
            val enMantencion = canchas.count { it.enMantencion }
            buildString {
                appendLine("¡A sus órdenes, $saludoNombre!")
                appendLine("Soy tu Asistente de Mando con acciones rápidas.")
                appendLine()
                appendLine("Estado en vivo:")
                appendLine("• Solicitudes pendientes: $pendientes")
                appendLine("• Usuarios por confirmar: $usuariosPendientes")
                appendLine("• Recintos en mantención: $enMantencion de ${canchas.size}")
                appendLine()
                append("Puedes pedirme «Aprobar pendientes», consultar un recinto o abrir el Escáner QR de Guardia.")
            }
        } else {
            val operativas = canchas.count { !it.enMantencion }
            val grupo = Horarios.detectarGrupoDeTipo(tipoSolicitante.ifBlank { "Cadete Escuela Militar" })
            buildString {
                appendLine("¡Hola, $saludoNombre!")
                appendLine("Soy tu Asistente de Reservas (${grupo.tituloGrupo.substringBefore("(").trim()}).")
                appendLine()
                appendLine("Hay $operativas recintos disponibles hoy. Puedes reservar directo escribiendo algo como:")
                append("«Reservar fútbol martes 18:00» o tocar una opción rápida abajo.")
            }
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
        usuarios: List<UsuarioModel>
    ): RespuestaChatbot {
        val q = normalizar(consulta)
        if (q.isBlank()) {
            return RespuestaChatbot("Escribe una consulta o selecciona una de las opciones rápidas.")
        }

        if (coincideAlguno(q, "hola", "buenos dias", "buenas tardes", "buenas noches", "hey")) {
            return RespuestaChatbot(
                texto = if (esAdmin) {
                    "¡Saludos, ${nombreUsuario.ifBlank { "Oficial" }}! Puedo aprobar solicitudes pendientes aquí mismo, revisar usuarios o abrir el Escáner QR."
                } else {
                    "¡Hola, ${nombreUsuario.ifBlank { "Usuario" }}! Escríbeme qué cancha, día y hora quieres (ej: «Reservar tenis jueves 09:45») y la reservo contigo en 1 toque."
                }
            )
        }
        if (coincideAlguno(q, "gracias", "muchas gracias", "genial", "perfecto", "vale")) {
            return RespuestaChatbot(
                texto = if (esAdmin) {
                    "¡A sus órdenes! Avísame si necesitas revisar otra solicitud, recinto o reporte."
                } else {
                    "¡Con gusto! Que disfrutes tu actividad deportiva."
                }
            )
        }

        val canchasCoincidentes = buscarCanchasEnConsulta(q, canchas)

        // Detección de intención directa de RESERVA EN 1 TOQUE (modo usuario)
        if (!esAdmin && canchasCoincidentes.isNotEmpty() && coincideAlguno(q, "reservar", "quiero", "agendar", "pedir", "apartar", "solicitar")) {
            return construirAccionReservaDirecta(q, canchasCoincidentes.first(), reservas)
        }

        // Búsqueda específica de un recinto mencionado por nombre o deporte
        if (canchasCoincidentes.isNotEmpty() && !coincideAlguno(q, "como reservo", "paso a paso", "mis reservas")) {
            return responderPorRecintos(canchasCoincidentes, reservas, esAdmin)
        }

        return if (esAdmin) {
            responderModoAdmin(q, canchas, reservas, usuarios)
        } else {
            responderModoCadete(q, correoUsuario, tipoSolicitante, canchas, reservas)
        }
    }

    private fun construirAccionReservaDirecta(
        q: String,
        cancha: CanchaModel,
        reservas: List<ReservaModel>
    ): RespuestaChatbot {
        if (cancha.enMantencion) {
            return RespuestaChatbot(
                texto = "${cancha.nombre} está actualmente en mantención (${cancha.motivoMantencion.ifBlank { "bloqueo técnico" }}). ¿Quieres explorar otros recintos operativos?",
                accionRuta = Rutas.HOME_CADETE,
                accionTexto = "VER RECINTOS DISPONIBLES"
            )
        }

        val diaDetectado = detectarDiaEnConsulta(q)
        val fechaIso = Horarios.proximaFechaParaDia(diaDetectado)
        val bloqueDetectado = detectarBloqueEnConsulta(q)
            ?: encontrarPrimerBloqueLibre(cancha.id, fechaIso, diaDetectado, reservas)
            ?: Horarios.bloquesOficiales.first()

        val ocupado = reservas.any { r ->
            r.canchaId == cancha.id &&
                r.bloqueHorario == bloqueDetectado &&
                r.estado != "RECHAZADA" &&
                (if (r.fecha.isNotBlank()) r.fecha == fechaIso else r.diaSemana.equals(diaDetectado, ignoreCase = true))
        }

        return if (ocupado) {
            RespuestaChatbot(
                texto = buildString {
                    appendLine("${cancha.nombre} ya está reservada el ${Horarios.formatearFechaCorta(fechaIso)} ($bloqueDetectado).")
                    append("¿Quieres anotarte en la Lista de Espera? Te avisaremos al instante si se libera.")
                },
                accionInteractiva = AccionChatInteractiva.UnirseListaEsperaChat(
                    canchaId = cancha.id,
                    nombreCancha = cancha.nombre,
                    fechaIso = fechaIso,
                    diaSemana = diaDetectado,
                    bloqueHorario = bloqueDetectado
                )
            )
        } else {
            RespuestaChatbot(
                texto = buildString {
                    appendLine("¡Buenas noticias! ${cancha.nombre} está disponible:")
                    appendLine("• Fecha: ${Horarios.formatearFechaCorta(fechaIso)} ($diaDetectado)")
                    appendLine("• Bloque: $bloqueDetectado")
                    append("Toca el botón de abajo para confirmar la reserva y generar tu Pase QR ahora mismo.")
                },
                accionInteractiva = AccionChatInteractiva.ConfirmarReservaRapida(
                    canchaId = cancha.id,
                    nombreCancha = cancha.nombre,
                    fechaIso = fechaIso,
                    diaSemana = diaDetectado,
                    bloqueHorario = bloqueDetectado
                )
            )
        }
    }

    private fun detectarDiaEnConsulta(q: String): String {
        if ("manana" in q) {
            val manana = Horarios.hoyHabil().plusDays(1)
            val dia = Horarios.diaSemanaDeFecha(manana)
            return if (dia in Horarios.diasHabiles) dia else "Lunes"
        }
        if ("hoy" in q) {
            return Horarios.diaSemanaDeFecha(Horarios.hoyHabil())
        }
        return Horarios.diasHabiles.firstOrNull { normalizar(it) in q }
            ?: Horarios.diaSemanaDeFecha(Horarios.hoyHabil())
    }

    private fun detectarBloqueEnConsulta(q: String): String? {
        return Horarios.bloquesOficiales.firstOrNull { bloque ->
            val horaInicio = bloque.substringBefore("-").trim()
            val horaCorta = horaInicio.substringBefore(":").trimStart('0')
            q.contains(horaInicio) || q.contains("$horaCorta:") || q.contains("a las $horaCorta")
        }
    }

    private fun encontrarPrimerBloqueLibre(
        canchaId: Int,
        fechaIso: String,
        diaSemana: String,
        reservas: List<ReservaModel>
    ): String? {
        return Horarios.bloquesOficiales.firstOrNull { bloque ->
            reservas.none { r ->
                r.canchaId == canchaId &&
                    r.bloqueHorario == bloque &&
                    r.estado != "RECHAZADA" &&
                    (if (r.fecha.isNotBlank()) r.fecha == fechaIso else r.diaSemana.equals(diaSemana, ignoreCase = true))
            }
        }
    }

    private fun responderModoCadete(
        q: String,
        correoUsuario: String,
        tipoSolicitante: String,
        canchas: List<CanchaModel>,
        reservas: List<ReservaModel>
    ): RespuestaChatbot {
        val misReservas = reservas.filter {
            correoUsuario.isBlank() || it.correoUsuario.equals(correoUsuario, ignoreCase = true)
        }

        return when {
            coincideAlguno(q, "como reserv", "nueva reserva", "hacer una reserva", "solicitar", "paso a paso", "reservar") -> {
                RespuestaChatbot(
                    texto = buildString {
                        appendLine("Reservar es súper simple:")
                        appendLine("1. Elige el recinto, la fecha y un bloque libre de 90 min.")
                        appendLine("2. Indica cuántos asisten (y si necesitas implementos o nómina).")
                        appendLine("3. Confirma y recibirás al instante tu Pase QR escaneable y compartible.")
                        append("Tip: también puedes escribirme «Reservar fútbol martes 18:00» aquí mismo.")
                    }.trim(),
                    accionRuta = Rutas.NUEVA_RESERVA,
                    accionTexto = "IR A NUEVA RESERVA"
                )
            }

            coincideAlguno(q, "qr", "barra", "pase", "credencial", "ingreso", "entrar", "guardia") -> {
                val aprobadas = misReservas.count { it.estado.equals("APROBADA", ignoreCase = true) }
                val pendientes = misReservas.count { it.estado.equals("PENDIENTE", ignoreCase = true) }
                RespuestaChatbot(
                    texto = buildString {
                        appendLine("Cada reserva genera un Pase QR real y Código de Barras escaneable en guardia.")
                        appendLine("• Puedes compartir la imagen del pase por WhatsApp o correo con tus compañeros.")
                        append("• Tienes $aprobadas aprobada(s) y $pendientes pendiente(s).")
                    }.trim(),
                    accionRuta = Rutas.MIS_RESERVAS,
                    accionTexto = "VER MIS RESERVAS Y QR"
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
                    accionTexto = if (misReservas.isEmpty()) "CREAR RESERVA" else "ABRIR MIS RESERVAS"
                )
            }

            coincideAlguno(q, "reprogram", "cambiar hora", "cambiar dia", "cancelar", "eliminar", "anular") -> {
                RespuestaChatbot(
                    texto = "Desde «Mis Reservas» puedes reprogramar fecha/hora en reservas no aprobadas o cancelar solicitudes pendientes (si cancelas, avisamos automáticamente a la lista de espera).",
                    accionRuta = Rutas.MIS_RESERVAS,
                    accionTexto = "IR A MIS RESERVAS"
                )
            }

            coincideAlguno(q, "lista de espera", "espera", "cupo", "ocupado") -> {
                RespuestaChatbot(
                    texto = "Si el horario que buscas está ocupado, puedes anotarte en la Lista de Espera en 1 toque desde Horarios o desde este chat. Si alguien cancela, te enviamos una notificación al instante.",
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

            coincideAlguno(q, "horario", "bloque", "hora", "lunes", "martes", "miercoles", "jueves", "viernes", "disponibilidad", "calendario") -> {
                val diaConsultado = Horarios.diasHabiles.firstOrNull { normalizar(it) in q }
                val texto = if (diaConsultado != null) {
                    val ocupados = reservas
                        .filter { it.diaSemana.equals(diaConsultado, ignoreCase = true) && it.estado != "RECHAZADA" }
                        .map { it.bloqueHorario }
                        .toSet()
                    val libres = Horarios.bloquesOficiales.filterNot { it in ocupados }
                    buildString {
                        appendLine("Disponibilidad para el $diaConsultado:")
                        if (libres.isNotEmpty()) {
                            appendLine("• Bloques 100% libres: ${libres.joinToString(", ")}")
                        } else {
                            appendLine("• Hay reservas en todos los bloques, pero revisa por recinto específico en Horarios.")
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
                    accionTexto = "VER HORARIOS POR RECINTO"
                )
            }

            coincideAlguno(q, "recinto", "cancha", "instalacion", "disponible", "libre", "mantencion", "abiert") -> {
                val operativas = canchas.filter { !it.enMantencion }
                val enMantencion = canchas.filter { it.enMantencion }
                val ejemplos = operativas.take(5).joinToString("\n") {
                    "• ${it.nombre} (hasta ${it.capacidad} personas)"
                }
                RespuestaChatbot(
                    texto = buildString {
                        appendLine("Recintos disponibles hoy: ${operativas.size} de ${canchas.size}.")
                        appendLine(ejemplos)
                        if (enMantencion.isNotEmpty()) {
                            appendLine()
                            append("En mantención (${enMantencion.size}): ${enMantencion.joinToString(", ") { it.nombre }}.")
                        }
                    }.trim(),
                    accionRuta = Rutas.HOME_CADETE,
                    accionTexto = "VER TODOS LOS RECINTOS"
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
                        appendLine("Puedo ayudarte con:")
                        appendLine("• Reserva rápida en 1 toque (ej: «Reservar fútbol martes 18:00»)")
                        appendLine("• Ver recintos disponibles y horarios libres")
                        appendLine("• Revisar tus reservas, Pase QR o Lista de Espera")
                        append("• Ver torneos, equipos y resultados")
                    }.trim()
                )
            }
        }
    }

    private fun responderModoAdmin(
        q: String,
        canchas: List<CanchaModel>,
        reservas: List<ReservaModel>,
        usuarios: List<UsuarioModel>
    ): RespuestaChatbot {
        val pendientes = reservas.filter { it.estado.equals("PENDIENTE", ignoreCase = true) }
        val aprobadas = reservas.filter { it.estado.equals("APROBADA", ignoreCase = true) }
        val usuariosPendientes = usuarios.filter { it.estadoCuenta.equals("PENDIENTE", ignoreCase = true) }
        val enMantencion = canchas.filter { it.enMantencion }

        return when {
            coincideAlguno(q, "escaner", "escanear", "qr", "guardia", "check in", "checkin", "validar pase") -> {
                RespuestaChatbot(
                    texto = "Abre el Escáner QR de Guardia para leer pases con la cámara (o ingresar folio manual), validar el acceso en tiempo real y registrar el Check-In y devolución de implementos.",
                    accionRuta = Rutas.ESCANER_QR,
                    accionTexto = "ABRIR ESCÁNER QR GUARDIA"
                )
            }

            coincideAlguno(q, "aprobar", "pendiente", "solicitud", "visto bueno") -> {
                if (pendientes.isEmpty()) {
                    RespuestaChatbot(
                        texto = "No hay solicitudes pendientes de aprobación en este momento.",
                        accionRuta = Rutas.SOLICITUDES_ADMIN,
                        accionTexto = "VER TODAS LAS SOLICITUDES"
                    )
                } else if (pendientes.size == 1) {
                    val unica = pendientes.first()
                    RespuestaChatbot(
                        texto = "Hay 1 solicitud pendiente:\n• ${unica.nombreCancha} — ${unica.nombreSolicitante} (${unica.fechaVisible()} ${unica.bloqueHorario})\n\nPuedes aprobarla aquí mismo en 1 toque:",
                        accionInteractiva = AccionChatInteractiva.AprobarReservaChat(
                            reservaId = unica.id,
                            etiqueta = "APROBAR RESERVA #${unica.id}"
                        )
                    )
                } else {
                    val lista = pendientes.take(4).joinToString("\n") {
                        "• ${it.nombreCancha} — ${it.nombreSolicitante} (${it.fechaVisible()} ${it.bloqueHorario})"
                    }
                    RespuestaChatbot(
                        texto = "Hay ${pendientes.size} solicitudes esperando V°B°:\n$lista\n\nPuedes aprobarlas todas aquí mismo o revisarlas una por una:",
                        accionRuta = Rutas.SOLICITUDES_ADMIN,
                        accionTexto = "REVISAR UNA POR UNA",
                        accionInteractiva = AccionChatInteractiva.AprobarTodasPendientesChat(pendientes.size)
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
                        append("• Usuarios por confirmar: ${usuariosPendientes.size}")
                    }.trim(),
                    accionRuta = if (pendientes.isNotEmpty()) Rutas.SOLICITUDES_ADMIN else Rutas.HOME_ADMIN,
                    accionTexto = if (pendientes.isNotEmpty()) "REVISAR PENDIENTES" else "IR AL PUESTO DE MANDO"
                )
            }

            coincideAlguno(q, "usuario", "confirmar", "alta", "dotacion", "registro", "cuenta") -> {
                val detalle = if (usuariosPendientes.isEmpty()) {
                    "No hay cuentas nuevas esperando confirmación. Total registrados: ${usuarios.size}."
                } else {
                    val lista = usuariosPendientes.take(4).joinToString("\n") {
                        "• ${it.nombre} (${it.correo})"
                    }
                    "Hay ${usuariosPendientes.size} usuario(s) por confirmar:\n$lista"
                }
                RespuestaChatbot(
                    texto = detalle,
                    accionRuta = Rutas.USUARIOS_ADMIN,
                    accionTexto = "CONFIRMAR USUARIOS"
                )
            }

            coincideAlguno(q, "mantencion", "bloquear", "recinto", "cancha", "instalacion") -> {
                val detalle = if (enMantencion.isEmpty()) {
                    "Las ${canchas.size} instalaciones están 100% operativas."
                } else {
                    val lista = enMantencion.joinToString("\n") {
                        "• ${it.nombre}: ${it.motivoMantencion.ifBlank { "Mantención programada" }}"
                    }
                    "Recintos en mantención (${enMantencion.size}):\n$lista"
                }
                RespuestaChatbot(
                    texto = detalle,
                    accionRuta = Rutas.INSTALACIONES_ADMIN,
                    accionTexto = "CONTROL DE RECINTOS"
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
                        appendLine("En Modo Administrador puedo ayudarte con:")
                        appendLine("• «Aprobar pendientes» directamente desde el chat")
                        appendLine("• Abrir el Escáner QR de Control de Guardia")
                        appendLine("• Resumen operativo, usuarios por confirmar y recintos en mantención")
                        append("• Reportes gráficos con exportación PDF/CSV y creación de torneos")
                    }.trim()
                )
            }
        }
    }

    private fun responderPorRecintos(
        encontradas: List<CanchaModel>,
        reservas: List<ReservaModel>,
        esAdmin: Boolean
    ): RespuestaChatbot {
        val lineas = encontradas.take(3).joinToString("\n\n") { cancha ->
            val activas = reservas.filter { it.canchaId == cancha.id && it.estado != "RECHAZADA" }
            val estadoTxt = if (cancha.enMantencion) {
                "EN MANTENCIÓN (${cancha.motivoMantencion.ifBlank { "Bloqueo técnico" }})"
            } else {
                "DISPONIBLE"
            }
            val reservasTxt = if (activas.isEmpty()) {
                "Sin reservas ocupadas."
            } else {
                "Ocupada en: ${activas.take(2).joinToString(", ") { "${it.fechaVisible()} ${it.bloqueHorario}" }}."
            }
            "• ${cancha.nombre} (Aforo ${cancha.capacidad})\n  Estado: $estadoTxt • $reservasTxt"
        }

        val primera = encontradas.first()
        if (!esAdmin && !primera.enMantencion) {
            val diaHoy = Horarios.diaSemanaDeFecha(Horarios.hoyHabil())
            val fechaIso = Horarios.fechaHoyHabilIso()
            val bloqueLibre = encontrarPrimerBloqueLibre(primera.id, fechaIso, diaHoy, reservas)
            if (bloqueLibre != null) {
                return RespuestaChatbot(
                    texto = "$lineas\n\n¿Quieres reservar ${primera.nombre} el ${Horarios.formatearFechaCorta(fechaIso)} ($bloqueLibre)?",
                    accionRuta = Rutas.fichaCancha(primera.id),
                    accionTexto = "VER FICHA DEL RECINTO",
                    accionInteractiva = AccionChatInteractiva.ConfirmarReservaRapida(
                        canchaId = primera.id,
                        nombreCancha = primera.nombre,
                        fechaIso = fechaIso,
                        diaSemana = diaHoy,
                        bloqueHorario = bloqueLibre
                    )
                )
            }
        }

        return if (esAdmin) {
            RespuestaChatbot(
                texto = lineas,
                accionRuta = Rutas.editarCancha(primera.id),
                accionTexto = "EDITAR RECINTO"
            )
        } else {
            RespuestaChatbot(
                texto = lineas,
                accionRuta = Rutas.fichaCancha(primera.id),
                accionTexto = "VER FICHA DEL RECINTO"
            )
        }
    }

    private fun buscarCanchasEnConsulta(q: String, canchas: List<CanchaModel>): List<CanchaModel> {
        val palabrasClaveDeporte = listOf(
            "futbolito", "futbol", "rugby", "tenis", "piscina", "gimnasio", "pista", "atletica",
            "basquet", "voleibol", "esgrima", "picadero", "ecuestre", "poligono", "tiro",
            "musculacion", "estadio", "natacion", "pentatlon"
        )
        val termino = palabrasClaveDeporte.firstOrNull { it in q }
        if (termino != null) {
            val matches = canchas.filter {
                val n = normalizar("${it.nombre} ${it.categoria}")
                n.contains(termino) || (termino == "natacion" && n.contains("piscina"))
            }
            if (matches.isNotEmpty()) return matches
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
