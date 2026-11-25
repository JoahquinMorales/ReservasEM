package cl.duoc.reservasem.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.ui.components.BannerEstadoValidacion
import cl.duoc.reservasem.ui.components.CampoTextoTactico
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.components.SelectorTactico
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrearEventoScreen(
    viewModel: AdminViewModel,
    onVolver: () -> Unit
) {
    val state by viewModel.crearEventoState.collectAsState()
    val canchas by viewModel.canchas.collectAsState()
    val canchasOperativas = remember(canchas) { canchas.filter { !it.enMantencion } }
    val diasProximos = remember { Horarios.proximosDiasHabiles(10) }

    var menuCanchasExpandido by remember { mutableStateOf(false) }

    val listaErrores = listOf(
        state.errores.tituloError,
        state.errores.disciplinaError,
        state.errores.recintoError,
        state.errores.fechaError,
        state.errores.organizadorError
    )

    ScaffoldSecundario(
        titulo = "Crear Torneo Oficial",
        subtitulo = "Vincula recinto, fecha y bloqueo automático",
        onVolver = onVolver
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, MilitaryGoldGalon),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CampoTextoTactico(
                        valor = state.titulo,
                        onValorChange = viewModel::onTituloEventoChange,
                        etiqueta = "Nombre del Torneo",
                        icono = Icons.Default.EmojiEvents,
                        errorMensaje = state.errores.tituloError
                    )

                    CampoTextoTactico(
                        valor = state.disciplina,
                        onValorChange = viewModel::onDisciplinaEventoChange,
                        etiqueta = "Disciplina (ej. Fútbol, Voleibol, Atletismo)",
                        icono = Icons.Default.SportsScore,
                        errorMensaje = state.errores.disciplinaError
                    )

                    // Selector real de recinto
                    ExposedDropdownMenuBox(
                        expanded = menuCanchasExpandido,
                        onExpandedChange = { menuCanchasExpandido = !menuCanchasExpandido }
                    ) {
                        OutlinedTextField(
                            value = state.recinto,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Recinto sede del torneo") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuCanchasExpandido)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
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
                                    text = { Text("${cancha.nombre} (Aforo ${cancha.capacidad})") },
                                    onClick = {
                                        viewModel.onCanchaEventoChange(cancha)
                                        menuCanchasExpandido = false
                                    }
                                )
                            }
                        }
                    }

                    // Selector de fecha real + bloque
                    Text(
                        text = "Fecha del torneo (${Horarios.formatearFechaCorta(state.fechaIso)})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MilitaryGoldGalon
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(diasProximos) { fecha ->
                            val iso = fecha.toString()
                            FilterChip(
                                selected = state.fechaIso == iso,
                                onClick = { viewModel.onFechaIsoEventoChange(iso) },
                                label = { Text(Horarios.formatearFechaCorta(iso)) },
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    SelectorTactico(
                        opciones = Horarios.bloquesOficiales,
                        seleccionActual = state.bloqueHorario,
                        onSeleccionChange = viewModel::onBloqueEventoChange,
                        etiqueta = "Bloque horario del torneo"
                    )

                    // Cupo máximo de equipos
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Cupo máximo de equipos", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text("Equipos permitidos en el torneo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalIconButton(
                                onClick = { viewModel.onCupoEquiposEventoChange(state.cupoMaximoEquipos - 2) },
                                enabled = state.cupoMaximoEquipos > 2,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Reducir", modifier = Modifier.size(18.dp))
                            }
                            Text("${state.cupoMaximoEquipos}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            FilledTonalIconButton(
                                onClick = { viewModel.onCupoEquiposEventoChange(state.cupoMaximoEquipos + 2) },
                                enabled = state.cupoMaximoEquipos < 32,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Aumentar", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Switch de bloqueo automático del recinto
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reservar y bloquear recinto automáticamente",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Crea una reserva aprobada oficial para evitar topes de horario.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.bloquearRecintoAutomaticamente,
                            onCheckedChange = viewModel::onBloquearRecintoEventoChange
                        )
                    }

                    CampoTextoTactico(
                        valor = state.organizador,
                        onValorChange = viewModel::onOrganizadorEventoChange,
                        etiqueta = "Organizador",
                        icono = Icons.Default.MilitaryTech,
                        errorMensaje = state.errores.organizadorError
                    )

                    BannerEstadoValidacion(
                        erroresActivos = listaErrores,
                        mensajeListo = "Listo para publicar torneo oficial"
                    )

                    Button(
                        onClick = { viewModel.validarYPublicarEvento(onExito = onVolver) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("PUBLICAR TORNEO", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
