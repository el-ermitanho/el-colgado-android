package io.github.el_ermitanho.elcolgado.app.registro

import android.content.Context
import android.os.Build
import io.github.el_ermitanho.elcolgado.logica.FormatoDeRegistro
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Registro de la app: una línea por evento, un archivo por día, 14 días, en el almacenamiento privado.
 *
 * Regla: nunca se le pasan textos dictados, audio ni coordenadas; solo estados, tiempos y códigos.
 * A diferencia de los demás Arcanos, no guarda mensajes de error ni logcat, que podrían llevarlos.
 */
object Registro {
    const val NOMBRE_APP = "XII · El Colgado"
    private const val DIAS = 14
    private const val MAX_DIA_BYTES = 2_000_000L
    private const val MAX_ENVIO = 60_000
    private const val MILIS_POR_DIA = 86_400_000L

    private val hilo = Executors.newSingleThreadExecutor { Thread(it, "registro").apply { isDaemon = true } }

    @Volatile private var carpeta: File? = null

    @Synchronized
    fun iniciar(context: Context) {
        if (carpeta != null) return
        carpeta = File(context.filesDir, "registros").apply { mkdirs() }
        hilo.execute {
            val limite = System.currentTimeMillis() - DIAS * MILIS_POR_DIA
            archivos().filter { it.lastModified() < limite }.forEach { it.delete() }
        }
        val anterior = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { hiloFallo, e ->
            // Síncrono: el proceso está por morir.
            val linea = FormatoDeRegistro.linea(System.currentTimeMillis(), "CIERRE", "inesperado", emptyList())
            anotar(linea + "\n" + FormatoDeRegistro.pila(e))
            anterior?.uncaughtException(hiloFallo, e)
        }
        evento("APP", "inicio", "android" to Build.VERSION.SDK_INT)
    }

    fun evento(accion: String, fase: String, vararg datos: Pair<String, Any?>) {
        val linea = FormatoDeRegistro.linea(System.currentTimeMillis(), accion, fase, datos.toList())
        hilo.execute { anotar(linea) }
    }

    /** Un error atrapado: solo su tipo y dónde pasó. */
    fun error(accion: String, e: Throwable) = evento(
        accion, "error",
        "tipo" to e.javaClass.simpleName,
        "donde" to e.stackTrace.firstOrNull { it.className.startsWith("io.github.el_ermitanho") }
            ?.let { "${it.fileName}:${it.lineNumber}" },
    )

    fun textoParaEnviar(): String {
        val equipo = "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        val lineas = archivos().map { f -> runCatching { f.readLines() }.getOrDefault(emptyList()) }
        return "Registro de $NOMBRE_APP\n$equipo\n\n" + FormatoDeRegistro.ultimasLineas(lineas, MAX_ENVIO)
    }

    private fun archivos(): List<File> =
        carpeta?.listFiles { f -> f.name.startsWith("registro-") }?.sortedByDescending { it.name }.orEmpty()

    /** El registro nunca tumba la app: si no se puede escribir, se pierde la línea. */
    private fun anotar(linea: String) {
        val dia = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val archivo = File(carpeta ?: return, "registro-$dia.txt")
        try {
            if (archivo.length() < MAX_DIA_BYTES) archivo.appendText(linea + "\n")
        } catch (_: IOException) {
            // Sin espacio: no hay dónde avisar.
        }
    }
}
