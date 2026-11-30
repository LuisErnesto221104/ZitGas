package com.example.gazosmart

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun AvisoPersistenciaBanner(
    cantidadGasolineras: Int,
    maxGasolineras: Int,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Aviso de persistencia",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Aviso: Datos volátiles en memoria ($cantidadGasolineras/$maxGasolineras estaciones)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Los datos se almacenan temporalmente durante la sesión.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
@Composable
fun EtiquetaOrigenDato(
    origen: OrigenDato,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = origen.etiqueta,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
@Composable
fun ChipSemaforoPrecio(
    semaforo: SemaforoPrecio?,
    modifier: Modifier = Modifier
) {
    if (semaforo == null) {
        Text(
            text = "Sin referencia",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = Color(semaforo.colorHex)
    ) {
        Text(
            text = semaforo.textoAccesible,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
@Composable
fun ChipNivelSaturacion(
    nivel: NivelSaturacion,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = Color(nivel.colorHex)
    ) {
        Text(
            text = "Saturación ${nivel.etiqueta} (${nivel.rangoTexto})",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
@Composable
fun EstadoVacioView(
    titulo: String,
    descripcion: String,
    modifier: Modifier = Modifier,
    textoBotonAccion: String? = null,
    onAccion: (() -> Unit)? = null
) {
    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = descripcion,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (textoBotonAccion != null && onAccion != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(onClick = onAccion) {
                    Text(textoBotonAccion)
                }
            }
        }
    }
}
@Composable
fun DialogoConfirmarEliminacion(
    gasolinera: Gasolinera,
    cantidadEvaluacionesAsociadas: Int,
    cantidadReportesAsociados: Int,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = {
            Text(
                text = "Confirmar eliminación",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "¿Desea eliminar la estación \"${gasolinera.nombre}\" (ID #${gasolinera.id})?\n\n" +
                        "Se eliminarán en cascada $cantidadEvaluacionesAsociadas evaluación(es) de servicio y " +
                        "$cantidadReportesAsociados reporte(s) de saturación asociados, compactando los arreglos en memoria sin dejar referencias huérfanas. Su ID (#${gasolinera.id}) no se reutilizará."
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmar,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("Eliminar en cascada")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onCancelar) {
                Text("Cancelar")
            }
        }
    )
}
@Composable
fun SelectorCalificacion1a5(
    etiqueta: String,
    valorActual: Int,
    onValorSeleccionado: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "$valorActual / 5",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (punto in 1..5) {
                val seleccionado = valorActual == punto
                if (seleccionado) {
                    Button(
                        onClick = { onValorSeleccionado(punto) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text(text = "$punto", fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onValorSeleccionado(punto) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text(text = "$punto")
                    }
                }
            }
        }
    }
}
@Composable
fun SelectorTipoCombustible(
    seleccionado: TipoCombustible,
    onSeleccionar: (TipoCombustible) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TipoCombustible.entries.forEach { tipo ->
            FilterChip(
                selected = seleccionado == tipo,
                onClick = { onSeleccionar(tipo) },
                label = { Text(tipo.etiqueta) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
@Composable
fun TarjetaGasolineraCatalogo(
    gasolinera: Gasolinera,
    promedioServicio: Double?,
    cantidadEvaluaciones: Int,
    ultimoReporte: ReporteSaturacion?,
    promedioRegular: Double?,
    promedioPremium: Double?,
    promedioDiesel: Double?,
    onVerDetalle: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onVerDetalle() }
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
                        text = gasolinera.nombre,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val marcaStr = if (gasolinera.marca.isNotBlank()) "${gasolinera.marca} • " else ""
                    Text(
                        text = "$marcaStr${gasolinera.municipio} • Desvío: ${CalculosEngine.formatearNumero(gasolinera.distanciaDesvioIdaKm)} km",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (gasolinera.activa) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (gasolinera.activa) "Activa" else "Inactiva",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CeldaPrecioResumen(
                    nombre = "Regular",
                    precio = gasolinera.precioRegular,
                    semaforo = if (gasolinera.activa) {
                        CalculosEngine.clasificarSemaforoPrecio(gasolinera.precioRegular, promedioRegular)
                    } else null
                )
                CeldaPrecioResumen(
                    nombre = "Premium",
                    precio = gasolinera.precioPremium,
                    semaforo = if (gasolinera.activa) {
                        CalculosEngine.clasificarSemaforoPrecio(gasolinera.precioPremium, promedioPremium)
                    } else null
                )
                CeldaPrecioResumen(
                    nombre = "Diésel",
                    precio = gasolinera.precioDiesel,
                    semaforo = if (gasolinera.activa) {
                        CalculosEngine.clasificarSemaforoPrecio(gasolinera.precioDiesel, promedioDiesel)
                    } else null
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val textoServ = if (promedioServicio != null) {
                    "Servicio: ${CalculosEngine.formatearUnDecimal(promedioServicio)}/5 ($cantidadEvaluaciones)"
                } else {
                    "Sin evaluaciones"
                }
                val textoSat = if (ultimoReporte != null) {
                    val nivel = CalculosEngine.clasificarSaturacion(ultimoReporte.vehiculosEnEspera)
                    "Espera: ${ultimoReporte.esperaMinutos} min (${nivel.etiqueta})"
                } else {
                    "Sin reporte"
                }
                Text(
                    text = "$textoServ • $textoSat",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Row {
                    IconButton(
                        onClick = onEditar,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar estación",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onEliminar,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar estación",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun CeldaPrecioResumen(
    nombre: String,
    precio: Double?,
    semaforo: SemaforoPrecio?
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = nombre,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (precio != null && precio > 0.0) {
            Text(
                text = CalculosEngine.formatearMonedaCorta(precio),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            if (semaforo != null) {
                ChipSemaforoPrecio(semaforo = semaforo)
            }
        } else {
            Text(
                text = "No disp.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SelectorEstacionLista(
    gasolineras: List<Gasolinera>,
    seleccionadaId: Int?,
    onSeleccionar: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        gasolineras.chunked(2).forEach { fila ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                fila.forEach { g ->
                    val seleccionada = g.id == seleccionadaId
                    FilterChip(
                        selected = seleccionada,
                        onClick = { onSeleccionar(g.id) },
                        label = {
                            Text(
                                text = g.nombre,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (fila.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
