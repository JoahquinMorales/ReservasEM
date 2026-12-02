package cl.duoc.reservasem.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import cl.duoc.reservasem.model.NotificacionModel
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.theme.BadgePendienteAmbar
import cl.duoc.reservasem.ui.theme.BadgeRechazadaOxido
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.utils.DialogoPermisoRequerido
import cl.duoc.reservasem.utils.PermisosHelper
import cl.duoc.reservasem.viewmodel.CadeteViewModel

@Composable
fun NotificacionesScreen(
    viewModel: CadeteViewModel,
    onVolver: () -> Unit
) {
    val notificaciones by viewModel.misNotificaciones.collectAsState()
    val noLeidas by viewModel.notificacionesNoLeidas.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var permisoSistemaNotif by remember {
        mutableStateOf(PermisosHelper.tienePermisoNotificaciones(context))
    }
    var mostrarDialogoPermisoNotif by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permisoSistemaNotif = PermisosHelper.tienePermisoNotificaciones(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permisoNotificacionesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        permisoSistemaNotif = concedido || PermisosHelper.tienePermisoNotificaciones(context)
        if (!concedido) {
            mostrarDialogoPermisoNotif = true
        }
    }

    if (mostrarDialogoPermisoNotif) {
        DialogoPermisoRequerido(
            titulo = "Permiso de Notificaciones Requerido",
            mensaje = "Para recibir alertas en su teléfono sobre aprobaciones o recordatorios de reserva, active las notificaciones del sistema.",
            onAbrirAjustes = { PermisosHelper.abrirAjustesNotificaciones(context) },
            onDismiss = { mostrarDialogoPermisoNotif = false }
        )
    }

    ScaffoldSecundario(
        titulo = "Avisos y Notificaciones",
        subtitulo = if (noLeidas > 0) "$noLeidas sin leer" else "Todo al día",
        onVolver = onVolver,
        accionesExtra = {
            if (noLeidas > 0) {
                TextButton(onClick = { viewModel.marcarTodasNotificacionesLeidas() }) {
                    Text(
                        text = "Leídas",
                        color = MilitaryGoldGalon,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (!permisoSistemaNotif) {
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, BadgePendienteAmbar),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = BadgePendienteAmbar.copy(alpha = 0.14f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsOff,
                                contentDescription = null,
                                tint = BadgePendienteAmbar
                            )
                            Text(
                                text = "Notificaciones del teléfono desactivadas",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Activa el permiso para recibir alertas en tu dispositivo cuando aprueben o rechacen una reserva.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permisoNotificacionesLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    mostrarDialogoPermisoNotif = true
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("ACTIVAR PERMISO DE NOTIFICACIONES", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (notificaciones.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsNone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "No tienes notificaciones todavía",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Aquí verás aprobaciones, recordatorios y cupos liberados.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notificaciones, key = { it.id }) { notif ->
                        TarjetaNotificacion(
                            notif = notif,
                            onClick = {
                                if (!notif.leida) {
                                    viewModel.marcarNotificacionLeida(notif.id)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaNotificacion(
    notif: NotificacionModel,
    onClick: () -> Unit
) {
    val (icono, colorAcento) = estiloNotificacion(notif.tipo)

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (!notif.leida) 1.3.dp else 0.8.dp,
            color = if (!notif.leida) colorAcento.copy(alpha = 0.75f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (!notif.leida) {
                colorAcento.copy(alpha = 0.06f)
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                color = colorAcento.copy(alpha = 0.16f),
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        tint = colorAcento,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notif.titulo,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (!notif.leida) FontWeight.ExtraBold else FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (!notif.leida) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(colorAcento)
                        )
                    }
                }
                Text(
                    text = notif.mensaje,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = notif.fechaHora,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }
    }
}

private fun estiloNotificacion(tipo: String): Pair<ImageVector, Color> {
    return when (tipo.uppercase()) {
        "MANTENCION" -> Icons.Default.Build to BadgeRechazadaOxido
        "LISTA_ESPERA" -> Icons.Default.NotificationsActive to BadgePendienteAmbar
        "RECORDATORIO" -> Icons.Default.Alarm to MilitaryGoldGalon
        "TORNEO" -> Icons.Default.EmojiEvents to MilitaryGoldGalon
        else -> Icons.Default.EventAvailable to VibrantMilitaryGreen
    }
}
