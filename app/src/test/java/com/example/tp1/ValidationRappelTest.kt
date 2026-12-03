package com.example.tp1

import com.example.tp1.viewmodel.validerRappel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidationRappelTest {

    private val maintenant = 1_800_000_000_000L

    @Test
    fun rappelInactif_dateFacultative() {
        assertNull(validerRappel(rappelActif = false, dateHeurePrevue = null, maintenant = maintenant))
        assertNull(validerRappel(rappelActif = false, dateHeurePrevue = maintenant - 1, maintenant = maintenant))
    }

    @Test
    fun rappelActif_sansDate_estRefuse() {
        assertEquals(R.string.erreur_rappel_date_requise, validerRappel(true, null, maintenant))
    }

    @Test
    fun rappelActif_datePasseeOuMaintenant_estRefusee() {
        assertEquals(R.string.erreur_rappel_date_passee, validerRappel(true, maintenant - 60_000, maintenant))
        assertEquals(R.string.erreur_rappel_date_passee, validerRappel(true, maintenant, maintenant))
    }

    @Test
    fun rappelActif_dateFuture_estAcceptee() {
        assertNull(validerRappel(true, maintenant + 60_000, maintenant))
    }
}
