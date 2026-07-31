package com.meshaid.app.di

import com.meshaid.core.crypto.CryptoManager
import com.meshaid.core.database.dao.MessageDao
import com.meshaid.core.database.dao.PeerDao
import com.meshaid.core.database.dao.SeenMessageDao
import com.meshaid.mesh.queue.MessageQueue
import com.meshaid.mesh.routing.MeshRouter
import com.meshaid.mesh.sync.SyncEngine
import com.meshaid.transport.api.Transport
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MeshModule {

    @Provides
    @Singleton
    fun provideSyncEngine(
        messageDao: MessageDao,
        seenMessageDao: SeenMessageDao,
        cryptoManager: CryptoManager
    ): SyncEngine {
        return SyncEngine(messageDao, seenMessageDao, cryptoManager)
    }

    @Provides
    @Singleton
    fun provideMessageQueue(
        messageDao: MessageDao,
        seenMessageDao: SeenMessageDao
    ): MessageQueue {
        return MessageQueue(messageDao, seenMessageDao)
    }

    @Provides
    @Singleton
    fun provideMeshRouter(
        messageDao: MessageDao,
        seenMessageDao: SeenMessageDao,
        peerDao: PeerDao,
        messageQueue: MessageQueue,
        syncEngine: SyncEngine,
        cryptoManager: CryptoManager,
        transports: List<@JvmSuppressWildcards Transport>
    ): MeshRouter {
        return MeshRouter(
            messageDao, seenMessageDao, peerDao,
            messageQueue, syncEngine, cryptoManager, transports
        )
    }
}
