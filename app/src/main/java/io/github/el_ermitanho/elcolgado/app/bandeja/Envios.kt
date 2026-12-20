package io.github.el_ermitanho.elcolgado.app.bandeja

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import io.github.el_ermitanho.elcolgado.app.registro.Registro
import io.github.el_ermitanho.elcolgado.logica.Compartir
import io.github.el_ermitanho.elcolgado.logica.Nota

private const val CLAUDE = "com.anthropic.claude"
private const val EL_CARRO = "io.github.el_ermitanho.elcarro.app"

internal fun enviarAClaude(context: Context, nota: Nota, conUbicacion: Boolean) {
    val enviar = Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, Compartir.texto(nota, encabezado(nota), conUbicacion))
    Registro.evento("ENVIO", "claude", "id" to nota.id, "con_ubicacion" to conUbicacion)
    abrirEn(context, CLAUDE, "Claude", enviar)
}

/** @param geo un enlace de [Compartir]. */
internal fun llevarAElCarro(context: Context, nota: Nota, geo: String) {
    Registro.evento("ENVIO", "el_carro", "id" to nota.id)
    abrirEn(context, EL_CARRO, "El Carro", Intent(Intent.ACTION_VIEW, geo.toUri()))
}

/** Si la app no está, la persona elige otra: lo suyo nunca va a una app que no escogió. */
private fun abrirEn(context: Context, paquete: String, nombre: String, intent: Intent) {
    try {
        context.startActivity(Intent(intent).setPackage(paquete).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        Registro.error("ENVIO", e)
        context.startActivity(Intent.createChooser(intent, "$nombre no está instalado. Elige otra app"))
    }
}
