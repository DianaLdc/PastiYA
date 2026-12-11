package com.example.pastiya.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.example.pastiya.data.EstadoTratamiento
import com.example.pastiya.data.Medicamento
import com.example.pastiya.data.MedicamentoDao
import com.example.pastiya.data.Tomas
import com.example.pastiya.R
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
import com.example.pastiya.alarma.AlarmaScheduler
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
private val FondoMedicinas = Color(0xFFFAF4F4)
private val FondoTarjetaMedicinas = Color(0xFFFFFCFA)
private val BordeTarjetaMedicinas = Color(0xFFE4D7CF)
private val FondoHorarioMedicinas = Color(0xFFF1E9E3)
private val TextoNombreTarjetaMedicinas = Color(0xFF3F322E)
private val TextoHorarioMedicinas = Color(0xFF8B5145)
private val FondoIconoTarjetaMedicinas = Color(0xFFEFE4DE)
private val TextoIconoTarjetaMedicinas = Color(0xFFA45E4B)
private val TextoInfoTarjetaMedicinas = Color(0xFF706663)
private val TerracotaMedicinas = Color(0xFFB85F4B)
private val TextoMedicinas = Color(0xFF453A38)
private val TextoSecundarioMedicinas = Color(0xFF746663)
private val IndicadorMedicinas = Color(0xFFF5E4E0)
private val BordeDiasMedicinas = Color(0xFFE9D8D2)

