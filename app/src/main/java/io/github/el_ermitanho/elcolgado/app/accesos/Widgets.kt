package io.github.el_ermitanho.elcolgado.app.accesos

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import io.github.el_ermitanho.elcolgado.app.R
import io.github.el_ermitanho.elcolgado.app.captura.CapturaActivity
import io.github.el_ermitanho.elcolgado.logica.Opcion

/** Un botón de 1×1 que abre la captura. No muestra ningún dato, así que nunca hay que refrescarlo. */
sealed class WidgetDeCaptura(private val opcion: Opcion, @param:LayoutRes private val diseno: Int) : AppWidgetProvider() {
    override fun onUpdate(context: Context, gestor: AppWidgetManager, widgets: IntArray) {
        val vista = RemoteViews(context.packageName, diseno)
        vista.setOnClickPendingIntent(android.R.id.background, CapturaActivity.pendiente(context, opcion))
        gestor.updateAppWidget(widgets, vista)
    }
}

class WidgetDeDuda : WidgetDeCaptura(Opcion.DUDA, R.layout.widget_duda)

class WidgetDeDireccion : WidgetDeCaptura(Opcion.DIRECCION, R.layout.widget_direccion)
