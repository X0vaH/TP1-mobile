package com.example.tp1.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.text.input.KeyboardType
import com.example.tp1.ui.components.RechercheExerciceDialog
import com.example.tp1.viewmodel.ExerciceFormUiState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.tp1.ui.components.ExplicationPermissionRappelDialog
import com.example.tp1.ui.components.RappelSection
import com.example.tp1.ui.components.doitDemanderPermissionNotifications
import com.example.tp1.ui.components.memoriserPermissionNotificationsDemandee
import com.example.tp1.ui.components.notificationsAutorisees
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tp1.R
import com.example.tp1.data.TypeActivite
import com.example.tp1.ui.theme.TrainingApp
import com.example.tp1.viewmodel.CreateEntrainementsUiState
import com.example.tp1.viewmodel.CreateEntrainementsViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEntrainementScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit,
    onEntrainementCreated: () -> Unit,
    viewModel: CreateEntrainementsViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Rappels : état des notifications relu à chaque retour à l'écran (l'utilisateur a pu changer les paramètres)
    var notificationsOk by remember { mutableStateOf(notificationsAutorisees(context)) }
    LifecycleResumeEffect(Unit) {
        notificationsOk = notificationsAutorisees(context)
        onPauseOrDispose { }
    }
    // Explication affichée avant la demande système (jamais au démarrage : seulement quand on active le rappel)
    var afficherExplicationPermission by rememberSaveable { mutableStateOf(false) }
    val launcherPermissionNotifications = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        // En cas de refus, l'avertissement sous l'interrupteur informe que le rappel ne s'affichera pas
        notificationsOk = notificationsAutorisees(context)
    }

    // Validation en temps réel : quand l'heure prévue est atteinte, la date devient « passée » sans action de l'utilisateur
    LaunchedEffect(uiState.rappelActif, uiState.dateHeurePrevue) {
        val dateHeure = uiState.dateHeurePrevue
        if (uiState.rappelActif && dateHeure != null) {
            val restant = dateHeure - System.currentTimeMillis()
            if (restant > 0) {
                delay(restant + 1)
                viewModel.revaliderRappel()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (uiState.estModification) R.string.modifier_seance else R.string.creer_entrainement_cd)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.retour)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        CreateEntrainementContent(
            uiState = uiState,
            modifier = modifier.padding(innerPadding),
            onTitreChange = viewModel::modifierTitre,
            onSaveClick = {
                viewModel.creerEntrainement(onEntrainementCreated)
            },
            onActiviteChange = viewModel::modifierActivite,
            onLieuChange = viewModel::modifierLieu,
            onExterieurChange = viewModel::modifierExterieur,
            onIntensiteChange = viewModel::modifierIntensite,
            onNotesChange = viewModel::modifierNotes,
            onAjouterExerciceClick = viewModel::ouvrirRecherche,
            onRetirerExercice = viewModel::retirerExercice,
            onSeriesChange = viewModel::modifierSeries,
            onRepetitionsChange = viewModel::modifierRepetitions,
            onChargeChange = viewModel::modifierCharge,
            onDateHeurePrevueChange = viewModel::modifierDateHeurePrevue,
            onRappelActifChange = { actif ->
                // Le rappel est activé même si la permission est refusée ensuite (il ne s'affichera simplement pas)
                viewModel.modifierRappelActif(actif)
                if (actif && doitDemanderPermissionNotifications(context)) {
                    afficherExplicationPermission = true
                }
            },
            notificationsAutorisees = notificationsOk,
            onOuvrirParametresNotifications = {
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                } else {
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                }
                context.startActivity(intent)
            }
        )
    }

    if (afficherExplicationPermission) {
        ExplicationPermissionRappelDialog(
            onContinuer = {
                afficherExplicationPermission = false
                memoriserPermissionNotificationsDemandee(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    launcherPermissionNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            // Annulation : le rappel reste actif, l'avertissement sous l'interrupteur est affiché
            onAnnuler = {
                afficherExplicationPermission = false
                memoriserPermissionNotificationsDemandee(context)
            }
        )
    }

    if (uiState.recherche.afficherDialogue) {
        RechercheExerciceDialog(
            uiState = uiState.recherche,
            onQueryChange = viewModel::modifierQueryRecherche,
            onRechercherClick = viewModel::rechercherExercices,
            onExerciceClick = viewModel::ajouterExercice,
            onDismiss = viewModel::fermerRecherche
        )
    }
}

@Composable
private fun ExercicesSection(
    exercices: List<ExerciceFormUiState>,
    onAjouterClick: () -> Unit,
    onRetirerClick: (Int) -> Unit,
    onSeriesChange: (Int, String) -> Unit,
    onRepetitionsChange: (Int, String) -> Unit,
    onChargeChange: (Int, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.exercices_titre),
            style = MaterialTheme.typography.titleMedium
        )

        if (exercices.isEmpty()) {
            Text(stringResource(R.string.aucun_exercice))
        }

        exercices.forEachIndexed { index, exercice ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = exercice.nom,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onRetirerClick(index) }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = stringResource(R.string.retirer_exercice, exercice.nom)
                            )
                        }
                    }
                    ChampsExercice(
                        exercice = exercice,
                        onSeriesChange = { onSeriesChange(index, it) },
                        onRepetitionsChange = { onRepetitionsChange(index, it) },
                        onChargeChange = { onChargeChange(index, it) }
                    )
                    listOfNotNull(
                        exercice.erreurSeries,
                        exercice.erreurRepetitions,
                        exercice.erreurCharge
                    ).forEach {
                        Text(
                            text = stringResource(it),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        OutlinedButton(onClick = onAjouterClick) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text(stringResource(R.string.ajouter_exercice))
        }
    }
}

