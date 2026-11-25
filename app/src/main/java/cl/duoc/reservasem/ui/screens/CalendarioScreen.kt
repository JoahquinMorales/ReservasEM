package cl.duoc.reservasem.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.model.CanchaModel
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.ui.components.BadgeEstado
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.theme.BadgePendienteAmbar
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.viewmodel.CadeteViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarioScreen(
    cadeteViewModel: CadeteViewModel,
    onSeleccionarBloque: (CanchaModel?, String, String) -> Unit,
    onVolver: () -> Unit
) {
    val reservas by cadeteViewModel.todasLasReservas.collectAsState()
    val canchas by cadeteViewModel.canchas.collectAsState()
    val canchasOperativas = remember(canchas) { canchas.filter { !it.enMantencion } }

    var canchaSeleccionada by remember { mutableStateOf<CanchaModel?>(null) }
    var menuRecintosExpandido by remember { mutableStateOf(false) }
    var fechaSeleccionadaIso by remember { mutableStateOf(Horarios.fechaHoyHabilIso()) }
    var mostrarDatePicker by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val diasProximos = remember { Horarios.proximosDiasHabiles(10) }

    val diaSemana = remember(fechaSeleccionadaIso) {
        val parsed = Horarios.parsearFechaIso(fechaSeleccionadaIso)
        if (parsed != null) Horarios.diaSemanaDeFecha(parsed) else "Lunes"
    }

    if (mostrarDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = (Horarios.parsearFechaIso(fechaSeleccionadaIso) ?: Horarios.hoyHabil())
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
                            fechaSeleccionadaIso = localDate.toString()
                        }
                        mostrarDatePicker = false
                    }
                ) {
                    Text("Elegir fecha", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    ScaffoldSecundario(
        titulo = "Horarios Libres",
        subtitulo = Horarios.formatearFechaLarga(fechaSeleccionadaIso),
        onVolver = onVolver,
        accionesExtra = {
            IconButton(onClick = { mostrarDatePicker = true }) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = "Elegir fecha",
                    tint = MilitaryGoldGalon
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Filtro de Recinto
                ExposedDropdownMenuBox(
                    expanded = menuRecintosExpandido,
                    onExpandedChange = { menuRecintosExpandido = !menuRecintosExpandido }
                ) {
                    OutlinedTextField(
                        value = canchaSeleccionada?.nombre ?: "Todos los recintos",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Filtrar por recinto") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuRecintosExpandido)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = menuRecintosExpandido,
                        onDismissRequest = { menuRecintosExpandido = false },
                        modifier = Modifier
                            .exposedDropdownSize()
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Todos los recintos", fontWeight = FontWeight.Bold) },
                            onClick = {
                                canchaSeleccionada = null
                                menuRecintosExpandido = false
                            }
                        )
                        canchasOperativas.forEach { cancha ->
                            DropdownMenuItem(
                                text = { Text("${cancha.nombre} (máx. ${cancha.capacidad})") },
                                onClick = {
                                    canchaSeleccionada = cancha
                                    menuRecintosExpandido = false
                                }
                            )
                        }
                    }
                }

                // Selector de fechas reales
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(diasProximos) { fecha ->
                        val iso = fecha.toString()
                        FilterChip(
                            selected = fechaSeleccionadaIso == iso,
                            onClick = { fechaSeleccionadaIso = iso },
                            label = { Text(Horarios.formatearFechaCorta(iso)) },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                // Lista de bloques horarios de 90 minutos
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(Horarios.bloquesOficiales) { bloque ->
                        val estado = obtenerEstadoBloque(
                            reservas = reservas,
                            dia = diaSemana,
                            bloque = bloque,
                            fechaIso = fechaSeleccionadaIso,
                            canchaId = canchaSeleccionada?.id
                        )
                        val canchaParaEspera = canchaSeleccionada
                            ?: canchas.find { it.id == estado.reserva?.canchaId }
                            ?: canchasOperativas.firstOrNull()

                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (!estado.ocupado) {
                                        Modifier.clickable {
                                            onSeleccionarBloque(canchaSeleccionada, fechaSeleccionadaIso, bloque)
                                        }
                                    } else Modifier
                                ),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (estado.ocupado) BadgePendienteAmbar.copy(alpha = 0.55f)
                                else VibrantMilitaryGreen.copy(alpha = 0.55f)
                            ),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bloque,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = estado.descripcion,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    BadgeEstado(if (estado.ocupado) "RESERVADO" else "OPERATIVO")
                                }

                                if (!estado.ocupado) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = VibrantMilitaryGreen,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Toca para reservar este horario",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = VibrantMilitaryGreen
                                        )
                                    }
                                } else if (canchaParaEspera != null) {
                                    OutlinedButton(
                                        onClick = {
                                            cadeteViewModel.unirseAListaEsperaDirecto(
                                                cancha = canchaParaEspera,
                                                fechaIso = fechaSeleccionadaIso,
                                                diaSemana = diaSemana,
                                                bloqueHorario = bloque
                                            ) { msg ->
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(msg)
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, MilitaryGoldGalon),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = MilitaryGoldGalon,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Anotarme en lista de espera",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
            )
        }
    }
}
