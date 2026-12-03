package com.example.gazosmart

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gazosmart.data.sensors.SensoresDispositivoHelper
import com.example.gazosmart.screens.*
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class OpcionMenuDrawer(
    val titulo: String,
    val destino: Pantalla,
    val icono: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GazoSmartApp() {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var pantallaActual by remember { mutableStateOf<Pantalla>(Pantalla.Inicio) }

    val version = GasolineraRepository.versionEstado
    val totalGasolineras = GasolineraRepository.cantidadGasolineras
    val totalEvaluaciones = GasolineraRepository.cantidadEvaluaciones
    val totalReportes = GasolineraRepository.cantidadReportes

    val mostrarSnackbar: (String) -> Unit = { mensaje ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = mensaje,
                duration = SnackbarDuration.Short
            )
        }
    }

    val context = LocalContext.current
    val luxActual = SensoresDispositivoHelper.recordarLuxAmbiental(context).value

    val opcionesMenu = listOf(
        OpcionMenuDrawer("Inicio", Pantalla.Inicio, Icons.Default.Home),
        OpcionMenuDrawer("Mapa y Distancias", Pantalla.Mapa(null), Icons.Default.LocationOn),
        OpcionMenuDrawer("Catálogo de Gasolineras", Pantalla.Catalogo, Icons.Default.Place),
        OpcionMenuDrawer("Registrar Gasolinera", Pantalla.Formulario(null), Icons.Default.Add),
        OpcionMenuDrawer("Precios y Rankings", Pantalla.ComparadorRankings, Icons.Default.Search),
        OpcionMenuDrawer("Servicio y Evaluaciones", Pantalla.ServicioEvaluaciones, Icons.Default.Star),
        OpcionMenuDrawer("Saturación y Espera", Pantalla.SaturacionTiempos, Icons.Default.Warning),
        OpcionMenuDrawer("Calculadora y Desvíos", Pantalla.CalculadoraDesvios, Icons.Default.Settings),
        OpcionMenuDrawer("Recomendaciones", Pantalla.Recomendaciones, Icons.Default.Info)
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                        Text(
                            text = "ZitGas",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Comparador local de gasolineras",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    opcionesMenu.forEach { opcion ->
                        val seleccionado = when {
                            opcion.destino is Pantalla.Mapa && pantallaActual is Pantalla.Mapa -> true
                            opcion.destino is Pantalla.Formulario && pantallaActual is Pantalla.Formulario -> true
                            opcion.destino is Pantalla.Catalogo && pantallaActual is Pantalla.Detalle -> true
                            else -> pantallaActual == opcion.destino
                        }

                        NavigationDrawerItem(
                            icon = { Icon(opcion.icono, contentDescription = null) },
                            label = { Text(opcion.titulo) },
                            selected = seleccionado,
                            onClick = {
                                if (opcion.destino is Pantalla.Formulario &&
                                    GasolineraRepository.cantidadGasolineras >= GasolineraRepository.MAX_GASOLINERAS
                                ) {
                                    mostrarSnackbar("Capacidad agotada (30/30 estaciones). Elimine una estación primero.")
                                } else {
                                    pantallaActual = opcion.destino
                                }
                                coroutineScope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    val sistemaOscuro = isSystemInDarkTheme()
                    val modoOscuroActivo = GasolineraRepository.modoOscuro ?: sistemaOscuro

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Modo oscuro",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Switch(
                            checked = modoOscuroActivo,
                            onCheckedChange = {
                                GasolineraRepository.alternarModoOscuro(sistemaOscuro)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-oscuro (Sensor Luz)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (luxActual != null) "${luxActual.roundToInt()} lx (<25 lx activa oscuro)" else "Sin sensor de luz",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = GasolineraRepository.modoAutoSensorLuz,
                            enabled = luxActual != null,
                            onCheckedChange = { activo ->
                                GasolineraRepository.cambiarModoAutoSensorLuz(activo)
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Registros guardados ($version):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• Gasolineras: $totalGasolineras / ${GasolineraRepository.MAX_GASOLINERAS}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Evaluaciones: $totalEvaluaciones / ${GasolineraRepository.MAX_EVALUACIONES}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Reportes: $totalReportes / ${GasolineraRepository.MAX_REPORTES}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = pantallaActual.titulo,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Abrir menú de navegación")
                        }
                    },
                    actions = {
                        val sistemaOscuroBar = isSystemInDarkTheme()
                        val esOscuroBar = GasolineraRepository.modoOscuro ?: sistemaOscuroBar
                        TextButton(
                            onClick = {
                                GasolineraRepository.alternarModoOscuro(sistemaOscuroBar)
                            }
                        ) {
                            Text(if (esOscuroBar) "Claro" else "Oscuro")
                        }
                        IconButton(
                            onClick = {
                                GasolineraRepository.restaurarDatosSemilla()
                                mostrarSnackbar("Datos semilla restaurados.")
                            }
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Restaurar datos semilla")
                        }
                    }
                )
            },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState)
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (val destino = pantallaActual) {
                    is Pantalla.Inicio -> {
                        PantallaInicio(
                            onNavegar = { nuevaPantalla -> pantallaActual = nuevaPantalla },
                            onMostrarMensaje = mostrarSnackbar
                        )
                    }

                    is Pantalla.Catalogo -> {
                        PantallaCatalogo(
                            onVerDetalle = { id -> pantallaActual = Pantalla.Detalle(id) },
                            onAgregarNueva = { pantallaActual = Pantalla.Formulario(null) },
                            onEditarEstacion = { id -> pantallaActual = Pantalla.Formulario(id) },
                            onMostrarMensaje = mostrarSnackbar
                        )
                    }

                    is Pantalla.Detalle -> {
                        PantallaDetalleEstacion(
                            gasolineraId = destino.gasolineraId,
                            onVolverACatalogo = { pantallaActual = Pantalla.Catalogo },
                            onEditarEstacion = { id -> pantallaActual = Pantalla.Formulario(id) },
                            onIrAEvaluaciones = { pantallaActual = Pantalla.ServicioEvaluaciones },
                            onIrASaturacion = { pantallaActual = Pantalla.SaturacionTiempos },
                            onAbrirEnMapa = { id -> pantallaActual = Pantalla.Mapa(id) },
                            onMostrarMensaje = mostrarSnackbar
                        )
                    }

                    is Pantalla.Formulario -> {
                        PantallaFormularioEstacion(
                            gasolineraIdEditar = destino.gasolineraId,
                            onGuardadoExitoso = { idGuardado ->
                                pantallaActual = Pantalla.Detalle(idGuardado)
                            },
                            onCancelar = {
                                pantallaActual = if (destino.gasolineraId != null) {
                                    Pantalla.Detalle(destino.gasolineraId)
                                } else {
                                    Pantalla.Catalogo
                                }
                            },
                            onMostrarMensaje = mostrarSnackbar
                        )
                    }

                    is Pantalla.ComparadorRankings -> {
                        PantallaComparadorRankings(
                            onVerDetalle = { id -> pantallaActual = Pantalla.Detalle(id) }
                        )
                    }

                    is Pantalla.ServicioEvaluaciones -> {
                        PantallaServicioEvaluaciones(
                            onMostrarMensaje = mostrarSnackbar
                        )
                    }

                    is Pantalla.SaturacionTiempos -> {
                        PantallaSaturacionTiempos(
                            onMostrarMensaje = mostrarSnackbar
                        )
                    }

                    is Pantalla.CalculadoraDesvios -> {
                        PantallaCalculadoraDesvios(
                            onMostrarMensaje = mostrarSnackbar
                        )
                    }

                    is Pantalla.Recomendaciones -> {
                        PantallaRecomendaciones(
                            onVerDetalle = { id -> pantallaActual = Pantalla.Detalle(id) }
                        )
                    }

                    is Pantalla.Mapa -> {
                        PantallaMapa(
                            gasolineraIdInicial = destino.gasolineraIdSeleccionada,
                            onVerDetalle = { id -> pantallaActual = Pantalla.Detalle(id) },
                            onMostrarMensaje = mostrarSnackbar
                        )
                    }
                }
            }
        }
    }
}
