package com.example.gazosmart.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface HistorialCalculoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(calculo: HistorialCalculoEntity): Long

    @Query("SELECT * FROM historial_calculos ORDER BY id DESC LIMIT :limite")
    suspend fun listarRecientes(limite: Int = 40): List<HistorialCalculoEntity>

    @Query("SELECT * FROM historial_calculos WHERE vehiculo_id = :vehiculoId ORDER BY id DESC")
    suspend fun listarPorVehiculo(vehiculoId: Int): List<HistorialCalculoEntity>

    @Query("DELETE FROM historial_calculos")
    suspend fun limpiarTodo(): Int
}
