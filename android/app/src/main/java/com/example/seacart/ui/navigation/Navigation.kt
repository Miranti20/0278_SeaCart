package com.example.seacart.ui.navigation

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import androidx.navigation.toRoute
import com.example.seacart.SeaCartApp
import com.example.seacart.data.*
import com.example.seacart.ui.*
import com.example.seacart.ui.admin.*
import com.example.seacart.ui.auth.AuthScreen
import com.example.seacart.ui.buyer.*
import com.example.seacart.ui.orders.*
import com.example.seacart.ui.seller.*
import com.example.seacart.viewmodel.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

@Composable fun AuthNavigation(app: SeaCartApp) {
    val nav = rememberNavController()
    val context = LocalContext.current
    NavHost(nav,startDestination = Login) {
        composable<Login> {
            val vm = viewModel { AuthViewModel(app.account) }
            val state by vm.state.collectAsStateWithLifecycle()
            AuthScreen(false,state,{ nav.navigate(Register) }) { vm.submit(false,it) }
        }
        composable<Register> {
            val vm = viewModel { AuthViewModel(app.account) }
            val state by vm.state.collectAsStateWithLifecycle()
            LaunchedEffect(state.registered) {
                if (state.registered) {
                    Toast.makeText(context,"Akun berhasil dibuat. Silakan masuk.",Toast.LENGTH_LONG).show()
                    nav.popBackStack()
                }
            }
            AuthScreen(true,state,{ nav.popBackStack() }) { vm.submit(true,it) }
        }
    }
}

private data class Tab(val page: Page, val icon: ImageVector, val title: String = page.label)

