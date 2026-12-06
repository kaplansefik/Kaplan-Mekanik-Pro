package com.example.domain.calculations

import kotlin.math.pow

data class BearingCalculationResult(
    val bearingCode: String?,
    val category: BearingCategory,
    val radialLoadFr_kN: Double,
    val axialLoadFa_kN: Double,
    val dynamicRatingC_kN: Double,
    val staticRatingC0_kN: Double,
    val operatingRpm: Double,
    val targetHours: Double,
    val isRoller: Boolean,
    val lifeExponentP: Double,
    val xFactor: Double,
    val yFactor: Double,
    val equivalentDynamicLoadP_kN: Double,
    val equivalentStaticLoadP0_kN: Double,
    val lifeL10RevolutionsMillions: Double,
    val lifeL10hHours: Double,
    val staticSafetyFactorS0: Double,
    val requiredDynamicRatingC_kN: Double,
    val speedLimitRpm: Double?,
    val isSpeedSafe: Boolean,
    val isLifeSatisfied: Boolean,
    val isStaticSafe: Boolean,
    val formulaSteps: String,
    val engineeringAdvice: String
)

object BearingCalculator {

    fun calculateBearingLife(
        radialLoadFr_kN: Double,
        axialLoadFa_kN: Double,
        dynamicRatingC_kN: Double,
        staticRatingC0_kN: Double,
        operatingRpm: Double,
        targetHours: Double = 20000.0,
        category: BearingCategory = BearingCategory.DEEP_GROOVE_BALL,
        customX: Double? = null,
        customY: Double? = null,
        customP0_X0: Double? = null,
        customP0_Y0: Double? = null,
        bearingCode: String? = null,
        speedLimitRpm: Double? = null
    ): BearingCalculationResult {
        // Zero radial load is valid for thrust bearings; do not fabricate a radial load.
        val fr = radialLoadFr_kN.coerceAtLeast(0.0)
        val fa = axialLoadFa_kN.coerceAtLeast(0.0)
        val c = dynamicRatingC_kN.coerceAtLeast(0.01)
        val c0 = staticRatingC0_kN.coerceAtLeast(0.01)
        val n = operatingRpm.coerceAtLeast(1.0)
        val targetH = targetHours.coerceAtLeast(100.0)

        val isRoller = category.isRoller
        val p = if (isRoller) 10.0 / 3.0 else 3.0 // 3.333 for roller, 3.0 for ball

        // 1. Eşdeğer dinamik yük katsayıları X ve Y:
        // Eğer kullanıcı elle girmediyse ISO 281 standart tahmini
        val (calcX, calcY) = if (customX != null && customY != null) {
            Pair(customX, customY)
        } else {
            determineFactors(category, fa, fr, c0)
        }

        // P = X·Fr + Y·Fa
        val pEquiv = (calcX * fr + calcY * fa).coerceAtLeast(maxOf(fr, 0.001))

        // 2. Eşdeğer statik yük: P0 = X0·Fr + Y0·Fa (veya en az Fr)
        val x0 = customP0_X0 ?: 0.6
        val y0 = customP0_Y0 ?: 0.5
        val p0 = (x0 * fr + y0 * fa).coerceAtLeast(fr)

        // 3. Statik emniyet faktörü: s0 = C0 / P0
        val s0 = c0 / p0

        // 4. L10 ömrü (milyon devir): L10 = (C / P)^p
        val ratioCp = (c / pEquiv).coerceAtLeast(0.01)
        val l10Millions = ratioCp.pow(p)

        // 5. L10h saat ömrü: L10h = (10^6 / (60 * n)) * L10
        val l10h = (1_000_000.0 / (60.0 * n)) * l10Millions

        // 6. İstenen ömür için gerekli minimum C:
        // C_req = P * (L10h_target * 60 * n / 10^6)^(1/p)
        val requiredRevsMillions = (targetH * 60.0 * n) / 1_000_000.0
        val requiredC = pEquiv * requiredRevsMillions.pow(1.0 / p)

        // 7. Devir sınırı kontrolü:
        val speedSafe = speedLimitRpm == null || n <= speedLimitRpm
        val lifeSafe = l10h >= targetH
        val staticSafe = s0 >= 1.5

        val advice = buildString {
            if (!speedSafe && speedLimitRpm != null) {
                append("UYARI: Çalışma devri ($n d/dk), rulmanın katalog limit devrini ($speedLimitRpm d/dk) aşıyor! Özel yağlama (yağ banyosu/sirkülasyonu) veya seramik bilyalı yüksek hız rulmanı gereklidir. ")
            }
            if (!lifeSafe) {
                append("DİKKAT: Hesaplanan ömür (${l10h.toInt()} saat), hedeflenen $targetH saatin altındadır! Daha yüksek C değerine sahip bir üst seriye geçilmesi tavsiye edilir. ")
            }
            if (s0 < 1.0) {
                append("KRİTİK: Statik emniyet faktörü (s0 = ${String.format("%.2f", s0)}) 1.0'ın altındadır! Plastik deformasyon riski bulunmaktadır. ")
            } else if (s0 < 1.5) {
                append("BİLGİ: Statik emniyet (s0 = ${String.format("%.2f", s0)}) sınır değerdedir (önerilen normal çalışma s0 ≥ 1.5, darbeli yüklerde s0 ≥ 2.5). ")
            }
            if (speedSafe && lifeSafe && staticSafe) {
                append("UYGUN: Rulman ömrü, statik emniyet ve devir limitleri çalışma koşulları için tam uygundur.")
            }
        }

        val steps = buildString {
            appendLine("1. YÜK VE KATSAYI BELİRLEME (ISO 281):")
            val axialRadialRatio = when { fr > 0.0 -> String.format("%.3f", fa / fr); fa > 0.0 -> "∞ (saf eksenel yük)"; else -> "tanımsız" }
            appendLine("   • Radyal Yük: Fr = $fr kN, Eksenel Yük: Fa = $fa kN (Fa/Fr = $axialRadialRatio)")
            appendLine("   • Dinamik Yük Katsayıları: X = ${String.format("%.2f", calcX)}, Y = ${String.format("%.2f", calcY)}")
            appendLine("   • Eşdeğer Dinamik Yük: P = X·Fr + Y·Fa = ($calcX × $fr) + ($calcY × $fa) = ${String.format("%.3f", pEquiv)} kN")
            appendLine("   • Eşdeğer Statik Yük: P₀ = X₀·Fr + Y₀·Fa = ${String.format("%.3f", p0)} kN")
            appendLine()
            appendLine("2. L10 VE L10h ÖMÜR HESABI:")
            appendLine("   • Rulman Tipi: ${category.label} (${if (isRoller) "Makaralı: p = 10/3" else "Bilyalı: p = 3"})")
            appendLine("   • Yük Kapasitesi: C = $c kN, Statik Kapasite: C₀ = $c0 kN")
            appendLine("   • Kapasite/Yük Oranı: (C / P) = $c / ${String.format("%.3f", pEquiv)} = ${String.format("%.3f", ratioCp)}")
            appendLine("   • Milyon Devir Ömrü: L₁₀ = (C / P)^p = (${String.format("%.3f", ratioCp)})^${String.format("%.2f", p)} = ${String.format("%.2f", l10Millions)} Milyon Devir")
            appendLine("   • Saat Cinsinden Ömür: L₁₀h = [10⁶ / (60 × n)] × L₁₀ = [10⁶ / (60 × $n)] × ${String.format("%.2f", l10Millions)} = ${String.format("%.1f", l10h)} Saat")
            appendLine()
            appendLine("3. STATİK EMNİYET VE DEVİR KONTROLÜ:")
            appendLine("   • Statik Emniyet Faktörü: s₀ = C₀ / P₀ = $c0 / ${String.format("%.3f", p0)} = ${String.format("%.2f", s0)}")
            appendLine("   • Hedeflenen Ömür: $targetH Saat -> Gerekli Min. Dinamik Kapasite (C_req) = ${String.format("%.2f", requiredC)} kN")
            if (speedLimitRpm != null) {
                appendLine("   • Limit Devir: $speedLimitRpm d/dk (Çalışma: $n d/dk -> ${if (speedSafe) "Devir Güvenli" else "DİKKAT: Limit Aşıldı!"})")
            }
        }

        return BearingCalculationResult(
            bearingCode = bearingCode,
            category = category,
            radialLoadFr_kN = fr,
            axialLoadFa_kN = fa,
            dynamicRatingC_kN = c,
            staticRatingC0_kN = c0,
            operatingRpm = n,
            targetHours = targetH,
            isRoller = isRoller,
            lifeExponentP = p,
            xFactor = calcX,
            yFactor = calcY,
            equivalentDynamicLoadP_kN = pEquiv,
            equivalentStaticLoadP0_kN = p0,
            lifeL10RevolutionsMillions = l10Millions,
            lifeL10hHours = l10h,
            staticSafetyFactorS0 = s0,
            requiredDynamicRatingC_kN = requiredC,
            speedLimitRpm = speedLimitRpm,
            isSpeedSafe = speedSafe,
            isLifeSatisfied = lifeSafe,
            isStaticSafe = staticSafe,
            formulaSteps = steps,
            engineeringAdvice = advice
        )
    }

