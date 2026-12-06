package com.example.domain.recognition

import android.graphics.Bitmap
import android.util.Log
import com.example.BuildConfig
import com.example.domain.ai.KaplanAiCalculationBridge
import com.example.domain.ai.VerifiedEngineCalculationBundle
import com.example.domain.ai.provider.AiRouterService
import com.example.domain.ai.provider.AiSecretsConfig
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.KaplanAiDisciplineContext
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class PartVisionException(
    override val message: String,
    val isNetworkError: Boolean = false,
    cause: Throwable? = null
) : Exception(message, cause)

interface MechanicalVisionGateway {
    suspend fun analyzePartImages(
        images: List<Bitmap>,
        userNotes: String = "",
        dimensionHint: PartDimensionsInput? = null
    ): Result<PartVisualAnalysisResult>

    suspend fun askFollowUpQuestion(
        question: String,
        activeAnalysis: PartVisualAnalysisResult? = null,
        catalogSummary: String? = null,
        chatHistory: List<AiChatTurn> = emptyList()
    ): Result<String>

    suspend fun askDisciplineQuestion(
        question: String,
        discipline: EngineeringDiscipline,
        isAutoDetected: Boolean,
        activeAnalysis: PartVisualAnalysisResult? = null,
        catalogSummary: String? = null,
        activeDocumentSummary: String? = null,
        verifiedEngineBundle: VerifiedEngineCalculationBundle? = null,
        chatHistory: List<AiChatTurn> = emptyList()
    ): Result<String> = askFollowUpQuestion(
        question = question,
        activeAnalysis = activeAnalysis,
        catalogSummary = catalogSummary,
        chatHistory = chatHistory
    )
}

object PartAnalysisJsonParser {

    private val invalidCodePlaceholders = setOf(
        "yok", "okunamadı", "belirsiz", "bilinmiyor", "n/a", "none", "null", "-", "—"
    )

