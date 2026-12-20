package io.github.el_ermitanho.elcolgado.logica

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/** Una nota son dos archivos: `<id>.nota` y `<id>.wav`. Guardar reemplaza completo: nunca queda una nota a medias. */
class AlmacenDeNotas(private val carpeta: File) {
    init {
        carpeta.mkdirs()
    }

    fun audio(id: String) = File(carpeta, "$id.wav")

    @Throws(IOException::class)
    fun guardar(nota: Nota) {
        val temporal = File(carpeta, "${nota.id}.tmp")
        FileOutputStream(temporal).use {
            aPropiedades(nota).store(it, null)
            it.fd.sync()
        }
        Files.move(temporal.toPath(), archivo(nota.id).toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    /** La más reciente primero. Un archivo ilegible se omite, pero no se borra. */
    fun leer(): List<Nota> = carpeta.listFiles { f -> f.extension == "nota" }.orEmpty()
        .mapNotNull(::deArchivo).sortedByDescending { it.creada }

    fun borrar(id: String) {
        archivo(id).delete()
        audio(id).delete()
    }

    private fun archivo(id: String) = File(carpeta, "$id.nota")

    private fun aPropiedades(n: Nota) = Properties().apply {
        put("creada", n.creada.toString())
        put("opcion", n.opcion.name)
        put("tipo", n.tipo.name)
        put("texto", n.texto)
        put("nombre", n.nombre)
        put("porComprobar", n.porComprobar.toString())
        put("estadoTexto", n.estadoTexto.name)
        put("estadoPunto", n.estadoPunto.name)
        put("milis", n.milis.toString())
        put("huboVoz", n.huboVoz.toString())
        put("intentos", n.intentos.toString())
        n.editado?.let { put("editado", it) }
        put("respuesta", n.respuesta)
        put("resuelta", n.resuelta.toString())
        n.punto?.let { put("punto", "${it.latitud};${it.longitud};${it.precision};${it.hora}") }
    }

    private fun deArchivo(f: File): Nota? = try {
        val p = Properties().apply { f.inputStream().use(::load) }
        fun dato(clave: String) = requireNotNull(p.getProperty(clave))
        Nota(
            id = f.nameWithoutExtension,
            creada = dato("creada").toLong(),
            opcion = Opcion.valueOf(dato("opcion")),
            tipo = Tipo.valueOf(dato("tipo")),
            texto = dato("texto"),
            nombre = dato("nombre"),
            porComprobar = dato("porComprobar").toBoolean(),
            estadoTexto = EstadoTexto.valueOf(dato("estadoTexto")),
            estadoPunto = EstadoPunto.valueOf(dato("estadoPunto")),
            punto = p.getProperty("punto")?.split(";")?.let { (lat, lon, precision, hora) ->
                Punto(lat.toDouble(), lon.toDouble(), precision.toInt(), hora.toLong())
            },
            milis = dato("milis").toLong(),
            huboVoz = dato("huboVoz").toBoolean(),
            intentos = dato("intentos").toInt(),
            // Las notas de la primera versión no traen estos datos.
            editado = p.getProperty("editado"),
            respuesta = p.getProperty("respuesta", ""),
            resuelta = p.getProperty("resuelta").toBoolean(),
        )
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: IndexOutOfBoundsException) {
        null
    }
}
