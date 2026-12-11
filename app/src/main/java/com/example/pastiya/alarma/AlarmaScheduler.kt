package com.example.pastiya.alarma

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.example.pastiya.data.Medicamento
import com.example.pastiya.data.Tomas
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Programa los avisos y las transiciones temporizadas de cada toma. */
object AlarmaScheduler {

    private const val DIAS_A_PROGRAMAR = 2
    private const val ESPERA_PRIMER_AVISO_MILLIS = 60_000L
    private const val ACCION_AUTO_POSPONER = "com.example.pastiya.AUTO_POSPONER"
    private const val ACCION_AUTO_OMITIR = "com.example.pastiya.AUTO_OMITIR"

    fun programarHoy(context: Context, medicamentos: List<Medicamento>) =
        programarVentana(context, medicamentos)

    /** Programa las tomas de hoy y mañana; el worker renueva esta ventana. */
    fun programarVentana(context: Context, medicamentos: List<Medicamento>) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val ahora = LocalDateTime.now()
        val hoy = ahora.toLocalDate()

        medicamentos.forEach { medicamento ->
            for (desplazamiento in 0 until DIAS_A_PROGRAMAR) {
                val fecha = hoy.plusDays(desplazamiento.toLong())
                val fechaISO = fecha.format(DateTimeFormatter.ISO_LOCAL_DATE)
                Tomas.tomasDelDia(medicamento, fecha)
                    .filter { LocalDateTime.of(fecha, it).isAfter(ahora) }
                    .forEach { hora ->
                        val momento = LocalDateTime.of(fecha, hora)
                        val horaTexto = Tomas.textoHora(hora)
                        val identidad = identidadAlarma(medicamento.id, fechaISO, horaTexto)
                        val codigo = codigoDeToma(medicamento.id, fechaISO, horaTexto)
                        programarAviso(
                            context = context,
                            manager = manager,
                            cuando = momento.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                            codigo = codigo,
                            identidad = identidad,
                            nombre = medicamento.nombre,
                            dosis = "${medicamento.dosis} ${medicamento.unidad}".trim(),
                            estilo = medicamento.estiloAviso,
                            medicamentoId = medicamento.id,
                            fecha = fechaISO,
                            hora = horaTexto,
                            minutos = medicamento.minutosPosponer,
                            pospuestas = 0
                        )
                    }
            }
        }
    }

    /** Al no responder al primer aviso, se intenta posponer exactamente una vez. */
    fun programarAutoPosponerPrimeraAlerta(
        context: Context,
        codigo: Int,
        nombre: String,
        dosis: String,
        medicamentoId: Int,
        fecha: String,
        hora: String,
        minutos: Int,
        estilo: String
    ) {
        programarAccionDiferida(
            context = context,
            codigo = codigo,
            identidad = "pastiya://auto-posponer/$codigo",
            accion = ACCION_AUTO_POSPONER,
            enMillis = System.currentTimeMillis() + ESPERA_PRIMER_AVISO_MILLIS,
            nombre = nombre,
            dosis = dosis,
            medicamentoId = medicamentoId,
            fecha = fecha,
            hora = hora,
            minutos = minutos,
            estilo = estilo,
            pospuestas = 0
        )
    }

    /** Al confirmar se cancelan las acciones temporizadas de esa dosis. */
    fun cancelarAccionesDiferidas(context: Context, codigo: Int) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        listOf(
            "pastiya://auto-posponer/$codigo",
            "pastiya://auto-omitir/$codigo"
        ).forEach { identidad ->
            val pi = obtenerAccionPendiente(context, codigo, identidad, null)
            if (pi != null) {
                manager.cancel(pi)
                pi.cancel()
            }
        }
    }

    fun cancelarToma(context: Context, medicamentoId: Int, fecha: String, hora: String) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val codigo = codigoDeToma(medicamentoId, fecha, hora)
        listOf(
            identidadAlarma(medicamentoId, fecha, hora),
            "pastiya://segundo-aviso/$codigo"
        ).forEach { identidad ->
            val pendingIntent = obtenerReceiverPendiente(context, codigo, identidad)
            if (pendingIntent != null) {
                manager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
        cancelarAccionesDiferidas(context, codigo)
        NotificationManagerCompat.from(context).cancel(codigo)
    }

    /** Agenda la segunda alerta y el cierre automático al final de su intervalo. */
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
        baseMillis: Long = System.currentTimeMillis()
    ) {
        val demoraMillis = minutos.coerceAtLeast(1) * 60_000L
        val segundoAviso = baseMillis + demoraMillis
        val fechaLimiteOmitir = segundoAviso + demoraMillis

        programarAviso(
            context = context,
            manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager,
            cuando = segundoAviso,
            codigo = codigo,
            identidad = "pastiya://segundo-aviso/$codigo",
            nombre = nombre,
            dosis = dosis,
            estilo = estilo,
            medicamentoId = medicamentoId,
            fecha = fechaProgramada,
            hora = horaProgramada,
            minutos = minutos,
            pospuestas = 1
        )
        programarAccionDiferida(
            context = context,
            codigo = codigo,
            identidad = "pastiya://auto-omitir/$codigo",
            accion = ACCION_AUTO_OMITIR,
            enMillis = fechaLimiteOmitir,
            nombre = nombre,
            dosis = dosis,
            medicamentoId = medicamentoId,
            fecha = fechaProgramada,
            hora = horaProgramada,
            minutos = minutos,
            estilo = estilo,
            pospuestas = 1
        )
    }

    /** Cancela alarmas futuras de un medicamento (útil también antes de eliminarlo). */
    fun cancelarDeMedicamento(context: Context, medicamento: Medicamento) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val hoy = LocalDate.now()
        for (desplazamiento in 0 until DIAS_A_PROGRAMAR) {
            val fecha = hoy.plusDays(desplazamiento.toLong())
            val fechaISO = fecha.format(DateTimeFormatter.ISO_LOCAL_DATE)
            Tomas.tomasDelDia(medicamento, fecha).forEach { hora ->
                val horaTexto = Tomas.textoHora(hora)
                val identidad = identidadAlarma(medicamento.id, fechaISO, horaTexto)
                val codigo = identidad.hashCode() and Int.MAX_VALUE
                listOf(
                    identidad,
                    "pastiya://segundo-aviso/$codigo"
                ).forEach { uri ->
                    val pi = obtenerReceiverPendiente(context, codigo, uri)
                    if (pi != null) {
                        manager.cancel(pi)
                        pi.cancel()
                    }
                }
                cancelarAccionesDiferidas(context, codigo)
            }
        }
    }

    fun programarPrueba(context: Context, segundos: Int = 30) {
        val identidad = "pastiya://prueba/${System.currentTimeMillis()}"
        programarAviso(
            context = context,
            manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager,
            cuando = System.currentTimeMillis() + segundos.coerceAtLeast(1) * 1000L,
            codigo = 999999,
            identidad = identidad,
            nombre = "Medicina de prueba",
            dosis = "1 pastilla",
            estilo = "VOZ",
            medicamentoId = 0,
            fecha = "",
            hora = "",
            minutos = 1,
            pospuestas = 0
        )
    }

    private fun identidadAlarma(medicamentoId: Int, fecha: String, hora: String) =
        "pastiya://medicamento/$medicamentoId/$fecha/${Uri.encode(hora)}"

    fun codigoDeToma(medicamentoId: Int, fecha: String, hora: String): Int =
        identidadAlarma(medicamentoId, fecha, hora).hashCode() and Int.MAX_VALUE

    private fun programarAviso(
        context: Context,
        manager: AlarmManager,
        cuando: Long,
        codigo: Int,
        identidad: String,
        nombre: String,
        dosis: String,
        estilo: String,
        medicamentoId: Int,
        fecha: String,
        hora: String,
        minutos: Int,
        pospuestas: Int
    ) {
        val intent = Intent(context, AlarmaReceiver::class.java).apply {
            data = Uri.parse(identidad)
            putExtra(AlarmaReceiver.EXTRA_NOMBRE, nombre)
            putExtra(AlarmaReceiver.EXTRA_DOSIS, dosis)
            putExtra(AlarmaReceiver.EXTRA_ID, codigo)
            putExtra(AlarmaReceiver.EXTRA_ESTILO, estilo)
            putExtra(AlarmaReceiver.EXTRA_MED_ID, medicamentoId)
            putExtra(AlarmaReceiver.EXTRA_FECHA, fecha)
            putExtra(AlarmaReceiver.EXTRA_HORA, hora)
            putExtra(AlarmaReceiver.EXTRA_MINUTOS, minutos)
            putExtra(AlarmaReceiver.EXTRA_POSPUESTAS, pospuestas)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            codigo,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        programarExactaOAlternativa(manager, cuando, pendingIntent)
    }

    private fun programarAccionDiferida(
        context: Context,
        codigo: Int,
        identidad: String,
        accion: String,
        enMillis: Long,
        nombre: String,
        dosis: String,
        medicamentoId: Int,
        fecha: String,
        hora: String,
        minutos: Int,
        estilo: String,
        pospuestas: Int
    ) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AccionReceiver::class.java).apply {
            action = accion
            data = Uri.parse(identidad)
            putExtra(AlarmaReceiver.EXTRA_NOMBRE, nombre)
            putExtra(AlarmaReceiver.EXTRA_DOSIS, dosis)
            putExtra(AlarmaReceiver.EXTRA_ID, codigo)
            putExtra(AlarmaReceiver.EXTRA_MED_ID, medicamentoId)
            putExtra(AlarmaReceiver.EXTRA_FECHA, fecha)
            putExtra(AlarmaReceiver.EXTRA_HORA, hora)
            putExtra(AlarmaReceiver.EXTRA_MINUTOS, minutos)
            putExtra(AlarmaReceiver.EXTRA_ESTILO, estilo)
            putExtra(AlarmaReceiver.EXTRA_POSPUESTAS, pospuestas)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            codigo,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        programarExactaOAlternativa(manager, enMillis, pendingIntent)
    }

    private fun programarExactaOAlternativa(
        manager: AlarmManager,
        cuando: Long,
        pendingIntent: PendingIntent
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pendingIntent)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pendingIntent)
        }
    }

    private fun obtenerReceiverPendiente(context: Context, codigo: Int, identidad: String) =
        PendingIntent.getBroadcast(
            context,
            codigo,
            Intent(context, AlarmaReceiver::class.java).setData(Uri.parse(identidad)),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

    private fun obtenerAccionPendiente(
        context: Context,
        codigo: Int,
        identidad: String,
        accion: String?
    ) = PendingIntent.getBroadcast(
        context,
        codigo,
        Intent(context, AccionReceiver::class.java).apply {
            this.action = accion ?: if (identidad.contains("auto-posponer")) {
                ACCION_AUTO_POSPONER
            } else {
                ACCION_AUTO_OMITIR
            }
            data = Uri.parse(identidad)
        },
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    )
}
