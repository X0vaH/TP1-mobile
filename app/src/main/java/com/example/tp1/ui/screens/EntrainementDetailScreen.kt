package com.example.tp1.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import com.example.tp1.R
import com.example.tp1.data.Entrainement
import com.example.tp1.data.TypeActivite
import com.example.tp1.ui.components.ExercicesDetailSection
import com.example.tp1.viewmodel.ConsignesUiState
import com.example.tp1.ui.preview.entrainementsApercu
import com.example.tp1.ui.theme.TrainingApp
import com.example.tp1.ui.components.ConfirmationSuppressionDialog
import com.example.tp1.ui.components.DetailChamp
import com.example.tp1.ui.components.DialoguesSuiviGps
import com.example.tp1.ui.components.SuiviGpsSection
import com.example.tp1.viewmodel.EntrainementDetailUiState
import com.example.tp1.viewmodel.EntrainementDetailViewModel
import com.example.tp1.viewmodel.SuiviUiState
import com.example.tp1.util.formaterDate
import com.example.tp1.util.formaterHeure
import com.example.tp1.util.localeCourante

@Composable
fun EntrainementDetailScreen(
    viewModel: EntrainementDetailViewModel,
    onBack: () -> Unit,
    onModifierClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Les deux permissions de localisation sont demandées ensemble : c'est ce qui permet au système
    // d'offrir le choix précis / approximatif. POST_NOTIFICATIONS (Android 13+) est demandée en même temps,
    // sans empêcher le suivi si elle est refusée.
    val launcherPermissions = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultats ->
        viewModel.onResultatPermissionsLocalisation(
            precise = resultats[Manifest.permission.ACCESS_FINE_LOCATION] == true,
            approximative = resultats[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        )
    }
    val demanderPermissions = {
        val permissions = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        launcherPermissions.launch(permissions.toTypedArray())
    }

    EntrainementDetailContent(
        uiState = uiState,
        onBack = onBack,
        onModifierClick = onModifierClick,
        onCompleteChange = viewModel::basculerComplete,
        onReessayerConsignes = viewModel::reessayerConsignes,
        // On vérifie la permission avant d'utiliser le launcher : une permission peut aussi avoir été retirée
        onDemarrerSuiviClick = {
            val precisionAccordee = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            viewModel.onDemarrerSuivi(precisionAccordee)
        },
        onArreterSuiviClick = viewModel::arreterSuivi,
        onContinuerExplication = {
            viewModel.fermerDialogueSuivi()
            demanderPermissions()
        },
        onReessayerPermissions = {
            viewModel.fermerDialogueSuivi()
            demanderPermissions()
        },
        // Refus : on guide l'utilisateur vers les paramètres de l'application
        onOuvrirParametres = {
            viewModel.fermerDialogueSuivi()
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            )
        },
        onFermerDialogueSuivi = viewModel::fermerDialogueSuivi,
        onRepondreCompletion = viewModel::repondreCompletion,
        onSupprimerClick = viewModel::afficherDialogueSuppression,
        onAnnulerSuppression = viewModel::masquerDialogueSuppression,
        onConfirmerSuppression = {
            viewModel.confirmerSuppression()
            onBack()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntrainementDetailContent(
    uiState: EntrainementDetailUiState,
    onBack: () -> Unit,
    onCompleteChange: () -> Unit,
    onSupprimerClick: () -> Unit,
    onAnnulerSuppression: () -> Unit,
    onConfirmerSuppression: () -> Unit,
    onReessayerConsignes: () -> Unit = {},
    onModifierClick: () -> Unit = {},
    onDemarrerSuiviClick: () -> Unit = {},
    onArreterSuiviClick: () -> Unit = {},
    onContinuerExplication: () -> Unit = {},
    onReessayerPermissions: () -> Unit = {},
    onOuvrirParametres: () -> Unit = {},
    onFermerDialogueSuivi: () -> Unit = {},
    onRepondreCompletion: (Boolean) -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.txt_details)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.retour)
                        )
                    }
                },
                actions = {
                    if (uiState.entrainement != null) {
                        IconButton(onClick = onModifierClick) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = stringResource(R.string.modifier_seance)
                            )
                        }
                        IconButton(onClick = onSupprimerClick) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = stringResource(R.string.supprimer)
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        when {
            uiState.isLoading -> CentreEcran(padding) { CircularProgressIndicator() }
            uiState.entrainement == null -> CentreEcran(padding) {
                Text(stringResource(R.string.entrainement_introuvable))
            }
            else -> DetailCorps(
                entrainement = uiState.entrainement,
                consignes = uiState.consignes,
                suivi = uiState.suivi,
                padding = padding,
                onCompleteChange = onCompleteChange,
                onReessayerConsignes = onReessayerConsignes,
                onDemarrerSuiviClick = onDemarrerSuiviClick,
                onArreterSuiviClick = onArreterSuiviClick
            )
        }
    }

    DialoguesSuiviGps(
        suivi = uiState.suivi,
        onContinuerExplication = onContinuerExplication,
        onReessayer = onReessayerPermissions,
        onOuvrirParametres = onOuvrirParametres,
        onFermerDialogue = onFermerDialogueSuivi,
        onRepondreCompletion = onRepondreCompletion
    )

    if (uiState.afficherDialogueSuppression) {
        uiState.entrainement?.let { entrainement ->
            ConfirmationSuppressionDialog(
                titreEntrainement = entrainement.titre,
                onAnnuler = onAnnulerSuppression,
                onConfirmer = onConfirmerSuppression
            )
        }
    }
}