/**
 * Champs Séries / Répétitions / Charge.
 * Côte à côte normalement, mais empilés quand la police est agrandie pour éviter que les libellés soient tronqués.
 */
@Composable
private fun ChampsExercice(
    exercice: ExerciceFormUiState,
    onSeriesChange: (String) -> Unit,
    onRepetitionsChange: (String) -> Unit,
    onChargeChange: (String) -> Unit
) {
    val policeAgrandie = LocalDensity.current.fontScale > SEUIL_POLICE_AGRANDIE
    val champs: @Composable (Modifier) -> Unit = { champModifier ->
        OutlinedTextField(
            value = exercice.series,
            onValueChange = onSeriesChange,
            label = { Text(stringResource(R.string.label_series)) },
            isError = exercice.erreurSeries != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = champModifier
        )
        OutlinedTextField(
            value = exercice.repetitions,
            onValueChange = onRepetitionsChange,
            label = { Text(stringResource(R.string.label_repetitions)) },
            isError = exercice.erreurRepetitions != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = champModifier
        )
        OutlinedTextField(
            value = exercice.charge,
            onValueChange = onChargeChange,
            label = { Text(stringResource(R.string.label_charge)) },
            isError = exercice.erreurCharge != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = champModifier
        )
    }
    if (policeAgrandie) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            champs(Modifier.fillMaxWidth())
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            champs(Modifier.weight(1f))
        }
    }
}

