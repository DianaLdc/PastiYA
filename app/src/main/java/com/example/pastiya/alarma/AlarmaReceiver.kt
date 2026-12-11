package com.example.pastiya.alarma

import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.pastiya.R
import com.example.pastiya.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AlarmaReceiver : BroadcastReceiver() {

    companion object {
        const val CANAL_ID = "pastiya_recordatorios_v2"
        const val CANAL_VOZ = "pastiya_voz_v2"
        const val CANAL_VIBRACION = "pastiya_vibracion_v2"
        const val EXTRA_NOMBRE = "extra_nombre"
        const val EXTRA_DOSIS = "extra_dosis"
        const val EXTRA_ID = "extra_id"
        const val EXTRA_ESTILO = "extra_estilo"
        const val EXTRA_MED_ID = "extra_med_id"
        const val EXTRA_FECHA = "extra_fecha"
        const val EXTRA_HORA = "extra_hora"
        const val EXTRA_MINUTOS = "extra_minutos"
        const val EXTRA_POSPUESTAS = "extra_pospuestas"
        const val MAX_POSPUESTAS = 1
    }

    override fun onReceive(context: Context, intent: Intent) {
        val nombre = intent.getStringExtra(EXTRA_NOMBRE) ?: "tu medicina"
        val dosis = intent.getStringExtra(EXTRA_DOSIS).orEmpty()
        val codigo = intent.getIntExtra(EXTRA_ID, 0)
        val estilo = intent.getStringExtra(EXTRA_ESTILO) ?: "ALARMA"
        val medId = intent.getIntExtra(EXTRA_MED_ID, 0)
        val fecha = intent.getStringExtra(EXTRA_FECHA).orEmpty()
        val hora = intent.getStringExtra(EXTRA_HORA).orEmpty()
        val minutos = intent.getIntExtra(EXTRA_MINUTOS, 10).coerceIn(1, 60)
        val pospuestas = intent.getIntExtra(EXTRA_POSPUESTAS, 0)

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val registro = if (medId > 0 && fecha.isNotBlank() && hora.isNotBlank()) {
                    AppDatabase.obtener(context.applicationContext)
                        .medicamentoDao().buscarRegistro(medId, fecha, hora)
                } else null

                if (registro?.estado == "TOMADA" || registro?.estado == "OMITIDA") {
                    AlarmaScheduler.cancelarAccionesDiferidas(context, codigo)
                    NotificationManagerCompat.from(context).cancel(codigo)
                    return@launch
                }
                // Una segunda alerta solo se muestra si la posposición se guardó.
                if (pospuestas == 1 && registro?.pospuestas != 1) return@launch

                if (pospuestas == 0 && medId > 0) {
                    AlarmaScheduler.programarAutoPosponerPrimeraAlerta(
                        context, codigo, nombre, dosis, medId, fecha, hora, minutos, estilo
                    )
                }

                withContext(Dispatchers.Main) {
                    crearCanales(context)
                    val actividad = Intent(context, AlarmaActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(EXTRA_NOMBRE, nombre)
                        putExtra(EXTRA_DOSIS, dosis)
                        putExtra(EXTRA_ID, codigo)
                        putExtra(EXTRA_MED_ID, medId)
                        putExtra(EXTRA_FECHA, fecha)
                        putExtra(EXTRA_HORA, hora)
                        putExtra(EXTRA_MINUTOS, minutos)
                        putExtra(EXTRA_ESTILO, estilo)
                        putExtra(EXTRA_POSPUESTAS, pospuestas)
                    }

                    val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                    val desbloqueado = !keyguard.isKeyguardLocked
                    var pantallaMostrada = false
                    if (desbloqueado && Settings.canDrawOverlays(context)) {
                        try {
                            context.startActivity(actividad)
                            pantallaMostrada = true
                        } catch (_: Exception) {
                            // Si Android no permite abrirla, dejamos la notificación genérica.
                        }
                    }

                    if (!pantallaMostrada) {
                        mostrarNotificacionGenerica(
                            context = context,
                            actividad = actividad,
                            codigo = codigo,
                            estilo = estilo,
                            medId = medId,
                            fecha = fecha,
                            hora = hora,
                            nombre = nombre,
                            dosis = dosis,
                            minutos = minutos,
                            pospuestas = pospuestas
                        )
                        if (estilo == "VOZ") {
                            PastiVoz.decir(
                                context,
                                "Hola, soy Pasti. Es hora de tu recordatorio.",
                                {}
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                // No finalizar otras alarmas por un fallo transitorio de Room.
            } finally {
                pending.finish()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun mostrarNotificacionGenerica(
        context: Context,
        actividad: Intent,
        codigo: Int,
        estilo: String,
        medId: Int,
        fecha: String,
        hora: String,
        nombre: String,
        dosis: String,
        minutos: Int,
        pospuestas: Int
    ) {
        val permisoOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        if (!permisoOk) return

        val canal = when (estilo) {
            "VOZ" -> CANAL_VOZ
            "VIBRACION" -> CANAL_VIBRACION
            else -> CANAL_ID
        }
        val pendingActivity = PendingIntent.getActivity(
            context,
            codigo,
            actividad,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val accionTomada = Intent(context, AccionReceiver::class.java).apply {
            action = AccionReceiver.ACCION_TOMADA
            data = Uri.parse("pastiya://tomada/$codigo/$pospuestas")
            putExtra(EXTRA_NOMBRE, nombre)
            putExtra(EXTRA_DOSIS, dosis)
            putExtra(EXTRA_ID, codigo)
            putExtra(EXTRA_MED_ID, medId)
            putExtra(EXTRA_FECHA, fecha)
            putExtra(EXTRA_HORA, hora)
            putExtra(EXTRA_MINUTOS, minutos)
            putExtra(EXTRA_ESTILO, estilo)
            putExtra(EXTRA_POSPUESTAS, pospuestas)
        }
        val pendingAction = PendingIntent.getBroadcast(
            context,
            codigo + 1,
            accionTomada,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, canal)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setLargeIcon(BitmapFactory.decodeResource(context.resources, R.mipmap.pasti_logo))
            .setColor(0xFFB85F4B.toInt())
            .setContentTitle("Es hora de tu recordatorio")
            .setContentText("Tienes una dosis programada. Abre PastiYA para revisarla.")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingActivity)
            .setAutoCancel(true)
            .addAction(0, "Ya la tomé", pendingAction)
            .build()
        NotificationManagerCompat.from(context).notify(codigo, notification)
    }

    private fun crearCanales(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val sonido = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val atributos = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        manager.createNotificationChannel(
            NotificationChannel(CANAL_ID, "Alarma de medicinas", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Alarma sonora genérica para tus recordatorios"
                setSound(sonido, atributos)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(CANAL_VOZ, "Voz de Pasti", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Pasti anuncia de forma genérica que tienes un recordatorio"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(CANAL_VIBRACION, "Vibración", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Aviso genérico mediante vibración"
                setSound(null, null)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 600, 300, 600, 300, 600)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
    }
}
