package com.example.pastiya.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "medicamentos")
data class Medicamento(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val nombre: String,
    val presentacion: String,
    val dosis: String,
    val unidad: String,

    // Formato almacenado: dd/MM/yyyy
    val fechaInicio: String,
    val fechaFinal: String,

    // Cantidad total disponible al registrar el medicamento
    val cantidadDisponible: Int,

    // Por ejemplo: "Dos veces al día"
    val frecuencia: String,

    // Por ejemplo: "08:00 AM, 08:00 PM"
    val horario: String,

    // Nombres separados por coma: "Lunes,Miércoles,Viernes"
    val diasSemana: String,

    // Cómo avisa la app: "ALARMA", "VOZ" o "VIBRACION"
    @ColumnInfo(defaultValue = "ALARMA")
    val estiloAviso: String = "ALARMA",

    // Cuántos minutos se pospone el aviso: 5, 10 o 15
    @ColumnInfo(defaultValue = "10")
    val minutosPosponer: Int = 10
)