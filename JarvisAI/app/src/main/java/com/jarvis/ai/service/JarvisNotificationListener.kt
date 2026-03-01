package com.jarvis.ai.service

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.jarvis.ai.whatsapp.WhatsAppMessageStore

class JarvisNotificationListener : NotificationListenerService() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        Log.d(TAG, "Notification Service Created")
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        Log.d(TAG, "Notification Service Destroyed")
    }

    companion object {
        private const val TAG = "JarvisNotification"
        private const val WHATSAPP_PACKAGE = "com.whatsapp"
        
        // In-memory list to store latest messages
        val latestMessages = mutableListOf<WhatsAppMessage>()

        // Store the latest reply action
        private var latestReplyAction: Notification.Action? = null
        private var latestSbn: StatusBarNotification? = null

        // Static instance for access from other components
        var instance: JarvisNotificationListener? = null
            private set
    }

    data class WhatsAppMessage(val sender: String, val content: String, val timestamp: Long)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == WHATSAPP_PACKAGE) {
            val extras = sbn.notification.extras
            val title = extras.getString("android.title")
            val text = extras.getCharSequence("android.text")?.toString()

            if (title != null && text != null) {
                WhatsAppMessageStore.save(title, text)
                
                val message = WhatsAppMessage(title, text, System.currentTimeMillis())
                latestMessages.add(message)
                latestSbn = sbn
                
                // Extract possible reply action
                extractReplyAction(sbn.notification)

                // Keep only the last 50 messages
                if (latestMessages.size > 50) {
                    latestMessages.removeAt(0)
                }

                Log.d(TAG, "New WhatsApp Message from $title: $text")
            }
        }
    }

    private fun extractReplyAction(notification: Notification) {
        val actions = notification.actions ?: return
        for (action in actions) {
            val remoteInputs = action.remoteInputs ?: continue
            for (remoteInput in remoteInputs) {
                if (remoteInput.allowFreeFormInput) {
                    latestReplyAction = action
                    Log.d(TAG, "Found Reply Action for ${notification.extras.getString(Notification.EXTRA_TITLE)}")
                    return
                }
            }
        }
    }

    fun sendReply(message: String): Boolean {
        val action = latestReplyAction ?: return false
        val remoteInput = action.remoteInputs?.firstOrNull { it.allowFreeFormInput } ?: return false

        val results = Bundle().apply {
            putString(remoteInput.resultKey, message)
        }

        val intent = Intent()
        RemoteInput.addResultsToIntent(arrayOf(remoteInput), intent, results)

        return try {
            action.actionIntent.send(this, 0, intent)
            latestReplyAction = null // Clear after use
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send reply", e)
            false
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Optional: Handle notification removal if needed
    }
}
