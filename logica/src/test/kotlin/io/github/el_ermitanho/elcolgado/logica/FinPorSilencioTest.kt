package io.github.el_ermitanho.elcolgado.logica

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FinPorSilencioTest {
    private val fin = FinPorSilencio(Tiempos(silencio = 3_000, espera = 5_000, maximo = 60_000))
    private var reloj = 0L

    /** Pasa bloques de 100 ms y devuelve en qué momento se detuvo, o null si sigue. */
    private fun sonar(milis: Long, nivel: (Long) -> Double): Long? {
        val hasta = reloj + milis
        while (reloj < hasta) {
            reloj += 100
            if (!fin.oir(nivel(reloj), reloj)) return reloj
        }
        return null
    }

    /** Voz con pausas cortas entre palabras. */
    private fun voz(fondo: Double, fuerte: Double) = { t: Long -> if (t % 500 == 0L) fondo else fuerte }

    @Test fun `sin voz termina al cumplir la espera`() {
        assertEquals(5_000L, sonar(20_000) { 50.0 })
        assertFalse(fin.huboVoz)
    }

    @Test fun `termina tres segundos despues de la ultima voz`() {
        sonar(1_000) { 50.0 }
        assertEquals(null, sonar(2_000, voz(50.0, 1_500.0)))
        assertTrue(fin.huboVoz)
        // En 3000 ms hay una pausa entre palabras: la última voz fue en 2900.
        assertEquals(5_900L, sonar(10_000) { 50.0 })
    }

    @Test fun `una pausa corta no corta el dictado`() {
        sonar(500) { 50.0 }
        sonar(900, voz(50.0, 1_500.0))
        assertEquals(null, sonar(2_500) { 50.0 })
        assertEquals(null, sonar(1_000, voz(50.0, 1_500.0)))
    }

    @Test fun `hablar sin parar llega hasta el maximo`() = assertEquals(60_000L, sonar(90_000, voz(50.0, 1_500.0)))

    @Test fun `en la moto el ruido constante no es voz`() {
        assertEquals(5_000L, sonar(20_000) { t -> 2_000.0 + t % 300 })
        assertFalse(fin.huboVoz)
    }

    @Test fun `en la moto se oye la voz sobre el ruido`() {
        sonar(1_000) { 1_000.0 }
        sonar(1_900, voz(1_000.0, 4_000.0))
        assertTrue(fin.huboVoz)
        assertEquals(5_900L, sonar(10_000) { 1_000.0 })
    }

    @Test fun `un ruido que aparece despues termina siendo fondo`() {
        sonar(500) { 300.0 }
        sonar(500, voz(300.0, 3_000.0))
        val detuvo = sonar(50_000) { 1_000.0 }
        assertTrue("se detuvo en $detuvo", detuvo != null && detuvo < 10_000)
    }

    @Test fun `un susurro por debajo del minimo no cuenta`() {
        sonar(500) { 10.0 }
        sonar(500) { 200.0 }
        assertFalse(fin.huboVoz)
        sonar(200) { 201.0 }
        assertFalse(fin.huboVoz)
        sonar(100) { 201.0 }
        assertTrue(fin.huboVoz)
    }

    @Test fun `los golpes sueltos no son voz ni alargan la espera`() {
        assertEquals(5_000L, sonar(20_000) { t -> if (t % 500 in 0..100) 3_000.0 else 50.0 })
        assertFalse(fin.huboVoz)
    }

    @Test fun `el nivel es el volumen medio`() {
        assertEquals(0.0, FinPorSilencio.nivel(shortArrayOf(5), 0), 0.0)
        assertEquals(5.0, FinPorSilencio.nivel(shortArrayOf(3, -4, 5, 5, 100), 4) * 2 / kotlin.math.sqrt(3.0), 0.001)
        assertEquals(30_000.0, FinPorSilencio.nivel(ShortArray(1_600) { -30_000 }, 1_600), 0.001)
    }
}