private const val SEUIL_POLICE_AGRANDIE = 1.3f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEntrainementContent(
    uiState: CreateEntrainementsUiState,
    modifier: Modifier = Modifier,
    onTitreChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onActiviteChange: (TypeActivite) -> Unit,
    onLieuChange: (String) -> Unit,
    onExterieurChange: (Boolean) -> Unit,
    onIntensiteChange: (Int) -> Unit,
    onNotesChange: (String) -> Unit,
    onAjouterExerciceClick: () -> Unit,
    onRetirerExercice: (Int) -> Unit,
    onSeriesChange: (Int, String) -> Unit,
    onRepetitionsChange: (Int, String) -> Unit,
    onChargeChange: (Int, String) -> Unit,
    onDateHeurePrevueChange: (Long?) -> Unit = {},
    onRappelActifChange: (Boolean) -> Unit = {},
    notificationsAutorisees: Boolean = true,
    onOuvrirParametresNotifications: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator()
            return@Column
        }
        // Titre
        OutlinedTextField(
            value = uiState.titre,
            onValueChange = onTitreChange,
            label = { Text(stringResource(R.string.titre_form_lbl)) },
            isError = uiState.erreurTitre != null,
            supportingText = {
                uiState.erreurTitre?.let { Text(stringResource(it)) }
            },
            modifier = Modifier.fillMaxWidth()
        )

        // Activité Dropdown
        var dropDownExpanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = dropDownExpanded,
            onExpandedChange = { dropDownExpanded = !dropDownExpanded }
        ) {
            OutlinedTextField(
                value = uiState.activite?.let { stringResource(it.labelRes) } ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.activite_form_lbl)) },
                isError = uiState.erreurActivite != null,
                supportingText = {
                    uiState.erreurActivite?.let { Text(stringResource(it)) }
                },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(dropDownExpanded) },
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = dropDownExpanded,
                onDismissRequest = { dropDownExpanded = false }
            ) {
                TypeActivite.entries.forEach { activite ->
                    DropdownMenuItem(
                        text = { Text(stringResource(activite.labelRes)) },
                        onClick = {
                            onActiviteChange(activite)
                            dropDownExpanded = false
                        }
                    )
                }
            }
        }

        // Lieu
        OutlinedTextField(
            value = uiState.lieu,
            onValueChange = onLieuChange,
            label = { Text(stringResource(R.string.lieu_form_lbl)) },
            isError = uiState.erreurLieu != null,
            supportingText = {
                uiState.erreurLieu?.let { Text(stringResource(it)) }
            },
            modifier = Modifier.fillMaxWidth()
        )

        // Location Type (Extérieur / Intérieur)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = uiState.exterieur,
                onClick = { onExterieurChange(true) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) { Text(stringResource(R.string.lieu_exterieur)) }

            SegmentedButton(
                selected = !uiState.exterieur,
                onClick = { onExterieurChange(false) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) { Text(stringResource(R.string.lieu_interieur)) }
        }

        // Intensité
        Text(
            stringResource(R.string.intensite_form_lbl, uiState.intensite),
            style = MaterialTheme.typography.labelLarge
        )
        // TalkBack annonce « Intensité » suivi de la valeur du curseur
        val libelleIntensite = stringResource(R.string.label_intensite)
        Slider(
            value = uiState.intensite.toFloat(),
            onValueChange = { onIntensiteChange(it.roundToInt()) },
            valueRange = 1f..10f,
            steps = 8,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = libelleIntensite }
        )

        uiState.erreurIntensite?.let {
            Text(stringResource(it), color = MaterialTheme.colorScheme.error)
        }

        // Date et heure prévues + rappel
        RappelSection(
            dateHeurePrevue = uiState.dateHeurePrevue,
            rappelActif = uiState.rappelActif,
            erreurDateHeure = uiState.erreurDateHeure,
            notificationsAutorisees = notificationsAutorisees,
            onDateHeureChange = onDateHeurePrevueChange,
            onRappelActifChange = onRappelActifChange,
            onOuvrirParametresNotifications = onOuvrirParametresNotifications
        )

        // Notes
        OutlinedTextField(
            value = uiState.notes,
            onValueChange = onNotesChange,
            label = { Text(stringResource(R.string.label_notes)) },
            isError = uiState.erreurNotes != null,
            supportingText = {
                uiState.erreurNotes?.let { Text(stringResource(it)) }
            },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth()
        )

        // Exercices (séances de musculation seulement)
        if (uiState.activite == TypeActivite.MUSCULATION) {
            ExercicesSection(
                exercices = uiState.exercices,
                onAjouterClick = onAjouterExerciceClick,
                onRetirerClick = onRetirerExercice,
                onSeriesChange = onSeriesChange,
                onRepetitionsChange = onRepetitionsChange,
                onChargeChange = onChargeChange
            )
        }

        // Bouton désactivé tant qu'une règle du formulaire (TP1 + rappel) n'est pas respectée
        Button(
            onClick = onSaveClick,
            enabled = uiState.peutEnregistrer,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text(stringResource(if (uiState.estModification) R.string.enregistrer_modifications else R.string.creer_form_btn_txt))
        }

        // Global Error Message
        uiState.erreur?.let {
            Text(
                text = stringResource(R.string.erreur_form_lbl, it.resoudre()),
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Preview(uiMode = AndroidUiModes.UI_MODE_NIGHT_NO)
@Composable
fun CreateEntrainementScreenPreview() {
    TrainingApp {
        CreateEntrainementContent(
            uiState = CreateEntrainementsUiState(
                titre = "Course matinale",
                activite = TypeActivite.COURSE,
                lieu = "Parc",
                exterieur = true,
                intensite = 6,
                notes = "Belle sortie",
                dateHeurePrevue = System.currentTimeMillis() + 86_400_000L,
                rappelActif = true
            ),
            onTitreChange = {},
            onSaveClick = {},
            onActiviteChange = {},
            onLieuChange = {},
            onExterieurChange = {},
            onIntensiteChange = {},
            onNotesChange = {},
            onAjouterExerciceClick = {},
            onRetirerExercice = {},
            onSeriesChange = { _, _ -> },
            onRepetitionsChange = { _, _ -> },
            onChargeChange = { _, _ -> }
        )
    }
}