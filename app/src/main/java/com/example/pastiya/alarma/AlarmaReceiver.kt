package com.example.pastiya.alarma

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.pastiya.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicBoolean

class AlarmaReceiver : BroadcastReceiver() {

    companion object {
        const val CANAL_ID = "pastiya_recordatorios"
        const val CANAL_VOZ = "pastiya_voz"
        const val CANAL_VIBRACION = "pastiya_vibracion"
        const val EXTRA_NOMBRE = "extra_nombre"
        const val EXTRA_DOSIS = "extra_dosis"
        const val EXTRA_ID = "extra_id"
        const val EXTRA_ESTILO = "extra_estilo"
        const val EXTRA_MED_ID = "extra_med_id"
        const val EXTRA_FECHA = "extra_fecha"
        const val EXTRA_HORA = "extra_hora"
        const val EXTRA_MINUTOS = "extra_minutos"
        const val EXTRA_POSPUESTAS = "extra_pospuestas"
        const val MAX_POSPUESTAS = 3
    }

    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val nombre = intent.getStringExtra(EXTRA_NOMBRE) ?: "tu medicina"
        val dosis = intent.getStringExtra(EXTRA_DOSIS) ?: ""
        val idNotificacion = intent.getIntExtra(EXTRA_ID, 0)
        val estilo = intent.getStringExtra(EXTRA_ESTILO) ?: "ALARMA"
        val medId = intent.getIntExtra(EXTRA_MED_ID, 0)
        val fecha = intent.getStringExtra(EXTRA_FECHA)
            ?.takeIf { it.isNotBlank() }
            ?: LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val hora = intent.getStringExtra(EXTRA_HORA) ?: ""
        val minutos = intent.getIntExtra(EXTRA_MINUTOS, 10)
        val pospuestas = intent.getIntExtra(EXTRA_POSPUESTAS, 0)

        crearCanales(context)

        val resultadoPendiente = goAsync()
        val finalizado = AtomicBoolean(false)
        fun finalizarUnaVez() {
            if (finalizado.compareAndSet(false, true)) {
                resultadoPendiente.finish()
            }
        }

        // Evita que el receptor quede activo si falla la consulta o el TTS.
        Handler(Looper.getMainLooper()).postDelayed(
            { finalizarUnaVez() },
            9000
        )

        CoroutineScope(Dispatchers.IO).launch {
            val yaTomada = try {
                if (medId <= 0 || hora.isBlank()) {
                    false
                } else {
                    val dao = AppDatabase.obtener(context.applicationContext)
                        .medicamentoDao()
                    dao.buscarRegistro(medId, fecha, hora)?.estado == "TOMADA"
                }
            } catch (_: Exception) {
                // Si la base de datos falla, se muestra el aviso para no perder
                // una alarma legítima por una consulta temporalmente fallida.
                false
            }

            if (yaTomada) {
                NotificationManagerCompat.from(context).cancel(idNotificacion)
                finalizarUnaVez()
                return@launch
            }

            withContext(Dispatchers.Main) {
                try {
                    mostrarAviso(
                        context = context,
                        nombre = nombre,
                        dosis = dosis,
                        idNotificacion = idNotificacion,
                        estilo = estilo,
                        medId = medId,
                        fecha = fecha,
                        hora = hora,
                        minutos = minutos,
                        pospuestas = pospuestas
                    ) {
                        finalizarUnaVez()
                    }
                } catch (_: Exception) {
                    finalizarUnaVez()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun mostrarAviso(
        context: Context,
        nombre: String,
        dosis: String,
        idNotificacion: Int,
        estilo: String,
        medId: Int,
        fecha: String,
        hora: String,
        minutos: Int,
        pospuestas: Int,
        alTerminar: () -> Unit
    ) {
        val canal = when (estilo) {
            "VOZ" -> CANAL_VOZ
            "VIBRACION" -> CANAL_VIBRACION
            else -> CANAL_ID
        }

        val intentAlarma = Intent(context, AlarmaActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOMBRE, nombre)
            putExtra(EXTRA_DOSIS, dosis)
            putExtra(EXTRA_ID, idNotificacion)
            putExtra(EXTRA_MED_ID, medId)
            putExtra(EXTRA_FECHA, fecha)
            putExtra(EXTRA_HORA, hora)
            putExtra(EXTRA_MINUTOS, minutos)
            putExtra(EXTRA_ESTILO, estilo)
            putExtra(EXTRA_POSPUESTAS, pospuestas)
        }
        val abrirAlarma = PendingIntent.getActivity(
            context,
            idNotificacion * 10 + 3,
            intentAlarma,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        fun accion(codigoAccion: String, sufijo: Int): PendingIntent {
            val accionIntent = Intent(context, AccionReceiver::class.java).apply {
                action = codigoAccion
                putExtra(EXTRA_NOMBRE, nombre)
                putExtra(EXTRA_DOSIS, dosis)
                putExtra(EXTRA_ID, idNotificacion)
                putExtra(EXTRA_MED_ID, medId)
                putExtra(EXTRA_FECHA, fecha)
                putExtra(EXTRA_HORA, hora)
                putExtra(EXTRA_ESTILO, estilo)
                putExtra(EXTRA_MINUTOS, minutos)
                putExtra(EXTRA_POSPUESTAS, pospuestas)
            }
            return PendingIntent.getBroadcast(
                context,
                idNotificacion * 10 + sufijo,
                accionIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val versionPublica = NotificationCompat.Builder(context, canal)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Es hora de tu recordatorio")
            .build()

        val constructor = NotificationCompat.Builder(context, canal)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Es hora de tu medicina")
            .setContentText("$nombre $dosis".trim())
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(versionPublica)
            .setContentIntent(abrirAlarma)
            .setFullScreenIntent(abrirAlarma, true)
            .setAutoCancel(true)
            .addAction(0, "Ya la tomé", accion(AccionReceiver.ACCION_TOMADA, 1))

        if (pospuestas < MAX_POSPUESTAS) {
            constructor.addAction(
                0,
                "Posponer $minutos min",
                accion(AccionReceiver.ACCION_POSPONER, 2)
            )
        }

        val permisoOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

        if (permisoOk) {
            NotificationManagerCompat.from(context)
                .notify(idNotificacion, constructor.build())
        }

        if (estilo == "VOZ") {
            PastiVoz.decir(
                context,
                "Hola, soy Pasti. Es hora de tu medicina: $nombre",
                alTerminar
            )
        } else {
            alTerminar()
        }
    }

    private fun crearCanales(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(NotificationManager::class.java)
        val sonido = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val atributos = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val canalAlarma = NotificationChannel(
            CANAL_ID,
            "Alarma de medicinas",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Suena como alarma para tomar tus medicinas"
            setSound(sonido, atributos)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 300, 500)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }

        val canalVoz = NotificationChannel(
            CANAL_VOZ,
            "Voz de Pasti",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Pasti te dice el nombre de tu medicina"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 300)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }

        val canalVibracion = NotificationChannel(
            CANAL_VIBRACION,
            "Solo vibración",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Vibra para avisarte, sin sonido"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 600, 300, 600, 300, 600)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }

        manager.createNotificationChannel(canalAlarma)
        manager.createNotificationChannel(canalVoz)
        manager.createNotificationChannel(canalVibracion)
    }
}
