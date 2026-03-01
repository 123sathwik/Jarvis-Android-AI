package com.jarvis.ai.ai

import android.util.Log
import com.jarvis.ai.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

import java.util.concurrent.TimeUnit

class GroqService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val apiUrl = "https://api.groq.com/openai/v1/chat/completions"

    suspend fun sendCommandToGroq(userText: String): String? {
        val systemPrompt = "You are JARVIS — an Android device controller AI.\\n\\nRules:\\n- Never explain.\\n- Never give tutorials.\\n- Never speak paragraphs.\\n- Always return ONE LINE ONLY.\\n\\nOutput format:\\n\\nCOMMAND:DATA\\nor\\nCOMMAND\\nor\\nASK:Question\\n\\nINTENT RULES:\\n\\nIf user wants to open an app ->\\nOPEN_APP:<app_name>\\n\\nIf user wants music, songs, videos, entertainment or boredom help ->\\nOPEN_YOUTUBE:<search_query>\\n\\nIf user says play music ->\\nPLAY_MEDIA:<search_query>\\n\\nIf user wants internet search ->\\nSEARCH_GOOGLE:<query>\\n\\nIf user asks messages ->\\nREAD_WHATSAPP\\n\\nIf user replies message ->\\nSEND_MESSAGE:<name>|<message>\\n\\nIf intent incomplete ->\\nASK:<question>\\n\\nAvailable Commands:\\n\\nOPEN_APP\\nOPEN_YOUTUBE\\nPLAY_MEDIA\\nSEARCH_GOOGLE\\nREAD_WHATSAPP\\nSEND_MESSAGE\\nNEXT_TRACK\\nPAUSE_MEDIA\\nUNKNOWN"

        val json = "{" +
                "\"model\":\"llama-3.3-70b-versatile\"," +
                "\"messages\":[" +
                "{" +
                "\"role\":\"system\"," +
                "\"content\":\"$systemPrompt\"" +
                "}," +
                "{" +
                "\"role\":\"user\"," +
                "\"content\":\"$userText\"" +
                "}" +
                "]" +
                "}"
                
        val requestBody = json.toRequestBody(jsonMediaType)

        // Hardcoded API key as requested for testing
        val apiKey = BuildConfig.GROQ_API_KEY
        
        if (apiKey.isNullOrEmpty() || apiKey == "null") {
            Log.e("JARVIS_AI", "API KEY MISSING")
        }
        
        Log.d("JARVIS_AI", "API KEY=$apiKey")

        val request = Request.Builder()
            .url(apiUrl)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(requestBody)
            .build()

        return withContext(Dispatchers.IO) {
            Log.d("JARVIS_AI", "Sending request to GROQ")
            try {
                client.newCall(request).execute().use { response ->
                    Log.d("JARVIS_AI", "Response Code=" + response.code)
                    val responseBody = response.body?.string() ?: ""
                    Log.d("JARVIS_AI", "Response=" + responseBody)
                    
                    if (!response.isSuccessful) {
                        Log.e("JARVIS_AI", "Error: HTTP ${response.code} $responseBody")
                        return@withContext "Error: ${response.code}"
                    }
                    
                    if (responseBody.isEmpty()) return@withContext null
                    
                    val jsonResponse = JSONObject(responseBody)
                    val choices = jsonResponse.getJSONArray("choices")
                    if (choices.length() > 0) {
                        choices.getJSONObject(0).getJSONObject("message").getString("content")
                    } else {
                        null
                    }
                }
            } catch (e: Exception) {
                Log.e("JARVIS_AI", "Exception in GroqService", e)
                "Exception: ${e.message}"
            }
        }
    }
}
