package io.github.el_ermitanho.elcolgado.app.ubicacion

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import io.github.el_ermitanho.elcolgado.app.registro.Registro
import io.github.el_ermitanho.elcolgado.logica.EleccionDePunto
import io.github.el_ermitanho.elcolgado.logica.EstadoPunto
import io.github.el_ermitanho.elcolgado.logica.Punto
import kotlin.math.ceil
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/** Dónde estoy, con el GPS y la red a la vez y sin Google Play Services. */
class Ubicador(private val context: Context) {
    private val gestor = context.getSystemService(LocationManager::class.java)

    /** Termina con la primera medida buena o a los [ESPERA] ms con la mejor que haya. */
    @SuppressLint("MissingPermission") // Lo comprueba permitido().
    suspend fun buscar(): EleccionDePunto.Eleccion {
        val sinNada = EleccionDePunto.Eleccion(null, EstadoPunto.SIN_UBICACION)
        if (!permitido(context)) {
            Registro.evento("PUNTO", "sin permiso")
            return sinNada
        }
        val empezo = SystemClock.elapsedRealtime()
        val medidas = mutableListOf<Punto>()
        val buena = CompletableDeferred<Unit>()
        val oyente = LocationListenerCompat { medida ->
            // Algunos celulares entregan primero una medida guardada: esa no es «dónde estoy».
            if (medida.elapsedRealtimeNanos / 1_000_000 >= empezo - RECIENTE) {
                val punto = punto(medida)
                medidas += punto
                if (EleccionDePunto.basta(punto)) buena.complete(Unit)
            }
        }
        val pedido = LocationRequestCompat.Builder(CADA).setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY).build()
        return try {
            val activos = PROVEEDORES.filter { it in gestor.allProviders && gestor.isProviderEnabled(it) }
            try {
                activos.forEach { proveedor ->
                    try {
                        LocationManagerCompat.requestLocationUpdates(gestor, proveedor, pedido, oyente, Looper.getMainLooper())
                    } catch (_: SecurityException) {
                        // Con permiso solo aproximado, Android 11 o anterior no presta el GPS; queda la red.
                    }
                }
                if (activos.isNotEmpty()) withTimeoutOrNull(ESPERA) { buena.await() }
            } finally {
                LocationManagerCompat.removeUpdates(gestor, oyente)
            }
            val conocidas = if (medidas.isEmpty()) gestor.allProviders.mapNotNull(::ultima) else emptyList()
            EleccionDePunto.elegir(medidas, conocidas).also {
                Registro.evento(
                    "PUNTO", "elegido", "estado" to it.estado, "precision" to it.punto?.precision,
                    "medidas" to medidas.size, "ms" to SystemClock.elapsedRealtime() - empezo,
                )
            }
        } catch (e: SecurityException) {
            Registro.error("PUNTO", e)
            sinNada
        }
    }

    @SuppressLint("MissingPermission")
    private fun ultima(proveedor: String): Punto? = try {
        gestor.getLastKnownLocation(proveedor)?.let(::punto)
    } catch (_: SecurityException) {
        null
    }

    private fun punto(l: Location) = Punto(
        l.latitude, l.longitude,
        precision = if (l.hasAccuracy()) ceil(l.accuracy).toInt() else SIN_PRECISION,
        hora = l.time,
    )

    companion object {
        val PERMISOS = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        private val PROVEEDORES = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        private const val ESPERA = 15_000L
        private const val CADA = 1_000L
        private const val RECIENTE = 10_000L
        private const val SIN_PRECISION = 9_999

        fun permitido(context: Context) =
            PERMISOS.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    }
}
