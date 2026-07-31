package com.meshaid.app.di

import android.content.Context
import androidx.room.Room
import com.meshaid.core.crypto.CryptoManager
import com.meshaid.core.database.MeshAidDatabase
import com.meshaid.core.database.dao.MessageDao
import com.meshaid.core.database.dao.PeerDao
import com.meshaid.core.database.dao.SeenMessageDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MeshAidDatabase {
        return Room.databaseBuilder(
            context,
            MeshAidDatabase::class.java,
            MeshAidDatabase.DATABASE_NAME
        ).build()
    }

    @Provides
    fun provideMessageDao(db: MeshAidDatabase): MessageDao = db.messageDao()

    @Provides
    fun provideSeenMessageDao(db: MeshAidDatabase): SeenMessageDao = db.seenMessageDao()

    @Provides
    fun providePeerDao(db: MeshAidDatabase): PeerDao = db.peerDao()

    @Provides
    @Singleton
    fun provideCryptoManager(): CryptoManager = CryptoManager()
}
