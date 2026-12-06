package com.example.domain.docanalysis

import android.util.Log
import com.example.BuildConfig
import com.example.domain.ai.provider.AiSecretsConfig
import com.example.domain.ai.provider.GeminiDirectApiClient
import com.example.domain.recognition.NetworkConnectivityChecker
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class TechDocException(
    override val message: String,
    val isNetworkError: Boolean = false,
    cause: Throwable? = null
) : Exception(message, cause)

interface TechDocumentVisionGateway {
    suspend fun analyzeDocument(document: LoadedTechDocument): Result<TechDocumentAnalysisResult>
}

object TechDocumentJsonParser {

    private val invalidPlaceholders = setOf(
        "yok", "okunamadı", "belirsiz", "bilinmiyor", "n/a", "none", "null", "-", "—"
    )

    fun parseStructuredResponse(
        jsonString: String,
        sourceDocument: LoadedTechDocument
    ): TechDocumentAnalysisResult {
        val json = JSONObject(jsonString.trim())

        val partNameOrTitle = json.optString("partNameOrTitle", "").trim()
            .ifBlank { sourceDocument.fileName.substringBeforeLast('.') }
        val drawingNumber = cleanTextField(json.optString("drawingNumber", ""))
            .ifBlank { "Belgeden okunamadı" }
        val docType = when (json.optString("docType", "").trim().uppercase()) {
            "MANUFACTURER_CATALOG" -> TechDocType.MANUFACTURER_CATALOG
            "ELECTRICAL_SCHEMATIC" -> TechDocType.ELECTRICAL_SCHEMATIC
            "HYDRAULIC_CIRCUIT" -> TechDocType.HYDRAULIC_CIRCUIT
            "PNEUMATIC_CIRCUIT" -> TechDocType.PNEUMATIC_CIRCUIT
            "PLC_WIRING_DIAGRAM" -> TechDocType.PLC_WIRING_DIAGRAM
            "STRUCTURAL_STEEL_DRAWING" -> TechDocType.STRUCTURAL_STEEL_DRAWING
            "MIXED_ENGINEERING_DOC" -> TechDocType.MIXED_ENGINEERING_DOC
            else -> TechDocType.TECHNICAL_DRAWING
        }
        val categoryHint = json.optString("detectedPartCategoryHint", "").trim()
            .ifBlank { "Genel Mekanik Belge" }
        val materialRawText = cleanTextField(json.optString("materialRawText", ""))
            .ifBlank { "Belirtilmedi / Okunamadı" }
        val heatTreatment = cleanTextField(json.optString("heatTreatmentAndHardness", ""))
            .ifBlank { "Belirtilmedi" }
        val threadSpecs = parseStringList(json.optJSONArray("threadSpecs"))

        val dimensions = parseDimensions(json.optJSONArray("dimensions"))
        val rawGdt = parseGdtList(json.optJSONArray("gdtAndTolerances"))
        val gdtAndTolerances = TechMaterialAndToleranceVerifier.enrichGdtStandardReferences(rawGdt)
        val surfaceRoughness = parseSurfaceRoughness(json.optJSONArray("surfaceRoughness"))
        val weldSymbols = parseWeldSymbols(json.optJSONArray("weldSymbols"))
        val catalogEntries = parseCatalogRows(json.optJSONArray("catalogEntries"))

        val uncertainFields = parseStringList(json.optJSONArray("uncertainOrUnreadableFields")).toMutableList()
        sourceDocument.pages.forEach { page ->
            page.lowResolutionWarning?.let { warn ->
                if (uncertainFields.none { it.contains("Sayfa ${page.pageNumber}") && it.contains("çözünürlük", ignoreCase = true) }) {
                    uncertainFields.add(warn)
                }
            }
        }
        if (sourceDocument.isPageTruncated) {
            uncertainFields.add(
                "Belge toplam ${sourceDocument.totalPageCount} sayfa; güvenli limit gereği Sayfa ${sourceDocument.analyzedStartPage}–${sourceDocument.analyzedEndPage} analiz edildi."
            )
        }

        val aiTechnicalSummary = json.optString("aiTechnicalSummary", "").trim()
            .ifBlank { "$partNameOrTitle ($drawingNumber) için ön teknik belge analizi tamamlandı." }

        val materialVerification = TechMaterialAndToleranceVerifier.matchMaterialInLibrary(
            materialRawText = materialRawText,
            heatTreatmentAndHardness = heatTreatment,
            pageNumber = 1
        )

        val moduleProposals = TechMaterialAndToleranceVerifier.buildModuleTransferProposals(
            partNameOrTitle = partNameOrTitle,
            detectedPartCategoryHint = categoryHint,
            dimensions = dimensions,
            catalogEntries = catalogEntries
        )

        return TechDocumentAnalysisResult(
            partNameOrTitle = partNameOrTitle,
            drawingNumber = drawingNumber,
            docType = docType,
            detectedPartCategoryHint = categoryHint,
            materialRawText = materialRawText,
            heatTreatmentAndHardness = heatTreatment,
            threadSpecs = threadSpecs,
            dimensions = dimensions,
            gdtAndTolerances = gdtAndTolerances,
            surfaceRoughness = surfaceRoughness,
            weldSymbols = weldSymbols,
            catalogEntries = catalogEntries,
            uncertainOrUnreadableFields = uncertainFields.distinct(),
            aiTechnicalSummary = aiTechnicalSummary,
            materialVerification = materialVerification,
            moduleProposals = moduleProposals
        )
    }

