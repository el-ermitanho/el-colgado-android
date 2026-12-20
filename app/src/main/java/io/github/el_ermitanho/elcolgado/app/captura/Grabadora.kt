package io.github.el_ermitanho.elcolgado.app.captura

import android.Manifest
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import androidx.annotation.RequiresPermission
import io.github.el_ermitanho.elcolgado.logica.EscritorWav
import io.github.el_ermitanho.elcolgado.logica.FinPorSilencio
import java.io.File
import java.io.IOException
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/** Graba el micrófono en un WAV de 16 kHz mono, el formato habitual de los reconocedores de voz. */
object Grabadora {
    const val FRECUENCIA = 16_000
    private const val MUESTRAS_POR_BLOQUE = FRECUENCIA / 10
    private const val CANAL = AudioFormat.CHANNEL_IN_MONO
    private const val FORMATO = AudioFormat.ENCODING_PCM_16BIT
    private const val PICO_DE_SILENCIO = 100

    /** @property pico la muestra más fuerte, de 0 a 32768. */
    data class Grabacion(val milis: Long, val pico: Int, val huboVoz: Boolean) {
        /** El micrófono no entregó sonido: ni siquiera el ruido normal de un cuarto callado. */
        val muda get() = pico < PICO_DE_SILENCIO
    }

    /** Graba hasta el silencio o hasta que [seguir] sea falso. Siempre cierra el archivo y libera el micrófono. */
    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    suspend fun grabar(
        archivo: File, fuente: Int, entrada: AudioDeviceInfo?, fin: FinPorSilencio, seguir: () -> Boolean,
    ): Grabacion = withContext(Dispatchers.IO) {
        val minimo = AudioRecord.getMinBufferSize(FRECUENCIA, CANAL, FORMATO)
        if (minimo <= 0) throw IOException("Formato de grabación no admitido")
        val micro = AudioRecord(
            fuente, FRECUENCIA, CANAL, FORMATO, max(minimo, MUESTRAS_POR_BLOQUE * EscritorWav.BYTES_POR_MUESTRA * 4),
        )
        try {
            if (micro.state != AudioRecord.STATE_INITIALIZED) throw IOException("No se pudo abrir el micrófono")
            if (entrada != null) micro.preferredDevice = entrada
            EscritorWav(archivo, FRECUENCIA).use { wav ->
                micro.startRecording()
                val bloque = ShortArray(MUESTRAS_POR_BLOQUE)
                var pico = 0
                while (currentCoroutineContext().isActive && seguir()) {
                    val leidas = micro.read(bloque, 0, bloque.size)
                    if (leidas < 0) throw IOException("Error $leidas al leer el micrófono")
                    wav.escribir(bloque, leidas)
                    for (i in 0 until leidas) pico = max(pico, abs(bloque[i].toInt()))
                    if (!fin.oir(FinPorSilencio.nivel(bloque, leidas), wav.muestras * 1000 / FRECUENCIA)) break
                }
                Grabacion(wav.muestras * 1000 / FRECUENCIA, pico, fin.huboVoz)
            }
        } finally {
            if (micro.recordingState == AudioRecord.RECORDSTATE_RECORDING) micro.stop()
            micro.release()
        }
    }
}
