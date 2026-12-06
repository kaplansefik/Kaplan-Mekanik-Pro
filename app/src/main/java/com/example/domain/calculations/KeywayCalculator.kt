package com.example.domain.calculations

import com.example.data.db.KeywayStandardEntity
import com.example.data.repository.KeywayStandardRepository
import com.example.data.repository.MaterialRepository
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil

data class KeywayMaterialPreset(
    val id: String,
    val name: String,
    val allowableShearMpa: Double,
    val allowableCrushingMpa: Double,
    val standardNorm: String = "",
    val yieldStrengthMpa: Double = 0.0,
    val shearStrengthMpa: Double = 0.0,
    val isVerified: Boolean = true,
    val missingReason: String? = null
)

data class DerivedMaterialStress(
    val materialId: String,
    val materialName: String,
    val standardNorm: String,
    val yieldStrengthMpa: Double,
    val shearStrengthMpa: Double,
    val allowableShearMpa: Double,
    val allowableCrushingMpa: Double,
    val sourceNote: String
)

enum class KeywayOperatingCondition(
    val shortLabel: String,
    val label: String,
    val factorKa: Double,
    val description: String
) {
    STEADY(
        shortLabel = "Sakin (K_A=1.00)",
        label = "Sakin / Düzenli Çalışma (K_A = 1.00)",
        factorKa = 1.00,
        description = "Elektrik motoru, santrifüj pompa ve fan gibi darbesiz sürekli yükler"
    ),
    LIGHT_SHOCK(
        shortLabel = "Hafif Darbeli (1.25)",
        label = "Hafif Darbeli Çalışma (K_A = 1.25)",
        factorKa = 1.25,
        description = "Redüktör, konveyör ve hafif takım tezgahı tahrikleri"
    ),
    MODERATE_SHOCK(
        shortLabel = "Orta Darbeli (1.50)",
        label = "Orta Darbeli Çalışma (K_A = 1.50)",
        factorKa = 1.50,
        description = "Pistonlu pompa, kompresör ve yüksek kalkış torklu makineler"
    ),
    HEAVY_SHOCK(
        shortLabel = "Ağır Darbeli (1.75)",
        label = "Ağır Darbeli / Çift Yönlü (K_A = 1.75)",
        factorKa = 1.75,
        description = "Kırıcı, pres, hadde ve sık yön değiştiren darbeli tahrikler"
    )
}

enum class KeywayType(
    val label: String,
    val shortCode: String,
    val shortOptionLabel: String,
    val endDeductionFactorB: Double,
    val geometryNote: String
) {
    PARALLEL_FORM_A(
        label = "DIN 6885-A Paralel Kama (İki Ucu Yuvarlatılmış)",
        shortCode = "DIN 6885-A",
        shortOptionLabel = "DIN 6885-A prizmatik kama",
        endDeductionFactorB = 1.0,
        geometryNote = "Form A (kapalı kanal): İki uç yuvarlatması r = b/2 nedeniyle efektif taşıyıcı boy L_etkin = L - b"
    ),
    PARALLEL_FORM_B(
        label = "DIN 6885-B Paralel Kama (Düz Alın / Açık Kanal)",
        shortCode = "DIN 6885-B",
        shortOptionLabel = "DIN 6885-B yuvarlatılmış uçlu / düz alın",
        endDeductionFactorB = 0.0,
        geometryNote = "Form B (açık kanal / düz alın): Boy boyunca tam temas L_etkin = L"
    ),
    PARALLEL_FORM_C(
        label = "DIN 6885-C Paralel Kama (Bir Ucu Yuvarlatılmış)",
        shortCode = "DIN 6885-C",
        shortOptionLabel = "DIN 6885-C bir ucu yuvarlatılmış kama",
        endDeductionFactorB = 0.5,
        geometryNote = "Form C (yarı kapalı kanal): Tek uç yuvarlatması nedeniyle L_etkin = L - b/2"
    )
}

enum class KeywaySafetyTier {
    SAFE_GREEN,
    LOW_MARGIN_YELLOW,
    INCOMPLETE_YELLOW,
    UNSAFE_RED
}

data class KeywayStandardVerification(
    val isDiameterInStandardRange: Boolean,
    val isWidthBStandard: Boolean,
    val isHeightHStandard: Boolean,
    val isShaftDepthT1Standard: Boolean,
    val isHubDepthT2Standard: Boolean,
    val isToleranceStandard: Boolean,
    val isLengthEvaluated: Boolean,
    val isLengthStandard: Boolean,
    val isPreferredSectionLengthRange: Boolean,
    val isFullyStandard: Boolean,
    val standardMatchSummary: String,
    val nonStandardReasons: List<String>,
    val verifiedTableSource: String = KeywayStandardRepository.STANDARD_REFERENCE
)

data class KeywayCalculationResult(
    val shaftDiameterMm: Double,
    val matchedStandard: KeywayStandardEntity?,
    val isManualSelection: Boolean,
    val keyType: KeywayType,
    val keyWidthB_Mm: Double,
    val keyHeightH_Mm: Double,
    val shaftDepthT1_Mm: Double,
    val hubDepthT2_Mm: Double,
    val standardName: String,
    val tolerancesText: String,
    val missingInputs: List<String>,
    // Length & Stress Check (null until torque + stresses + hub length are provided)
    val isLengthFinalized: Boolean,
    val torqueNm: Double?,
    val tangentialForceN: Double?,
    val hubLengthMm: Double?,
    val allowableShearMpa: Double?,
    val allowableCrushingMpa: Double?,
    val requiredLengthShearMm: Double?,
    val requiredLengthCrushingMm: Double?,
    val requiredMinLengthMm: Double?,
    val recommendedStandardLengthMm: Double?,
    val din6885ComparisonLengths: List<Double>,
    val isDin6885StandardLength: Boolean,
    val actualShearStressMpa: Double?,
    val actualCrushingStressMpa: Double?,
    val shearSafetyFactor: Double?,
    val crushingSafetyFactor: Double?,
    val isShearSafe: Boolean?,
    val isCrushingSafe: Boolean?,
    val isHubCheckPassed: Boolean?,
    val exceedsHubLength: Boolean,
    val failedChecks: List<String>,
    val isAllChecksPassed: Boolean,
    val safetyStatusLabel: String,
    val statusMessage: String,
    val formulaSteps: String,
    val materialSourceNote: String? = null,
    // Engineering Verification & Safety Criteria Enhancements
    val safetyTier: KeywaySafetyTier = KeywaySafetyTier.INCOMPLETE_YELLOW,
    val minRequiredShearSafety: Double = 1.0,
    val minRequiredCrushingSafety: Double = 1.0,
    val lowMarginPercent: Double = 5.0,
    val isShearMarginLow: Boolean = false,
    val isCrushingMarginLow: Boolean = false,
    val isLowSafetyMargin: Boolean = false,
    val governingLengthCriterion: String? = null,
    val assemblyClearanceMm: Double? = null,
    val assemblyNote: String = "",
    val noSuitableStandardLength: Boolean = false,
    val standardVerification: KeywayStandardVerification = KeywayStandardVerification(
        isDiameterInStandardRange = false,
        isWidthBStandard = false,
        isHeightHStandard = false,
        isShaftDepthT1Standard = false,
        isHubDepthT2Standard = false,
        isToleranceStandard = false,
        isLengthEvaluated = false,
        isLengthStandard = false,
        isPreferredSectionLengthRange = false,
        isFullyStandard = false,
        standardMatchSummary = "Doğrulanmadı",
        nonStandardReasons = emptyList()
    ),
    val safetyBasisNote: String = "",
    // P4.5 Expanded Engineering Metadata
    val operatingCondition: KeywayOperatingCondition = KeywayOperatingCondition.STEADY,
    val applicationFactorKa: Double = 1.0,
    val designTorqueNm: Double? = torqueNm,
    val effectiveContactLengthMm: Double? = recommendedStandardLengthMm,
    val contactHeightMm: Double = keyHeightH_Mm / 2.0,
    val overallSafetyFactor: Double? = null,
    val designMethodSource: String = METHOD_REFERENCE,
    val shaftMaterialNote: String? = null,
    val hubMaterialNote: String? = null,
    // P0.5 Separate Shaft & Hub Surface Bearing Stresses & Failure Alternatives
    val shaftCrushingStressMpa: Double? = null,
    val hubCrushingStressMpa: Double? = null,
    val shaftCrushingSafetyFactor: Double? = null,
    val hubCrushingSafetyFactor: Double? = null,
    val shaftAllowableCrushingMpa: Double? = null,
    val hubAllowableCrushingMpa: Double? = null,
    val isShaftCrushingSafe: Boolean? = null,
    val isHubCrushingSafe: Boolean? = null,
    val requiredLengthCrushingShaftMm: Double? = null,
    val requiredLengthCrushingHubMm: Double? = null,
    val alternativeRecommendations: List<String> = emptyList()
) {
    companion object {
        const val METHOD_REFERENCE =
            "Boyut & Tolerans: DIN 6885-1 / ISO 773 | Mukavemet Kontrolü: Roloff/Matek & DIN 6892-1 Basitleştirilmiş Kesme/Ezilme Yöntemi"
    }
}

