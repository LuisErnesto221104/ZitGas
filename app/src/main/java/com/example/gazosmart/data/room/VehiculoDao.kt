package com.example.gazosmart.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface VehiculoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(vehiculo: VehiculoEntity): Long

    @Update
    suspend fun actualizar(vehiculo: VehiculoEntity): Int

    @Query("SELECT * FROM vehiculos ORDER BY id DESC LIMIT 1")
    suspend fun obtenerActivo(): VehiculoEntity?

    @Query("SELECT * FROM vehiculos ORDER BY id DESC")
    suspend fun listar(): List<VehiculoEntity>
}
