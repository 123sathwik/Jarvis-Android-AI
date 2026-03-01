package com.jarvis.ai.ai

object ConversationManager {

    private var context: String? = null
    private var awaitingReply: Boolean = false

    fun start(ctx: String) {
        context = ctx
        awaitingReply = true
    }

    fun hasPending(): Boolean {
        return awaitingReply && context != null
    }

    fun get(): String? {
        return context
    }

    fun clear() {
        context = null
        awaitingReply = false
    }
}
