package com.example.domain.calculations

import com.example.data.db.SealCatalogEntity
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs

enum class SealDimensionUnit(
    val label: String,
    val unitSymbol: String,
    val unitConverterName: String
) {
    MM("Milimetre (mm)", "mm", "Milimetre"),
    CM("Santimetre (cm)", "cm", "Santimetre"),
    INCH("İnç (in)", "in", "İnç"),
    MICRON("Mikrometre (µm)", "µm", "Mikrometre / Mikron")
}

enum class SealApplicationType(val label: String) {
    ROTARY_SHAFT("Döner Mil (Radyal Keçe)"),
    PRESSURIZED_ROTARY("Basınçlı Döner Mil (>0.5 bar)"),
    LINEAR_HYDRAULIC("Doğrusal Hidrolik (Piston / Mil)"),
    STATIC_GASKET("Statik Sızdırmazlık")
}

enum class SealTypeFilter(val label: String) {
    ALL("Tüm Tipler"),
    SINGLE_LIP("Tek dudaklı radyal mil keçesi"),
    DOUBLE_LIP_DUST("Toz dudaklı çift dudaklı keçe"),
    METAL_OD("Metal dış gövdeli keçe"),
    RUBBER_OD("Kauçuk kaplı dış gövdeli keçe"),
    REINFORCED_METAL("Takviyeli metal gövdeli keçe"),
    SPECIAL_INDUSTRIAL("Özel tip endüstriyel keçeler")
}

enum class SealMaterialFilter(val label: String, val dbValue: String?) {
    ALL("Tüm Malzemeler", null),
    NBR("NBR", "NBR"),
    FKM("FKM / Viton", "FKM / Viton"),
    ACM("ACM", "ACM"),
    VMQ("VMQ / Silikon", "VMQ / Silikon"),
    EPDM("EPDM", "EPDM"),
    PTFE("PTFE", "PTFE")
}

enum class SealFluidType(val label: String) {
    MINERAL_OIL("Mineral Yağ / Hidrolik (HLP)"),
    SYNTHETIC_OIL("Sentetik Yağ (PAO / Ester)"),
    EP_GEAR_OIL("EP Katkılı Dişli Yağı"),
    GREASE("Gres (Lityum / Sabun Esaslı)"),
    WATER("Su / Soğutma Suyu"),
    STEAM("Buhar / Sıcak Su (>100 °C)"),
    CHEMICAL_SOLVENT("Agresif Kimyasal / Solvent"),
    DRY_RUNNING("Kuru / Yetersiz Yağlamalı Çalışma")
}

enum class SealShaftSurface(val label: String) {
    GROUND_HARDENED_45("Taşlanmış Sert Mil (≥45 HRC, Ra 0.2–0.6 µm)"),
    FINE_GROUND_55("İnce Taşlı Çok Sert Mil (≥55 HRC, Ra 0.1–0.4 µm)"),
    SOFT_TURNED("Yumuşak / Tornalanmış Mil (<40 HRC)"),
    WORN_SCORED("Aşınmış / Çizik Mil Yüzeyi")
}

enum class SealEnvironment(val label: String) {
    CLEAN_INDOOR("Temiz İç Ortam"),
    DUSTY_MUDDY("Tozlu / Çamurlu / Dış Ortam"),
    WET_WASHDOWN("Islak / Yıkamalı Ortam"),
    HIGH_TEMP_AMBIENT("Yüksek Ortam Sıcaklığı")
}

enum class SealMatchTier(val label: String) {
    EXACT_3D("Tam Ölçü Eşleşmesi (d × D × b)"),
    EXACT_2D_NO_WIDTH("İç & Dış Çap Tam Eşleşmesi (Genişlik b Boş)"),
    EXACT_PARTIAL("Girilen Ölçülerle Tam Eşleşme"),
    WITHIN_TOLERANCE("Tolerans İçi Yakın Eşleşme"),
    NEAR_DIMENSION("Yakın Ölçü Önerisi (Tam Eşleşme Değil)")
}

enum class SealSuitabilityLevel(val label: String) {
    SUITABLE("Çalışma Koşullarına UYGUN"),
    SUITABLE_WITH_NOTES("Şartlı Uygun / Dikkat Gerektirir"),
    UNVERIFIED_DATA("Katalog Verisi Eksik — Teyit Gerekli"),
    NOT_SUITABLE("Çalışma Koşullarına UYGUN DEĞİL")
}

data class SealMaterialReference(
    val materialKey: String,
    val title: String,
    val tempRangeText: String,
    val typicalMaxSpeedText: String,
    val compatibleMedia: String,
    val incompatibleMedia: String,
    val sourceReference: String
)

data class SealOperatingConditionInput(
    val rpm: Double? = null,
    val temperatureC: Double? = null,
    val pressureBar: Double? = null,
    val fluid: SealFluidType = SealFluidType.MINERAL_OIL,
    val shaftSurface: SealShaftSurface = SealShaftSurface.GROUND_HARDENED_45,
    val environment: SealEnvironment = SealEnvironment.CLEAN_INDOOR,
    val applicationType: SealApplicationType = SealApplicationType.ROTARY_SHAFT
)

data class SealCatalogIntegrityReport(
    val validUniqueSeals: List<SealCatalogEntity>,
    val invalidRecords: List<SealCatalogEntity>,
    val duplicateRecords: List<SealCatalogEntity>
) {
    val isClean: Boolean
        get() = invalidRecords.isEmpty() && duplicateRecords.isEmpty()
}

