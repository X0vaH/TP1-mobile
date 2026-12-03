package com.example.tp1.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Transaction
import com.example.tp1.database.entity.EntrainementEntity
import com.example.tp1.database.relation.EntrainementAvecExercices
import kotlinx.coroutines.flow.Flow

@Dao
interface EntrainementDAO {
    @Query("SELECT * FROM entrainements ORDER BY titre ASC")
    fun obtenirTousLesEntrainements() : Flow<List<EntrainementEntity>>

    @Query("SELECT * FROM entrainements WHERE id = :id")
    suspend fun trouverParId(id: Int) : EntrainementEntity?

    @Insert
    suspend fun insererEntrainement(entrainement: EntrainementEntity): Long

    @Update
    suspend fun modifierEntrainement(entrainement: EntrainementEntity)

    @Delete
    suspend fun supprimerEntrainement(entrainement: EntrainementEntity)

    @Query("DELETE FROM entrainements WHERE id = :id")
    suspend fun supprimerParId(id: Int)

    @Query("SELECT * FROM entrainements WHERE id = :id")
    fun observerParId(id: Int) : Flow<EntrainementEntity?>

    @Query("SELECT * FROM entrainements ORDER BY titre ASC")
    suspend fun chargerTousLesEntrainements() : List<EntrainementEntity>

    // Seuls la distance et la durée sont conservées à la fin d'un suivi (aucune coordonnée)
    @Query("UPDATE entrainements SET distanceParcourueKm = :distanceKm, dureeReelleSecondes = :dureeSecondes WHERE id = :id")
    suspend fun enregistrerSuivi(id: Int, distanceKm: Float, dureeSecondes: Int)

    // Séances dont le rappel doit être envoyé : rappel actif, non complétées, pas encore notifiées,
    // et prévues dans l'intervalle ]maintenant, limite]
    @Query(
        "SELECT * FROM entrainements WHERE rappelActif = 1 AND estComplete = 0 AND rappelEnvoye = 0 " +
            "AND dateHeurePrevue IS NOT NULL AND dateHeurePrevue > :maintenant AND dateHeurePrevue <= :limite " +
            "ORDER BY dateHeurePrevue ASC"
    )
    suspend fun obtenirSeancesARappeler(maintenant: Long, limite: Long) : List<EntrainementEntity>

    @Query("UPDATE entrainements SET rappelEnvoye = 1 WHERE id = :id")
    suspend fun marquerRappelEnvoye(id: Int)

    @Transaction
    @Query("SELECT * FROM entrainements WHERE id = :id")
    suspend fun getEntrainementAvecExercices(id: Int) : EntrainementAvecExercices?

    @Transaction
    @Query("SELECT * FROM entrainements WHERE id = :id")
    fun observerEntrainementAvecExercices(id: Int) : Flow<EntrainementAvecExercices?>
}
