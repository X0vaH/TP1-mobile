package com.example.tp1.database

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.tp1.database.dao.EntrainementDAO
import com.example.tp1.database.dao.ExerciceSeanceDAO
import com.example.tp1.database.entity.EntrainementEntity
import com.example.tp1.database.entity.ExerciceSeanceEntity

@Database(
    entities = [EntrainementEntity::class, ExerciceSeanceEntity::class],
    version = 6,
    exportSchema = true
)
abstract class EntrainementDatabase : RoomDatabase() {

    abstract fun entrainementDao() : EntrainementDAO
    abstract fun exerciceSeanceDao() : ExerciceSeanceDAO

    companion object {
        @Volatile
        private var INSTANCE: EntrainementDatabase? = null

        fun getInstance(context: Context) : EntrainementDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    EntrainementDatabase::class.java,
                    "entrainements_database.db"
                ).addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .addCallback(DonneesInitiales)
                    .build().also { INSTANCE = it }
            }
        }
    }
}
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val table = "exercices_seance" // doit correspondre au tableName de ExerciceSeanceEntity

        db.execSQL("ALTER TABLE $table ADD COLUMN tempRappelPrevue INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE $table ADD COLUMN rappelIsActif INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE $table ADD COLUMN rappelIsEnovyer INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE $table ADD COLUMN distance REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE $table ADD COLUMN duree INTEGER NOT NULL DEFAULT 0")
    }
}

// Ajoute les résultats du suivi GPS à la séance. Colonnes nullables : absentes tant qu'aucun suivi n'a été fait.
// Les données existantes sont conservées.
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE entrainements ADD COLUMN distanceParcourueKm REAL")
        db.execSQL("ALTER TABLE entrainements ADD COLUMN dureeReelleSecondes INTEGER")
    }
}

// Ajoute le rappel de séance à la table entrainements : date/heure prévue (nullable),
// rappel actif et rappel envoyé (faux par défaut). Les données existantes sont conservées.
// NB : les colonnes de rappel ajoutées par erreur à exercices_seance (2 → 3) sont laissées telles quelles.
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE entrainements ADD COLUMN dateHeurePrevue INTEGER")
        db.execSQL("ALTER TABLE entrainements ADD COLUMN rappelActif INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE entrainements ADD COLUMN rappelEnvoye INTEGER NOT NULL DEFAULT 0")
    }
}

// Retire de exercices_seance les colonnes de rappel, de distance et de durée ajoutées par erreur à la version 3
// (ces informations appartiennent à la séance, voir les migrations 3 -> 4 et 4 -> 5).
// SQLite ne permet pas de retirer des colonnes sur les anciennes versions d'Android : la table est recréée
// et les exercices existants sont copiés tels quels.
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `exercices_seance_nouvelle` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`entrainementId` INTEGER NOT NULL, " +
                "`idExterne` TEXT NOT NULL, " +
                "`nom` TEXT NOT NULL, " +
                "`cible` TEXT NOT NULL, " +
                "`equipement` TEXT NOT NULL, " +
                "`series` INTEGER NOT NULL, " +
                "`repetitions` INTEGER NOT NULL, " +
                "`charge` REAL NOT NULL, " +
                "FOREIGN KEY(`entrainementId`) REFERENCES `entrainements`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL(
            "INSERT INTO exercices_seance_nouvelle " +
                "(id, entrainementId, idExterne, nom, cible, equipement, series, repetitions, charge) " +
                "SELECT id, entrainementId, idExterne, nom, cible, equipement, series, repetitions, charge " +
                "FROM exercices_seance"
        )
        db.execSQL("DROP TABLE exercices_seance")
        db.execSQL("ALTER TABLE exercices_seance_nouvelle RENAME TO exercices_seance")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_exercices_seance_entrainementId` " +
                "ON `exercices_seance` (`entrainementId`)"
        )
    }
}
