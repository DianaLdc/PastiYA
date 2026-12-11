package com.example.pastiya.alarma

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import java.util.Locale

// El oído de Pasti: escucha una frase y la entrega como texto
object PastiOido {

    fun escuchar(
        context: Context,
        alEmpezar: () -> Unit,
        alTexto: (String) -> Unit,
        alFallar: (String) -> Unit
    ): SpeechRecognizer? {
        val permiso = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        )
        if (permiso != PackageManager.PERMISSION_GRANTED) {
            alFallar("Falta el permiso del micrófono. Actívalo en los ajustes del celular.")
            return null
        }
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            alFallar("Tu celular no tiene reconocimiento de voz.")
            return null
        }

        val reconocedor = SpeechRecognizer.createSpeechRecognizer(context)
        reconocedor.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                alEmpezar()
            }

            override fun onResults(results: Bundle?) {
                val dijo = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.lowercase(Locale.ROOT)
                    ?: ""
                if (dijo.isBlank()) {
                    alFallar("No te escuché. Intenta de nuevo.")
                } else {
                    alTexto(dijo)
                }
            }

            override fun onError(error: Int) {
                alFallar("No te escuché. Intenta de nuevo.")
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        reconocedor.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-PE")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
        )
        return reconocedor
    }
}