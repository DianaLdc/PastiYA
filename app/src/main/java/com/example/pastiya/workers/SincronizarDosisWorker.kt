package com.example.pastiya.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.pastiya.data.AppDatabase
import com.example.pastiya.data.RegistroToma
import com.example.pastiya.data.Tomas
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class SincronizarDosisWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val dao = AppDatabase.obtener(applicationContext).medicamentoDao()
            val ahora = LocalDateTime.now()
            val hoy = ahora.toLocalDate()
            val medicamentos = dao.listarTodosMedicamentos()

            // Crear registros para una ventana de 30 días:
            // hoy y los siguientes 29 días.
            for (desplazamiento in 0 until 30) {
                val fecha = hoy.plusDays(desplazamiento.toLong())
                val fechaRegistro = fecha.format(DateTimeFormatter.ISO_LOCAL_DATE)

                for (medicamento in medicamentos) {
                    val horas = Tomas.tomasDelDia(medicamento, fecha)

                    for (hora in horas) {
                        val horaTexto = Tomas.textoHora(hora)

                        val momentoToma = LocalDateTime.of(fecha, hora)
                        val estadoInicial = if (momentoToma.isBefore(ahora)) {
                            "OMITIDA"
                        } else {
                            "PENDIENTE"
                        }

                        dao.insertarRegistroSiNoExiste(
                            RegistroToma(
                                medicamentoId = medicamento.id,
                                medicamentoNombre = medicamento.nombre,
                                fecha = fechaRegistro,
                                horaProgramada = horaTexto,
                                estado = estadoInicial
                            )
                        )
                    }
                }
            }

            // Cerrar pendientes vencidos de cualquier día, por ejemplo,
            // si el teléfono estuvo apagado o la app no se abrió.
            val pendientes = dao.listarPendientes()

            for (registro in pendientes) {
                val fecha = parsearFechaRegistro(registro.fecha)
                    ?: continue

                val hora = Tomas.parsearHora(registro.horaProgramada)
                    ?: continue

                val momentoToma = LocalDateTime.of(fecha, hora)

                if (momentoToma.isBefore(ahora)) {
                    dao.actualizarEstado(
                        id = registro.id,
                        estado = "OMITIDA",
                        horaConfirmacion = null
                    )
                }
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun parsearFechaRegistro(texto: String): LocalDate? {
        // Formato normalizado de registros: yyyy-MM-dd.
        try {
            return LocalDate.parse(
                texto,
                DateTimeFormatter.ISO_LOCAL_DATE
            )
        } catch (_: Exception) {
            // Compatibilidad con registros antiguos que pudieran haberse
            // guardado como dd/MM/yyyy.
        }

        return try {
            LocalDate.parse(
                texto,
                DateTimeFormatter.ofPattern("dd/MM/yyyy")
            )
        } catch (_: Exception) {
            null
        }
    }
}