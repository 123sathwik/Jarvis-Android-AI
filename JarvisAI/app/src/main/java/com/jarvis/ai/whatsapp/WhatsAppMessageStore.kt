package com.jarvis.ai.whatsapp

object WhatsAppMessageStore {

    var sender: String? = null
    var message: String? = null

    fun save(s: String, m: String) {
        sender = s
        message = m
    }

    fun get(): Pair<String, String>? {
        if (sender == null || message == null) return null
        return Pair(sender!!, message!!)
    }
}
