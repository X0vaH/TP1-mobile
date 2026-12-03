package com.example.tp1.location

import android.location.Location
import kotlinx.coroutines.flow.Flow

interface ISourcePosition {
    // Flux de positions. Les mises à jour ne sont demandées que pendant la collecte du flux
    // et sont arrêtées dès que plus personne ne collecte.
    fun positions(): Flow<Location>
}
