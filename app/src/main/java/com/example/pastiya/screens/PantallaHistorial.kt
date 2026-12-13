package com.example.pastiya.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pastiya.data.EstadoTratamiento
import com.example.pastiya.data.Medicamento
import com.example.pastiya.data.RegistroToma as RegistroTomaDB
import com.example.pastiya.data.Tomas
import java.util.Locale
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.LocalTime
import java.time.ZoneId


// COLORES DEL HISTORIAL
private val FondoHistorial = Color(0xFFFAF4F4)
private val TerracotaHistorial = Color(0xFFB85F4B)
private val TextoHistorial = Color(0xFF453A38)
private val SecundarioHistorial = Color(0xFF746663)
private val BordeHistorial = Color(0xFFE9D8D2)
private val VerdeHistorial = Color(0xFF6E9B78)
private val RojoHistorial = Color(0xFFC66B65)
private val AmarilloHistorial = Color(0xFFE5B75C)
private val IndicadorHistorial = Color(0xFFF5E4E0)

// COLORES DEL CALENDARIO
private val AzulPrincipal = Color(0xFF3978B8)
private val AzulClaro = Color(0xFFEAF3FC)
private val VerdeCalendario = Color(0xFF62B58A)
private val AmarilloCalendario = Color(0xFFE9B84C)
private val RojoCalendario = Color(0xFFE47777)
private val AzulPendiente = Color(0xFFA4C3E3)
private val AzulTextoFecha = Color(0xFF6F98BA)
private val GrisCalendario = Color(0xFFE8E8E8)

// ESTADOS DE CADA TOMA
enum class EstadoToma {
    TOMADA,
    PENDIENTE,
    OMITIDA
}

// REGISTRO PARA EL HISTORIAL GENERAL
data class RegistroToma(
    val id: Long,
    val medicamento: String,
    val fecha: String,
    val horaProgramada: String,
    val estado: EstadoToma,
    val horaConfirmacion: String? = null
)

