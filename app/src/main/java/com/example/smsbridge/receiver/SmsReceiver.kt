package com.example.smsbridge.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import androidx.work.BackoffPolicy
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.smsbridge.data.ConfigRepository
import com.example.smsbridge.worker.ForwardSmsWorker
import java.util.concurrent.TimeUnit

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val config = ConfigRepository(context).load()
        if (!config.forwardingEnabled) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        val msg = messages.firstOrNull() ?: return

        val inputData = Data.Builder()
            .putString("sender", msg.originatingAddress ?: "未知")
            .putString("body", msg.messageBody ?: "")
            .putLong("timestamp", msg.timestampMillis)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<ForwardSmsWorker>()
            .setInputData(inputData)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                "forward_sms_${msg.timestampMillis}",
                ExistingWorkPolicy.KEEP,
                workRequest
            )
    }
}
