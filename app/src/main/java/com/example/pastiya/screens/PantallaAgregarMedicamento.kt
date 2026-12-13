package com.example.pastiya.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Locale
import com.example.pastiya.data.Medicamento
import com.example.pastiya.data.Tomas
import kotlin.math.ceil

private val FondoAgregar = Color(0xFFFAF4F4)
private val CremaAgregar = Color(0xFFFFFBF7)
private val TerracotaAgregar = Color(0xFF9C4A38)
private val TerracotaClaroAgregar = Color(0xFFF3E2DE)
private val TextoAgregar = Color(0xFF493B38)
private val TextoSuaveAgregar = Color(0xFF6E5C57)
private val BordeAgregar = Color(0xFFE9D8D2)
private val ErrorAgregar = Color(0xFFB3261E)
private val FondoErrorAgregar = Color(0xFFFFEEEE)
private val VerdeAgregar = Color(0xFF55745A)
private val FondoVerdeAgregar = Color(0xFFEAF2E8)

private const val LimiteNombre = 50
private const val MaxDisponible = 1000
private const val MaxPorToma = 50.0

private val DiasNombreAgregar = listOf(
    "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"
)
private val DiasLetraAgregar = listOf("L", "M", "M", "J", "V", "S", "D")

private data class FechaAgregar(
    val dia: String = "",
    val mes: String = "",
    val anio: String = ""
) {
    fun convertir(): LocalDate? {
        if (dia.length !in 1..2 || mes.length !in 1..2 || anio.length != 4) return null

        val d = dia.toIntOrNull() ?: return null
        val m = mes.toIntOrNull() ?: return null
        val y = anio.toIntOrNull() ?: return null

        if (d !in 1..31 || m !in 1..12 || y !in 1900..2099) return null

        return try {
            LocalDate.of(y, m, d)
        } catch (_: Exception) {
            null
        }
    }

    fun texto(): String {
        val fecha = convertir() ?: return ""
        return "%02d/%02d/%04d".format(
            Locale.US, fecha.dayOfMonth, fecha.monthValue, fecha.year
        )
    }
}

private data class HorarioAgregar(
    val hora: String = "",
    val minuto: String = "",
    val periodo: String = "AM"
)

/**
 * medicamentosExistentes: lista de pares (nombre, horario) de los medicamentos ya guardados,
 * con el horario escrito igual que se guarda, por ejemplo "08:00 AM, 08:00 PM".
 * Sirve para avisar si el medicamento ya existe con el mismo horario.
 */
