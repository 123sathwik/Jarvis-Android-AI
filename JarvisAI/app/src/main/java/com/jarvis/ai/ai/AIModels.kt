package com.jarvis.ai.ai

data class AICommand(
    val action: String,
    val app: String? = null,
    val message: String? = null
)
