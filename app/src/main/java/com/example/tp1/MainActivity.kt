package com.example.tp1

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.example.tp1.navigation.AppNavigation
import com.example.tp1.navigation.DetailRoute
import com.example.tp1.navigation.LIEN_PROFOND_HOTE
import com.example.tp1.navigation.LIEN_PROFOND_SCHEMA
import com.example.tp1.repository.SettingsRepository
import com.example.tp1.ui.screens.LockScreen
import com.example.tp1.ui.theme.TrainingApp
import com.example.tp1.util.BiometricAuthManager
import com.example.tp1.util.LockManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking


// AppCompatActivity : nécessaire pour changer la langue de l'application avec AppCompatDelegate (Android < 13 inclus)
class MainActivity : AppCompatActivity() {

    // Conservé pour traiter un lien profond reçu pendant que l'application est ouverte (onNewIntent)
    private var navController: NavHostController? = null
    private val biometricAuthManager by lazy { BiometricAuthManager(this) }

    private val settingsRepository by lazy { SettingsRepository(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 1. Enregistrement de l'observateur global du cycle de vie du processus
        ProcessLifecycleOwner.get().lifecycle.addObserver(LockManager)
        enableEdgeToEdge()
        setContent {
            // Démarrage à froid par un lien profond : le NavHost lit lui-même l'intent de l'activité
            val controleur = rememberNavController()
            navController = controleur
            TrainingApp {
                // 2. On écoute l'état de verrouillage en temps réel
                val estVerrouille by LockManager.verrouille.collectAsState()

                // null = pas encore lu, puis true/false (le repository, lui, ne renvoie jamais null)
                val verrouillageActif by settingsRepository.lockEnabled
                    .collectAsState(initial = null)

                // 3. Dès que l'application se verrouille, on déclenche la biométrie automatiquement
                LaunchedEffect(estVerrouille, verrouillageActif) {
                    if (estVerrouille && verrouillageActif == true) {
                        lancerVerificationBiometrique()
                    }
                }

                when {
                    // Pas encore de réponse du repository : écran vide, rien d'exposé
                    verrouillageActif == null -> Box(Modifier.fillMaxSize())

                    // Option activée ET app verrouillée : authentification
                    estVerrouille && verrouillageActif == true -> LockScreen(
                        onRetryClick = { lancerVerificationBiometrique() }
                    )

                    // Option désactivée, ou déjà authentifié : accueil
                    else -> AppNavigation(controleur)
                }
            }
        }
    }
    private fun lancerVerificationBiometrique() {
        if (biometricAuthManager.canAuthenticate()) {
            biometricAuthManager.authenticate(
                title = getString(R.string.lancement_verification_bio_titre),
                subtitle = getString(R.string.lancement_authentification_subtitle),
                onSuccess = {
                    Log.d("BIOMETRIC", "Authentification réussie")
                    LockManager.debloquer()
                },
                onFailed = {
                    Log.d("BIOMETRIC", "Tentative refusée")
                },
                onError = { code, msg ->
                    Log.e("BIOMETRIC", "Erreur [$code] : $msg")
                }
            )
        } else {
            Log.w("BIOMETRIC", "Authentification indisponible : verrouillage désactivé")
            lifecycleScope.launch { settingsRepository.setLockEnabled(false) }
            LockManager.debloquer()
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
        // Application verrouillée (ou pas encore affichée) : le graphe de navigation n'est pas encore en place
        // et navigate() planterait. L'intent est déjà enregistré par setIntent : le NavHost ouvrira la fiche
        // à son premier affichage, une fois l'utilisateur authentifié.
        val controleur = navController ?: return
        if (controleur.currentBackStackEntry == null) return
        controleur.navigate(DetailRoute(id))
    }
}
