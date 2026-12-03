package com.example.tp1.util

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Message destiné à l'utilisateur, conservé sous forme de ressource.
 * Le texte est résolu dans le Composable : il suit donc la langue courante de l'application.
 */
data class MessageUi(
    @StringRes val id: Int,
    val arguments: List<Any> = emptyList()
) {
    @Composable
    fun resoudre(): String = stringResource(id, *arguments.toTypedArray())
}

/** Exception dont le message est une ressource traduite (aucun texte « hard-coded » dans les couches de données). */
class ExceptionLocalisee(
    @StringRes val messageRes: Int,
    val arguments: List<Any> = emptyList(),
    cause: Throwable? = null
) : Exception(cause)

/** Convertit une erreur en message traduit; les erreurs techniques non prévues affichent [defaut]. */
fun Throwable.versMessageUi(@StringRes defaut: Int): MessageUi = when (this) {
    is ExceptionLocalisee -> MessageUi(messageRes, arguments)
    else -> MessageUi(defaut)
}
