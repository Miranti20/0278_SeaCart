package com.example.seacart.ui

import android.util.Patterns
import java.time.LocalDate

internal object InputRules {
    fun text(value: String, limit: Int, optional: Boolean = false): String? = when {
        !optional && value.isBlank() -> "Wajib diisi."
        value.trim().length > limit -> "Maksimal $limit karakter."
        else -> null
    }

    fun amount(value: String, min: Int, max: Int): String? = when {
        value.isBlank() -> "Wajib diisi."
        !value.matches(Regex("[0-9]+")) || value.toIntOrNull()?.let { it in min..max } != true ->
            "Masukkan angka bulat $min sampai $max tanpa titik atau koma."
        else -> null
    }

    fun phone(value: String) = if (value.matches(Regex("[+]?[0-9]{8,15}"))) null
        else "Isi 8–15 digit tanpa spasi. Tanda + boleh di awal."
    fun email(value: String) = text(value,190) ?: if (Patterns.EMAIL_ADDRESS.matcher(value.trim()).matches())
        null else "Gunakan format nama@contoh.com."
    fun password(value: String) = when {
        value.trim().length < 8 -> "Gunakan minimal 8 karakter."
        value.toByteArray().size > 72 -> "Kata sandi terlalu panjang (maksimal 72 byte)."
        else -> null
    }
    fun date(value: String) = if (value.isBlank() || runCatching { LocalDate.parse(value) }.isSuccess)
        null else "Masukkan tanggal yang valid, misalnya 2026-12-30."
    fun coordinate(value: String, max: Int) = if (value.matches(Regex("-?[0-9]+([.][0-9]+)?")) &&
        value.toDoubleOrNull()?.let { it in -max.toDouble()..max.toDouble() } == true)
        null else "Isi koordinat dari -$max sampai $max."
}
