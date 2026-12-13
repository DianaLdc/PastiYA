package com.example.pastiya.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pastiya.R

private val TerracotaContacto = Color(0xFFB85F4B)
private val TextoContacto = Color(0xFF453A38)

@Composable
fun PantallaContactoEmergencia(
    onGuardar: (String, String) -> Unit,
    modoDesdeHoy: Boolean = false,
    nombreInicial: String = "",
    telefonoInicial: String = ""
) {
    var nombre by remember(nombreInicial) { mutableStateOf(nombreInicial) }
    var telefono by remember(telefonoInicial) { mutableStateOf(telefonoInicial) }
    val editando = modoDesdeHoy && telefonoInicial.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(100.dp))

        Text(
            text = when {
                editando -> "Editar contacto de confianza"
                modoDesdeHoy -> "Agregar contacto de confianza"
                else -> "Contacto de confianza"
            },
            modifier = Modifier.fillMaxWidth(),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TerracotaContacto
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (editando) {
                "Actualiza el nombre o el celular de esta persona."
            } else {
                "¿A quién te gustaría pedir ayuda si la necesitas?"
            },
            modifier = Modifier.fillMaxWidth(),
            fontSize = 19.sp,
            color = TextoContacto
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (modoDesdeHoy) {
                "Ingresa el nombre y un celular de 9 dígitos para tenerlo disponible en Hoy."
            } else {
                "Agrega a una persona de confianza. Pasti estará aquí para acompañarte."
            },
            modifier = Modifier.fillMaxWidth(),
            fontSize = 16.sp,
            color = TextoContacto
        )

        Spacer(modifier = Modifier.height(8.dp))

        Image(
            painter = painterResource(id = R.drawable.contacto_confianza),
            contentDescription = "Una persona amable junto a Pasti, la mascota",
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            contentScale = ContentScale.Fit
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre de la persona") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = TextStyle(fontSize = 20.sp),
            colors = coloresCampoContacto()
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = telefono,
            onValueChange = { nuevo ->
                // Solo números y máximo 9 dígitos (celular de Perú)
                telefono = nuevo.filter { it.isDigit() }.take(9)
            },
            label = { Text("Celular (9 dígitos)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = telefono.isNotEmpty() &&
                    (!telefono.startsWith("9") || telefono.length < 9),
            supportingText = {
                if (telefono.isNotEmpty() && !telefono.startsWith("9")) {
                    Text("Debe empezar con 9")
                } else if (telefono.isNotEmpty() && telefono.length < 9) {
                    Text("Faltan ${9 - telefono.length} dígitos")
                }
            },
            textStyle = TextStyle(fontSize = 20.sp),
            colors = coloresCampoContacto(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Esto no realiza llamadas ni envía mensajes automáticamente.",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 14.sp,
            color = TextoContacto
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = { onGuardar(nombre.trim(), telefono.trim()) },
            enabled = nombre.isNotBlank() &&
                    telefono.length == 9 &&
                    telefono.startsWith("9"),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TerracotaContacto,
                contentColor = Color.White
            )
        ) {
            Text(
                text = when {
                    editando -> "Guardar cambios"
                    modoDesdeHoy -> "Guardar contacto"
                    else -> "Guardar y continuar"
                },
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        }

        TextButton(
            onClick = { onGuardar("", "") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (modoDesdeHoy) {
                    if (editando) "Cancelar" else "Volver a Hoy"
                } else {
                    "Lo haré más tarde"
                },
                fontSize = 17.sp,
                color = TerracotaContacto
            )
        }
    }
}

@Composable
private fun coloresCampoContacto() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextoContacto,
    unfocusedTextColor = TextoContacto,
    focusedBorderColor = TerracotaContacto,
    unfocusedBorderColor = Color(0xFF8A7772),
    focusedLabelColor = TerracotaContacto,
    unfocusedLabelColor = TextoContacto,
    cursorColor = TerracotaContacto,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White
)
