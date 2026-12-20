package io.github.el_ermitanho.elcolgado.logica

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatoDeRegistroTest {
    @Test fun `linea sin nulos, saltos ni separadores dentro del valor`() =
        assertTrue(
            FormatoDeRegistro.linea(0L, "VOZ", "fin", listOf("ms" to 12, "nada" to null, "t" to "a | b\nc"))
                .endsWith(" | VOZ | fin | ms=12 | t=a / b c"),
        )

    @Test fun `la pila lleva tipos y lugares pero nunca mensajes`() {
        val e = IllegalStateException("texto dictado 4.6097", RuntimeException("otro secreto"))
        val pila = FormatoDeRegistro.pila(e)
        assertTrue(pila.contains("IllegalStateException"))
        assertTrue(pila.contains("causa: java.lang.RuntimeException"))
        assertTrue(pila.contains("FormatoDeRegistroTest.kt"))
        assertFalse(pila.contains("dictado"))
        assertFalse(pila.contains("secreto"))
    }

    @Test fun `conserva las ultimas lineas que caben`() {
        val archivos = listOf(listOf("h1", "h2"), listOf("a1", "a2"))
        assertEquals("a2\nh1\nh2", FormatoDeRegistro.ultimasLineas(archivos, 9))
        assertEquals("h1\nh2", FormatoDeRegistro.ultimasLineas(archivos, 8))
        assertEquals("a1\na2\nh1\nh2", FormatoDeRegistro.ultimasLineas(archivos, 100))
    }
}
