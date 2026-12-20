package io.github.el_ermitanho.elcolgado.app.ui

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

private val AzulNoche = Color(0xFF1F2A5C)
private val Durazno = Color(0xFFF4A582)

/** Durazno al 25 % sobre el azul noche: rellenos y líneas suaves. */
private val Penumbra = Color(0xFF544966)

private val Duotono = darkColorScheme(
    primary = Durazno,
    onPrimary = AzulNoche,
    secondary = Durazno,
    onSecondary = AzulNoche,
    background = AzulNoche,
    onBackground = Durazno,
    surface = AzulNoche,
    onSurface = Durazno,
    onSurfaceVariant = Durazno,
    outline = Durazno,
    outlineVariant = Penumbra,
    secondaryContainer = Penumbra,
    onSecondaryContainer = Durazno,
    surfaceVariant = Penumbra,
    surfaceContainerHigh = Color(0xFF33407E),
)

@Composable
fun TemaElColgado(contenido: @Composable () -> Unit) = MaterialTheme(colorScheme = Duotono, content = contenido)

/** La app siempre es oscura, aunque el celular esté en modo claro: las barras del sistema también. */
fun ComponentActivity.pantallaCompleta() {
    val barra = SystemBarStyle.dark(AzulNoche.toArgb())
    enableEdgeToEdge(statusBarStyle = barra, navigationBarStyle = barra)
}
