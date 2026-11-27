package cl.duoc.reservasem.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.model.Validadores
import cl.duoc.reservasem.ui.components.CampoTextoTactico
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.components.agendarEnGoogleCalendar
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.viewmodel.AdminViewModel
import kotlinx.coroutines.delay

@Composable
fun SolicitudesScreen(
    viewModel: AdminViewModel,
    onVerDetalle: (Int) -> Unit,
    onVolver: () -> Unit
) {
    val reservas by viewModel.reservas.collectAsState()
    val sincronizando by viewModel.sincronizando.collectAsState()
    var filtro by remember { mutableStateOf("TODAS") }
    var motivoRechazo by remember { mutableStateOf("") }
    var errorMotivoRechazo by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.refrescarReservasDesdeServidor()
        while (true) {
            delay(20_000L)
            viewModel.refrescarReservasDesdeServidor(silencioso = true)
        }
    }

    val filtradas = reservas.filter { filtro == "TODAS" || it.estado == filtro }

    ScaffoldSecundario(
        titulo = "Gestión de Solicitudes • EM",
        subtitulo = "${filtradas.size} solicitudes en lista",
        onVolver = onVolver,
        accionesExtra = {
            IconButton(
                onClick = { viewModel.refrescarReservasDesdeServidor() },
                enabled = !sincronizando
            ) {
                if (sincronizando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MilitaryGoldGalon
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Actualizar solicitudes desde servidor",
                        tint = MilitaryGoldGalon
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("TODAS", "PENDIENTE", "APROBADA", "RECHAZADA").forEach { est ->
                    FilterChip(
                        selected = filtro == est,
                        onClick = { filtro = est },
                        label = { Text(est, style = MaterialTheme.typography.labelSmall) },
                        shape = RoundedCornerShape(6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            CampoTextoTactico(
                valor = motivoRechazo,
                onValorChange = { texto ->
                    motivoRechazo = texto
                    errorMotivoRechazo = if (texto.isNotBlank()) Validadores.validarMotivoRechazo(texto) else null
                },
                etiqueta = "Motivo de rechazo (mín. 5 caracteres al rechazar)",
                icono = Icons.Default.Gavel,
                errorMensaje = errorMotivoRechazo,
                textoAyudaValido = "Motivo de rechazo válido para aplicar"
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtradas, key = { it.id }) { reserva ->
                    TarjetaReservaAdmin(
                        reserva = reserva,
                        onAprobar = { viewModel.aprobarReserva(reserva) },
                        onRechazar = {
                            val error = Validadores.validarMotivoRechazo(motivoRechazo)
                            if (error != null) {
                                errorMotivoRechazo = error
                            } else {
                                viewModel.rechazarReserva(reserva, motivoRechazo)
                                motivoRechazo = ""
                                errorMotivoRechazo = null
                            }
                        },
                        onSincronizarCalendar = {
                            agendarEnGoogleCalendar(context, reserva, esAdmin = true)
                        },
                        onCheckIn = { viewModel.registrarCheckIn(reserva) },
                        onNoShow = { viewModel.marcarNoShow(reserva) },
                        onToggleImplementos = { viewModel.alternarImplementosDevueltos(reserva) }
                    )
                }
            }
        }
    }
}
