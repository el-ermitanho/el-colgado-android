package io.github.el_ermitanho.elcolgado.app.captura

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import io.github.el_ermitanho.elcolgado.app.Ajustes
import io.github.el_ermitanho.elcolgado.app.ElColgadoApp
import io.github.el_ermitanho.elcolgado.app.registro.Registro
import io.github.el_ermitanho.elcolgado.app.ubicacion.Ubicador
import io.github.el_ermitanho.elcolgado.app.voz.Avisos
import io.github.el_ermitanho.elcolgado.logica.Desenlace
import io.github.el_ermitanho.elcolgado.logica.EstadoTexto
import io.github.el_ermitanho.elcolgado.logica.FinPorSilencio
import io.github.el_ermitanho.elcolgado.logica.Nota
import io.github.el_ermitanho.elcolgado.logica.Opcion
import io.github.el_ermitanho.elcolgado.logica.Tipo
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Conduce una captura. Corre en el alcance de la aplicación: si la pantalla se cierra,
 * lo grabado se guarda igual y la transcripción sigue.
 */
class CapturaViewModel(aplicacion: Application) : AndroidViewModel(aplicacion) {
    sealed interface Estado {
        data object Preparando : Estado
        data object Grabando : Estado
        data object Guardando : Estado
        data class Lista(val frase: String, val bien: Boolean) : Estado
        data object Cerrar : Estado
    }

    private val app = aplicacion as ElColgadoApp
    private val _estado = MutableStateFlow<Estado>(Estado.Preparando)
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    var pidiendoPermisos = false
    var empezada = false
        private set

    /** Ya dijo cómo terminó y solo espera el texto: se puede empezar otra sin perder nada. */
    var contestada = false
        private set

    private var vuelta = 0

    @Volatile private var seguir = true

    fun otra() {
        if (!contestada) return
        contestada = false
        empezada = false
        seguir = true
        vuelta++
        _estado.value = Estado.Preparando
    }

    fun empezar(opcion: Opcion) {
        if (empezada) return
        empezada = true
        val mia = vuelta
        val captura = ++ultima
        app.alcance.launch {
            val avisos = Avisos(app)
            try {
                capturar(opcion, avisos, captura)
            } finally {
                avisos.cerrar()
                // Si ya empezó otra, la pantalla es de ella.
                if (mia == vuelta) _estado.value = Estado.Cerrar
            }
        }
    }

    fun detener() {
        seguir = false
    }

    private suspend fun capturar(opcion: Opcion, avisos: Avisos, captura: Int) {
        val nota = try {
            app.notas.crear(opcion)
        } catch (e: IOException) {
            Registro.error("CAPTURA", e)
            contestar(avisos, "No pude guardar. Revisa el espacio del celular", bien = false)
            return
        }
        val ubicacion = app.alcance.launch {
            val eleccion = Ubicador(app).buscar()
            app.notas.actualizar(nota.id) { it.conPunto(eleccion) }
        }
        val microfono = Microfono(app)
        val grabacion = grabar(nota, microfono, avisos)
        _estado.value = Estado.Guardando
        val guardada = app.notas.actualizar(nota.id) {
            // Sin audio no hay nada que transcribir, pero en una dirección aún vale el punto.
            if (grabacion == null) it.grabada(0, huboVoz = false).transcrita("")
            else it.grabada(grabacion.milis, grabacion.huboVoz)
        }
        transcribir(nota.id)

        var dicho: Desenlace? = null
        if (microfono.bluetooth && grabacion?.muda == true) {
            microfono.anotarFallo()
            contestar(avisos, "El Bluetooth no pasó tu voz. La próxima vez usaré el micrófono del celular", bien = false)
        } else {
            // En una dirección lo esencial es el punto: se espera para no decir «guardada» sin tenerlo.
            var actual = app.notas.buscar(nota.id) ?: guardada ?: nota
            if (actual.tipo == Tipo.DIRECCION) {
                ubicacion.join()
                actual = app.notas.buscar(nota.id) ?: actual
            }
            val desenlace = if (grabacion == null && opcion == Opcion.DUDA) null else Desenlace.de(actual)
            dicho = desenlace
            Registro.evento("CAPTURA", "terminada", "id" to nota.id, "opcion" to opcion, "desenlace" to desenlace)
            contestar(avisos, desenlace?.frase ?: "No pude grabar", desenlace?.bien == true)
        }
        // Con la pantalla abierta Android sigue dando ubicación y permiso para transcribir.
        ubicacion.join()
        withTimeoutOrNull((grabacion?.milis ?: 0) + ESPERA_TEXTO) {
            app.notas.todas.first { todas -> todas.none { it.id == nota.id && it.estadoTexto == EstadoTexto.PENDIENTE } }
        }
        // Solo el texto revela que una duda era una dirección. Si ya se graba otra, hablar se metería en su audio.
        val correccion = app.notas.buscar(nota.id)?.let { dicho?.correccion(it) }
        if (correccion != null && captura == ultima) {
            contestada = false
            Registro.evento("CAPTURA", "corregida", "id" to nota.id, "desenlace" to correccion)
            contestar(avisos, correccion.frase, correccion.bien)
        }
    }

    @SuppressLint("MissingPermission") // Se comprueba al entrar.
    private suspend fun grabar(nota: Nota, microfono: Microfono, avisos: Avisos): Grabadora.Grabacion? {
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return null
        return try {
            val entrada = microfono.abrir()
            avisos.empezar()
            _estado.value = Estado.Grabando
            Grabadora.grabar(app.notas.audio(nota.id), microfono.fuente, entrada, FinPorSilencio(Ajustes(app).tiempos)) { seguir }.also {
                Registro.evento(
                    "CAPTURA", "grabada", "id" to nota.id, "ms" to it.milis, "pico" to it.pico,
                    "voz" to it.huboVoz, "bluetooth" to microfono.bluetooth,
                )
            }
        } catch (e: IOException) {
            Registro.error("CAPTURA", e)
            null
        } finally {
            microfono.cerrar()
        }
    }

    private fun transcribir(id: String) {
        val cola = app.cola
        if (cola != null) cola.atender()
        else app.notas.actualizar(id) {
            if (it.estadoTexto == EstadoTexto.PENDIENTE) it.copy(estadoTexto = EstadoTexto.SIN_TRANSCRIBIR) else it
        }
    }

    private suspend fun contestar(avisos: Avisos, frase: String, bien: Boolean) {
        _estado.value = Estado.Lista(frase, bien)
        avisos.terminar(frase, bien)
        contestada = true
    }

    private companion object {
        const val ESPERA_TEXTO = 8_000L

        /** La captura más reciente de la app, aunque sea de otra pantalla. Solo se toca en el hilo principal. */
        var ultima = 0
    }
}
