package com.example.seacart

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import retrofit2.HttpException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.seacart.ui.navigation.*
import com.example.seacart.ui.theme.SeaCartTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as SeaCartApp
        setContent {
            SeaCartTheme {
                val session by app.account.current.collectAsStateWithLifecycle()
                var checking by remember { mutableStateOf(app.account.current.value != null) }
                LaunchedEffect(Unit) {
                    if (checking) {
                        try {
                            withTimeoutOrNull(2500) { app.account.profile() }
                        } catch (_: IOException) {
                            // Nota pemilik tetap bisa dibaca ketika layanan tidak terjangkau.
                        } catch (_: HttpException) {
                            // TokenAuthenticator menangani sesi yang sudah berakhir.
                        } finally {
                            checking = false
                        }
                    }
                }
                val user = session?.user
                if (checking) {
                    Surface(color = MaterialTheme.colorScheme.primary) {
                        Box(Modifier.fillMaxSize(),contentAlignment = Alignment.Center) {
                            Text("SeaCart",style = MaterialTheme.typography.headlineMedium)
                        }
                    }
                } else key(user?.id) {
                    if (user == null) AuthNavigation(app) else ShopNavigation(app,user)
                }
            }
        }
    }
}
