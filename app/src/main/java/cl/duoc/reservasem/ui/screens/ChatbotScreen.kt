package cl.duoc.reservasem.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.viewmodel.ChatbotViewModel

@Composable
fun ChatbotScreen(
    viewModel: ChatbotViewModel,
    onNavegar: (String) -> Unit,
    onVolver: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var textoEntrada by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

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
        titulo = if (state.esAdmin) "Asistente • Mando Admin" else "Asistente de Reservas",
        subtitulo = if (state.esAdmin) {
            "Con acciones directas de administración"
        } else {
            "Reserva, consulta y resuelve dudas en 1 toque"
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
                Row(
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
                            text = if (state.esAdmin) "ASISTENTE DE MANDO ACTIVO" else "ASISTENTE INTERACTIVO",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MilitaryGoldGalon,
                            minFontSize = 9.sp
                        )
                        Text(
                            text = if (state.esAdmin) {
                                "Aprueba solicitudes, revisa mantención o consulta el resumen."
                            } else {
                                "Escribe «Reservar fútbol martes 18:00» para reservar directo aquí."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                                text = "Consultando disponibilidad en vivo...",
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
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = textoEntrada,
                            onValueChange = { textoEntrada = it },
                            placeholder = {
                                Text(
                                    text = if (state.esAdmin) {
                                        "Ej: Aprobar pendientes, mantención, reportes..."
                                    } else {
                                        "Ej: Reservar fútbol jueves 16:15..."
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

                        FilledIconButton(
                            onClick = enviarActual,
                            enabled = textoEntrada.isNotBlank(),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = BadgeAprobadaCamuflaje,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.size(48.dp)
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
            modifier = Modifier.widthIn(max = 326.dp)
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

                    // Botón de acción directa ejecutable dentro del chat (1 toque)
                    if (!mensaje.esDelUsuario && mensaje.accionInteractiva != null) {
                        val accion = mensaje.accionInteractiva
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
                            val (textoBoton, iconoBoton, colorBoton) = when (accion) {
                                is AccionChatInteractiva.ConfirmarReservaRapida -> Triple(
                                    "Reservar ${Horarios.formatearFechaCorta(accion.fechaIso)} (${accion.bloqueHorario})",
                                    Icons.Default.EventAvailable,
                                    BadgeAprobadaCamuflaje
                                )
                                is AccionChatInteractiva.UnirseListaEsperaChat -> Triple(
                                    "Anotarme en lista de espera",
                                    Icons.Default.NotificationsActive,
                                    BadgePendienteAmbar
                                )
                                is AccionChatInteractiva.AprobarReservaChat -> Triple(
                                    accion.etiqueta,
                                    Icons.Default.CheckCircle,
                                    BadgeAprobadaCamuflaje
                                )
                                is AccionChatInteractiva.AprobarTodasPendientesChat -> Triple(
                                    "Aprobar las ${accion.cantidad} pendientes ahora",
                                    Icons.Default.DoneAll,
                                    BadgeAprobadaCamuflaje
                                )
                            }

                            Button(
                                onClick = { onAccionInteractivaClick(accion) },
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
