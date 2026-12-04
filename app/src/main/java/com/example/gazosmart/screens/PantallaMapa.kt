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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.gazosmart.*
import com.example.gazosmart.data.api.CreApiService
import com.example.gazosmart.data.api.OsrmRoutingService
import com.example.gazosmart.data.location.UbicacionGpsHelper
import com.example.gazosmart.data.sensors.SensoresDispositivoHelper
import com.example.gazosmart.data.voice.VozAsistenteHelper
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.util.Locale
import kotlin.math.cos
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
    iniciarGuiadoAutomatico: Boolean = false,
    onVerDetalle: (Int) -> Unit,
    onMostrarMensaje: (String) -> Unit
) {
    val context = LocalContext.current

    DisposableEffect(context) {
        Configuration.getInstance().userAgentValue = context.packageName
        onDispose { }
    }

    val configUbicacion = GasolineraRepository.configuracionUbicacion
    val cercanas = GasolineraRepository.obtenerGasolinerasCercanas(maxMostrar = 40).filter { it.activa }
    val azimutBrujula = SensoresDispositivoHelper.recordarAzimutBrujula(context).value

    val estacionesMapa = remember(cercanas, configUbicacion) {
        cercanas.mapIndexed { idx, est ->
            val (lat, lon) = if (est.latitud != null && est.longitud != null) {
                est.latitud to est.longitud
            } else {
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

    var idSeleccionado by remember(gasolineraIdInicial) {
        mutableStateOf(gasolineraIdInicial ?: estacionesMapa.firstOrNull()?.gasolinera?.id)
    }

    LaunchedEffect(estacionesMapa.size) {
        if (idSeleccionado == null || estacionesMapa.none { it.gasolinera.id == idSeleccionado }) {
            idSeleccionado = estacionesMapa.firstOrNull()?.gasolinera?.id
        }
    }

    val seleccionada = estacionesMapa.firstOrNull { it.gasolinera.id == idSeleccionado }
        ?: estacionesMapa.firstOrNull()

    var rutaActual by remember { mutableStateOf<RutaConduccion?>(null) }
    var calculandoRuta by remember { mutableStateOf(false) }
    var recalculandoDesvio by remember { mutableStateOf(false) }
    var ultimoRecalculoMs by remember { mutableLongStateOf(0L) }
    var modoConduccionGuiada by remember(gasolineraIdInicial, iniciarGuiadoAutomatico) {
        mutableStateOf(iniciarGuiadoAutomatico)
    }
    var pasoActualIdx by remember { mutableIntStateOf(0) }

    // Calcular ruta gráfica real (OSRM con fallback geodésico) al seleccionar gasolinera
    LaunchedEffect(seleccionada?.gasolinera?.id) {
        val dest = seleccionada ?: return@LaunchedEffect
        calculandoRuta = true
        val ruta = OsrmRoutingService.calcularRutaConduccion(
            latOrigen = configUbicacion.latitud,
            lonOrigen = configUbicacion.longitud,
            latDestino = dest.latitud,
            lonDestino = dest.longitud,
            nombreDestino = dest.gasolinera.nombre
        )
        rutaActual = ruta
        pasoActualIdx = 0
        ultimoRecalculoMs = System.currentTimeMillis()
        calculandoRuta = false

        if (modoConduccionGuiada && ruta.pasos.isNotEmpty()) {
            VozAsistenteHelper.hablar(
                "Ruta calculada hacia ${dest.gasolinera.nombre}, ${String.format(Locale.US, "%.1f", ruta.distanciaTotalKm)} kilómetros, tiempo estimado ${ruta.duracionMinutos} minutos. ${ruta.pasos.first().instruccion}",
                forzar = true
            )
        }
    }

    // Seguimiento en vivo: detección de llegada, Re-routing automático (>100 m) y avance de pasos por voz
    LaunchedEffect(configUbicacion.latitud, configUbicacion.longitud, modoConduccionGuiada) {
        if (!modoConduccionGuiada || calculandoRuta || recalculandoDesvio) return@LaunchedEffect
        val dest = seleccionada ?: return@LaunchedEffect
        val ruta = rutaActual ?: return@LaunchedEffect

        // 1. Verificar si ya llegó a la gasolinera (<= 35 metros)
        val distDestinoM = CreApiService.calcularDistanciaKm(
            configUbicacion.latitud,
            configUbicacion.longitud,
            dest.latitud,
            dest.longitud
        ) * 1000.0
        if (distDestinoM <= 35.0) {
            pasoActualIdx = ruta.pasos.lastIndex.coerceAtLeast(0)
            VozAsistenteHelper.hablar("Has llegado a tu destino: ${dest.gasolinera.nombre}.", forzar = true)
            modoConduccionGuiada = false
            return@LaunchedEffect
        }

        // 2. Verificar desviación respecto a la polilínea activa (> 100 metros dispara Re-routing)
        val desviacionMetros = OsrmRoutingService.calcularDesviacionRutaMetros(
            latUsuario = configUbicacion.latitud,
            lonUsuario = configUbicacion.longitud,
            puntosPolilinea = ruta.puntosPolilinea
        )
        val ahoraMs = System.currentTimeMillis()
        if (desviacionMetros > OsrmRoutingService.UMBRAL_DESVIACION_RERUTA_METROS &&
            ahoraMs - ultimoRecalculoMs >= 8_000L
        ) {
            recalculandoDesvio = true
            VozAsistenteHelper.hablar("Te desviaste de la ruta, recalculando camino.", forzar = true)
            onMostrarMensaje("Desvío detectado (${desviacionMetros.roundToInt()} m). Recalculando ruta...")

            val nuevaRuta = OsrmRoutingService.calcularRutaConduccion(
                latOrigen = configUbicacion.latitud,
                lonOrigen = configUbicacion.longitud,
                latDestino = dest.latitud,
                lonDestino = dest.longitud,
                nombreDestino = dest.gasolinera.nombre
            )
            rutaActual = nuevaRuta
            pasoActualIdx = 0
            ultimoRecalculoMs = System.currentTimeMillis()
            recalculandoDesvio = false

            nuevaRuta.pasos.firstOrNull()?.let { primerPaso ->
                VozAsistenteHelper.hablar("Nueva ruta lista. ${primerPaso.instruccion}", forzar = true)
            }
            return@LaunchedEffect
        }

        // 3. Avance automático de maniobras al acercarse al siguiente punto de giro (<= 45 m)
        if (pasoActualIdx < ruta.pasos.lastIndex) {
            val siguientePaso = ruta.pasos[pasoActualIdx + 1]
            val distAlPasoM = CreApiService.calcularDistanciaKm(
                configUbicacion.latitud,
                configUbicacion.longitud,
                siguientePaso.latitud,
                siguientePaso.longitud
            ) * 1000.0
            if (distAlPasoM <= 45.0) {
                pasoActualIdx++
                VozAsistenteHelper.hablar(ruta.pasos[pasoActualIdx].instruccion, forzar = true)
            }
        }
    }

    val lanzadorPermiso = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        val ok = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            GasolineraRepository.activarRastreoGpsContinuo(context)
            onMostrarMensaje("Rastreo GPS en vivo activado.")
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Banner gráfico estilo Google Maps cuando la conducción guiada está activa
        if (modoConduccionGuiada && seleccionada != null) {
            val pasos = rutaActual?.pasos.orEmpty()
            val pasoSeguro = pasos.getOrNull(pasoActualIdx.coerceIn(0, (pasos.size - 1).coerceAtLeast(0)))
            Surface(
                color = if (recalculandoDesvio) Color(0xFFD97706) else Color(0xFF15803D),
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (recalculandoDesvio) {
                                "Recalculando ruta por desvío..."
                            } else {
                                pasoSeguro?.instruccion ?: "Dirígete hacia ${seleccionada.gasolinera.nombre}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                modoConduccionGuiada = false
                                VozAsistenteHelper.detenerHabla()
                            }
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Finalizar guía", tint = Color.White)
                        }
                    }

                    val distRutaTxt = rutaActual?.let { String.format(Locale.US, "%.1f km • ~%d min", it.distanciaTotalKm, it.duracionMinutos) }
                        ?: formatearDistanciaMapa(seleccionada.distanciaDirectaKm)
                    val brujulaTxt = azimutBrujula?.let { " • Rumbo actual: $it° ${SensoresDispositivoHelper.direccionCardinal(it)}" }.orEmpty()

                    Text(
                        text = "Destino: ${seleccionada.gasolinera.nombre} ($distRutaTxt)$brujulaTxt",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFDCFCE7)
                    )

                    if (pasos.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    if (pasoActualIdx > 0) {
                                        pasoActualIdx--
                                        VozAsistenteHelper.hablar(pasos[pasoActualIdx].instruccion, forzar = true)
                                    }
                                },
                                enabled = pasoActualIdx > 0
                            ) {
                                Text("< Paso ant.", color = Color.White)
                            }
                            TextButton(
                                onClick = {
                                    pasoSeguro?.let { VozAsistenteHelper.hablar(it.instruccion, forzar = true) }
                                }
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                Text("Repetir voz (${pasoActualIdx + 1}/${pasos.size})", color = Color.White)
                            }
                            TextButton(
                                onClick = {
                                    if (pasoActualIdx < pasos.lastIndex) {
                                        pasoActualIdx++
                                        VozAsistenteHelper.hablar(pasos[pasoActualIdx].instruccion, forzar = true)
                                    }
                                },
                                enabled = pasoActualIdx < pasos.lastIndex
                            ) {
                                Text("Sig. paso >", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        if (calculandoRuta || recalculandoDesvio) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Mapa interactivo con ruta trazada por calles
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
                        controller.setZoom(14.5)
                        controller.setCenter(GeoPoint(configUbicacion.latitud, configUbicacion.longitud))
                    }
                },
                update = { mapView ->
                    mapView.overlays.clear()

                    val puntoUsuario = GeoPoint(configUbicacion.latitud, configUbicacion.longitud)

                    // Trazo gráfico de la ruta real por calles (estilo Google Maps)
                    val puntosRuta = rutaActual?.puntosPolilinea
                    if (!puntosRuta.isNullOrEmpty()) {
                        val poly = Polyline().apply {
                            setPoints(puntosRuta.map { GeoPoint(it.first, it.second) })
                            outlinePaint.color = if (modoConduccionGuiada) {
                                AndroidColor.parseColor("#16A34A")
                            } else {
                                AndroidColor.parseColor("#2563EB")
                            }
                            outlinePaint.strokeWidth = 11f
                        }
                        mapView.overlays.add(poly)
                    } else if (seleccionada != null) {
                        val polyDirecta = Polyline().apply {
                            setPoints(listOf(puntoUsuario, GeoPoint(seleccionada.latitud, seleccionada.longitud)))
                            outlinePaint.color = AndroidColor.parseColor("#2563EB")
                            outlinePaint.strokeWidth = 9f
                        }
                        mapView.overlays.add(polyDirecta)
                    }

                    // Marcador del usuario
                    val markerUsuario = Marker(mapView).apply {
                        position = puntoUsuario
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = "Tu ubicación (${configUbicacion.nombreZona})"
                    }
                    mapView.overlays.add(markerUsuario)

                    // Marcadores de las gasolineras más cercanas
                    estacionesMapa.forEach { item ->
                        val esSel = item.gasolinera.id == seleccionada?.gasolinera?.id
                        val m = Marker(mapView).apply {
                            position = GeoPoint(item.latitud, item.longitud)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            title = "${item.gasolinera.nombre} (${formatearDistanciaMapa(item.distanciaDirectaKm)})"
                            val regTxt = item.gasolinera.precioRegular?.let { "Reg: $${String.format(Locale.US, "%.2f", it)}" }.orEmpty()
                            val premTxt = item.gasolinera.precioPremium?.let { "Prem: $${String.format(Locale.US, "%.2f", it)}" }.orEmpty()
                            snippet = listOf(regTxt, premTxt).filter { it.isNotEmpty() }.joinToString(" | ")
                            setOnMarkerClickListener { marker, _ ->
                                idSeleccionado = item.gasolinera.id
                                marker.showInfoWindow()
                                true
                            }
                        }
                        mapView.overlays.add(m)
                        if (esSel) m.showInfoWindow()
                    }

                    if (modoConduccionGuiada) {
                        mapView.controller.animateTo(puntoUsuario)
                    } else if (seleccionada != null) {
                        val midLat = (configUbicacion.latitud + seleccionada.latitud) / 2.0
                        val midLon = (configUbicacion.longitud + seleccionada.longitud) / 2.0
                        mapView.controller.animateTo(GeoPoint(midLat, midLon))
                    }
                    mapView.invalidate()
                }
            )
        }

        // Panel inferior: primero las más cercanas + botones Conducir en App y Abrir en Google Maps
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
                    text = "Gasolineras más cercanas a ti:",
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
                                Text("#${index + 1} ${item.gasolinera.nombre.take(16)} • ${formatearDistanciaMapa(item.distanciaDirectaKm)}")
                            }
                        )
                    }
                }

                if (seleccionada != null) {
                    val g = seleccionada.gasolinera
                    val distMostrar = rutaActual?.let { String.format(Locale.US, "%.1f km por calle (~%d min)", it.distanciaTotalKm, it.duracionMinutos) }
                        ?: "${formatearDistanciaMapa(seleccionada.distanciaDirectaKm)} (${seleccionada.direccionCardinal})"

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = g.nombre,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onVerDetalle(g.id) }) {
                                    Text("Detalle")
                                }
                            }

                            Text(
                                text = "Distancia: $distMostrar",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )

                            val precios = buildList {
                                g.precioRegular?.let { add("Regular: $${String.format(Locale.US, "%.2f", it)}") }
                                g.precioPremium?.let { add("Premium: $${String.format(Locale.US, "%.2f", it)}") }
                                g.precioDiesel?.let { add("Diésel: $${String.format(Locale.US, "%.2f", it)}") }
                            }.joinToString("  •  ")
                            if (precios.isNotEmpty()) {
                                Text(text = precios, style = MaterialTheme.typography.bodySmall)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (!UbicacionGpsHelper.tienePermisoUbicacion(context)) {
                                            lanzadorPermiso.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        } else {
                                            GasolineraRepository.activarRastreoGpsContinuo(context)
                                        }
                                        modoConduccionGuiada = true
                                        pasoActualIdx = 0
                                        val primerPaso = rutaActual?.pasos?.firstOrNull()?.instruccion
                                            ?: "Dirígete hacia ${g.nombre}"
                                        VozAsistenteHelper.hablar(
                                            "Iniciando guía por voz hacia ${g.nombre}. $primerPaso",
                                            forzar = true
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (modoConduccionGuiada) "Guiando (Voz)" else "Conducir (Voz)")
                                }

                                OutlinedButton(
                                    onClick = {
                                        abrirRutaEnGoogleMaps(
                                            context = context,
                                            lat = seleccionada.latitud,
                                            lon = seleccionada.longitud,
                                            nombre = g.nombre,
                                            onError = onMostrarMensaje
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Google Maps")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun formatearDistanciaMapa(distanciaKm: Double): String {
    return if (distanciaKm < 1.0) {
        "${(distanciaKm * 1000.0).roundToInt()} m"
    } else {
        String.format(Locale.US, "%.2f km", distanciaKm)
    }
}

fun abrirRutaEnGoogleMaps(
    context: android.content.Context,
    lat: Double,
    lon: Double,
    nombre: String,
    onError: (String) -> Unit
) {
    val uriMaps = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lon&travelmode=driving")
    val intentMaps = Intent(Intent.ACTION_VIEW, uriMaps).apply {
        setPackage("com.google.android.apps.maps")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intentMaps)
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uriMaps).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            onError("No se encontró Google Maps o navegador instalado.")
        }
    }
}
