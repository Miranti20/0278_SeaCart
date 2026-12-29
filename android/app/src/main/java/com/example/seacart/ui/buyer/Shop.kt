package com.example.seacart.ui.buyer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.seacart.data.*
import com.example.seacart.ui.*
import com.example.seacart.ui.seller.StockControls
import com.example.seacart.util.*
import com.example.seacart.viewmodel.UiState

@Composable fun Catalog(
    state: UiState, user: User, filter: (Filters) -> Unit, page: (Int) -> Unit,
    open: (Int) -> Unit, submit: (Change) -> Unit
) {
    val own = user.role == "Penjual"
    val active = user.status == "Aktif"
    val filters = state.filters
    val categories = state.categories.associate { it.name to it.id.toString() }
    fun update(key: String, value: String) = filter(filters + (key to value))
    LazyColumn(verticalArrangement = gaps) {
        item {
            Banner(if (own) user.store_name.orEmpty() else "Pasar seafood",
                if (own) "Produk dan stok per paket" else "Pilih hasil laut untuk hidanganmu")
        }
        if (own && !active) item { Panel { StatusBadge(user.status,true); Hint(user.reason ?: "Menunggu persetujuan super admin.") } }
        if (own && active) item { MainButton("Tambah produk") { open(0) } }
        item {
            SearchBox(filters["q"].orEmpty(),"Nama produk atau kategori") { update("q",it) }
            ChoiceRow(listOf("Semua kategori") + categories.keys,
                categories.entries.find { it.value == filters["category"] }?.key ?: "Semua kategori") {
                update("category",categories[it].orEmpty())
            }
            if (own) ChoiceRow(listOf("Semua","Stok Menipis"), if (filters["low"] == "1") "Stok Menipis" else "Semua") {
                update("low",if (it == "Semua") "" else "1")
            } else ChoiceRow(listOf("Semua","Hidup","Segar","Beku"),filters["freshness"] ?: "Semua") {
                update("freshness",if (it == "Semua") "" else it)
            }
        }
        if (state.products.isEmpty()) item { EmptyState("Belum ada produk yang sesuai.") }
        items(state.products, key = { it.id }) { p ->
            Panel {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Photo(p,Modifier.size(100.dp))
                    Column(Modifier.weight(1f),verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Hint(if (own) p.category.orEmpty() else p.store_name)
                        Title(p.name)
                        Hint("${p.freshness} • ${p.grams} g per paket")
                        Text(formatRupiah(p.price),style = MaterialTheme.typography.titleLarge,color = MaterialTheme.colorScheme.secondary)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically,horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatusBadge(if (p.active == 0) "Diarsipkan" else stockLabel(p.stock),p.stock <= 3)
                    Hint("${p.stock} paket")
                }
                if (own && active) StockControls(p, { open(p.id) },submit)
                if (!own) Alt("Lihat produk") { open(p.id) }
            }
        }
        item { PageTurn(state,page) }
    }
}

@Composable private fun Quantity(value: Int, max: Int, change: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically,horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilledTonalIconButton({ change(value - 1) },enabled = value > 1) { Text("−") }
        Text("$value paket")
        FilledTonalIconButton({ change(value + 1) },enabled = value < max) { Text("+") }
    }
}

@Composable fun ProductDetail(p: Product, submit: (Change) -> Unit, cart: () -> Unit) {
    var count by remember(p.id,p.stock) { mutableIntStateOf(1) }
    LazyColumn(verticalArrangement = gaps) {
        item { Photo(p,Modifier.fillMaxWidth().height(236.dp)) }
        item {
            Panel {
                Hint(p.store_name + " • " + p.category.orEmpty())
                Text(p.name,style = MaterialTheme.typography.headlineMedium)
                Title(formatRupiah(p.price))
                StatusBadge(stockLabel(p.stock),p.stock <= 3)
                Text(listOf(p.freshness,"${p.grams} g",p.grade).filter { it.isNotBlank() }.joinToString(" • "))
                Text(p.description.orEmpty())
                Hint("Stok tersedia ${p.stock} paket")
                if (p.available) Quantity(count,p.stock) { count = it }
                MainButton("Tambah ke Keranjang",p.available) {
                    submit(Change(Action.CartAdd,p.id,mapOf("quantity" to count)))
                }
                Alt("Buka keranjang",action = cart)
            }
        }
    }
}

@Composable fun Cart(state: UiState, submit: (Change) -> Unit, checkout: (Int) -> Unit) {
    var search by remember { mutableStateOf("") }
    val groups = state.products.groupBy { it.store_id }.filterValues { items -> items.any { it.name.contains(search,true) } }
    LazyColumn(verticalArrangement = gaps) {
        item { SearchBox(search,"Cari di keranjang") { search = it } }
        if (groups.isEmpty()) item { EmptyState(if (search.isBlank()) "Keranjangmu masih kosong." else "Produk tidak ditemukan.") }
        groups.forEach { (id,products) ->
            item { Title(products.first().store_name) }
            items(products.filter { it.name.contains(search,true) },key = { it.id }) { p ->
                Panel {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Photo(p,Modifier.size(72.dp))
                        Column(Modifier.weight(1f)) {
                            Title(p.name)
                            Hint("${p.grams} g • ${p.freshness} • Stok ${p.stock}")
                            Title(formatRupiah(p.price * p.quantity))
                        }
                    }
                    if (!p.available) StatusBadge("Tidak tersedia • Periksa jumlah atau hapus",true)
                    if (p.active == 1 && p.store_status == "Aktif" && p.stock > 0) {
                        if (p.quantity > p.stock) Alt("Sesuaikan ke ${p.stock} paket") {
                            submit(Change(Action.CartChange,p.id,mapOf("quantity" to p.stock)))
                        } else Quantity(p.quantity,p.stock) {
                            submit(Change(Action.CartChange,p.id,mapOf("quantity" to it)))
                        }
                    }
                    TextButton({submit(Change(Action.CartDelete,p.id))}) { Text("Hapus dari keranjang") }
                }
            }
            item {
                Panel {
                    Money("Subtotal toko",products.sumOf { it.price*it.quantity },true)
                    Hint("Seluruh ${products.size} produk di toko ini akan diproses.")
                    MainButton("Checkout Toko Ini",products.all { it.available }) { checkout(id) }
                }
            }
        }
    }
}