    private fun cleanTextField(raw: String): String {
        val t = raw.trim()
        return if (t.isBlank() || t.lowercase() in invalidPlaceholders) "" else t
    }

    private fun parseStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i, "").trim()
            if (s.isNotBlank() && s.lowercase() !in invalidPlaceholders) {
                list.add(s)
            }
        }
        return list
    }

    private fun parseDimensions(arr: JSONArray?): List<DocExtractedDimension> {
        if (arr == null) return emptyList()
        val list = mutableListOf<DocExtractedDimension>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val label = o.optString("label", "").trim().ifBlank { "Ölçü" }
            val rawVal = o.optString("rawValueText", "").trim()
            if (rawVal.isBlank() || rawVal.lowercase() in invalidPlaceholders) continue
            val nominal = if (o.has("nominalMm") && !o.isNull("nominalMm")) {
                o.optDouble("nominalMm").takeIf { it > 0.0 && !it.isNaN() }
            } else null
            val tol = cleanTextField(o.optString("toleranceText", ""))
            val kind = when (o.optString("kind", "").trim().uppercase()) {
                "DIAMETER" -> DimensionKind.DIAMETER
                "BORE" -> DimensionKind.BORE
                "KEYWAY_SLOT" -> DimensionKind.KEYWAY_SLOT
                "LENGTH" -> DimensionKind.LENGTH
                "WIDTH" -> DimensionKind.WIDTH
                "THICKNESS" -> DimensionKind.THICKNESS
                "THREAD" -> DimensionKind.THREAD
                "RADIUS_CHAMFER" -> DimensionKind.RADIUS_CHAMFER
                else -> DimensionKind.OTHER
            }
            val pageNum = o.optInt("pageNumber", 1).coerceAtLeast(1)
            val zone = o.optString("drawingZone", "").trim().ifBlank { "Ana Görünüş" }
            list.add(
                DocExtractedDimension(
                    label = label,
                    rawValueText = rawVal,
                    nominalMm = nominal,
                    toleranceText = tol,
                    kind = kind,
                    pageNumber = pageNum,
                    drawingZone = zone
                )
            )
        }
        return list
    }

    private fun parseGdtList(arr: JSONArray?): List<DocGdtEntry> {
        if (arr == null) return emptyList()
        val list = mutableListOf<DocGdtEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val charName = o.optString("characteristic", "").trim()
            val tolVal = o.optString("toleranceValueText", "").trim()
            if (charName.isBlank() && tolVal.isBlank()) continue
            list.add(
                DocGdtEntry(
                    characteristic = charName.ifBlank { "Tolerans" },
                    symbol = o.optString("symbol", "").trim(),
                    toleranceValueText = tolVal.ifBlank { "Belirsiz" },
                    datumReferences = o.optString("datumReferences", "").trim(),
                    meaningExplanation = o.optString("meaningExplanation", "").trim(),
                    standardReference = o.optString("standardReference", "").trim(),
                    isUncertainFromImage = o.optBoolean("isUncertainFromImage", false),
                    pageNumber = o.optInt("pageNumber", 1).coerceAtLeast(1),
                    drawingZone = o.optString("drawingZone", "").trim().ifBlank { "Çizim Çerçevesi" }
                )
            )
        }
        return list
    }

    private fun parseSurfaceRoughness(arr: JSONArray?): List<DocSurfaceRoughnessEntry> {
        if (arr == null) return emptyList()
        val list = mutableListOf<DocSurfaceRoughnessEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val symbolOrRa = o.optString("symbolOrRa", "").trim()
            if (symbolOrRa.isBlank()) continue
            list.add(
                DocSurfaceRoughnessEntry(
                    symbolOrRa = symbolOrRa,
                    locationNote = o.optString("locationNote", "").trim().ifBlank { "Belirtilen yüzey" },
                    standardReference = o.optString("standardReference", "").trim().ifBlank { "ISO 1302 / ISO 21920" },
                    pageNumber = o.optInt("pageNumber", 1).coerceAtLeast(1),
                    drawingZone = o.optString("drawingZone", "").trim().ifBlank { "Yüzey" }
                )
            )
        }
        return list
    }

    private fun parseWeldSymbols(arr: JSONArray?): List<DocWeldSymbolEntry> {
        if (arr == null) return emptyList()
        val list = mutableListOf<DocWeldSymbolEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val weldType = o.optString("weldType", "").trim()
            if (weldType.isBlank()) continue
            list.add(
                DocWeldSymbolEntry(
                    weldType = weldType,
                    sizeOrLength = o.optString("sizeOrLength", "").trim(),
                    standardReference = o.optString("standardReference", "").trim().ifBlank { "ISO 2553 / EN 22553" },
                    pageNumber = o.optInt("pageNumber", 1).coerceAtLeast(1),
                    drawingZone = o.optString("drawingZone", "").trim().ifBlank { "Kaynak Alanı" }
                )
            )
        }
        return list
    }

    private fun parseCatalogRows(arr: JSONArray?): List<DocCatalogTableRow> {
        if (arr == null) return emptyList()
        val list = mutableListOf<DocCatalogTableRow>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val code = cleanTextField(o.optString("productCode", ""))
            val cat = o.optString("partCategory", "").trim()
            if (code.isBlank() && cat.isBlank()) continue
            val d = if (o.has("innerDiameterMm") && !o.isNull("innerDiameterMm")) o.optDouble("innerDiameterMm").takeIf { it > 0 } else null
            val outerD = if (o.has("outerDiameterMm") && !o.isNull("outerDiameterMm")) o.optDouble("outerDiameterMm").takeIf { it > 0 } else null
            val b = if (o.has("widthMm") && !o.isNull("widthMm")) o.optDouble("widthMm").takeIf { it > 0 } else null
            list.add(
                DocCatalogTableRow(
                    partCategory = cat.ifBlank { "Mekanik Eleman" },
                    productCode = code.ifBlank { "Kod belirtilmedi" },
                    manufacturer = cleanTextField(o.optString("manufacturer", "")).ifBlank { "Belirtilmedi" },
                    innerDiameterMm = d,
                    outerDiameterMm = outerD,
                    widthMm = b,
                    dimensionsSummary = o.optString("dimensionsSummary", "").trim(),
                    materialInfo = o.optString("materialInfo", "").trim(),
                    loadCapacityOrRating = o.optString("loadCapacityOrRating", "").trim(),
                    speedLimit = o.optString("speedLimit", "").trim(),
                    operatingTemp = o.optString("operatingTemp", "").trim(),
                    pressureLimit = o.optString("pressureLimit", "").trim(),
                    mountingNotes = o.optString("mountingNotes", "").trim(),
                    pageNumber = o.optInt("pageNumber", 1).coerceAtLeast(1),
                    drawingZone = o.optString("drawingZone", "").trim().ifBlank { "Katalog Tablosu" }
                )
            )
        }
        return list
    }
}

