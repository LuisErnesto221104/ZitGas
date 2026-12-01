package com.example.gazosmart.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface GasolineraDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(gasolinera: GasolineraEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodas(gasolineras: List<GasolineraEntity>)

    @Update
    suspend fun actualizar(gasolinera: GasolineraEntity): Int

    @Query("SELECT * FROM gasolineras ORDER BY id ASC")
    suspend fun listar(): List<GasolineraEntity>

    @Query("SELECT * FROM gasolineras WHERE id = :id LIMIT 1")
    suspend fun buscarPorId(id: Int): GasolineraEntity?

    @Query("SELECT * FROM gasolineras WHERE place_id_cre = :placeIdCre LIMIT 1")
    suspend fun buscarPorPlaceIdCre(placeIdCre: Int): GasolineraEntity?

    @Query("DELETE FROM gasolineras WHERE id = :id")
    suspend fun eliminarPorId(id: Int): Int

    @Query("DELETE FROM gasolineras WHERE es_dato_api = 1")
    suspend fun eliminarDatosApi(): Int

    @Query("DELETE FROM gasolineras WHERE es_dato_semilla = 1")
    suspend fun eliminarDatosSemilla(): Int

    @Query("DELETE FROM gasolineras")
    suspend fun limpiarTodo(): Int
}
