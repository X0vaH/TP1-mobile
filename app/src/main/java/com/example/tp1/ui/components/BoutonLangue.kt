package com.example.tp1.ui.components

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.os.LocaleListCompat
import com.example.tp1.R
import com.example.tp1.ui.theme.TrainingApp
import com.example.tp1.util.localeCourante

/** Langues offertes dans l'application (code BCP 47 + nom affiché dans sa propre langue). */
enum class LangueApp(val code: String, @StringRes val nomRes: Int) {
    FRANCAIS("fr-CA", R.string.langue_francais),
    ANGLAIS("en", R.string.langue_anglais)
}

/**
 * Change la langue de l'application seulement (pas celle du téléphone).
 * AppCompatDelegate recrée l'activité : Compose recompose et relit toutes les stringResource.
 * Le choix est conservé automatiquement (Android 13+ ou service autoStoreLocales du manifeste).
 */
fun changerLangueApp(langue: LangueApp) {
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(langue.code))
}

@Composable
fun BoutonLangue(
    onLangueChoisie: (LangueApp) -> Unit,
    modifier: Modifier = Modifier
) {
    var menuOuvert by remember { mutableStateOf(false) }
    val langueActuelle = if (localeCourante().language == "en") LangueApp.ANGLAIS else LangueApp.FRANCAIS

    Box(modifier = modifier) {
        IconButton(onClick = { menuOuvert = true }) {
            Icon(
                imageVector = Icons.Default.Language,
                contentDescription = stringResource(R.string.changer_langue_cd)
            )
        }
        DropdownMenu(
            expanded = menuOuvert,
            onDismissRequest = { menuOuvert = false }
        ) {
            LangueApp.entries.forEach { langue ->
                val estActuelle = langue == langueActuelle
                DropdownMenuItem(
                    text = { Text(stringResource(langue.nomRes)) },
                    // L'état est annoncé par TalkBack (« sélectionné »), pas seulement par l'icône
                    modifier = Modifier.semantics { selected = estActuelle },
                    leadingIcon = if (estActuelle) {
                        { Icon(Icons.Default.Check, contentDescription = null) }
                    } else null,
                    onClick = {
                        menuOuvert = false
                        if (!estActuelle) onLangueChoisie(langue)
                    }
                )
            }
        }
    }
}

@Preview
@Composable
fun BoutonLanguePreview() {
    TrainingApp {
        BoutonLangue(onLangueChoisie = {})
    }
}
