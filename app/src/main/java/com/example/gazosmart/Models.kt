package com.example.gazosmart

sealed class Pantalla(val titulo: String) {
    data object Inicio : Pantalla("Inicio - ZitGas")
    data object Catalogo : Pantalla("Catálogo de Gasolineras")
    data class Detalle(val gasolineraId: Int) : Pantalla("Detalle de Estación")
    data class Formulario(val gasolineraId: Int? = null) : Pantalla(
        if (gasolineraId == null) "Registrar Gasolinera" else "Editar Gasolinera"
    )
    data object ComparadorRankings : Pantalla("Precios y Rankings")
    data object ServicioEvaluaciones : Pantalla("Servicio y Evaluaciones")
    data object SaturacionTiempos : Pantalla("Saturación y Espera")
    data object CalculadoraDesvios : Pantalla("Calculadora y Desvíos")
    data object Recomendaciones : Pantalla("Recomendaciones Explicables")
    data class Mapa(
        val gasolineraIdSeleccionada: Int? = null,
        val iniciarGuiado: Boolean = false
    ) : Pantalla("Mapa y Conducción")
    data object MiVehiculo : Pantalla("Mi Vehículo")
    data object Configuracion : Pantalla("Configuración")
}
enum class OrigenDato(val etiqueta: String) {
    DATO_FICTICIO("Dato ficticio"),
    OBSERVACION_USUARIO("Observación del usuario"),
    RESULTADO_CALCULADO("Resultado calculado"),
    DATO_API_CRE("API CRE (Oficial)")
}
enum class TipoCombustible(val etiqueta: String) {
    REGULAR("Regular"),
    PREMIUM("Premium"),
    DIESEL("Diésel")
}

enum class FiltroEstado(val etiqueta: String) {
    TODAS("Todas"),
    ACTIVAS("Activas"),
    INACTIVAS("Inactivas")
}

enum class NivelSaturacion(val etiqueta: String, val rangoTexto: String, val colorHex: Long) {
    BAJA("Baja", "0-2 vehículos", 0xFF2E7D32),
    MEDIA("Media", "3-5 vehículos", 0xFFF57F17),
    ALTA("Alta", "6+ vehículos", 0xFFC62828)
}

enum class FiltroSaturacion(val etiqueta: String) {
    TODOS("Todas"),
    BAJA("Baja (0-2)"),
    MEDIA("Media (3-5)"),
    ALTA("Alta (6+)"),
    SIN_REPORTE("Sin reporte")
}
enum class SemaforoPrecio(val textoAccesible: String, val detalleRegla: String, val colorHex: Long) {
    VERDE("Barato", "< promedio -2%", 0xFF2E7D32),
    AMARILLO("Promedio", "dentro de ±2%", 0xFFF57F17),
    ROJO("Caro", "> promedio +2%", 0xFFC62828)
}
enum class OrdenPrecio(val etiqueta: String) {
    MENOR_A_MAYOR("Menor a mayor precio"),
    MAYOR_A_MENOR("Mayor a menor precio")
}
enum class CriterioRecomendacion(val titulo: String, val descripcion: String) {
    MENOR_PRECIO(
        "Menor precio por litro",
        "Estación activa con la tarifa más baja."
    ),
    MENOR_COSTO_ESTIMADO(
        "Menor costo total estimado",
        "Considera la carga más el combustible del desvío ida y vuelta."
    ),
    MEJOR_ATENCION(
        "Mejor atención (servicio)",
        "Estación activa con mejor promedio en evaluaciones."
    ),
    MENOR_ESPERA(
        "Menor tiempo de espera",
        "Estación activa con menor espera según el último reporte."
    )
}
data class ConfiguracionUbicacion(
    val nombreZona: String = "Zitácuaro, Mich.",
    val latitud: Double = 19.4361,
    val longitud: Double = -100.3574,
    val radioKm: Double = 25.0
)

