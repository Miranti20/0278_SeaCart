package com.example.seacart.ui.orders

import android.net.Uri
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
import java.time.Instant
import kotlinx.coroutines.delay

@Composable private fun Deadline(utc: String, refresh: () -> Unit) {
    val end = Instant.parse(utc).epochSecond
    var seconds by remember(utc) { mutableLongStateOf((end - Instant.now().epochSecond).coerceAtLeast(0)) }
    LaunchedEffect(utc) {
        while (seconds > 0) {
            delay(1000)
            seconds = (end - Instant.now().epochSecond).coerceAtLeast(0)
            if (seconds == 0L) refresh()
        }
    }
    Hint("Batas ${formatWaktuWib(utc)}")
    StatusBadge("Sisa waktu %02d:%02d:%02d".format(seconds/3600,seconds/60%60,seconds%60),seconds < 600)
}

@Composable fun OrderDetail(s: UiState, user: User, submit: (Change) -> Unit, file: (Int) -> Unit, refresh: () -> Unit) {
    val o = s.order ?: return
    val buyer = user.role == "Pembeli"
    val seller = user.role == "Penjual"
    val admin = user.role == "Super Admin"
    var dialog by remember(o.id) { mutableStateOf<Action?>(null) }
    fun send(action: Action) = submit(Change(action,o.id))
    LazyColumn(verticalArrangement = gaps) {
        item {
            Panel {
                Hint(o.number + " • " + formatWaktuWib(o.created_at))
                Title(o.store_name)
                Text("Status pesanan")
                StatusBadge(o.status,o.status == "Dibatalkan")
                Text("Pembayaran • ${o.method}")
                StatusBadge(o.payment_status,o.payment_status == "Perlu Perbaikan")
                if (buyer && o.method == "Transfer") {
                    when {
                        o.status == "Menunggu Konfirmasi" -> {
                            Text("Tunggu penjual menerima pesanan", style = MaterialTheme.typography.titleSmall)
                            Hint("Belum perlu transfer. Tombol Unggah Bukti akan muncul setelah penjual menerima pesanan.")
                            Alt("Periksa status",!s.busy,refresh)
                        }
                        o.status == "Menunggu Pembayaran" && o.payment_status == "Dalam Verifikasi" ->
                            Hint("Bukti sudah diterima. Super admin sedang memeriksa transfer.")
                        o.status == "Menunggu Pembayaran" &&
                            o.payment_status in listOf("Menunggu Transfer","Perlu Perbaikan") -> {
                            o.rejection?.let { Text(it,color = MaterialTheme.colorScheme.error) }
                            Hint("Simulasi pembayaran • Jangan kirim uang sungguhan.")
                            Text("Bank SeaCart • " + o.destination.orEmpty() + " • " + formatRupiah(o.total))
                            MainButton(if (o.payment_status == "Perlu Perbaikan") "Unggah ulang bukti" else "Unggah Bukti", !s.busy) {
                                dialog = Action.Pay
                            }
                        }
                    }
                }
                if (o.complaint_id != null) StatusBadge("Aduan terbuka",true)
                o.settlement_ref?.let { Hint("Referensi penyelesaian • $it") }
                if (o.deadline != null && o.payment_status != "Dalam Verifikasi") Deadline(o.deadline,refresh)
            }
        }
        item {
            Panel {
                Title("Rincian pesanan")
                o.items.orEmpty().forEach {
                    Money("${it.name} × ${it.quantity}",it.price * it.quantity)
                    Hint("${it.freshness} • ${it.grams} g • ${formatRupiah(it.price)}/paket ${it.grade}")
                }
                HorizontalDivider()
                Money("Subtotal",o.subtotal)
                Money("Ongkir • ${distance(o.distance_meters)}",o.shipping)
                Hint(o.route_source)
                Money("Total",o.total,true)
                o.address?.let { a ->
                    Title("Tujuan")
                    Text("${a.recipient} • ${a.phone}")
                    Text(a.full)
                    Hint("${a.latitude}, ${a.longitude}")
                }
            }
        }
        if (o.proof_id != null || o.delivery_id != null || (!buyer && o.destination != null)) item {
            Panel {
                if (!buyer || o.payment_status == "Dalam Verifikasi") o.destination?.let { Title("Simulasi • Bank SeaCart"); Text("Rekening $it • a.n. SeaCart") }
                o.reference?.let { Text("Referensi transfer • $it") }
                if (!buyer) o.rejection?.let { Text(it,color = MaterialTheme.colorScheme.error) }
                o.proof_id?.let { Alt("Buka bukti transfer") { file(it) } }
                o.delivery_id?.let { Alt("Buka bukti serah terima") { file(it) } }
            }
        }
        items(o.complaints.orEmpty(),key = { it.id }) { c ->
            Panel {
                Title("Aduan ${c.actor}")
                Text(c.reason)
                if (c.notes.isNotBlank()) Hint(c.notes)
                c.attachment_id?.let { Alt("Buka lampiran aduan") { file(it) } }
                c.decision?.let { StatusBadge(it) }
                c.resolution?.let { Text(it) }
            }
        }
        item {
            Column(verticalArrangement = gaps) {
                if (buyer && o.status == "Menunggu Konfirmasi") {
                    Confirm("Batalkan Pesanan","Stok akan dikembalikan ke toko.") { send(Action.Cancel) }
                }
                if (seller && o.status == "Menunggu Konfirmasi") {
                    MainButton("Terima Pesanan") { send(Action.Accept) }
                    Alt("Tolak Pesanan") { dialog = Action.Reject }
                }
                if (admin && o.payment_status == "Dalam Verifikasi") {
                    Verification(o,s.mutations,submit) { dialog = Action.Verify }
                }
                if (o.complaint_id == null) {
                    if (seller && o.status == "Diproses") MainButton("Tandai Dikirim") { dialog = Action.Ship }
                    if (seller && o.status == "Dikirim") MainButton("Catat Serah Terima") { dialog = Action.Deliver }
                    if (buyer && o.status == "Sudah Diantar" && o.payment_status in listOf("Lunas COD","Terverifikasi")) {
                        Confirm("Konfirmasi Penerimaan","Semua barang sudah diterima dalam kondisi sesuai?") { send(Action.Finish) }
                    }
                    if (!admin && o.status in listOf("Diproses","Dikirim","Sudah Diantar")) {
                        Alt("Ajukan Aduan") { dialog = Action.Complaint }
                    }
                } else if (admin) MainButton("Tinjau Aduan") { dialog = Action.Resolve }
                if (admin && o.can_force == 1) MainButton("Selesaikan Pesanan (48 Jam)") { dialog = Action.Finish }
                if (admin && o.can_payout == 1) MainButton("Catat Pencairan Simulasi") { dialog = Action.Payout }
                if (admin && o.payment_status == "Pengembalian Diproses") MainButton("Catat pengembalian dana") { dialog = Action.Refund }
                if (buyer && o.status == "Selesai") {
                    MainButton("Pesan Lagi") { send(Action.Reorder) }
                    Alt("Unduh & Buka Nota PDF") { send(Action.Receipt) }
                }
            }
        }
        item {
            Panel {
                Title("Riwayat transaksi")
                o.history.orEmpty().forEach {
                    HorizontalDivider()
                    Hint(formatWaktuWib(it.created_at) + " • " + it.actor)
                    Text(it.action)
                    Hint("${it.order_status} • ${it.payment_status}")
                    it.reason?.let { reason -> Text(reason) }
                }
            }
        }
    }
    dialog?.let { action -> OrderForm(action,o,{dialog = null},submit) }
}

