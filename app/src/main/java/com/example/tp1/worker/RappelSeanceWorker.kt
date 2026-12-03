package com.example.tp1.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.tp1.EntrainementApplication
import com.example.tp1.util.NotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

// Tâche en arrière-plan : envoie un rappel pour chaque séance prévue dans la prochaine heure.
// Exécutée environ toutes les heures par WorkManager (voir planifier()).
class RappelSeanceWorker(appContext: Context, workerParams: WorkerParameters) :
    CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val repository = (applicationContext as EntrainementApplication).repository
            val helper = NotificationHelper(applicationContext)
            helper.creerCanalRappels()

            val maintenant = System.currentTimeMillis()
            val limite = maintenant + TimeUnit.HOURS.toMillis(1)

            val seances = repository.obtenirSeancesARappeler(maintenant, limite)
            for (seance in seances) {
                // La séance n'est marquée « envoyée » que si la notification a réellement été affichée.
                // Notifications désactivées : rien n'est marqué, le rappel pourra partir à la prochaine exécution.
                if (helper.afficherRappel(seance)) {
                    repository.marquerRappelEnvoye(seance.id)
                }
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Jamais de plantage : on journalise et on réessaiera à la prochaine exécution périodique
            Log.e(TAG, "Erreur lors de l'envoi des rappels de séance", e)
            Result.success()
        }
    }

    companion object {
        const val TAG = "RappelSeanceWorker"
        const val NOM_UNIQUE = "RappelsSeancesPeriodique"

        /**
         * Planifie la vérification des rappels toutes les heures (appelée au démarrage de l'application).
         * KEEP : si la tâche existe déjà, elle est conservée (pas de doublon à chaque lancement).
         */
        fun planifier(context: Context) {
            val requete = PeriodicWorkRequestBuilder<RappelSeanceWorker>(1, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                NOM_UNIQUE,
                ExistingPeriodicWorkPolicy.KEEP,
                requete
            )
        }

        /**
         * Utilitaire de TEST uniquement (non appelé en production) : lance une vérification immédiate
         * au lieu d'attendre l'exécution périodique (jusqu'à 1 h).
         * Exemple : appeler temporairement RappelSeanceWorker.lancerMaintenant(this) dans
         * EntrainementApplication.onCreate(), ou utiliser l'App Inspection > Background Task Inspector.
         */
        fun lancerMaintenant(context: Context) {
            val requete = OneTimeWorkRequestBuilder<RappelSeanceWorker>().build()
            WorkManager.getInstance(context).enqueue(requete)
        }
    }
}
