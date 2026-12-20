package io.github.el_ermitanho.elcolgado.logica

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IdiomasTest {
    @Test fun `elige el espanol mas cercano`() {
        assertEquals("es-CO", Idiomas.espanol(listOf("es-ES", "es-CO")))
        assertEquals("es-US", Idiomas.espanol(listOf("en-US", "es-ES", "es-US")))
        assertEquals("es_AR", Idiomas.espanol(listOf("en-US", "es_AR")))
        assertEquals("es", Idiomas.espanol(listOf("es")))
        assertNull(Idiomas.espanol(listOf("en-US", "est-EE")))
    }
}
