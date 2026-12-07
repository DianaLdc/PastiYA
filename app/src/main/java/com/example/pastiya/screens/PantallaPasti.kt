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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pastiya.R

private val FondoPasti = Color(0xFFFAF4F4)
private val TerracotaPastiPantalla = Color(0xFFB85F4B)
private val TextoPastiPantalla = Color(0xFF453A38)
private val TextoSecundarioPastiPantalla = Color(0xFF746663)

@Composable
fun PantallaPasti(
    onIrAHoy: () -> Unit,
    onIrAMedicinas: () -> Unit,
    onIrAHistorial: () -> Unit,
    onReiniciar: () -> Unit = {}
) {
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
                text = "Pasti está contigo",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = TerracotaPastiPantalla,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Cada vez que confirmes una toma, Pasti podrá celebrar contigo.",
                fontSize = 19.sp,
                color = TextoPastiPantalla,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Image(
                painter = painterResource(R.drawable.pasti_maine_coon),
                contentDescription = "Pasti, la mascota de PastiYA",
                modifier = Modifier.size(240.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Pronto verás aquí sus expresiones y momentos especiales.",
                fontSize = 17.sp,
                color = TextoSecundarioPastiPantalla,
                textAlign = TextAlign.Center
            )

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