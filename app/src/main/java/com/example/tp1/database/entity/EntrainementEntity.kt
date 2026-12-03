package com.example.tp1.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.tp1.data.TypeActivite
@Entity(tableName = "entrainements")
data class EntrainementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val titre: String,
    val activite: TypeActivite,
    val lieu: String,
    val exterieur: Boolean,
    val intensite: Int,
    val notes: String,
    val estComplete: Boolean =false,
    val estFavori: Boolean = false,
    val distanceParcourueKm: Float? = null,
    val dureeReelleSecondes: Int? = null,
    // Rappel de séance : date et heure prévues (epoch ms, null si non planifiée)
    val dateHeurePrevue: Long? = null,
    @ColumnInfo(defaultValue = "0")
    val rappelActif: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val rappelEnvoye: Boolean = false
)
