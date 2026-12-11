package com.example.pastiya.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.pastiya.data.AppDatabase
import com.example.pastiya.data.RegistroToma
import com.example.pastiya.data.Tomas
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class SincronizarDosisWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {

        return try {
            val dao = AppDatabase.obtener(applicationContext)
                .medicamentoDao()

            val ahora = LocalTime.now()
            val hoy = LocalDate.now()

            val fechaISO = hoy.format(
                DateTimeFormatter.ISO_LOCAL_DATE
            )

            val medicamentos = dao.listarTodosMedicamentos()

            val registrosExistentes =
                dao.obtenerRegistrosPorFecha(fechaISO)

            for (medicamento in medicamentos) {

                // Las horas de hoy salen de Tomas (periodo, días y frecuencia reales)
                for (horaProgramada in Tomas.tomasDelDia(medicamento, hoy)) {

                    val horario = Tomas.textoHora(horaProgramada)

                    val registroExistente = registrosExistentes.firstOrNull {
                        it.medicamentoId == medicamento.id &&
                                it.horaProgramada == horario
                    }

                    if (registroExistente == null) {

                        val estadoInicial = if (
                            ahora.isAfter(horaProgramada)
                        ) {
                            "OMITIDA"
                        } else {
                            "PENDIENTE"
                        }

                        dao.insertarRegistroSiNoExiste(
                            RegistroToma(
                                medicamentoId = medicamento.id,
                                medicamentoNombre = medicamento.nombre,
                                fecha = fechaISO,
                                horaProgramada = horario,
                                estado = estadoInicial
                            )
                        )

                    } else if (
                        registroExistente.estado == "PENDIENTE" &&
                        ahora.isAfter(horaProgramada)
                    ) {

                        dao.actualizarEstado(
                            id = registroExistente.id,
                            estado = "OMITIDA",
                            horaConfirmacion = null
                        )
                    }
                }
            }

            Result.success()

        } catch (e: Exception) {
            Result.retry()
        }
    }
}