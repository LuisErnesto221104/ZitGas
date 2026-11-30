package com.example.gazosmart

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class ExampleUnitTest {
    @Before
    fun setUp() {
        GasolineraRepository.restaurarDatosSemilla()
    }

    @Test
    fun view1_inicioYEstadisticas_verificaDatosSemillaYContadores() {
        val gasolineras = GasolineraRepository.obtenerGasolineras()
        assertEquals(6, gasolineras.size)
        assertEquals(5, gasolineras.count { it.activa })
        assertEquals(1, gasolineras.count { !it.activa })
        val mejorEvaluada = CalculosEngine.obtenerEstacionesMejorEvaluadas(
            gasolineras = gasolineras,
            todasEvaluaciones = GasolineraRepository.obtenerEvaluaciones(),
            soloActivas = true
        )
        assertNotNull(mejorEvaluada)
        assertEquals(1, mejorEvaluada!!.estacionesEmpatadas.size)
        assertEquals("Estación C - Servicio Express", mejorEvaluada.estacionesEmpatadas.first().nombre)
        assertEquals(4.8333, mejorEvaluada.promedioMaximo, 0.01)
    }

    @Test
    fun view2_catalogo_busquedaIgnorandoMayusculasYEliminacionEnCascada() {
        val consulta = "rUtA nOrTe"
        val coincidencias = GasolineraRepository.obtenerGasolineras().filter {
            it.nombre.contains(consulta, ignoreCase = true) ||
                    it.municipio.contains(consulta, ignoreCase = true)
        }
        assertEquals(1, coincidencias.size)
        assertEquals(1, coincidencias.first().id)
        val evsAntes = GasolineraRepository.obtenerEvaluacionesPorEstacion(1).size
        val repsAntes = GasolineraRepository.obtenerReportesPorEstacion(1).size
        assertTrue(evsAntes > 0)
        assertTrue(repsAntes > 0)
        val eliminada = GasolineraRepository.eliminarGasolineraEnCascada(1)
        assertTrue(eliminada)
        assertNull(GasolineraRepository.obtenerGasolineraPorId(1))
        assertEquals(5, GasolineraRepository.cantidadGasolineras)
        assertEquals(0, GasolineraRepository.obtenerEvaluacionesPorEstacion(1).size)
        assertEquals(0, GasolineraRepository.obtenerReportesPorEstacion(1).size)
        val nueva = GasolineraRepository.agregarGasolinera(
            nombre = "Estación Nueva Post-Eliminación",
            marca = "Pemex",
            direccion = "Av. Siempre Viva 100",
            municipio = "Monterrey",
            precioRegular = 23.50,
            precioPremium = null,
            precioDiesel = null,
            distanciaDesvioIdaKm = 1.0,
            activa = true
        ).getOrThrow()
        assertEquals(7, nueva.id)
    }

    @Test
    fun view4_formulario_validacionesAltaUnCombustibleYEdicionSinDuplicar() {
        val errVacio = GasolineraRepository.validarDatosGasolinera(
            nombre = "   ",
            direccion = "Calle 1",
            municipio = "Monterrey",
            precioRegularTexto = "23.50",
            precioPremiumTexto = "",
            precioDieselTexto = "",
            desvioTexto = "1.0"
        )
        assertNotNull(errVacio)
        val errPrecioCero = GasolineraRepository.validarDatosGasolinera(
            nombre = "Estación Test",
            direccion = "Calle 1",
            municipio = "Monterrey",
            precioRegularTexto = "0",
            precioPremiumTexto = "",
            precioDieselTexto = "",
            desvioTexto = "1.0"
        )
        assertNotNull(errPrecioCero)
        val errPrecioNegativo = GasolineraRepository.validarDatosGasolinera(
            nombre = "Estación Test",
            direccion = "Calle 1",
            municipio = "Monterrey",
            precioRegularTexto = "-22.5",
            precioPremiumTexto = "",
            precioDieselTexto = "",
            desvioTexto = "1.0"
        )
        assertNotNull(errPrecioNegativo)
        val creada = GasolineraRepository.agregarGasolinera(
            nombre = "Estación Un Combustible",
            marca = "Total",
            direccion = "Av. Sur 55",
            municipio = "San Pedro",
            precioRegular = null,
            precioPremium = 25.30,
            precioDiesel = null,
            distanciaDesvioIdaKm = 2.0,
            activa = true
        ).getOrThrow()
        assertNull(creada.precioRegular)
        assertEquals(25.30, creada.precioPremium!!, 0.001)
        assertNull(creada.precioDiesel)
        assertEquals(OrigenDato.OBSERVACION_USUARIO, creada.origenDato)
        val totalAntesEdicion = GasolineraRepository.cantidadGasolineras
        val editada = GasolineraRepository.actualizarGasolinera(
            id = 2,
            nombre = "Estación B Modificada",
            marca = "Mobil",
            direccion = "Av. Universidad 420",
            municipio = "Monterrey",
            precioRegular = 23.65,
            precioPremium = 25.10,
            precioDiesel = 24.95,
            distanciaDesvioIdaKm = 1.2,
            activa = true
        ).getOrThrow()
        assertEquals(totalAntesEdicion, GasolineraRepository.cantidadGasolineras)
        assertEquals(2, editada.id)
        assertEquals("Estación B Modificada", GasolineraRepository.obtenerGasolineraPorId(2)?.nombre)
        assertEquals(OrigenDato.OBSERVACION_USUARIO, editada.origenDato)
    }

    @Test
    fun view5_rankings_minMaxPromedioEmpatesExcluyendoInactivasYSemaforo() {
        val gasolineras = GasolineraRepository.obtenerGasolineras()
        val statReg = CalculosEngine.calcularEstadisticasCombustible(gasolineras, TipoCombustible.REGULAR)
        assertEquals(5, statReg.cantidadEstacionesValidas)
        assertEquals(23.20, statReg.precioMinimo!!, 0.001)
        assertEquals(24.10, statReg.precioMaximo!!, 0.001)
        assertEquals(23.62, statReg.precioPromedio!!, 0.001)
        assertEquals(2, statReg.estacionesMinimo.size)
        assertTrue(statReg.estacionesMinimo.any { it.id == 1 })
        assertTrue(statReg.estacionesMinimo.any { it.id == 4 })
        assertEquals(
            SemaforoPrecio.AMARILLO,
            CalculosEngine.clasificarSemaforoPrecio(23.20, statReg.precioPromedio)
        )
        assertEquals(
            SemaforoPrecio.ROJO,
            CalculosEngine.clasificarSemaforoPrecio(24.10, statReg.precioPromedio)
        )
        assertEquals(
            SemaforoPrecio.VERDE,
            CalculosEngine.clasificarSemaforoPrecio(23.00, statReg.precioPromedio)
        )
    }

    @Test
    fun view6_evaluaciones_promedioIndividualGeneralYSinEvaluaciones() {
        val evsEstD = GasolineraRepository.obtenerEvaluacionesPorEstacion(4)
        assertTrue(evsEstD.isEmpty())
        assertNull(CalculosEngine.calcularPromedioServicioEstacion(evsEstD))
        GasolineraRepository.agregarEvaluacion(4, 5, 4, 3, "Primera").getOrThrow()
        GasolineraRepository.agregarEvaluacion(4, 5, 5, 5, "Segunda").getOrThrow()
        val nuevasEvsD = GasolineraRepository.obtenerEvaluacionesPorEstacion(4)
        assertEquals(2, nuevasEvsD.size)
        val promD = CalculosEngine.calcularPromedioServicioEstacion(nuevasEvsD)
        assertNotNull(promD)
        assertEquals(4.5, promD!!, 0.001)
    }

    @Test
    fun view7_saturacion_clasificacionBajaMediaAltaYAntiguedad() {
        assertEquals(NivelSaturacion.BAJA, CalculosEngine.clasificarSaturacion(0))
        assertEquals(NivelSaturacion.BAJA, CalculosEngine.clasificarSaturacion(2))
        assertEquals(NivelSaturacion.MEDIA, CalculosEngine.clasificarSaturacion(3))
        assertEquals(NivelSaturacion.MEDIA, CalculosEngine.clasificarSaturacion(5))
        assertEquals(NivelSaturacion.ALTA, CalculosEngine.clasificarSaturacion(6))
        assertEquals(NivelSaturacion.ALTA, CalculosEngine.clasificarSaturacion(10))
        assertNull(GasolineraRepository.obtenerUltimoReporteEstacion(5))

        val rep = GasolineraRepository.agregarReporteSaturacion(5, 4, 7).getOrThrow()
        assertEquals(NivelSaturacion.MEDIA, CalculosEngine.clasificarSaturacion(rep.vehiculosEnEspera))
        assertTrue(CalculosEngine.calcularAntiguedadReporte(rep.fechaHora).startsWith("hace"))
    }

    @Test
    fun view8_calculadoraYComparadorDesvios_formulasExactas() {
        val costoCarga = CalculosEngine.calcularCostoCarga(20.0, 23.20)
        assertEquals(464.00, costoCarga, 0.001)
        assertEquals("$464.00 MXN", CalculosEngine.formatearMoneda(costoCarga))
        val listaConRendimientoCero = CalculosEngine.compararDesvios(
            gasolineras = GasolineraRepository.obtenerGasolineras(),
            combustible = TipoCombustible.REGULAR,
            litros = 20.0,
            rendimientoKmL = 0.0
        )
        assertTrue(listaConRendimientoCero.isEmpty())
        val comparativa = CalculosEngine.compararDesvios(
            gasolineras = GasolineraRepository.obtenerGasolineras(),
            combustible = TipoCombustible.REGULAR,
            litros = 20.0,
            rendimientoKmL = 12.0
        )
        assertEquals(5, comparativa.size)
        val primero = comparativa.first()
        assertEquals(2, primero.gasolinera.id)
        assertEquals(477.95, primero.costoTotalEstimado, 0.01)
    }

    @Test
    fun view9_recomendacionesYCapacidadAgotadaYSinDatos() {
        val recEspera = CalculosEngine.generarRecomendacion(
            criterio = CriterioRecomendacion.MENOR_ESPERA,
            gasolineras = GasolineraRepository.obtenerGasolineras(),
            evaluaciones = GasolineraRepository.obtenerEvaluaciones(),
            obtenerUltimoReporte = { GasolineraRepository.obtenerUltimoReporteEstacion(it) },
            combustible = TipoCombustible.REGULAR,
            litros = 20.0,
            rendimientoKmL = 12.0
        )
        assertTrue(recEspera.hayDatosSuficientes)
        assertEquals(3, recEspera.estacionesSugeridas.first().id)
        GasolineraRepository.limpiarEvaluacionesYReportesParaPrueba()
        val recSinAtencion = CalculosEngine.generarRecomendacion(
            criterio = CriterioRecomendacion.MEJOR_ATENCION,
            gasolineras = GasolineraRepository.obtenerGasolineras(),
            evaluaciones = GasolineraRepository.obtenerEvaluaciones(),
            obtenerUltimoReporte = { GasolineraRepository.obtenerUltimoReporteEstacion(it) },
            combustible = TipoCombustible.REGULAR,
            litros = 20.0,
            rendimientoKmL = 12.0
        )
        assertFalse(recSinAtencion.hayDatosSuficientes)
        assertEquals("Sin información suficiente", recSinAtencion.valorDestacado)
        GasolineraRepository.llenarCapacidadGasolinerasParaPrueba()
        assertEquals(30, GasolineraRepository.cantidadGasolineras)
        val intento31 = GasolineraRepository.agregarGasolinera(
            nombre = "Estación 31",
            marca = "Pemex",
            direccion = "Calle 31",
            municipio = "Monterrey",
            precioRegular = 23.0,
            precioPremium = null,
            precioDiesel = null,
            distanciaDesvioIdaKm = 1.0,
            activa = true
        )
        assertTrue(intento31.isFailure)
        GasolineraRepository.vaciarTodoParaPrueba()
        assertEquals(0, GasolineraRepository.cantidadGasolineras)
        assertTrue(GasolineraRepository.obtenerGasolineras().isEmpty())
    }
}
