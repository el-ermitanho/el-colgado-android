package io.github.el_ermitanho.elcolgado.logica

import org.junit.Assert.assertEquals
import org.junit.Test

class PalabrasTest {
    @Test fun `quita tildes, mayusculas y puntuacion`() =
        assertEquals(listOf("direccion", "taller", "de", "frenos"), Palabras.de("¡Dirección, taller de FRENOS!"))

    @Test fun `conserva los numeros`() = assertEquals(listOf("calle", "72", "con", "10"), Palabras.de("Calle 72 con 10"))

    @Test fun `la ene no se vuelve n`() = assertEquals(listOf("año"), Palabras.de("Año"))

    @Test fun `la ene descompuesta es la misma`() = assertEquals(listOf("año"), Palabras.de("an\u0303o"))

    @Test fun `sin palabras queda vacio`() = assertEquals(emptyList<String>(), Palabras.de(" … ¿? "))
}
