package com.example.tp1.service

// Seul moyen de démarrer ou d'arrêter le suivi. L'état du suivi, lui, passe uniquement par le ISuiviRepository.
interface IControleurSuivi {
    fun demarrer(entrainementId: Int)
    fun arreter()
}
