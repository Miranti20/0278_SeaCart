package com.example.seacart

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LiveTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun see(label: String) {
        ui.waitUntil(16000) { ui.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun tap(label: String) {
        see(label)
        ui.onAllNodesWithText(label).onLast().performClick()
    }

    // Aktifkan hanya untuk pengujian lokal terhadap data demo.
    @Test fun validateRoles() {
        assumeTrue(BuildConfig.API_URL == "https://127.0.0.1:3000/api/")
        val app = ui.activity.application as SeaCartApp
        ui.onAllNodes(hasSetTextAction())[0].performTextInput("ayu@seacart.test")
        ui.onAllNodes(hasSetTextAction())[1].performTextInput("SeaCart!2026")
        ui.onNodeWithText("Masuk").performScrollTo().performClick()
        see("Pasar seafood")
        tap("Keranjang")
        see("Cari di keranjang")
        tap("Akun")
        tap("Alamat saya")
        see("Rumah")
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
        tap("Nota offline")
        see("Unduh nota dari pesanan yang selesai.")
        runBlocking { app.account.logout() }
        see("Masuk ke SeaCart")
        runBlocking { app.account.login(mapOf("email" to "penjual@seacart.test", "password" to "SeaCart!2026")) }
        see("Tambah produk")
        tap("Pesanan")
        see("Perlu Tindakan")
        runBlocking { app.account.logout() }
        see("Masuk ke SeaCart")
        runBlocking { app.account.login(mapOf("email" to "admin@seacart.test", "password" to "SeaCart!2026")) }
        see("Ringkasan seluruh toko")
        tap("Administrasi")
        tap("Kelola penjual")
        see("Pesisir Mina")
    }
}
