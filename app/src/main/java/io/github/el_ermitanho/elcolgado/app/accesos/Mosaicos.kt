package io.github.el_ermitanho.elcolgado.app.accesos

import android.annotation.SuppressLint
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.el_ermitanho.elcolgado.app.captura.CapturaActivity
import io.github.el_ermitanho.elcolgado.logica.Opcion

/** Un mosaico de ajustes rápidos que abre la captura, también con el celular bloqueado. */
sealed class MosaicoDeCaptura(private val opcion: Opcion) : TileService() {
    /** Es un botón, no un interruptor: siempre se ve apagado. */
    override fun onStartListening() {
        val mosaico = qsTile ?: return
        mosaico.state = Tile.STATE_INACTIVE
        mosaico.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated") // La nueva solo existe desde Android 14, que es donde se usa.
    override fun onClick() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(CapturaActivity.pendiente(this, opcion))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(CapturaActivity.intent(this, opcion))
        }
    }
}

class MosaicoDeDuda : MosaicoDeCaptura(Opcion.DUDA)

class MosaicoDeDireccion : MosaicoDeCaptura(Opcion.DIRECCION)
