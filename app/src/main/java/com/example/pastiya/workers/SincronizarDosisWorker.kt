package com.example.pastiya.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.pastiya.data.AppDatabase
import com.example.pastiya.data.RegistroToma
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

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

            val formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy")

            val formatoHora = DateTimeFormatter.ofPattern(
                "hh:mm a",
                Locale.US
            )

            val dias = listOf(
                "Lunes",
                "Martes",
                "Miércoles",
                "Jueves",
                "Viernes",
                "Sábado",
                "Domingo"
            )

            val diaHoy = dias[hoy.dayOfWeek.value - 1]

            val medicamentos = dao.listarTodosMedicamentos()

            val registrosExistentes =
                dao.obtenerRegistrosPorFecha(fechaISO)

            for (medicamento in medicamentos) {

                val inicio = try {
                    LocalDate.parse(
                        medicamento.fechaInicio,
                        formatoFecha
                    )
                } catch (e: Exception) {
                    continue
                }

                val fin = try {
                    LocalDate.parse(
                        medicamento.fechaFinal,
                        formatoFecha
                    )
                } catch (e: Exception) {
                    continue
                }

                if (hoy.isBefore(inicio) || hoy.isAfter(fin)) {
                    continue
                }

                val diasMedicamento = medicamento.diasSemana
                    .split(",")
                    .map { it.trim().lowercase() }

                if (diaHoy.lowercase() !in diasMedicamento) {
                    continue
                }

                val horarios = medicamento.horario
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }

                for (horario in horarios) {

                    val horaProgramada = try {
                        LocalTime.parse(horario, formatoHora)
                    } catch (e: Exception) {
                        continue
                    }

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