package com.example

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.tim.basevpn.vpn.api.VpnApplicationsFilter
import com.tim.basevpn.vpn.api.VpnLogger
import com.tim.basevpn.vpn.api.VpnNotificationFactory
import com.tim.basevpn.vpn.api.VpnNotificationManager
import com.tim.basevpn.vpn.api.VpnNotificationState
import com.tim.basevpn.vpn.api.VpnStopCommand
import com.tim.openvpn.init.initializeOpenVpnLibrary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SecureVpnApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        val logger = SecureVpnFileLogger(this)
        val notificationFactory = SecureVpnNotificationFactory(this)
        val applicationsFilter = VpnApplicationsFilter.Disallowed {
            readExcludedPackages(this)
        }

        this.initializeOpenVpnLibrary(
            { logger.clearOldLogsIfLarge() },
            logger,
            notificationFactory,
            applicationsFilter
        )
    }

    companion object {
        const val EXCLUDED_APPS_FILE = "excluded_apps.txt"
        const val OPENVPN_LOG_FILE = "openvpn_runtime.log"
        private const val ACTION_DISCONNECT_VPN = "com.aistudio.securevpn.ACTION_DISCONNECT_VPN"

        fun readExcludedPackages(context: Context): Set<String> {
            return try {
                val file = File(context.filesDir, EXCLUDED_APPS_FILE)
                if (!file.exists()) return emptySet()
                file.readLines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
            } catch (_: Exception) {
                emptySet()
            }
        }

        fun writeExcludedPackages(context: Context, packages: Set<String>) {
            try {
                val file = File(context.filesDir, EXCLUDED_APPS_FILE)
                file.writeText(packages.joinToString("\n"))
            } catch (_: Exception) {
                // Ignore IO error
            }
        }

        fun readRecentLogs(context: Context, maxLines: Int = 120): List<String> {
            return try {
                val file = File(context.filesDir, OPENVPN_LOG_FILE)
                if (!file.exists()) return emptyList()
                val lines = file.readLines()
                if (lines.size <= maxLines) lines else lines.takeLast(maxLines)
            } catch (_: Exception) {
                emptyList()
            }
        }

        fun clearLogs(context: Context) {
            try {
                val file = File(context.filesDir, OPENVPN_LOG_FILE)
                if (file.exists()) file.writeText("")
            } catch (_: Exception) {
                // Ignore
            }
        }
    }
}

private class SecureVpnFileLogger(
    private val context: Context
) : VpnLogger {
    private val logFile = File(context.filesDir, SecureVpnApplication.OPENVPN_LOG_FILE)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    @Synchronized
    override fun log(level: VpnLogger.Level, tag: String, message: String, throwable: Throwable?) {
        val line = buildString {
            append(timeFormat.format(Date()))
            append(" [")
            append(level.name.first())
            append("] ")
            if (tag.isNotBlank()) {
                append(tag)
                append(": ")
            }
            append(message)
            if (throwable != null) {
                append(" (")
                append(throwable.message ?: throwable.javaClass.simpleName)
                append(")")
            }
        }
        when (level) {
            VpnLogger.Level.ERROR -> Log.e("SecureVPN-$tag", message, throwable)
            VpnLogger.Level.WARNING -> Log.w("SecureVPN-$tag", message, throwable)
            VpnLogger.Level.INFO -> Log.i("SecureVPN-$tag", message, throwable)
            else -> Log.d("SecureVPN-$tag", message, throwable)
        }
        try {
            logFile.appendText("$line\n")
        } catch (_: Exception) {
            // Ignore file write errors
        }
    }

    @Synchronized
    fun clearOldLogsIfLarge() {
        try {
            if (logFile.exists() && logFile.length() > 256_000L) {
                val tail = logFile.readLines().takeLast(150).joinToString("\n")
                logFile.writeText(if (tail.isNotEmpty()) "$tail\n" else "")
            }
        } catch (_: Exception) {
            // Ignore
        }
    }
}

private class SecureVpnNotificationFactory(
    private val appContext: Context
) : VpnNotificationFactory {
    override fun create(service: Service, stopCommand: VpnStopCommand): VpnNotificationManager {
        return SecureVpnNotificationManager(service, stopCommand, appContext)
    }
}

private class SecureVpnNotificationManager(
    private val service: Service,
    private val stopCommand: VpnStopCommand,
    private val appContext: Context
) : VpnNotificationManager {

    private val notificationManager =
        service.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private var currentState: VpnNotificationState = VpnNotificationState.IDLE
    private var receiverRegistered = false

    private val disconnectReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_STOP) {
                stopCommand.stop()
            }
        }
    }

    init {
        ensureChannel()
    }

    override fun startNotification() {
        registerStopReceiver()
        val notification = buildNotification(currentState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                service,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
            )
        } else {
            service.startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun updateNotification(notification: Notification) {
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    override fun updateNotificationForState(state: VpnNotificationState) {
        currentState = state
        if (state == VpnNotificationState.IDLE) {
            return
        }
        notificationManager.notify(NOTIFICATION_ID, buildNotification(state))
    }

    override fun stopNotification() {
        unregisterStopReceiver()
        ServiceCompat.stopForeground(service, ServiceCompat.STOP_FOREGROUND_REMOVE)
        notificationManager.cancel(NOTIFICATION_ID)
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                appContext.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = appContext.getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(state: VpnNotificationState): Notification {
        val openIntent = Intent(service, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            service,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(ACTION_STOP).setPackage(service.packageName)
        val stopPendingIntent = PendingIntent.getBroadcast(
            service,
            101,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val (title, text) = when (state) {
            VpnNotificationState.CONNECTING ->
                appContext.getString(R.string.notif_title_connecting) to
                    appContext.getString(R.string.notif_text_connecting)

            VpnNotificationState.CONNECTED ->
                appContext.getString(R.string.notif_title_connected) to
                    appContext.getString(R.string.notif_text_connected)

            VpnNotificationState.DISCONNECTING ->
                appContext.getString(R.string.notif_title_disconnecting) to
                    appContext.getString(R.string.subtitle_disconnecting)

            VpnNotificationState.IDLE ->
                appContext.getString(R.string.notif_title_idle) to
                    appContext.getString(R.string.notif_text_connecting)
        }

        return NotificationCompat.Builder(service, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(contentPendingIntent)
            .addAction(
                0,
                appContext.getString(R.string.notif_action_disconnect),
                stopPendingIntent
            )
            .build()
    }

    private fun registerStopReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter(ACTION_STOP)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            service.registerReceiver(disconnectReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            service.registerReceiver(disconnectReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun unregisterStopReceiver() {
        if (!receiverRegistered) return
        try {
            service.unregisterReceiver(disconnectReceiver)
        } catch (_: Exception) {
            // Ignore
        }
        receiverRegistered = false
    }

    companion object {
        private const val CHANNEL_ID = "securevpn_tunnel_channel"
        private const val NOTIFICATION_ID = 4091
        private const val ACTION_STOP = "com.aistudio.securevpn.ACTION_STOP_VPN"
    }
}
