package com.example.tp1.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class ServiceControleurSuivi(context: Context) : IControleurSuivi {
    // Contexte de l'application : aucune référence à une Activity ni à un écran n'est conservée.
    private val contexte = context.applicationContext

    override fun demarrer(entrainementId: Int) {
        val intent = Intent(contexte, SuiviGpsService::class.java)
            .putExtra(SuiviGpsService.EXTRA_ENTRAINEMENT_ID, entrainementId)
        ContextCompat.startForegroundService(contexte, intent)
    }

    override fun arreter() {
        val intent = Intent(contexte, SuiviGpsService::class.java)
            .setAction(SuiviGpsService.ACTION_ARRETER)
        contexte.startService(intent)
    }
}
