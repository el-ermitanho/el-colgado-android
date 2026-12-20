package io.github.el_ermitanho.elcolgado.logica

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Líneas del registro, con el formato de los demás Arcanos. De los errores solo salen el tipo y el lugar:
 * un mensaje podría llevar lo dictado o unas coordenadas.
 */
object FormatoDeRegistro {
    private const val LINEAS_DE_PILA = 30

    fun linea(momento: Long, accion: String, fase: String, datos: List<Pair<String, Any?>>): String {
        val hora = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(momento))
        val valores = datos.filter { it.second != null }.map { (clave, valor) -> "$clave=${limpiar(valor.toString())}" }
        return (listOf(hora, accion, fase) + valores).joinToString(" | ")
    }

    fun pila(error: Throwable): String =
        generateSequence(error) { it.cause }.take(5).joinToString("\n    causa: ", prefix = "    ") { e ->
            e.javaClass.name + e.stackTrace.take(LINEAS_DE_PILA).joinToString("") { "\n      en $it" }
        }

    /** Las líneas más recientes que caben en [espacio], en orden. [archivos] va del más reciente al más viejo. */
    fun ultimasLineas(archivos: List<List<String>>, espacio: Int): String {
        var usado = 0
        return archivos.asSequence().flatMap { it.asReversed() }
            .takeWhile { usado += it.length + 1; usado <= espacio }
            .toList().asReversed().joinToString("\n")
    }

    private fun limpiar(texto: String) = texto.replace(" | ", " / ").replace(Regex("[\\r\\n]+"), " ")
}
