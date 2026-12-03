package com.example.tp1.repository

import retrofit2.HttpException
import com.example.tp1.R
import com.example.tp1.data.Entrainement
import com.example.tp1.data.ExerciceSeance
import com.example.tp1.data.TypeActivite
import androidx.room.withTransaction
import com.example.tp1.database.EntrainementDatabase
import com.example.tp1.database.dao.EntrainementDAO
import com.example.tp1.database.dao.ExerciceSeanceDAO
import com.example.tp1.database.toEntity
import com.example.tp1.database.toModel
import com.example.tp1.network.ExerciceApiService
import com.example.tp1.network.ExerciceDTO
import com.example.tp1.util.ExceptionLocalisee
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.IOException

class RoomEntrainementRepository(
    private val database: EntrainementDatabase,
    private val entrainementDao: EntrainementDAO,
    private val exerciceSeanceDao: ExerciceSeanceDAO,
    private val apiService: ExerciceApiService,
    // Accès aux ressources traduites (langue de l'API, textes enregistrés lors d'une importation)
    private val texte: FournisseurTexte
) : IEntrainementRepository {

    // La langue demandée à MoveBase suit la langue des ressources de l'application (values / values-en)
    private val langueApi: String
        get() = texte.texte(R.string.langue_api)

    override suspend fun chargerEntrainements(): List<Entrainement> {
        return entrainementDao.chargerTousLesEntrainements().map { entity ->
            entity.toModel()
        }
    }

    override fun observerEntrainements(): Flow<List<Entrainement>> {
        return entrainementDao.obtenirTousLesEntrainements().map { entities ->
            entities.map { entity -> entity.toModel() }
        }
    }


    override suspend fun obtenirParId(id: Int): Entrainement? {
        return entrainementDao.trouverParId(id)?.toModel()
    }

    override suspend fun obtenirAvecExercices(id: Int): Entrainement? {
        return entrainementDao.getEntrainementAvecExercices(id)?.toModel()
    }

    override fun observerAvecExercices(id: Int): Flow<Entrainement?> {
        return entrainementDao.observerEntrainementAvecExercices(id).map { it?.toModel() }
    }

    override suspend fun modifier(entrainement: Entrainement) {
        if (entrainement.titre.trim().length < 3) throw ExceptionLocalisee(R.string.error_title)
        if (entrainement.lieu.isBlank()) throw ExceptionLocalisee(R.string.erreur_location)
        if (entrainement.intensite !in 1..10) throw ExceptionLocalisee(R.string.erreur_intensite_plage)
        if (entrainement.rappelActif && entrainement.dateHeurePrevue == null) {
            throw ExceptionLocalisee(R.string.erreur_rappel_date_requise)
        }
        // Lecture dans la transaction : le Worker peut marquer le rappel envoyé en même temps
        database.withTransaction {
            val actuel = obtenirParId(entrainement.id)
                ?: throw ExceptionLocalisee(R.string.erreur_seance_inexistante)
            // Le rappel redevient « non envoyé » si la date/heure change ou si le rappel est réactivé
            val rappelEnvoye =
                if (entrainement.dateHeurePrevue != actuel.dateHeurePrevue ||
                    (entrainement.rappelActif && !actuel.rappelActif)
                ) false else actuel.rappelEnvoye
            entrainementDao.modifierEntrainement(
                actuel.copy(
                    titre = entrainement.titre.trim(),
                    activite = entrainement.activite,
                    lieu = entrainement.lieu.trim(),
                    exterieur = entrainement.exterieur,
                    intensite = entrainement.intensite,
                    notes = entrainement.notes,
                    dateHeurePrevue = entrainement.dateHeurePrevue,
                    rappelActif = entrainement.rappelActif,
                    rappelEnvoye = rappelEnvoye
                ).toEntity()
            )
            remplacerExercices(id = actuel.id, exercices = entrainement.exercices)
        }
    }

    override suspend fun ajouter(entrainement: Entrainement) {
        if (entrainement.rappelActif && entrainement.dateHeurePrevue == null) {
            throw ExceptionLocalisee(R.string.erreur_rappel_date_requise)
        }
        database.withTransaction {
            // Une nouvelle séance n'a jamais encore reçu de rappel
            val id = entrainementDao.insererEntrainement(
                entrainement.toEntity().copy(id = 0, rappelEnvoye = false)
            )
            remplacerExercices(id = id.toInt(), exercices = entrainement.exercices)
        }
    }

    private suspend fun remplacerExercices(id: Int, exercices: List<ExerciceSeance>) {
        exerciceSeanceDao.supprimerParEntrainement(id)
        exerciceSeanceDao.insererExercices(exercices.map { it.toEntity(id) })
    }

    override suspend fun basculerComplete(id: Int) {
        var entrainement = entrainementDao.trouverParId(id)?.toModel()
            ?: throw ExceptionLocalisee(R.string.erreur_seance_inexistante)
        entrainement = entrainement.copy(estComplete = !entrainement.estComplete)
        entrainementDao.modifierEntrainement(entrainement.toEntity())
    }

    override suspend fun enregistrerSuivi(id: Int, distanceKm: Float, dureeSecondes: Int) {
        entrainementDao.enregistrerSuivi(id, distanceKm, dureeSecondes)
    }

    override suspend fun basculerFavori(id: Int) {
        var entrainement = entrainementDao.trouverParId(id)?.toModel()
            ?: throw ExceptionLocalisee(R.string.erreur_seance_inexistante)
        entrainement = entrainement.copy(estFavori = !entrainement.estFavori)
        entrainementDao.modifierEntrainement(entrainement.toEntity())
    }

    override suspend fun obtenirSeancesARappeler(maintenant: Long, limite: Long): List<Entrainement> {
        return entrainementDao.obtenirSeancesARappeler(maintenant, limite).map { it.toModel() }
    }

    override suspend fun marquerRappelEnvoye(id: Int) {
        entrainementDao.marquerRappelEnvoye(id)
    }

    override suspend fun supprimer(id: Int) {
        entrainementDao.supprimerParId(id)
    }

    override suspend fun rechercherExercicesDepuisApi(
        motCle: String,
        apiKey: String
    ): Result<List<ExerciceDTO>> {
        val recherche = motCle.trim()
        if (recherche.isEmpty()) {
            return Result.failure(ExceptionLocalisee(R.string.erreur_mot_cle_requis))
        }
        if (apiKey.isBlank()) {
            return Result.failure(ExceptionLocalisee(R.string.erreur_cle_api))
        }

        val langue = langueApi
        return appelerMoveBase {
            val reponse = apiService.chercherExercices(
                motCle = recherche,
                apiKey = apiKey,
                langue = langue,
                limite = 100
            )
            if (!reponse.success) throw ExceptionLocalisee(R.string.erreur_recherche_movebase)
            reponse.data.filter { it.lang.equals(langue, ignoreCase = true) }
        }
    }

    override suspend fun obtenirConsignesExercice(
        idExterne: String,
        apiKey: String
    ): Result<ExerciceDTO> {
        if (idExterne.isBlank()) {
            return Result.failure(ExceptionLocalisee(R.string.erreur_exercice_inconnu))
        }
        if (apiKey.isBlank()) {
            return Result.failure(ExceptionLocalisee(R.string.erreur_cle_api))
        }

        val langue = langueApi
        return appelerMoveBase {
            val reponse = apiService.obtenirExercice(id = idExterne, apiKey = apiKey, langue = langue)
            if (!reponse.success) throw ExceptionLocalisee(R.string.erreur_chargement_exercice)
            reponse.data
        }
    }

    private suspend fun <T> appelerMoveBase(appel: suspend () -> T): Result<T> {
        return try {
            Result.success(appel())
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(ExceptionLocalisee(R.string.erreur_reseau_movebase, cause = e))
        } catch (e: HttpException) {
            val erreur = when (e.code()) {
                401, 403 -> ExceptionLocalisee(R.string.erreur_acces_movebase, cause = e)
                429 -> ExceptionLocalisee(R.string.erreur_limite_movebase, cause = e)
                else -> ExceptionLocalisee(R.string.erreur_serveur_movebase, listOf(e.code()), e)
            }
            Result.failure(erreur)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun importerExercice(exercice: ExerciceDTO): Result<Unit> {
        return try {
            // Les notes sont enregistrées dans la langue de l'application au moment de l'importation
            val notes = buildString {
                appendLine(exercice.instructions)
                appendLine()
                appendLine(texte.texte(R.string.import_notes_cible, exercice.target))
                appendLine(texte.texte(R.string.import_notes_equipement, exercice.equipment))
                appendLine(texte.texte(R.string.import_notes_source, exercice.id))
                append(exercice.attribution)
            }

            ajouter(
                Entrainement(
                    id = 0,
                    titre = exercice.name,
                    activite = TypeActivite.MUSCULATION,
                    lieu = texte.texte(R.string.import_lieu_defaut),
                    exterieur = false,
                    intensite = 1,
                    notes = notes,
                    exercices = listOf(
                        ExerciceSeance(
                            idExterne = exercice.id,
                            nom = exercice.name,
                            cible = exercice.target,
                            equipement = exercice.equipment,
                            series = 3,
                            repetitions = 10,
                            charge = 0.0
                        )
                    )
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