@Composable
fun PantallaHistorial(
    registros: List<RegistroToma>,
    medicamentos: List<Medicamento>,
    registrosCalendario: List<RegistroTomaDB>,
    onConfirmarToma: (Long) -> Unit,
    onIrAHoy: () -> Unit,
    onIrAMedicinas: () -> Unit,
    onIrAPasti: () -> Unit
) {

    var mostrarSelectorActivos by remember { mutableStateOf(false) }
    var mostrarSelectorTerminados by remember { mutableStateOf(false) }

    // El mismo criterio compartido con Medicinas determina los tratamientos.
    val ahora = LocalDateTime.now()
    val hoy = ahora.toLocalDate()
    val estadoTerminadoPorId = remember(medicamentos, registrosCalendario, ahora) {
        EstadoTratamiento.clasificar(medicamentos, registrosCalendario, ahora)
    }
    val medicamentosActivos = medicamentos.filter { medicamento ->
        estadoTerminadoPorId[medicamento.id] != true
    }
    val medicamentosTerminados = medicamentos.filter { medicamento ->
        estadoTerminadoPorId[medicamento.id] == true
    }

    var medicamentoActivoSeleccionado by remember(medicamentosActivos) {
        mutableStateOf<Medicamento?>(null)
    }
    var medicamentoTerminadoSeleccionado by remember(medicamentosTerminados) {
        mutableStateOf<Medicamento?>(null)
    }

    var mesActivo by remember { mutableStateOf(YearMonth.now()) }
    var diaActivo by remember { mutableStateOf<LocalDate?>(null) }

    var mesTerminado by remember { mutableStateOf(YearMonth.now()) }
    var diaTerminado by remember { mutableStateOf<LocalDate?>(null) }

    // RESUMEN SEMANAL: siempre lunes-domingo, independiente de la región del teléfono.
    // También se excluyen tomas futuras que pertenezcan a semanas posteriores.
    val inicioSemana = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val finSemana = inicioSemana.plusDays(6)
    val registrosSemana = remember(
        registros,
        registrosCalendario,
        medicamentos,
        inicioSemana,
        ahora
    ) {
        val registrados = registros.filter { registro ->
            val fecha = convertirFechaRegistro(registro.fecha)
            fecha != null && !fecha.isBefore(inicioSemana) && !fecha.isAfter(finSemana)
        }

        // La pantalla puede abrirse antes de que WorkManager termine de crear
        // los registros de un medicamento recién agregado. Calculamos aquí solo
        // las dosis de la semana que todavía no tienen fila en Room.
        val clavesRegistradas = registrosCalendario.mapNotNull { registro ->
            val fecha = convertirFechaRegistro(registro.fecha) ?: return@mapNotNull null
            val hora = Tomas.parsearHora(registro.horaProgramada) ?: return@mapNotNull null
            Triple(registro.medicamentoId, fecha, hora)
        }.toSet()

        val faltantes = buildList {
            var idVirtual = -1L
            medicamentos.forEach { medicamento ->
                for (desplazamiento in 0..6) {
                    val fecha = inicioSemana.plusDays(desplazamiento.toLong())
                    Tomas.tomasDelDia(medicamento, fecha).forEach { hora ->
                        val clave = Triple(medicamento.id, fecha, hora)
                        if (clave !in clavesRegistradas) {
                            val limiteOmitir = Tomas.limiteOmitirSiNoSeRegistroPosposicion(
                                fecha = fecha,
                                hora = hora,
                                minutosPosponer = medicamento.minutosPosponer
                            ).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            val estado = if (System.currentTimeMillis() >= limiteOmitir) {
                                EstadoToma.OMITIDA
                            } else EstadoToma.PENDIENTE
                            add(
                                RegistroToma(
                                    id = idVirtual--,
                                    medicamento = medicamento.nombre,
                                    fecha = fecha.format(DateTimeFormatter.ISO_LOCAL_DATE),
                                    horaProgramada = Tomas.textoHora(hora),
                                    estado = estado
                                )
                            )
                        }
                    }
                }
            }
        }

        registrados + faltantes
    }

    val tomadas = registrosSemana.count {
        it.estado == EstadoToma.TOMADA
    }

    val pendientes = registrosSemana.count {
        it.estado == EstadoToma.PENDIENTE
    }

    val omitidas = registrosSemana.count {
        it.estado == EstadoToma.OMITIDA
    }

    val total = tomadas + pendientes + omitidas

    val porcentaje = if (total > 0) {
        (tomadas * 100) / total
    } else {
        0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoHistorial)
    ) {

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 24.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {

            // TÍTULO
            item {
                Spacer(modifier = Modifier.height(30.dp))

                Column {
                    Text(
                        text = "Mi historial",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoHistorial
                    )

                    Text(
                        text = "Así va tu tratamiento 💗",
                        fontSize = 15.sp,
                        color = SecundarioHistorial
                    )
                }
            }

            // RESUMEN SEMANAL
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Text(
                            text = "Cumplimiento de esta semana",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextoHistorial
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$porcentaje%",
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Bold,
                                color = TerracotaHistorial
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = "de cumplimiento",
                                    fontSize = 14.sp,
                                    color = TextoHistorial
                                )

                                Text(
                                    text = "$tomadas de $total tomas registradas",
                                    fontSize = 12.sp,
                                    color = SecundarioHistorial
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LinearProgressIndicator(
                            progress = { porcentaje / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp),
                            color = TerracotaHistorial,
                            trackColor = Color(0xFFF1E4E0)
                        )
                    }
                }
            }

            // TARJETAS DE ESTADOS
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    TarjetaResumen(
                        modifier = Modifier.weight(1f),
                        numero = tomadas,
                        titulo = "Tomadas",
                        color = VerdeHistorial
                    )

                    TarjetaResumen(
                        modifier = Modifier.weight(1f),
                        numero = omitidas,
                        titulo = "Omitidas",
                        color = RojoHistorial
                    )

                    TarjetaResumen(
                        modifier = Modifier.weight(1f),
                        numero = pendientes,
                        titulo = "Pendientes",
                        color = AmarilloHistorial
                    )
                }
            }

            // GRÁFICO SEMANAL
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Text(
                            text = "Tu semana",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoHistorial
                        )

                        Text(
                            text = "Medicamentos que has tomado cada día",
                            fontSize = 13.sp,
                            color = SecundarioHistorial
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        GraficoSemanal(registros = registrosSemana)
                    }
                }
            }

            // SEGUIMIENTO DE TRATAMIENTOS
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Seguimiento de tratamientos",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoHistorial
                    )
                    Text(
                        text = "Consulta tus calendarios y el estado de tus dosis.",
                        fontSize = 14.sp,
                        color = SecundarioHistorial,
                        modifier = Modifier.padding(top = 3.dp)
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Text(
                        text = "Tratamientos activos",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoHistorial
                    )
                    Spacer(modifier = Modifier.height(9.dp))

                    if (medicamentosActivos.isEmpty()) {
                        Text(
                            text = "No tienes tratamientos activos.",
                            color = SecundarioHistorial,
                            fontSize = 14.sp
                        )
                    } else {
                        SelectorMedicamentoHistorial(
                            medicamentos = medicamentosActivos,
                            seleccionado = medicamentoActivoSeleccionado,
                            desplegado = mostrarSelectorActivos,
                            onExpandir = { mostrarSelectorActivos = it },
                            onLimpiar = {
                                medicamentoActivoSeleccionado = null
                                diaActivo = null
                                mostrarSelectorActivos = false
                            },
                            onSeleccionar = { medicamento ->
                                medicamentoActivoSeleccionado = medicamento
                                mesActivo = YearMonth.now()
                                diaActivo = hoy
                                mostrarSelectorActivos = false
                            }
                        )

                        medicamentoActivoSeleccionado?.let { medicamento ->
                            Spacer(modifier = Modifier.height(12.dp))
                            CalendarioTratamiento(
                                medicamento = medicamento,
                                registros = registrosCalendario.filter {
                                    it.medicamentoId == medicamento.id
                                },
                                mesActual = mesActivo,
                                diaSeleccionado = diaActivo,
                                hoy = hoy,
                                onMesAnterior = {
                                    mesActivo = mesActivo.minusMonths(1)
                                    diaActivo = null
                                },
                                onMesSiguiente = {
                                    mesActivo = mesActivo.plusMonths(1)
                                    diaActivo = null
                                },
                                onSeleccionarDia = { diaActivo = it }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "Tratamientos terminados",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoHistorial
                    )

                    if (medicamentosTerminados.isEmpty()) {
                        Text(
                            text = "Todavía no tienes tratamientos terminados.",
                            color = SecundarioHistorial,
                            fontSize = 14.sp
                        )
                    } else {
                        SelectorMedicamentoHistorial(
                            medicamentos = medicamentosTerminados,
                            seleccionado = medicamentoTerminadoSeleccionado,
                            desplegado = mostrarSelectorTerminados,
                            onExpandir = { mostrarSelectorTerminados = it },
                            onLimpiar = {
                                medicamentoTerminadoSeleccionado = null
                                diaTerminado = null
                                mostrarSelectorTerminados = false
                            },
                            onSeleccionar = { medicamento ->
                                medicamentoTerminadoSeleccionado = medicamento
                                val fechaFin = convertirFechaMedicamento(medicamento.fechaFinal)
                                if (fechaFin != null) {
                                    mesTerminado = YearMonth.from(fechaFin)
                                    diaTerminado = fechaFin
                                } else {
                                    mesTerminado = YearMonth.now()
                                    diaTerminado = hoy
                                }
                                mostrarSelectorTerminados = false
                            }
                        )

                        medicamentoTerminadoSeleccionado?.let { medicamento ->
                            Spacer(modifier = Modifier.height(12.dp))
                            CalendarioTratamiento(
                                medicamento = medicamento,
                                registros = registrosCalendario.filter {
                                    it.medicamentoId == medicamento.id
                                },
                                mesActual = mesTerminado,
                                diaSeleccionado = diaTerminado,
                                hoy = hoy,
                                onMesAnterior = {
                                    mesTerminado = mesTerminado.minusMonths(1)
                                    diaTerminado = null
                                },
                                onMesSiguiente = {
                                    mesTerminado = mesTerminado.plusMonths(1)
                                    diaTerminado = null
                                },
                                onSeleccionarDia = { diaTerminado = it }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "¿Qué significa cada color?",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextoHistorial
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LeyendaColor(
                                VerdeCalendario,
                                "Tomaste todas las dosis.",
                                Color(0xFF397452)
                            )
                            LeyendaColor(
                                AmarilloCalendario,
                                "Tomaste algunas dosis y otras quedaron pendientes.",
                                Color(0xFF85600E)
                            )
                            LeyendaColor(
                                RojoCalendario,
                                "No tomaste ninguna dosis.",
                                Color(0xFF9B4540)
                            )
                            LeyendaColor(
                                AzulPendiente,
                                "Aún tienes dosis pendientes.",
                                Color(0xFF456887)
                            )
                        }
                    }
                }
            }

        }

        // BARRA DE NAVEGACIÓN
        BarraInferior(
            seleccionada = "Historial",
            onIrAHoy = onIrAHoy,
            onIrAMedicinas = onIrAMedicinas,
            onIrAHistorial = {},
            onIrAPasti = onIrAPasti
        )
    }

}

