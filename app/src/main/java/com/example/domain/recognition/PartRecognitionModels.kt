package com.example.domain.recognition

import android.graphics.Bitmap
import android.net.Uri
import com.example.data.db.BearingCatalogEntity
import com.example.data.db.SealCatalogEntity
import com.example.domain.calculations.BearingDimensionMatchItem
import com.example.domain.calculations.SealDimensionMatchItem

enum class PartModuleTarget(val route: String?, val displayLabel: String) {
    BEARING_CATALOG("bearing_catalog", "Rulman Kataloğu"),
    SEAL_CATALOG("seal_catalog", "Keçe Kataloğu"),
    GEAR("gear", "Dişli Hesaplama"),
    PULLEY_BELT("pulley_belt", "Kasnak ve Kayış Hesaplama"),
    MECHANICS_SHAFT("mechanics", "Mil ve Şaft Hesaplama"),
    MECHANICS_KEYWAY("keyway", "Mil & Kama Hesaplama (DIN 6885)"),
    PUMP("pump", "Pompa Hesaplamaları"),
    CYLINDER("cylinder", "Piston ve Silindir"),
    PIPE("pipe", "Boru & Basınç Kaybı"),
    MOTOR("motor", "Motor & Redüktör"),
    REDUCER("reducer", "Redüktör Hesaplama"),
    ELECTRICAL_PANEL("elec_breaker_selection", "Elektrik Panosu & Koruma"),
    PLC_AUTOMATION("auto_plc_io", "PLC, Sensör ve Otomasyon"),
    MANUFACTURING_DEFECT("mfg_machining_cutting", "İmalat & Yüzey / Üretim Kusuru"),
    NONE(null, "Genel Mühendislik Değerlendirmesi")
}

enum class ConfidenceLevel(val label: String) {
    YUKSEK("Yüksek Güven"),
    ORTA("Orta Güven"),
    DUSUK("Düşük Güven"),
    BELIRSIZ("Belirsiz / Doğrulama Gerekli")
}

enum class PhotoSourceType(val label: String) {
    CAMERA("Kamera"),
    GALLERY("Galeri"),
    TEST("Önizleme")
}

data class SelectedPartPhoto(
    val id: String,
    val uri: Uri?,
    val bitmap: Bitmap,
    val compressedBytesCount: Int,
    val sourceType: PhotoSourceType,
    val tempFilePath: String? = null
)

data class PartDimensionsInput(
    val innerDiameterMm: String = "",
    val outerDiameterMm: String = "",
    val widthMm: String = "",
    val lengthMm: String = "",
    val thicknessMm: String = "",
    val extraSpec: String = ""
) {
    fun hasAnyNumericDimension(): Boolean {
        return listOf(innerDiameterMm, outerDiameterMm, widthMm, lengthMm, thicknessMm)
            .any { it.trim().replace(",", ".").toDoubleOrNull()?.let { v -> v > 0.0 } == true }
    }

    fun parsedInnerDiameter(): Double? = innerDiameterMm.trim().replace(",", ".").toDoubleOrNull()?.takeIf { it > 0.0 }
    fun parsedOuterDiameter(): Double? = outerDiameterMm.trim().replace(",", ".").toDoubleOrNull()?.takeIf { it > 0.0 }
    fun parsedWidth(): Double? = widthMm.trim().replace(",", ".").toDoubleOrNull()?.takeIf { it > 0.0 }
    fun parsedLength(): Double? = lengthMm.trim().replace(",", ".").toDoubleOrNull()?.takeIf { it > 0.0 }
    fun parsedThickness(): Double? = thicknessMm.trim().replace(",", ".").toDoubleOrNull()?.takeIf { it > 0.0 }

    fun toReadablePairs(): List<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        parsedInnerDiameter()?.let { list.add("İç Çap (d)" to "$it mm") }
        parsedOuterDiameter()?.let { list.add("Dış Çap (D)" to "$it mm") }
        parsedWidth()?.let { list.add("Genişlik (b/B)" to "$it mm") }
        parsedLength()?.let { list.add("Uzunluk (L)" to "$it mm") }
        parsedThickness()?.let { list.add("Kalınlık (t)" to "$it mm") }
        if (extraSpec.isNotBlank()) list.add("Özel Ölçü / Not" to extraSpec.trim())
        return list
    }
}

enum class DimensionFieldKey {
    INNER_DIAMETER,
    OUTER_DIAMETER,
    WIDTH,
    LENGTH,
    THICKNESS,
    EXTRA_SPEC
}

data class PartDimensionFieldConfig(
    val key: DimensionFieldKey,
    val label: String,
    val unit: String,
    val helper: String
)

