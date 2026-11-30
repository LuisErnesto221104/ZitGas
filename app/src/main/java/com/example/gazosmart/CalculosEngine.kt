package com.example.gazosmart

import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

object CalculosEngine {
    private const val EPSILON = 0.0001

    fun calcularCostoCarga(litros: Double, precioPorLitro: Double): Double {
        return litros * precioPorLitro
    }
    fun calcularDistanciaExtraTotal(desvioIdaKm: Double): Double {
        return desvioIdaKm * 2.0
    }

    fun calcularLitrosConsumidosDesvio(distanciaExtraTotalKm: Double, rendimientoKmL: Double): Double {
        return distanciaExtraTotalKm / rendimientoKmL
    }
    fun calcularCostoExtraDesvio(litrosConsumidosDesvio: Double, precioPorLitro: Double): Double {
        return litrosConsumidosDesvio * precioPorLitro
    }
    fun calcularCostoTotalEstimado(costoCarga: Double, costoExtraDesvio: Double): Double {
        return costoCarga + costoExtraDesvio
    }
    fun calcularCalificacionIndividual(atencion: Int, limpieza: Int, rapidez: Int): Double {
        return (atencion + limpieza + rapidez) / 3.0
    }
    fun calcularCalificacionIndividual(ev: EvaluacionServicio): Double {
        return calcularCalificacionIndividual(ev.atencion, ev.limpieza, ev.rapidez)
    }

    fun calcularPromedioServicioEstacion(evaluacionesEstacion: List<EvaluacionServicio>): Double? {
        if (evaluacionesEstacion.isEmpty()) return null
        var suma = 0.0
        for (ev in evaluacionesEstacion) {
            suma += calcularCalificacionIndividual(ev)
        }
        return suma / evaluacionesEstacion.size
    }

    fun obtenerEstacionesMejorEvaluadas(
        gasolineras: List<Gasolinera>,
        todasEvaluaciones: List<EvaluacionServicio>,
        soloActivas: Boolean = true
    ): MejorEvaluadaResultado? {
        val candidatas = if (soloActivas) gasolineras.filter { it.activa } else gasolineras
        var maxPromedio: Double? = null
        val empatadas = ArrayList<Gasolinera>()
        for (estacion in candidatas) {
            val evs = todasEvaluaciones.filter { it.gasolineraId == estacion.id }
            val promedio = calcularPromedioServicioEstacion(evs)
            if (promedio != null) {
                if (maxPromedio == null || promedio > maxPromedio + EPSILON) {
                    maxPromedio = promedio
                    empatadas.clear()
                    empatadas.add(estacion)
                } else if (abs(promedio - maxPromedio) <= EPSILON) {
                    empatadas.add(estacion)
                }
            }
        }
        return if (maxPromedio != null && empatadas.isNotEmpty()) {
            MejorEvaluadaResultado(maxPromedio, empatadas)
        } else {
            null
        }
    }

    fun calcularEstadisticasCombustible(
        gasolineras: List<Gasolinera>,
        combustible: TipoCombustible
    ): EstadisticaCombustible {
        val validas = ArrayList<Pair<Gasolinera, Double>>()
        for (g in gasolineras) {
            if (g.activa) {
                val precio = g.precioPorCombustible(combustible)
                if (precio != null && precio > 0.0) {
                    validas.add(Pair(g, precio))
                }
            }
        }
        if (validas.isEmpty()) {
            return EstadisticaCombustible(
                combustible = combustible,
                cantidadEstacionesValidas = 0,
                precioMinimo = null,
                estacionesMinimo = emptyList(),
                precioMaximo = null,
                estacionesMaximo = emptyList(),
                precioPromedio = null
            )
        }
        var minPrecio = validas[0].second
        var maxPrecio = validas[0].second
        var suma = 0.0
        for (par in validas) {
            val p = par.second
            if (p < minPrecio - EPSILON) minPrecio = p
            if (p > maxPrecio + EPSILON) maxPrecio = p
            suma += p
        }
        val promedio = suma / validas.size
        val empatadasMinimo = ArrayList<Gasolinera>()
        val empatadasMaximo = ArrayList<Gasolinera>()
        for (par in validas) {
            if (abs(par.second - minPrecio) <= EPSILON) {
                empatadasMinimo.add(par.first)
            }
            if (abs(par.second - maxPrecio) <= EPSILON) {
                empatadasMaximo.add(par.first)
            }
        }
        return EstadisticaCombustible(
            combustible = combustible,
            cantidadEstacionesValidas = validas.size,
            precioMinimo = minPrecio,
            estacionesMinimo = empatadasMinimo,
            precioMaximo = maxPrecio,
            estacionesMaximo = empatadasMaximo,
            precioPromedio = promedio
        )
    }

