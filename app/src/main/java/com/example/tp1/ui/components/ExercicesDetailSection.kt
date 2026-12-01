package com.example.tp1.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.tp1.R
import com.example.tp1.data.ExerciceSeance
import com.example.tp1.ui.theme.TrainingApp
import com.example.tp1.util.MessageUi
import com.example.tp1.util.distanceSelonRegion
import com.example.tp1.util.formaterDate
import com.example.tp1.util.formaterDuree
import com.example.tp1.util.formaterHeure
import com.example.tp1.util.formaterNombre
import com.example.tp1.util.localeCourante
import com.example.tp1.util.utiliseMilles
import com.example.tp1.viewmodel.ConsignesUiState

@Composable
fun ExercicesDetailSection(
    exercices: List<ExerciceSeance>,
    consignes: ConsignesUiState,
    onReessayerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.exercices_titre),
            style = MaterialTheme.typography.titleMedium
        )

        if (exercices.isEmpty()) {
            Text(stringResource(R.string.aucun_exercice))
        }

        exercices.forEach { exercice ->
            ExerciceDetailCard(
                exercice = exercice,
                consigne = consignes.consignes[exercice.idExterne]
            )
        }

        if (consignes.isLoading) {
            val descriptionChargement = stringResource(R.string.chargement_consignes_cd)
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .semantics { contentDescription = descriptionChargement }
            )
        }

        consignes.erreur?.let { erreur ->
            Text(
                text = stringResource(R.string.erreur_chargement, erreur.resoudre()),
                color = MaterialTheme.colorScheme.error
            )
            OutlinedButton(onClick = onReessayerClick) {
                Text(stringResource(R.string.reessayer))
            }
        }
    }
}

@Composable
private fun ExerciceDetailCard(
    exercice: ExerciceSeance,
    consigne: String?
) {
    val locale = localeCourante()
    val context = LocalContext.current
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(exercice.nom, style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.exercice_cible, exercice.cible),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                stringResource(R.string.exercice_equipement, exercice.equipement),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                stringResource(
                    R.string.exercice_series_repetitions,
                    pluralStringResource(R.plurals.nombre_series, exercice.series, exercice.series),
                    pluralStringResource(R.plurals.nombre_repetitions, exercice.repetitions, exercice.repetitions)
                ),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                stringResource(R.string.exercice_charge, formaterNombre(exercice.charge, locale)),
                style = MaterialTheme.typography.bodyMedium
            )
            // Distance (stockée en km) : convertie en milles selon la région de l'appareil
            if (exercice.distance > 0f) {
                Text(
                    stringResource(
                        if (utiliseMilles(locale)) R.string.exercice_distance_mi else R.string.exercice_distance_km,
                        formaterNombre(distanceSelonRegion(exercice.distance, locale), locale)
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            // Durée (stockée en secondes) : MM:SS ou H:MM:SS
            if (exercice.duree > 0) {
                Text(
                    stringResource(R.string.exercice_duree, formaterDuree(exercice.duree)),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            // Rappel (stocké en UTC) : affiché dans le fuseau et le format 12 h / 24 h de l'appareil
            if (exercice.rappelIsActif && exercice.tempRappelPrevue > 0) {
                Text(
                    stringResource(
                        R.string.exercice_rappel,
                        formaterDate(exercice.tempRappelPrevue, locale),
                        formaterHeure(exercice.tempRappelPrevue, locale, context)
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (consigne != null) {
                Text(consigne, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private val exercicesApercu = listOf(
    ExerciceSeance(
        idExterne = "0024", nom = "barbell bench front squat", cible = "quads",
        equipement = "barbell", series = 3, repetitions = 1, charge = 62.5,
        distance = 5.2f, duree = 1835, rappelIsActif = true, tempRappelPrevue = 1_796_140_800_000
    )
)

@Preview(name = "Chargement", uiMode = AndroidUiModes.UI_MODE_NIGHT_NO)
@Composable
fun ExercicesDetailSectionChargementPreview() {
    TrainingApp {
        ExercicesDetailSection(
            exercices = exercicesApercu,
            consignes = ConsignesUiState(isLoading = true),
            onReessayerClick = {}
        )
    }
}

@Preview(name = "Erreur", uiMode = AndroidUiModes.UI_MODE_NIGHT_NO)
@Composable
fun ExercicesDetailSectionErreurPreview() {
    TrainingApp {
        ExercicesDetailSection(
            exercices = exercicesApercu,
            consignes = ConsignesUiState(erreur = MessageUi(R.string.erreur_reseau_movebase)),
            onReessayerClick = {}
        )
    }
}

@Preview(name = "Succès", uiMode = AndroidUiModes.UI_MODE_NIGHT_NO)
@Composable
fun ExercicesDetailSectionSuccesPreview() {
    TrainingApp {
        ExercicesDetailSection(
            exercices = exercicesApercu,
            consignes = ConsignesUiState(consignes = mapOf("0024" to "Commence debout, les pieds écartés...")),
            onReessayerClick = {}
        )
    }
}

@Preview(name = "Aucun exercice", uiMode = AndroidUiModes.UI_MODE_NIGHT_NO)
@Composable
fun ExercicesDetailSectionVidePreview() {
    TrainingApp {
        ExercicesDetailSection(
            exercices = emptyList(),
            consignes = ConsignesUiState(),
            onReessayerClick = {}
        )
    }
}