data class PartAlternativeCandidate(
    val name: String,
    val category: String,
    val reason: String
)

data class PartVisualAnalysisResult(
    val partName: String,
    val categoryGroup: String,
    val partType: String,
    val moduleTarget: PartModuleTarget,
    val physicalFeatures: List<String>,
    val brandAndModel: String,
    val productCodes: List<String>,
    val probableApplications: List<String>,
    val undeterminedDetails: List<String>,
    val confidenceScore: Double,
    val confidenceLevel: ConfidenceLevel,
    val isBlurryOrAmbiguous: Boolean,
    val imageQualityNote: String,
    val recommendedDimensionsPrompt: String,
    val alternatives: List<PartAlternativeCandidate>,
    val chatSummary: String
)

data class PartCatalogIntegrationResult(
    val catalogChecked: Boolean = false,
    val checkedCatalogName: String = "",
    val isVisualOnlyNotice: String =
        "Not: Görsel tanıma tek başına katalogda kesin parça eşleşmesi değildir; doğrulama için marka/kod veya kumpas ölçüleri esas alınır.",
    val bearingExactMatches: List<BearingDimensionMatchItem> = emptyList(),
    val bearingNearMatches: List<BearingDimensionMatchItem> = emptyList(),
    val bearingCodeMatches: List<BearingCatalogEntity> = emptyList(),
    val sealExactMatches: List<SealDimensionMatchItem> = emptyList(),
    val sealNearMatches: List<SealDimensionMatchItem> = emptyList(),
    val sealCodeMatches: List<SealCatalogEntity> = emptyList(),
    val targetModuleRoute: String? = null,
    val targetModuleLabel: String = "",
    val moduleGuidance: String = ""
) {
    fun hasAnyCatalogMatch(): Boolean {
        return bearingExactMatches.isNotEmpty() ||
            bearingNearMatches.isNotEmpty() ||
            bearingCodeMatches.isNotEmpty() ||
            sealExactMatches.isNotEmpty() ||
            sealNearMatches.isNotEmpty() ||
            sealCodeMatches.isNotEmpty()
    }
}

sealed interface PartAnalysisUiState {
    data object Idle : PartAnalysisUiState
    data object PreparingImages : PartAnalysisUiState
    data class Analyzing(val imageCount: Int) : PartAnalysisUiState
    data class Success(
        val analysis: PartVisualAnalysisResult,
        val catalogIntegration: PartCatalogIntegrationResult
    ) : PartAnalysisUiState
    data class Error(
        val message: String,
        val isNetworkError: Boolean = false,
        val canRetry: Boolean = true
    ) : PartAnalysisUiState
}

data class AiChatTurn(
    val isUser: Boolean,
    val text: String
)

object MechanicalPartTaxonomy {
    val machineElements = listOf(
        "Rulman", "Rulman yatağı", "Keçe", "Dişli", "Helis dişli", "Konik dişli",
        "Sonsuz vida", "Kasnak", "V kayış", "Triger kayış", "Poly-V kayış",
        "Mil", "Kama", "Kaplin", "Zincir dişlisi", "Civata ve somun"
    )

    val hydraulicAndPneumatic = listOf(
        "Hidrolik pompa", "Hidrolik silindir", "Piston", "Valf",
        "Basınç regülatörü", "Pnömatik bağlantılar", "Hortum ve rekorlar"
    )

    val otherIndustrialParts = listOf(
        "Elektrik motoru", "Redüktör", "Endüstriyel fan",
        "Pompa", "Filtre", "Mekanik bağlantı elemanları"
    )

    val electricalPanels = listOf(
        "Elektrik panosu", "Kompakt şalter (MCCB)", "Otomatik sigorta (MCB)",
        "Kontaktör ve termik röle", "Frekans sürücü (VFD)", "Klemens ve bara grubu"
    )

    val plcAndSensors = listOf(
        "PLC CPU / I/O modülü", "Endüktif / kapasitif sensör", "Fotoelektrik sensör",
        "Artımsal / mutlak encoder", "Basınç / seviye transmitteri", "Güç kaynağı (24 VDC)"
    )

    val manufacturingDefects = listOf(
        "Talaşlı imalat yüzey kusuru / titreşim izi", "Kaynak dikişi gözenek / çatlak hatası",
        "Sac büküm yırtılması / ezilme", "Kesici takım aşınması / yanma izi"
    )

    val allSupportedParts: List<String> =
        machineElements + hydraulicAndPneumatic + otherIndustrialParts +
            electricalPanels + plcAndSensors + manufacturingDefects

