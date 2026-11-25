package cl.duoc.reservasem.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.ui.components.CampoTextoTactico
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.components.SelectorTactico
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.viewmodel.CadeteViewModel
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReprogramarReservaScreen(
    reservaId: Int,
    viewModel: CadeteViewModel,
    onVolver: () -> Unit
) {
    val reservas by viewModel.todasLasReservas.collectAsState()
    val state by viewModel.reprogramarState.collectAsState()
    val reserva = reservas.find { it.id == reservaId } ?: reservas.firstOrNull()

    var mostrarDatePicker by remember { mutableStateOf(false) }
    val diasProximos = remember { Horarios.proximosDiasHabiles(10) }

    LaunchedEffect(reserva?.id) {
        if (reserva != null) {
            viewModel.inicializarReprogramacion(reserva)
        }
    }

    if (mostrarDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = (Horarios.parsearFechaIso(state.nuevaFecha) ?: Horarios.hoyHabil())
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
                            viewModel.onReprogramarFechaChange(localDate.toString())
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
        titulo = "Reprogramar Reserva",
        subtitulo = reserva?.nombreCancha ?: "Cambiar fecha u horario",
        onVolver = onVolver
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.6f)),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fecha: ${Horarios.formatearFechaCorta(state.nuevaFecha)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MilitaryGoldGalon
                        )
                        TextButton(onClick = { mostrarDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Elegir otra")
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(diasProximos) { fecha ->
                            val iso = fecha.toString()
                            FilterChip(
                                selected = state.nuevaFecha == iso,
                                onClick = { viewModel.onReprogramarFechaChange(iso) },
                                label = { Text(Horarios.formatearFechaCorta(iso)) },
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    SelectorTactico(
                        opciones = Horarios.bloquesOficiales,
                        seleccionActual = state.nuevoBloque,
                        onSeleccionChange = viewModel::onReprogramarBloqueChange,
                        etiqueta = "Nuevo horario (90 min)"
                    )

                    CampoTextoTactico(
                        valor = state.nuevoMotivo,
                        onValorChange = viewModel::onReprogramarMotivoChange,
                        etiqueta = "Actividad deportiva",
                        icono = Icons.Default.Description,
                        errorMensaje = state.motivoError,
                        singleLine = false
                    )

                    AnimatedVisibility(visible = state.conflictoError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.conflictoError ?: "",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { viewModel.validarYGuardarReprogramacion(onExito = onVolver) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.EditCalendar, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Guardar cambios", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
