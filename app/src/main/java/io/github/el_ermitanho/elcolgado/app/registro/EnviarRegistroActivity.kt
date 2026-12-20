package io.github.el_ermitanho.elcolgado.app.registro

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/** «Enviar registro»: se abre desde el atajo del ícono o desde El Mazo y comparte el registro como texto. */
class EnviarRegistroActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val enviar = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Registro de ${Registro.NOMBRE_APP}")
            putExtra(Intent.EXTRA_TEXT, Registro.textoParaEnviar())
        }
        startActivity(Intent.createChooser(enviar, "Enviar registro de ${Registro.NOMBRE_APP}"))
        finish()
    }
}
