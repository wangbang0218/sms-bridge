package com.example.smsbridge.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SmtpConfig(
    val host: String = "smtp.163.com",
    val port: Int = 465,
    val username: String = "",
    val password: String = "",
    val targetEmail: String = "",
    val forwardingEnabled: Boolean = false
)

class ConfigRepository(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "sms_bridge_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val _config = MutableStateFlow(load())
    val config = _config.asStateFlow()

    fun load(): SmtpConfig {
        val p = prefs
        return SmtpConfig(
            host = p.getString("host", "smtp.163.com") ?: "smtp.163.com",
            port = p.getInt("port", 465),
            username = p.getString("username", "") ?: "",
            password = p.getString("password", "") ?: "",
            targetEmail = p.getString("target_email", "") ?: "",
            forwardingEnabled = p.getBoolean("forwarding_enabled", false)
        )
    }

    fun save(config: SmtpConfig) {
        prefs.edit()
            .putString("host", config.host)
            .putInt("port", config.port)
            .putString("username", config.username)
            .putString("password", config.password)
            .putString("target_email", config.targetEmail)
            .putBoolean("forwarding_enabled", config.forwardingEnabled)
            .apply()
        _config.value = config
    }
}
