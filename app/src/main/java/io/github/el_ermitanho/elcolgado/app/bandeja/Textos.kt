package io.github.el_ermitanho.elcolgado.app.bandeja

import io.github.el_ermitanho.elcolgado.logica.EstadoPunto
import io.github.el_ermitanho.elcolgado.logica.EstadoTexto
import io.github.el_ermitanho.elcolgado.logica.Nota
import io.github.el_ermitanho.elcolgado.logica.Pestana
import io.github.el_ermitanho.elcolgado.logica.Tipo
import java.text.DateFormat
import java.util.Date

/** Cómo se lee cada cosa en pantalla. */
internal val Tipo.nombre get() = when (this) {
    Tipo.NOTA -> "Nota"
    Tipo.VISTA -> "Vista"
    Tipo.DUDA -> "Duda"
    Tipo.VALIDAR -> "Validar"
    Tipo.DIRECCION -> "Dirección"
}

internal val Pestana.nombre get() = when (this) {
    Pestana.COLGADAS -> "Colgadas"
    Pestana.RESUELTAS -> "Resueltas"
    Pestana.DIRECCIONES -> "Direcciones"
}

internal fun fecha(momento: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(momento))

internal fun encabezado(nota: Nota) =
    listOfNotNull(nota.tipo.nombre, "por comprobar".takeIf { nota.porComprobar }, fecha(nota.creada)).joinToString(" · ")

internal fun contenido(nota: Nota) = nota.titulo.ifBlank {
    when (nota.estadoTexto) {
        EstadoTexto.GRABANDO -> "Grabando…"
        EstadoTexto.PENDIENTE -> "Pendiente de transcribir"
        EstadoTexto.SIN_TRANSCRIBIR -> "Sin transcribir: escúchala y escribe el texto"
        EstadoTexto.LISTO -> "Sin nombre"
    }
}

internal fun lugar(nota: Nota): String = when (nota.estadoPunto) {
    EstadoPunto.BUSCANDO -> "Buscando ubicación…"
    EstadoPunto.EXACTO -> "Ubicación a ±${nota.punto?.precision} m"
    EstadoPunto.APROXIMADO -> "Ubicación aproximada, medida el ${fecha(nota.punto?.hora ?: nota.creada)}"
    EstadoPunto.SIN_UBICACION -> if (nota.tipo == Tipo.DIRECCION) "Sin punto" else "Sin ubicación"
}
