package io.github.el_ermitanho.elcolgado.app

import android.app.Application
import io.github.el_ermitanho.elcolgado.app.almacen.Notas
import io.github.el_ermitanho.elcolgado.app.voz.Cola
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class ElColgadoApp : Application() {
    /** Lo que debe terminar aunque se cierre la pantalla: guardar, ubicar y transcribir. */
    val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var notas: Notas
        private set

    /** Nulo si este Android no puede transcribir un audio ya grabado. */
    var cola: Cola? = null
        private set

    override fun onCreate() {
        super.onCreate()
        notas = Notas(this)
        cola = Cola.crear(this, notas, alcance)
        cola?.atender()
    }
}
