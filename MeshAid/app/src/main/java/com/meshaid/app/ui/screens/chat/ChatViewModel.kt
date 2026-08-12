package com.meshaid.app.ui.screens.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meshaid.core.crypto.CryptoManager
import com.meshaid.core.database.dao.MessageDao
import com.meshaid.core.database.dao.PeerDao
import com.meshaid.core.database.entity.MessageEntity
import com.meshaid.core.database.entity.PeerEntity
import com.meshaid.core.model.MessageType
import com.meshaid.mesh.routing.DeliveryStatus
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
    val isAcknowledged: Boolean = false,
    val deliveryStatus: DeliveryStatus = DeliveryStatus.QUEUED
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

    /** Active conversations list — enriched with display names from peer DB */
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
                    // Look up display name from peer database
                    val peerName = knownPeers.value
                        .firstOrNull { it.fingerprint == peerFp }
                        ?.displayName
                        ?: "Device ${peerFp.take(6)}"
                    ChatConversation(
                        peerFingerprint = peerFp,
                        peerName = peerName,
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

    init {
        // Subscribe to live incoming messages from the mesh
        viewModelScope.launch {
            meshRouter.localMessages.collect { envelope ->
                if (envelope.messageType == MessageType.CHAT) {
                    val senderFp = cryptoManager.fingerprint(envelope.senderPubKey)
                    val currentPeer = _selectedPeer.value

                    // If we're currently viewing this chat, add the message immediately
                    if (currentPeer != null &&
                        (senderFp == currentPeer || envelope.destination == currentPeer)
                    ) {
                        val newMessage = ChatMessage(
                            id = envelope.id,
                            text = envelope.payload.decodeToString(),
                            timestamp = envelope.createdAt,
                            isMine = senderFp == myFingerprint,
                            isDelivered = true,
                            deliveryStatus = DeliveryStatus.DELIVERED
                        )
                        // Avoid duplicates
                        val current = _chatMessages.value
                        if (current.none { it.id == newMessage.id }) {
                            _chatMessages.value = current + newMessage
                        }
                    }
                }
            }
        }

        // Subscribe to delivery status updates
        viewModelScope.launch {
            meshRouter.deliveryUpdates.collect { update ->
                val current = _chatMessages.value
                _chatMessages.value = current.map { msg ->
                    if (msg.id == update.messageId) {
                        msg.copy(
                            deliveryStatus = update.status,
                            isDelivered = update.status >= DeliveryStatus.SENT,
                            isAcknowledged = update.status == DeliveryStatus.ACKNOWLEDGED
                        )
                    } else msg
                }
            }
        }
    }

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
                    val statuses = meshRouter.messageStatuses.value
                    _chatMessages.value = entities
                        .filter { entity ->
                            val senderFp = cryptoManager.fingerprint(entity.senderPubKey)
                            (senderFp == myFingerprint && (entity.destination == peerFingerprint || entity.destination == null)) ||
                            (senderFp == peerFingerprint && (entity.destination == myFingerprint || entity.destination == null)) ||
                            (entity.destination == peerFingerprint)
                        }
                        .map { entity ->
                            val senderFp = cryptoManager.fingerprint(entity.senderPubKey)
                            val isMine = senderFp == myFingerprint
                            val status = statuses[entity.id] ?: if (isMine) DeliveryStatus.SENT else DeliveryStatus.DELIVERED
                            ChatMessage(
                                id = entity.id,
                                text = entity.payload.decodeToString(),
                                timestamp = entity.createdAt,
                                isMine = isMine,
                                isDelivered = status >= DeliveryStatus.SENT,
                                isAcknowledged = status == DeliveryStatus.ACKNOWLEDGED,
                                deliveryStatus = status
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
            val envelope = meshRouter.sendMessage(
                messageType = MessageType.CHAT,
                payload = text.toByteArray(Charsets.UTF_8),
                destination = destination
            )

            // Optimistically add the message to the UI immediately
            val status = meshRouter.messageStatuses.value[envelope.id] ?: DeliveryStatus.QUEUED
            val newMsg = ChatMessage(
                id = envelope.id,
                text = text,
                timestamp = envelope.createdAt,
                isMine = true,
                isDelivered = status >= DeliveryStatus.SENT,
                deliveryStatus = status
            )
            val current = _chatMessages.value
            if (current.none { it.id == newMsg.id }) {
                _chatMessages.value = current + newMsg
            }
        }
    }
}