// TARJETA DE RESUMEN
@Composable
private fun TarjetaResumen(
    modifier: Modifier = Modifier,
    numero: Int,
    titulo: String,
    color: Color
) {

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 15.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = numero.toString(),
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )

            Text(
                text = titulo,
                fontSize = 11.sp,
                color = SecundarioHistorial
            )
        }
    }
}

// GRÁFICO SEMANAL: siempre muestra la semana actual de lunes a domingo.
@Composable
private fun GraficoSemanal(
    registros: List<RegistroToma>
) {
    val hoy = LocalDate.now()
    val lunes = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val dias = (0..6).map { lunes.plusDays(it.toLong()) }
    val localeEspanol = Locale("es", "PE")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(145.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        dias.forEach { dia ->
            val tomasDelDia = registros.filter {
                convertirFechaRegistro(it.fecha) == dia
            }
            val cantidadTomadas = tomasDelDia.count { it.estado == EstadoToma.TOMADA }
            val cantidadTotal = tomasDelDia.size
            val avance = if (cantidadTotal > 0) {
                cantidadTomadas.toFloat() / cantidadTotal
            } else {
                0f
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = cantidadTomadas.toString(),
                    fontSize = 11.sp,
                    color = TextoHistorial
                )
                Spacer(modifier = Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .width(25.dp)
                        .height(85.dp)
                        .background(Color(0xFFF1E4E0), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(avance)
                            .background(TerracotaHistorial, RoundedCornerShape(10.dp))
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = dia.dayOfWeek.getDisplayName(TextStyle.SHORT, localeEspanol)
                        .replaceFirstChar { it.uppercase() },
                    fontSize = 10.sp,
                    color = SecundarioHistorial
                )
            }
        }
    }
}

