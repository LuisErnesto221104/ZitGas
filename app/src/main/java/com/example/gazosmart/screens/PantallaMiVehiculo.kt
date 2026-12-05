package com.example.gazosmart.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gazosmart.*
import com.example.gazosmart.data.vehicles.CatalogoVehiculosService
import com.example.gazosmart.data.voice.VozAsistenteHelper
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun PantallaMiVehiculo(
    onMostrarMensaje: (String) -> Unit
) {
    val actual = GasolineraRepository.vehiculoUsuario
    val historialReciente = GasolineraRepository.obtenerHistorialCalculos().take(5)
    val scope = rememberCoroutineScope()

    var marca by remember(actual) { mutableStateOf(actual.marca) }
    var modelo by remember(actual) { mutableStateOf(actual.modelo) }
    var anioTexto by remember(actual) { mutableStateOf(actual.anio.toString()) }
    var rendimientoTexto by remember(actual) { mutableStateOf(actual.rendimientoKmL.toString()) }
    var tanqueTexto by remember(actual) { mutableStateOf(actual.capacidadTanqueLitros.toString()) }
    var litrosCargaTexto by remember(actual) { mutableStateOf(actual.litrosHabitualesCarga.toInt().toString()) }
    var combustible by remember(actual) { mutableStateOf(actual.combustiblePreferido) }

    var filtroCatalogo by remember { mutableStateOf("") }
    var investigando by remember { mutableStateOf(false) }

    val sugerencias = remember(filtroCatalogo, marca) {
        if (filtroCatalogo.isNotBlank()) {
            CatalogoVehiculosService.buscarCoincidencias(filtroCatalogo).take(8)
        } else {
            CatalogoVehiculosService.modelosPorMarca(marca).ifEmpty {
                CatalogoVehiculosService.catalogoMexico.take(8)
            }
        }
    }

    val kmlVal = rendimientoTexto.toDoubleOrNull()
    val litrosPorKm = if (kmlVal != null && kmlVal > 0.0) 1.0 / kmlVal else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Vehículo Activo: ${actual.marca} ${actual.modelo} (${actual.anio})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                val gastoKm = String.format(Locale.US, "%.3f", 1.0 / actual.rendimientoKmL)
                Text(
                    text = "Rendimiento: ${actual.rendimientoKmL} km/L ($gastoKm L por km) • Carga habitual: ${actual.litrosHabitualesCarga.toInt()} L de ${actual.combustiblePreferido.etiqueta}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "1. Selecciona o busca tu vehículo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = filtroCatalogo,
                    onValueChange = { filtroCatalogo = it },
                    label = { Text("Buscar rápido (ej. Versa, Aveo, Jetta, Hilux, Moto)") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CatalogoVehiculosService.marcasDisponibles.forEach { m ->
                        FilterChip(
                            selected = marca.equals(m, ignoreCase = true),
                            onClick = {
                                marca = m
                                filtroCatalogo = ""
                            },
                            label = { Text(m) }
                        )
                    }
                }

                sugerencias.chunked(2).forEach { fila ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        fila.forEach { spec ->
                            OutlinedCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        marca = spec.marca
                                        modelo = spec.modelo
                                        rendimientoTexto = spec.rendimientoCombinadoKmL.toString()
                                        tanqueTexto = spec.capacidadTanqueL.toString()
                                        combustible = spec.combustibleRecomendado
                                        val msg = "Seleccionado ${spec.marca} ${spec.modelo} con rendimiento de ${spec.rendimientoCombinadoKmL} kilómetros por litro."
                                        VozAsistenteHelper.hablar(msg)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "${spec.marca} ${spec.modelo}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${spec.rendimientoCombinadoKmL} km/L • ${spec.combustibleRecomendado.etiqueta}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        if (fila.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "2. Datos de tu auto e investigación de consumo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = marca,
                        onValueChange = { marca = it },
                        label = { Text("Marca") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = modelo,
                        onValueChange = { modelo = it },
                        label = { Text("Modelo") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = anioTexto,
                        onValueChange = { anioTexto = it },
                        label = { Text("Año") },
                        singleLine = true,
                        modifier = Modifier.weight(0.4f)
                    )
                    FilledTonalButton(
                        onClick = {
                            val anioVal = anioTexto.trim().toIntOrNull() ?: 2022
                            if (marca.isBlank() || modelo.isBlank()) {
                                onMostrarMensaje("Escribe marca y modelo para investigar su rendimiento.")
                                return@FilledTonalButton
                            }
                            scope.launch {
                                investigando = true
                                val res = CatalogoVehiculosService.investigarRendimientoVehiculo(marca, modelo, anioVal)
                                investigando = false
                                res.fold(
                                    onSuccess = { spec ->
                                        modelo = spec.modelo
                                        rendimientoTexto = spec.rendimientoCombinadoKmL.toString()
                                        tanqueTexto = spec.capacidadTanqueL.toString()
                                        combustible = spec.combustibleRecomendado
                                        val aviso = "${spec.marca} ${spec.modelo}: rinde ${spec.rendimientoCombinadoKmL} km/L (${String.format(Locale.US, "%.3f", 1.0 / spec.rendimientoCombinadoKmL)} litros por kilómetro)."
                                        VozAsistenteHelper.hablar(aviso)
                                        onMostrarMensaje(aviso)
                                    },
                                    onFailure = { err ->
                                        onMostrarMensaje(err.message ?: "No se encontró el consumo automático.")
                                    }
                                )
                            }
                        },
                        enabled = !investigando,
                        modifier = Modifier.weight(0.6f)
                    ) {
                        Text(if (investigando) "Investigando..." else "Investigar km/L")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = rendimientoTexto,
                        onValueChange = { rendimientoTexto = it },
                        label = { Text("Rendimiento (km/L)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = litrosCargaTexto,
                        onValueChange = { litrosCargaTexto = it },
                        label = { Text("Litros a cargar") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (litrosPorKm != null) {
                    Text(
                        text = "Consumo por distancia: ${String.format(Locale.US, "%.3f", litrosPorKm)} litros por cada kilómetro recorrido.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                Text(
                    text = "Combustible que usa tu vehículo:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                SelectorTipoCombustible(
                    seleccionado = combustible,
                    onSeleccionar = { combustible = it }
                )

                Button(
                    onClick = {
                        val anio = anioTexto.trim().toIntOrNull()?.coerceIn(1970, 2030) ?: 2022
                        val kml = rendimientoTexto.trim().toDoubleOrNull()
                        val litros = litrosCargaTexto.trim().toDoubleOrNull()
                        val tanque = tanqueTexto.trim().toDoubleOrNull() ?: 45.0
                        if (marca.isBlank() || modelo.isBlank()) {
                            onMostrarMensaje("Ingresa marca y modelo del vehículo.")
                            return@Button
                        }
                        if (kml == null || kml <= 0.0) {
                            onMostrarMensaje("El rendimiento en km/L debe ser mayor a 0.")
                            return@Button
                        }
                        if (litros == null || litros <= 0.0) {
                            onMostrarMensaje("Los litros habituales de carga deben ser mayores a 0.")
                            return@Button
                        }
                        val nuevo = VehiculoUsuario(
                            marca = marca.trim(),
                            modelo = modelo.trim(),
                            anio = anio,
                            rendimientoKmL = kml,
                            capacidadTanqueLitros = tanque,
                            combustiblePreferido = combustible,
                            litrosHabitualesCarga = litros
                        )
                        GasolineraRepository.guardarVehiculoUsuario(nuevo)
                        val msg = "Vehículo ${nuevo.marca} ${nuevo.modelo} guardado. ZitGas ahora calculará tu ahorro real con ${nuevo.rendimientoKmL} kilómetros por litro."
                        VozAsistenteHelper.hablar(msg)
                        onMostrarMensaje("Vehículo guardado correctamente.")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardar Mi Vehículo")
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Historial reciente de cálculos (Base de datos local)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (historialReciente.isEmpty()) {
                    Text(
                        text = "Aún no hay cálculos registrados para este vehículo. Usa la Calculadora o el Asistente por Voz para registrar comparativas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    historialReciente.forEach { calc ->
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = calc.nombreEstacion,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = CalculosEngine.formatearMoneda(calc.costoTotal),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "${calc.vehiculoDescripcion} • ${CalculosEngine.formatearNumero(calc.litros)} L ${calc.combustible.etiqueta} (${CalculosEngine.formatearMonedaCorta(calc.precioLitro)}/L) • ${calc.fechaHora}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