object KeywayCalculator {

    const val UNKNOWN_MATERIAL_ID = "no_data"

    private val verifiedKeyMaterialIds = listOf("c45", "c35", "4140", "aisi316l")
    private val verifiedShaftMaterialIds = listOf("c45", "4140", "c35", "s355j2", "4340", "aisi316l", "s235jr")
    private val hubCatalogMaterialIds = listOf("s355j2", "c45", "s235jr", "ggg40", "gg25", "cusn12", "al6061t6")
    private val verifiedHubMaterialIds = listOf("s355j2", "c45", "s235jr", "ggg40", "cusn12", "al6061t6")

    fun buildSafetyBasisNote(
        minShearS: Double,
        minCrushS: Double,
        lowMarginPct: Double,
        isCustomStress: Boolean,
        operatingCondition: KeywayOperatingCondition = KeywayOperatingCondition.STEADY
    ): String {
        val stressOrigin = if (isCustomStress) {
            "Kullanıcı tarafından tanımlanan τ_izin ve σc_izin değerleri"
        } else {
            "MaterialRepository akma/kesme verilerinden türetilen sınırlar (τ_izin = 0.20·min(τ_B, R_e), σc_izin = 0.32·R_e; Roloff/Matek & DIN 6892-1 yöntemi)"
        }
        return "$stressOrigin | Çalışma katsayısı K_A = ${fmt2(operatingCondition.factorKa)} (${operatingCondition.shortLabel}). Kesme (S_τ ≥ ${fmt2(minShearS)}) ve yüzey basıncı (S_c ≥ ${fmt2(minCrushS)}) bağımsız değerlendirilir; +${fmt0(lowMarginPct)}% altı marj düşük emniyet uyarısı üretir."
    }

    /**
     * Resolves verified engineering material properties from MaterialRepository and computes
     * conservative allowable shear (τ_izin) and surface bearing pressure (σc_izin) limits.
     * Returns null if material is unknown or lacks verified yield/shear strength data.
     */
    fun resolveAllowableStresses(materialId: String?): DerivedMaterialStress? {
        if (materialId.isNullOrBlank() || materialId == UNKNOWN_MATERIAL_ID) return null
        val mat = MaterialRepository.getById(materialId) ?: return null
        val verifiedYield = mat.verifiedYieldStrengthOrNull() ?: return null
        if ("shearStrength" in mat.unverifiedPropertyKeys || mat.shearStrength <= 0.0) return null

        val tauAllow = minOf(mat.shearStrength, verifiedYield) * 0.20
        val sigmaCAllow = verifiedYield * 0.32

        return DerivedMaterialStress(
            materialId = mat.id,
            materialName = mat.name,
            standardNorm = mat.standardNorm,
            yieldStrengthMpa = verifiedYield,
            shearStrengthMpa = mat.shearStrength,
            allowableShearMpa = tauAllow,
            allowableCrushingMpa = sigmaCAllow,
            sourceNote = "${mat.name} (${mat.standardNorm}) | Re = ${verifiedYield.toInt()} MPa, τB = ${mat.shearStrength.toInt()} MPa"
        )
    }

    /**
     * Resolves combined allowable stresses for a key + hub material pair.
     * Returns null if EITHER material has no verified stress data (so caller must request user input).
     */
    fun resolvePairAllowableStresses(
        keyMaterialId: String?,
        hubMaterialId: String?
    ): Pair<Double, Double>? {
        val keyStress = resolveAllowableStresses(keyMaterialId) ?: return null
        val hubStress = resolveAllowableStresses(hubMaterialId) ?: return null
        val effectiveTauAllow = keyStress.allowableShearMpa
        val effectiveSigmaCAllow = minOf(keyStress.allowableCrushingMpa, hubStress.allowableCrushingMpa)
        return effectiveTauAllow to effectiveSigmaCAllow
    }

    /**
     * Resolves combined allowable stresses for shaft + hub + key material triplet.
     * Surface bearing pressure is governed by the weakest contact member (min of shaft, hub, key).
     * Returns null if ANY selected material lacks verified yield/shear data (e.g. GG-25).
     */
    fun resolveShaftKeyHubAllowableStresses(
        shaftMaterialId: String?,
        hubMaterialId: String?,
        keyMaterialId: String? = shaftMaterialId
    ): Pair<Double, Double>? {
        val shaftStress = resolveAllowableStresses(shaftMaterialId) ?: return null
        val hubStress = resolveAllowableStresses(hubMaterialId) ?: return null
        val keyStress = resolveAllowableStresses(keyMaterialId) ?: return null
        val effectiveTauAllow = keyStress.allowableShearMpa
        val effectiveSigmaCAllow = minOf(
            shaftStress.allowableCrushingMpa,
            hubStress.allowableCrushingMpa,
            keyStress.allowableCrushingMpa
        )
        return effectiveTauAllow to effectiveSigmaCAllow
    }

    fun getUnverifiedMaterialReason(materialId: String?): String? {
        if (materialId.isNullOrBlank() || materialId == UNKNOWN_MATERIAL_ID) {
            return "Malzeme seçilmedi veya özel veri bekleniyor."
        }
        val mat = MaterialRepository.getById(materialId) ?: return "Malzeme kütüphanesinde kayıt bulunamadı."
        val missing = mutableListOf<String>()
        if (mat.verifiedYieldStrengthOrNull() == null) missing.add("Akma Dayanımı (Re)")
        if ("shearStrength" in mat.unverifiedPropertyKeys || mat.shearStrength <= 0.0) missing.add("Kesme Dayanımı (τB)")
        if (missing.isEmpty()) return null
        return "${mat.name} (${mat.standardNorm}) için ${missing.joinToString(" / ")} standardında tanımlı değildir (${mat.dataSourceReference.ifBlank { mat.standardSource }}). Varsayılan değer uydurulmaz; lütfen τ_izin ve σc_izin değerlerini manuel giriniz."
    }

    val keyMaterialPresets: List<KeywayMaterialPreset> by lazy {
        verifiedKeyMaterialIds.mapNotNull { id ->
            resolveAllowableStresses(id)?.let { s ->
                KeywayMaterialPreset(
                    id = s.materialId,
                    name = s.materialName,
                    allowableShearMpa = s.allowableShearMpa,
                    allowableCrushingMpa = s.allowableCrushingMpa,
                    standardNorm = s.standardNorm,
                    yieldStrengthMpa = s.yieldStrengthMpa,
                    shearStrengthMpa = s.shearStrengthMpa,
                    isVerified = true
                )
            }
        }
    }

    val shaftMaterialPresets: List<KeywayMaterialPreset> by lazy {
        verifiedShaftMaterialIds.mapNotNull { id ->
            resolveAllowableStresses(id)?.let { s ->
                KeywayMaterialPreset(
                    id = s.materialId,
                    name = s.materialName,
                    allowableShearMpa = s.allowableShearMpa,
                    allowableCrushingMpa = s.allowableCrushingMpa,
                    standardNorm = s.standardNorm,
                    yieldStrengthMpa = s.yieldStrengthMpa,
                    shearStrengthMpa = s.shearStrengthMpa,
                    isVerified = true
                )
            }
        }
    }

    val hubMaterialPresets: List<KeywayMaterialPreset> by lazy {
        verifiedHubMaterialIds.mapNotNull { id ->
            resolveAllowableStresses(id)?.let { s ->
                KeywayMaterialPreset(
                    id = s.materialId,
                    name = s.materialName,
                    allowableShearMpa = s.allowableShearMpa,
                    allowableCrushingMpa = s.allowableCrushingMpa,
                    standardNorm = s.standardNorm,
                    yieldStrengthMpa = s.yieldStrengthMpa,
                    shearStrengthMpa = s.shearStrengthMpa,
                    isVerified = true
                )
            }
        }
    }

    /**
     * Full hub selector catalog including materials whose yield strength is intentionally
     * marked unverified in MaterialRepository (e.g. GG-25 / EN-GJL-250 gray cast iron)
     * so users can select them honestly and be prompted for manual allowable stresses.
     */
    val hubMaterialCatalog: List<KeywayMaterialPreset> by lazy {
        hubCatalogMaterialIds.mapNotNull { id ->
            val verified = resolveAllowableStresses(id)
            if (verified != null) {
                KeywayMaterialPreset(
                    id = verified.materialId,
                    name = verified.materialName,
                    allowableShearMpa = verified.allowableShearMpa,
                    allowableCrushingMpa = verified.allowableCrushingMpa,
                    standardNorm = verified.standardNorm,
                    yieldStrengthMpa = verified.yieldStrengthMpa,
                    shearStrengthMpa = verified.shearStrengthMpa,
                    isVerified = true
                )
            } else {
                MaterialRepository.getById(id)?.let { raw ->
                    KeywayMaterialPreset(
                        id = raw.id,
                        name = raw.name,
                        allowableShearMpa = 0.0,
                        allowableCrushingMpa = 0.0,
                        standardNorm = raw.standardNorm,
                        yieldStrengthMpa = raw.yieldStrength,
                        shearStrengthMpa = raw.shearStrength,
                        isVerified = false,
                        missingReason = getUnverifiedMaterialReason(id)
                    )
                }
            }
        }
    }

