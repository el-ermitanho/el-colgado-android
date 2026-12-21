package io.github.el_ermitanho.elcolgado.app.bandeja

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.el_ermitanho.arcanos.ui.ArcanosTema
import io.github.el_ermitanho.elcolgado.app.captura.CapturaActivity
import io.github.el_ermitanho.elcolgado.app.ui.tema.familias
import io.github.el_ermitanho.elcolgado.logica.Opcion

/** Pantalla principal: la bandeja y lo que se abre desde ella. */
class BandejaActivity : ComponentActivity() {
    private val vm: BandejaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ArcanosTema(familias = familias) {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding()) {
                        Pantallas(vm) { startActivity(CapturaActivity.intent(this@BandejaActivity, it)) }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        vm.cola?.atender()
    }

    override fun onStop() {
        super.onStop()
        vm.callar()
    }
}

@Composable
private fun Pantallas(vm: BandejaViewModel, capturar: (Opcion) -> Unit) {
    val notas by vm.notas.collectAsStateWithLifecycle()
    val abiertas by vm.abiertas.collectAsStateWithLifecycle()
    val arriba = abiertas.lastOrNull()
    BackHandler(enabled = arriba != null, onBack = vm::volver)

    // Conserva la pestaña, la búsqueda y el desplazamiento de la lista al volver de otra pantalla.
    val estados = rememberSaveableStateHolder()
    when (arriba) {
        null -> estados.SaveableStateProvider("lista") { Lista(notas, vm, capturar) }
        BandejaViewModel.MAPA -> Mapa(notas, abrir = vm::abrir, volver = vm::volver)
        BandejaViewModel.AJUSTES -> PantallaDeAjustes(vm)
        else -> key(arriba) { notas.find { it.id == arriba }?.let { Detalle(it, vm) } }
    }
}
