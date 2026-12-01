package com.example.gazosmart.data.room

import android.content.Context
import androidx.room.Room

object ZitGasDatabaseProvider {
    @Volatile
    private var instancia: ZitGasDatabase? = null

    fun obtener(context: Context): ZitGasDatabase {
        return instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(
                context.applicationContext,
                ZitGasDatabase::class.java,
                "zitgas_room.db"
            ).build().also { instancia = it }
        }
    }
}