    fun calculate(
        shaftDiameterMm: Double,
        manualStandard: KeywayStandardEntity? = null,
        manualLengthMm: Double? = null,
        keyType: KeywayType = KeywayType.PARALLEL_FORM_A,
        torqueNm: Double? = null,
        allowableShearMpa: Double? = null,
        allowableCrushingMpa: Double? = null,
        hubLengthMm: Double? = null,
        materialSourceNote: String? = null,
        minShearSafetyFactor: Double = 1.0,
        minCrushingSafetyFactor: Double = 1.0,
        lowMarginPercent: Double = 5.0,
        customWidthB_Mm: Double? = null,
        customHeightH_Mm: Double? = null,
        customShaftDepthT1_Mm: Double? = null,
        customHubDepthT2_Mm: Double? = null,
        isCustomStressSource: Boolean = false,
        operatingCondition: KeywayOperatingCondition = KeywayOperatingCondition.STEADY,
        deductRoundedEnds: Boolean = false,
        shaftMaterialNote: String? = null,
        hubMaterialNote: String? = null,
        shaftAllowableCrushingMpa: Double? = null,
        hubAllowableCrushingMpa: Double? = null
    ): KeywayCalculationResult {
        val missing = mutableListOf<String>()
        val failed = mutableListOf<String>()

        // A supplied custom dimension must never be silently replaced by a DIN
        // default when it is invalid; make the calculation explicitly unsafe.
        val invalidCustomDimensions = listOf(
            "Özel kama genişliği b" to customWidthB_Mm,
            "Özel kama yüksekliği h" to customHeightH_Mm,
            "Özel mil kanal derinliği t1" to customShaftDepthT1_Mm,
            "Özel göbek kanal derinliği t2" to customHubDepthT2_Mm
        ).filter { (_, value) ->
            value != null && (!value.isFinite() || value <= 0.0)
        }
        invalidCustomDimensions.forEach { (label, value) ->
            failed.add("Geçersiz " + label + ": " + value + ". Pozitif ve sonlu bir ölçü girilmelidir; standart ölçüye otomatik geri dönüş yapılmadı.")
        }

        val isDInvalid = shaftDiameterMm.isNaN() || shaftDiameterMm.isInfinite() || shaftDiameterMm <= 0.0
        val isTorqueInvalid = torqueNm != null && (torqueNm.isNaN() || torqueNm.isInfinite() || torqueNm <= 0.0)
        val isHubInvalid = hubLengthMm != null && (hubLengthMm.isNaN() || hubLengthMm.isInfinite() || hubLengthMm <= 0.0)
        val isManualLenInvalid = manualLengthMm != null && (manualLengthMm.isNaN() || manualLengthMm.isInfinite() || manualLengthMm <= 0.0)
        val isShearPermInvalid = allowableShearMpa != null && (allowableShearMpa.isNaN() || allowableShearMpa.isInfinite() || allowableShearMpa <= 0.0)
        val isCrushPermInvalid = allowableCrushingMpa != null && (allowableCrushingMpa.isNaN() || allowableCrushingMpa.isInfinite() || allowableCrushingMpa <= 0.0)

        val safeD = if (isDInvalid) 0.0 else shaftDiameterMm
        val safeMinShearS = if (minShearSafetyFactor.isNaN() || minShearSafetyFactor.isInfinite()) 1.0 else minShearSafetyFactor.coerceAtLeast(1.0)
        val safeMinCrushS = if (minCrushingSafetyFactor.isNaN() || minCrushingSafetyFactor.isInfinite()) 1.0 else minCrushingSafetyFactor.coerceAtLeast(1.0)
        val safeLowMarginPct = if (lowMarginPercent.isNaN() || lowMarginPercent.isInfinite()) 5.0 else lowMarginPercent.coerceIn(0.0, 50.0)
        val kA = operatingCondition.factorKa

        val sanitizedTorqueNm = if (isTorqueInvalid) null else torqueNm
        val sanitizedHubLengthMm = if (isHubInvalid) null else hubLengthMm
        val sanitizedManualLengthMm = if (isManualLenInvalid) null else manualLengthMm
        val sanitizedAllowableShearMpa = if (isShearPermInvalid) null else allowableShearMpa
        val sanitizedAllowableCrushingMpa = if (isCrushPermInvalid) null else allowableCrushingMpa

        val designTorqueNm = sanitizedTorqueNm?.takeIf { it > 0.0 }?.times(kA)
        val basisNote = buildSafetyBasisNote(
            minShearS = safeMinShearS,
            minCrushS = safeMinCrushS,
            lowMarginPct = safeLowMarginPct,
            isCustomStress = isCustomStressSource,
            operatingCondition = operatingCondition
        )
        val hasCustomCrossSection = customWidthB_Mm != null || customHeightH_Mm != null ||
            customShaftDepthT1_Mm != null || customHubDepthT2_Mm != null
        val isManual = manualStandard != null || hasCustomCrossSection || sanitizedManualLengthMm != null

        if (isDInvalid || (safeD <= 0.0 && manualStandard == null)) {
            missing.add("Mil çapı d (mm) — DIN 6885-1 aralığı: 6–200 mm")
            if (sanitizedTorqueNm == null || sanitizedTorqueNm <= 0.0) missing.add("İletilen Tork T (N·m)")
            if (sanitizedHubLengthMm == null || sanitizedHubLengthMm <= 0.0) missing.add("Göbek uzunluğu L_göbek (mm)")
            if (sanitizedAllowableShearMpa == null || sanitizedAllowableShearMpa <= 0.0) missing.add("İzin verilen kesme gerilmesi τ_izin (MPa)")
            if (sanitizedAllowableCrushingMpa == null || sanitizedAllowableCrushingMpa <= 0.0) missing.add("İzin verilen yüzey basıncı σc_izin (MPa)")

            val failReasons = if (isDInvalid && (shaftDiameterMm.isNaN() || shaftDiameterMm.isInfinite() || shaftDiameterMm < 0.0)) {
                listOf("Geçersiz mil çapı: Sıfır, negatif, NaN veya tanımsız değer girilemez.")
            } else {
                listOf("Geçerli mil çapı (6–200 mm) girilmediği için standart kama kesiti belirlenemedi.")
            }

            return KeywayCalculationResult(
                shaftDiameterMm = safeD,
                matchedStandard = null,
                isManualSelection = false,
                keyType = keyType,
                keyWidthB_Mm = 0.0,
                keyHeightH_Mm = 0.0,
                shaftDepthT1_Mm = 0.0,
                hubDepthT2_Mm = 0.0,
                standardName = "STANDART DOĞRULANMADI (DIN 6885-1 / ISO 773)",
                tolerancesText = "-",
                missingInputs = missing,
                isLengthFinalized = false,
                torqueNm = sanitizedTorqueNm,
                tangentialForceN = null,
                hubLengthMm = sanitizedHubLengthMm,
                allowableShearMpa = sanitizedAllowableShearMpa,
                allowableCrushingMpa = sanitizedAllowableCrushingMpa,
                requiredLengthShearMm = null,
                requiredLengthCrushingMm = null,
                requiredMinLengthMm = null,
                recommendedStandardLengthMm = null,
                din6885ComparisonLengths = emptyList(),
                isDin6885StandardLength = false,
                actualShearStressMpa = null,
                actualCrushingStressMpa = null,
                shearSafetyFactor = null,
                crushingSafetyFactor = null,
                isShearSafe = null,
                isCrushingSafe = null,
                isHubCheckPassed = null,
                exceedsHubLength = false,
                failedChecks = failReasons,
                isAllChecksPassed = false,
                safetyStatusLabel = if (isDInvalid && (shaftDiameterMm.isNaN() || shaftDiameterMm.isInfinite() || shaftDiameterMm < 0.0)) "GEÇERSİZ GİRDİ" else "VERİ EKSİK",
                statusMessage = if (isDInvalid && (shaftDiameterMm.isNaN() || shaftDiameterMm.isInfinite() || shaftDiameterMm < 0.0)) {
                    "Hata: Geçersiz mil çapı! Mil çapı 6 ile 200 mm arasında pozitif bir sayı olmalıdır."
                } else {
                    "Eksik veri: Kama seçimi için geçerli bir mil çapı (6–200 mm) giriniz."
                },
                formulaSteps = "Hesaplama için mil çapı (d), göbek uzunluğu (L_göbek), tork (T) ve malzeme gerilme sınırları bekleniyor.",
                materialSourceNote = materialSourceNote,
                safetyTier = if (isDInvalid && (shaftDiameterMm.isNaN() || shaftDiameterMm.isInfinite() || shaftDiameterMm < 0.0)) KeywaySafetyTier.UNSAFE_RED else KeywaySafetyTier.INCOMPLETE_YELLOW,
                minRequiredShearSafety = safeMinShearS,
                minRequiredCrushingSafety = safeMinCrushS,
                lowMarginPercent = safeLowMarginPct,
                safetyBasisNote = basisNote,
                operatingCondition = operatingCondition,
                applicationFactorKa = kA,
                designTorqueNm = designTorqueNm,
                effectiveContactLengthMm = null,
                contactHeightMm = 0.0,
                overallSafetyFactor = null,
                shaftMaterialNote = shaftMaterialNote,
                hubMaterialNote = hubMaterialNote
            )
        }

        val autoStandard = KeywayStandardRepository.findInMemory(safeD)
        val activeStandard = manualStandard ?: autoStandard

        if (activeStandard == null) {
            missing.add("Mil çapı DIN 6885-1 standart aralığı (6–200 mm) içinde olmalıdır (Girilen: ${formatNum(safeD)} mm)")
            failed.add("Mil çapı (${formatNum(safeD)} mm) DIN 6885-1 standart tablosu (6–200 mm) dışındadır.")
            return KeywayCalculationResult(
                shaftDiameterMm = safeD,
                matchedStandard = null,
                isManualSelection = isManual,
                keyType = keyType,
                keyWidthB_Mm = 0.0,
                keyHeightH_Mm = 0.0,
                shaftDepthT1_Mm = 0.0,
                hubDepthT2_Mm = 0.0,
                standardName = "ARALIK DIŞI (DIN 6885-1: Ø6–200 mm)",
                tolerancesText = "-",
                missingInputs = missing,
                isLengthFinalized = false,
                torqueNm = sanitizedTorqueNm,
                tangentialForceN = null,
                hubLengthMm = sanitizedHubLengthMm,
                allowableShearMpa = sanitizedAllowableShearMpa,
                allowableCrushingMpa = sanitizedAllowableCrushingMpa,
                requiredLengthShearMm = null,
                requiredLengthCrushingMm = null,
                requiredMinLengthMm = null,
                recommendedStandardLengthMm = null,
                din6885ComparisonLengths = emptyList(),
                isDin6885StandardLength = false,
                actualShearStressMpa = null,
                actualCrushingStressMpa = null,
                shearSafetyFactor = null,
                crushingSafetyFactor = null,
                isShearSafe = null,
                isCrushingSafe = null,
                isHubCheckPassed = null,
                exceedsHubLength = false,
                failedChecks = failed,
                isAllChecksPassed = false,
                safetyStatusLabel = "ARALIK DIŞI",
                statusMessage = "Mil çapı (${formatNum(safeD)} mm) DIN 6885-1 standart aralığı (6–200 mm) dışındadır.",
                formulaSteps = "Standart tablo aralığı: Ø6 mm – Ø200 mm",
                materialSourceNote = materialSourceNote,
                safetyTier = KeywaySafetyTier.UNSAFE_RED,
                minRequiredShearSafety = safeMinShearS,
                minRequiredCrushingSafety = safeMinCrushS,
                lowMarginPercent = safeLowMarginPct,
                safetyBasisNote = basisNote,
                operatingCondition = operatingCondition,
                applicationFactorKa = kA,
                designTorqueNm = designTorqueNm,
                effectiveContactLengthMm = null,
                contactHeightMm = 0.0,
                overallSafetyFactor = null,
                shaftMaterialNote = shaftMaterialNote,
                hubMaterialNote = hubMaterialNote
            )
        }

        val b = (customWidthB_Mm?.takeIf { it > 0.0 } ?: activeStandard.keyWidthB_Mm)
        val h = (customHeightH_Mm?.takeIf { it > 0.0 } ?: activeStandard.keyHeightH_Mm)
        val t1 = (customShaftDepthT1_Mm?.takeIf { it > 0.0 } ?: activeStandard.shaftDepthT1_Mm)
        val t2 = (customHubDepthT2_Mm?.takeIf { it > 0.0 } ?: activeStandard.hubDepthT2_Mm)

        if (sanitizedTorqueNm == null || sanitizedTorqueNm <= 0.0) {
            missing.add("İletilen Tork değeri T (N·m) girilmelidir")
            if (isTorqueInvalid) {
                failed.add("Geçersiz tork değeri: Tork sıfır, negatif veya tanımsız girilemez.")
            }
        }
        if (sanitizedHubLengthMm == null || sanitizedHubLengthMm <= 0.0) {
            missing.add("Göbek uzunluğu L_göbek (mm) girilmelidir (göbek sınırı kontrolü için zorunludur)")
            if (isHubInvalid) {
                failed.add("Geçersiz göbek uzunluğu: Değer sıfır, negatif veya tanımsız girilemez.")
            }
        }
        if (sanitizedAllowableShearMpa == null || sanitizedAllowableShearMpa <= 0.0) {
            missing.add("İzin verilen kesme gerilmesi τ_izin (MPa) girilmelidir (doğrulanmış malzeme verisi yok)")
            if (isShearPermInvalid) {
                failed.add("Geçersiz izin verilen kesme gerilmesi: Değer sıfır, negatif veya tanımsız girilemez.")
            }
        }
        if (sanitizedAllowableCrushingMpa == null || sanitizedAllowableCrushingMpa <= 0.0) {
            missing.add("İzin verilen yüzey basıncı σc_izin (MPa) girilmelidir (doğrulanmış malzeme verisi yok)")
            if (isCrushPermInvalid) {
                failed.add("Geçersiz izin verilen yüzey basıncı: Değer sıfır, negatif veya tanımsız girilemez.")
            }
        }

        val hasTorqueAndStresses = (sanitizedTorqueNm != null && sanitizedTorqueNm > 0.0) &&
            (sanitizedAllowableShearMpa != null && sanitizedAllowableShearMpa > 0.0) &&
            (sanitizedAllowableCrushingMpa != null && sanitizedAllowableCrushingMpa > 0.0)
        val hasAllInputs = missing.isEmpty()

        // Early return if length cannot be calculated yet
        if (!hasTorqueAndStresses && manualLengthMm == null) {
            val preStdVerif = verifyStandardDimensions(
                shaftDiameterMm = safeD,
                expectedForDiameter = autoStandard,
                actualStandard = activeStandard,
                bMm = b,
                hMm = h,
                t1Mm = t1,
                t2Mm = t2,
                chosenLengthMm = null
            )
            val displayStdName = if (preStdVerif.isFullyStandard) {
                activeStandard.standardName
            } else {
                "STANDART DIŞI / ÖZEL ÖLÇÜ (DIN 6885-1 İle Uyumsuz)"
            }
            val displayTol = if (preStdVerif.isToleranceStandard) {
                "${activeStandard.widthToleranceB} | h: ${activeStandard.heightToleranceH}"
            } else {
                "Standart dışı kesit — toleranslar DIN 6885-1 ile doğrulanmadı"
            }
            val steps = buildString {
                appendLine("1. STANDART KESİT DOĞRULAMA ($displayStdName):")
                appendLine("   • Mil Çapı (d): ${formatNum(safeD)} mm")
                appendLine("   • Tablo Aralığı: (${formatNum(activeStandard.minDiameterMm)} – ${formatNum(activeStandard.maxDiameterMm)} mm)")
                appendLine("   • Kama Ölçüsü (b × h): ${formatNum(b)} × ${formatNum(h)} mm")
                appendLine("   • Mil Kanal Derinliği (t₁): ${formatNum(t1)} mm (${activeStandard.depthToleranceT1})")
                appendLine("   • Göbek Kanal Derinliği (t₂): ${formatNum(t2)} mm (${activeStandard.depthToleranceT2})")
                if (preStdVerif.nonStandardReasons.isNotEmpty()) {
                    preStdVerif.nonStandardReasons.forEach { appendLine("   • UYARI: $it") }
                }
                appendLine("2. KAMA UZUNLUĞU & MUKAVEMET:")
                appendLine("   • Eksik veriler nedeniyle kama boyu (L) ve gerilme kontrolü hesaplanmadı.")
                missing.forEach { appendLine("   • Beklenen veri: $it") }
            }

            return KeywayCalculationResult(
                shaftDiameterMm = safeD,
                matchedStandard = activeStandard,
                isManualSelection = isManual,
                keyType = keyType,
                keyWidthB_Mm = b,
                keyHeightH_Mm = h,
                shaftDepthT1_Mm = t1,
                hubDepthT2_Mm = t2,
                standardName = displayStdName,
                tolerancesText = displayTol,
                missingInputs = missing,
                isLengthFinalized = false,
                torqueNm = torqueNm,
                tangentialForceN = null,
                hubLengthMm = hubLengthMm,
                allowableShearMpa = allowableShearMpa,
                allowableCrushingMpa = allowableCrushingMpa,
                requiredLengthShearMm = null,
                requiredLengthCrushingMm = null,
                requiredMinLengthMm = null,
                recommendedStandardLengthMm = null,
                din6885ComparisonLengths = emptyList(),
                isDin6885StandardLength = false,
                actualShearStressMpa = null,
                actualCrushingStressMpa = null,
                shearSafetyFactor = null,
                crushingSafetyFactor = null,
                isShearSafe = null,
                isCrushingSafe = null,
                isHubCheckPassed = null,
                exceedsHubLength = false,
                failedChecks = preStdVerif.nonStandardReasons,
                isAllChecksPassed = false,
                safetyStatusLabel = if (!preStdVerif.isFullyStandard) "STANDART DIŞI" else "VERİ EKSİK",
                statusMessage = if (!preStdVerif.isFullyStandard) {
                    "Girilen kesit ölçüleri Ø${formatNum(safeD)} mm için DIN 6885-1 standardıyla uyuşmamaktadır."
                } else {
                    "Standart kesit (${formatNum(b)}×${formatNum(h)} mm) belirlendi. Kama boyu (L) ve mukavemet kontrolü için eksik verileri giriniz."
                },
                formulaSteps = steps,
                materialSourceNote = materialSourceNote,
                safetyTier = if (!preStdVerif.isFullyStandard) KeywaySafetyTier.UNSAFE_RED else KeywaySafetyTier.INCOMPLETE_YELLOW,
                minRequiredShearSafety = safeMinShearS,
                minRequiredCrushingSafety = safeMinCrushS,
                lowMarginPercent = safeLowMarginPct,
                standardVerification = preStdVerif,
                safetyBasisNote = basisNote,
                operatingCondition = operatingCondition,
                applicationFactorKa = kA,
                designTorqueNm = designTorqueNm,
                effectiveContactLengthMm = null,
                contactHeightMm = h / 2.0,
                overallSafetyFactor = null,
                shaftMaterialNote = shaftMaterialNote,
                hubMaterialNote = hubMaterialNote
            )
        }

        // Unit conversion: T_tasarim [N·mm] = (T [N·m] * K_A) * 1000
        val effectiveDesignTorqueNm = (sanitizedTorqueNm ?: 0.0) * kA
        val tNmm = effectiveDesignTorqueNm * 1000.0
        val tangentialForceN = if (tNmm > 0.0 && safeD > 0.0) (2.0 * tNmm) / safeD else null
        val tauPerm = sanitizedAllowableShearMpa?.takeIf { it > 0.0 }
        val sigmaCPerm = sanitizedAllowableCrushingMpa?.takeIf { it > 0.0 }
        val shaftSigmaCPerm = (shaftAllowableCrushingMpa ?: sanitizedAllowableCrushingMpa)?.takeIf { it > 0.0 }
        val hubSigmaCPerm = (hubAllowableCrushingMpa ?: sanitizedAllowableCrushingMpa)?.takeIf { it > 0.0 }
        val hubContactDepth = (h - t1).coerceAtLeast(0.1)

        // Effective contact deduction for rounded key ends when deductRoundedEnds = true
        val endDeductMm = if (deductRoundedEnds) keyType.endDeductionFactorB * b else 0.0

        // Required effective carrying lengths considering user-specified minimum safety criteria:
        // Shear: τ = 2T / (d * b * L_etkin) <= τ_izin / S_τ,min
        val lEffReqShear = if (tNmm > 0.0 && tauPerm != null && safeD > 0.0) {
            (2.0 * tNmm * safeMinShearS) / (safeD * b * tauPerm)
        } else null

        // Nominal Surface Bearing Pressure: σc = 2·F_t / (h * L_etkin) = 4·T / (d * h * L_etkin) (h_temas ≈ h/2)
        val lEffReqCrush = if (tNmm > 0.0 && sigmaCPerm != null && safeD > 0.0) {
            (4.0 * tNmm * safeMinCrushS) / (safeD * h * sigmaCPerm)
        } else null

        // Distinct Shaft Contact Depth (t1) and Hub Contact Depth (h - t1) required lengths
        val lEffReqCrushShaft = if (tNmm > 0.0 && shaftSigmaCPerm != null && safeD > 0.0 && t1 > 0.0) {
            (2.0 * tNmm * safeMinCrushS) / (safeD * t1 * shaftSigmaCPerm)
        } else null

        val lEffReqCrushHub = if (tNmm > 0.0 && hubSigmaCPerm != null && safeD > 0.0 && hubContactDepth > 0.0) {
            (2.0 * tNmm * safeMinCrushS) / (safeD * hubContactDepth * hubSigmaCPerm)
        } else null

        val lReqShear = lEffReqShear?.let { it + endDeductMm }
        val lReqCrush = lEffReqCrush?.let { it + endDeductMm }
        val lReqCrushShaft = lEffReqCrushShaft?.let { it + endDeductMm }
        val lReqCrushHub = lEffReqCrushHub?.let { it + endDeductMm }
        val lMinReq = listOfNotNull(lReqShear, lReqCrush).maxOrNull()

        val governingCriterion = when {
            lReqShear == null && lReqCrush == null -> null
            lReqCrush != null && (lReqShear == null || lReqCrush >= lReqShear) ->
                "Yüzey Basıncı / Ezilme (L_ezilme = ${fmt2(lReqCrush)} mm)"
            lReqShear != null ->
                "Kesme Gerilmesi (L_kesme = ${fmt2(lReqShear)} mm)"
            else -> null
        }

        val allStdLengths = KeywayStandardRepository.standardKeyLengthsMm
        val validStdLengths = if (sanitizedHubLengthMm != null && sanitizedHubLengthMm > 0.0) {
            allStdLengths.filter { it <= sanitizedHubLengthMm }
        } else {
            allStdLengths
        }

        val fittingStdLength = lMinReq?.let { minL ->
            validStdLengths.firstOrNull { it >= ceil(minL) && it > endDeductMm + 0.5 }
        }
        val noSuitableStdLen = lMinReq != null && fittingStdLength == null && manualLengthMm == null

        // Never recommend a key length exceeding hubLengthMm
        // Preserve the user's entered length for transparent reporting. If it exceeds
        // the hub, only the portion physically supported by the hub may carry load.
        val chosenLength = when {
            manualLengthMm != null && manualLengthMm > 0.0 -> manualLengthMm
            lMinReq != null -> fittingStdLength ?: validStdLengths.lastOrNull()
            else -> null
        }

        val effectiveContactLengthMm = chosenLength?.let { len ->
            val supportedLength = sanitizedHubLengthMm?.let { minOf(len, it) } ?: len
            (supportedLength - endDeductMm).coerceAtLeast(1.0)
        }

        val stdVerification = verifyStandardDimensions(
            shaftDiameterMm = safeD,
            expectedForDiameter = autoStandard,
            actualStandard = activeStandard,
            bMm = b,
            hMm = h,
            t1Mm = t1,
            t2Mm = t2,
            chosenLengthMm = chosenLength
        )

        val isStdLength = stdVerification.isLengthStandard
        val displayStdName = if (stdVerification.isFullyStandard) {
            activeStandard.standardName
        } else {
            "STANDART DIŞI / ÖZEL ÖLÇÜ (DIN 6885-1 Eşleşmiyor)"
        }
        val displayTol = if (stdVerification.isToleranceStandard) {
            "${activeStandard.widthToleranceB} | h: ${activeStandard.heightToleranceH}"
        } else {
            "Standart dışı kesit — DIN 6885-1 toleransları doğrudan geçerli değildir"
        }

        // Build contextual comparison slice of DIN 6885 standard lengths around L_min and L_hub
        val anchorLen = chosenLength ?: lMinReq ?: 25.0
        val hubCap = hubLengthMm?.takeIf { it > 0.0 }
        val comparisonLengths = allStdLengths.filter { stdL ->
            val nearAnchor = stdL >= (anchorLen * 0.55) && stdL <= (anchorLen * 1.9 + 15.0)
            val nearHub = hubCap != null && stdL >= (hubCap * 0.65) && stdL <= (hubCap * 1.25 + 10.0)
            nearAnchor || nearHub
        }.ifEmpty { allStdLengths.take(8) }

        val exceedsHub = if (hubLengthMm != null && hubLengthMm > 0.0) {
            (lMinReq != null && lMinReq > hubLengthMm) ||
                (chosenLength != null && chosenLength > hubLengthMm) ||
                (manualLengthMm != null && manualLengthMm > hubLengthMm) ||
                noSuitableStdLen
        } else false

        val hubCheckPassed: Boolean? = when {
            hubLengthMm == null || hubLengthMm <= 0.0 -> null
            exceedsHub -> false
            chosenLength == null -> false
            else -> chosenLength <= hubLengthMm
        }

        // Assembly & mounting clearance check
        val assemblyClearance = if (hubLengthMm != null && hubLengthMm > 0.0 && chosenLength != null) {
            hubLengthMm - chosenLength
        } else null
        val assemblyMsg = when {
            hubLengthMm == null || hubLengthMm <= 0.0 ->
                "Göbek uzunluğu girilmediği için montaj boy kontrolü yapılamadı."
            noSuitableStdLen ->
                "Göbek uzunluğu (L_göbek = ${formatNum(hubLengthMm)} mm) içinde gereken dayanımı sağlayan standart DIN 6885 boyu yok."
            assemblyClearance == null ->
                "Kama boyu belirlenmedi."
            assemblyClearance < 0.0 ->
                "HATA: Kama göbekten ${fmt1(-assemblyClearance)} mm dışarı taşmaktadır — montaj uygun değil."
            assemblyClearance < 4.0 ->
                "Montaj payı dar (L_göbek - L = ${fmt1(assemblyClearance)} mm): Göbek alın pahı ve emniyet segmanı çakışmasını kontrol ediniz."
            else ->
                "Montaj koşulları uygun: Göbek içi kalan pay ${fmt1(assemblyClearance)} mm (${keyType.shortCode})."
        }

        val tauActual = if (tNmm > 0.0 && effectiveContactLengthMm != null && effectiveContactLengthMm > 0.0 && safeD > 0.0) {
            (2.0 * tNmm) / (safeD * b * effectiveContactLengthMm)
        } else null

        val sigmaCActual = if (tNmm > 0.0 && effectiveContactLengthMm != null && effectiveContactLengthMm > 0.0 && safeD > 0.0) {
            (4.0 * tNmm) / (safeD * h * effectiveContactLengthMm)
        } else null

        val pShaftActual = if (tNmm > 0.0 && effectiveContactLengthMm != null && effectiveContactLengthMm > 0.0 && safeD > 0.0 && t1 > 0.0) {
            (2.0 * tNmm) / (safeD * t1 * effectiveContactLengthMm)
        } else null

        val pHubActual = if (tNmm > 0.0 && effectiveContactLengthMm != null && effectiveContactLengthMm > 0.0 && safeD > 0.0 && hubContactDepth > 0.0) {
            (2.0 * tNmm) / (safeD * hubContactDepth * effectiveContactLengthMm)
        } else null

        val shearSafety = if (tauActual != null && tauActual > 0.0 && tauPerm != null) tauPerm / tauActual else null
        val crushSafety = if (sigmaCActual != null && sigmaCActual > 0.0 && sigmaCPerm != null) sigmaCPerm / sigmaCActual else null
        val shaftCrushSafety = if (pShaftActual != null && pShaftActual > 0.0 && shaftSigmaCPerm != null) shaftSigmaCPerm / pShaftActual else null
        val hubCrushSafety = if (pHubActual != null && pHubActual > 0.0 && hubSigmaCPerm != null) hubSigmaCPerm / pHubActual else null
        val overallSafety = listOfNotNull(shearSafety, crushSafety).minOrNull()

        // Separate evaluation against user-configured minimum safety criteria
        val shearSafe = shearSafety?.let { it + 1e-6 >= safeMinShearS }
        val crushSafe = crushSafety?.let { it + 1e-6 >= safeMinCrushS }
        val shaftCrushSafe = shaftCrushSafety?.let { it + 1e-6 >= safeMinCrushS }
        val hubCrushSafe = hubCrushSafety?.let { it + 1e-6 >= safeMinCrushS }

        val marginMultiplier = 1.0 + (safeLowMarginPct / 100.0)
        val shearMarginLow = shearSafe == true && shearSafety != null && shearSafety < safeMinShearS * marginMultiplier
        val crushMarginLow = crushSafe == true && crushSafety != null && crushSafety < safeMinCrushS * marginMultiplier
        val isLowMargin = shearMarginLow || crushMarginLow

        // Alternative recommendations when required key length exceeds hub or no standard length fits
        val recommendations = mutableListOf<String>()
        if (exceedsHub || noSuitableStdLen || shearSafe == false || crushSafe == false) {
            val reqLStr = lMinReq?.let { fmt2(it) } ?: "-"
            val minHubSuggestion = lMinReq?.let { ceil(it).toInt() } ?: 0
            recommendations.add(
                "1. Göbek Boyunu Artırma: Gerekli minimum kama boyunu (L_min = $reqLStr mm) karşılayabilmek için göbek boyunu en az $minHubSuggestion mm seviyesine yükseltiniz."
            )
            recommendations.add(
                "2. Daha Yüksek Mukavemetli Malzeme: Islah çeliği (ör. 42CrMo4, C45E) veya çelik göbek seçerek izin verilen yüzey basıncı (σc_izin) ve kesme emniyetini artırınız."
            )
            recommendations.add(
                "3. Çift Kama Kullanımı: DIN 6885 uyarınca 120° veya 180° aralıkla çift kama kullanarak torku paylaştırınız (DIN 6892-1 uyarınca çift kamada toplam taşıma kapasitesi 1.5× alınır; kama başına düşen yük %50–75'e iner)."
            )
        }

        // Collect all failed checks explicitly
        if (!stdVerification.isFullyStandard) {
            failed.addAll(stdVerification.nonStandardReasons)
        }
        if (sanitizedHubLengthMm == null || sanitizedHubLengthMm <= 0.0) {
            failed.add("Göbek uzunluğu (L_göbek) girilmediği için göbek sınır ve montaj kontrolü yapılamadı.")
        } else if (noSuitableStdLen) {
            val reqStr = lMinReq?.let { fmt2(it) } ?: "-"
            failed.add("Göbek uzunluğu (${formatNum(sanitizedHubLengthMm)} mm) içinde gereken L_min = $reqStr mm şartını sağlayan DIN 6885 standart uzunluğu bulunamadı.")
        } else if (exceedsHub) {
            val reqStr = lMinReq?.let { fmt2(it) } ?: "-"
            failed.add("Gerekli kama uzunluğu (L_min = $reqStr mm) göbek uzunluğunu (${sanitizedHubLengthMm.toInt()} mm) aşmaktadır.")
        }
        if (shearSafe == false && tauActual != null && tauPerm != null) {
            failed.add(
                "Kesme dayanımı yetersiz: S_τ = ${fmt2(shearSafety ?: 0.0)} < S_τ,kabul = ${fmt2(safeMinShearS)} (τ = ${fmt2(tauActual)} / τ_izin = ${fmt2(tauPerm)} MPa)"
            )
        }
        if (crushSafe == false && sigmaCActual != null && sigmaCPerm != null) {
            failed.add(
                "Yüzey basıncı dayanımı yetersiz: S_c = ${fmt2(crushSafety ?: 0.0)} < S_c,kabul = ${fmt2(safeMinCrushS)} (σc = ${fmt2(sigmaCActual)} / σc_izin = ${fmt2(sigmaCPerm)} MPa)"
            )
        }
        if (chosenLength == null && hasTorqueAndStresses) {
            failed.add("Göbek uzunluğu içinde kalan uygun DIN 6885 standart kama uzunluğu bulunamadı.")
        }

        // Strict gate: GREEN EMNİYETLİ only when EVERY single check passes, standard is verified, and margin is NOT low
        val hardChecksPassed = hasAllInputs &&
            chosenLength != null &&
            hubCheckPassed == true &&
            shearSafe == true &&
            crushSafe == true &&
            stdVerification.isFullyStandard &&
            failed.isEmpty()

        val allPassedGreen = hardChecksPassed && !isLowMargin

        val safetyTier = when {
            exceedsHub || noSuitableStdLen || shearSafe == false || crushSafe == false || !stdVerification.isFullyStandard ->
                KeywaySafetyTier.UNSAFE_RED
            !hasAllInputs ->
                KeywaySafetyTier.INCOMPLETE_YELLOW
            hardChecksPassed && isLowMargin ->
                KeywaySafetyTier.LOW_MARGIN_YELLOW
            allPassedGreen ->
                KeywaySafetyTier.SAFE_GREEN
            else ->
                KeywaySafetyTier.UNSAFE_RED
        }

        val safetyBadge = when {
            exceedsHub || noSuitableStdLen -> "GÖBEK SINIRI AŞILDI"
            shearSafe == false || crushSafe == false -> "EMNİYETSİZ"
            !stdVerification.isFullyStandard -> "STANDART DIŞI"
            !hasAllInputs -> "VERİ EKSİK"
            isLowMargin -> "DÜŞÜK EMNİYET MARJI"
            allPassedGreen -> "EMNİYETLİ"
            else -> "KONTROL BAŞARISIZ"
        }

        val status = when (safetyTier) {
            KeywaySafetyTier.UNSAFE_RED -> when {
                exceedsHub || noSuitableStdLen ->
                    "UYARI: Gerekli kama boyu (${lMinReq?.let { fmt2(it) } ?: "-"} mm) göbek uzunluğunu (${sanitizedHubLengthMm?.let { formatNum(it) } ?: "-"} mm) aşıyor! Uygun standart kama boyu bulunamadı."
                shearSafe == false || crushSafe == false ->
                    "EMNİYETSİZ: Kesme (S_τ=${fmt2(shearSafety ?: 0.0)}) veya ezilme (S_c=${fmt2(crushSafety ?: 0.0)}) kabul kriterinin altında!"
                !stdVerification.isFullyStandard ->
                    "STANDART DIŞI ÖLÇÜ: Girilen ölçüler Ø${formatNum(safeD)} mm için DIN 6885-1 tablosu ile tam uyuşmamaktadır."
                else -> "Dayanım veya montaj kontrolü başarısız."
            }
            KeywaySafetyTier.INCOMPLETE_YELLOW ->
                "Eksik veri: Tüm doğrulamaların tamamlanması için eksik girişleri tamamlayınız."
            KeywaySafetyTier.LOW_MARGIN_YELLOW ->
                "DİKKAT (Düşük Emniyet Marjı): Kabul sınırları sağlandı ancak emniyet marjı +%${safeLowMarginPct.toInt()} altında (S_τ=${fmt2(shearSafety ?: 0.0)}, S_c=${fmt2(crushSafety ?: 0.0)}). Bir üst standart boyu değerlendiriniz."
            KeywaySafetyTier.SAFE_GREEN ->
                "EMNİYETLİ: ${keyType.shortCode} (${formatNum(b)}×${formatNum(h)}×${formatNum(chosenLength ?: 0.0)} mm) tüm kesme, yüzey basıncı, montaj ve standart kontrollerini sağlamaktadır."
        }

        val steps = buildString {
            appendLine("1. STANDART & GEOMETRİ DOĞRULAMA ($displayStdName):")
            appendLine("   • Ölçü/Tolerans Standardı: DIN 6885-1 / ISO 773 (Boyut tablosu; mukavemet hesabı DIN 6892-1 / Roloff-Matek ile yapılır)")
            appendLine("   • Mil Çapı (d) = ${formatNum(safeD)} mm -> b = ${formatNum(b)} mm, h = ${formatNum(h)} mm")
            appendLine("   • Kanal Derinlikleri: t₁ = ${formatNum(t1)} mm (${activeStandard.depthToleranceT1}), t₂ = ${formatNum(t2)} mm (${activeStandard.depthToleranceT2}), Taşıyıcı Yan Yükseklik h_temas ≈ h/2 = ${fmt2(h / 2.0)} mm")
            appendLine("   • Kama Tipi: ${keyType.geometryNote}")
            appendLine("   • Standart Kontrolü: ${stdVerification.standardMatchSummary}")
            if (!shaftMaterialNote.isNullOrBlank()) appendLine("   • Mil Malzemesi: $shaftMaterialNote")
            if (!hubMaterialNote.isNullOrBlank()) appendLine("   • Göbek Malzemesi: $hubMaterialNote")
            if (!materialSourceNote.isNullOrBlank()) appendLine("   • Malzeme Kaynağı: $materialSourceNote")
            if (tNmm > 0.0 && tangentialForceN != null) {
                appendLine("2. ÇALIŞMA KOŞULU, TORK & ÇEVRESEL KUVVET:")
                appendLine("   • T_nom = ${formatNum(sanitizedTorqueNm ?: 0.0)} N·m | K_A = ${fmt2(kA)} (${operatingCondition.shortLabel})")
                appendLine("   • T_tasarım = T_nom × K_A = ${fmt2(effectiveDesignTorqueNm)} N·m = ${fmt0(tNmm)} N·mm")
                appendLine("   • F_t = 2·T_tasarım / d = (2 × ${fmt0(tNmm)}) / ${formatNum(safeD)} = ${fmt1(tangentialForceN)} N")
            }
            if (tNmm > 0.0 && tauPerm != null && sigmaCPerm != null) {
                appendLine("3. MİNİMUM KAMA BOYU FORMÜLLERİ (S_τ≥${fmt2(safeMinShearS)}, S_c≥${fmt2(safeMinCrushS)}):")
                appendLine("   • Etkin kesme boyu: L_kesme,etkin = (2·T_tasarım·S_τ) / (d · b · τ_izin) = ${fmt2(lEffReqShear ?: 0.0)} mm" + if (endDeductMm > 0.0) " (+${fmt1(endDeductMm)} mm uç payı -> ${fmt2(lReqShear ?: 0.0)} mm)" else "")
                appendLine("   • Etkin ezilme boyu (nominal): L_ezilme,etkin = (4·T_tasarım·S_c) / (d · h · σc_izin) = ${fmt2(lEffReqCrush ?: 0.0)} mm" + if (endDeductMm > 0.0) " (+${fmt1(endDeductMm)} mm uç payı -> ${fmt2(lReqCrush ?: 0.0)} mm)" else "")
                if (lReqCrushShaft != null) {
                    appendLine("   • Mil ezilme boyu (t₁=${fmt1(t1)}): L_mil = (2·T_tasarım·S_c) / (d · t₁ · p_mil,em) = ${fmt2(lEffReqCrushShaft ?: 0.0)} mm" + if (endDeductMm > 0.0) " (+${fmt1(endDeductMm)} mm uç payı -> ${fmt2(lReqCrushShaft)} mm)" else "")
                }
                if (lReqCrushHub != null) {
                    appendLine("   • Göbek ezilme boyu (h-t₁=${fmt1(hubContactDepth)}): L_göbek = (2·T_tasarım·S_c) / (d · (h-t₁) · p_göbek,em) = ${fmt2(lEffReqCrushHub ?: 0.0)} mm" + if (endDeductMm > 0.0) " (+${fmt1(endDeductMm)} mm uç payı -> ${fmt2(lReqCrushHub)} mm)" else "")
                }
                appendLine("   • Kritik Min. Toplam Boy: L_min = ${fmt2(lMinReq ?: 0.0)} mm ($governingCriterion)")
            }
            if (chosenLength != null && effectiveContactLengthMm != null) {
                val hubText = sanitizedHubLengthMm?.let { "≤ L_göbek (${formatNum(it)} mm)" } ?: ""
                appendLine("4. DIN 6885 STANDART BOY & ETKİN TEMAS BOYU:")
                appendLine("   • Seçilen Toplam Boy (L) = ${formatNum(chosenLength)} mm $hubText (${if (isStdLength) "DIN 6885" else "STANDART DIŞI"})")
                appendLine("   • Efektif Taşıyıcı Boy (L_etkin) = ${fmt2(effectiveContactLengthMm)} mm" + if (endDeductMm > 0.0) " (L - ${fmt1(endDeductMm)} mm)" else " (tam boy)")
                appendLine("   • Montaj: $assemblyMsg")
            }
            if (tauActual != null && sigmaCActual != null && tauPerm != null && sigmaCPerm != null) {
                appendLine("5. GERİLME & EMNİYET KATSAYISI DOĞRULAMASI (DIN 6892-1 / Roloff-Matek):")
                appendLine("   • Kesme Gerilmesi: τ = 2·T_tasarım / (d · b · L_etkin) = ${fmt2(tauActual)} MPa (τ_izin = ${fmt2(tauPerm)} MPa)")
                appendLine("   • Kesme Emniyeti: S_τ = τ_izin / τ = ${fmt2(shearSafety ?: 0.0)} / Hedef: ${fmt2(safeMinShearS)} (${if (shearSafe == true) (if (shearMarginLow) "DÜŞÜK MARJ" else "UYGUN") else "YETERSİZ"})")
                appendLine("   • Nominal Yüzey Basıncı: p = 4·T_tasarım / (d · h · L_etkin) = ${fmt2(sigmaCActual)} MPa (p_em = ${fmt2(sigmaCPerm)} MPa)")
                appendLine("   • Nominal Ezilme Emniyeti: S_c = p_em / p = ${fmt2(crushSafety ?: 0.0)} / Hedef: ${fmt2(safeMinCrushS)} (${if (crushSafe == true) (if (crushMarginLow) "DÜŞÜK MARJ" else "UYGUN") else "YETERSİZ"})")
                if (pShaftActual != null && shaftSigmaCPerm != null) {
                    appendLine("   • Mil Yüzey Basıncı: p_mil = F_t / (t₁ · L_etkin) = ${fmt2(pShaftActual)} MPa (p_mil,em = ${fmt2(shaftSigmaCPerm)} MPa, S_c,mil = ${fmt2(shaftCrushSafety ?: 0.0)})")
                }
                if (pHubActual != null && hubSigmaCPerm != null) {
                    appendLine("   • Göbek Yüzey Basıncı: p_göbek = F_t / ((h-t₁) · L_etkin) = ${fmt2(pHubActual)} MPa (p_göbek,em = ${fmt2(hubSigmaCPerm)} MPa, S_c,göbek = ${fmt2(hubCrushSafety ?: 0.0)})")
                }
            }
            if (recommendations.isNotEmpty()) {
                appendLine("6. ALTERNATİF MÜHENDİSLİK ÖNERİLERİ:")
                recommendations.forEach { appendLine("   • $it") }
            }
            appendLine("7. GENEL SONUÇ: $safetyBadge")
        }

        return KeywayCalculationResult(
            shaftDiameterMm = safeD,
            matchedStandard = activeStandard,
            isManualSelection = isManual,
            keyType = keyType,
            keyWidthB_Mm = b,
            keyHeightH_Mm = h,
            shaftDepthT1_Mm = t1,
            hubDepthT2_Mm = t2,
            standardName = displayStdName,
            tolerancesText = displayTol,
            missingInputs = missing,
            isLengthFinalized = hasTorqueAndStresses && chosenLength != null,
            torqueNm = sanitizedTorqueNm,
            tangentialForceN = tangentialForceN,
            hubLengthMm = sanitizedHubLengthMm,
            allowableShearMpa = tauPerm,
            allowableCrushingMpa = sigmaCPerm,
            requiredLengthShearMm = lReqShear,
            requiredLengthCrushingMm = lReqCrush,
            requiredMinLengthMm = lMinReq,
            recommendedStandardLengthMm = chosenLength,
            din6885ComparisonLengths = comparisonLengths,
            isDin6885StandardLength = isStdLength,
            actualShearStressMpa = tauActual,
            actualCrushingStressMpa = sigmaCActual,
            shearSafetyFactor = shearSafety,
            crushingSafetyFactor = crushSafety,
            isShearSafe = shearSafe,
            isCrushingSafe = crushSafe,
            isHubCheckPassed = hubCheckPassed,
            exceedsHubLength = exceedsHub,
            failedChecks = failed,
            isAllChecksPassed = hardChecksPassed && !isLowMargin,
            safetyStatusLabel = safetyBadge,
            statusMessage = status,
            formulaSteps = steps,
            materialSourceNote = materialSourceNote,
            safetyTier = safetyTier,
            minRequiredShearSafety = safeMinShearS,
            minRequiredCrushingSafety = safeMinCrushS,
            lowMarginPercent = safeLowMarginPct,
            isShearMarginLow = shearMarginLow,
            isCrushingMarginLow = crushMarginLow,
            isLowSafetyMargin = isLowMargin,
            governingLengthCriterion = governingCriterion,
            assemblyClearanceMm = assemblyClearance,
            assemblyNote = assemblyMsg,
            noSuitableStandardLength = noSuitableStdLen,
            standardVerification = stdVerification,
            safetyBasisNote = basisNote,
            operatingCondition = operatingCondition,
            applicationFactorKa = kA,
            designTorqueNm = effectiveDesignTorqueNm.takeIf { sanitizedTorqueNm != null && sanitizedTorqueNm > 0.0 },
            effectiveContactLengthMm = effectiveContactLengthMm,
            contactHeightMm = h / 2.0,
            overallSafetyFactor = overallSafety,
            shaftMaterialNote = shaftMaterialNote,
            hubMaterialNote = hubMaterialNote,
            shaftCrushingStressMpa = pShaftActual,
            hubCrushingStressMpa = pHubActual,
            shaftCrushingSafetyFactor = shaftCrushSafety,
            hubCrushingSafetyFactor = hubCrushSafety,
            shaftAllowableCrushingMpa = shaftSigmaCPerm,
            hubAllowableCrushingMpa = hubSigmaCPerm,
            isShaftCrushingSafe = shaftCrushSafe,
            isHubCrushingSafe = hubCrushSafe,
            requiredLengthCrushingShaftMm = lReqCrushShaft,
            requiredLengthCrushingHubMm = lReqCrushHub,
            alternativeRecommendations = recommendations
        )
    }

