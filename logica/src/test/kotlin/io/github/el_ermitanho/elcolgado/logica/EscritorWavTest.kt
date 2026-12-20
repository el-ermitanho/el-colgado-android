package io.github.el_ermitanho.elcolgado.logica

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EscritorWavTest {
    @get:Rule val carpeta = TemporaryFolder()

    private fun ByteArray.texto(desde: Int) = String(this, desde, 4, Charsets.US_ASCII)
    private fun ByteArray.numeros() = ByteBuffer.wrap(this).order(ByteOrder.LITTLE_ENDIAN)

    @Test fun `la cabecera describe PCM de 16 bits mono`() {
        val archivo = carpeta.newFile()
        EscritorWav(archivo, 16_000).use { it.escribir(shortArrayOf(1, -2, 300), 3) }
        val b = archivo.readBytes()
        assertEquals(50, b.size)
        assertEquals(listOf("RIFF", "WAVE", "fmt ", "data"), listOf(0, 8, 12, 36).map { b.texto(it) })
        val n = b.numeros()
        assertEquals(42, n.getInt(4))
        assertEquals(16, n.getInt(16))
        assertEquals(listOf<Short>(1, 1), listOf(n.getShort(20), n.getShort(22)))
        assertEquals(16_000, n.getInt(24))
        assertEquals(32_000, n.getInt(28))
        assertEquals(listOf<Short>(2, 16), listOf(n.getShort(32), n.getShort(34)))
        assertEquals(6, n.getInt(40))
        assertEquals(listOf<Short>(1, -2, 300), listOf(44, 46, 48).map { n.getShort(it) })
    }

    @Test fun `solo escribe la cantidad pedida y acumula`() {
        val archivo = carpeta.newFile()
        EscritorWav(archivo, 16_000).use {
            it.escribir(shortArrayOf(5, 6, 7), 2)
            it.escribir(shortArrayOf(8), 1)
            assertEquals(3L, it.muestras)
        }
        assertArrayEquals(byteArrayOf(5, 0, 6, 0, 8, 0), archivo.readBytes().drop(44).toByteArray())
    }

    @Test fun `reemplaza lo que hubiera en el archivo`() {
        val archivo = carpeta.newFile().apply { writeBytes(ByteArray(500)) }
        EscritorWav(archivo, 16_000).close()
        assertEquals(44, archivo.readBytes().size)
    }

    @Test fun `repara una grabacion que se corto`() {
        val bien = carpeta.newFile()
        EscritorWav(bien, 16_000).use { it.escribir(ShortArray(1_600) { i -> i.toShort() }, 1_600) }
        val cortada = carpeta.newFile()
        EscritorWav(cortada, 16_000).use { }
        cortada.appendBytes(bien.readBytes().drop(44).toByteArray())
        assertEquals(100L, EscritorWav.reparar(cortada, 16_000))
        assertArrayEquals(bien.readBytes(), cortada.readBytes())
    }

    @Test fun `reparar no toca un archivo sin audio`() {
        val vacio = carpeta.newFile()
        assertEquals(0L, EscritorWav.reparar(vacio, 16_000))
        assertEquals(0L, vacio.length())
    }
}
