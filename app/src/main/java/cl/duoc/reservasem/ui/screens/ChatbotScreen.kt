package cl.duoc.reservasem.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.reservasem.model.AccionChatInteractiva
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.model.MensajeChat
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.components.TextoAjustable
import cl.duoc.reservasem.ui.theme.BadgeAprobadaCamuflaje
import cl.duoc.reservasem.ui.theme.BadgePendienteAmbar
import cl.duoc.reservasem.ui.theme.BadgeRechazadaOxido
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.OliveTacticalPrimary
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.utils.DialogoPermisoRequerido
import cl.duoc.reservasem.utils.PermisosHelper
import cl.duoc.reservasem.viewmodel.ChatbotViewModel

@Composable
fun ChatbotScreen(
    viewModel: ChatbotViewModel,
    onNavegar: (String) -> Unit,
    onVolver: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var textoEntrada by remember { mutableStateOf("") }
    var mostrarDialogoPermisoMic by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val context = LocalContext.current

    val launcherVoz = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val textoReconocido = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!textoReconocido.isNullOrBlank()) {
                viewModel.enviarMensaje(textoReconocido)
            }
        }
    }

    val lanzarReconocimientoVoz = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-CL")
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (state.esAdmin) {
                    "Ej: Aprobar pendientes o Poner en mantención fútbol"
                } else {
                    "Ej: Reservar fútbol mañana en la tarde"
                }
            )
        }
        try {
            launcherVoz.launch(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.notificarAvisoVoz(
                "Este dispositivo no tiene servicio de reconocimiento de voz instalado. Puedes escribir tu consulta o usar las opciones rápidas."
            )
        }
    }

    val permisoMicrofonoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            lanzarReconocimientoVoz()
        } else {
            mostrarDialogoPermisoMic = true
        }
    }

    val iniciarDictadoVoz = {
        if (PermisosHelper.tienePermisoMicrofono(context)) {
            lanzarReconocimientoVoz()
        } else {
            permisoMicrofonoLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    if (mostrarDialogoPermisoMic) {
        DialogoPermisoRequerido(
            titulo = "Permiso de Micrófono Requerido",
            mensaje = "Para dictar consultas y reservas por voz en el chatbot, debe activar el permiso de Micrófono / Grabación de audio en el teléfono.",
            onAbrirAjustes = { PermisosHelper.abrirAjustesAplicacion(context) },
            onDismiss = { mostrarDialogoPermisoMic = false }
        )
    }

    LaunchedEffect(state.mensajes.size, state.escribiendo) {
        if (state.mensajes.isNotEmpty()) {
            listState.animateScrollToItem(state.mensajes.size - 1)
        }
    }

    val enviarActual = {
        val mensaje = textoEntrada.trim()
        if (mensaje.isNotEmpty()) {
            viewModel.enviarMensaje(mensaje)
            textoEntrada = ""
        }
    }

    ScaffoldSecundario(
        titulo = if (state.esAdmin) "Chatbot • Mando Admin" else "Chatbot de Reservas",
        subtitulo = if (state.esAdmin) {
            "Acciones sincronizadas con Spring Boot y clima"
        } else {
            "Reserva, clima, voz y acciones en 1 toque"
        },
        onVolver = onVolver,
        accionesExtra = {
            IconButton(onClick = { viewModel.reiniciarChat() }) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reiniciar conversación",
                    tint = MilitaryGoldGalon
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    MilitaryGoldGalon.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MilitaryGoldGalon.copy(alpha = 0.22f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MilitaryGoldGalon),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (state.esAdmin) Icons.Default.AdminPanelSettings else Icons.Default.SmartToy,
                                    contentDescription = null,
                                    tint = MilitaryGoldGalon,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            TextoAjustable(
                                text = if (state.esAdmin) "CHATBOT DE MANDO" else "CHATBOT DE RESERVAS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MilitaryGoldGalon,
                                minFontSize = 9.sp
                            )
                            Text(
                                text = if (state.esAdmin) {
                                    "Aprueba, rechaza, confirma usuarios o activa mantención por texto o voz."
                                } else {
                                    "Prueba: «Somos 14, ¿qué hay libre?» o dicta tu reserva por micrófono."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Franja en vivo: Clima Open-Meteo + Estado Backend Spring Boot
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val clima = state.climaActual
                        val climaTexto = if (clima != null) {
                            "${clima.iconoClima} ${clima.temperaturaTexto} • ${if (clima.esAptoParaAireLibre) "Aire libre OK" else "Pref. techado"}"
                        } else {
                            "🌤️ Consultar clima"
                        }
                        val climaColor = if (clima?.esAptoParaAireLibre == false) BadgePendienteAmbar else VibrantMilitaryGreen

                        Surface(
                            color = climaColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, climaColor.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.enviarMensaje("¿Cómo está el clima en el campus?") }
                        ) {
                            Text(
                                text = climaTexto,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = climaColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        val (serverTexto, serverColor) = when (state.servidorEnLinea) {
                            true -> "🟢 Spring Boot OK" to BadgeAprobadaCamuflaje
                            false -> "🟠 Offline-First" to BadgePendienteAmbar
                            null -> "⚪ Ver servidor" to OliveTacticalPrimary
                        }
                        Surface(
                            color = serverColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, serverColor.copy(alpha = 0.55f)),
                            modifier = Modifier.clickable { viewModel.enviarMensaje("Sincronizar con el servidor") }
                        ) {
                            Text(
                                text = serverTexto,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = serverColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.mensajes, key = { it.id }) { mensaje ->
                    BurbujaMensajeChat(
                        mensaje = mensaje,
                        onAccionClick = { ruta -> onNavegar(ruta) },
                        onAccionInteractivaClick = { accion ->
                            viewModel.ejecutarAccionInteractiva(mensaje.id, accion)
                        }
                    )
                }

                if (state.escribiendo) {
                    item(key = "escribiendo") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(start = 6.dp, top = 2.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MilitaryGoldGalon
                            )
                            Text(
                                text = "Consultando disponibilidad, clima y servidor...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MilitaryGoldGalon,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 6.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.sugerencias) { sugerencia ->
                    AssistChip(
                        onClick = { viewModel.enviarMensaje(sugerencia.consulta) },
                        label = {
                            Text(
                                text = sugerencia.etiqueta,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.6f))
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 4.dp
            ) {
                Column {
                    HorizontalDivider(thickness = 0.8.dp, color = MilitaryGoldGalon.copy(alpha = 0.4f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = textoEntrada,
                            onValueChange = { textoEntrada = it },
                            placeholder = {
                                Text(
                                    text = if (state.esAdmin) {
                                        "Ej: Aprobar pendientes, mantención fútbol..."
                                    } else {
                                        "Ej: Reservar fútbol mañana en la tarde..."
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { enviarActual() }),
                            modifier = Modifier.weight(1f)
                        )

                        FilledTonalIconButton(
                            onClick = iniciarDictadoVoz,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MilitaryGoldGalon.copy(alpha = 0.22f),
                                contentColor = MilitaryGoldGalon
                            ),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Dictar consulta por voz"
                            )
                        }

                        FilledIconButton(
                            onClick = enviarActual,
                            enabled = textoEntrada.isNotBlank(),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = BadgeAprobadaCamuflaje,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Enviar mensaje"
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun estiloBotonAccion(accion: AccionChatInteractiva): Triple<String, ImageVector, Color> {
    return when (accion) {
        is AccionChatInteractiva.ConfirmarReservaRapida -> Triple(
            "Reservar ${accion.nombreCancha.substringBefore("(").trim()} • ${Horarios.formatearFechaCorta(accion.fechaIso)} (${accion.bloqueHorario})",
            Icons.Default.EventAvailable,
            BadgeAprobadaCamuflaje
        )
        is AccionChatInteractiva.UnirseListaEsperaChat -> Triple(
            "Anotarme en lista de espera",
            Icons.Default.NotificationsActive,
            BadgePendienteAmbar
        )
        is AccionChatInteractiva.CancelarReservaChat -> Triple(
            "Confirmar cancelación (${accion.resumenHorario})",
            Icons.Default.Cancel,
            BadgeRechazadaOxido
        )
        is AccionChatInteractiva.AprobarReservaChat -> Triple(
            accion.etiqueta,
            Icons.Default.CheckCircle,
            BadgeAprobadaCamuflaje
        )
        is AccionChatInteractiva.RechazarReservaChat -> Triple(
            accion.etiqueta,
            Icons.Default.HighlightOff,
            BadgeRechazadaOxido
        )
        is AccionChatInteractiva.AprobarTodasPendientesChat -> Triple(
            "Aprobar las ${accion.cantidad} pendientes ahora",
            Icons.Default.DoneAll,
            BadgeAprobadaCamuflaje
        )
        is AccionChatInteractiva.AprobarUsuarioChat -> Triple(
            "Confirmar cuenta de ${accion.nombreUsuario.substringBefore(" ")}",
            Icons.Default.PersonAddAlt1,
            BadgeAprobadaCamuflaje
        )
        is AccionChatInteractiva.AprobarTodosUsuariosPendientesChat -> Triple(
            "Confirmar los ${accion.cantidad} usuarios pendientes",
            Icons.Default.GroupAdd,
            BadgeAprobadaCamuflaje
        )
        is AccionChatInteractiva.CambiarMantencionCanchaChat -> if (accion.activarMantencion) {
            Triple(
                "Activar mantención en ${accion.nombreCancha.substringBefore("(").trim()}",
                Icons.Default.Build,
                BadgeRechazadaOxido
            )
        } else {
            Triple(
                "Habilitar ${accion.nombreCancha.substringBefore("(").trim()}",
                Icons.Default.CheckCircleOutline,
                BadgeAprobadaCamuflaje
            )
        }
        is AccionChatInteractiva.SincronizarServidorChat -> Triple(
            "Sincronizar con Spring Boot ahora",
            Icons.Default.Sync,
            OliveTacticalPrimary
        )
    }
}

@Composable
private fun BotonAccionInteractivaChat(
    accion: AccionChatInteractiva,
    onClick: () -> Unit
) {
    val (textoBoton, iconoBoton, colorBoton) = estiloBotonAccion(accion)
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colorBoton),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = iconoBoton,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        TextoAjustable(
            text = textoBoton,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            maxLines = 2,
            minFontSize = 9.sp
        )
    }
}

@Composable
private fun BurbujaMensajeChat(
    mensaje: MensajeChat,
    onAccionClick: (String) -> Unit,
    onAccionInteractivaClick: (AccionChatInteractiva) -> Unit
) {
    val alineacion = if (mensaje.esDelUsuario) Alignment.End else Alignment.Start
    val forma = if (mensaje.esDelUsuario) {
        RoundedCornerShape(topStart = 14.dp, topEnd = 4.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alineacion
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.widthIn(max = 330.dp)
        ) {
            if (!mensaje.esDelUsuario) {
                Surface(
                    color = MilitaryGoldGalon.copy(alpha = 0.2f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MilitaryGoldGalon),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SmartToy,
                            contentDescription = "Asistente",
                            tint = MilitaryGoldGalon,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Surface(
                color = if (mensaje.esDelUsuario) {
                    BadgeAprobadaCamuflaje
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                },
                shape = forma,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (mensaje.esDelUsuario) {
                        MilitaryGoldGalon
                    } else {
                        MilitaryGoldGalon.copy(alpha = 0.5f)
                    }
                ),
                shadowElevation = 2.dp,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = mensaje.texto,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (mensaje.esDelUsuario) Color.White else MaterialTheme.colorScheme.onSurface
                    )

                    // Botones de acción directa ejecutable dentro del chat (1 toque)
                    if (!mensaje.esDelUsuario && (mensaje.accionInteractiva != null || mensaje.accionSecundariaInteractiva != null)) {
                        if (mensaje.accionEjecutada) {
                            Surface(
                                color = VibrantMilitaryGreen.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = VibrantMilitaryGreen,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Acción realizada",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = VibrantMilitaryGreen
                                    )
                                }
                            }
                        } else {
                            mensaje.accionInteractiva?.let { accion ->
                                BotonAccionInteractivaChat(
                                    accion = accion,
                                    onClick = { onAccionInteractivaClick(accion) }
                                )
                            }
                            mensaje.accionSecundariaInteractiva?.let { accionSec ->
                                BotonAccionInteractivaChat(
                                    accion = accionSec,
                                    onClick = { onAccionInteractivaClick(accionSec) }
                                )
                            }
                        }
                    }

                    if (!mensaje.esDelUsuario && mensaje.accionRuta != null && mensaje.accionTexto != null) {
                        OutlinedButton(
                            onClick = { onAccionClick(mensaje.accionRuta) },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MilitaryGoldGalon),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 34.dp)
                        ) {
                            TextoAjustable(
                                text = mensaje.accionTexto,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MilitaryGoldGalon,
                                minFontSize = 9.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MilitaryGoldGalon,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Text(
                        text = mensaje.hora,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mensaje.esDelUsuario) {
                            Color.White.copy(alpha = 0.78f)
                        } else {
                            VibrantMilitaryGreen
                        },
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}
