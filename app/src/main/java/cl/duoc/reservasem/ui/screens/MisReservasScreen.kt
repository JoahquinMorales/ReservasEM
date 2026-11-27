package cl.duoc.reservasem.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.ui.components.BadgeEstado
import cl.duoc.reservasem.ui.components.DialogoCredencialTemporal
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.components.agendarEnGoogleCalendar
import cl.duoc.reservasem.ui.theme.BadgeAprobadaCamuflaje
import cl.duoc.reservasem.ui.theme.BadgePendienteAmbar
import cl.duoc.reservasem.ui.theme.BadgeRechazadaOxido
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.viewmodel.CadeteViewModel
import kotlinx.coroutines.delay

@Composable
fun MisReservasScreen(
    viewModel: CadeteViewModel,
    onVerDetalle: (Int) -> Unit,
    onReprogramar: (Int) -> Unit,
    onVolver: () -> Unit
) {
    val reservas by viewModel.todasLasReservas.collectAsState()
    val sesion by viewModel.sesionActiva.collectAsState()
    val listaEspera by viewModel.listaEspera.collectAsState()
    val sincronizando by viewModel.sincronizandoReservas.collectAsState()
    val mensajeSync by viewModel.mensajeSyncServidor.collectAsState()
    val servidorEnLinea by viewModel.servidorEnLinea.collectAsState()

    var filtroEstado by remember { mutableStateOf("TODAS") }
    var reservaConCredencialModal by remember { mutableStateOf<ReservaModel?>(null) }
    val context = LocalContext.current

    LaunchedEffect(sesion.correo) {
        viewModel.refrescarMisReservasDesdeServidor(sesion.correo)
        while (true) {
            delay(20_000L)
            viewModel.refrescarMisReservasDesdeServidor(sesion.correo, silencioso = true)
        }
    }

    val misReservas = remember(reservas, sesion.correo) {
        if (sesion.correo.isBlank() || sesion.rol == "ADMIN") reservas
        else reservas.filter { it.correoUsuario.equals(sesion.correo, ignoreCase = true) }
    }

    val miListaEspera = remember(listaEspera, sesion.correo) {
        if (sesion.correo.isBlank() || sesion.rol == "ADMIN") listaEspera
        else listaEspera.filter { it.correoUsuario.equals(sesion.correo, ignoreCase = true) }
    }

    val reservasFiltradas = remember(misReservas, filtroEstado) {
        misReservas.filter { filtroEstado == "TODAS" || it.estado == filtroEstado }
    }

    reservaConCredencialModal?.let { reservaSeleccionada ->
        DialogoCredencialTemporal(
            reserva = reservaSeleccionada,
            onDismiss = { reservaConCredencialModal = null }
        )
    }

    ScaffoldSecundario(
        titulo = "Mis Reservas",
        subtitulo = "${reservasFiltradas.size} reservas • ${miListaEspera.size} en espera",
        onVolver = onVolver,
        accionesExtra = {
            IconButton(
                onClick = { viewModel.refrescarMisReservasDesdeServidor(sesion.correo) },
                enabled = !sincronizando
            ) {
                if (sincronizando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MilitaryGoldGalon
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Actualizar estado de mis reservas",
                        tint = MilitaryGoldGalon
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            if (!mensajeSync.isNullOrBlank()) {
                val colorEstado = when (servidorEnLinea) {
                    true -> VibrantMilitaryGreen
                    false -> BadgePendienteAmbar
                    null -> MilitaryGoldGalon
                }
                Surface(
                    color = colorEstado.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.9.dp, colorEstado.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (servidorEnLinea == true) Icons.Default.CloudDone else Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = colorEstado,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = mensajeSync ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "TODAS" to "Todas",
                    "APROBADA" to "Aprobadas",
                    "PENDIENTE" to "Pendientes",
                    "RECHAZADA" to "Rechazadas"
                ).forEach { (clave, etiqueta) ->
                    FilterChip(
                        selected = filtroEstado == clave,
                        onClick = { filtroEstado = clave },
                        label = { Text(etiqueta) },
                        shape = RoundedCornerShape(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (reservasFiltradas.isEmpty()) {
                    item(key = "sin_reservas") {
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.EventBusy,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "No tienes reservas en esta categoría",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    items(reservasFiltradas, key = { it.id }) { reserva ->
                        val colorBorde = when (reserva.estado.uppercase()) {
                            "APROBADA" -> VibrantMilitaryGreen.copy(alpha = 0.65f)
                            "RECHAZADA" -> BadgeRechazadaOxido.copy(alpha = 0.6f)
                            else -> MilitaryGoldGalon.copy(alpha = 0.6f)
                        }

                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onVerDetalle(reserva.id) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.1.dp, colorBorde),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = reserva.nombreCancha,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    BadgeEstado(reserva.estado)
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = MilitaryGoldGalon,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${reserva.fechaVisible()} • ${reserva.bloqueHorario}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MilitaryGoldGalon
                                    )
                                }

                                Text(
                                    text = reserva.motivoActividad,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${reserva.cantidadAsistentes} personas",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (reserva.esRecurrente) {
                                        Text(
                                            text = "• Recurrente",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MilitaryGoldGalon,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (reserva.estadoAsistencia == "ASISTIO") {
                                        Text(
                                            text = "• Check-In ${reserva.horaCheckIn}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VibrantMilitaryGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else if (reserva.estadoAsistencia == "NO_SHOW") {
                                        Text(
                                            text = "• No-Show",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BadgeRechazadaOxido,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if (reserva.implementosSolicitados.isNotBlank()) {
                                    Text(
                                        text = "Implementos: ${reserva.implementosSolicitados}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (reserva.estado == "RECHAZADA" && reserva.motivoRechazo.isNotBlank()) {
                                    Surface(
                                        color = BadgeRechazadaOxido.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Motivo: ${reserva.motivoRechazo}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (reserva.estado != "RECHAZADA") {
                                        Button(
                                            onClick = { reservaConCredencialModal = reserva },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (reserva.estado == "APROBADA") BadgeAprobadaCamuflaje
                                                else MaterialTheme.colorScheme.primary
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                Icons.Default.ConfirmationNumber,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Ver Comprobante", color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    IconButton(
                                        onClick = { agendarEnGoogleCalendar(context, reserva, esAdmin = false) }
                                    ) {
                                        Icon(
                                            Icons.Default.CalendarMonth,
                                            contentDescription = "Agregar a calendario",
                                            tint = MilitaryGoldGalon
                                        )
                                    }

                                    if (reserva.estado != "APROBADA") {
                                        IconButton(onClick = { onReprogramar(reserva.id) }) {
                                            Icon(Icons.Default.EditCalendar, contentDescription = "Reprogramar")
                                        }
                                    }

                                    if (reserva.estado == "PENDIENTE") {
                                        IconButton(onClick = { viewModel.cancelarReserva(reserva) }) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "Cancelar reserva",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Sección Mi Lista de Espera
                if (miListaEspera.isNotEmpty()) {
                    item(key = "titulo_espera") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Mi Lista de Espera (${miListaEspera.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(miListaEspera, key = { "espera_${it.id}" }) { espera ->
                        val liberado = espera.estado == "NOTIFICADO"
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (liberado) VibrantMilitaryGreen else BadgePendienteAmbar.copy(alpha = 0.6f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = espera.nombreCancha,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${Horarios.formatearFechaCorta(espera.fecha)} • ${espera.bloqueHorario}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MilitaryGoldGalon,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (liberado) "¡Cupo liberado! Ya puedes reservar este horario." else "Esperando liberación de cupo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (liberado) VibrantMilitaryGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.salirDeListaEspera(espera) }) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Salir de lista de espera",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
