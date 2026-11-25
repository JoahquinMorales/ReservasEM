package cl.duoc.reservasem.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.reservasem.navigation.Rutas
import cl.duoc.reservasem.ui.theme.BadgeAprobadaCamuflaje
import cl.duoc.reservasem.ui.theme.BadgeRechazadaOxido
import cl.duoc.reservasem.ui.theme.MilitaryGoldGalon
import cl.duoc.reservasem.ui.theme.VibrantMilitaryGreen
import cl.duoc.reservasem.ui.theme.tacticalCommandBackgroundBrush
import kotlinx.coroutines.launch

data class ItemNavegacionInferior(
    val ruta: String,
    val etiqueta: String,
    val icono: ImageVector
)

data class ContextoNavegacionGlobal(
    val rutaActual: String = "",
    val esAdmin: Boolean = false,
    val nombreUsuario: String = "Usuario Institucional",
    val notificacionesNoLeidas: Int = 0,
    val onNavegar: (String) -> Unit = {},
    val onCerrarSesion: (() -> Unit)? = null
)

val LocalNavegacionGlobal = staticCompositionLocalOf { ContextoNavegacionGlobal() }

private fun obtenerItemsBarraInferior(esAdmin: Boolean): List<ItemNavegacionInferior> {
    return if (esAdmin) {
        listOf(
            ItemNavegacionInferior(Rutas.HOME_ADMIN, "Mando", Icons.Default.Shield),
            ItemNavegacionInferior(Rutas.SOLICITUDES_ADMIN, "Solicitudes", Icons.Default.Assignment),
            ItemNavegacionInferior(Rutas.ESCANER_QR, "Guardia QR", Icons.Default.QrCodeScanner),
            ItemNavegacionInferior(Rutas.INSTALACIONES_ADMIN, "Recintos", Icons.Default.Build),
            ItemNavegacionInferior(Rutas.REPORTES, "Reportes", Icons.Default.BarChart)
        )
    } else {
        listOf(
            ItemNavegacionInferior(Rutas.HOME_CADETE, "Inicio", Icons.Default.Home),
            ItemNavegacionInferior(Rutas.CALENDARIO, "Horarios", Icons.Default.CalendarMonth),
            ItemNavegacionInferior(Rutas.MIS_RESERVAS, "Reservas", Icons.Default.QrCode2),
            ItemNavegacionInferior(Rutas.EVENTOS, "Torneos", Icons.Default.EmojiEvents),
            ItemNavegacionInferior(Rutas.PERFIL, "Perfil", Icons.Default.Person)
        )
    }
}

private fun obtenerItemsMenuLateral(esAdmin: Boolean): List<ItemNavegacionInferior> {
    return if (esAdmin) {
        listOf(
            ItemNavegacionInferior(Rutas.HOME_ADMIN, "Puesto de Mando Principal", Icons.Default.Shield),
            ItemNavegacionInferior(Rutas.ESCANER_QR, "Escáner QR • Control Guardia", Icons.Default.QrCodeScanner),
            ItemNavegacionInferior(Rutas.CHATBOT, "Asistente IA • Mando Admin", Icons.Default.SmartToy),
            ItemNavegacionInferior(Rutas.SOLICITUDES_ADMIN, "Gestión de Solicitudes", Icons.Default.Assignment),
            ItemNavegacionInferior(Rutas.USUARIOS_ADMIN, "Confirmar Nuevos Usuarios", Icons.Default.HowToReg),
            ItemNavegacionInferior(Rutas.INSTALACIONES_ADMIN, "Control y Mantención Recintos", Icons.Default.Build),
            ItemNavegacionInferior(Rutas.EVENTOS, "Torneos y Fixture EM", Icons.Default.EmojiEvents),
            ItemNavegacionInferior(Rutas.REPORTES, "Reportes Gráficos y PDF/CSV", Icons.Default.BarChart),
            ItemNavegacionInferior(Rutas.PERFIL, "Perfil Oficial", Icons.Default.Badge),
            ItemNavegacionInferior(Rutas.CONFIGURACION, "Configuración", Icons.Default.Settings)
        )
    } else {
        // Menú de usuario mucho más limpio y directo
        listOf(
            ItemNavegacionInferior(Rutas.HOME_CADETE, "Inicio y Recintos", Icons.Default.Home),
            ItemNavegacionInferior(Rutas.NUEVA_RESERVA, "Nueva Reserva", Icons.Default.AddCircleOutline),
            ItemNavegacionInferior(Rutas.MIS_RESERVAS, "Mis Reservas y Pase QR", Icons.Default.QrCode2),
            ItemNavegacionInferior(Rutas.CALENDARIO, "Horarios y Lista de Espera", Icons.Default.CalendarMonth),
            ItemNavegacionInferior(Rutas.EVENTOS, "Torneos y Equipos", Icons.Default.EmojiEvents),
            ItemNavegacionInferior(Rutas.CHATBOT, "Asistente de Reservas", Icons.Default.SmartToy),
            ItemNavegacionInferior(Rutas.NOTIFICACIONES, "Avisos y Recordatorios", Icons.Default.Notifications),
            ItemNavegacionInferior(Rutas.PERFIL, "Mi Perfil y Ajustes", Icons.Default.Person)
        )
    }
}