    fun parseStructuredResponse(jsonString: String): PartVisualAnalysisResult {
        val json = JSONObject(jsonString.trim())

        val partName = json.optString("partName", "").trim()
            .ifBlank { "Tanımlanamayan Mekanik Parça" }
        val categoryGroup = normalizeCategoryGroup(json.optString("categoryGroup", ""))
        val partType = json.optString("partType", "").trim()
            .ifBlank { "Genel Endüstriyel Eleman" }
        val moduleHint = json.optString("moduleTarget", "").trim()
        val moduleTarget = MechanicalPartTaxonomy.inferModuleTarget(
            partName = partName,
            partType = partType,
            categoryGroup = categoryGroup,
            rawHint = moduleHint
        )

        val physicalFeatures = extractStringList(json.optJSONArray("physicalFeatures"))
        val rawBrand = json.optString("brandAndModel", "").trim()
        val brandAndModel = if (rawBrand.isBlank() || rawBrand.lowercase() in invalidCodePlaceholders) {
            "Görselden okunamadı"
        } else {
            rawBrand
        }

        val productCodes = extractStringList(json.optJSONArray("productCodes"))
            .filter { code -> code.isNotBlank() && code.lowercase() !in invalidCodePlaceholders }
            .distinct()

        val probableApplications = extractStringList(json.optJSONArray("probableApplications"))
        val undeterminedDetails = extractStringList(json.optJSONArray("undeterminedDetails")).toMutableList()
        if (undeterminedDetails.none { it.contains("kumpas", ignoreCase = true) || it.contains("ölçü", ignoreCase = true) }) {
            undeterminedDetails.add("Kesin milimetre ölçüleri (fotoğrafta kalibreli ölçek referansı yok; kumpas ile ölçüm gereklidir).")
        }

        val isBlurryOrAmbiguous = json.optBoolean("isBlurryOrAmbiguous", false)
        var confidenceScore = json.optDouble("confidenceScore", 0.5).coerceIn(0.0, 1.0)
        if (isBlurryOrAmbiguous && confidenceScore > 0.65) {
            confidenceScore = 0.55
        }

        val confidenceLevel = when {
            isBlurryOrAmbiguous && confidenceScore < 0.35 -> ConfidenceLevel.BELIRSIZ
            confidenceScore >= 0.78 && !isBlurryOrAmbiguous -> ConfidenceLevel.YUKSEK
            confidenceScore >= 0.50 -> ConfidenceLevel.ORTA
            confidenceScore >= 0.25 -> ConfidenceLevel.DUSUK
            else -> ConfidenceLevel.BELIRSIZ
        }

        val imageQualityNote = json.optString("imageQualityNote", "").trim().ifBlank {
            if (isBlurryOrAmbiguous) {
                "Görsel bulanık, karanlık veya kısmi açı içeriyor; alternatifler ve kumpas ölçüsü önerilir."
            } else {
                "Görsel kalitesi mühendislik ön tanısı için yeterli."
            }
        }

        val recommendedDimensionsPrompt = json.optString("recommendedDimensionsPrompt", "").trim().ifBlank {
            when (moduleTarget) {
                PartModuleTarget.BEARING_CATALOG, PartModuleTarget.SEAL_CATALOG ->
                    "Kesin eşleştirme için kumpasla iç çap (d), dış çap (D) ve genişlik (B/b) ölçülerini giriniz."
                PartModuleTarget.GEAR ->
                    "Diş üstü çapı (da), göbek deliği (d), diş genişliği (b) ve diş sayısını (z) giriniz."
                PartModuleTarget.PULLEY_BELT ->
                    "Kasnak çapını, mil deliğini, kanal sayısını veya kayış profil/uzunluk ölçüsünü giriniz."
                else ->
                    "Doğru seçim ve hesaplama için kumpasla ölçülen mil/delik çapı ve boy değerlerini giriniz."
            }
        }

        val alternatives = parseAlternatives(json.optJSONArray("alternatives"))
        val chatSummary = json.optString("chatSummary", "").trim().ifBlank {
            buildFallbackChatSummary(
                partName = partName,
                categoryGroup = categoryGroup,
                partType = partType,
                brandAndModel = brandAndModel,
                productCodes = productCodes,
                confidenceLevel = confidenceLevel
            )
        }

        return PartVisualAnalysisResult(
            partName = partName,
            categoryGroup = categoryGroup,
            partType = partType,
            moduleTarget = moduleTarget,
            physicalFeatures = physicalFeatures,
            brandAndModel = brandAndModel,
            productCodes = productCodes,
            probableApplications = probableApplications,
            undeterminedDetails = undeterminedDetails,
            confidenceScore = confidenceScore,
            confidenceLevel = confidenceLevel,
            isBlurryOrAmbiguous = isBlurryOrAmbiguous,
            imageQualityNote = imageQualityNote,
            recommendedDimensionsPrompt = recommendedDimensionsPrompt,
            alternatives = alternatives,
            chatSummary = chatSummary
        )
    }

