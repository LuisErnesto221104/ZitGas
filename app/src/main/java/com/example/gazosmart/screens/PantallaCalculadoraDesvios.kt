package com.example.gazosmart.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.gazosmart.*

@Composable
fun PantallaCalculadoraDesvios(
    onMostrarMensaje: (String) -> Unit
) {
    val gasolineras = GasolineraRepository.obtenerGasolinerasCercanas(maxMostrar = 50)
    val vehiculo = GasolineraRepository.vehiculoUsuario
    val historialCalculos = GasolineraRepository.obtenerHistorialCalculos()

    var combustibleCarga by remember(vehiculo.combustiblePreferido) { mutableStateOf(vehiculo.combustiblePreferido) }
    val estacionesConCombustibleCarga = gasolineras.filter {
        it.activa && it.precioPorCombustible(combustibleCarga) != null
    }.take(16)
    var estacionCargaId by remember(combustibleCarga, estacionesConCombustibleCarga.size) {
        mutableStateOf(estacionesConCombustibleCarga.firstOrNull()?.id)
    }
    var litrosCargaTexto by remember(vehiculo.litrosHabitualesCarga) { mutableStateOf(vehiculo.litrosHabitualesCarga.toInt().toString()) }
    var errorCarga by remember { mutableStateOf<String?>(null) }
    var resultadoCargaMxn by remember {
        val precioInicial = estacionesConCombustibleCarga.firstOrNull()?.precioPorCombustible(vehiculo.combustiblePreferido)
        mutableStateOf(precioInicial?.let { CalculosEngine.calcularCostoCarga(vehiculo.litrosHabitualesCarga, it) })
    }

    var combustibleDesvio by remember(vehiculo.combustiblePreferido) { mutableStateOf(vehiculo.combustiblePreferido) }
    var litrosDesvioTexto by remember(vehiculo.litrosHabitualesCarga) { mutableStateOf(vehiculo.litrosHabitualesCarga.toInt().toString()) }
    var rendimientoTexto by remember(vehiculo.rendimientoKmL) { mutableStateOf(vehiculo.rendimientoKmL.toString()) }
    var errorDesvio by remember { mutableStateOf<String?>(null) }

    val litrosDesvioVal = litrosDesvioTexto.trim().toDoubleOrNull()
    val rendimientoVal = rendimientoTexto.trim().toDoubleOrNull()

    val resultadosComparador = if (litrosDesvioVal != null && litrosDesvioVal > 0.0 &&
        rendimientoVal != null && rendimientoVal > 0.0
    ) {
        CalculosEngine.compararDesvios(
            gasolineras = gasolineras,
            combustible = combustibleDesvio,
            litros = litrosDesvioVal,
            rendimientoKmL = rendimientoVal
        )
    } else {
        emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                        text = "Calculadora de Carga",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    EtiquetaOrigenDato(origen = OrigenDato.RESULTADO_CALCULADO)
                }

                SelectorTipoCombustible(
                    seleccionado = combustibleCarga,
                    onSeleccionar = {
                        combustibleCarga = it
                        resultadoCargaMxn = null
                        errorCarga = null
                    }
                )

                if (estacionesConCombustibleCarga.isEmpty()) {
                    Text(
                        text = "No hay estaciones activas que vendan ${combustibleCarga.etiqueta}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    SelectorEstacionLista(
                        gasolineras = estacionesConCombustibleCarga,
                        seleccionadaId = estacionCargaId,
                        onSeleccionar = {
                            estacionCargaId = it
                            resultadoCargaMxn = null
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = litrosCargaTexto,
                            onValueChange = {
                                litrosCargaTexto = it
                                errorCarga = null
                                resultadoCargaMxn = null
                            },
                            label = { Text("Litros a cargar (> 0) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )

                        Button(
                            onClick = {
                                val litros = litrosCargaTexto.trim().toDoubleOrNull()
                                if (litros == null || litros <= 0.0) {
                                    val msg = "Error: la cantidad de litros debe ser un número mayor que 0."
                                    errorCarga = msg
                                    resultadoCargaMxn = null
                                    onMostrarMensaje(msg)
                                    return@Button
                                }
                                val estacion = estacionesConCombustibleCarga.find { it.id == estacionCargaId }
                                val precio = estacion?.precioPorCombustible(combustibleCarga)
                                if (estacion == null || precio == null) {
                                    val msg = "Seleccione una estación con precio válido."
                                    errorCarga = msg
                                    onMostrarMensaje(msg)
                                    return@Button
                                }
                                val total = CalculosEngine.calcularCostoCarga(litros, precio)
                                resultadoCargaMxn = total
                                GasolineraRepository.registrarCalculoEnHistorial(
                                    estacion = estacion,
                                    combustible = combustibleCarga,
                                    litros = litros,
                                    precioLitro = precio,
                                    costoTotal = total
                                )
                            }
                        ) {
                            Text("Calcular Importe de Carga")
                        }
                    }

                    errorCarga?.let { msg ->
                        Text(
                            text = msg,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    resultadoCargaMxn?.let { totalMxn ->
                        val est = estacionesConCombustibleCarga.find { it.id == estacionCargaId }
                        val precio = est?.precioPorCombustible(combustibleCarga) ?: 0.0
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Importe de Carga: ${CalculosEngine.formatearMoneda(totalMxn)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${litrosCargaTexto.trim()} L × ${CalculosEngine.formatearMonedaCorta(precio)}/L",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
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
                        text = "Comparador de Desvíos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    EtiquetaOrigenDato(origen = OrigenDato.RESULTADO_CALCULADO)
                }

                Text(
                    text = "Estimación: el desvío se recorre de ida y vuelta, el rendimiento se supone constante y no incluye desgaste, peajes ni valor del tiempo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SelectorTipoCombustible(
                    seleccionado = combustibleDesvio,
                    onSeleccionar = { combustibleDesvio = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = litrosDesvioTexto,
                        onValueChange = {
                            litrosDesvioTexto = it
                            errorDesvio = null
                        },
                        label = { Text("Litros (> 0) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = rendimientoTexto,
                        onValueChange = {
                            rendimientoTexto = it
                            errorDesvio = null
                        },
                        label = { Text("Rendimiento (km/L > 0) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (litrosDesvioVal == null || litrosDesvioVal <= 0.0) {
                    Text(
                        text = "Ingrese litros mayores que 0 para calcular la comparativa.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                } else if (rendimientoVal == null || rendimientoVal <= 0.0) {
                    Text(
                        text = "El rendimiento (km/L) debe ser mayor que 0 (no se permite 0 ni negativos).",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                } else if (resultadosComparador.isEmpty()) {
                    EstadoVacioView(
                        titulo = "Sin estaciones para comparar",
                        descripcion = "No hay estaciones activas que vendan ${combustibleDesvio.etiqueta}."
                    )
                } else {
                    val mejorOpcion = resultadosComparador.first()
                    FilledTonalButton(
                        onClick = {
                            GasolineraRepository.registrarCalculoEnHistorial(
                                estacion = mejorOpcion.gasolinera,
                                combustible = combustibleDesvio,
                                litros = litrosDesvioVal,
                                precioLitro = mejorOpcion.precioLitro,
                                costoTotal = mejorOpcion.costoTotalEstimado
                            )
                            onMostrarMensaje("Cálculo guardado en historial local (Room).")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar mejor opción (${mejorOpcion.gasolinera.nombre}) en historial")
                    }

                    resultadosComparador.forEach { item ->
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
                                        text = "#${item.posicionRanking}${if (item.tieneEmpate) " (Empate)" else ""} • ${item.gasolinera.nombre}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = CalculosEngine.formatearMoneda(item.costoTotalEstimado),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(
                                    text = "Carga: ${CalculosEngine.formatearMoneda(item.costoCarga)} (${CalculosEngine.formatearMonedaCorta(item.precioLitro)}/L) • Desvío (${CalculosEngine.formatearNumero(item.distanciaExtraTotalKm)} km): +${CalculosEngine.formatearMoneda(item.costoExtraDesvio)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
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
                        text = "Historial de Cálculos (${historialCalculos.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (historialCalculos.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                GasolineraRepository.limpiarHistorialCalculos()
                                onMostrarMensaje("Historial de cálculos limpiado.")
                            }
                        ) {
                            Text("Limpiar")
                        }
                    }
                }

                if (historialCalculos.isEmpty()) {
                    Text(
                        text = "Sin cálculos guardados aún. Calcula un importe o guarda una comparativa para registrarla en la base de datos local.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    historialCalculos.take(15).forEach { calc ->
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
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = CalculosEngine.formatearMoneda(calc.costoTotal),
                                        style = MaterialTheme.typography.titleSmall,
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
