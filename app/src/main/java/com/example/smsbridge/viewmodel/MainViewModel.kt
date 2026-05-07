package com.example.smsbridge.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.smsbridge.data.ConfigRepository
import com.example.smsbridge.data.SmtpConfig
import com.example.smsbridge.mail.SmsData
import com.example.smsbridge.mail.SmtpSender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = ConfigRepository(application)

    val config: StateFlow<SmtpConfig> = repo.config
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SmtpConfig())

    private val _testResult = MutableStateFlow<String?>(null)
    val testResult: StateFlow<String?> = _testResult.asStateFlow()

    private val _forwardingState = MutableStateFlow("等待短信...")
    val forwardingState: StateFlow<String> = _forwardingState.asStateFlow()

    fun updateHost(host: String) = apply { copy(host = host) }
    fun updatePort(port: String) {
        val p = port.toIntOrNull() ?: return
        apply { copy(port = p) }
    }
    fun updateUsername(username: String) = apply { copy(username = username) }
    fun updatePassword(password: String) = apply { copy(password = password) }
    fun updateTargetEmail(email: String) = apply { copy(targetEmail = email) }

    fun saveConfig(config: SmtpConfig) {
        repo.save(config)
    }

    fun toggleForwarding(enabled: Boolean) {
        apply { copy(forwardingEnabled = enabled) }
    }

    fun testSend() {
        val cfg = config.value
        viewModelScope.launch {
            _testResult.value = "发送中..."
            val testSms = SmsData(
                sender = "SMS Bridge 测试",
                body = "这是一封测试邮件，用于验证 SMTP 配置是否正确。",
                timestamp = System.currentTimeMillis()
            )
            val result = SmtpSender.send(cfg, testSms)
            _testResult.value = result.fold(
                onSuccess = { "测试邮件发送成功 ✓" },
                onFailure = { "发送失败: ${it.message}" }
            )
        }
    }

    fun clearTestResult() {
        _testResult.value = null
    }

    fun updateForwardingState(sender: String) {
        _forwardingState.value = "已转发来自 $sender 的短信"
    }

    private fun apply(transform: SmtpConfig.() -> SmtpConfig) {
        val newConfig = config.value.transform()
        repo.save(newConfig)
    }
}
