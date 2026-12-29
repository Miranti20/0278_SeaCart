package com.example.seacart.util

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val indonesia = Locale.forLanguageTag("id-ID")
private val wib = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm 'WIB'", indonesia)
    .withZone(ZoneId.of("Asia/Jakarta"))
fun formatRupiah(amount: Long) = "Rp" + NumberFormat.getIntegerInstance(indonesia).format(amount)
fun formatRupiah(amount: Double) = formatRupiah(amount.toLong())
fun formatWaktuWib(utc: String) = wib.format(Instant.parse(utc))
fun distance(meters: Int) = NumberFormat.getIntegerInstance(indonesia).format(meters) + " m"
fun stockLabel(stock: Int) = when (stock) {
    0 -> "Stok Habis"
    in 1..3 -> "Stok Menipis"
    else -> "Tersedia"
}
