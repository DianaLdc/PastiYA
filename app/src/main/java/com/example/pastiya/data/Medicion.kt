package com.example.pastiya.data

import androidx.room.Entity
import androidx.room.PrimaryKey

// Una medición de salud: glucosa, presión, pulso o peso.
@Entity(tableName = "mediciones")
data class Medicion(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    // "GLUCOSA", "PRESION", "PULSO" o "PESO"
    val tipo: String,

    // Glucosa en mg/dL, presión alta (sistólica) en mmHg, pulso en lpm o peso en kg
    val valor: Double,

    // Solo para la presión: la baja (diastólica). En los demás tipos es null.
    val valor2: Double? = null,

    // Fecha: yyyy-MM-dd
    val fecha: String,

    // Hora: por ejemplo, "08:30 AM"
    val hora: String,

    // Momento exacto en milisegundos, para ordenar de la más nueva a la más antigua
    val momento: Long
)