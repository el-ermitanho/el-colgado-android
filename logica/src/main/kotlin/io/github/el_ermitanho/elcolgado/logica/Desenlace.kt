package io.github.el_ermitanho.elcolgado.logica

/** Lo que la app contesta al terminar, para no tener que mirar la pantalla. */
enum class Desenlace(val frase: String, val bien: Boolean) {
    GUARDADO("Guardado", true),
    DIRECCION_GUARDADA("Dirección guardada", true),
    DIRECCION_APROXIMADA("Dirección guardada, ubicación aproximada", true),
    SIN_PUNTO("Guardada sin ubicación", false),
    SIN_VOZ("No te escuché", false);

    /** Lo que hay que avisar si, ya con el texto, la nota quedó peor de lo que se dijo. */
    fun correccion(nota: Nota): Desenlace? = de(nota).takeIf { it != this && !it.bien }

    companion object {
        fun de(nota: Nota): Desenlace = when {
            nota.tipo != Tipo.DIRECCION -> if (nota.huboVoz) GUARDADO else SIN_VOZ
            nota.estadoPunto == EstadoPunto.EXACTO -> DIRECCION_GUARDADA
            nota.estadoPunto == EstadoPunto.APROXIMADO -> DIRECCION_APROXIMADA
            nota.huboVoz -> SIN_PUNTO
            else -> SIN_VOZ
        }
    }
}
