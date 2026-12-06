package com.example.domain.ai.provider

import android.graphics.Bitmap
import com.example.domain.recognition.AiChatTurn
import org.json.JSONObject

/**
 * KAPLAN MEKANİK PRO – Desteklenen Yapay Zekâ Sağlayıcıları
 */
enum class AiProviderType(
    val id: String,
    val displayName: String,
    val defaultModel: String
) {
    GEMINI_DIRECT(
        id = "gemini_direct",
        displayName = "Google Gemini API",
        defaultModel = "gemini-1.5-flash"
    ),
    GROQ_CLOUD(
        id = "groq_cloud",
        displayName = "Groq Cloud Llama/Mixtral",
        defaultModel = "llama-3.3-70b-versatile"
    ),
    FIREBASE_AI_LOGIC(
        id = "firebase_ai_logic",
        displayName = "Firebase AI Logic",
        defaultModel = "gemini-3.8-flash"
    )
}

/**
 * Modüler Metin / Sohbet İstemcisi Arayüzü
 */
interface AiChatClient {
    val providerType: AiProviderType
    val providerName: String
    fun isConfigured(): Boolean

    suspend fun askQuestion(
        question: String,
        systemPrompt: String?,
        history: List<AiChatTurn> = emptyList()
    ): Result<String>
}

/**
 * Modüler Görsel / Multimodal İstemcisi Arayüzü
 */
interface AiVisionClient {
    val providerType: AiProviderType
    val providerName: String
    fun isConfigured(): Boolean

    suspend fun analyzeImages(
        images: List<Bitmap>,
        prompt: String,
        systemPrompt: String?,
        responseJsonSchema: JSONObject? = null
    ): Result<String>
}
