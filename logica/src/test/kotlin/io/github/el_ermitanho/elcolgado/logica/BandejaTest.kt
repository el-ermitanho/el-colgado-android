package io.github.el_ermitanho.elcolgado.logica

import org.junit.Assert.assertEquals
import org.junit.Test

class BandejaTest {
    private fun nota(id: String, dictado: String) = Nota(id, 1, Opcion.DUDA).grabada(1, true).transcrita(dictado)

    private val torre = nota("torre", "Vista, Torre verde")
    private val calle = nota("calle", "Duda, por qué esta calle")
    private val hotel = nota("hotel", "Vista, edificio").respondida("Es un hotel").resuelta(true)
    private val taller = nota("taller", "Dirección, taller de frenos")
    private val todas = listOf(torre, calle, hotel, taller)

    private fun ids(pestana: Pestana, tipo: Tipo? = null, busqueda: String = "") =
        Bandeja.filtrar(todas, pestana, tipo, busqueda).map { it.id }

    @Test fun `cada nota esta en una sola pestana`() {
        assertEquals(listOf("torre", "calle"), ids(Pestana.COLGADAS))
        assertEquals(listOf("hotel"), ids(Pestana.RESUELTAS))
        assertEquals(listOf("taller"), ids(Pestana.DIRECCIONES))
    }

    @Test fun `filtra por tipo`() {
        assertEquals(listOf("torre"), ids(Pestana.COLGADAS, Tipo.VISTA))
        assertEquals(emptyList<String>(), ids(Pestana.COLGADAS, Tipo.VALIDAR))
    }

    @Test fun `busca sin tildes ni mayusculas por el comienzo de las palabras`() {
        assertEquals(listOf("calle"), ids(Pestana.COLGADAS, busqueda = "QUE call"))
        assertEquals(listOf("torre"), ids(Pestana.COLGADAS, busqueda = "ver torr"))
        assertEquals(emptyList<String>(), ids(Pestana.COLGADAS, busqueda = "orre"))
        assertEquals(emptyList<String>(), ids(Pestana.COLGADAS, busqueda = "torre roja"))
    }

    @Test fun `busca tambien en la respuesta y en lo corregido`() {
        assertEquals(listOf("hotel"), ids(Pestana.RESUELTAS, busqueda = "hotel"))
        val corregida = torre.corregida("Faro", Tipo.VISTA, false)
        assertEquals(1, Bandeja.filtrar(listOf(corregida), Pestana.COLGADAS, busqueda = "faro").size)
        assertEquals(1, Bandeja.filtrar(listOf(corregida), Pestana.COLGADAS, busqueda = "torre").size)
    }
}