private fun esRutaSeleccionada(rutaActual: String, rutaItem: String): Boolean {
    if (rutaActual == rutaItem) return true
    return when (rutaItem) {
        Rutas.HOME_CADETE -> rutaActual.startsWith("ficha_cancha") ||
            rutaActual == Rutas.NUEVA_RESERVA ||
            rutaActual == Rutas.CONFIRMAR_RESERVA ||
            rutaActual == Rutas.RESULTADOS_BUSQUEDA ||
            rutaActual == Rutas.INSTALACIONES_USUARIO
        Rutas.MIS_RESERVAS -> rutaActual.startsWith("detalle_reserva") ||
            rutaActual.startsWith("reprogramar_reserva")
        Rutas.EVENTOS -> rutaActual.startsWith("detalle_evento") ||
            rutaActual == Rutas.CREAR_EVENTO ||
            rutaActual == Rutas.CREAR_EQUIPO
        Rutas.INSTALACIONES_ADMIN -> rutaActual.startsWith("editar_cancha")
        Rutas.USUARIOS_ADMIN -> rutaActual.startsWith("detalle_usuario")
        Rutas.PERFIL -> rutaActual == Rutas.PREFERENCIAS ||
            rutaActual == Rutas.CONFIGURACION ||
            rutaActual == Rutas.POLITICAS ||
            rutaActual == Rutas.AYUDA
        else -> false
    }
}

