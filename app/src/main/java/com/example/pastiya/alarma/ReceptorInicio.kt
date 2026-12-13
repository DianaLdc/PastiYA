package com.example.pastiya.alarma

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.pastiya.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReceptorInicio : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val resultadoPendiente = goAsync()
        val contextoApp = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.obtener(contextoApp).medicamentoDao()
                val medicamentos = dao.listarTodosMedicamentos()

                AlarmaScheduler.programarVentana(
                    context = contextoApp,
                    medicamentos = medicamentos
                )
            } finally {
                resultadoPendiente.finish()
            }
        }
    }
}