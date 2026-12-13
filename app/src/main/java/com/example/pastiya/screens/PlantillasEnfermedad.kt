package com.example.pastiya.screens

// Una plantilla solo te da una pista corta y, en algunos casos, el nombre.
// NO cambia horarios, frecuencia ni tipo de aviso: eso lo elige cada persona.
data class PlantillaEnfermedad(
    val clave: String,
    val titulo: String,
    val nombreSugerido: String,
    val consejo: String,
    // Mediciones que conviene registrar (se usan en el paso de mediciones)
    val mediciones: List<String>
)

object PlantillasEnfermedad {

    val todas = listOf(
        PlantillaEnfermedad(
            clave = "DIABETES",
            titulo = "Diabetes",
            nombreSugerido = "",
            consejo = "Te sugerimos medir tu glucosa.",
            mediciones = listOf("Glucosa")
        ),
        PlantillaEnfermedad(
            clave = "CORAZON",
            titulo = "Corazón y presión",
            nombreSugerido = "",
            consejo = "Te sugerimos medir tu presión y tu pulso.",
            mediciones = listOf("Presión", "Pulso")
        ),
        PlantillaEnfermedad(
            clave = "ANTICONCEPTIVO",
            titulo = "Anticonceptivo",
            nombreSugerido = "",
            consejo = "Tómala a la misma hora todos los días.",
            mediciones = emptyList()
        ),
        PlantillaEnfermedad(
            clave = "OTRA",
            titulo = "Otra",
            nombreSugerido = "",
            consejo = "",
            mediciones = emptyList()
        )
    )
}