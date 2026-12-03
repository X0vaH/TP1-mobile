package com.example.tp1

import android.app.Application
import com.example.tp1.database.EntrainementDatabase
import com.example.tp1.location.FusedSourcePosition
import com.example.tp1.location.ISourcePosition
import com.example.tp1.network.ExerciceApiService
import com.example.tp1.network.RetrofitInstance
import com.example.tp1.repository.FournisseurTexte
import com.example.tp1.repository.ISuiviRepository
import com.example.tp1.repository.RoomEntrainementRepository
import com.example.tp1.repository.SuiviRepository
import com.example.tp1.sensor.AccelerometreDetecteurSecousse
import com.example.tp1.sensor.IDetecteurSecousse
import com.example.tp1.service.IControleurSuivi
import com.example.tp1.service.ServiceControleurSuivi
import com.example.tp1.util.NotificationHelper
import com.example.tp1.worker.RappelSeanceWorker

class EntrainementApplication : Application() {
    val database by lazy { EntrainementDatabase.getInstance(this) }
    val exerciceApiService: ExerciceApiService by lazy { RetrofitInstance.api }
    val repository by lazy { RoomEntrainementRepository(
        database,
        database.entrainementDao(),
        database.exerciceSeanceDao(),
        exerciceApiService,
        // Le texte est lu au moment de l'appel : il suit la langue courante de l'application
        FournisseurTexte { id, arguments -> getString(id, *arguments) }
    )}
    val detecteurSecousse: IDetecteurSecousse by lazy { AccelerometreDetecteurSecousse(this) }

    // Suivi GPS : l'état est partagé entre le service et le ViewModel de la fiche
    val suiviRepository: ISuiviRepository by lazy { SuiviRepository() }
    val sourcePosition: ISourcePosition by lazy { FusedSourcePosition(this) }
    val controleurSuivi: IControleurSuivi by lazy { ServiceControleurSuivi(this) }

    override fun onCreate() {
        super.onCreate()
        // Rappels de séance : le canal doit exister avant la première notification,
        // puis la vérification périodique (toutes les heures) est planifiée une seule fois (KEEP).
        // La permission POST_NOTIFICATIONS n'est pas demandée ici (elle l'est depuis l'interface).
        NotificationHelper(this).creerCanalRappels()
        RappelSeanceWorker.planifier(this)
    }
}
