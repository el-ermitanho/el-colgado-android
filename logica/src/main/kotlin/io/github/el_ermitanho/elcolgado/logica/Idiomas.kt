package io.github.el_ermitanho.elcolgado.logica

/** De los idiomas que ofrece el reconocedor, el español más cercano al de Colombia. */
object Idiomas {
    private val PREFERIDOS = listOf("es-CO", "es-419", "es-US", "es-MX", "es-ES")

    fun espanol(disponibles: List<String>): String? =
        PREFERIDOS.firstOrNull { it in disponibles }
            ?: disponibles.firstOrNull { it.replace('_', '-').substringBefore('-') == "es" }
}
