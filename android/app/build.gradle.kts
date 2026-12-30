plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.example.seacart"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.example.seacart"
        minSdk = 26
        targetSdk = 35
        val server = providers.gradleProperty("SEACART_API_URL")
            .getOrElse("https://10.0.2.2:3000/api/").trimEnd('/') + "/"
        require(server.startsWith("https://")) { "Alamat API SeaCart harus menggunakan HTTPS." }
        buildConfigField("String", "API_URL", "\"$server\"")
        versionCode = 3
        versionName = "1.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        getByName("debug") {
            // Memungkinkan Run dari Android Studio berdampingan dengan APK demo.
            applicationIdSuffix = ".mysql80"
        }
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.navigation)
    implementation(libs.androidx.lifecycle.compose)
    implementation(libs.androidx.viewmodel.compose)
    implementation(libs.androidx.icons)
    implementation(libs.serialization)
    implementation(libs.retrofit)
    implementation(libs.gson.converter)
    implementation(libs.okhttp.logging)
    implementation(libs.coil)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// API dan aplikasi dapat diunduh ke folder berbeda di komputer yang sama.
val profileDir = providers.environmentVariable("LOCALAPPDATA")
    .orElse(providers.systemProperty("user.home").map { "$it/.local/share" })
val localCertificate = tasks.register("localCertificate") {
    val source = file("${profileDir.get()}/SeaCart0278/https/seacart_local.pem")
    val target = file("src/debug/res/raw/seacart_local.pem")
    inputs.files(source)
    outputs.file(target)
    doLast {
        if (!source.isFile) {
            throw GradleException("Jalankan Mulai-SeaCart.cmd di proyek API, tunggu SeaCart siap, lalu tekan Run lagi.")
        }
        target.parentFile.mkdirs()
        source.copyTo(target, overwrite = true)
    }
}
tasks.matching { it.name == "preDebugBuild" }.configureEach { dependsOn(localCertificate) }
