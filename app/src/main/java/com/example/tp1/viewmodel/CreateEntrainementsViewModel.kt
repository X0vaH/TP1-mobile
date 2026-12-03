package com.example.tp1.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tp1.BuildConfig
import com.example.tp1.R
import com.example.tp1.data.Entrainement
import com.example.tp1.data.ExerciceSeance
import com.example.tp1.data.TypeActivite
import com.example.tp1.network.ExerciceDTO
import com.example.tp1.repository.IEntrainementRepository
import com.example.tp1.util.ExceptionLocalisee
import com.example.tp1.util.versMessageUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import java.text.NumberFormat
import java.util.Locale

class CreateEntrainementsViewModel(
    private val repository: IEntrainementRepository,
    private val entrainementId: Int? = null,
    // Horloge injectable (tests) : sert à vérifier que la date prévue est dans le futur
    private val maintenant: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateEntrainementsUiState(isLoading = entrainementId != null, estModification = entrainementId != null))

    val uiState = _uiState.asStateFlow()

    private var entrainementOriginal: Entrainement? = null
    private var rechercheJob: Job? = null

    init {
        if (entrainementId != null) {
            viewModelScope.launch {
                try {
                    val seance = repository.obtenirAvecExercices(entrainementId)
                        ?: throw ExceptionLocalisee(R.string.erreur_seance_inexistante)
                    entrainementOriginal = seance
                    _uiState.value = CreateEntrainementsUiState(
                        titre = seance.titre,
                        activite = seance.activite,
                        lieu = seance.lieu,
                        exterieur = seance.exterieur,
                        intensite = seance.intensite,
                        notes = seance.notes,
                        exercices = seance.exercices.map { it.toForm() },
                        dateHeurePrevue = seance.dateHeurePrevue,
                        rappelActif = seance.rappelActif,
                        erreurDateHeure = validerRappel(seance.rappelActif, seance.dateHeurePrevue, maintenant()),
                        estModification = true
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _uiState.update { it.copy(isLoading = false, erreur = e.versMessageUi(R.string.erreur_chargement_seance)) }
                }
            }
        }
    }
    fun modifierTitre(titre: String) {
        _uiState.update {
            it.copy(
                titre = titre,
                erreurTitre = null
            )
        }
    }

    fun modifierActivite(activite: TypeActivite) {
        _uiState.update {
            it.copy(
                activite = activite,
                erreurActivite = null
            )
        }
    }

    fun modifierLieu(lieu:String) {
        _uiState.update {
            it.copy(
                lieu = lieu,
                erreurLieu = null
            )
        }
    }

    fun modifierExterieur(exterieur:Boolean) {
        _uiState.update {
            it.copy(
                exterieur = exterieur,
                erreurLieu = null
            )
        }
    }

    fun modifierIntensite(intensite:Int) {
        _uiState.update {
            it.copy(
                intensite = intensite,
                erreurIntensite = null
            )
        }
    }

    fun modifierNotes(notes:String) {
        _uiState.update {
            it.copy(
                notes = notes,
                erreurNotes = null
            )
        }
    }

    /** Nouvelle date/heure prévue (epoch ms) ou null pour l'effacer. La validation est refaite immédiatement. */
    fun modifierDateHeurePrevue(dateHeure: Long?) {
        _uiState.update {
            it.copy(
                dateHeurePrevue = dateHeure,
                erreurDateHeure = validerRappel(it.rappelActif, dateHeure, maintenant())
            )
        }
    }

    /** Active ou désactive « Me rappeler ». Actif : la date devient obligatoire et doit être dans le futur. */
    fun modifierRappelActif(actif: Boolean) {
        _uiState.update {
            it.copy(
                rappelActif = actif,
                erreurDateHeure = validerRappel(actif, it.dateHeurePrevue, maintenant())
            )
        }
    }

    /** Refait la validation du rappel : le temps passe, une date future peut devenir passée sans action de l'utilisateur. */
    fun revaliderRappel() {
        _uiState.update {
            it.copy(erreurDateHeure = validerRappel(it.rappelActif, it.dateHeurePrevue, maintenant()))
        }
    }

    fun ouvrirRecherche() {
        rechercheJob?.cancel()
        _uiState.update {
            it.copy(recherche = RechercheExerciceUiState(afficherDialogue = true))
        }
    }

    fun fermerRecherche() {
        rechercheJob?.cancel()
        _uiState.update {
            it.copy(recherche = RechercheExerciceUiState())
        }
    }

    fun modifierQueryRecherche(query: String) {
        _uiState.update {
            it.copy(recherche = it.recherche.copy(query = query, erreur = null))
        }
    }

    fun rechercherExercices() {
        val recherche = _uiState.value.recherche
        val query = recherche.query.trim()
        if (query.isEmpty() || recherche.isSearching) return

        _uiState.update {
            it.copy(
                recherche = it.recherche.copy(
                    isSearching = true,
                    rechercheEffectuee = false,
                    erreur = null,
                    resultats = emptyList()
                )
            )
        }
        rechercheJob = viewModelScope.launch {
            repository.rechercherExercicesDepuisApi(query, BuildConfig.API_KEY)
                .onSuccess { exercices ->
                    _uiState.update {
                        it.copy(
                            recherche = it.recherche.copy(
                                isSearching = false,
                                rechercheEffectuee = true,
                                resultats = exercices
                            )
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            recherche = it.recherche.copy(
                                isSearching = false,
                                erreur = e.versMessageUi(R.string.erreur_recherche)
                            )
                        )
                    }
                }
        }
    }

    fun ajouterExercice(exercice: ExerciceDTO) {
        rechercheJob?.cancel()
        _uiState.update {
            it.copy(
                exercices = it.exercices + exercice.toForm(),
                recherche = RechercheExerciceUiState()
            )
        }
    }

    fun retirerExercice(index: Int) {
        _uiState.update {
            it.copy(exercices = it.exercices.filterIndexed { i, _ -> i != index })
        }
    }

    fun modifierSeries(index: Int, series: String) {
        modifierExercice(index) { it.copy(series = series, erreurSeries = null) }
    }

    fun modifierRepetitions(index: Int, repetitions: String) {
        modifierExercice(index) { it.copy(repetitions = repetitions, erreurRepetitions = null) }
    }

    fun modifierCharge(index: Int, charge: String) {
        modifierExercice(index) { it.copy(charge = charge, erreurCharge = null) }
    }

    private fun modifierExercice(index: Int, modification: (ExerciceFormUiState) -> ExerciceFormUiState) {
        _uiState.update {
            it.copy(
                exercices = it.exercices.mapIndexed { i, exercice ->
                    if (i == index) modification(exercice) else exercice
                }
            )
        }
    }

    fun creerEntrainement(onSuccess: ()-> Unit) {
        val state = _uiState.value

        if (state.isSaving || state.isLoading || (entrainementId != null && entrainementOriginal == null)) return

        var formulaireValide = true

        if (state.titre.trim().length < 3) {
            _uiState.update {
                it.copy(erreurTitre = R.string.error_title)
            }
            formulaireValide = false
        }

        if (state.lieu.isBlank()) {
            _uiState.update {
                it.copy(erreurLieu = R.string.erreur_location)
            }
            formulaireValide = false
        }

        if (state.intensite !in 1..10) {
            _uiState.update {
                it.copy(erreurIntensite = R.string.error_intensity)
            }
            formulaireValide = false
        }
        if (state.activite == null) {
            _uiState.update {
                it.copy(erreurActivite = R.string.error_activity_type)
            }
            formulaireValide = false
        }
        // Les exercices ne concernent que les séances de musculation
        val exercices = if (state.activite == TypeActivite.MUSCULATION) state.exercices else emptyList()
        val exercicesValides = exercices.map { it.valider() }
        if (exercicesValides.any { it.erreurSeries != null || it.erreurRepetitions != null || it.erreurCharge != null }) {
            _uiState.update { it.copy(exercices = exercicesValides) }
            formulaireValide = false
        }

        // Revérifiée au moment d'enregistrer, car le temps a pu passer depuis le choix de la date
        val erreurDateHeure = validerRappel(state.rappelActif, state.dateHeurePrevue, maintenant())
        if (erreurDateHeure != null) {
            _uiState.update { it.copy(erreurDateHeure = erreurDateHeure) }
            formulaireValide = false
        }

        if (!formulaireValide) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, erreur = null) }

            try {
                val seance = Entrainement(
                    id = entrainementId ?: -1,
                    titre = state.titre.trim(),
                    activite = state.activite!!,
                    lieu = state.lieu.trim(),
                    exterieur = state.exterieur,
                    intensite = state.intensite,
                    notes = state.notes,
                    exercices = exercices.map { it.toModel() },
                    // Le repository remet lui-même rappelEnvoye à false si la date change ou si le rappel est réactivé
                    dateHeurePrevue = state.dateHeurePrevue,
                    rappelActif = state.rappelActif
                )
                if (entrainementId == null) {
                    repository.ajouter(seance)
                } else {
                    repository.modifier(seance)
                }
                _uiState.update { it.copy(isSaving = false) }
                onSuccess()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        erreur = e.versMessageUi(R.string.erreur_enregistrement)
                    )
                }
            }
        }
    }
}

