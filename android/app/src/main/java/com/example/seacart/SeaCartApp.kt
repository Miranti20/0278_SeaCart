package com.example.seacart

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.request.CachePolicy
import com.example.seacart.data.*

class SeaCartApp : Application(), ImageLoaderFactory {
    private val sessions by lazy { SessionManager(this) }
    private val network by lazy { Network(sessions) }
    val account by lazy { AccountRepository(sessions, network) }
    val shop by lazy { ShopRepository(this, network.api) }
    val receipts by lazy { LocalReceiptStorage(this, sessions) }

    override fun newImageLoader() = ImageLoader.Builder(this)
        .okHttpClient(network.client)
        .diskCachePolicy(CachePolicy.DISABLED)
        .build()
}