@Composable
private fun CentreEcran(padding: PaddingValues, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun DetailCorps(
    entrainement: Entrainement,
    consignes: ConsignesUiState,
    suivi: SuiviUiState,
    padding: PaddingValues,
    onCompleteChange: () -> Unit,
    onReessayerConsignes: () -> Unit,
    onDemarrerSuiviClick: () -> Unit,
    onArreterSuiviClick: () -> Unit
) {
    val typeLieu = stringResource(
        if (entrainement.exterieur) R.string.lieu_exterieur else R.string.lieu_interieur
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = entrainement.titre,
            style = MaterialTheme.typography.headlineMedium
        )
        DetailChamp(
            label = stringResource(R.string.label_activite),
            valeur = stringResource(entrainement.activite.labelRes)
        )
        DetailChamp(
            label = stringResource(R.string.label_lieu),
            valeur = stringResource(R.string.lieu_avec_type, entrainement.lieu, typeLieu)
        )
        DetailChamp(
            label = stringResource(R.string.label_intensite),
            valeur = stringResource(R.string.intensite_valeur, entrainement.intensite)
        )
        DetailChamp(
            label = stringResource(R.string.label_notes),
            valeur = entrainement.notes
        )
        RappelDetail(entrainement)
        SuiviGpsSection(
            entrainement = entrainement,
            suivi = suivi,
            onDemarrerClick = onDemarrerSuiviClick,
            onArreterClick = onArreterSuiviClick
        )
        if (entrainement.activite == TypeActivite.MUSCULATION) {
            ExercicesDetailSection(
                exercices = entrainement.exercices,
                consignes = consignes,
                onReessayerClick = onReessayerConsignes
            )
        }
        // Toute la ligne est une seule cible tactile : TalkBack lit « Séance complétée, interrupteur, activé »
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp) // cible tactile d'au moins 48 dp
                .toggleable(
                    value = entrainement.estComplete,
                    role = Role.Switch,
                    onValueChange = { onCompleteChange() }
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.seance_completee),
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = entrainement.estComplete,
                onCheckedChange = null
            )
        }
    }
}

// Date/heure prévue et état du rappel (affichage seulement)
@Composable
private fun RappelDetail(entrainement: Entrainement) {
    val dateHeure = entrainement.dateHeurePrevue
    if (dateHeure == null && !entrainement.rappelActif) return

    val locale = localeCourante()
    val context = LocalContext.current
    if (dateHeure != null) {
        DetailChamp(
            label = stringResource(R.string.fiche_date_heure_prevue),
            valeur = stringResource(
                R.string.formulaire_date_heure_valeur,
                formaterDate(dateHeure, locale),
                formaterHeure(dateHeure, locale, context)
            )
        )
    }
    DetailChamp(
        label = stringResource(R.string.fiche_rappel),
        valeur = stringResource(
            when {
                !entrainement.rappelActif -> R.string.fiche_rappel_inactif
                entrainement.rappelEnvoye -> R.string.fiche_rappel_envoye
                else -> R.string.fiche_rappel_actif
            }
        )
    )
}

@Preview(name = "Clair")
@Preview(name = "Sombre", uiMode = AndroidUiModes.UI_MODE_NIGHT_YES)
@Composable
fun EntrainementDetailPreview() {
    TrainingApp {
        EntrainementDetailContent(
            uiState = EntrainementDetailUiState(
                entrainement = entrainementsApercu.first(),
                isLoading = false
            ),
            onBack = {},
            onCompleteChange = {},
            onSupprimerClick = {},
            onAnnulerSuppression = {},
            onConfirmerSuppression = {}
        )
    }
}

@Preview(name = "Dialogue suppression")
@Composable
fun EntrainementDetailDialoguePreview() {
    TrainingApp {
        EntrainementDetailContent(
            uiState = EntrainementDetailUiState(
                entrainement = entrainementsApercu.first(),
                isLoading = false,
                afficherDialogueSuppression = true
            ),
            onBack = {},
            onCompleteChange = {},
            onSupprimerClick = {},
            onAnnulerSuppression = {},
            onConfirmerSuppression = {}
        )
    }
}

@Preview(name = "Introuvable")
@Composable
fun EntrainementDetailIntrouvablePreview() {
    TrainingApp {
        EntrainementDetailContent(
            uiState = EntrainementDetailUiState(entrainement = null, isLoading = false),
            onBack = {},
            onCompleteChange = {},
            onSupprimerClick = {},
            onAnnulerSuppression = {},
            onConfirmerSuppression = {}
        )
    }
}