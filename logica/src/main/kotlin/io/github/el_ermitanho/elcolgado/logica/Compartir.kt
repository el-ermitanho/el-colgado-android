package io.github.el_ermitanho.elcolgado.logica

import java.net.URLEncoder
import java.util.Locale

/** Lo que sale de la app cuando la persona lo pide: el texto para Claude y los enlaces `geo:` para El Carro. */
object Compartir {
    /** @param encabezado tipo y fecha, como se leen en pantalla. La ubicación solo va si [conUbicacion]. */
    fun texto(nota: Nota, encabezado: String, conUbicacion: Boolean): String {
        val punto = nota.punto.takeIf { conUbicacion }
        val nombre = if (nota.estadoPunto == EstadoPunto.APROXIMADO) "Ubicación aproximada" else "Ubicación"
        return listOfNotNull(encabezado, nota.titulo, punto?.let { "$nombre: ${coordenadas(it)} (±${it.precision} m)" })
            .joinToString("\n\n")
    }

    fun geoDelPunto(punto: Punto) = "geo:${coordenadas(punto)}"

    /** Para buscar un sitio por su nombre o dirección. */
    fun geoDelTexto(texto: String) = "geo:0,0?q=" + URLEncoder.encode(texto, "UTF-8").replace("+", "%20")

    /** Seis decimales: unos 10 cm. Siempre con punto decimal, que es lo que entiende `geo:`. */
    private fun coordenadas(punto: Punto) = String.format(Locale.US, "%.6f,%.6f", punto.latitud, punto.longitud)
}
