package com.example.gazosmart.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gazosmart.*
import com.example.gazosmart.data.location.UbicacionGpsHelper
import kotlinx.coroutines.launch

@Composable
fun PantallaInicio(
    onNavegar: (Pantalla) -> Unit,
    onMostrarMensaje: (String) -> Unit
) {
    val gasolineras = GasolineraRepository.obtenerGasolineras()
    val evaluaciones = GasolineraRepository.obtenerEvaluaciones()
    val reportes = GasolineraRepository.obtenerReportes()

    val totalEstaciones = gasolineras.size
    val totalActivas = gasolineras.count { it.activa }
    val totalInactivas = totalEstaciones - totalActivas

    val statRegular = CalculosEngine.calcularEstadisticasCombustible(gasolineras, TipoCombustible.REGULAR)
    val statPremium = CalculosEngine.calcularEstadisticasCombustible(gasolineras, TipoCombustible.PREMIUM)
    val statDiesel = CalculosEngine.calcularEstadisticasCombustible(gasolineras, TipoCombustible.DIESEL)
    val mejorEvaluada = CalculosEngine.obtenerEstacionesMejorEvaluadas(gasolineras, evaluaciones, soloActivas = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TarjetaSincronizacionCre(
            onAbrirMapa = { onNavegar(Pantalla.Mapa(null)) },
            onMostrarMensaje = onMostrarMensaje
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Panel Estadístico",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    EtiquetaOrigenDato(origen = OrigenDato.RESULTADO_CALCULADO)
                }

                Text(
                    text = "Estaciones en memoria: $totalEstaciones / ${GasolineraRepository.MAX_GASOLINERAS} ($totalActivas activas, $totalInactivas inactivas)",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Evaluaciones: ${evaluaciones.size}/${GasolineraRepository.MAX_EVALUACIONES} • Reportes: ${reportes.size}/${GasolineraRepository.MAX_REPORTES}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                Text(
                    text = "Precios por Combustible",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                ResumenCombustibleFila("Regular", statRegular)
                ResumenCombustibleFila("Premium", statPremium)
                ResumenCombustibleFila("Diésel", statDiesel)

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mejor evaluada:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (mejorEvaluada != null) {
                        val nombres = mejorEvaluada.estacionesEmpatadas.joinToString(", ") { it.nombre }
                        Text(
                            text = "$nombres (${CalculosEngine.formatearUnDecimal(mejorEvaluada.promedioMaximo)}/5.0)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Text(
                            text = "Sin evaluaciones",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResumenCombustibleFila(
    nombre: String,
    stat: EstadisticaCombustible
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = nombre,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
        if (stat.cantidadEstacionesValidas == 0 || stat.precioMinimo == null || stat.precioMaximo == null || stat.precioPromedio == null) {
            Text(
                text = "No disponible",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = "Mín: ${CalculosEngine.formatearMonedaCorta(stat.precioMinimo)} • Prom: ${CalculosEngine.formatearMonedaCorta(stat.precioPromedio)} • Máx: ${CalculosEngine.formatearMonedaCorta(stat.precioMaximo)}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun TarjetaSincronizacionCre(
    onAbrirMapa: () -> Unit,
    onMostrarMensaje: (String) -> Unit
) {
    val context = LocalContext.current
    val configActual = GasolineraRepository.configuracionUbicacion
    val sincronizando = GasolineraRepository.sincronizandoApi
    val ultimaSync = GasolineraRepository.ultimaSincronizacionApi
    val scope = rememberCoroutineScope()

    var nombreZona by remember(configActual) { mutableStateOf(configActual.nombreZona) }
    var latTexto by remember(configActual) { mutableStateOf(configActual.latitud.toString()) }
    var lonTexto by remember(configActual) { mutableStateOf(configActual.longitud.toString()) }
    var radioTexto by remember(configActual) { mutableStateOf(configActual.radioKm.toString()) }
    var expandirConfig by remember { mutableStateOf(false) }
    var obteniendoGps by remember { mutableStateOf(false) }

    fun ejecutarLecturaGpsYSincronizar() {
        val radio = radioTexto.trim().toDoubleOrNull()?.takeIf { it in 1.0..500.0 }
            ?: configActual.radioKm
        scope.launch {
            obteniendoGps = true
            val resultadoGps = UbicacionGpsHelper.obtenerUbicacionActual(context)
            obteniendoGps = false
            resultadoGps.fold(
                onSuccess = { (lat, lon) ->
                    nombreZona = "Mi ubicación (GPS)"
                    latTexto = lat.toString()
                    lonTexto = lon.toString()
                    val nuevaConfig = ConfiguracionUbicacion(
                        nombreZona = "Mi ubicación (GPS)",
                        latitud = lat,
                        longitud = lon,
                        radioKm = radio
                    )
                    GasolineraRepository.sincronizarConApiCre(nuevaConfig).fold(
                        onSuccess = { total ->
                            onMostrarMensaje("GPS ($lat, $lon): se cargaron $total gasolineras cercanas.")
                        },
                        onFailure = { err ->
                            onMostrarMensaje("GPS obtenido ($lat, $lon), pero falló la API CRE: ${err.message}")
                        }
                    )
                },
                onFailure = { err ->
                    onMostrarMensaje(err.message ?: "No se pudo obtener la ubicación GPS.")
                }
            )
        }
    }

    val lanzadorPermisoUbicacion = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        val concedido = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (concedido) {
            ejecutarLecturaGpsYSincronizar()
        } else {
            onMostrarMensaje("Permiso de ubicación denegado. Puedes ingresar coordenadas manualmente.")
        }
    }

    val zonasPredefinidas = remember {
        listOf(
            ConfiguracionUbicacion("Zitácuaro, Mich.", 19.4361, -100.3574, 25.0),
            ConfiguracionUbicacion("Morelia, Mich.", 19.7060, -101.1950, 15.0),
            ConfiguracionUbicacion("Toluca, EdoMex", 19.2826, -99.6557, 15.0),
            ConfiguracionUbicacion("CDMX Centro", 19.4326, -99.1332, 8.0),
            ConfiguracionUbicacion("Monterrey, N.L.", 25.6866, -100.3161, 12.0)
        )
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "API Oficial CRE (Precios Reales)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                EtiquetaOrigenDato(origen = OrigenDato.DATO_API_CRE)
            }

            Text(
                text = "Zona: ${configActual.nombreZona} (${configActual.latitud}, ${configActual.longitud}) • Radio: ${configActual.radioKm} km",
                style = MaterialTheme.typography.bodySmall
            )

            if (ultimaSync != null) {
                Text(
                    text = "Última sincronización: $ultimaSync",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val ocupado = sincronizando || obteniendoGps

            FilledTonalButton(
                onClick = {
                    if (UbicacionGpsHelper.tienePermisoUbicacion(context)) {
                        ejecutarLecturaGpsYSincronizar()
                    } else {
                        lanzadorPermisoUbicacion.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (obteniendoGps) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Obteniendo GPS...")
                } else {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = "GPS",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Usar mi GPS y buscar gasolineras")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val lat = latTexto.trim().toDoubleOrNull()
                        val lon = lonTexto.trim().toDoubleOrNull()
                        val radio = radioTexto.trim().toDoubleOrNull()
                        if (lat == null || lat !in -90.0..90.0) {
                            onMostrarMensaje("Latitud inválida (debe estar entre -90 y 90).")
                            return@Button
                        }
                        if (lon == null || lon !in -180.0..180.0) {
                            onMostrarMensaje("Longitud inválida (debe estar entre -180 y 180).")
                            return@Button
                        }
                        if (radio == null || radio <= 0.0 || radio > 500.0) {
                            onMostrarMensaje("El radio debe estar entre 1 y 500 km.")
                            return@Button
                        }
                        val nuevaConfig = ConfiguracionUbicacion(
                            nombreZona = nombreZona.trim().ifBlank { "Zona personalizada" },
                            latitud = lat,
                            longitud = lon,
                            radioKm = radio
                        )
                        scope.launch {
                            GasolineraRepository.sincronizarConApiCre(nuevaConfig).fold(
                                onSuccess = { total ->
                                    onMostrarMensaje("Se sincronizaron $total gasolineras reales desde la CRE.")
                                },
                                onFailure = { err ->
                                    onMostrarMensaje("Error al sincronizar API CRE: ${err.message}")
                                }
                            )
                        }
                    },
                    enabled = !ocupado,
                    modifier = Modifier.weight(1f)
                ) {
                    if (sincronizando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sincronizando...")
                    } else {
                        Text("Sincronizar CRE")
                    }
                }

                OutlinedButton(
                    onClick = { expandirConfig = !expandirConfig },
                    enabled = !ocupado
                ) {
                    Text(if (expandirConfig) "Ocultar" else "Coordenadas")
                }
            }

            OutlinedButton(
                onClick = onAbrirMapa,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ver Mapa e Identificar Distancias")
            }

            if (expandirConfig) {
                HorizontalDivider()
                Text(
                    text = "Zonas rápidas:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    zonasPredefinidas.forEach { preset ->
                        AssistChip(
                            onClick = {
                                nombreZona = preset.nombreZona
                                latTexto = preset.latitud.toString()
                                lonTexto = preset.longitud.toString()
                                radioTexto = preset.radioKm.toString()
                                GasolineraRepository.actualizarConfiguracionUbicacion(preset)
                            },
                            label = { Text(preset.nombreZona) }
                        )
                    }
                }

                OutlinedTextField(
                    value = nombreZona,
                    onValueChange = { nombreZona = it },
                    label = { Text("Nombre de la zona") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = latTexto,
                        onValueChange = { latTexto = it },
                        label = { Text("Latitud") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lonTexto,
                        onValueChange = { lonTexto = it },
                        label = { Text("Longitud") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = radioTexto,
                    onValueChange = { radioTexto = it },
                    label = { Text("Radio de búsqueda (km)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
