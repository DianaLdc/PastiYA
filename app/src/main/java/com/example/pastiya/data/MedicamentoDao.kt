package com.example.pastiya.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicamentoDao {

    // Medicamentos

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(medicamento: Medicamento): Long

    @Update
    suspend fun actualizar(medicamento: Medicamento)

    @Query("SELECT * FROM medicamentos ORDER BY nombre COLLATE NOCASE")
    fun listar(): Flow<List<Medicamento>>

    @Query("SELECT * FROM medicamentos")
    suspend fun listarTodosMedicamentos(): List<Medicamento>

    @Query("DELETE FROM medicamentos WHERE id = :id")
    suspend fun eliminarPorId(id: Int)

    // Al borrar una medicina se quitan sus tomas pendientes futuras,
    // pero se conservan las TOMADA y OMITIDA para el historial.
    @Query("DELETE FROM registros_tomas WHERE medicamentoId = :medicamentoId AND estado = 'PENDIENTE'")
    suspend fun eliminarRegistrosPendientesDeMedicamento(medicamentoId: Int)

    @Query("DELETE FROM medicamentos")
    suspend fun eliminarTodos()

    // Al editar un medicamento, elimina sus registros no tomados
    // desde la fecha indicada. No elimina las tomas ya confirmadas.
    @Query(
        """
        DELETE FROM registros_tomas
        WHERE medicamentoId = :medicamentoId
          AND fecha >= :desdeFecha
          AND estado != 'TOMADA'
        """
    )
    suspend fun eliminarRegistrosPendientesDesde(
        medicamentoId: Int,
        desdeFecha: String
    )

    // Registros de tomas

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarRegistro(registro: RegistroToma): Long

    @Query("SELECT * FROM registros_tomas ORDER BY fecha DESC, horaProgramada ASC")
    fun listarRegistros(): Flow<List<RegistroToma>>

    @Query(
        """
        SELECT * FROM registros_tomas
        WHERE fecha = :fecha
        ORDER BY horaProgramada ASC
        """
    )
    fun listarRegistrosPorFecha(fecha: String): Flow<List<RegistroToma>>

    @Query(
        """
        SELECT * FROM registros_tomas
        WHERE medicamentoId = :medicamentoId
          AND fecha = :fecha
          AND horaProgramada = :horaProgramada
        LIMIT 1
        """
    )
    suspend fun buscarRegistro(
        medicamentoId: Int,
        fecha: String,
        horaProgramada: String
    ): RegistroToma?

    @Query(
        """
        UPDATE registros_tomas
        SET estado = :estado,
            horaConfirmacion = :horaConfirmacion
        WHERE id = :id
        """
    )
    suspend fun actualizarEstado(
        id: Long,
        estado: String,
        horaConfirmacion: String?
    )

    @Query("SELECT * FROM registros_tomas WHERE fecha = :fecha")
    suspend fun obtenerRegistrosPorFecha(fecha: String): List<RegistroToma>

    // El worker consulta esta lista para cerrar pendientes vencidas,
    // incluso si pertenecen a días anteriores.
    @Query(
        """
        SELECT * FROM registros_tomas
        WHERE estado = 'PENDIENTE'
        """
    )
    suspend fun listarPendientes(): List<RegistroToma>

    @Transaction
    suspend fun insertarRegistroSiNoExiste(registro: RegistroToma): Long {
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