    private fun determineFactors(
        category: BearingCategory,
        fa: Double,
        fr: Double,
        c0: Double
    ): Pair<Double, Double> {
        val ratio = when { fr > 0.0 -> fa / fr; fa > 0.0 -> Double.POSITIVE_INFINITY; else -> 0.0 }
        return when (category) {
            BearingCategory.DEEP_GROOVE_BALL -> {
                // e değeri yaklaşık fa / C0 oranına göre 0.22 - 0.38 arasında değişir
                val faC0 = fa / c0
                val e = when {
                    faC0 <= 0.02 -> 0.22
                    faC0 <= 0.04 -> 0.24
                    faC0 <= 0.08 -> 0.28
                    faC0 <= 0.13 -> 0.31
                    else -> 0.34
                }
                if (ratio <= e) Pair(1.0, 0.0) else Pair(0.56, 1.4)
            }
            BearingCategory.ANGULAR_CONTACT_BALL -> {
                val e = 0.68
                if (ratio <= e) Pair(1.0, 0.0) else Pair(0.41, 0.87)
            }
            BearingCategory.CYLINDRICAL_ROLLER -> {
                // Saf radyal
                Pair(1.0, 0.0)
            }
            BearingCategory.SPHERICAL_ROLLER -> {
                val e = 0.24
                if (ratio <= e) Pair(1.0, 2.8) else Pair(0.67, 4.2)
            }
            BearingCategory.TAPERED_ROLLER -> {
                val e = 0.35
                if (ratio <= e) Pair(1.0, 0.0) else Pair(0.4, 1.5)
            }
            BearingCategory.THRUST_BALL -> {
                Pair(0.0, 1.0)
            }
        }
    }
}
