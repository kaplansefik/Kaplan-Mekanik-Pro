package com.example.domain.ai.provider

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.domain.recognition.AiChatTurn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * Groq Cloud Hızlı Çıkarım API İstemcisi
 *
 * Güvenlik:
 * API anahtarı BuildConfig.GROQ_API_KEY üzerinden AiSecretsConfig aracılığıyla temin edilir.
 * Kaynak koduna veya APK içerisine sabit anahtar yazılmaz.
 */
class GroqApiClient(
    private val client: OkHttpClient,
    private val textModel: String = "llama-3.3-70b-versatile",
    private val visionModel: String = "llama-3.2-11b-vision-preview"
) : AiChatClient, AiVisionClient {

    companion object {
        private const val TAG = "GroqApi"
        private const val BASE_URL = "https://api.groq.com/openai/v1/chat/completions"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    override val providerType: AiProviderType = AiProviderType.GROQ_CLOUD
    override val providerName: String = "Groq Cloud ($textModel)"

    override fun isConfigured(): Boolean = AiSecretsConfig.isGroqKeyConfigured

    override suspend fun askQuestion(
        question: String,
        systemPrompt: String?,
        history: List<AiChatTurn>
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = AiSecretsConfig.getGroqApiKey()
            ?: return@withContext Result.failure(
                IllegalStateException("Groq API anahtarı yapılandırılmamış. Lütfen AI Studio Secrets panelinden GROQ_API_KEY tanımlayın.")
            )

        try {
            val messagesArray = JSONArray()

            // System prompt
            if (!systemPrompt.isNullOrBlank()) {
                messagesArray.put(JSONObject().apply {
                    put("role", "system")
                    put("content", systemPrompt)
                })
            }

            // History
            history.takeLast(10).forEach { turn ->
                messagesArray.put(JSONObject().apply {
                    put("role", if (turn.isUser) "user" else "assistant")
                    put("content", turn.text)
                })
            }

            // User question
            messagesArray.put(JSONObject().apply {
                put("role", "user")
                put("content", question)
            })

            val payload = JSONObject().apply {
                put("model", textModel)
                put("messages", messagesArray)
                put("temperature", 0.2)
                put("max_tokens", 2048)
            }

            val request = Request.Builder()
                .url(BASE_URL)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errorMsg = parseErrorMessage(response.code, bodyStr)
                    Log.e(TAG, "Groq API Error: HTTP ${response.code} - $errorMsg")
                    return@withContext Result.failure(IOException(errorMsg))
                }

                val text = extractGeneratedText(bodyStr)
                if (text.isNullOrBlank()) {
                    Result.failure(IOException("Groq API boş yanıt döndürdü."))
                } else {
                    Result.success(text)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Groq API request failed", e)
            Result.failure(e)
        }
    }

    override suspend fun analyzeImages(
        images: List<Bitmap>,
        prompt: String,
        systemPrompt: String?,
        responseJsonSchema: JSONObject?
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = AiSecretsConfig.getGroqApiKey()
            ?: return@withContext Result.failure(
                IllegalStateException("Groq API anahtarı yapılandırılmamış.")
            )

        try {
            val messagesArray = JSONArray()

            if (!systemPrompt.isNullOrBlank()) {
                messagesArray.put(JSONObject().apply {
                    put("role", "system")
                    put("content", systemPrompt)
                })
            }

            val userContentArray = JSONArray()
            images.forEach { bitmap ->
                val base64 = encodeBitmapToBase64Jpeg(bitmap)
                userContentArray.put(JSONObject().apply {
                    put("type", "image_url")
                    put("image_url", JSONObject().apply {
                        put("url", "data:image/jpeg;base64,$base64")
                    })
                })
            }
            userContentArray.put(JSONObject().apply {
                put("type", "text")
                put("text", prompt)
            })

            messagesArray.put(JSONObject().apply {
                put("role", "user")
                put("content", userContentArray)
            })

            val payload = JSONObject().apply {
                put("model", visionModel)
                put("messages", messagesArray)
                put("temperature", 0.15)
                put("max_tokens", 3000)
                if (responseJsonSchema != null) {
                    put("response_format", JSONObject().apply {
                        put("type", "json_object")
                    })
                }
            }

            val request = Request.Builder()
                .url(BASE_URL)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errorMsg = parseErrorMessage(response.code, bodyStr)
                    return@withContext Result.failure(IOException(errorMsg))
                }

                val text = extractGeneratedText(bodyStr)
                if (text.isNullOrBlank()) {
                    Result.failure(IOException("Groq Vision boş yanıt döndürdü."))
                } else {
                    Result.success(text)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Groq Vision request failed", e)
            Result.failure(e)
        }
    }

    private fun encodeBitmapToBase64Jpeg(bitmap: Bitmap): String {
        val maxDimension = 1024
        val scale = if (bitmap.width > maxDimension || bitmap.height > maxDimension) {
            maxDimension.toFloat() / maxOf(bitmap.width, bitmap.height)
        } else {
            1.0f
        }

        val scaled = if (scale < 1.0f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }

        val stream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, stream)
        val byteArray = stream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }

    private fun extractGeneratedText(responseJson: String): String? {
        return try {
            val root = JSONObject(responseJson)
            val choices = root.optJSONArray("choices") ?: return null
            if (choices.length() == 0) return null
            val firstChoice = choices.getJSONObject(0)
            val message = firstChoice.optJSONObject("message") ?: return null
            message.optString("content", null)
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing Groq response JSON", e)
            null
        }
    }

    private fun parseErrorMessage(code: Int, body: String): String {
        return try {
            val json = JSONObject(body)
            val error = json.optJSONObject("error")
            val message = error?.optString("message") ?: body
            when (code) {
                401 -> "Yetkilendirme hatası (HTTP 401): Groq API anahtarı geçersiz. Lütfen Secrets panelindeki GROQ_API_KEY değerini kontrol edin."
                429 -> "Kota aşıldı (HTTP 429): Groq API hız sınırına ulaşıldı."
                else -> "Groq API hatası (HTTP $code): $message"
            }
        } catch (_: Exception) {
            "Groq API hatası (HTTP $code): $body"
        }
    }
}
