package com.example.tp1.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.sqrt

class AccelerometreDetecteurSecousse(context: Context) : IDetecteurSecousse {
    // Le contexte de l'application est utilisé : aucune référence à une Activity n'est conservée.
    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    // getDefaultSensor retourne null si l'appareil n'a pas d'accéléromètre.
    private val accelerometre: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    override val estDisponible: Boolean
        get() = accelerometre != null

    override fun secousses(): Flow<Unit> = callbackFlow {
        val capteur = accelerometre
        if (capteur == null) {
            close()
            return@callbackFlow
        }

        var instantDerniereSecousse: Long? = null
        val ecouteur = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (!estSecousse(event.values[0], event.values[1], event.values[2])) return

                // Anti-répétition : une même secousse produit plusieurs mesures au-dessus du seuil.
                val dernier = instantDerniereSecousse
                if (dernier != null && event.timestamp - dernier < DELAI_ANTI_REPETITION_NS) return

                instantDerniereSecousse = event.timestamp
                trySend(Unit)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        // SENSOR_DELAY_UI (~16 mesures/s) : fréquence la plus basse qui capte une secousse de façon fiable.
        sensorManager.registerListener(ecouteur, capteur, SensorManager.SENSOR_DELAY_UI)

        awaitClose { sensorManager.unregisterListener(ecouteur) }
    }

    companion object {
        // Rapport accélération mesurée / gravité : 1 = immobile, une secousse franche dépasse 2.
        internal const val SEUIL_SECOUSSE = 2.5f
        private const val DELAI_ANTI_REPETITION_NS = 1_000_000_000L

        // L'accéléromètre inclut la gravité : on compare la magnitude à celle-ci.
        internal fun estSecousse(x: Float, y: Float, z: Float): Boolean {
            val magnitude = sqrt(x * x + y * y + z * z)
            return magnitude / SensorManager.GRAVITY_EARTH > SEUIL_SECOUSSE
        }
    }
}
