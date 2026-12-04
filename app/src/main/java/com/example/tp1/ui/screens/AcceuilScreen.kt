package com.example.tp1.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tp1.R
import com.example.tp1.ui.components.BoutonLangue
import com.example.tp1.ui.components.LangueApp
import com.example.tp1.ui.components.ProchaineSeanceCard
import com.example.tp1.ui.components.SuggestionSeanceDialog
import com.example.tp1.ui.components.ToggleAuthentification
import com.example.tp1.ui.components.changerLangueApp
import com.example.tp1.ui.preview.entrainementsApercu
import com.example.tp1.ui.theme.TrainingApp
import com.example.tp1.util.BiometricAuthManager
import com.example.tp1.util.formaterPourcentage
import com.example.tp1.util.localeCourante
import com.example.tp1.viewmodel.AccueilUiState
import com.example.tp1.viewmodel.AccueilViewModel
import com.example.tp1.viewmodel.SuggestionSeanceUiState

@Composable
fun AccueilScreen(
    viewModel: AccueilViewModel,
    onSeanceClick: (Int) -> Unit,
    onListClick: () -> Unit,
    onCreerClick: () -> Unit
) {
    // Collecté avec le cycle de vie : l'écoute du capteur s'arrête dès que le tableau de bord n'est plus visible.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val verrouillageActif by viewModel.verrouillageActif.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val biometricAuthManager = remember(context) {
        BiometricAuthManager(context as FragmentActivity)
    }
    val titre = stringResource(R.string.lancement_verification_bio_titre)
    val sousTitre = stringResource(R.string.lancement_authentification_subtitle)
    val messageEchec = stringResource(R.string.verrouillage_non_active)
    AccueilContent(
        uiState = uiState,
        verrouillageActif = verrouillageActif,
        onSeanceClick = onSeanceClick,
        onListClick = onListClick,
        onCreerClick = onCreerClick,
        onSurprenezMoiClick = viewModel::suggerer,
        onFermerSuggestion = viewModel::fermerSuggestion,
        onLangueChoisie = ::changerLangueApp,
        onAuthChoisie = { voulu ->
            if (voulu) {
                // Activer le verrouillage exige d'abord une authentification réussie
                biometricAuthManager.authenticate(
                    title = titre,
                    subtitle = sousTitre,
                    onSuccess = { viewModel.setVerrouillage(true) },
                    // Échec ou annulation : le verrouillage reste désactivé et l'utilisateur en est informé
                    onError = { _, _ ->
                        Toast.makeText(context, messageEchec, Toast.LENGTH_LONG).show()
                    }
                )
            } else {
                viewModel.setVerrouillage(false)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccueilContent(
    uiState: AccueilUiState,
    verrouillageActif: Boolean = false,
    onSeanceClick: (Int) -> Unit,
    onListClick: () -> Unit,
    onCreerClick: () -> Unit,
    onSurprenezMoiClick: () -> Unit,
    onFermerSuggestion: () -> Unit,
    onLangueChoisie: (LangueApp) -> Unit = {},
    onAuthChoisie: (Boolean) -> Unit
) {
    if (uiState.suggestion.dialogueVisible) {
        SuggestionSeanceDialog(
            suggestion = uiState.suggestion.suggestion,
            onVoirFiche = { id ->
                onFermerSuggestion()
                onSeanceClick(id)
            },
            onFermer = onFermerSuggestion
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    BoutonLangue(onLangueChoisie = onLangueChoisie)
                    ToggleAuthentification(
                        checked = verrouillageActif,
                        onToggleChange = onAuthChoisie
                    )
                }
            )
        }
    ) { padding ->
        when {
            uiState.isLoading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                val descriptionChargement = stringResource(R.string.chargement_cd)
                CircularProgressIndicator(
                    modifier = Modifier.semantics { contentDescription = descriptionChargement }
                )
            }

            uiState.errorMessage != null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) { Text(stringResource(R.string.erreur_chargement, uiState.errorMessage.resoudre())) }

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    // Le pluriel dépend du nombre total de séances
                    text = pluralStringResource(
                        R.plurals.compteur_seances,
                        uiState.totalSeances,
                        uiState.seancesCompletees,
                        uiState.totalSeances
                    ),
                    style = MaterialTheme.typography.titleLarge
                )

                LinearProgressIndicator(
                    progress = { uiState.progression },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    stringResource(
                        R.string.pourcentage_progression,
                        formaterPourcentage(uiState.progression, localeCourante())
                    )
                )

                Text(
                    text = stringResource(R.string.titre_prochaine_seance),
                    style = MaterialTheme.typography.titleMedium
                )
                if (uiState.prochaineSeance != null) {
                    ProchaineSeanceCard(
                        entrainement = uiState.prochaineSeance,
                        onClick = { onSeanceClick(uiState.prochaineSeance.id) }
                    )
                } else {
                    Text(stringResource(R.string.aucune_seance_a_venir))
                }

                TextButton(onClick = onListClick) {
                    Text(stringResource(R.string.tous_les_entrainements))
                }

                Button(
                    onClick = onCreerClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.creer_entrainement_cd))
                }

                // Toujours présent : même suggestion que la secousse, y compris sans accéléromètre.
                OutlinedButton(
                    onClick = onSurprenezMoiClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.surprenez_moi))
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
fun AccueilPreview() {
    TrainingApp {
        AccueilContent(
            uiState = AccueilUiState(
                totalSeances = 3,
                seancesCompletees = 1,
                prochaineSeance = entrainementsApercu.first(),
                isLoading = false
            ),
            onSeanceClick = {},
            onListClick = {},
            onCreerClick = {},
            onSurprenezMoiClick = {},
            onFermerSuggestion = {},
            verrouillageActif = true,
            onLangueChoisie = {},
            onAuthChoisie = { }
        )
    }
}

@PreviewLightDark
@Composable
fun AccueilToutCompletePreview() {
    TrainingApp {
        AccueilContent(
            uiState = AccueilUiState(
                totalSeances = 3,
                seancesCompletees = 3,
                prochaineSeance = null,
                isLoading = false,
                suggestion = SuggestionSeanceUiState(dialogueVisible = true)
            ),
            onSeanceClick = {},
            onListClick = {},
            onCreerClick = {},
            onSurprenezMoiClick = {},
            onFermerSuggestion = {},
            verrouillageActif = true,
            onLangueChoisie = {},
            onAuthChoisie = { }
        )
    }
}