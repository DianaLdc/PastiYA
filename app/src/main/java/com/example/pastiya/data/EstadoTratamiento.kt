package com.example.pastiya.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Criterio compartido para clasificar un tratamiento en Medicinas e Historial.
 * Un tratamiento termina cuando su fecha final pasó, o cuando no quedan dosis
 * futuras sin resolver dentro de la ventana de 30 días que sincroniza el worker.
 */
object EstadoTratamiento {

    private data class ClaveToma(
        val fecha: LocalDate,
        val hora: LocalTime
    )

    /** Clasifica toda la lista agrupando Room una sola vez por medicamento. */
    fun clasificar(
        medicamentos: List<Medicamento>,
        registros: List<RegistroToma>,
        ahora: LocalDateTime = LocalDateTime.now()
    ): Map<Int, Boolean> {
        val registrosPorMedicamento = registros.groupBy { it.medicamentoId }
        return medicamentos.associate { medicamento ->
            medicamento.id to estaTerminado(
                medicamento = medicamento,
                registros = registrosPorMedicamento[medicamento.id].orEmpty(),
                ahora = ahora
            )
        }
    }

    private fun estaTerminado(
        medicamento: Medicamento,
        registros: List<RegistroToma>,
        ahora: LocalDateTime = LocalDateTime.now()
    ): Boolean {
        val inicio = Tomas.parsearFecha(medicamento.fechaInicio) ?: return false
        val fin = Tomas.parsearFecha(medicamento.fechaFinal) ?: return false
        val hoy = ahora.toLocalDate()
        val registrosDelMedicamento = registros

        val registrosPorToma = registrosDelMedicamento.mapNotNull { registro ->
            val fecha = parsearFechaRegistro(registro.fecha) ?: return@mapNotNull null
            val hora = Tomas.parsearHora(registro.horaProgramada) ?: return@mapNotNull null
            ClaveToma(fecha, hora) to registro
        }.toMap()

        val tienePendienteVencida = registrosDelMedicamento.any { registro ->
            if (registro.estado != "PENDIENTE") return@any false
            val momento = parsearMomentoRegistro(registro)
            momento == null || momento.isBefore(ahora)
        }
        if (tienePendienteVencida) return false

        if (fin.isBefore(hoy)) return true
        if (inicio.isAfter(fin)) return false

        // El worker crea registros para hoy y los próximos 29 días. Si el curso
        // acaba después, aún hay dosis futuras que todavía deben resolverse.
        val limiteVentana = hoy.plusDays(29)
        if (fin.isAfter(limiteVentana)) return false

        val primerDia = maxOf(inicio, hoy.minusDays(6))
        val ultimoDia = minOf(fin, limiteVentana)
        var tuvoDosisProgramada = false
        var fecha = primerDia

        while (!fecha.isAfter(ultimoDia)) {
            val horas = Tomas.tomasDelDia(medicamento, fecha)
            if (horas.isNotEmpty()) tuvoDosisProgramada = true

            for (hora in horas) {
                val momento = LocalDateTime.of(fecha, hora)
                if (!momento.isBefore(ahora)) {
                    val registro = registrosPorToma[ClaveToma(fecha, hora)]

                    // La ausencia de registro cuenta como pendiente para una
                    // dosis futura; también cualquier estado no terminal.
                    if (registro == null ||
                        (registro.estado != "TOMADA" && registro.estado != "OMITIDA")
                    ) {
                        return false
                    }
                }
            }

            fecha = fecha.plusDays(1)
        }

        // Evita clasificar como terminado un medicamento sin horario válido.
        return tuvoDosisProgramada
    }

    private fun parsearFechaRegistro(texto: String): LocalDate? {
        return try {
            LocalDate.parse(texto)
        } catch (_: Exception) {
            Tomas.parsearFecha(texto)
        }
    }

    private fun parsearMomentoRegistro(registro: RegistroToma): LocalDateTime? {
        val fecha = parsearFechaRegistro(registro.fecha) ?: return null
        val hora = Tomas.parsearHora(registro.horaProgramada) ?: return null
        return LocalDateTime.of(fecha, hora)
    }
}
