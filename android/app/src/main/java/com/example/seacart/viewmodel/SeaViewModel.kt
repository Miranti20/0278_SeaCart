package com.example.seacart.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.seacart.data.*
import com.example.seacart.ui.navigation.Destination
import com.example.seacart.ui.navigation.Page
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import retrofit2.HttpException

data class UiState(
    val loading: Boolean = true, val busy: Boolean = false, val error: String? = null,
    val filters: Filters = emptyMap(), val page: Int = 1, val hasNext: Boolean = false,
    val products: List<Product> = emptyList(), val product: Product? = null,
    val categories: List<Category> = emptyList(), val addresses: List<Address> = emptyList(),
    val selected: Int? = null, val quote: Quote? = null, val routeError: String? = null,
    val priceChanged: Boolean = false, val uncertain: Boolean = false, val orders: List<Order> = emptyList(), val order: Order? = null,
    val stores: List<Store> = emptyList(), val zones: List<Zone> = emptyList(),
    val counts: List<Count> = emptyList(), val log: List<Event> = emptyList(),
    val payouts: List<Payout> = emptyList(), val mutations: List<Mutation> = emptyList(),
    val receipts: List<String> = emptyList(), val evidence: Evidence? = null
)

sealed interface Effect {
    data class Message(val text: String) : Effect
    data class Open(val uri: Uri) : Effect
    data class Purchased(val id: Int) : Effect
    data object Back : Effect
}

class SeaViewModel(
    private val dest: Destination, private val account: AccountRepository,
    private val shop: ShopRepository, private val receipts: LocalReceiptStorage, private val user: User
) : ViewModel() {
    private val mutable = MutableStateFlow(UiState())
    val state = mutable.asStateFlow()
    private val channel = Channel<Effect>(Channel.BUFFERED)
    val effects = channel.receiveAsFlow()
    private var reading: Job? = null
    private var checkoutKey = UUID.randomUUID().toString()
    private var pending: Pair<Quote,String>? = null

    fun filter(values: Filters) {
        mutable.update { it.copy(filters = values.filterValues(String::isNotBlank), page = 1) }
        reload()
    }

    fun paginate(page: Int) {
        mutable.update { it.copy(page = page.coerceAtLeast(1)) }
        reload()
    }

    fun choose(id: Int) {
        mutable.update { it.copy(selected = id, quote = null, routeError = null) }
        reload()
    }

    fun reload() {
        if (mutable.value.busy || mutable.value.uncertain) return
        reading?.cancel()
        reading = viewModelScope.launch {
            mutable.update { it.copy(loading = true, error = null) }
            try {
                val current = mutable.value
                val result = read(current)
                ensureActive()
                mutable.value = result.copy(loading = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.update { it.copy(loading = false, error = ApiErrorParser.message(e)) }
            }
        }
    }

    private suspend fun read(s: UiState): UiState {
        val q = s.filters["q"].orEmpty()
        val filters = s.filters + ("page" to s.page.toString())
        val id = dest.id
        return when (dest.page) {
            Page.Catalog, Page.Products -> {
                if (dest.page == Page.Products) account.profile()
                val products = shop.catalog(filters)
                s.copy(products = products, categories = shop.categories(), hasNext = products.size == 20)
            }
            Page.Product -> s.copy(product = shop.product(id))
            Page.EditProduct -> s.copy(product = if (id == 0) null else shop.product(id), categories = shop.categories())
            Page.Cart -> s.copy(products = shop.cart())
            Page.Addresses -> s.copy(addresses = shop.addresses(q))
            Page.Checkout -> {
                val list = shop.addresses()
                val chosen = if (s.selected == null) list.find { it.is_primary == 1 } else list.find { it.id == s.selected }
                val start = s.copy(addresses = list, selected = chosen?.id, quote = null, routeError = null)
                if (chosen == null) start
                else try {
                    start.copy(quote = shop.quote(id, chosen.id))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    start.copy(routeError = ApiErrorParser.message(e))
                }
            }
            Page.Orders -> shop.orders(filters).let { s.copy(orders = it, hasNext = it.size == 20) }
            Page.Detail -> {
                val order = shop.order(id)
                val mutations = if (user.role == "Super Admin" && order.payment_status == "Dalam Verifikasi")
                    shop.mutations() else emptyList()
                s.copy(order = order, mutations = mutations)
            }
            Page.Receipts -> s.copy(receipts = withContext(Dispatchers.IO) { receipts.list(user.id) })
            Page.Store -> { account.profile(); s }
            Page.Payouts -> shop.payouts(s.page).let { s.copy(payouts = it, hasNext = it.size == 20) }
            Page.Dashboard -> s.copy(counts = shop.dashboard(), orders = shop.orders(mapOf("action" to "1")))
            Page.Stores -> s.copy(stores = shop.stores(q))
            Page.Zones -> s.copy(zones = shop.zones(q))
            Page.Categories -> s.copy(categories = shop.categories(q))
            Page.Audit -> shop.audit(s.page).let { s.copy(log = it, hasNext = it.size == 20) }
            Page.File -> s.copy(evidence = shop.evidence(id))
            Page.Admin, Page.Account -> s
        }
    }

    fun acknowledge() = mutable.update { it.copy(priceChanged = false) }

    fun checkout(method: String) {
        if (mutable.value.priceChanged) return
        val selected = pending ?: (mutable.value.quote?.let { it to method } ?: return)
        write {
            pending = selected
            try {
                val created = shop.checkout(checkoutKey, dest.id, selected.first, selected.second)
                pending = null
                channel.send(Effect.Purchased(created.id))
            } catch (e: IOException) {
                mutable.update { it.copy(uncertain = true, quote = selected.first) }
                throw e
            } catch (e: HttpException) {
                mutable.update { it.copy(uncertain = false, quote = null,
                    routeError = if (e.code() == 422 || e.code() == 503)
                        "Rincian pengiriman belum valid. Periksa alamat atau hitung ulang ongkir." else null) }
                pending = null
                checkoutKey = UUID.randomUUID().toString()
                if (e.code() == 409) mutable.update { it.copy(priceChanged = true) }
                throw e
            }
        }
    }

    fun openReceipt(number: String) {
        write { channel.send(Effect.Open(receipts.uri(user.id, number))) }
    }

    fun submit(change: Change) = write {
        if (change.action == Action.Receipt) {
            val order = requireNotNull(mutable.value.order)
            withContext(Dispatchers.IO) { receipts.generate(order) }
            channel.send(Effect.Open(receipts.uri(user.id,order.number)))
        } else {
            val message = shop.submit(change)
            if (change.action == Action.ProductSave) channel.send(Effect.Back)
            channel.send(Effect.Message(message))
        }
    }

    private fun write(task: suspend () -> Unit) {
        if (mutable.value.busy || mutable.value.loading) return
        reading?.cancel()
        mutable.update { it.copy(busy = true) }
        viewModelScope.launch {
            var refresh = true
            try {
                task()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                refresh = (e is IOException && pending == null) || (e is HttpException && e.code() == 409)
                channel.send(Effect.Message(ApiErrorParser.message(e)))
            } finally {
                mutable.update { it.copy(busy = false) }
                if (refresh && isActive) reload()
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            try { account.logout() } catch (_: IOException) { /* Sesi privat sudah dibersihkan. */ }
            catch (_: HttpException) { /* Token di server sudah berakhir. */ }
        }
    }
}
