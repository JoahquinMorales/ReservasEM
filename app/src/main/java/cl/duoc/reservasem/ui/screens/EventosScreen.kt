package cl.duoc.reservasem.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.ui.components.BadgeEstado
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.components.TextoAjustable
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.viewmodel.CadeteViewModel

@Composable
fun EventosScreen(
    cadeteViewModel: CadeteViewModel,
    esAdmin: Boolean,
    onCrearEvento: () -> Unit,
    onCrearEquipo: () -> Unit,
    onVerDetalleEvento: (Int) -> Unit,
    onVolver: () -> Unit
) {
    val eventos by cadeteViewModel.eventos.collectAsState()
    val equipos by cadeteViewModel.equipos.collectAsState()
    val partidos by cadeteViewModel.partidos.collectAsState()

    ScaffoldSecundario(
        titulo = "Torneos y Equipos",
        subtitulo = "${eventos.size} torneos activos • ${equipos.size} escuadras",
        onVolver = onVolver
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (esAdmin) {
                    Button(
                        onClick = onCrearEvento,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        TextoAjustable(text = "Crear Torneo", fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onCrearEquipo,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MilitaryGoldGalon),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.GroupAdd, contentDescription = null, tint = MilitaryGoldGalon, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    TextoAjustable(text = "Inscribir Escuadra", fontWeight = FontWeight.Bold)
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(eventos, key = { it.id }) { evento ->
                    val equiposTorneo = equipos.filter {
                        it.eventoId == evento.id || (it.eventoId == 0 && it.disciplina.equals(evento.disciplina, ignoreCase = true))
                    }
                    val partidosTorneo = partidos.filter { it.eventoId == evento.id }

                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onVerDetalleEvento(evento.id) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.6f)),
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = evento.titulo,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                BadgeEstado(evento.estado)
                            }

                            Text(
                                text = "${evento.disciplina} • ${evento.recinto}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = evento.fecha,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MilitaryGoldGalon
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${equiposTorneo.size}/${evento.cupoMaximoEquipos} equipos • ${partidosTorneo.size} partidos",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = VibrantMilitaryGreen
                                )
                                Text(
                                    text = "Ver fixture →",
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
}
