package com.example.pastiya.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pastiya.data.AppDatabase
import com.example.pastiya.data.Medicion
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FondoMed = Color(0xFFFAF4F4)
private val TerracotaMed = Color(0xFFB85F4B)
private val TextoMed = Color(0xFF453A38)
private val TextoSuaveMed = Color(0xFF746663)
private val CrudoMed = Color(0xFFFFFFFF)
private val VerdeMed = Color(0xFF2E7D55)
private val AmbarMed = Color(0xFFB26A00)

private enum class TipoMedicion(
    val clave: String,
    val titulo: String,
    val unidad: String,
    val referencia: String
) {
    GLUCOSA("GLUCOSA", "Glucosa", "mg/dL", "Referencia general: 70 a 140"),
    PRESION("PRESION", "Presión", "mmHg", "Referencia general: 90 a 139 y 60 a 89"),
    PULSO("PULSO", "Pulso", "latidos por minuto", "Referencia general: 60 a 100"),
    PESO("PESO", "Peso", "kg", "")
}

// true = dentro del rango, false = fuera del rango, null = este tipo no tiene rango
private fun dentroDelRango(medicion: Medicion): Boolean? = when (medicion.tipo) {
    "GLUCOSA" -> medicion.valor in 70.0..140.0
    "PRESION" -> medicion.valor in 90.0..139.0 &&
            (medicion.valor2 ?: 0.0) in 60.0..89.0
    "PULSO" -> medicion.valor in 60.0..100.0
    else -> null
}

private fun textoValor(medicion: Medicion, unidad: String): String {
    fun limpio(n: Double) = if (n % 1.0 == 0.0) n.toInt().toString() else n.toString()
    return if (medicion.tipo == "PRESION") {
        "${limpio(medicion.valor)}/${limpio(medicion.valor2 ?: 0.0)} $unidad"
    } else {
        "${limpio(medicion.valor)} $unidad"
    }
}

// Gráfico sencillo de las últimas mediciones (de la más antigua a la más nueva).
@Composable
private fun GraficoMediciones(
    valores: List<Double>,
    valores2: List<Double>?,
    banda: ClosedFloatingPointRange<Double>?
) {
    val todos = valores + (valores2 ?: emptyList())
    var minV = todos.minOrNull() ?: 0.0
    var maxV = todos.maxOrNull() ?: 1.0
    if (banda != null) {
        minV = minOf(minV, banda.start)
        maxV = maxOf(maxV, banda.endInclusive)
    }
    val margen = if (maxV - minV == 0.0) 1.0 else (maxV - minV) * 0.15
    minV -= margen
    maxV += margen

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
    ) {
        val ancho = size.width
        val alto = size.height
        val relleno = 12.dp.toPx()

        fun posX(i: Int, n: Int): Float =
            if (n <= 1) ancho / 2f else relleno + (ancho - 2 * relleno) * i / (n - 1)

        fun posY(v: Double): Float =
            (alto * (1.0 - (v - minV) / (maxV - minV))).toFloat()

        if (banda != null) {
            val arriba = posY(banda.endInclusive)
            val abajo = posY(banda.start)
            drawRect(
                color = VerdeMed.copy(alpha = 0.18f),
                topLeft = Offset(0f, arriba),
                size = Size(ancho, abajo - arriba)
            )
        }

        fun dibujarLinea(datos: List<Double>, color: Color) {
            val n = datos.size
            for (i in 0 until n - 1) {
                drawLine(
                    color = color,
                    start = Offset(posX(i, n), posY(datos[i])),
                    end = Offset(posX(i + 1, n), posY(datos[i + 1])),
                    strokeWidth = 5.dp.toPx()
                )
            }
            datos.forEachIndexed { i, v ->
                drawCircle(
                    color = color,
                    radius = 7.dp.toPx(),
                    center = Offset(posX(i, n), posY(v))
                )
            }
        }

        if (valores2 != null) dibujarLinea(valores2, TextoSuaveMed)
        dibujarLinea(valores, TerracotaMed)
    }
}

