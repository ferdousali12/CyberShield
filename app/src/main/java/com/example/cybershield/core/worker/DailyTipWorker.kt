package com.example.cybershield.core.worker

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.cybershield.MainActivity
import com.example.cybershield.R

class DailyTipWorker(appContext: Context, workerParams: WorkerParameters) : Worker(appContext, workerParams) {
    @SuppressLint("MissingPermission")
    override fun doWork(): Result {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return Result.success()
            }
        }

        val tips = listOf(
            "Always inspect sender addresses and HTTPS certificates before entering sensitive credentials.",
            "Never reuse passwords across multiple services; use a password manager instead.",
            "Enable Two-Factor Authentication (2FA) on all financial and social media accounts.",
            "Avoid conducting banking transactions on unsecured public Wi-Fi networks.",
            "Verify QR code destinations before entering payment or login info."
        )
        val tip = tips.random()

        val channelId = "daily_security_tip_channel"
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Daily Security Tip",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily security alerts and best practice reminders"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle("CyberShield Daily Security Tip")
            .setContentText(tip)
            .setStyle(NotificationCompat.BigTextStyle().bigText(tip))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1001, notification)
        return Result.success()
    }
}
