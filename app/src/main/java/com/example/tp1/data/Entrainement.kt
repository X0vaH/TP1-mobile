package com.example.tp1.data

data class Entrainement(
    val id: Int,
    val titre: String,
    val activite: TypeActivite,
    val lieu: String,
    val exterieur: Boolean,
    val intensite: Int,
    val notes: String,
    val estComplete: Boolean =false,
    val estFavori: Boolean = false,
    // Résultats du suivi GPS : absents (null) tant qu'aucun suivi n'a été effectué
    val distanceParcourueKm: Float? = null,
    val dureeReelleSecondes: Int? = null,
    // Rappel de séance : date et heure prévues (epoch ms, null si non planifiée)
    val dateHeurePrevue: Long? = null,
    val rappelActif: Boolean = false,
    val rappelEnvoye: Boolean = false,
    val exercices: List<ExerciceSeance> = emptyList()
)
