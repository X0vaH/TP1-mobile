package com.example.tp1.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.tp1.R
import com.example.tp1.util.NotificationHelper
import com.example.tp1.ui.theme.TrainingApp
import com.example.tp1.util.formaterDate
import com.example.tp1.util.formaterHeure
import com.example.tp1.util.localeCourante
import java.util.Calendar
import java.util.TimeZone

// Section « Date et heure prévues » + « Me rappeler » du formulaire de création / modification d'une séance.

/** Étape du choix de la date et de l'heure (DatePicker, puis TimePicker). */
private enum class EtapeSelection { AUCUNE, DATE, HEURE }

/**
 * @param dateHeurePrevue date/heure choisie (epoch ms) ou null
 * @param erreurDateHeure erreur de validation en temps réel (rappel actif sans date ou date passée)
 * @param notificationsAutorisees false si les notifications de l'application sont bloquées (permission refusée, etc.)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RappelSection(
    dateHeurePrevue: Long?,
    rappelActif: Boolean,
    @StringRes erreurDateHeure: Int?,
    notificationsAutorisees: Boolean,
    onDateHeureChange: (Long?) -> Unit,
    onRappelActifChange: (Boolean) -> Unit,
    onOuvrirParametresNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = localeCourante()
    val context = LocalContext.current

    var etape by rememberSaveable { mutableStateOf(EtapeSelection.AUCUNE) }
    // Date choisie dans le DatePicker (minuit UTC), en attendant le choix de l'heure
    var dateChoisieUtc by rememberSaveable { mutableStateOf<Long?>(null) }

    // Un toucher n'importe où dans le champ (en lecture seule) ouvre le sélecteur de date
    val interactionSource = remember { MutableInteractionSource() }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect {
            if (it is PressInteraction.Release) etape = EtapeSelection.DATE
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = dateHeurePrevue?.let {
                stringResource(
                    R.string.formulaire_date_heure_valeur,
                    formaterDate(it, locale),
                    formaterHeure(it, locale, context)
                )
            } ?: "",
            onValueChange = {},
            readOnly = true,
            label = {
                Text(
                    stringResource(
                        if (rappelActif) R.string.formulaire_date_heure_prevue_obligatoire
                        else R.string.formulaire_date_heure_prevue
                    )
                )
            },
            placeholder = { Text(stringResource(R.string.formulaire_date_heure_aucune)) },
            isError = erreurDateHeure != null,
            supportingText = {
                Text(
                    stringResource(
                        erreurDateHeure ?: if (rappelActif) R.string.formulaire_date_heure_aide_obligatoire
                        else R.string.formulaire_date_heure_aide_facultative
                    )
                )
            },
            trailingIcon = {
                Row {
                    if (dateHeurePrevue != null) {
                        IconButton(onClick = { onDateHeureChange(null) }) {
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = stringResource(R.string.formulaire_date_heure_effacer)
                            )
                        }
                    }
                    IconButton(onClick = { etape = EtapeSelection.DATE }) {
                        Icon(
                            Icons.Default.Event,
                            contentDescription = stringResource(R.string.formulaire_date_heure_choisir)
                        )
                    }
                }
            },
            interactionSource = interactionSource,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Toute la ligne est une seule cible tactile : TalkBack lit « Me rappeler, interrupteur, activé »
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = rappelActif,
                    role = Role.Switch,
                    onValueChange = onRappelActifChange
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.formulaire_rappel_me_rappeler))
                Text(
                    text = stringResource(R.string.formulaire_rappel_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = rappelActif, onCheckedChange = null)
        }

        // Avertissement persistant : le rappel est enregistré, mais la notification ne pourra pas s'afficher
        if (rappelActif && !notificationsAutorisees) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.NotificationsOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = stringResource(R.string.formulaire_rappel_notifications_bloquees),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onOuvrirParametresNotifications) {
                    Text(stringResource(R.string.parametres))
                }
            }
        }
    }

    when (etape) {
        EtapeSelection.DATE -> {
            val etatDate = rememberDatePickerState(
                initialSelectedDateMillis = (dateChoisieUtc ?: dateHeurePrevue?.let(::versMinuitUtc))
            )
            DatePickerDialog(
                onDismissRequest = { etape = EtapeSelection.AUCUNE },
                confirmButton = {
                    TextButton(
                        onClick = {
                            dateChoisieUtc = etatDate.selectedDateMillis
                            etape = EtapeSelection.HEURE
                        },
                        enabled = etatDate.selectedDateMillis != null
                    ) { Text(stringResource(R.string.continuer)) }
                },
                dismissButton = {
                    TextButton(onClick = { etape = EtapeSelection.AUCUNE }) {
                        Text(stringResource(R.string.annuler))
                    }
                }
            ) {
                DatePicker(state = etatDate)
            }
        }

        EtapeSelection.HEURE -> {
            // Heure de départ : celle déjà choisie, sinon la prochaine heure pleine
            val depart = Calendar.getInstance().apply {
                if (dateHeurePrevue != null) {
                    timeInMillis = dateHeurePrevue
                } else {
                    add(Calendar.HOUR_OF_DAY, 1)
                    set(Calendar.MINUTE, 0)
                }
            }
            val etatHeure = rememberTimePickerState(
                initialHour = depart.get(Calendar.HOUR_OF_DAY),
                initialMinute = depart.get(Calendar.MINUTE),
                is24Hour = DateFormat.is24HourFormat(context)
            )
            val fermer = {
                etape = EtapeSelection.AUCUNE
                dateChoisieUtc = null
            }
            AlertDialog(
                onDismissRequest = fermer,
                title = { Text(stringResource(R.string.formulaire_heure_prevue)) },
                text = { TimePicker(state = etatHeure) },
                confirmButton = {
                    TextButton(onClick = {
                        dateChoisieUtc?.let {
                            onDateHeureChange(combinerDateHeure(it, etatHeure.hour, etatHeure.minute))
                        }
                        fermer()
                    }) { Text(stringResource(R.string.formulaire_rappel_valider)) }
                },
                dismissButton = {
                    TextButton(onClick = fermer) { Text(stringResource(R.string.annuler)) }
                }
            )
        }

        EtapeSelection.AUCUNE -> Unit
    }
}

/** Explication affichée AVANT la demande système de la permission POST_NOTIFICATIONS (Android 13+). */
@Composable
fun ExplicationPermissionRappelDialog(
    onContinuer: () -> Unit,
    onAnnuler: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onAnnuler,
        title = { Text(stringResource(R.string.formulaire_rappel_permission_titre)) },
        text = { Text(stringResource(R.string.formulaire_rappel_permission_message)) },
        confirmButton = {
            TextButton(onClick = onContinuer) { Text(stringResource(R.string.continuer)) }
        },
        dismissButton = {
            TextButton(onClick = onAnnuler) { Text(stringResource(R.string.annuler)) }
        }
    )
}

