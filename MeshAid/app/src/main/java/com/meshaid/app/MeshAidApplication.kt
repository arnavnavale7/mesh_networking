package com.meshaid.app

import android.app.Application
import android.content.Context
import android.util.Base64
import com.meshaid.core.crypto.CryptoManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application class for MeshAid.
 *
 * Initializes Hilt DI and restores the user's cryptographic identity
 * from shared preferences on startup.
 */
@HiltAndroidApp
class MeshAidApplication : Application() {

    @Inject
    lateinit var cryptoManager: CryptoManager

    override fun onCreate() {
        super.onCreate()
        restoreIdentity()
    }

    /**
     * Restore the keypair from SharedPreferences if it exists.
     * If not, the onboarding flow will generate a new one.
     */
    private fun restoreIdentity() {
        val prefs = getSharedPreferences("meshaid_identity", Context.MODE_PRIVATE)
        val pubKeyB64 = prefs.getString("public_key", null)
        val privKeyB64 = prefs.getString("private_key", null)

        if (pubKeyB64 != null && privKeyB64 != null) {
            try {
                val publicKeyBytes = Base64.decode(pubKeyB64, Base64.NO_WRAP)
                val privateKeyBytes = Base64.decode(privKeyB64, Base64.NO_WRAP)
                cryptoManager.restoreKeyPair(publicKeyBytes, privateKeyBytes)
            } catch (e: Exception) {
                // Key restoration failed — onboarding will regenerate
                android.util.Log.e("MeshAidApp", "Failed to restore identity", e)
            }
        }
    }
}
