package com.example.gazosmart.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gazosmart.*

@Composable
fun PantallaComparadorRankings(
    onVerDetalle: (Int) -> Unit
) {
    val gasolineras = GasolineraRepository.obtenerGasolinerasCercanas(maxMostrar = 80)
    val vehiculo = GasolineraRepository.vehiculoUsuario
    var combustibleSeleccionado by remember(vehiculo.combustiblePreferido) { mutableStateOf(vehiculo.combustiblePreferido) }
    var ordenSeleccionado by remember { mutableStateOf(OrdenPrecio.MENOR_A_MAYOR) }

    val estadistica = CalculosEngine.calcularEstadisticasCombustible(gasolineras, combustibleSeleccionado)

    val estacionesConPrecioActivas = gasolineras.filter {
        it.activa && it.precioPorCombustible(combustibleSeleccionado) != null
    }.let { lista ->
        when (ordenSeleccionado) {
            OrdenPrecio.MENOR_A_MAYOR -> lista.sortedBy { it.precioPorCombustible(combustibleSeleccionado) }
            OrdenPrecio.MAYOR_A_MENOR -> lista.sortedByDescending { it.precioPorCombustible(combustibleSeleccionado) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SelectorTipoCombustible(
            seleccionado = combustibleSeleccionado,
            onSeleccionar = { combustibleSeleccionado = it }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OrdenPrecio.entries.forEach { orden ->
                FilterChip(
                    selected = ordenSeleccionado == orden,
                    onClick = { ordenSeleccionado = orden },
                    label = { Text(orden.etiqueta) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Estadísticas de ${combustibleSeleccionado.etiqueta}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    EtiquetaOrigenDato(origen = OrigenDato.RESULTADO_CALCULADO)
                }

                if (estadistica.cantidadEstacionesValidas == 0 ||
                    estadistica.precioMinimo == null ||
                    estadistica.precioMaximo == null ||
                    estadistica.precioPromedio == null
                ) {
                    Text(
                        text = "No hay estaciones activas con precio válido para ${combustibleSeleccionado.etiqueta}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val nombresMin = estadistica.estacionesMinimo.joinToString(", ") { it.nombre }
                    val nombresMax = estadistica.estacionesMaximo.joinToString(", ") { it.nombre }

                    Text(
                        text = "Promedio (${estadistica.cantidadEstacionesValidas} estaciones activas): ${CalculosEngine.formatearMoneda(estadistica.precioPromedio)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Mínimo: ${CalculosEngine.formatearMoneda(estadistica.precioMinimo)} ($nombresMin)" +
                                if (estadistica.estacionesMinimo.size > 1) " • Empate entre ${estadistica.estacionesMinimo.size} estaciones" else "",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Máximo: ${CalculosEngine.formatearMoneda(estadistica.precioMaximo)} ($nombresMax)" +
                                if (estadistica.estacionesMaximo.size > 1) " • Empate entre ${estadistica.estacionesMaximo.size} estaciones" else "",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (estacionesConPrecioActivas.isEmpty()) {
            EstadoVacioView(
                titulo = "Sin estaciones comparables",
                descripcion = "No existen estaciones activas que ofrezcan ${combustibleSeleccionado.etiqueta} en este momento."
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(estacionesConPrecioActivas, key = { it.id }) { est ->
                    val precio = est.precioPorCombustible(combustibleSeleccionado)!!
                    val semaforo = CalculosEngine.clasificarSemaforoPrecio(precio, estadistica.precioPromedio)
                    val esMinimo = estadistica.estacionesMinimo.any { it.id == est.id }
                    val esMaximo = estadistica.estacionesMaximo.any { it.id == est.id }

                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onVerDetalle(est.id) }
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${est.nombre} (#${est.id})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${est.municipio} • Desvío ida: ${CalculosEngine.formatearNumero(est.distanciaDesvioIdaKm)} km",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = CalculosEngine.formatearMoneda(precio),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ChipSemaforoPrecio(semaforo = semaforo)
                                    if (esMinimo) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = if (estadistica.estacionesMinimo.size > 1) "Mínimo (Empate)" else "Precio Mínimo",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }
                                    } else if (esMaximo) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = if (estadistica.estacionesMaximo.size > 1) "Máximo (Empate)" else "Precio Máximo",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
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
