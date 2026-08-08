package com.meshaid.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import com.meshaid.app.ui.theme.ThemeManager
import com.meshaid.app.ui.theme.MeshAidTheme
import com.meshaid.app.ui.theme.AppTheme
import com.meshaid.app.ui.navigation.MeshAidNavigation
import com.meshaid.app.ui.screens.onboarding.OnboardingScreen
import com.meshaid.mesh.routing.MeshRouter
import com.meshaid.mesh.service.MeshService
import com.meshaid.transport.api.Transport
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Main Activity for MeshAid.
 *
 * Shows the onboarding flow on first launch, then the main
 * navigation with Chat / SOS / Map / Peers tabs.
 *
 * Starts the mesh foreground service after onboarding completes.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var meshRouter: MeshRouter

    @Inject
    lateinit var transports: List<@JvmSuppressWildcards Transport>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        ThemeManager.init(applicationContext)

        setContent {
            val selectedTheme by ThemeManager.theme.collectAsState()
            MeshAidTheme(theme = selectedTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MeshAidApp(
                        isFirstLaunch = isFirstLaunch(),
                        onOnboardingComplete = {
                            markOnboardingComplete()
                            startMeshService()
                        }
                    )
                }
            }
        }

        // Start mesh service if already onboarded
        if (!isFirstLaunch()) {
            startMeshService()
        }
    }

    private fun startMeshService() {
        val serviceIntent = MeshService.startIntent(this)

        // Set up the service with our injected dependencies
        // In a full implementation, the service would use Hilt injection too
        // For MVP, we pass them through a companion object pattern
        MeshServiceBridge.meshRouter = meshRouter
        MeshServiceBridge.transports = transports

        startForegroundService(serviceIntent)
    }

    private fun isFirstLaunch(): Boolean {
        val prefs = getSharedPreferences("meshaid_identity", Context.MODE_PRIVATE)
        return !prefs.contains("fingerprint")
    }

    private fun markOnboardingComplete() {
        // Fingerprint is set during identity generation in OnboardingViewModel
        // This is just a backup check
    }
}

/**
 * Bridge for passing dependencies to the MeshService.
 * In a full implementation, the service would use Hilt's @AndroidEntryPoint.
 * This is a pragmatic MVP approach.
 */
object MeshServiceBridge {
    var meshRouter: MeshRouter? = null
    var transports: List<Transport> = emptyList()
}

@Composable
fun MeshAidApp(
    isFirstLaunch: Boolean,
    onOnboardingComplete: () -> Unit
) {
    var showOnboarding by remember { mutableStateOf(isFirstLaunch) }

    if (showOnboarding) {
        OnboardingScreen(
            onComplete = {
                showOnboarding = false
                onOnboardingComplete()
            }
        )
    } else {
        MeshAidNavigation()
    }
}
