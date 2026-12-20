package io.github.el_ermitanho.elcolgado.app.voz

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import io.github.el_ermitanho.elcolgado.app.registro.Registro
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** Lo que se oye: pitido al empezar y, al terminar, una frase corta precedida de un tono distinto si algo falló. */
class Avisos(context: Context) {
    private val tonos = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, VOLUMEN)
    } catch (e: RuntimeException) {
        Registro.error("AVISO", e) // Pasa si el sistema de audio está ocupado.
        null
    }
    private val lista = CompletableDeferred<Boolean>()
    private val voz = TextToSpeech(context.applicationContext) { lista.complete(it == TextToSpeech.SUCCESS) }

    suspend fun empezar() = tono(ToneGenerator.TONE_PROP_BEEP, 150)

    suspend fun terminar(frase: String, bien: Boolean) {
        if (!bien) tono(ToneGenerator.TONE_PROP_NACK, 400)
        // Sin voz en español también se entiende: dos pitidos si salió bien.
        if (!decir(frase) && bien) tono(ToneGenerator.TONE_PROP_ACK, 300)
    }

    fun cerrar() {
        tonos?.release()
        voz.shutdown()
    }

    private suspend fun tono(cual: Int, milis: Int) {
        tonos?.startTone(cual, milis)
        delay(milis + COLA_DEL_TONO)
    }

    private suspend fun decir(frase: String): Boolean {
        if (withTimeoutOrNull(ESPERA_MOTOR) { lista.await() } != true) return false
        if (listOf("es-CO", "es-US", "es-ES").none { voz.setLanguage(Locale.forLanguageTag(it)) >= TextToSpeech.LANG_AVAILABLE }) return false
        voz.setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build(),
        )
        val dicha = CompletableDeferred<Boolean>()
        voz.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit
            override fun onDone(id: String?) { dicha.complete(true) }
            @Deprecated("La pide la clase base") override fun onError(id: String?) { dicha.complete(false) }
            override fun onError(id: String?, codigo: Int) { dicha.complete(false) }
        })
        if (voz.speak(frase, TextToSpeech.QUEUE_FLUSH, Bundle(), "fin") != TextToSpeech.SUCCESS) return false
        return withTimeoutOrNull(ESPERA_FRASE) { dicha.await() } ?: false
    }

    private companion object {
        const val VOLUMEN = 80
        const val COLA_DEL_TONO = 80L
        const val ESPERA_MOTOR = 2_000L
        const val ESPERA_FRASE = 6_000L
    }
}
