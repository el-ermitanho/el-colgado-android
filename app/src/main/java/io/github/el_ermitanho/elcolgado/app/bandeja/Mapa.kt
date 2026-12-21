package io.github.el_ermitanho.elcolgado.app.bandeja

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import io.github.el_ermitanho.arcanos.ui.ArcanosEspacios
import io.github.el_ermitanho.elcolgado.app.R
import io.github.el_ermitanho.elcolgado.logica.Nota
import io.github.el_ermitanho.elcolgado.logica.Tipo
import java.io.File
import kotlin.math.hypot
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController.Visibility
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/** Las notas que tienen ubicación, sobre OpenStreetMap. Es lo único de la app que usa internet. */
@Composable
internal fun Mapa(notas: List<Nota>, abrir: (String) -> Unit, volver: () -> Unit) {
    val ubicadas = remember(notas) { notas.filter { it.punto != null } }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(ArcanosEspacios.Esp2), verticalAlignment = Alignment.CenterVertically) {
            TextButton(volver) { Text("‹ Volver") }
            Text(if (ubicadas.isEmpty()) "Ninguna nota tiene ubicación" else "Toca un pin para abrir la nota")
        }
        if (ubicadas.isNotEmpty()) Puntos(ubicadas, abrir, Modifier.weight(1f).fillMaxWidth().clipToBounds())
        Text(
            "© Colaboradores de OpenStreetMap. El mapa se descarga de internet: su servidor sabe qué zona miras, no tus notas.",
            Modifier.padding(ArcanosEspacios.Esp3, 6.dp), style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun Puntos(notas: List<Nota>, abrir: (String) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val notasActuales by rememberUpdatedState(notas)
    val abrirActual by rememberUpdatedState(abrir)
    var juntas by remember { mutableStateOf(emptyList<Nota>()) }
    val mapa = remember {
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            osmdroidBasePath = File(context.filesDir, "osmdroid")
            osmdroidTileCache = File(context.cacheDir, "mapa")
        }
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            minZoomLevel = 3.0
            zoomController.setVisibility(Visibility.SHOW_AND_FADEOUT)
            encuadrar(this, notas.mapNotNull { it.punto }.map { GeoPoint(it.latitud, it.longitud) })
        }
    }
    DisposableEffect(Unit) {
        mapa.onResume()
        onDispose {
            mapa.onPause()
            mapa.onDetach()
        }
    }
    AndroidView({ mapa }, modifier) { m ->
        m.overlays.clear()
        notas.forEach { nota ->
            val punto = nota.punto ?: return@forEach
            m.overlays += Marker(m).apply {
                position = GeoPoint(punto.latitud, punto.longitud)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = ContextCompat.getDrawable(m.context, if (nota.tipo == Tipo.DIRECCION) R.drawable.pin_direccion else R.drawable.pin_duda)
                setOnMarkerClickListener { _, _ ->
                    val cerca = tapadas(m, nota, notasActuales)
                    if (cerca.size > 1) juntas = cerca else abrirActual(nota.id)
                    true
                }
            }
        }
        m.invalidate()
    }

    if (juntas.isNotEmpty()) AlertDialog(
        onDismissRequest = { juntas = emptyList() },
        title = { Text("Notas en este sitio") },
        text = {
            LazyColumn {
                items(juntas, key = { it.id }) { nota ->
                    Column(Modifier.fillMaxWidth().clickable { juntas = emptyList(); abrirActual(nota.id) }.padding(vertical = ArcanosEspacios.Esp3)) {
                        Text(encabezado(nota), style = MaterialTheme.typography.labelMedium)
                        Text(contenido(nota), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = { TextButton({ juntas = emptyList() }) { Text("Cerrar") } },
    )
}

/** Las notas cuyo pin queda encima o debajo del de [nota] con el acercamiento actual. */
private fun tapadas(m: MapView, nota: Nota, notas: List<Nota>): List<Nota> {
    val lejos = LADO_DEL_PIN * m.resources.displayMetrics.density
    fun enPantalla(n: Nota) = n.punto?.let { m.projection.toPixels(GeoPoint(it.latitud, it.longitud), null) }
    val aqui = enPantalla(nota) ?: return listOf(nota)
    return notas.filter { otra ->
        val p = enPantalla(otra)
        p != null && hypot((p.x - aqui.x).toFloat(), (p.y - aqui.y).toFloat()) < lejos
    }
}

/** Todas a la vista; si están juntas, sin acercarse más que a unas cuadras. */
private fun encuadrar(m: MapView, puntos: List<GeoPoint>) {
    m.addOnFirstLayoutListener { _, _, _, _, _ ->
        m.zoomToBoundingBox(BoundingBox.fromGeoPoints(puntos), false, MARGEN, ZOOM_MAXIMO, null)
    }
}

private const val LADO_DEL_PIN = 24
private const val MARGEN = 120
private const val ZOOM_MAXIMO = 17.0
