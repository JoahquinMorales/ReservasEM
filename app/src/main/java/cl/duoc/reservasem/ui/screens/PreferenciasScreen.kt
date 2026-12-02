package cl.duoc.reservasem.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import cl.duoc.reservasem.ui.components.EncabezadoSeccionTactico
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.utils.DialogoPermisoRequerido
import cl.duoc.reservasem.utils.PermisosHelper
import cl.duoc.reservasem.viewmodel.AppViewModel

@Composable
fun PreferenciasScreen(
    appViewModel: AppViewModel,
    onIrAConfiguracion: () -> Unit,
    onVolver: () -> Unit
) {
    val sesion by appViewModel.sesionState.collectAsState()
    val esAdmin = sesion.rol.equals("ADMIN", ignoreCase = true)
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
        if (concedido) {
            appViewModel.cambiarNotificaciones(true)
        } else {
            appViewModel.cambiarNotificaciones(false)
            mostrarDialogoPermisoNotif = true
        }
    }

    if (mostrarDialogoPermisoNotif) {
        DialogoPermisoRequerido(
            titulo = "Permiso de Notificaciones Requerido",
            mensaje = "Para recibir avisos de aprobación, rechazo o recordatorios de tus reservas, debes activar las notificaciones del sistema para esta aplicación.",
            onAbrirAjustes = { PermisosHelper.abrirAjustesNotificaciones(context) },
            onDismiss = { mostrarDialogoPermisoNotif = false }
        )
    }

    ScaffoldSecundario(
        titulo = "PREFERENCIAS VISUALES",
        subtitulo = "Ajustes de tema táctico y alertas locales",
        onVolver = onVolver
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EncabezadoSeccionTactico(
                titulo = "Personalización de Interfaz",
                subtitulo = "Sincronizado con DataStore Preferences"
            )

            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Modo Oscuro Táctico", fontWeight = FontWeight.Bold)
                            Text(
                                "Paleta nocturna de bajo contraste lumínico",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = sesion.modoOscuro,
                            onCheckedChange = appViewModel::cambiarModoOscuro
                        )
                    }

                    HorizontalDivider(color = MilitaryGoldGalon.copy(alpha = 0.25f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notificaciones de Reserva", fontWeight = FontWeight.Bold)
                            Text(
                                if (permisoSistemaNotif) {
                                    "Avisos inmediatos de aprobación o rechazo"
                                } else {
                                    "Permiso del teléfono desactivado • Toca para activar"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (permisoSistemaNotif) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                        }
                        Switch(
                            checked = sesion.notificacionesActivas && permisoSistemaNotif,
                            onCheckedChange = { activar ->
                                if (activar) {
                                    if (PermisosHelper.tienePermisoNotificaciones(context)) {
                                        permisoSistemaNotif = true
                                        appViewModel.cambiarNotificaciones(true)
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permisoNotificacionesLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        mostrarDialogoPermisoNotif = true
                                    }
                                } else {
                                    appViewModel.cambiarNotificaciones(false)
                                }
                            }
                        )
                    }

                    HorizontalDivider(color = MilitaryGoldGalon.copy(alpha = 0.25f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Acceso Biométrico Rápido", fontWeight = FontWeight.Bold)
                            Text(
                                "Permitir ingreso con sensor de huella dactilar o rostro",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = sesion.biometriaHabilitada,
                            onCheckedChange = appViewModel::cambiarBiometria
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onIrAConfiguracion,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Build, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (esAdmin) "IR A CONFIGURACIÓN Y MODO MANTENCIÓN" else "IR A CONFIGURACIÓN Y REGLAMENTO",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
