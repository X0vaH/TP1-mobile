package com.example.tp1.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.tp1.R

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

    companion object {
        const val CHANNEL_SUIVI_ID = "suivi_channel"
        const val NOTIFICATION_ID_SUIVI = 2001
    }
}
