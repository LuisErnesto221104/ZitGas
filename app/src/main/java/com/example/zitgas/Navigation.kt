package com.example.zitgas

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.zitgas.data.voice.VozAsistenteHelper
import com.example.zitgas.screens.*
import kotlinx.coroutines.launch

private data class OpcionMenuDrawer(
    val titulo: String,
    val destino: Pantalla,
    val icono: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZitGasApp() {
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var pantallaActual by remember { mutableStateOf<Pantalla>(Pantalla.Inicio) }

    val mostrarSnackbar: (String) -> Unit = { mensaje ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = mensaje,
                duration = SnackbarDuration.Short
            )
        }
    }

    val lanzadorMicGlobal = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { ok ->
        if (ok) {
            VozAsistenteHelper.escucharConsulta(
                context = context,
                onResultado = { texto ->
                    val resp = VozAsistenteHelper.procesarConsulta(texto) { dest -> pantallaActual = dest }
                    mostrarSnackbar(resp)
                },
                onError = mostrarSnackbar
            )
        } else {
            mostrarSnackbar("Permiso de micrófono no concedido.")
        }
    }

    val opcionesMenu = listOf(
        OpcionMenuDrawer("Inicio", Pantalla.Inicio, Icons.Default.Home),
        OpcionMenuDrawer("Mapa y Conducción", Pantalla.Mapa(null, false), Icons.Default.LocationOn),
        OpcionMenuDrawer("Mi Vehículo", Pantalla.MiVehiculo, Icons.Default.Person),
        OpcionMenuDrawer("Catálogo de Gasolineras", Pantalla.Catalogo, Icons.Default.Place),
        OpcionMenuDrawer("Precios y Rankings", Pantalla.ComparadorRankings, Icons.Default.Search),
        OpcionMenuDrawer("Calculadora y Desvíos", Pantalla.CalculadoraDesvios, Icons.Default.Info),
        OpcionMenuDrawer("Servicio y Evaluaciones", Pantalla.ServicioEvaluaciones, Icons.Default.Star),
        OpcionMenuDrawer("Saturación y Espera", Pantalla.SaturacionTiempos, Icons.Default.Warning),
        OpcionMenuDrawer("Recomendaciones", Pantalla.Recomendaciones, Icons.Default.Info),
        OpcionMenuDrawer("Registrar Gasolinera", Pantalla.Formulario(null), Icons.Default.Add),
        OpcionMenuDrawer("Configuración", Pantalla.Configuracion, Icons.Default.Settings)
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        // En el mapa el deslizar lateral es para mover el mapa; el menú se abre con el botón ☰
        gesturesEnabled = pantallaActual !is Pantalla.Mapa && pantallaActual !is Pantalla.Configuracion,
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
                            text = GasolineraRepository.vehiculoUsuario.descripcionCorta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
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
                                pantallaActual = opcion.destino
                                coroutineScope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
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
                            Icon(Icons.Default.Menu, contentDescription = "Abrir menú")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                if (VozAsistenteHelper.tienePermisoMicrofono(context)) {
                                    VozAsistenteHelper.escucharConsulta(
                                        context = context,
                                        onResultado = { texto ->
                                            val resp = VozAsistenteHelper.procesarConsulta(texto) { dest ->
                                                pantallaActual = dest
                                            }
                                            mostrarSnackbar(resp)
                                        },
                                        onError = mostrarSnackbar
                                    )
                                } else {
                                    lanzadorMicGlobal.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(if (VozAsistenteHelper.escuchando) "..." else "Voz")
                        }

                        val sistemaOscuroBar = isSystemInDarkTheme()
                        val esOscuroBar = GasolineraRepository.modoOscuro ?: sistemaOscuroBar
                        TextButton(
                            onClick = {
                                GasolineraRepository.alternarModoOscuro(sistemaOscuroBar)
                            }
                        ) {
                            Text(if (esOscuroBar) "Claro" else "Oscuro")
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
                            onConducirEstacion = { id -> pantallaActual = Pantalla.Mapa(id, iniciarGuiado = true) },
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
                            onAbrirEnMapa = { id -> pantallaActual = Pantalla.Mapa(id, iniciarGuiado = false) },
                            onConducirEnMapa = { id -> pantallaActual = Pantalla.Mapa(id, iniciarGuiado = true) },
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
                            iniciarGuiadoAutomatico = destino.iniciarGuiado,
                            onVerDetalle = { id -> pantallaActual = Pantalla.Detalle(id) },
                            onMostrarMensaje = mostrarSnackbar
                        )
                    }

                    is Pantalla.MiVehiculo -> {
                        PantallaMiVehiculo(
                            onMostrarMensaje = mostrarSnackbar
                        )
                    }

                    is Pantalla.Configuracion -> {
                        PantallaConfiguracion(
                            onMostrarMensaje = mostrarSnackbar
                        )
                    }
                }
            }
        }
    }
}
