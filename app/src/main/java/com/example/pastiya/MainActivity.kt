
package com.example.pastiya

import android.os.Bundle
import com.example.pastiya.screens.PantallaBateria
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.ExistingWorkPolicy
import com.example.pastiya.data.AppDatabase
import com.example.pastiya.data.RegistroToma as RegistroTomaDB
import com.example.pastiya.data.Tomas
import com.example.pastiya.screens.EstadoToma
import com.example.pastiya.screens.RegistroToma as RegistroTomaUI
import com.example.pastiya.screens.PantallaBienvenida
import com.example.pastiya.screens.PantallaContactoEmergencia
import com.example.pastiya.screens.PantallaHistorial
import com.example.pastiya.screens.PantallaHoy
import com.example.pastiya.screens.PantallaMedicinas
import com.example.pastiya.screens.PantallaPasti
import com.example.pastiya.screens.PantallaPermisos
import com.example.pastiya.screens.PantallaSuperposicion
import com.example.pastiya.ui.theme.PastiYATheme
import com.example.pastiya.workers.SincronizarDosisWorker
import kotlinx.coroutines.launch
import com.example.pastiya.screens.PantallaMediciones
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.compose.BackHandler
import com.example.pastiya.alarma.AlarmaScheduler
import com.example.pastiya.screens.PantallaGuia

