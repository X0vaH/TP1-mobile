package com.example.tp1.viewmodel

import com.example.tp1.data.Entrainement
import com.example.tp1.util.MessageUi

data class EntrainementDetailUiState(
    val entrainement: Entrainement? = null,
    val isLoading: Boolean = true,
    val afficherDialogueSuppression: Boolean = false,
    val consignes: ConsignesUiState = ConsignesUiState(),
    val suivi: SuiviUiState = SuiviUiState()
)

// Dialogue affiché pendant le parcours des permissions du suivi GPS
enum class DialogueSuivi {
    // Explication donnée avant la demande de permissions
    EXPLICATION,
    // Seule la position approximative a été accordée : la précision est requise
    PRECISION_REQUISE,
    // Localisation refusée
    REFUSEE
}

// État du suivi GPS pour la séance affichée
data class SuiviUiState(
    val actif: Boolean = false,
    // Un suivi est en cours pour une autre séance : un seul suivi peut être actif à la fois
    val autreSuiviActif: Boolean = false,
    val dureeSecondes: Long = 0,
    val distanceMetres: Float = 0f,
    val dialogue: DialogueSuivi? = null,
    // Le suivi vient de se terminer : proposer de marquer la séance comme complétée
    val proposerCompletion: Boolean = false
)

// Consignes des exercices (dans la langue de l'application), chargées depuis l'API MoveBase (clé : id MoveBase de l'exercice)
data class ConsignesUiState(
    val consignes: Map<String, String> = emptyMap(),
    val isLoading: Boolean = false,
    val erreur: MessageUi? = null
)
