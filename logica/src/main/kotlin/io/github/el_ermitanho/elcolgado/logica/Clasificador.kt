package io.github.el_ermitanho.elcolgado.logica

/** Decide el tipo de la nota por la primera palabra dictada. */
object Clasificador {
    /** @property nombre solo en las direcciones: lo dicho, sin la palabra «dirección». */
    data class Clasificacion(val tipo: Tipo, val nombre: String, val porComprobar: Boolean)

    private val PRIMERA = Regex("[\\p{L}\\p{N}\\p{M}]+")
    private val BORDES = Regex("^[^\\p{L}\\p{N}]+")

    fun clasificar(opcion: Opcion, dictado: String): Clasificacion {
        val dicho = sinPrimera(dictado, "arcano")
        val palabras = Palabras.de(dicho)
        val tipo = if (opcion == Opcion.DIRECCION) Tipo.DIRECCION else tipoDe(palabras.firstOrNull())
        return Clasificacion(
            tipo,
            nombre = if (tipo == Tipo.DIRECCION) sinPrimera(dicho, "direccion").trim().trimEnd('.', ',') else "",
            porComprobar = opcion == Opcion.DUDA && "validar" in palabras.drop(1),
        )
    }

    private fun tipoDe(primera: String?) = when (primera) {
        "direccion" -> Tipo.DIRECCION
        "vista" -> Tipo.VISTA
        "duda" -> Tipo.DUDA
        "validar", "validacion" -> Tipo.VALIDAR
        else -> Tipo.NOTA
    }

    /** Quita [palabra] si es la primera, con la puntuación que la sigue. Lo demás queda como se dictó. */
    private fun sinPrimera(texto: String, palabra: String): String {
        val primera = PRIMERA.find(texto) ?: return texto
        if (Palabras.de(primera.value) != listOf(palabra)) return texto
        return BORDES.replace(texto.substring(primera.range.last + 1), "")
    }
}
