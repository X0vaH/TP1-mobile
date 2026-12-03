package com.example.tp1.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.tp1.R
import com.example.tp1.ui.theme.TrainingApp
import com.example.tp1.util.BiometricAuthManager

@Composable
fun ToggleAuthentification(
    checked: Boolean,
    onToggleChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current

    var disponible by remember { mutableStateOf(inspection) }
    var afficherExplication by rememberSaveable { mutableStateOf(false) }

    // Recalcule la disponibilité chaque fois que l'écran revient au premier plan
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                disponible = inspection || BiometricAuthManager.peutAuthentifier(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    ToggleAuthentificationContenu(
        checked = checked,
        disponible = disponible,
        onToggleChange = onToggleChange,
        onIndisponibleClick = { afficherExplication = true },
        modifier = modifier
    )

    if (afficherExplication && !disponible) {
        DialogueVerrouillageIndisponible(onFermer = { afficherExplication = false })
    }
}

@Composable
private fun ToggleAuthentificationContenu(
    checked: Boolean,
    disponible: Boolean,
    onToggleChange: (Boolean) -> Unit,
    onIndisponibleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val verrouille = checked && disponible

    Row(
        // Option désactivée : toucher la ligne explique pourquoi elle n'est pas disponible
        modifier = if (disponible) modifier else modifier.clickable(
            role = Role.Button,
            onClick = onIndisponibleClick
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (verrouille) Icons.Filled.Lock else Icons.Filled.LockOpen,
            contentDescription = stringResource(
                when {
                    !disponible -> R.string.verrouillage_indisponible_description
                    verrouille -> R.string.verrouillage_active_description_auth_toggle
                    else -> R.string.verrouillage_desactive_description_auth_toggle
                }
            )
        )
        Switch(
            checked = verrouille,
            onCheckedChange = onToggleChange,
            enabled = disponible
        )
    }
}

// Explique la raison pour laquelle le verrouillage ne peut pas être activé
@Composable
fun DialogueVerrouillageIndisponible(onFermer: () -> Unit) {
    AlertDialog(
        onDismissRequest = onFermer,
        title = { Text(stringResource(R.string.verrouillage_indisponible_titre)) },
        text = { Text(stringResource(R.string.verrouillage_indisponible_message)) },
        confirmButton = {
            TextButton(onClick = onFermer) {
                Text(stringResource(R.string.fermer))
            }
        }
    )
}

@PreviewLightDark
@Composable
fun ToggleAuthentificationActifPreview() {
    TrainingApp {
        ToggleAuthentificationContenu(
            checked = true,
            disponible = true,
            onToggleChange = {},
            onIndisponibleClick = {}
        )
    }
}

@PreviewLightDark
@Composable
fun ToggleAuthentificationIndisponiblePreview() {
    TrainingApp {
        ToggleAuthentificationContenu(
            checked = false,
            disponible = false,
            onToggleChange = {},
            onIndisponibleClick = {}
        )
    }
}

@PreviewLightDark
@Composable
fun DialogueVerrouillageIndisponiblePreview() {
    TrainingApp {
        DialogueVerrouillageIndisponible(onFermer = {})
    }
}
