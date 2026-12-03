package com.example.tp1.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tp1.R
import com.example.tp1.repository.IEntrainementRepository
import com.example.tp1.repository.SettingsRepository
import com.example.tp1.sensor.IDetecteurSecousse
import com.example.tp1.util.MessageUi
import com.example.tp1.util.versMessageUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ViewModel du tableau de bord uniquement.
class AccueilViewModel(
    private val repository: IEntrainementRepository,
    private val detecteur: IDetecteurSecousse,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _errorMessage = MutableStateFlow<MessageUi?>(null)
    private val _suggestion = MutableStateFlow(SuggestionSeanceUiState())

    private val entrainementsFlow = repository.observerEntrainements()
        .catch { e ->
            _errorMessage.value = e.versMessageUi(R.string.erreur_chargement_donnees)
            emit(emptyList())
        }

    // Totaux sur la liste non filtrée. Le capteur n'est écouté que pendant que l'écran collecte cet état :
    // sans collecteur, le flux des secousses est annulé et le capteur est désinscrit automatiquement.
    val uiState: StateFlow<AccueilUiState> = channelFlow {
        launch {
            combine(entrainementsFlow, _errorMessage, _suggestion) { liste, erreur, suggestion ->
                AccueilUiState(
                    totalSeances = liste.size,
                    seancesCompletees = liste.count { it.estComplete },
                    prochaineSeance = liste.firstOrNull { !it.estComplete },
                    isLoading = false,
                    errorMessage = erreur,
                    suggestion = suggestion
                )
            }.collect { send(it) }
        }
        launch { detecteur.secousses().collect { suggerer() } }
    }.stateIn(
        scope = viewModelScope,
        // Délai nul : l'écoute du capteur est strictement liée à la visibilité du tableau de bord.
        started = SharingStarted.WhileSubscribed(),
        initialValue = AccueilUiState(isLoading = true)
    )

    // Appelée par une secousse ou par le bouton « Surprenez-moi ».
    fun suggerer() {
        if (_suggestion.value.dialogueVisible) return
        viewModelScope.launch {
            val suggestion = repository.chargerEntrainements()
                .filter { !it.estComplete }
                .randomOrNull()
            _suggestion.update { actuel ->
                if (actuel.dialogueVisible) actuel
                else SuggestionSeanceUiState(dialogueVisible = true, suggestion = suggestion)
            }
        }
    }

    fun fermerSuggestion() {
        _suggestion.value = SuggestionSeanceUiState()
    }

    val verrouillageActif: StateFlow<Boolean> = settingsRepository.lockEnabled
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    fun setVerrouillage(actif: Boolean) {
        viewModelScope.launch { settingsRepository.setLockEnabled(actif) }
    }
}
