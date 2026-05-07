package com.example.smsbridge.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.smsbridge.data.ConfigRepository
import com.example.smsbridge.mail.SmsData
import com.example.smsbridge.mail.SmtpSender

class ForwardSmsWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val sender = inputData.getString("sender") ?: return Result.failure()
        val body = inputData.getString("body") ?: return Result.failure()
        val timestamp = inputData.getLong("timestamp", System.currentTimeMillis())

        val config = ConfigRepository(applicationContext).load()
        if (!config.forwardingEnabled) return Result.success()

        val smsData = SmsData(sender, body, timestamp)
        return SmtpSender.send(config, smsData)
            .fold(
                onSuccess = { Result.success() },
                onFailure = { Result.retry() }
            )
    }
}
