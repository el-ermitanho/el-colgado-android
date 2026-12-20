package io.github.el_ermitanho.elcolgado.logica

/**
 * Arma el texto con lo que va entregando el reconocedor. Algunos mandan el resultado final vacío
 * aunque el texto sí llegó en los parciales; en ese caso vale el último parcial.
 */
class TextoOido {
    private val cerrados = mutableListOf<String>()
    private var pendiente = ""

    fun parcial(hipotesis: List<String>) {
        pendiente = primera(hipotesis) ?: pendiente
    }

    /** Termina un segmento, o la frase completa si no hay segmentos. */
    fun cerrar(hipotesis: List<String>) {
        cerrados += primera(hipotesis) ?: pendiente
        pendiente = ""
    }

    fun texto(): String = (cerrados + pendiente).filter { it.isNotBlank() }.joinToString(" ")

    private fun primera(hipotesis: List<String>) = hipotesis.firstOrNull { it.isNotBlank() }?.trim()
}
