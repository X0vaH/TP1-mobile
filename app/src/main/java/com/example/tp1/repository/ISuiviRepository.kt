package com.example.tp1.repository

import kotlinx.coroutines.flow.StateFlow

// État du suivi en cours. Aucune coordonnée : seulement la durée et la distance cumulée.
data class SuiviEtat(
    val entrainementId: Int? = null,
    val dureeSecondes: Long = 0,
    val distanceMetres: Float = 0f
) {
    val actif: Boolean
        get() = entrainementId != null
}

// Objet partagé entre le service (qui écrit) et le ViewModel (qui lit) : l'interface ne parle jamais au service.
interface ISuiviRepository {
    val etat: StateFlow<SuiviEtat>

    // Id de la séance dont le suivi vient de se terminer, tant que l'utilisateur n'a pas répondu
    // à la proposition de la marquer comme complétée.
    val suiviTermine: StateFlow<Int?>

    // Un seul suivi peut être actif à la fois : retourne false s'il y en a déjà un.
    fun demarrer(entrainementId: Int): Boolean
    fun mettreAJourDuree(secondes: Long)
    fun ajouterDistance(metres: Float)

    // Termine le suivi et retourne ses résultats finaux.
    fun terminer(): SuiviEtat
    fun acquitterFin()
}
