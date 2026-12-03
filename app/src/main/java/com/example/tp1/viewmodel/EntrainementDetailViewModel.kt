package com.example.tp1.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tp1.BuildConfig
import com.example.tp1.R
import com.example.tp1.repository.IEntrainementRepository
import com.example.tp1.util.versMessageUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ViewModel de la fiche détaillée d'une séance uniquement.
@OptIn(ExperimentalCoroutinesApi::class)
class EntrainementDetailViewModel(
    private val repository: IEntrainementRepository,
    private val entrainementId: Int
) : ViewModel() {

    private val _afficherDialogueSuppression = MutableStateFlow(false)
    private val _consignes = MutableStateFlow(ConsignesUiState())
    private val _reessaiConsignes = MutableStateFlow(0)

    // La séance est lue avec ses exercices
    private val entrainementFlow = repository.observerAvecExercices(entrainementId)
        .catch { emit(null) }

    // Les consignes ne sont rechargées que si la liste des exercices change (pas à chaque modification de la séance)
    private val idsExercicesFlow = entrainementFlow
        .map { entrainement -> entrainement?.exercices?.map { it.idExterne }?.filter { it.isNotBlank() }?.distinct().orEmpty() }
        .distinctUntilChanged()

    init {
        viewModelScope.launch {
            combine(idsExercicesFlow, _reessaiConsignes) { ids, _ -> ids }
                .collectLatest { ids -> chargerConsignes(ids) }
        }
    }

    val uiState: StateFlow<EntrainementDetailUiState> = combine(
        entrainementFlow, _afficherDialogueSuppression, _consignes
    ) { entrainement, dialogue, consignes ->
        EntrainementDetailUiState(
            entrainement = entrainement,
            isLoading = false,
            afficherDialogueSuppression = dialogue,
            consignes = consignes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EntrainementDetailUiState(isLoading = true)
    )

    fun basculerComplete() {
        viewModelScope.launch { repository.basculerComplete(entrainementId) }
    }

    fun reessayerConsignes() { _reessaiConsignes.update { it + 1 } }

    private suspend fun chargerConsignes(idsExercices: List<String>) {
        // Les consignes déjà chargées sont conservées
        val manquants = idsExercices.filter { it !in _consignes.value.consignes }
        if (manquants.isEmpty()) {
            _consignes.update { it.copy(isLoading = false, erreur = null) }
            return
        }

        _consignes.update { it.copy(isLoading = true, erreur = null) }
        try {
            for (idExercice in manquants) {
                repository.obtenirConsignesExercice(idExercice, BuildConfig.API_KEY)
                    .onSuccess { exercice ->
                        _consignes.update {
                            it.copy(consignes = it.consignes + (idExercice to exercice.instructions))
                        }
                    }
                    .onFailure { e ->
                        _consignes.update { it.copy(erreur = e.versMessageUi(R.string.erreur_chargement_exercice)) }
                        // On s'arrête au premier échec : le bouton Réessayer reprend les consignes manquantes
                        return
                    }
            }
        } finally {
            _consignes.update { it.copy(isLoading = false) }
        }
    }

    fun afficherDialogueSuppression() { _afficherDialogueSuppression.value = true }
    fun masquerDialogueSuppression() { _afficherDialogueSuppression.value = false }

    fun confirmerSuppression() {
        _afficherDialogueSuppression.value = false
        viewModelScope.launch { repository.supprimer(entrainementId) }
    }
}
