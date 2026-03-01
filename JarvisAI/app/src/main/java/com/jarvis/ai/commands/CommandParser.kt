package com.jarvis.ai.commands

import com.jarvis.ai.service.JarvisNotificationListener
import java.util.Locale

class CommandParser(private val appLauncher: AppLauncher) {

    fun processCommand(text: String): String? {
        val lowerText = text.lowercase(Locale.getDefault())

        return if (lowerText.startsWith("open ")) {
            val appName = lowerText.removePrefix("open ").trim()
            if (appName.isNotEmpty()) {
                appLauncher.openApp(appName)
            } else {
                "Please specify an app name"
            }
        } else if (lowerText.contains("read") || lowerText.contains("messages") || lowerText.contains("whatsapp")) {
            val messages = JarvisNotificationListener.latestMessages
            if (messages.isEmpty()) {
                "No new WhatsApp messages"
            } else {
                val lastMessage = messages.last()
                "Latest message from ${lastMessage.sender}: ${lastMessage.content}"
            }
        } else if (lowerText.startsWith("reply ")) {
            val replyMessage = text.substring(6).trim() // Keep original case for the reply body
            if (replyMessage.isNotEmpty()) {
                val success = JarvisNotificationListener.instance?.sendReply(replyMessage) ?: false
                if (success) "Reply sent" else "No recent message to reply"
            } else {
                "Please specify what to reply"
            }
        } else {
            null
        }
    }
}
