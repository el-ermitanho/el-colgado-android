package io.github.el_ermitanho.elcolgado.app.captura

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import io.github.el_ermitanho.elcolgado.app.registro.Registro
import kotlin.coroutines.resume
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Elige el micrófono: el Bluetooth si hay uno conectado y no falló hace poco; si no, el del celular.
 * El Bluetooth solo sirve de micrófono en modo llamada (SCO). Uso: [abrir] antes de grabar y [cerrar] siempre.
 */
class Microfono(context: Context) {
    private val context = context.applicationContext
    private val audio = context.getSystemService(AudioManager::class.java)
    private val ajustes = context.getSharedPreferences("microfono", Context.MODE_PRIVATE)
    private var modoAnterior: Int? = null

    var bluetooth = false
        private set

    val fuente get() =
        if (bluetooth) MediaRecorder.AudioSource.VOICE_COMMUNICATION else MediaRecorder.AudioSource.VOICE_RECOGNITION

    /** Devuelve la entrada preferida; nulo deja que Android use la del celular. */
    suspend fun abrir(): AudioDeviceInfo? {
        val entrada = audio.getDevices(AudioManager.GET_DEVICES_INPUTS).firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
        if (entrada == null || falloHacePoco()) return null
        modoAnterior = audio.mode
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        bluetooth = withTimeoutOrNull(ESPERA_CANAL) { abrirCanal() } == true
        Registro.evento("MICROFONO", "bluetooth", "abierto" to bluetooth)
        if (!bluetooth) {
            cerrar()
            anotarFallo()
            return null
        }
        return entrada
    }

    /** El Bluetooth abrió pero no pasó sonido: las próximas capturas usan el micrófono del celular. */
    fun anotarFallo() = ajustes.edit { putLong(FALLO, System.currentTimeMillis()) }

    fun cerrar() {
        val anterior = modoAnterior ?: return
        modoAnterior = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) audio.clearCommunicationDevice() else cerrarAntiguo()
        audio.mode = anterior
    }

    private fun falloHacePoco() = System.currentTimeMillis() - ajustes.getLong(FALLO, 0) < DESCANSO

    private suspend fun abrirCanal(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return abrirAntiguo()
        val destino = audio.availableCommunicationDevices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO } ?: return false
        if (!audio.setCommunicationDevice(destino)) return false
        while (audio.communicationDevice?.id != destino.id) delay(100)
        delay(ASENTAR)
        return true
    }

    /** Android 8 a 11: pide el canal y espera el aviso del sistema. */
    @Suppress("DEPRECATION")
    private suspend fun abrirAntiguo(): Boolean = suspendCancellableCoroutine { cont ->
        val aviso = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                val estado = intent.getIntExtra(AudioManager.EXTRA_SCO_AUDIO_STATE, AudioManager.SCO_AUDIO_STATE_ERROR)
                if (estado != AudioManager.SCO_AUDIO_STATE_CONNECTED || !cont.isActive) return
                context.unregisterReceiver(this)
                audio.isBluetoothScoOn = true
                cont.resume(true)
            }
        }
        // Solo el sistema puede mandar este aviso.
        ContextCompat.registerReceiver(
            context, aviso, IntentFilter(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED), ContextCompat.RECEIVER_EXPORTED,
        )
        cont.invokeOnCancellation { context.unregisterReceiver(aviso) }
        audio.startBluetoothSco()
    }

    @Suppress("DEPRECATION")
    private fun cerrarAntiguo() {
        audio.stopBluetoothSco()
        audio.isBluetoothScoOn = false
    }

    private companion object {
        const val FALLO = "fallo_bluetooth"
        const val DESCANSO = 12 * 60 * 60 * 1000L
        const val ESPERA_CANAL = 4_000L
        const val ASENTAR = 300L
    }
}
