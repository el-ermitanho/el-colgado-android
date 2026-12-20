package io.github.el_ermitanho.elcolgado.app.bandeja

import android.app.Application
import android.media.MediaPlayer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import io.github.el_ermitanho.elcolgado.app.Ajustes
import io.github.el_ermitanho.elcolgado.app.ElColgadoApp
import io.github.el_ermitanho.elcolgado.app.registro.Registro
import io.github.el_ermitanho.elcolgado.logica.Nota
import io.github.el_ermitanho.elcolgado.logica.Tiempos
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BandejaViewModel(aplicacion: Application, private val guardado: SavedStateHandle) : AndroidViewModel(aplicacion) {
    private val app = aplicacion as ElColgadoApp
    private val ajustes = Ajustes(app)
    private var reproductor: MediaPlayer? = null

    val notas: StateFlow<List<Nota>> = app.notas.todas
    val cola = app.cola

    /** Las pantallas abiertas sobre la lista, la última encima: «mapa», «ajustes» o el id de una nota. */
    val abiertas: StateFlow<List<String>> = guardado.getStateFlow(ABIERTAS, emptyList())

    private val _sonando = MutableStateFlow(false)
    val sonando: StateFlow<Boolean> = _sonando.asStateFlow()

    private val _tiempos = MutableStateFlow(ajustes.tiempos)
    val tiempos: StateFlow<Tiempos> = _tiempos.asStateFlow()

    fun abrir(pantalla: String) {
        callar()
        guardado[ABIERTAS] = abiertas.value - pantalla + pantalla
    }

    fun volver() {
        callar()
        guardado[ABIERTAS] = abiertas.value.dropLast(1)
    }

    fun cambiar(id: String, cambio: (Nota) -> Nota) {
        app.notas.actualizar(id, cambio)
    }

    fun borrar(id: String) {
        callar()
        guardado[ABIERTAS] = abiertas.value - id
        app.notas.borrar(id)
        Registro.evento("NOTA", "borrada", "id" to id)
    }

    fun transcribirOtraVez(id: String) {
        app.notas.actualizar(id) { it.otraVez() }
        cola?.atender()
    }

    fun cambiarTiempos(nuevos: Tiempos) {
        ajustes.tiempos = nuevos
        _tiempos.value = nuevos
    }

    fun escuchar(id: String) {
        callar()
        val nuevo = MediaPlayer()
        reproductor = nuevo
        try {
            nuevo.setDataSource(app.notas.audio(id).path)
            nuevo.setOnCompletionListener { callar() }
            nuevo.prepare()
            nuevo.start()
            _sonando.value = true
        } catch (e: IOException) {
            Registro.error("AUDIO", e)
            callar()
        }
    }

    fun callar() {
        reproductor?.release()
        reproductor = null
        _sonando.value = false
    }

    override fun onCleared() = callar()

    companion object {
        const val MAPA = "mapa"
        const val AJUSTES = "ajustes"
        private const val ABIERTAS = "abiertas"
    }
}
