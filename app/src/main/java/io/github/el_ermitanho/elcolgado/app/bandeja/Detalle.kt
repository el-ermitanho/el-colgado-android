package io.github.el_ermitanho.elcolgado.app.bandeja

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.el_ermitanho.arcanos.ui.ArcanosEspacios
import io.github.el_ermitanho.elcolgado.logica.Compartir
import io.github.el_ermitanho.elcolgado.logica.EstadoTexto
import io.github.el_ermitanho.elcolgado.logica.Nota
import io.github.el_ermitanho.elcolgado.logica.Tipo

/** Una nota completa. Lo escrito se guarda solo al salir de la pantalla o de la app. */
@Composable
internal fun Detalle(nota: Nota, vm: BandejaViewModel) {
    // Nulo mientras no se escriba: así, si el texto dictado llega con el detalle abierto, se ve.
    var titulo by rememberSaveable { mutableStateOf<String?>(null) }
    var respuesta by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmarBorrado by rememberSaveable { mutableStateOf(false) }
    var preguntarUbicacion by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val sonando by vm.sonando.collectAsStateWithLifecycle()
    val direccion = nota.tipo == Tipo.DIRECCION

    val guardar by rememberUpdatedState {
        val t = titulo
        val r = respuesta
        if (t != null || r != null) vm.cambiar(nota.id) { n ->
            val conTexto = if (t != null && t.trim() != n.titulo) n.corregida(t, n.tipo, n.porComprobar) else n
            if (r != null) conTexto.respondida(r) else conTexto
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { guardar() }
    DisposableEffect(Unit) { onDispose { guardar() } }
    val escrito = titulo ?: nota.titulo
    val enviar: (Boolean) -> Unit = { conUbicacion ->
        // Guarda antes lo que se esté escribiendo, para enviar la versión que se ve.
        guardar()
        vm.notas.value.find { it.id == nota.id }?.let { enviarAClaude(context, it, conUbicacion) }
    }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(ArcanosEspacios.Esp4),
        verticalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp3),
    ) {
        TextButton(vm::volver) { Text("‹ Volver") }
        Text(encabezado(nota), style = MaterialTheme.typography.titleMedium)

        FlowRow(horizontalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp2)) {
            if (nota.milis > 0) {
                if (sonando) Button(vm::callar) { Text("Detener") }
                else Button({ vm.escuchar(nota.id) }) { Text("Escuchar (${(nota.milis + 999) / 1000} s)") }
            }
            if (nota.estadoTexto == EstadoTexto.SIN_TRANSCRIBIR && vm.cola != null) {
                OutlinedButton({ vm.transcribirOtraVez(nota.id) }) { Text("Transcribir otra vez") }
            }
        }

        OutlinedTextField(
            escrito, { titulo = it }, Modifier.fillMaxWidth(),
            label = { Text(if (direccion) "Nombre del sitio" else "Texto") },
            placeholder = { Text(contenido(nota)) },
        )
        if (nota.texto.isNotBlank() && nota.texto != nota.titulo) {
            Text("Dictado: «${nota.texto}»", style = MaterialTheme.typography.bodySmall)
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp2)) {
            Tipo.entries.forEach { t ->
                FilterChip(nota.tipo == t, {
                    vm.cambiar(nota.id) { it.corregida(titulo ?: it.titulo, t, it.porComprobar) }
                }, { Text(t.nombre) })
            }
        }
        if (!direccion) {
            Row(
                Modifier.fillMaxWidth().toggleable(nota.porComprobar, role = Role.Checkbox) { si ->
                    vm.cambiar(nota.id) { it.corregida(titulo ?: it.titulo, it.tipo, si) }
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(nota.porComprobar, onCheckedChange = null, modifier = Modifier.padding(ArcanosEspacios.Esp3))
                Text("Por comprobar")
            }
            OutlinedTextField(
                respuesta ?: nota.respuesta, { respuesta = it }, Modifier.fillMaxWidth(),
                label = { Text("Respuesta") }, minLines = 3,
            )
            if (nota.resuelta) OutlinedButton({ vm.cambiar(nota.id) { it.resuelta(false) } }) { Text("Volver a colgar") }
            else Button({
                guardar()
                vm.cambiar(nota.id) { it.resuelta(true) }
                vm.volver()
            }) { Text("Marcar resuelta") }
        }

        if (escrito.isNotBlank()) {
            OutlinedButton({ if (nota.punto != null) preguntarUbicacion = true else enviar(false) }) { Text("Enviar a Claude") }
        }

        HorizontalDivider()
        Text(lugar(nota))
        val punto = nota.punto
        val buscable = direccion && escrito.isNotBlank()
        if (punto != null || buscable) {
            Text("Llevar a El Carro", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp2)) {
                if (punto != null) Button({ llevarAElCarro(context, nota, Compartir.geoDelPunto(punto)) }) { Text("Ir al punto") }
                if (buscable) OutlinedButton({ llevarAElCarro(context, nota, Compartir.geoDelTexto(escrito.trim())) }) { Text("Buscar el texto") }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp2)) {
            if (nota.punto != null) OutlinedButton({ vm.abrir(BandejaViewModel.MAPA) }) { Text("Ver en el mapa") }
            OutlinedButton({ confirmarBorrado = true }) { Text("Borrar") }
        }
    }

    if (preguntarUbicacion) PreguntarUbicacion(cerrar = { preguntarUbicacion = false }, enviar)

    if (confirmarBorrado) AlertDialog(
        onDismissRequest = { confirmarBorrado = false },
        title = { Text("¿Borrar esta nota?") },
        text = { Text("Se borran el texto y el audio. No se puede deshacer.") },
        confirmButton = { TextButton({ vm.borrar(nota.id) }) { Text("Borrar") } },
        dismissButton = { TextButton({ confirmarBorrado = false }) { Text("Cancelar") } },
    )
}

/** Antes de enviar a Claude. La ubicación no va si no se marca. */
@Composable
private fun PreguntarUbicacion(cerrar: () -> Unit, enviar: (Boolean) -> Unit) {
    var incluir by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Enviar a Claude") },
        text = {
            Column {
                Text("Se envían el texto, la fecha y el tipo.")
                Row(
                    Modifier.fillMaxWidth().toggleable(incluir, role = Role.Checkbox) { incluir = it },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(incluir, onCheckedChange = null, modifier = Modifier.padding(ArcanosEspacios.Esp3))
                    Text("Incluir la ubicación")
                }
            }
        },
        confirmButton = { TextButton({ cerrar(); enviar(incluir) }) { Text("Enviar") } },
        dismissButton = { TextButton(cerrar) { Text("Cancelar") } },
    )
}
