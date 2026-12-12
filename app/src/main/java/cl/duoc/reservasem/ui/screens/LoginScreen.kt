package cl.duoc.reservasem.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.ui.components.CampoTextoTactico
import cl.duoc.reservasem.ui.components.TextoAjustable
import cl.duoc.reservasem.ui.theme.BadgeAprobadaCamuflaje
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.ui.theme.tacticalCommandBackgroundBrush
import cl.duoc.reservasem.utils.BiometriaHelper
import cl.duoc.reservasem.viewmodel.LoginViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    modoOscuro: Boolean,
    onCambiarModoOscuro: (Boolean) -> Unit,
    onLoginExitoso: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val grupoActual = remember(uiState.grupoInstitucionId) {
        Horarios.obtenerGrupoPorId(uiState.grupoInstitucionId)
    }

    LaunchedEffect(uiState.loginExitoso) {
        if (uiState.loginExitoso) {
            onLoginExitoso()
        }
    }

    val commandGradient = tacticalCommandBackgroundBrush()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush = commandGradient)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = MilitaryGoldGalon,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column {
                                    TextoAjustable(
                                        text = "ESCUELA MILITAR • DEPORTES",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        minFontSize = 11.sp
                                    )
                                    TextoAjustable(
                                        text = "Centro de Mando de Recintos Deportivos",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MilitaryGoldGalon,
                                        minFontSize = 8.sp
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(onClick = { onCambiarModoOscuro(!modoOscuro) }) {
                                Icon(
                                    imageVector = if (modoOscuro) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = "Alternar Tema",
                                    tint = MilitaryGoldGalon
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                        )
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MilitaryGoldGalon.copy(alpha = 0.55f)
                    )
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val cardShape = RoundedCornerShape(10.dp)

                // 1. Selección de Perfil de Acceso
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 4.dp,
                            shape = cardShape,
                            ambientColor = MilitaryGoldGalon.copy(alpha = 0.25f)
                        )
                        .animateContentSize(),
                    shape = cardShape,
                    border = BorderStroke(1.1.dp, MilitaryGoldGalon.copy(alpha = 0.7f)),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "1. SELECCIONE PERFIL DE ACCESO (4 ROLES)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MilitaryGoldGalon
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val perfilRolActual = remember(uiState.rolSeleccionado) {
                            cl.duoc.reservasem.model.FabricaRoles.obtenerPerfil(uiState.rolSeleccionado)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = uiState.rolSeleccionado == "CADETE" || uiState.rolSeleccionado == "USUARIO",
                                onClick = { viewModel.seleccionarRol("CADETE") },
                                label = {
                                    TextoAjustable(
                                        text = "Cadete EM",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        minFontSize = 9.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = uiState.rolSeleccionado == "INSTRUCTOR",
                                onClick = { viewModel.seleccionarRol("INSTRUCTOR") },
                                label = {
                                    TextoAjustable(
                                        text = "Instructor",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        minFontSize = 9.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.MilitaryTech, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = uiState.rolSeleccionado == "EXTERNO",
                                onClick = { viewModel.seleccionarRol("EXTERNO") },
                                label = {
                                    TextoAjustable(
                                        text = "Convenio Ext.",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        minFontSize = 9.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Apartment, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = uiState.rolSeleccionado == "ADMIN",
                                onClick = { viewModel.seleccionarRol("ADMIN") },
                                label = {
                                    TextoAjustable(
                                        text = "Oficial Admin",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        minFontSize = 9.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.8.dp, MilitaryGoldGalon.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when (perfilRolActual.codigoRol) {
                                            "ADMIN" -> "Demo Admin: admin@escuelamilitar.cl (admin_2026)"
                                            "INSTRUCTOR" -> "Demo Instructor: profesor.atletismo@escuelamilitar.cl (profe_1234)"
                                            "EXTERNO" -> "Demo Externo: deportes.colegio@alcazar.cl (colegio_2026)"
                                            else -> "Demo Cadete: cadete@escuelamilitar.cl (cadete_1234)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = perfilRolActual.descripcionPrivilegios,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        viewModel.autocompletarCredencialesPorRol(perfilRolActual.codigoRol)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.heightIn(min = 32.dp)
                                ) {
                                    Text(
                                        text = "CARGAR",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MilitaryGoldGalon
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Selector Iniciar Sesión vs Crear Cuenta
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.alternarModoRegistro(false) },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (!uiState.modoRegistro) MilitaryGoldGalon else MilitaryGoldGalon.copy(alpha = 0.35f)
                        ),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!uiState.modoRegistro) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            contentColor = if (!uiState.modoRegistro) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        TextoAjustable(
                            text = "INICIAR SESIÓN",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            minFontSize = 10.sp
                        )
                    }
                    Button(
                        onClick = { viewModel.alternarModoRegistro(true) },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (uiState.modoRegistro) MilitaryGoldGalon else MilitaryGoldGalon.copy(alpha = 0.35f)
                        ),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.modoRegistro) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            contentColor = if (uiState.modoRegistro) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        TextoAjustable(
                            text = "CREAR CUENTA",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            minFontSize = 10.sp
                        )
                    }
                }

                // 4. Formulario de Ingreso / Registro con separación de tipos de institución
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 5.dp,
                            shape = cardShape,
                            ambientColor = MilitaryGoldGalon.copy(alpha = 0.25f)
                        )
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                    shape = cardShape,
                    border = BorderStroke(1.2.dp, MilitaryGoldGalon.copy(alpha = 0.75f)),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (uiState.modoRegistro) {
                                "2. REGISTRO DE CUENTA • ${grupoActual.tituloGrupo.uppercase()}"
                            } else {
                                "2. INGRESO CON CREDENCIALES (${if (uiState.rolSeleccionado == "ADMIN") "OFICIAL ADMIN" else "CADETE / INSTITUCIÓN"})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MilitaryGoldGalon
                        )

                        AnimatedVisibility(visible = uiState.modoRegistro) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "TIPO DE INSTITUCIÓN / CONVENIO SOLICITANTE",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MilitaryGoldGalon
                                    )
                                    Text(
                                        text = "Seleccione el sector institucional al que pertenece:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = uiState.grupoInstitucionId == "MILITAR_EM",
                                            onClick = { viewModel.onGrupoInstitucionChange("MILITAR_EM") },
                                            label = {
                                                TextoAjustable(
                                                    text = "Escuela Militar",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    minFontSize = 9.sp
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(15.dp))
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.weight(1f)
                                        )

                                        FilterChip(
                                            selected = uiState.grupoInstitucionId == "COLEGIO_EDUCACION",
                                            onClick = { viewModel.onGrupoInstitucionChange("COLEGIO_EDUCACION") },
                                            label = {
                                                TextoAjustable(
                                                    text = "Colegio / Univ.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    minFontSize = 9.sp
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(15.dp))
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = uiState.grupoInstitucionId == "BENEFICENCIA_FUNDACION",
                                            onClick = { viewModel.onGrupoInstitucionChange("BENEFICENCIA_FUNDACION") },
                                            label = {
                                                TextoAjustable(
                                                    text = "Beneficencia",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    minFontSize = 9.sp
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(15.dp))
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.weight(1f)
                                        )

                                        FilterChip(
                                            selected = uiState.grupoInstitucionId == "FEDERACION_EXTERNA",
                                            onClick = { viewModel.onGrupoInstitucionChange("FEDERACION_EXTERNA") },
                                            label = {
                                                TextoAjustable(
                                                    text = "Federación / Club",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    minFontSize = 9.sp
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(15.dp))
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Surface(
                                        color = MilitaryGoldGalon.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(0.8.dp, MilitaryGoldGalon.copy(alpha = 0.55f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                            Text(
                                                text = "Sector activo: ${grupoActual.tituloGrupo}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MilitaryGoldGalon
                                            )
                                            Text(
                                                text = grupoActual.descripcion,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                CampoTextoTactico(
                                    valor = uiState.nombreEntidadInstitucion,
                                    onValorChange = viewModel::onNombreEntidadChange,
                                    etiqueta = when (uiState.grupoInstitucionId) {
                                        "COLEGIO_EDUCACION" -> "Nombre del Colegio, Liceo o Universidad"
                                        "BENEFICENCIA_FUNDACION" -> "Nombre de la Fundación o Institución de Beneficencia"
                                        "FEDERACION_EXTERNA" -> "Nombre de la Federación, Club o Municipalidad"
                                        else -> "Compañía, Unidad o Rama de la Escuela Militar"
                                    },
                                    icono = Icons.Default.AccountBalance,
                                    errorMensaje = uiState.errores.entidadError,
                                    textoAyudaValido = "Entidad / Institución registrada correctamente"
                                )

                                CampoTextoTactico(
                                    valor = uiState.nombreRegistro,
                                    onValorChange = viewModel::onNombreRegistroChange,
                                    etiqueta = "Grado y Nombre del Responsable / Solicitante",
                                    icono = Icons.Default.Badge,
                                    errorMensaje = uiState.errores.nombreError,
                                    textoAyudaValido = "Responsable verificado"
                                )
                            }
                        }

                        CampoTextoTactico(
                            valor = uiState.correo,
                            onValorChange = viewModel::onCorreoChange,
                            etiqueta = "Correo electrónico institucional o de convenio",
                            icono = Icons.Default.Email,
                            errorMensaje = uiState.errores.correoError,
                            textoAyudaValido = "Formato de correo institucional válido"
                        )

                        CampoTextoTactico(
                            valor = uiState.clave,
                            onValorChange = viewModel::onClaveChange,
                            etiqueta = "Contraseña (mín. 5 caracteres + número o símbolo)",
                            icono = Icons.Default.Lock,
                            errorMensaje = uiState.errores.claveError,
                            textoAyudaValido = "Contraseña cumple requisitos de seguridad",
                            visualTransformation = PasswordVisualTransformation()
                        )

                        if (!uiState.modoRegistro) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { viewModel.abrirDialogoRecuperar() },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LockReset,
                                        contentDescription = null,
                                        tint = MilitaryGoldGalon,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "¿Olvidaste tu contraseña? Recupérala aquí",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MilitaryGoldGalon
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = uiState.mensajeExito != null) {
                            Surface(
                                color = BadgeAprobadaCamuflaje.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, VibrantMilitaryGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = VibrantMilitaryGreen
                                    )
                                    Text(
                                        text = uiState.mensajeExito ?: "",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = uiState.errores.generalError != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = uiState.errores.generalError ?: "",
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (uiState.sugerirCrearCuenta && !uiState.modoRegistro) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedButton(
                                            onClick = { viewModel.alternarModoRegistro(true) },
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Crear cuenta nueva en este sector institucional",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (uiState.modoRegistro) {
                                    viewModel.registrarNuevoUsuario()
                                } else {
                                    viewModel.iniciarSesion()
                                }
                            },
                            enabled = !uiState.cargando,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.2.dp, MilitaryGoldGalon),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                        ) {
                            if (uiState.cargando) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                TextoAjustable(
                                    text = if (uiState.modoRegistro) "REGISTRAR CUENTA EN SECTOR" else "INGRESAR AL SISTEMA",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    minFontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                if (!uiState.modoRegistro) {
                    OutlinedButton(
                        onClick = {
                            val activity = BiometriaHelper.run { context.findFragmentActivity() }
                            viewModel.iniciarSesionConBiometria(context, activity)
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.2.dp, MilitaryGoldGalon),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = "Biometría",
                            modifier = Modifier.size(20.dp),
                            tint = MilitaryGoldGalon
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextoAjustable(
                            text = "INGRESAR CON HUELLA / BIOMETRÍA",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            minFontSize = 11.sp
                        )
                    }
                }
            }
        }

        if (uiState.mostrarDialogoRecuperar) {
            AlertDialog(
                onDismissRequest = { viewModel.cerrarDialogoRecuperar() },
                shape = RoundedCornerShape(12.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Default.LockReset,
                        contentDescription = null,
                        tint = MilitaryGoldGalon
                    )
                },
                title = {
                    Text(
                        text = "Recuperar Contraseña",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Ingrese su correo registrado y defina una nueva contraseña segura. El cambio se sincroniza con el servidor central.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        CampoTextoTactico(
                            valor = uiState.correoRecuperacion,
                            onValorChange = viewModel::onCorreoRecuperacionChange,
                            etiqueta = "Correo institucional registrado",
                            icono = Icons.Default.Email,
                            errorMensaje = if (uiState.correoRecuperacion.isNotBlank()) {
                                cl.duoc.reservasem.model.Validadores.validarCorreo(uiState.correoRecuperacion)
                            } else null,
                            textoAyudaValido = "Formato de correo válido"
                        )
                        CampoTextoTactico(
                            valor = uiState.nuevaClaveRecuperacion,
                            onValorChange = viewModel::onNuevaClaveRecuperacionChange,
                            etiqueta = "Nueva contraseña (mín. 5 + número/símbolo)",
                            icono = Icons.Default.Lock,
                            errorMensaje = if (uiState.nuevaClaveRecuperacion.isNotBlank()) {
                                cl.duoc.reservasem.model.Validadores.validarClave(uiState.nuevaClaveRecuperacion)
                            } else null,
                            textoAyudaValido = "Contraseña segura",
                            visualTransformation = PasswordVisualTransformation()
                        )
                        CampoTextoTactico(
                            valor = uiState.confirmarClaveRecuperacion,
                            onValorChange = viewModel::onConfirmarClaveRecuperacionChange,
                            etiqueta = "Confirmar nueva contraseña",
                            icono = Icons.Default.VerifiedUser,
                            errorMensaje = if (uiState.confirmarClaveRecuperacion.isNotBlank() &&
                                uiState.confirmarClaveRecuperacion != uiState.nuevaClaveRecuperacion
                            ) "Las contraseñas no coinciden" else null,
                            textoAyudaValido = "Coincide con la nueva contraseña",
                            visualTransformation = PasswordVisualTransformation()
                        )
                        AnimatedVisibility(visible = uiState.errorRecuperacion != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = uiState.errorRecuperacion ?: "",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.ejecutarRecuperacionContrasena() },
                        enabled = !uiState.recuperandoClave,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        if (uiState.recuperandoClave) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("Restablecer", fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.cerrarDialogoRecuperar() }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}
