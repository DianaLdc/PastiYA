package com.example.pastiya.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pastiya.R

private val FondoSuperposicion = Color(0xFFFAF4F4)
private val TerracotaSuperposicion = Color(0xFFB85F4B)
private val TextoSuperposicion = Color(0xFF453A38)

@Composable
fun PantallaSuperposicion(
    onContinuar: () -> Unit
) {
    val context = LocalContext.current
    var mostrarAviso by remember { mutableStateOf(false) }

    val ajustesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val permisoConcedido =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                    Settings.canDrawOverlays(context)

        if (permisoConcedido) {
            onContinuar()
        } else {
            mostrarAviso = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoSuperposicion)
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "¡Un último paso!",
                fontSize = 29.sp,
                fontWeight = FontWeight.Bold,
                color = TerracotaSuperposicion,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Permite que PastiYA aparezca sobre otras aplicaciones",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = TextoSuperposicion,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Image(
                painter = painterResource(
                    id = R.drawable.ajustes_superposicion
                ),
                contentDescription = "Ejemplo de Ajustes de Android con el permiso activado",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                contentScale = ContentScale.Fit
            )

            if (mostrarAviso) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Activa el permiso en Ajustes para continuar.",
                    fontSize = 16.sp,
                    color = TerracotaSuperposicion,
                    textAlign = TextAlign.Center
                )
            }
        }

        Button(
            onClick = {
                mostrarAviso = false

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                    ajustesLauncher.launch(intent)
                } else {
                    onContinuar()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TerracotaSuperposicion,
                contentColor = Color.White
            )
        ) {
            Text(
                text = "Permitir acceso",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Este permiso solo se usará para mostrar recordatorios flotantes de PastiYA.",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 14.sp,
            color = TextoSuperposicion,
            textAlign = TextAlign.Center
        )
    }
}