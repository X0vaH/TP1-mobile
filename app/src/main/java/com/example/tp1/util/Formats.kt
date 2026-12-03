package com.example.tp1.util

import android.content.Context
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import com.example.tp1.R
import java.text.DateFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Formats régionaux : aucun format n'est « hard-coded », tout dépend de la locale de l'appareil / de l'application.

/** Locale courante de l'application (relue à chaque changement de configuration). */
@Composable
@ReadOnlyComposable
fun localeCourante(): Locale = LocalConfiguration.current.locales[0]

/** Nombre décimal selon la locale (ex. : 62,5 en français, 62.5 en anglais). */
fun formaterNombre(valeur: Double, locale: Locale, decimalesMax: Int = 2): String =
    NumberFormat.getNumberInstance(locale)
        .apply { maximumFractionDigits = decimalesMax }
        .format(valeur)

/** Pourcentage selon la locale (ex. : 33 % en français, 33% en anglais). [fraction] est entre 0 et 1. */
fun formaterPourcentage(fraction: Float, locale: Locale): String =
    NumberFormat.getPercentInstance(locale).format(fraction.toDouble())

/** Date (ex. : 1 déc. 2026 / Dec 1, 2026). Les dates sont stockées en UTC (epoch ms) et affichées dans le fuseau de l'appareil. */
fun formaterDate(epochMillis: Long, locale: Locale): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(epochMillis))

/** Heure en respectant le choix 12 h / 24 h de l'appareil. */
fun formaterHeure(epochMillis: Long, locale: Locale, context: Context): String {
    val squelette = if (android.text.format.DateFormat.is24HourFormat(context)) "Hm" else "hma"
    val patron = android.text.format.DateFormat.getBestDateTimePattern(locale, squelette)
    return SimpleDateFormat(patron, locale).format(Date(epochMillis))
}

/** Durée en secondes affichée en MM:SS ou H:MM:SS. */
fun formaterDuree(secondes: Int): String = DateUtils.formatElapsedTime(secondes.toLong())

/** Les pays qui utilisent les milles pour les distances routières. */
private val paysEnMilles = setOf("US", "LR", "MM", "GB")

/** Indique si la distance doit être convertie en milles pour la région de l'appareil. */
fun utiliseMilles(locale: Locale): Boolean = locale.country.uppercase(Locale.ROOT) in paysEnMilles

/** Convertit une distance en kilomètres vers l'unité de la région (km ou milles). */
fun distanceSelonRegion(kilometres: Float, locale: Locale): Double =
    if (utiliseMilles(locale)) kilometres * KM_EN_MILLES else kilometres.toDouble()

private const val KM_EN_MILLES = 0.621371

/** Distance en kilomètres affichée avec son unité (km ou mi) selon la région (ex. : 5,2 km / 3.23 mi). */
fun formaterDistance(kilometres: Float, locale: Locale, context: Context): String {
    val valeur = formaterNombre(distanceSelonRegion(kilometres, locale), locale)
    return context.getString(
        if (utiliseMilles(locale)) R.string.unite_distance_mi else R.string.unite_distance_km,
        valeur
    )
}
