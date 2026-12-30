package com.example.seacart.ui.buyer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.text.input.KeyboardType
import com.example.seacart.data.*
import com.example.seacart.ui.*
import com.example.seacart.viewmodel.UiState

@Composable fun AddressList(state: UiState, filter: (Filters) -> Unit, submit: (Change) -> Unit) {
    var edit by remember { mutableStateOf<Address?>(null) }
    var show by remember { mutableStateOf(false) }
    LazyColumn(verticalArrangement = gaps) {
        item { SearchBox(state.filters["q"].orEmpty(),"Label atau kecamatan") { filter(mapOf("q" to it)) } }
        item { MainButton("Tambah alamat") { edit = null; show = true } }
        if (state.addresses.isEmpty()) item { EmptyState("Belum ada alamat yang sesuai.") }
        items(state.addresses,key = { it.id }) { a ->
            Panel {
                Title(a.label)
                if (a.is_primary == 1) StatusBadge("Alamat Utama")
                Text("${a.recipient} • ${a.phone}")
                Text(a.full)
                Hint("${a.latitude}, ${a.longitude}")
                if (a.is_primary == 0) Alt("Jadikan alamat utama") { submit(Change(Action.Primary,a.id)) }
                Alt("Ubah alamat") { edit = a; show = true }
                Confirm("Hapus alamat","Hapus ${a.label} dari daftar alamat?") { submit(Change(Action.AddressDelete,a.id)) }
            }
        }
    }
    if (show) AddressForm(edit,{show = false},submit)
}

@Composable private fun AddressForm(a: Address?, close: () -> Unit, submit: (Change) -> Unit, openMap: Boolean = false) {
    var label by remember { mutableStateOf(a?.label.orEmpty()) }
    var name by remember { mutableStateOf(a?.recipient.orEmpty()) }
    var phone by remember { mutableStateOf(a?.phone.orEmpty()) }
    var city by remember { mutableStateOf(a?.city.orEmpty()) }
    var district by remember { mutableStateOf(a?.district.orEmpty()) }
    var street by remember { mutableStateOf(a?.street.orEmpty()) }
    var lat by remember { mutableStateOf(a?.latitude?.toString().orEmpty()) }
    var lon by remember { mutableStateOf(a?.longitude?.toString().orEmpty()) }
    var primary by remember { mutableStateOf(a?.is_primary == 1) }
    val valid = listOf(InputRules.text(label,70),InputRules.text(name,100),InputRules.text(city,80),
        InputRules.text(district,80),InputRules.text(street,350),InputRules.phone(phone)).all { it == null } && validPoint(lat,lon)
    FormDialog(if (a == null) "Tambah alamat" else "Ubah alamat","Simpan",valid,close,{
        submit(Change(Action.AddressSave,a?.id ?: 0,mapOf("label" to label,"recipient" to name,
            "phone" to phone,"city" to city,"district" to district,"street" to street,
            "latitude" to lat,"longitude" to lon,"is_primary" to primary)))
    }) {
        PointPicker(lat,lon,openMap) { x,y -> lat = x; lon = y }
        Hint("Pastikan jalan, kecamatan, dan kota sesuai pin. Perubahan alamat tersimpan berlaku untuk pesanan berikutnya.")
        Field("Label alamat",label, error = InputRules.text(label,70)) { label = it }
        Field("Nama penerima",name) { name = it }
        Field("Telepon (8–15 digit)",phone,KeyboardType.Phone, error = InputRules.phone(phone)) { phone = it }
        Field("Kota atau kabupaten",city, error = InputRules.text(city,80)) { city = it }
        Field("Kecamatan",district, error = InputRules.text(district,80)) { district = it }
        Field("Alamat lengkap",street,multiline = true, error = InputRules.text(street,350)) { street = it }
        Check("Alamat Utama",primary) { primary = it }
    }
}

@Composable fun Checkout(
    state: UiState, select: (Int) -> Unit, addresses: () -> Unit, retry: () -> Unit,
    purchase: (String) -> Unit, acknowledge: () -> Unit, submit: (Change) -> Unit
) {
    var editing by remember { mutableStateOf<Address?>(null) }
    editing?.let { AddressForm(it,{ editing = null },submit,openMap = true) }
    val quote = state.quote
    var method by remember(quote?.quote_token) { mutableStateOf(if (quote?.zone?.cod == 1) "COD" else "Transfer") }
    if (state.uncertain) {
        Panel {
            Title("Konfirmasi checkout belum diterima")
            Text("Koneksi terputus. Periksa kembali dengan rincian yang sama agar pesanan tidak dibuat dua kali.")
            MainButton("Periksa pesanan kembali", !state.busy) { purchase(method) }
        }
        return
    }
    LazyColumn(verticalArrangement = gaps) {
        item { Title("Alamat pengantaran") }
        if (state.selected == null) item { Hint("Pilih atau tambahkan alamat untuk menghitung ongkir.") }
        items(state.addresses,key = { it.id }) { a ->
            Panel {
                Title(a.label + if (a.is_primary == 1) " • Utama" else "")
                Text(a.recipient + " • " + a.phone)
                Hint(a.full)
                if (state.selected == a.id) {
                    StatusBadge("Dipilih")
                    Alt("Ubah titik di peta",!state.busy) { editing = a }
                } else Alt("Kirim ke sini") { select(a.id) }
            }
        }
        item { Alt("Kelola alamat",action = addresses) }
        state.routeError?.let { item { ErrorState(it,retry) } }
        if (quote != null) item {
            Panel {
                Title(quote.items.first().store_name)
                quote.items.forEach { Money("${it.name} × ${it.quantity}",it.price * it.quantity) }
                HorizontalDivider()
                Money("Subtotal",quote.subtotal)
                Hint("${quote.route_source} • ${com.example.seacart.util.distance(quote.distance_meters)}")
                Money("Ongkir",quote.shipping)
                Money("Total",quote.total,true)
                Title("Metode pembayaran")
                ChoiceRow(if (quote.zone.cod == 1) listOf("COD","Transfer") else listOf("Transfer"),method) { method = it }
                Hint(if (method == "COD") "Bayar saat pesanan diserahkan." else "Transfer simulasi setelah penjual menerima pesanan.")
            }
        }
        item { MainButton("Buat Pesanan",quote != null && !state.priceChanged && !state.busy) { purchase(method) } }
    }
    if (state.priceChanged && quote != null) {
        AlertDialog(onDismissRequest = addresses, title = { Text("Tinjau total terbaru") },
            text = { Text("Rincian pesanan berubah. Total sekarang ${com.example.seacart.util.formatRupiah(quote.total)} termasuk ongkir. Periksa kembali sebelum memesan.") },
            confirmButton = { TextButton(acknowledge) { Text("Setuju dan tinjau") } },
            dismissButton = { TextButton(addresses) { Text("Ganti alamat") } })
    }
}
