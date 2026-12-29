package com.example.seacart

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.seacart.data.*
import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReceiptTest {
    @Test fun reopenPreviouslySavedReceiptOnlyForOwner() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = SessionManager(context)
        val storage = LocalReceiptStorage(context,manager)
        val user = User(4,"Ayu","ayu@seacart.test","Pembeli","Aktif",null,null,null,null,null)
        val session = Session(user,"akses-uji","sesi-uji")
        manager.save(session)
        val order = Gson().fromJson("""
            {"id":1,"number":"SC-0123456789ABCDEF","buyer_id":4,"store_name":"Bahari Segar",
            "status":"Selesai","method":"COD","payment_status":"Lunas COD",
            "created_at":"2026-12-29T02:00:00Z","subtotal":45000,"shipping":5000,"total":50000,
            "route_source":"Simulasi","distance_meters":2000,"items":[{"name":"Kakap","freshness":"Segar","grams":500,
            "price":45000,"quantity":1}]}
        """.trimIndent(), Order::class.java)
        // Robolectric tidak menyediakan mesin PDF native. Pembuatan diuji di ReceiptDeviceTest.
        val existing = java.io.File(context.filesDir,"receipts/4/nota_${order.number}.pdf")
        existing.parentFile!!.mkdirs()
        existing.writeText("%PDF-1.4\n%%EOF")
        assertThrows(IllegalArgumentException::class.java) {
            storage.generate(order.copy(status = "Dikirim"))
        }
        val restored = LocalReceiptStorage(context,SessionManager(context))
        assertEquals(listOf(order.number),restored.list(4))
        val uri = restored.uri(4,order.number)
        val magic = context.contentResolver.openInputStream(uri)!!.use { it.readBytes().take(5).toByteArray().decodeToString() }
        assertEquals("%PDF-",magic)
        manager.save(session.copy(user = user.copy(id=5)))
        assertTrue(storage.list(5).isEmpty())
        assertThrows(IllegalArgumentException::class.java) { storage.uri(4,order.number) }
        assertThrows(IllegalArgumentException::class.java) { storage.uri(5,"../nota") }
        manager.save(null)
        assertThrows(IllegalArgumentException::class.java) { storage.list(4) }
    }
}
