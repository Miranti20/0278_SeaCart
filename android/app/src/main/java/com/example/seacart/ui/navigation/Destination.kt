package com.example.seacart.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
enum class Page(val label: String) {
    Catalog("Katalog"), Product("Detail produk"), Cart("Keranjang"), Account("Akun"),
    Checkout("Checkout"), Addresses("Alamat saya"), Receipts("Nota offline"),
    Products("Produk"), EditProduct("Produk toko"), Store("Toko"), Payouts("Pencairan"),
    Dashboard("Dasbor"), Admin("Administrasi"), Stores("Kelola penjual"),
    Categories("Kategori"), Zones("Zona pengiriman"), Audit("Catatan audit"),
    Orders("Pesanan"), Detail("Detail pesanan"), File("Bukti transaksi")
}

@Serializable
data class Destination(val page: Page, val id: Int = 0)
@Serializable data object Login
@Serializable data object Register