private fun ExerciceSeance.toForm(): ExerciceFormUiState {
    return ExerciceFormUiState(
        idExterne = idExterne,
        nom = nom,
        cible = cible,
        equipement = equipement,
        series = series.toString(),
        repetitions = repetitions.toString(),
        // Séparateur décimal de la région (62,5 en français, 62.5 en anglais); la validation accepte les deux
        charge = NumberFormat.getNumberInstance(Locale.getDefault())
            .apply { isGroupingUsed = false; maximumFractionDigits = 2 }
            .format(charge)
    )
}

private fun ExerciceDTO.toForm(): ExerciceFormUiState {
    return ExerciceFormUiState(
        idExterne = id,
        nom = name,
        cible = target,
        equipement = equipment
    )
}

private fun ExerciceFormUiState.valider(): ExerciceFormUiState {
    return copy(
        erreurSeries = if (!seriesValides) R.string.erreur_series else null,
        erreurRepetitions = if (!repetitionsValides) R.string.erreur_repetitions else null,
        erreurCharge = if (!chargeValide) R.string.erreur_charge else null
    )
}

/**
 * Règle du rappel (fonction pure) : si le rappel est actif, la date/heure est obligatoire et doit être dans le futur.
 * Sans rappel, la date est facultative et peut être passée. Retourne le message d'erreur ou null.
 */
@StringRes
fun validerRappel(rappelActif: Boolean, dateHeurePrevue: Long?, maintenant: Long): Int? = when {
    !rappelActif -> null
    dateHeurePrevue == null -> R.string.erreur_rappel_date_requise
    dateHeurePrevue <= maintenant -> R.string.erreur_rappel_date_passee
    else -> null
}

private fun ExerciceFormUiState.toModel(): ExerciceSeance {
    return ExerciceSeance(
        idExterne = idExterne,
        nom = nom,
        cible = cible,
        equipement = equipement,
        series = series.toInt(),
        repetitions = repetitions.toInt(),
        charge = charge.replace(',', '.').toDouble()
    )
}
