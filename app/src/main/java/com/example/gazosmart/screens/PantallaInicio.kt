package com.example.gazosmart.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gazosmart.*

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
        AvisoPersistenciaBanner(
            cantidadGasolineras = totalEstaciones,
            maxGasolineras = GasolineraRepository.MAX_GASOLINERAS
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

        Text(
            text = "Módulos Principales",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BotonAccesoRapido(
                titulo = "Catálogo",
                subtitulo = "Buscar y filtrar",
                onClick = { onNavegar(Pantalla.Catalogo) },
                modifier = Modifier.weight(1f)
            )
            BotonAccesoRapido(
                titulo = "Registrar",
                subtitulo = "Nueva estación",
                onClick = {
                    if (GasolineraRepository.cantidadGasolineras >= GasolineraRepository.MAX_GASOLINERAS) {
                        onMostrarMensaje("Capacidad agotada (30/30). Elimine una estación antes de registrar otra.")
                    } else {
                        onNavegar(Pantalla.Formulario(null))
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BotonAccesoRapido(
                titulo = "Precios y Rankings",
                subtitulo = "Comparativa y semáforo",
                onClick = { onNavegar(Pantalla.ComparadorRankings) },
                modifier = Modifier.weight(1f)
            )
            BotonAccesoRapido(
                titulo = "Calculadora",
                subtitulo = "Carga y desvíos",
                onClick = { onNavegar(Pantalla.CalculadoraDesvios) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BotonAccesoRapido(
                titulo = "Evaluaciones",
                subtitulo = "Calidad de servicio",
                onClick = { onNavegar(Pantalla.ServicioEvaluaciones) },
                modifier = Modifier.weight(1f)
            )
            BotonAccesoRapido(
                titulo = "Saturación",
                subtitulo = "Tiempos de espera",
                onClick = { onNavegar(Pantalla.SaturacionTiempos) },
                modifier = Modifier.weight(1f)
            )
        }

        BotonAccesoRapido(
            titulo = "Recomendaciones",
            subtitulo = "Sugerencias por precio, costo total, atención o espera",
            onClick = { onNavegar(Pantalla.Recomendaciones) }
        )

        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Datos de Prueba",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            GasolineraRepository.restaurarDatosSemilla()
                            onMostrarMensaje("Datos semilla restaurados correctamente.")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Restaurar semilla")
                    }
                    OutlinedButton(
                        onClick = {
                            GasolineraRepository.llenarCapacidadGasolinerasParaPrueba()
                            onMostrarMensaje("Capacidad llenada a 30/30 estaciones.")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Llenar 30/30")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            GasolineraRepository.limpiarEvaluacionesYReportesParaPrueba()
                            onMostrarMensaje("Evaluaciones y reportes vaciados.")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Sin ev./reportes")
                    }
                    OutlinedButton(
                        onClick = {
                            GasolineraRepository.vaciarTodoParaPrueba()
                            onMostrarMensaje("Todos los registros fueron vaciados.")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Vaciar todo")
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
private fun BotonAccesoRapido(
    titulo: String,
    subtitulo: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
