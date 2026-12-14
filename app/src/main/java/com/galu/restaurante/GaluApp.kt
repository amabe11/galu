package com.galu.restaurante

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import dagger.hilt.android.HiltAndroidApp
import okhttp3.OkHttpClient
import javax.inject.Inject
import javax.inject.Provider

@HiltAndroidApp
class GaluApp : Application(), SingletonImageLoader.Factory {
    @Inject
    lateinit var clienteWikipedia: Provider<OkHttpClient>

    override fun newImageLoader(context: Context): ImageLoader = ImageLoader.Builder(context)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { clienteWikipedia.get() })) }
        .build()
}
