package com.example.pastiya.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import androidx.room.Transaction
import androidx.room.Update

@Dao
interface MedicamentoDao {

    // OPERACIONES DE MEDICAMENTOS

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(medicamento: Medicamento): Long

    @Query("SELECT * FROM medicamentos ORDER BY nombre COLLATE NOCASE")
    fun listar(): Flow<List<Medicamento>>

    @Query("DELETE FROM medicamentos WHERE id = :id")
    suspend fun eliminarPorId(id: Int)

    @Query("DELETE FROM medicamentos")
    suspend fun eliminarTodos()

    @Update
    suspend fun actualizar(medicamento: Medicamento)

    // Al editar una medicina: borra las tomas de hoy en adelante que no se tomaron
    @Query("""
        DELETE FROM registros_tomas
        WHERE medicamentoId = :medicamentoId
        AND fecha >= :desdeFecha
        AND estado != 'TOMADA'
    """)
    suspend fun eliminarRegistrosPendientesDesde(
        medicamentoId: Int,
        desdeFecha: String
    )


    // OPERACIONES DE REGISTROS DE TOMAS

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarRegistro(registro: RegistroToma): Long

    @Query("SELECT * FROM registros_tomas ORDER BY fecha DESC, horaProgramada ASC")
    fun listarRegistros(): Flow<List<RegistroToma>>

    @Query("""
        SELECT * FROM registros_tomas
        WHERE fecha = :fecha
        ORDER BY horaProgramada ASC
    """)
    fun listarRegistrosPorFecha(fecha: String): Flow<List<RegistroToma>>

    @Query("""
        SELECT * FROM registros_tomas
        WHERE medicamentoId = :medicamentoId
        AND fecha = :fecha
        AND horaProgramada = :horaProgramada
        LIMIT 1
    """)
    suspend fun buscarRegistro(
        medicamentoId: Int,
        fecha: String,
        horaProgramada: String
    ): RegistroToma?

    @Query("""
        UPDATE registros_tomas
        SET estado = :estado,
            horaConfirmacion = :horaConfirmacion
        WHERE id = :id
    """)
    suspend fun actualizarEstado(
        id: Long,
        estado: String,
        horaConfirmacion: String?
    )
    // Obtener todos los medicamentos para el proceso automático
    @Query("SELECT * FROM medicamentos")
    suspend fun listarTodosMedicamentos(): List<Medicamento>

    // Obtener los registros de una fecha específica
    @Query("""
        SELECT * FROM registros_tomas
        WHERE fecha = :fecha
    """)
    suspend fun obtenerRegistrosPorFecha(fecha: String): List<RegistroToma>

    // Insertar un registro solo si todavía no existe
    @Transaction
    suspend fun insertarRegistroSiNoExiste(
        registro: RegistroToma
    ): Long {
        val existente = buscarRegistro(
            medicamentoId = registro.medicamentoId,
            fecha = registro.fecha,
            horaProgramada = registro.horaProgramada
        )

        return if (existente == null) {
            insertarRegistro(registro)
        } else {
            existente.id
        }
    }
}