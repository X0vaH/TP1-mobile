package com.example.tp1.repository

import androidx.annotation.StringRes

/**
 * Donne accès aux chaînes traduites hors des Composables (ex. : repository).
 * L'application fournit `applicationContext.getString(...)`, ce qui suit la langue courante.
 */
fun interface FournisseurTexte {
    fun texte(@StringRes id: Int, vararg arguments: Any): String
}
