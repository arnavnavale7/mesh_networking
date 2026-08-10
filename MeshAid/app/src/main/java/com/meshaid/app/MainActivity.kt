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
import com.meshaid.mesh.service.MeshServiceBridge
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
        try {
            val serviceIntent = MeshService.startIntent(this)

            MeshServiceBridge.meshRouter = meshRouter
            MeshServiceBridge.transports = transports

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Failed to start MeshService: ${e.message}", e)
        }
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
