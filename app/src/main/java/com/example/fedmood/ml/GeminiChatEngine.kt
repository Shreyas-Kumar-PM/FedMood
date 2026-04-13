package com.example.fedmood.ml

import com.google.ai.client.generativeai.GenerativeModel
import com.example.fedmood.AppConfig

class GeminiChatEngine {

    private val generativeModel = GenerativeModel(
        // FIX: Use the 2026 stable or preview model IDs
        // gemini-3-flash-preview is the current high-performance default
        modelName = "gemini-3-flash-preview",
        apiKey = AppConfig.GEMINI_API_KEY
    )

    private val chat = generativeModel.startChat()

    suspend fun getResponse(userInput: String): String? {
        return try {
            val response = chat.sendMessage(userInput)
            response.text
        } catch (e: Exception) {
            e.printStackTrace()
            // Catching the specific 404 for routing
            if (e.message?.contains("404") == true) {
                "Error: Model retired. Try 'gemini-2.5-flash' in GeminiChatEngine."
            } else {
                "Connection failed. Please check internet or API Key."
            }
        }
    }
}