@Composable private fun Verification(o: Order, mutations: List<Mutation>, submit: (Change) -> Unit, reject: () -> Unit) {
    var selected by remember { mutableStateOf<Int?>(null) }
    Panel {
        Title("Mutasi uji")
        Hint("Cocokkan bukti, rekening tujuan, nominal, dan referensi transfer.")
        if (mutations.none { it.reference == o.reference && it.amount == o.total && it.destination == o.destination && it.order_id == null }) {
            Text("Belum ada mutasi uji yang cocok dan belum dipakai.",color = MaterialTheme.colorScheme.error)
            Hint("Periksa nomor referensi dan nominal. Minta pembeli mengunggah ulang jika datanya salah.")
        }
        mutations.forEach { m ->
            val match = m.reference == o.reference && m.amount == o.total && m.destination == o.destination && m.order_id == null
            Text("${m.reference} • ${m.destination} • ${formatRupiah(m.amount)}")
            if (m.order_id != null) Hint("Sudah digunakan")
            if (match) Check("Mutasi sesuai bukti",selected == m.id) { selected = if (it) m.id else null }
        }
        MainButton("Setujui transfer",selected != null) {
            submit(Change(Action.Verify,o.id,mapOf("approve" to true,"mutation_id" to requireNotNull(selected))))
        }
        Alt("Tolak bukti",action = reject)
    }
}

