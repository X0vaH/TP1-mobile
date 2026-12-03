package com.example.tp1.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// Créé une seule fois par l'Application : le service et les ViewModels partagent cette instance,
// ce qui permet à une rotation d'écran de ne pas interrompre ni réinitialiser le suivi.
class SuiviRepository : ISuiviRepository {
    private val _etat = MutableStateFlow(SuiviEtat())
    override val etat: StateFlow<SuiviEtat> = _etat.asStateFlow()

    private val _suiviTermine = MutableStateFlow<Int?>(null)
    override val suiviTermine: StateFlow<Int?> = _suiviTermine.asStateFlow()

    override fun demarrer(entrainementId: Int): Boolean {
        var demarre = false
        _etat.update { actuel ->
            if (actuel.actif) {
                actuel
            } else {
                demarre = true
                SuiviEtat(entrainementId = entrainementId)
            }
        }
        if (demarre) _suiviTermine.value = null
        return demarre
    }

    override fun mettreAJourDuree(secondes: Long) {
        _etat.update { if (it.actif) it.copy(dureeSecondes = secondes) else it }
    }

    override fun ajouterDistance(metres: Float) {
        _etat.update { if (it.actif) it.copy(distanceMetres = it.distanceMetres + metres) else it }
    }

    override fun terminer(): SuiviEtat {
        val final = _etat.value
        if (!final.actif) return final
        _etat.value = SuiviEtat()
        _suiviTermine.value = final.entrainementId
        return final
    }

    override fun acquitterFin() {
        _suiviTermine.value = null
    }
}
