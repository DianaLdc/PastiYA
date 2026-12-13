package com.example.pastiya.data

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "registros_tomas",
    indices = [
        Index(
            value = ["medicamentoId", "fecha", "horaProgramada"],
            unique = true
        )
    ]
)
data class RegistroToma(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    // Identificador del medicamento registrado en la tabla medicamentos.
    val medicamentoId: Int,

    // Guardamos el nombre para conservarlo en el historial
    // aunque posteriormente se elimine el medicamento del botiquín.
    val medicamentoNombre: String,

    // Fecha de registro normalizada: yyyy-MM-dd. La pantalla también lee datos antiguos dd/MM/yyyy.
    val fecha: String,

    // Hora programada: por ejemplo, "08:00 AM".
    val horaProgramada: String,

    // Estado de la toma: "TOMADA", "PENDIENTE" u "OMITIDA".
    val estado: String = "PENDIENTE",

    // Hora real en que se confirmó la toma.
    // Será null mientras siga pendiente.
    val horaConfirmacion: String? = null,

    // La primera falta de respuesta activa una única posposición.
    @ColumnInfo(defaultValue = "0")
    val pospuestas: Int = 0,

    // Momento límite de la segunda alerta; después se marca OMITIDA.
    val fechaLimiteOmitirMillis: Long? = null
)
