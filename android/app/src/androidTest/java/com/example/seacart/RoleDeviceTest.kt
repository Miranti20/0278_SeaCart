package com.example.seacart

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.seacart.data.Network
import com.example.seacart.data.SessionManager
import com.example.seacart.data.AccountRepository
import com.example.seacart.data.ShopRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Uji baca melalui Android, HTTPS dan server demo. Aktifkan hanya untuk data contoh. */
@RunWith(AndroidJUnit4::class)
class RoleDeviceTest {
    @Test fun threeRolesOverHttps() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("seacartDemo") == "true")
        assumeTrue(BuildConfig.API_URL == "https://10.0.2.2:3000/api/")
        val context = ApplicationProvider.getApplicationContext<SeaCartApp>()
        val session = SessionManager(context)
        val previous = session.current.value
        val network = Network(session)
        val account = AccountRepository(session,network)
        val shop = ShopRepository(context,network.api)
        runBlocking {
            try {
                for ((name,role) in listOf("ayu" to "Pembeli","penjual" to "Penjual","admin" to "Super Admin")) {
                    account.login(mapOf("email" to "$name@seacart.test","password" to "SeaCart!2026"))
                    try {
                        assertEquals(role,account.profile().role)
                        when (name) {
                            "ayu" -> {
                                assertTrue(shop.catalog(emptyMap()).isNotEmpty())
                                assertTrue(shop.addresses().any { it.is_primary == 1 })
                            }
                            "penjual" -> {
                                assertTrue(shop.catalog(emptyMap()).isNotEmpty())
                                shop.orders(emptyMap())
                            }
                            "admin" -> {
                                assertTrue(shop.stores("").isNotEmpty())
                                assertTrue(shop.categories().any { it.description.isNotBlank() })
                                assertTrue(shop.zones("").isNotEmpty())
                                shop.dashboard()
                            }
                        }
                    } finally { account.logout() }
                }
            } finally { session.save(previous) }
        }
    }
}
