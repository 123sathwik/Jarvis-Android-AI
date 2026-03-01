package com.jarvis.ai.ai

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import com.jarvis.ai.commands.AppController
import com.jarvis.ai.service.JarvisNotificationListener
import com.jarvis.ai.whatsapp.WhatsAppMessageStore

object AICommandProcessor {
    
    lateinit var appContext: Context
    private val groqService = GroqService()

    fun initialize(context: Context){
        appContext = context.applicationContext
    }

    private const val TAG = "AICommandProcessor"

    suspend fun processWithAI(prompt: String): String {
        Log.d(TAG, "Processing prompt with AI: $prompt")
        
        var finalPrompt = prompt
        if (ConversationManager.hasPending()) {
            val context = ConversationManager.get()
            finalPrompt = "Conversation context:$context\\nUser reply:$prompt\\nDecide final executable command."
            ConversationManager.clear()
        }

        val aiResponse = groqService.sendCommandToGroq(finalPrompt)
        
        if (aiResponse == null || aiResponse.startsWith("Error") || aiResponse.startsWith("Exception")) {
            Log.e(TAG, "AI connection failed or returned error: $aiResponse")
            return "AI connection failed"
        }

        val aiText = aiResponse.trim()
        Log.d(TAG, "AI RAW=$aiText")

        if (aiText.startsWith("ASK:")) {
            val question = aiText.removePrefix("ASK:").trim()
            ConversationManager.start("CLARIFICATION")
            return question
        }

        return executeJarvis(aiText)
    }

    private fun executeJarvis(command: String): String {
        Log.d(TAG, "COMMAND=$command")

        val parts = command.trim().split(":", limit = 2)
        val action = parts[0].trim()
        val data = if (parts.size > 1) parts[1].trim() else ""

        return when(action) {
            "OPEN_APP" -> {
                AppController.openApp(appContext, data)
            }
            "OPEN_YOUTUBE", "PLAY_MEDIA" -> {
                val intent = Intent(Intent.ACTION_SEARCH)
                intent.setPackage("com.google.android.youtube")
                intent.putExtra("query", data)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(intent)
                "Searching YouTube for $data"
            }
            "SEARCH_GOOGLE" -> {
                val uri = Uri.parse("https://www.google.com/search?q=$data")
                val intent = Intent(Intent.ACTION_VIEW, uri)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(intent)
                "Searching Google for $data"
            }
            "NEXT_TRACK" -> {
                val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_NEXT))
                audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_NEXT))
                "Skipping track"
            }
            "PAUSE_MEDIA" -> {
                val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))
                audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE))
                "Pausing media"
            }
            "READ_WHATSAPP" -> {
                val msg = WhatsAppMessageStore.get()
                if (msg != null) {
                    "${msg.first} said ${msg.second}"
                } else {
                    "No new messages"
                }
            }
            "SEND_MESSAGE" -> {
                val msgParts = data.split("|", limit = 2)
                val replyText = if (msgParts.size > 1) msgParts[1].trim() else data
                val success = JarvisNotificationListener.instance?.sendReply(replyText) == true
                if (success) "Message sent" else "Failed to send message"
            }
            "UNKNOWN" -> {
                "How can I help you?"
            }
            else -> {
                "How can I help you?"
            }
        }
    }
}
