package io.github.el_ermitanho.elcolgado.logica

import java.text.Normalizer
import java.util.Locale

/** Las palabras de un dictado, comparables: sin tildes, mayúsculas ni puntuación. La «ñ» se conserva. */
object Palabras {
    private val TILDES = Regex("(?<!n)\\p{Mn}|(?<=n)[\\p{Mn}&&[^\\u0303]]")
    private val SEPARADORES = Regex("[^\\p{L}\\p{N}]+")

    fun de(texto: String): List<String> {
        val sinTildes = TILDES.replace(Normalizer.normalize(texto.lowercase(Locale.ROOT), Normalizer.Form.NFD), "")
        return SEPARADORES.split(Normalizer.normalize(sinTildes, Normalizer.Form.NFC)).filter { it.isNotEmpty() }
    }
}