    val followUpQuestions = listOf(
        "Bu parça ne işe yarar?",
        "Hangi makinelerde kullanılır?",
        "Bunun yerine hangi parça kullanılabilir?",
        "Bu parçanın ölçülerini nasıl alabilirim?",
        "Hangi katalogda bulabilirim?",
        "Bu parçanın arızası nasıl anlaşılır?"
    )

    fun inferModuleTarget(
        partName: String,
        partType: String,
        categoryGroup: String,
        rawHint: String? = null
    ): PartModuleTarget {
        val hintUpper = rawHint?.trim()?.uppercase().orEmpty()
        when (hintUpper) {
            "BEARING_CATALOG" -> return PartModuleTarget.BEARING_CATALOG
            "SEAL_CATALOG" -> return PartModuleTarget.SEAL_CATALOG
            "GEAR" -> return PartModuleTarget.GEAR
            "PULLEY_BELT" -> return PartModuleTarget.PULLEY_BELT
            "MECHANICS_KEYWAY" -> return PartModuleTarget.MECHANICS_KEYWAY
            "MECHANICS_SHAFT" -> return PartModuleTarget.MECHANICS_SHAFT
            "PUMP" -> return PartModuleTarget.PUMP
            "CYLINDER" -> return PartModuleTarget.CYLINDER
            "PIPE" -> return PartModuleTarget.PIPE
            "MOTOR" -> return PartModuleTarget.MOTOR
            "REDUCER" -> return PartModuleTarget.REDUCER
            "ELECTRICAL_PANEL" -> return PartModuleTarget.ELECTRICAL_PANEL
            "PLC_AUTOMATION" -> return PartModuleTarget.PLC_AUTOMATION
            "MANUFACTURING_DEFECT" -> return PartModuleTarget.MANUFACTURING_DEFECT
        }

        val combined = "$partName $partType $categoryGroup".lowercase()
        return when {
            combined.contains("üretim hatası") || combined.contains("kusur") || combined.contains("çatlak") || combined.contains("gözenek") || combined.contains("aşınma") -> PartModuleTarget.MANUFACTURING_DEFECT
            combined.contains("plc") || combined.contains("sensör") || combined.contains("encoder") || combined.contains("transmitter") -> PartModuleTarget.PLC_AUTOMATION
            combined.contains("pano") || combined.contains("sigorta") || combined.contains("şalter") || combined.contains("kontaktör") || combined.contains("mccb") || combined.contains("klemens") -> PartModuleTarget.ELECTRICAL_PANEL
            combined.contains("rulman yatağ") || combined.contains("pillow block") -> PartModuleTarget.BEARING_CATALOG
            combined.contains("rulman") || combined.contains("bearing") -> PartModuleTarget.BEARING_CATALOG
            combined.contains("keçe") || combined.contains("seal") || combined.contains("simmerring") -> PartModuleTarget.SEAL_CATALOG
            combined.contains("dişli") || combined.contains("sonsuz vida") || combined.contains("gear") || combined.contains("zincir") -> PartModuleTarget.GEAR
            combined.contains("kasnak") || combined.contains("kayış") || combined.contains("pulley") || combined.contains("belt") || combined.contains("poly-v") || combined.contains("triger") -> PartModuleTarget.PULLEY_BELT
            combined.contains("kama") || combined.contains("keyway") -> PartModuleTarget.MECHANICS_KEYWAY
            combined.contains("mil") || combined.contains("şaft") || combined.contains("kaplin") || combined.contains("shaft") || combined.contains("coupling") || combined.contains("civata") || combined.contains("somun") -> PartModuleTarget.MECHANICS_SHAFT
            combined.contains("silindir") || combined.contains("piston") -> PartModuleTarget.CYLINDER
            combined.contains("hidrolik pompa") || combined.contains("pompa") -> PartModuleTarget.PUMP
            combined.contains("hortum") || combined.contains("rekor") || combined.contains("valf") || combined.contains("regülatör") || combined.contains("pnömatik") || combined.contains("filtre") -> PartModuleTarget.PIPE
            combined.contains("redüktör") || combined.contains("reducer") -> PartModuleTarget.REDUCER
            combined.contains("motor") || combined.contains("fan") -> PartModuleTarget.MOTOR
            else -> PartModuleTarget.NONE
        }
    }

