package com.example.seacart.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlin.math.*

@Composable fun PointPicker(lat: String, lon: String, openMap: Boolean = false, set: (String,String) -> Unit) {
    var show by rememberSaveable { mutableStateOf(openMap) }
    var manual by rememberSaveable { mutableStateOf(false) }
    val hasPoint = validPoint(lat,lon)
    Title("Titik lokasi")
    if (hasPoint) Hint("$lat, $lon") else Hint("Pilih titik lokasi sebelum menyimpan.")
    MainButton(if (hasPoint) "Ubah titik di peta" else "Pilih titik di peta") { show = true }
    TextButton({ manual = !manual }) { Text(if (manual) "Sembunyikan koordinat" else "Isi koordinat manual") }
    if (manual) {
        Field("Lintang",lat, error = InputRules.coordinate(lat,85)) { set(it.replace(',','.'),lon) }
        Field("Bujur",lon, error = InputRules.coordinate(lon,180)) { set(lat,it.replace(',','.')) }
        if (!hasPoint) Hint("Isi kedua koordinat atau pilih titik di peta.")
    }
    if (show) {
        val start = if (hasPoint) MapCenter(lat.toDouble(),lon.toDouble()) else MapCenter(-7.81019,110.32461,14.0)
        MapPicker(start,hasPoint,{ show = false }) { point ->
            set(coord(point.lat),coord(point.lon))
            show = false
        }
    }
}

@Composable internal fun MapPicker(initial: MapCenter, hasPoint: Boolean, dismiss: () -> Unit, done: (MapCenter) -> Unit) {
    var point by remember { mutableStateOf(initial) }
    var hasSelection by remember { mutableStateOf(hasPoint) }
    var finding by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val perms = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION)
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.any { it }) finding = true
        else message = "Izin lokasi belum diberikan. Geser peta untuk memilih titik."
    }
    fun select(p: MapCenter) {
        finding = false
        point = p
        hasSelection = true
        message = null
    }
    if (finding) Locate(context) { location ->
        finding = false
        if (location != null && location.latitude in -85.0..85.0) {
            select(MapCenter(location.latitude,location.longitude,17.0))
            message = "Periksa posisi pin. Lokasi perangkat bisa berupa perkiraan."
        } else message = "Lokasi belum tersedia. Nyalakan lokasi perangkat atau geser peta."
    }
    Dialog(onDismissRequest = dismiss,properties = DialogProperties(usePlatformDefaultWidth = false,decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp),verticalAlignment = Alignment.CenterVertically) {
                    IconButton(dismiss) { Icon(Icons.Outlined.Close,"Tutup peta") }
                    Title("Pilih titik lokasi")
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    TileMap(point,::select)
                    Column(Modifier.align(Alignment.CenterEnd).padding(10.dp)) {
                        FilledTonalIconButton({ point = point.copy(zoom = min(point.zoom+1,19.0)) },enabled = point.zoom < 19) {
                            Icon(Icons.Outlined.Add,"Perbesar")
                        }
                        FilledTonalIconButton({ point = point.copy(zoom = max(point.zoom-1,3.0)) },enabled = point.zoom > 3) {
                            Icon(Icons.Outlined.Remove,"Perkecil")
                        }
                    }
                }
                BoxWithConstraints {
                    Column(Modifier.heightIn(max = maxHeight * 0.52f).verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp,vertical = 10.dp),verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Geser peta atau ketuk tujuan untuk mengatur pin.",style = MaterialTheme.typography.bodyMedium)
                        Hint(message ?: if (hasSelection) "${coord(point.lat)}, ${coord(point.lon)}" else "Tampilan awal di Kasihan. Pilih lokasi tujuanmu.")
                        Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton({
                                message = null
                                if (perms.any { ContextCompat.checkSelfPermission(context,it) == PackageManager.PERMISSION_GRANTED }) finding = true
                                else request.launch(perms)
                            },enabled = !finding) {
                                Icon(Icons.Outlined.MyLocation,null,Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (finding) "Mencari…" else "Lokasi saya")
                            }
                            TextButton({ point = initial; hasSelection = hasPoint; message = null; finding = false }) { Text("Atur ulang") }
                        }
                        MainButton("Gunakan titik ini",hasSelection && !finding && validPoint(coord(point.lat),coord(point.lon))) { done(point) }
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable private fun Locate(context: Context, finish: (Location?) -> Unit) {
    DisposableEffect(context) {
        val manager = context.getSystemService(LocationManager::class.java)
        val signals = mutableListOf<CancellationSignal>()
        var active = true
        val fine = ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val providers = if (fine) listOf(LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER) else listOf(LocationManager.NETWORK_PROVIDER)
        if (manager != null) for (provider in providers) {
            try {
                if (!manager.isProviderEnabled(provider)) continue
                val stop = CancellationSignal()
                LocationManagerCompat.getCurrentLocation(manager,provider,stop,ContextCompat.getMainExecutor(context)) { loc ->
                    if (active && loc != null) { active = false; finish(loc) }
                }
                signals.add(stop)
            } catch (_: SecurityException) { /* Permission may change while the dialog is open. */ }
              catch (_: IllegalArgumentException) { /* No provider on this device. */ }
        }
        if (signals.isEmpty()) finish(null)
        onDispose { active = false; signals.forEach { it.cancel() } }
    }
    LaunchedEffect(Unit) { delay(12000); finish(null) }
}

