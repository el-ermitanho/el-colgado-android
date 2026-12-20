package io.github.el_ermitanho.elcolgado.logica

import java.io.Closeable
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Escribe un WAV (PCM de 16 bits, mono) a medida que llega el audio; al cerrar completa los tamaños. */
class EscritorWav(archivo: File, private val frecuencia: Int) : Closeable {
    private val salida = RandomAccessFile(archivo, "rw")
    var muestras = 0L
        private set

    init {
        salida.setLength(0)
        salida.write(cabecera(0, frecuencia))
    }

    fun escribir(bloque: ShortArray, cantidad: Int) {
        val bytes = ByteBuffer.allocate(cantidad * BYTES_POR_MUESTRA).order(ByteOrder.LITTLE_ENDIAN)
        bytes.asShortBuffer().put(bloque, 0, cantidad)
        salida.write(bytes.array())
        muestras += cantidad
    }

    override fun close() {
        salida.use {
            it.seek(0)
            it.write(cabecera(muestras, frecuencia))
        }
    }

    companion object {
        const val BYTES_DE_CABECERA = 44
        const val BYTES_POR_MUESTRA = 2

        /** Completa la cabecera de una grabación que se cortó sin cerrar. Devuelve los milisegundos de audio. */
        fun reparar(archivo: File, frecuencia: Int): Long {
            val muestras = (archivo.length() - BYTES_DE_CABECERA).coerceAtLeast(0) / BYTES_POR_MUESTRA
            if (muestras > 0) RandomAccessFile(archivo, "rw").use { it.write(cabecera(muestras, frecuencia)) }
            return muestras * 1000 / frecuencia
        }

        private fun cabecera(muestras: Long, frecuencia: Int): ByteArray {
            val datos = (muestras * BYTES_POR_MUESTRA).toInt()
            return ByteBuffer.allocate(BYTES_DE_CABECERA).order(ByteOrder.LITTLE_ENDIAN)
                .put("RIFF".toByteArray()).putInt(datos + BYTES_DE_CABECERA - 8).put("WAVE".toByteArray())
                .put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
                .putInt(frecuencia).putInt(frecuencia * BYTES_POR_MUESTRA)
                .putShort(BYTES_POR_MUESTRA.toShort()).putShort(16)
                .put("data".toByteArray()).putInt(datos)
                .array()
        }
    }
}
