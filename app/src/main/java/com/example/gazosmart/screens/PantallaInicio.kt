package com.example.gazosmart.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gazosmart.*
import com.example.gazosmart.data.location.UbicacionGpsHelper
import com.example.gazosmart.data.voice.VozAsistenteHelper
import java.util.Locale
import kotlin.math.abs

@Composable
fun PantallaInicio(
    onNavegar: (Pantalla) -> Unit,
    onMostrarMensaje: (String) -> Unit
) {
    val context = LocalContext.current
    val configUbicacion = GasolineraRepository.configuracionUbicacion
    val vehiculo = GasolineraRepository.vehiculoUsuario
    val sincronizando = GasolineraRepository.sincronizandoApi

    var combustibleVista by remember(vehiculo.combustiblePreferido) {
        mutableStateOf(vehiculo.combustiblePreferido)
    }

    // Solicitar permiso de ubicación automáticamente al entrar si el rastreo continuo está activo
    val lanzadorPermisoUbicacion = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        val ok = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok && GasolineraRepository.rastreoUbicacionContinuo) {
            GasolineraRepository.activarRastreoGpsContinuo(context)
        }
    }

    LaunchedEffect(Unit) {
        if (GasolineraRepository.rastreoUbicacionContinuo) {
            if (UbicacionGpsHelper.tienePermisoUbicacion(context)) {
                GasolineraRepository.activarRastreoGpsContinuo(context)
            } else {
                lanzadorPermisoUbicacion.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    val cercanas = GasolineraRepository.obtenerGasolinerasCercanas(maxMostrar = 30)
        .filter { it.activa }

    val promedioCombustible = remember(cercanas, combustibleVista) {
        CalculosEngine.calcularEstadisticasCombustible(cercanas, combustibleVista).precioPromedio
    }

    val rankingConviene = remember(cercanas, combustibleVista, vehiculo) {
        CalculosEngine.compararDesvios(
            gasolineras = cercanas,
            combustible = combustibleVista,
            litros = vehiculo.litrosHabitualesCarga,
            rendimientoKmL = vehiculo.rendimientoKmL
        )
    }

    val mejorOpcion = rankingConviene.firstOrNull()
    val mapaCostosPorId = remember(rankingConviene) {
        rankingConviene.associateBy { it.gasolinera.id }
    }

    var consultaEscrita by remember { mutableStateOf("") }
    var respuestaAsistente by remember { mutableStateOf<String?>(null) }

    val lanzadorPermisoMic = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            VozAsistenteHelper.escucharConsulta(
                context = context,
                onResultado = { texto ->
                    respuestaAsistente = VozAsistenteHelper.procesarConsulta(texto, onNavegar)
                },
                onError = { err -> onMostrarMensaje(err) }
            )
        } else {
            onMostrarMensaje("Permiso de micrófono denegado.")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Píldoras de Ubicación actual y Vehículo del usuario
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { onNavegar(Pantalla.Configuracion) },
                    leadingIcon = {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(configUbicacion.nombreZona, maxLines = 1) }
                )
                AssistChip(
                    onClick = { onNavegar(Pantalla.MiVehiculo) },
                    leadingIcon = {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(vehiculo.descripcionCorta, maxLines = 1) }
                )
            }
        }

        // 2. Asistente de Voz Interactivo
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Asistente por Voz ZitGas",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Pregunta cuál está más cerca, cuál conviene más o pide ruta",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Button(
                            onClick = {
                                if (VozAsistenteHelper.tienePermisoMicrofono(context)) {
                                    VozAsistenteHelper.escucharConsulta(
                                        context = context,
                                        onResultado = { texto ->
                                            respuestaAsistente = VozAsistenteHelper.procesarConsulta(texto, onNavegar)
                                        },
                                        onError = { err -> onMostrarMensaje(err) }
                                    )
                                } else {
                                    lanzadorPermisoMic.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (VozAsistenteHelper.escuchando) "Escuchando..." else "Hablar")
                        }
                    }

                    // Consultas rápidas por voz con un toque
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val preguntasRapidas = listOf(
                            "¿Cuál me conviene más?",
                            "¿Cuál es la más cercana?",
                            "¿Cuál es la más barata?",
                            "Llévame a la mejor opción"
                        )
                        preguntasRapidas.forEach { pregunta ->
                            SuggestionChip(
                                onClick = {
                                    respuestaAsistente = VozAsistenteHelper.procesarConsulta(pregunta, onNavegar)
                                },
                                label = { Text(pregunta, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = consultaEscrita,
                            onValueChange = { consultaEscrita = it },
                            placeholder = { Text("O escribe tu consulta para escucharla...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (consultaEscrita.isNotBlank()) {
                                    respuestaAsistente = VozAsistenteHelper.procesarConsulta(consultaEscrita, onNavegar)
                                    consultaEscrita = ""
                                }
                            }
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Consultar")
                        }
                    }

                    respuestaAsistente?.let { resp ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = resp,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Selector de combustible
        item {
            SelectorTipoCombustible(
                seleccionado = combustibleVista,
                onSeleccionar = { combustibleVista = it }
            )
        }

        if (sincronizando && cercanas.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Text(
                            text = "Descargando precios reales de gasolineras de México...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // 4. Mejor Opción Real para tu Vehículo (Precio vs Distancia + Consumo km/L)
        if (mejorOpcion != null) {
            item {
                val peorCercana = rankingConviene.lastOrNull()
                val ahorroMax = if (peorCercana != null && peorCercana.gasolinera.id != mejorOpcion.gasolinera.id) {
                    abs(peorCercana.costoTotalEstimado - mejorOpcion.costoTotalEstimado)
                } else 0.0

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Mejor Opción para tu ${vehiculo.marca} ${vehiculo.modelo}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = mejorOpcion.gasolinera.nombre,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${combustibleVista.etiqueta}: $${String.format(Locale.US, "%.2f", mejorOpcion.precioLitro)}/L  •  A ${formatearDistanciaMapa(mejorOpcion.gasolinera.distanciaDesvioIdaKm)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Por ${vehiculo.litrosHabitualesCarga.toInt()} L + combustible de ida y vuelta (${vehiculo.rendimientoKmL} km/L): $${String.format(Locale.US, "%.2f", mejorOpcion.costoTotalEstimado)} MXN" +
                                    if (ahorroMax > 1.0) " (ahorras hasta $${String.format(Locale.US, "%.2f", ahorroMax)} frente a otras cercanas)" else "",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { VozAsistenteHelper.explicarEstacionPorVoz(mejorOpcion.gasolinera.id) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Por qué conviene")
                            }
                            Button(
                                onClick = {
                                    onNavegar(Pantalla.Mapa(mejorOpcion.gasolinera.id, iniciarGuiado = true))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Conducir")
                            }
                        }
                    }
                }
            }
        }

        // 5. Encabezado de Gasolineras Más Cercanas
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gasolineras más cercanas a ti",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { onNavegar(Pantalla.Mapa(null, false)) }) {
                    Text("Ver mapa")
                }
            }
        }

        // 6. Tarjetas ordenadas de la más cercana a la más lejana
        items(cercanas.take(20), key = { it.id }) { est ->
            val precio = est.precioPorCombustible(combustibleVista)
            val semaforo = CalculosEngine.clasificarSemaforoPrecio(precio, promedioCombustible)
            val calculoAuto = mapaCostosPorId[est.id]

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavegar(Pantalla.Detalle(est.id)) }
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = est.nombre,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Distancia: ${formatearDistanciaMapa(est.distanciaDesvioIdaKm)} • ${est.marca}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (precio != null) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$${String.format(Locale.US, "%.2f", precio)}/L",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                ChipSemaforoPrecio(semaforo = semaforo)
                            }
                        } else {
                            Text(
                                text = "Sin ${combustibleVista.etiqueta}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (calculoAuto != null) {
                        Text(
                            text = "Costo real (${vehiculo.litrosHabitualesCarga.toInt()} L + recorrido): $${String.format(Locale.US, "%.2f", calculoAuto.costoTotalEstimado)} MXN",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onNavegar(Pantalla.Mapa(est.id, iniciarGuiado = true)) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Conducir (Voz)")
                        }
                        OutlinedButton(
                            onClick = {
                                val lat = est.latitud ?: configUbicacion.latitud
                                val lon = est.longitud ?: configUbicacion.longitud
                                abrirRutaEnGoogleMaps(context, lat, lon, est.nombre, onMostrarMensaje)
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Google Maps")
                        }
                    }
                }
            }
        }
    }
}
