package com.example.pastiya.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.pastiya.alarma.AlarmaScheduler
import com.example.pastiya.data.AppDatabase
import com.example.pastiya.data.RegistroToma
import com.example.pastiya.data.Tomas
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class SincronizarDosisWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = try {
        val dao = AppDatabase.obtener(applicationContext).medicamentoDao()
        val ahora = LocalDateTime.now()
        val hoy = ahora.toLocalDate()
        val medicamentos = dao.listarTodosMedicamentos()

        // Tener una fila por toma permite que Hoy e Historial muestren también
        // las dosis próximas. Si la hora de hoy ya pasó, nace PENDIENTE y se
        // cierra solamente cuando termina el plazo real de respuesta.
        for (desplazamiento in 0 until 30) {
            val fecha = hoy.plusDays(desplazamiento.toLong())
            val fechaRegistro = fecha.format(DateTimeFormatter.ISO_LOCAL_DATE)
            medicamentos.forEach { medicamento ->
                Tomas.tomasDelDia(medicamento, fecha).forEach { hora ->
                    dao.insertarRegistroSiNoExiste(
                        RegistroToma(
                            medicamentoId = medicamento.id,
                            medicamentoNombre = medicamento.nombre,
                            fecha = fechaRegistro,
                            horaProgramada = Tomas.textoHora(hora),
                            estado = "PENDIENTE"
                        )
                    )
                }
            }
        }

        // Las tomas con posposición guardada vencen al final del segundo aviso.
        // Para eventos que ocurrieron mientras el móvil estaba apagado, usamos
        // el mismo intervalo como respaldo, sin marcar nada omitido antes de hora.
        val ahoraMillis = System.currentTimeMillis()
        for (registro in dao.listarPendientes()) {
            val fecha = parsearFechaRegistro(registro.fecha) ?: continue
            val hora = Tomas.parsearHora(registro.horaProgramada) ?: continue
            val fechaHoraToma = LocalDateTime.of(fecha, hora)
            val medicamento = medicamentos.firstOrNull { it.id == registro.medicamentoId }
            val minutos = medicamento?.minutosPosponer ?: 10
            val limiteCalculado = Tomas.limiteOmitirSiNoSeRegistroPosposicion(
                fecha = fecha,
                hora = hora,
                minutosPosponer = minutos
            ).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val limite = registro.fechaLimiteOmitirMillis ?: limiteCalculado

            if (ahoraMillis >= limite) {
                if (registro.pospuestas == 1 && registro.fechaLimiteOmitirMillis != null) {
                    dao.marcarOmitidaSiVencio(
                        medicamentoId = registro.medicamentoId,
                        fecha = registro.fecha,
                        horaProgramada = registro.horaProgramada,
                        ahoraMillis = ahoraMillis
                    )
                } else {
                    dao.actualizarEstadoSiPendiente(
                        id = registro.id,
                        estado = "OMITIDA",
                        horaConfirmacion = null
                    )
                }
            } else if (fechaHoraToma.isAfter(ahora)) {
                // Las futuras siguen pendientes; no necesitan otro cambio.
                continue
            }
        }

        AlarmaScheduler.programarVentana(applicationContext, medicamentos)
        Result.success()
    } catch (_: Exception) {
        Result.retry()
    }

    private fun parsearFechaRegistro(texto: String): LocalDate? = try {
        LocalDate.parse(texto, DateTimeFormatter.ISO_LOCAL_DATE)
    } catch (_: Exception) {
        // Compatibilidad con registros antiguos dd/MM/yyyy.
        try {
            LocalDate.parse(texto, DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        } catch (_: Exception) {
            null
        }
    }
}