@Composable private fun TileMap(point: MapCenter, select: (MapCenter) -> Unit) {
    val latest by rememberUpdatedState(point)
    val change by rememberUpdatedState(select)
    val density = LocalDensity.current
    val tilePx = with(density) { 256.dp.toPx().toDouble() }
    val context = LocalContext.current
    val links = LocalUriHandler.current
    var retry by remember { mutableIntStateOf(0) }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().background(MaterialTheme.colorScheme.surfaceVariant)
        .pointerInput(tilePx) {
            detectTapGestures { tap -> change(latest.move(tap.x-size.width/2.0,tap.y-size.height/2.0,tilePx)) }
        }
        .pointerInput(tilePx) {
            detectTransformGestures { focus,pan,scale,_ ->
                val moved = latest.move(-pan.x.toDouble(),-pan.y.toDouble(),tilePx)
                change(moved.scale(scale.toDouble(),focus.x-size.width/2.0,focus.y-size.height/2.0,tilePx))
            }
        }) {
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val z = point.zoom.roundToInt()
        val n = 1 shl z
        val side = tilePx * 2.0.pow(point.zoom-z)
        val x = point.x*n
        val y = point.y*n
        val first = floor(x-w/(2*side)).toInt()
        val last = floor(x+w/(2*side)).toInt()
        val top = max(0,floor(y-h/(2*side)).toInt())
        val bottom = min(n-1,floor(y+h/(2*side)).toInt())
        var failed by remember(z,floor(x),floor(y),retry) { mutableStateOf(false) }
        for (i in first..last) for (j in top..bottom) key(i,j,z,retry) {
            val url = "https://tile.openstreetmap.org/$z/${Math.floorMod(i,n)}/$j.png"
            val request = remember(url) {
                ImageRequest.Builder(context).data(url)
                    .addHeader("User-Agent","SeaCart-PAM/1.1 (+https://github.com/Miranti20/0278_SeaCart)")
                    .diskCachePolicy(CachePolicy.ENABLED).size(256,256).build()
            }
            val offset = IntOffset((w/2+(i-x)*side).roundToInt(),(h/2+(j-y)*side).roundToInt())
            val center = i == floor(x).toInt() && j == floor(y).toInt()
            AsyncImage(request,null,Modifier.absoluteOffset { offset }.wrapContentSize(Alignment.TopStart,unbounded = true)
                .requiredSize(with(density) { (side.roundToInt()+1).toDp() }),contentScale = ContentScale.FillBounds,
                onError = { if (center) failed = true },onSuccess = { if (center) failed = false })
        }
        Icon(Icons.Filled.LocationOn,"Pin tujuan",Modifier.align(Alignment.Center).offset(y=(-20).dp).size(46.dp),tint = Color(0xFFCE3232))
        if (failed) Surface(Modifier.align(Alignment.TopCenter).padding(10.dp),shape = curve) {
            TextButton({ retry++ }) { Text("Peta gagal dimuat • Coba lagi") }
        }
        Surface(Modifier.align(Alignment.BottomEnd).clickable {
            runCatching { links.openUri("https://www.openstreetmap.org/copyright") }
        }) { Text("© OpenStreetMap contributors",Modifier.padding(4.dp),style = MaterialTheme.typography.labelSmall) }
    }
}
