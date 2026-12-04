package com.example.gazosmart.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.gazosmart.*

@Composable
fun PantallaRecomendaciones(
    onVerDetalle: (Int) -> Unit
) {
    val gasolineras = GasolineraRepository.obtenerGasolinerasCercanas(maxMostrar = 60)
    val evaluaciones = GasolineraRepository.obtenerEvaluaciones()
    val vehiculo = GasolineraRepository.vehiculoUsuario

    var criterioSeleccionado by remember { mutableStateOf(CriterioRecomendacion.MENOR_COSTO_ESTIMADO) }
    var combustibleSeleccionado by remember(vehiculo.combustiblePreferido) { mutableStateOf(vehiculo.combustiblePreferido) }
    var litrosTexto by remember(vehiculo.litrosHabitualesCarga) { mutableStateOf(vehiculo.litrosHabitualesCarga.toInt().toString()) }
    var rendimientoTexto by remember(vehiculo.rendimientoKmL) { mutableStateOf(vehiculo.rendimientoKmL.toString()) }

    val litros = litrosTexto.trim().toDoubleOrNull() ?: 0.0
    val rendimiento = rendimientoTexto.trim().toDoubleOrNull() ?: 0.0

    val recomendacion = CalculosEngine.generarRecomendacion(
        criterio = criterioSeleccionado,
        gasolineras = gasolineras,
        evaluaciones = evaluaciones,
        obtenerUltimoReporte = { id -> GasolineraRepository.obtenerUltimoReporteEstacion(id) },
        combustible = combustibleSeleccionado,
        litros = litros,
        rendimientoKmL = rendimiento
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Seleccione el criterio que desea priorizar:",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )

        CriterioRecomendacion.entries.forEach { criterio ->
            val seleccionado = criterioSeleccionado == criterio
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { criterioSeleccionado = criterio },
                colors = CardDefaults.outlinedCardColors(
                    containerColor = if (seleccionado) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RadioButton(
                        selected = seleccionado,
                        onClick = { criterioSeleccionado = criterio }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = criterio.titulo,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = criterio.descripcion,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (criterioSeleccionado == CriterioRecomendacion.MENOR_PRECIO ||
            criterioSeleccionado == CriterioRecomendacion.MENOR_COSTO_ESTIMADO
        ) {
            SelectorTipoCombustible(
                seleccionado = combustibleSeleccionado,
                onSeleccionar = { combustibleSeleccionado = it }
            )
        }

        if (criterioSeleccionado == CriterioRecomendacion.MENOR_COSTO_ESTIMADO) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = litrosTexto,
                    onValueChange = { litrosTexto = it },
                    label = { Text("Litros a cargar (> 0)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = rendimientoTexto,
                    onValueChange = { rendimientoTexto = it },
                    label = { Text("Rendimiento (km/L > 0)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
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
                        text = "Resultado de la Recomendación",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    EtiquetaOrigenDato(origen = OrigenDato.RESULTADO_CALCULADO)
                }

                if (!recomendacion.hayDatosSuficientes) {
                    Text(
                        text = "Sin información suficiente",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = recomendacion.explicacionDetallada,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text(
                        text = recomendacion.valorDestacado,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = recomendacion.explicacionDetallada,
                        style = MaterialTheme.typography.bodySmall
                    )

                    HorizontalDivider()

                    recomendacion.estacionesSugeridas.forEach { est ->
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onVerDetalle(est.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${est.nombre} (#${est.id})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${est.direccion}, ${est.municipio} (Desvío: ${CalculosEngine.formatearNumero(est.distanciaDesvioIdaKm)} km)",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                EtiquetaOrigenDato(origen = est.origenDato)
                            }
                        }
                    }
                }
            }
        }
    }
}
