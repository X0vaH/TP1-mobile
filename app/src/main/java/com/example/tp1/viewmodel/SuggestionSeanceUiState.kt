package com.example.tp1.viewmodel

import com.example.tp1.data.Entrainement

// dialogueVisible sans suggestion : il n'y a aucune séance à suggérer.
data class SuggestionSeanceUiState(
    val dialogueVisible: Boolean = false,
    val suggestion: Entrainement? = null
)
