package com.example.pastiya.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val FondoBateria = Color(0xFFFAF4F4)
private val TerracotaBateria = Color(0xFFB85F4B)
private val TextoBateria = Color(0xFF453A38)
private val VerdeBateria = Color(0xFF2E7D55)

// Pide que Android no "duerma" a PastiYA, para que las alarmas suenen con la pantalla apagada
@Composable
fun PantallaBateria(onContinuar: () -> Unit) {

    val context = LocalContext.current
    val powerManager = remember {
        context.getSystemService(Context.POWER_SERVICE) as PowerManager
    }

    fun sinRestriccion(): Boolean =
        powerManager.isIgnoringBatteryOptimizations(context.packageName)

    var permitido by remember { mutableStateOf(sinRestriccion()) }

    // Al volver de Ajustes, se revisa otra vez si quedó permitido
    val lanzador = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        permitido = sinRestriccion()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoBateria)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = imagenPasti(EstadoPasti.FELIZ),
                contentDescription = "Pasti, la mascota de PastiYA",
                modifier = Modifier.size(150.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Para avisarte a tiempo",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = TerracotaBateria,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Permite que PastiYA funcione con la pantalla apagada.",
                fontSize = 24.sp,
                lineHeight = 33.sp,
                color = TextoBateria,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (permitido) {
                Text(
                    text = "¡Listo! Ya puedo avisarte.",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = VerdeBateria,
                    textAlign = TextAlign.Center
                )
            }
        }

        Button(
            onClick = {
                if (permitido) {
                    onContinuar()
                } else {
                    lanzador.launch(
                        Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TerracotaBateria,
                contentColor = Color.White
            )
        ) {
            Text(
                text = if (permitido) "Continuar" else "Permitir",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = {
                lanzador.launch(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Text(
                text = "Más ajustes (Xiaomi, Honor)",
                fontSize = 19.sp,
                color = TerracotaBateria
            )
        }

        if (!permitido) {
            TextButton(
                onClick = onContinuar,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "Ahora no",
                    fontSize = 20.sp,
                    color = TextoBateria
                )
            }
        }
    }
}