package com.example.gazosmart.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface EvaluacionServicioDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(evaluacion: EvaluacionServicioEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodas(evaluaciones: List<EvaluacionServicioEntity>)

    @Query("SELECT * FROM evaluaciones_servicio ORDER BY id ASC")
    suspend fun listar(): List<EvaluacionServicioEntity>

    @Query("SELECT * FROM evaluaciones_servicio WHERE gasolinera_id = :gasolineraId ORDER BY id ASC")
    suspend fun listarPorEstacion(gasolineraId: Int): List<EvaluacionServicioEntity>

    @Query("DELETE FROM evaluaciones_servicio WHERE gasolinera_id = :gasolineraId")
    suspend fun eliminarPorEstacion(gasolineraId: Int): Int

    @Query("DELETE FROM evaluaciones_servicio")
    suspend fun limpiarTodo(): Int
}
