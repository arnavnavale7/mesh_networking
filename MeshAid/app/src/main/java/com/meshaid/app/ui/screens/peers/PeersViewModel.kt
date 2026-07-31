package com.meshaid.app.ui.screens.peers

import androidx.lifecycle.ViewModel
import com.meshaid.core.database.dao.PeerDao
import com.meshaid.core.database.entity.PeerEntity
import com.meshaid.transport.api.Transport
import com.meshaid.transport.api.TransportPeer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PeersState(
    val nearbyPeers: List<TransportPeer> = emptyList(),
    val meshActive: Boolean = false
)

@HiltViewModel
class PeersViewModel @Inject constructor(
    private val peerDao: PeerDao,
    private val transports: List<@JvmSuppressWildcards Transport>
) : ViewModel() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _nearbyPeers = MutableStateFlow<List<TransportPeer>>(emptyList())
    val nearbyPeers: StateFlow<List<TransportPeer>> = _nearbyPeers.asStateFlow()

    /** Known peers from database (historically seen) */
    val knownPeers: StateFlow<List<PeerEntity>> = peerDao.getAllPeers()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Collect discovered peers from all transports
        for (transport in transports) {
            scope.launch {
                transport.discoveredPeers.collect { peers ->
                    val allPeers = mutableListOf<TransportPeer>()
                    for (t in transports) {
                        allPeers.addAll(t.discoveredPeers.value)
                    }
                    _nearbyPeers.value = allPeers.distinctBy { it.address }
                }
            }
        }
    }
}
