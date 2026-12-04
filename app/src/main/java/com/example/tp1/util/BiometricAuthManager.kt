package com.example.tp1.util

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.tp1.R

class BiometricAuthManager(private val activity: FragmentActivity) {

    /**
     * Vérifie si l'appareil permet l'authentification : biométrie forte configurée,
     * ou code, schéma ou NIP de l'appareil.
     */
    fun canAuthenticate(): Boolean = peutAuthentifier(activity)

    /**
     * Lance l'authentification avec des callbacks pour chaque cas.
     * Les identifiants de l'appareil sont acceptés comme solution de repli.
     */
    fun authenticate(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onFailed: () -> Unit = {},
        onError: (Int, CharSequence) -> Unit = { _, _ -> }
    ) {
        if (!canAuthenticate()) {
            onError(CODE_INDISPONIBLE, activity.getString(R.string.biometrie_indisponible))
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onFailed()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onError(errorCode, errString)
                }
            }
        )

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(AUTHENTIFICATEURS)
        } else {
            // Avant Android 11, la combinaison biométrie forte + identifiants de l'appareil n'est pas permise :
            // on utilise l'ancienne option, qui accepte aussi le code, le schéma ou le NIP.
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }

        prompt.authenticate(builder.build())
    }

    companion object {
        private const val CODE_INDISPONIBLE = -1

        private const val AUTHENTIFICATEURS =
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL

        /** Indique si l'appareil permet l'authentification (utilisable sans Activity, par exemple dans un Composable). */
        fun peutAuthentifier(context: Context): Boolean {
            val gestionnaire = BiometricManager.from(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                return gestionnaire.canAuthenticate(AUTHENTIFICATEURS) == BiometricManager.BIOMETRIC_SUCCESS
            }
            // Avant Android 11 : biométrie configurée, ou appareil protégé par un code / schéma / NIP
            val biometrie = gestionnaire.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                    BiometricManager.BIOMETRIC_SUCCESS
            val protege = context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
            return biometrie || protege
        }
    }
}
