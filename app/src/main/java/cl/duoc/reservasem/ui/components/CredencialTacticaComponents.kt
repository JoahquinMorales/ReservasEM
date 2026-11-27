package cl.duoc.reservasem.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sports
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.ui.theme.BadgeAprobadaCamuflaje
import cl.duoc.reservasem.ui.theme.BadgePendienteAmbar
import cl.duoc.reservasem.ui.theme.BadgeRechazadaOxido
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.utils.ComprobanteReservaUtil

/**
 * Despliega el Comprobante Oficial de Reserva con datos institucionales,
 * folio único de verificación y opción para compartir los antecedentes vía texto/comprobante.
 */
@Composable
fun TarjetaCredencialTemporalRecinto(
    reserva: ReservaModel,
    modifier: Modifier = Modifier,
    mostrarBotonCompartir: Boolean = true
) {
    val context = LocalContext.current
    val codigoPase = remember(reserva.id, reserva.codigoPase, reserva.canchaId, reserva.bloqueHorario) {
        reserva.codigoPaseEfectivo()
    }

    val esAprobada = reserva.estado.equals("APROBADA", ignoreCase = true)
    val esRechazada = reserva.estado.equals("RECHAZADA", ignoreCase = true)

    val colorEstado = when {
        esAprobada -> VibrantMilitaryGreen
        esRechazada -> BadgeRechazadaOxido
        else -> BadgePendienteAmbar
    }

    val textoAutorizacion = when {
        reserva.estadoAsistencia == "ASISTIO" -> "CHECK-IN REGISTRADO (${reserva.horaCheckIn} hrs)"
        esAprobada -> "RESERVA AUTORIZADA • INGRESO HABILITADO"
        esRechazada -> "SOLICITUD DENEGADA • SIN ACCESO"
        else -> "SOLICITUD EN PROCESO • PENDIENTE DE V°B°"
    }

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.4.dp, MilitaryGoldGalon),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MilitaryGoldGalon.copy(alpha = 0.12f),
                            Color.Transparent,
                            colorEstado.copy(alpha = 0.06f)
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Cabecera institucional
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MilitaryGoldGalon.copy(alpha = 0.18f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MilitaryGoldGalon),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = MilitaryGoldGalon,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "COMPROBANTE DE RESERVA",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MilitaryGoldGalon
                        )
                        Text(
                            text = "Escuela Militar • Registro Oficial",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                BadgeEstado(estado = reserva.estado)
            }

            HorizontalDivider(color = MilitaryGoldGalon.copy(alpha = 0.35f))

            // Folio institucional destacado
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FOLIO OFICIAL:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = codigoPase,
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = MilitaryGoldGalon
                    )
                }
            }

            // Datos de la Reserva
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Stadium,
                        contentDescription = null,
                        tint = MilitaryGoldGalon,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = reserva.nombreCancha,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MilitaryGoldGalon,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${reserva.fechaVisible()} • ${reserva.bloqueHorario}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MilitaryGoldGalon
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Solicitante: ${reserva.nombreSolicitante} (${reserva.correoUsuario})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = VibrantMilitaryGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${reserva.cantidadAsistentes} asistentes autorizados",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = VibrantMilitaryGreen
                    )
                }

                if (reserva.implementosSolicitados.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sports,
                            contentDescription = null,
                            tint = MilitaryGoldGalon,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Implementos: ${reserva.implementosSolicitados}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Estado de autorización en guardia
            Surface(
                color = colorEstado.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, colorEstado.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (reserva.estadoAsistencia == "ASISTIO") Icons.Default.CheckCircle else Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = colorEstado,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = textoAutorizacion,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = colorEstado,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (mostrarBotonCompartir && !esRechazada) {
                OutlinedButton(
                    onClick = { ComprobanteReservaUtil.compartirComprobanteTexto(context, reserva) },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MilitaryGoldGalon),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = MilitaryGoldGalon,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("COMPARTIR COMPROBANTE", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
fun DialogoCredencialTemporal(
    reserva: ReservaModel,
    tituloModal: String = "COMPROBANTE DE RESERVA",
    textoBotonConfirmar: String = "LISTO",
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ConfirmationNumber,
                    contentDescription = null,
                    tint = MilitaryGoldGalon
                )
                Text(
                    text = tituloModal,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            TarjetaCredencialTemporalRecinto(reserva = reserva)
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BadgeAprobadaCamuflaje),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(textoBotonConfirmar, fontWeight = FontWeight.ExtraBold)
            }
        }
    )
}
