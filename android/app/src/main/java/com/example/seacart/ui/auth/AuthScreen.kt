package com.example.seacart.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.seacart.data.Fields
import com.example.seacart.ui.*
import com.example.seacart.viewmodel.AuthState

@Composable fun AuthScreen(register: Boolean, state: AuthState, switch: () -> Unit, submit: (Fields) -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Pembeli") }
    var shop by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf("") }
    var lon by remember { mutableStateOf("") }
    val seller = register && role == "Penjual"
    val valid = InputRules.email(email) == null && InputRules.password(password) == null &&
        (!register || InputRules.text(name,100) == null) &&
        (!seller || InputRules.text(shop,120) == null && validPoint(lat,lon))
    Surface(Modifier.fillMaxSize(),color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = gaps) {
            Spacer(Modifier.height(20.dp))
            Banner("SeaCart","Seafood segar dari pemasok lokal")
            Panel {
                Text(if (register) "Buat akun" else "Masuk ke SeaCart",style = MaterialTheme.typography.titleLarge)
                if (register) {
                    ChoiceRow(listOf("Pembeli","Penjual"),role) { role = it }
                    Field("Nama lengkap",name) { name = it }
                }
                Field("Email",email,KeyboardType.Email, error = InputRules.email(email)) { email = it }
                Field("Kata sandi",password,KeyboardType.Password, error = InputRules.password(password)) { password = it }
                if (register && password.isEmpty()) Hint("Gunakan minimal 8 karakter.")
                if (seller) {
                    Field("Nama toko",shop, error = InputRules.text(shop,120)) { shop = it }
                    PointPicker(lat,lon) { a,b -> lat = a; lon = b }
                    Hint("Penjualan dibuka setelah super admin menyetujui toko.")
                }
                state.error?.let { Text(it,color = MaterialTheme.colorScheme.error) }
                if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                MainButton(if (register) "Daftar" else "Masuk",valid && !state.loading) {
                    submit(mapOf("name" to name,"email" to email.trim(),"password" to password,"role" to role,
                        "store_name" to shop,"latitude" to lat,"longitude" to lon))
                }
                TextButton(switch,Modifier.fillMaxWidth(),enabled = !state.loading) {
                    Text(if (register) "Sudah punya akun? Masuk" else "Belum punya akun? Daftar")
                }
            }
        }
    }
}
