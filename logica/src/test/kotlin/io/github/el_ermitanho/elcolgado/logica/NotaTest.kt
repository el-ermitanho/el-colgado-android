package io.github.el_ermitanho.elcolgado.logica

import io.github.el_ermitanho.elcolgado.logica.EleccionDePunto.Eleccion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotaTest {
    private val duda = Nota("a", 1, Opcion.DUDA)
    private val direccion = Nota("b", 1, Opcion.DIRECCION)
    private val aqui = Eleccion(Punto(4.0, -74.0, 10, 5), EstadoPunto.EXACTO)
    private val nada = Eleccion(null, EstadoPunto.SIN_UBICACION)

    @Test fun `nace con el tipo de su opcion`() {
        assertEquals(Tipo.NOTA, duda.tipo)
        assertEquals(Tipo.DIRECCION, direccion.tipo)
    }

    @Test fun `al grabarse queda pendiente`() {
        val n = duda.grabada(2_000, huboVoz = false)
        assertEquals(EstadoTexto.PENDIENTE, n.estadoTexto)
        assertEquals(2_000L, n.milis)
        assertFalse(n.huboVoz)
    }

    @Test fun `el texto clasifica y se conserva como se dicto`() {
        val n = duda.grabada(1, true).transcrita("Dirección, taller, validar")
        assertEquals("Dirección, taller, validar", n.texto)
        assertEquals("taller, validar", n.nombre)
        assertEquals(Tipo.DIRECCION, n.tipo)
        assertTrue(n.porComprobar)
        assertEquals(EstadoTexto.LISTO, n.estadoTexto)
    }

    @Test fun `sin texto pero con voz queda sin transcribir`() {
        val n = duda.grabada(1, true).transcrita(" ")
        assertEquals(EstadoTexto.SIN_TRANSCRIBIR, n.estadoTexto)
        assertFalse(n.vacia)
    }

    @Test fun `se rinde al tercer fallo`() {
        val pendiente = duda.grabada(1, true)
        assertEquals(EstadoTexto.PENDIENTE, pendiente.fallida().fallida().estadoTexto)
        val rendida = pendiente.fallida().fallida().fallida()
        assertEquals(EstadoTexto.SIN_TRANSCRIBIR, rendida.estadoTexto)
        assertEquals(3, rendida.intentos)
    }

    @Test fun `recuperar no pierde lo grabado`() {
        val n = duda.recuperada()
        assertEquals(EstadoTexto.PENDIENTE, n.estadoTexto)
        assertEquals(EstadoPunto.SIN_UBICACION, n.estadoPunto)
        assertFalse(n.transcrita("").vacia)
        val lista = duda.grabada(1, true).conPunto(aqui).transcrita("hola")
        assertEquals(lista, lista.recuperada())
    }

    @Test fun `una duda vacia se descarta solo cuando el reconocedor lo confirma`() {
        val muda = duda.grabada(1, huboVoz = false)
        assertFalse(muda.vacia)
        assertFalse(muda.fallida().vacia)
        assertTrue(muda.transcrita("").vacia)
        assertFalse(muda.transcrita("vista torre").vacia)
        assertFalse(duda.grabada(1, huboVoz = true).transcrita("hola").vacia)
    }

    @Test fun `una direccion sin voz vale si tiene punto`() {
        val muda = direccion.grabada(1, huboVoz = false).transcrita("")
        assertFalse(muda.vacia)
        assertFalse(muda.conPunto(aqui).vacia)
        assertTrue(muda.conPunto(nada).vacia)
        assertEquals(aqui.punto, muda.conPunto(aqui).punto)
    }

    @Test fun `contesta segun lo que se guardo`() {
        val voz = { n: Nota -> n.grabada(1, true) }
        val muda = { n: Nota -> n.grabada(1, false) }
        assertEquals(Desenlace.GUARDADO, Desenlace.de(voz(duda).conPunto(nada)))
        assertEquals(Desenlace.SIN_VOZ, Desenlace.de(muda(duda).conPunto(aqui)))
        assertEquals(Desenlace.DIRECCION_GUARDADA, Desenlace.de(muda(direccion).conPunto(aqui)))
        assertEquals(Desenlace.DIRECCION_APROXIMADA, Desenlace.de(voz(direccion).conPunto(aqui.copy(estado = EstadoPunto.APROXIMADO))))
        assertEquals(Desenlace.SIN_PUNTO, Desenlace.de(voz(direccion).conPunto(nada)))
        assertEquals(Desenlace.SIN_VOZ, Desenlace.de(muda(direccion).conPunto(nada)))
        assertEquals(listOf("GUARDADO", "DIRECCION_GUARDADA", "DIRECCION_APROXIMADA"), Desenlace.entries.filter { it.bien }.map { it.name })
        assertTrue(Desenlace.entries.all { it.frase.isNotBlank() })
    }

    @Test fun `corregir cambia lo que se muestra y conserva lo dictado`() {
        val n = duda.grabada(1, true).transcrita("dirección taler").corregida(" Taller ", Tipo.DIRECCION, true)
        assertEquals("Taller", n.titulo)
        assertEquals("dirección taler", n.texto)
        assertFalse(n.porComprobar)
        assertEquals("taler", n.corregida(" ", Tipo.DIRECCION, false).titulo)
        assertTrue(n.corregida("x", Tipo.VISTA, true).porComprobar)
    }

    @Test fun `el titulo es lo dictado cuando no hay nombre`() =
        assertEquals("vista torre", duda.grabada(1, true).transcrita("vista torre").titulo)

    @Test fun `corregir a mano una sin transcribir la completa`() {
        val sin = duda.grabada(1, true).transcrita("")
        assertEquals(EstadoTexto.LISTO, sin.corregida("torre", Tipo.VISTA, false).estadoTexto)
        assertEquals(EstadoTexto.SIN_TRANSCRIBIR, sin.corregida(" ", Tipo.VISTA, false).estadoTexto)
        assertEquals(EstadoTexto.PENDIENTE, duda.grabada(1, true).corregida("torre", Tipo.VISTA, false).estadoTexto)
    }

    @Test fun `la transcripcion que llega tarde no pisa la correccion`() {
        val n = duda.grabada(1, true).corregida("Torre", Tipo.VISTA, true).transcrita("duda torre")
        assertEquals("Torre", n.titulo)
        assertEquals(Tipo.VISTA, n.tipo)
        assertTrue(n.porComprobar)
        assertEquals("duda torre", n.texto)
        assertEquals(EstadoTexto.LISTO, n.estadoTexto)
    }

    @Test fun `resolver quita por comprobar y reabrir no la devuelve`() {
        val n = duda.grabada(1, true).transcrita("vista torre validar").respondida(" Es un hotel ")
        assertEquals("Es un hotel", n.respuesta)
        assertTrue(n.resuelta(false).porComprobar)
        val resuelta = n.resuelta(true)
        assertTrue(resuelta.resuelta)
        assertFalse(resuelta.porComprobar)
        assertFalse(resuelta.resuelta(false).resuelta)
    }

    @Test fun `una direccion no se resuelve`() {
        assertFalse(direccion.resuelta(true).resuelta)
        assertFalse(duda.resuelta(true).corregida("x", Tipo.DIRECCION, false).resuelta)
        assertTrue(duda.resuelta(true).corregida("x", Tipo.VISTA, false).resuelta)
    }

    @Test fun `otra vez vuelve a la cola desde cero`() {
        val n = duda.grabada(1, true).fallida().fallida().fallida().otraVez()
        assertEquals(EstadoTexto.PENDIENTE, n.estadoTexto)
        assertEquals(0, n.intentos)
    }

    @Test fun `lo escrito a mano nunca se descarta`() {
        val muda = duda.grabada(1, huboVoz = false)
        assertFalse(muda.corregida("torre", Tipo.NOTA, false).transcrita("").vacia)
        assertFalse(muda.respondida("algo").transcrita("").vacia)
    }

    @Test fun `una direccion dictada como duda avisa si quedo sin punto`() {
        val dictada = duda.grabada(1, true).transcrita("Dirección, taller")
        assertEquals(Desenlace.SIN_PUNTO, Desenlace.de(dictada.conPunto(nada)))
        assertEquals(Desenlace.DIRECCION_GUARDADA, Desenlace.de(dictada.conPunto(aqui)))
    }

    @Test fun `solo se corrige lo dicho cuando resulto peor`() {
        val dictada = duda.grabada(1, true).transcrita("Dirección, taller")
        val vista = duda.grabada(1, true).transcrita("Vista, torre")
        assertEquals(Desenlace.SIN_PUNTO, Desenlace.GUARDADO.correccion(dictada.conPunto(nada)))
        assertEquals(null, Desenlace.GUARDADO.correccion(dictada.conPunto(aqui)))
        assertEquals(null, Desenlace.GUARDADO.correccion(vista.conPunto(nada)))
        assertEquals(null, Desenlace.SIN_PUNTO.correccion(dictada.conPunto(nada)))
    }
}
