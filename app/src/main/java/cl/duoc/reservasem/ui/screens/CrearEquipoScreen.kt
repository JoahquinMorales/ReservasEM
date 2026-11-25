package cl.duoc.reservasem.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.ui.components.CampoTextoTactico
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.viewmodel.CadeteViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrearEquipoScreen(
    viewModel: CadeteViewModel,
    onVolver: () -> Unit
) {
    val state by viewModel.crearEquipoState.collectAsState()
    val eventos by viewModel.eventos.collectAsState()
    var menuTorneosExpandido by remember { mutableStateOf(false) }

    val eventoSeleccionado = remember(eventos, state.eventoId) {
        eventos.find { it.id == state.eventoId }
    }

    ScaffoldSecundario(
        titulo = "Inscribir Escuadra",
        subtitulo = eventoSeleccionado?.titulo ?: "Registro de equipo deportivo",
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
                border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.6f)),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (eventos.isNotEmpty()) {
                        ExposedDropdownMenuBox(
                            expanded = menuTorneosExpandido,
                            onExpandedChange = { menuTorneosExpandido = !menuTorneosExpandido }
                        ) {
                            OutlinedTextField(
                                value = eventoSeleccionado?.titulo ?: "Sin torneo específico (Inscripción general)",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Torneo al que inscribes") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuTorneosExpandido)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = menuTorneosExpandido,
                                onDismissRequest = { menuTorneosExpandido = false },
                                modifier = Modifier
                                    .exposedDropdownSize()
                                    .background(MaterialTheme.colorScheme.surface)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Sin torneo específico") },
                                    onClick = {
                                        viewModel.onEventoEquipoChange(0)
                                        menuTorneosExpandido = false
                                    }
                                )
                                eventos.forEach { ev ->
                                    DropdownMenuItem(
                                        text = { Text("${ev.titulo} (${ev.disciplina})") },
                                        onClick = {
                                            viewModel.onEventoEquipoChange(ev.id)
                                            menuTorneosExpandido = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    CampoTextoTactico(
                        valor = state.nombreEquipo,
                        onValorChange = viewModel::onNombreEquipoChange,
                        etiqueta = "Nombre del equipo",
                        icono = Icons.Default.Shield,
                        errorMensaje = state.errores.nombreEquipoError
                    )

                    CampoTextoTactico(
                        valor = state.compania,
                        onValorChange = viewModel::onCompaniaEquipoChange,
                        etiqueta = "Compañía / Unidad / Institución",
                        icono = Icons.Default.MilitaryTech,
                        errorMensaje = state.errores.companiaError
                    )

                    CampoTextoTactico(
                        valor = state.capitan,
                        onValorChange = viewModel::onCapitanEquipoChange,
                        etiqueta = "Nombre del capitán",
                        icono = Icons.Default.Badge,
                        errorMensaje = state.errores.capitanError
                    )

                    CampoTextoTactico(
                        valor = state.disciplina,
                        onValorChange = viewModel::onDisciplinaEquipoChange,
                        etiqueta = "Disciplina deportiva",
                        icono = Icons.Default.SportsSoccer,
                        errorMensaje = state.errores.disciplinaError
                    )

                    CampoTextoTactico(
                        valor = state.integrantes,
                        onValorChange = viewModel::onIntegrantesEquipoChange,
                        etiqueta = "Cantidad de jugadores (2 a 50)",
                        icono = Icons.Default.Groups,
                        errorMensaje = state.errores.integrantesError
                    )

                    Button(
                        onClick = { viewModel.validarYRegistrarEquipo(onExito = onVolver) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.GroupAdd, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Registrar Escuadra", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
