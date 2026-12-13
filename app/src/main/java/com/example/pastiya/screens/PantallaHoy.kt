package com.example.pastiya.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pastiya.R
import com.example.pastiya.data.MedicamentoDao
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.example.pastiya.data.Tomas
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.delay

private val FondoHoy = Color(0xFFFAF4F4)
private val TerracotaHoy = Color(0xFFB85F4B)
private val TextoHoy = Color(0xFF453A38)
private val TextoSecundarioHoy = Color(0xFF746663)
private val IndicadorHoy = Color(0xFFF5E4E0)

private data class DosisHoy(
    val medicamentoId: Int,
    val medicamentoNombre: String,
    val dosis: String,
    val hora: String,
    val estado: String
)

@Composable
fun PantallaHoy(
    dao: MedicamentoDao,
    telefonoContacto: String?,
    nombreContacto: String?,
    onVerMedicamentos: () -> Unit,
    onVerHistorial: () -> Unit,
    onVerPasti: () -> Unit,
    onVerMediciones: () -> Unit = {},
    onConfirmarToma: (Int, String) -> Unit,
    onRecordarDespues: () -> Unit,
    onAgregarContacto: () -> Unit
) {
    val context = LocalContext.current

    val medicamentos by dao.listar().collectAsState(
        initial = emptyList()
    )

    val registros by dao.listarRegistros().collectAsState(
        initial = emptyList()
    )

    val hoy = LocalDate.now()

    // Mantiene la hora actual al día mientras Hoy permanece abierto, para que
    // el botón se habilite al entrar en la ventana de 30 minutos.
    val horaActual by produceState(initialValue = LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(15_000L)
        }
    }

    val fechaISO = hoy.toString()

    val dosisHoy = medicamentos
        .flatMap { medicamento ->

            Tomas.tomasDelDiaTexto(medicamento, hoy).map { hora ->

                val registro = registros.firstOrNull {
                    it.medicamentoId == medicamento.id &&
                            it.fecha == fechaISO &&
                            it.horaProgramada == hora
                }

                DosisHoy(
                    medicamentoId = medicamento.id,
                    medicamentoNombre = medicamento.nombre,
                    dosis = medicamento.dosis,
                    hora = hora,
                    estado = registro?.estado ?: "PENDIENTE"
                )
            }
        }
        .sortedBy { Tomas.parsearHora(it.hora) ?: LocalTime.MAX }
    // Solo las dosis pendientes pueden aparecer como próxima toma.
    val dosisPendientes = dosisHoy.filter {
        it.estado == "PENDIENTE"
    }

    val proximaToma = dosisPendientes.firstOrNull()
    val puedeConfirmarToma = proximaToma?.let { toma ->
        val horaProgramada = Tomas.parsearHora(toma.hora)
        horaProgramada != null && !horaActual.isBefore(horaProgramada.minusMinutes(30))
    } ?: false

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoHoy)
    ) {

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {

            Spacer(modifier = Modifier.height(30.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column(modifier = Modifier.weight(1f)) {

                    Text(
                        text = "¡Hola!",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoHoy
                    )

                    Text(
                        text = "Qué bueno verte hoy",
                        fontSize = 20.sp,
                        color = TextoSecundarioHoy
                    )

                    Text(
                        text = "Tu salud también cuenta",
                        fontSize = 18.sp,
                        color = TerracotaHoy
                    )
                }

                Image(
                    painter = painterResource(R.drawable.pasti_maine_coon),
                    contentDescription = "Pasti, tu mascota",
                    modifier = Modifier.size(112.dp)
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {

                Column(
                    modifier = Modifier.padding(20.dp)
                ) {

                    Text(
                        text = "Próxima toma",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = TerracotaHoy
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (proximaToma == null) {

                        Text(
                            text = if (dosisHoy.isEmpty()) {
                                "No tienes medicamentos programados para hoy."
                            } else {
                                "No tienes dosis pendientes. ¡Revisa tu historial!"
                            },
                            fontSize = 19.sp,
                            color = TextoSecundarioHoy
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = onVerMedicamentos,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Text(
                                "Ver medicamentos",
                                fontSize = 18.sp
                            )
                        }

                    } else {

                        Text(
                            text = proximaToma.medicamentoNombre,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoHoy
                        )

                        Text(
                            text = "${proximaToma.dosis} · ${proximaToma.hora}",
                            fontSize = 21.sp,
                            color = TextoSecundarioHoy
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                onConfirmarToma(
                                    proximaToma.medicamentoId,
                                    proximaToma.hora
                                )
                            },
                            enabled = puedeConfirmarToma,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TerracotaHoy,
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFFE5D9D6),
                                disabledContentColor = TextoSecundarioHoy
                            )
                        ) {

                            Text(
                                text = "Ya la tomé",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (!puedeConfirmarToma) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Podrás marcarla como tomada desde 30 minutos antes de la hora indicada.",
                                fontSize = 14.sp,
                                color = TextoSecundarioHoy
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!telefonoContacto.isNullOrBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = Color(0xFFE8D8D3),
                            shape = RoundedCornerShape(20.dp)
                        ),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Contacto de confianza",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TerracotaHoy
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = nombreContacto?.takeIf { it.isNotBlank() }
                                        ?: "Mi contacto",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextoHoy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = telefonoContacto,
                                    fontSize = 17.sp,
                                    color = TextoSecundarioHoy
                                )
                            }

                            IconButton(
                                onClick = onAgregarContacto,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(IndicadorHoy)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_editar_contacto),
                                    contentDescription = "Editar contacto de confianza",
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                val llamada = Intent(
                                    Intent.ACTION_DIAL,
                                    Uri.parse("tel:${Uri.encode(telefonoContacto)}")
                                )
                                context.startActivity(llamada)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TerracotaHoy,
                                contentColor = Color.White
                            )
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Llamar a ",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = nombreContacto?.takeIf { it.isNotBlank() }
                                        ?: "mi contacto",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFFD7A3),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = Color(0xFFE6C9C0),
                            shape = RoundedCornerShape(20.dp)
                        ),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFFFAF8)
                    )
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Agrega un contacto de confianza",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TerracotaHoy
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Guarda el nombre y celular de alguien a quien puedas llamar desde aquí.",
                            fontSize = 16.sp,
                            color = TextoSecundarioHoy
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onAgregarContacto,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TerracotaHoy,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = "+   Agregar contacto",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Lo de hoy",
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                color = TextoHoy
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (dosisHoy.isEmpty()) {

                Text(
                    text = "Tus medicamentos programados aparecerán aquí.",
                    fontSize = 18.sp,
                    color = TextoSecundarioHoy
                )

            } else {

                dosisHoy.forEach { dosis ->

                    val colorEstado = when (dosis.estado) {
                        "TOMADA" -> Color(0xFF6E9B78)
                        "OMITIDA" -> Color(0xFFD65B55)
                        else -> TerracotaHoy
                    }

                    val iconoEstado = when (dosis.estado) {
                        "TOMADA" -> "✓"
                        "OMITIDA" -> "✕"
                        else -> "◉"
                    }

                    val textoEstado = when (dosis.estado) {
                        "TOMADA" -> "Tomada"
                        "OMITIDA" -> "Omitida"
                        else -> "Pendiente"
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        )
                    ) {

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 16.dp,
                                    vertical = 14.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Text(
                                text = iconoEstado,
                                fontSize = 24.sp,
                                color = colorEstado
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp)
                            ) {

                                Text(
                                    text = dosis.medicamentoNombre,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextoHoy
                                )

                                Text(
                                    text = "${dosis.dosis} · ${dosis.hora}",
                                    fontSize = 17.sp,
                                    color = TextoSecundarioHoy
                                )

                                Text(
                                    text = textoEstado,
                                    fontSize = 14.sp,
                                    color = colorEstado
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Entrada a las mediciones (glucosa, presión, pulso y peso)
            OutlinedButton(
                onClick = onVerMediciones,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = "Mis mediciones",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TerracotaHoy
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {

                TextButton(
                    onClick = onVerPasti,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                ) {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Image(
                            painter = painterResource(R.drawable.pasti_maine_coon),
                            contentDescription = null,
                            modifier = Modifier.size(76.dp)
                        )

                        Column(
                            modifier = Modifier.padding(start = 12.dp)
                        ) {

                            Text(
                                text = "Ver a Pasti",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextoHoy
                            )

                            Text(
                                text = "Tu compañera de cada día",
                                fontSize = 16.sp,
                                color = TextoSecundarioHoy
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        BarraInferior(
            seleccionada = "Hoy",
            onIrAHoy = {},
            onIrAMedicinas = onVerMedicamentos,
            onIrAHistorial = onVerHistorial,
            onIrAPasti = onVerPasti
        )
    }
}