package com.example.pastiya.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pastiya.R

private val FondoBarra = Color(0xFFF3E2DE)
private val Terracota = Color(0xFFB85F4B)
private val TextoInactivo = Color(0xFF786B68)

@Composable
fun BarraInferior(
    seleccionada: String,
    onIrAHoy: () -> Unit,
    onIrAMedicinas: () -> Unit,
    onIrAHistorial: () -> Unit,
    onIrAPasti: () -> Unit
) {
    val secciones = listOf(
        Triple("Hoy", R.drawable.nav_hoy, onIrAHoy),
        Triple("Medicinas", R.drawable.nav_medicamentos, onIrAMedicinas),
        Triple("Historial", R.drawable.nav_historial, onIrAHistorial),
        Triple("Pasti", R.drawable.nav_pasti, onIrAPasti)
    )

    NavigationBar(
        containerColor = FondoBarra
    ) {
        secciones.forEach { (nombre, icono, accion) ->
            NavigationBarItem(
                selected = seleccionada == nombre,
                onClick = accion,
                icon = {
                    Image(
                        painter = painterResource(icono),
                        contentDescription = nombre,
                        modifier = Modifier.size(26.dp)
                    )
                },
                label = {
                    Text(nombre, fontSize = 14.sp)
                },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Terracota,
                    selectedTextColor = Terracota,
                    unselectedIconColor = TextoInactivo,
                    unselectedTextColor = TextoInactivo,
                    indicatorColor = Color(0xFFE8C7BE)
                )
            )
        }
    }
}