package com.meshaid.app.di

import android.content.Context
import com.meshaid.transport.api.Transport
import com.meshaid.transport.ble.BleTransport
import com.meshaid.transport.wifidirect.WifiDirectTransport
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TransportModule {

    @Provides
    @Singleton
    fun provideBleTransport(@ApplicationContext context: Context): BleTransport {
        return BleTransport(context)
    }

    @Provides
    @Singleton
    fun provideWifiDirectTransport(@ApplicationContext context: Context): WifiDirectTransport {
        return WifiDirectTransport(context)
    }

    @Provides
    @Singleton
    fun provideTransports(
        ble: BleTransport,
        wifiDirect: WifiDirectTransport
    ): List<@JvmSuppressWildcards Transport> {
        return listOf(ble, wifiDirect)
    }
}
