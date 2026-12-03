package com.example.tp1.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tp1.BuildConfig
import com.example.tp1.R
import com.example.tp1.repository.IEntrainementRepository
import com.example.tp1.repository.ISuiviRepository
import com.example.tp1.service.IControleurSuivi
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
    private val suiviRepository: ISuiviRepository,
    private val controleurSuivi: IControleurSuivi,
    private val entrainementId: Int
) : ViewModel() {

    private val _afficherDialogueSuppression = MutableStateFlow(false)
    private val _consignes = MutableStateFlow(ConsignesUiState())
    private val _reessaiConsignes = MutableStateFlow(0)
    private val _dialogueSuivi = MutableStateFlow<DialogueSuivi?>(null)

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

    // Le suivi vient du repository partagé avec le service : l'écran ne communique jamais avec le service.
    // Cet état survit à une rotation puisqu'il n'est pas lié à l'écran.
    private val suiviFlow = combine(
        suiviRepository.etat, suiviRepository.suiviTermine, _dialogueSuivi
    ) { etat, termine, dialogue ->
        val pourCetteSeance = etat.entrainementId == entrainementId
        SuiviUiState(
            actif = pourCetteSeance,
            autreSuiviActif = etat.actif && !pourCetteSeance,
            dureeSecondes = if (pourCetteSeance) etat.dureeSecondes else 0,
            distanceMetres = if (pourCetteSeance) etat.distanceMetres else 0f,
            dialogue = dialogue,
            proposerCompletion = termine == entrainementId
        )
    }

    val uiState: StateFlow<EntrainementDetailUiState> = combine(
        entrainementFlow, _afficherDialogueSuppression, _consignes, suiviFlow
    ) { entrainement, dialogue, consignes, suivi ->
        EntrainementDetailUiState(
            entrainement = entrainement,
            isLoading = false,
            afficherDialogueSuppression = dialogue,
            consignes = consignes,
            suivi = suivi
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

    // --- Suivi GPS ---

    // [precisionAccordee] : la permission de localisation précise est déjà accordée (vérifiée par l'écran).
    fun onDemarrerSuivi(precisionAccordee: Boolean) {
        if (precisionAccordee) {
            demarrerSuivi()
        } else {
            // On explique pourquoi avant de demander les permissions
            _dialogueSuivi.value = DialogueSuivi.EXPLICATION
        }
    }

    // Résultat de la demande de permissions (précise, approximative)
    fun onResultatPermissionsLocalisation(precise: Boolean, approximative: Boolean) {
        when {
            precise -> {
                _dialogueSuivi.value = null
                demarrerSuivi()
            }
            approximative -> _dialogueSuivi.value = DialogueSuivi.PRECISION_REQUISE
            else -> _dialogueSuivi.value = DialogueSuivi.REFUSEE
        }
    }

    fun fermerDialogueSuivi() { _dialogueSuivi.value = null }

    fun arreterSuivi() { controleurSuivi.arreter() }

    private fun demarrerSuivi() {
        viewModelScope.launch {
            val entrainement = repository.obtenirParId(entrainementId)
            // Séance extérieure non complétée, et un seul suivi actif à la fois
            if (suiviRepository.etat.value.actif || entrainement == null ||
                !entrainement.exterieur || entrainement.estComplete
            ) return@launch
            controleurSuivi.demarrer(entrainementId)
        }
    }

    // Réponse à la proposition de marquer la séance comme complétée
    fun repondreCompletion(marquerComplete: Boolean) {
        suiviRepository.acquitterFin()
        if (marquerComplete) {
            viewModelScope.launch {
                val entrainement = repository.obtenirParId(entrainementId)
                if (entrainement != null && !entrainement.estComplete) repository.basculerComplete(entrainementId)
            }
        }
    }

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
