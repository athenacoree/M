package com.example.ble

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AuraLinkBleService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var broadcastJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        AuraLinkContainer.init(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            AuraLinkContainer.bleEngine.stopAdvertising()
            AuraLinkContainer.wifiDirectEngine.stop()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val initialNotification = buildNotification("Sincronizando estado autónomo…")
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    initialNotification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
                )
            } else {
                startForeground(NOTIFICATION_ID, initialNotification)
            }
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }

        startAutonomousLoop()
        return START_STICKY
    }

    private fun startAutonomousLoop() {
        broadcastJob?.cancel()
        broadcastJob =
            serviceScope.launch {
                combine(
                    AuraLinkContainer.localPulseFlow(),
                    AuraLinkContainer.preferencesRepository.preferencesFlow,
                ) { pulse, prefs ->
                    pulse to prefs
                }.collectLatest { (pulse, prefs) ->
                    if (!prefs.autoShareEnabled) {
                        AuraLinkContainer.bleEngine.stopAdvertising()
                        AuraLinkContainer.wifiDirectEngine.stop()
                        updateNotification("M en espera")
                        return@collectLatest
                    }

                    if (prefs.autoWifiDirectEnabled) {
                        AuraLinkContainer.wifiDirectEngine.start()
                    } else {
                        AuraLinkContainer.wifiDirectEngine.stop()
                    }

                    val bleName = BleProtocol.buildBleName(pulse)
                    val summary =
                        "$bleName · ${pulse.batteryPercent}% · ${pulse.effectiveApp.displayName} · ${pulse.effectiveAction.displayName}"
                    updateNotification(summary)

                    var sequence = 0
                    while (currentCoroutineContext().isActive) {
                        AuraLinkContainer.bleEngine.startOrUpdateAdvertisingSequence(
                            pulse = pulse,
                            sequenceIndex = sequence,
                            renameAdapter = prefs.renameSystemBluetoothAdapter,
                        )
                        sequence = (sequence + 1) % 2
                        delay(1150L)
                    }
                }
            }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel =
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.service_notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = getString(R.string.service_notification_text)
                    setShowBadge(false)
                }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(contentText: String): Notification {
        val openIntent =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.service_notification_title))
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .build()
    }

    private fun updateNotification(contentText: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(contentText))
    }

    override fun onDestroy() {
        broadcastJob?.cancel()
        AuraLinkContainer.bleEngine.stopAdvertising()
        AuraLinkContainer.wifiDirectEngine.stop()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "auralink_ble_live"
        private const val NOTIFICATION_ID = 1042
        private const val ACTION_STOP = "com.example.ble.ACTION_STOP_BROADCAST"

        fun start(context: Context) {
            val intent = Intent(context, AuraLinkBleService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AuraLinkBleService::class.java))
        }
    }
}
