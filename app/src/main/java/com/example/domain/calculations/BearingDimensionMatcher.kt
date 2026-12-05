package com.example.domain.calculations

import com.example.data.db.BearingCatalogEntity
import kotlin.math.abs

enum class BearingMatchTier(val label: String) {
    EXACT_3D("Tam Ölçü Eşleşmesi (d × D × B)"),
    EXACT_2D_NO_WIDTH("İç & Dış Çap Eşleşmesi (Genişlik B Opsiyonel)"),
    EXACT_PARTIAL("Girilen Ölçülerle Tam Eşleşme"),
    WITHIN_TOLERANCE("Tolerans İçi Yakın Eşleşme"),
    NEAR_DIMENSION("Yakın Ölçü Önerisi (Tam Eşleşme Değil)")
}

data class BearingOperatingSuitability(
    val isEvaluated: Boolean,
    val equivalentLoadP_kN: Double,
    val lifeL10hHours: Double,
    val staticSafetyS0: Double,
    val isSpeedSafe: Boolean,
    val isLifeSafe: Boolean,
    val isStaticSafe: Boolean,
    val isSuitable: Boolean,
    val summaryText: String
)

data class BearingDimensionMatchItem(
    val bearing: BearingCatalogEntity,
    val tier: BearingMatchTier,
    val deltaInnerD_Mm: Double?,
    val deltaOuterD_Mm: Double?,
    val deltaWidthB_Mm: Double?,
    val totalErrorMm: Double,
    val matchScorePercent: Double,
    val dimensionMatchLabel: String,
    val operatingSuitability: BearingOperatingSuitability
)

data class BearingDimensionSearchResult(
    val hasDimensionInputs: Boolean,
    val widthProvided: Boolean,
    val toleranceMm: Double,
    val exactMatches: List<BearingDimensionMatchItem>,
    val nearMatches: List<BearingDimensionMatchItem>,
    val statusMessage: String
)

object BearingDimensionMatcher {

    private const val EXACT_EPSILON_MM = 0.02

