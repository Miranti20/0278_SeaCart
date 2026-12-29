package com.example.seacart

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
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
                val user = session?.user
                key(user?.id) {
                    if (user == null) AuthNavigation(app) else ShopNavigation(app,user)
                }
            }
        }
    }
}
