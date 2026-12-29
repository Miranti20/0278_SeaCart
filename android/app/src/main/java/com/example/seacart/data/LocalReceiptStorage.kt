package com.example.seacart.data

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.seacart.util.formatRupiah
import com.example.seacart.util.formatWaktuWib
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class LocalReceiptStorage(private val context: Context, private val sessions: SessionManager) {
    private fun directory(owner: Int): File {
        val user = sessions.current.value?.user
        require(user?.id == owner && user.role == "Pembeli") { "Akses nota ditolak." }
        return File(context.filesDir, "receipts/$owner").apply { mkdirs() }
    }

    fun list(owner: Int) = directory(owner).listFiles().orEmpty()
        .filter { it.extension == "pdf" && it.name.startsWith("nota_SC-") }
        .sortedByDescending { it.lastModified() }
        .map { it.nameWithoutExtension.removePrefix("nota_") }

    private fun file(owner: Int, number: String): File {
        require(number.matches(Regex("SC-[0-9A-F]{16}"))) { "Nomor nota tidak valid." }
        return File(directory(owner), "nota_$number.pdf")
    }

    fun uri(owner: Int, number: String) = FileProvider.getUriForFile(
        context, context.packageName + ".receipts", file(owner, number)
    )

    fun generate(order: Order) {
        require(order.status == "Selesai" && order.items != null) { "Pesanan belum selesai." }
        val output = file(order.buyer_id, order.number)
        val temp = File.createTempFile("nota", ".tmp", output.parentFile)
        try {
            val document = PdfDocument()
            try {
                val ink = Paint(Paint.ANTI_ALIAS_FLAG)
                var index = 0
                var y = 0f
                fun newPage(): PdfDocument.Page {
                    index++
                    val info = PdfDocument.PageInfo.Builder(595, 842, index).create()
                    val page = document.startPage(info)
                    ink.color = Color.rgb(5, 48, 78)
                    page.canvas.drawRect(0f, 0f, 595f, 98f, ink)
                    ink.color = Color.WHITE
                    ink.textSize = 24f
                    ink.isFakeBoldText = true
                    page.canvas.drawText("SeaCart", 38f, 46f, ink)
                    ink.textSize = 12f
                    page.canvas.drawText("Nota pembelian   /   ${order.number}", 38f, 74f, ink)
                    page.canvas.drawText("Hal. $index", 504f, 48f, ink)
                    ink.color = Color.rgb(24, 48, 63)
                    ink.isFakeBoldText = false
                    y = 132f
                    return page
                }
                var page = newPage()
                fun line(label: String, value: String = "", strong: Boolean = false) {
                    ink.isFakeBoldText = strong
                    var remaining = label
                    do {
                        if (y > 792f) {
                            document.finishPage(page)
                            page = newPage()
                        }
                        val count = ink.breakText(remaining, true, if (value.isBlank()) 510f else 355f, null)
                        page.canvas.drawText(remaining.take(count), 38f, y, ink)
                        remaining = remaining.drop(count).trimStart()
                        if (remaining.isBlank()) page.canvas.drawText(value, 555f - ink.measureText(value), y, ink)
                        y += 21f
                    } while (remaining.isNotEmpty())
                }
                line(order.store_name, strong = true)
                line(formatWaktuWib(order.created_at), order.method + " • " + order.payment_status)
                order.address?.let {
                    line("Penerima   ${it.recipient}")
                    line(it.full)
                }
                y += 12f
                line("Rincian pesanan", "Jumlah", true)
                order.items.forEach {
                    line("${it.name} • ${it.freshness} • ${it.grams} g")
                    line("${it.quantity} paket × ${formatRupiah(it.price)}", formatRupiah(it.price * it.quantity))
                }
                y += 12f
                line("Subtotal", formatRupiah(order.subtotal))
                line("Ongkir • ${order.distance_meters} m", formatRupiah(order.shipping))
                line("Total dibayar", formatRupiah(order.total), true)
                line("Transaksi simulasi SeaCart")
                document.finishPage(page)
                temp.outputStream().use { document.writeTo(it) }
            } finally {
                document.close()
            }
            directory(order.buyer_id)
            Files.move(temp.toPath(), output.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } finally {
            temp.delete()
        }
    }
}
