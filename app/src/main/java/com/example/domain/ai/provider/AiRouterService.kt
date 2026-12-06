package com.example.domain.ai.provider

import android.graphics.Bitmap
import android.util.Log
import com.example.domain.ai.VerifiedEngineCalculationBundle
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.KaplanAiDisciplineContext
import com.example.domain.recognition.AiChatTurn
import com.example.domain.recognition.NetworkConnectivityChecker
import com.example.domain.recognition.PartDimensionsInput
import com.example.domain.recognition.PartVisualAnalysisResult
import com.example.domain.recognition.PartAnalysisJsonParser
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * KAPLAN MEKANİK PRO – Çoklu Sağlayıcı AI Yönlendirici (AiRouterService)
 *
 * İşlev:
 * - Google Gemini Developer API (GEMINI_API_KEY)
 * - Groq Cloud Hızlı Çıkarım API (GROQ_API_KEY)
 * - Firebase AI Logic (App Check / Anahtarsız Bulut)
 * sağlayıcılarını modüler olarak yönetir.
 *
 * Güvenlik ve Hata Toleransı:
 * - Birincil sağlayıcı başarısız olursa ikincil sağlayıcıya veya yerel mühendislik formül kütüphanesine otomatik geri düşer (fallback).
 * - API anahtarları asla koda gömülü değildir; AiSecretsConfig üzerinden okunur.
 */
