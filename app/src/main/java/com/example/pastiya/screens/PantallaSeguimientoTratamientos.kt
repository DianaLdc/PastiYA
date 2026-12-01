package com.example.pastiya.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pastiya.data.Medicamento
import com.example.pastiya.data.RegistroToma
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val AzulPrincipal = Color(0xFF3978B8)
private val AzulClaro = Color(0xFFEAF3FC)
private val Verde = Color(0xFF62B58A)
private val Amarillo = Color(0xFFE9B84C)
private val Rojo = Color(0xFFE47777)
private val AzulPendiente = Color(0xFF6D9FD5)
private val Gris = Color(0xFFE8E8E8)

@Composable
fun PantallaSeguimientoTratamientos(
    medicamentos: List<Medicamento>,
    registros: List<RegistroToma>
) {

    val hoy = LocalDate.now()

    val medicamentosActivos = medicamentos.filter {
        val fechaFin = convertirFecha(it.fechaFinal)
        fechaFin == null || !fechaFin.isBefore(hoy)
    }

    val medicamentosTerminados = medicamentos.filter {
        val fechaFin = convertirFecha(it.fechaFinal)
        fechaFin != null && fechaFin.isBefore(hoy)
    }

    var medicamentoSeleccionado by remember(medicamentos) {
        mutableStateOf(
            medicamentosActivos.firstOrNull()
                ?: medicamentosTerminados.firstOrNull()
        )
    }

    var mostrarSelector by remember { mutableStateOf(false) }

    var mesActual by remember {
        mutableStateOf(YearMonth.now())
    }

    var diaSeleccionado by remember {
        mutableStateOf<LocalDate?>(hoy)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7FAFD))
            .padding(18.dp)
    ) {

        Text(
            text = "Seguimiento de tratamientos",
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = AzulPrincipal
        )

        Text(
            text = "Consulta cómo has cumplido tus tratamientos.",
            fontSize = 14.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 5.dp, bottom = 20.dp)
        )

        // TRATAMIENTOS ACTIVOS
        Text(
            text = "Tratamientos activos",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (medicamentosActivos.isEmpty()) {

            Text(
                text = "No tienes tratamientos activos.",
                color = Color.Gray,
                modifier = Modifier.padding(vertical = 12.dp)
            )

        } else {

            Box {

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            mostrarSelector = true
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = AzulClaro
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Column {
                            Text(
                                text = "Medicamento seleccionado",
                                fontSize = 12.sp,
                                color = AzulPrincipal
                            )

                            Text(
                                text = medicamentoSeleccionado?.nombre
                                    ?: "Seleccionar medicamento",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AzulPrincipal
                            )
                        }

                        Text(
                            text = "▼",
                            color = AzulPrincipal
                        )
                    }
                }

                DropdownMenu(
                    expanded = mostrarSelector,
                    onDismissRequest = {
                        mostrarSelector = false
                    }
                ) {

                    medicamentosActivos.forEach { medicamento ->

                        DropdownMenuItem(
                            text = {
                                Text(medicamento.nombre)
                            },
                            onClick = {
                                medicamentoSeleccionado = medicamento
                                diaSeleccionado = hoy
                                mesActual = YearMonth.now()
                                mostrarSelector = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // CALENDARIO
        if (medicamentoSeleccionado != null) {

            Text(
                text = "Mi calendario de tratamiento",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {

                Column(
                    modifier = Modifier.padding(14.dp)
                ) {

                    // CAMBIO DE MES
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        TextButton(
                            onClick = {
                                mesActual = mesActual.minusMonths(1)
                                diaSeleccionado = null
                            }
                        ) {
                            Text("‹", fontSize = 26.sp)
                        }

                        Text(
                            text = mesActual.month
                                .getDisplayName(
                                    java.time.format.TextStyle.FULL,
                                    Locale("es", "PE")
                                )
                                .replaceFirstChar { it.uppercase() } +
                                    " ${mesActual.year}",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = AzulPrincipal
                        )

                        TextButton(
                            onClick = {
                                mesActual = mesActual.plusMonths(1)
                                diaSeleccionado = null
                            }
                        ) {
                            Text("›", fontSize = 26.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // DÍAS DE LA SEMANA
                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        listOf("L", "M", "M", "J", "V", "S", "D")
                            .forEach { dia ->

                                Text(
                                    text = dia,
                                    modifier = Modifier.weight(1f),
                                    color = Color.Gray,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val primerDia = mesActual.atDay(1)
                    val espaciosIniciales =
                        primerDia.dayOfWeek.value - 1

                    val totalDias = mesActual.lengthOfMonth()
                    val totalCeldas =
                        ((espaciosIniciales + totalDias + 6) / 7) * 7

                    LazyVerticalGrid(
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(7),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp),
                        userScrollEnabled = false
                    ) {

                        items(totalCeldas) { indice ->

                            val numeroDia = indice - espaciosIniciales + 1

                            if (numeroDia in 1..totalDias) {

                                val fecha = mesActual.atDay(numeroDia)

                                val registrosDia = registros.filter {
                                    it.medicamentoId ==
                                            medicamentoSeleccionado?.id &&
                                            convertirFechaRegistro(it.fecha) == fecha
                                }

                                val colorDia = obtenerColorDia(registrosDia)

                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .padding(3.dp)
                                        .background(
                                            color = colorDia,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            diaSeleccionado = fecha
                                        },
                                    contentAlignment = Alignment.Center
                                ) {

                                    Text(
                                        text = numeroDia.toString(),
                                        color = if (registrosDia.isEmpty()) {
                                            Color.DarkGray
                                        } else {
                                            Color.White
                                        },
                                        fontWeight = if (
                                            diaSeleccionado == fecha
                                        ) {
                                            FontWeight.ExtraBold
                                        } else {
                                            FontWeight.Normal
                                        }
                                    )
                                }

                            } else {

                                Spacer(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(15.dp))

                    // LEYENDA
                    Text(
                        text = "Leyenda",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    LeyendaColor(Verde, "Todas tomadas")
                    LeyendaColor(Amarillo, "Algunas tomadas y otras omitidas")
                    LeyendaColor(Rojo, "Todas omitidas")
                    LeyendaColor(AzulPendiente, "Dosis pendientes")
                    LeyendaColor(Gris, "Sin dosis registradas")

                    Spacer(modifier = Modifier.height(16.dp))

                    HorizontalDivider()

                    Spacer(modifier = Modifier.height(12.dp))

                    // DETALLE DEL DÍA
                    Text(
                        text = diaSeleccionado?.format(
                            DateTimeFormatter.ofPattern("dd/MM/yyyy")
                        ) ?: "Selecciona un día",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = AzulPrincipal
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val registrosSeleccionados =
                        registros.filter {
                            it.medicamentoId ==
                                    medicamentoSeleccionado?.id &&
                                    convertirFechaRegistro(it.fecha) ==
                                    diaSeleccionado
                        }

                    if (diaSeleccionado == null) {

                        Text(
                            text = "Selecciona un día del calendario para consultar sus dosis.",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )

                    } else if (registrosSeleccionados.isEmpty()) {

                        Text(
                            text = "No hay dosis registradas para este día.",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )

                    } else {

                        registrosSeleccionados
                            .sortedBy { it.horaProgramada }
                            .forEach { registro ->

                                val (simbolo, descripcion, color) =
                                    when (registro.estado) {
                                        "TOMADA" -> Triple(
                                            "✓",
                                            "Tomada",
                                            Verde
                                        )

                                        "OMITIDA" -> Triple(
                                            "✕",
                                            "Omitida",
                                            Rojo
                                        )

                                        else -> Triple(
                                            "◷",
                                            "Pendiente",
                                            AzulPendiente
                                        )
                                    }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement =
                                        Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {

                                    Text(
                                        text = registro.horaProgramada,
                                        fontSize = 14.sp
                                    )

                                    Text(
                                        text = "$simbolo $descripcion",
                                        color = color,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(25.dp))

        // TRATAMIENTOS TERMINADOS
        Text(
            text = "Tratamientos terminados",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Consulta el seguimiento de tus tratamientos anteriores.",
            fontSize = 13.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
        )

        if (medicamentosTerminados.isEmpty()) {

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            ) {

                Text(
                    text = "Todavía no tienes tratamientos terminados.",
                    modifier = Modifier.padding(16.dp),
                    color = Color.Gray,
                    fontSize = 13.sp
                )
            }

        } else {

            medicamentosTerminados.forEach { medicamento ->

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clickable {
                            medicamentoSeleccionado = medicamento
                            diaSeleccionado = hoy
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {

                    Column(
                        modifier = Modifier.padding(15.dp)
                    ) {

                        Text(
                            text = medicamento.nombre,
                            fontWeight = FontWeight.Bold,
                            color = AzulPrincipal
                        )

                        Text(
                            text = "Tratamiento finalizado",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )

                        Text(
                            text = "Toca para consultar su calendario",
                            fontSize = 12.sp,
                            color = AzulPrincipal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeyendaColor(
    color: Color,
    texto: String
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(11.dp)
                .background(color, CircleShape)
        )

        Spacer(modifier = Modifier.width(9.dp))

        Text(
            text = texto,
            fontSize = 12.sp,
            color = Color.DarkGray
        )
    }
}

private fun obtenerColorDia(
    registros: List<RegistroToma>
): Color {

    if (registros.isEmpty()) return Gris

    val tomadas = registros.count {
        it.estado == "TOMADA"
    }

    val omitidas = registros.count {
        it.estado == "OMITIDA"
    }

    val pendientes = registros.count {
        it.estado == "PENDIENTE"
    }

    return when {

        pendientes > 0 -> AzulPendiente

        tomadas == registros.size -> Verde

        omitidas == registros.size -> Rojo

        tomadas > 0 && omitidas > 0 -> Amarillo

        else -> Gris
    }
}

private fun convertirFecha(
    fecha: String
): LocalDate? {

    return try {
        LocalDate.parse(
            fecha,
            DateTimeFormatter.ofPattern("dd/MM/yyyy")
        )
    } catch (e: Exception) {
        null
    }
}

private fun convertirFechaRegistro(
    fecha: String
): LocalDate? {

    return try {
        LocalDate.parse(fecha)
    } catch (e: Exception) {
        null
    }
}
