package com.example.pastiya.screens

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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.content.Context
import android.speech.SpeechRecognizer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pastiya.R
import com.example.pastiya.alarma.PastiOido
import com.example.pastiya.alarma.PastiVoz
import com.example.pastiya.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val FondoPasti = Color(0xFFFAF4F4)
private val TerracotaPastiPantalla = Color(0xFFB85F4B)
private val TextoPastiPantalla = Color(0xFF453A38)
private val TextoSecundarioPastiPantalla = Color(0xFF746663)

// Revisa las tomas de hoy y arma lo que Pasti responde (siempre con ánimo, sin culpar)
private suspend fun armarRespuesta(context: Context): String = withContext(Dispatchers.IO) {
    val dao = AppDatabase.obtener(context.applicationContext).medicamentoDao()
    val hoy = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    val registros = dao.obtenerRegistrosPorFecha(hoy)

    val total = registros.size
    val tomadas = registros.count { it.estado == "TOMADA" }
    val faltan = registros
        .filter { it.estado != "TOMADA" }
        .map { it.medicamentoNombre }
        .distinct()
        .joinToString(", ")

    when {
        total == 0 -> "Hoy no tienes medicinas programadas."
        tomadas == total -> "¡Sí! Ya tomaste todas tus medicinas de hoy. ¡Muy bien!"
        tomadas == 0 -> "Todavía no has tomado ninguna de hoy. Te toca: $faltan."
        else -> "Ya tomaste $tomadas de $total. Te falta: $faltan."
    }
}

@Composable
fun PantallaPasti(
    onIrAHoy: () -> Unit,
    onIrAMedicinas: () -> Unit,
    onIrAHistorial: () -> Unit,
    onReiniciar: () -> Unit = {}
) {
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    var escuchando by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf("") }
    var oido by remember { mutableStateOf<SpeechRecognizer?>(null) }

    // Ánimo de Pasti según las tomas de hoy
    val hoyISO = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
    val registrosHoy by remember {
        AppDatabase.obtener(contexto.applicationContext)
            .medicamentoDao()
            .listarRegistrosPorFecha(hoyISO)
    }.collectAsState(initial = emptyList())
    val estadoPasti = AnimoPasti.calcular(registrosHoy)
    val mensajePasti = AnimoPasti.mensaje(
        estadoPasti,
        registrosHoy,
        LocalDate.now().dayOfYear
    )

    DisposableEffect(Unit) {
        onDispose { oido?.destroy() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPasti)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = estadoPasti.titulo,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = TerracotaPastiPantalla,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = mensajePasti,
                fontSize = 19.sp,
                color = TextoPastiPantalla,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Image(
                painter = imagenPasti(estadoPasti),
                contentDescription = "Pasti, la mascota de PastiYA",
                modifier = Modifier.size(240.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Preguntarle a Pasti por voz: "¿ya tomé mi pastilla?"
            OutlinedButton(
                onClick = {
                    oido?.destroy()
                    mensaje = ""
                    oido = PastiOido.escuchar(
                        context = contexto,
                        alEmpezar = {
                            escuchando = true
                            mensaje = "Te escucho... pregúntame: ¿ya tomé mi pastilla?"
                        },
                        alTexto = { dijo ->
                            escuchando = false
                            scope.launch {
                                val entendio = dijo.contains("tom") ||
                                        dijo.contains("pastilla") ||
                                        dijo.contains("medicina")
                                val respuesta = if (entendio) {
                                    armarRespuesta(contexto)
                                } else {
                                    "No te entendí. Pregúntame: ¿ya tomé mi pastilla?"
                                }
                                mensaje = respuesta
                                PastiVoz.decir(contexto, respuesta) {}
                            }
                        },
                        alFallar = { texto ->
                            escuchando = false
                            mensaje = texto
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                Text(
                    text = if (escuchando) "Escuchando..." else "Preguntar: ¿ya tomé mi pastilla?",
                    fontSize = 18.sp,
                    color = TerracotaPastiPantalla
                )
            }

            if (mensaje.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = mensaje,
                    fontSize = 18.sp,
                    color = TextoPastiPantalla,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // SOLO PARA PRUEBAS: se quita antes de la entrega final.
            OutlinedButton(
                onClick = onReiniciar,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "Volver al inicio (pruebas)",
                    fontSize = 17.sp,
                    color = TerracotaPastiPantalla
                )
            }
        }
        BarraInferior(
            seleccionada = "Pasti",
            onIrAHoy = onIrAHoy,
            onIrAMedicinas = onIrAMedicinas,
            onIrAHistorial = onIrAHistorial,
            onIrAPasti = {}
        )
    }
}