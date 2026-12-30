package com.example.seacart.ui

import java.util.Locale
import kotlin.math.*

fun validPoint(lat: String, lon: String): Boolean {
    if (InputRules.coordinate(lat,85) != null || InputRules.coordinate(lon,180) != null) return false
    val a = lat.toDoubleOrNull() ?: return false
    val b = lon.toDoubleOrNull() ?: return false
    return a in -85.0..85.0 && b in -180.0..180.0 && (a != 0.0 || b != 0.0)
}

internal fun coord(value: Double) = "%.6f".format(Locale.US,value)

// Web Mercator. The pin always marks the geographic point at the viewport centre.
internal data class MapCenter(val lat: Double, val lon: Double, val zoom: Double = 16.0) {
    val x get() = (lon + 180.0) / 360.0
    val y get() = (1 - asinh(tan(Math.toRadians(lat))) / PI) / 2
    fun move(dx: Double, dy: Double, tilePx: Double): MapCenter {
        val width = tilePx * 2.0.pow(zoom)
        val u = x + dx / width
        val v = (y + dy / width).coerceIn(0.0,1.0)
        return copy(lat = Math.toDegrees(atan(sinh(PI * (1 - 2 * v)))).coerceIn(-85.0,85.0),
            lon = (u - floor(u)) * 360 - 180)
    }

    fun scale(factor: Double, focusX: Double, focusY: Double, tilePx: Double): MapCenter {
        val z = (zoom + log2(factor)).coerceIn(3.0,19.0)
        val delta = 1 - 2.0.pow(zoom-z)
        return move(focusX * delta,focusY * delta,tilePx).copy(zoom = z)
    }
}