@Composable
fun PantallaAgregarMedicamento(
    onVolver: () -> Unit,
    medicamentosExistentes: List<Pair<String, String>> = emptyList(),
    medicamentoInicial: Medicamento? = null,
    onGuardar: (
        String, String, String, String, String,
        String, Int, String, String, List<String>, String, Int
    ) -> Unit
) {
    val contexto = LocalContext.current
    // hoyReal = la fecha de hoy. "hoy" pasa a ser la fecha mínima permitida:
    // en un medicamento nuevo es hoy, y al editar puede ser una fecha anterior.
    val hoyReal = remember { LocalDate.now() }
    val esEdicion = medicamentoInicial != null
    val hoy = remember {
        val inicioOriginal = medicamentoInicial?.fechaInicio?.let {
            try {
                LocalDate.parse(it, java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
            } catch (_: Exception) {
                null
            }
        }
        if (inicioOriginal != null && inicioOriginal.isBefore(hoyReal)) inicioOriginal else hoyReal
    }
    val density = LocalDensity.current
    val tecladoVisible = WindowInsets.ime.getBottom(density) > 0

    fun fechaDesdeTexto(texto: String?): FechaAgregar {
        val partes = texto?.split("/") ?: return FechaAgregar()
        if (partes.size != 3) return FechaAgregar()
        return FechaAgregar(partes[0], partes[1], partes[2])
    }

    val diasIniciales = remember {
        medicamentoInicial?.diasSemana
            ?.split(",")
            ?.map { it.trim() }
            ?.mapNotNull { nombreDia ->
                DiasNombreAgregar.indexOfFirst { it.equals(nombreDia, ignoreCase = true) }
                    .takeIf { it >= 0 }
            } ?: emptyList()
    }

    val horariosIniciales = remember {
        val lista = medicamentoInicial?.horario
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.map { texto ->
                val partes = texto.split(" ")
                val horaMinuto = partes.getOrNull(0)?.split(":") ?: emptyList()
                HorarioAgregar(
                    hora = (horaMinuto.getOrNull(0)?.toIntOrNull() ?: 0).toString(),
                    minuto = horaMinuto.getOrNull(1) ?: "00",
                    periodo = partes.getOrNull(1)?.uppercase() ?: "AM"
                )
            } ?: emptyList()
        (lista + List(3) { HorarioAgregar() }).take(3)
    }

    var nombre by remember { mutableStateOf(medicamentoInicial?.nombre ?: "") }
    var presentacion by remember { mutableStateOf(medicamentoInicial?.presentacion ?: "Tableta") }
    var cantidadDisponible by remember { mutableStateOf(medicamentoInicial?.cantidadDisponible ?: 1) }
    var cantidadPorToma by remember {
        mutableStateOf(medicamentoInicial?.dosis?.toDoubleOrNull() ?: 1.0)
    }
    var frecuencia by remember { mutableStateOf(medicamentoInicial?.frecuencia ?: "Una vez al día") }
    var fechaInicio by remember {
        mutableStateOf(
            if (medicamentoInicial == null) {
                // Medicamento nuevo: la fecha de inicio arranca en hoy
                FechaAgregar(
                    dia = hoyReal.dayOfMonth.toString().padStart(2, '0'),
                    mes = hoyReal.monthValue.toString().padStart(2, '0'),
                    anio = hoyReal.year.toString()
                )
            } else {
                // Editar: se conserva la fecha que ya tenía
                fechaDesdeTexto(medicamentoInicial.fechaInicio)
            }
        )
    }
    var fechaFinal by remember { mutableStateOf(fechaDesdeTexto(medicamentoInicial?.fechaFinal)) }
    var todosLosDias by remember { mutableStateOf(diasIniciales.size == 7) }
    var mostrarMenuPresentacion by remember { mutableStateOf(false) }
    var mostrarMenuFrecuencia by remember { mutableStateOf(false) }
    var intentoGuardar by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }
    var sumarDeDiez by remember { mutableStateOf(false) }

    var estiloAviso by remember {
        mutableStateOf(medicamentoInicial?.estiloAviso ?: "ALARMA")
    }

    var minutosPosponer by remember {
        mutableStateOf(medicamentoInicial?.minutosPosponer ?: 10)
    }

    // Plantilla por enfermedad elegida ("" = ninguna)
    var plantillaElegida by remember { mutableStateOf("") }

    val diasSeleccionados = remember {
        mutableStateListOf<Int>().apply { addAll(diasIniciales) }
    }
    val horarios = remember {
        mutableStateListOf<HorarioAgregar>().apply { addAll(horariosIniciales) }
    }

    // Solo marca la enfermedad elegida. No escribe nada: el nombre, el horario,
    // la frecuencia y el aviso los elige la persona.
    fun aplicarPlantilla(plantilla: PlantillaEnfermedad) {
        plantillaElegida = plantilla.clave
    }

    val presentaciones = listOf(
        "Tableta", "Cápsula", "Líquido", "Loción", "Ungüento",
        "Gotas", "Gel", "Supositorio", "Inyección", "Crema",
        "Espuma", "Inhalador", "Ampolla"
    )
    val frecuencias = listOf(
        "Una vez al día", "Dos veces al día", "Tres veces al día",
        "Cada 4 horas", "Cada 6 horas", "Cada 8 horas",
        "Cada 12 horas"
    )

    val unidad = when (presentacion) {
        "Tableta" -> "tabletas"
        "Cápsula" -> "cápsulas"
        "Líquido", "Inyección", "Ampolla" -> "ml"
        "Gotas" -> "gotas"
        "Inhalador" -> "inhalaciones"
        "Supositorio" -> "supositorios"
        else -> "aplicaciones"
    }

    val frecuenciaPorIntervalo = frecuencia in setOf(
        "Cada 4 horas", "Cada 6 horas", "Cada 8 horas", "Cada 12 horas"
    )

    val numeroHorarios = when (frecuencia) {
        "Dos veces al día" -> 2
        "Tres veces al día" -> 3
        else -> 1
    }

    fun diasDeToma(): Set<Int> = when {
        frecuenciaPorIntervalo -> (0..6).toSet()
        todosLosDias -> (0..6).toSet()
        else -> diasSeleccionados.toSet()
    }

    fun contarDiasConToma(): Int? {
        val inicio = fechaInicio.convertir() ?: return null
        val final = fechaFinal.convertir() ?: return null
        if (final.isBefore(inicio)) return null

        val dias = diasDeToma()
        if (dias.isEmpty()) return null

        val totalDias = ChronoUnit.DAYS.between(inicio, final)
        var diasConToma = 0
        for (desplazamiento in 0..totalDias) {
            val indiceDia = inicio.plusDays(desplazamiento).dayOfWeek.value - 1
            if (indiceDia in dias) diasConToma++
        }
        return diasConToma
    }

    fun calcularDosisNecesarias(): Int? {
        val inicio = fechaInicio.convertir() ?: return null
        val final = fechaFinal.convertir() ?: return null
        if (final.isBefore(inicio) || diasDeToma().isEmpty()) return null

        val horariosTexto = mutableListOf<String>()
        for (horario in horarios.take(numeroHorarios)) {
            val hora = horario.hora.toIntOrNull() ?: return null
            val minuto = if (horario.minuto.isBlank()) {
                0
            } else {
                horario.minuto.toIntOrNull() ?: return null
            }
            if (hora !in 1..12 || minuto !in 0..59) return null

            horariosTexto += "${hora.toString().padStart(2, '0')}:" +
                    "${minuto.toString().padStart(2, '0')} ${horario.periodo}"
        }
        if (horariosTexto.size != numeroHorarios) return null

        val medicamentoParaCalculo = Medicamento(
            id = medicamentoInicial?.id ?: -1,
            nombre = nombre.ifBlank { "Medicamento" },
            presentacion = presentacion,
            dosis = cantidadPorToma.toString(),
            unidad = unidad,
            fechaInicio = fechaInicio.texto(),
            fechaFinal = fechaFinal.texto(),
            cantidadDisponible = cantidadDisponible,
            frecuencia = frecuencia,
            horario = horariosTexto.joinToString(", "),
            diasSemana = diasDeToma().sorted()
                .joinToString(",") { DiasNombreAgregar[it] }
        )

        var unidadesNecesarias = 0.0
        var fecha = inicio
        while (!fecha.isAfter(final)) {
            unidadesNecesarias +=
                Tomas.tomasDelDia(medicamentoParaCalculo, fecha).size * cantidadPorToma
            fecha = fecha.plusDays(1)
        }
        return ceil(unidadesNecesarias).toInt()
    }

    fun horarioValido(horario: HorarioAgregar): Boolean {
        val hora = horario.hora.toIntOrNull() ?: return false
        val minuto = if (horario.minuto.isBlank()) {
            0
        } else {
            horario.minuto.toIntOrNull() ?: return false
        }
        return hora in 1..12 && minuto in 0..59
    }

    fun minutosDelDia(horario: HorarioAgregar): Int {
        val hora = (horario.hora.toIntOrNull() ?: 0) % 12
        val minuto = horario.minuto.toIntOrNull() ?: 0
        val hora24 = if (horario.periodo == "PM") hora + 12 else hora
        return hora24 * 60 + minuto
    }

    fun horarioPasadoHoy(horario: HorarioAgregar): Boolean {
        if (fechaInicio.convertir() != hoyReal) return false
        if ((hoyReal.dayOfWeek.value - 1) !in diasDeToma()) return false
        if (!horarioValido(horario)) return false

        val ahora = LocalTime.now()
        return minutosDelDia(horario) < ahora.hour * 60 + ahora.minute
    }

    fun errorOrdenHorario(indice: Int): String? {
        if (indice <= 0 || indice >= numeroHorarios) return null
        val anterior = horarios[indice - 1]
        val actual = horarios[indice]
        if (!horarioValido(anterior) || !horarioValido(actual)) return null

        val minutosAnterior = minutosDelDia(anterior)
        val minutosActual = minutosDelDia(actual)
        return when {
            minutosActual == minutosAnterior -> "Esta hora es igual a la anterior."
            minutosActual < minutosAnterior -> "Esta hora debe ser posterior a la anterior."
            else -> null
        }
    }

    fun textoHorario(horario: HorarioAgregar): String {
        val hora = (horario.hora.toIntOrNull() ?: 0).toString().padStart(2, '0')
        val minuto = (horario.minuto.toIntOrNull() ?: 0).toString().padStart(2, '0')
        return "$hora:$minuto ${horario.periodo}"
    }

    fun medicamentoDuplicado(): Boolean {
        val textoHorarios = horarios.take(numeroHorarios).joinToString(", ") { textoHorario(it) }
        return medicamentosExistentes.any {
            it.first.trim().equals(nombre.trim(), ignoreCase = true) &&
                    it.second == textoHorarios
        }
    }

    fun abrirCalendario(
        fechaActual: FechaAgregar,
        alElegir: (FechaAgregar) -> Unit
    ) {
        val fechaInicial = fechaActual.convertir() ?: hoy
        val calendario = Calendar.getInstance().apply {
            set(fechaInicial.year, fechaInicial.monthValue - 1, fechaInicial.dayOfMonth)
        }
        val fechaMinima = Calendar.getInstance().apply {
            set(hoy.year, hoy.monthValue - 1, hoy.dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val fechaMaxima = Calendar.getInstance().apply {
            set(2099, Calendar.DECEMBER, 31, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
        }

        DatePickerDialog(
            contexto,
            { _, year, month, day ->
                val elegida = LocalDate.of(year, month + 1, day)
                if (!elegida.isBefore(hoy)) {
                    alElegir(
                        FechaAgregar(
                            dia = day.toString().padStart(2, '0'),
                            mes = (month + 1).toString().padStart(2, '0'),
                            anio = year.toString()
                        )
                    )
                }
            },
            calendario.get(Calendar.YEAR),
            calendario.get(Calendar.MONTH),
            calendario.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = fechaMinima.timeInMillis
            datePicker.maxDate = fechaMaxima.timeInMillis
        }.show()
    }

    val diasConToma = contarDiasConToma()
    val dosisNecesarias = calcularDosisNecesarias()
    val cantidadInsuficiente =
        dosisNecesarias != null && dosisNecesarias > cantidadDisponible

    fun guardar() {
        if (guardando) return
        intentoGuardar = true

        val inicio = fechaInicio.convertir()
        val final = fechaFinal.convertir()
        val fechasEnRango = inicio != null && final != null &&
                !inicio.isBefore(hoy) &&
                !final.isBefore(hoy) &&
                !final.isBefore(inicio)

        val nombreInvalido = nombre.isBlank() || nombre.none { it.isLetter() }
        val hayErrorOrden = (1 until numeroHorarios).any { errorOrdenHorario(it) != null }

        if (
            nombreInvalido ||
            !fechasEnRango ||
            diasDeToma().isEmpty() ||
            diasConToma == 0 ||
            !horarios.take(numeroHorarios).all { horarioValido(it) } ||
            hayErrorOrden ||
            horarios.take(numeroHorarios).any { horarioPasadoHoy(it) } ||
            dosisNecesarias == null ||
            cantidadInsuficiente ||
            medicamentoDuplicado()
        ) return

        guardando = true

        val dias = if (frecuenciaPorIntervalo || todosLosDias) {
            DiasNombreAgregar
        } else {
            diasSeleccionados.sorted().map { DiasNombreAgregar[it] }
        }

        val dosisTexto =
            if (cantidadPorToma % 1.0 == 0.0) cantidadPorToma.toInt().toString()
            else cantidadPorToma.toString()

        onGuardar(
            nombre.trim(),
            presentacion,
            dosisTexto,
            unidad,
            fechaInicio.texto(),
            fechaFinal.texto(),
            cantidadDisponible,
            frecuencia,
            horarios.take(numeroHorarios).joinToString(", ") { textoHorario(it) },
            dias,
            estiloAviso,
            minutosPosponer
        )
    }

    Scaffold(
        containerColor = FondoAgregar,
        bottomBar = {
            if (!tecladoVisible) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FondoAgregar)
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = { guardar() },
                        enabled = !guardando,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TerracotaAgregar,
                            contentColor = Color.White,
                            disabledContainerColor = BordeAgregar,
                            disabledContentColor = TextoSuaveAgregar
                        )
                    ) {
                        Text(
                            if (esEdicion) "Guardar cambios" else "Guardar medicamento",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Button(
                        onClick = onVolver,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TerracotaClaroAgregar,
                            contentColor = TerracotaAgregar
                        )
                    ) {
                        Text("Cancelar")
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Text(
                if (esEdicion) "Editar medicamento" else "Nuevo medicamento",
                color = TextoAgregar,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Completa los datos de tu tratamiento",
                color = TextoSuaveAgregar,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(18.dp))

            if (!esEdicion) {
                SeccionAgregar("¿Para qué es tu medicina?") {
                    PlantillasEnfermedad.todas.forEach { plantilla ->
                        OpcionEstiloAviso(
                            titulo = plantilla.titulo,
                            detalle = "",
                            seleccionada = plantillaElegida == plantilla.clave,
                            alElegir = { aplicarPlantilla(plantilla) }
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    val elegida = PlantillasEnfermedad.todas
                        .firstOrNull { it.clave == plantillaElegida }
                    if (elegida != null && elegida.consejo.isNotBlank()) {
                        Text(
                            elegida.consejo,
                            color = TextoAgregar,
                            fontSize = 18.sp
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            SeccionAgregar("Medicamento") {
                val nombreVacio = intentoGuardar && nombre.isBlank()
                val nombreSinLetras = nombre.isNotBlank() && nombre.none { it.isLetter() }

                OutlinedTextField(
                    value = nombre,
                    onValueChange = { if (it.length <= LimiteNombre) nombre = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = nombreVacio || nombreSinLetras,
                    label = { Text("Nombre del medicamento") },
                    placeholder = { Text("Ej. Paracetamol") },
                    supportingText = {
                        Text(
                            when {
                                nombreVacio -> "Escribe el nombre del medicamento."
                                nombreSinLetras -> "El nombre debe tener al menos una letra."
                                else -> "${nombre.length}/$LimiteNombre"
                            }
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = coloresCampoAgregar()
                )

                Spacer(Modifier.height(12.dp))

                Box {
                    CampoSelectorAgregar(
                        valor = presentacion,
                        etiqueta = "Presentación",
                        alTocar = { mostrarMenuPresentacion = true }
                    )
                    DropdownMenu(
                        expanded = mostrarMenuPresentacion,
                        onDismissRequest = { mostrarMenuPresentacion = false }
                    ) {
                        presentaciones.forEach { opcion ->
                            DropdownMenuItem(
                                text = { Text(opcion) },
                                onClick = {
                                    presentacion = opcion
                                    mostrarMenuPresentacion = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                ControlCantidadAgregar(
                    titulo = "Cantidad disponible",
                    detalle = "Unidades que tienes en total (máx. $MaxDisponible)",
                    valor = cantidadDisponible.toString(),
                    unidad = unidad,
                    puedeRestar = cantidadDisponible > 0,
                    puedeSumar = cantidadDisponible < MaxDisponible,
                    alRestar = {
                        val paso = if (sumarDeDiez) 10 else 1
                        cantidadDisponible = (cantidadDisponible - paso).coerceAtLeast(0)
                    },
                    alSumar = {
                        val paso = if (sumarDeDiez) 10 else 1
                        cantidadDisponible = (cantidadDisponible + paso).coerceAtMost(MaxDisponible)
                    },
                    mostrarX10 = true,
                    x10Activo = sumarDeDiez,
                    alCambiarX10 = { sumarDeDiez = !sumarDeDiez }
                )

                Spacer(Modifier.height(12.dp))
                ControlCantidadAgregar(
                    titulo = "Cantidad por toma",
                    detalle = "Unidades que tomarás cada vez (máx. ${MaxPorToma.mostrarCantidad()})",
                    valor = cantidadPorToma.mostrarCantidad(),
                    unidad = unidad,
                    puedeRestar = cantidadPorToma > 0.5,
                    puedeSumar = cantidadPorToma < MaxPorToma,
                    alRestar = {
                        if (cantidadPorToma > 0.5) cantidadPorToma -= 0.5
                    },
                    alSumar = { if (cantidadPorToma < MaxPorToma) cantidadPorToma += 0.5 }
                )
            }

            Spacer(Modifier.height(16.dp))

            SeccionAgregar("¿Cómo quieres que te avise?") {
                OpcionEstiloAviso(
                    titulo = "Voz de Pasti",
                    detalle = "Pasti dice el nombre de tu medicina",
                    seleccionada = estiloAviso == "VOZ",
                    alElegir = { estiloAviso = "VOZ" }
                )
                Spacer(Modifier.height(10.dp))
                OpcionEstiloAviso(
                    titulo = "Alarma",
                    detalle = "Suena como una alarma",
                    seleccionada = estiloAviso == "ALARMA",
                    alElegir = { estiloAviso = "ALARMA" }
                )
                Spacer(Modifier.height(10.dp))
                OpcionEstiloAviso(
                    titulo = "Solo vibración",
                    detalle = "Vibra, sin sonido",
                    seleccionada = estiloAviso == "VIBRACION",
                    alElegir = { estiloAviso = "VIBRACION" }
                )

                Spacer(Modifier.height(14.dp))
                Text(
                    "Si pospongo, avisar de nuevo en:",
                    color = TextoAgregar,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 10, 15).forEach { minutos ->
                        val elegido = minutosPosponer == minutos
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .background(
                                    if (elegido) TerracotaAgregar else Color.White,
                                    RoundedCornerShape(14.dp)
                                )
                                .border(
                                    1.dp,
                                    if (elegido) TerracotaAgregar else BordeAgregar,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { minutosPosponer = minutos },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$minutos min",
                                color = if (elegido) Color.White else TerracotaAgregar,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            SeccionAgregar("Días y horario") {
                if (!frecuenciaPorIntervalo) {
                    Text("Días de la semana", color = TextoAgregar, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DiasLetraAgregar.forEachIndexed { indice, letra ->
                            val seleccionado = indice in diasSeleccionados
                            val forma = RoundedCornerShape(
                                topStart = 11.dp,
                                topEnd = 11.dp,
                                bottomStart = 11.dp,
                                bottomEnd = 4.dp
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .background(
                                        if (seleccionado) TerracotaAgregar else Color.White,
                                        forma
                                    )
                                    .border(
                                        1.dp,
                                        if (seleccionado) TerracotaAgregar else BordeAgregar,
                                        forma
                                    )
                                    .clickable {
                                        if (seleccionado) diasSeleccionados.remove(indice)
                                        else diasSeleccionados.add(indice)
                                        todosLosDias = diasSeleccionados.size == 7
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    letra,
                                    color = if (seleccionado) Color.White else TerracotaAgregar,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                todosLosDias = !todosLosDias
                                diasSeleccionados.clear()
                                if (todosLosDias) diasSeleccionados.addAll(0..6)
                            }
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = todosLosDias,
                            onCheckedChange = { checked ->
                                todosLosDias = checked
                                diasSeleccionados.clear()
                                if (checked) diasSeleccionados.addAll(0..6)
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = TerracotaAgregar,
                                uncheckedColor = TextoSuaveAgregar,
                                checkmarkColor = Color.White
                            )
                        )
                        Text("Todos los días", color = TextoAgregar)
                    }

                    Spacer(Modifier.height(10.dp))
                }

                Box {
                    CampoSelectorAgregar(
                        valor = frecuencia,
                        etiqueta = "Frecuencia",
                        alTocar = { mostrarMenuFrecuencia = true }
                    )
                    DropdownMenu(
                        expanded = mostrarMenuFrecuencia,
                        onDismissRequest = { mostrarMenuFrecuencia = false }
                    ) {
                        frecuencias.forEach { opcion ->
                            DropdownMenuItem(
                                text = { Text(opcion) },
                                onClick = {
                                    frecuencia = opcion
                                    mostrarMenuFrecuencia = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                repeat(numeroHorarios) { indice ->
                    val horario = horarios[indice]

                    val horaFuera = horario.hora.isNotEmpty() &&
                            (horario.hora.toIntOrNull() !in 1..12)
                    val minutoFuera = horario.minuto.isNotEmpty() &&
                            (horario.minuto.toIntOrNull() !in 0..59)
                    val horaFaltante = intentoGuardar && horario.hora.isEmpty()
                    val errorOrden = errorOrdenHorario(indice)
                    val pasado = horarioPasadoHoy(horario)
                    val otroError = errorOrden != null || pasado

                    val mensajeHorario = when {
                        horaFuera -> "La hora debe estar entre 1 y 12."
                        minutoFuera -> "Los minutos deben estar entre 0 y 59."
                        horaFaltante -> "Escribe la hora."
                        errorOrden != null -> errorOrden
                        pasado -> "Esa hora ya pasó hoy. Elige una más tarde o cambia la fecha de inicio."
                        else -> null
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            if (numeroHorarios == 1) "HORARIO" else "HORA ${indice + 1}",
                            modifier = Modifier.width(78.dp),
                            color = TextoAgregar,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        CampoNumeroAgregar(
                            valor = horario.hora,
                            pista = "HH",
                            error = horaFuera || horaFaltante || otroError
                        ) {
                            horarios[indice] = horario.copy(hora = it)
                        }

                        Text(":", color = TerracotaAgregar)

                        CampoNumeroAgregar(
                            valor = horario.minuto,
                            pista = "MM",
                            error = minutoFuera || otroError
                        ) {
                            horarios[indice] = horario.copy(minuto = it)
                        }

                        SelectorPeriodoAgregar(horario.periodo) {
                            horarios[indice] = horario.copy(periodo = it)
                        }
                    }

                    if (mensajeHorario != null) {
                        Text(
                            mensajeHorario,
                            modifier = Modifier.padding(start = 83.dp, top = 3.dp),
                            color = ErrorAgregar,
                            fontSize = 12.sp
                        )
                    }

                    if (indice < numeroHorarios - 1) Spacer(Modifier.height(10.dp))
                }

                Spacer(Modifier.height(16.dp))

                FilaFechaAgregar(
                    etiqueta = "INICIO",
                    fecha = fechaInicio,
                    hoy = hoy,
                    otraFecha = fechaFinal,
                    esFechaFinal = false,
                    alCambiar = { fechaInicio = it },
                    alAbrirCalendario = {
                        abrirCalendario(fechaInicio) { fechaInicio = it }
                    }
                )

                Spacer(Modifier.height(10.dp))

                FilaFechaAgregar(
                    etiqueta = "FINAL",
                    fecha = fechaFinal,
                    hoy = hoy,
                    otraFecha = fechaInicio,
                    esFechaFinal = true,
                    alCambiar = { fechaFinal = it },
                    alAbrirCalendario = {
                        abrirCalendario(fechaFinal) { fechaFinal = it }
                    }
                )

                val fechasValidasParaCalculo =
                    fechaInicio.convertir() != null &&
                            fechaFinal.convertir() != null &&
                            !fechaInicio.convertir()!!.isBefore(hoy) &&
                            !fechaFinal.convertir()!!.isBefore(hoy) &&
                            !fechaFinal.convertir()!!.isBefore(fechaInicio.convertir()!!)

                Spacer(Modifier.height(12.dp))

                when {
                    !fechasValidasParaCalculo -> {
                        Text(
                            "Completa fechas válidas para calcular las unidades necesarias.",
                            color = TextoSuaveAgregar,
                            fontSize = 13.sp
                        )
                    }

                    diasDeToma().isEmpty() -> {
                        Text(
                            "Selecciona los días de toma para calcular las unidades necesarias.",
                            color = TextoSuaveAgregar,
                            fontSize = 13.sp
                        )
                    }

                    diasConToma == 0 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(FondoErrorAgregar, RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                "Sin tomas en estas fechas",
                                color = ErrorAgregar,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "Ninguno de los días que elegiste cae entre la fecha de inicio y la final.",
                                color = TextoAgregar,
                                fontSize = 13.sp
                            )
                        }
                    }

                    dosisNecesarias != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (cantidadInsuficiente) FondoErrorAgregar else FondoVerdeAgregar,
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Text(
                                if (cantidadInsuficiente) "Cantidad insuficiente" else "Cantidad suficiente",
                                color = if (cantidadInsuficiente) ErrorAgregar else VerdeAgregar,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                if (cantidadInsuficiente) {
                                    "Necesitas $dosisNecesarias $unidad y tienes $cantidadDisponible."
                                } else {
                                    "Necesitas $dosisNecesarias $unidad. Te quedarían ${cantidadDisponible - dosisNecesarias}."
                                },
                                color = TextoAgregar,
                                fontSize = 13.sp
                            )
                        }

                        if (frecuenciaPorIntervalo) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "El intervalo comienza a la hora indicada y se repite " +
                                        "automáticamente todos los días. No depende de los días de la semana.",
                                color = TextoSuaveAgregar,
                                fontSize = 12.sp
                            )
                        } else if (frecuencia == "Según indicación médica") {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Frecuencia guardada de una versión anterior. Se conservará al editar, " +
                                        "pero ya no está disponible para medicamentos nuevos.",
                                color = TextoSuaveAgregar,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                if (intentoGuardar) {
                    val inicio = fechaInicio.convertir()
                    val final = fechaFinal.convertir()
                    val hayErrorOrden = (1 until numeroHorarios).any { errorOrdenHorario(it) != null }

                    val mensaje = when {
                        nombre.isBlank() ->
                            "Escribe el nombre del medicamento."
                        nombre.none { it.isLetter() } ->
                            "El nombre debe tener al menos una letra."
                        !fechaCompletaYValida(fechaInicio) ->
                            "Completa una fecha de inicio válida."
                        !fechaCompletaYValida(fechaFinal) ->
                            "Completa una fecha final válida."
                        inicio != null && inicio.isBefore(hoy) ->
                            "La fecha de inicio no puede ser anterior a hoy."
                        final != null && final.isBefore(hoy) ->
                            "La fecha final no puede ser anterior a hoy."
                        inicio != null && final != null && final.isBefore(inicio) ->
                            "La fecha final no puede ser anterior a la inicial."
                        diasDeToma().isEmpty() ->
                            "Selecciona uno o más días de la semana."
                        diasConToma == 0 ->
                            "Ninguno de los días que elegiste cae entre la fecha de inicio y la final."
                        !horarios.take(numeroHorarios).all { horarioValido(it) } ->
                            "Revisa las horas y los minutos."
                        hayErrorOrden ->
                            "Las horas deben ir en orden y no pueden repetirse."
                        horarios.take(numeroHorarios).any { horarioPasadoHoy(it) } ->
                            "Una de las horas de hoy ya pasó. Elige una más tarde o cambia la fecha de inicio."
                        cantidadInsuficiente ->
                            "No hay suficientes unidades para este tratamiento."
                        medicamentoDuplicado() ->
                            "Ya tienes este medicamento guardado con el mismo horario."
                        else -> null
                    }

                    if (mensaje != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(mensaje, color = ErrorAgregar, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

private fun fechaCompletaYValida(fecha: FechaAgregar): Boolean =
    fecha.dia.length in 1..2 &&
            fecha.mes.length in 1..2 &&
            fecha.anio.length == 4 &&
            fecha.convertir() != null

@Composable
private fun CampoSelectorAgregar(
    valor: String,
    etiqueta: String,
    alTocar: () -> Unit
) {
    Box {
        OutlinedTextField(
            value = valor,
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            readOnly = true,
            singleLine = true,
            label = { Text(etiqueta) },
            trailingIcon = { Text("⌄", color = TerracotaAgregar, fontSize = 20.sp) },
            shape = RoundedCornerShape(14.dp),
            colors = coloresCampoAgregar()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClick = alTocar)
        )
    }
}

@Composable
private fun SeccionAgregar(
    titulo: String,
    contenido: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CremaAgregar, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Text(titulo, color = TerracotaAgregar, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(13.dp))
        contenido()
    }
}

@Composable
private fun ControlCantidadAgregar(
    titulo: String,
    detalle: String,
    valor: String,
    unidad: String,
    puedeRestar: Boolean,
    puedeSumar: Boolean,
    alRestar: () -> Unit,
    alSumar: () -> Unit,
    mostrarX10: Boolean = false,
    x10Activo: Boolean = false,
    alCambiarX10: () -> Unit = {}
) {
    Column {
        Text(titulo, color = TextoAgregar, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Text(detalle, color = TextoSuaveAgregar, fontSize = 12.sp)
        Spacer(Modifier.height(7.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerracotaClaroAgregar, RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(unidad, color = TextoAgregar, fontSize = 13.sp)
                if (mostrarX10) {
                    Text(
                        "x10",
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .background(
                                if (x10Activo) TerracotaAgregar else Color.White,
                                RoundedCornerShape(8.dp)
                            )
                            .border(
                                1.dp,
                                if (x10Activo) TerracotaAgregar else BordeAgregar,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable(onClick = alCambiarX10)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        color = if (x10Activo) Color.White else TerracotaAgregar,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                BotonCantidadAgregar("−", puedeRestar, alRestar)
                Text(
                    valor,
                    modifier = Modifier.padding(horizontal = 8.dp),
                    color = TerracotaAgregar,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                BotonCantidadAgregar("+", puedeSumar, alSumar)
            }
        }
    }
}

@Composable
private fun BotonCantidadAgregar(
    texto: String,
    habilitado: Boolean,
    alTocar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = alTocar,
        enabled = habilitado,
        modifier = modifier.width(44.dp).height(38.dp),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(11.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = TerracotaAgregar,
            contentColor = Color.White,
            disabledContainerColor = BordeAgregar,
            disabledContentColor = TextoSuaveAgregar
        )
    ) {
        Text(texto, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SelectorPeriodoAgregar(
    seleccionado: String,
    alCambiar: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .background(TerracotaClaroAgregar, RoundedCornerShape(10.dp))
            .padding(2.dp)
    ) {
        listOf("AM", "PM").forEach { periodo ->
            val activo = seleccionado == periodo
            Text(
                periodo,
                modifier = Modifier
                    .background(
                        if (activo) TerracotaAgregar else TerracotaClaroAgregar,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable { alCambiar(periodo) }
                    .padding(horizontal = 7.dp, vertical = 10.dp),
                color = if (activo) Color.White else TerracotaAgregar,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun FilaFechaAgregar(
    etiqueta: String,
    fecha: FechaAgregar,
    hoy: LocalDate,
    otraFecha: FechaAgregar,
    esFechaFinal: Boolean,
    alCambiar: (FechaAgregar) -> Unit,
    alAbrirCalendario: () -> Unit
) {
    val fechaReal = fecha.convertir()
    val otraFechaReal = otraFecha.convertir()

    val errorOrden = esFechaFinal &&
            fechaReal != null &&
            otraFechaReal != null &&
            fechaReal.isBefore(otraFechaReal)

    val errorPasado = fechaReal != null && fechaReal.isBefore(hoy)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            etiqueta,
            modifier = Modifier.width(52.dp),
            color = TextoAgregar,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )

        CampoFechaAgregar(fecha.dia, "DD", 42.dp, 2) {
            alCambiar(fecha.copy(dia = it))
        }
        Text("/", color = TerracotaAgregar)
        CampoFechaAgregar(fecha.mes, "MM", 42.dp, 2) {
            alCambiar(fecha.copy(mes = it))
        }
        Text("/", color = TerracotaAgregar)
        CampoFechaAgregar(fecha.anio, "AAAA", 58.dp, 4) {
            alCambiar(fecha.copy(anio = it))
        }

        Button(
            onClick = alAbrirCalendario,
            modifier = Modifier.width(38.dp).height(42.dp),
            contentPadding = PaddingValues(0.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TerracotaClaroAgregar,
                contentColor = TerracotaAgregar
            )
        ) {
            Text("▦", fontSize = 19.sp)
        }
    }

    val mensaje = when {
        errorOrden -> "La fecha final no puede ser anterior a la inicial."
        errorPasado -> "La fecha no puede ser anterior a hoy."
        else -> null
    }

    if (mensaje != null) {
        Text(
            mensaje,
            modifier = Modifier.padding(start = 56.dp, top = 3.dp),
            color = ErrorAgregar,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun CampoFechaAgregar(
    valor: String,
    pista: String,
    ancho: Dp,
    maxDigitos: Int,
    alCambiar: (String) -> Unit
) {
    val numero = valor.toIntOrNull()

    val error = when (pista) {
        "DD" -> valor.isNotEmpty() &&
                (numero == null || numero !in 1..31)
        "MM" -> valor.isNotEmpty() &&
                (numero == null || numero !in 1..12)
        "AAAA" -> valor.isNotEmpty() &&
                (valor.length != 4 || numero == null || numero !in 1900..2099)
        else -> false
    }

    BasicTextField(
        value = valor,
        onValueChange = {
            alCambiar(it.filter(Char::isDigit).take(maxDigitos))
        },
        modifier = Modifier
            .width(ancho)
            .height(42.dp)
            .background(
                if (error) FondoErrorAgregar else CremaAgregar,
                RoundedCornerShape(9.dp)
            )
            .border(
                1.dp,
                if (error) ErrorAgregar else BordeAgregar,
                RoundedCornerShape(9.dp)
            )
            .padding(horizontal = 1.dp),
        singleLine = true,
        textStyle = TextStyle(
            color = if (error) ErrorAgregar else TextoAgregar,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        cursorBrush = SolidColor(TerracotaAgregar),
        decorationBox = { contenido ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (valor.isEmpty()) {
                    Text(pista, color = TextoSuaveAgregar, fontSize = 13.sp)
                }
                contenido()
            }
        }
    )
}

@Composable
private fun CampoNumeroAgregar(
    valor: String,
    pista: String,
    error: Boolean,
    alCambiar: (String) -> Unit
) {
    BasicTextField(
        value = valor,
        onValueChange = { entrada ->
            alCambiar(entrada.filter(Char::isDigit).take(2))
        },
        modifier = Modifier
            .width(38.dp)
            .height(42.dp)
            .background(
                if (error) FondoErrorAgregar else CremaAgregar,
                RoundedCornerShape(9.dp)
            )
            .border(
                1.dp,
                if (error) ErrorAgregar else BordeAgregar,
                RoundedCornerShape(9.dp)
            )
            .padding(horizontal = 1.dp),
        singleLine = true,
        textStyle = TextStyle(
            color = if (error) ErrorAgregar else TextoAgregar,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        cursorBrush = SolidColor(TerracotaAgregar),
        decorationBox = { contenido ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (valor.isEmpty()) {
                    Text(pista, color = TextoSuaveAgregar, fontSize = 13.sp)
                }
                contenido()
            }
        }
    )
}

@Composable
private fun coloresCampoAgregar() =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = TerracotaAgregar,
        unfocusedBorderColor = BordeAgregar,
        errorBorderColor = ErrorAgregar,
        focusedLabelColor = TerracotaAgregar,
        unfocusedLabelColor = TextoSuaveAgregar,
        errorLabelColor = ErrorAgregar,
        focusedTextColor = TextoAgregar,
        unfocusedTextColor = TextoAgregar,
        errorTextColor = TextoAgregar,
        cursorColor = TerracotaAgregar,
        errorCursorColor = ErrorAgregar,
        focusedContainerColor = CremaAgregar,
        unfocusedContainerColor = CremaAgregar,
        errorContainerColor = CremaAgregar,
        focusedSupportingTextColor = TextoSuaveAgregar,
        unfocusedSupportingTextColor = TextoSuaveAgregar,
        errorSupportingTextColor = ErrorAgregar
    )

private fun Double.mostrarCantidad(): String =
    if (this % 1.0 == 0.0) toInt().toString() else toString()

@Composable
private fun OpcionEstiloAviso(
    titulo: String,
    detalle: String,
    seleccionada: Boolean,
    alElegir: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (seleccionada) TerracotaClaroAgregar else CremaAgregar,
                RoundedCornerShape(16.dp)
            )
            .border(
                width = if (seleccionada) 2.dp else 1.dp,
                color = if (seleccionada) TerracotaAgregar else BordeAgregar,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { alElegir() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, color = TextoAgregar, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            if (detalle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(detalle, color = TextoSuaveAgregar, fontSize = 15.sp)
            }
        }
        if (seleccionada) {
            Text("✓", color = TerracotaAgregar, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }
}