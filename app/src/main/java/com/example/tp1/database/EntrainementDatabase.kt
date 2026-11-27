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
    version = 3,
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
                ).addMigrations(MIGRATION_2_3)
                    .addCallback(DonneesInitiales)
                    .build().also { INSTANCE = it }
            }
        }
    }
}
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val table = "exercice_seance" // must match your @Entity tableName

        db.execSQL("ALTER TABLE $table ADD COLUMN tempRappelPrevue INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE $table ADD COLUMN rappelIsActif INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE $table ADD COLUMN rappelIsEnovyer INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE $table ADD COLUMN distance REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE $table ADD COLUMN duree INTEGER NOT NULL DEFAULT 0")
    }
}
