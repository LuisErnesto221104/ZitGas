package com.example.gazosmart.screens

import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.gazosmart.*
import com.example.gazosmart.data.api.CreApiService
import com.example.gazosmart.data.location.UbicacionGpsHelper
import com.example.gazosmart.data.sensors.SensoresDispositivoHelper
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private data class EstacionUbicadaMapa(
    val gasolinera: Gasolinera,
    val latitud: Double,
    val longitud: Double,
    val distanciaDirectaKm: Double,
    val rumboGrados: Int,
    val direccionCardinal: String
)

@Composable
fun PantallaMapa(
    gasolineraIdInicial: Int? = null,
    onVerDetalle: (Int) -> Unit,
    onMostrarMensaje: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    DisposableEffect(context) {
        Configuration.getInstance().userAgentValue = context.packageName
        onDispose { }
    }

    val configUbicacion = GasolineraRepository.configuracionUbicacion
    val gasolineras = GasolineraRepository.obtenerGasolineras().filter { it.activa }
    val azimutBrujula = SensoresDispositivoHelper.recordarAzimutBrujula(context).value
    val luxAmbiental = SensoresDispositivoHelper.recordarLuxAmbiental(context).value

    var obteniendoGps by remember { mutableStateOf(false) }

    val estacionesMapa = remember(gasolineras, configUbicacion) {
        gasolineras.mapIndexed { idx, est ->
            val (lat, lon) = if (est.latitud != null && est.longitud != null) {
                est.latitud to est.longitud
            } else {
                // Posición aproximada alrededor de la zona configurada para estaciones manuales/semilla
                val anguloRad = Math.toRadians((idx * 65.0) % 360.0)
                val deltaKm = est.distanciaDesvioIdaKm.coerceAtLeast(0.4)
                val dLat = (deltaKm / 111.0) * cos(anguloRad)
                val dLon = (deltaKm / (111.0 * cos(Math.toRadians(configUbicacion.latitud)).coerceAtLeast(0.2))) * sin(anguloRad)
                (configUbicacion.latitud + dLat) to (configUbicacion.longitud + dLon)
            }
            val distKm = CreApiService.calcularDistanciaKm(
                configUbicacion.latitud,
                configUbicacion.longitud,
                lat,
                lon
            )
            val rumbo = SensoresDispositivoHelper.calcularRumboGrados(
                configUbicacion.latitud,
                configUbicacion.longitud,
                lat,
                lon
            )
            EstacionUbicadaMapa(
                gasolinera = est,
                latitud = lat,
                longitud = lon,
                distanciaDirectaKm = distKm,
                rumboGrados = rumbo,
                direccionCardinal = SensoresDispositivoHelper.direccionCardinal(rumbo)
            )
        }.sortedBy { it.distanciaDirectaKm }
    }

    var idSeleccionado by remember(gasolineraIdInicial, estacionesMapa) {
        mutableStateOf(
            gasolineraIdInicial?.takeIf { id -> estacionesMapa.any { it.gasolinera.id == id } }
                ?: estacionesMapa.firstOrNull()?.gasolinera?.id
        )
    }

    val seleccionada = estacionesMapa.firstOrNull { it.gasolinera.id == idSeleccionado }
        ?: estacionesMapa.firstOrNull()

    fun actualizarPosicionGps() {
        scope.launch {
            obteniendoGps = true
            val res = UbicacionGpsHelper.obtenerUbicacionActual(context)
            obteniendoGps = false
            res.fold(
                onSuccess = { (lat, lon) ->
                    GasolineraRepository.actualizarConfiguracionUbicacion(
                        configUbicacion.copy(
                            nombreZona = "Mi ubicación (GPS)",
                            latitud = lat,
                            longitud = lon
                        )
                    )
                    onMostrarMensaje("Ubicación actualizada ($lat, $lon). Distancias recalculadas.")
                },
                onFailure = { err ->
                    onMostrarMensaje(err.message ?: "No se pudo leer el GPS.")
                }
            )
        }
    }

    val lanzadorPermiso = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        val concedido = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (concedido) actualizarPosicionGps()
        else onMostrarMensaje("Permiso GPS denegado; usando coordenadas configuradas.")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Barra superior informativa de sensores y GPS
        Surface(
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Origen: ${configUbicacion.nombreZona}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    val infoSensores = buildList {
                        add(String.format(Locale.US, "%.4f, %.4f", configUbicacion.latitud, configUbicacion.longitud))
                        if (azimutBrujula != null) {
                            add("Brújula: ${azimutBrujula}° ${SensoresDispositivoHelper.direccionCardinal(azimutBrujula)}")
                        }
                        if (luxAmbiental != null) {
                            add("Luz: ${luxAmbiental.roundToInt()} lx")
                        }
                    }.joinToString(" • ")
                    Text(
                        text = infoSensores,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalButton(
                    onClick = {
                        if (UbicacionGpsHelper.tienePermisoUbicacion(context)) {
                            actualizarPosicionGps()
                        } else {
                            lanzadorPermiso.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !obteniendoGps,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (obteniendoGps) "GPS..." else "Mi GPS")
                }
            }
        }

        // Mapa interactivo OpenStreetMap (OSMDroid)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        controller.setZoom(14.0)
                        controller.setCenter(GeoPoint(configUbicacion.latitud, configUbicacion.longitud))
                    }
                },
                update = { mapView ->
                    mapView.overlays.clear()

                    val puntoUsuario = GeoPoint(configUbicacion.latitud, configUbicacion.longitud)

                    // Línea visual de distancia hacia la gasolinera seleccionada
                    if (seleccionada != null) {
                        val puntoDestino = GeoPoint(seleccionada.latitud, seleccionada.longitud)
                        val linea = Polyline().apply {
                            setPoints(listOf(puntoUsuario, puntoDestino))
                            outlinePaint.color = AndroidColor.parseColor("#2563EB")
                            outlinePaint.strokeWidth = 8f
                            title = "Distancia: ${formatearDistanciaLegible(seleccionada.distanciaDirectaKm)}"
                        }
                        mapView.overlays.add(linea)
                    }

                    // Marcador del usuario
                    val markerUsuario = Marker(mapView).apply {
                        position = puntoUsuario
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = "Tu ubicación (${configUbicacion.nombreZona})"
                        snippet = String.format(Locale.US, "%.5f, %.5f", configUbicacion.latitud, configUbicacion.longitud)
                    }
                    mapView.overlays.add(markerUsuario)

                    // Marcadores de gasolineras
                    estacionesMapa.forEach { item ->
                        val puntoEst = GeoPoint(item.latitud, item.longitud)
                        val esSel = seleccionada?.gasolinera?.id == item.gasolinera.id
                        val markerEst = Marker(mapView).apply {
                            position = puntoEst
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            title = "${item.gasolinera.nombre} (${formatearDistanciaLegible(item.distanciaDirectaKm)})"
                            val regTxt = item.gasolinera.precioRegular?.let { "Reg: $${String.format(Locale.US, "%.2f", it)}" } ?: ""
                            val premTxt = item.gasolinera.precioPremium?.let { "Prem: $${String.format(Locale.US, "%.2f", it)}" } ?: ""
                            snippet = listOf(regTxt, premTxt).filter { it.isNotEmpty() }.joinToString(" | ")
                            setOnMarkerClickListener { m, _ ->
                                idSeleccionado = item.gasolinera.id
                                m.showInfoWindow()
                                true
                            }
                        }
                        mapView.overlays.add(markerEst)
                        if (esSel) {
                            markerEst.showInfoWindow()
                        }
                    }

                    // Centrar suavemente entre el usuario y la estación seleccionada
                    if (seleccionada != null) {
                        val midLat = (configUbicacion.latitud + seleccionada.latitud) / 2.0
                        val midLon = (configUbicacion.longitud + seleccionada.longitud) / 2.0
                        mapView.controller.animateTo(GeoPoint(midLat, midLon))
                    } else {
                        mapView.controller.animateTo(puntoUsuario)
                    }

                    mapView.invalidate()
                }
            )
        }

        // Panel inferior: Identificación de Distancia y Navegación
        if (estacionesMapa.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Text(
                    text = "No hay gasolineras activas para mostrar en el mapa. Sincroniza la API CRE desde Inicio.",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            Surface(
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Estaciones por cercanía (${estacionesMapa.size}):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        estacionesMapa.take(20).forEachIndexed { index, item ->
                            FilterChip(
                                selected = item.gasolinera.id == seleccionada?.gasolinera?.id,
                                onClick = { idSeleccionado = item.gasolinera.id },
                                label = {
                                    Text(
                                        "#${index + 1} ${item.gasolinera.nombre.take(18)} • ${formatearDistanciaLegible(item.distanciaDirectaKm)}"
                                    )
                                }
                            )
                        }
                    }

                    if (seleccionada != null) {
                        val g = seleccionada.gasolinera
                        val idaVueltaKm = seleccionada.distanciaDirectaKm * 2.0
                        val minutosEstimados = max(1, ((seleccionada.distanciaDirectaKm / 35.0) * 60.0).roundToInt())

                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = g.nombre,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = "Distancia directa: ${formatearDistanciaLegible(seleccionada.distanciaDirectaKm)} • Ida y vuelta: ${String.format(Locale.US, "%.2f km", idaVueltaKm)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = "Rumbo: ${seleccionada.direccionCardinal} (${seleccionada.rumboGrados}°) • Tiempo est. urbano: ~$minutosEstimados min",
                                    style = MaterialTheme.typography.bodySmall
                                )

                                val preciosResumen = buildList {
                                    g.precioRegular?.let { add("Regular: $${String.format(Locale.US, "%.2f", it)}") }
                                    g.precioPremium?.let { add("Premium: $${String.format(Locale.US, "%.2f", it)}") }
                                    g.precioDiesel?.let { add("Diésel: $${String.format(Locale.US, "%.2f", it)}") }
                                }.joinToString("  |  ")

                                if (preciosResumen.isNotEmpty()) {
                                    Text(
                                        text = preciosResumen,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onVerDetalle(g.id) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Ver Detalle")
                                    }
                                    Button(
                                        onClick = {
                                            abrirNavegacionExterna(
                                                context = context,
                                                lat = seleccionada.latitud,
                                                lon = seleccionada.longitud,
                                                nombre = g.nombre,
                                                onError = onMostrarMensaje
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Ir con Google Maps")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatearDistanciaLegible(distanciaKm: Double): String {
    return if (distanciaKm < 1.0) {
        val metros = (distanciaKm * 1000.0).roundToInt()
        "$metros m"
    } else {
        String.format(Locale.US, "%.2f km", distanciaKm)
    }
}

private fun abrirNavegacionExterna(
    context: android.content.Context,
    lat: Double,
    lon: Double,
    nombre: String,
    onError: (String) -> Unit
) {
    val uriGeo = Uri.parse("geo:$lat,$lon?q=$lat,$lon(${Uri.encode(nombre)})")
    val intentMaps = Intent(Intent.ACTION_VIEW, uriGeo).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intentMaps)
    } catch (_: Exception) {
        val uriWeb = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lon")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uriWeb).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            onError("No se encontró una aplicación de mapas o navegador.")
        }
    }
}
