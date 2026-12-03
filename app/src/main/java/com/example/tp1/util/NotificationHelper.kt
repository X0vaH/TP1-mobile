package com.example.tp1.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.tp1.MainActivity
import com.example.tp1.R
import com.example.tp1.data.Entrainement
import com.example.tp1.navigation.lienProfondSeance

// Centralise la création des canaux et des notifications de l'application.
class NotificationHelper(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    // Canal « Suivi » : importance faible, la notification persistante ne doit ni sonner ni vibrer.
    fun creerCanalSuivi() {
        creerCanal(
            CHANNEL_SUIVI_ID,
            context.getString(R.string.canal_suivi_nom),
            context.getString(R.string.canal_suivi_description),
            NotificationManager.IMPORTANCE_LOW
        )
    }

    // Canal « Rappels » : importance élevée, le rappel d'une séance doit attirer l'attention.
    fun creerCanalRappels() {
        creerCanal(
            CHANNEL_RAPPELS_ID,
            context.getString(R.string.canal_rappels_nom),
            context.getString(R.string.canal_rappels_description),
            NotificationManager.IMPORTANCE_HIGH
        )
    }

    fun creerCanal(idCanal: String, nomCanal: String, descriptionCanal: String, importance: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(idCanal, nomCanal, importance).apply {
                description = descriptionCanal
            }
            notificationManager.createNotificationChannel(canal)
        }
    }

    // Notification persistante du suivi : durée écoulée, distance parcourue et bouton « Arrêter ».
    fun construireNotificationSuivi(
        texte: String,
        pendingArreter: PendingIntent,
        pendingOuvrir: PendingIntent
    ): Notification {
        return NotificationCompat.Builder(context, CHANNEL_SUIVI_ID)
            .setContentTitle(context.getString(R.string.notification_suivi_titre))
            .setContentText(texte)
            .setSmallIcon(R.drawable.baseline_local_movies_24)
            .setContentIntent(pendingOuvrir)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, context.getString(R.string.arreter), pendingArreter)
            .build()
    }

    fun notifierSuivi(notification: Notification) {
        notificationManager.notify(NOTIFICATION_ID_SUIVI, notification)
    }

    /**
     * Affiche le rappel d'une séance (titre, activité, lieu, date et heure prévues).
     * Toucher la notification ouvre la fiche de la séance par le lien profond tp1://seance/{id}.
     * Retourne false (sans planter) si les notifications ne sont pas permises.
     */
    fun afficherRappel(seance: Entrainement): Boolean {
        // Notifications désactivées dans les réglages, ou permission refusée (Android 13+) : rien à afficher
        if (!rappelsAutorises(context)) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return false
        val dateHeure = seance.dateHeurePrevue ?: return false

        // Locale des ressources : suit la langue choisie dans l'application
        val locale = context.resources.configuration.locales[0]
        val activite = context.getString(seance.activite.labelRes)
        val date = formaterDate(dateHeure, locale)
        val heure = formaterHeure(dateHeure, locale, context)

        // Intent ACTION_VIEW sur le lien profond, limité à notre application
        val intentOuvrir = Intent(Intent.ACTION_VIEW, lienProfondSeance(seance.id).toUri(), context, MainActivity::class.java)
            .setPackage(context.packageName)
        // requestCode = id de la séance : chaque rappel garde son propre PendingIntent
        val pendingOuvrir = PendingIntent.getActivity(
            context,
            seance.id,
            intentOuvrir,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_RAPPELS_ID)
            .setSmallIcon(R.drawable.baseline_local_movies_24)
            .setContentTitle(context.getString(R.string.notification_rappel_titre, seance.titre))
            .setContentText(context.getString(R.string.notification_rappel_texte, activite, seance.lieu, heure))
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    context.getString(R.string.notification_rappel_texte_long, activite, seance.lieu, date, heure)
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingOuvrir)
            .setAutoCancel(true)
            .build()

        return try {
            // Un identifiant par séance : plusieurs rappels peuvent coexister
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_RAPPEL_BASE + seance.id, notification)
            true
        } catch (e: SecurityException) {
            // Permission retirée entre la vérification et l'affichage
            false
        }
    }

    companion object {
        /** Notifications de l'application permises ET canal « Rappels » non bloqué par l'utilisateur. */
        fun rappelsAutorises(context: Context): Boolean {
            val gestionnaire = NotificationManagerCompat.from(context)
            if (!gestionnaire.areNotificationsEnabled()) return false
            val canal = gestionnaire.getNotificationChannelCompat(CHANNEL_RAPPELS_ID)
            return canal == null || canal.importance != NotificationManagerCompat.IMPORTANCE_NONE
        }

        const val CHANNEL_SUIVI_ID = "suivi_channel"
        const val NOTIFICATION_ID_SUIVI = 2001

        const val CHANNEL_RAPPELS_ID = "rappels_channel"
        // Les rappels utilisent les identifiants NOTIFICATION_ID_RAPPEL_BASE + id de la séance
        const val NOTIFICATION_ID_RAPPEL_BASE = 3000
    }
}
