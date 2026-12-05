package com.example.zitgas.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.luminance
import com.example.zitgas.*
import com.example.zitgas.data.api.CiudadGeocodingService
import com.example.zitgas.data.location.UbicacionGpsHelper
import com.example.zitgas.data.sensors.SensoresDispositivoHelper
import com.example.zitgas.data.voice.VozAsistenteHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import android.graphics.Color as AndroidColor
import com.example.zitgas.data.map.TileSources
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PantallaConfiguracion(
    onMostrarMensaje: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val configActual = GasolineraRepository.configuracionUbicacion
    val cercanasMini = GasolineraRepository.obtenerGasolinerasCercanas(maxMostrar = 40)
        .filter { it.activa && it.latitud != null && it.longitud != null }
    val promedioRegularMini = cercanasMini.mapNotNull { it.precioRegular }.filter { it > 0.0 }
        .let { if (it.isEmpty()) null else it.average() }
    val rastreoContinuo = GasolineraRepository.rastreoUbicacionContinuo
    val sincronizando = GasolineraRepository.sincronizandoApi
    val ultimaSync = GasolineraRepository.ultimaSincronizacionApi
    val totalEstacionesDb = GasolineraRepository.cantidadGasolineras
    val sistemaOscuro = isSystemInDarkTheme()
    val luxActual = SensoresDispositivoHelper.recordarLuxAmbiental(context).value

    DisposableEffect(context) {
        Configuration.getInstance().userAgentValue = "ZitGas/1.0 (Android)"
        onDispose { }
    }

    var consultaCiudad by remember { mutableStateOf("") }
    var sugerenciasCiudad by remember { mutableStateOf(CiudadGeocodingService.filtrarLocales("")) }
    var buscandoCiudades by remember { mutableStateOf(false) }
    var mostrarMiniMapa by remember { mutableStateOf(false) }
    var radioSlider by remember(configActual.radioKm) { mutableFloatStateOf(configActual.radioKm.toFloat().coerceIn(5f, 100f)) }

    LaunchedEffect(consultaCiudad) {
        if (consultaCiudad.isBlank()) {
            sugerenciasCiudad = CiudadGeocodingService.filtrarLocales("", limite = 6)
            return@LaunchedEffect
        }
        sugerenciasCiudad = CiudadGeocodingService.filtrarLocales(consultaCiudad, limite = 6)
        if (consultaCiudad.trim().length >= 3) {
            delay(350)
            buscandoCiudades = true
            sugerenciasCiudad = CiudadGeocodingService.buscarCiudades(consultaCiudad)
            buscandoCiudades = false
        }
    }

    val lanzadorPermisoUbicacion = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        val concedido = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (concedido) {
            GasolineraRepository.activarRastreoGpsContinuo(context)
            onMostrarMensaje("Comprobación continua de ubicación GPS activada.")
        } else {
            onMostrarMensaje("Permiso de ubicación denegado.")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Ubicación en tiempo real, buscador de ciudad y mini mapa
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Ubicación y Rastreo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Ubicación activa: ${configActual.nombreZona}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Comprobar mi ubicación todo el tiempo (GPS)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Actualiza automáticamente las distancias y guía al moverte",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = rastreoContinuo,
                        onCheckedChange = { activar ->
                            if (activar) {
                                if (UbicacionGpsHelper.tienePermisoUbicacion(context)) {
                                    GasolineraRepository.activarRastreoGpsContinuo(context)
                                    onMostrarMensaje("Rastreo continuo GPS activado.")
                                } else {
                                    lanzadorPermisoUbicacion.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            } else {
                                GasolineraRepository.desactivarRastreoGpsContinuo()
                                onMostrarMensaje("Rastreo continuo pausado; usando ciudad/punto fijo.")
                            }
                        }
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Cambiar ubicación buscando ciudad:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = consultaCiudad,
                    onValueChange = { consultaCiudad = it },
                    label = { Text("Escribe una ciudad o municipio (ej. Morelia, Zitácuaro, Toluca)") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (consultaCiudad.isNotEmpty()) {
                            IconButton(onClick = { consultaCiudad = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (buscandoCiudades) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    sugerenciasCiudad.take(5).forEach { ciudad ->
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val nueva = configActual.copy(
                                        nombreZona = ciudad.nombreMostrar,
                                        latitud = ciudad.latitud,
                                        longitud = ciudad.longitud
                                    )
                                    GasolineraRepository.actualizarConfiguracionUbicacion(nueva, pausarGpsContinuo = true)
                                    consultaCiudad = ""
                                    val aviso = "Ubicación cambiada a ${ciudad.nombreMostrar}."
                                    VozAsistenteHelper.hablar(aviso)
                                    onMostrarMensaje(aviso)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = ciudad.nombreMostrar,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { mostrarMiniMapa = !mostrarMiniMapa },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (mostrarMiniMapa) "Ocultar Mini-Mapa" else "Seleccionar punto en Mini-Mapa")
                }

                if (mostrarMiniMapa) {
                    Text(
                        text = "Toca cualquier punto en el mini-mapa para fijar ahí tu ubicación:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                    ) {
                        val esOscuroMapa = MaterialTheme.colorScheme.background.luminance() < 0.5f
                        val ultimoCentradoMini = remember { CentradoHolder() }
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                MapView(ctx).apply {
                                    setTileSource(TileSources.paraTema(esOscuroMapa))
                                    setMultiTouchControls(true)
                                    // Mientras el dedo esté sobre el mapa, la página no debe desplazarse
                                    setOnTouchListener { v, ev ->
                                        when (ev.actionMasked) {
                                            android.view.MotionEvent.ACTION_DOWN,
                                            android.view.MotionEvent.ACTION_MOVE -> v.parent?.requestDisallowInterceptTouchEvent(true)
                                            android.view.MotionEvent.ACTION_UP,
                                            android.view.MotionEvent.ACTION_CANCEL -> v.parent?.requestDisallowInterceptTouchEvent(false)
                                        }
                                        false
                                    }
                                    controller.setZoom(12.5)
                                    controller.setCenter(GeoPoint(configActual.latitud, configActual.longitud))
                                }
                            },
                            update = { mapView ->
                                TileSources.paraTema(esOscuroMapa).let { fuente ->
                                    if (mapView.tileProvider.tileSource.name() != fuente.name()) mapView.setTileSource(fuente)
                                }
                                mapView.overlays.clear()
                                val receiver = object : MapEventsReceiver {
                                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                        if (p != null) {
                                            val latR = (p.latitude * 100_000.0).roundToInt() / 100_000.0
                                            val lonR = (p.longitude * 100_000.0).roundToInt() / 100_000.0
                                            val nueva = configActual.copy(
                                                nombreZona = "Punto seleccionado en mapa",
                                                latitud = latR,
                                                longitud = lonR
                                            )
                                            GasolineraRepository.actualizarConfiguracionUbicacion(nueva, pausarGpsContinuo = true)
                                            onMostrarMensaje("Punto seleccionado en el mini-mapa.")
                                        }
                                        return true
                                    }
                                    override fun longPressHelper(p: GeoPoint?): Boolean = false
                                }
                                mapView.overlays.add(MapEventsOverlay(receiver))

                                val marker = Marker(mapView).apply {
                                    position = GeoPoint(configActual.latitud, configActual.longitud)
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                    icon = iconoCirculo(mapView.context, AndroidColor.parseColor("#2563EB"), 22)
                                    title = configActual.nombreZona
                                }
                                mapView.overlays.add(marker)

                                cercanasMini.forEach { g ->
                                    mapView.overlays.add(Marker(mapView).apply {
                                        position = GeoPoint(g.latitud!!, g.longitud!!)
                                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                        icon = iconoCirculo(mapView.context, colorSemaforoPrecio(g.precioRegular, promedioRegularMini), 22)
                                        title = g.nombre
                                    })
                                }
                                // Centrar en la ubicación guardada cuando cambia (buscador, sugerencia o toque)
                                val claveMini = "${configActual.latitud},${configActual.longitud}"
                                if (claveMini != ultimoCentradoMini.clave) {
                                    ultimoCentradoMini.clave = claveMini
                                    mapView.controller.animateTo(GeoPoint(configActual.latitud, configActual.longitud))
                                }
                                mapView.invalidate()
                            }
                        )
                    }
                    Text(
                        text = TileSources.ATRIBUCION,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Radio de búsqueda cercano: ${radioSlider.roundToInt()} km",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Slider(
                    value = radioSlider,
                    onValueChange = { radioSlider = it },
                    onValueChangeFinished = {
                        GasolineraRepository.actualizarConfiguracionUbicacion(
                            configActual.copy(radioKm = radioSlider.roundToInt().toDouble()),
                            pausarGpsContinuo = false
                        )
                    },
                    valueRange = 5f..100f
                )
            }
        }

        // 2. Voz y Apariencia
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Asistente de Voz y Apariencia",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Indicaciones y respuestas por voz", fontWeight = FontWeight.Medium)
                        Text(
                            "Habla recomendaciones, comparativas y giros de ruta",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = GasolineraRepository.respuestasPorVozActivas,
                        onCheckedChange = { GasolineraRepository.cambiarRespuestasPorVoz(it) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Modo oscuro", fontWeight = FontWeight.Medium)
                    Switch(
                        checked = GasolineraRepository.modoOscuro ?: sistemaOscuro,
                        onCheckedChange = { GasolineraRepository.alternarModoOscuro(sistemaOscuro) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Modo oscuro automático por luz", fontWeight = FontWeight.Medium)
                        Text(
                            if (luxActual != null) "Luz actual: ${luxActual.roundToInt()} lx (<25 lx activa oscuro)"
                            else "Sensor de luz no detectado",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = GasolineraRepository.modoAutoSensorLuz,
                        enabled = luxActual != null,
                        onCheckedChange = { GasolineraRepository.cambiarModoAutoSensorLuz(it) }
                    )
                }
            }
        }

        // 3. Sincronización Nacional CRE y Estado de Base de Datos
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Catálogo Oficial CRE (México Completo)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Estaciones cargadas en el dispositivo: ${String.format(Locale.US, "%,d", totalEstacionesDb)}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (ultimaSync != null) {
                    Text(
                        text = "Última actualización de precios: $ultimaSync",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = {
                        scope.launch {
                            GasolineraRepository.sincronizarTodasLasGasolinerasCre().fold(
                                onSuccess = { total ->
                                    val msg = "Catálogo actualizado con $total gasolineras oficiales de México."
                                    VozAsistenteHelper.hablar(msg)
                                    onMostrarMensaje(msg)
                                },
                                onFailure = { err ->
                                    onMostrarMensaje("Error al actualizar CRE: ${err.message}")
                                }
                            )
                        }
                    },
                    enabled = !sincronizando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (sincronizando) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Descargando catálogo nacional...")
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Actualizar Precios CRE de Todo México")
                    }
                }
            }
        }
    }
}