    fun dimensionFieldsForTarget(target: PartModuleTarget): List<PartDimensionFieldConfig> {
        return when (target) {
            PartModuleTarget.BEARING_CATALOG, PartModuleTarget.SEAL_CATALOG -> listOf(
                PartDimensionFieldConfig(DimensionFieldKey.INNER_DIAMETER, "İç Çap (d)", "mm", "Kumpasla iç bilezik / mil çapını ölçün"),
                PartDimensionFieldConfig(DimensionFieldKey.OUTER_DIAMETER, "Dış Çap (D)", "mm", "Kumpasla dış çapı ölçün"),
                PartDimensionFieldConfig(DimensionFieldKey.WIDTH, "Genişlik (B / b)", "mm", "Bilinmiyorsa boş bırakılabilir"),
                PartDimensionFieldConfig(DimensionFieldKey.EXTRA_SPEC, "Üzerindeki Kod / Dudak / Tip", "", "Örn: 6205-2RS1, HMSA10, Viton")
            )
            PartModuleTarget.GEAR -> listOf(
                PartDimensionFieldConfig(DimensionFieldKey.OUTER_DIAMETER, "Diş Üstü Dış Çapı (da)", "mm", "Kumpasla dış çap ölçümü"),
                PartDimensionFieldConfig(DimensionFieldKey.INNER_DIAMETER, "Göbek / Mil Delik Çapı (d)", "mm", "İç delik çapı"),
                PartDimensionFieldConfig(DimensionFieldKey.WIDTH, "Diş Genişliği (b)", "mm", "Eksenel diş eni"),
                PartDimensionFieldConfig(DimensionFieldKey.EXTRA_SPEC, "Diş Sayısı (z) / Helis Açısı", "adet", "Sayılabilen diş adedi ve eğim")
            )
            PartModuleTarget.PULLEY_BELT -> listOf(
                PartDimensionFieldConfig(DimensionFieldKey.OUTER_DIAMETER, "Kasnak Dış / Etkin Çapı (D)", "mm", "Kayış ise çevre boyunu yazın"),
                PartDimensionFieldConfig(DimensionFieldKey.INNER_DIAMETER, "Mil Delik Çapı (d)", "mm", "Göbek iç çapı"),
                PartDimensionFieldConfig(DimensionFieldKey.WIDTH, "Genişlik / Kanal Eni (b)", "mm", "Üst sırt genişliği"),
                PartDimensionFieldConfig(DimensionFieldKey.LENGTH, "Kayış Uzunluğu (L)", "mm", "Kayış ölçümü için"),
                PartDimensionFieldConfig(DimensionFieldKey.THICKNESS, "Kayış Kalınlığı / Yüksekliği (h)", "mm", "Sırt–taban yüksekliği"),
                PartDimensionFieldConfig(DimensionFieldKey.EXTRA_SPEC, "Profil / Kanal Sayısı", "", "Örn: SPB, HTD 8M, 4PK")
            )
            PartModuleTarget.MECHANICS_SHAFT, PartModuleTarget.MECHANICS_KEYWAY -> listOf(
                PartDimensionFieldConfig(DimensionFieldKey.OUTER_DIAMETER, "Mil Çapı (d)", "mm", "Kama yuvası bölgesindeki mil çapı"),
                PartDimensionFieldConfig(DimensionFieldKey.WIDTH, "Kama / Kanal Genişliği (b)", "mm", "DIN 6885 kama eni"),
                PartDimensionFieldConfig(DimensionFieldKey.THICKNESS, "Kama Yüksekliği / Kalınlık (h)", "mm", "Kama yüksekliği veya sac et kalınlığı"),
                PartDimensionFieldConfig(DimensionFieldKey.LENGTH, "Kama / Mil Uzunluğu (L)", "mm", "Göbek veya kama boyu"),
                PartDimensionFieldConfig(DimensionFieldKey.EXTRA_SPEC, "Tork / Vida Adımı / Malzeme", "", "Örn: 300 Nm, M12×1.75, C45")
            )
            else -> listOf(
                PartDimensionFieldConfig(DimensionFieldKey.INNER_DIAMETER, "İç Çap / Bağlantı Çapı (d)", "mm", "Delik, piston veya boru iç çapı"),
                PartDimensionFieldConfig(DimensionFieldKey.OUTER_DIAMETER, "Dış Çap (D)", "mm", "Gövde veya flanş dış çapı"),
                PartDimensionFieldConfig(DimensionFieldKey.WIDTH, "Genişlik (b)", "mm", "Kumpasla ölçülen genişlik"),
                PartDimensionFieldConfig(DimensionFieldKey.LENGTH, "Uzunluk / Strok (L)", "mm", "Toplam boy veya strok"),
                PartDimensionFieldConfig(DimensionFieldKey.THICKNESS, "Et Kalınlığı / Flânş (t)", "mm", "Varsa et kalınlığı"),
                PartDimensionFieldConfig(DimensionFieldKey.EXTRA_SPEC, "Diğer Özel Ölçüler / Etiket", "", "Örn: kW, bar, L/dk, BSP diş")
            )
        }
    }
}
