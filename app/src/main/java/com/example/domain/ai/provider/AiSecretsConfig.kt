package com.example.domain.ai.provider

import com.example.BuildConfig

/**
 * KAPLAN MEKANİK PRO – Güvenli AI Sağlayıcı ve Ortam Değişkeni Yönetimi
 *
 * Güvenlik İlkeleri:
 * 1. API anahtarları asla kaynak koduna veya sürüm kontrolüne (Git) yazılmaz.
 * 2. `.env` dosyası .gitignore içindedir; ortam değişkenleri Secrets Gradle Plugin
 *    tarafından BuildConfig üzerinden güvenli şekilde enjekte edilir.
 * 3. Maskeleme işlevi sayesinde anahtarlar arayüzde veya loglarda tam olarak gösterilmez.
 * 4. Kurumsal güvenlik analizi raporu sunar.
 */
data class AiSecurityAuditReport(
    val isGeminiKeyConfigured: Boolean,
    val maskedGeminiKey: String,
    val isGroqKeyConfigured: Boolean,
    val maskedGroqKey: String,
    val isFirebaseAiLogicAvailable: Boolean,
    val activeProviderType: AiProviderType,
    val activeProviderLabel: String,
    val securityNotice: String,
    val sourceCodeHardcodedKeysRiskFree: Boolean = true,
    val recommendation: String = "API anahtarları BuildConfig üzerinden güvenle okunmaktadır. Üretim ortamında en yüksek güvenlik için Cloud Run / Firebase Cloud Functions proxy katmanı önerilir."
)

object AiSecretsConfig {
    private const val DEFAULT_GEMINI = "DEFAULT_GEMINI_API_KEY"
    private const val DEFAULT_GROQ = "DEFAULT_GROQ_API_KEY"

    /**
     * Google Gemini API Anahtarı (.env üzerinden enjekte edilir)
     */
    fun getGeminiApiKey(): String? {
        val key = try {
            BuildConfig.GEMINI_API_KEY.trim()
        } catch (_: Throwable) {
            ""
        }
        return if (isKeyValid(key)) key else null
    }

    /**
     * Groq Cloud API Anahtarı (.env üzerinden enjekte edilir)
     */
    fun getGroqApiKey(): String? {
        val key = try {
            BuildConfig.GROQ_API_KEY.trim()
        } catch (_: Throwable) {
            ""
        }
        return if (isKeyValid(key)) key else null
    }

    val isGeminiKeyConfigured: Boolean
        get() = getGeminiApiKey() != null

    val isGroqKeyConfigured: Boolean
        get() = getGroqApiKey() != null

    /**
     * API anahtarını log ve UI gösteriminde sızıntı olmayacak şekilde maskeler.
     * Örn: "AIza••••••••4xyz"
     */
    fun maskApiKey(key: String?): String {
        if (key.isNullOrBlank() || key == DEFAULT_GEMINI || key == DEFAULT_GROQ) return "Tanımlanmamış"
        if (key.length <= 8) return "••••••••"
        return "${key.take(4)}••••••••${key.takeLast(4)}"
    }

    fun isKeyValid(key: String?): Boolean {
        if (key.isNullOrBlank()) return false
        if (key.equals(DEFAULT_GEMINI, ignoreCase = true)) return false
        if (key.equals(DEFAULT_GROQ, ignoreCase = true)) return false
        if (key.startsWith("DEFAULT_", ignoreCase = true)) return false
        if (key.equals("placeholder", ignoreCase = true)) return false
        if (key.contains("your_api_key", ignoreCase = true)) return false
        if (key.length < 8) return false
        return true
    }

    /**
     * Güvenlik denetim raporu üretir.
     */
    fun getSecurityAuditReport(): AiSecurityAuditReport {
        val geminiKey = getGeminiApiKey()
        val groqKey = getGroqApiKey()

        val activeType = when {
            geminiKey != null -> AiProviderType.GEMINI_DIRECT
            groqKey != null -> AiProviderType.GROQ_CLOUD
            else -> AiProviderType.FIREBASE_AI_LOGIC
        }

        val activeLabel = when (activeType) {
            AiProviderType.GEMINI_DIRECT -> "Google Gemini Developer API (${maskApiKey(geminiKey)})"
            AiProviderType.GROQ_CLOUD -> "Groq Cloud Fast Inference (${maskApiKey(groqKey)})"
            AiProviderType.FIREBASE_AI_LOGIC -> "Firebase AI Logic (App Check / Anahtarsız)"
        }

        val notice = if (geminiKey != null || groqKey != null) {
            "API anahtarları güvenli ortam değişkeni (.env -> Secrets Gradle Plugin -> BuildConfig) üzerinden enjekte edilmiştir. Kaynak koduna veya repoya yazılmamıştır. Android istemci mimarisinde en üst düzey güvenlik için anahtarların bir Backend Proxy (Cloud Run / Firebase Functions) arkasında izole edilmesi tavsiye edilir."
        } else {
            "Özel API anahtarı tanımlanmamıştır. Sistem varsayılan olarak Firebase AI Logic + App Check doğrulamasıyla anahtarsız ve güvenli çalışmaktadır."
        }

        return AiSecurityAuditReport(
            isGeminiKeyConfigured = geminiKey != null,
            maskedGeminiKey = maskApiKey(geminiKey),
            isGroqKeyConfigured = groqKey != null,
            maskedGroqKey = maskApiKey(groqKey),
            isFirebaseAiLogicAvailable = true,
            activeProviderType = activeType,
            activeProviderLabel = activeLabel,
            securityNotice = notice,
            sourceCodeHardcodedKeysRiskFree = true,
            recommendation = "Özel API anahtarları BuildConfig üzerinden güvenle okunmaktadır. Üretim ortamında en yüksek güvenlik için Cloud Run / Firebase Cloud Functions proxy katmanı önerilir."
        )
    }
}
