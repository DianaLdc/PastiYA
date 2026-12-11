package com.example.pastiya.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

private val FondoPermisos = Color(0xFFFAF4F4)
private val TerracotaPermisos = Color(0xFFB85F4B)
private val TextoPermisos = Color(0xFF453A38)

@Composable
fun PantallaPermisos(onContinuar: () -> Unit) {

    val context = LocalContext.current

    var permisoDenegado by remember {
        mutableStateOf(false)
    }

    fun notificacionesPermitidas(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

    fun continuarSiNotificacionesConcedidas() {
        if (notificacionesPermitidas()) {
            permisoDenegado = false
            onContinuar()
        } else {
            permisoDenegado = true
        }
    }

    val solicitudMicrofono = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        continuarSiNotificacionesConcedidas()
    }

    fun solicitarMicrofono() {
        val microfonoPermitido = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (microfonoPermitido) {
            continuarSiNotificacionesConcedidas()
        } else {
            solicitudMicrofono.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val solicitudNotificaciones = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        permisoDenegado = !concedido
        solicitarMicrofono()
    }

    fun solicitarPermisos() {
        permisoDenegado = false
        if (notificacionesPermitidas()) {
            solicitarMicrofono()
        } else {
            solicitudNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPermisos)
            .padding(horizontal = 26.dp, vertical = 20.dp)
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {

            Text(
                text = "Preparemos los permisos esenciales",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TerracotaPermisos,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(34.dp))

            Text(
                text = "Mantente al día con tus medicamentos",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = TextoPermisos
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Las notificaciones te avisan cuando llega la hora de tu medicamento. " +
                        "El micrófono solo se usa si eliges confirmar una toma hablando.",
                fontSize = 16.sp,
                lineHeight = 23.sp,
                color = TextoPermisos
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Los recordatorios pueden necesitar:",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = TextoPermisos
            )

            Spacer(modifier = Modifier.height(16.dp))

            PermisoItem(
                titulo = "Notificaciones",
                descripcion = "Permiten mostrar el recordatorio cuando llega la hora. " +
                        "Autorízalas para recibir avisos de tus medicamentos."
            )

            Spacer(modifier = Modifier.height(14.dp))

            PermisoItem(
                titulo = "Micrófono (opcional)",
                descripcion = "Solo se utiliza si eliges confirmar una toma con tu voz; " +
                        "permite a PastiYA escuchar esa respuesta."
            )

            Spacer(modifier = Modifier.height(14.dp))

            PermisoItem(
                titulo = "Programación de alarmas",
                descripcion = "Puede permitir programar avisos a la hora elegida. Android puede pedir autorización en Ajustes."
            )

            Spacer(modifier = Modifier.height(14.dp))

            PermisoItem(
                titulo = "Mostrar sobre otras aplicaciones (opcional)",
                descripcion = "No se necesita para una notificación normal. Solo sería necesario si PastiYA tuviera avisos flotantes."
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Puedes revisar o cambiar los permisos en Ajustes del teléfono. " +
                        "PastiYA no sustituye las indicaciones de un profesional de salud.",
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = TextoPermisos
            )
        }

        if (permisoDenegado) {

            Text(
                text = "Necesitas permitir las notificaciones para continuar. " +
                        "Vuelve a intentarlo.",
                modifier = Modifier.padding(bottom = 12.dp),
                fontSize = 14.sp,
                color = Color(0xFFD65B55)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { solicitarPermisos() },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TerracotaPermisos,
                contentColor = Color.White
            )
        ) {

            Text(
                text = "Aceptar y continuar",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PermisoItem(
    titulo: String,
    descripcion: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp)
    ) {

        Text(
            text = "• $titulo",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = TerracotaPermisos
        )

        Text(
            text = descripcion,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            color = TextoPermisos
        )
    }
}