    private fun extractStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until array.length()) {
            val item = array.optString(i, "").trim()
            if (item.isNotBlank()) list.add(item)
        }
        return list
    }

    private fun parseAlternatives(array: JSONArray?): List<PartAlternativeCandidate> {
        if (array == null) return emptyList()
        val list = mutableListOf<PartAlternativeCandidate>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val name = obj.optString("name", "").trim()
            val category = obj.optString("category", "").trim()
            val reason = obj.optString("reason", "").trim()
            if (name.isNotBlank()) {
                list.add(
                    PartAlternativeCandidate(
                        name = name,
                        category = category.ifBlank { "Alternatif Eleman" },
                        reason = reason.ifBlank { "Görsel benzerlik / eşdeğer uygulama olasılığı" }
                    )
                )
            }
        }
        return list
    }

    private fun normalizeCategoryGroup(raw: String): String {
        val upper = raw.trim().uppercase()
        return when {
            upper.contains("ELEKTRİK") || upper.contains("ELEKTRIK") || upper.contains("PANO") ->
                "ELEKTRİK PANOSU VE GÜÇ"
            upper.contains("PLC") || upper.contains("SENSÖR") || upper.contains("SENSOR") || upper.contains("OTOMASYON") ->
                "PLC VE OTOMASYON SENSÖRÜ"
            upper.contains("ÜRETİM") || upper.contains("URETIM") || upper.contains("HATA") || upper.contains("KUSUR") ->
                "ÜRETİM HATASI VE YÜZEY KUSURU"
            upper.contains("HİDROLİK") || upper.contains("HIDROLIK") || upper.contains("PNÖMATİK") || upper.contains("PNOMATIK") ->
                "HİDROLİK VE PNÖMATİK"
            upper.contains("MAKİNE") || upper.contains("MAKINE") ->
                "MAKİNE ELEMANLARI"
            upper.contains("DİĞER") || upper.contains("DIGER") ->
                "DİĞER"
            else -> raw.trim().ifBlank { "MAKİNE ELEMANLARI" }
        }
    }

    private fun buildFallbackChatSummary(
        partName: String,
        categoryGroup: String,
        partType: String,
        brandAndModel: String,
        productCodes: List<String>,
        confidenceLevel: ConfidenceLevel
    ): String {
        val codeLine = if (productCodes.isEmpty()) "Okunamadı" else productCodes.joinToString(", ")
        return "Parça: $partName ($partType) | Kategori: $categoryGroup | Marka/Model: $brandAndModel | Kod: $codeLine | Güven: ${confidenceLevel.label}"
    }
}

