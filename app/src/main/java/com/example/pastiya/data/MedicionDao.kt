package com.example.pastiya.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicionDao {

    @Insert
    suspend fun insertar(medicion: Medicion): Long

    // Las mediciones de un tipo, de la más nueva a la más antigua
    @Query("SELECT * FROM mediciones WHERE tipo = :tipo ORDER BY momento DESC")
    fun listarPorTipo(tipo: String): Flow<List<Medicion>>

    @Query("DELETE FROM mediciones WHERE id = :id")
    suspend fun eliminar(id: Long)
}