@Composable
fun PantallaMedicinas(
    dao: MedicamentoDao,
    onIrAHoy: () -> Unit,
    onIrAHistorial: () -> Unit,
    onIrAPasti: () -> Unit
) {
    var mostrarFormulario by remember { mutableStateOf(false) }

    var medicamentoSeleccionado by remember {
        mutableStateOf<Medicamento?>(null)
    }

    val scope = rememberCoroutineScope()

    val context = LocalContext.current

    var medicamentoEditando by remember {
        mutableStateOf<Medicamento?>(null)
    }

    val medicamentos by dao.listar().collectAsState(initial = emptyList())
    val registrosTomas by dao.listarRegistros().collectAsState(initial = emptyList())
    var mostrarTerminadas by remember { mutableStateOf(false) }
    val ahora = LocalDateTime.now()
    val estadoTerminadoPorId = remember(medicamentos, registrosTomas, ahora) {
        EstadoTratamiento.clasificar(medicamentos, registrosTomas, ahora)
    }
    val medicamentosDelFiltro = medicamentos.filter { medicamento ->
        estadoTerminadoPorId[medicamento.id] == mostrarTerminadas
    }

    // En tratamiento: orden estable por la primera hora escrita en el horario.
    // Terminadas: las que finalizaron más recientemente aparecen primero.
    val medicamentosOrdenados = if (mostrarTerminadas) {
        medicamentosDelFiltro.sortedWith(
            compareBy<Medicamento> {
                Tomas.parsearFecha(it.fechaFinal) ?: LocalDate.MIN
            }.reversed().thenBy { it.nombre.lowercase() }
        )
    } else {
        medicamentosDelFiltro.sortedWith(
            compareBy<Medicamento> { primeraHoraProgramada(it) }
                .thenBy { it.nombre.lowercase() }
        )
    }

    // Botón atrás: cierra primero lo más interno (formulario, edición o detalle)
    BackHandler(
        enabled = mostrarFormulario ||
                medicamentoEditando != null ||
                medicamentoSeleccionado != null
    ) {
        when {
            mostrarFormulario -> mostrarFormulario = false
            medicamentoEditando != null -> medicamentoEditando = null
            else -> medicamentoSeleccionado = null
        }
    }

    when {
        mostrarFormulario -> {
            PantallaAgregarMedicamento(
                onVolver = {
                    mostrarFormulario = false
                },
                medicamentosExistentes = medicamentos.map {
                    it.nombre to it.horario
                },
                onGuardar = {
                        nombre,
                        presentacion,
                        dosis,
                        unidad,
                        fechaInicio,
                        fechaFinal,
                        cantidad,
                        frecuencia,
                        horario,
                        diasSemana,
                        estiloAviso,
                        minutosPosponer ->

                    val medicamento = Medicamento(
                        nombre = nombre,
                        presentacion = presentacion,
                        dosis = dosis,
                        unidad = unidad,
                        fechaInicio = fechaInicio,
                        fechaFinal = fechaFinal,
                        cantidadDisponible = cantidad,
                        frecuencia = frecuencia,
                        horario = horario,
                        diasSemana = diasSemana.joinToString(","),
                        estiloAviso = estiloAviso,
                        minutosPosponer = minutosPosponer
                    )

                    scope.launch {
                        dao.insertar(medicamento)
                        mostrarFormulario = false
                    }
                }
            )
        }

        medicamentoEditando != null -> {
            val original = medicamentoEditando!!

            PantallaAgregarMedicamento(
                onVolver = {
                    medicamentoEditando = null
                },
                // Se excluye la propia medicina para que no la marque como duplicada
                medicamentosExistentes = medicamentos
                    .filter { it.id != original.id }
                    .map { it.nombre to it.horario },
                medicamentoInicial = original,
                onGuardar = {
                        nombre,
                        presentacion,
                        dosis,
                        unidad,
                        fechaInicio,
                        fechaFinal,
                        cantidad,
                        frecuencia,
                        horario,
                        diasSemana,          // <- coma que faltaba
                        estiloAviso,
                        minutosPosponer ->

                    val actualizado = original.copy(
                        nombre = nombre,
                        presentacion = presentacion,
                        dosis = dosis,
                        unidad = unidad,
                        fechaInicio = fechaInicio,
                        fechaFinal = fechaFinal,
                        cantidadDisponible = cantidad,
                        frecuencia = frecuencia,
                        horario = horario,
                        diasSemana = diasSemana.joinToString(","),   // <- coma nueva
                        estiloAviso = estiloAviso,
                        minutosPosponer = minutosPosponer
                    )

                    scope.launch {
                        // 1. Cancela las alarmas con los datos viejos
                        AlarmaScheduler.cancelarDeMedicamento(context, original)

                        // 2. Guarda los cambios
                        dao.actualizar(actualizado)

                        // 3. Borra las tomas pendientes viejas de hoy en adelante
                        dao.eliminarRegistrosPendientesDesde(
                            original.id,
                            LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                        )

                        // 4. Vuelve al detalle, ya con los datos nuevos
                        medicamentoEditando = null
                        medicamentoSeleccionado = actualizado
                    }
                }
            )
        }
        medicamentoSeleccionado != null -> {
            PantallaDetalleMedicamento(
                medicamento = medicamentoSeleccionado!!,
                onVolver = {
                    medicamentoSeleccionado = null
                },
                onEditar = {
                    medicamentoEditando = medicamentoSeleccionado
                },
                onEliminar = {
                    val medicamentoAEliminar = medicamentoSeleccionado
                    if (medicamentoAEliminar != null) {
                        scope.launch {
                            try {
                                // Primero cancelar las alarmas ligadas a la medicina.
                                AlarmaScheduler.cancelarDeMedicamento(
                                    context,
                                    medicamentoAEliminar
                                )
                                // Quitar solo pendientes; conservar tomas del historial.
                                dao.eliminarRegistrosPendientesDeMedicamento(
                                    medicamentoAEliminar.id
                                )
                                dao.eliminarPorId(medicamentoAEliminar.id)
                                medicamentoSeleccionado = null
                            } catch (_: Exception) {
                                Toast.makeText(
                                    context,
                                    "No se pudo eliminar el medicamento. Inténtalo de nuevo.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                }
            )
        }

        else -> {
            Scaffold(
                containerColor = FondoMedicinas,
                bottomBar = {
                    BarraInferior(
                        seleccionada = "Medicinas",
                        onIrAHoy = onIrAHoy,
                        onIrAMedicinas = {},
                        onIrAHistorial = onIrAHistorial,
                        onIrAPasti = onIrAPasti
                    )
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = {
                            mostrarFormulario = true
                        },
                        containerColor = TerracotaMedicinas,
                        contentColor = Color.White
                    ) {
                        Text("+", fontSize = 30.sp)
                    }
                }
            ) { innerPadding ->

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(FondoMedicinas)
                        .padding(innerPadding)
                        .padding(top = 24.dp)
                ) {

                    if (medicamentos.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FiltroMedicinas(
                                texto = "En tratamiento",
                                seleccionado = !mostrarTerminadas,
                                modifier = Modifier.widthIn(min = 130.dp),
                                onClick = { mostrarTerminadas = false }
                            )
                            FiltroMedicinas(
                                texto = "Terminadas",
                                seleccionado = mostrarTerminadas,
                                modifier = Modifier.widthIn(min = 130.dp),
                                onClick = { mostrarTerminadas = true }
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (medicamentos.isEmpty()) {

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "♡",
                                    fontSize = 48.sp,
                                    color = TerracotaMedicinas
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = "Aún no tienes medicinas",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextoMedicinas
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "Pulsa el botón + para agregar tu primera medicina.",
                                    fontSize = 16.sp,
                                    color = TextoSecundarioMedicinas
                                )
                            }
                        }

                    } else if (medicamentosOrdenados.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (mostrarTerminadas) {
                                    "Aún no tienes tratamientos terminados."
                                } else {
                                    "No tienes medicinas en tratamiento."
                                },
                                fontSize = 18.sp,
                                color = TextoSecundarioMedicinas
                            )
                        }
                    } else {
                        Text(
                            text = if (mostrarTerminadas) {
                                "Tratamientos terminados (${medicamentosOrdenados.size})"
                            } else {
                                "En tratamiento (${medicamentosOrdenados.size})"
                            },
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoMedicinas,
                            modifier = Modifier.padding(
                                horizontal = 20.dp,
                                vertical = 8.dp
                            )
                        )

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 20.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(medicamentosOrdenados) { medicamento ->

                                TarjetaMedicamento(
                                    medicamento = medicamento,
                                    onClick = {
                                        medicamentoSeleccionado = medicamento
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FiltroMedicinas(
    texto: String,
    seleccionado: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val forma = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .background(
                color = if (seleccionado) TerracotaMedicinas else Color.White,
                shape = forma
            )
            .border(
                width = 1.dp,
                color = if (seleccionado) TerracotaMedicinas else BordeDiasMedicinas,
                shape = forma
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = texto,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (seleccionado) Color.White else TextoSecundarioMedicinas
        )
    }
}

// TARJETA RESUMIDA

@Composable
private fun TarjetaMedicamento(
    medicamento: Medicamento,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BordeTarjetaMedicinas, RoundedCornerShape(20.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = FondoTarjetaMedicinas
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(FondoIconoTarjetaMedicinas, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✚",
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoIconoTarjetaMedicinas
                    )
                }

                Spacer(modifier = Modifier.size(14.dp))

                Column {
                    Text(
                        text = medicamento.nombre,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoNombreTarjetaMedicinas
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${medicamento.dosis} ${medicamento.unidad} · ${medicamento.presentacion}",
                        fontSize = 14.sp,
                        color = TextoInfoTarjetaMedicinas
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = medicamento.frecuencia,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextoInfoTarjetaMedicinas
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FondoHorarioMedicinas, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = medicamento.horario,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextoHorarioMedicinas
                )
            }
        }
    }
}

// PANTALLA DE DETALLES

@Composable
private fun PantallaDetalleMedicamento(
    medicamento: Medicamento,
    onVolver: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    var mostrarConfirmacionEliminar by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = FondoMedicinas
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(FondoMedicinas)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Espacio inicial para que el contenido no quede debajo de
                // los iconos flotantes; al desplazarse, pasará detrás de ellos.
                Spacer(modifier = Modifier.height(64.dp))

                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .background(
                            IndicadorMedicinas,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✚",
                        fontSize = 36.sp,
                        color = TerracotaMedicinas
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = medicamento.nombre,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = TerracotaMedicinas
                )

                Text(
                    text = medicamento.presentacion,
                    fontSize = 17.sp,
                    color = TextoSecundarioMedicinas
                )

                Spacer(modifier = Modifier.height(24.dp))

                SeccionDetalle(
                    titulo = "Dosis y cantidad"
                ) {
                    FilaDetalle(
                        titulo = "Dosis por toma",
                        valor = "${medicamento.dosis} ${medicamento.unidad}"
                    )

                    FilaDetalle(
                        titulo = "Cantidad disponible",
                        valor = "${medicamento.cantidadDisponible} ${medicamento.unidad}"
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                SeccionDetalle(
                    titulo = "Horario del tratamiento"
                ) {
                    FilaDetalle(
                        titulo = "Frecuencia",
                        valor = medicamento.frecuencia
                    )

                    FilaDetalle(
                        titulo = "Hora de toma",
                        valor = medicamento.horario
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    DiasSemanaMedicamento(
                        diasSemana = medicamento.diasSemana
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                SeccionDetalle(
                    titulo = "Duración del tratamiento"
                ) {
                    FilaDetalle(
                        titulo = "Fecha de inicio",
                        valor = medicamento.fechaInicio
                    )

                    FilaDetalle(
                        titulo = "Fecha de finalización",
                        valor = medicamento.fechaFinal
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Acciones fijas: permanecen encima del detalle al hacer scroll.
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onVolver,
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(5.dp, CircleShape)
                        .clip(CircleShape)
                        .background(IndicadorMedicinas)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_salir_medicinas),
                        contentDescription = "Volver a mis medicinas",
                        modifier = Modifier.size(24.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onEditar,
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(5.dp, CircleShape)
                            .clip(CircleShape)
                            .background(IndicadorMedicinas)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_editar_contacto),
                            contentDescription = "Editar medicina",
                            modifier = Modifier.size(23.dp)
                        )
                    }

                    IconButton(
                        onClick = { mostrarConfirmacionEliminar = true },
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(5.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color(0xFFF9E8E6))
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_eliminar_medicamento),
                            contentDescription = "Eliminar medicamento",
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }
        }
    }

    if (mostrarConfirmacionEliminar) {
        AlertDialog(
            onDismissRequest = { mostrarConfirmacionEliminar = false },
            title = { Text("¿Eliminar ${medicamento.nombre}?") },
            text = {
                Text(
                    "Se cancelarán sus alarmas y se quitarán las tomas pendientes. " +
                            "Las tomas ya registradas se conservarán en el historial."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarConfirmacionEliminar = false
                        onEliminar()
                    }
                ) {
                    Text("Eliminar", color = Color(0xFFB04444))
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarConfirmacionEliminar = false }) {
                    Text("Cancelar", color = TerracotaMedicinas)
                }
            },
            containerColor = Color.White,
            titleContentColor = TextoMedicinas,
            textContentColor = TextoSecundarioMedicinas
        )
    }
}

// DÍAS DE LA SEMANA

@Composable
private fun DiasSemanaMedicamento(
    diasSemana: String
) {
    val dias = listOf(
        "Lunes" to "L",
        "Martes" to "M",
        "Miércoles" to "M",
        "Jueves" to "J",
        "Viernes" to "V",
        "Sábado" to "S",
        "Domingo" to "D"
    )

    val seleccionados = diasSemana
        .split(",")
        .map { it.trim() }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {

        Text(
            text = "Días de toma",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextoMedicinas
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            dias.forEach { (nombre, letra) ->

                val activo = seleccionados.any {
                    it.equals(nombre, ignoreCase = true)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            color = if (activo) {
                                TerracotaMedicinas
                            } else {
                                Color(0xFFFFFBF7)
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (activo) {
                                TerracotaMedicinas
                            } else {
                                BordeDiasMedicinas
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(vertical = 11.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = letra,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (activo) {
                            Color.White
                        } else {
                            TextoSecundarioMedicinas
                        }
                    )
                }
            }
        }

    }
}

// TARJETA DE CADA SECCIÓN

@Composable
private fun SeccionDetalle(
    titulo: String,
    contenido: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Text(
                text = titulo,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = TerracotaMedicinas
            )

            Spacer(modifier = Modifier.height(12.dp))

            contenido()
        }
    }
}

// FILA DE INFORMACIÓN

@Composable
private fun FilaDetalle(
    titulo: String,
    valor: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
    ) {
        Text(
            text = titulo,
            fontSize = 14.sp,
            color = TextoSecundarioMedicinas
        )

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = valor.ifBlank { "No especificado" },
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = TextoMedicinas
        )
    }
}


// Obtiene la primera hora configurada del día como LocalTime, no como texto.
// Así, por ejemplo, 08:00 AM queda antes de 04:00 PM y un horario múltiple
// se ordena por su toma más temprana (por ejemplo, 06:00 AM antes de 06:00 PM).
private fun primeraHoraProgramada(medicamento: Medicamento): LocalTime =
    medicamento.horario
        .split(",")
        .mapNotNull { Tomas.parsearHora(it) }
        .minOrNull()
        ?: LocalTime.MAX
