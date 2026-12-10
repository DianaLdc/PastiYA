package com.example.pastiya.alarma

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
private val TerracotaAlarma = Color(0xFFB85F4B)
private val TextoAlarma = Color(0xFF453A38)

class AlarmaActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsListo by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val nombre = intent.getStringExtra(AlarmaReceiver.EXTRA_NOMBRE) ?: "tu medicina"
        val dosis = intent.getStringExtra(AlarmaReceiver.EXTRA_DOSIS) ?: ""
        val codigo = intent.getIntExtra(AlarmaReceiver.EXTRA_ID, 0)
        val medId = intent.getIntExtra(AlarmaReceiver.EXTRA_MED_ID, 0)
        val hora = intent.getStringExtra(AlarmaReceiver.EXTRA_HORA) ?: ""
        val minutos = intent.getIntExtra(AlarmaReceiver.EXTRA_MINUTOS, 10)
        val estilo = intent.getStringExtra(AlarmaReceiver.EXTRA_ESTILO) ?: "ALARMA"
        val pospuestas = intent.getIntExtra(AlarmaReceiver.EXTRA_POSPUESTAS, 0)

        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        tts = TextToSpeech(this, this)

        // Reutiliza la lógica de AccionReceiver (marcar tomada o posponer)
        fun enviarAccion(accion: String, minutosElegidos: Int = minutos) {
            sendBroadcast(
                Intent(this, AccionReceiver::class.java).apply {
                    action = accion
                    putExtra(AlarmaReceiver.EXTRA_NOMBRE, nombre)
                    putExtra(AlarmaReceiver.EXTRA_DOSIS, dosis)
                    putExtra(AlarmaReceiver.EXTRA_ID, codigo)
                    putExtra(AlarmaReceiver.EXTRA_MED_ID, medId)
                    putExtra(AlarmaReceiver.EXTRA_HORA, hora)
                    putExtra(AlarmaReceiver.EXTRA_MINUTOS, minutosElegidos)
                    putExtra(AlarmaReceiver.EXTRA_ESTILO, estilo)
                    putExtra(AlarmaReceiver.EXTRA_POSPUESTAS, pospuestas)
                }
            )
            finish()
        }

        setContent {
            PastiYATheme {
                // Con el celular bloqueado, no se muestra el nombre del medicamento
                var mostrarNombre by remember { mutableStateOf(!keyguard.isKeyguardLocked) }

                val textoVoz = if (mostrarNombre) {
                    "Es hora de tomar $nombre. $dosis"
                } else {
                    "Es hora de tu recordatorio"
                }

                // Pasti repite el aviso cada 10 segundos, hasta 6 veces (1 minuto)
                LaunchedEffect(ttsListo, mostrarNombre) {
                    if (ttsListo) {
                        repeat(6) {
                            tts?.speak(textoVoz, TextToSpeech.QUEUE_FLUSH, null, "pasti_aviso")
                            delay(10_000)
                        }
                        // Si nadie respondió, cuenta como una pospuesta automática
                        if (pospuestas < AlarmaReceiver.MAX_POSPUESTAS) {
                            enviarAccion(AccionReceiver.ACCION_POSPONER)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(FondoAlarma)
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (mostrarNombre) "Es hora de tu medicina" else "Es hora de tu recordatorio",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = TerracotaAlarma,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Image(
                        painter = painterResource(R.drawable.pasti_maine_coon),
                        contentDescription = "Pasti, la mascota de PastiYA",
                        modifier = Modifier.size(200.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (mostrarNombre) {
                        Text(
                            text = nombre,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoAlarma,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = dosis,
                            fontSize = 24.sp,
                            color = TextoAlarma,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    keyguard.requestDismissKeyguard(
                                        this@AlarmaActivity,
                                        object : KeyguardManager.KeyguardDismissCallback() {
                                            override fun onDismissSucceeded() {
                                                mostrarNombre = true
                                            }
                                        }
                                    )
                                } else {
                                    mostrarNombre = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TextoAlarma,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Ver mi medicina", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (pospuestas > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Pospuesta $pospuestas de ${AlarmaReceiver.MAX_POSPUESTAS}",
                            fontSize = 18.sp,
                            color = TextoAlarma,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    Button(
                        onClick = { enviarAccion(AccionReceiver.ACCION_TOMADA) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TerracotaAlarma,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Ya la tomé", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (pospuestas < AlarmaReceiver.MAX_POSPUESTAS) {
                        Text(
                            text = "Posponer",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoAlarma
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            listOf(5, 10, 15).forEach { opcion ->
                                OutlinedButton(
                                    onClick = {
                                        enviarAccion(AccionReceiver.ACCION_POSPONER, opcion)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(64.dp)
                                ) {
                                    Text(
                                        text = "$opcion min",
                                        fontSize = 20.sp,
                                        color = TextoAlarma
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Ya no se puede posponer más",
                            fontSize = 18.sp,
                            color = TextoAlarma,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val resultado = tts?.setLanguage(Locale.forLanguageTag("es-PE"))
            if (resultado == TextToSpeech.LANG_MISSING_DATA ||
                resultado == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                tts?.setLanguage(Locale.forLanguageTag("es"))
            }
            ttsListo = true
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}