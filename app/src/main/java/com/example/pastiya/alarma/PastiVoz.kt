package com.example.pastiya.alarma

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

// La voz de Pasti: dice un texto en voz alta y avisa cuando termina
object PastiVoz {

    fun decir(context: Context, texto: String, alTerminar: () -> Unit) {
        var motor: TextToSpeech? = null
        var terminado = false

        fun cerrar() {
            if (terminado) return
            terminado = true
            motor?.stop()
            motor?.shutdown()
            alTerminar()
        }

        motor = TextToSpeech(context.applicationContext) { estado ->
            val tts = motor
            if (estado != TextToSpeech.SUCCESS || tts == null) {
                cerrar()
            } else {
                // Español de Perú; si no está, español de España
                var resultado = tts.setLanguage(Locale.forLanguageTag("es-PE"))
                if (resultado == TextToSpeech.LANG_MISSING_DATA ||
                    resultado == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    resultado = tts.setLanguage(Locale.forLanguageTag("es-ES"))
                }

                tts.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )

                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { cerrar() }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { cerrar() }
                })

                tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "pasti_aviso")
            }
        }
    }
}