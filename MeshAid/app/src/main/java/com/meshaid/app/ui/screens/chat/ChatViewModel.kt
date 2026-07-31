package com.meshaid.app.ui.screens.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meshaid.core.crypto.CryptoManager
import com.meshaid.core.database.dao.MessageDao
import com.meshaid.core.database.dao.PeerDao
import com.meshaid.core.database.entity.MessageEntity
import com.meshaid.core.database.entity.PeerEntity
import com.meshaid.core.model.MessageType
import com.meshaid.mesh.routing.MeshRouter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatConversation(
    val peerFingerprint: String,
    val peerName: String,
    val lastMessage: String,
    val lastMessageTime: Long,
    val unreadCount: Int = 0
)

data class ChatMessage(
    val id: String,
    val text: String,
    val timestamp: Long,
    val isMine: Boolean,
    val isDelivered: Boolean = false,
    val isAcknowledged: Boolean = false
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val messageDao: MessageDao,
    private val peerDao: PeerDao,
    private val meshRouter: MeshRouter,
    private val cryptoManager: CryptoManager
) : ViewModel() {

    val myFingerprint: String get() = cryptoManager.getOwnFingerprint()

    /** All known peers for starting new conversations */
    val knownPeers: StateFlow<List<PeerEntity>> = peerDao.getAllPeers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Active conversations list */
    val conversations: StateFlow<List<ChatConversation>> = messageDao.getDeliveredMessages()
        .map { messages ->
            messages
                .filter { it.type == MessageType.CHAT.value && it.destination != null }
                .groupBy { msg ->
                    val senderFp = cryptoManager.fingerprint(msg.senderPubKey)
                    if (senderFp == myFingerprint) msg.destination!! else senderFp
                }
                .map { (peerFp, msgs) ->
                    val lastMsg = msgs.maxByOrNull { it.createdAt }
                    ChatConversation(
                        peerFingerprint = peerFp,
                        peerName = "Device ${peerFp.take(6)}",
                        lastMessage = lastMsg?.payload?.decodeToString() ?: "",
                        lastMessageTime = lastMsg?.createdAt ?: 0
                    )
                }
                .sortedByDescending { it.lastMessageTime }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Currently selected chat
    private val _selectedPeer = MutableStateFlow<String?>(null)
    val selectedPeer: StateFlow<String?> = _selectedPeer.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    /**
     * Select a peer to open their chat.
     */
    fun selectPeer(peerFingerprint: String) {
        _selectedPeer.value = peerFingerprint
        loadChatMessages(peerFingerprint)
    }

    /**
     * Load chat history with a specific peer.
     */
    private fun loadChatMessages(peerFingerprint: String) {
        viewModelScope.launch {
            messageDao.getChatMessages(peerFingerprint, myFingerprint)
                .collect { entities ->
                    _chatMessages.value = entities.map { entity ->
                        val senderFp = cryptoManager.fingerprint(entity.senderPubKey)
                        ChatMessage(
                            id = entity.id,
                            text = entity.payload.decodeToString(),
                            timestamp = entity.createdAt,
                            isMine = senderFp == myFingerprint,
                            isDelivered = true
                        )
                    }
                }
        }
    }

    /**
     * Send a chat message to the selected peer.
     */
    fun sendMessage(text: String) {
        val destination = _selectedPeer.value ?: return
        if (text.isBlank()) return

        viewModelScope.launch {
            meshRouter.sendMessage(
                messageType = MessageType.CHAT,
                payload = text.toByteArray(Charsets.UTF_8),
                destination = destination
            )
        }
    }
}
