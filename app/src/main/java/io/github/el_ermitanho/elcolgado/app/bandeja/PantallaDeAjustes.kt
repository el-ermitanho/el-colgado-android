package io.github.el_ermitanho.elcolgado.app.bandeja

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.el_ermitanho.arcanos.ui.ArcanosEspacios
import kotlin.math.roundToInt

@Composable
internal fun PantallaDeAjustes(vm: BandejaViewModel) {
    val tiempos by vm.tiempos.collectAsStateWithLifecycle()
    Column(Modifier.verticalScroll(rememberScrollState()).padding(ArcanosEspacios.Esp4), verticalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp3)) {
        TextButton(vm::volver) { Text("‹ Volver") }
        Text("Ajustes", style = MaterialTheme.typography.headlineSmall)
        Segundos("Terminar tras un silencio de", tiempos.silencio, 1..8, paso = 1) { vm.cambiarTiempos(tiempos.copy(silencio = it)) }
        Segundos("Grabar como máximo", tiempos.maximo, 15..120, paso = 15) { vm.cambiarTiempos(tiempos.copy(maximo = it)) }
        HorizontalDivider()
        Text("Privacidad", style = MaterialTheme.typography.titleMedium)
        Text("Tu voz se convierte en texto dentro del celular. El audio nunca sale de la app. El texto y la ubicación, solo si tocas «Enviar a Claude» o «Llevar a El Carro». Solo el mapa usa internet.")
        if (vm.cola == null) Text("Este celular no puede pasar el audio a texto (necesita Android 13). Las notas guardan el audio.")
    }
}

@Composable
private fun Segundos(nombre: String, milis: Long, rango: IntRange, paso: Int, cambiar: (Long) -> Unit) {
    Column {
        Text("$nombre ${milis / 1000} s")
        Slider(
            value = milis / 1000f,
            onValueChange = { cambiar((it / paso).roundToInt() * paso * 1000L) },
            modifier = Modifier.semantics { contentDescription = nombre },
            valueRange = rango.first.toFloat()..rango.last.toFloat(),
            steps = (rango.last - rango.first) / paso - 1,
        )
    }
}
