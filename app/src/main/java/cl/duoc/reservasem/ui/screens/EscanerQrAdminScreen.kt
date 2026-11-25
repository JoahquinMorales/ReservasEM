package cl.duoc.reservasem.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import cl.duoc.reservasem.ui.components.BadgeEstado
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.theme.BadgeAprobadaCamuflaje
import cl.duoc.reservasem.ui.theme.BadgePendienteAmbar
import cl.duoc.reservasem.ui.theme.BadgeRechazadaOxido
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.viewmodel.AdminViewModel
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode

@Composable
fun EscanerQrAdminScreen(
    viewModel: AdminViewModel,
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val resultado by viewModel.resultadoEscaneoQr.collectAsState()
    val reservas by viewModel.reservas.collectAsState()

    var permisoCamaraConcedido by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var camaraActiva by remember { mutableStateOf(true) }
    var linternaActiva by remember { mutableStateOf(false) }
    var codigoManual by remember { mutableStateOf("") }
    var ultimoCodigoLeido by remember { mutableStateOf("") }

    val launcherPermiso = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        permisoCamaraConcedido = concedido
    }

    val pasesActivos = remember(reservas) {
        reservas.filter { it.estado != "RECHAZADA" }.take(6)
    }

    ScaffoldSecundario(
        titulo = "Control de Guardia QR",
        subtitulo = "Escaneo de pase, Check-In e implementos",
        onVolver = {
            viewModel.limpiarEscaneoQr()
            onVolver()
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Visor CameraX + ML Kit Barcode Scanning
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.3.dp, MilitaryGoldGalon)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = MilitaryGoldGalon)
                            Text(
                                text = "Escáner QR / Barras en Vivo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        if (permisoCamaraConcedido) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = { linternaActiva = !linternaActiva },
                                    modifier = Modifier.semantics(mergeDescendants = true) {}
                                ) {
                                    Icon(
                                        imageVector = if (linternaActiva) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                        contentDescription = "Alternar linterna",
                                        tint = if (linternaActiva) MilitaryGoldGalon else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { camaraActiva = !camaraActiva },
                                    modifier = Modifier.semantics(mergeDescendants = true) {}
                                ) {
                                    Icon(
                                        imageVector = if (camaraActiva) Icons.Default.Videocam else Icons.Default.VideocamOff,
                                        contentDescription = "Activar o pausar cámara",
                                        tint = MilitaryGoldGalon
                                    )
                                }
                            }
                        }
                    }

                    if (!permisoCamaraConcedido) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = MilitaryGoldGalon,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Autoriza la cámara para escanear pases QR y códigos de barras.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = { launcherPermiso.launch(Manifest.permission.CAMERA) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Habilitar Cámara", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (camaraActiva) {
                        VisorCamaraQr(
                            lifecycleOwner = lifecycleOwner,
                            linternaActiva = linternaActiva,
                            onCodigoDetectado = { codigo ->
                                if (codigo != ultimoCodigoLeido) {
                                    ultimoCodigoLeido = codigo
                                    codigoManual = codigo
                                    viewModel.validarCodigoQr(codigo)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Cámara en pausa • Usa el ingreso manual o reactívala arriba",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Ingreso manual + Chips rápidos de pases activos
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Validación manual por folio",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = codigoManual,
                            onValueChange = { codigoManual = it },
                            placeholder = { Text("Ej: EM-2026-0001") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { viewModel.validarCodigoQr(codigoManual) }),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { viewModel.validarCodigoQr(codigoManual) },
                            enabled = codigoManual.isNotBlank(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Validar", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (pasesActivos.isNotEmpty()) {
                        Text(
                            text = "Pases activos recientes (toque rápido):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(pasesActivos, key = { it.id }) { res ->
                                val folio = res.codigoPaseEfectivo()
                                AssistChip(
                                    onClick = {
                                        codigoManual = folio
                                        ultimoCodigoLeido = folio
                                        viewModel.validarCodigoQr(folio)
                                    },
                                    label = {
                                        Text(
                                            text = folio,
                                            fontFamily = FontFamily.Monospace,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 3. Veredicto de Guardia y Acciones de Check-In / Implementos
            AnimatedVisibility(visible = resultado != null) {
                val res = resultado ?: return@AnimatedVisibility
                val reserva = res.reserva
                val colorVeredicto = when {
                    reserva == null -> BadgeRechazadaOxido
                    reserva.estado == "RECHAZADA" -> BadgeRechazadaOxido
                    reserva.estadoAsistencia == "ASISTIO" -> VibrantMilitaryGreen
                    reserva.estado == "APROBADA" -> VibrantMilitaryGreen
                    else -> BadgePendienteAmbar
                }

                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, colorVeredicto),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = colorVeredicto.copy(alpha = 0.08f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = res.codigoLeido,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = colorVeredicto
                            )
                            if (reserva != null) {
                                BadgeEstado(reserva.estado)
                            }
                        }

                        Text(
                            text = res.mensajeEstado,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorVeredicto
                        )

                        if (reserva != null) {
                            HorizontalDivider(color = colorVeredicto.copy(alpha = 0.3f))
                            Text("Recinto: ${reserva.nombreCancha}", fontWeight = FontWeight.Bold)
                            Text("Fecha y Bloque: ${reserva.fechaVisible()} • ${reserva.bloqueHorario}")
                            Text("Solicitante: ${reserva.nombreSolicitante} (${reserva.tipoSolicitante})", style = MaterialTheme.typography.bodySmall)
                            Text("Asistentes autorizados: ${reserva.cantidadAsistentes} personas", style = MaterialTheme.typography.bodySmall)

                            if (reserva.implementosSolicitados.isNotBlank()) {
                                val dev = if (reserva.implementosDevueltos) "Devueltos ✔" else "Pendientes de devolución"
                                Text(
                                    text = "Implementos: ${reserva.implementosSolicitados} ($dev)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            val nomina = reserva.listaParticipantes()
                            if (nomina.isNotEmpty()) {
                                Text(
                                    text = "Nómina (${nomina.size}): ${nomina.take(4).joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Botones de acción en Guardia
                            if (reserva.estado != "RECHAZADA") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (reserva.estado == "PENDIENTE") {
                                        Button(
                                            onClick = {
                                                viewModel.aprobarReserva(reserva)
                                                viewModel.registrarCheckIn(reserva.copy(estado = "APROBADA"))
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = BadgeAprobadaCamuflaje),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Aprobar e Ingresar", fontWeight = FontWeight.Bold)
                                        }
                                    } else if (reserva.estadoAsistencia != "ASISTIO") {
                                        Button(
                                            onClick = { viewModel.registrarCheckIn(reserva) },
                                            colors = ButtonDefaults.buttonColors(containerColor = BadgeAprobadaCamuflaje),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Registrar Check-In", fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    if (reserva.estadoAsistencia == "PENDIENTE") {
                                        OutlinedButton(
                                            onClick = { viewModel.marcarNoShow(reserva) },
                                            border = BorderStroke(1.dp, BadgeRechazadaOxido),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("No-Show", color = BadgeRechazadaOxido, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                if (reserva.implementosSolicitados.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { viewModel.alternarImplementosDevueltos(reserva) },
                                        border = BorderStroke(1.dp, MilitaryGoldGalon),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = if (reserva.implementosDevueltos) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                            contentDescription = null,
                                            tint = MilitaryGoldGalon,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (reserva.implementosDevueltos) {
                                                "Implementos marcados como devueltos"
                                            } else {
                                                "Confirmar devolución de implementos"
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        TextButton(
                            onClick = {
                                ultimoCodigoLeido = ""
                                codigoManual = ""
                                viewModel.limpiarEscaneoQr()
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Escanear otro pase")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisorCamaraQr(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    linternaActiva: Boolean,
    onCodigoDetectado: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE, Barcode.FORMAT_CODE_128)
            .build()
        BarcodeScanning.getClient(options)
    }

    val cameraController = remember(context) {
        LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
        }
    }

    LaunchedEffect(linternaActiva) {
        cameraController.enableTorch(linternaActiva)
    }

    DisposableEffect(lifecycleOwner) {
        val analyzer = MlKitAnalyzer(
            listOf(barcodeScanner),
            ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED,
            mainExecutor
        ) { result ->
            val barcodes = result.getValue(barcodeScanner)
            val valor = barcodes?.firstOrNull()?.rawValue?.trim()
            if (!valor.isNullOrBlank()) {
                onCodigoDetectado(valor)
            }
        }
        cameraController.setImageAnalysisAnalyzer(mainExecutor, analyzer)
        cameraController.bindToLifecycle(lifecycleOwner)

        onDispose {
            cameraController.clearImageAnalysisAnalyzer()
            cameraController.unbind()
            barcodeScanner.close()
        }
    }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                controller = cameraController
            }
        },
        modifier = modifier
    )
}
