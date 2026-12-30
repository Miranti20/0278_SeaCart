package com.example.seacart

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.seacart.data.*
import com.example.seacart.ui.*
import com.example.seacart.ui.buyer.Checkout
import com.example.seacart.ui.orders.OrderDetail
import com.example.seacart.ui.theme.SeaCartTheme
import com.example.seacart.viewmodel.UiState
import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class ProjectionTest {
    @Test fun panZoomAndBounds() {
        val k = MapCenter(-7.81019,110.32461)
        val e = k.move(100.0,50.0,256.0)
        assertTrue(e.lon > k.lon && e.lat < k.lat)
        val reverse = e.move(-100.0,-50.0,256.0)
        assertEquals(k.lat,reverse.lat,1e-8)
        assertEquals(k.lon,reverse.lon,1e-8)
        val zoomed = k.scale(2.0,100.0,50.0,256.0).move(100.0,50.0,256.0)
        assertEquals(e.lat,zoomed.lat,1e-8)
        assertEquals(e.lon,zoomed.lon,1e-8)
        val edge = MapCenter(85.0,179.99999).move(500.0,-500.0,256.0)
        assertTrue(edge.lon < 0 && edge.lat <= 85.0)
        assertFalse(validPoint("NaN","0"))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MapTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    @Test fun checkoutMapAndSave() {
        val address = Address(1,"Rumah","Ayu","0812345678","Bantul","Kasihan","Jl. Brawijaya",-7.81019,110.32461,1)
        var change: Change? = null
        ui.setContent {
            SeaCartTheme {
                Checkout(UiState(loading=false,addresses=listOf(address),selected=1),{},{},{},{},{},{change=it})
            }
        }
        ui.onNodeWithText("Ubah titik di peta").performClick()
        ui.onNodeWithText("Pilih titik lokasi").assertIsDisplayed()
        ui.onNodeWithContentDescription("Perbesar").performClick()
        ui.onNodeWithContentDescription("Perkecil").performClick()
        ui.onNodeWithText("Gunakan titik ini").performScrollTo().performClick()
        ui.onNodeWithText("Simpan").performClick()
        assertEquals(Action.AddressSave,change?.action)
        assertEquals("110.324610",change?.fields?.get("longitude"))
    }

    @Test fun proofBecomesAvailableAfterSellerAcceptance() {
        val user = User(4,"Ayu","ayu@seacart.test","Pembeli","Aktif",null,null,null,null,null)
        val pending = Gson().fromJson("""
            {"id":1,"number":"SC-01","buyer_id":4,"store_name":"Bahari Segar","status":"Menunggu Konfirmasi",
            "method":"Transfer","payment_status":"Belum Dibayar","created_at":"2026-12-29T18:19:00Z",
            "subtotal":64000,"shipping":5000,"total":69000,"route_source":"Rute jalan","distance_meters":2457}
        """.trimIndent(),Order::class.java)
        val current = mutableStateOf(pending)
        ui.setContent {
            SeaCartTheme { OrderDetail(UiState(order = current.value),user,{},{},{}) }
        }
        ui.onNodeWithText("Tunggu penjual menerima pesanan").assertExists()
        ui.onNodeWithText("Unggah Bukti").assertDoesNotExist()
        ui.runOnIdle { current.value = pending.copy(status="Menunggu Pembayaran",payment_status="Menunggu Transfer",destination="8800278") }
        ui.onNodeWithText("Unggah Bukti").performScrollTo().performClick()
        ui.onNodeWithText("Nomor referensi").assertExists()
        ui.onNodeWithText("Pilih berkas").assertExists()
        ui.onNodeWithText("Konfirmasi").assertIsNotEnabled()
    }
}
