package com.example.pastiya.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// Única fuente de verdad de las tomas: dado un medicamento y una fecha,
// devuelve las horas de toma de ese día, ordenadas de menor a mayor.
// Alarmas, worker, Hoy e Historial deben usar esto y no calcular por su cuenta.
object Tomas {

    private val formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val formatoHora = DateTimeFormatter.ofPattern("hh:mm a", Locale.US)

    private val nombresDias = listOf(
        "lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo"
    )

    fun parsearFecha(texto: String): LocalDate? = try {
        LocalDate.parse(texto.trim(), formatoFecha)
    } catch (e: Exception) {
        null
    }

    fun parsearHora(texto: String): LocalTime? = try {
        LocalTime.parse(texto.trim(), formatoHora)
    } catch (e: Exception) {
        null
    }

    // Por ejemplo: "08:00 AM"
    fun textoHora(hora: LocalTime): String = hora.format(formatoHora)

    // Para "Cada X horas" devuelve X; para las demás frecuencias, null.
    private fun intervaloEnHoras(frecuencia: String): Int? = when (frecuencia) {
        "Cada 4 horas" -> 4
        "Cada 6 horas" -> 6
        "Cada 8 horas" -> 8
        "Cada 12 horas" -> 12
        else -> null
    }

    fun tomasDelDia(medicamento: Medicamento, fecha: LocalDate): List<LocalTime> {
        val inicio = parsearFecha(medicamento.fechaInicio) ?: return emptyList()
        val fin = parsearFecha(medicamento.fechaFinal) ?: return emptyList()
        if (fecha.isBefore(inicio) || fecha.isAfter(fin)) return emptyList()

        val escritas = medicamento.horario.split(",").mapNotNull { parsearHora(it) }
        if (escritas.isEmpty()) return emptyList()

        // Una, dos o tres veces al día: se usan las horas que escribió la persona.
        val intervalo = intervaloEnHoras(medicamento.frecuencia)
        if (intervalo == null) {
            val dias = medicamento.diasSemana.split(",").map { it.trim().lowercase() }
            if (nombresDias[fecha.dayOfWeek.value - 1] !in dias) return emptyList()
            return escritas.distinct().sorted()
        }

        // Cada X horas: la hora escrita es la primera toma y las demás se repiten
        // cada X horas. Como 4, 6, 8 y 12 dividen 24 exacto, el patrón es el mismo
        // todos los días.
        val primera = escritas.first()
        val delDia = (0 until 24 / intervalo)
            .map { primera.plusHours((it * intervalo).toLong()) }
            .sorted()

        // El primer día no hay tomas antes de la hora de inicio.
        return if (fecha == inicio) delDia.filter { !it.isBefore(primera) } else delDia
    }

    fun tomasDelDiaTexto(medicamento: Medicamento, fecha: LocalDate): List<String> =
        tomasDelDia(medicamento, fecha).map { textoHora(it) }

    // Respaldo si el dispositivo no llegó a ejecutar la primera alarma:
    // 1 min para que la primera alerta se posponga y dos intervalos para que
    // llegue y venza la segunda alerta.
    fun limiteOmitirSiNoSeRegistroPosposicion(
        fecha: LocalDate,
        hora: LocalTime,
        minutosPosponer: Int
    ): LocalDateTime = LocalDateTime.of(fecha, hora)
        .plusMinutes(1L + 2L * minutosPosponer.coerceAtLeast(1))
}
