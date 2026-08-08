package com.meshaid.app.ui.screens.map

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.meshaid.app.ui.theme.DarkSurfaceVariant
import com.meshaid.app.ui.theme.TextSecondary
import com.meshaid.app.ui.theme.SosRed
import com.meshaid.app.ui.theme.SafeGreen
import com.meshaid.app.ui.theme.WarningAmber
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.io.File

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    viewModel: MapViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    // Map filters state
    var showFilters by remember { mutableStateOf(false) }
    var filterResources by remember { mutableStateOf(true) }
    var filterHazards by remember { mutableStateOf(true) }
    var filterPeers by remember { mutableStateOf(true) }

    // Reference to mapView to center on current location
    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }

    // Configure osmdroid base paths
    val osmConfig = remember {
        Configuration.getInstance().apply {
            userAgentValue = "MeshAid/0.1"
            osmdroidBasePath = File(context.filesDir, "osmdroid")
            osmdroidTileCache = File(context.cacheDir, "osmdroid_tiles")
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. AndroidView wrapping osmdroid MapView
        AndroidView(
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(15.0)

                    // Set initial position
                    if (state.hasLocation) {
                        controller.setCenter(GeoPoint(state.latitude, state.longitude))
                    } else {
                        controller.setCenter(GeoPoint(20.5937, 78.9629)) // India center
                    }

                    // Add GPS location overlay
                    val locationOverlay = MyLocationNewOverlay(
                        GpsMyLocationProvider(ctx), this
                    )
                    locationOverlay.enableMyLocation()
                    locationOverlay.enableFollowLocation()
                    overlays.add(locationOverlay)

                    mapViewInstance = this
                }
            },
            update = { mapView ->
                // Clear old markers
                mapView.overlays.removeAll { it is Marker && it.id?.startsWith("sos_") == true }

                // Add active SOS beacons
                for (sosMarker in state.sosMarkers) {
                    val marker = Marker(mapView).apply {
                        id = "sos_${sosMarker.id}"
                        position = GeoPoint(sosMarker.latitude, sosMarker.longitude)
                        title = "🆘 SOS Emergency"
                        snippet = if (sosMarker.message.isNotBlank()) sosMarker.message else "Emergency beacon"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    mapView.overlays.add(marker)
                }

                mapView.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Offline Status Indicator Overlay (Top-Right)
        Card(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)),
            shape = RoundedCornerShape(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(SafeGreen, RoundedCornerShape(4.dp))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "OFFLINE MAP TILE CACHE ACTIVE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 3. Filter Layer Controls Overlay (Top-Left)
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
        ) {
            IconButton(
                onClick = { showFilters = !showFilters },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                ),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(imageVector = Icons.Default.FilterList, contentDescription = "Layers Filter")
            }

            if (showFilters) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "Map Layers", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LayerCheckboxRow("Resources", filterResources) { filterResources = it }
                        LayerCheckboxRow("Hazards/Alerts", filterHazards) { filterHazards = it }
                        LayerCheckboxRow("Peers", filterPeers) { filterPeers = it }
                    }
                }
            }
        }

        // 4. Map Legend Overlay (Bottom-Left)
        Card(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .width(160.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "Legend Keys", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LegendRow("SOS Active", SosRed)
                LegendRow("Hazard Zone", WarningAmber)
                LegendRow("Safe Shelter", SafeGreen)
            }
        }

        // 5. Floating Centering GPS Button (Bottom-Right)
        FloatingActionButton(
            onClick = {
                if (state.hasLocation && mapViewInstance != null) {
                    mapViewInstance?.controller?.animateTo(
                        GeoPoint(state.latitude, state.longitude)
                    )
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Icon(imageVector = Icons.Default.MyLocation, contentDescription = "Recenter Location")
        }

        // 6. Incomplete Features Empty-State Notice (Center-Bottom)
        if (filterResources || filterHazards) {
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 90.dp)
                    .width(320.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Safe shelters, water locations, and hazards will render here when reported by nearby nodes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LayerCheckboxRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.width(150.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall)
        Checkbox(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.size(32.dp))
    }
}

@Composable
private fun LegendRow(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(5.dp))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall)
    }
}
