package com.example.gazosmart.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ReporteSaturacionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(reporte: ReporteSaturacionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(reportes: List<ReporteSaturacionEntity>)

    @Query("SELECT * FROM reportes_saturacion ORDER BY id ASC")
    suspend fun listar(): List<ReporteSaturacionEntity>

    @Query("SELECT * FROM reportes_saturacion WHERE gasolinera_id = :gasolineraId ORDER BY id ASC")
    suspend fun listarPorEstacion(gasolineraId: Int): List<ReporteSaturacionEntity>

    @Query("DELETE FROM reportes_saturacion WHERE gasolinera_id = :gasolineraId")
    suspend fun eliminarPorEstacion(gasolineraId: Int): Int

    @Query("DELETE FROM reportes_saturacion")
    suspend fun limpiarTodo(): Int
}
