package com.example.tp1

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.tp1.navigation.AppNavigation
import com.example.tp1.ui.theme.TrainingApp


// AppCompatActivity : nécessaire pour changer la langue de l'application avec AppCompatDelegate (Android < 13 inclus)
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TrainingApp {
                AppNavigation()
            }
        }
    }
}
