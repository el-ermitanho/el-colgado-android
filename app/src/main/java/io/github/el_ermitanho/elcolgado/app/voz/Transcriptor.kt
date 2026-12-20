package io.github.el_ermitanho.elcolgado.app.voz

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import androidx.annotation.RequiresApi
import io.github.el_ermitanho.elcolgado.app.captura.Grabadora
import io.github.el_ermitanho.elcolgado.logica.EscritorWav
import io.github.el_ermitanho.elcolgado.logica.Idiomas
import io.github.el_ermitanho.elcolgado.logica.TextoOido
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Pasa un WAV ya grabado al reconocedor de voz de Android, sin abrir el micrófono (API 33+). */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
class Transcriptor(private val context: Context) {

    private val turno = Mutex()
    private var ultimoCierre = 0L

    sealed interface Salida {
        /** @property parciales cuántos avisos llegaron: ayuda a diagnosticar sin registrar el texto. */
        data class Texto(val texto: String, val parciales: Int) : Salida
        data class Error(val codigo: String) : Salida
    }

    /** Qué español tiene instalado el reconocedor del dispositivo. */
    suspend fun idioma(): Idioma {
        if (!SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) return Idioma.NoDisponible("sin reconocedor")
        return conReconocedor(::consultar)
    }

    private suspend fun consultar(reconocedor: SpeechRecognizer): Idioma =
        withTimeoutOrNull(ESPERA_IDIOMA) {
            suspendCancellableCoroutine<Idioma> { cont ->
                reconocedor.checkRecognitionSupport(
                    intentBase(IDIOMA_PREFERIDO), context.mainExecutor,
                    object : RecognitionSupportCallback {
                        override fun onSupportResult(s: RecognitionSupport) {
                            val instalado = Idiomas.espanol(s.installedOnDeviceLanguages)
                            val descargable = Idiomas.espanol(s.supportedOnDeviceLanguages + s.pendingOnDeviceLanguages)
                            val idioma = when {
                                instalado != null -> Idioma.Listo(instalado)
                                descargable != null -> Idioma.PorDescargar(descargable)
                                else -> Idioma.NoDisponible("sin español")
                            }
                            if (cont.isActive) cont.resume(idioma)
                        }

                        override fun onError(error: Int) {
                            if (cont.isActive) cont.resume(Idioma.NoDisponible(nombreDelError(error)))
                        }
                    },
                )
            }
        } ?: Idioma.NoDisponible("sin respuesta")

    /** Pide al sistema descargar el idioma; Android puede mostrar su propia confirmación. */
    suspend fun descargarIdioma(codigo: String) = conReconocedor {
        it.triggerModelDownload(intentBase(codigo))
        delay(ESPERA_DE_ENTREGA)
    }

    /**
     * De una en una y con una pausa: el servicio ignora la sesión que empieza justo al cerrar la anterior.
     * [milis] es lo que dura el audio, que se entrega a la velocidad en que se habló: así acierta más.
     */
    suspend fun transcribir(wav: File, milis: Long, idioma: String): Salida = turno.withLock {
        delay(ultimoCierre + PAUSA_ENTRE_SESIONES - SystemClock.elapsedRealtime())
        transcribirAhora(wav, milis, idioma)
    }

    private suspend fun transcribirAhora(wav: File, milis: Long, idioma: String): Salida = coroutineScope {
        val (lectura, escritura) = ParcelFileDescriptor.createPipe()
        val envio = launch(Dispatchers.IO) { enviar(wav, escritura) }
        try {
            conReconocedor { reconocedor ->
                val oyente = Oyente()
                reconocedor.setRecognitionListener(oyente)
                reconocedor.startListening(intentDe(lectura, idioma))
                withTimeoutOrNull(milis + ESPERA_TEXTO) { oyente.salida.await() } ?: Salida.Error("SIN_RESPUESTA")
            }
        } finally {
            // Cerrar la lectura también desbloquea el envío si el reconocedor no leyó todo.
            lectura.close()
            envio.cancel()
        }
    }

    private suspend fun <T> conReconocedor(uso: suspend (SpeechRecognizer) -> T): T =
        withContext(Dispatchers.Main.immediate) {
            val reconocedor = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            try {
                uso(reconocedor)
            } finally {
                reconocedor.destroy()
                ultimoCierre = SystemClock.elapsedRealtime()
            }
        }