data class SealDimensionParseOutcome(
    val rawText: String,
    val valueInUnit: Double?,
    val valueMm: Double?,
    val isEmpty: Boolean,
    val isInvalid: Boolean,
    val errorMessage: String? = null
)

data class SealOperatingSuitability(
    val isEvaluated: Boolean,
    val level: SealSuitabilityLevel,
    val peripheralSpeedMps: Double?,
    val isTempOk: Boolean?,
    val isPressureOk: Boolean?,
    val isSpeedOk: Boolean?,
    val isFluidOk: Boolean,
    val hasUnverifiedLimits: Boolean,
    val issues: List<String>,
    val notes: List<String>,
    val summaryText: String
)

data class SealDimensionMatchItem(
    val seal: SealCatalogEntity,
    val tier: SealMatchTier,
    val deltaInnerD_Mm: Double?,
    val deltaOuterD_Mm: Double?,
    val deltaWidthB_Mm: Double?,
    val totalErrorMm: Double,
    val matchScorePercent: Double,
    val dimensionMatchLabel: String,
    val operatingSuitability: SealOperatingSuitability
)

data class SealDimensionSearchResult(
    val hasValidSearchRequest: Boolean,
    val missingInputs: List<String>,
    val validationErrors: List<String>,
    val widthProvided: Boolean,
    val toleranceMm: Double,
    val exactMatches: List<SealDimensionMatchItem>,
    val nearMatches: List<SealDimensionMatchItem>,
    val statusMessage: String
)

object SealSearchEngine {

    private const val EXACT_EPSILON_MM = 0.02

    fun catalogKey(seal: SealCatalogEntity): String =
        "${seal.manufacturer.trim().uppercase(Locale.US)}|${seal.code.trim().uppercase(Locale.US)}"

    fun isValidCatalogRecord(seal: SealCatalogEntity): Boolean {
        if (seal.manufacturer.isBlank() || seal.code.isBlank() || seal.series.isBlank()) return false
        if (seal.sealType.isBlank() || seal.material.isBlank()) return false
        if (seal.technicalDocumentName.isBlank() || seal.catalogSource.isBlank() || seal.catalogUpdateDate.isBlank()) return false
        val d = seal.innerDiameterMm
        val outerD = seal.outerDiameterMm
        val b = seal.widthMm
        if (d.isNaN() || d.isInfinite() || d <= 0.0) return false
        if (outerD.isNaN() || outerD.isInfinite() || outerD <= d) return false
        if (b.isNaN() || b.isInfinite() || b <= 0.0) return false
        if (seal.minTempC != null && seal.maxTempC != null && seal.minTempC > seal.maxTempC) return false
        if (seal.maxPressureBar != null && (seal.maxPressureBar.isNaN() || seal.maxPressureBar.isInfinite() || seal.maxPressureBar < 0.0)) return false
        if (seal.maxSpeedMps != null && (seal.maxSpeedMps.isNaN() || seal.maxSpeedMps.isInfinite() || seal.maxSpeedMps <= 0.0)) return false
        return true
    }

    fun validateAndDeduplicateCatalog(catalog: List<SealCatalogEntity>): SealCatalogIntegrityReport {
        val invalid = mutableListOf<SealCatalogEntity>()
        val duplicates = mutableListOf<SealCatalogEntity>()
        val uniqueByKey = linkedMapOf<String, SealCatalogEntity>()

        for (seal in catalog) {
            if (!isValidCatalogRecord(seal)) {
                invalid.add(seal)
                continue
            }
            val key = catalogKey(seal)
            val existing = uniqueByKey[key]
            if (existing == null) {
                uniqueByKey[key] = seal
            } else if (seal.catalogRevision > existing.catalogRevision) {
                duplicates.add(existing)
                uniqueByKey[key] = if (existing.isFavorite && !seal.isFavorite) seal.copy(isFavorite = true) else seal
            } else {
                duplicates.add(seal)
                if (seal.isFavorite && !existing.isFavorite) {
                    uniqueByKey[key] = existing.copy(isFavorite = true)
                }
            }
        }

        return SealCatalogIntegrityReport(
            validUniqueSeals = uniqueByKey.values.toList(),
            invalidRecords = invalid,
            duplicateRecords = duplicates
        )
    }

    private fun lengthUnitDefinition(unit: SealDimensionUnit): UnitDefinition? {
        val lengthUnits = UnitConverterEngine.categories.firstOrNull { it.id == "length" }?.units ?: return null
        return lengthUnits.firstOrNull { it.symbol == unit.unitSymbol || it.name == unit.unitConverterName }
    }

    fun convertDimensionToMm(value: Double, unit: SealDimensionUnit): Double? {
        if (value.isNaN() || value.isInfinite()) return null
        if (unit == SealDimensionUnit.MM) return value
        val fromDef = lengthUnitDefinition(unit) ?: return null
        val toDef = lengthUnitDefinition(SealDimensionUnit.MM) ?: return null
        val converted = UnitConverterEngine.convert(value, fromDef, toDef)
        return converted.takeIf { !it.isNaN() && !it.isInfinite() }
    }

