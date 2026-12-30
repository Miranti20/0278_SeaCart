package com.example.seacart.ui.seller

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.seacart.data.*
import com.example.seacart.ui.*
import com.example.seacart.util.*
import com.example.seacart.viewmodel.UiState

@Composable fun StockControls(p: Product, edit: () -> Unit, submit: (Change) -> Unit) {
    var dialog by remember { mutableStateOf(false) }
    var stock by remember(p.stock) { mutableStateOf(p.stock.toString()) }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f)) { Alt("Ubah stok") { dialog = true } }
        Box(Modifier.weight(1f)) { Alt("Ubah produk",action = edit) }
    }
    if (dialog) FormDialog("Stok ${p.name}","Simpan",InputRules.amount(stock,0,1000000) == null,
        {dialog = false},{
            submit(Change(Action.Stock,p.id,mapOf("stock" to stock,"previous_stock" to p.stock)))
        }) { Field("Paket tersedia",stock,KeyboardType.Number, error = InputRules.amount(stock,0,1000000)) { stock = it } }
    val title = if (p.active == 1) "Arsipkan" else "Aktifkan kembali"
    Confirm(title,"$title ${p.name}?") { submit(Change(Action.ToggleProduct,p.id,mapOf("active" to (p.active == 0)))) }
    if (p.ordered == 0) Confirm("Hapus produk","Hapus ${p.name} secara permanen?") { submit(Change(Action.ProductDelete,p.id)) }
}

@Composable fun ProductForm(s: UiState, submit: (Change) -> Unit) {
    val p = s.product
    var name by remember { mutableStateOf(p?.name.orEmpty()) }
    var grade by remember { mutableStateOf(p?.grade.orEmpty()) }
    var grams by remember { mutableStateOf(p?.grams?.toString().orEmpty()) }
    var price by remember { mutableStateOf(p?.price?.toString().orEmpty()) }
    var stock by remember { mutableStateOf(p?.stock?.toString().orEmpty()) }
    var description by remember { mutableStateOf(p?.description.orEmpty()) }
    var category by remember { mutableStateOf(p?.category_id ?: s.categories.firstOrNull()?.id) }
    var freshness by remember { mutableStateOf(p?.freshness ?: "Segar") }
    var uri by remember { mutableStateOf<Uri?>(null) }
    val valid = category != null && (p != null || uri != null) &&
        listOf(InputRules.text(name,120),InputRules.text(description,2000),InputRules.text(grade,60,true),
            InputRules.amount(grams,1,1000000),InputRules.amount(price,1,100000000),
            InputRules.amount(stock,0,1000000)).all { it == null }
    LazyColumn(verticalArrangement = gaps) {
        item {
            Panel {
                Title(if (p == null) "Produk baru" else "Ubah produk")
                if (p != null && uri == null) Photo(p,Modifier.fillMaxWidth().height(140.dp))
                Picker(uri,true) { uri = it }
                if (p == null && uri == null) Hint("Tambahkan foto JPG atau PNG hingga 5 MB.")
                Field("Nama produk",name, error = InputRules.text(name,120)) { name = it }
                Hint("Kategori")
                if (s.categories.isEmpty()) Hint("Minta super admin menambahkan kategori lebih dulu.")
                ChoiceRow(s.categories.map { it.name },s.categories.find { it.id == category }?.name.orEmpty()) { label ->
                    category = s.categories.first { it.name == label }.id
                }
                Field("Ukuran atau grade (opsional)",grade, error = InputRules.text(grade,60,true)) { grade = it }
                ChoiceRow(listOf("Hidup","Segar","Beku"),freshness) { freshness = it }
                Field("Berat per paket (gram)",grams,KeyboardType.Number, error = InputRules.amount(grams,1,1000000)) { grams = it }
                Field("Harga per paket (Rp)",price,KeyboardType.Number, error = InputRules.amount(price,1,100000000)) { price = it }
                Field("Stok paket",stock,KeyboardType.Number, error = InputRules.amount(stock,0,1000000)) { stock = it }
                Field("Deskripsi",description,multiline = true, error = InputRules.text(description,2000)) { description = it }
                MainButton("Simpan produk",valid) {
                    submit(Change(Action.ProductSave,p?.id ?: 0,mapOf(
                        "name" to name, "grade" to grade, "category_id" to requireNotNull(category),
                        "grams" to grams,"freshness" to freshness,"stock" to stock,"price" to price,
                        "active" to (p?.active ?: 1),"previous_stock" to (p?.stock ?: 0),"description" to description
                    ),uri))
                }
            }
        }
    }
}

@Composable fun StoreProfile(user: User, submit: (Change) -> Unit, payouts: () -> Unit, logout: () -> Unit) {
    var lat by remember(user.latitude) { mutableStateOf(user.latitude?.toString().orEmpty()) }
    var lon by remember(user.longitude) { mutableStateOf(user.longitude?.toString().orEmpty()) }
    var name by remember(user.store_name) { mutableStateOf(user.store_name.orEmpty()) }
    LazyColumn(verticalArrangement = gaps) {
        item {
            Panel {
                Title(user.name)
                Hint(user.email)
                StatusBadge(user.status,user.status != "Aktif")
                user.reason?.let { Text(it) }
                Alt("Riwayat pencairan",action = payouts)
            }
        }
        item {
            Panel {
                Field("Nama toko",name, error = InputRules.text(name,120)) { name = it }
                PointPicker(lat,lon) { a,b -> lat = a; lon = b }
                MainButton("Simpan profil toko",InputRules.text(name,120) == null && validPoint(lat,lon)) {
                    submit(Change(Action.StoreSave,fields = mapOf("name" to name,"latitude" to lat,"longitude" to lon)))
                }
            }
        }
        item { Alt("Keluar",action = logout) }
    }
}

@Composable fun Payouts(s: UiState, page: (Int) -> Unit) {
    LazyColumn(verticalArrangement = gaps) {
        if (s.payouts.isEmpty()) item { EmptyState("Belum ada pencairan simulasi.") }
        items(s.payouts) {
            Panel {
                Money(it.number,it.amount)
                Text(it.reference)
                Hint(formatWaktuWib(it.settled_at))
            }
        }
        item { PageTurn(s,page) }
    }
}
