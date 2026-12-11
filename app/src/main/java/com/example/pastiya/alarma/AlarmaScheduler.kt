package com.example.pastiya.alarma

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.pastiya.data.Medicamento
import com.example.pastiya.data.Tomas
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object AlarmaScheduler {

    private fun puedeProgramar(alarmManager: AlarmManager): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()
    }

    // Programa las alarmas que faltan hoy para la lista de medicamentos
    fun programarHoy(context: Context, medicamentos: List<Medicamento>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!puedeProgramar(alarmManager)) return

        val hoy = LocalDate.now()
        val ahora = LocalDateTime.now()

        for (med in medicamentos) {
            // Las horas de hoy salen de Tomas (periodo, días y frecuencia reales)
            val horas = Tomas.tomasDelDia(med, hoy)

            for ((indice, hora) in horas.withIndex()) {
                val momento = LocalDateTime.of(hoy, hora)
                if (!momento.isAfter(ahora)) continue

                val millis = momento.atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()

                programar(
                    context = context,
                    alarmManager = alarmManager,
                    millis = millis,
                    codigo = med.id * 100 + indice,
                    nombre = med.nombre,
                    dosis = "${med.dosis} ${med.unidad}",
                    estilo = med.estiloAviso,
                    medicamentoId = med.id,
                    horaProgramada = Tomas.textoHora(hora),
                    minutosPosponer = med.minutosPosponer
                )
            }
        }
    }

    // Alarma de prueba: suena en X segundos
    fun programarPrueba(context: Context, segundos: Int = 30) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!puedeProgramar(alarmManager)) return

        programar(
            context = context,
            alarmManager = alarmManager,
            millis = System.currentTimeMillis() + segundos * 1000L,
            codigo = 999999,
            nombre = "Medicina de prueba",
            dosis = "1 pastilla",
            estilo = "VOZ",
            medicamentoId = 0,
            horaProgramada = "",
            minutosPosponer = 1
        )
    }

    // Vuelve a avisar dentro de X minutos
    fun posponer(
        context: Context,
        nombre: String,
        dosis: String,
        medicamentoId: Int,
        horaProgramada: String,
        codigo: Int,
        minutos: Int,
        estilo: String = "ALARMA",
        pospuestas: Int = 0
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!puedeProgramar(alarmManager)) return

        programar(
            context = context,
            alarmManager = alarmManager,
            millis = System.currentTimeMillis() + minutos * 60_000L,
            codigo = codigo,
            nombre = nombre,
            dosis = dosis,
            medicamentoId = medicamentoId,
            horaProgramada = horaProgramada,
            estilo = estilo,
            minutosPosponer = minutos,
            pospuestas = pospuestas
        )
    }

    // Cancela las alarmas programadas de una medicina (se usa al editarla)
    fun cancelarDeMedicamento(context: Context, medicamento: Medicamento) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        for (indice in 0..9) {
            val codigo = medicamento.id * 100 + indice
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                codigo,
                Intent(context, AlarmaReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    private fun programar(
        context: Context,
        alarmManager: AlarmManager,
        millis: Long,
        codigo: Int,
        nombre: String,
        dosis: String,
        medicamentoId: Int,
        horaProgramada: String,
        estilo: String = "ALARMA",
        minutosPosponer: Int = 10,
        pospuestas: Int = 0
    ) {
        val intent = Intent(context, AlarmaReceiver::class.java).apply {
            putExtra(AlarmaReceiver.EXTRA_NOMBRE, nombre)
            putExtra(AlarmaReceiver.EXTRA_DOSIS, dosis)
            putExtra(AlarmaReceiver.EXTRA_ID, codigo)
            putExtra(AlarmaReceiver.EXTRA_ESTILO, estilo)
            putExtra(AlarmaReceiver.EXTRA_MED_ID, medicamentoId)
            putExtra(AlarmaReceiver.EXTRA_HORA, horaProgramada)
            putExtra(AlarmaReceiver.EXTRA_MINUTOS, minutosPosponer)
            putExtra(AlarmaReceiver.EXTRA_POSPUESTAS, pospuestas)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            codigo,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            millis,
            pendingIntent
        )
    }
}