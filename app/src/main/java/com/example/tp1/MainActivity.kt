package com.example.tp1

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.example.tp1.navigation.AppNavigation
import com.example.tp1.navigation.DetailRoute
import com.example.tp1.navigation.LIEN_PROFOND_HOTE
import com.example.tp1.navigation.LIEN_PROFOND_SCHEMA
import com.example.tp1.ui.theme.TrainingApp


// AppCompatActivity : nécessaire pour changer la langue de l'application avec AppCompatDelegate (Android < 13 inclus)
class MainActivity : AppCompatActivity() {

    // Conservé pour traiter un lien profond reçu pendant que l'application est ouverte (onNewIntent)
    private var navController: NavHostController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Démarrage à froid par un lien profond : le NavHost lit lui-même l'intent de l'activité
            val controleur = rememberNavController()
            navController = controleur
            TrainingApp {
                AppNavigation(controleur)
            }
        }
    }

    // launchMode="singleTop" : toucher une notification de rappel quand l'application est déjà ouverte
    // arrive ici au lieu de recréer l'activité; on navigue alors vers la fiche de la séance.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // On navigue directement vers la fiche : handleDeepLink recréerait toute la tâche
        // (l'intent de la notification porte FLAG_ACTIVITY_NEW_TASK) et ferait perdre l'écran en cours.
        val uri = intent.data ?: return
        if (uri.scheme != LIEN_PROFOND_SCHEMA || uri.host != LIEN_PROFOND_HOTE) return
        val id = uri.lastPathSegment?.toIntOrNull() ?: return
        navController?.navigate(DetailRoute(id))
    }
}