// SELECTOR COMPARTIDO; INICIA CERRADO Y SIN MEDICAMENTO PRESELECCIONADO.
@Composable
private fun SelectorMedicamentoHistorial(
    medicamentos: List<Medicamento>,
    seleccionado: Medicamento?,
    desplegado: Boolean,
    onExpandir: (Boolean) -> Unit,
    onLimpiar: () -> Unit,
    onSeleccionar: (Medicamento) -> Unit
) {
    Box {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onExpandir(true) },
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = AzulClaro),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD5E4F1))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = seleccionado?.nombre ?: "Seleccionar medicamento",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AzulPrincipal
                )
                Text(text = "▼", color = AzulPrincipal, fontSize = 13.sp)
            }
        }

        DropdownMenu(
            expanded = desplegado,
            onDismissRequest = { onExpandir(false) }
        ) {
            if (seleccionado != null) {
                DropdownMenuItem(
                    text = { Text("Quitar selección") },
                    onClick = onLimpiar
                )
                HorizontalDivider()
            }
            medicamentos
                .filter { medicamento -> medicamento.id != seleccionado?.id }
                .forEach { medicamento ->
                    DropdownMenuItem(
                        text = { Text(medicamento.nombre) },
                        onClick = { onSeleccionar(medicamento) }
                    )
                }
        }
    }
}

