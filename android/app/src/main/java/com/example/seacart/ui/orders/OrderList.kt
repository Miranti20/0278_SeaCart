package com.example.seacart.ui.orders

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.seacart.data.*
import com.example.seacart.ui.*
import com.example.seacart.util.*
import com.example.seacart.viewmodel.UiState

private val statuses = listOf("Menunggu Konfirmasi","Menunggu Pembayaran","Diproses","Dikirim","Sudah Diantar","Selesai","Dibatalkan")

@Composable private fun OrderCard(o: Order, open: (Int) -> Unit) {
    Panel {
        Hint(o.number + " • " + formatWaktuWib(o.created_at))
        Title(o.store_name)
        StatusBadge(o.status,o.status == "Dibatalkan")
        Text(o.method + " • " + o.payment_status)
        Money("Total",o.total)
        if (o.action == null) Alt("Lihat detail") { open(o.id) }
        else MainButton(o.action) { open(o.id) }
    }
}

@Composable fun Dashboard(s: UiState, open: (Int) -> Unit, all: () -> Unit) {
    LazyColumn(verticalArrangement = gaps) {
        item { Banner("${s.counts.sumOf { it.count }} pesanan","Ringkasan seluruh toko") }
        item {
            Panel {
                statuses.forEach { status ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(status)
                        Title((s.counts.find { it.status == status }?.count ?: 0).toString())
                    }
                }
                Alt("Semua transaksi",action = all)
            }
        }
        item { Title("Perlu Tindakan") }
        if (s.orders.isEmpty()) item { EmptyState("Semua tindakan sudah ditangani.") }
        items(s.orders,key = { it.id }) { OrderCard(it,open) }
    }
}

@Composable fun OrderList(s: UiState, admin: Boolean, open: (Int) -> Unit, filter: (Filters) -> Unit, page: (Int) -> Unit) {
    val filters = s.filters
    var show by remember { mutableStateOf(false) }
    var date by remember { mutableStateOf(filters["date"].orEmpty()) }
    var shop by remember { mutableStateOf(filters["store"].orEmpty()) }
    var method by remember { mutableStateOf(filters["method"] ?: "Semua") }
    var status by remember { mutableStateOf(filters["status"] ?: "Semua") }
    LazyColumn(verticalArrangement = gaps) {
        item {
            ChoiceRow(listOf("Semua","Perlu Tindakan"), if (filters["action"] == "1") "Perlu Tindakan" else "Semua") {
                filter(filters + ("action" to if (it == "Semua") "" else "1"))
            }
            if (admin) {
                Alt(if (show) "Tutup filter" else "Filter transaksi") { show = !show }
                if (show) Panel {
                    Field("Tanggal WIB (YYYY-MM-DD)",date, error = InputRules.date(date)) { date = it }
                    Field("Nama toko",shop, error = InputRules.text(shop,120,true)) { shop = it }
                    Hint("Metode bayar")
                    ChoiceRow(listOf("Semua","COD","Transfer"),method) { method = it }
                    Hint("Status pesanan")
                    ChoiceRow(listOf("Semua") + statuses,status) { status = it }
                    MainButton("Terapkan",InputRules.date(date) == null && InputRules.text(shop,120,true) == null) {
                        filter(filters + mapOf("date" to date,"store" to shop,"method" to method.removePrefix("Semua"),
                            "status" to status.removePrefix("Semua")))
                    }
                    Alt("Atur ulang") { filter(emptyMap()) }
                }
            }
        }
        if (s.orders.isEmpty()) item { EmptyState("Tidak ada pesanan yang sesuai.") }
        items(s.orders,key = { it.id }) { OrderCard(it,open) }
        item { PageTurn(s,page) }
    }
}
