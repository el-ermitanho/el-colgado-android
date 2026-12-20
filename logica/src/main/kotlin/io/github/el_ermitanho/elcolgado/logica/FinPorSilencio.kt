package io.github.el_ermitanho.elcolgado.logica

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Cuánto se graba.
 *
 * @property silencio sin voz después de hablar. @property espera para empezar a hablar. @property maximo en total.
 */
data class Tiempos(val silencio: Long = 3_000, val espera: Long = 5_000, val maximo: Long = 60_000)

/**
 * Detecta el fin del dictado por el volumen, comparado con el ruido de fondo: en la moto el «silencio» suena fuerte.
 * El fondo baja de inmediato con el sonido más suave y sube despacio, para seguir un ruido que crece.
 */
class FinPorSilencio(private val tiempos: Tiempos = Tiempos()) {
    private var fondo = Double.MAX_VALUE
    private var ultimaVoz = 0L
    private var seguidos = 0

    var huboVoz = false
        private set

    /** Recibe el volumen de cada bloque y los milisegundos grabados hasta ahí. Devuelve si hay que seguir. */
    fun oir(nivel: Double, milis: Long): Boolean {
        fondo = min(nivel, fondo * SUBIDA)
        if (nivel > max(VOZ_MINIMA, fondo * SOBRE_EL_FONDO)) {
            seguidos++
            // Un golpe o el roce de la mano suena fuerte, pero dura menos que una palabra.
            if (seguidos >= BLOQUES_DE_VOZ) huboVoz = true
            if (huboVoz) ultimaVoz = milis
        } else {
            seguidos = 0
        }
        val plazo = if (huboVoz) tiempos.silencio else tiempos.espera
        return milis < tiempos.maximo && milis - ultimaVoz < plazo
    }

    companion object {
        private const val SUBIDA = 1.01
        private const val SOBRE_EL_FONDO = 2.5
        private const val BLOQUES_DE_VOZ = 3
        private const val VOZ_MINIMA = 200.0

        /** Volumen medio (RMS) de un bloque, de 0 a 32768. */
        fun nivel(bloque: ShortArray, cantidad: Int): Double {
            if (cantidad <= 0) return 0.0
            var suma = 0.0
            for (i in 0 until cantidad) suma += bloque[i].toDouble() * bloque[i]
            return sqrt(suma / cantidad)
        }
    }
}
