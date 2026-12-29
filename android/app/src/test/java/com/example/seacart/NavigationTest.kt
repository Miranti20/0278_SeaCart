package com.example.seacart

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun registrationAndBack() {
        compose.onNodeWithText("Masuk").assertIsNotEnabled()
        compose.onNodeWithText("Belum punya akun? Daftar").performScrollTo().performClick()
        compose.onNodeWithText("Buat akun").assertIsDisplayed()
        compose.onNodeWithText("Daftar").assertIsNotEnabled()
        compose.onNodeWithText("Sudah punya akun? Masuk").performScrollTo().performClick()
        compose.onNodeWithText("Masuk ke SeaCart").assertIsDisplayed()
    }
}
