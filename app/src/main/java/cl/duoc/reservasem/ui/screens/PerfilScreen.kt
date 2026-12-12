package cl.duoc.reservasem.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import cl.duoc.reservasem.model.FabricaRoles
import cl.duoc.reservasem.model.Validadores
import cl.duoc.reservasem.ui.components.CampoTextoTactico
import cl.duoc.reservasem.ui.components.EncabezadoSeccionTactico
import cl.duoc.reservasem.ui.components.ImagenInteligente
import cl.duoc.reservasem.ui.components.ScaffoldSecundario
import cl.duoc.reservasem.ui.components.TarjetaCredencialTemporalRecinto
import cl.duoc.reservasem.ui.theme.BadgeAprobadaCamuflaje
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.viewmodel.AppViewModel
import cl.duoc.reservasem.viewmodel.CadeteViewModel

@Composable
fun PerfilScreen(
    appViewModel: AppViewModel,
    cadeteViewModel: CadeteViewModel,
    onIrAPreferencias: () -> Unit,
    onIrAConfiguracion: () -> Unit = {},
    onCerrarSesion: () -> Unit,
    onVolver: () -> Unit
) {
    val sesion by appViewModel.sesionState.collectAsState()
    val perfilRol = remember(sesion.rol) { FabricaRoles.obtenerPerfil(sesion.rol) }
    val esAdmin = perfilRol.codigoRol == "ADMIN"
    val fotoUri by appViewModel.fotoPerfilUri.collectAsState()
    val reservas by cadeteViewModel.todasLasReservas.collectAsState()

    val actualizandoPerfil by appViewModel.actualizandoPerfil.collectAsState()
    val mensajePerfil by appViewModel.mensajePerfil.collectAsState()
    val errorPerfil by appViewModel.errorPerfil.collectAsState()

    var modoEdicion by remember { mutableStateOf(false) }
    var nombreEdit by remember(sesion.nombre) { mutableStateOf(sesion.nombre) }
    var estamentoEdit by remember(sesion.tipoSolicitante) { mutableStateOf(sesion.tipoSolicitante) }
    var nuevaClaveEdit by remember { mutableStateOf("") }

    val misReservas = reservas.filter {
        sesion.correo.isBlank() || it.correoUsuario.equals(sesion.correo, ignoreCase = true)
    }
    val reservaConPaseActivo = misReservas.firstOrNull { it.estado == "APROBADA" }
        ?: misReservas.firstOrNull { it.estado == "PENDIENTE" }

    ScaffoldSecundario(
        titulo = "Perfil Institucional y Credencial",
        subtitulo = "${perfilRol.nombreVisible} • Edición y Seguridad",
        onVolver = onVolver
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Componente Circular de Cámara Nativa y Galería (Recurso Nativo)
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.2.dp, MilitaryGoldGalon),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "FOTOGRAFÍA TÁCTICA DE IDENTIDAD",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MilitaryGoldGalon
                    )
                    Text(
                        text = "Capture su credencial militar con la cámara o seleccione desde galería",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    ImagenInteligente(
                        fotoUri = fotoUri,
                        onFotoCambiada = appViewModel::onFotoPerfilChange
                    )

                    if (fotoUri != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.8.dp, MilitaryGoldGalon)
                        ) {
                            Text(
                                text = "✔ Fotografía táctica actualizada y persistida en DataStore",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MilitaryGoldGalon,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 2. Credencial Temporal de Ingreso a Recintos Deportivos (solo Oficial Admin)
            if (esAdmin && reservaConPaseActivo != null) {
                EncabezadoSeccionTactico(
                    titulo = "Credencial Temporal para Ingreso a Recintos",
                    subtitulo = "Pase activo vinculado a su próxima reserva deportiva"
                )
                TarjetaCredencialTemporalRecinto(reserva = reservaConPaseActivo)
            }

            // 3. Datos de la Cuenta Institucional Activa + Modificación de Perfil
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.7f)),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Badge,
                                contentDescription = null,
                                tint = MilitaryGoldGalon
                            )
                            Text(
                                text = sesion.nombre.ifBlank { "Usuario Escuela Militar" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        TextButton(
                            onClick = {
                                modoEdicion = !modoEdicion
                                appViewModel.limpiarMensajesPerfil()
                                if (modoEdicion) {
                                    nombreEdit = sesion.nombre
                                    estamentoEdit = sesion.tipoSolicitante
                                    nuevaClaveEdit = ""
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = MilitaryGoldGalon,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (modoEdicion) "CANCELAR" else "EDITAR",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MilitaryGoldGalon
                            )
                        }
                    }

                    HorizontalDivider(color = MilitaryGoldGalon.copy(alpha = 0.3f))
                    Text(
                        text = "Correo Institucional: ${sesion.correo.ifBlank { "cadete@escuelamilitar.cl" }}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Rol: ${perfilRol.nombreVisible} (${perfilRol.codigoRol}) • Estamento: ${sesion.tipoSolicitante}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Solicitudes de Reserva Registradas: ${misReservas.size}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MilitaryGoldGalon
                    )

                    AnimatedVisibility(visible = modoEdicion) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            HorizontalDivider(color = MilitaryGoldGalon.copy(alpha = 0.3f))
                            Text(
                                text = "MODIFICAR DATOS DE PERFIL",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MilitaryGoldGalon
                            )
                            CampoTextoTactico(
                                valor = nombreEdit,
                                onValorChange = {
                                    nombreEdit = it
                                    appViewModel.limpiarMensajesPerfil()
                                },
                                etiqueta = "Nombre completo / Grado",
                                icono = Icons.Default.Badge,
                                errorMensaje = Validadores.validarNombre(nombreEdit),
                                textoAyudaValido = "Nombre válido"
                            )
                            CampoTextoTactico(
                                valor = estamentoEdit,
                                onValorChange = {
                                    estamentoEdit = it
                                    appViewModel.limpiarMensajesPerfil()
                                },
                                etiqueta = "Estamento / Unidad / Institución",
                                icono = Icons.Default.AccountBalance,
                                errorMensaje = Validadores.validarEntidadInstitucion(estamentoEdit),
                                textoAyudaValido = "Estamento válido"
                            )
                            CampoTextoTactico(
                                valor = nuevaClaveEdit,
                                onValorChange = {
                                    nuevaClaveEdit = it
                                    appViewModel.limpiarMensajesPerfil()
                                },
                                etiqueta = "Nueva contraseña (opcional)",
                                icono = Icons.Default.Lock,
                                errorMensaje = if (nuevaClaveEdit.isNotBlank()) Validadores.validarClave(nuevaClaveEdit) else null,
                                textoAyudaValido = "Nueva contraseña válida",
                                visualTransformation = PasswordVisualTransformation()
                            )
                            Button(
                                onClick = {
                                    appViewModel.actualizarPerfilUsuario(
                                        nuevoNombre = nombreEdit,
                                        nuevoTipoSolicitante = estamentoEdit,
                                        nuevaContrasena = nuevaClaveEdit
                                    )
                                },
                                enabled = !actualizandoPerfil,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (actualizandoPerfil) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("GUARDAR CAMBIOS DE PERFIL", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = mensajePerfil != null) {
                        Surface(
                            color = BadgeAprobadaCamuflaje.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, VibrantMilitaryGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VibrantMilitaryGreen)
                                Text(
                                    text = mensajePerfil ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = errorPerfil != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorPerfil ?: "",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }

            // 4. Privilegios del Rol Activo (POO: Polimorfismo PerfilRolUsuario)
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.55f)),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = MilitaryGoldGalon)
                        Text(
                            text = "PRIVILEGIOS DEL ROL (${perfilRol.nombreVisible.uppercase()})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MilitaryGoldGalon
                        )
                    }
                    perfilRol.permisosResumen().forEach { permiso ->
                        Text(
                            text = "• $permiso",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 5. Accesos a Preferencias y Configuración de Modo Mantención (DataStore + Animaciones)
            OutlinedButton(
                onClick = onIrAConfiguracion,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.2.dp, MilitaryGoldGalon),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = MilitaryGoldGalon,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (esAdmin) "PANEL DE MANDO Y MODO MANTENCIÓN (DATASTORE)" else "CONFIGURACIÓN, REGLAMENTO Y AYUDA",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            OutlinedButton(
                onClick = onIrAPreferencias,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MilitaryGoldGalon.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = MilitaryGoldGalon,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "PREFERENCIAS VISUALES (MODO OSCURO)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Button(
                onClick = onCerrarSesion,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CERRAR SESIÓN INSTITUCIONAL",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
