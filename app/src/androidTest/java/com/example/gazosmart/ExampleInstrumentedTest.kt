package com.example.gazosmart

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.gazosmart.screens.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @get:Rule
    val composeTestRule = createComposeRule()
    @Before
    fun prepararSemilla() {
        GasolineraRepository.restaurarDatosSemilla()
    }
    @Test
    fun testView1_PantallaInicio_muestraAvisoVolatilYPanelEstadistico() {
        composeTestRule.setContent {
            MaterialTheme {
                PantallaInicio(
                    onNavegar = {},
                    onMostrarMensaje = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Aviso: Datos volátiles en memoria (6/30 estaciones)", substring = true)
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Panel Estadístico").assertIsDisplayed()
        composeTestRule.onNodeWithText("Estaciones en memoria: 6 / 30 (5 activas, 1 inactivas)", substring = true)
            .assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Resultado calculado").onFirst().assertIsDisplayed()
    }

    @Test
    fun testView2_PantallaCatalogo_busquedaCaseInsensitiveYListado() {
        composeTestRule.setContent {
            MaterialTheme {
                PantallaCatalogo(
                    onVerDetalle = {},
                    onAgregarNueva = {},
                    onEditarEstacion = {},
                    onMostrarMensaje = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Estación A - Ruta Norte", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithText("Buscar por nombre o municipio")
            .performTextInput("sErViCiO eXpReSs")

        composeTestRule.onNodeWithText("Estación C - Servicio Express", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Mostrando 1 de 6 estaciones", substring = true).assertIsDisplayed()
    }

    @Test
    fun testView3_PantallaDetalleEstacion_muestraDatosSemaforoYSinEvaluaciones() {
        composeTestRule.setContent {
            MaterialTheme {
                PantallaDetalleEstacion(
                    gasolineraId = 4,
                    onVolverACatalogo = {},
                    onEditarEstacion = {},
                    onIrAEvaluaciones = {},
                    onIrASaturacion = {},
                    onMostrarMensaje = {}
                )
            }
        }
        composeTestRule.onNodeWithText("ID #4 • Estación D - Económica Sur", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Precios y Semáforo (±2% del promedio)", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Sin evaluaciones (No se asigna 0 cuando no existen registros).", substring = true)
            .assertIsDisplayed()
    }
    @Test
    fun testView4_PantallaFormularioEstacion_validaCamposVaciosYRegistraEstacion() {
        var idGuardado: Int? = null
        composeTestRule.setContent {
            MaterialTheme {
                PantallaFormularioEstacion(
                    gasolineraIdEditar = null,
                    onGuardadoExitoso = { idGuardado = it },
                    onCancelar = {},
                    onMostrarMensaje = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Registrar").performScrollTo().performClick()
        composeTestRule.onNodeWithText("El nombre de la estación es obligatorio.").assertIsDisplayed()
        assertNull(idGuardado)
        composeTestRule.onNodeWithText("Nombre de la estación *").performTextInput("Estación Test UI")
        composeTestRule.onNodeWithText("Dirección *").performTextInput("Av. Principal 123")
        composeTestRule.onNodeWithText("Municipio *").performTextInput("Monterrey")
        composeTestRule.onNodeWithText("Precio Gasolina Regular (MXN/L)").performTextInput("23.45")
        composeTestRule.onNodeWithText("Registrar").performScrollTo().performClick()
        assertNotNull(idGuardado)
        assertEquals(7, idGuardado)
        assertEquals(7, GasolineraRepository.cantidadGasolineras)
    }
    @Test
    fun testView5_PantallaComparadorRankings_muestraMinMaxPromedioYEmpate() {
        composeTestRule.setContent {
            MaterialTheme {
                PantallaComparadorRankings(onVerDetalle = {})
            }
        }
        composeTestRule.onNodeWithText("Estadísticas de Regular").assertIsDisplayed()
        composeTestRule.onNodeWithText("Promedio (5 estaciones activas): $23.62 MXN", substring = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Empate entre 2 estaciones", substring = true)
            .assertIsDisplayed()
    }
    @Test
    fun testView6_PantallaServicioEvaluaciones_registraEvaluacionYMuestraPromedio() {
        var ultimoMensaje = ""
        composeTestRule.setContent {
            MaterialTheme {
                PantallaServicioEvaluaciones(
                    onMostrarMensaje = { ultimoMensaje = it }
                )
            }
        }
        composeTestRule.onNodeWithText("Evaluaciones de Servicio (6/100)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Guardar Evaluación de Servicio").performScrollTo().performClick()

        composeTestRule.onNodeWithText("Evaluaciones de Servicio (7/100)")
            .performScrollTo()
            .assertIsDisplayed()
        assertTrue(ultimoMensaje.contains("Evaluación #7 guardada"))
    }
    @Test
    fun testView7_PantallaSaturacionTiempos_verificaRotuloYRegistraReporte() {
        var ultimoMensaje = ""
        composeTestRule.setContent {
            MaterialTheme {
                PantallaSaturacionTiempos(
                    onMostrarMensaje = { ultimoMensaje = it }
                )
            }
        }
        composeTestRule.onAllNodesWithText("Observación manual, no es medición en vivo")
            .onFirst()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Vehículos en espera (entero >= 0) *").performTextInput("7")
        composeTestRule.onNodeWithText("Tiempo estimado de espera en minutos (entero >= 0) *").performTextInput("14")
        composeTestRule.onNodeWithText("Guardar Reporte de Saturación").performScrollTo().performClick()

        assertTrue(ultimoMensaje.contains("Saturación Alta"))
    }

    @Test
    fun testView8_PantallaCalculadoraDesvios_calculaCargaYComparaDesvios() {
        composeTestRule.setContent {
            MaterialTheme {
                PantallaCalculadoraDesvios(onMostrarMensaje = {})
            }
        }
        composeTestRule.onNodeWithText("Calcular Importe de Carga").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Importe de Carga: $464.00 MXN").assertIsDisplayed()

        composeTestRule.onNodeWithText(
            "Estimación: el desvío se recorre de ida y vuelta, el rendimiento se supone constante y no incluye desgaste, peajes ni valor del tiempo."
        ).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("#1 • Estación B - Av. Central", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("$477.95 MXN").performScrollTo().assertIsDisplayed()
    }
    @Test
    fun testView9_PantallaRecomendaciones_criteriosYSinInformacionSuficiente() {
        composeTestRule.setContent {
            MaterialTheme {
                PantallaRecomendaciones(onVerDetalle = {})
            }
        }
        composeTestRule.onNodeWithText("Costo total estimado: $477.95 MXN", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Mejor atención (servicio)").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Promedio: 4.8 / 5.0", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.runOnIdle {
            GasolineraRepository.limpiarEvaluacionesYReportesParaPrueba()
        }
        composeTestRule.onNodeWithText("Sin información suficiente")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
