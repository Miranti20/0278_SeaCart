package com.example.seacart.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlin.math.*

fun validPoint(lat: String, lon: String): Boolean {
    val a = lat.toDoubleOrNull() ?: return false
    val b = lon.toDoubleOrNull() ?: return false
    return a in -85.0..85.0 && b in -180.0..180.0 && (a != 0.0 || b != 0.0)
}

@Composable fun PointPicker(lat: String, lon: String, set: (String,String) -> Unit) {
    var zoom by remember { mutableIntStateOf(15) }
    val latitude = lat.toDoubleOrNull()?.takeIf { it in -85.0..85.0 } ?: -7.80959
    val longitude = lon.toDoubleOrNull()?.takeIf { it in -180.0..180.0 } ?: 110.32313
    val count = 1 shl zoom
    val x = (longitude + 180) / 360 * count
    val y = (1 - asinh(tan(Math.toRadians(latitude))) / PI) * count / 2
    val tile = with(LocalDensity.current) { 256.dp.toPx() }
    val context = LocalContext.current
    Title("Titik lokasi")
    Hint("Ketuk peta untuk memindahkan pin, isi koordinat, atau pilih titik uji.")
    BoxWithConstraints(Modifier.fillMaxWidth().height(192.dp).clip(curve)
        .background(MaterialTheme.colorScheme.surfaceVariant).clipToBounds()
        .pointerInput(x,y,zoom) {
            detectTapGestures { tap ->
                val newX = x + (tap.x - size.width / 2.0) / tile
                val newY = y + (tap.y - size.height / 2.0) / tile
                val a = Math.toDegrees(atan(sinh(PI * (1 - 2 * newY / count))))
                val b = newX / count * 360 - 180
                set("%.6f".format(java.util.Locale.US,a),"%.6f".format(java.util.Locale.US,b))
            }
        }) {
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val centerX = floor(x).toInt()
        val centerY = floor(y).toInt()
        for (i in centerX-1..centerX+1) for (j in centerY-1..centerY+1) {
            val left = (w / 2 + (i - x) * tile).roundToInt()
            val top = (h / 2 + (j - y) * tile).roundToInt()
            if (left >= w || top >= h || left + tile <= 0 || top + tile <= 0) continue
            val request = remember(i,j,zoom) {
                ImageRequest.Builder(context).data("https://tile.openstreetmap.org/$zoom/$i/$j.png")
                    .addHeader("User-Agent","SeaCart-PAM/1.0 (github.com/Miranti20/0278_SeaCart)").build()
            }
            AsyncImage(request,null,Modifier.offset { IntOffset(left,top) }.wrapContentSize(Alignment.TopStart,unbounded=true).requiredSize(256.dp))
        }
        Icon(Icons.Filled.LocationOn,"Lokasi terpilih",Modifier.align(Alignment.Center).offset(y=(-18).dp).size(36.dp),
            tint = MaterialTheme.colorScheme.error)
        Surface(Modifier.align(Alignment.BottomStart)) { Text("© OpenStreetMap contributors",style = MaterialTheme.typography.labelSmall) }
        Column(Modifier.align(Alignment.CenterEnd).padding(4.dp)) {
            FilledTonalIconButton({ zoom++ }, enabled = zoom < 18) { Text("+") }
            FilledTonalIconButton({ zoom-- }, enabled = zoom > 4) { Text("−") }
        }
    }
    ChoiceRow(listOf("Kasihan","Gamping","Toko demo"),"") {
        when (it) {
            "Kasihan" -> set("-7.81019","110.32461")
            "Gamping" -> set("-7.79529","110.31784")
            else -> set("-7.80959","110.32313")
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f)) { Field("Lintang",lat) { set(it,lon) } }
        Box(Modifier.weight(1f)) { Field("Bujur",lon) { set(lat,it) } }
    }
}
