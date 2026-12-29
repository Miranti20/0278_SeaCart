package com.example.seacart

import com.example.seacart.data.AuthApi
import com.example.seacart.data.SeaApi
import com.example.seacart.ui.navigation.Destination
import com.example.seacart.ui.navigation.Page
import com.example.seacart.util.*
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SeaCartTest {
    @Test fun validatesRetrofitSignatures() {
        val retrofit = Retrofit.Builder().baseUrl("https://localhost/api/")
            .addConverterFactory(GsonConverterFactory.create()).validateEagerly(true).build()
        retrofit.create(SeaApi::class.java)
        retrofit.create(AuthApi::class.java)
    }

    @Test fun formatsRupiahAndWibAcrossMidnight() {
        assertEquals("Rp15.000",formatRupiah(15000L))
        assertEquals("02 Jan 2026, 01:00 WIB",formatWaktuWib("2026-01-01T18:00:00Z"))
    }

    @Test fun checksEveryStockBoundary() {
        assertEquals(listOf("Tersedia","Stok Menipis","Stok Menipis","Stok Habis"),
            listOf(4,3,1,0).map(::stockLabel))
    }

    @Test fun preservesOrderIdentityInNavigation() {
        val screen = Destination(Page.Detail,42)
        assertEquals(screen, Json.decodeFromString<Destination>(Json.encodeToString(screen)))
    }
}
