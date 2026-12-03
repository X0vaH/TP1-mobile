package com.example.tp1.viewmodel

import androidx.annotation.StringRes
import com.example.tp1.data.TypeActivite
import com.example.tp1.network.ExerciceDTO
import com.example.tp1.util.MessageUi

data class CreateEntrainementsUiState (
    val titre: String = "",
    val activite: TypeActivite? = null,
    val lieu: String ="",
    val exterieur: Boolean = true,
    val intensite: Int = 1,
    val notes: String = "",
    val exercices: List<ExerciceFormUiState> = emptyList(),
    val recherche: RechercheExerciceUiState = RechercheExerciceUiState(),
    // Date et heure prévues de la séance (epoch ms, fuseau de l'appareil à l'affichage) : facultative sauf si le rappel est actif
    val dateHeurePrevue: Long? = null,
    // « Me rappeler » : une notification est envoyée 1 h avant la séance
    val rappelActif: Boolean = false,
    @StringRes val erreurTitre: Int? = null,
    @StringRes val erreurActivite: Int? = null,
    @StringRes val erreurLieu: Int? = null,
    @StringRes val erreurExterieur: Int? = null,
    @StringRes val erreurIntensite: Int? = null,
    @StringRes val erreurNotes: Int? = null,
    // Recalculée en temps réel par le ViewModel à chaque changement de la date ou du rappel
    @StringRes val erreurDateHeure: Int? = null,
    val isSaving: Boolean = false,
    val isLoading: Boolean = false,
    val estModification: Boolean = false,
    val erreur: MessageUi? = null
) {
    /**
     * Toutes les règles du formulaire sont respectées : le bouton « Enregistrer » n'est actif que dans ce cas.
     * Mêmes règles que la validation faite dans CreateEntrainementsViewModel.creerEntrainement.
     */
    val peutEnregistrer: Boolean
        get() = !isLoading && !isSaving &&
                titre.trim().length >= 3 &&
                lieu.isNotBlank() &&
                intensite in 1..10 &&
                activite != null &&
                (activite != TypeActivite.MUSCULATION || exercices.all { it.estValide }) &&
                // Rappel actif : la date est obligatoire et doit être dans le futur (erreurDateHeure)
                (!rappelActif || dateHeurePrevue != null) &&
                erreurDateHeure == null
}

// Champs numériques en String (saisie texte)
data class ExerciceFormUiState(
    val idExterne: String,
    val nom: String,
    val cible: String,
    val equipement: String,
    val series: String = "3",
    val repetitions: String = "10",
    val charge: String = "0",
    @StringRes val erreurSeries: Int? = null,
    @StringRes val erreurRepetitions: Int? = null,
    @StringRes val erreurCharge: Int? = null
) {
    val seriesValides: Boolean get() = (series.toIntOrNull() ?: 0) >= 1
    val repetitionsValides: Boolean get() = (repetitions.toIntOrNull() ?: 0) >= 1
    // Accepte la virgule ou le point comme séparateur décimal
    val chargeValide: Boolean
        get() = (charge.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() } ?: -1.0) >= 0.0
    val estValide: Boolean get() = seriesValides && repetitionsValides && chargeValide
}

data class RechercheExerciceUiState(
    val afficherDialogue: Boolean = false,
    val query: String = "",
    val isSearching: Boolean = false,
    val rechercheEffectuee: Boolean = false,
    val erreur: MessageUi? = null,
    val resultats: List<ExerciceDTO> = emptyList()
)
