package com.example.tp1.data

import java.time.DateTimeException

data class ExerciceSeance(
    val id: Int = 0,
    // Informations provenant de MoveBase
    val idExterne: String,
    val nom: String,
    val cible: String,
    val equipement: String,
    // Informations propres à la séance
    val series: Int,
    val repetitions: Int,
    val charge: Double,
    // Information pour les rappels de séance
    val tempRappelPrevue: Long? = null,
    val rappelIsActif: Boolean? = null,
    val rappelIsEnovyer: Boolean? = null,
    val distance: Float? = null,
    val duree: Int? = null
)
