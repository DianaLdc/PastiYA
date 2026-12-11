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
import com.example.pastiya.data.Medicamento
import com.example.pastiya.data.RegistroToma as RegistroTomaDB
import com.example.pastiya.data.Tomas
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.LocalTime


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
private val AzulPendiente = Color(0xFF6D9FD5)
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

    var filtroSeleccionado by remember {
        mutableStateOf("Todas")
    }

    var tomaPorConfirmar by remember {
        mutableStateOf<RegistroToma?>(null)
    }

    // FECHA ACTUAL
    val hoy = LocalDate.now()

    // TRATAMIENTOS ACTIVOS
    val medicamentosActivos = medicamentos.filter {
        val fechaFin = convertirFechaMedicamento(it.fechaFinal)
        fechaFin == null || !fechaFin.isBefore(hoy)
    }

    // TRATAMIENTOS TERMINADOS
    val medicamentosTerminados = medicamentos.filter {
        val fechaFin = convertirFechaMedicamento(it.fechaFinal)
        fechaFin != null && fechaFin.isBefore(hoy)
    }

    // MEDICAMENTO SELECCIONADO
    var medicamentoSeleccionado by remember(medicamentos) {
        mutableStateOf(
            medicamentosActivos.firstOrNull()
                ?: medicamentosTerminados.firstOrNull()
        )
    }

    var mostrarSelector by remember {
        mutableStateOf(false)
    }

    var mesActual by remember {
        mutableStateOf(YearMonth.now())
    }

    var diaSeleccionado by remember {
        mutableStateOf<LocalDate?>(hoy)
    }

    // REGISTROS DEL MEDICAMENTO SELECCIONADO
    val registrosDelMedicamento = registrosCalendario.filter {
        it.medicamentoId == medicamentoSeleccionado?.id
    }

    // RESUMEN SEMANAL
    val formatoFecha = SimpleDateFormat(
        "yyyy-MM-dd",
        Locale.getDefault()
    )

    val inicioSemana = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    val registrosSemana = registros.filter {
        val fecha = formatoFecha.parse(it.fecha)
        fecha != null && !fecha.before(inicioSemana.time)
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

    // FILTROS DEL HISTORIAL GENERAL
    val registrosFiltrados = registros
        .filter {
            when (filtroSeleccionado) {
                "Tomadas" -> it.estado == EstadoToma.TOMADA
                "Pendientes" -> it.estado == EstadoToma.PENDIENTE
                "Omitidas" -> it.estado == EstadoToma.OMITIDA
                else -> true
            }
        }
        .sortedWith(
            compareByDescending<RegistroToma> { it.fecha }
                .thenByDescending { Tomas.parsearHora(it.horaProgramada) ?: LocalTime.MIN }
        )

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

                        GraficoSemanal(registros = registros)
                    }
                }
            }

            // SEGUIMIENTO DE TRATAMIENTOS
            item {

                Text(
                    text = "Seguimiento de tratamientos",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextoHistorial
                )

                Text(
                    text = "Consulta cómo has cumplido cada tratamiento.",
                    fontSize = 13.sp,
                    color = SecundarioHistorial
                )

                Spacer(modifier = Modifier.height(18.dp))

                // MEDICAMENTOS ACTIVOS
                Text(
                    text = "Tratamientos activos",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextoHistorial
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (medicamentosActivos.isEmpty()) {

                    Text(
                        text = "No tienes tratamientos activos.",
                        color = SecundarioHistorial,
                        fontSize = 13.sp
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
                            shape = RoundedCornerShape(14.dp)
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
                                        mesActual = YearMonth.now()
                                        diaSeleccionado = hoy
                                        mostrarSelector = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // CALENDARIO DEL MEDICAMENTO
                if (medicamentoSeleccionado != null) {

                    Text(
                        text = "Mi calendario de tratamiento",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoHistorial
                    )

                    Spacer(modifier = Modifier.height(10.dp))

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
                                    Text(
                                        "‹",
                                        fontSize = 26.sp,
                                        color = AzulPrincipal
                                    )
                                }

                                Text(
                                    text = mesActual.month
                                        .getDisplayName(
                                            TextStyle.FULL,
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
                                    Text(
                                        "›",
                                        fontSize = 26.sp,
                                        color = AzulPrincipal
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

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
                                            textAlign = TextAlign.Center
                                        )
                                    }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // CUADRÍCULA DEL CALENDARIO
                            val primerDia = mesActual.atDay(1)
                            val espaciosIniciales =
                                primerDia.dayOfWeek.value - 1

                            val totalDias = mesActual.lengthOfMonth()

                            val totalCeldas =
                                ((espaciosIniciales + totalDias + 6) / 7) * 7

                            val totalFilas = totalCeldas / 7

                            repeat(totalFilas) { fila ->

                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                ) {

                                    repeat(7) { columna ->

                                        val indice = fila * 7 + columna
                                        val numeroDia =
                                            indice - espaciosIniciales + 1

                                        if (numeroDia in 1..totalDias) {

                                            val fecha = mesActual.atDay(numeroDia)

                                            val registrosDia =
                                                registrosDelMedicamento.filter {
                                                    convertirFechaRegistro(it.fecha) == fecha
                                                }

                                            val colorDia =
                                                if (registrosDia.isEmpty() &&
                                                    diaProgramado(medicamentoSeleccionado, fecha, hoy)
                                                ) {
                                                    AzulPendiente
                                                } else {
                                                    obtenerColorDia(registrosDia)
                                                }

                                            val seleccionado =
                                                diaSeleccionado == fecha

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .padding(3.dp)
                                                    .background(
                                                        colorDia,
                                                        CircleShape
                                                    )
                                                    .then(
                                                        if (seleccionado) {
                                                            Modifier.border(
                                                                2.dp,
                                                                AzulPrincipal,
                                                                CircleShape
                                                            )
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                                    .clickable {
                                                        diaSeleccionado = fecha
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {

                                                Text(
                                                    text = numeroDia.toString(),
                                                    color = if (colorDia == GrisCalendario) {
                                                        Color.DarkGray
                                                    } else {
                                                        Color.White
                                                    },
                                                    fontWeight = if (seleccionado) {
                                                        FontWeight.ExtraBold
                                                    } else {
                                                        FontWeight.Normal
                                                    },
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

                            // LEYENDA
                            Text(
                                text = "Leyenda",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TextoHistorial
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            LeyendaColor(
                                VerdeCalendario,
                                "Todas tomadas"
                            )

                            LeyendaColor(
                                AmarilloCalendario,
                                "Algunas tomadas y otras omitidas"
                            )

                            LeyendaColor(
                                RojoCalendario,
                                "Todas omitidas"
                            )

                            LeyendaColor(
                                AzulPendiente,
                                "Dosis pendientes"
                            )

                            LeyendaColor(
                                GrisCalendario,
                                "Sin dosis registradas"
                            )

                            Spacer(modifier = Modifier.height(15.dp))

                            HorizontalDivider(
                                color = Color(0xFFEAEAEA)
                            )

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
                                registrosDelMedicamento.filter {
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
                                                    VerdeCalendario
                                                )

                                                "OMITIDA" -> Triple(
                                                    "✕",
                                                    "Omitida",
                                                    RojoCalendario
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
                                            verticalAlignment =
                                                Alignment.CenterVertically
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

                } else {

                    Text(
                        text = "Agrega un medicamento para comenzar a consultar tu calendario.",
                        color = SecundarioHistorial,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(25.dp))

                // TRATAMIENTOS TERMINADOS
                Text(
                    text = "Tratamientos terminados",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextoHistorial
                )

                Text(
                    text = "Consulta el seguimiento de tus tratamientos anteriores.",
                    fontSize = 13.sp,
                    color = SecundarioHistorial,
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

                                    val fechaFin =
                                        convertirFechaMedicamento(
                                            medicamento.fechaFinal
                                        )

                                    if (fechaFin != null) {
                                        mesActual = YearMonth.from(fechaFin)
                                        diaSeleccionado = fechaFin
                                    } else {
                                        mesActual = YearMonth.now()
                                        diaSeleccionado = hoy
                                    }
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

            // REGISTRO GENERAL DE TOMAS
            item {

                Column {
                    Text(
                        text = "Registro de tomas",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoHistorial
                    )

                    Text(
                        text = "Registros recibidos: ${registros.size}",
                        fontSize = 13.sp,
                        color = TerracotaHistorial
                    )
                }
            }

            // FILTROS
            item {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {

                    listOf(
                        "Todas",
                        "Tomadas",
                        "Pendientes",
                        "Omitidas"
                    ).forEach { filtro ->

                        val seleccionado =
                            filtroSeleccionado == filtro

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = if (seleccionado) {
                                IndicadorHistorial
                            } else {
                                Color.White
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (seleccionado) {
                                    TerracotaHistorial
                                } else {
                                    BordeHistorial
                                }
                            ),
                            onClick = {
                                filtroSeleccionado = filtro
                            }
                        ) {

                            Box(
                                contentAlignment = Alignment.Center
                            ) {

                                Text(
                                    text = filtro,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    color = if (seleccionado) {
                                        TerracotaHistorial
                                    } else {
                                        SecundarioHistorial
                                    },
                                    fontWeight = if (seleccionado) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // MENSAJE CUANDO NO HAY REGISTROS
            if (registrosFiltrados.isEmpty()) {

                item {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 25.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            text = "💊",
                            fontSize = 38.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Todavía no hay registros",
                            fontWeight = FontWeight.SemiBold,
                            color = TextoHistorial
                        )

                        Text(
                            text = "Aquí aparecerá tu historial de tomas.",
                            fontSize = 13.sp,
                            color = SecundarioHistorial
                        )
                    }
                }

            } else {

                items(
                    items = registrosFiltrados,
                    key = { it.id }
                ) { registro ->

                    TarjetaRegistro(
                        registro = registro,
                        onConfirmar = {
                            tomaPorConfirmar = registro
                        }
                    )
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

    // DIÁLOGO DE CONFIRMACIÓN
    tomaPorConfirmar?.let { registro ->

        AlertDialog(
            onDismissRequest = {
                tomaPorConfirmar = null
            },
            title = {
                Text("Confirmar medicamento")
            },
            text = {
                Text(
                    "¿Confirmas que tomaste ${registro.medicamento}?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onConfirmarToma(registro.id)
                        tomaPorConfirmar = null
                    }
                ) {
                    Text(
                        "Sí, ya lo tomé",
                        color = TerracotaHistorial
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        tomaPorConfirmar = null
                    }
                ) {
                    Text(
                        "Cancelar",
                        color = SecundarioHistorial
                    )
                }
            },
            containerColor = Color.White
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

// GRÁFICO SEMANAL
@Composable
private fun GraficoSemanal(
    registros: List<RegistroToma>
) {

    val formatoFecha = SimpleDateFormat(
        "yyyy-MM-dd",
        Locale.getDefault()
    )

    val formatoDia = SimpleDateFormat(
        "EE",
        Locale("es", "PE")
    )

    val dias = (6 downTo 0).map { diferencia ->
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -diferencia)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(145.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {

        dias.forEach { dia ->

            val fecha = formatoFecha.format(dia.time)

            val tomasDelDia = registros.filter {
                it.fecha == fecha
            }

            val cantidadTomadas = tomasDelDia.count {
                it.estado == EstadoToma.TOMADA
            }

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
                        .background(
                            Color(0xFFF1E4E0),
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(avance)
                            .background(
                                TerracotaHistorial,
                                RoundedCornerShape(10.dp)
                            )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = formatoDia.format(dia.time)
                        .replaceFirstChar { it.uppercase() },
                    fontSize = 10.sp,
                    color = SecundarioHistorial
                )
            }
        }
    }
}

// TARJETA DE REGISTRO
@Composable
private fun TarjetaRegistro(
    registro: RegistroToma,
    onConfirmar: () -> Unit
) {

    val colorEstado = when (registro.estado) {
        EstadoToma.TOMADA -> VerdeHistorial
        EstadoToma.PENDIENTE -> AmarilloHistorial
        EstadoToma.OMITIDA -> RojoHistorial
    }

    val textoEstado = when (registro.estado) {
        EstadoToma.TOMADA -> "Tomada"
        EstadoToma.PENDIENTE -> "Pendiente"
        EstadoToma.OMITIDA -> "Omitida"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {

        Column(
            modifier = Modifier.padding(15.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(43.dp)
                        .background(
                            IndicadorHistorial,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "💊",
                        fontSize = 21.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = registro.medicamento,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = TextoHistorial
                    )

                    Text(
                        text = "${registro.fecha} · ${registro.horaProgramada}",
                        fontSize = 12.sp,
                        color = SecundarioHistorial
                    )
                }

                Box(
                    modifier = Modifier
                        .background(
                            colorEstado.copy(alpha = 0.13f),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(
                            horizontal = 10.dp,
                            vertical = 6.dp
                        )
                ) {

                    Text(
                        text = textoEstado,
                        color = colorEstado,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (registro.estado == EstadoToma.TOMADA) {

                registro.horaConfirmacion?.let {

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "✓ Confirmada a las $it",
                        fontSize = 12.sp,
                        color = VerdeHistorial
                    )
                }
            }

            if (registro.estado == EstadoToma.PENDIENTE) {

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onConfirmar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(43.dp),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TerracotaHistorial
                    )
                ) {

                    Text(
                        text = "Ya tomé mi medicamento",
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

// LEYENDA DEL CALENDARIO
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
private fun convertirFechaRegistro(
    fecha: String
): LocalDate? {

    return try {
        LocalDate.parse(fecha)
    } catch (e: Exception) {
        null
    }
}

// ¿Este día futuro tiene tomas programadas para el medicamento?
private fun diaProgramado(
    medicamento: Medicamento?,
    fecha: LocalDate,
    hoy: LocalDate
): Boolean {
    if (medicamento == null || fecha.isBefore(hoy)) return false

    val inicio = convertirFechaMedicamento(medicamento.fechaInicio) ?: return false
    val fin = convertirFechaMedicamento(medicamento.fechaFinal) ?: return false
    if (fecha.isBefore(inicio) || fecha.isAfter(fin)) return false

    val nombres = listOf(
        "lunes", "martes", "miércoles", "jueves",
        "viernes", "sábado", "domingo"
    )
    val diasMedicamento = medicamento.diasSemana
        .split(",")
        .map { it.trim().lowercase() }

    return nombres[fecha.dayOfWeek.value - 1] in diasMedicamento
}