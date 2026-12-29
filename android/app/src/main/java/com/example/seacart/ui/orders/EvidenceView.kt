package com.example.seacart.ui.orders

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.example.seacart.data.Evidence
import com.example.seacart.ui.*
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun renderPdf(directory: File, bytes: ByteArray, index: Int): Pair<Bitmap,Int> {
    val file = File.createTempFile("bukti", ".pdf", directory)
    try {
        file.writeBytes(bytes)
        val fd = ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY)
        file.delete()
        fd.use {
            PdfRenderer(fd).use { pdf ->
                pdf.openPage(index).use { page ->
                    val factor = 1800f / maxOf(page.width,page.height)
                    val image = Bitmap.createBitmap((page.width*factor).toInt().coerceAtLeast(1),
                        (page.height*factor).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888)
                    image.eraseColor(Color.WHITE)
                    page.render(image,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return image to pdf.pageCount
                }
            }
        }
    } finally {
        file.delete()
    }
}

private fun decode(bytes: ByteArray): Bitmap {
    val options = BitmapFactory.Options().also { it.inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
    options.inJustDecodeBounds = false
    while (maxOf(options.outWidth,options.outHeight)/options.inSampleSize.coerceAtLeast(1) > 2048) {
        options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
    }
    return requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size,options))
}

@Composable fun EvidenceView(evidence: Evidence) {
    val directory = LocalContext.current.cacheDir
    var index by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<Pair<Bitmap,Int>?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(evidence,index) {
        failed = false
        result = withContext(Dispatchers.IO) {
            runCatching {
                if (evidence.mime.startsWith("application/pdf")) renderPdf(directory,evidence.content,index)
                else decode(evidence.content) to 1
            }.getOrNull()
        }
        failed = result == null
    }
    val rendered = result
    when {
        failed -> Text("Berkas rusak, terenkripsi, atau tidak dapat ditampilkan.")
        rendered == null -> LoadingState()
        else -> Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement = gaps) {
            Image(rendered.first.asImageBitmap(),"Bukti halaman ${index+1}",Modifier.fillMaxWidth()
                .aspectRatio(rendered.first.width.toFloat()/rendered.first.height))
            if (rendered.second > 1) {
                Hint("Halaman ${index+1} dari ${rendered.second}")
                Alt("Sebelumnya",index > 0) { index-- }
                Alt("Berikutnya",index + 1 < rendered.second) { index++ }
            }
        }
    }
}
