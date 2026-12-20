package io.github.el_ermitanho.elcolgado.logica

enum class Pestana { COLGADAS, RESUELTAS, DIRECCIONES }

/** Qué notas se ven en cada pestaña. */
object Bandeja {
    fun pestana(nota: Nota) = when {
        nota.tipo == Tipo.DIRECCION -> Pestana.DIRECCIONES
        nota.resuelta -> Pestana.RESUELTAS
        else -> Pestana.COLGADAS
    }

    /**
     * Las notas de [pestana], solo de [tipo] si no es nulo. Cada palabra de [busqueda] debe ser el comienzo de alguna
     * palabra de la nota: «torr ver» encuentra «Torre verde».
     */
    fun filtrar(notas: List<Nota>, pestana: Pestana, tipo: Tipo? = null, busqueda: String = ""): List<Nota> {
        val buscadas = Palabras.de(busqueda)
        return notas.filter { nota ->
            pestana(nota) == pestana && (tipo == null || nota.tipo == tipo) && contiene(nota, buscadas)
        }
    }

    private fun contiene(nota: Nota, buscadas: List<String>): Boolean {
        val palabras = Palabras.de("${nota.titulo} ${nota.texto} ${nota.respuesta}")
        return buscadas.all { buscada -> palabras.any { it.startsWith(buscada) } }
    }
}
