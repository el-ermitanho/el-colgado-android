package io.github.el_ermitanho.elcolgado.logica

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CompartirTest {
    private val punto = Punto(4.6533326, -74.0, 12, 5)
    private val nota = Nota("a", 1, Opcion.DUDA).grabada(1, true).transcrita("Vista, torre verde")
        .conPunto(EleccionDePunto.Eleccion(punto, EstadoPunto.EXACTO))
    private val aproximada = nota.copy(estadoPunto = EstadoPunto.APROXIMADO)

    private fun texto(nota: Nota, conUbicacion: Boolean) = Compartir.texto(nota, "Vista · 3 ene", conUbicacion)

    @Test fun `lleva el encabezado y el texto, sin la ubicacion`() {
        assertEquals("Vista · 3 ene\n\nVista, torre verde", texto(nota, false))
    }

    @Test fun `lleva lo corregido y no la respuesta`() {
        val corregida = nota.corregida("Faro", Tipo.VISTA, false).respondida("Es un hotel")
        assertEquals("Vista · 3 ene\n\nFaro", texto(corregida, false))
    }

    @Test fun `la ubicacion va solo si se pide, y dice si es aproximada`() {
        assertEquals("Vista · 3 ene\n\nVista, torre verde\n\nUbicación: 4.653333,-74.000000 (±12 m)", texto(nota, true))
        assertEquals("Vista · 3 ene\n\nVista, torre verde\n\nUbicación aproximada: 4.653333,-74.000000 (±12 m)", texto(aproximada, true))
    }

    @Test fun `sin punto no inventa ubicacion`() {
        assertFalse("Ubicación" in texto(nota.copy(punto = null), true))
    }

    @Test fun `el punto usa punto decimal en cualquier idioma`() {
        val antes = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("es-CO"))
            assertEquals("geo:4.653333,-74.000000", Compartir.geoDelPunto(punto))
            // Cerca de cero, sin notación científica.
            assertEquals("geo:0.000010,0.000000", Compartir.geoDelPunto(Punto(0.00001, 0.0, 1, 1)))
        } finally {
            Locale.setDefault(antes)
        }
    }

    @Test fun `el texto va codificado, con espacios que no se leen como signo mas`() {
        assertEquals("geo:0,0?q=Calle%2072%20%23%2010%20%2B%20caf%C3%A9%20%26%20pan", Compartir.geoDelTexto("Calle 72 # 10 + café & pan"))
    }
}
