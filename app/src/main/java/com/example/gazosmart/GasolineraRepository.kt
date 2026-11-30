package com.example.gazosmart

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object GasolineraRepository {
    const val MAX_GASOLINERAS = 30

    const val MAX_EVALUACIONES = 100
    const val MAX_REPORTES = 100
    private val arregloGasolineras = Array<Gasolinera?>(MAX_GASOLINERAS) { null }
    private val arregloEvaluaciones = Array<EvaluacionServicio?>(MAX_EVALUACIONES) { null }
    private val arregloReportes = Array<ReporteSaturacion?>(MAX_REPORTES) { null }
    var cantidadGasolineras: Int = 0
        private set
    var cantidadEvaluaciones: Int = 0
        private set
    var cantidadReportes: Int = 0
        private set

    private var siguienteIdGasolinera: Int = 1
    private var siguienteIdEvaluacion: Int = 1
    private var siguienteIdReporte: Int = 1

    var versionEstado by mutableIntStateOf(0)
        private set
    init {
        cargarDatosSemillaInterno()
    }
    private fun notificarCambio() {
        versionEstado++
    }
    fun obtenerFechaHoraActual(): String {
        val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        return formato.format(Date())
    }
    private fun obtenerFechaHoraHaceMinutos(minutosAtras: Long): String {
        val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val tiempoMs = System.currentTimeMillis() - (minutosAtras * 60_000L)
        return formato.format(Date(tiempoMs))
    }

    fun obtenerGasolineras(): List<Gasolinera> {
        val LecturaReactiva = versionEstado
        val resultado = ArrayList<Gasolinera>(cantidadGasolineras)
        for (i in 0 until cantidadGasolineras) {
            val item = arregloGasolineras[i]
            if (item != null) {
                resultado.add(item)
            }
        }
        return resultado
    }
    fun obtenerGasolineraPorId(id: Int): Gasolinera? {
        val lecturaReactiva = versionEstado
        for (i in 0 until cantidadGasolineras) {
            val g = arregloGasolineras[i]
            if (g != null && g.id == id) return g
        }
        return null
    }
    fun obtenerEvaluaciones(): List<EvaluacionServicio> {
        val lecturaReactiva = versionEstado
        val resultado = ArrayList<EvaluacionServicio>(cantidadEvaluaciones)
        for (i in 0 until cantidadEvaluaciones) {
            val item = arregloEvaluaciones[i]
            if (item != null) {
                resultado.add(item)
            }
        }
        return resultado
    }
    fun obtenerEvaluacionesPorEstacion(gasolineraId: Int): List<EvaluacionServicio> {
        val lecturaReactiva = versionEstado
        val resultado = ArrayList<EvaluacionServicio>()
        for (i in 0 until cantidadEvaluaciones) {
            val ev = arregloEvaluaciones[i]
            if (ev != null && ev.gasolineraId == gasolineraId) {
                resultado.add(ev)
            }
        }
        return resultado
    }
    fun obtenerReportes(): List<ReporteSaturacion> {
        val lecturaReactiva = versionEstado
        val resultado = ArrayList<ReporteSaturacion>(cantidadReportes)
        for (i in 0 until cantidadReportes) {
            val item = arregloReportes[i]
            if (item != null) {
                resultado.add(item)
            }
        }
        return resultado
    }
    fun obtenerReportesPorEstacion(gasolineraId: Int): List<ReporteSaturacion> {
        val lecturaReactiva = versionEstado
        val resultado = ArrayList<ReporteSaturacion>()
        for (i in 0 until cantidadReportes) {
            val rep = arregloReportes[i]
            if (rep != null && rep.gasolineraId == gasolineraId) {
                resultado.add(rep)
            }
        }
        return resultado
    }
    fun obtenerUltimoReporteEstacion(gasolineraId: Int): ReporteSaturacion? {
        val lecturaReactiva = versionEstado
        var ultimo: ReporteSaturacion? = null
        var maxEpoch: Long = Long.MIN_VALUE
        for (i in 0 until cantidadReportes) {
            val rep = arregloReportes[i]
            if (rep != null && rep.gasolineraId == gasolineraId) {
                val epoch = CalculosEngine.parsearFechaHoraMs(rep.fechaHora) ?: i.toLong()
                if (ultimo == null || epoch >= maxEpoch) {
                    maxEpoch = epoch
                    ultimo = rep
                }
            }
        }
        return ultimo
    }
    fun validarDatosGasolinera(
        nombre: String,
        direccion: String,
        municipio: String,
        precioRegularTexto: String,
        precioPremiumTexto: String,
        precioDieselTexto: String,
        desvioTexto: String
    ): String? {
        if (nombre.trim().isEmpty()) return "El nombre de la estación es obligatorio."
        if (direccion.trim().isEmpty()) return "La dirección es obligatoria."
        if (municipio.trim().isEmpty()) return "El municipio es obligatorio."

        val reg = if (precioRegularTexto.trim().isEmpty()) null else precioRegularTexto.trim().toDoubleOrNull()
        if (precioRegularTexto.trim().isNotEmpty() && (reg == null || reg <= 0.0)) {
            return "El precio de Gasolina Regular debe ser un número mayor que 0."
        }
        val prem = if (precioPremiumTexto.trim().isEmpty()) null else precioPremiumTexto.trim().toDoubleOrNull()
        if (precioPremiumTexto.trim().isNotEmpty() && (prem == null || prem <= 0.0)) {
            return "El precio de Gasolina Premium debe ser un número mayor que 0."
        }
        val die = if (precioDieselTexto.trim().isEmpty()) null else precioDieselTexto.trim().toDoubleOrNull()
        if (precioDieselTexto.trim().isNotEmpty() && (die == null || die <= 0.0)) {
            return "El precio de Diésel debe ser un número mayor que 0."
        }
        if (reg == null && prem == null && die == null) {
            return "Debe registrar al menos un combustible con precio válido (> 0)."
        }
        val desvio = desvioTexto.trim().toDoubleOrNull()
        if (desvio == null || desvio < 0.0) {
            return "La distancia de desvío de ida debe ser un número mayor o igual a 0 km."
        }
        return null
    }

    fun agregarGasolinera(
        nombre: String,
        marca: String,
        direccion: String,
        municipio: String,
        precioRegular: Double?,
        precioPremium: Double?,
        precioDiesel: Double?,
        distanciaDesvioIdaKm: Double,
        activa: Boolean,
        esDatoSemilla: Boolean = false
    ): Result<Gasolinera> {
        if (cantidadGasolineras >= MAX_GASOLINERAS) {
            return Result.failure(
                IllegalStateException("Capacidad agotada: ya existen $MAX_GASOLINERAS/$MAX_GASOLINERAS estaciones en memoria. Elimine alguna para registrar otra.")
            )
        }
        if (nombre.isBlank() || direccion.isBlank() || municipio.isBlank()) {
            return Result.failure(IllegalArgumentException("Nombre, dirección y municipio son obligatorios."))
        }
        if ((precioRegular != null && precioRegular <= 0.0) ||
            (precioPremium != null && precioPremium <= 0.0) ||
            (precioDiesel != null && precioDiesel <= 0.0)
        ) {
            return Result.failure(IllegalArgumentException("Los precios registrados deben ser mayores que cero."))
        }
        if (precioRegular == null && precioPremium == null && precioDiesel == null) {
            return Result.failure(IllegalArgumentException("La estación debe ofrecer al menos un combustible con precio válido."))
        }
        if (distanciaDesvioIdaKm < 0.0) {
            return Result.failure(IllegalArgumentException("La distancia de desvío no puede ser negativa."))
        }
        val nueva = Gasolinera(
            id = siguienteIdGasolinera++,
            nombre = nombre.trim(),
            marca = marca.trim(),
            direccion = direccion.trim(),
            municipio = municipio.trim(),
            precioRegular = precioRegular,
            precioPremium = precioPremium,
            precioDiesel = precioDiesel,
            distanciaDesvioIdaKm = distanciaDesvioIdaKm,
            activa = activa,
            esDatoSemilla = esDatoSemilla
        )
        arregloGasolineras[cantidadGasolineras] = nueva
        cantidadGasolineras++
        notificarCambio()
        return Result.success(nueva)
    }

    fun actualizarGasolinera(
        id: Int,
        nombre: String,
        marca: String,
        direccion: String,
        municipio: String,
        precioRegular: Double?,
        precioPremium: Double?,
        precioDiesel: Double?,
        distanciaDesvioIdaKm: Double,
        activa: Boolean
    ): Result<Gasolinera> {
        var indiceEncontrado = -1
        for (i in 0 until cantidadGasolineras) {
            if (arregloGasolineras[i]?.id == id) {
                indiceEncontrado = i
                break
            }
        }
        if (indiceEncontrado == -1) {
            return Result.failure(IllegalArgumentException("No se encontró la estación con ID #$id."))
        }
        if (nombre.isBlank() || direccion.isBlank() || municipio.isBlank()) {
            return Result.failure(IllegalArgumentException("Nombre, dirección y municipio son obligatorios."))
        }
        if ((precioRegular != null && precioRegular <= 0.0) ||
            (precioPremium != null && precioPremium <= 0.0) ||
            (precioDiesel != null && precioDiesel <= 0.0)
        ) {
            return Result.failure(IllegalArgumentException("Los precios deben ser mayores que cero."))
        }
        if (precioRegular == null && precioPremium == null && precioDiesel == null) {
            return Result.failure(IllegalArgumentException("Debe existir al menos un combustible con precio válido."))
        }
        if (distanciaDesvioIdaKm < 0.0) {
            return Result.failure(IllegalArgumentException("La distancia de desvío no puede ser negativa."))
        }
        val actualizada = Gasolinera(
            id = id,
            nombre = nombre.trim(),
            marca = marca.trim(),
            direccion = direccion.trim(),
            municipio = municipio.trim(),
            precioRegular = precioRegular,
            precioPremium = precioPremium,
            precioDiesel = precioDiesel,
            distanciaDesvioIdaKm = distanciaDesvioIdaKm,
            activa = activa,
            esDatoSemilla = false
        )
        arregloGasolineras[indiceEncontrado] = actualizada
        notificarCambio()
        return Result.success(actualizada)
    }
    fun cambiarEstadoActiva(id: Int, nuevaActiva: Boolean): Boolean {
        for (i in 0 until cantidadGasolineras) {
            val actual = arregloGasolineras[i]
            if (actual != null && actual.id == id) {
                arregloGasolineras[i] = actual.copy(activa = nuevaActiva)
                notificarCambio()
                return true
            }
        }
        return false
    }
    fun eliminarGasolineraEnCascada(id: Int): Boolean {
        var indice = -1
        for (i in 0 until cantidadGasolineras) {
            if (arregloGasolineras[i]?.id == id) {
                indice = i
                break
            }
        }
        if (indice == -1) return false

        for (i in indice until cantidadGasolineras - 1) {
            arregloGasolineras[i] = arregloGasolineras[i + 1]
        }
        arregloGasolineras[cantidadGasolineras - 1] = null
        cantidadGasolineras--
        var escrituraEv = 0
        for (lecturaEv in 0 until cantidadEvaluaciones) {
            val ev = arregloEvaluaciones[lecturaEv]
            if (ev != null && ev.gasolineraId != id) {
                arregloEvaluaciones[escrituraEv] = ev
                escrituraEv++
            }
        }
        for (i in escrituraEv until cantidadEvaluaciones) {
            arregloEvaluaciones[i] = null
        }
        cantidadEvaluaciones = escrituraEv
        var escrituraRep = 0
        for (lecturaRep in 0 until cantidadReportes) {
            val rep = arregloReportes[lecturaRep]
            if (rep != null && rep.gasolineraId != id) {
                arregloReportes[escrituraRep] = rep
                escrituraRep++
            }
        }
        for (i in escrituraRep until cantidadReportes) {
            arregloReportes[i] = null
        }
        cantidadReportes = escrituraRep
        notificarCambio()
        return true
    }

    fun agregarEvaluacion(
        gasolineraId: Int,
        atencion: Int,
        limpieza: Int,
        rapidez: Int,
        comentario: String,
        fechaManualOpcional: String? = null,
        esDatoSemilla: Boolean = false
    ): Result<EvaluacionServicio> {
        if (cantidadEvaluaciones >= MAX_EVALUACIONES) {
            return Result.failure(
                IllegalStateException("Capacidad agotada: el arreglo de evaluaciones alcanzó su límite de $MAX_EVALUACIONES registros.")
            )
        }
        val estacion = obtenerGasolineraPorId(gasolineraId)
            ?: return Result.failure(IllegalArgumentException("No se puede evaluar una estación inexistente."))
        if (atencion !in 1..5 || limpieza !in 1..5 || rapidez !in 1..5) {
            return Result.failure(IllegalArgumentException("Las calificaciones de atención, limpieza y rapidez deben estar entre 1 y 5."))
        }
        val nueva = EvaluacionServicio(
            id = siguienteIdEvaluacion++,
            gasolineraId = estacion.id,
            atencion = atencion,
            limpieza = limpieza,
            rapidez = rapidez,
            comentario = comentario.trim(),
            fecha = fechaManualOpcional ?: obtenerFechaHoraActual(),
            esDatoSemilla = esDatoSemilla
        )
        arregloEvaluaciones[cantidadEvaluaciones] = nueva
        cantidadEvaluaciones++
        notificarCambio()
        return Result.success(nueva)
    }
    fun agregarReporteSaturacion(
        gasolineraId: Int,
        vehiculosEnEspera: Int,
        esperaMinutos: Int,
        fechaHoraManualOpcional: String? = null,
        esDatoSemilla: Boolean = false
    ): Result<ReporteSaturacion> {
        if (cantidadReportes >= MAX_REPORTES) {
            return Result.failure(
                IllegalStateException("Capacidad agotada: el arreglo de reportes de saturación alcanzó su límite de $MAX_REPORTES registros.")
            )
        }
        val estacion = obtenerGasolineraPorId(gasolineraId)
            ?: return Result.failure(IllegalArgumentException("No se puede registrar un reporte para una estación inexistente."))
        if (vehiculosEnEspera < 0) {
            return Result.failure(IllegalArgumentException("La cantidad de vehículos en espera debe ser mayor o igual a 0."))
        }
        if (esperaMinutos < 0) {
            return Result.failure(IllegalArgumentException("El tiempo de espera en minutos debe ser mayor o igual a 0."))
        }

        val nuevo = ReporteSaturacion(
            id = siguienteIdReporte++,
            gasolineraId = estacion.id,
            vehiculosEnEspera = vehiculosEnEspera,
            esperaMinutos = esperaMinutos,
            fechaHora = fechaHoraManualOpcional ?: obtenerFechaHoraActual(),
            esDatoSemilla = esDatoSemilla
        )
        arregloReportes[cantidadReportes] = nuevo
        cantidadReportes++
        notificarCambio()
        return Result.success(nuevo)
    }

    fun restaurarDatosSemilla() {
        limpiarArreglosInterno()
        siguienteIdGasolinera = 1
        siguienteIdEvaluacion = 1
        siguienteIdReporte = 1
        cargarDatosSemillaInterno()
        notificarCambio()
    }
    fun vaciarTodoParaPrueba() {
        limpiarArreglosInterno()
        notificarCambio()
    }
    fun limpiarEvaluacionesYReportesParaPrueba() {
        for (i in 0 until cantidadEvaluaciones) arregloEvaluaciones[i] = null
        cantidadEvaluaciones = 0
        for (i in 0 until cantidadReportes) arregloReportes[i] = null
        cantidadReportes = 0
        notificarCambio()
    }
    fun llenarCapacidadGasolinerasParaPrueba() {
        while (cantidadGasolineras < MAX_GASOLINERAS) {
            val num = cantidadGasolineras + 1
            agregarGasolinera(
                nombre = "Estación Auxiliar Prueba $num",
                marca = "Genérica",
                direccion = "Av. Prueba #$num",
                municipio = "Toluca",
                precioRegular = 23.80,
                precioPremium = 25.50,
                precioDiesel = null,
                distanciaDesvioIdaKm = 2.5,
                activa = true,
                esDatoSemilla = true
            )
        }
    }
    private fun limpiarArreglosInterno() {
        for (i in 0 until MAX_GASOLINERAS) arregloGasolineras[i] = null
        for (i in 0 until MAX_EVALUACIONES) arregloEvaluaciones[i] = null
        for (i in 0 until MAX_REPORTES) arregloReportes[i] = null
        cantidadGasolineras = 0
        cantidadEvaluaciones = 0
        cantidadReportes = 0
    }

    private fun cargarDatosSemillaInterno() {
        val estA = agregarGasolinera(
            nombre = "Estación A - Ruta Norte",
            marca = "Pemex",
            direccion = "Carr. Federal Km 14.5",
            municipio = "Monterrey",
            precioRegular = 23.20,
            precioPremium = 25.40,
            precioDiesel = 24.80,
            distanciaDesvioIdaKm = 6.0,
            activa = true,
            esDatoSemilla = true
        ).getOrNull()
        val estB = agregarGasolinera(
            nombre = "Estación B - Av. Central",
            marca = "Mobil",
            direccion = "Av. Universidad 420",
            municipio = "Monterrey",
            precioRegular = 23.70,
            precioPremium = 25.10,
            precioDiesel = 24.95,
            distanciaDesvioIdaKm = 1.0,
            activa = true,
            esDatoSemilla = true
        ).getOrNull()

        val estC = agregarGasolinera(
            nombre = "Estación C - Servicio Express",
            marca = "G500",
            direccion = "Blvd. Constitución 890",
            municipio = "San Pedro",
            precioRegular = 24.10,
            precioPremium = 25.90,
            precioDiesel = 25.30,
            distanciaDesvioIdaKm = 2.0,
            activa = true,
            esDatoSemilla = true
        ).getOrNull()
        val estD = agregarGasolinera(
            nombre = "Estación D - Económica Sur",
            marca = "Oxxo Gas",
            direccion = "Av. Lázaro Cárdenas 1105",
            municipio = "Guadalupe",
            precioRegular = 23.20,
            precioPremium = 25.10,
            precioDiesel = 24.80,
            distanciaDesvioIdaKm = 4.5,
            activa = true,
            esDatoSemilla = true
        ).getOrNull()
        val estE = agregarGasolinera(
            nombre = "Estación E - Solo Regular",
            marca = "BP",
            direccion = "Calle Hidalgo 302",
            municipio = "Apodaca",
            precioRegular = 23.90,
            precioPremium = null,
            precioDiesel = null,
            distanciaDesvioIdaKm = 1.5,
            activa = true,
            esDatoSemilla = true
        ).getOrNull()
        val estF = agregarGasolinera(
            nombre = "Estación F - En Mantenimiento",
            marca = "Pemex",
            direccion = "Av. Industrial 77",
            municipio = "San Nicolás",
            precioRegular = 22.10,
            precioPremium = 24.00,
            precioDiesel = 23.50,
            distanciaDesvioIdaKm = 0.5,
            activa = false,
            esDatoSemilla = true
        ).getOrNull()
        if (estA != null) {
            agregarEvaluacion(
                gasolineraId = estA.id,
                atencion = 4,
                limpieza = 3,
                rapidez = 3,
                comentario = "Buen precio pero tardaron por la fila.",
                fechaManualOpcional = obtenerFechaHoraHaceMinutos(180),
                esDatoSemilla = true
            )
            agregarEvaluacion(
                gasolineraId = estA.id,
                atencion = 4,
                limpieza = 4,
                rapidez = 3,
                comentario = "Personal amable.",
                fechaManualOpcional = obtenerFechaHoraHaceMinutos(60),
                esDatoSemilla = true
            )
        }
        if (estB != null) {
            agregarEvaluacion(
                gasolineraId = estB.id,
                atencion = 4,
                limpieza = 4,
                rapidez = 4,
                comentario = "Muy cerca de la avenida principal y trato cordial.",
                fechaManualOpcional = obtenerFechaHoraHaceMinutos(120),
                esDatoSemilla = true
            )
        }
        if (estC != null) {
            agregarEvaluacion(
                gasolineraId = estC.id,
                atencion = 5,
                limpieza = 5,
                rapidez = 5,
                comentario = "Excelente atención, baños limpios y despacho inmediato.",
                fechaManualOpcional = obtenerFechaHoraHaceMinutos(90),
                esDatoSemilla = true
            )
            agregarEvaluacion(
                gasolineraId = estC.id,
                atencion = 5,
                limpieza = 4,
                rapidez = 5,
                comentario = "Muy rápidos y atentos.",
                fechaManualOpcional = obtenerFechaHoraHaceMinutos(30),
                esDatoSemilla = true
            )
        }
        if (estE != null) {
            agregarEvaluacion(
                gasolineraId = estE.id,
                atencion = 3,
                limpieza = 4,
                rapidez = 4,
                comentario = "Solo tienen gasolina regular pero atienden bien.",
                fechaManualOpcional = obtenerFechaHoraHaceMinutos(240),
                esDatoSemilla = true
            )
        }
        if (estA != null) {
            agregarReporteSaturacion(
                gasolineraId = estA.id,
                vehiculosEnEspera = 6,
                esperaMinutos = 12,
                fechaHoraManualOpcional = obtenerFechaHoraHaceMinutos(95),
                esDatoSemilla = true
            )
            agregarReporteSaturacion(
                gasolineraId = estA.id,
                vehiculosEnEspera = 8,
                esperaMinutos = 15,
                fechaHoraManualOpcional = obtenerFechaHoraHaceMinutos(12),
                esDatoSemilla = true
            )
        }
        if (estB != null) {
            agregarReporteSaturacion(
                gasolineraId = estB.id,
                vehiculosEnEspera = 4,
                esperaMinutos = 3,
                fechaHoraManualOpcional = obtenerFechaHoraHaceMinutos(20),
                esDatoSemilla = true
            )
        }
        if (estC != null) {
            agregarReporteSaturacion(
                gasolineraId = estC.id,
                vehiculosEnEspera = 1,
                esperaMinutos = 0,
                fechaHoraManualOpcional = obtenerFechaHoraHaceMinutos(8),
                esDatoSemilla = true
            )
        }
        if (estD != null) {
            agregarReporteSaturacion(
                gasolineraId = estD.id,
                vehiculosEnEspera = 2,
                esperaMinutos = 2,
                fechaHoraManualOpcional = obtenerFechaHoraHaceMinutos(45),
                esDatoSemilla = true
            )
        }
        if (estF != null) {
            agregarReporteSaturacion(
                gasolineraId = estF.id,
                vehiculosEnEspera = 0,
                esperaMinutos = 0,
                fechaHoraManualOpcional = obtenerFechaHoraHaceMinutos(2880),
                esDatoSemilla = true
            )
        }
    }
}
