package com.example.seacart.data

import android.content.Context
import android.net.Uri
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class AccountRepository(private val sessions: SessionManager, private val network: Network) {
    val current = sessions.current

    suspend fun login(fields: Fields) = sessions.save(network.auth.login(fields))
    suspend fun register(fields: Fields) = network.auth.register(fields).message
    suspend fun profile(): User {
        val old = requireNotNull(current.value)
        val user = network.api.me()
        current.value?.takeIf { it.refreshToken == old.refreshToken }?.let {
            sessions.replaceIfCurrent(it, it.copy(user = user))
        }
        return user
    }
    suspend fun logout() {
        val old = current.value ?: return
        try {
            network.auth.logout(mapOf("refreshToken" to old.refreshToken))
        } finally {
            current.value?.takeIf { it.refreshToken == old.refreshToken }?.let {
                sessions.replaceIfCurrent(it, null)
            }
        }
    }
}

enum class Action {
    CartAdd, CartChange, CartDelete, AddressSave, AddressDelete, Primary, ProductSave,
    ProductDelete, Stock, ToggleProduct, StoreSave, ReviewStore, CategorySave, CategoryDelete,
    ZoneSave, ZoneDelete, Accept, Reject, Cancel, Ship, Deliver, Finish, Pay, Verify,
    Complaint, Resolve, Refund, Payout, Reorder, Receipt
}

data class Change(
    val action: Action, val id: Int = 0, val fields: Fields = emptyMap(),
    val uri: Uri? = null
)

class ShopRepository(private val context: Context, private val api: SeaApi) {
    suspend fun catalog(filters: Filters) = api.products(filters)
    suspend fun product(id: Int) = api.product(id)
    suspend fun categories(q: String = "") = api.categories(q)
    suspend fun cart() = api.cart()
    suspend fun addresses(q: String = "") = api.addresses(q)
    suspend fun zones(q: String) = api.zones(q)
    suspend fun stores(q: String) = api.stores(q)
    suspend fun orders(filters: Filters) = api.orders(filters)
    suspend fun order(id: Int) = api.order(id)
    suspend fun dashboard() = api.dashboard()
    suspend fun mutations() = api.mutations()
    suspend fun audit(page: Int) = api.audit(page)
    suspend fun payouts(page: Int) = api.payouts(page)
    suspend fun quote(storeId: Int, addressId: Int) =
        api.quote(mapOf("store_id" to storeId, "address_id" to addressId))
    suspend fun checkout(key: String, storeId: Int, quote: Quote, method: String) =
        api.checkout(key, mapOf("store_id" to storeId, "address_id" to quote.address.id,
            "quote_token" to quote.quote_token, "method" to method))

    suspend fun evidence(id: Int) = withContext(Dispatchers.IO) {
        api.evidence(id).use { Evidence(it.bytes(), it.contentType().toString()) }
    }

    private suspend fun multipart(change: Change) = withContext(Dispatchers.IO) {
        val form = MultipartBody.Builder().setType(MultipartBody.FORM)
        change.fields.forEach { (key, value) -> form.addFormDataPart(key, value.toString()) }
        change.uri?.let { uri ->
            val resolver = context.contentResolver
            val mime = resolver.getType(uri) ?: "application/octet-stream"
            val bytes = resolver.openInputStream(uri)?.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(16384)
                while (true) {
                    val count = input.read(buffer)
                    if (count == -1) break
                    require(out.size() + count <= 5 * 1024 * 1024) { "Ukuran berkas melebihi 5 MB." }
                    out.write(buffer, 0, count)
                }
                out.toByteArray()
            } ?: throw IOException("Gagal membaca berkas.")
            form.addFormDataPart("file", "unggahan", bytes.toRequestBody(mime.toMediaType()))
        }
        form.build()
    }

    suspend fun submit(change: Change): String {
        val (action, id, fields) = change
        val order = "orders/$id"
        suspend fun save(path: String) = if (id == 0) api.post(path, fields) else api.put("$path/$id", fields)
        val response = when (action) {
            Action.CartAdd -> api.post("cart", fields + ("product_id" to id))
            Action.CartChange -> api.put("cart/$id", fields)
            Action.CartDelete -> api.delete("cart/$id")
            Action.AddressSave -> save("addresses")
            Action.AddressDelete -> api.delete("addresses/$id")
            Action.Primary -> api.patch("addresses/$id/primary", fields)
            Action.ProductSave -> if (id == 0) api.sendFile("products", multipart(change))
                else api.updateFile("products/$id", multipart(change))
            Action.ProductDelete -> api.delete("products/$id")
            Action.Stock, Action.ToggleProduct -> api.patch("products/$id", fields)
            Action.StoreSave -> api.put("store", fields)
            Action.ReviewStore -> api.patch("stores/$id", fields)
            Action.CategorySave -> save("categories")
            Action.CategoryDelete -> api.delete("categories/$id")
            Action.ZoneSave -> save("zones")
            Action.ZoneDelete -> api.delete("zones/$id")
            Action.Complaint -> api.sendFile("$order/complaints", multipart(change))
            Action.Pay -> api.sendFile("$order/payments", multipart(change))
            Action.Deliver -> api.sendFile("$order/deliver", multipart(change))
            Action.Receipt -> error("Nota disimpan melalui penyimpanan lokal.")
            else -> api.post("$order/${action.name.lowercase()}", fields)
        }
        return response.message
    }
}
