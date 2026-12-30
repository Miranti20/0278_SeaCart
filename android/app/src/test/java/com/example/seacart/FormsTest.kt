package com.example.seacart

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.seacart.data.*
import com.example.seacart.ui.*
import com.example.seacart.ui.admin.MasterList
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FormsTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    @Test fun categoryDescriptionIsRequiredAndSubmitted() {
        var saved: Change? = null
        ui.setContent { SeaCartTheme { MasterList(false,UiState(loading=false),{},{saved=it}) } }
        ui.onNodeWithText("Tambah kategori").performClick()
        ui.onNodeWithText("Nama kategori").performTextInput("Ikan")
        ui.onNodeWithText("Simpan").assertIsNotEnabled()
        ui.onNodeWithText("Deskripsi kategori").performTextInput("Ikan lokal")
        ui.onNodeWithText("Simpan").performClick()
        assertEquals("Ikan lokal",saved?.fields?.get("description"))
    }

    @Test fun amountAndPhoneValidation() {
        assertNotNull(InputRules.phone("0812"))
        assertNull(InputRules.phone("+628123456789"))
        assertNotNull(InputRules.amount("0",1,1000000))
        assertNotNull(InputRules.amount("1.000",1,1000000))
        assertNull(InputRules.amount("0",0,1000000))
        assertNull(InputRules.amount("1000000",1,1000000))
        assertNotNull(InputRules.amount("1000001",1,1000000))
        assertNotNull(InputRules.text(" ",500))
    }

    @Test fun sellerCanDeliverWithoutPhotoAfterConfirmation() {
        val seller = User(2,"Dimas","penjual@seacart.test","Penjual","Aktif",1,"Bahari Segar",null,null,null)
        val order = Gson().fromJson("""
            {"id":2,"number":"SC-02","buyer_id":4,"store_name":"Bahari Segar","status":"Dikirim",
            "method":"Transfer","payment_status":"Terverifikasi","created_at":"2026-12-29T18:19:00Z",
            "subtotal":64000,"shipping":5000,"total":69000,"route_source":"Rute jalan","distance_meters":2457}
        """.trimIndent(),Order::class.java)
        var delivery: Change? = null
        ui.setContent { SeaCartTheme { OrderDetail(UiState(order=order),seller,{delivery=it},{},{}) } }
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Catat Serah Terima"))
        ui.onNodeWithText("Catat Serah Terima").performScrollTo().performClick()
        ui.onNodeWithText("Konfirmasi").assertIsNotEnabled()
        ui.onNodeWithText("Pesanan sudah diserahkan.").performScrollTo().performClick()
        ui.onNodeWithText("Konfirmasi").performClick()
        assertEquals(Action.Deliver,delivery?.action)
        assertNull(delivery?.uri)
    }

    @Test fun unavailableRouteBlocksPurchaseAndOffersRetry() {
        var retry = false
        ui.setContent {
            SeaCartTheme {
                Checkout(UiState(loading=false,routeError="Rute tidak ditemukan."),{},{},{ retry=true },{},{},{})
            }
        }
        ui.onNodeWithText("Buat Pesanan").assertIsNotEnabled()
        ui.onNodeWithText("Coba Lagi").performClick()
        assertTrue(retry)
    }
}
