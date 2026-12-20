package io.github.el_ermitanho.elcolgado.app

import android.content.Context
import androidx.core.content.edit
import io.github.el_ermitanho.elcolgado.logica.Tiempos

/** Los tiempos de la captura que la persona puede cambiar. */
class Ajustes(context: Context) {
    private val guardados = context.getSharedPreferences("ajustes", Context.MODE_PRIVATE)

    var tiempos: Tiempos
        get() {
            val normales = Tiempos()
            return normales.copy(
                silencio = guardados.getLong(SILENCIO, normales.silencio),
                maximo = guardados.getLong(MAXIMO, normales.maximo),
            )
        }
        set(valor) = guardados.edit {
            putLong(SILENCIO, valor.silencio)
            putLong(MAXIMO, valor.maximo)
        }

    private companion object {
        const val SILENCIO = "silencio"
        const val MAXIMO = "maximo"
    }
}
