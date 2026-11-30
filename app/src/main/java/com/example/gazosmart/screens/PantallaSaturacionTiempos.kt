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
fun PantallaSaturacionTiempos(
    onMostrarMensaje: (String) -> Unit
) {
    val gasolineras = GasolineraRepository.obtenerGasolineras()
    val todosReportes = GasolineraRepository.obtenerReportes()

    var estacionSeleccionadaId by remember(gasolineras.size) {
        mutableStateOf(gasolineras.firstOrNull()?.id)
    }
    var vehiculosTexto by remember { mutableStateOf("") }
    var esperaMinutosTexto by remember { mutableStateOf("") }
    var errorFormulario by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Saturación y Tiempos de Espera (${todosReportes.size}/${GasolineraRepository.MAX_REPORTES})",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Observación manual, no es medición en vivo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Clasificación por vehículos en espera: 0-2 = Baja | 3-5 = Media | 6+ = Alta.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (gasolineras.isEmpty()) {
            EstadoVacioView(
                titulo = "No hay estaciones registradas",
                descripcion = "Registre primero una estación en el catálogo para poder capturar reportes de saturación."
            )
        } else {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Registrar Observación Manual de Saturación",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    SelectorEstacionLista(
                        gasolineras = gasolineras,
                        seleccionadaId = estacionSeleccionadaId,
                        onSeleccionar = { estacionSeleccionadaId = it }
                    )

                    errorFormulario?.let { msg ->
                        Text(
                            text = msg,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = vehiculosTexto,
                        onValueChange = { vehiculosTexto = it; errorFormulario = null },
                        label = { Text("Vehículos en espera (entero >= 0) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = esperaMinutosTexto,
                        onValueChange = { esperaMinutosTexto = it; errorFormulario = null },
                        label = { Text("Tiempo estimado de espera en minutos (entero >= 0) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val idEst = estacionSeleccionadaId
                            if (idEst == null) {
                                errorFormulario = "Seleccione una estación."
                                return@Button
                            }
                            val vehiculos = vehiculosTexto.trim().toIntOrNull()
                            val minutos = esperaMinutosTexto.trim().toIntOrNull()

                            if (vehiculos == null || vehiculos < 0) {
                                val msg = "Ingrese una cantidad válida de vehículos en espera (>= 0)."
                                errorFormulario = msg
                                onMostrarMensaje(msg)
                                return@Button
                            }
                            if (minutos == null || minutos < 0) {
                                val msg = "Ingrese un tiempo de espera válido en minutos (>= 0)."
                                errorFormulario = msg
                                onMostrarMensaje(msg)
                                return@Button
                            }

                            val res = GasolineraRepository.agregarReporteSaturacion(
                                gasolineraId = idEst,
                                vehiculosEnEspera = vehiculos,
                                esperaMinutos = minutos,
                                esDatoSemilla = false
                            )
                            res.onSuccess { rep ->
                                val nivel = CalculosEngine.clasificarSaturacion(rep.vehiculosEnEspera)
                                vehiculosTexto = ""
                                esperaMinutosTexto = ""
                                onMostrarMensaje("Reporte #${rep.id} guardado: Saturación ${nivel.etiqueta} (${rep.esperaMinutos} min).")
                            }.onFailure { e ->
                                errorFormulario = e.message
                                onMostrarMensaje(e.message ?: "Error al registrar reporte.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar Reporte de Saturación")
                    }
                }
            }

            Text(
                text = "Últimos Reportes de Saturación",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (todosReportes.isEmpty()) {
                EstadoVacioView(
                    titulo = "Sin reportes de saturación",
                    descripcion = "No existen reportes manuales de saturación en memoria."
                )
            } else {
                todosReportes.asReversed().forEach { rep ->
                    val nombreEst = gasolineras.find { it.id == rep.gasolineraId }?.nombre ?: "Estación #${rep.gasolineraId}"
                    val nivel = CalculosEngine.clasificarSaturacion(rep.vehiculosEnEspera)
                    val antiguedad = CalculosEngine.calcularAntiguedadReporte(rep.fechaHora)

                    Card(modifier = Modifier.fillMaxWidth()) {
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
                                    text = "$nombreEst (#${rep.gasolineraId})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                EtiquetaOrigenDato(origen = rep.origenDato)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ChipNivelSaturacion(nivel = nivel)
                                Text(
                                    text = "${rep.fechaHora} ($antiguedad)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }

                            Text(
                                text = "Vehículos en fila: ${rep.vehiculosEnEspera} | Espera estimada: ${rep.esperaMinutos} min",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Observación manual, no es medición en vivo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