@Composable
fun BarraNavegacionInferiorTactica(
    rutaActual: String,
    esAdmin: Boolean,
    onNavegar: (String) -> Unit
) {
    val itemsNav = obtenerItemsBarraInferior(esAdmin)

    Column {
        HorizontalDivider(
            thickness = 0.8.dp,
            color = MilitaryGoldGalon.copy(alpha = 0.4f)
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
            tonalElevation = 6.dp
        ) {
            itemsNav.forEach { item ->
                val seleccionado = esRutaSeleccionada(rutaActual, item.ruta)
                NavigationBarItem(
                    selected = seleccionado,
                    onClick = {
                        if (rutaActual != item.ruta) {
                            onNavegar(item.ruta)
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = item.icono,
                            contentDescription = item.etiqueta,
                            modifier = Modifier.size(if (seleccionado) 22.dp else 20.dp)
                        )
                    },
                    label = {
                        TextoAjustable(
                            text = item.etiqueta,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (seleccionado) FontWeight.ExtraBold else FontWeight.Medium,
                            minFontSize = 8.sp
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MilitaryGoldGalon,
                        selectedTextColor = MilitaryGoldGalon,
                        indicatorColor = MilitaryGoldGalon.copy(alpha = 0.18f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

@Composable
private fun IconoCampanaConBadge(
    noLeidas: Int,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick) {
        BadgedBox(
            badge = {
                if (noLeidas > 0) {
                    Badge(containerColor = BadgeRechazadaOxido, contentColor = Color.White) {
                        Text(if (noLeidas > 9) "9+" else noLeidas.toString())
                    }
                }
            }
        ) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = "Notificaciones",
                tint = MilitaryGoldGalon
            )
        }
    }
}

@Composable
private fun ContenidoMenuLateralTactico(
    esAdmin: Boolean,
    subtitulo: String?,
    rutaActual: String,
    onSeleccionarRuta: (String) -> Unit,
    onCerrarSesion: (() -> Unit)?
) {
    val itemsMenuLateral = obtenerItemsMenuLateral(esAdmin)

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
        modifier = Modifier.width(295.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                MilitaryGoldGalon.copy(alpha = 0.20f),
                                BadgeAprobadaCamuflaje.copy(alpha = 0.12f)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = MilitaryGoldGalon.copy(alpha = 0.22f),
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, MilitaryGoldGalon),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (esAdmin) Icons.Default.AdminPanelSettings else Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = MilitaryGoldGalon,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "RESERVAS EM",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MilitaryGoldGalon
                            )
                            TextoAjustable(
                                text = subtitulo ?: "Usuario Institucional",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                minFontSize = 10.sp
                            )
                        }
                    }

                    Surface(
                        color = if (esAdmin) MilitaryGoldGalon.copy(alpha = 0.2f) else VibrantMilitaryGreen.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.8.dp, MilitaryGoldGalon)
                    ) {
                        Text(
                            text = if (esAdmin) "OFICIAL ADMINISTRADOR" else "SOLICITANTE DEPORTIVO",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MilitaryGoldGalon,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = MilitaryGoldGalon.copy(alpha = 0.45f))
            Spacer(modifier = Modifier.height(6.dp))

            itemsMenuLateral.forEach { item ->
                val seleccionado = rutaActual == item.ruta
                NavigationDrawerItem(
                    label = {
                        TextoAjustable(
                            text = item.etiqueta,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                            minFontSize = 11.sp
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = item.icono,
                            contentDescription = item.etiqueta,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    selected = seleccionado,
                    onClick = { onSeleccionarRuta(item.ruta) },
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = MilitaryGoldGalon.copy(alpha = 0.18f),
                        selectedIconColor = MilitaryGoldGalon,
                        selectedTextColor = MilitaryGoldGalon,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))
            HorizontalDivider(
                thickness = 0.8.dp,
                color = MilitaryGoldGalon.copy(alpha = 0.3f),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            if (onCerrarSesion != null) {
                OutlinedButton(
                    onClick = onCerrarSesion,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BadgeRechazadaOxido),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BadgeRechazadaOxido),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ExitToApp,
                        contentDescription = "Cerrar Sesión",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Cerrar Sesión",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    titulo: String,
    subtitulo: String? = null,
    rutaActual: String,
    esAdmin: Boolean,
    onNavegar: (String) -> Unit,
    onCerrarSesion: (() -> Unit)? = null,
    accionesExtra: @Composable RowScope.() -> Unit = {},
    floatingActionButton: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    val navGlobal = LocalNavegacionGlobal.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val commandGradient = tacticalCommandBackgroundBrush()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ContenidoMenuLateralTactico(
                esAdmin = esAdmin,
                subtitulo = subtitulo,
                rutaActual = rutaActual,
                onSeleccionarRuta = { destino ->
                    scope.launch { drawerState.close() }
                    if (rutaActual != destino) {
                        onNavegar(destino)
                    }
                },
                onCerrarSesion = if (onCerrarSesion != null) {
                    {
                        scope.launch { drawerState.close() }
                        onCerrarSesion()
                    }
                } else null
            )
        }
    ) {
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
                            navigationIcon = {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "Abrir menú",
                                        tint = MilitaryGoldGalon
                                    )
                                }
                            },
                            title = {
                                Column {
                                    TextoAjustable(
                                        text = if (esAdmin) titulo.uppercase() else titulo,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        minFontSize = 12.sp
                                    )
                                    if (!subtitulo.isNullOrBlank()) {
                                        TextoAjustable(
                                            text = subtitulo,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MilitaryGoldGalon,
                                            minFontSize = 9.sp
                                        )
                                    }
                                }
                            },
                            actions = {
                                accionesExtra()
                                IconoCampanaConBadge(
                                    noLeidas = navGlobal.notificacionesNoLeidas,
                                    onClick = { onNavegar(Rutas.NOTIFICACIONES) }
                                )
                                if (esAdmin) {
                                    IconButton(onClick = { onNavegar(Rutas.CONFIGURACION) }) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = "Configuración",
                                            tint = MilitaryGoldGalon
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        HorizontalDivider(
                            thickness = 0.8.dp,
                            color = MilitaryGoldGalon.copy(alpha = 0.45f)
                        )
                    }
                },
                bottomBar = {
                    BarraNavegacionInferiorTactica(
                        rutaActual = rutaActual,
                        esAdmin = esAdmin,
                        onNavegar = onNavegar
                    )
                },
                floatingActionButton = {
                    if (floatingActionButton != null) {
                        floatingActionButton()
                    } else {
                        ExtendedFloatingActionButton(
                            onClick = { onNavegar(Rutas.CHATBOT) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.SmartToy,
                                    contentDescription = "Asistente",
                                    tint = MilitaryGoldGalon
                                )
                            },
                            text = {
                                Text(
                                    text = if (esAdmin) "Asistente" else "Ayuda IA",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            },
                            containerColor = BadgeAprobadaCamuflaje,
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                },
                content = content
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScaffoldSecundario(
    titulo: String,
    subtitulo: String? = null,
    onVolver: () -> Unit,
    accionesExtra: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val navGlobal = LocalNavegacionGlobal.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val commandGradient = tacticalCommandBackgroundBrush()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ContenidoMenuLateralTactico(
                esAdmin = navGlobal.esAdmin,
                subtitulo = navGlobal.nombreUsuario,
                rutaActual = navGlobal.rutaActual,
                onSeleccionarRuta = { destino ->
                    scope.launch { drawerState.close() }
                    navGlobal.onNavegar(destino)
                },
                onCerrarSesion = navGlobal.onCerrarSesion?.let { cerrar ->
                    {
                        scope.launch { drawerState.close() }
                        cerrar()
                    }
                }
            )
        }
    ) {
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
                                Column {
                                    TextoAjustable(
                                        text = if (navGlobal.esAdmin) titulo.uppercase() else titulo,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        minFontSize = 12.sp
                                    )
                                    if (!subtitulo.isNullOrBlank()) {
                                        TextoAjustable(
                                            text = subtitulo,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MilitaryGoldGalon,
                                            minFontSize = 9.sp
                                        )
                                    }
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = onVolver) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowBack,
                                        contentDescription = "Volver",
                                        tint = MilitaryGoldGalon
                                    )
                                }
                            },
                            actions = {
                                accionesExtra()
                                if (navGlobal.rutaActual != Rutas.CHATBOT) {
                                    IconButton(onClick = { navGlobal.onNavegar(Rutas.CHATBOT) }) {
                                        Icon(
                                            imageVector = Icons.Default.SmartToy,
                                            contentDescription = "Asistente",
                                            tint = MilitaryGoldGalon
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        HorizontalDivider(
                            thickness = 0.8.dp,
                            color = MilitaryGoldGalon.copy(alpha = 0.45f)
                        )
                    }
                },
                bottomBar = {
                    BarraNavegacionInferiorTactica(
                        rutaActual = navGlobal.rutaActual,
                        esAdmin = navGlobal.esAdmin,
                        onNavegar = navGlobal.onNavegar
                    )
                },
                content = content
            )
        }
    }
}
