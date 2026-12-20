package io.github.el_ermitanho.elcolgado.app.accesos

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import io.github.el_ermitanho.elcolgado.app.bandeja.BandejaActivity
import io.github.el_ermitanho.elcolgado.app.captura.CapturaActivity
import io.github.el_ermitanho.elcolgado.app.registro.Registro
import io.github.el_ermitanho.elcolgado.logica.Opcion

/**
 * Lo que se abre cuando otra app pide «El Colgado» sin decir cuál pantalla. El asistente de Google siempre llega
 * aquí, aunque se le nombre otro ícono: con él se graba de una vez, porque quien habla tiene las manos ocupadas.
 */
class EntradaActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val asistente = referrer?.host in ASISTENTES
        Registro.evento("ENTRADA", if (asistente) "asistente" else "otra_app")
        startActivity(
            if (asistente) CapturaActivity.intent(this, Opcion.DUDA)
            else Intent(this, BandejaActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        finish()
    }

    private companion object {
        /** El Asistente de Google y Gemini. */
        val ASISTENTES = setOf("com.google.android.googlequicksearchbox", "com.google.android.apps.bard")
    }
}