data class Gasolinera(
    val id: Int,
    val nombre: String,
    val marca: String = "",
    val direccion: String,
    val municipio: String,
    val precioRegular: Double? = null,
    val precioPremium: Double? = null,
    val precioDiesel: Double? = null,
    val distanciaDesvioIdaKm: Double,
    val activa: Boolean = true,
    val esDatoSemilla: Boolean = false,
    val placeIdCre: Int? = null,
    val creId: String = "",
    val latitud: Double? = null,
    val longitud: Double? = null,
    val esDatoApi: Boolean = false
) {
    val origenDato: OrigenDato
        get() = when {
            esDatoApi -> OrigenDato.DATO_API_CRE
            esDatoSemilla -> OrigenDato.DATO_FICTICIO
            else -> OrigenDato.OBSERVACION_USUARIO
        }
    fun tieneAlMenosUnCombustibleValido(): Boolean {
        return (precioRegular != null && precioRegular > 0.0) ||
                (precioPremium != null && precioPremium > 0.0) ||
                (precioDiesel != null && precioDiesel > 0.0)
    }
    fun precioPorCombustible(tipo: TipoCombustible): Double? = when (tipo) {
        TipoCombustible.REGULAR -> if (precioRegular != null && precioRegular > 0.0) precioRegular else null
        TipoCombustible.PREMIUM -> if (precioPremium != null && precioPremium > 0.0) precioPremium else null
        TipoCombustible.DIESEL -> if (precioDiesel != null && precioDiesel > 0.0) precioDiesel else null
    }
}
data class EvaluacionServicio(
    val id: Int,
    val gasolineraId: Int,
    val atencion: Int,
    val limpieza: Int,
    val rapidez: Int,
    val comentario: String = "",
    val fecha: String,
    val esDatoSemilla: Boolean = false
) {
    val origenDato: OrigenDato
        get() = if (esDatoSemilla) OrigenDato.DATO_FICTICIO else OrigenDato.OBSERVACION_USUARIO
}
data class ReporteSaturacion(
    val id: Int,
    val gasolineraId: Int,
    val vehiculosEnEspera: Int,
    val esperaMinutos: Int,
    val fechaHora: String,
    val esDatoSemilla: Boolean = false
) {
    val origenDato: OrigenDato
        get() = if (esDatoSemilla) OrigenDato.DATO_FICTICIO else OrigenDato.OBSERVACION_USUARIO
}
data class EstadisticaCombustible(
    val combustible: TipoCombustible,
    val cantidadEstacionesValidas: Int,
    val precioMinimo: Double?,
    val estacionesMinimo: List<Gasolinera>,
    val precioMaximo: Double?,
    val estacionesMaximo: List<Gasolinera>,
    val precioPromedio: Double?
)
data class MejorEvaluadaResultado(
    val promedioMaximo: Double,
    val estacionesEmpatadas: List<Gasolinera>
)
data class ResultadoDesvio(
    val gasolinera: Gasolinera,
    val precioLitro: Double,
    val litrosSolicitados: Double,
    val rendimientoKmL: Double,
    val costoCarga: Double,
    val distanciaExtraTotalKm: Double,
    val litrosConsumidosDesvio: Double,
    val costoExtraDesvio: Double,
    val costoTotalEstimado: Double,
    val posicionRanking: Int,
    val tieneEmpate: Boolean
)
data class ResultadoRecomendacion(
    val criterio: CriterioRecomendacion,
    val hayDatosSuficientes: Boolean,
    val estacionesSugeridas: List<Gasolinera>,
    val valorDestacado: String,
    val explicacionDetallada: String
)

data class VehiculoUsuario(
    val id: Int = 1,
    val marca: String = "Nissan",
    val modelo: String = "Versa",
    val anio: Int = 2022,
    val rendimientoKmL: Double = 16.5,
    val capacidadTanqueLitros: Double = 41.0,
    val combustiblePreferido: TipoCombustible = TipoCombustible.REGULAR,
    val litrosHabitualesCarga: Double = 25.0
) {
    val descripcionCorta: String
        get() = "$marca $modelo ($anio) • ${String.format(java.util.Locale.US, "%.1f", rendimientoKmL)} km/L"
}

data class HistorialCalculo(
    val id: Int = 0,
    val vehiculoId: Int,
    val estacionId: Int,
    val nombreEstacion: String,
    val vehiculoDescripcion: String,
    val combustible: TipoCombustible,
    val litros: Double,
    val precioLitro: Double,
    val costoTotal: Double,
    val fechaHora: String
)

data class CiudadSugerencia(
    val nombreMostrar: String,
    val latitud: Double,
    val longitud: Double
)

data class PasoRutaNavegacion(
    val instruccion: String,
    val distanciaMetros: Double,
    val latitud: Double,
    val longitud: Double
)

data class RutaConduccion(
    val puntosPolilinea: List<Pair<Double, Double>>,
    val distanciaTotalKm: Double,
    val duracionMinutos: Int,
    val pasos: List<PasoRutaNavegacion>
)
