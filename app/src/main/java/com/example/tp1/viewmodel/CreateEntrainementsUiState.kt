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
    @StringRes val erreurTitre: Int? = null,
    @StringRes val erreurActivite: Int? = null,
    @StringRes val erreurLieu: Int? = null,
    @StringRes val erreurExterieur: Int? = null,
    @StringRes val erreurIntensite: Int? = null,
    @StringRes val erreurNotes: Int? = null,
    val isSaving: Boolean = false,
    val isLoading: Boolean = false,
    val estModification: Boolean = false,
    val erreur: MessageUi? = null
)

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
)

data class RechercheExerciceUiState(
    val afficherDialogue: Boolean = false,
    val query: String = "",
    val isSearching: Boolean = false,
    val rechercheEffectuee: Boolean = false,
    val erreur: MessageUi? = null,
    val resultats: List<ExerciceDTO> = emptyList()
)
