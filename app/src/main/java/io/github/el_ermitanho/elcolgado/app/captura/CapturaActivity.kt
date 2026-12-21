package io.github.el_ermitanho.elcolgado.app.captura

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.el_ermitanho.arcanos.ui.Arcanos
import io.github.el_ermitanho.arcanos.ui.ArcanosEspacios
import io.github.el_ermitanho.arcanos.ui.ArcanosTema
import io.github.el_ermitanho.elcolgado.app.captura.CapturaViewModel.Estado
import io.github.el_ermitanho.elcolgado.app.ubicacion.Ubicador
import io.github.el_ermitanho.elcolgado.app.ui.tema.familias
import io.github.el_ermitanho.elcolgado.logica.Opcion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Graba apenas se abre, también sobre la pantalla de bloqueo. Por eso nunca muestra lo dictado ni notas guardadas. */
class CapturaActivity : ComponentActivity() {
    private val vm: CapturaViewModel by viewModels()
    private var opcion by mutableStateOf(Opcion.DUDA)

    private val pedirPermisos = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        vm.pidiendoPermisos = false
        if (tieneMicrofono() || opcion == Opcion.DIRECCION) vm.empezar(opcion)
        else {
            Toast.makeText(this, "Sin el permiso del micrófono no se puede grabar.", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        opcion = opcionDe(intent)
        // Siempre en noche, como la pantalla de carga: se usa de reojo y sobre la pantalla de bloqueo.
        val barra = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barra, navigationBarStyle = barra)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            ArcanosTema(oscuro = true, familias = familias) {
                val estado by vm.estado.collectAsStateWithLifecycle()
                LaunchedEffect(estado) { if (estado == Estado.Cerrar) finish() }
                Pantalla(opcion, estado) { if (estado is Estado.Lista) finish() else vm.detener() }
            }
        }
        when {
            vm.empezada || vm.pidiendoPermisos -> Unit
            // Android la restauró después de cerrar el proceso: nadie pidió grabar ahora.
            savedInstanceState != null -> finish()
            else -> pedirLoQueFalte()
        }
    }

    /** Otro toque en un ícono, widget o mosaico. Si la anterior ya contestó, empieza otra; si no, sigue la que va. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (!vm.contestada) return
        setIntent(intent)
        opcion = opcionDe(intent)
        vm.otra()
        pedirLoQueFalte()
    }

    override fun onStop() {
        super.onStop()
        if (isChangingConfigurations) return
        // Al encender la pantalla bloqueada, Android a veces la detiene un instante y la vuelve a mostrar.
        lifecycleScope.launch {
            delay(PARPADEO)
            if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) vm.detener()
        }
        if (isFinishing) vm.detener()
    }

    /** El micrófono se pide siempre que falte; la ubicación, una sola vez, porque la nota se guarda sin ella. */
    private fun pedirLoQueFalte() {
        val ajustes = getSharedPreferences("captura", Context.MODE_PRIVATE)
        val faltan = buildList {
            if (!tieneMicrofono()) add(Manifest.permission.RECORD_AUDIO)
            if (!Ubicador.permitido(this@CapturaActivity) && !ajustes.getBoolean(PIDIO_UBICACION, false)) addAll(Ubicador.PERMISOS)
        }
        if (faltan.isEmpty()) return vm.empezar(opcion)
        ajustes.edit { putBoolean(PIDIO_UBICACION, true) }
        vm.pidiendoPermisos = true
        pedirPermisos.launch(faltan.toTypedArray())
    }

    private fun tieneMicrofono() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    companion object {
        // Los alias del manifiesto: todas las formas de abrir la captura pasan por uno de los dos.
        private const val DUDA = "io.github.el_ermitanho.elcolgado.app.ColgarDuda"
        private const val DIRECCION = "io.github.el_ermitanho.elcolgado.app.GuardarDireccion"
        private const val PIDIO_UBICACION = "pidio_ubicacion"
        private const val PARPADEO = 1_000L

        private fun opcionDe(intent: Intent) =
            if (intent.component?.className == DIRECCION) Opcion.DIRECCION else Opcion.DUDA

        fun intent(context: Context, opcion: Opcion): Intent = Intent()
            .setClassName(context, if (opcion == Opcion.DIRECCION) DIRECCION else DUDA)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        /** Para que la abran el lanzador o los ajustes rápidos. */
        fun pendiente(context: Context, opcion: Opcion): PendingIntent =
            PendingIntent.getActivity(context, 0, intent(context, opcion), PendingIntent.FLAG_IMMUTABLE)
    }
}

@Composable
private fun Pantalla(opcion: Opcion, estado: Estado, tocar: () -> Unit) {
    Surface(
        Modifier.fillMaxSize().clickable(onClickLabel = "Terminar", onClick = tocar),
        color = Arcanos.colores.noche,
        contentColor = Arcanos.colores.durazno,
    ) {
        Column(
            Modifier.padding(ArcanosEspacios.Esp8),
            verticalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp6, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val direccion = opcion == Opcion.DIRECCION
            Text(if (direccion) "Guardar dirección" else "Colgar duda", style = MaterialTheme.typography.headlineSmall)
            Text(
                when (estado) {
                    Estado.Preparando -> "Espera el pitido…"
                    Estado.Grabando -> if (direccion) "Di el nombre del sitio" else "Habla"
                    Estado.Guardando -> "Guardando…"
                    is Estado.Lista -> estado.frase
                    Estado.Cerrar -> ""
                },
                style = MaterialTheme.typography.displayMedium, textAlign = TextAlign.Center,
                color = if (estado is Estado.Lista && !estado.bien) MaterialTheme.colorScheme.error else Color.Unspecified,
            )
            if (estado == Estado.Grabando) Text("Termina al callarte o al tocar la pantalla", textAlign = TextAlign.Center)
        }
    }
}
