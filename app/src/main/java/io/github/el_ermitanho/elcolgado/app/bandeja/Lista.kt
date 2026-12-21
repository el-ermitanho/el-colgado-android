package io.github.el_ermitanho.elcolgado.app.bandeja

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.el_ermitanho.arcanos.ui.ArcanosEspacios
import io.github.el_ermitanho.elcolgado.app.voz.Cola
import io.github.el_ermitanho.elcolgado.app.voz.Idioma
import io.github.el_ermitanho.elcolgado.logica.Bandeja
import io.github.el_ermitanho.elcolgado.logica.Nota
import io.github.el_ermitanho.elcolgado.logica.Opcion
import io.github.el_ermitanho.elcolgado.logica.Pestana
import io.github.el_ermitanho.elcolgado.logica.Tipo

@Composable
internal fun Lista(notas: List<Nota>, vm: BandejaViewModel, capturar: (Opcion) -> Unit) {
    var pestana by rememberSaveable { mutableStateOf(Pestana.COLGADAS) }
    var tipo by rememberSaveable { mutableStateOf<Tipo?>(null) }
    var busqueda by rememberSaveable { mutableStateOf("") }
    val visibles = remember(notas, pestana, tipo, busqueda) {
        Bandeja.filtrar(notas, pestana, tipo.takeIf { pestana != Pestana.DIRECCIONES }, busqueda)
    }

    Column {
        Row(Modifier.fillMaxWidth().padding(start = ArcanosEspacios.Esp4, end = ArcanosEspacios.Esp2, top = ArcanosEspacios.Esp2), verticalAlignment = Alignment.CenterVertically) {
            Text("El Colgado", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            TextButton({ vm.abrir(BandejaViewModel.MAPA) }) { Text("Mapa") }
            TextButton({ vm.abrir(BandejaViewModel.AJUSTES) }) { Text("Ajustes") }
        }
        Row(Modifier.padding(ArcanosEspacios.Esp4, ArcanosEspacios.Esp2), horizontalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp3)) {
            val grande = Modifier.weight(1f).heightIn(min = 64.dp)
            Button({ capturar(Opcion.DUDA) }, grande) { Text("Colgar duda", textAlign = TextAlign.Center) }
            OutlinedButton({ capturar(Opcion.DIRECCION) }, grande) { Text("Guardar dirección", textAlign = TextAlign.Center) }
        }
        vm.cola?.let { FaltaElIdioma(it) }
        PrimaryTabRow(pestana.ordinal) {
            Pestana.entries.forEach { p ->
                Tab(p == pestana, { pestana = p }, text = { Text(p.nombre, maxLines = 1) })
            }
        }
        OutlinedTextField(
            busqueda, { busqueda = it }, Modifier.fillMaxWidth().padding(ArcanosEspacios.Esp4, ArcanosEspacios.Esp2),
            placeholder = { Text("Buscar") }, singleLine = true,
            trailingIcon = { if (busqueda.isNotEmpty()) TextButton({ busqueda = "" }) { Text("Quitar") } },
        )
        if (pestana != Pestana.DIRECCIONES) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = ArcanosEspacios.Esp4), Arrangement.spacedBy(ArcanosEspacios.Esp2)) {
                FilterChip(tipo == null, { tipo = null }, { Text("Todas") })
                (Tipo.entries - Tipo.DIRECCION).forEach { t ->
                    FilterChip(tipo == t, { tipo = if (tipo == t) null else t }, { Text(t.nombre) })
                }
            }
        }
        LazyColumn {
            items(visibles, key = { it.id }) { Fila(it) { vm.abrir(it.id) } }
            if (visibles.isEmpty()) item {
                val buscando = busqueda.isNotBlank() || (tipo != null && pestana != Pestana.DIRECCIONES)
                Text(if (buscando) "Nada coincide." else vacia(pestana), Modifier.padding(ArcanosEspacios.Esp4))
            }
        }
    }
}

private fun vacia(pestana: Pestana) = when (pestana) {
    Pestana.COLGADAS -> "Nada colgado. Toca «Colgar duda» y di lo que quieres averiguar."
    Pestana.RESUELTAS -> "Aquí quedan las dudas que marques como resueltas."
    Pestana.DIRECCIONES -> "Toca «Guardar dirección» para guardar el sitio donde estás."
}

@Composable
private fun Fila(nota: Nota, abrir: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = abrir)) {
        Column(Modifier.padding(ArcanosEspacios.Esp4, ArcanosEspacios.Esp3), verticalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp1)) {
            Text(encabezado(nota), style = MaterialTheme.typography.labelMedium)
            Text(contenido(nota), style = MaterialTheme.typography.bodyLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(lugar(nota), style = MaterialTheme.typography.bodySmall)
        }
        HorizontalDivider()
    }
}

@Composable
private fun FaltaElIdioma(cola: Cola) {
    val idioma by cola.idioma.collectAsStateWithLifecycle()
    when (val i = idioma) {
        null, is Idioma.Listo -> Unit
        is Idioma.PorDescargar -> Column(Modifier.padding(horizontal = ArcanosEspacios.Esp4)) {
            Text("Falta descargar el español para pasar el audio a texto. Mientras tanto, las notas guardan el audio.")
            Row(horizontalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp2)) {
                OutlinedButton({ cola.descargarIdioma(i.codigo) }) { Text("Descargar") }
                OutlinedButton(cola::atender) { Text("Ya se descargó") }
            }
        }
        is Idioma.NoDisponible ->
            Text("El celular no ofrece español sin internet (${i.motivo}). Las notas guardan el audio.", Modifier.padding(horizontal = ArcanosEspacios.Esp4))
    }
}
