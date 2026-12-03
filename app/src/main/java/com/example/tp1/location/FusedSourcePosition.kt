package com.example.tp1.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class FusedSourcePosition(context: Context) : ISourcePosition {
    private val client = LocationServices.getFusedLocationProviderClient(context.applicationContext)

    // Le suivi d'un trajet exige la position précise : PRIORITY_HIGH_ACCURACY (GPS), au prix de la batterie,
    // ce qui est acceptable puisque le suivi est démarré par l'utilisateur et affiche une notification.
    // Intervalle de 5 s : assez fréquent pour une course ou un trajet à vélo sans gaspiller la batterie.
    // Au plus une mise à jour toutes les 2 s, et seulement si l'appareil a bougé d'au moins 5 m : on évite
    // d'accumuler le bruit du GPS (distance fantôme) lorsque l'utilisateur est immobile.
    private val requete = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000L)
        .setMinUpdateIntervalMillis(2_000L)
        .setMinUpdateDistanceMeters(5f)
        .build()

    // La permission de localisation précise est vérifiée par l'appelant (le service) avant la collecte.
    @SuppressLint("MissingPermission")
    override fun positions(): Flow<Location> = callbackFlow {
        val callback = object : LocationCallback() {
            override fun onLocationResult(resultat: LocationResult) {
                resultat.locations.forEach { trySend(it) }
            }
        }

        try {
            client.requestLocationUpdates(requete, callback, Looper.getMainLooper())
        } catch (e: SecurityException) {
            // Permission retirée entre-temps : le flux se termine proprement
            close(e)
        }

        // Arrêt des mises à jour dès que plus personne n'écoute
        awaitClose { client.removeLocationUpdates(callback) }
    }
}
