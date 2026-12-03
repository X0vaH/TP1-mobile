package com.example.tp1

import com.example.tp1.repository.SuiviRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuiviRepositoryTest {

    @Test
    fun demarrer_activeLeSuiviPourLaSeance() {
        val repository = SuiviRepository()

        assertTrue(repository.demarrer(7))

        assertTrue(repository.etat.value.actif)
        assertEquals(7, repository.etat.value.entrainementId)
    }

    @Test
    fun unSeulSuiviPeutEtreActifALaFois() {
        val repository = SuiviRepository()
        repository.demarrer(1)

        assertFalse(repository.demarrer(2))

        assertEquals(1, repository.etat.value.entrainementId)
    }

    @Test
    fun distanceEtDureeSontCumulees() {
        val repository = SuiviRepository()
        repository.demarrer(1)

        repository.ajouterDistance(120f)
        repository.ajouterDistance(80.5f)
        repository.mettreAJourDuree(95)

        assertEquals(200.5f, repository.etat.value.distanceMetres, 0.001f)
        assertEquals(95L, repository.etat.value.dureeSecondes)
    }

    @Test
    fun sansSuiviActif_lesMisesAJourSontIgnorees() {
        val repository = SuiviRepository()

        repository.ajouterDistance(50f)
        repository.mettreAJourDuree(10)

        assertEquals(0f, repository.etat.value.distanceMetres, 0.001f)
        assertEquals(0L, repository.etat.value.dureeSecondes)
    }

    @Test
    fun terminer_retourneLesResultatsFinauxEtReinitialiseLEtat() {
        val repository = SuiviRepository()
        repository.demarrer(3)
        repository.ajouterDistance(1500f)
        repository.mettreAJourDuree(600)

        val final = repository.terminer()

        assertEquals(3, final.entrainementId)
        assertEquals(1500f, final.distanceMetres, 0.001f)
        assertEquals(600L, final.dureeSecondes)
        assertFalse(repository.etat.value.actif)
        assertEquals(3, repository.suiviTermine.value)
    }

    @Test
    fun acquitterFin_efface_lAttenteDeReponse() {
        val repository = SuiviRepository()
        repository.demarrer(3)
        repository.terminer()

        repository.acquitterFin()

        assertNull(repository.suiviTermine.value)
    }

    @Test
    fun nouveauSuivi_efface_laFinPrecedente() {
        val repository = SuiviRepository()
        repository.demarrer(3)
        repository.terminer()

        repository.demarrer(4)

        assertNull(repository.suiviTermine.value)
    }
}