class FirebasePartVisionGateway(
    private val connectivityChecker: NetworkConnectivityChecker
) : MechanicalVisionGateway {

    val aiRouter = AiRouterService(connectivityChecker)

    companion object {
        private const val TAG = "KaplanVisionAI"
        private const val MODEL_NAME = "gemini-3.8-flash"
        private const val AI_TIMEOUT_MS = 60_000L

        private val partAnalysisSchema = Schema.obj(
            properties = mapOf(
                "partName" to Schema.string("Parçanın veya ekipmanın muhtemel Türkçe adı (ör. Sabit Bilyalı Rulman, Elektrik Panosu Kontaktör Grubu, PLC I/O Modülü, Kaynak Gözenek Hatası)"),
                "categoryGroup" to Schema.enumeration(
                    values = listOf(
                        "MAKİNE ELEMANLARI",
                        "HİDROLİK VE PNÖMATİK",
                        "ELEKTRİK PANOSU VE GÜÇ",
                        "PLC VE OTOMASYON SENSÖRÜ",
                        "ÜRETİM HATASI VE YÜZEY KUSURU",
                        "DİĞER"
                    ),
                    description = "Ana ekipman veya parça kategorisi"
                ),
                "partType" to Schema.string("Parçanın teknik tipi (ör. 6200 Serisi Rulman, 3 Faz MCCB Şalter, S7-1200 Dijital Giriş Modülü, Endüktif Yaklaşım Sensörü)"),
                "moduleTarget" to Schema.enumeration(
                    values = listOf(
                        "BEARING_CATALOG", "SEAL_CATALOG", "GEAR", "PULLEY_BELT",
                        "MECHANICS_KEYWAY", "MECHANICS_SHAFT", "PUMP", "CYLINDER",
                        "PIPE", "MOTOR", "REDUCER", "ELECTRICAL_PANEL",
                        "PLC_AUTOMATION", "MANUFACTURING_DEFECT", "NONE"
                    ),
                    description = "KAPLAN MEKANİK PRO içindeki en uygun katalog veya hesaplama modülü"
                ),
                "physicalFeatures" to Schema.array(
                    items = Schema.string(),
                    description = "Fotoğraftan doğrudan görülebilen fiziksel özellikler ve muhtemel kusur belirtileri"
                ),
                "brandAndModel" to Schema.string("Üzerinde net görünen marka ve model yazısı; yoksa 'Görselden okunamadı'"),
                "productCodes" to Schema.array(
                    items = Schema.string(),
                    description = "Parça/etiket/pano üzerinde gerçekten okunabilen ürün kodları; okunmuyorsa boş liste [] döndür, asla tahmin etme"
                ),
                "probableApplications" to Schema.array(
                    items = Schema.string(),
                    description = "Muhtemel endüstriyel kullanım alanları veya kök neden incelemesi"
                ),
                "undeterminedDetails" to Schema.array(
                    items = Schema.string(),
                    description = "Fotoğraftan kesin belirlenemeyen bilgiler (ör. ölçek referansı olmadığından kesin mm ölçüler, etiket okunmayan teknik değerler)"
                ),
                "confidenceScore" to Schema.double("0.0 ile 1.0 arasında gerçekçi tanıma güven skoru"),
                "isBlurryOrAmbiguous" to Schema.boolean("Fotoğraf bulanık, düşük ışıklı, kısmi kadrajlı veya parça/arıza belirsiz ise true"),
                "imageQualityNote" to Schema.string("Görsel netliği, açı ve okuma kalitesi hakkında kısa mühendislik notu"),
                "recommendedDimensionsPrompt" to Schema.string("Kullanıcıdan kumpas, multimetre veya etiket kontrolüyle doğrulaması istenen somut bilgiler"),
                "alternatives" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "name" to Schema.string("Alternatif parça veya kusur ihtimali"),
                            "category" to Schema.string("Kategorisi"),
                            "reason" to Schema.string("Neden alternatif olabileceği")
                        )
                    ),
                    description = "Parça kimliği belirsizse veya farklı varyantlar mümkünse alternatifler"
                ),
                "chatSummary" to Schema.string("KAPLAN AI sohbet bağlamına aktarılacak kısa teknik özet")
            )
        )
    }

    private val visionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.2f
                responseMimeType = "application/json"
                responseSchema = partAnalysisSchema
            },
            systemInstruction = content {
                text(
                    """
                    Sen KAPLAN MEKANİK PRO uygulamasının çok disiplinli endüstriyel görsel analiz uzmanısın.
                    Desteklenen başlıca kategoriler:
                    - MAKİNE ELEMANLARI: Rulman, Rulman yatağı, Keçe, Dişli, Helis dişli, Konik dişli, Sonsuz vida, Kasnak, V/Triger kayış, Mil, Kama, Kaplin, Zincir dişlisi, Civata/somun.
                    - HİDROLİK VE PNÖMATİK: Hidrolik pompa, Silindir, Piston, Valf, Basınç regülatörü, Pnömatik bağlantılar, Hortum/rekor.
                    - ELEKTRİK PANOSU VE GÜÇ: Elektrik panosu, MCB/MCCB şalter, Kontaktör, Termik röle, Bara/klemens, VFD frekans sürücü, Transformatör.
                    - PLC VE OTOMASYON SENSÖRÜ: PLC CPU/I-O modülü, Endüktif/kapasitif/fotoelektrik sensör, Encoder, Transmitter, 24VDC güç kaynağı.
                    - ÜRETİM HATASI VE YÜZEY KUSURU: Talaşlı imalat tırlama/yüzey bozukluğu, Kaynak gözenek/çatlak/yanma oluğu, Sac büküm çatlağı, Takım aşınması.
                    - DİĞER: Elektrik motoru, Redüktör, Endüstriyel fan, Pompa, Filtre.

                    KRİTİK MÜHENDİSLİK KURALLARI:
                    1. Görselde gerçekten okunmayan ürün kodunu, akım/voltaj değerini, markayı veya standardı ASLA uydurma. Okunamıyorsa productCodes=[] bırak.
                    2. Tek başına fotoğraftan kesin milimetre ölçüsü çıkarma. Kalibreli ölçek referansı yoksa kumpas ölçümü iste ve undeterminedDetails içinde belirt.
                    3. Fotoğraf bulanık, karanlık, çok yakın/uzak veya belirsiz ise isBlurryOrAmbiguous=true yap, confidenceScore değerini düşür (0.15-0.55) ve alternatives listele.
                    4. Birden fazla fotoğraf gönderildiyse tüm açıları birlikte değerlendirerek tek bir tutarlı analiz döndür.
                    5. Tüm metin alanlarını net, profesyonel Türkçe mühendislik diliyle doldur.
                    """.trimIndent()
                )
            }
        )
    }

    private fun buildDisciplineChatModel(
        discipline: EngineeringDiscipline,
        isAutoDetected: Boolean,
        verifiedEngineSummary: String?,
        missingParameterHint: String? = null,
        isTroubleshooting: Boolean = false
    ) = Firebase.ai.generativeModel(
        modelName = MODEL_NAME,
        systemInstruction = content {
            text(
                KaplanAiDisciplineContext.buildMultiDisciplineSystemPrompt(
                    discipline = discipline,
                    isAutoDetected = isAutoDetected,
                    verifiedEngineSummary = verifiedEngineSummary,
                    missingParameterHint = missingParameterHint,
                    isTroubleshooting = isTroubleshooting
                )
            )
        }
    )

    override suspend fun analyzePartImages(
        images: List<Bitmap>,
        userNotes: String,
        dimensionHint: PartDimensionsInput?
    ): Result<PartVisualAnalysisResult> {
        return aiRouter.analyzePartImages(
            images = images,
            userNotes = userNotes,
            dimensionHint = dimensionHint,
            firebaseFallback = { performFirebaseVisionAnalysis(images, userNotes, dimensionHint) }
        )
    }

    private suspend fun performFirebaseVisionAnalysis(
        images: List<Bitmap>,
        userNotes: String,
        dimensionHint: PartDimensionsInput?
    ): Result<PartVisualAnalysisResult> {
        if (images.isEmpty()) {
            return Result.failure(PartVisionException("Analiz için en az bir fotoğraf yüklemelisiniz."))
        }
        if (!connectivityChecker.isConnected()) {
            return Result.failure(
                PartVisionException(
                    message = "İnternet bağlantısı bulunamadı. Görsel analiz için bağlantınızı kontrol edip tekrar deneyin.",
                    isNetworkError = true
                )
            )
        }

        return try {
            val promptText = buildString {
                appendLine("Lütfen yüklenen ${images.size} mekanik parça fotoğrafını birlikte analiz et ve yalnızca JSON şemasına göre yanıt ver.")
                if (userNotes.isNotBlank()) {
                    appendLine("Kullanıcı notu: ${userNotes.trim()}")
                }
                val dimPairs = dimensionHint?.toReadablePairs().orEmpty()
                if (dimPairs.isNotEmpty()) {
                    appendLine("Kullanıcının kumpas ile girdiği ek ölçüler:")
                    dimPairs.forEach { (k, v) -> appendLine("- $k: $v") }
                }
            }

            val requestContent = content {
                images.forEach { bmp -> image(bmp) }
                text(promptText)
            }

            val response = withTimeout(AI_TIMEOUT_MS) {
                visionModel.generateContent(requestContent)
            }

            val rawJson = response.text?.trim()
            if (rawJson.isNullOrBlank()) {
                Result.failure(
                    PartVisionException("Görsel analiz servisi boş yanıt döndürdü. Lütfen tekrar deneyin.")
                )
            } else {
                Result.success(PartAnalysisJsonParser.parseStructuredResponse(rawJson))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Vision AI analysis timed out", e)
            Result.failure(
                PartVisionException(
                    message = "Görsel analiz zaman aşımına uğradı (60 sn). Bağlantınızı kontrol edip tekrar deneyin.",
                    isNetworkError = true,
                    cause = e
                )
            )
        } catch (e: IOException) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Network failure during vision analysis", e)
            Result.failure(
                PartVisionException(
                    message = "Ağ bağlantısı kesildi veya sunucuya ulaşılamadı. Tekrar deneyin.",
                    isNetworkError = true,
                    cause = e
                )
            )
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Firebase AI vision analysis failed", e)
            val mappedMessage = mapFirebaseAiErrorMessage(e)
            Result.failure(
                PartVisionException(
                    message = mappedMessage,
                    isNetworkError = isLikelyNetworkException(e),
                    cause = e
                )
            )
        }
    }

    override suspend fun askFollowUpQuestion(
        question: String,
        activeAnalysis: PartVisualAnalysisResult?,
        catalogSummary: String?,
        chatHistory: List<AiChatTurn>
    ): Result<String> = askDisciplineQuestion(
        question = question,
        discipline = EngineeringDiscipline.MECHANICAL,
        isAutoDetected = true,
        activeAnalysis = activeAnalysis,
        catalogSummary = catalogSummary,
        activeDocumentSummary = null,
        verifiedEngineBundle = null,
        chatHistory = chatHistory
    )

    override suspend fun askDisciplineQuestion(
        question: String,
        discipline: EngineeringDiscipline,
        isAutoDetected: Boolean,
        activeAnalysis: PartVisualAnalysisResult?,
        catalogSummary: String?,
        activeDocumentSummary: String?,
        verifiedEngineBundle: VerifiedEngineCalculationBundle?,
        chatHistory: List<AiChatTurn>
    ): Result<String> {
        return aiRouter.askDisciplineQuestion(
            question = question,
            discipline = discipline,
            isAutoDetected = isAutoDetected,
            activeAnalysis = activeAnalysis,
            catalogSummary = catalogSummary,
            activeDocumentSummary = activeDocumentSummary,
            verifiedEngineBundle = verifiedEngineBundle,
            chatHistory = chatHistory,
            firebaseFallback = {
                performFirebaseDisciplineChat(
                    question = question,
                    discipline = discipline,
                    isAutoDetected = isAutoDetected,
                    activeAnalysis = activeAnalysis,
                    catalogSummary = catalogSummary,
                    activeDocumentSummary = activeDocumentSummary,
                    verifiedEngineBundle = verifiedEngineBundle,
                    chatHistory = chatHistory
                )
            }
        )
    }

    private suspend fun performFirebaseDisciplineChat(
        question: String,
        discipline: EngineeringDiscipline,
        isAutoDetected: Boolean,
        activeAnalysis: PartVisualAnalysisResult?,
        catalogSummary: String?,
        activeDocumentSummary: String?,
        verifiedEngineBundle: VerifiedEngineCalculationBundle?,
        chatHistory: List<AiChatTurn>
    ): Result<String> {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isBlank()) {
            return Result.failure(PartVisionException("Lütfen bir soru yazın."))
        }
        if (!connectivityChecker.isConnected()) {
            return Result.failure(
                PartVisionException(
                    message = "İnternet bağlantısı yok. KAPLAN AI yanıtı için ağ bağlantınızı kontrol edip tekrar deneyin.",
                    isNetworkError = true
                )
            )
        }

        return try {
            val historyContents = buildList {
                if (activeAnalysis != null) {
                    add(
                        content("user") {
                            text(
                                buildString {
                                    appendLine("Aktif Görsel Parça/Ekipman Analiz Bağlamı:")
                                    appendLine("- Parça Adı: ${activeAnalysis.partName}")
                                    appendLine("- Kategori: ${activeAnalysis.categoryGroup}")
                                    appendLine("- Tipi: ${activeAnalysis.partType}")
                                    appendLine("- Marka/Model: ${activeAnalysis.brandAndModel}")
                                    appendLine("- Okunan Kodlar: ${if (activeAnalysis.productCodes.isEmpty()) "Okunamadı" else activeAnalysis.productCodes.joinToString(", ")}")
                                    appendLine("- Fiziksel Özellikler: ${activeAnalysis.physicalFeatures.joinToString("; ")}")
                                    appendLine("- Güven Düzeyi: ${activeAnalysis.confidenceLevel.label} (%${(activeAnalysis.confidenceScore * 100).toInt()})")
                                    if (!catalogSummary.isNullOrBlank()) {
                                        appendLine("- Katalog / Ölçü Eşleşme Durumu: $catalogSummary")
                                    }
                                }
                            )
                        }
                    )
                    add(
                        content("model") {
                            text("Görsel analiz bağlamı alındı; parça özellikleri ve ölçü sınırlarına sadık kalarak yanıtlayacağım.")
                        }
                    )
                }

                if (!activeDocumentSummary.isNullOrBlank()) {
                    add(
                        content("user") {
                            text("Aktif Teknik Belge / Şema Bağlamı:\n$activeDocumentSummary")
                        }
                    )
                    add(
                        content("model") {
                            text("Teknik belge ve şema bağlamı alındı.")
                        }
                    )
                }

                chatHistory.takeLast(8).forEach { turn ->
                    add(
                        content(if (turn.isUser) "user" else "model") {
                            text(turn.text)
                        }
                    )
                }
            }

            val missingGuidance = if (verifiedEngineBundle == null) {
                KaplanAiCalculationBridge.detectMissingParametersHint(cleanQuestion, discipline)?.toPromptNote()
            } else {
                null
            }
            val isTroubleshooting = KaplanAiDisciplineContext.isTroubleshootingQuery(cleanQuestion)

            val modelToUse = buildDisciplineChatModel(
                discipline = discipline,
                isAutoDetected = isAutoDetected,
                verifiedEngineSummary = verifiedEngineBundle?.toAiPromptContext(),
                missingParameterHint = missingGuidance,
                isTroubleshooting = isTroubleshooting
            )

            val chat = modelToUse.startChat(history = historyContents)
            val response = withTimeout(AI_TIMEOUT_MS) {
                chat.sendMessage(cleanQuestion)
            }
            val answer = response.text?.trim()
            if (answer.isNullOrBlank()) {
                Result.failure(PartVisionException("Yapay zekâ asistanından boş yanıt alındı. Tekrar deneyin."))
            } else {
                Result.success(answer)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Follow-up chat timed out", e)
            Result.failure(
                PartVisionException(
                    message = "Yanıt süresi zaman aşımına uğradı. Lütfen tekrar deneyin.",
                    isNetworkError = true,
                    cause = e
                )
            )
        } catch (e: IOException) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Network error in AI chat", e)
            Result.failure(
                PartVisionException(
                    message = "Ağ bağlantısı kesildi. Bağlantınızı kontrol edip tekrar deneyin.",
                    isNetworkError = true,
                    cause = e
                )
            )
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Firebase AI chat failed", e)
            Result.failure(
                PartVisionException(
                    message = mapFirebaseAiErrorMessage(e),
                    isNetworkError = isLikelyNetworkException(e),
                    cause = e
                )
            )
        }
    }

    private fun isLikelyNetworkException(e: Exception): Boolean {
        val msg = e.localizedMessage.orEmpty().lowercase()
        return msg.contains("network") ||
            msg.contains("unable to resolve host") ||
            msg.contains("timeout") ||
            msg.contains("connect") ||
            msg.contains("socket")
    }

    private fun mapFirebaseAiErrorMessage(e: Exception): String {
        val raw = e.localizedMessage ?: "Bilinmeyen API hatası"
        val lower = raw.lowercase()
        return when {
            lower.contains("403") || lower.contains("app check") ->
                "Güvenlik doğrulaması (App Check) başarısız oldu (HTTP 403). Lütfen tekrar deneyin. ($raw)"
            lower.contains("429") || lower.contains("quota") ->
                "Servis kullanım kotasına ulaşıldı. Kısa süre sonra tekrar deneyin."
            isLikelyNetworkException(e) ->
                "Sunucuya ulaşılamadı veya ağ bağlantısı kesildi. Tekrar deneyin."
            else ->
                "Görsel analiz servisi hata döndürdü: $raw"
        }
    }
}