@Composable
fun PantallaMediciones(onVolver: () -> Unit) {

    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { AppDatabase.obtener(contexto.applicationContext).medicionDao() }

    var tipo by remember { mutableStateOf(TipoMedicion.GLUCOSA) }
    var texto1 by remember { mutableStateOf("") }
    var texto2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var resultado by remember { mutableStateOf<Pair<String, Boolean?>?>(null) }

    val lista by remember(tipo) { dao.listarPorTipo(tipo.clave) }
        .collectAsState(initial = emptyList())

    fun cambiarTipo(nuevo: TipoMedicion) {
        tipo = nuevo
        texto1 = ""
        texto2 = ""
        error = ""
        resultado = null
    }

    fun guardar() {
        val valor = texto1.replace(',', '.').toDoubleOrNull()
        val valor2 = texto2.replace(',', '.').toDoubleOrNull()

        val valido = when (tipo) {
            TipoMedicion.GLUCOSA -> valor != null && valor in 20.0..600.0
            TipoMedicion.PRESION -> valor != null && valor2 != null &&
                    valor in 50.0..260.0 && valor2 in 30.0..160.0 && valor2 < valor
            TipoMedicion.PULSO -> valor != null && valor in 20.0..250.0
            TipoMedicion.PESO -> valor != null && valor in 2.0..400.0
        }
        if (!valido || valor == null) {
            error = "Revisa el número"
            return
        }

        error = ""
        val medicion = Medicion(
            tipo = tipo.clave,
            valor = valor,
            valor2 = if (tipo == TipoMedicion.PRESION) valor2 else null,
            fecha = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
            hora = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a", Locale.US)),
            momento = System.currentTimeMillis()
        )
        scope.launch { dao.insertar(medicion) }

        resultado = Pair(textoValor(medicion, tipo.unidad), dentroDelRango(medicion))
        texto1 = ""
        texto2 = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoMed)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {

        TextButton(onClick = onVolver) {
            Text("← Volver", fontSize = 20.sp, color = TerracotaMed)
        }

        Text(
            text = "Mis mediciones",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = TextoMed
        )

        Spacer(Modifier.height(16.dp))

        // Elegir qué medir: 2 filas de 2 botones grandes
        TipoMedicion.values().toList().chunked(2).forEach { fila ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                fila.forEach { opcion ->
                    val elegida = opcion == tipo
                    Button(
                        onClick = { cambiarTipo(opcion) },
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (elegida) TerracotaMed else CrudoMed,
                            contentColor = if (elegida) Color.White else TerracotaMed
                        )
                    ) {
                        Text(opcion.titulo, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(8.dp))

        // Registrar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CrudoMed, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Text(
                text = "${tipo.titulo} (${tipo.unidad})",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextoMed
            )

            Spacer(Modifier.height(10.dp))

            val teclado = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            val estilo = TextStyle(fontSize = 26.sp, color = TextoMed)

            if (tipo == TipoMedicion.PRESION) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = texto1,
                        onValueChange = { if (it.length <= 5) texto1 = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text("Alta", fontSize = 16.sp) },
                        textStyle = estilo,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = texto2,
                        onValueChange = { if (it.length <= 5) texto2 = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text("Baja", fontSize = 16.sp) },
                        textStyle = estilo,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            } else {
                OutlinedTextField(
                    value = texto1,
                    onValueChange = { if (it.length <= 6) texto1 = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = estilo,
                    keyboardOptions = teclado
                )
            }

            if (tipo.referencia.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(tipo.referencia, fontSize = 17.sp, color = TextoSuaveMed)
            }

            if (error.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(error, fontSize = 18.sp, color = AmbarMed, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = { guardar() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TerracotaMed,
                    contentColor = Color.White
                )
            ) {
                Text("Guardar", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Resultado de la última medición guardada
        resultado?.let { (texto, dentro) ->
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CrudoMed, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Text("Guardado: $texto", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextoMed)
                when (dentro) {
                    true -> Text(
                        "Dentro del rango de referencia. ¡Muy bien!",
                        fontSize = 20.sp, color = VerdeMed, fontWeight = FontWeight.Bold
                    )
                    false -> Text(
                        "Fuera del rango de referencia. Habla con tu médico.",
                        fontSize = 20.sp, color = AmbarMed, fontWeight = FontWeight.Bold
                    )
                    null -> Text("¡Listo! Pasti lo anotó.", fontSize = 20.sp, color = VerdeMed)
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Gráfico de los últimos días
        Text(
            text = "Tus últimos días",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextoMed
        )

        Spacer(Modifier.height(10.dp))

        val recientes = lista.take(7).reversed()
        if (recientes.size < 2) {
            Text(
                "Guarda otra medición para ver tu gráfico.",
                fontSize = 20.sp,
                color = TextoSuaveMed
            )
        } else {
            val banda = when (tipo) {
                TipoMedicion.GLUCOSA -> 70.0..140.0
                TipoMedicion.PULSO -> 60.0..100.0
                else -> null
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CrudoMed, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                GraficoMediciones(
                    valores = recientes.map { it.valor },
                    valores2 = if (tipo == TipoMedicion.PRESION) {
                        recientes.map { it.valor2 ?: 0.0 }
                    } else null,
                    banda = banda
                )

                Spacer(Modifier.height(8.dp))

                if (tipo == TipoMedicion.PRESION) {
                    Text("Arriba: alta · Abajo: baja", fontSize = 17.sp, color = TextoSuaveMed)
                } else {
                    val bajo = recientes.minOf { it.valor }
                    val alto = recientes.maxOf { it.valor }
                    fun limpio(n: Double) = if (n % 1.0 == 0.0) n.toInt().toString() else n.toString()
                    Text(
                        "Más bajo: ${limpio(bajo)} · Más alto: ${limpio(alto)}",
                        fontSize = 18.sp,
                        color = TextoMed
                    )
                }

                if (banda != null) {
                    Text(
                        "La zona verde es el rango de referencia.",
                        fontSize = 17.sp,
                        color = VerdeMed
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Historial
        Text(
            text = "Tus últimas mediciones",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextoMed
        )

        Spacer(Modifier.height(10.dp))

        if (lista.isEmpty()) {
            Text("Todavía no hay mediciones.", fontSize = 20.sp, color = TextoSuaveMed)
        } else {
            lista.take(30).forEach { medicion ->
                val dentro = dentroDelRango(medicion)
                val fecha = try {
                    LocalDate.parse(medicion.fecha)
                        .format(DateTimeFormatter.ofPattern("dd/MM"))
                } catch (e: Exception) {
                    medicion.fecha
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CrudoMed, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = textoValor(medicion, tipo.unidad),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoMed
                    )
                    Text(
                        text = "$fecha · ${medicion.hora}",
                        fontSize = 17.sp,
                        color = TextoSuaveMed
                    )
                    when (dentro) {
                        true -> Text("Dentro del rango", fontSize = 18.sp, color = VerdeMed, fontWeight = FontWeight.Bold)
                        false -> Text("Fuera del rango", fontSize = 18.sp, color = AmbarMed, fontWeight = FontWeight.Bold)
                        null -> {}
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Tu médico puede indicarte otro rango.",
            fontSize = 16.sp,
            color = TextoSuaveMed,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))
    }
}