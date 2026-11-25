package cl.duoc.reservasem.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.ui.components.BadgeEstado
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.components.TarjetaCredencialTemporalRecinto
import cl.duoc.reservasem.ui.components.agendarEnGoogleCalendar
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.viewmodel.CadeteViewModel

@Composable
fun DetalleReservaScreen(
    reservaId: Int,
    viewModel: CadeteViewModel,
    esAdmin: Boolean,
    onReprogramar: (Int) -> Unit,
    onVolver: () -> Unit
) {
    val reservas by viewModel.todasLasReservas.collectAsState()
    val reserva = reservas.find { it.id == reservaId } ?: reservas.firstOrNull()
    val context = LocalContext.current

    ScaffoldSecundario(
        titulo = "Detalle de Reserva",
        subtitulo = reserva?.codigoPaseEfectivo() ?: "Folio #$reservaId",
        onVolver = onVolver
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (reserva != null) {
                TarjetaCredencialTemporalRecinto(reserva = reserva)

                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.6f)),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = reserva.nombreCancha,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            BadgeEstado(reserva.estado)
                        }
                        HorizontalDivider(color = MilitaryGoldGalon.copy(alpha = 0.3f))
                        Text("Fecha: ${reserva.fechaVisible()} (${reserva.bloqueHorario})", fontWeight = FontWeight.SemiBold)
                        Text("Actividad: ${reserva.motivoActividad}", style = MaterialTheme.typography.bodyMedium)
                        Text("Solicitante: ${reserva.nombreSolicitante} (${reserva.correoUsuario})", style = MaterialTheme.typography.bodySmall)
                        Text("Asistentes: ${reserva.cantidadAsistentes} personas", style = MaterialTheme.typography.bodySmall)

                        if (reserva.estadoAsistencia != "PENDIENTE") {
                            Text(
                                text = if (reserva.estadoAsistencia == "ASISTIO") {
                                    "Asistencia: Check-In registrado a las ${reserva.horaCheckIn} hrs"
                                } else {
                                    "Asistencia: Marcada como No-Show"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (reserva.estadoAsistencia == "ASISTIO") VibrantMilitaryGreen else MaterialTheme.colorScheme.error
                            )
                        }

                        if (reserva.implementosSolicitados.isNotBlank()) {
                            val estadoDevolucion = if (reserva.implementosDevueltos) "Devueltos ✔" else "En préstamo / pendientes"
                            Text(
                                text = "Implementos: ${reserva.implementosSolicitados} ($estadoDevolucion)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        val participantes = reserva.listaParticipantes()
                        if (participantes.isNotEmpty()) {
                            HorizontalDivider(color = MilitaryGoldGalon.copy(alpha = 0.25f))
                            Text(
                                text = "Nómina de asistentes (${participantes.size}):",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            participantes.forEach { persona ->
                                Text("• $persona", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        if (reserva.motivoRechazo.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                            Text(
                                text = "Observación: ${reserva.motivoRechazo}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Button(
                    onClick = { agendarEnGoogleCalendar(context, reserva, esAdmin) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Agregar a Google Calendar", fontWeight = FontWeight.Bold)
                }

                if (reserva.estado != "APROBADA") {
                    OutlinedButton(
                        onClick = { onReprogramar(reserva.id) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MilitaryGoldGalon),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.EditCalendar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reprogramar fecha u horario", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
