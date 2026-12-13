package com.example.pastiya.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val FondoGuia = Color(0xFFFAF4F4)
private val TerracotaGuia = Color(0xFF9C4A38)
private val TextoGuia = Color(0xFF453A38)
private val PuntoApagado = Color(0xFFD9CFCD)

private data class PaginaGuia(val titulo: String, val texto: String)

// Recorrido corto de la primera vez: explica para qué sirve PastiYA
@Composable
fun PantallaGuia(onTerminar: () -> Unit) {

    val paginas = remember {
        listOf(
            PaginaGuia(
                "Te ayudo a recordar",
                "Agrega tus medicinas y yo te aviso a la hora."
            ),
            PaginaGuia(
                "Tú eliges cómo avisarte",
                "Con mi voz, con una alarma o solo con vibración."
            ),
            PaginaGuia(
                "Confírmame con tu voz",
                "Di «ya la tomé» o toca el botón grande."
            ),
            PaginaGuia(
                "Siempre estoy contigo",
                "Si se te pasa una toma, no pasa nada. Seguimos juntos."
            )
        )
    }

    var indice by remember { mutableStateOf(0) }
    val pagina = paginas[indice]
    val esUltima = indice == paginas.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoGuia)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onTerminar) {
                Text(
                    text = "Omitir",
                    fontSize = 20.sp,
                    color = TerracotaGuia
                )
            }
        }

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
                modifier = Modifier.size(180.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = pagina.titulo,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = TerracotaGuia,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = pagina.texto,
                fontSize = 25.sp,
                lineHeight = 34.sp,
                color = TextoGuia,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row {
                paginas.indices.forEach { i ->
                    Box(
                        modifier = Modifier
                            .padding(4.dp)
                            .size(if (i == indice) 14.dp else 10.dp)
                            .background(
                                if (i == indice) TerracotaGuia else PuntoApagado,
                                CircleShape
                            )
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (indice > 0) {
                OutlinedButton(
                    onClick = { indice-- },
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                ) {
                    Text(
                        text = "Atrás",
                        fontSize = 22.sp,
                        color = TerracotaGuia
                    )
                }
            }

            Button(
                onClick = {
                    if (esUltima) onTerminar() else indice++
                },
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TerracotaGuia,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = if (esUltima) "Empezar" else "Siguiente",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}