    fun convertMmToUnit(valueMm: Double, unit: SealDimensionUnit): Double? {
        if (valueMm.isNaN() || valueMm.isInfinite()) return null
        if (unit == SealDimensionUnit.MM) return valueMm
        val fromDef = lengthUnitDefinition(SealDimensionUnit.MM) ?: return null
        val toDef = lengthUnitDefinition(unit) ?: return null
        val converted = UnitConverterEngine.convert(valueMm, fromDef, toDef)
        return converted.takeIf { !it.isNaN() && !it.isInfinite() }
    }

    fun parseNumericInput(raw: String): Double? {
        val normalized = raw.trim().replace(',', '.')
        if (normalized.isEmpty()) return null
        val parsed = normalized.toDoubleOrNull() ?: return null
        return if (parsed.isNaN() || parsed.isInfinite()) null else parsed
    }

    fun parseDimensionField(raw: String, label: String, unit: SealDimensionUnit): SealDimensionParseOutcome {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return SealDimensionParseOutcome(
                rawText = raw,
                valueInUnit = null,
                valueMm = null,
                isEmpty = true,
                isInvalid = false
            )
        }
        val parsed = parseNumericInput(trimmed)
        if (parsed == null) {
            return SealDimensionParseOutcome(
                rawText = raw,
                valueInUnit = null,
                valueMm = null,
                isEmpty = false,
                isInvalid = true,
                errorMessage = "$label geçerli bir sayı olmalıdır."
            )
        }
        if (parsed <= 0.0) {
            return SealDimensionParseOutcome(
                rawText = raw,
                valueInUnit = parsed,
                valueMm = null,
                isEmpty = false,
                isInvalid = true,
                errorMessage = "$label 0'dan büyük olmalıdır."
            )
        }
        val mm = convertDimensionToMm(parsed, unit)
            ?: return SealDimensionParseOutcome(
                rawText = raw,
                valueInUnit = parsed,
                valueMm = null,
                isEmpty = false,
                isInvalid = true,
                errorMessage = "$label (${unit.unitSymbol}) milimetreye dönüştürülemedi."
            )
        return SealDimensionParseOutcome(
            rawText = raw,
            valueInUnit = parsed,
            valueMm = mm,
            isEmpty = false,
            isInvalid = false
        )
    }

    val materialReferences: List<SealMaterialReference> = listOf(
        SealMaterialReference(
            materialKey = "NBR",
            title = "NBR (Nitril Butadien Kauçuk)",
            tempRangeText = "-40 °C .. +100 °C (SKF/Simrit) • -25 °C .. +100 °C (NOK A305)",
            typicalMaxSpeedText = "12 – 14 m/s (yağlı çalışma)",
            compatibleMedia = "Mineral yağlar, HLP hidrolik yağları, lityum gres, sınırlı su (≤80 °C)",
            incompatibleMedia = "Sentetik ester yağlar, fren hidroliği, ozon, >100 °C sürekli sıcaklık",
            sourceReference = "SKF HMS5/HMSA10 & Freudenberg 72 NBR 902 / DIN 3760"
        ),
        SealMaterialReference(
            materialKey = "FKM / Viton",
            title = "FKM / Viton (Florokauçuk)",
            tempRangeText = "-20 °C .. +200 °C",
            typicalMaxSpeedText = "25 – 28 m/s",
            compatibleMedia = "Mineral yağlar, sentetik yağlar (PAO/ester), yakıtlar, agresif endüstriyel yağlar",
            incompatibleMedia = "Sıcak su ve buhar (>80 °C), ketonlar, amin esaslı katkılı bazı yağlar",
            sourceReference = "SKF V / Freudenberg 75 FKM 585 / NOK F357"
        ),
        SealMaterialReference(
            materialKey = "ACM",
            title = "ACM (Poliakrilat Kauçuk)",
            tempRangeText = "-20 °C .. +150 °C",
            typicalMaxSpeedText = "14 – 16 m/s",
            compatibleMedia = "Otomotiv motor yağları, ATF ve EP katkılı hipoid dişli yağları",
            incompatibleMedia = "Su, buhar, asit/alkaliler, düşük sıcaklık (<-20 °C)",
            sourceReference = "Corteco / Freudenberg 75 ACM & DIN 3761"
        ),
        SealMaterialReference(
            materialKey = "VMQ / Silikon",
            title = "VMQ / Silikon (Metil Vinil Silikon)",
            tempRangeText = "-50 °C .. +180 °C",
            typicalMaxSpeedText = "12 – 14 m/s",
            compatibleMedia = "Düşük/yüksek sıcaklık havası, katkı oranı düşük motor ve yağlama yağları",
            incompatibleMedia = "EP katkılı dişli yağları, aşındırıcı tozlu ortam, kuru çalışma, buhar",
            sourceReference = "Corteco / Freudenberg 70 VMQ & DIN 3761"
        ),
        SealMaterialReference(
            materialKey = "EPDM",
            title = "EPDM (Etilen Propilen Dien Kauçuk)",
            tempRangeText = "-45 °C .. +150 °C",
            typicalMaxSpeedText = "10 – 12 m/s",
            compatibleMedia = "Su, sıcak su, buhar (≤140 °C), glikol (DOT 3/4), ozon ve seyreltik bazlar",
            incompatibleMedia = "TÜM mineral yağlar, petrol türevi gresler ve yakıtlar (şişme yapar!)",
            sourceReference = "Dichtomatik EPDM 70 & Freudenberg EPDM Teknik Dokümanı"
        ),
        SealMaterialReference(
            materialKey = "PTFE",
            title = "PTFE (Politetrafloroetilen — Turcon®)",
            tempRangeText = "-60 °C .. +200 °C (FKM O-ringli tipte -20 °C .. +200 °C)",
            typicalMaxSpeedText = "30 m/s'ye kadar (düşük sürtünme)",
            compatibleMedia = "Mineral/sentetik yağlar, gres, su, solvent/kimyasallar ve kuru çalışma",
            incompatibleMedia = "Yumuşak/kaba millerde (<55 HRC) kullanım dudak veya mil aşınmasına yol açar",
            sourceReference = "Trelleborg Turcon® Varilip® PDR & Roto VL Kataloğu"
        )
    )

    fun matchesSealType(seal: SealCatalogEntity, typeFilter: SealTypeFilter): Boolean {
        return when (typeFilter) {
            SealTypeFilter.ALL -> true
            SealTypeFilter.SINGLE_LIP ->
                !seal.hasDustLip && (seal.sealType.contains("Tek dudak", ignoreCase = true))
            SealTypeFilter.DOUBLE_LIP_DUST ->
                seal.hasDustLip || seal.sealType.contains("Toz dudak", ignoreCase = true) ||
                    seal.sealType.contains("çift dudak", ignoreCase = true)
            SealTypeFilter.METAL_OD ->
                seal.housingType.contains("Metal dış gövde", ignoreCase = true) ||
                    seal.housingType.contains("çift metal", ignoreCase = true) ||
                    seal.sealType.contains("Metal dış gövde", ignoreCase = true)
            SealTypeFilter.RUBBER_OD ->
                seal.housingType.contains("Kauçuk kaplı", ignoreCase = true)
            SealTypeFilter.REINFORCED_METAL ->
                seal.housingType.contains("Takviyeli", ignoreCase = true) ||
                    seal.sealType.contains("Takviyeli metal", ignoreCase = true)
            SealTypeFilter.SPECIAL_INDUSTRIAL ->
                seal.sealType.contains("Özel tip", ignoreCase = true)
        }
    }

    fun matchesAllFilters(
        seal: SealCatalogEntity,
        manufacturer: String?,
        typeFilter: SealTypeFilter,
        materialFilter: SealMaterialFilter,
        query: String? = null
    ): Boolean {
        val manOk = manufacturer.isNullOrBlank() ||
            manufacturer.equals("Tümü", ignoreCase = true) ||
            manufacturer.equals("Tüm Üreticiler", ignoreCase = true) ||
            seal.manufacturer.equals(manufacturer, ignoreCase = true)

        val matOk = materialFilter.dbValue == null ||
            seal.material.equals(materialFilter.dbValue, ignoreCase = true)

        val typeOk = matchesSealType(seal, typeFilter)

        val cleanQ = query?.trim().orEmpty()
        val queryOk = cleanQ.isBlank() ||
            seal.code.contains(cleanQ, ignoreCase = true) ||
            seal.series.contains(cleanQ, ignoreCase = true) ||
            seal.manufacturer.contains(cleanQ, ignoreCase = true) ||
            seal.standards.contains(cleanQ, ignoreCase = true) ||
            seal.material.contains(cleanQ, ignoreCase = true) ||
            seal.sealType.contains(cleanQ, ignoreCase = true) ||
            "${seal.manufacturer} ${seal.code}".contains(cleanQ, ignoreCase = true)

        return manOk && matOk && typeOk && queryOk
    }

    /**
     * Smart caliper dimension matching engine:
     * - Strictly separates exact matches from tolerance / near matches.
     * - Reports missing or inconsistent inputs cleanly instead of guessing.
     * - Supports omitted width (b == null) by returning all matching d × D variants.
     */
    fun searchByDimensions(
        catalog: List<SealCatalogEntity>,
        innerDiameterMm: Double?,
        outerDiameterMm: Double?,
        widthMm: Double?,
        toleranceMm: Double = 0.0,
        evaluateConditions: Boolean = false,
        conditions: SealOperatingConditionInput = SealOperatingConditionInput()
    ): SealDimensionSearchResult {
        val tolInvalid = toleranceMm.isNaN() || toleranceMm.isInfinite() || toleranceMm < 0.0
        val tol = if (tolInvalid) 0.0 else toleranceMm
        val missing = mutableListOf<String>()
        val errors = mutableListOf<String>()

        if (tolInvalid) {
            errors.add("Ölçüm toleransı 0 veya pozitif sonlu bir sayı olmalıdır.")
        }
        if (innerDiameterMm != null && (innerDiameterMm.isNaN() || innerDiameterMm.isInfinite() || innerDiameterMm <= 0.0)) {
            errors.add("İç çap (d) 0'dan büyük sonlu bir değer olmalıdır.")
        }
        if (outerDiameterMm != null && (outerDiameterMm.isNaN() || outerDiameterMm.isInfinite() || outerDiameterMm <= 0.0)) {
            errors.add("Dış çap (D) 0'dan büyük sonlu bir değer olmalıdır.")
        }
        if (widthMm != null && (widthMm.isNaN() || widthMm.isInfinite() || widthMm <= 0.0)) {
            errors.add("Genişlik (b) 0'dan büyük sonlu bir değer olmalıdır.")
        }

        val targetD = innerDiameterMm?.takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }
        val targetOuterD = outerDiameterMm?.takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }
        val targetB = widthMm?.takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }

        if (targetD != null && targetOuterD != null && targetD >= targetOuterD) {
            errors.add("İç çap (d = ${formatDim(targetD)} mm), dış çaptan (D = ${formatDim(targetOuterD)} mm) küçük olmalıdır.")
        }

        if (targetD == null && targetOuterD == null) {
            if (targetB == null) {
                missing.add("İç çap d (mm) ve Dış çap D (mm) değerlerini giriniz (Genişlik b opsiyoneldir).")
            } else {
                missing.add("Yalnızca genişlik (b) ile benzersiz keçe araması yapılamaz; lütfen İç çap (d) veya Dış çap (D) giriniz.")
            }
        } else if (targetD == null) {
            missing.add("Mil iç çapı d (mm) eksik — sadece dış çapa göre kısmi eşleşme gösterilir.")
        } else if (targetOuterD == null) {
            missing.add("Yuva dış çapı D (mm) eksik — sadece iç çapa göre kısmi eşleşme gösterilir.")
        }

        if (errors.isNotEmpty() || (targetD == null && targetOuterD == null)) {
            val status = when {
                errors.isNotEmpty() -> errors.joinToString(" ")
                else -> missing.first()
            }
            return SealDimensionSearchResult(
                hasValidSearchRequest = false,
                missingInputs = missing,
                validationErrors = errors,
                widthProvided = targetB != null,
                toleranceMm = tol,
                exactMatches = emptyList(),
                nearMatches = emptyList(),
                statusMessage = status
            )
        }

        val cleanCatalog = validateAndDeduplicateCatalog(catalog).validUniqueSeals
        if (cleanCatalog.isEmpty()) {
            return SealDimensionSearchResult(
                hasValidSearchRequest = true,
                missingInputs = missing,
                validationErrors = errors,
                widthProvided = targetB != null,
                toleranceMm = tol,
                exactMatches = emptyList(),
                nearMatches = emptyList(),
                statusMessage = "Aktif filtrelerde veya katalogda doğrulanmış keçe kaydı bulunamadı."
            )
        }

        val widthProvided = targetB != null
        val nearWindowMm = maxOf(tol, 3.0)
        val exactList = mutableListOf<SealDimensionMatchItem>()
        val nearList = mutableListOf<SealDimensionMatchItem>()

        for (seal in cleanCatalog) {
            val diffD = targetD?.let { seal.innerDiameterMm - it }
            val diffOuterD = targetOuterD?.let { seal.outerDiameterMm - it }
            val diffB = targetB?.let { seal.widthMm - it }

            val absD = diffD?.let { abs(it) } ?: 0.0
            val absOuterD = diffOuterD?.let { abs(it) } ?: 0.0
            val absB = diffB?.let { abs(it) } ?: 0.0

            val isExactD = targetD == null || absD <= EXACT_EPSILON_MM
            val isExactOuterD = targetOuterD == null || absOuterD <= EXACT_EPSILON_MM
            val isExactB = targetB == null || absB <= EXACT_EPSILON_MM

            val totalErr = absD + absOuterD + absB
            val score = (100.0 - (totalErr * 6.0)).coerceIn(15.0, 100.0)

            val suitability = if (evaluateConditions) {
                evaluateOperatingSuitability(seal, conditions)
            } else {
                SealOperatingSuitability(
                    isEvaluated = false,
                    level = SealSuitabilityLevel.SUITABLE,
                    peripheralSpeedMps = conditions.rpm?.takeIf { it > 0.0 }?.let { computePeripheralSpeedMps(seal.innerDiameterMm, it) },
                    isTempOk = null,
                    isPressureOk = null,
                    isSpeedOk = null,
                    isFluidOk = true,
                    hasUnverifiedLimits = false,
                    issues = emptyList(),
                    notes = emptyList(),
                    summaryText = "Çalışma koşulu değerlendirmesi ayrı yapılabilir."
                )
            }

            if (isExactD && isExactOuterD && isExactB) {
                val (tier, matchText) = when {
                    targetD != null && targetOuterD != null && targetB != null ->
                        SealMatchTier.EXACT_3D to "Tam Ölçü Eşleşmesi (%100)"
                    targetD != null && targetOuterD != null && targetB == null ->
                        SealMatchTier.EXACT_2D_NO_WIDTH to "d × D Tam Uyumu • Genişlik b = ${formatDim(seal.widthMm)} mm"
                    else ->
                        SealMatchTier.EXACT_PARTIAL to "Girilen Çap İle Kısmi Tam Uyum"
                }

                exactList.add(
                    SealDimensionMatchItem(
                        seal = seal,
                        tier = tier,
                        deltaInnerD_Mm = diffD,
                        deltaOuterD_Mm = diffOuterD,
                        deltaWidthB_Mm = diffB,
                        totalErrorMm = totalErr,
                        matchScorePercent = 100.0,
                        dimensionMatchLabel = matchText,
                        operatingSuitability = suitability
                    )
                )
                continue
            }

            // Tolerance match (never treated as exact!)
            val inUserTol = tol > 0.0 &&
                (targetD == null || absD <= tol + 0.001) &&
                (targetOuterD == null || absOuterD <= tol + 0.001) &&
                (targetB == null || absB <= tol + 0.001)

            // Same shaft & outer diameter, different width
            val sameDiaDiffWidth = targetD != null && targetOuterD != null && targetB != null &&
                absD <= maxOf(tol, 0.5) && absOuterD <= maxOf(tol, 0.5) && absB <= maxOf(tol, 6.0)

            // General nearby dimension
            val nearGeneral = (targetD == null || absD <= nearWindowMm) &&
                (targetOuterD == null || absOuterD <= nearWindowMm) &&
                (targetB == null || absB <= maxOf(nearWindowMm, 4.0))

            if (inUserTol || sameDiaDiffWidth || nearGeneral) {
                val tier = if (inUserTol) SealMatchTier.WITHIN_TOLERANCE else SealMatchTier.NEAR_DIMENSION
                val deltas = buildList {
                    if (diffD != null && absD > EXACT_EPSILON_MM) add("Δd=${formatDelta(diffD)}")
                    if (diffOuterD != null && absOuterD > EXACT_EPSILON_MM) add("ΔD=${formatDelta(diffOuterD)}")
                    if (diffB != null && absB > EXACT_EPSILON_MM) add("Δb=${formatDelta(diffB)}")
                }
                val prefix = if (inUserTol) "Tolerans İçi (±${formatDim(tol)} mm)" else "Yakın Ölçü (Tam Değil)"
                nearList.add(
                    SealDimensionMatchItem(
                        seal = seal,
                        tier = tier,
                        deltaInnerD_Mm = diffD,
                        deltaOuterD_Mm = diffOuterD,
                        deltaWidthB_Mm = diffB,
                        totalErrorMm = totalErr,
                        matchScorePercent = score,
                        dimensionMatchLabel = "$prefix • ${deltas.joinToString(", ")} mm",
                        operatingSuitability = suitability
                    )
                )
            }
        }

        val sortedExact = exactList.sortedWith(
            compareBy<SealDimensionMatchItem> { it.totalErrorMm }
                .thenBy { it.seal.innerDiameterMm }
                .thenBy { it.seal.outerDiameterMm }
                .thenBy { it.seal.widthMm }
                .thenBy { it.seal.manufacturer }
                .thenBy { it.seal.code }
        )

        val sortedNear = nearList.sortedWith(
            compareBy<SealDimensionMatchItem> { it.tier != SealMatchTier.WITHIN_TOLERANCE }
                .thenBy { it.totalErrorMm }
                .thenBy { it.seal.innerDiameterMm }
                .thenBy { it.seal.outerDiameterMm }
                .thenBy { it.seal.widthMm }
                .thenBy { it.seal.manufacturer }
                .thenBy { it.seal.code }
        )

        val status = when {
            sortedExact.isNotEmpty() && widthProvided && missing.isEmpty() ->
                "${sortedExact.size} tam ölçü eşleşmesi bulundu."
            sortedExact.isNotEmpty() && !widthProvided && missing.isEmpty() ->
                "Genişlik (b) boş bırakıldı — d × D ölçüsüne uyan ${sortedExact.size} olası keçe listelendi."
            sortedExact.isNotEmpty() && missing.isNotEmpty() ->
                "${missing.first()} (${sortedExact.size} kısmi eşleşme bulundu)."
            sortedNear.isNotEmpty() ->
                "Katalogda tam ölçü eşleşmesi bulunamadı (yeni keçe kodu üretilmez). ${sortedNear.size} yakın ölçü ayrı listede gösteriliyor."
            else ->
                "Girilen ölçülere uygun doğrulanmış keçe katalogda bulunamadı."
        }

        return SealDimensionSearchResult(
            hasValidSearchRequest = true,
            missingInputs = missing,
            validationErrors = errors,
            widthProvided = widthProvided,
            toleranceMm = tol,
            exactMatches = sortedExact,
            nearMatches = sortedNear,
            statusMessage = status
        )
    }

    /**
     * Peripheral shaft surface speed v = pi * d * n / 60,000 [m/s]
     */
    fun computePeripheralSpeedMps(shaftDiameterMm: Double, rpm: Double): Double {
        if (shaftDiameterMm <= 0.0 || rpm <= 0.0) return 0.0
        return (PI * shaftDiameterMm * rpm) / 60_000.0
    }

    /**
     * Evaluates a seal's suitability strictly from verified catalog limits and material rules.
     * Unknown/unpublished catalog values are flagged explicitly instead of assumed safe.
     */
    fun evaluateOperatingSuitability(
        seal: SealCatalogEntity,
        input: SealOperatingConditionInput
    ): SealOperatingSuitability {
        val issues = mutableListOf<String>()
        val notes = mutableListOf<String>()
        var hasUnverified = false

        // 0. Application Type & Numeric Sanity Check
        when (input.applicationType) {
            SealApplicationType.ROTARY_SHAFT -> Unit
            SealApplicationType.PRESSURIZED_ROTARY -> {
                val maxP = seal.maxPressureBar
                if (maxP == null) {
                    hasUnverified = true
                    notes.add("Basınçlı döner uygulama için bu keçenin p×v diyagramı üretici kataloğundan doğrulanmalıdır.")
                } else if (maxP <= 0.5 + 1e-6) {
                    issues.add("Bu keçe yalnızca basınçsız/düşük basınçlı (≤${formatDim(maxP)} bar) döner miller içindir; basınçlı döner sistemler için TCN/BABSL/Roto serisi gerekir.")
                }
            }
            SealApplicationType.LINEAR_HYDRAULIC -> {
                issues.add("Katalogdaki ürünler döner mil keçesidir; doğrusal hidrolik piston/mil keçesi katalogda bulunmamaktadır.")
            }
            SealApplicationType.STATIC_GASKET -> {
                issues.add("Katalogdaki ürünler dinamik döner mil keçesidir; statik sızdırmazlık elemanı (O-ring / düz conta) değildir.")
            }
        }

        // 1. Temperature Check
        var tempOk: Boolean? = null
        val t = input.temperatureC
        if (t != null) {
            if (t.isNaN() || t.isInfinite()) {
                tempOk = false
                issues.add("Çalışma sıcaklığı geçerli bir sayı olmalıdır.")
            } else {
                val minT = seal.minTempC
                val maxT = seal.maxTempC
                if (minT == null || maxT == null) {
                    hasUnverified = true
                    notes.add("Üretici verisi doğrulanmadı: katalog sıcaklık limiti eksik.")
                } else if (t < minT || t > maxT) {
                    tempOk = false
                    issues.add("Sıcaklık (${formatDim(t)} °C) sınır dışı (${formatDim(minT)}..${formatDim(maxT)} °C).")
                } else {
                    tempOk = true
                    if (maxT - t <= 10.0) {
                        notes.add("Çalışma sıcaklığı üst sınıra çok yakın (${formatDim(maxT)} °C); dudak altı ısınması kontrol edilmeli.")
                    }
                }
            }
        }

        // 2. Pressure Check
        var pressureOk: Boolean? = null
        val p = input.pressureBar
        if (p != null) {
            if (p.isNaN() || p.isInfinite() || p < 0.0) {
                pressureOk = false
                issues.add("Çalışma basıncı 0 veya pozitif sonlu bir sayı olmalıdır.")
            } else {
                val maxP = seal.maxPressureBar
                if (maxP == null) {
                    hasUnverified = true
                    notes.add("Üretici verisi doğrulanmadı: basınç limiti tek sabit değer olarak verilmemiş (p×v diyagramından teyit edilmelidir).")
                } else if (p > maxP + 1e-6) {
                    pressureOk = false
                    issues.add("Basınç (${formatDim(p)} bar) katalog sınırını (${formatDim(maxP)} bar) aşıyor.")
                } else {
                    pressureOk = true
                }
            }
        }

        // 3. Peripheral Speed Check (v = pi * d * n / 60000)
        var speedOk: Boolean? = null
        var calcSpeed: Double? = null
        val rpmVal = input.rpm
        if (rpmVal != null) {
            if (rpmVal.isNaN() || rpmVal.isInfinite() || rpmVal < 0.0) {
                speedOk = false
                issues.add("Mil devri (RPM) 0 veya pozitif sonlu bir sayı olmalıdır.")
            } else if (rpmVal > 0.0) {
                val v = computePeripheralSpeedMps(seal.innerDiameterMm, rpmVal)
                calcSpeed = v
                val maxV = seal.maxSpeedMps
                if (maxV == null) {
                    hasUnverified = true
                    notes.add("Üretici verisi doğrulanmadı (çevre hızı v = ${String.format(Locale.US, "%.2f", v)} m/s; p×v diyagramına tabidir).")
                } else if (v > maxV + 1e-6) {
                    speedOk = false
                    issues.add("Çevre hızı (${String.format(Locale.US, "%.2f", v)} m/s) limiti (${formatDim(maxV)} m/s) aşıyor.")
                } else {
                    speedOk = true
                }
            }
        }

        // 4. Fluid Compatibility Check
        var fluidOk = true
        when (seal.material) {
            "EPDM" -> {
                if (input.fluid in setOf(
                        SealFluidType.MINERAL_OIL,
                        SealFluidType.SYNTHETIC_OIL,
                        SealFluidType.EP_GEAR_OIL,
                        SealFluidType.GREASE
                    )
                ) {
                    fluidOk = false
                    issues.add("EPDM elastomer mineral/sentetik yağ ve greslerle KESİNLİKLE UYUMSUZDUR (şişer).")
                } else if (input.fluid == SealFluidType.DRY_RUNNING) {
                    fluidOk = false
                    issues.add("EPDM kuru çalışma için uygun değildir.")
                }
            }
            "NBR" -> {
                when (input.fluid) {
                    SealFluidType.STEAM -> {
                        fluidOk = false
                        issues.add("NBR buhar (>100 °C) ortamı için uygun değildir.")
                    }
                    SealFluidType.CHEMICAL_SOLVENT -> {
                        fluidOk = false
                        issues.add("NBR agresif kimyasal/solventlerle uyumlu değildir; FKM veya PTFE seçiniz.")
                    }
                    SealFluidType.DRY_RUNNING -> {
                        fluidOk = false
                        issues.add("Standart NBR elastomer dudak kuru çalışmada hızla yanar.")
                    }
                    SealFluidType.SYNTHETIC_OIL -> {
                        notes.add("Sentetik ester/PAO yağlarda NBR yerine FKM tercih edilmelidir (uyum testi gerekli).")
                    }
                    else -> Unit
                }
            }
            "FKM / Viton" -> {
                when (input.fluid) {
                    SealFluidType.STEAM -> {
                        fluidOk = false
                        issues.add("Standart FKM sıcak su ve buhara karşı dayanıksızdır (EPDM veya özel FKM/PTFE kullanınız).")
                    }
                    SealFluidType.WATER -> {
                        notes.add("FKM sıcak suda (özellikle >70 °C) sertleşebilir; su uygulamalarında EPDM veya PTFE daha uygundur.")
                    }
                    SealFluidType.DRY_RUNNING -> {
                        fluidOk = false
                        issues.add("Elastomer FKM sürekli kuru çalışmaya uygun değildir (PTFE önerilir).")
                    }
                    else -> Unit
                }
            }
            "ACM" -> {
                when (input.fluid) {
                    SealFluidType.WATER, SealFluidType.STEAM, SealFluidType.CHEMICAL_SOLVENT, SealFluidType.DRY_RUNNING -> {
                        fluidOk = false
                        issues.add("ACM (Poliakrilat) su, buhar, kimyasal ve kuru çalışma ile UYUMSUZDUR.")
                    }
                    else -> Unit
                }
            }
            "VMQ / Silikon" -> {
                when (input.fluid) {
                    SealFluidType.EP_GEAR_OIL -> {
                        fluidOk = false
                        issues.add("Silikon (VMQ) EP katkılı dişli yağlarında kimyasal bozunmaya uğrar.")
                    }
                    SealFluidType.STEAM, SealFluidType.CHEMICAL_SOLVENT, SealFluidType.DRY_RUNNING -> {
                        fluidOk = false
                        issues.add("Silikon (VMQ) buhar, solvent ve kuru çalışmaya uygun değildir.")
                    }
                    else -> Unit
                }
            }
            "PTFE" -> {
                if (input.fluid == SealFluidType.DRY_RUNNING) {
                    notes.add("PTFE düşük sürtünme katsayısıyla kuru/yetersiz yağlamada uygundur; mil soğutması izlenmelidir.")
                }
            }
        }

        // 5. Shaft Surface Check
        when (input.shaftSurface) {
            SealShaftSurface.SOFT_TURNED -> {
                if (seal.material == "PTFE") {
                    issues.add("PTFE dudak için yumuşak mil (<40 HRC) uygun değildir; mil hızla kanal açar (≥55 HRC gerekir).")
                } else {
                    notes.add("Yumuşak/tornalanmış mil yüzeyi keçede erken dudak aşınmasına neden olabilir (taşlanmış ≥45 HRC önerilir).")
                }
            }
            SealShaftSurface.WORN_SCORED -> {
                notes.add("Aşınmış/çizik mil yüzeyinde yeni keçe de kaçırabilir; onarım burcu (Speedi-Sleeve) veya mil taşlama gerekir.")
            }
            SealShaftSurface.GROUND_HARDENED_45 -> {
                if (seal.material == "PTFE") {
                    notes.add("PTFE dudaklar için ≥55 HRC ve Ra 0.1–0.4 µm mil sertliği/pürüzlülüğü tavsiye edilir.")
                }
            }
            SealShaftSurface.FINE_GROUND_55 -> Unit
        }

        // 6. Environment & Dust Lip Check
        when (input.environment) {
            SealEnvironment.DUSTY_MUDDY -> {
                if (!seal.hasDustLip) {
                    notes.add("Tozlu/çamurlu dış ortam için tek dudaklı yapı yerine toz dudaklı (BASL/HMSA10/TC/WAS) veya kaset keçe önerilir.")
                }
                if (seal.material == "VMQ / Silikon") {
                    issues.add("Silikon (VMQ) düşük yırtılma dayanımı nedeniyle tozlu/aşındırıcı ortamlarda uygun değildir.")
                }
            }
            SealEnvironment.WET_WASHDOWN -> {
                if (seal.housingType.contains("Metal dış gövde") && !seal.code.contains("Varilip")) {
                    notes.add("Islak/yıkamalı ortamda kaplamasız karbon çelik gövdede korozyon riski; kauçuk kaplı veya paslanmaz gövde tercih ediniz.")
                }
            }
            else -> Unit
        }

        val level = when {
            issues.isNotEmpty() -> SealSuitabilityLevel.NOT_SUITABLE
            hasUnverified -> SealSuitabilityLevel.UNVERIFIED_DATA
            notes.isNotEmpty() -> SealSuitabilityLevel.SUITABLE_WITH_NOTES
            else -> SealSuitabilityLevel.SUITABLE
        }

        val summary = when (level) {
            SealSuitabilityLevel.SUITABLE -> buildString {
                append("Çalışma koşullarına UYGUN")
                calcSpeed?.let { append(" • v = ${String.format("%.2f", it)} m/s") }
                t?.let { append(" • ${formatDim(it)} °C") }
                p?.let { append(" • ${formatDim(it)} bar") }
            }
            SealSuitabilityLevel.SUITABLE_WITH_NOTES ->
                "ŞARTLI UYGUN: ${notes.first()}"
            SealSuitabilityLevel.UNVERIFIED_DATA ->
                "KATALOG VERİSİ EKSİK: ${notes.firstOrNull() ?: "Üretici dokümanından teyit edilmelidir."}"
            SealSuitabilityLevel.NOT_SUITABLE ->
                "UYGUN DEĞİL: ${issues.joinToString(" • ")}"
        }

        return SealOperatingSuitability(
            isEvaluated = true,
            level = level,
            peripheralSpeedMps = calcSpeed,
            isTempOk = tempOk,
            isPressureOk = pressureOk,
            isSpeedOk = speedOk,
            isFluidOk = fluidOk,
            hasUnverifiedLimits = hasUnverified,
            issues = issues,
            notes = notes,
            summaryText = summary
        )
    }

    fun formatDim(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.2f", value)
    }

    private fun formatDelta(delta: Double): String {
        val sign = if (delta > 0) "+" else ""
        return "$sign${String.format("%.2f", delta)}"
    }
}
