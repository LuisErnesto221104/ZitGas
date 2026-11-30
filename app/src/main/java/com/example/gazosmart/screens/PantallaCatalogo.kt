package com.example.gazosmart.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gazosmart.*

@Composable
fun PantallaCatalogo(
    onVerDetalle: (Int) -> Unit,
    onAgregarNueva: () -> Unit,
    onEditarEstacion: (Int) -> Unit,
    onMostrarMensaje: (String) -> Unit
) {
    val gasolineras = GasolineraRepository.obtenerGasolineras()
    val evaluaciones = GasolineraRepository.obtenerEvaluaciones()

    var textoBusqueda by remember { mutableStateOf("") }
    var filtroCombustible by remember { mutableStateOf<TipoCombustible?>(null) }
    var filtroEstado by remember { mutableStateOf(FiltroEstado.TODAS) }
    var filtroSaturacion by remember { mutableStateOf(FiltroSaturacion.TODOS) }

    var estacionParaEliminar by remember { mutableStateOf<Gasolinera?>(null) }

    val promReg = CalculosEngine.calcularEstadisticasCombustible(gasolineras, TipoCombustible.REGULAR).precioPromedio
    val promPrem = CalculosEngine.calcularEstadisticasCombustible(gasolineras, TipoCombustible.PREMIUM).precioPromedio
    val promDie = CalculosEngine.calcularEstadisticasCombustible(gasolineras, TipoCombustible.DIESEL).precioPromedio

    val listaFiltrada = gasolineras.filter { g ->
        val coincideTexto = textoBusqueda.isBlank() ||
                g.nombre.contains(textoBusqueda.trim(), ignoreCase = true) ||
                g.municipio.contains(textoBusqueda.trim(), ignoreCase = true)

        val coincideCombustible = filtroCombustible == null || g.precioPorCombustible(filtroCombustible!!) != null

        val coincideEstado = when (filtroEstado) {
            FiltroEstado.TODAS -> true
            FiltroEstado.ACTIVAS -> g.activa
            FiltroEstado.INACTIVAS -> !g.activa
        }

        val ultimoReporte = GasolineraRepository.obtenerUltimoReporteEstacion(g.id)
        val coincideSaturacion = when (filtroSaturacion) {
            FiltroSaturacion.TODOS -> true
            FiltroSaturacion.SIN_REPORTE -> ultimoReporte == null
            FiltroSaturacion.BAJA -> ultimoReporte != null &&
                    CalculosEngine.clasificarSaturacion(ultimoReporte.vehiculosEnEspera) == NivelSaturacion.BAJA
            FiltroSaturacion.MEDIA -> ultimoReporte != null &&
                    CalculosEngine.clasificarSaturacion(ultimoReporte.vehiculosEnEspera) == NivelSaturacion.MEDIA
            FiltroSaturacion.ALTA -> ultimoReporte != null &&
                    CalculosEngine.clasificarSaturacion(ultimoReporte.vehiculosEnEspera) == NivelSaturacion.ALTA
        }

        coincideTexto && coincideCombustible && coincideEstado && coincideSaturacion
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = textoBusqueda,
                onValueChange = { textoBusqueda = it },
                label = { Text("Buscar por nombre o municipio") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (textoBusqueda.isNotEmpty()) {
                        IconButton(onClick = { textoBusqueda = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = filtroCombustible != null,
                    onClick = {
                        filtroCombustible = when (filtroCombustible) {
                            null -> TipoCombustible.REGULAR
                            TipoCombustible.REGULAR -> TipoCombustible.PREMIUM
                            TipoCombustible.PREMIUM -> TipoCombustible.DIESEL
                            TipoCombustible.DIESEL -> null
                        }
                    },
                    label = { Text("Comb.: ${filtroCombustible?.etiqueta ?: "Todos"}") }
                )

                FilterChip(
                    selected = filtroEstado != FiltroEstado.TODAS,
                    onClick = {
                        filtroEstado = when (filtroEstado) {
                            FiltroEstado.TODAS -> FiltroEstado.ACTIVAS
                            FiltroEstado.ACTIVAS -> FiltroEstado.INACTIVAS
                            FiltroEstado.INACTIVAS -> FiltroEstado.TODAS
                        }
                    },
                    label = { Text("Estado: ${filtroEstado.etiqueta}") }
                )

                FilterChip(
                    selected = filtroSaturacion != FiltroSaturacion.TODOS,
                    onClick = {
                        filtroSaturacion = when (filtroSaturacion) {
                            FiltroSaturacion.TODOS -> FiltroSaturacion.BAJA
                            FiltroSaturacion.BAJA -> FiltroSaturacion.MEDIA
                            FiltroSaturacion.MEDIA -> FiltroSaturacion.ALTA
                            FiltroSaturacion.ALTA -> FiltroSaturacion.SIN_REPORTE
                            FiltroSaturacion.SIN_REPORTE -> FiltroSaturacion.TODOS
                        }
                    },
                    label = { Text("Sat.: ${filtroSaturacion.etiqueta}") }
                )
            }

            Text(
                text = "Mostrando ${listaFiltrada.size} de ${gasolineras.size} estaciones",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (listaFiltrada.isEmpty()) {
                EstadoVacioView(
                    titulo = if (gasolineras.isEmpty()) "El catálogo está vacío (0/30)" else "Sin coincidencias para los filtros",
                    descripcion = if (gasolineras.isEmpty()) {
                        "No hay estaciones registradas en el arreglo en memoria. Presione el botón '+' para agregar una estación o restaure los datos semilla en Inicio."
                    } else {
                        "Ninguna estación coincide con la búsqueda o los filtros seleccionados."
                    },
                    textoBotonAccion = if (gasolineras.isEmpty()) "Restaurar datos semilla" else "Limpiar filtros",
                    onAccion = {
                        if (gasolineras.isEmpty()) {
                            GasolineraRepository.restaurarDatosSemilla()
                            onMostrarMensaje("Datos semilla restaurados.")
                        } else {
                            textoBusqueda = ""
                            filtroCombustible = null
                            filtroEstado = FiltroEstado.TODAS
                            filtroSaturacion = FiltroSaturacion.TODOS
                        }
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(listaFiltrada, key = { it.id }) { estacion ->
                        val evsEstacion = evaluaciones.filter { it.gasolineraId == estacion.id }
                        val promedioServicio = CalculosEngine.calcularPromedioServicioEstacion(evsEstacion)
                        val ultimoReporte = GasolineraRepository.obtenerUltimoReporteEstacion(estacion.id)

                        TarjetaGasolineraCatalogo(
                            gasolinera = estacion,
                            promedioServicio = promedioServicio,
                            cantidadEvaluaciones = evsEstacion.size,
                            ultimoReporte = ultimoReporte,
                            promedioRegular = promReg,
                            promedioPremium = promPrem,
                            promedioDiesel = promDie,
                            onVerDetalle = { onVerDetalle(estacion.id) },
                            onEditar = { onEditarEstacion(estacion.id) },
                            onEliminar = { estacionParaEliminar = estacion }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                if (GasolineraRepository.cantidadGasolineras >= GasolineraRepository.MAX_GASOLINERAS) {
                    onMostrarMensaje("Capacidad máxima alcanzada (30/30 estaciones). No se permiten más registros.")
                } else {
                    onAgregarNueva()
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Registrar estación")
        }
    }

    estacionParaEliminar?.let { est ->
        val numEvs = GasolineraRepository.obtenerEvaluacionesPorEstacion(est.id).size
        val numReps = GasolineraRepository.obtenerReportesPorEstacion(est.id).size
        DialogoConfirmarEliminacion(
            gasolinera = est,
            cantidadEvaluacionesAsociadas = numEvs,
            cantidadReportesAsociados = numReps,
            onConfirmar = {
                val nombreEliminada = est.nombre
                val idEliminada = est.id
                GasolineraRepository.eliminarGasolineraEnCascada(idEliminada)
                estacionParaEliminar = null
                onMostrarMensaje("Estación '$nombreEliminada' (#$idEliminada) y sus registros asociados fueron eliminados.")
            },
            onCancelar = { estacionParaEliminar = null }
        )
    }
}
