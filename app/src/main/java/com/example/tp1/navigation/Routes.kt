package com.example.tp1.navigation

import kotlinx.serialization.Serializable

@Serializable
object AccueilRoute

@Serializable
object ListeRoute

@Serializable
data class DetailRoute(val id: Int)

@Serializable
object CreerRoute
@Serializable
data class ModifierRoute(val id: Int)

// Lien profond vers la fiche d'une séance : tp1://seance/{id}
// (utilisé par la notification de rappel; doit correspondre à l'intent-filter de MainActivity dans le Manifest)
const val LIEN_PROFOND_SCHEMA = "tp1"
const val LIEN_PROFOND_HOTE = "seance"
const val LIEN_PROFOND_SEANCE_BASE = "$LIEN_PROFOND_SCHEMA://$LIEN_PROFOND_HOTE"

/** URI du lien profond ouvrant la fiche de la séance [id] (même format que navDeepLink<DetailRoute>). */
fun lienProfondSeance(id: Int): String = "$LIEN_PROFOND_SEANCE_BASE/$id"
