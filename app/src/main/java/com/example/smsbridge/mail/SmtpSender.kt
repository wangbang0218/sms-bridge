package com.example.smsbridge.mail

import android.util.Log
import com.example.smsbridge.data.SmtpConfig
import com.sun.mail.smtp.SMTPSendFailedException
import jakarta.mail.AuthenticationFailedException
import jakarta.mail.Authenticator
import jakarta.mail.Message
import jakarta.mail.MessagingException
import jakarta.mail.PasswordAuthentication
import jakarta.mail.Session
import jakarta.mail.Transport
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties

data class SmsData(
    val sender: String,
    val body: String,
    val timestamp: Long
)

object SmtpSender {

    private const val TAG = "SmtpSender"

    suspend fun send(config: SmtpConfig, sms: SmsData): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val props = Properties().apply {
                    put("mail.smtp.host", config.host)
                    put("mail.smtp.port", config.port.toString())
                    put("mail.smtp.auth", "true")
                    put("mail.smtp.socketFactory.port", config.port.toString())
                    put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory")
                    put("mail.smtp.socketFactory.fallback", "false")
                    put("mail.smtp.auth.mechanisms", "LOGIN")
                }

                val session = Session.getInstance(props, object : Authenticator() {
                    override fun getPasswordAuthentication(): PasswordAuthentication {
                        return PasswordAuthentication(config.username, config.password)
                    }
                })

                val message = MimeMessage(session).apply {
                    setFrom(InternetAddress(config.username))
                    setRecipient(Message.RecipientType.TO, InternetAddress(config.targetEmail))
                    subject = "[SMS Bridge] ${sms.sender} — ${formatTime(sms.timestamp)}"
                    setText(buildBody(sms))
                }

                Transport.send(message)
            }.fold(
                onSuccess = { Result.success(Unit) },
                onFailure = { e ->
                    Log.e(TAG, "SMTP send failed", e)
                    val msg = when (e) {
                        is AuthenticationFailedException ->
                            "认证失败: ${e.message}。请确认邮箱账号和授权码正确。"
                        is SMTPSendFailedException ->
                            "SMTP 错误(${e.returnCode}): ${e.message}"
                        is MessagingException ->
                            "邮件异常: ${e.message}"
                        else ->
                            "发送失败: ${e.message}"
                    }
                    Result.failure(RuntimeException(msg))
                }
            )
        }

    private fun formatTime(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    private fun buildBody(sms: SmsData): String = buildString {
        appendLine("发件人: ${sms.sender}")
        appendLine("时间:   ${formatTime(sms.timestamp)}")
        appendLine("---")
        append(sms.body)
    }
}
