package io.github.ehsannarmani.agentx.core.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.ehsannarmani.agentx.AiAgentApplication
import io.github.ehsannarmani.agentx.core.notification.AgentNotificationManager
import timber.log.Timber

class AgentForegroundService : Service() {

    private lateinit var notificationManager: AgentNotificationManager
    private var currentTitle: String = "AI Agent"

    companion object {
        const val ACTION_START = "io.github.ehsannarmani.agentx.service.START"
        const val ACTION_UPDATE = "io.github.ehsannarmani.agentx.service.UPDATE"
        const val ACTION_STOP = "io.github.ehsannarmani.agentx.service.STOP"

        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_STATUS = "extra_status"
        const val EXTRA_IS_SUCCESS = "extra_is_success"
        const val EXTRA_COMPLETION_MESSAGE = "extra_completion_message"

        fun start(context: Context, title: String, initialStatus: String) {
            val intent = Intent(context, AgentForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_STATUS, initialStatus)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                Timber.w(e, "Could not start AgentForegroundService")
            }
        }

        fun update(context: Context, status: String) {
            val intent = Intent(context, AgentForegroundService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_STATUS, status)
            }
            try {
                context.startService(intent)
            } catch (e: Exception) {
                Timber.w(e, "Could not update AgentForegroundService")
            }
        }

        fun stop(context: Context, isSuccess: Boolean = true, completionMessage: String? = null) {
            val intent = Intent(context, AgentForegroundService::class.java).apply {
                action = ACTION_STOP
                putExtra(EXTRA_IS_SUCCESS, isSuccess)
                putExtra(EXTRA_COMPLETION_MESSAGE, completionMessage)
            }
            try {
                context.startService(intent)
            } catch (e: Exception) {
                Timber.w(e, "Could not stop AgentForegroundService")
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = AgentNotificationManager(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "AI Agent"
                val status = intent.getStringExtra(EXTRA_STATUS) ?: "Working on task..."
                currentTitle = title

                val notification = notificationManager.buildForegroundNotification(title, status)
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        startForeground(
                            AgentNotificationManager.NOTIFICATION_ID_FOREGROUND,
                            notification,
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                        )
                    } else {
                        startForeground(AgentNotificationManager.NOTIFICATION_ID_FOREGROUND, notification)
                    }
                } catch (e: Exception) {
                    Timber.w(e, "Failed to startForeground")
                }
            }

            ACTION_UPDATE -> {
                val status = intent.getStringExtra(EXTRA_STATUS) ?: return START_STICKY
                val notification = notificationManager.buildForegroundNotification(currentTitle, status)
                try {
                    NotificationManagerCompat.from(this).notify(
                        AgentNotificationManager.NOTIFICATION_ID_FOREGROUND,
                        notification
                    )
                } catch (e: Exception) {
                    Timber.w(e, "Failed to update foreground notification")
                }
            }

            ACTION_STOP -> {
                val isSuccess = intent.getBooleanExtra(EXTRA_IS_SUCCESS, true)
                val completionMessage = intent.getStringExtra(EXTRA_COMPLETION_MESSAGE)

                try {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } catch (e: Exception) {
                    Timber.w(e, "Failed to stopForeground")
                }
                stopSelf()

                // Check if user is outside app before showing completion notification
                val isForeground = (application as? AiAgentApplication)?.isAppInForeground == true
                if (!isForeground && !completionMessage.isNullOrBlank()) {
                    notificationManager.showCompletionNotification(
                        title = currentTitle,
                        message = completionMessage,
                        isSuccess = isSuccess
                    )
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
