package com.bengosborn.distractoff.lib.blocking

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.room.Room
import com.bengosborn.distractoff.MainActivity
import com.bengosborn.distractoff.R
import com.bengosborn.distractoff.lib.AndroidAppsProvider
import com.bengosborn.distractoff.lib.Blocked
import com.bengosborn.distractoff.lib.PackageName
import com.bengosborn.distractoff.lib.SystemClock
import com.bengosborn.distractoff.lib.blockgroupsstore.DistractOffDatabase
import com.bengosborn.distractoff.lib.blockgroupsstore.RoomBlockGroupsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class BlockingForegroundService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()

        createNotificationChannel()
        startForeground(
            BLOCKING_NOTIFICATION_ID,
            createNotification()
        )

        scope.launch {
            pollBlockedApps()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private suspend fun pollBlockedApps() {
        val clock = SystemClock()
        val appsProvider = AndroidAppsProvider(applicationContext, clock)
        val database = Room.databaseBuilder(
            applicationContext,
            DistractOffDatabase::class.java,
            "distractoff.db"
        ).build()
        val blockGroupsStore = RoomBlockGroupsStore(database)
        val currentAppPackageName = appsProvider.getCurrentApp().packageName

        while (scope.isActive) {
            val foregroundPackageName = appsProvider.getForegroundPackageName()

            if (
                foregroundPackageName != null &&
                foregroundPackageName != currentAppPackageName &&
                Blocked.isPackageBlocked(
                    packageName = foregroundPackageName,
                    blockGroupsStore = blockGroupsStore,
                    clock = clock
                )
            ) {
                launchHomeScreen(foregroundPackageName)
            }

            delay(POLL_INTERVAL_MILLISECONDS)
        }
    }

    private fun launchHomeScreen(packageName: PackageName) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_BLOCKED_PACKAGE_NAME, packageName.value)
        }

        startActivity(intent)
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, BLOCKING_NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("DistractOff is active")
            .setContentText("Blocked apps are being monitored.")
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val notificationManager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            BLOCKING_NOTIFICATION_CHANNEL_ID,
            "Active blocking",
            NotificationManager.IMPORTANCE_LOW
        )

        notificationManager.createNotificationChannel(channel)
    }

    companion object {
        private const val BLOCKING_NOTIFICATION_CHANNEL_ID = "blocking"
        private const val BLOCKING_NOTIFICATION_ID = 1
        private const val POLL_INTERVAL_MILLISECONDS = 1_000L
        private const val EXTRA_BLOCKED_PACKAGE_NAME = "blockedPackageName"

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context.applicationContext,
                Intent(context.applicationContext, BlockingForegroundService::class.java)
            )
        }
    }
}
