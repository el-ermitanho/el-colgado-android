package io.github.el_ermitanho.elcolgado.logica

/** Con qué opción se abrió la captura. */
enum class Opcion { DUDA, DIRECCION }

enum class Tipo { NOTA, VISTA, DUDA, VALIDAR, DIRECCION }

enum class EstadoTexto { GRABANDO, PENDIENTE, LISTO, SIN_TRANSCRIBIR }

enum class EstadoPunto { BUSCANDO, EXACTO, APROXIMADO, SIN_UBICACION }

/** @property precision radio de error en metros. @property hora cuándo se midió, no cuándo se guardó. */
data class Punto(val latitud: Double, val longitud: Double, val precision: Int, val hora: Long)

/**
 * Una nota y en qué va. Existe en disco desde que empieza la grabación; el texto y el punto llegan después,
 * en cualquier orden. [texto] es siempre lo dictado, sin cambios; lo que la persona corrige va en [editado].
 */
data class Nota(
    val id: String,
    val creada: Long,
    val opcion: Opcion,
    val tipo: Tipo = if (opcion == Opcion.DIRECCION) Tipo.DIRECCION else Tipo.NOTA,
    val texto: String = "",
    val nombre: String = "",
    val porComprobar: Boolean = false,
    val estadoTexto: EstadoTexto = EstadoTexto.GRABANDO,
    val estadoPunto: EstadoPunto = EstadoPunto.BUSCANDO,
    val punto: Punto? = null,
    val milis: Long = 0,
    val huboVoz: Boolean = true,
    val intentos: Int = 0,
    val editado: String? = null,
    val respuesta: String = "",
    val resuelta: Boolean = false,
) {
    /** Lo que se muestra: la corrección si la hay; si no, el nombre del sitio o lo dictado. */
    val titulo: String get() = editado.orEmpty().ifBlank { nombre.ifBlank { texto } }

    fun grabada(milis: Long, huboVoz: Boolean) =
        copy(estadoTexto = EstadoTexto.PENDIENTE, milis = milis, huboVoz = huboVoz)

    /** La app se cerró a la mitad: se transcribe lo que alcanzó a grabar y ya no se espera el punto. */
    fun recuperada() = copy(
        estadoTexto = if (estadoTexto == EstadoTexto.GRABANDO) EstadoTexto.PENDIENTE else estadoTexto,
        estadoPunto = if (estadoPunto == EstadoPunto.BUSCANDO) EstadoPunto.SIN_UBICACION else estadoPunto,
    )

    fun conPunto(eleccion: EleccionDePunto.Eleccion) = copy(punto = eleccion.punto, estadoPunto = eleccion.estado)

    /** El reconocedor terminó. Si se oyó una voz pero no salió texto, queda para escribirlo a mano. */
    fun transcrita(dictado: String): Nota {
        if (dictado.isBlank()) {
            return copy(estadoTexto = if (huboVoz) EstadoTexto.SIN_TRANSCRIBIR else EstadoTexto.LISTO)
        }
        val c = Clasificador.clasificar(opcion, dictado)
        val lista = copy(estadoTexto = EstadoTexto.LISTO, texto = dictado)
        // Si ya la corrigieron a mano, manda la persona.
        if (editado != null) return lista
        return lista.copy(tipo = c.tipo, nombre = c.nombre, porComprobar = c.porComprobar)
    }

    /** La persona cambió el texto, el tipo o la marca. Las direcciones no se resuelven ni se comprueban. */
    fun corregida(titulo: String, tipo: Tipo, porComprobar: Boolean): Nota {
        val direccion = tipo == Tipo.DIRECCION
        return copy(
            editado = titulo.trim(), tipo = tipo,
            porComprobar = porComprobar && !direccion, resuelta = resuelta && !direccion,
            estadoTexto = if (estadoTexto == EstadoTexto.SIN_TRANSCRIBIR && titulo.isNotBlank()) EstadoTexto.LISTO else estadoTexto,
        )
    }

    fun respondida(respuesta: String) = copy(respuesta = respuesta.trim())

    /** Una duda resuelta ya no está por comprobar. */
    fun resuelta(si: Boolean) = copy(resuelta = si && tipo != Tipo.DIRECCION, porComprobar = porComprobar && !si)

    fun otraVez() = copy(estadoTexto = EstadoTexto.PENDIENTE, intentos = 0)

    /** El reconocedor falló: se reintenta después, hasta [MAX_INTENTOS]. */
    fun fallida() = copy(
        intentos = intentos + 1,
        estadoTexto = if (intentos + 1 >= MAX_INTENTOS) EstadoTexto.SIN_TRANSCRIBIR else EstadoTexto.PENDIENTE,
    )

    /**
     * Nada que conservar: ni voz, ni texto, ni un punto que guardar. Exige que el reconocedor lo confirme,
     * porque con ruido el detector de voz puede equivocarse.
     */
    val vacia: Boolean
        get() = !huboVoz && estadoTexto == EstadoTexto.LISTO && titulo.isBlank() && respuesta.isBlank() &&
            (tipo != Tipo.DIRECCION || estadoPunto == EstadoPunto.SIN_UBICACION)

    companion object {
        const val MAX_INTENTOS = 3
    }
}
