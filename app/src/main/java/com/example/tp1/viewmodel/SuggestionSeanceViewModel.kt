package com.example.tp1.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tp1.repository.IEntrainementRepository
import com.example.tp1.sensor.IDetecteurSecousse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SuggestionSeanceViewModel(
    private val repository: IEntrainementRepository,
    private val detecteur: IDetecteurSecousse
) : ViewModel() {

    private val _etat = MutableStateFlow(SuggestionSeanceUiState())

    // Le capteur n'est écouté que pendant que l'écran collecte cet état. Sans collecteur, le flux
    // des secousses est annulé et le capteur est désinscrit (délai nul : écoute strictement liée à l'écran visible).
    val uiState: StateFlow<SuggestionSeanceUiState> = channelFlow {
        launch { _etat.collect { send(it) } }
        launch { detecteur.secousses().collect { suggerer() } }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = SuggestionSeanceUiState()
    )

    // Appelée par une secousse ou par le bouton « Surprenez-moi ».
    fun suggerer() {
        if (_etat.value.dialogueVisible) return
        viewModelScope.launch {
            val suggestion = repository.chargerEntrainements()
                .filter { !it.estComplete }
                .randomOrNull()
            _etat.update { actuel ->
                if (actuel.dialogueVisible) actuel
                else SuggestionSeanceUiState(dialogueVisible = true, suggestion = suggestion)
            }
        }
    }

    fun fermerSuggestion() {
        _etat.value = SuggestionSeanceUiState()
    }
}
