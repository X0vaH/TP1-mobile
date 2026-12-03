package com.example.tp1.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.example.tp1.R
import com.example.tp1.data.Entrainement
import com.example.tp1.ui.preview.entrainementsApercu
import com.example.tp1.ui.theme.TrainingApp

@Composable
fun SuggestionSeanceDialog(
    suggestion: Entrainement?,
    onVoirFiche: (Int) -> Unit,
    onFermer: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onFermer,
        title = { Text(stringResource(R.string.suggestion_titre)) },
        text = {
            Text(
                if (suggestion != null) {
                    stringResource(
                        R.string.suggestion_message,
                        suggestion.titre,
                        stringResource(suggestion.activite.labelRes)
                    )
                } else {
                    stringResource(R.string.aucune_seance_a_suggerer)
                }
            )
        },
        confirmButton = {
            if (suggestion != null) {
                TextButton(onClick = { onVoirFiche(suggestion.id) }) {
                    Text(stringResource(R.string.voir_la_fiche))
                }
            } else {
                TextButton(onClick = onFermer) {
                    Text(stringResource(R.string.fermer))
                }
            }
        },
        dismissButton = {
            if (suggestion != null) {
                TextButton(onClick = onFermer) {
                    Text(stringResource(R.string.fermer))
                }
            }
        }
    )
}

@PreviewLightDark
@Composable
fun SuggestionSeanceDialogPreview() {
    TrainingApp {
        SuggestionSeanceDialog(
            suggestion = entrainementsApercu.first(),
            onVoirFiche = {},
            onFermer = {}
        )
    }
}

@PreviewLightDark
@Composable
fun SuggestionSeanceDialogAucuneSeancePreview() {
    TrainingApp {
        SuggestionSeanceDialog(
            suggestion = null,
            onVoirFiche = {},
            onFermer = {}
        )
    }
}
