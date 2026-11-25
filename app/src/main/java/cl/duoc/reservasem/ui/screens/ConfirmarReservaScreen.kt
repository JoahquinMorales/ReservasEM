package cl.duoc.reservasem.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.ui.components.DialogoCredencialTemporal
import cl.duoc.reservasem.ui.components.ImagenInteligente
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.theme.BadgeAprobadaCamuflaje
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.viewmodel.CadeteViewModel

@Composable
fun ConfirmarReservaScreen(
    viewModel: CadeteViewModel,
    onReservaConfirmada: () -> Unit,
    onVolver: () -> Unit
) {
    val state by viewModel.nuevaReservaState.collectAsState()
    var credencialUri by remember { mutableStateOf<Uri?>(null) }
    var mostrarFotoCredencial by remember { mutableStateOf(false) }
    var reservaRecienCreada by remember { mutableStateOf<ReservaModel?>(null) }

    reservaRecienCreada?.let { creada ->
        DialogoCredencialTemporal(
            reserva = creada,
            tituloModal = "¡Reserva lista!",
            textoBotonConfirmar = "Ir a Mis Reservas",
            onDismiss = {
                reservaRecienCreada = null
                onReservaConfirmada()
            }
        )
    }

    ScaffoldSecundario(
        titulo = "Confirmar Reserva",
        subtitulo = "Revisa los datos antes de enviar",
        onVolver = onVolver
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, MilitaryGoldGalon.copy(alpha = 0.65f)),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = state.nombreCanchaSeleccionada,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    HorizontalDivider(color = MilitaryGoldGalon.copy(alpha = 0.3f))

                    FilaResumen("Fecha", Horarios.formatearFechaLarga(state.fecha))
                    FilaResumen("Horario", state.bloqueHorario)
                    FilaResumen("Actividad", state.motivoActividad)
                    FilaResumen("Asistentes", "${state.cantidadAsistentes} personas")
                    if (state.semanasRecurrencia > 1) {
                        FilaResumen("Repetición", "${state.semanasRecurrencia} semanas seguidas")
                    }
                    if (state.implementosSeleccionados.isNotEmpty()) {
                        FilaResumen("Implementos", state.implementosSeleccionados.joinToString(", "))
                    }
                    if (state.nominaParticipantes.isNotEmpty()) {
                        FilaResumen("Nómina", "${state.nominaParticipantes.size} personas registradas")
                    }
                    FilaResumen("Solicitante", state.nombreSolicitante)
                }
            }

            // Sección opcional y plegable para foto TUI / Credencial
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { mostrarFotoCredencial = !mostrarFotoCredencial },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.PhotoCamera,
                                contentDescription = null,
                                tint = MilitaryGoldGalon,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Adjuntar foto de credencial (Opcional)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (credencialUri != null) "Foto adjuntada ✔" else "Solo si deseas validación prioritaria",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = if (mostrarFotoCredencial) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null
                        )
                    }

                    AnimatedVisibility(visible = mostrarFotoCredencial) {
                        Box(modifier = Modifier.padding(top = 10.dp)) {
                            ImagenInteligente(
                                fotoUri = credencialUri,
                                onFotoCambiada = { uri ->
                                    credencialUri = uri
                                    viewModel.marcarCredencialCapturada(uri != null)
                                }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = state.errores.conflictoHorarioError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.errores.conflictoHorarioError ?: "",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    viewModel.confirmarYGuardarReserva { reservaGuardada ->
                        reservaRecienCreada = reservaGuardada
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BadgeAprobadaCamuflaje),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Default.QrCode2, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state.semanasRecurrencia > 1) {
                        "Confirmar ${state.semanasRecurrencia} reservas y ver QR"
                    } else {
                        "Confirmar y obtener Pase QR"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun FilaResumen(etiqueta: String, valor: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.62f)
        )
    }
}