class AiRouterService(
    private val connectivityChecker: NetworkConnectivityChecker,
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private const val TAG = "AiRouterService"
    }

    val geminiClient: GeminiDirectApiClient by lazy {
        GeminiDirectApiClient(okHttpClient)
    }

    val groqClient: GroqApiClient by lazy {
        GroqApiClient(okHttpClient)
    }

    /**
     * Aktif sağlayıcı durumunu döndürür.
     */
    fun getActiveProviderInfo(): String {
        return when {
            AiSecretsConfig.isGeminiKeyConfigured ->
                "Google Gemini API (Özel Anahtar: ${AiSecretsConfig.maskApiKey(AiSecretsConfig.getGeminiApiKey())})"
            AiSecretsConfig.isGroqKeyConfigured ->
                "Groq Cloud API (Özel Anahtar: ${AiSecretsConfig.maskApiKey(AiSecretsConfig.getGroqApiKey())})"
            else ->
                "Firebase AI Logic (App Check Doğrulamalı Bulut)"
        }
    }

    /**
     * Çok disiplinli mühendislik sorusunu aktif sağlayıcı ile çözer.
     */
    suspend fun askDisciplineQuestion(
        question: String,
        discipline: EngineeringDiscipline,
        isAutoDetected: Boolean,
        activeAnalysis: PartVisualAnalysisResult? = null,
        catalogSummary: String? = null,
        activeDocumentSummary: String? = null,
        verifiedEngineBundle: VerifiedEngineCalculationBundle? = null,
        chatHistory: List<AiChatTurn> = emptyList(),
        firebaseFallback: (suspend () -> Result<String>)? = null
    ): Result<String> {
        if (!connectivityChecker.isConnected()) {
            val offlineAnswer = matchOfflineFormulaHandbook(question)
            return if (offlineAnswer != null) {
                Result.success(offlineAnswer)
            } else {
                Result.failure(Exception("Cihaz çevrimdışı. Lütfen internet bağlantınızı kontrol edin."))
            }
        }

        val systemPrompt = KaplanAiDisciplineContext.buildMultiDisciplineSystemPrompt(
            discipline = discipline,
            isAutoDetected = isAutoDetected,
            verifiedEngineSummary = verifiedEngineBundle?.toAiPromptContext(),
            missingParameterHint = null,
            isTroubleshooting = KaplanAiDisciplineContext.isTroubleshootingQuery(question)
        )

        // 1. Gemini API Anahtarı mevcutsa öncelikle doğrudan Gemini API'yi dene
        if (AiSecretsConfig.isGeminiKeyConfigured) {
            Log.d(TAG, "Routing question to GeminiDirectApiClient")
            val geminiResult = geminiClient.askQuestion(
                question = question,
                systemPrompt = systemPrompt,
                history = chatHistory
            )
            if (geminiResult.isSuccess) {
                return geminiResult
            }
            Log.w(TAG, "Gemini direct API failed, trying fallback: ${geminiResult.exceptionOrNull()?.message}")
        }

        // 2. Groq API Anahtarı mevcutsa Groq'u dene
        if (AiSecretsConfig.isGroqKeyConfigured) {
            Log.d(TAG, "Routing question to GroqApiClient")
            val groqResult = groqClient.askQuestion(
                question = question,
                systemPrompt = systemPrompt,
                history = chatHistory
            )
            if (groqResult.isSuccess) {
                return groqResult
            }
            Log.w(TAG, "Groq API failed, trying fallback: ${groqResult.exceptionOrNull()?.message}")
        }

        // 3. Firebase AI Logic fallback
        if (firebaseFallback != null) {
            Log.d(TAG, "Routing question to Firebase AI Logic fallback")
            val fbResult = firebaseFallback()
            if (fbResult.isSuccess) {
                return fbResult
            }
        }

        // 4. Çevrimdışı formül eşleştirmesi
        val offlineFallback = matchOfflineFormulaHandbook(question)
        if (offlineFallback != null) {
            return Result.success(offlineFallback)
        }

        return Result.failure(Exception("Yapay zekâ sağlayıcılarına ulaşılamadı. Lütfen API anahtarlarınızı veya ağ bağlantınızı kontrol edin."))
    }

    /**
     * Görsel parça analizi (Multimodal)
     */
    suspend fun analyzePartImages(
        images: List<Bitmap>,
        userNotes: String = "",
        dimensionHint: PartDimensionsInput? = null,
        firebaseFallback: (suspend () -> Result<PartVisualAnalysisResult>)? = null
    ): Result<PartVisualAnalysisResult> {
        if (images.isEmpty()) {
            return Result.failure(Exception("Analiz için en az bir fotoğraf yüklemelisiniz."))
        }
        if (!connectivityChecker.isConnected()) {
            return Result.failure(Exception("Görsel analiz için internet bağlantısı gereklidir."))
        }

        // 1. Gemini API Anahtarı ile doğrudan Multimodal çağrı
        if (AiSecretsConfig.isGeminiKeyConfigured) {
            try {
                val prompt = buildPartVisionPrompt(userNotes, dimensionHint)
                val geminiResult = geminiClient.analyzeImages(
                    images = images,
                    prompt = prompt,
                    systemPrompt = PART_VISION_SYSTEM_PROMPT,
                    responseJsonSchema = null
                )
                if (geminiResult.isSuccess) {
                    val rawJson = geminiResult.getOrNull().orEmpty()
                    val parsed = PartAnalysisJsonParser.parseStructuredResponse(rawJson)
                    return Result.success(parsed)
                }
                Log.w(TAG, "Gemini direct vision failed: ${geminiResult.exceptionOrNull()?.message}")
            } catch (e: Exception) {
                Log.e(TAG, "Gemini direct vision parse exception", e)
            }
        }

        // 2. Firebase AI Logic fallback
        if (firebaseFallback != null) {
            return firebaseFallback()
        }

        return Result.failure(Exception("Görsel analiz servisine ulaşılamadı. Lütfen GEMINI_API_KEY veya Firebase bağlantısını kontrol edin."))
    }

    private fun buildPartVisionPrompt(userNotes: String, dimensionHint: PartDimensionsInput?): String {
        return buildString {
            appendLine("Lütfen yüklenen fotoğrafları inceleyerek parçanın türünü, özelliklerini ve muhtemel üretici kodlarını JSON formatında döndür.")
            if (userNotes.isNotBlank()) {
                appendLine("Kullanıcı Notu: $userNotes")
            }
            if (dimensionHint != null && (dimensionHint.innerDiameterMm != null || dimensionHint.outerDiameterMm != null || dimensionHint.widthMm != null)) {
                appendLine("Kumpasla Ölçülen Boyutlar: İç Çap d=${dimensionHint.innerDiameterMm ?: "-"} mm, Dış Çap D=${dimensionHint.outerDiameterMm ?: "-"} mm, Genişlik B=${dimensionHint.widthMm ?: "-"} mm")
            }
            appendLine("Çıktı JSON Şablonu: {\"partName\":\"...\",\"categoryGroup\":\"MAKİNE ELEMANLARI\",\"partType\":\"...\",\"brandAndModel\":\"...\",\"productCodes\":[\"...\"],\"physicalFeatures\":[\"...\"],\"probableApplications\":[\"...\"],\"undeterminedDetails\":[\"...\"],\"confidenceScore\":0.85,\"isBlurryOrAmbiguous\":false,\"imageQualityNote\":\"...\",\"recommendedDimensionsPrompt\":\"...\",\"chatSummary\":\"...\"}")
        }
    }

    private fun matchOfflineFormulaHandbook(prompt: String): String? {
        val p = prompt.lowercase()
        return when {
            p.contains("h7") || p.contains("g6") || p.contains("tolerans") || p.contains("geçme") -> {
                "ISO 286 standardına göre H7/g6 'Hassas Kayar / Boşluklu Geçme' sınıfıdır.\n\n" +
                    "• Delik H7: EI = 0, ES = +IT7 (örn. Ø50 için +25 µm).\n" +
                    "• Mil g6: Üst sapma es = -2.5·D^0.34 (Ø50 için -9 µm), alt sapma ei = -25 µm.\n" +
                    "• Kullanım Alanları: Hassas makine kızakları, takım tezgahı milleri ve yatak muyluları."
            }
            p.contains("von mises") || p.contains("eşdeğer gerilme") -> {
                "Von Mises Eşdeğer Gerilme Kriteri:\n\n" +
                    "σ_eş = √(σ_b² + 3·τ²)\n" +
                    "• σ_b = Eğilme gerilmesi (Mb / Wb)\n" +
                    "• τ = Burulma kayma gerilmesi (T / Wp)\n" +
                    "• Emniyet Şartı: σ_eş ≤ Re / s"
            }
            p.contains("4140") || p.contains("c45") -> {
                "4140 (42CrMo4) ile C45 (1.1191) Karşılaştırması:\n\n" +
                    "1. C45: %0.45 C karbonlu ıslah çeliği; akma ~370-490 MPa, orta yükteki miller ve kamalar.\n" +
                    "2. 4140: Cr-Mo alaşımlı ıslah çeliği; ıslahlı akma 750-900 MPa, yüksek torklu şaft ve ağır dişliler."
            }
            p.contains("darcy") || p.contains("basınç kaybı") -> {
                "Darcy-Weisbach Basınç Kaybı Formülü:\n\nhf = f × (L / d) × (v² / 2g)\n" +
                    "Laminer akışta (Re < 2300) f = 64/Re, türbülanslı akışta Haaland/Colebrook denklemi kullanılır."
            }
            p.contains("silindir") || p.contains("itme") || p.contains("çekme") -> {
                "Silindir Kuvveti:\n\n• İtme: F_itme = P × (π·D² / 4)\n• Çekme: F_çekme = P × (π·(D² - d²) / 4)"
            }
            p.contains("akümülatör") || p.contains("p0") -> {
                "DIN 24552 Akümülatör Ön Dolum Basıncı:\n\n• P0 ≤ 0.9 × P1 (enerji depolama 0.9·P1, darbe sönümleme 0.6–0.8·P1)."
            }
            else -> null
        }
    }

    private val PART_VISION_SYSTEM_PROMPT = """
        Sen KAPLAN MEKANİK PRO uygulamasının çok disiplinli endüstriyel görsel analiz uzmanısın.
        Görseldeki mekanik parça, elektrik panosu veya hidrolik elemanı inceleyerek doğrudan saf JSON döndür.
        1. Gerçekten okunmayan marka veya ürün kodunu ASLA uydurma.
        2. Kumpas ölçüsü referansı yoksa undeterminedDetails içinde kesin ölçü gerektiğini belirt.
        3. Yalnızca JSON formatında yanıt ver.
    """.trimIndent()
}
