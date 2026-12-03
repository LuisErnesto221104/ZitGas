package com.example.gazosmart.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gazosmart.*

@Composable
fun PantallaDetalleEstacion(
    gasolineraId: Int,
    onVolverACatalogo: () -> Unit,
    onEditarEstacion: (Int) -> Unit,
    onIrAEvaluaciones: () -> Unit,
    onIrASaturacion: () -> Unit,
    onAbrirEnMapa: (Int) -> Unit = {},
    onMostrarMensaje: (String) -> Unit
) {
    val estacion = GasolineraRepository.obtenerGasolineraPorId(gasolineraId)
    var confirmarEliminacion by remember { mutableStateOf(false) }

    if (estacion == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EstadoVacioView(
                titulo = "Estación no encontrada",
                descripcion = "La estación solicitada no existe o fue eliminada del arreglo en memoria.",
                textoBotonAccion = "Volver al catálogo",
                onAccion = onVolverACatalogo
            )
        }
        return
    }

    val todas = GasolineraRepository.obtenerGasolineras()
    val promRegular = CalculosEngine.calcularEstadisticasCombustible(todas, TipoCombustible.REGULAR).precioPromedio
    val promPremium = CalculosEngine.calcularEstadisticasCombustible(todas, TipoCombustible.PREMIUM).precioPromedio
    val promDiesel = CalculosEngine.calcularEstadisticasCombustible(todas, TipoCombustible.DIESEL).precioPromedio

    val evaluacionesEstacion = GasolineraRepository.obtenerEvaluacionesPorEstacion(estacion.id)
    val promedioServicio = CalculosEngine.calcularPromedioServicioEstacion(evaluacionesEstacion)
    val ultimoReporte = GasolineraRepository.obtenerUltimoReporteEstacion(estacion.id)
    val todosReportesEstacion = GasolineraRepository.obtenerReportesPorEstacion(estacion.id)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        OutlinedButton(onClick = onVolverACatalogo) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Volver al catálogo")
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ID #${estacion.id} • ${estacion.nombre}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    EtiquetaOrigenDato(origen = estacion.origenDato)
                }

                Text(
                    text = "Marca: ${if (estacion.marca.isNotBlank()) estacion.marca else "No especificada"}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Dirección: ${estacion.direccion}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Municipio: ${estacion.municipio}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Desvío manual de ida: ${CalculosEngine.formatearNumero(estacion.distanciaDesvioIdaKm)} km " +
                            "(Ida y vuelta: ${CalculosEngine.formatearNumero(CalculosEngine.calcularDistanciaExtraTotal(estacion.distanciaDesvioIdaKm))} km — No es distancia GPS)",
                    style = MaterialTheme.typography.bodyMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Estado operativo: ${if (estacion.activa) "Activa (incluida en comparaciones)" else "Inactiva (excluida de comparaciones)"}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Switch(
                        checked = estacion.activa,
                        onCheckedChange = { nuevoEstado ->
                            GasolineraRepository.cambiarEstadoActiva(estacion.id, nuevoEstado)
                            onMostrarMensaje("Estado actualizado a ${if (nuevoEstado) "Activa" else "Inactiva"}.")
                        }
                    )
                }

                FilledTonalButton(
                    onClick = { onAbrirEnMapa(estacion.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Place, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver en Mapa e identificar distancia")
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Precios y Semáforo (±2% del promedio)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    EtiquetaOrigenDato(origen = OrigenDato.RESULTADO_CALCULADO)
                }

                DetallePrecioFila(
                    nombreCombustible = "Gasolina Regular",
                    precio = estacion.precioRegular,
                    promedio = promRegular,
                    activa = estacion.activa
                )
                DetallePrecioFila(
                    nombreCombustible = "Gasolina Premium",
                    precio = estacion.precioPremium,
                    promedio = promPremium,
                    activa = estacion.activa
                )
                DetallePrecioFila(
                    nombreCombustible = "Diésel",
                    precio = estacion.precioDiesel,
                    promedio = promDiesel,
                    activa = estacion.activa
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Calidad de Servicio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    EtiquetaOrigenDato(origen = OrigenDato.RESULTADO_CALCULADO)
                }

                if (promedioServicio != null) {
                    Text(
                        text = "Promedio general: ${CalculosEngine.formatearUnDecimal(promedioServicio)} / 5.0 (${evaluacionesEstacion.size} evaluación(es) registrada(s))",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                    evaluacionesEstacion.asReversed().take(3).forEach { ev ->
                        Text(
                            text = "• [${ev.fecha}] Calificación: ${CalculosEngine.formatearUnDecimal(CalculosEngine.calcularCalificacionIndividual(ev))}/5.0 " +
                                    "(Atención:${ev.atencion}, Limpieza:${ev.limpieza}, Rapidez:${ev.rapidez}) — ${ev.origenDato.etiqueta}" +
                                    if (ev.comentario.isNotBlank()) " — \"${ev.comentario}\"" else "",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    Text(
                        text = "Sin evaluaciones (No se asigna 0 cuando no existen registros).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = onIrAEvaluaciones,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ir a Evaluaciones de Servicio")
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Último Reporte de Saturación",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Observación manual, no es medición en vivo",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (ultimoReporte != null) {
                    val nivel = CalculosEngine.clasificarSaturacion(ultimoReporte.vehiculosEnEspera)
                    val antiguedad = CalculosEngine.calcularAntiguedadReporte(ultimoReporte.fechaHora)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChipNivelSaturacion(nivel = nivel)
                        EtiquetaOrigenDato(origen = ultimoReporte.origenDato)
                    }
                    Text(
                        text = "• Vehículos en espera: ${ultimoReporte.vehiculosEnEspera} vehículo(s)\n" +
                                "• Tiempo estimado de espera: ${ultimoReporte.esperaMinutos} minutos\n" +
                                "• Capturado: ${ultimoReporte.fechaHora} ($antiguedad)\n" +
                                "• Total de reportes de esta estación: ${todosReportesEstacion.size}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text(
                        text = "Sin reporte reciente",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = onIrASaturacion,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ir a Saturación y Tiempos de Espera")
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { onEditarEstacion(estacion.id) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Editar estación")
            }

            Button(
                onClick = { confirmarEliminacion = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Eliminar")
            }
        }
    }

    if (confirmarEliminacion) {
        DialogoConfirmarEliminacion(
            gasolinera = estacion,
            cantidadEvaluacionesAsociadas = evaluacionesEstacion.size,
            cantidadReportesAsociados = todosReportesEstacion.size,
            onConfirmar = {
                confirmarEliminacion = false
                GasolineraRepository.eliminarGasolineraEnCascada(estacion.id)
                onMostrarMensaje("Estación '${estacion.nombre}' eliminada en cascada correctamente.")
                onVolverACatalogo()
            },
            onCancelar = { confirmarEliminacion = false }
        )
    }
}

@Composable
private fun DetallePrecioFila(
    nombreCombustible: String,
    precio: Double?,
    promedio: Double?,
    activa: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = nombreCombustible, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (precio != null && precio > 0.0) {
                val promStr = if (promedio != null) " (Prom: ${CalculosEngine.formatearMonedaCorta(promedio)})" else ""
                Text(
                    text = "${CalculosEngine.formatearMoneda(precio)}$promStr",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Text(
                    text = "Combustible no disponible en esta estación",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (precio != null && precio > 0.0 && activa) {
            ChipSemaforoPrecio(semaforo = CalculosEngine.clasificarSemaforoPrecio(precio, promedio))
        } else if (!activa && precio != null) {
            Text(
                text = "Estación inactiva",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
