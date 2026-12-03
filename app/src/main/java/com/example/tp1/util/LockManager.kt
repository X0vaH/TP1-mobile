package com.example.tp1.util

import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object LockManager : DefaultLifecycleObserver {
    private var nbMillisecondesArrierePlan = 0L

    // État observable pour l'interface Compose
    private val _verrouille = MutableStateFlow(true)
    val verrouille: StateFlow<Boolean> = _verrouille

    override fun onStop(owner: LifecycleOwner) {
        // Enregistre l'instant précis où l'application quitte l'écran
        nbMillisecondesArrierePlan = SystemClock.elapsedRealtime()
    }

    override fun onStart(owner: LifecycleOwner) {
        // Au retour au premier plan, on vérifie si le délai (ex: 30 secondes) est dépassé
        if (nbMillisecondesArrierePlan > 0L
            && (SystemClock.elapsedRealtime() - nbMillisecondesArrierePlan > 30_000L)) {
            _verrouille.value = true
        }
    }

    fun debloquer() {
        _verrouille.value = false
    }
}