@Composable private fun OrderForm(action: Action, o: Order, close: () -> Unit, submit: (Change) -> Unit) {
    val title = when (action) {
        Action.Reject -> "Tolak pesanan"
        Action.Pay -> "Unggah bukti transfer"
        Action.Verify -> "Tolak bukti transfer"
        Action.Ship -> "Periksa pengiriman"
        Action.Deliver -> "Catat serah terima"
        Action.Complaint -> "Ajukan aduan"
        Action.Resolve -> "Putuskan aduan"
        Action.Finish -> "Selesaikan setelah 48 jam"
        Action.Refund -> "Pengembalian dana"
        else -> "Pencairan simulasi"
    }
    var reason by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var reference by remember { mutableStateOf("") }
    var cancel by remember { mutableStateOf(false) }
    var check by remember { mutableStateOf(false) }
    var file by remember { mutableStateOf<Uri?>(null) }
    val reasonNeeded = action in listOf(Action.Reject,Action.Verify,Action.Complaint,Action.Resolve,Action.Finish)
    val refNeeded = action in listOf(Action.Pay,Action.Refund,Action.Payout)
    val evidenceNeeded = action == Action.Pay
    val refError = InputRules.text(reference,if (evidenceNeeded) 64 else 80)
    val checkLabel = when (action) {
        Action.Ship -> "Kondisi seafood, berat, jumlah, dan kemasan sudah sesuai."
        Action.Deliver -> if (o.method == "COD") "Sudah menerima tunai ${formatRupiah(o.total)}." else "Pesanan sudah diserahkan."
        Action.Finish -> "Bukti serah terima sudah saya periksa dan memadai."
        Action.Refund -> if (o.method == "COD") "Penjual sudah mengonfirmasi pengembalian tunai." else "Dana simulasi platform telah dikembalikan."
        else -> null
    }
    val valid = (!reasonNeeded || InputRules.text(reason,500) == null) && (!refNeeded || refError == null) &&
        InputRules.text(notes,2000,true) == null &&
        (!evidenceNeeded || file != null) && (checkLabel == null || check)
    FormDialog(title,"Konfirmasi",valid,close,{
        val fields = buildMap<String,Any> {
            if (reasonNeeded) put("reason",reason)
            if (refNeeded) put("reference",reference)
            if (action == Action.Resolve) put("cancel",cancel)
            if (action == Action.Complaint) put("notes",notes)
            if (action == Action.Verify) put("approve",false)
            if (checkLabel != null) put("checked",check)
            if (action == Action.Deliver && o.method == "COD") put("paid",o.total)
        }
        submit(Change(action,o.id,fields,file))
    }) {
        if (action == Action.Resolve) {
            ChoiceRow(listOf("Lanjutkan Pesanan","Batalkan Pesanan"),if (cancel) "Batalkan Pesanan" else "Lanjutkan Pesanan") {
                cancel = it == "Batalkan Pesanan"
            }
        }
        if (action == Action.Pay) {
            Hint("Gunakan nomor referensi mutasi uji dan contoh berkas tanpa data bank pribadi. Keduanya wajib diisi.")
        }
        if (refNeeded) {
            Title(formatRupiah(o.total))
            Field("Nomor referensi",reference, error = refError) { reference = it }
        }
        if (reasonNeeded) Field("Alasan",reason,multiline = true, error = InputRules.text(reason,500)) { reason = it }
        if (action == Action.Complaint) Field("Catatan (opsional)",notes,multiline = true, error = InputRules.text(notes,2000,true)) { notes = it }
        if (evidenceNeeded || action == Action.Complaint || action == Action.Deliver) {
            Hint(when (action) {
                Action.Pay -> "Lampirkan bukti transfer (wajib)"
                Action.Deliver -> "Bukti serah terima (opsional). Super admin memerlukan bukti jika penerimaan diselesaikan secara manual."
                else -> "Lampiran opsional"
            })
            Picker(file) { file = it }
        }
        checkLabel?.let { Check(it,check) { value -> check = value } }
    }
}