    fun matchBearings(
        catalog: List<BearingCatalogEntity>,
        innerDiameterMm: Double?,
        outerDiameterMm: Double?,
        widthMm: Double?,
        toleranceMm: Double = 0.0,
        evaluateOperatingConditions: Boolean = false,
        radialLoadFr_kN: Double = 4.5,
        axialLoadFa_kN: Double = 1.0,
        operatingRpm: Double = 1500.0,
        targetHours: Double = 20000.0
    ): BearingDimensionSearchResult {
        val targetD = innerDiameterMm?.takeIf { it > 0.0 }
        val targetOuterD = outerDiameterMm?.takeIf { it > 0.0 }
        val targetB = widthMm?.takeIf { it > 0.0 }
        val tol = toleranceMm.coerceAtLeast(0.0)

        if (targetD == null && targetOuterD == null && targetB == null) {
            return BearingDimensionSearchResult(
                hasDimensionInputs = false,
                widthProvided = false,
                toleranceMm = tol,
                exactMatches = emptyList(),
                nearMatches = emptyList(),
                statusMessage = "Kumpas ölçülerini (d, D ve isteğe bağlı B) giriniz."
            )
        }

        val widthProvided = targetB != null
        val nearWindowMm = maxOf(tol, 5.0)
        val exactItems = mutableListOf<BearingDimensionMatchItem>()
        val nearItems = mutableListOf<BearingDimensionMatchItem>()

        for (b in catalog) {
            val diffD = targetD?.let { b.innerDiameterMm - it }
            val diffOuterD = targetOuterD?.let { b.outerDiameterMm - it }
            val diffB = targetB?.let { b.widthMm - it }

            val absD = diffD?.let { abs(it) } ?: 0.0
            val absOuterD = diffOuterD?.let { abs(it) } ?: 0.0
            val absB = diffB?.let { abs(it) } ?: 0.0

            val isExactD = targetD == null || absD <= EXACT_EPSILON_MM
            val isExactOuterD = targetOuterD == null || absOuterD <= EXACT_EPSILON_MM
            val isExactB = targetB == null || absB <= EXACT_EPSILON_MM

            val totalErr = absD + absOuterD + absB
            val score = (100.0 - (totalErr * 4.5)).coerceIn(10.0, 100.0)

            val opCheck = buildOperatingSuitability(
                bearing = b,
                evaluate = evaluateOperatingConditions,
                frKn = radialLoadFr_kN,
                faKn = axialLoadFa_kN,
                rpm = operatingRpm,
                targetHours = targetHours
            )

            // 1. Exact matches (all provided dimensions match within 0.02 mm)
            if (isExactD && isExactOuterD && isExactB) {
                val (tier, dimLabel) = when {
                    targetD != null && targetOuterD != null && targetB != null ->
                        BearingMatchTier.EXACT_3D to "Tam Ölçü Eşleşmesi (%100)"
                    targetD != null && targetOuterD != null && targetB == null ->
                        BearingMatchTier.EXACT_2D_NO_WIDTH to "d & D Tam Uyumu • Genişlik B = ${formatDim(b.widthMm)} mm"
                    else ->
                        BearingMatchTier.EXACT_PARTIAL to "Girilen Ölçü Tam Uyumu"
                }

                exactItems.add(
                    BearingDimensionMatchItem(
                        bearing = b,
                        tier = tier,
                        deltaInnerD_Mm = diffD,
                        deltaOuterD_Mm = diffOuterD,
                        deltaWidthB_Mm = diffB,
                        totalErrorMm = totalErr,
                        matchScorePercent = 100.0,
                        dimensionMatchLabel = dimLabel,
                        operatingSuitability = opCheck
                    )
                )
                continue
            }

            // 2. Tolerance match (within user-selected tolerance > 0, NOT an exact match)
            val inUserTolerance = tol > 0.0 &&
                    (targetD == null || absD <= tol + 0.001) &&
                    (targetOuterD == null || absOuterD <= tol + 0.001) &&
                    (targetB == null || absB <= tol + 0.001)

            // 3. Fallback near-dimension match (shown separately, never as exact!)
            val isSameShaftOuterDiffWidth = targetD != null && targetOuterD != null && targetB != null &&
                    absD <= maxOf(tol, 0.5) && absOuterD <= maxOf(tol, 0.5) && absB <= maxOf(tol, 12.0)

            val isNearGeneral = (targetD == null || absD <= nearWindowMm) &&
                    (targetOuterD == null || absOuterD <= nearWindowMm) &&
                    (targetB == null || absB <= maxOf(nearWindowMm, 8.0))

            if (inUserTolerance || isSameShaftOuterDiffWidth || isNearGeneral) {
                val tier = if (inUserTolerance) BearingMatchTier.WITHIN_TOLERANCE else BearingMatchTier.NEAR_DIMENSION
                val deltaParts = buildList {
                    if (diffD != null && absD > EXACT_EPSILON_MM) add("Δd=${formatDelta(diffD)}")
                    if (diffOuterD != null && absOuterD > EXACT_EPSILON_MM) add("ΔD=${formatDelta(diffOuterD)}")
                    if (diffB != null && absB > EXACT_EPSILON_MM) add("ΔB=${formatDelta(diffB)}")
                }
                val prefix = if (inUserTolerance) "Tolerans İçi (±${formatDim(tol)} mm)" else "Yakın Ölçü"
                val label = "$prefix • ${deltaParts.joinToString(", ")} mm"

                nearItems.add(
                    BearingDimensionMatchItem(
                        bearing = b,
                        tier = tier,
                        deltaInnerD_Mm = diffD,
                        deltaOuterD_Mm = diffOuterD,
                        deltaWidthB_Mm = diffB,
                        totalErrorMm = totalErr,
                        matchScorePercent = score,
                        dimensionMatchLabel = label,
                        operatingSuitability = opCheck
                    )
                )
            }
        }

        val sortedExact = exactItems.sortedWith(
            compareBy<BearingDimensionMatchItem> { it.totalErrorMm }
                .thenBy { it.bearing.widthMm }
                .thenByDescending { it.bearing.dynamicRatingC_kN }
                .thenBy { it.bearing.manufacturer }
                .thenBy { it.bearing.code }
        )

        val sortedNear = nearItems.sortedWith(
            compareBy<BearingDimensionMatchItem> { it.tier != BearingMatchTier.WITHIN_TOLERANCE }
                .thenBy { it.totalErrorMm }
                .thenByDescending { it.bearing.dynamicRatingC_kN }
                .thenBy { it.bearing.code }
        )

        val statusMsg = when {
            sortedExact.isNotEmpty() && widthProvided ->
                "${sortedExact.size} tam ölçü eşleşmesi bulundu."
            sortedExact.isNotEmpty() && !widthProvided ->
                "Genişlik (B) boş bırakıldı — girilen çaplara uyan ${sortedExact.size} olası rulman listelendi."
            sortedNear.isNotEmpty() ->
                "Katalogda tam ölçü eşleşmesi bulunamadı (yeni kod uydurulmaz). ${sortedNear.size} yakın ölçü ayrı bölümde gösteriliyor."
            else ->
                "Girilen ölçülere uygun veya yakın doğrulanmış rulman katalogda bulunamadı."
        }

        return BearingDimensionSearchResult(
            hasDimensionInputs = true,
            widthProvided = widthProvided,
            toleranceMm = tol,
            exactMatches = sortedExact,
            nearMatches = sortedNear,
            statusMessage = statusMsg
        )
    }

