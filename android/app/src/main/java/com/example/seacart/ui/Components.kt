package com.example.seacart.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.seacart.BuildConfig
import com.example.seacart.data.Product
import com.example.seacart.ui.theme.*
import com.example.seacart.util.formatRupiah
import com.example.seacart.viewmodel.UiState

val gaps = Arrangement.spacedBy(12.dp)
val curve = RoundedCornerShape(18.dp)

@Composable fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = curve, color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp), content = content)
    }
}

@Composable fun Banner(heading: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().clip(curve).background(Brush.linearGradient(listOf(Ocean,Sea)))
        .padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(heading, color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Text(subtitle, color = Mint, style = MaterialTheme.typography.bodyMedium)
        }
        Icon(Icons.Outlined.SetMeal, null, tint = Coral, modifier = Modifier.size(56.dp))
    }
}

@Composable fun Title(text: String) = Text(text, style = MaterialTheme.typography.titleMedium)
@Composable fun Hint(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable fun MainButton(label: String, enabled: Boolean = true, action: () -> Unit) {
    Button(onClick = action, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        shape = RoundedCornerShape(14.dp)) { Text(label) }
}
@Composable fun Alt(label: String, enabled: Boolean = true, action: () -> Unit) {
    OutlinedButton(onClick = action, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp)) { Text(label) }
}
@Composable fun StatusBadge(label: String, warning: Boolean = false) {
    val c = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(10.dp),
        color = if (warning) c.errorContainer else c.secondaryContainer,
        contentColor = if (warning) c.onErrorContainer else c.onSecondaryContainer) {
        Text(label, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium)
    }
}
@Composable fun Money(label: String, amount: Long, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Text(formatRupiah(amount), style = if (strong) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary)
    }
}
@Composable fun BusyBox(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 42.dp, horizontal = 16.dp),
        verticalArrangement = gaps, horizontalAlignment = Alignment.CenterHorizontally, content = content)
}
@Composable fun LoadingState() = BusyBox { CircularProgressIndicator(); Hint("Memuat data…") }
@Composable fun EmptyState(text: String) = BusyBox { Icon(Icons.Outlined.Inbox,null); Hint(text) }
@Composable fun ErrorState(text: String, retry: () -> Unit) = BusyBox {
    Text(text, color = MaterialTheme.colorScheme.error)
    Alt("Coba Lagi", action = retry)
}
@Composable fun Field(
    label: String, value: String, keyboard: KeyboardType = KeyboardType.Text, multiline: Boolean = false,
    error: String? = InputRules.text(value,100), onChange: (String) -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    val password = keyboard == KeyboardType.Password
    var visited by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val problem = error?.takeIf { value.isNotEmpty() || visited && !focused }
    OutlinedTextField(value, onValueChange = onChange, modifier = Modifier.fillMaxWidth().onFocusChanged {
        focused = it.isFocused
        if (focused) visited = true
    }, label = { Text(label) }, isError = problem != null,
        supportingText = problem?.let { { Text(it) } },
        singleLine = !multiline, minLines = if (multiline) 3 else 1, shape = RoundedCornerShape(13.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = if (password && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (password) ({
            IconButton(onClick = { visible = !visible }) {
                Icon(if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, "Tampilkan atau sembunyikan kata sandi")
            }
        }) else null)
}
@Composable fun ChoiceRow(labels: List<String>, selected: String, choose: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEach { label -> FilterChip(selected == label,{ choose(label) },label = { Text(label) }) }
    }
}
@Composable fun Check(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!value) }.heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Checkbox(value, onCheckedChange = null, modifier = Modifier.padding(end = 12.dp))
        Text(label)
    }
}
@Composable fun SearchBox(value: String, label: String, search: (String) -> Unit) {
    var text by remember(value) { mutableStateOf(value) }
    OutlinedTextField(text,{ text = it },Modifier.fillMaxWidth(),placeholder = { Text(label) },singleLine = true,
        shape = curve, leadingIcon = { Icon(Icons.Outlined.Search, null) },
        trailingIcon = {
            Row {
                if (text.isNotEmpty()) IconButton(onClick = { text = ""; search("") }) { Icon(Icons.Outlined.Close,"Hapus pencarian") }
                TextButton(onClick = { search(text.trim()) }) { Text("Cari") }
            }
        })
}
@Composable fun PageTurn(state: UiState, go: (Int) -> Unit) {
    if (state.page > 1 || state.hasNext) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton({ go(state.page - 1) },enabled = state.page > 1) { Text("Sebelumnya") }
            Hint("Halaman ${state.page}")
            TextButton({ go(state.page + 1) },enabled = state.hasNext) { Text("Berikutnya") }
        }
    }
}
@Composable fun Picker(uri: Uri?, photoOnly: Boolean = false, select: (Uri?) -> Unit) {
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) select(it) }
    val types = if (photoOnly) arrayOf("image/jpeg","image/png") else arrayOf("image/jpeg","image/png","application/pdf")
    Alt(if (uri == null) "Pilih berkas" else "Berkas dipilih • Ganti") { open.launch(types) }
    Hint(if (photoOnly) "JPG atau PNG, maks. 5 MB" else "JPG, PNG atau PDF, maks. 5 MB")
}
@Composable fun FormDialog(
    title: String, confirm: String, valid: Boolean, close: () -> Unit, submit: () -> Unit,
    body: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(onDismissRequest = close, title = { Text(title) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement = gaps,content = body) },
        confirmButton = { TextButton(onClick = { submit(); close() },enabled = valid) { Text(confirm) } },
        dismissButton = { TextButton(onClick = close) { Text("Kembali") } })
}
@Composable fun Confirm(label: String, explanation: String, action: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    Alt(label) { visible = true }
    if (visible) FormDialog(label, label, true, {visible = false},action) { Text(explanation) }
}

private const val crabPhoto = "https://upload.wikimedia.org/wikipedia/commons/6/65/CSIRO_ScienceImage_10696_Mud_crabs_are_caught_measured_tagged_and_released_as_part_of_the_research_into_the_effectiveness_of_green_zones_in_Moreton_Bay.jpg"
@Composable fun Photo(product: Product, modifier: Modifier) {
    val ingredient = when (product.sample_photo) {
        "shrimp" -> "Prawns"
        "mussels" -> "Mussels"
        "squid" -> "Squid"
        else -> "Fish"
    }
    val url = product.photo_id?.let { BuildConfig.API_URL + "files/$it" }
        ?: if (product.sample_photo == "crab") crabPhoto else "https://www.themealdb.com/images/ingredients/$ingredient.png"
    var failed by remember(url) { mutableStateOf(false) }
    Box(modifier.clip(curve).background(Color(0xFFE5F2F2)),contentAlignment = Alignment.Center) {
        if (failed) Icon(Icons.Outlined.SetMeal,"Foto tidak tersedia",tint = Sea,modifier = Modifier.size(42.dp))
        else AsyncImage(ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).build(),
            contentDescription = product.name,modifier = Modifier.fillMaxSize(),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop, onError = { failed = true })
    }
}
