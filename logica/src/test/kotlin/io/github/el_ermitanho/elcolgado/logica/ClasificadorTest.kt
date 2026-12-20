package io.github.el_ermitanho.elcolgado.logica

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClasificadorTest {
    private fun duda(t: String) = Clasificador.clasificar(Opcion.DUDA, t)
    private fun direccion(t: String) = Clasificador.clasificar(Opcion.DIRECCION, t)

    @Test fun `la primera palabra decide el tipo`() {
        assertEquals(Tipo.VISTA, duda("Vista, un edificio raro").tipo)
        assertEquals(Tipo.DUDA, duda("duda por qué esta calle").tipo)
        assertEquals(Tipo.VALIDAR, duda("VALIDAR si el puente abrió").tipo)
        assertEquals(Tipo.VALIDAR, duda("Validación: horario").tipo)
        assertEquals(Tipo.DIRECCION, duda("Dirección taller de frenos").tipo)
        assertEquals(Tipo.NOTA, duda("Revisar la cadena").tipo)
        assertEquals(Tipo.NOTA, duda("").tipo)
    }

    @Test fun `una palabra parecida no cuenta`() = assertEquals(Tipo.NOTA, duda("vistazo al taller").tipo)

    @Test fun `acepta signos antes de la primera palabra`() = assertEquals(Tipo.DUDA, duda("¿Duda? algo").tipo)

    @Test fun `ignora arcano solo al comienzo`() {
        val c = duda("Arcano, vista, edificio con torre verde, validar")
        assertEquals(Tipo.VISTA, c.tipo)
        assertTrue(c.porComprobar)
        assertEquals(Tipo.NOTA, duda("el arcano vista").tipo)
        assertEquals(Tipo.NOTA, duda("arcano").tipo)
    }

    @Test fun `validar en medio marca por comprobar sin cambiar el tipo`() {
        assertTrue(duda("Vista, torre verde, validar qué es").porComprobar)
        assertFalse(duda("Validar si el puente abrió").porComprobar)
        assertTrue(duda("Validar si abrió y validar el horario").porComprobar)
        assertFalse(duda("Arcano validar el puente").porComprobar)
        assertFalse(duda("Vista, torre verde").porComprobar)
    }

    @Test fun `el nombre de la direccion no lleva la palabra direccion`() {
        assertEquals("Taller de Frenos", duda("Dirección, Taller de Frenos.").nombre)
        assertEquals("calle 72 con 10", duda("arcano dirección calle 72 con 10").nombre)
        assertEquals("", duda("Dirección").nombre)
    }

    @Test fun `solo las direcciones tienen nombre`() = assertEquals("", duda("Vista, torre").nombre)

    @Test fun `guardar direccion siempre es direccion`() {
        val c = direccion("Vista al río, validar")
        assertEquals(Tipo.DIRECCION, c.tipo)
        assertEquals("Vista al río, validar", c.nombre)
        assertFalse(c.porComprobar)
        assertEquals("taller", direccion("dirección: taller").nombre)
    }
}
