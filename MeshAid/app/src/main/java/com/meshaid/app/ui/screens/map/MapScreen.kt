package com.meshaid.app.ui.screens.map

import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.meshaid.app.ui.theme.DarkSurfaceVariant
import com.meshaid.app.ui.theme.TextSecondary
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.io.File

/**
 * Offline map screen using osmdroid.
 *
 * For MVP: uses osmdroid's built-in tile cache. In a production build,
 * this would load pre-downloaded MBTiles for fully offline use.
 * GPS overlay works without any network (standalone GPS receiver).
 */
@Composable
fun MapScreen(
    viewModel: MapViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    // Configure osmdroid
    val osmConfig = remember {
        Configuration.getInstance().apply {
            userAgentValue = "MeshAid/0.1"
            osmdroidBasePath = File(context.filesDir, "osmdroid")
            osmdroidTileCache = File(context.cacheDir, "osmdroid_tiles")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurfaceVariant)
                .padding(16.dp)
        ) {
            Column {
                Text(
                    text = "Map",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (state.hasLocation) {
                    Text(
                        text = "📍 ${String.format("%.4f", state.latitude)}, " +
                            String.format("%.4f", state.longitude),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    Text(
                        text = "📍 Acquiring GPS…",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                if (state.sosMarkers.isNotEmpty()) {
                    Text(
                        text = "🆘 ${state.sosMarkers.size} SOS beacon(s) nearby",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // Map
        Box(modifier = Modifier.weight(1f)) {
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
                            // Default to a central point
                            controller.setCenter(GeoPoint(20.5937, 78.9629)) // India center
                        }

                        // Add GPS location overlay
                        val locationOverlay = MyLocationNewOverlay(
                            GpsMyLocationProvider(ctx), this
                        )
                        locationOverlay.enableMyLocation()
                        locationOverlay.enableFollowLocation()
                        overlays.add(locationOverlay)
                    }
                },
                update = { mapView ->
                    // Update SOS markers
                    // Remove old SOS markers
                    mapView.overlays.removeAll { it is Marker && it.id?.startsWith("sos_") == true }

                    // Add current SOS markers
                    for (sosMarker in state.sosMarkers) {
                        val marker = Marker(mapView).apply {
                            id = "sos_${sosMarker.id}"
                            position = GeoPoint(sosMarker.latitude, sosMarker.longitude)
                            title = "🆘 SOS Signal"
                            snippet = if (sosMarker.message.isNotBlank())
                                sosMarker.message else "Emergency beacon"
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        }
                        mapView.overlays.add(marker)
                    }

                    // Center on location if available
                    if (state.hasLocation) {
                        mapView.controller.animateTo(
                            GeoPoint(state.latitude, state.longitude)
                        )
                    }

                    mapView.invalidate()
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Info bar
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "💡 Map tiles are cached for offline use. " +
                    "GPS works without any network connection.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
