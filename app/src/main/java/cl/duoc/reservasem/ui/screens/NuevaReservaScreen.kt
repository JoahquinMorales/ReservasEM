package cl.duoc.reservasem.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.ui.components.CampoTextoTactico
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.theme.BadgeAprobadaCamuflaje
import cl.duoc.reservasem.ui.theme.BadgePendienteAmbar
import cl.duoc.reservasem.ui.theme.BadgeRechazadaOxido
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.viewmodel.CadeteViewModel
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NuevaReservaScreen(
    viewModel: CadeteViewModel,
    onIrAConfirmar: () -> Unit,
    onVolver: () -> Unit
) {
    val state by viewModel.nuevaReservaState.collectAsState()
    val sesion by viewModel.sesionActiva.collectAsState()
    val clima by viewModel.climaActual.collectAsState()
    val canchas by viewModel.canchas.collectAsState()
    val todasLasReservas by viewModel.todasLasReservas.collectAsState()
    val identidadVerificada = sesion.sesionIniciada && sesion.correo.isNotBlank()

    var menuCanchasExpandido by remember { mutableStateOf(false) }
    var mostrarDatePicker by remember { mutableStateOf(false) }
    var mostrarOpcionales by remember { mutableStateOf(false) }
    var bloqueOcupadoSeleccionado by remember { mutableStateOf<String?>(null) }
    var mensajeListaEspera by remember { mutableStateOf<String?>(null) }

    var nuevoParticipanteNombre by remember { mutableStateOf("") }
    var nuevoParticipanteRut by remember { mutableStateOf("") }

    val canchasOperativas = remember(canchas) { canchas.filter { !it.enMantencion } }
    val canchaActual = remember(canchas, state.canchaSeleccionadaId) {
        canchas.find { it.id == state.canchaSeleccionadaId } ?: canchasOperativas.firstOrNull()
    }
    val diasProximos = remember { Horarios.proximosDiasHabiles(10) }

    // Sincronizar capacidad máxima al abrir la pantalla
    LaunchedEffect(canchaActual?.id) {
        if (canchaActual != null && state.capacidadMaximaCancha != canchaActual.capacidad) {
            viewModel.preseleccionarCancha(canchaActual)
        }
    }

    if (mostrarDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = (Horarios.parsearFechaIso(state.fecha) ?: Horarios.hoyHabil())
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val localDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            viewModel.onFechaChange(localDate.toString())
                            bloqueOcupadoSeleccionado = null
                        }
                        mostrarDatePicker = false
                    }
                ) {
                    Text("Elegir fecha", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    ScaffoldSecundario(
        titulo = "Nueva Reserva",
        subtitulo = "Simple y en pocos pasos",
        onVolver = onVolver
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Identidad discreta (sin sobrecargar la vista del usuario)
            if (identidadVerificada) {
                Surface(
                    color = VibrantMilitaryGreen.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = VibrantMilitaryGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Reservando como ${state.nombreSolicitante}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // MONITOREO METEOROLÓGICO OPERACIONAL (API Externa Open-Meteo)
            OutlinedCard(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (clima.esAptoParaAireLibre) VibrantMilitaryGreen else MaterialTheme.colorScheme.error),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = clima.iconoClima,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "METEOROLOGÍA CAMPUS: ${clima.temperaturaTexto}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MilitaryGoldGalon
                            )
                            Text(
                                text = "• Viento: ${clima.vientoTexto}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${clima.estadoDescripcion} — ${clima.condicionOperacional}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (clima.esAptoParaAireLibre) VibrantMilitaryGreen else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(
                        onClick = { viewModel.consultarClimaActual() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar clima",
                            tint = MilitaryGoldGalon,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // PASO 1: RECINTO, FECHA REAL Y BLOQUE HORARIO
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.5f)),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "1. ¿Dónde y cuándo?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    ExposedDropdownMenuBox(
                        expanded = menuCanchasExpandido,
                        onExpandedChange = { menuCanchasExpandido = !menuCanchasExpandido }
                    ) {
                        OutlinedTextField(
                            value = state.nombreCanchaSeleccionada,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Recinto deportivo") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuCanchasExpandido)
                            },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = menuCanchasExpandido,
                            onDismissRequest = { menuCanchasExpandido = false },
                            modifier = Modifier
                                .exposedDropdownSize()
                                .background(MaterialTheme.colorScheme.surface)
                        ) {
                            canchasOperativas.forEach { cancha ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(cancha.nombre, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "${cancha.categoria} • Máx. ${cancha.capacidad} personas",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        viewModel.preseleccionarCancha(cancha)
                                        bloqueOcupadoSeleccionado = null
                                        menuCanchasExpandido = false
                                    }
                                )
                            }
                        }
                    }

                    // Selector rápido de fecha real + botón Calendario
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fecha: ${Horarios.formatearFechaLarga(state.fecha)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MilitaryGoldGalon
                        )
                        TextButton(onClick = { mostrarDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Elegir otra")
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(diasProximos) { localDate ->
                            val iso = localDate.toString()
                            val seleccionado = state.fecha == iso
                            FilterChip(
                                selected = seleccionado,
                                onClick = {
                                    viewModel.onFechaChange(iso)
                                    bloqueOcupadoSeleccionado = null
                                },
                                label = { Text(Horarios.formatearFechaCorta(iso)) },
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    // Grilla visual de horarios (Libre vs Ocupado)
                    Text(
                        text = "Elige tu horario (90 min)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Horarios.bloquesOficiales.forEach { bloque ->
                            val ocupado = todasLasReservas.any { r ->
                                r.canchaId == state.canchaSeleccionadaId &&
                                    r.estado != "RECHAZADA" &&
                                    r.bloqueHorario == bloque &&
                                    (if (r.fecha.isNotBlank()) r.fecha == state.fecha else r.diaSemana.equals(state.diaSemana, ignoreCase = true))
                            }
                            val seleccionado = state.bloqueHorario == bloque && !ocupado

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    ocupado -> BadgeRechazadaOxido.copy(alpha = 0.12f)
                                    seleccionado -> BadgeAprobadaCamuflaje
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    width = if (seleccionado) 1.5.dp else 1.dp,
                                    color = when {
                                        ocupado -> BadgeRechazadaOxido.copy(alpha = 0.5f)
                                        seleccionado -> MilitaryGoldGalon
                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    }
                                ),
                                modifier = Modifier.clickable {
                                    if (ocupado) {
                                        bloqueOcupadoSeleccionado = bloque
                                    } else {
                                        bloqueOcupadoSeleccionado = null
                                        viewModel.onBloqueHorarioChange(bloque)
                                    }
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = bloque,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            ocupado -> BadgeRechazadaOxido
                                            seleccionado -> Color.White
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        text = if (ocupado) "Ocupado" else if (seleccionado) "Elegido" else "Libre",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            ocupado -> BadgeRechazadaOxido
                                            seleccionado -> MilitaryGoldGalon
                                            else -> VibrantMilitaryGreen
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Aviso amigable de Lista de Espera si el usuario tocó un bloque ocupado
                    AnimatedVisibility(visible = bloqueOcupadoSeleccionado != null) {
                        val bloqueOcupado = bloqueOcupadoSeleccionado ?: return@AnimatedVisibility
                        Surface(
                            color = BadgePendienteAmbar.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BadgePendienteAmbar.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "El bloque $bloqueOcupado ya está reservado. ¿Quieres que te avisemos si se libera?",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Button(
                                    onClick = {
                                        canchaActual?.let { cancha ->
                                            viewModel.unirseAListaEsperaDirecto(
                                                cancha = cancha,
                                                fechaIso = state.fecha,
                                                diaSemana = state.diaSemana,
                                                bloqueHorario = bloqueOcupado,
                                                motivo = state.motivoActividad.ifBlank { "Reserva en lista de espera" },
                                                cantidadAsistentes = state.cantidadAsistentes
                                            ) { msg ->
                                                mensajeListaEspera = msg
                                                bloqueOcupadoSeleccionado = null
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Anotarme en lista de espera")
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = mensajeListaEspera != null) {
                        Surface(
                            color = VibrantMilitaryGreen.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = mensajeListaEspera ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = VibrantMilitaryGreen,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // PASO 2: ACTIVIDAD, ASISTENTES Y RECURRENCIA
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.5f)),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "2. Detalles de tu reserva",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (!identidadVerificada) {
                        CampoTextoTactico(
                            valor = state.nombreSolicitante,
                            onValorChange = viewModel::onNombreSolicitanteChange,
                            etiqueta = "Tu nombre",
                            icono = Icons.Default.Person,
                            errorMensaje = state.errores.nombreSolicitanteError
                        )
                        CampoTextoTactico(
                            valor = state.correoSolicitante,
                            onValorChange = viewModel::onCorreoSolicitanteChange,
                            etiqueta = "Tu correo",
                            icono = Icons.Default.Email,
                            errorMensaje = state.errores.correoSolicitanteError
                        )
                    }

                    // Chips rápidos de motivo para escribir menos
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(Horarios.motivosRapidosReserva) { sugerencia ->
                            AssistChip(
                                onClick = { viewModel.onMotivoChange(sugerencia) },
                                label = { Text(sugerencia, style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(20.dp)
                            )
                        }
                    }

                    CampoTextoTactico(
                        valor = state.motivoActividad,
                        onValorChange = viewModel::onMotivoChange,
                        etiqueta = "¿Qué actividad realizarán?",
                        icono = Icons.Default.Description,
                        errorMensaje = state.errores.motivoError,
                        textoAyudaValido = "Listo",
                        singleLine = false
                    )

                    // Stepper de asistentes acotado al aforo de la cancha
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Cantidad de personas",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Aforo máximo: ${state.capacidadMaximaCancha}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = { viewModel.onCantidadAsistentesChange(state.cantidadAsistentes - 1) },
                                enabled = state.cantidadAsistentes > 1,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Menos", modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "${state.cantidadAsistentes}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            FilledTonalIconButton(
                                onClick = { viewModel.onCantidadAsistentesChange(state.cantidadAsistentes + 1) },
                                enabled = state.cantidadAsistentes < state.capacidadMaximaCancha,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Más", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Selector simple de recurrencia semanal
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Repetir reserva",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1 to "Solo esta vez", 2 to "2 semanas", 4 to "4 semanas").forEach { (sem, label) ->
                                FilterChip(
                                    selected = state.semanasRecurrencia == sem,
                                    onClick = { viewModel.onSemanasRecurrenciaChange(sem) },
                                    label = { Text(label) },
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // PASO 3 (OPCIONAL Y PLEGABLE): IMPLEMENTOS Y NÓMINA
            val totalOpcionales = state.implementosSeleccionados.size + state.nominaParticipantes.size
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
                            .clickable { mostrarOpcionales = !mostrarOpcionales },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "3. Implementos y lista de asistentes (Opcional)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (totalOpcionales > 0) {
                                    "${state.implementosSeleccionados.size} implementos • ${state.nominaParticipantes.size} en nómina"
                                } else {
                                    "Toca aquí si necesitas balones, petos o agregar nombres"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (mostrarOpcionales) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null
                        )
                    }

                    AnimatedVisibility(visible = mostrarOpcionales) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider()
                            Text(
                                text = "Préstamo de implementos",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Horarios.implementosDisponibles.forEach { item ->
                                    FilterChip(
                                        selected = item in state.implementosSeleccionados,
                                        onClick = { viewModel.alternarImplemento(item) },
                                        label = { Text(item) },
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                }
                            }

                            HorizontalDivider()
                            Text(
                                text = "Nómina de asistentes (para guardia)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = nuevoParticipanteNombre,
                                    onValueChange = { nuevoParticipanteNombre = it },
                                    placeholder = { Text("Nombre", style = MaterialTheme.typography.bodySmall) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1.2f)
                                )
                                OutlinedTextField(
                                    value = nuevoParticipanteRut,
                                    onValueChange = { nuevoParticipanteRut = it },
                                    placeholder = { Text("RUT", style = MaterialTheme.typography.bodySmall) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(0.9f)
                                )
                                FilledIconButton(
                                    onClick = {
                                        if (nuevoParticipanteNombre.isNotBlank()) {
                                            viewModel.agregarParticipanteNomina(nuevoParticipanteNombre, nuevoParticipanteRut)
                                            nuevoParticipanteNombre = ""
                                            nuevoParticipanteRut = ""
                                        }
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = "Agregar")
                                }
                            }

                            if (state.nominaParticipantes.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    state.nominaParticipantes.forEachIndexed { idx, persona ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(persona, style = MaterialTheme.typography.bodySmall)
                                                IconButton(
                                                    onClick = { viewModel.eliminarParticipanteNomina(idx) },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = "Quitar", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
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
                    if (viewModel.validarFormularioReserva()) {
                        onIrAConfirmar()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = "Revisar y confirmar",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
