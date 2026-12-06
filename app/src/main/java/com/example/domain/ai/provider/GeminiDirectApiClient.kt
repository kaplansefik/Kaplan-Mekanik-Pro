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
 * Google Gemini Developer API İstemcisi (Doğrudan REST Entegrasyonu)
 *
 * Güvenlik:
 * API anahtarı BuildConfig.GEMINI_API_KEY üzerinden AiSecretsConfig aracılığıyla temin edilir.
 * Kaynak kodunda veya APK manifestinde sabit anahtar barındırmaz.
 */
class GeminiDirectApiClient(
    private val client: OkHttpClient,
    private val modelName: String = "gemini-1.5-flash"
) : AiChatClient, AiVisionClient {

    companion object {
        private const val TAG = "GeminiDirectApi"
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    override val providerType: AiProviderType = AiProviderType.GEMINI_DIRECT
    override val providerName: String = "Google Gemini ($modelName)"

    override fun isConfigured(): Boolean = AiSecretsConfig.isGeminiKeyConfigured

    override suspend fun askQuestion(
        question: String,
        systemPrompt: String?,
        history: List<AiChatTurn>
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = AiSecretsConfig.getGeminiApiKey()
            ?: return@withContext Result.failure(
                IllegalStateException("Gemini API anahtarı yapılandırılmamış. Lütfen AI Studio Secrets panelinden GEMINI_API_KEY tanımlayın.")
            )

        try {
            val payload = JSONObject().apply {
                // System Instruction
                if (!systemPrompt.isNullOrBlank()) {
                    put("systemInstruction", JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", systemPrompt) })
                        })
                    })
                }

                // Contents (history + current question)
                val contentsArray = JSONArray()
                history.takeLast(10).forEach { turn ->
                    contentsArray.put(JSONObject().apply {
                        put("role", if (turn.isUser) "user" else "model")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", turn.text) })
                        })
                    })
                }
                contentsArray.put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", question) })
                    })
                })
                put("contents", contentsArray)

                // Generation Config
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.2)
                    put("maxOutputTokens", 2048)
                })
            }

            val url = "$BASE_URL/$modelName:generateContent?key=$apiKey"
            val request = Request.Builder()
                .url(url)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errorMsg = parseErrorMessage(response.code, bodyStr)
                    Log.e(TAG, "Gemini API Error: HTTP ${response.code} - $errorMsg")
                    return@withContext Result.failure(IOException(errorMsg))
                }

                val text = extractGeneratedText(bodyStr)
                if (text.isNullOrBlank()) {
                    Result.failure(IOException("Gemini API boş yanıt döndürdü."))
                } else {
                    Result.success(text)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini API request failed", e)
            Result.failure(e)
        }
    }

    override suspend fun analyzeImages(
        images: List<Bitmap>,
        prompt: String,
        systemPrompt: String?,
        responseJsonSchema: JSONObject?
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = AiSecretsConfig.getGeminiApiKey()
            ?: return@withContext Result.failure(
                IllegalStateException("Gemini API anahtarı yapılandırılmamış.")
            )

        try {
            val payload = JSONObject().apply {
                if (!systemPrompt.isNullOrBlank()) {
                    put("systemInstruction", JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", systemPrompt) })
                        })
                    })
                }

                val partsArray = JSONArray()
                // Append images as base64 inline data
                images.forEach { bitmap ->
                    val base64 = encodeBitmapToBase64Jpeg(bitmap)
                    partsArray.put(JSONObject().apply {
                        put("inlineData", JSONObject().apply {
                            put("mimeType", "image/jpeg")
                            put("data", base64)
                        })
                    })
                }
                // Append text prompt
                partsArray.put(JSONObject().apply {
                    put("text", prompt)
                })

                val contentsArray = JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", partsArray)
                    })
                }
                put("contents", contentsArray)

                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.15)
                    put("maxOutputTokens", 4096)
                    if (responseJsonSchema != null) {
                        put("responseMimeType", "application/json")
                    }
                })
            }

            val url = "$BASE_URL/$modelName:generateContent?key=$apiKey"
            val request = Request.Builder()
                .url(url)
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
                    Result.failure(IOException("Gemini API görsel analizinden boş yanıt alındı."))
                } else {
                    Result.success(text)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini Vision request failed", e)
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
            val candidates = root.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val firstCandidate = candidates.getJSONObject(0)
            val content = firstCandidate.optJSONObject("content") ?: return null
            val parts = content.optJSONArray("parts") ?: return null
            if (parts.length() == 0) return null
            val part = parts.getJSONObject(0)
            part.optString("text", null)
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing Gemini response JSON", e)
            null
        }
    }

    private fun parseErrorMessage(code: Int, body: String): String {
        return try {
            val json = JSONObject(body)
            val error = json.optJSONObject("error")
            val message = error?.optString("message") ?: body
            when (code) {
                400 -> "Geçersiz istek parametresi (HTTP 400): $message"
                401, 403 -> "Yetkilendirme hatası (HTTP $code): Gemini API anahtarı geçersiz veya yetkisiz. Lütfen Secrets panelindeki anahtarı kontrol edin."
                429 -> "Kota aşıldı (HTTP 429): Gemini API çağrı sınırına ulaşıldı. Lütfen bir süre sonra tekrar deneyin."
                500, 503 -> "Gemini API sunucusu geçici olarak yanıt veremiyor (HTTP $code)."
                else -> "Gemini API hatası (HTTP $code): $message"
            }
        } catch (_: Exception) {
            "Gemini API hatası (HTTP $code): $body"
        }
    }
}
