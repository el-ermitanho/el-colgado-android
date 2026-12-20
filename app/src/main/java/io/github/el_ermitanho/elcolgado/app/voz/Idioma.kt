package io.github.el_ermitanho.elcolgado.app.voz

/** Estado del español en el reconocedor del dispositivo. */
sealed interface Idioma {
    data class Listo(val codigo: String) : Idioma
    data class PorDescargar(val codigo: String) : Idioma
    data class NoDisponible(val motivo: String) : Idioma
}
