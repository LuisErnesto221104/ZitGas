package com.example.gazosmart

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.gazosmart.data.api.CreApiService
import com.example.gazosmart.data.room.ZitGasDatabase
import com.example.gazosmart.data.room.ZitGasDatabaseProvider
import com.example.gazosmart.data.room.toDomain
import com.example.gazosmart.data.room.toEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object GasolineraRepository {
    const val MAX_GASOLINERAS = 30
    const val MAX_EVALUACIONES = 100
    const val MAX_REPORTES = 100

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    private var db: ZitGasDatabase? = null
    private var prefs: SharedPreferences? = null

    private val listaGasolineras = mutableListOf<Gasolinera>()
    private val listaEvaluaciones = mutableListOf<EvaluacionServicio>()
    private val listaReportes = mutableListOf<ReporteSaturacion>()

    val cantidadGasolineras: Int get() = listaGasolineras.size
    val cantidadEvaluaciones: Int get() = listaEvaluaciones.size
    val cantidadReportes: Int get() = listaReportes.size

    private var siguienteIdGasolinera: Int = 1
    private var siguienteIdEvaluacion: Int = 1
    private var siguienteIdReporte: Int = 1

    var versionEstado by mutableIntStateOf(0)
        private set

    var configuracionUbicacion by mutableStateOf(ConfiguracionUbicacion())
        private set

    var sincronizandoApi by mutableStateOf(false)
        private set

    var ultimaSincronizacionApi by mutableStateOf<String?>(null)
        private set

    var roomInicializado by mutableStateOf(false)
        private set

    var modoOscuro by mutableStateOf<Boolean?>(null)
        private set

    var modoAutoSensorLuz by mutableStateOf(false)
        private set

    fun inicializar(context: Context) {
        if (db != null) return
        val appContext = context.applicationContext
        db = ZitGasDatabaseProvider.obtener(appContext)
        prefs = appContext.getSharedPreferences("zitgas_config", Context.MODE_PRIVATE)
        cargarConfiguracionUbicacion()

        scope.launch {
            cargarDesdeRoomOSemilla()
        }
    }

    private fun cargarConfiguracionUbicacion() {
        val p = prefs ?: return
        val nombre = p.getString("zona_nombre", "Zitácuaro, Mich.") ?: "Zitácuaro, Mich."
        val lat = java.lang.Double.longBitsToDouble(
            p.getLong("zona_lat", java.lang.Double.doubleToRawLongBits(19.4361))
        )
        val lon = java.lang.Double.longBitsToDouble(
            p.getLong("zona_lon", java.lang.Double.doubleToRawLongBits(-100.3574))
        )
        val radio = java.lang.Double.longBitsToDouble(
            p.getLong("zona_radio", java.lang.Double.doubleToRawLongBits(25.0))
        )
        ultimaSincronizacionApi = p.getString("ultima_sync_api", null)
        modoOscuro = if (p.contains("modo_oscuro")) p.getBoolean("modo_oscuro", false) else null
        modoAutoSensorLuz = p.getBoolean("modo_auto_luz", false)
        configuracionUbicacion = ConfiguracionUbicacion(
            nombreZona = nombre,
            latitud = lat,
            longitud = lon,
            radioKm = radio
        )
    }

    fun alternarModoOscuro(sistemaOscuroActual: Boolean) {
        val actual = modoOscuro ?: sistemaOscuroActual
        val nuevo = !actual
        modoOscuro = nuevo
        modoAutoSensorLuz = false
        prefs?.edit()
            ?.putBoolean("modo_oscuro", nuevo)
            ?.putBoolean("modo_auto_luz", false)
            ?.apply()
    }

    fun cambiarModoAutoSensorLuz(activo: Boolean) {
        modoAutoSensorLuz = activo
        prefs?.edit()?.putBoolean("modo_auto_luz", activo)?.apply()
    }

    fun actualizarConfiguracionUbicacion(nueva: ConfiguracionUbicacion) {
        configuracionUbicacion = nueva
        prefs?.edit()?.apply {
            putString("zona_nombre", nueva.nombreZona)
            putLong("zona_lat", java.lang.Double.doubleToRawLongBits(nueva.latitud))
            putLong("zona_lon", java.lang.Double.doubleToRawLongBits(nueva.longitud))
            putLong("zona_radio", java.lang.Double.doubleToRawLongBits(nueva.radioKm))
            apply()
        }
    }

    private suspend fun cargarDesdeRoomOSemilla() {
        val database = db ?: return
        mutex.withLock {
            val gasDb = database.gasolineraDao().listar().map { it.toDomain() }
            if (gasDb.isEmpty()) {
                cargarDatosSemillaEnRoom(database)
            }
            refrescarCacheDesdeRoom(database)
        }
        withContext(Dispatchers.Main) {
            roomInicializado = true
            notificarCambio()
        }
    }

    private suspend fun refrescarCacheDesdeRoom(database: ZitGasDatabase) {
        val gas = database.gasolineraDao().listar().map { it.toDomain() }
        val evs = database.evaluacionServicioDao().listar().map { it.toDomain() }
        val reps = database.reporteSaturacionDao().listar().map { it.toDomain() }

        synchronized(this) {
            listaGasolineras.clear()
            listaGasolineras.addAll(gas)
            listaEvaluaciones.clear()
            listaEvaluaciones.addAll(evs)
            listaReportes.clear()
            listaReportes.addAll(reps)

            siguienteIdGasolinera = (gas.maxOfOrNull { it.id } ?: 0) + 1
            siguienteIdEvaluacion = (evs.maxOfOrNull { it.id } ?: 0) + 1
            siguienteIdReporte = (reps.maxOfOrNull { it.id } ?: 0) + 1
        }
    }

    suspend fun sincronizarConApiCre(
        config: ConfiguracionUbicacion = configuracionUbicacion
    ): Result<Int> {
        val database = db
            ?: return Result.failure(IllegalStateException("Base de datos Room no inicializada."))

        withContext(Dispatchers.Main) {
            sincronizandoApi = true
        }

        return try {
            actualizarConfiguracionUbicacion(config)
            val estacionesApi = CreApiService.obtenerGasolinerasCercanas(config)

            if (estacionesApi.isEmpty()) {
                return Result.failure(
                    IllegalStateException(
                        "No se encontraron gasolineras con precios en un radio de ${config.radioKm} km. Intenta aumentar el radio."
                    )
                )
            }

            mutex.withLock {
                val dao = database.gasolineraDao()
                dao.eliminarDatosSemilla()

                val idsNuevos = estacionesApi.mapNotNull { it.placeIdCre }.toSet()
                val existentesApi = dao.listar().filter { it.esDatoApi }
                for (vieja in existentesApi) {
                    if (vieja.placeIdCre == null || vieja.placeIdCre !in idsNuevos) {
                        dao.eliminarPorId(vieja.id)
                    }
                }

                for (est in estacionesApi) {
                    val existente = est.placeIdCre?.let { dao.buscarPorPlaceIdCre(it) }
                    if (existente != null) {
                        dao.actualizar(
                            est.copy(
                                id = existente.id,
                                activa = existente.activa
                            ).toEntity()
                        )
                    } else {
                        dao.insertar(est.toEntity())
                    }
                }

                refrescarCacheDesdeRoom(database)
            }

            val fechaSync = obtenerFechaHoraActual()
            prefs?.edit()?.putString("ultima_sync_api", fechaSync)?.apply()

            withContext(Dispatchers.Main) {
                ultimaSincronizacionApi = fechaSync
                notificarCambio()
            }

            Result.success(estacionesApi.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            withContext(Dispatchers.Main) {
                sincronizandoApi = false
            }
        }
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
        val lecturaReactiva = versionEstado
        return synchronized(this) { listaGasolineras.toList() }
    }

    fun obtenerGasolineraPorId(id: Int): Gasolinera? {
        val lecturaReactiva = versionEstado
        return synchronized(this) { listaGasolineras.firstOrNull { it.id == id } }
    }

    fun obtenerEvaluaciones(): List<EvaluacionServicio> {
        val lecturaReactiva = versionEstado
        return synchronized(this) { listaEvaluaciones.toList() }
    }

    fun obtenerEvaluacionesPorEstacion(gasolineraId: Int): List<EvaluacionServicio> {
        val lecturaReactiva = versionEstado
        return synchronized(this) { listaEvaluaciones.filter { it.gasolineraId == gasolineraId } }
    }

    fun obtenerReportes(): List<ReporteSaturacion> {
        val lecturaReactiva = versionEstado
        return synchronized(this) { listaReportes.toList() }
    }

    fun obtenerReportesPorEstacion(gasolineraId: Int): List<ReporteSaturacion> {
        val lecturaReactiva = versionEstado
        return synchronized(this) { listaReportes.filter { it.gasolineraId == gasolineraId } }
    }

    fun obtenerUltimoReporteEstacion(gasolineraId: Int): ReporteSaturacion? {
        val lecturaReactiva = versionEstado
        val lista = synchronized(this) { listaReportes.filter { it.gasolineraId == gasolineraId } }
        var ultimo: ReporteSaturacion? = null
        var maxEpoch: Long = Long.MIN_VALUE
        lista.forEachIndexed { idx, rep ->
            val epoch = CalculosEngine.parsearFechaHoraMs(rep.fechaHora) ?: idx.toLong()
            if (ultimo == null || epoch >= maxEpoch) {
                maxEpoch = epoch
                ultimo = rep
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
                IllegalStateException("Capacidad alcanzada ($MAX_GASOLINERAS estaciones). Elimine alguna para registrar otra.")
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

        val nueva = synchronized(this) {
            val g = Gasolinera(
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
            listaGasolineras.add(g)
            g
        }

        db?.let { database ->
            scope.launch {
                mutex.withLock {
                    database.gasolineraDao().insertar(nueva.toEntity())
                }
            }
        }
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
        val existente = obtenerGasolineraPorId(id)
            ?: return Result.failure(IllegalArgumentException("No se encontró la estación con ID #$id."))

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

        val actualizada = existente.copy(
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

        synchronized(this) {
            val idx = listaGasolineras.indexOfFirst { it.id == id }
            if (idx != -1) listaGasolineras[idx] = actualizada
        }

        db?.let { database ->
            scope.launch {
                mutex.withLock {
                    database.gasolineraDao().actualizar(actualizada.toEntity())
                }
            }
        }
        notificarCambio()
        return Result.success(actualizada)
    }

    fun cambiarEstadoActiva(id: Int, nuevaActiva: Boolean): Boolean {
        val actualizada = synchronized(this) {
            val idx = listaGasolineras.indexOfFirst { it.id == id }
            if (idx == -1) return false
            val nueva = listaGasolineras[idx].copy(activa = nuevaActiva)
            listaGasolineras[idx] = nueva
            nueva
        }
        db?.let { database ->
            scope.launch {
                mutex.withLock {
                    database.gasolineraDao().actualizar(actualizada.toEntity())
                }
            }
        }
        notificarCambio()
        return true
    }

    fun eliminarGasolineraEnCascada(id: Int): Boolean {
        val eliminada = synchronized(this) {
            val removed = listaGasolineras.removeAll { it.id == id }
            if (removed) {
                listaEvaluaciones.removeAll { it.gasolineraId == id }
                listaReportes.removeAll { it.gasolineraId == id }
            }
            removed
        }
        if (!eliminada) return false

        db?.let { database ->
            scope.launch {
                mutex.withLock {
                    database.gasolineraDao().eliminarPorId(id)
                }
            }
        }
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
        val estacion = obtenerGasolineraPorId(gasolineraId)
            ?: return Result.failure(IllegalArgumentException("No se puede evaluar una estación inexistente."))
        if (atencion !in 1..5 || limpieza !in 1..5 || rapidez !in 1..5) {
            return Result.failure(IllegalArgumentException("Las calificaciones de atención, limpieza y rapidez deben estar entre 1 y 5."))
        }

        val nueva = synchronized(this) {
            val ev = EvaluacionServicio(
                id = siguienteIdEvaluacion++,
                gasolineraId = estacion.id,
                atencion = atencion,
                limpieza = limpieza,
                rapidez = rapidez,
                comentario = comentario.trim(),
                fecha = fechaManualOpcional ?: obtenerFechaHoraActual(),
                esDatoSemilla = esDatoSemilla
            )
            listaEvaluaciones.add(ev)
            ev
        }

        db?.let { database ->
            scope.launch {
                mutex.withLock {
                    database.evaluacionServicioDao().insertar(nueva.toEntity())
                }
            }
        }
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
        val estacion = obtenerGasolineraPorId(gasolineraId)
            ?: return Result.failure(IllegalArgumentException("No se puede registrar un reporte para una estación inexistente."))
        if (vehiculosEnEspera < 0) {
            return Result.failure(IllegalArgumentException("La cantidad de vehículos en espera debe ser mayor o igual a 0."))
        }
        if (esperaMinutos < 0) {
            return Result.failure(IllegalArgumentException("El tiempo de espera en minutos debe ser mayor o igual a 0."))
        }

        val nuevo = synchronized(this) {
            val rep = ReporteSaturacion(
                id = siguienteIdReporte++,
                gasolineraId = estacion.id,
                vehiculosEnEspera = vehiculosEnEspera,
                esperaMinutos = esperaMinutos,
                fechaHora = fechaHoraManualOpcional ?: obtenerFechaHoraActual(),
                esDatoSemilla = esDatoSemilla
            )
            listaReportes.add(rep)
            rep
        }

        db?.let { database ->
            scope.launch {
                mutex.withLock {
                    database.reporteSaturacionDao().insertar(nuevo.toEntity())
                }
            }
        }
        notificarCambio()
        return Result.success(nuevo)
    }

    fun restaurarDatosSemilla() {
        synchronized(this) {
            listaGasolineras.clear()
            listaEvaluaciones.clear()
            listaReportes.clear()
            siguienteIdGasolinera = 1
            siguienteIdEvaluacion = 1
            siguienteIdReporte = 1
        }
        cargarDatosSemillaEnMemoria()
        val database = db
        if (database != null) {
            val copiaGas = obtenerGasolineras()
            val copiaEvs = obtenerEvaluaciones()
            val copiaReps = obtenerReportes()
            scope.launch {
                mutex.withLock {
                    database.evaluacionServicioDao().limpiarTodo()
                    database.reporteSaturacionDao().limpiarTodo()
                    database.gasolineraDao().limpiarTodo()
                    database.gasolineraDao().insertarTodas(copiaGas.map { it.toEntity() })
                    database.evaluacionServicioDao().insertarTodas(copiaEvs.map { it.toEntity() })
                    database.reporteSaturacionDao().insertarTodos(copiaReps.map { it.toEntity() })
                }
            }
        }
        notificarCambio()
    }

    fun vaciarTodoParaPrueba() {
        synchronized(this) {
            listaGasolineras.clear()
            listaEvaluaciones.clear()
            listaReportes.clear()
        }
        db?.let { database ->
            scope.launch {
                mutex.withLock {
                    database.evaluacionServicioDao().limpiarTodo()
                    database.reporteSaturacionDao().limpiarTodo()
                    database.gasolineraDao().limpiarTodo()
                }
            }
        }
        notificarCambio()
    }

    fun limpiarEvaluacionesYReportesParaPrueba() {
        synchronized(this) {
            listaEvaluaciones.clear()
            listaReportes.clear()
        }
        db?.let { database ->
            scope.launch {
                mutex.withLock {
                    database.evaluacionServicioDao().limpiarTodo()
                    database.reporteSaturacionDao().limpiarTodo()
                }
            }
        }
        notificarCambio()
    }

    fun llenarCapacidadGasolinerasParaPrueba() {
        val meta = minOf(30, MAX_GASOLINERAS)
        while (cantidadGasolineras < meta) {
            val num = cantidadGasolineras + 1
            agregarGasolinera(
                nombre = "Estación Auxiliar Prueba $num",
                marca = "Genérica",
                direccion = "Av. Prueba #$num",
                municipio = configuracionUbicacion.nombreZona,
                precioRegular = 23.80,
                precioPremium = 25.50,
                precioDiesel = null,
                distanciaDesvioIdaKm = 2.5,
                activa = true,
                esDatoSemilla = true
            )
        }
    }

    private suspend fun cargarDatosSemillaEnRoom(database: ZitGasDatabase) {
        cargarDatosSemillaEnMemoria()
        val copiaGas = obtenerGasolineras()
        val copiaEvs = obtenerEvaluaciones()
        val copiaReps = obtenerReportes()
        database.gasolineraDao().insertarTodas(copiaGas.map { it.toEntity() })
        database.evaluacionServicioDao().insertarTodas(copiaEvs.map { it.toEntity() })
        database.reporteSaturacionDao().insertarTodos(copiaReps.map { it.toEntity() })
    }

    private fun cargarDatosSemillaEnMemoria() {
        val estA = Gasolinera(1, "Estación A - Ruta Norte", "Pemex", "Carr. Federal Km 14.5", "Monterrey", 23.20, 25.10, 24.50, 4.5, true, true)
        val estB = Gasolinera(2, "Estación B - Av. Universidad", "Mobil", "Av. Universidad 420", "Monterrey", 23.70, 25.40, 24.80, 1.0, true, true)
        val estC = Gasolinera(3, "Estación C - Servicio Express", "Shell", "Blvd. Central 118", "San Pedro", 24.10, 26.00, 25.20, 1.8, true, true)
        val estD = Gasolinera(4, "Estación D - Periférico Sur", "G500", "Periférico Sur Km 8", "Guadalupe", 23.20, 25.20, null, 4.0, true, true)
        val estE = Gasolinera(5, "Estación E - Centro Histórico", "BP", "Av. Juárez 95", "Monterrey", 23.90, null, null, 1.5, true, true)
        val estF = Gasolinera(6, "Estación F - Mantenimiento", "Pemex", "Av. Nogalar 300", "San Nicolás", 22.10, 24.00, 23.50, 0.5, false, true)

        val evs = listOf(
            EvaluacionServicio(1, 1, 4, 3, 3, "Buen precio pero tardaron por la fila.", obtenerFechaHoraHaceMinutos(180), true),
            EvaluacionServicio(2, 1, 4, 4, 3, "Personal amable.", obtenerFechaHoraHaceMinutos(60), true),
            EvaluacionServicio(3, 2, 4, 4, 4, "Muy cerca de la avenida principal y trato cordial.", obtenerFechaHoraHaceMinutos(120), true),
            EvaluacionServicio(4, 3, 5, 5, 5, "Excelente atención, baños limpios y despacho inmediato.", obtenerFechaHoraHaceMinutos(90), true),
            EvaluacionServicio(5, 3, 5, 4, 5, "Muy rápidos y atentos.", obtenerFechaHoraHaceMinutos(30), true),
            EvaluacionServicio(6, 5, 3, 4, 4, "Solo tienen gasolina regular pero atienden bien.", obtenerFechaHoraHaceMinutos(240), true)
        )

        val reps = listOf(
            ReporteSaturacion(1, 1, 6, 12, obtenerFechaHoraHaceMinutos(95), true),
            ReporteSaturacion(2, 1, 8, 15, obtenerFechaHoraHaceMinutos(12), true),
            ReporteSaturacion(3, 2, 4, 3, obtenerFechaHoraHaceMinutos(20), true),
            ReporteSaturacion(4, 3, 1, 0, obtenerFechaHoraHaceMinutos(8), true),
            ReporteSaturacion(5, 4, 2, 2, obtenerFechaHoraHaceMinutos(45), true),
            ReporteSaturacion(6, 6, 0, 0, obtenerFechaHoraHaceMinutos(2880), true)
        )

        synchronized(this) {
            listaGasolineras.clear()
            listaGasolineras.addAll(listOf(estA, estB, estC, estD, estE, estF))
            listaEvaluaciones.clear()
            listaEvaluaciones.addAll(evs)
            listaReportes.clear()
            listaReportes.addAll(reps)
            siguienteIdGasolinera = 7
            siguienteIdEvaluacion = 7
            siguienteIdReporte = 7
        }
    }
}