private fun tabs(role: String) = when (role) {
    "Pembeli" -> listOf(Tab(Page.Catalog,Icons.Outlined.SetMeal),Tab(Page.Cart,Icons.Outlined.ShoppingCart),
        Tab(Page.Orders,Icons.AutoMirrored.Outlined.ReceiptLong),Tab(Page.Account,Icons.Outlined.Person))
    "Penjual" -> listOf(Tab(Page.Products,Icons.Outlined.Inventory2),Tab(Page.Orders,Icons.AutoMirrored.Outlined.ReceiptLong),
        Tab(Page.Store,Icons.Outlined.Storefront))
    else -> listOf(Tab(Page.Dashboard,Icons.Outlined.Dashboard),Tab(Page.Orders,Icons.AutoMirrored.Outlined.ReceiptLong,"Transaksi"),
        Tab(Page.Admin,Icons.Outlined.Settings))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ShopNavigation(app: SeaCartApp, user: User) {
    val nav = rememberNavController()
    val menu = remember(user.role) { tabs(user.role) }
    val first = remember(menu) { Destination(menu.first().page) }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val coroutine = rememberCoroutineScope()
    var fallback by remember { mutableStateOf<Evidence?>(null) }
    var summary by remember { mutableStateOf<String?>(null) }
    fun show(text: String) {
        coroutine.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(text) }
    }
    fun switch(page: Page) {
        nav.popBackStack(first, inclusive = false)
        if (page != first.page) nav.navigate(Destination(page))
    }
    NavHost(nav,startDestination = first) {
        composable<Destination> { entry ->
            val route = entry.toRoute<Destination>()
            val page = route.page
            val vm = viewModel { SeaViewModel(route,app.account,app.shop,app.receipts,user) }
            val s by vm.state.collectAsStateWithLifecycle()
            val tab = menu.find { it.page == page }
            fun open(next: Page, id: Int = 0) {
                if (!s.busy) nav.navigate(Destination(next,id))
            }
            LaunchedEffect(entry) { vm.reload() }
            LaunchedEffect(vm) {
                vm.effects.collect { effect ->
                    when (effect) {
                        Effect.Back -> nav.popBackStack()
                        is Effect.Message -> if (effect.text.contains("ditambahkan") || effect.text.contains("dilewati"))
                            summary = effect.text else show(effect.text)
                        is Effect.Purchased -> {
                            switch(Page.Orders)
                            nav.navigate(Destination(Page.Detail,effect.id))
                            show("Pesanan berhasil dibuat.")
                        }
                        is Effect.Open -> {
                            val intent = Intent(Intent.ACTION_VIEW).setDataAndType(effect.uri,"application/pdf")
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            try {
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                                val data = withContext(Dispatchers.IO) {
                                    context.contentResolver.openInputStream(effect.uri)?.use { it.readBytes() }
                                }
                                if (data != null) fallback = Evidence(data,"application/pdf")
                            }
                        }
                    }
                }
            }
            Scaffold(containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbar) },
                topBar = {
                    TopAppBar(title = { Text(tab?.title ?: page.label) },
                        navigationIcon = {
                            if (tab == null) IconButton({nav.popBackStack()}) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack,"Kembali")
                            }
                        },actions = {
                            if (page !in listOf(Page.EditProduct,Page.File,Page.Account,Page.Admin)) {
                                IconButton(vm::reload,enabled = !s.loading && !s.busy && !s.uncertain) { Icon(Icons.Outlined.Refresh,"Muat ulang") }
                            }
                        })
                },
                bottomBar = {
                    if (tab != null) NavigationBar {
                        menu.forEach { item ->
                            NavigationBarItem(selected = page == item.page,
                                onClick = { if (!s.busy && page != item.page) switch(item.page) },
                                icon = { Icon(item.icon,null) },label = { Text(item.title,maxLines = 1) })
                        }
                    }
                }
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding).imePadding().padding(horizontal = 16.dp,vertical = 8.dp)) {
                    if (s.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (user.role == "Penjual" && user.status != "Aktif" && page != Page.Products) {
                        StatusBadge("Toko • ${user.status}",true)
                    }
                    when {
                        s.loading -> LoadingState()
                        s.error != null -> {
                            ErrorState(s.error.orEmpty(),vm::reload)
                            if (page == Page.Store) Alt("Keluar",action = vm::logout)
                        }
                        else -> when (page) {
                            Page.Catalog, Page.Products -> Catalog(s,user,vm::filter,vm::paginate,{
                                open(if (page == Page.Catalog) Page.Product else Page.EditProduct,it)
                            },vm::submit)
                            Page.Product -> s.product?.let { ProductDetail(it,vm::submit) { switch(Page.Cart) } }
                            Page.Cart -> Cart(s,vm::submit) { open(Page.Checkout,it) }
                            Page.Checkout -> Checkout(s,vm::choose,{open(Page.Addresses)},vm::reload,vm::checkout,vm::acknowledge,vm::submit)
                            Page.Addresses -> AddressList(s,vm::filter,vm::submit)
                            Page.Orders -> OrderList(s,user.role == "Super Admin",{open(Page.Detail,it)},vm::filter,vm::paginate)
                            Page.Detail -> OrderDetail(s,user,vm::submit,{open(Page.File,it)},vm::reload)
                            Page.Receipts -> LazyColumn(verticalArrangement = gaps) {
                                if (s.receipts.isEmpty()) item { EmptyState("Unduh nota dari pesanan yang selesai.") }
                                items(s.receipts) { number -> Alt("Buka $number") { vm.openReceipt(number) } }
                            }
                            Page.Account -> Panel {
                                Title(user.name)
                                Hint(user.email)
                                StatusBadge(user.role)
                                Alt("Alamat saya") { open(Page.Addresses) }
                                Alt("Nota offline") { open(Page.Receipts) }
                                Alt("Keluar",action = vm::logout)
                            }
                            Page.Store -> StoreProfile(user,vm::submit,{open(Page.Payouts)},vm::logout)
                            Page.Payouts -> Payouts(s,vm::paginate)
                            Page.EditProduct -> ProductForm(s,vm::submit)
                            Page.Dashboard -> Dashboard(s,{open(Page.Detail,it)},{switch(Page.Orders)})
                            Page.Admin -> Administration(user,{open(it)},vm::logout)
                            Page.Stores -> Stores(s,vm::filter,vm::submit)
                            Page.Categories, Page.Zones -> MasterList(page == Page.Zones,s,vm::filter,vm::submit)
                            Page.Audit -> Audit(s,vm::paginate)
                            Page.File -> s.evidence?.let { EvidenceView(it) }
                        }
                    }
                }
            }
        }
    }
    fallback?.let {
        AlertDialog(onDismissRequest = {fallback = null},text = { EvidenceView(it) },
            confirmButton = { TextButton({fallback = null}) { Text("Tutup") } })
    }
    summary?.let {
        FormDialog("Pesan Lagi","Buka keranjang",true,{summary = null},{switch(Page.Cart)}) { Text(it) }
    }
}
