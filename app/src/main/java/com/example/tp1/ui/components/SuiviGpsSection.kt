package com.example.tp1.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.tp1.R
import com.example.tp1.data.Entrainement
import com.example.tp1.ui.preview.entrainementsApercu
import com.example.tp1.ui.theme.TrainingApp
import com.example.tp1.util.formaterDistance
import com.example.tp1.util.formaterDuree
import com.example.tp1.util.localeCourante
import com.example.tp1.viewmodel.DialogueSuivi
import com.example.tp1.viewmodel.SuiviUiState

// Section « Suivi GPS » de la fiche : démarrage, valeurs en direct et dernier résultat enregistré.
@Composable
fun SuiviGpsSection(
    entrainement: Entrainement,
    suivi: SuiviUiState,
    onDemarrerClick: () -> Unit,
    onArreterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val distanceKm = entrainement.distanceParcourueKm
    val dureeSecondes = entrainement.dureeReelleSecondes
    val aUnResultat = distanceKm != null && dureeSecondes != null
    val peutDemarrer = entrainement.exterieur && !entrainement.estComplete
    if (!suivi.actif && !peutDemarrer && !aUnResultat) return

    val locale = localeCourante()
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.suivi_titre),
            style = MaterialTheme.typography.titleMedium
        )

        if (suivi.actif) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.suivi_duree_valeur, formaterDuree(suivi.dureeSecondes.toInt())),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = stringResource(
                            R.string.suivi_distance_valeur,
                            formaterDistance(suivi.distanceMetres / 1000f, locale, context)
                        ),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            Button(onClick = onArreterClick, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.suivi_arreter))
            }
        } else if (peutDemarrer) {
            Button(
                onClick = onDemarrerClick,
                enabled = !suivi.autreSuiviActif,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.suivi_demarrer))
            }
            if (suivi.autreSuiviActif) {
                Text(
                    text = stringResource(R.string.suivi_autre_actif),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (distanceKm != null && dureeSecondes != null) {
            DetailChamp(
                label = stringResource(R.string.suivi_dernier_resultat_label),
                valeur = stringResource(
                    R.string.suivi_dernier_resultat,
                    formaterDistance(distanceKm, locale, context),
                    formaterDuree(dureeSecondes)
                )
            )
        }
    }
}

// Dialogues du parcours des permissions et de la fin du suivi.
@Composable
fun DialoguesSuiviGps(
    suivi: SuiviUiState,
    onContinuerExplication: () -> Unit,
    onReessayer: () -> Unit,
    onOuvrirParametres: () -> Unit,
    onFermerDialogue: () -> Unit,
    onRepondreCompletion: (Boolean) -> Unit
) {
    when (suivi.dialogue) {
        DialogueSuivi.EXPLICATION -> AlertDialog(
            onDismissRequest = onFermerDialogue,
            title = { Text(stringResource(R.string.suivi_explication_titre)) },
            text = { Text(stringResource(R.string.suivi_explication_message)) },
            confirmButton = {
                TextButton(onClick = onContinuerExplication) {
                    Text(stringResource(R.string.continuer))
                }
            },
            dismissButton = {
                TextButton(onClick = onFermerDialogue) {
                    Text(stringResource(R.string.annuler))
                }
            }
        )

        DialogueSuivi.PRECISION_REQUISE -> AlertDialog(
            onDismissRequest = onFermerDialogue,
            title = { Text(stringResource(R.string.suivi_precision_titre)) },
            text = { Text(stringResource(R.string.suivi_precision_message)) },
            confirmButton = {
                TextButton(onClick = onReessayer) {
                    Text(stringResource(R.string.reessayer))
                }
            },
            dismissButton = {
                TextButton(onClick = onFermerDialogue) {
                    Text(stringResource(R.string.annuler))
                }
            }
        )

        DialogueSuivi.REFUSEE -> AlertDialog(
            onDismissRequest = onFermerDialogue,
            title = { Text(stringResource(R.string.suivi_refuse_titre)) },
            text = { Text(stringResource(R.string.suivi_refuse_message)) },
            confirmButton = {
                TextButton(onClick = onOuvrirParametres) {
                    Text(stringResource(R.string.parametres))
                }
            },
            dismissButton = {
                TextButton(onClick = onFermerDialogue) {
                    Text(stringResource(R.string.fermer))
                }
            }
        )

        null -> Unit
    }

    if (suivi.proposerCompletion) {
        AlertDialog(
            onDismissRequest = { onRepondreCompletion(false) },
            title = { Text(stringResource(R.string.suivi_termine_titre)) },
            text = { Text(stringResource(R.string.suivi_termine_message)) },
            confirmButton = {
                TextButton(onClick = { onRepondreCompletion(true) }) {
                    Text(stringResource(R.string.oui))
                }
            },
            dismissButton = {
                TextButton(onClick = { onRepondreCompletion(false) }) {
                    Text(stringResource(R.string.non))
                }
            }
        )
    }
}

@PreviewLightDark
@Composable
fun SuiviGpsSectionPreview() {
    TrainingApp {
        SuiviGpsSection(
            entrainement = entrainementsApercu.first(),
            suivi = SuiviUiState(),
            onDemarrerClick = {},
            onArreterClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@PreviewLightDark
@Composable
fun SuiviGpsSectionActifPreview() {
    TrainingApp {
        SuiviGpsSection(
            entrainement = entrainementsApercu.first(),
            suivi = SuiviUiState(actif = true, dureeSecondes = 754, distanceMetres = 2310f),
            onDemarrerClick = {},
            onArreterClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@PreviewLightDark
@Composable
fun SuiviGpsSectionResultatPreview() {
    TrainingApp {
        SuiviGpsSection(
            entrainement = entrainementsApercu.first().copy(
                estComplete = true,
                distanceParcourueKm = 5.2f,
                dureeReelleSecondes = 1835
            ),
            suivi = SuiviUiState(),
            onDemarrerClick = {},
            onArreterClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@PreviewLightDark
@Composable
fun DialogueSuiviExplicationPreview() {
    TrainingApp {
        DialoguesSuiviGps(
            suivi = SuiviUiState(dialogue = DialogueSuivi.EXPLICATION),
            onContinuerExplication = {},
            onReessayer = {},
            onOuvrirParametres = {},
            onFermerDialogue = {},
            onRepondreCompletion = {}
        )
    }
}

@PreviewLightDark
@Composable
fun DialogueSuiviCompletionPreview() {
    TrainingApp {
        DialoguesSuiviGps(
            suivi = SuiviUiState(proposerCompletion = true),
            onContinuerExplication = {},
            onReessayer = {},
            onOuvrirParametres = {},
            onFermerDialogue = {},
            onRepondreCompletion = {}
        )
    }
}
