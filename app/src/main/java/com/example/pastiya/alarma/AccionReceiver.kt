package com.example.pastiya.alarma

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import com.example.pastiya.data.AppDatabase
import com.example.pastiya.data.RegistroToma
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
    }

    override fun onReceive(context: Context, intent: Intent) {
        val nombre = intent.getStringExtra(AlarmaReceiver.EXTRA_NOMBRE) ?: "tu medicina"
        val dosis = intent.getStringExtra(AlarmaReceiver.EXTRA_DOSIS) ?: ""
        val codigo = intent.getIntExtra(AlarmaReceiver.EXTRA_ID, 0)
        val medId = intent.getIntExtra(AlarmaReceiver.EXTRA_MED_ID, 0)
        val fecha = intent.getStringExtra(AlarmaReceiver.EXTRA_FECHA)
            ?.takeIf { it.isNotBlank() }
            ?: LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val hora = intent.getStringExtra(AlarmaReceiver.EXTRA_HORA) ?: ""
        val minutos = intent.getIntExtra(AlarmaReceiver.EXTRA_MINUTOS, 10)
        val estilo = intent.getStringExtra(AlarmaReceiver.EXTRA_ESTILO) ?: "ALARMA"
        val pospuestas = intent.getIntExtra(AlarmaReceiver.EXTRA_POSPUESTAS, 0)

        NotificationManagerCompat.from(context).cancel(codigo)

        when (intent.action) {
            ACCION_TOMADA -> {
                Toast.makeText(
                    context,
                    "¡Listo! Tomaste tu medicina",
                    Toast.LENGTH_LONG
                ).show()

                if (medId > 0 && hora.isNotBlank()) {
                    val resultadoPendiente = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            marcarTomada(
                                context = context.applicationContext,
                                medId = medId,
                                nombre = nombre,
                                fecha = fecha,
                                hora = hora
                            )
                        } finally {
                            resultadoPendiente.finish()
                        }
                    }
                }
            }

            ACCION_POSPONER -> {
                Toast.makeText(
                    context,
                    "Te aviso de nuevo en $minutos minutos",
                    Toast.LENGTH_LONG
                ).show()

                AlarmaScheduler.posponer(
                    context = context,
                    nombre = nombre,
                    dosis = dosis,
                    medicamentoId = medId,
                    fechaProgramada = fecha,
                    horaProgramada = hora,
                    codigo = codigo,
                    minutos = minutos,
                    estilo = estilo,
                    pospuestas = pospuestas + 1
                )
            }
        }
    }

    private suspend fun marcarTomada(
        context: Context,
        medId: Int,
        nombre: String,
        fecha: String,
        hora: String
    ) {
        val dao = AppDatabase.obtener(context).medicamentoDao()
        val ahora = LocalTime.now().format(
            DateTimeFormatter.ofPattern("hh:mm a", Locale.US)
        )

        val existente = dao.buscarRegistro(
            medicamentoId = medId,
            fecha = fecha,
            horaProgramada = hora
        )

        if (existente == null) {
            dao.insertarRegistro(
                RegistroToma(
                    medicamentoId = medId,
                    medicamentoNombre = nombre,
                    fecha = fecha,
                    horaProgramada = hora,
                    estado = "TOMADA",
                    horaConfirmacion = ahora
                )
            )
        } else {
            dao.actualizarEstado(
                id = existente.id,
                estado = "TOMADA",
                horaConfirmacion = ahora
            )
        }
    }
}
