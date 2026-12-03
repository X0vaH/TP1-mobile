package com.example.tp1

import android.app.Application
import com.example.tp1.database.EntrainementDatabase
import com.example.tp1.network.ExerciceApiService
import com.example.tp1.network.RetrofitInstance
import com.example.tp1.repository.RoomEntrainementRepository
import com.example.tp1.sensor.AccelerometreDetecteurSecousse
import com.example.tp1.sensor.IDetecteurSecousse

class EntrainementApplication : Application() {
    val database by lazy { EntrainementDatabase.getInstance(this) }
    val exerciceApiService by lazy { RetrofitInstance.api }
    val repository by lazy { RoomEntrainementRepository(
        database,
        database.entrainementDao(),
        database.exerciceSeanceDao(),
        exerciceApiService
    )}
    val detecteurSecousse: IDetecteurSecousse by lazy { AccelerometreDetecteurSecousse(this) }
}