    fun clasificarSemaforoPrecio(precioEstacion: Double?, promedioCombustible: Double?): SemaforoPrecio? {
        if (precioEstacion == null || precioEstacion <= 0.0 || promedioCombustible == null || promedioCombustible <= 0.0) {
            return null
        }
        val limiteInferior = promedioCombustible * 0.98
        val limiteSuperior = promedioCombustible * 1.02
        return when {
            precioEstacion < limiteInferior - EPSILON -> SemaforoPrecio.VERDE
            precioEstacion > limiteSuperior + EPSILON -> SemaforoPrecio.ROJO
            else -> SemaforoPrecio.AMARILLO
        }
    }
    fun clasificarSaturacion(vehiculosEnEspera: Int): NivelSaturacion {
        return when {
            vehiculosEnEspera <= 2 -> NivelSaturacion.BAJA
            vehiculosEnEspera <= 5 -> NivelSaturacion.MEDIA
            else -> NivelSaturacion.ALTA
        }
    }
    fun parsearFechaHoraMs(fechaHora: String): Long? {
        return try {
            val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            formato.isLenient = false
            formato.parse(fechaHora)?.time
        } catch (e: Exception) {
            null
        }
    }
    fun calcularAntiguedadReporte(fechaHora: String, ahoraMs: Long = System.currentTimeMillis()): String {
        val fechaMs = parsearFechaHoraMs(fechaHora) ?: return "Fecha: $fechaHora"
        val diffMs = (ahoraMs - fechaMs).coerceAtLeast(0L)
        val minutos = diffMs / 60_000L
        val horas = minutos / 60L
        val dias = horas / 24L
        return when {
            minutos < 1L -> "hace 0 min"
            minutos < 60L -> "hace $minutos min"
            horas < 24L -> "hace $horas h"
            else -> "hace $dias días"
        }
    }
    fun compararDesvios(
        gasolineras: List<Gasolinera>,
        combustible: TipoCombustible,
        litros: Double,
        rendimientoKmL: Double
    ): List<ResultadoDesvio> {
        if (litros <= 0.0 || rendimientoKmL <= 0.0) return emptyList()
        val preliminares = ArrayList<ResultadoDesvio>()
        for (g in gasolineras) {
            if (!g.activa) continue
            val precio = g.precioPorCombustible(combustible) ?: continue

            val costoCarga = calcularCostoCarga(litros, precio)
            val distanciaExtraTotal = calcularDistanciaExtraTotal(g.distanciaDesvioIdaKm)
            val litrosDesvio = calcularLitrosConsumidosDesvio(distanciaExtraTotal, rendimientoKmL)
            val costoExtraDesvio = calcularCostoExtraDesvio(litrosDesvio, precio)
            val costoTotal = calcularCostoTotalEstimado(costoCarga, costoExtraDesvio)
            preliminares.add(
                ResultadoDesvio(
                    gasolinera = g,
                    precioLitro = precio,
                    litrosSolicitados = litros,
                    rendimientoKmL = rendimientoKmL,
                    costoCarga = costoCarga,
                    distanciaExtraTotalKm = distanciaExtraTotal,
                    litrosConsumidosDesvio = litrosDesvio,
                    costoExtraDesvio = costoExtraDesvio,
                    costoTotalEstimado = costoTotal,
                    posicionRanking = 1,
                    tieneEmpate = false
                )
            )
        }
        val ordenados = preliminares.sortedBy { it.costoTotalEstimado }
        val resultadoFinal = ArrayList<ResultadoDesvio>(ordenados.size)
        var posicionActual = 1
        for (i in ordenados.indices) {
            val item = ordenados[i]
            if (i > 0) {
                val anterior = ordenados[i - 1]
                if (abs(item.costoTotalEstimado - anterior.costoTotalEstimado) > EPSILON) {
                    posicionActual = i + 1
                }
            }
            val empataConOtro = ordenados.count {
                abs(it.costoTotalEstimado - item.costoTotalEstimado) <= EPSILON
            } > 1
            resultadoFinal.add(
                item.copy(
                    posicionRanking = posicionActual,
                    tieneEmpate = empataConOtro
                )
            )
        }
        return resultadoFinal
    }
    fun generarRecomendacion(
        criterio: CriterioRecomendacion,
        gasolineras: List<Gasolinera>,
        evaluaciones: List<EvaluacionServicio>,
        obtenerUltimoReporte: (Int) -> ReporteSaturacion?,
        combustible: TipoCombustible,
        litros: Double,
        rendimientoKmL: Double
    ): ResultadoRecomendacion {
        val activas = gasolineras.filter { it.activa }
        if (activas.isEmpty()) {
            return ResultadoRecomendacion(
                criterio = criterio,
                hayDatosSuficientes = false,
                estacionesSugeridas = emptyList(),
                valorDestacado = "Sin información suficiente",
                explicacionDetallada = "Sin información suficiente: no existen estaciones activas registradas en el catálogo para evaluar este criterio."
            )
        }
        return when (criterio) {
            CriterioRecomendacion.MENOR_PRECIO -> {
                val stat = calcularEstadisticasCombustible(activas, combustible)
                val minPrecio = stat.precioMinimo
                if (minPrecio == null || stat.estacionesMinimo.isEmpty()) {
                    ResultadoRecomendacion(
                        criterio = criterio,
                        hayDatosSuficientes = false,
                        estacionesSugeridas = emptyList(),
                        valorDestacado = "Sin información suficiente",
                        explicacionDetallada = "Sin información suficiente: ninguna estación activa cuenta con precio registrado para ${combustible.etiqueta}."
                    )
                } else {
                    val nombres = stat.estacionesMinimo.joinToString(", ") { "${it.nombre} (#${it.id})" }
                    val textoEmpate = if (stat.estacionesMinimo.size > 1) {
                        "Se detectó un empate entre ${stat.estacionesMinimo.size} estaciones activas."
                    } else {
                        "Es la estación activa con la tarifa más baja disponible."
                    }
                    val promTexto = stat.precioPromedio?.let { formatearMoneda(it) } ?: "N/A"
                    ResultadoRecomendacion(
                        criterio = criterio,
                        hayDatosSuficientes = true,
                        estacionesSugeridas = stat.estacionesMinimo,
                        valorDestacado = "${formatearMoneda(minPrecio)} / L (${combustible.etiqueta})",
                        explicacionDetallada = "Criterio elegido: Menor precio por litro en ${combustible.etiqueta}.\n" +
                                "• Estación(es) sugerida(s): $nombres.\n" +
                                "• Precio mínimo encontrado: ${formatearMoneda(minPrecio)} por litro (frente al promedio general de $promTexto/L entre ${stat.cantidadEstacionesValidas} estaciones activas).\n" +
                                "• Nota: $textoEmpate Se excluyeron estaciones inactivas."
                    )
                }
            }
            CriterioRecomendacion.MENOR_COSTO_ESTIMADO -> {
                if (litros <= 0.0 || rendimientoKmL <= 0.0) {
                    ResultadoRecomendacion(
                        criterio = criterio,
                        hayDatosSuficientes = false,
                        estacionesSugeridas = emptyList(),
                        valorDestacado = "Sin información suficiente",
                        explicacionDetallada = "Sin información suficiente: ingrese una cantidad de litros (> 0) y un rendimiento (> 0 km/L) válidos para calcular el costo total con desvío."
                    )
                } else {
                    val comparativa = compararDesvios(activas, combustible, litros, rendimientoKmL)
                    if (comparativa.isEmpty()) {
                        ResultadoRecomendacion(
                            criterio = criterio,
                            hayDatosSuficientes = false,
                            estacionesSugeridas = emptyList(),
                            valorDestacado = "Sin información suficiente",
                            explicacionDetallada = "Sin información suficiente: no hay estaciones activas que vendan ${combustible.etiqueta}."
                        )
                    } else {
                        val mejorCosto = comparativa.first().costoTotalEstimado
                        val mejores = comparativa.filter { abs(it.costoTotalEstimado - mejorCosto) <= EPSILON }
                        val estacionesGanadoras = mejores.map { it.gasolinera }
                        val desglose = mejores.joinToString("\n") {
                            "• ${it.gasolinera.nombre}: Carga ${formatearMoneda(it.costoCarga)} (${formatearNumero(litros)} L × ${formatearMoneda(it.precioLitro)}) + Desvío ${formatearMoneda(it.costoExtraDesvio)} (${formatearNumero(it.distanciaExtraTotalKm)} km ida y vuelta)"
                        }
                        ResultadoRecomendacion(
                            criterio = criterio,
                            hayDatosSuficientes = true,
                            estacionesSugeridas = estacionesGanadoras,
                            valorDestacado = "Costo total estimado: ${formatearMoneda(mejorCosto)}",
                            explicacionDetallada = "Para ${formatearNumero(litros)} L de ${combustible.etiqueta} con rendimiento de ${formatearNumero(rendimientoKmL)} km/L:\n$desglose"
                        )
                    }
                }
            }
            CriterioRecomendacion.MEJOR_ATENCION -> {
                val resultadoMejor = obtenerEstacionesMejorEvaluadas(activas, evaluaciones, soloActivas = true)
                if (resultadoMejor == null) {
                    ResultadoRecomendacion(
                        criterio = criterio,
                        hayDatosSuficientes = false,
                        estacionesSugeridas = emptyList(),
                        valorDestacado = "Sin información suficiente",
                        explicacionDetallada = "Sin información suficiente: ninguna de las estaciones activas tiene evaluaciones de servicio registradas todavía. (No se asigna 0 a estaciones sin evaluaciones)."
                    )
                } else {
                    val detalleEstaciones = resultadoMejor.estacionesEmpatadas.joinToString("\n") { est ->
                        val cant = evaluaciones.count { it.gasolineraId == est.id }
                        "  - ${est.nombre} (#${est.id}): promedio ${formatearUnDecimal(resultadoMejor.promedioMaximo)} / 5.0 basado en $cant evaluación(es)."
                    }
                    ResultadoRecomendacion(
                        criterio = criterio,
                        hayDatosSuficientes = true,
                        estacionesSugeridas = resultadoMejor.estacionesEmpatadas,
                        valorDestacado = "Promedio: ${formatearUnDecimal(resultadoMejor.promedioMaximo)} / 5.0",
                        explicacionDetallada = "Criterio elegido: Mejor atención y calidad de servicio (promedio de atención, limpieza y rapidez).\n" +
                                "• Resultado calculado:\n$detalleEstaciones\n" +
                                "• Se omitieron estaciones inactivas y estaciones sin evaluaciones."
                    )
                }
            }
            CriterioRecomendacion.MENOR_ESPERA -> {
                val conReporte = ArrayList<Pair<Gasolinera, ReporteSaturacion>>()
                for (est in activas) {
                    val ultimo = obtenerUltimoReporte(est.id)
                    if (ultimo != null) {
                        conReporte.add(Pair(est, ultimo))
                    }
                }
                if (conReporte.isEmpty()) {
                    ResultadoRecomendacion(
                        criterio = criterio,
                        hayDatosSuficientes = false,
                        estacionesSugeridas = emptyList(),
                        valorDestacado = "Sin información suficiente",
                        explicacionDetallada = "Sin información suficiente: ninguna estación activa cuenta con reportes manuales de saturación registrados."
                    )
                } else {
                    val minMinutos = conReporte.minOf { it.second.esperaMinutos }
                    val empatadas = conReporte.filter { it.second.esperaMinutos == minMinutos }
                    val detalle = empatadas.joinToString("\n") { (est, rep) ->
                        val nivel = clasificarSaturacion(rep.vehiculosEnEspera)
                        "  - ${est.nombre} (#${est.id}): ${rep.esperaMinutos} min de espera, ${rep.vehiculosEnEspera} vehículo(s) en fila (Saturación ${nivel.etiqueta}), capturado el ${rep.fechaHora} (${calcularAntiguedadReporte(rep.fechaHora)})."
                    }
                    ResultadoRecomendacion(
                        criterio = criterio,
                        hayDatosSuficientes = true,
                        estacionesSugeridas = empatadas.map { it.first },
                        valorDestacado = "$minMinutos min de espera",
                        explicacionDetallada = "Criterio elegido: Menor tiempo de espera según el reporte MÁS RECIENTE de cada estación activa.\n" +
                                "• Observaciones manuales utilizadas:\n$detalle\n" +
                                "• Aviso: Basado en observaciones manuales capturadas por usuarios, no es medición en vivo."
                    )
                }
            }
        }
    }

    fun formatearMoneda(valor: Double): String {
        return String.format(Locale.US, "$%.2f MXN", valor)
    }
    fun formatearMonedaCorta(valor: Double): String {
        return String.format(Locale.US, "$%.2f", valor)
    }
    fun formatearUnDecimal(valor: Double): String {
        return String.format(Locale.US, "%.1f", valor)
    }
    fun formatearNumero(valor: Double): String {
        return String.format(Locale.US, "%.2f", valor)
    }
}