private val FondoPasti = Color(0xFFFAF4F4)
private val TerracotaPasti = Color(0xFFB85F4B)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val dao = AppDatabase.obtener(this).medicamentoDao()

        // Programar la revisión automática de las dosis cada 15 minutos.
        val trabajoDosis =
            PeriodicWorkRequestBuilder<SincronizarDosisWorker>(
                15,
                TimeUnit.MINUTES
            ).build()

        WorkManager.getInstance(applicationContext)
            .enqueueUniquePeriodicWork(
                "sincronizar_dosis_pastiya",
                ExistingPeriodicWorkPolicy.KEEP,
                trabajoDosis
            )

        // Ejecutar una sincronización inmediata al abrir la aplicación.
        val sincronizacionInicial =
            OneTimeWorkRequestBuilder<SincronizarDosisWorker>()
                .build()

        WorkManager.getInstance(applicationContext)
            .enqueueUniqueWork(
                "sincronizar_dosis_inmediato",
                ExistingWorkPolicy.REPLACE,
                sincronizacionInicial
            )

        // Preferencias internas de PastiYA.
        val preferencias = getSharedPreferences(
            "pastiya",
            MODE_PRIVATE
        )
        // Permiso de alarmas exactas (solo Android 12 y 12L lo piden)
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !alarmManager.canScheduleExactAlarms()
        ) {
            startActivity(
                Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:$packageName")
                )
            )
        }

        setContent {

            PastiYATheme {

                val scope = rememberCoroutineScope()

                val medicamentos by dao.listar()
                    .collectAsState(initial = emptyList())
                // Cada vez que cambie la lista de medicinas, se programan
                // las alarmas y se generan de inmediato sus registros de dosis.
                LaunchedEffect(medicamentos) {
                    AlarmaScheduler.programarHoy(this@MainActivity, medicamentos)

                    if (medicamentos.isNotEmpty()) {
                        val sincronizacionPorCambio =
                            OneTimeWorkRequestBuilder<SincronizarDosisWorker>()
                                .build()

                        WorkManager.getInstance(applicationContext)
                            .enqueueUniqueWork(
                                "sincronizar_dosis_cambio_medicamentos",
                                ExistingWorkPolicy.REPLACE,
                                sincronizacionPorCambio
                            )
                    }
                }

                val registrosBD by dao.listarRegistros()
                    .collectAsState(initial = emptyList())

                val registrosHistorial = registrosBD.map { registro ->

                    RegistroTomaUI(
                        id = registro.id,
                        medicamento = registro.medicamentoNombre,
                        fecha = registro.fecha,
                        horaProgramada = registro.horaProgramada,
                        estado = when (registro.estado) {
                            "TOMADA" -> EstadoToma.TOMADA
                            "OMITIDA" -> EstadoToma.OMITIDA
                            else -> EstadoToma.PENDIENTE
                        },
                        horaConfirmacion = registro.horaConfirmacion
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = FondoPasti
                ) {

                    // Si la configuración ya terminó, iniciar en Hoy.
                    // Si todavía no terminó, comenzar en Bienvenida.
                    var pantalla by remember {
                        mutableStateOf(
                            if (
                                preferencias.getBoolean(
                                    "configuracion_completada",
                                    false
                                )
                            ) {
                                "hoy"
                            } else {
                                "bienvenida"
                            }
                        )
                    }

                    fun navegarA(destino: String) {
                        pantalla = destino
                    }

                    // Guardar que el usuario terminó la configuración.
                    fun finalizarConfiguracion() {

                        preferencias.edit()
                            .putBoolean(
                                "configuracion_completada",
                                true
                            )
                            .apply()

                        navegarA("hoy")
                    }

                    // Botón atrás: desde las secciones o el formulario abierto
                    // desde Hoy, vuelve a Hoy. Desde Hoy cierra la app.
                    BackHandler(
                        enabled = pantalla == "medicamentos" ||
                                pantalla == "historial" ||
                                pantalla == "pasti" ||
                                pantalla == "mediciones" ||
                                pantalla == "contacto_posterior"
                    ) {
                        navegarA("hoy")
                    }

                    when (pantalla) {

                        // 1. BIENVENIDA
                        "bienvenida" -> PantallaBienvenida(
                            onContinuar = {
                                navegarA("guia")
                            }
                        )

                        // 1.5 RECORRIDO: para qué sirve PastiYA
                        "guia" -> PantallaGuia(
                            onTerminar = {
                                navegarA("permisos")
                            }
                        )

                        // 2. PERMISOS DE NOTIFICACIONES
                        "permisos" -> PantallaPermisos(
                            onContinuar = {
                                navegarA("superposicion")
                            }
                        )

                        // 3. PERMISO DE SUPERPOSICIÓN
                        "superposicion" -> PantallaSuperposicion(
                            onContinuar = {
                                navegarA("bateria")
                            }
                        )

                        // 3.5 PERMISO DE BATERÍA (para que suene con la pantalla apagada)
                        "bateria" -> PantallaBateria(
                            onContinuar = {
                                navegarA("contacto")
                            }
                        )

                        // 4. CONTACTO DE EMERGENCIA
                        "contacto" -> PantallaContactoEmergencia(
                            onGuardar = { nombre, telefono ->

                                if (
                                    nombre.isNotBlank() &&
                                    telefono.isNotBlank()
                                ) {
                                    preferencias.edit()
                                        .putString(
                                            "contacto_nombre",
                                            nombre.trim()
                                        )
                                        .putString(
                                            "contacto_telefono",
                                            telefono.trim()
                                        )
                                        .apply()
                                }

                                // También permite continuar sin guardar
                                // un contacto de emergencia.
                                finalizarConfiguracion()
                            }
                        )

                        // Agregar un contacto más tarde desde la pantalla Hoy.
                        "contacto_posterior" -> PantallaContactoEmergencia(
                            modoDesdeHoy = true,
                            nombreInicial = preferencias.getString(
                                "contacto_nombre",
                                ""
                            ).orEmpty(),
                            telefonoInicial = preferencias.getString(
                                "contacto_telefono",
                                ""
                            ).orEmpty(),
                            onGuardar = { nombre, telefono ->
                                if (
                                    nombre.isNotBlank() &&
                                    telefono.length == 9 &&
                                    telefono.startsWith("9")
                                ) {
                                    preferencias.edit()
                                        .putString("contacto_nombre", nombre.trim())
                                        .putString("contacto_telefono", telefono.trim())
                                        .apply()
                                }

                                navegarA("hoy")
                            }
                        )

                        // 5. PANTALLA PRINCIPAL: HOY
                        "hoy" -> PantallaHoy(
                            dao = dao,

                            telefonoContacto = preferencias.getString(
                                "contacto_telefono",
                                null
                            ),

                            nombreContacto = preferencias.getString(
                                "contacto_nombre",
                                null
                            ),

                            onVerMedicamentos = {
                                navegarA("medicamentos")
                            },

                            onVerHistorial = {
                                navegarA("historial")
                            },

                            onVerPasti = {
                                navegarA("pasti")
                            },

                            onVerMediciones = {
                                navegarA("mediciones")
                            },

                            onConfirmarToma = { medicamentoId, horaProgramada ->

                                scope.launch {

                                    val horaProgramadaLocal =
                                        Tomas.parsearHora(horaProgramada)
                                            ?: return@launch

                                    // Defensa adicional: aunque la pantalla no se haya
                                    // actualizado aún, no guardar la toma más de 30 min
                                    // antes de su horario.
                                    if (
                                        LocalTime.now().isBefore(
                                            horaProgramadaLocal.minusMinutes(30)
                                        )
                                    ) return@launch

                                    val fecha = LocalDate.now().format(
                                        DateTimeFormatter.ISO_LOCAL_DATE
                                    )

                                    val horaConfirmacion = LocalTime.now().format(
                                        DateTimeFormatter.ofPattern(
                                            "hh:mm a",
                                            Locale.US
                                        )
                                    )

                                    val medicamento = medicamentos.find {
                                        it.id == medicamentoId
                                    }

                                    if (medicamento != null) {

                                        dao.insertarRegistroSiNoExiste(
                                            RegistroTomaDB(
                                                medicamentoId = medicamento.id,
                                                medicamentoNombre = medicamento.nombre,
                                                fecha = fecha,
                                                horaProgramada = horaProgramada,
                                                estado = "PENDIENTE"
                                            )
                                        )
                                        val registroExistente = dao.buscarRegistro(
                                            medicamentoId = medicamentoId,
                                            fecha = fecha,
                                            horaProgramada = horaProgramada
                                        ) ?: return@launch

                                        if (registroExistente.estado != "PENDIENTE") return@launch
                                        val ahoraMillis = System.currentTimeMillis()
                                        val fechaLocal = LocalDate.parse(fecha)
                                        val limiteFallback = Tomas
                                            .limiteOmitirSiNoSeRegistroPosposicion(
                                                fecha = fechaLocal,
                                                hora = horaProgramadaLocal,
                                                minutosPosponer = medicamento.minutosPosponer
                                            )
                                            .atZone(java.time.ZoneId.systemDefault())
                                            .toInstant()
                                            .toEpochMilli()
                                        val limiteFinal = registroExistente.fechaLimiteOmitirMillis
                                            ?: limiteFallback
                                        if (ahoraMillis >= limiteFinal) return@launch

                                        val actualizada = dao.confirmarTomaAntesDelLimite(
                                            id = registroExistente.id,
                                            horaConfirmacion = horaConfirmacion,
                                            ahoraMillis = ahoraMillis
                                        ) == 1
                                        if (actualizada) {
                                            AlarmaScheduler.cancelarToma(
                                                this@MainActivity,
                                                medicamentoId,
                                                fecha,
                                                horaProgramada
                                            )
                                        }
                                    }
                                }
                            },

                            onRecordarDespues = {
                                // Se implementará después.
                            },

                            onAgregarContacto = {
                                navegarA("contacto_posterior")
                            }
                        )

                        // MEDICAMENTOS
                        "medicamentos" -> PantallaMedicinas(
                            dao = dao,

                            onIrAHoy = {
                                navegarA("hoy")
                            },

                            onIrAHistorial = {
                                navegarA("historial")
                            },

                            onIrAPasti = {
                                navegarA("pasti")
                            }
                        )

                        // HISTORIAL CON CALENDARIO INTEGRADO
                        "historial" -> PantallaHistorial(
                            registros = registrosHistorial,

                            medicamentos = medicamentos,

                            registrosCalendario = registrosBD,

                            onConfirmarToma = { id ->

                                scope.launch {

                                    val registro = registrosBD.firstOrNull { it.id == id }
                                        ?: return@launch
                                    if (registro.estado != "PENDIENTE") return@launch
                                    val limite = registro.fechaLimiteOmitirMillis
                                    if (limite != null && System.currentTimeMillis() >= limite) {
                                        return@launch
                                    }

                                    val horaConfirmacion = LocalTime.now().format(
                                        DateTimeFormatter.ofPattern(
                                            "hh:mm a",
                                            Locale.US
                                        )
                                    )

                                    dao.confirmarTomaAntesDelLimite(
                                        id = id,
                                        horaConfirmacion = horaConfirmacion,
                                        ahoraMillis = System.currentTimeMillis()
                                    )
                                }
                            },

                            onIrAHoy = {
                                navegarA("hoy")
                            },

                            onIrAMedicinas = {
                                navegarA("medicamentos")
                            },

                            onIrAPasti = {
                                navegarA("pasti")
                            }
                        )

                        // PASTI
                        "pasti" -> PantallaPasti(
                            onIrAHoy = {
                                navegarA("hoy")
                            },

                            onIrAMedicinas = {
                                navegarA("medicamentos")
                            },

                            onIrAHistorial = {
                                navegarA("historial")
                            },

                            onReiniciar = {
                                preferencias.edit().clear().apply()
                                navegarA("bienvenida")
                            }
                        )

                        // MEDICIONES
                        "mediciones" -> PantallaMediciones(
                            onVolver = {
                                navegarA("hoy")
                            }
                        )

                        // SECCIONES PENDIENTES
                        else -> PantallaSeccionPendiente(
                            nombre = "Sección",
                            onVolver = {
                                navegarA("hoy")
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PantallaSeccionPendiente(
    nombre: String,
    onVolver: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = nombre,
            fontSize = 28.sp,
            color = TerracotaPasti
        )

        Text(
            text = "Esta sección la construiremos después.",
            modifier = Modifier.padding(vertical = 16.dp),
            fontSize = 18.sp
        )

        Button(
            onClick = onVolver,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Volver a Hoy")
        }
    }
}
