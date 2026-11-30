package com.example.gazosmart.screens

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
fun PantallaServicioEvaluaciones(
    onMostrarMensaje: (String) -> Unit
) {
    val gasolineras = GasolineraRepository.obtenerGasolineras()
    val todasEvaluaciones = GasolineraRepository.obtenerEvaluaciones()

    var estacionSeleccionadaId by remember(gasolineras.size) {
        mutableStateOf(gasolineras.firstOrNull()?.id)
    }
    var atencion by remember { mutableIntStateOf(5) }
    var limpieza by remember { mutableIntStateOf(5) }
    var rapidez by remember { mutableIntStateOf(5) }
    var comentario by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Evaluaciones de Servicio (${todasEvaluaciones.size}/${GasolineraRepository.MAX_EVALUACIONES})",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Califique de 1 a 5 la atención, limpieza y rapidez. La fecha y hora se capturan automáticamente. Nota: Se permite evaluar estaciones inactivas, aunque siguen excluidas de comparaciones y recomendaciones.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (gasolineras.isEmpty()) {
            EstadoVacioView(
                titulo = "No hay estaciones registradas",
                descripcion = "Primero debe existir al menos una gasolinera en el catálogo para poder registrar una evaluación de servicio."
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
                        text = "1. Seleccione la estación a evaluar:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    SelectorEstacionLista(
                        gasolineras = gasolineras,
                        seleccionadaId = estacionSeleccionadaId,
                        onSeleccionar = { estacionSeleccionadaId = it }
                    )

                    HorizontalDivider()

                    SelectorCalificacion1a5(
                        etiqueta = "Atención del personal",
                        valorActual = atencion,
                        onValorSeleccionado = { atencion = it }
                    )
                    SelectorCalificacion1a5(
                        etiqueta = "Limpieza de instalaciones",
                        valorActual = limpieza,
                        onValorSeleccionado = { limpieza = it }
                    )
                    SelectorCalificacion1a5(
                        etiqueta = "Rapidez en el despacho",
                        valorActual = rapidez,
                        onValorSeleccionado = { rapidez = it }
                    )

                    val calificacionPrevia = CalculosEngine.calcularCalificacionIndividual(atencion, limpieza, rapidez)
                    Text(
                        text = "Calificación individual a registrar: ${CalculosEngine.formatearUnDecimal(calificacionPrevia)} / 5.0",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = comentario,
                        onValueChange = { comentario = it },
                        label = { Text("Comentario (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val idEst = estacionSeleccionadaId
                            if (idEst == null) {
                                onMostrarMensaje("Seleccione una estación válida.")
                                return@Button
                            }
                            val res = GasolineraRepository.agregarEvaluacion(
                                gasolineraId = idEst,
                                atencion = atencion,
                                limpieza = limpieza,
                                rapidez = rapidez,
                                comentario = comentario,
                                esDatoSemilla = false
                            )
                            res.onSuccess { ev ->
                                comentario = ""
                                onMostrarMensaje(
                                    "Evaluación #${ev.id} guardada (${CalculosEngine.formatearUnDecimal(CalculosEngine.calcularCalificacionIndividual(ev))}/5.0)."
                                )
                            }.onFailure { e ->
                                onMostrarMensaje(e.message ?: "Error al guardar evaluación.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar Evaluación de Servicio")
                    }
                }
            }

            Text(
                text = "Promedio de Servicio por Estación",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            gasolineras.forEach { est ->
                val evsEst = todasEvaluaciones.filter { it.gasolineraId == est.id }
                val promedio = CalculosEngine.calcularPromedioServicioEstacion(evsEst)
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${est.nombre} (#${est.id})" + if (!est.activa) " [Inactiva]" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (promedio != null) {
                                Text(
                                    text = "Promedio: ${CalculosEngine.formatearUnDecimal(promedio)} / 5.0 • ${evsEst.size} evaluación(es)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            } else {
                                Text(
                                    text = "Sin evaluaciones",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (promedio != null) {
                            EtiquetaOrigenDato(origen = OrigenDato.RESULTADO_CALCULADO)
                        }
                    }
                }
            }

            Text(
                text = "Historial de Evaluaciones Registradas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (todasEvaluaciones.isEmpty()) {
                EstadoVacioView(
                    titulo = "Sin evaluaciones registradas",
                    descripcion = "Aún no se han capturado evaluaciones de servicio en el arreglo."
                )
            } else {
                todasEvaluaciones.asReversed().forEach { ev ->
                    val nombreEst = gasolineras.find { it.id == ev.gasolineraId }?.nombre ?: "Estación #${ev.gasolineraId}"
                    val calInd = CalculosEngine.calcularCalificacionIndividual(ev)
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
                                    text = "$nombreEst • Calificación: ${CalculosEngine.formatearUnDecimal(calInd)} / 5.0",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                EtiquetaOrigenDato(origen = ev.origenDato)
                            }
                            Text(
                                text = "Atención: ${ev.atencion} | Limpieza: ${ev.limpieza} | Rapidez: ${ev.rapidez} • Fecha: ${ev.fecha}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (ev.comentario.isNotBlank()) {
                                Text(
                                    text = "Comentario: \"${ev.comentario}\"",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
