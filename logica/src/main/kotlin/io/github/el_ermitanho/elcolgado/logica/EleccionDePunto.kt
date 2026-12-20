package io.github.el_ermitanho.elcolgado.logica

/** Con qué ubicación se queda la nota. */
object EleccionDePunto {
    data class Eleccion(val punto: Punto?, val estado: EstadoPunto)

    private const val BUENA = 25
    private const val ACEPTABLE = 100

    /** Ya no vale la pena esperar una mejor: en marcha, seguir esperando aleja del sitio. */
    fun basta(punto: Punto) = punto.precision <= BUENA

    /** La medida más precisa; si no llegó ninguna, la última conocida, siempre como aproximada. */
    fun elegir(medidas: List<Punto>, conocidas: List<Punto>): Eleccion {
        val medida = medidas.minByOrNull { it.precision }
        if (medida != null) {
            return Eleccion(medida, if (medida.precision <= ACEPTABLE) EstadoPunto.EXACTO else EstadoPunto.APROXIMADO)
        }
        val conocida = conocidas.maxByOrNull { it.hora } ?: return Eleccion(null, EstadoPunto.SIN_UBICACION)
        return Eleccion(conocida, EstadoPunto.APROXIMADO)
    }
}
