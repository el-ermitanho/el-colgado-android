package io.github.el_ermitanho.elcolgado.logica

import org.junit.Test
import org.junit.Assert.assertEquals

class TextoOidoTest {
    private val oido = TextoOido()

    @Test fun `sin resultados queda vacio`() = assertEquals("", oido.texto())

    @Test fun `usa la primera hipotesis con texto`() {
        oido.cerrar(listOf("", " ", "torre verde", "otra"))
        assertEquals("torre verde", oido.texto())
    }

    @Test fun `el final manda sobre el parcial`() {
        oido.parcial(listOf("tore"))
        oido.cerrar(listOf("torre verde"))
        assertEquals("torre verde", oido.texto())
    }

    @Test fun `si el final llega vacio usa el ultimo parcial`() {
        oido.parcial(listOf("torre"))
        oido.parcial(listOf("torre verde"))
        oido.cerrar(listOf(""))
        assertEquals("torre verde", oido.texto())
    }

    @Test fun `un parcial vacio no borra el anterior`() {
        oido.parcial(listOf("torre verde"))
        oido.parcial(listOf(""))
        oido.parcial(emptyList())
        oido.cerrar(emptyList())
        assertEquals("torre verde", oido.texto())
    }

    @Test fun `junta los segmentos sin repetir parciales`() {
        oido.parcial(listOf("vista"))
        oido.cerrar(listOf("vista"))
        oido.cerrar(listOf(""))
        oido.parcial(listOf("torre verde"))
        oido.cerrar(emptyList())
        assertEquals("vista torre verde", oido.texto())
    }

    @Test fun `un parcial sin cerrar tambien cuenta`() {
        oido.cerrar(listOf("vista"))
        oido.parcial(listOf("torre"))
        assertEquals("vista torre", oido.texto())
    }
}