class FirebaseTechDocumentVisionGateway(
    private val connectivityChecker: NetworkConnectivityChecker
) : TechDocumentVisionGateway {

    private val geminiDirectClient by lazy {
        GeminiDirectApiClient(
            OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(DOC_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                .writeTimeout(DOC_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                .build()
        )
    }

    companion object {
        private const val TAG = "KaplanDocVisionAI"
        private const val MODEL_NAME = "gemini-3.8-flash"
        private const val DOC_TIMEOUT_MS = 90_000L

        private val docAnalysisSchema = Schema.obj(
            properties = mapOf(
                "partNameOrTitle" to Schema.string("Parça adı veya belge başlığı"),
                "drawingNumber" to Schema.string("Teknik resim / doküman numarası (yoksa boş bırak)"),
                "docType" to Schema.enumeration(
                    values = listOf(
                        "TECHNICAL_DRAWING",
                        "MANUFACTURER_CATALOG",
                        "ELECTRICAL_SCHEMATIC",
                        "HYDRAULIC_CIRCUIT",
                        "PNEUMATIC_CIRCUIT",
                        "PLC_WIRING_DIAGRAM",
                        "STRUCTURAL_STEEL_DRAWING",
                        "MIXED_ENGINEERING_DOC"
                    ),
                    description = "Belge veya şema tipi"
                ),
                "detectedPartCategoryHint" to Schema.string("Parça veya şema sınıfı (ör. Mil, Rulman, Keçe, Dişli, Elektrik Şeması, Hidrolik Devre, Pnömatik Devre, PLC Bağlantı Şeması, Çelik Konstrüksiyon)"),
                "materialRawText" to Schema.string("Antette veya metinde yazan tam malzeme adı/standardı (ör. C45, 42CrMo4, S355J2, AISI 304)"),
                "heatTreatmentAndHardness" to Schema.string("Isıl işlem ve sertlik bilgisi (ör. 58-62 HRC indüksiyon, veya 'Belirtilmedi')"),
                "threadSpecs" to Schema.array(
                    items = Schema.string(),
                    description = "Vida/diş bilgileri (ör. M12x1.75 - 6g, G1/2 BSP)"
                ),
                "dimensions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "label" to Schema.string(),
                            "rawValueText" to Schema.string(),
                            "nominalMm" to Schema.double(),
                            "toleranceText" to Schema.string(),
                            "kind" to Schema.enumeration(
                                values = listOf("DIAMETER", "BORE", "KEYWAY_SLOT", "LENGTH", "WIDTH", "THICKNESS", "THREAD", "RADIUS_CHAMFER", "OTHER")
                            ),
                            "pageNumber" to Schema.integer(),
                            "drawingZone" to Schema.string()
                        )
                    ),
                    description = "Belgede net okunabilen ölçüler ve sayfa/alan referansları"
                ),
                "gdtAndTolerances" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "characteristic" to Schema.string(),
                            "symbol" to Schema.string(),
                            "toleranceValueText" to Schema.string(),
                            "datumReferences" to Schema.string(),
                            "meaningExplanation" to Schema.string(),
                            "standardReference" to Schema.string(),
                            "isUncertainFromImage" to Schema.boolean(),
                            "pageNumber" to Schema.integer(),
                            "drawingZone" to Schema.string()
                        )
                    ),
                    description = "Boyutsal toleranslar, geçmeler (ISO 286) ve GD&T geometrik toleranslar (ISO 1101)"
                ),
                "surfaceRoughness" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "symbolOrRa" to Schema.string(),
                            "locationNote" to Schema.string(),
                            "standardReference" to Schema.string(),
                            "pageNumber" to Schema.integer(),
                            "drawingZone" to Schema.string()
                        )
                    )
                ),
                "weldSymbols" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "weldType" to Schema.string(),
                            "sizeOrLength" to Schema.string(),
                            "standardReference" to Schema.string(),
                            "pageNumber" to Schema.integer(),
                            "drawingZone" to Schema.string()
                        )
                    )
                ),
                "catalogEntries" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "partCategory" to Schema.string(),
                            "productCode" to Schema.string(),
                            "manufacturer" to Schema.string(),
                            "innerDiameterMm" to Schema.double(),
                            "outerDiameterMm" to Schema.double(),
                            "widthMm" to Schema.double(),
                            "dimensionsSummary" to Schema.string(),
                            "materialInfo" to Schema.string(),
                            "loadCapacityOrRating" to Schema.string(),
                            "speedLimit" to Schema.string(),
                            "operatingTemp" to Schema.string(),
                            "pressureLimit" to Schema.string(),
                            "mountingNotes" to Schema.string(),
                            "pageNumber" to Schema.integer(),
                            "drawingZone" to Schema.string()
                        )
                    ),
                    description = "Katalog tablolarındaki rulman, keçe, dişli, kasnak veya bağlantı ürünü satırları"
                ),
                "uncertainOrUnreadableFields" to Schema.array(
                    items = Schema.string(),
                    description = "Okunamayan, bulanık veya kesinleştirilemeyen ölçü ve semboller"
                ),
                "aiTechnicalSummary" to Schema.string("Türkçe mühendislik teknik özet yorumu")
            )
        )
    }

    private val docModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.15f
                responseMimeType = "application/json"
                responseSchema = docAnalysisSchema
            },
            systemInstruction = content {
                text(
                    """
                    Sen KAPLAN MEKANİK PRO uygulamasının Çok Disiplinli Teknik Belge, Şema, GD&T ve Katalog Analiz uzmanısın.
                    Desteklenen belge türleri:
                    - Mekanik imalat teknik resimleri, GD&T, toleranslar (ISO 286 / ISO 1101) ve üretici katalogları.
                    - Elektrik şemaları / tek hat / pano devreleri (kablo kesiti, sigorta/şalter değerleri, faz/gerilim etiketleri).
                    - Hidrolik ve Pnömatik devre şemaları (ISO 1219 valfler, pompa/silindir çapları, çalışma basınçları).
                    - PLC bağlantı ve I/O şemaları (IEC 61131 dijital/analog I/O, 24VDC/4-20mA/0-10V etiketleri).
                    - İnşaat / Çelik konstrüksiyon çizimleri (IPE/HEA/HEB/UPN profiller, donatı çapları, kaynak sembolleri).

                    KRİTİK MÜHENDİSLİK VE DOĞRULAMA KURALLARI:
                    1. Okunamayan, silik veya düşük çözünürlüklü ölçü, resim numarası, kablo kesiti, basınç değeri, tolerans veya malzeme bilgisini ASLA UYDURMA. Okunamıyorsa "uncertainOrUnreadableFields" listesine ekle.
                    2. Çıkarılan HER bilgi için doğru "pageNumber" ve mümkünse "drawingZone" (ör. "Antet", "Kesit A-A", "Ana Görünüş", "Tablo 1", "Bölge B3") belirt.
                    3. Boyutsal geçmeleri (ör. H7/g6) "ISO 286-1:2010 & ISO 286-2:2010", geometrik toleransları (○, ⌭, //, ⊥, ⌖, ↗/⌰) "ISO 1101:2017" standardıyla açıkla; görselden kesin okunmayan sembollerde "isUncertainFromImage": true yap.
                    4. Katalog veya devre şeması belgelerinde okunan bileşen kodlarını, elektriksel/hidrolik/pnömatik etiket değerlerini ve sayfa konumlarını yapılandırılmış şekilde listele.
                    5. Yalnızca JSON şemasına uygun Türkçe yanıt döndür.
                    """.trimIndent()
                )
            }
        )
    }

    override suspend fun analyzeDocument(document: LoadedTechDocument): Result<TechDocumentAnalysisResult> {
        if (!document.hasAnyReadableTextOrBitmap()) {
            return Result.failure(TechDocException("Belgeden okunabilir sayfa görseli veya metin elde edilemedi."))
        }
        if (!connectivityChecker.isConnected()) {
            return Result.failure(
                TechDocException(
                    message = "İnternet bağlantısı yok. Yapay zekâ destekli teknik çizim ve GD&T analizi için ağ bağlantınızı kontrol edip tekrar deneyin.",
                    isNetworkError = true
                )
            )
        }

        return try {
            val prompt = buildString {
                appendLine("Dosya Adı: ${document.fileName}")
                appendLine("Biçim: ${document.format.label} | Toplam Sayfa: ${document.totalPageCount} | Analiz Edilen Sayfalar: ${document.analyzedStartPage}-${document.analyzedEndPage}")
                appendLine()
                document.pages.forEach { page ->
                    appendLine("=== SAYFA ${page.pageNumber} ===")
                    if (page.isLowResolution && page.lowResolutionWarning != null) {
                        appendLine("UYARI: ${page.lowResolutionWarning}")
                    }
                    val rawEvidence = page.combinedRawTextEvidence()
                    if (rawEvidence.isNotBlank()) {
                        appendLine(rawEvidence.take(6000))
                    } else {
                        appendLine("Ham metin bulunamadı; sayfa görselini incele.")
                    }
                    appendLine()
                }
            }

            // 1. Direct Gemini API if configured
            if (AiSecretsConfig.isGeminiKeyConfigured) {
                try {
                    val pageBitmaps = document.pages.mapNotNull { it.bitmap }
                    if (pageBitmaps.isNotEmpty()) {
                        val directResult = geminiDirectClient.analyzeImages(
                            images = pageBitmaps,
                            prompt = prompt,
                            systemPrompt = "Sen KAPLAN MEKANİK PRO uygulamasının Çok Disiplinli Teknik Belge, Şema, GD&T ve Katalog Analiz uzmanısın. Yalnızca belirtilen JSON formatında yanıt ver.",
                            responseJsonSchema = null
                        )
                        if (directResult.isSuccess) {
                            val rawDirectJson = directResult.getOrNull().orEmpty()
                            if (rawDirectJson.isNotBlank()) {
                                return Result.success(TechDocumentJsonParser.parseStructuredResponse(rawDirectJson, document))
                            }
                        }
                    }
                } catch (e: Exception) {
                    if (BuildConfig.DEBUG) Log.w(TAG, "Direct Gemini document analysis failed, falling back to Firebase AI", e)
                }
            }

            // 2. Firebase AI Logic fallback
            val reqContent = content {
                document.pages.forEach { page ->
                    page.bitmap?.let { bmp -> image(bmp) }
                }
                text(prompt)
            }

            val response = withTimeout(DOC_TIMEOUT_MS) {
                docModel.generateContent(reqContent)
            }

            val rawJson = response.text?.trim()
            if (rawJson.isNullOrBlank()) {
                Result.failure(TechDocException("Belge analiz servisi boş yanıt döndürdü. Lütfen tekrar deneyin."))
            } else {
                Result.success(TechDocumentJsonParser.parseStructuredResponse(rawJson, document))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Document analysis timeout", e)
            Result.failure(
                TechDocException(
                    message = "Belge analizi zaman aşımına uğradı (90 sn). Çok sayfalı belgelerde sayfa aralığını küçültüp tekrar deneyin.",
                    isNetworkError = true,
                    cause = e
                )
            )
        } catch (e: IOException) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Document analysis IO network error", e)
            Result.failure(
                TechDocException(
                    message = "Ağ bağlantısı kesildi. Tekrar deneyin.",
                    isNetworkError = true,
                    cause = e
                )
            )
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Document analysis API failure", e)
            val raw = e.localizedMessage ?: "Bilinmeyen hata"
            val isNet = raw.lowercase().let {
                it.contains("network") || it.contains("timeout") || it.contains("connect") || it.contains("host")
            }
            Result.failure(
                TechDocException(
                    message = when {
                        raw.contains("403") -> "App Check doğrulaması başarısız oldu (HTTP 403). Lütfen tekrar deneyin."
                        raw.contains("429") -> "API kullanım kotasına ulaşıldı. Kısa süre sonra tekrar deneyin."
                        isNet -> "Sunucuya ulaşılamadı. Bağlantınızı kontrol edip tekrar deneyin."
                        else -> "Belge analiz hatası: $raw"
                    },
                    isNetworkError = isNet,
                    cause = e
                )
            )
        }
    }
}
