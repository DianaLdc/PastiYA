package com.example.pastiya.alarma

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import com.example.pastiya.data.AppDatabase
import com.example.pastiya.data.RegistroToma
import com.example.pastiya.data.Tomas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class AccionReceiver : BroadcastReceiver() {

    companion object {
        const val ACCION_TOMADA = "com.example.pastiya.ACCION_TOMADA"
        const val ACCION_POSPONER = "com.example.pastiya.ACCION_POSPONER"
        const val ACCION_AUTO_POSPONER = "com.example.pastiya.AUTO_POSPONER"
        const val ACCION_AUTO_OMITIR = "com.example.pastiya.AUTO_OMITIR"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val codigo = intent.getIntExtra(AlarmaReceiver.EXTRA_ID, 0)
        val medId = intent.getIntExtra(AlarmaReceiver.EXTRA_MED_ID, 0)
        val fecha = intent.getStringExtra(AlarmaReceiver.EXTRA_FECHA)
            ?.takeIf(String::isNotBlank) ?: LocalDate.now().toString()
        val hora = intent.getStringExtra(AlarmaReceiver.EXTRA_HORA).orEmpty()

        val resultado = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (medId <= 0 || hora.isBlank()) return@launch
                val dao = AppDatabase.obtener(context.applicationContext).medicamentoDao()
                val registro = obtenerOCrearRegistro(
                    dao = dao,
                    medicamentoId = medId,
                    nombre = intent.getStringExtra(AlarmaReceiver.EXTRA_NOMBRE) ?: "Medicamento",
                    fecha = fecha,
                    hora = hora
                ) ?: return@launch

                when (intent.action) {
                    ACCION_TOMADA -> {
                        val ahoraMillis = System.currentTimeMillis()
                        val minutos = intent.getIntExtra(AlarmaReceiver.EXTRA_MINUTOS, 10)
                        val limiteFallback = parsearFecha(fecha)?.let { fechaLocal ->
                            Tomas.limiteOmitirSiNoSeRegistroPosposicion(
                                fecha = fechaLocal,
                                hora = Tomas.parsearHora(hora) ?: return@launch,
                                minutosPosponer = minutos
                            ).atZone(java.time.ZoneId.systemDefault())
                                .toInstant().toEpochMilli()
                        } ?: return@launch
                        val limite = registro.fechaLimiteOmitirMillis ?: limiteFallback
                        if (ahoraMillis >= limite) return@launch

                        val confirmada = dao.confirmarTomaAntesDelLimite(
                            id = registro.id,
                            horaConfirmacion = LocalTime.now().format(
                                DateTimeFormatter.ofPattern("hh:mm a", Locale.US)
                            ),
                            ahoraMillis = ahoraMillis
                        ) == 1
                        if (confirmada) {
                            AlarmaScheduler.cancelarToma(context, medId, fecha, hora)
                            mostrarToast(context, "¡Listo! Tomaste tu medicina")
                        }
                    }

                    ACCION_POSPONER, ACCION_AUTO_POSPONER -> {
                        // La única posposición se autoriza solo mientras pospuestas = 0.
                        if (registro.estado != "PENDIENTE" || registro.pospuestas != 0) {
                            AlarmaScheduler.cancelarAccionesDiferidas(context, codigo)
                            return@launch
                        }
                        val minutos = intent.getIntExtra(AlarmaReceiver.EXTRA_MINUTOS, 10)
                            .coerceIn(1, 60)
                        val ahoraMillis = System.currentTimeMillis()
                        val limite = ahoraMillis + minutos * 120_000L
                        val actualizada = dao.registrarPosposicionUnica(
                            medicamentoId = medId,
                            fecha = fecha,
                            horaProgramada = hora,
                            fechaLimiteOmitirMillis = limite
                        ) == 1
                        if (actualizada) {
                            AlarmaScheduler.cancelarAccionesDiferidas(context, codigo)
                            AlarmaScheduler.posponer(
                                context = context,
                                nombre = intent.getStringExtra(AlarmaReceiver.EXTRA_NOMBRE)
                                    ?: "tu medicina",
                                dosis = intent.getStringExtra(AlarmaReceiver.EXTRA_DOSIS).orEmpty(),
                                medicamentoId = medId,
                                fechaProgramada = fecha,
                                horaProgramada = hora,
                                codigo = codigo,
                                minutos = minutos,
                                estilo = intent.getStringExtra(AlarmaReceiver.EXTRA_ESTILO) ?: "ALARMA",
                                baseMillis = ahoraMillis
                            )
                            NotificationManagerCompat.from(context).cancel(codigo)
                            if (intent.action == ACCION_POSPONER) {
                                mostrarToast(context, "Te avisaré de nuevo en $minutos minutos")
                            }
                        }
                    }

                    ACCION_AUTO_OMITIR -> {
                        dao.marcarOmitidaSiVencio(
                            medicamentoId = medId,
                            fecha = fecha,
                            horaProgramada = hora,
                            ahoraMillis = System.currentTimeMillis()
                        )
                        NotificationManagerCompat.from(context).cancel(codigo)
                        AlarmaScheduler.cancelarAccionesDiferidas(context, codigo)
                    }
                }
            } catch (_: Exception) {
                // La alarma ya ocurrió; WorkManager volverá a sincronizar Room.
            } finally {
                resultado.finish()
            }
        }
    }

    private suspend fun obtenerOCrearRegistro(
        dao: com.example.pastiya.data.MedicamentoDao,
        medicamentoId: Int,
        nombre: String,
        fecha: String,
        hora: String
    ): RegistroToma? {
        dao.buscarRegistro(medicamentoId, fecha, hora)?.let { return it }
        dao.insertarRegistroSiNoExiste(
            RegistroToma(
                medicamentoId = medicamentoId,
                medicamentoNombre = nombre,
                fecha = fecha,
                horaProgramada = hora,
                estado = "PENDIENTE"
            )
        )
        return dao.buscarRegistro(medicamentoId, fecha, hora)
    }

    private fun mostrarToast(context: Context, mensaje: String) {
        android.os.Handler(context.mainLooper).post {
            Toast.makeText(context, mensaje, Toast.LENGTH_LONG).show()
        }
    }

    private fun parsearFecha(texto: String): LocalDate? = try {
        LocalDate.parse(texto, DateTimeFormatter.ISO_LOCAL_DATE)
    } catch (_: Exception) {
        try {
            LocalDate.parse(texto, DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        } catch (_: Exception) {
            null
        }
    }
}
