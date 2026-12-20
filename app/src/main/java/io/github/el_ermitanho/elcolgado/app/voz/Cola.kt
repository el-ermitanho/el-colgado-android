package io.github.el_ermitanho.elcolgado.app.voz

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import io.github.el_ermitanho.elcolgado.app.almacen.Notas
import io.github.el_ermitanho.elcolgado.app.registro.Registro
import io.github.el_ermitanho.elcolgado.app.voz.Transcriptor.Salida
import io.github.el_ermitanho.elcolgado.logica.EstadoTexto
import io.github.el_ermitanho.elcolgado.logica.Nota
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Transcribe las notas pendientes, de una en una y empezando por la más vieja. */
@SuppressLint("NewApi") // Solo existe si crear() comprobó la versión de Android.
class Cola private constructor(context: Context, private val notas: Notas, private val alcance: CoroutineScope) {
    private val transcriptor = Transcriptor(context)
    private val avisos = Channel<Unit>(Channel.CONFLATED)

    private val _idioma = MutableStateFlow<Idioma?>(null)
    val idioma: StateFlow<Idioma?> = _idioma.asStateFlow()

    init {
        alcance.launch { for (aviso in avisos) pasada() }
    }

    /** Se puede llamar cuantas veces haga falta; nunca hay dos pasadas a la vez. */
    fun atender() {
        avisos.trySend(Unit)
    }

    fun descargarIdioma(codigo: String) {
        alcance.launch { transcriptor.descargarIdioma(codigo) }
    }

    private suspend fun pasada() {
        val idioma = _idioma.value as? Idioma.Listo ?: transcriptor.idioma()
        _idioma.value = idioma
        if (idioma !is Idioma.Listo) {
            Registro.evento("TEXTO", "sin idioma", "estado" to idioma)
            return
        }
        val intentadas = mutableSetOf<String>()
        while (true) {
            // Se vuelve a mirar cada vez: pudo llegar otra nota mientras transcribía.
            val nota = notas.todas.value.lastOrNull { it.estadoTexto == EstadoTexto.PENDIENTE && it.id !in intentadas } ?: return
            intentadas += nota.id
            transcribir(nota, idioma.codigo)
        }
    }

    private suspend fun transcribir(nota: Nota, idioma: String) {
        val salida = transcriptor.transcribir(notas.audio(nota.id), nota.milis, idioma)
        val quedo = notas.actualizar(nota.id) {
            when (salida) {
                is Salida.Texto -> it.transcrita(salida.texto)
                is Salida.Error -> it.fallida()
            }
        }
        if ((salida as? Salida.Error)?.codigo == Transcriptor.SIN_IDIOMA) _idioma.value = null
        // Sin el texto: solo en qué quedó.
        Registro.evento(
            "TEXTO", "transcrita", "id" to nota.id, "estado" to quedo?.estadoTexto, "tipo" to quedo?.tipo,
            "parciales" to (salida as? Salida.Texto)?.parciales, "error" to (salida as? Salida.Error)?.codigo,
        )
    }

    companion object {
        /** Nulo en Android 12 o anterior: ahí no se puede transcribir un audio ya grabado. */
        fun crear(context: Context, notas: Notas, alcance: CoroutineScope): Cola? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Cola(context, notas, alcance) else null
    }
}
