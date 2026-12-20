package io.github.el_ermitanho.elcolgado.app.almacen

import android.content.Context
import io.github.el_ermitanho.elcolgado.app.captura.Grabadora
import io.github.el_ermitanho.elcolgado.app.registro.Registro
import io.github.el_ermitanho.elcolgado.logica.AlmacenDeNotas
import io.github.el_ermitanho.elcolgado.logica.EscritorWav
import io.github.el_ermitanho.elcolgado.logica.EstadoTexto
import io.github.el_ermitanho.elcolgado.logica.Nota
import io.github.el_ermitanho.elcolgado.logica.Opcion
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Las notas guardadas, la más reciente primero. Cada cambio llega al disco antes que a la pantalla. */
class Notas(context: Context) {
    private val almacen = AlmacenDeNotas(File(context.filesDir, "notas"))
    private val _todas = MutableStateFlow(almacen.leer())
    val todas: StateFlow<List<Nota>> = _todas.asStateFlow()

    init {
        recuperar()
    }

    fun buscar(id: String): Nota? = todas.value.find { it.id == id }

    fun audio(id: String): File = almacen.audio(id)

    @Throws(IOException::class)
    @Synchronized
    fun crear(opcion: Opcion): Nota {
        val ahora = System.currentTimeMillis()
        val nota = Nota(SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(Date(ahora)), ahora, opcion)
        almacen.guardar(nota)
        _todas.value = listOf(nota) + _todas.value
        return nota
    }

    /** Cambia una nota con lo último que se sabe de ella. Si ya no tiene nada que conservar, la quita. */
    @Synchronized
    fun actualizar(id: String, cambio: (Nota) -> Nota): Nota? {
        val nueva = cambio(_todas.value.find { it.id == id } ?: return null)
        if (nueva.vacia) {
            borrar(id)
            Registro.evento("NOTA", "descartada", "id" to id)
            return nueva
        }
        try {
            almacen.guardar(nueva)
        } catch (e: IOException) {
            // La versión anterior sigue en disco y el audio también.
            Registro.error("NOTA", e)
        }
        _todas.value = _todas.value.map { if (it.id == id) nueva else it }
        return nueva
    }

    @Synchronized
    fun borrar(id: String) {
        almacen.borrar(id)
        _todas.value = _todas.value.filter { it.id != id }
    }

    /** Las que quedaron a medias porque la app se cerró. Solo se llama al arrancar, cuando nadie graba. */
    private fun recuperar() {
        for (nota in _todas.value) {
            if (nota.recuperada() == nota) continue
            var milis = nota.milis
            if (nota.estadoTexto == EstadoTexto.GRABANDO) {
                milis = try {
                    EscritorWav.reparar(audio(nota.id), Grabadora.FRECUENCIA)
                } catch (e: IOException) {
                    Registro.error("NOTA", e)
                    0
                }
            }
            // Ni una décima de audio: se cerró antes de empezar a grabar.
            if (milis < MINIMO_MILIS) borrar(nota.id) else actualizar(nota.id) { it.recuperada().copy(milis = milis) }
            Registro.evento("NOTA", "recuperada", "id" to nota.id, "ms" to milis)
        }
    }

    private companion object {
        const val MINIMO_MILIS = 100
    }
}
