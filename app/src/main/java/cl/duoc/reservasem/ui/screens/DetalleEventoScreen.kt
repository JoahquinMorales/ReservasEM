package cl.duoc.reservasem.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.model.EventoModel
import cl.duoc.reservasem.model.PartidoTorneoModel
import cl.duoc.reservasem.ui.components.BadgeEstado
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.theme.BadgeAprobadaCamuflaje
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.viewmodel.AdminViewModel
import cl.duoc.reservasem.viewmodel.CadeteViewModel

@Composable
fun DetalleEventoScreen(
    eventoId: Int,
    viewModel: CadeteViewModel,
    adminViewModel: AdminViewModel,
    esAdmin: Boolean,
    onInscribirEquipo: (EventoModel) -> Unit,
    onVolver: () -> Unit
) {
    val eventos by viewModel.eventos.collectAsState()
    val equipos by viewModel.equipos.collectAsState()
    val partidos by viewModel.partidos.collectAsState()

    val evento = eventos.find { it.id == eventoId } ?: eventos.firstOrNull()
    val equiposTorneo = remember(equipos, evento?.id, evento?.disciplina) {
        if (evento == null) emptyList()
        else equipos.filter {
            it.eventoId == evento.id || (it.eventoId == 0 && it.disciplina.equals(evento.disciplina, ignoreCase = true))
        }
    }
    val partidosTorneo = remember(partidos, evento?.id) {
        if (evento == null) emptyList()
        else partidos.filter { it.eventoId == evento.id }
    }

    var mostrarDialogoNuevoPartido by remember { mutableStateOf(false) }
    var rondaNuevo by remember { mutableStateOf("Semifinal") }
    var localNuevo by remember { mutableStateOf("") }
    var visitanteNuevo by remember { mutableStateOf("") }
    var horarioNuevo by remember { mutableStateOf("16:15 hrs") }

    var partidoAEditarMarcador by remember { mutableStateOf<PartidoTorneoModel?>(null) }
    var golesLocalTexto by remember { mutableStateOf("0") }
    var golesVisitanteTexto by remember { mutableStateOf("0") }

    // Diálogo Admin: Agregar partido al fixture
    if (mostrarDialogoNuevoPartido && evento != null) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoNuevoPartido = false },
            title = { Text("Agregar partido al fixture", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rondaNuevo,
                        onValueChange = { rondaNuevo = it },
                        label = { Text("Ronda (ej. Semifinal, Fecha 1)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = localNuevo,
                        onValueChange = { localNuevo = it },
                        label = { Text("Equipo Local") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = visitanteNuevo,
                        onValueChange = { visitanteNuevo = it },
                        label = { Text("Equipo Visitante") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = horarioNuevo,
                        onValueChange = { horarioNuevo = it },
                        label = { Text("Horario") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (localNuevo.isNotBlank() && visitanteNuevo.isNotBlank()) {
                            adminViewModel.agregarPartidoTorneo(
                                eventoId = evento.id,
                                ronda = rondaNuevo,
                                local = localNuevo,
                                visitante = visitanteNuevo,
                                horario = horarioNuevo
                            )
                            localNuevo = ""
                            visitanteNuevo = ""
                            mostrarDialogoNuevoPartido = false
                        }
                    }
                ) {
                    Text("Guardar partido")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoNuevoPartido = false }) { Text("Cancelar") }
            }
        )
    }

    // Diálogo Admin: Ingresar marcador
    partidoAEditarMarcador?.let { partido ->
        AlertDialog(
            onDismissRequest = { partidoAEditarMarcador = null },
            title = { Text("Actualizar Marcador", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${partido.equipoLocal} vs ${partido.equipoVisitante}", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = golesLocalTexto,
                            onValueChange = { golesLocalTexto = it.filter { ch -> ch.isDigit() } },
                            label = { Text(partido.equipoLocal.take(12)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = golesVisitanteTexto,
                            onValueChange = { golesVisitanteTexto = it.filter { ch -> ch.isDigit() } },
                            label = { Text(partido.equipoVisitante.take(12)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        adminViewModel.actualizarResultadoPartido(
                            partido = partido,
                            golesLocal = golesLocalTexto.toIntOrNull() ?: 0,
                            golesVisitante = golesVisitanteTexto.toIntOrNull() ?: 0
                        )
                        partidoAEditarMarcador = null
                    }
                ) {
                    Text("Guardar marcador")
                }
            },
            dismissButton = {
                TextButton(onClick = { partidoAEditarMarcador = null }) { Text("Cancelar") }
            }
        )
    }

    ScaffoldSecundario(
        titulo = "Torneo y Fixture",
        subtitulo = evento?.disciplina ?: "Competencia",
        onVolver = onVolver
    ) { padding ->
        if (evento == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Torneo no encontrado.")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Ficha principal del torneo
                item(key = "info_torneo") {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, MilitaryGoldGalon)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = evento.titulo,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                BadgeEstado(evento.estado)
                            }
                            HorizontalDivider(color = MilitaryGoldGalon.copy(alpha = 0.25f))
                            Text("Recinto: ${evento.recinto}", fontWeight = FontWeight.SemiBold)
                            Text("Fecha y horario: ${evento.fecha}", color = MilitaryGoldGalon, fontWeight = FontWeight.Bold)
                            Text("Organiza: ${evento.organizador}", style = MaterialTheme.typography.bodySmall)

                            val cupoMax = evento.cupoMaximoEquipos.coerceAtLeast(1)
                            val progreso = (equiposTorneo.size.toFloat() / cupoMax.toFloat()).coerceIn(0f, 1f)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Equipos inscritos", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = "${equiposTorneo.size} / $cupoMax",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = VibrantMilitaryGreen
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progreso },
                                color = VibrantMilitaryGreen,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = { onInscribirEquipo(evento) },
                                enabled = equiposTorneo.size < cupoMax,
                                colors = ButtonDefaults.buttonColors(containerColor = BadgeAprobadaCamuflaje),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.GroupAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (equiposTorneo.size < cupoMax) "Inscribir mi escuadra en este torneo" else "Cupos completos",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Sección Fixture y Resultados
                item(key = "header_fixture") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fixture y Resultados (${partidosTorneo.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (esAdmin) {
                            TextButton(onClick = { mostrarDialogoNuevoPartido = true }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Agregar partido", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (partidosTorneo.isEmpty()) {
                    item(key = "sin_partidos") {
                        OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                            Text(
                                text = "Aún no hay partidos publicados para este torneo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(partidosTorneo, key = { it.id }) { partido ->
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${partido.ronda} • ${partido.horario}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MilitaryGoldGalon,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (partido.estado == "FINALIZADO") "FINALIZADO" else "PROGRAMADO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (partido.estado == "FINALIZADO") VibrantMilitaryGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = partido.equipoLocal,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = MilitaryGoldGalon.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (partido.estado == "FINALIZADO") {
                                                "${partido.marcadorLocal} - ${partido.marcadorVisitante}"
                                            } else {
                                                "VS"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MilitaryGoldGalon,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = partido.equipoVisitante,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .weight(1f)
                                            .wrapContentWidth(Alignment.End)
                                    )
                                }

                                if (esAdmin) {
                                    TextButton(
                                        onClick = {
                                            golesLocalTexto = partido.marcadorLocal.toString()
                                            golesVisitanteTexto = partido.marcadorVisitante.toString()
                                            partidoAEditarMarcador = partido
                                        },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Ingresar / editar marcador")
                                    }
                                }
                            }
                        }
                    }
                }

                // Sección Equipos Inscritos
                item(key = "header_equipos") {
                    Text(
                        text = "Escuadras Inscritas (${equiposTorneo.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(equiposTorneo, key = { "eq_${it.id}" }) { equipo ->
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(equipo.nombreEquipo, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${equipo.compania} • Capitán: ${equipo.capitan}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${equipo.integrantes} jug.",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MilitaryGoldGalon
                            )
                        }
                    }
                }
            }
        }
    }
}
