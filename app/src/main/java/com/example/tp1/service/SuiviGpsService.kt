package com.example.tp1.service

import android.Manifest
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.example.tp1.EntrainementApplication
import com.example.tp1.MainActivity
import com.example.tp1.R
import com.example.tp1.util.NotificationHelper
import com.example.tp1.util.formaterDistance
import com.example.tp1.util.formaterDuree
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.seconds

// Service au premier plan de type « location » : démarré uniquement par une action de l'utilisateur.
class SuiviGpsService : Service() {
    // Portée de coroutine liée à la durée de vie du service
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private lateinit var notificationHelper: NotificationHelper
    private var jobSuivi: Job? = null
    private var debutMillis = 0L

    private val application: EntrainementApplication
        get() = applicationContext as EntrainementApplication

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        notificationHelper = NotificationHelper(this)
        notificationHelper.creerCanalSuivi()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_ARRETER -> arreter()
            else -> demarrer(intent?.getIntExtra(EXTRA_ENTRAINEMENT_ID, -1) ?: -1)
        }
        // Un suivi interrompu par le système ne doit pas reprendre tout seul
        return START_NOT_STICKY
    }

    private fun demarrer(entrainementId: Int) {
        // startForeground doit être appelé tout de suite, même si le suivi ne peut finalement pas démarrer
        val notification = construireNotification(0L, 0f)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NotificationHelper.NOTIFICATION_ID_SUIVI,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(NotificationHelper.NOTIFICATION_ID_SUIVI, notification)
            }
        } catch (e: SecurityException) {
            // Permission de localisation retirée : le suivi ne peut pas démarrer
            stopSelf()
            return
        }

        if (jobSuivi != null) return // Un suivi est déjà en cours

        val permissionAccordee = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (entrainementId < 0 || !permissionAccordee || !application.suiviRepository.demarrer(entrainementId)) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }

        debutMillis = SystemClock.elapsedRealtime()
        jobSuivi = serviceScope.launch {
            launch { boucleDuree() }
            launch { collecterPositions() }
        }
    }

    private suspend fun boucleDuree() {
        val suivi = application.suiviRepository
        while (serviceScope.isActive) {
            delay(1.seconds)
            suivi.mettreAJourDuree((SystemClock.elapsedRealtime() - debutMillis) / 1000)
            val etat = suivi.etat.value
            notificationHelper.notifierSuivi(construireNotification(etat.dureeSecondes, etat.distanceMetres))
        }
    }

    private suspend fun collecterPositions() {
        val suivi = application.suiviRepository
        // Dernière position gardée en mémoire seulement pour mesurer le déplacement.
        // Aucune coordonnée n'est journalisée, enregistrée ni transmise.
        var precedente: Location? = null
        try {
            application.sourcePosition.positions().collect { position ->
                // Une position imprécise ajouterait une distance fantôme
                if (position.hasAccuracy() && position.accuracy > PRECISION_MAXIMALE_METRES) return@collect
                precedente?.let { suivi.ajouterDistance(it.distanceTo(position)) }
                precedente = position
            }
        } catch (e: SecurityException) {
            arreter()
        }
    }

    private fun arreter() {
        val job = jobSuivi
        if (job == null) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        jobSuivi = null

        serviceScope.launch {
            // Annuler le suivi arrête les mises à jour de position (awaitClose)
            job.cancelAndJoin()

            val suivi = application.suiviRepository
            suivi.mettreAJourDuree((SystemClock.elapsedRealtime() - debutMillis) / 1000)
            val final = suivi.etat.value
            final.entrainementId?.let { id ->
                application.repository.enregistrerSuivi(id, final.distanceMetres / 1000f, final.dureeSecondes.toInt())
            }
            suivi.terminer()

            withContext(Dispatchers.Main) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        // Si le système détruit le service en plein suivi, l'état partagé ne doit pas rester actif
        if (application.suiviRepository.etat.value.actif) {
            application.suiviRepository.terminer()
            application.suiviRepository.acquitterFin()
        }
        super.onDestroy()
    }

    private fun construireNotification(dureeSecondes: Long, distanceMetres: Float) =
        notificationHelper.construireNotificationSuivi(
            texte = getString(
                R.string.notification_suivi_texte,
                formaterDuree(dureeSecondes.toInt()),
                formaterDistance(distanceMetres / 1000f, resources.configuration.locales[0], this)
            ),
            pendingArreter = PendingIntent.getService(
                this,
                0,
                Intent(this, SuiviGpsService::class.java).setAction(ACTION_ARRETER),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            ),
            pendingOuvrir = PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

    companion object {
        const val EXTRA_ENTRAINEMENT_ID = "EXTRA_ENTRAINEMENT_ID"
        const val ACTION_ARRETER = "com.example.tp1.action.ARRETER_SUIVI"

        // Au-delà de cette erreur estimée, une position est ignorée
        private const val PRECISION_MAXIMALE_METRES = 25f
    }
}