    private suspend fun enviar(wav: File, destino: ParcelFileDescriptor) {
        try {
            destino.use {
                // Sin esto, si el reconocedor deja de leer, la escritura se bloquea para siempre y no se puede cancelar.
                Os.fcntlInt(it.fileDescriptor, OsConstants.F_SETFL, OsConstants.O_NONBLOCK)
                wav.inputStream().use { entrada ->
                    entrada.skip(EscritorWav.BYTES_DE_CABECERA.toLong())
                    val bloque = ByteArray(BYTES_POR_BLOQUE)
                    while (true) {
                        val leidos = entrada.read(bloque)
                        if (leidos < 0) break
                        escribir(it, bloque, leidos)
                        delay(MILIS_POR_BLOQUE)
                    }
                    // Si el audio acaba en seco (al tocar la pantalla), el reconocedor pierde la última palabra.
                    val silencio = ByteArray(BYTES_POR_BLOQUE)
                    repeat(BLOQUES_DE_SILENCIO) { _ ->
                        escribir(it, silencio, silencio.size)
                        delay(MILIS_POR_BLOQUE)
                    }
                }
            }
        } catch (_: IOException) {
            // El reconocedor cerró antes de leer todo; el resultado lo informa el oyente.
        } catch (_: ErrnoException) {
            // Igual que arriba: EPIPE al escribir sin lector.
        }
    }

    private suspend fun escribir(destino: ParcelFileDescriptor, bloque: ByteArray, total: Int) {
        var escritos = 0
        while (escritos < total) {
            try {
                escritos += Os.write(destino.fileDescriptor, bloque, escritos, total - escritos)
            } catch (e: ErrnoException) {
                if (e.errno != OsConstants.EAGAIN) throw e
                delay(ESPERA_TUBERIA_LLENA)
            }
        }
    }

    private fun intentBase(idioma: String) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, idioma)

    private fun intentDe(audio: ParcelFileDescriptor, idioma: String) = intentBase(idioma)
        .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, audio)
        .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
        .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
        .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, Grabadora.FRECUENCIA)
        // Transcribe hasta el final del audio, aunque haya pausas.
        .putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION, RecognizerIntent.EXTRA_AUDIO_SOURCE)

    /** Junta parciales y segmentos (si los hay) y entrega un único resultado. */
    private class Oyente : RecognitionListener {
        val salida = CompletableDeferred<Salida>()
        private val oido = TextoOido()
        private var parciales = 0

        override fun onResults(results: Bundle) {
            cerrar(results)
            terminar()
        }

        override fun onSegmentResults(segmentResults: Bundle) {
            cerrar(segmentResults)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            parciales++
            oido.parcial(hipotesis(partialResults))
        }

        override fun onEndOfSegmentedSession() = terminar()

        override fun onError(error: Int) {
            // «No oyó nada» es una respuesta, no un fallo.
            if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) terminar()
            else salida.complete(Salida.Error(nombreDelError(error)))
        }

        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit

        private fun terminar() {
            salida.complete(Salida.Texto(oido.texto(), parciales))
        }

        private fun cerrar(b: Bundle) {
            oido.cerrar(hipotesis(b))
        }

        private fun hipotesis(b: Bundle?) = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
    }

    companion object {
        const val SIN_IDIOMA = "IDIOMA_SIN_DESCARGAR"
        private const val IDIOMA_PREFERIDO = "es-CO"
        private const val ESPERA_IDIOMA = 10_000L
        private const val ESPERA_TEXTO = 30_000L
        private const val ESPERA_DE_ENTREGA = 3_000L
        private const val PAUSA_ENTRE_SESIONES = 1_000L
        private const val ESPERA_TUBERIA_LLENA = 10L
        private const val MILIS_POR_BLOQUE = 100L
        private const val BLOQUES_DE_SILENCIO = 10
        private const val BYTES_POR_BLOQUE = Grabadora.FRECUENCIA / 10 * EscritorWav.BYTES_POR_MUESTRA

        private fun nombreDelError(codigo: Int): String = when (codigo) {
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "RED_LENTA"
            SpeechRecognizer.ERROR_NETWORK -> "RED"
            SpeechRecognizer.ERROR_AUDIO -> "AUDIO"
            SpeechRecognizer.ERROR_SERVER -> "SERVIDOR"
            SpeechRecognizer.ERROR_CLIENT -> "CLIENTE"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "OCUPADO"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "SIN_PERMISO"
            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "IDIOMA_NO_ADMITIDO"
            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> SIN_IDIOMA
            SpeechRecognizer.ERROR_CANNOT_CHECK_SUPPORT -> "NO_INFORMA_IDIOMAS"
            else -> "CODIGO_$codigo"
        }
    }
}
