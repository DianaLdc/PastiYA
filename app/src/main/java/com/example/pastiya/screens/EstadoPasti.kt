package com.example.pastiya.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.example.pastiya.R
import com.example.pastiya.data.RegistroToma

// Cómo se siente Pasti hoy
enum class EstadoPasti(val nombreImagen: String, val titulo: String) {
    FELIZ("pasti_feliz", "¡Pasti está feliz!"),
    PREOCUPADO("pasti_preocupado", "Pasti está contigo"),
    TRISTE("pasti_triste", "Pasti te acompaña")
}

// Decide el ánimo de Pasti según las tomas de hoy.
// Los mensajes siempre animan: nunca regañan ni culpan.
object AnimoPasti {

    fun calcular(registrosHoy: List<RegistroToma>): EstadoPasti {
        val omitidas = registrosHoy.count { it.estado == "OMITIDA" }
        return when {
            omitidas >= 2 -> EstadoPasti.TRISTE
            omitidas == 1 -> EstadoPasti.PREOCUPADO
            else -> EstadoPasti.FELIZ
        }
    }

    fun mensaje(
        estado: EstadoPasti,
        registrosHoy: List<RegistroToma>,
        diaDelAnio: Int
    ): String {
        val total = registrosHoy.size
        val tomadas = registrosHoy.count { it.estado == "TOMADA" }

        val opciones = when (estado) {
            EstadoPasti.FELIZ -> when {
                total == 0 -> listOf(
                    "Hoy no tienes tomas. ¡Disfruta tu día!"
                )
                tomadas == total -> listOf(
                    "¡Lo lograste! Hoy cuidaste muy bien de ti.",
                    "¡Qué orgullo! Todas tus medicinas de hoy están listas.",
                    "¡Excelente! Pasti está feliz de acompañarte."
                )
                else -> listOf(
                    "¡Vas muy bien! Pasti está contigo en cada toma.",
                    "Cada toma cuenta. ¡Tú puedes!",
                    "Gracias por cuidarte. Pasti está feliz."
                )
            }

            EstadoPasti.PREOCUPADO -> listOf(
                "Una toma se pasó, pero no pasa nada. Sigamos con la próxima.",
                "Pasti se preocupa un poquito. ¡Ánimo, tú puedes!",
                "La próxima toma es una nueva oportunidad."
            )

            EstadoPasti.TRISTE -> listOf(
                "Hoy fue un día complicado. Pasti está contigo, mañana lo hacemos juntos.",
                "No estás solo. Pasti te acompaña, un paso a la vez.",
                "Está bien, mañana empezamos de nuevo. Pasti confía en ti."
            )
        }
        return opciones[diaDelAnio % opciones.size]
    }
}

// Busca la imagen del estado. Si todavía no existe (pasti_feliz, pasti_preocupado,
// pasti_triste en res/drawable), usa la imagen normal de Pasti.
@Composable
fun imagenPasti(estado: EstadoPasti): Painter {
    val contexto = LocalContext.current
    val id = contexto.resources.getIdentifier(
        estado.nombreImagen,
        "drawable",
        contexto.packageName
    )
    return painterResource(if (id != 0) id else R.drawable.pasti_maine_coon)
}