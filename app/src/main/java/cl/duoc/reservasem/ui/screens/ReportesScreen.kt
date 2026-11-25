package cl.duoc.reservasem.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.model.EstadisticaDiaModel
import cl.duoc.reservasem.ui.components.EncabezadoSeccionTactico
import cl.duoc.reservasem.ui.components.KpiCardTactica
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.theme.BadgeAprobadaCamuflaje
import cl.duoc.reservasem.ui.theme.BadgePendienteAmbar
import cl.duoc.reservasem.ui.theme.BadgeRechazadaOxido
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.utils.ExportadorReportesUtil
import cl.duoc.reservasem.viewmodel.AdminViewModel

@Composable
fun ReportesScreen(
    viewModel: AdminViewModel,
    onVolver: () -> Unit
) {
    val resumen by viewModel.resumenOperativo.collectAsState()
    val estadisticasCat by viewModel.estadisticasPorCategoria.collectAsState()
    val estadisticasDia by viewModel.estadisticasPorDia.collectAsState()
    val estadisticasSector by viewModel.estadisticasPorSector.collectAsState()
    val reservas by viewModel.reservas.collectAsState()
    val context = LocalContext.current

    ScaffoldSecundario(
        titulo = "REPORTES Y ANALÍTICA",
        subtitulo = "Gráficos en vivo y exportación PDF / CSV",
        onVolver = onVolver
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Exportación PDF / CSV
            item(key = "botones_exportar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            ExportadorReportesUtil.exportarReportePdf(
                                context = context,
                                resumen = resumen,
                                porCategoria = estadisticasCat,
                                porDia = estadisticasDia,
                                porSector = estadisticasSector,
                                reservas = reservas
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BadgeAprobadaCamuflaje),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exportar PDF", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            ExportadorReportesUtil.exportarReporteCsv(context, reservas)
                        },
                        border = BorderStroke(1.dp, MilitaryGoldGalon),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, tint = MilitaryGoldGalon, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exportar CSV", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 2. KPIs generales + Asistencia
            item(key = "kpis") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KpiCardTactica(
                            titulo = "Operativas",
                            valor = "${resumen.canchasOperativas}/${resumen.totalCanchas}",
                            icono = Icons.Default.Stadium,
                            colorAcento = VibrantMilitaryGreen,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCardTactica(
                            titulo = "Aprobadas",
                            valor = "${resumen.reservasAprobadas}",
                            icono = Icons.Default.CheckCircle,
                            colorAcento = BadgeAprobadaCamuflaje,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCardTactica(
                            titulo = "Pendientes",
                            valor = "${resumen.reservasPendientes}",
                            icono = Icons.Default.PendingActions,
                            colorAcento = BadgePendienteAmbar,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KpiCardTactica(
                            titulo = "Check-In",
                            valor = "${resumen.reservasConCheckIn}",
                            icono = Icons.Default.QrCodeScanner,
                            colorAcento = VibrantMilitaryGreen,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCardTactica(
                            titulo = "No-Show",
                            valor = "${resumen.reservasNoShow}",
                            icono = Icons.Default.PersonOff,
                            colorAcento = BadgeRechazadaOxido,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCardTactica(
                            titulo = "En Espera",
                            valor = "${resumen.personasEnListaEspera}",
                            icono = Icons.Default.NotificationsActive,
                            colorAcento = MilitaryGoldGalon,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Gráfico de barras: Demanda por día hábil
            item(key = "grafico_dias") {
                EncabezadoSeccionTactico(
                    titulo = "Demanda por Día Hábil",
                    subtitulo = "Reservas activas de lunes a viernes"
                )
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.6f))
                ) {
                    GraficoBarrasDias(
                        datos = estadisticasDia,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
            }

            // 4. Distribución por Sector Institucional
            if (estadisticasSector.isNotEmpty()) {
                item(key = "grafico_sectores") {
                    EncabezadoSeccionTactico(
                        titulo = "Uso por Sector Institucional",
                        subtitulo = "Dotación interna, colegios, beneficencia y convenios"
                    )
                    val totalSector = estadisticasSector.sumOf { it.cantidad }.coerceAtLeast(1)
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            estadisticasSector.forEach { sec ->
                                val proporcion = sec.cantidad.toFloat() / totalSector.toFloat()
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = sec.sector,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${sec.cantidad} (${(proporcion * 100).toInt()}%)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MilitaryGoldGalon,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { proporcion },
                                        color = VibrantMilitaryGreen,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Demanda por categoría deportiva
            item(key = "titulo_cat") {
                EncabezadoSeccionTactico(
                    titulo = "Demanda por Categoría de Recinto",
                    subtitulo = "Distribución acumulada"
                )
            }

            items(estadisticasCat) { item ->
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.categoria,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${item.cantidadSolicitudes} solicitudes",
                            style = MaterialTheme.typography.labelLarge,
                            color = MilitaryGoldGalon,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GraficoBarrasDias(
    datos: List<EstadisticaDiaModel>,
    modifier: Modifier = Modifier
) {
    val maximo = (datos.maxOfOrNull { it.cantidad } ?: 1).coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            if (datos.isEmpty()) return@Canvas
            val espacio = size.width / datos.size
            val anchoBarra = (espacio * 0.48f).coerceAtMost(48.dp.toPx())

            datos.forEachIndexed { idx, item ->
                val x = idx * espacio + (espacio - anchoBarra) / 2f
                // Fondo de barra
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(anchoBarra, size.height),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                // Barra de valor
                val altura = (item.cantidad.toFloat() / maximo.toFloat()) * size.height
                if (altura > 0f) {
                    drawRoundRect(
                        color = if (item.cantidad == maximo) MilitaryGoldGalon else VibrantMilitaryGreen,
                        topLeft = Offset(x, size.height - altura),
                        size = Size(anchoBarra, altura),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            datos.forEach { item ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${item.cantidad}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MilitaryGoldGalon
                    )
                    Text(
                        text = item.dia.take(3),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
