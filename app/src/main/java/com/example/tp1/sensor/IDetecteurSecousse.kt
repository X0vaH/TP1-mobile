package com.example.tp1.sensor

import kotlinx.coroutines.flow.Flow

interface IDetecteurSecousse {
    // Faux si l'appareil n'a pas d'accéléromètre : la détection est alors simplement désactivée.
    val estDisponible: Boolean

    // Émet une valeur à chaque secousse. Le capteur n'est écouté que pendant la collecte du flux,
    // la désinscription est donc automatique quand plus personne ne collecte.
    fun secousses(): Flow<Unit>
}