    private fun verifyStandardDimensions(
        shaftDiameterMm: Double,
        expectedForDiameter: KeywayStandardEntity?,
        actualStandard: KeywayStandardEntity,
        bMm: Double,
        hMm: Double,
        t1Mm: Double,
        t2Mm: Double,
        chosenLengthMm: Double?
    ): KeywayStandardVerification {
        val reasons = mutableListOf<String>()
        val isDiamStd = expectedForDiameter != null
        if (!isDiamStd) {
            reasons.add("Mil çapı (${formatNum(shaftDiameterMm)} mm) DIN 6885-1 aralığı (6–200 mm) dışındadır.")
        }

        val isBStd = expectedForDiameter != null && abs(bMm - expectedForDiameter.keyWidthB_Mm) < 0.001
        if (expectedForDiameter != null && !isBStd) {
            reasons.add("Kama genişliği b = ${formatNum(bMm)} mm standart dışı (Ø${formatNum(shaftDiameterMm)} mm için DIN 6885-1 değeri: ${formatNum(expectedForDiameter.keyWidthB_Mm)} mm).")
        }

        val isHStd = expectedForDiameter != null && abs(hMm - expectedForDiameter.keyHeightH_Mm) < 0.001
        if (expectedForDiameter != null && !isHStd) {
            reasons.add("Kama yüksekliği h = ${formatNum(hMm)} mm standart dışı (Ø${formatNum(shaftDiameterMm)} mm için DIN 6885-1 değeri: ${formatNum(expectedForDiameter.keyHeightH_Mm)} mm).")
        }

        val isT1Std = expectedForDiameter != null && abs(t1Mm - expectedForDiameter.shaftDepthT1_Mm) < 0.001
        if (expectedForDiameter != null && !isT1Std) {
            reasons.add("Mil kanal derinliği t₁ = ${formatNum(t1Mm)} mm standart dışı (DIN 6885-1 değeri: ${formatNum(expectedForDiameter.shaftDepthT1_Mm)} mm).")
        }

        val isT2Std = expectedForDiameter != null && abs(t2Mm - expectedForDiameter.hubDepthT2_Mm) < 0.001
        if (expectedForDiameter != null && !isT2Std) {
            reasons.add("Göbek kanal derinliği t₂ = ${formatNum(t2Mm)} mm standart dışı (DIN 6885-1 değeri: ${formatNum(expectedForDiameter.hubDepthT2_Mm)} mm).")
        }

        val isTolStd = isDiamStd && isBStd && isHStd && isT1Std && isT2Std &&
            actualStandard.widthToleranceB.isNotBlank() && actualStandard.heightToleranceH.isNotBlank()

        val isLenEval = chosenLengthMm != null
        val isLenStd = if (chosenLengthMm != null) {
            KeywayStandardRepository.isStandardLength(chosenLengthMm)
        } else {
            true
        }
        if (chosenLengthMm != null && !isLenStd) {
            reasons.add("Seçilen kama boyu L = ${formatNum(chosenLengthMm)} mm DIN 6885-1 standart uzunluk serisinde değildir.")
        }

        val preferredRange = KeywayStandardRepository.preferredLengthRangeFor(bMm, hMm)
        val inPreferredRange = chosenLengthMm == null || preferredRange == null || chosenLengthMm in preferredRange

        val fullyStd = isDiamStd && isBStd && isHStd && isT1Std && isT2Std && isTolStd && isLenStd
        val summary = if (fullyStd) {
            if (!inPreferredRange && preferredRange != null && chosenLengthMm != null) {
                "Kesit ve boy DIN 6885-1 standart serisinde (Not: ${formatNum(bMm)}×${formatNum(hMm)} ticari stok aralığı ${preferredRange.start.toInt()}–${preferredRange.endInclusive.toInt()} mm)"
            } else {
                "Tüm ölçüler (d, b, h, t₁, t₂, toleranslar${if (isLenEval) ", L" else ""}) DIN 6885-1 / ISO 773 ile doğrulandı."
            }
        } else {
            "STANDART DIŞI: ${reasons.size} ölçü DIN 6885-1 tablosu ile uyuşmuyor."
        }

        return KeywayStandardVerification(
            isDiameterInStandardRange = isDiamStd,
            isWidthBStandard = isBStd,
            isHeightHStandard = isHStd,
            isShaftDepthT1Standard = isT1Std,
            isHubDepthT2Standard = isT2Std,
            isToleranceStandard = isTolStd,
            isLengthEvaluated = isLenEval,
            isLengthStandard = isLenStd,
            isPreferredSectionLengthRange = inPreferredRange,
            isFullyStandard = fullyStd,
            standardMatchSummary = summary,
            nonStandardReasons = reasons
        )
    }

    private fun fmt0(v: Double): String = String.format(Locale.US, "%.0f", v)
    private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)

    private fun formatNum(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.2f", value)
    }
}
