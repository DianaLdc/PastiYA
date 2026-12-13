package com.example.pastiya.alarma

import android.content.Intent
import android.media.AudioManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pastiya.R
import com.example.pastiya.ui.theme.PastiYATheme
import kotlinx.coroutines.delay
import java.util.Locale

private val FondoAlarma = Color(0xFFFAF4F4)
private val TerracotaAlarma = Color(0xFF9C4A38)
private val TextoAlarma = Color(0xFF453A38)

class AlarmaActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ringtone: Ringtone? = null

    private var reproductor: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var ttsListo by mutableStateOf(false)
    private var accionEnviada = false
    private var accionParaSalir: (() -> Unit)? = null

    // Confirmación por voz ("ya la tomé")
    private var reconocedor: SpeechRecognizer? = null
    private var escuchando by mutableStateOf(false)
    private var mensajeVoz by mutableStateOf("")
    private var confirmarTomada: (() -> Unit)? = null

    // Pasti escucha. Si el usuario dice que ya la tomó, se marca la toma.
    private fun escucharConfirmacion(automatico: Boolean) {
        if (accionEnviada || escuchando) return
        reconocedor?.destroy()

        if (!automatico) {
            // Se silencia la alarma para poder oír al usuario
            reproductor?.pause()
            ringtone?.stop()
            vibrator?.cancel()
            tts?.stop()
        }

        reconocedor = PastiOido.escuchar(
            context = this,
            alEmpezar = {
                escuchando = true
                mensajeVoz = "Te escucho... di: ya la tomé"
            },
            alTexto = { dijo ->
                escuchando = false
                val dijoNo = Regex("\\bno\\b").containsMatchIn(dijo)
                if (!dijoNo && (dijo.contains("tom") || dijo.contains("listo"))) {
                    confirmarTomada?.invoke()
                } else {
                    mensajeVoz = "Escuché: \"$dijo\". Intenta de nuevo o toca el botón."
                }
            },
            alFallar = { texto ->
                escuchando = false
                mensajeVoz = if (automatico) "" else texto
            }
        )
    }

    // Reproduce el audio que eligió el usuario. Devuelve false si no hay o falla.
    private fun reproducirAudioElegido(): Boolean {
        val uriTexto = getSharedPreferences("pastiya", MODE_PRIVATE)
            .getString("audio_alarma_uri", null) ?: return false

        return try {
            reproductor = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(this@AlarmaActivity, Uri.parse(uriTexto))
                isLooping = true
                prepare()
                start()
            }
            true
        } catch (e: Exception) {
            reproductor?.release()
            reproductor = null
            false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accionEnviada = false

        val nombre = intent.getStringExtra(AlarmaReceiver.EXTRA_NOMBRE) ?: "tu medicina"
        val dosis = intent.getStringExtra(AlarmaReceiver.EXTRA_DOSIS).orEmpty()
        val codigo = intent.getIntExtra(AlarmaReceiver.EXTRA_ID, 0)
        val medId = intent.getIntExtra(AlarmaReceiver.EXTRA_MED_ID, 0)
        val fecha = intent.getStringExtra(AlarmaReceiver.EXTRA_FECHA).orEmpty()
        val hora = intent.getStringExtra(AlarmaReceiver.EXTRA_HORA).orEmpty()
        val minutos = intent.getIntExtra(AlarmaReceiver.EXTRA_MINUTOS, 10)
        val estilo = intent.getStringExtra(AlarmaReceiver.EXTRA_ESTILO) ?: "ALARMA"
        val pospuestas = intent.getIntExtra(AlarmaReceiver.EXTRA_POSPUESTAS, 0)

        when (estilo) {
            "VOZ" -> tts = TextToSpeech(this, this)
            "VIBRACION" -> {
                vibrator = getSystemService(Vibrator::class.java)
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 600, 300, 600), 0)
                )
            }
            else -> if (!reproducirAudioElegido()) {
                ringtone = RingtoneManager.getRingtone(
                    this,
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                )?.apply {
                    audioAttributes = android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) isLooping = true
                    @Suppress("DEPRECATION")
                    setStreamType(AudioManager.STREAM_ALARM)
                    play()
                }
            }
        }

        fun enviarAccion(accion: String) {
            if (accionEnviada) return
            accionEnviada = true
            sendBroadcast(
                Intent(this, AccionReceiver::class.java).apply {
                    action = accion
                    data = android.net.Uri.parse("pastiya://pantalla/$codigo/$accion")
                    putExtra(AlarmaReceiver.EXTRA_NOMBRE, nombre)
                    putExtra(AlarmaReceiver.EXTRA_DOSIS, dosis)
                    putExtra(AlarmaReceiver.EXTRA_ID, codigo)
                    putExtra(AlarmaReceiver.EXTRA_MED_ID, medId)
                    putExtra(AlarmaReceiver.EXTRA_FECHA, fecha)
                    putExtra(AlarmaReceiver.EXTRA_HORA, hora)
                    putExtra(AlarmaReceiver.EXTRA_MINUTOS, minutos)
                    putExtra(AlarmaReceiver.EXTRA_ESTILO, estilo)
                    putExtra(AlarmaReceiver.EXTRA_POSPUESTAS, pospuestas)
                }
            )
            finish()
        }

        confirmarTomada = { enviarAccion(AccionReceiver.ACCION_TOMADA) }

        val posponerSiEsPrimerAviso = {
            if (pospuestas == 0) enviarAccion(AccionReceiver.ACCION_POSPONER)
        }
        accionParaSalir = posponerSiEsPrimerAviso

        setContent {
            PastiYATheme {
                BackHandler {
                    posponerSiEsPrimerAviso()
                    if (pospuestas == 1) finish()
                }

                LaunchedEffect(codigo, pospuestas, minutos) {
                    delay(if (pospuestas == 0) 60_000L else minutos.coerceAtLeast(1) * 60_000L)
                    if (!accionEnviada && !isFinishing && !isDestroyed) finish()
                }

                if (estilo == "VOZ") {
                    LaunchedEffect(ttsListo, codigo, pospuestas) {
                        if (ttsListo) {
                            repeat(6) { indice ->
                                if (!accionEnviada && !isFinishing && !isDestroyed && !escuchando) {
                                    tts?.speak(
                                        "Hola, soy Pasti. Es hora de tu recordatorio.",
                                        TextToSpeech.QUEUE_FLUSH,
                                        null,
                                        "pasti_alarma_${codigo}_${pospuestas}_$indice"
                                    )
                                }
                                delay(10_000L)
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(FondoAlarma)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (pospuestas == 0) "Es hora de tu medicina" else "Segundo aviso",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = TerracotaAlarma,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Image(
                        painter = painterResource(R.drawable.pasti_maine_coon),
                        contentDescription = "Pasti, la mascota de PastiYA",
                        modifier = Modifier.size(190.dp)
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = nombre,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoAlarma,
                        textAlign = TextAlign.Center
                    )
                    if (dosis.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = dosis,
                            fontSize = 22.sp,
                            color = TextoAlarma,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = if (pospuestas == 0) {
                            "Si no confirmas en un minuto, te avisaremos una vez más en $minutos minutos."
                        } else {
                            "Confirma durante este segundo aviso. Si el tiempo termina, la dosis quedará como omitida."
                        },
                        fontSize = 16.sp,
                        color = TextoAlarma,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(28.dp))
                    Button(
                        onClick = { enviarAccion(AccionReceiver.ACCION_TOMADA) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TerracotaAlarma,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Ya la tomé", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { escucharConfirmacion(automatico = false) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                    ) {
                        Text(
                            text = if (escuchando) "Escuchando..." else "Decir: ya la tomé",
                            fontSize = 20.sp,
                            color = TextoAlarma
                        )
                    }

                    if (mensajeVoz.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = mensajeVoz,
                            fontSize = 16.sp,
                            color = TextoAlarma,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Salir del primer aviso equivale a no responder: solo una posposición.
        accionParaSalir?.invoke()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val resultado = tts?.setLanguage(Locale.forLanguageTag("es-PE"))
            if (resultado == TextToSpeech.LANG_MISSING_DATA ||
                resultado == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                tts?.setLanguage(Locale.forLanguageTag("es"))
            }
            // Cuando Pasti termina de hablar, escucha la respuesta del usuario
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {}

                override fun onDone(utteranceId: String?) {
                    if (utteranceId?.startsWith("pasti_alarma_") != true) return
                    val activada = getSharedPreferences("pastiya", MODE_PRIVATE)
                        .getBoolean("escuchar_respuesta", true)
                    if (!activada) return

                    runOnUiThread {
                        if (!accionEnviada && !isFinishing && !isDestroyed) {
                            escucharConfirmacion(automatico = true)
                        }
                    }
                }
            })
            ttsListo = true
        }
    }

    override fun onDestroy() {
        reconocedor?.destroy()
        reproductor?.release()
        ringtone?.stop()
        vibrator?.cancel()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}