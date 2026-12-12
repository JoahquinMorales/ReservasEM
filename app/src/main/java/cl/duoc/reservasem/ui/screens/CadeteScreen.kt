package cl.duoc.reservasem.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.model.CanchaModel
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.navigation.Rutas
import cl.duoc.reservasem.ui.components.AppScaffold
import cl.duoc.reservasem.ui.components.BadgeEstado
import cl.duoc.reservasem.ui.components.DialogoCredencialTemporal
import cl.duoc.reservasem.ui.components.TarjetaCancha
import cl.duoc.reservasem.ui.theme.BadgeAprobadaCamuflaje
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.viewmodel.AppViewModel
import cl.duoc.reservasem.viewmodel.CadeteViewModel
import kotlinx.coroutines.delay

@Composable
fun CadeteScreen(
    cadeteViewModel: CadeteViewModel,
    appViewModel: AppViewModel,
    onNavegar: (String) -> Unit,
    onSeleccionarCancha: (CanchaModel) -> Unit,
    onReservarDirecto: (CanchaModel) -> Unit,
    onCerrarSesion: () -> Unit
) {
    val sesion by appViewModel.sesionState.collectAsState()
    val canchas by cadeteViewModel.canchas.collectAsState()
    val reservas by cadeteViewModel.todasLasReservas.collectAsState()
    val busqueda by cadeteViewModel.busquedaTexto.collectAsState()
    val categoriaFiltro by cadeteViewModel.categoriaSeleccionada.collectAsState()

    var reservaComprobanteModal by remember { mutableStateOf<ReservaModel?>(null) }

    LaunchedEffect(sesion.correo) {
        if (sesion.correo.isNotBlank()) {
            cadeteViewModel.refrescarMisReservasDesdeServidor(sesion.correo)
            while (true) {
                delay(20_000L)
                cadeteViewModel.refrescarMisReservasDesdeServidor(sesion.correo, silencioso = true)
            }
        }
    }

    val misReservas = remember(reservas, sesion.correo) {
        if (sesion.correo.isBlank()) reservas
        else reservas.filter { it.correoUsuario.equals(sesion.correo, ignoreCase = true) }
    }

    val proximaReserva = remember(misReservas) {
        misReservas
            .filter { it.estado != "RECHAZADA" }
            .sortedWith(compareBy<ReservaModel> { it.estado != "APROBADA" }.thenBy { it.fecha.ifBlank { "9999" } })
            .firstOrNull()
    }

    val canchasFiltradas = remember(canchas, busqueda, categoriaFiltro) {
        canchas.filter { cancha ->
            val coincideTexto = cancha.nombre.contains(busqueda, ignoreCase = true) ||
                cancha.categoria.contains(busqueda, ignoreCase = true)
            val coincideCategoria = categoriaFiltro == "Todas" || cancha.categoria == categoriaFiltro
            coincideTexto && coincideCategoria
        }
    }

    val primerNombre = remember(sesion.nombre, sesion.correo) {
        val base = sesion.nombre.ifBlank { sesion.correo.substringBefore("@") }
        base.trim().ifBlank { "Usuario" }
    }

    reservaComprobanteModal?.let { reserva ->
        DialogoCredencialTemporal(
            reserva = reserva,
            onDismiss = { reservaComprobanteModal = null }
        )
    }

    val perfilRol = remember(sesion.rol) {
        cl.duoc.reservasem.model.FabricaRoles.obtenerPerfil(sesion.rol)
    }

    AppScaffold(
        titulo = "Reservas EM",
        subtitulo = "Hola, $primerNombre • ${perfilRol.nombreVisible}",
        rutaActual = Rutas.HOME_CADETE,
        esAdmin = false,
        onNavegar = onNavegar,
        onCerrarSesion = onCerrarSesion
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 0. Tarjeta de Rol y Privilegios diferenciados
            item(key = "rol_activo_banner") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = when (perfilRol.codigoRol) {
                                "INSTRUCTOR" -> Icons.Default.MilitaryTech
                                "EXTERNO" -> Icons.Default.Apartment
                                else -> Icons.Default.Shield
                            },
                            contentDescription = null,
                            tint = MilitaryGoldGalon,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Rol activo: ${perfilRol.nombreVisible} (${perfilRol.codigoRol})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MilitaryGoldGalon
                            )
                            Text(
                                text = perfilRol.descripcionPrivilegios,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            // 1. Tu próxima reserva (si existe) con acceso en 1 toque al comprobante
            if (proximaReserva != null) {
                item(key = "proxima_reserva") {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, MilitaryGoldGalon.copy(alpha = 0.7f)),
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
                                Text(
                                    text = "Tu próxima reserva",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MilitaryGoldGalon
                                )
                                BadgeEstado(proximaReserva.estado)
                            }

                            Text(
                                text = proximaReserva.nombreCancha,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${proximaReserva.fechaVisible()} • ${proximaReserva.bloqueHorario}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { reservaComprobanteModal = proximaReserva },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BadgeAprobadaCamuflaje),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ConfirmationNumber,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ver Comprobante", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onNavegar(Rutas.MIS_RESERVAS) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.6f))
                                ) {
                                    Text("Todas (${misReservas.size})", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Dos accesos rápidos claros y simples
            item(key = "acciones_rapidas") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BotonAccionSimple(
                        titulo = "Reservar ahora",
                        subtitulo = "Elige día y hora",
                        icono = Icons.Default.AddCircle,
                        color = VibrantMilitaryGreen,
                        onClick = {
                            val primeraOperativa = canchas.firstOrNull { !it.enMantencion }
                            if (primeraOperativa != null) {
                                onReservarDirecto(primeraOperativa)
                            } else {
                                onNavegar(Rutas.NUEVA_RESERVA)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BotonAccionSimple(
                        titulo = "Horarios libres",
                        subtitulo = "Ver disponibilidad",
                        icono = Icons.Default.CalendarMonth,
                        color = MilitaryGoldGalon,
                        onClick = { onNavegar(Rutas.CALENDARIO) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Buscador y filtro de categorías
            item(key = "buscador_y_filtros") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = busqueda,
                        onValueChange = cadeteViewModel::actualizarBusqueda,
                        placeholder = {
                            Text("¿Dónde quieres entrenar hoy?", style = MaterialTheme.typography.bodyMedium)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                        },
                        trailingIcon = {
                            if (busqueda.isNotBlank()) {
                                IconButton(onClick = { cadeteViewModel.actualizarBusqueda("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Limpiar", modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(Horarios.categoriasRecintos) { cat ->
                            FilterChip(
                                selected = categoriaFiltro == cat,
                                onClick = { cadeteViewModel.seleccionarCategoria(cat) },
                                label = { Text(cat) },
                                shape = RoundedCornerShape(20.dp)
                            )
                        }
                    }
                }
            }

            // 4. Título simple de catálogo
            item(key = "titulo_catalogo") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recintos disponibles",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${canchasFiltradas.count { !it.enMantencion }} activos",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 5. Tarjetas limpias de recintos
            if (canchasFiltradas.isEmpty()) {
                item(key = "vacio") {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "No encontramos recintos con ese filtro",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(onClick = {
                                cadeteViewModel.actualizarBusqueda("")
                                cadeteViewModel.seleccionarCategoria("Todas")
                            }) {
                                Text("Mostrar todos")
                            }
                        }
                    }
                }
            } else {
                items(canchasFiltradas, key = { it.id }) { cancha ->
                    TarjetaCancha(
                        cancha = cancha,
                        onReservarClick = onReservarDirecto,
                        onVerFichaClick = onSeleccionarCancha
                    )
                }
            }
        }
    }
}

@Composable
private fun BotonAccionSimple(
    titulo: String,
    subtitulo: String,
    icono: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = color.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