/** Les notifications de l'application peuvent-elles s'afficher ? (permission Android 13+ et réglages système) */
fun notificationsAutorisees(context: Context): Boolean = NotificationHelper.rappelsAutorises(context)

private const val PREFS_RAPPELS = "rappels"
private const val CLE_PERMISSION_DEMANDEE = "permission_notifications_demandee"

/**
 * La permission POST_NOTIFICATIONS doit être demandée : Android 13+ (API 33) seulement, pas déjà accordée,
 * et seulement la première fois qu'un rappel est activé (ensuite, l'avertissement renvoie aux paramètres).
 */
fun doitDemanderPermissionNotifications(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED &&
            !context.getSharedPreferences(PREFS_RAPPELS, Context.MODE_PRIVATE).getBoolean(CLE_PERMISSION_DEMANDEE, false)

/** Retient que l'explication et la demande de permission ont déjà été présentées à l'utilisateur. */
fun memoriserPermissionNotificationsDemandee(context: Context) {
    context.getSharedPreferences(PREFS_RAPPELS, Context.MODE_PRIVATE).edit()
        .putBoolean(CLE_PERMISSION_DEMANDEE, true).apply()
}

/**
 * Le DatePicker travaille en minuit UTC : on convertit le jour local (fuseau de l'appareil) de [epochMillis]
 * en minuit UTC du même jour pour présélectionner la bonne date.
 */
private fun versMinuitUtc(epochMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = epochMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

/**
 * Combine la date choisie (minuit UTC renvoyé par le DatePicker) et l'heure choisie
 * en un instant dans le fuseau local de l'appareil (epoch ms).
 */
internal fun combinerDateHeure(dateUtcMillis: Long, heure: Int, minute: Int): Long {
    val dateUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = dateUtcMillis }
    return Calendar.getInstance().apply {
        clear()
        set(
            dateUtc.get(Calendar.YEAR),
            dateUtc.get(Calendar.MONTH),
            dateUtc.get(Calendar.DAY_OF_MONTH),
            heure,
            minute,
            0
        )
    }.timeInMillis
}

@PreviewLightDark
@Composable
fun RappelSectionPreview() {
    TrainingApp {
        RappelSection(
            dateHeurePrevue = System.currentTimeMillis() + 86_400_000L,
            rappelActif = true,
            erreurDateHeure = null,
            notificationsAutorisees = true,
            onDateHeureChange = {},
            onRappelActifChange = {},
            onOuvrirParametresNotifications = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@PreviewLightDark
@Composable
fun RappelSectionErreurPreview() {
    TrainingApp {
        RappelSection(
            dateHeurePrevue = null,
            rappelActif = true,
            erreurDateHeure = R.string.erreur_rappel_date_requise,
            notificationsAutorisees = false,
            onDateHeureChange = {},
            onRappelActifChange = {},
            onOuvrirParametresNotifications = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@PreviewLightDark
@Composable
fun ExplicationPermissionRappelDialogPreview() {
    TrainingApp {
        ExplicationPermissionRappelDialog(onContinuer = {}, onAnnuler = {})
    }
}
