package com.example.pastiya.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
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


// Movimiento de Pasti según cómo se siente:
// feliz = saltitos, preocupado = temblorcito, triste = balanceo lento.
fun Modifier.movimientoPasti(estado: EstadoPasti): Modifier = composed {
    val transicion = rememberInfiniteTransition(label = "pasti")
    val densidad = LocalDensity.current.density

    val duracion: Int
    val salto: Float
    val giro: Float
    when (estado) {
        EstadoPasti.FELIZ -> { duracion = 550; salto = 14f; giro = 0f }
        EstadoPasti.PREOCUPADO -> { duracion = 180; salto = 0f; giro = 2f }
        EstadoPasti.TRISTE -> { duracion = 2200; salto = 0f; giro = 3f }
    }

    val t by transicion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(duracion, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pastiMovimiento"
    )

    graphicsLayer {
        transformOrigin = TransformOrigin(0.5f, 1f)
        translationY = -salto * densidad * t
        rotationZ = giro * (t * 2f - 1f)
    }
}