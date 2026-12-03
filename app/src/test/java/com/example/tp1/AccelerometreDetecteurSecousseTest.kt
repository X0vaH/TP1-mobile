package com.example.tp1

import com.example.tp1.sensor.AccelerometreDetecteurSecousse
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccelerometreDetecteurSecousseTest {

    @Test
    fun appareilImmobile_neEstPasUneSecousse() {
        // Posé à plat : environ 9,8 m/s² sur l'axe z.
        assertFalse(AccelerometreDetecteurSecousse.estSecousse(0f, 0f, 9.8f))
    }

    @Test
    fun mouvementDouxSousLeSeuil_neEstPasUneSecousse() {
        assertFalse(AccelerometreDetecteurSecousse.estSecousse(5f, 5f, 12f))
    }

    @Test
    fun mouvementBrusque_estUneSecousse() {
        assertTrue(AccelerometreDetecteurSecousse.estSecousse(25f, 20f, 15f))
    }
}
