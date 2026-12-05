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
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

class AlarmaReceiver : BroadcastReceiver() {

    companion object {
        const val CANAL_ID = "pastiya_recordatorios"
        const val EXTRA_NOMBRE = "extra_nombre"
        const val EXTRA_DOSIS = "extra_dosis"
        const val EXTRA_ID = "extra_id"
        const val EXTRA_MED_ID = "extra_med_id"
        const val EXTRA_HORA = "extra_hora"
    }

    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val nombre = intent.getStringExtra(EXTRA_NOMBRE) ?: "tu medicina"
        val dosis = intent.getStringExtra(EXTRA_DOSIS) ?: ""
        val idNotificacion = intent.getIntExtra(EXTRA_ID, 0)
        val medId = intent.getIntExtra(EXTRA_MED_ID, 0)
        val hora = intent.getStringExtra(EXTRA_HORA) ?: ""

        crearCanal(context)

        // Pantalla grande de recordatorio (también salta sobre el bloqueo)
        val intentAlarma = Intent(context, AlarmaActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOMBRE, nombre)
            putExtra(EXTRA_DOSIS, dosis)
            putExtra(EXTRA_ID, idNotificacion)
            putExtra(EXTRA_MED_ID, medId)
            putExtra(EXTRA_HORA, hora)
        }
        val abrirAlarma = PendingIntent.getActivity(
            context,
            idNotificacion * 10 + 3,
            intentAlarma,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Botones de la notificación
        fun accion(codigoAccion: String, sufijo: Int): PendingIntent {
            val i = Intent(context, AccionReceiver::class.java).apply {
                action = codigoAccion
                putExtra(EXTRA_NOMBRE, nombre)
                putExtra(EXTRA_DOSIS, dosis)
                putExtra(EXTRA_ID, idNotificacion)
                putExtra(EXTRA_MED_ID, medId)
                putExtra(EXTRA_HORA, hora)
            }
            return PendingIntent.getBroadcast(
                context,
                idNotificacion * 10 + sufijo,
                i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        // Lo que se ve con el celular bloqueado: sin nombre del medicamento
        val versionPublica = NotificationCompat.Builder(context, CANAL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Es hora de tu recordatorio")
            .build()

        val notificacion = NotificationCompat.Builder(context, CANAL_ID)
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
            .addAction(
                0,
                "Posponer ${AccionReceiver.MINUTOS_POSPONER} min",
                accion(AccionReceiver.ACCION_POSPONER, 2)
            )
            .build()

        val permisoOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

        if (permisoOk) {
            NotificationManagerCompat.from(context).notify(idNotificacion, notificacion)
        }
    }

    private fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val sonido = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val atributos = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val canal = NotificationChannel(
            CANAL_ID,
            "Recordatorios de medicinas",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos para tomar tus medicinas"
            setSound(sonido, atributos)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 300, 500)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }

        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(canal)
    }
}