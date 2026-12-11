package com.example.pastiya.alarma

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.pastiya.data.Medicamento
import com.example.pastiya.data.Tomas
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object AlarmaScheduler {

    private const val DIAS_A_PROGRAMAR = 2

    private fun puedeProgramar(alarmManager: AlarmManager): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    // Mantiene compatible la llamada existente desde MainActivity.
    fun programarHoy(context: Context, medicamentos: List<Medicamento>) {
        programarVentana(context, medicamentos)
    }

    // Programa hoy y mañana. El worker periódico renueva esta ventana.
    fun programarVentana(context: Context, medicamentos: List<Medicamento>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!puedeProgramar(alarmManager)) return

        val ahora = LocalDateTime.now()
        val hoy = ahora.toLocalDate()

        for (medicamento in medicamentos) {
            for (desplazamiento in 0 until DIAS_A_PROGRAMAR) {
                val fecha = hoy.plusDays(desplazamiento.toLong())
                val fechaISO = fecha.format(DateTimeFormatter.ISO_LOCAL_DATE)

                for (hora in Tomas.tomasDelDia(medicamento, fecha)) {
                    val momento = LocalDateTime.of(fecha, hora)
                    if (!momento.isAfter(ahora)) continue

                    val horaTexto = Tomas.textoHora(hora)
                    val identidad = identidadAlarma(medicamento.id, fechaISO, horaTexto)
                    val codigo = identidad.hashCode() and Int.MAX_VALUE
                    val millis = momento.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

                    programar(
                        context = context,
                        alarmManager = alarmManager,
                        millis = millis,
                        codigo = codigo,
                        identidad = identidad,
                        nombre = medicamento.nombre,
                        dosis = "${medicamento.dosis} ${medicamento.unidad}",
                        estilo = medicamento.estiloAviso,
                        medicamentoId = medicamento.id,
                        fechaProgramada = fechaISO,
                        horaProgramada = horaTexto,
                        minutosPosponer = medicamento.minutosPosponer
                    )
                }
            }
        }
    }

    // Se usa al editar. El mismo método puede llamarse antes de eliminar un medicamento.
    fun cancelarDeMedicamento(context: Context, medicamento: Medicamento) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val hoy = LocalDate.now()

        for (desplazamiento in 0 until DIAS_A_PROGRAMAR) {
            val fecha = hoy.plusDays(desplazamiento.toLong())
            val fechaISO = fecha.format(DateTimeFormatter.ISO_LOCAL_DATE)

            for (hora in Tomas.tomasDelDia(medicamento, fecha)) {
                val identidad = identidadAlarma(
                    medicamento.id,
                    fechaISO,
                    Tomas.textoHora(hora)
                )
                val codigo = identidad.hashCode() and Int.MAX_VALUE
                cancelarPorIdentidad(context, alarmManager, codigo, identidad)

                // También cancelar cualquier posposición pendiente de esta toma.
                for (cantidadPospuestas in 1..AlarmaReceiver.MAX_POSPUESTAS) {
                    val identidadPospuesta =
                        "pastiya://pospuesta/$codigo/$cantidadPospuestas"
                    cancelarPorIdentidad(
                        context,
                        alarmManager,
                        codigo,
                        identidadPospuesta
                    )
                }
            }
        }

        // Cancelar posibles avisos pospuestos de este medicamento.
        // El identificador de pospuesta incluye el código de la toma.
        for (indice in 0..9) {
            val codigoAntiguo = medicamento.id * 100 + indice
            for (pospuestas in 1..AlarmaReceiver.MAX_POSPUESTAS) {
                val identidadPospuesta = "pastiya://pospuesta/$codigoAntiguo/$pospuestas"
                cancelarPorIdentidad(
                    context,
                    alarmManager,
                    codigoAntiguo,
                    identidadPospuesta
                )
            }

            // Alarmas creadas por la implementación anterior, sin URI única.
            val antiguo = PendingIntent.getBroadcast(
                context,
                codigoAntiguo,
                Intent(context, AlarmaReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (antiguo != null) {
                alarmManager.cancel(antiguo)
                antiguo.cancel()
            }
        }
    }

    fun programarPrueba(context: Context, segundos: Int = 30) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!puedeProgramar(alarmManager)) return

        val identidad = "pastiya://prueba/${System.currentTimeMillis()}"
        programar(
            context = context,
            alarmManager = alarmManager,
            millis = System.currentTimeMillis() + segundos * 1000L,
            codigo = 999999,
            identidad = identidad,
            nombre = "Medicina de prueba",
            dosis = "1 pastilla",
            estilo = "VOZ",
            medicamentoId = 0,
            fechaProgramada = "",
            horaProgramada = "",
            minutosPosponer = 1
        )
    }

    fun posponer(
        context: Context,
        nombre: String,
        dosis: String,
        medicamentoId: Int,
        fechaProgramada: String,
        horaProgramada: String,
        codigo: Int,
        minutos: Int,
        estilo: String = "ALARMA",
        pospuestas: Int = 0
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!puedeProgramar(alarmManager)) return

        val identidad = "pastiya://pospuesta/$codigo/$pospuestas"
        programar(
            context = context,
            alarmManager = alarmManager,
            millis = System.currentTimeMillis() + minutos * 60_000L,
            codigo = codigo,
            identidad = identidad,
            nombre = nombre,
            dosis = dosis,
            medicamentoId = medicamentoId,
            fechaProgramada = fechaProgramada,
            horaProgramada = horaProgramada,
            estilo = estilo,
            minutosPosponer = minutos,
            pospuestas = pospuestas
        )
    }

    private fun identidadAlarma(medicamentoId: Int, fecha: String, hora: String): String =
        "pastiya://medicamento/$medicamentoId/$fecha/${Uri.encode(hora)}"

    private fun cancelarPorIdentidad(
        context: Context,
        alarmManager: AlarmManager,
        codigo: Int,
        identidad: String
    ) {
        val intent = Intent(context, AlarmaReceiver::class.java).apply {
            data = Uri.parse(identidad)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            codigo,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun programar(
        context: Context,
        alarmManager: AlarmManager,
        millis: Long,
        codigo: Int,
        identidad: String,
        nombre: String,
        dosis: String,
        medicamentoId: Int,
        fechaProgramada: String,
        horaProgramada: String,
        estilo: String = "ALARMA",
        minutosPosponer: Int = 10,
        pospuestas: Int = 0
    ) {
        val intent = Intent(context, AlarmaReceiver::class.java).apply {
            data = Uri.parse(identidad)
            putExtra(AlarmaReceiver.EXTRA_NOMBRE, nombre)
            putExtra(AlarmaReceiver.EXTRA_DOSIS, dosis)
            putExtra(AlarmaReceiver.EXTRA_ID, codigo)
            putExtra(AlarmaReceiver.EXTRA_ESTILO, estilo)
            putExtra(AlarmaReceiver.EXTRA_MED_ID, medicamentoId)
            putExtra(AlarmaReceiver.EXTRA_FECHA, fechaProgramada)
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
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pendingIntent)
    }
}
