package com.example.seacart.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.seacart.data.*
import com.example.seacart.ui.*
import com.example.seacart.ui.navigation.Page
import com.example.seacart.util.*
import com.example.seacart.viewmodel.UiState

@Composable fun Administration(user: User, open: (Page) -> Unit, logout: () -> Unit) {
    LazyColumn(verticalArrangement = gaps) {
        item { Banner(user.name,"Super Admin") }
        item {
            Panel {
                Hint(user.email)
                listOf(Page.Stores,Page.Categories,Page.Zones,Page.Audit).forEach { p -> Alt(p.label) { open(p) } }
            }
        }
        item { Alt("Keluar",action = logout) }
    }
}

@Composable fun Stores(s: UiState, filter: (Filters) -> Unit, submit: (Change) -> Unit) {
    var selected by remember { mutableStateOf<Store?>(null) }
    var next by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    LazyColumn(verticalArrangement = gaps) {
        item { SearchBox(s.filters["q"].orEmpty(),"Cari toko") { filter(mapOf("q" to it)) } }
        if (s.stores.isEmpty()) item { EmptyState("Toko tidak ditemukan.") }
        items(s.stores,key = { it.id }) { store ->
            Panel {
                Title(store.name)
                Text(store.owner + " • " + store.email)
                Hint("${store.latitude}, ${store.longitude}")
                StatusBadge(store.status,store.status != "Aktif")
                store.reason?.let { Hint(it) }
                fun choose(status: String) { selected = store; next = status; reason = "" }
                if (store.status == "Aktif") Alt("Tangguhkan") { choose("Ditangguhkan") }
                else MainButton("Setujui dan aktifkan") { choose("Aktif") }
                if (store.status == "Menunggu Verifikasi") Alt("Tolak") { choose("Ditolak") }
            }
        }
    }
    selected?.let { store ->
        FormDialog("${store.name} • $next","Simpan",InputRules.text(reason,500) == null,{selected = null},{
            submit(Change(Action.ReviewStore,store.id,mapOf("reason" to reason,"status" to next)))
        }) { Field("Alasan keputusan",reason,multiline = true, error = InputRules.text(reason,500)) { reason = it } }
    }
}

@Composable fun MasterList(zones: Boolean, s: UiState, filter: (Filters) -> Unit, submit: (Change) -> Unit) {
    var id by remember { mutableStateOf<Int?>(null) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var cod by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(true) }
    val label = if (zones) "zona" else "kategori"
    LazyColumn(verticalArrangement = gaps) {
        item { SearchBox(s.filters["q"].orEmpty(),if (zones) "Kota atau kecamatan" else "Nama atau deskripsi kategori") { filter(mapOf("q" to it)) } }
        item { MainButton("Tambah $label") { id = 0; name = ""; description = ""; district = ""; active = true; cod = false } }
        if (s.zones.isEmpty() && s.categories.isEmpty()) item { EmptyState("Data belum tersedia.") }
        items(s.zones,key = { it.id }) { z ->
            Panel {
                Title("${z.district}, ${z.city}")
                StatusBadge(if (z.active == 0) "Nonaktif" else if (z.cod == 1) "Aktif • COD dan transfer" else "Aktif • Transfer",z.active == 0)
                Alt("Ubah zona") { id = z.id; name = z.city; district = z.district; cod = z.cod == 1; active = z.active == 1 }
                Confirm("Hapus zona","Hapus zona ${z.district}?") { submit(Change(Action.ZoneDelete,z.id)) }
            }
        }
        items(s.categories,key = { it.id }) { c ->
            Panel {
                Title(c.name)
                if (c.description.isNotBlank()) Hint(c.description)
                Alt("Ubah kategori") { id = c.id; name = c.name; description = c.description }
                Confirm("Hapus kategori","Hapus kategori ${c.name}?") { submit(Change(Action.CategoryDelete,c.id)) }
            }
        }
    }
    id?.let { key ->
        val nameError = InputRules.text(name,if (zones) 80 else 90)
        val detailsError = if (zones) InputRules.text(district,80) else InputRules.text(description,500)
        FormDialog(if (key == 0) "Tambah $label" else "Ubah $label","Simpan",
            nameError == null && detailsError == null,{ id = null },{
                if (zones) submit(Change(Action.ZoneSave,key,mapOf("city" to name,"district" to district,"active" to active,"cod" to cod)))
                else submit(Change(Action.CategorySave,key,mapOf("name" to name,"description" to description)))
            }) {
            Field(if (zones) "Kota atau kabupaten" else "Nama kategori",name, error = nameError) { name = it }
            if (zones) {
                Field("Kecamatan",district, error = detailsError) { district = it }
                Check("Zona aktif",active) { active = it }
                Check("Izinkan COD",cod) { cod = it }
            } else Field("Deskripsi kategori",description,multiline = true,error = detailsError) { description = it }
        }
    }
}

@Composable fun Audit(s: UiState, page: (Int) -> Unit) {
    LazyColumn(verticalArrangement = gaps) {
        if (s.log.isEmpty()) item { EmptyState("Belum ada aktivitas.") }
        items(s.log) { event ->
            Panel {
                Title(event.action)
                Text(listOfNotNull(event.actor,event.number,event.target).joinToString(" • "))
                event.reason?.let { Text(it) }
                Hint(formatWaktuWib(event.created_at))
            }
        }
        item { PageTurn(s,page) }
    }
}