// CALENDARIO REUTILIZABLE PARA TRATAMIENTOS ACTIVOS Y TERMINADOS
@Composable
private fun CalendarioTratamiento(
    medicamento: Medicamento,
    registros: List<RegistroTomaDB>,
    mesActual: YearMonth,
    diaSeleccionado: LocalDate?,
    hoy: LocalDate,
    onMesAnterior: () -> Unit,
    onMesSiguiente: () -> Unit,
    onSeleccionarDia: (LocalDate) -> Unit
) {
    val localeEspanol = Locale("es", "PE")
    val ahora = LocalDateTime.now()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onMesAnterior) {
                    Text("‹", fontSize = 26.sp, color = AzulPrincipal)
                }
                Text(
                    text = mesActual.month.getDisplayName(TextStyle.FULL, localeEspanol)
                        .replaceFirstChar { it.uppercase() } + " ${mesActual.year}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = AzulPrincipal
                )
                TextButton(onClick = onMesSiguiente) {
                    Text("›", fontSize = 26.sp, color = AzulPrincipal)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("L", "M", "M", "J", "V", "S", "D").forEach { dia ->
                    Text(
                        text = dia,
                        modifier = Modifier.weight(1f),
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val primerDia = mesActual.atDay(1)
            val espaciosIniciales = primerDia.dayOfWeek.value - 1
            val totalDias = mesActual.lengthOfMonth()
            val totalCeldas = ((espaciosIniciales + totalDias + 6) / 7) * 7

            repeat(totalCeldas / 7) { fila ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    repeat(7) { columna ->
                        val indice = fila * 7 + columna
                        val numeroDia = indice - espaciosIniciales + 1
                        if (numeroDia in 1..totalDias) {
                            val fecha = mesActual.atDay(numeroDia)
                            val inicio = convertirFechaMedicamento(medicamento.fechaInicio)
                            val fin = convertirFechaMedicamento(medicamento.fechaFinal)
                            val dentroTratamiento =
                                (inicio == null || !fecha.isBefore(inicio)) &&
                                        (fin == null || !fecha.isAfter(fin))
                            val registrosDia = if (dentroTratamiento) {
                                registrosDelDiaConFaltantes(
                                    medicamento = medicamento,
                                    fecha = fecha,
                                    registros = registros,
                                    ahora = ahora
                                )
                            } else {
                                emptyList()
                            }
                            val colorDia = when {
                                !dentroTratamiento -> GrisCalendario
                                registrosDia.isNotEmpty() -> obtenerColorDia(registrosDia)
                                else -> GrisCalendario
                            }
                            val seleccionado = diaSeleccionado == fecha

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(3.dp)
                                    .background(colorDia, CircleShape)
                                    .then(
                                        if (seleccionado) {
                                            Modifier.border(2.dp, TerracotaHistorial, CircleShape)
                                        } else Modifier
                                    )
                                    .clickable { onSeleccionarDia(fecha) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = numeroDia.toString(),
                                    color = when (colorDia) {
                                        GrisCalendario -> Color.DarkGray
                                        AzulPendiente -> Color(0xFF36566F)
                                        else -> Color.White
                                    },
                                    fontWeight = if (seleccionado) FontWeight.ExtraBold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                            }
                        } else {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(15.dp))
            HorizontalDivider(color = Color(0xFFEAEAEA))
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = diaSeleccionado?.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    ?: "Selecciona un día",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = AzulTextoFecha
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (diaSeleccionado == null) {
                Text(
                    text = "Selecciona un día del calendario para consultar sus dosis.",
                    color = Color.Gray,
                    fontSize = 13.sp
                )
            } else {
                val fechaFueraTratamiento =
                    convertirFechaMedicamento(medicamento.fechaInicio)?.let {
                        diaSeleccionado.isBefore(it)
                    } == true || convertirFechaMedicamento(medicamento.fechaFinal)?.let {
                        diaSeleccionado.isAfter(it)
                    } == true
                val registrosDelDia = if (fechaFueraTratamiento) {
                    emptyList()
                } else {
                    registrosDelDiaConFaltantes(
                        medicamento = medicamento,
                        fecha = diaSeleccionado,
                        registros = registros,
                        ahora = ahora
                    )
                }

                if (fechaFueraTratamiento) {
                    Text(
                        text = "Este día está fuera del tratamiento.",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                } else if (registrosDelDia.isEmpty()) {
                    Text(
                        text = "No hay dosis registradas para este día.",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                } else {
                    registrosDelDia.forEach { registro ->
                        val (simbolo, descripcion, color) = when (registro.estado) {
                            "TOMADA" -> Triple("✓", "Tomada", VerdeCalendario)
                            "OMITIDA" -> Triple("✕", "Omitida", RojoCalendario)
                            else -> Triple("◷", "Pendiente", AzulPendiente)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = registro.horaProgramada,
                                fontSize = 14.sp,
                                color = TextoHistorial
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
}

// Completa con el horario las dosis del día que aún no tienen fila en Room.
// Así el detalle coincide con los días que el calendario marca como pendientes.
private fun registrosDelDiaConFaltantes(
    medicamento: Medicamento,
    fecha: LocalDate,
    registros: List<RegistroTomaDB>,
    ahora: LocalDateTime
): List<RegistroTomaDB> {
    val registrosExistentes = registros.filter {
        convertirFechaRegistro(it.fecha) == fecha
    }
    val horasConRegistro = registrosExistentes.mapNotNull {
        Tomas.parsearHora(it.horaProgramada)
    }.toSet()

    val registrosCalculados = Tomas.tomasDelDia(medicamento, fecha)
        .filterNot { hora -> hora in horasConRegistro }
        .map { hora ->
            val limiteOmitir = Tomas.limiteOmitirSiNoSeRegistroPosposicion(
                fecha = fecha,
                hora = hora,
                minutosPosponer = medicamento.minutosPosponer
            ).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val estado = if (System.currentTimeMillis() >= limiteOmitir) {
                "OMITIDA"
            } else "PENDIENTE"

            RegistroTomaDB(
                medicamentoId = medicamento.id,
                medicamentoNombre = medicamento.nombre,
                fecha = fecha.format(DateTimeFormatter.ISO_LOCAL_DATE),
                horaProgramada = Tomas.textoHora(hora),
                estado = estado
            )
        }

    return (registrosExistentes + registrosCalculados)
        .sortedBy { Tomas.parsearHora(it.horaProgramada) ?: LocalTime.MIN }
}

// LEYENDA DEL CALENDARIO
@Composable
private fun LeyendaColor(
    color: Color,
    texto: String,
    colorTexto: Color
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
            modifier = Modifier.weight(1f),
            fontSize = 12.sp,
            color = colorTexto
        )
    }
}

// COLOR DE CADA DÍA DEL CALENDARIO
private fun obtenerColorDia(
    registros: List<RegistroTomaDB>
): Color {

    if (registros.isEmpty()) return GrisCalendario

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

        tomadas == registros.size -> VerdeCalendario

        omitidas == registros.size -> RojoCalendario

        tomadas > 0 && omitidas > 0 -> AmarilloCalendario

        else -> GrisCalendario
    }
}

// CONVERTIR FECHA DEL MEDICAMENTO
private fun convertirFechaMedicamento(
    fecha: String?
): LocalDate? {

    if (fecha.isNullOrBlank()) return null

    return try {
        LocalDate.parse(
            fecha,
            DateTimeFormatter.ofPattern("dd/MM/yyyy")
        )
    } catch (e: Exception) {
        null
    }
}

// CONVERTIR FECHA DEL REGISTRO
private fun convertirFechaRegistro(fecha: String): LocalDate? {
    // Fecha normalizada actual: yyyy-MM-dd. Se admite dd/MM/yyyy para datos antiguos.
    return try {
        LocalDate.parse(fecha, DateTimeFormatter.ISO_LOCAL_DATE)
    } catch (_: Exception) {
        try {
            LocalDate.parse(fecha, DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        } catch (_: Exception) {
            null
        }
    }
}

private fun formatearFechaRegistro(fecha: String): String {
    val fechaParseada = convertirFechaRegistro(fecha) ?: return fecha
    return fechaParseada.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
}
