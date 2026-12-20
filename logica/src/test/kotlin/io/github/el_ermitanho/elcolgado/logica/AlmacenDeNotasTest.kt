package io.github.el_ermitanho.elcolgado.logica

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AlmacenDeNotasTest {
    @get:Rule val temporal = TemporaryFolder()
    private val carpeta by lazy { File(temporal.root, "notas") }
    private val almacen by lazy { AlmacenDeNotas(carpeta) }

    private val completa = Nota(
        "a", 10, Opcion.DUDA, Tipo.DIRECCION, "Dirección, «Ñandú» = 72 #10\nsegunda: línea", "«Ñandú»", true,
        EstadoTexto.SIN_TRANSCRIBIR, EstadoPunto.APROXIMADO, Punto(4.123456, -74.654321, 12, 99), 5_000, false, 2,
        "corregido", "Es un café", true,
    )

    @Test fun `lee lo mismo que guardo`() {
        val minima = Nota("b", 20, Opcion.DIRECCION)
        almacen.guardar(completa)
        almacen.guardar(minima)
        assertEquals(listOf(minima, completa), almacen.leer())
    }

    @Test fun `lee las notas de la primera version`() {
        almacen.guardar(completa)
        val archivo = File(carpeta, "a.nota")
        archivo.writeText(archivo.readLines().filterNot { it.startsWith("editado") || it.startsWith("resp") || it.startsWith("resuelta") }.joinToString("\n"))
        assertEquals(listOf(completa.copy(editado = null, respuesta = "", resuelta = false)), almacen.leer())
    }

    @Test fun `guardar otra vez reemplaza sin dejar temporales`() {
        almacen.guardar(completa)
        almacen.guardar(completa.copy(texto = "corto"))
        assertEquals(listOf("corto"), almacen.leer().map { it.texto })
        assertEquals(listOf("a.nota"), carpeta.list()!!.toList())
    }

    @Test fun `una nota danada no impide leer las demas ni se borra`() {
        almacen.guardar(completa)
        File(carpeta, "vacia.nota").writeText("")
        File(carpeta, "tipo.nota").writeText(File(carpeta, "a.nota").readText().replace("tipo=DIRECCION", "tipo=OTRO"))
        File(carpeta, "punto.nota").writeText(File(carpeta, "a.nota").readText().replace(Regex("punto=.*"), "punto=1"))
        File(carpeta, "unicode.nota").writeText("creada=\\u00zz")
        assertEquals(listOf(completa), almacen.leer())
        assertTrue(File(carpeta, "vacia.nota").exists())
    }

    @Test fun `borrar quita la nota y su audio`() {
        almacen.guardar(completa)
        almacen.audio("a").writeText("x")
        almacen.audio("b").writeText("x")
        almacen.borrar("a")
        assertEquals(emptyList<Nota>(), almacen.leer())
        assertFalse(almacen.audio("a").exists())
        assertTrue(almacen.audio("b").exists())
    }
}
