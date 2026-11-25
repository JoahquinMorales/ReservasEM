package cl.duoc.reservasem.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sports
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.ui.theme.BadgeAprobadaCamuflaje
import cl.duoc.reservasem.ui.theme.BadgePendienteAmbar
import cl.duoc.reservasem.ui.theme.BadgeRechazadaOxido
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.utils.QrGeneradorUtil

/**
 * Despliega una Credencial Temporal Real con Código QR y Código de Barras Code-128 escaneables
 * (generados con ZXing) y botón para compartir como imagen vía FileProvider.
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

    val qrBitmap = remember(codigoPase) {
        QrGeneradorUtil.generarQrBitmap(codigoPase, 420)?.asImageBitmap()
    }
    val barrasBitmap = remember(codigoPase) {
        QrGeneradorUtil.generarCodigoBarrasBitmap(codigoPase, 620, 110)?.asImageBitmap()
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
        esAprobada -> "PASE HABILITADO • PRESENTAR EN GUARDIA"
        esRechazada -> "PASE DENEGADO • SIN ACCESO"
        else -> "PASE PROVISORIO • PENDIENTE DE V°B°"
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
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = MilitaryGoldGalon,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "PASE QR DE INGRESO",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MilitaryGoldGalon
                        )
                        Text(
                            text = "Código escaneable en Control de Guardia",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                BadgeEstado(estado = reserva.estado)
            }

            HorizontalDivider(color = MilitaryGoldGalon.copy(alpha = 0.35f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, MilitaryGoldGalon),
                    modifier = Modifier.size(104.dp)
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = "Código QR $codigoPase",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, tint = Color.Black)
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = reserva.nombreCancha,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${reserva.fechaVisible()} • ${reserva.bloqueHorario}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MilitaryGoldGalon
                    )
                    Text(
                        text = reserva.nombreSolicitante,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = VibrantMilitaryGreen,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${reserva.cantidadAsistentes} asistentes autorizados",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = VibrantMilitaryGreen
                        )
                    }
                    if (reserva.implementosSolicitados.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sports,
                                contentDescription = null,
                                tint = MilitaryGoldGalon,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = reserva.implementosSolicitados,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Código de barras real Code-128
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (barrasBitmap != null) {
                        Image(
                            bitmap = barrasBitmap,
                            contentDescription = "Código de barras $codigoPase",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = codigoPase,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF141B13),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Estado de acceso
            Surface(
                color = colorEstado.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, colorEstado.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (reserva.estadoAsistencia == "ASISTIO") Icons.Default.CheckCircle else Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = colorEstado,
                        modifier = Modifier.size(16.dp)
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
                    onClick = { QrGeneradorUtil.compartirPaseQrComoImagen(context, reserva) },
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
                    Text("COMPARTIR PASE QR", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
fun DialogoCredencialTemporal(
    reserva: ReservaModel,
    tituloModal: String = "TU PASE QR DE INGRESO",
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
                    imageVector = Icons.Default.QrCode2,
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
