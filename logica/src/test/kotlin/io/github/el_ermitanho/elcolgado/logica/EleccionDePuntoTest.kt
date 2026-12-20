package io.github.el_ermitanho.elcolgado.logica

import io.github.el_ermitanho.elcolgado.logica.EleccionDePunto.Eleccion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EleccionDePuntoTest {
    private fun punto(precision: Int, hora: Long = 0) = Punto(4.0, -74.0, precision, hora)

    @Test fun `prefiere la medida mas precisa`() =
        assertEquals(Eleccion(punto(20), EstadoPunto.EXACTO), EleccionDePunto.elegir(listOf(punto(80), punto(20), punto(50)), listOf(punto(1))))

    @Test fun `una medida muy imprecisa es aproximada`() {
        assertEquals(EstadoPunto.EXACTO, EleccionDePunto.elegir(listOf(punto(100)), emptyList()).estado)
        assertEquals(EstadoPunto.APROXIMADO, EleccionDePunto.elegir(listOf(punto(101)), emptyList()).estado)
    }

    @Test fun `sin medidas usa la ultima conocida como aproximada`() =
        assertEquals(Eleccion(punto(5, 9), EstadoPunto.APROXIMADO), EleccionDePunto.elegir(emptyList(), listOf(punto(5, 3), punto(5, 9), punto(5, 7))))

    @Test fun `sin nada queda sin ubicacion`() =
        assertEquals(Eleccion(null, EstadoPunto.SIN_UBICACION), EleccionDePunto.elegir(emptyList(), emptyList()))

    @Test fun `basta con 25 metros`() {
        assertTrue(EleccionDePunto.basta(punto(25)))
        assertFalse(EleccionDePunto.basta(punto(26)))
    }
}
