package com.example.pastiya.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pastiya.R

private val TerracotaPasti = Color(0xFFB85F4B)
private val TextoPasti = Color(0xFF453A38)

@Composable
fun PantallaBienvenida(onContinuar: () -> Unit) {
    var aceptaTerminos by remember { mutableStateOf(false) }
    var mostrarTerminos by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        // Este bloque ocupa el espacio sobrante y queda centrado en él.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "¡Hola! Soy Pasti",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = TerracotaPasti,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Estoy aquí para ayudarte a recordar tus medicamentos.",
                fontSize = 20.sp,
                color = TextoPasti,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Image(
                painter = painterResource(id = R.drawable.pasti_maine_coon),
                contentDescription = "Pasti, la mascota de la aplicación",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                alignment = Alignment.Center
            )
        }

        // Esta sección queda debajo del bloque centrado, pegada al fondo.
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            TextButton(
                onClick = { mostrarTerminos = true },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "Leer términos y condiciones",
                    fontSize = 18.sp,
                    color = TerracotaPasti
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = aceptaTerminos,
                    onCheckedChange = { aceptaTerminos = it }
                )

                Text(
                    text = "Acepto los términos y condiciones",
                    fontSize = 16.sp,
                    color = TextoPasti
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onContinuar,
                enabled = aceptaTerminos,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TerracotaPasti,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Continuar",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (mostrarTerminos) {
        AlertDialog(
            onDismissRequest = { mostrarTerminos = false },
            title = {
                Text("Términos y condiciones")
            },
            text = {
                Text(
                    "Este texto es provisional. Antes de distribuir PastiYA, " +
                            "incluyan los términos reales, el uso de datos y los límites " +
                            "de los recordatorios. PastiYA no reemplaza la orientación " +
                            "de profesionales de salud."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { mostrarTerminos = false }
                ) {
                    Text(
                        text = "Cerrar",
                        color = TerracotaPasti
                    )
                }
            }
        )
    }
}