    private fun buildOperatingSuitability(
        bearing: BearingCatalogEntity,
        evaluate: Boolean,
        frKn: Double,
        faKn: Double,
        rpm: Double,
        targetHours: Double
    ): BearingOperatingSuitability {
        if (!evaluate) {
            return BearingOperatingSuitability(
                isEvaluated = false,
                equivalentLoadP_kN = 0.0,
                lifeL10hHours = 0.0,
                staticSafetyS0 = 0.0,
                isSpeedSafe = true,
                isLifeSafe = true,
                isStaticSafe = true,
                isSuitable = false,
                summaryText = "Yük & çalışma şartı uygunluğu ayrı kontrol edilmelidir (Hesaplamada Kullan)"
            )
        }

        val cat = mapCategory(bearing.category)
        val res = BearingCalculator.calculateBearingLife(
            radialLoadFr_kN = frKn,
            axialLoadFa_kN = faKn,
            dynamicRatingC_kN = bearing.dynamicRatingC_kN,
            staticRatingC0_kN = bearing.staticRatingC0_kN,
            operatingRpm = rpm,
            targetHours = targetHours,
            category = cat,
            speedLimitRpm = bearing.speedLimitRpm,
            bearingCode = "${bearing.manufacturer} ${bearing.code}"
        )

        val suitable = res.isLifeSatisfied && res.isSpeedSafe && res.isStaticSafe
        val summary = if (suitable) {
            "Çalışma Şartlarına UYGUN • L₁₀h = ${res.lifeL10hHours.toInt()} sa, s₀ = ${String.format("%.2f", res.staticSafetyFactorS0)}, Devir OK"
        } else {
            val reasons = buildList {
                if (!res.isLifeSatisfied) add("Ömür yetersiz (${res.lifeL10hHours.toInt()} < ${targetHours.toInt()} sa)")
                if (!res.isSpeedSafe) add("Devir limiti aşıldı")
                if (!res.isStaticSafe) add("Statik emniyet düşük (s₀=${String.format("%.2f", res.staticSafetyFactorS0)})")
            }
            "ÖLÇÜ UYSA DA ÇALIŞMA ŞARTI RİSKLİ: ${reasons.joinToString(" • ")}"
        }

        return BearingOperatingSuitability(
            isEvaluated = true,
            equivalentLoadP_kN = res.equivalentDynamicLoadP_kN,
            lifeL10hHours = res.lifeL10hHours,
            staticSafetyS0 = res.staticSafetyFactorS0,
            isSpeedSafe = res.isSpeedSafe,
            isLifeSafe = res.isLifeSatisfied,
            isStaticSafe = res.isStaticSafe,
            isSuitable = suitable,
            summaryText = summary
        )
    }

    fun mapCategory(category: String): BearingCategory = when {
        category.contains("Derin", ignoreCase = true) || category.contains("Sabit", ignoreCase = true) ->
            BearingCategory.DEEP_GROOVE_BALL
        category.contains("Açısal", ignoreCase = true) || category.contains("Eğik", ignoreCase = true) ->
            BearingCategory.ANGULAR_CONTACT_BALL
        category.contains("Silindirik", ignoreCase = true) ->
            BearingCategory.CYLINDRICAL_ROLLER
        category.contains("Konik", ignoreCase = true) ->
            BearingCategory.TAPERED_ROLLER
        category.contains("Oynak", ignoreCase = true) ->
            BearingCategory.SPHERICAL_ROLLER
        category.contains("Eksenel", ignoreCase = true) ->
            BearingCategory.THRUST_BALL
        else -> BearingCategory.DEEP_GROOVE_BALL
    }

    private fun formatDim(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() else String.format("%.2f", value)
    }

    private fun formatDelta(delta: Double): String {
        val sign = if (delta > 0) "+" else ""
        return "$sign${String.format("%.2f", delta)}"
    }
}
