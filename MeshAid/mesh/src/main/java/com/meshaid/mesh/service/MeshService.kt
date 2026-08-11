package com.meshaid.mesh.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.meshaid.core.util.Constants
import com.meshaid.mesh.routing.MeshRouter
import com.meshaid.transport.api.Transport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps the mesh relay running even when
 * the app is in the background.
 *
 * Required because:
 * - BLE scanning/advertising needs continuous execution
 * - Android Doze mode kills background services aggressively
 * - OEM battery optimizers (Xiaomi, Oppo, Vivo) are even more aggressive
 *
 * Displays a persistent notification showing mesh status (connected peers,
 * messages relayed, etc.) so the user knows it's running.
 */
class MeshService : Service() {

    companion object {
        private const val TAG = "MeshService"

        const val ACTION_START = "com.meshaid.mesh.START"
        const val ACTION_STOP = "com.meshaid.mesh.STOP"

        /** Get an intent to start the mesh service */
        fun startIntent(context: Context): Intent {
            return Intent(context, MeshService::class.java).apply {
                action = ACTION_START
            }
        }

        /** Get an intent to stop the mesh service */
        fun stopIntent(context: Context): Intent {
            return Intent(context, MeshService::class.java).apply {
                action = ACTION_STOP
            }
        }

        /** Check if the device is ignoring battery optimizations */
        fun isIgnoringBatteryOptimizations(context: Context): Boolean {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            return pm.isIgnoringBatteryOptimizations(context.packageName)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var batteryMonitorJob: Job? = null

    // These will be injected via the companion or set externally
    // In a full implementation, Hilt would inject these
    var meshRouter: MeshRouter? = null
    var transports: List<Transport> = emptyList()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "MeshService created")
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startMesh()
            ACTION_STOP -> stopMesh()
            else -> startMesh() // Default to starting
        }

        // Restart if killed by the system
        return START_STICKY
    }

    private fun startMesh() {
        Log.d(TAG, "Starting mesh relay")

        // Pull injected dependencies from the bridge set by MainActivity.
        // MeshService is not yet a Hilt @AndroidEntryPoint, so dependencies are
        // passed via MeshServiceBridge (both fields are @Volatile).
        val bridgeTransports = MeshServiceBridge.transports
        val bridgeRouter     = MeshServiceBridge.meshRouter

        if (bridgeTransports.isNotEmpty()) {
            transports = bridgeTransports
        }
        if (bridgeRouter != null) {
            meshRouter = bridgeRouter
        }


        Log.d(TAG, "Bridge transports: ${transports.size}, router: ${meshRouter != null}")

        // Start as foreground service with persistent notification
        val notification = buildNotification("Mesh relay active", "Scanning for nearby devices…")
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                startForeground(
                    Constants.FOREGROUND_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                )
            } else {
                startForeground(Constants.FOREGROUND_NOTIFICATION_ID, notification)
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException on startForeground connectedDevice type: ${e.message}")
            try {
                startForeground(Constants.FOREGROUND_NOTIFICATION_ID, notification)
            } catch (e2: Exception) {
                Log.e(TAG, "Fallback startForeground failed: ${e2.message}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start foreground service: ${e.message}")
        }

        // Start all transports
        // Stop any previously-started transports first so they can retry
        // (handles the case where service started before permissions were granted)
        if (transports.isEmpty()) {
            Log.e(TAG, "No transports available — BLE/Wi-Fi advertising and scanning will NOT start")
        }
        for (transport in transports) {
            try {
                transport.stop()
            } catch (e: Exception) {
                // Ignore stop errors
            }
        }
        for (transport in transports) {
            if (transport.isAvailable() && transport.isEnabled()) {
                try {
                    transport.start()
                    Log.d(TAG, "Started transport: ${transport.type}")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to start transport ${transport.type}: ${e.message}", e)
                }
            } else {
                Log.w(TAG, "Transport ${transport.type} not available or not enabled " +
                    "(available=${transport.isAvailable()}, enabled=${transport.isEnabled()})")
            }
        }

        // Start the mesh router
        meshRouter?.start()
        if (meshRouter == null) {
            Log.e(TAG, "MeshRouter is null — peer message routing disabled")
        }

        // Start battery monitoring for duty cycle adaptation
        startBatteryMonitoring()
    }

    private fun stopMesh() {
        Log.d(TAG, "Stopping mesh relay")

        batteryMonitorJob?.cancel()
        meshRouter?.stop()

        for (transport in transports) {
            transport.stop()
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /**
     * Monitor battery state and update transport duty cycles accordingly.
     */
    private fun startBatteryMonitoring() {
        batteryMonitorJob = scope.launch {
            while (isActive) {
                val batteryStatus = getBatteryStatus()
                for (transport in transports) {
                    transport.updateDutyCycle(
                        batteryStatus.first,
                        batteryStatus.second
                    )
                }

                // Update notification with battery info
                updateNotification(batteryStatus.first, batteryStatus.second)

                delay(60_000) // Check every minute
            }
        }
    }

    /**
     * Get current battery percentage and charging state.
     */
    private fun getBatteryStatus(): Pair<Int, Boolean> {
        val batteryIntent = registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) (level * 100 / scale) else 50

        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        return Pair(percent, isCharging)
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            Constants.NOTIFICATION_CHANNEL_ID,
            "Mesh Relay",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps the mesh relay running to connect you with nearby devices"
            setShowBadge(false)
        }

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildNotification(title: String, text: String): Notification {
        // Intent to open the app when notification is tapped
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName) ?: Intent()
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, Constants.NOTIFICATION_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // Placeholder icon for MVP
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification(batteryPercent: Int, isCharging: Boolean) {
        val chargingText = if (isCharging) "⚡ Charging" else "🔋 $batteryPercent%"
        val modeText = when {
            isCharging -> "Active scanning"
            batteryPercent > 50 -> "Normal scanning"
            batteryPercent > 20 -> "Reduced scanning"
            else -> "Low-power scanning"
        }

        val notification = buildNotification(
            "MeshAid Relay — $chargingText",
            "$modeText • Connecting you to nearby devices"
        )

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(Constants.FOREGROUND_NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
        Log.d(TAG, "MeshService destroyed")
    }
}
