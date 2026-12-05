package com.example.gazosmart

import com.example.gazosmart.data.api.CreApiService
import com.example.gazosmart.data.api.OsrmRoutingService
import com.example.gazosmart.data.room.toDomain
import com.example.gazosmart.data.room.toEntity
import com.example.gazosmart.data.sensors.SensoresDispositivoHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZitGasUnitTest {

    @Test
    fun haversine_mismoPuntoEsCero() {
        val dist = CreApiService.calcularDistanciaKm(19.4361, -100.3574, 19.4361, -100.3574)
        assertEquals(0.0, dist, 0.001)
    }

    @Test
    fun haversine_zitacuaroAMorelia() {
        val dist = CreApiService.calcularDistanciaKm(19.4361, -100.3574, 19.7060, -101.1950)
        assertTrue("Distancia esperada ~92.8 km, obtenida $dist", dist in 90.0..95.0)
    }

    @Test
    fun haversine_zitacuaroACdmx() {
        val dist = CreApiService.calcularDistanciaKm(19.4361, -100.3574, 19.4326, -99.1332)
        assertTrue("Distancia esperada ~128.3 km, obtenida $dist", dist in 125.0..132.0)
    }

    @Test
    fun roomMapper_gasolineraIdaYVueltaConservaCamposApi() {
        val original = Gasolinera(
            id = 42,
            nombre = "SERVICIO ZITACUARO SA DE CV",
            marca = "Pemex",
            direccion = "Coords: 19.43610, -100.35740 • CRE: PL/1234/EXP/ES/2015",
            municipio = "Zitácuaro, Mich.",
            precioRegular = 23.49,
            precioPremium = 25.89,
            precioDiesel = 24.99,
            distanciaDesvioIdaKm = 1.4,
            activa = true,
            esDatoSemilla = false,
            placeIdCre = 11703,
            creId = "PL/1234/EXP/ES/2015",
            latitud = 19.4361,
            longitud = -100.3574,
            esDatoApi = true
        )

        val reconstruida = original.toEntity().toDomain()
        assertEquals(original, reconstruida)
        assertEquals(OrigenDato.DATO_API_CRE, reconstruida.origenDato)
    }

    @Test
    fun roomMapper_evaluacionYReporteIdaYVuelta() {
        val ev = EvaluacionServicio(1, 42, 5, 4, 5, "Excelente", "30/11/2026 18:00", false)
        assertEquals(ev, ev.toEntity().toDomain())

        val rep = ReporteSaturacion(2, 42, 3, 5, "30/11/2026 18:05", false)
        assertEquals(rep, rep.toEntity().toDomain())
    }

    @Test
    fun calculosEngine_estadisticasCombustible() {
        val estaciones = listOf(
            Gasolinera(1, "Est 1", "Pemex", "Dir 1", "Zitácuaro", 22.00, 25.00, null, 1.0, true),
            Gasolinera(2, "Est 2", "Mobil", "Dir 2", "Zitácuaro", 24.00, 26.00, 25.00, 2.0, true),
            Gasolinera(3, "Est 3", "Shell", "Dir 3", "Zitácuaro", 23.00, null, 24.00, 0.5, true)
        )
        val stat = CalculosEngine.calcularEstadisticasCombustible(estaciones, TipoCombustible.REGULAR)
        assertEquals(3, stat.cantidadEstacionesValidas)
        assertEquals(22.00, stat.precioMinimo!!, 0.001)
        assertEquals(24.00, stat.precioMaximo!!, 0.001)
        assertEquals(23.00, stat.precioPromedio!!, 0.001)
    }

    @Test
    fun validacionGasolinera_detectaErroresYAceptaValidos() {
        assertNotNull(
            GasolineraRepository.validarDatosGasolinera("", "Dir", "Mun", "23.5", "", "", "1.0")
        )
        assertNotNull(
            GasolineraRepository.validarDatosGasolinera("Est", "Dir", "Mun", "-5", "", "", "1.0")
        )
        assertNotNull(
            GasolineraRepository.validarDatosGasolinera("Est", "Dir", "Mun", "23.5", "", "", "-1.0")
        )
        assertNull(
            GasolineraRepository.validarDatosGasolinera("Est", "Dir", "Mun", "23.5", "25.9", "", "1.2")
        )
    }

    @Test
    fun sensoresHelper_rumboGeodesicoYCardinal() {
        // Zitácuaro hacia CDMX (hacia el Este ~90°)
        val rumboEste = SensoresDispositivoHelper.calcularRumboGrados(19.4361, -100.3574, 19.4326, -99.1332)
        assertTrue("Rumbo esperado ~90°, obtenido $rumboEste", rumboEste in 85..95)
        assertEquals("E", SensoresDispositivoHelper.direccionCardinal(rumboEste))

        // Zitácuaro hacia Morelia (hacia el Oeste-Noroeste ~289°)
        val rumboOeste = SensoresDispositivoHelper.calcularRumboGrados(19.4361, -100.3574, 19.7060, -101.1950)
        assertTrue("Rumbo esperado ~289°, obtenido $rumboOeste", rumboOeste in 280..300)
        assertEquals("O", SensoresDispositivoHelper.direccionCardinal(270))
    }

    @Test
    fun rerouting_desviacionSobrePolilineaDetectaSalidaMayorA100m() {
        // Tramo recto Norte-Sur de ~1.1 km en Zitácuaro
        val ruta = listOf(
            19.4300 to -100.3574,
            19.4400 to -100.3574
        )
        // Conductor justo a mitad del tramo -> desviación ~0 m (< 5 m)
        val sobreRutaM = OsrmRoutingService.calcularDesviacionRutaMetros(19.4350, -100.3574, ruta)
        assertTrue("Sobre la ruta debe ser < 5 m, obtenido $sobreRutaM", sobreRutaM < 5.0)

        // Conductor desviado ~210 m al Este (+0.0020 grados longitud) -> supera umbral de 100 m
        val fueraDeRutaM = OsrmRoutingService.calcularDesviacionRutaMetros(19.4350, -100.3554, ruta)
        assertTrue(
            "Fuera de ruta debe superar ${OsrmRoutingService.UMBRAL_DESVIACION_RERUTA_METROS} m, obtenido $fueraDeRutaM",
            fueraDeRutaM > OsrmRoutingService.UMBRAL_DESVIACION_RERUTA_METROS
        )
    }

    @Test
    fun roomMapper_vehiculoEHistorialIdaYVuelta() {
        val vehiculo = VehiculoUsuario(
            id = 3,
            marca = "Toyota",
            modelo = "Corolla",
            anio = 2024,
            rendimientoKmL = 17.8,
            capacidadTanqueLitros = 50.0,
            combustiblePreferido = TipoCombustible.PREMIUM,
            litrosHabitualesCarga = 30.0
        )
        assertEquals(vehiculo, vehiculo.toEntity().toDomain())

        val calculo = HistorialCalculo(
            id = 9,
            vehiculoId = 3,
            estacionId = 42,
            nombreEstacion = "SERVICIO ZITACUARO SA DE CV",
            vehiculoDescripcion = "Toyota Corolla 2024 (17.8 km/L)",
            combustible = TipoCombustible.PREMIUM,
            litros = 30.0,
            precioLitro = 25.89,
            costoTotal = 784.50,
            fechaHora = "04/12/2026 18:20"
        )
        assertEquals(calculo, calculo.toEntity().toDomain())
    }
}
