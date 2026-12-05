package com.example.domain.shared

import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringInputModel
import com.example.domain.platform.EngineeringOutputModel
import com.example.domain.platform.EngineeringParameterValue
import com.example.domain.platform.EngineeringResultOrigin
import com.example.domain.platform.UnifiedEngineeringReport
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class Geometric2DShape(val titleTr: String, val formulaSummary: String) {
    RECTANGLE("Dikdörtgen", "A = b · h | Ç = 2(b + h) | Ix = b·h³/12"),
    TRIANGLE("Üçgen", "A = (b · h) / 2 | Ix = b·h³/36"),
    TRAPEZOID("Yamuk", "A = ((a + b) / 2) · h"),
    CIRCLE("Daire", "A = π · D² / 4 | Ç = π · D | Ix = π·D⁴/64"),
    ANNULUS("Halka / Boru Kesiti", "A = π · (D² − d²) / 4 | Ix = π·(D⁴ − d⁴)/64"),
    ELLIPSE("Elips", "A = π · a · b (yarı eksenler a, b)"),
    REGULAR_POLYGON("Düzgün Çokgen", "A = (n · s²) / (4 · tan(π/n))")
}

enum class Geometric3DShape(val titleTr: String, val formulaSummary: String) {
    RECTANGULAR_PRISM("Dikdörtgen Prizma", "V = a · b · h | Yüzey = 2(ab + bh + ah)"),
    CYLINDER("Dolu Silindir", "V = (π · D² / 4) · h | Yüzey = π·D·(D/2 + h)"),
    HOLLOW_CYLINDER("Boru / İçi Boş Silindir", "V = π·(D² − d²)/4 · L"),
    CONE("Koni", "V = (1/3) · π · r² · h"),
    FRUSTUM_CONE("Kesik Koni", "V = (π·h/12) · (D² + D·d + d²)"),
    SPHERE("Küre", "V = (1/6) · π · D³ | Yüzey = π · D²")
}

data class WeightedValueEntry(
    val value: Double,
    val weight: Double = 1.0
)

data class LinearInterpolationResult(
    val x1: Double,
    val y1: Double,
    val x2: Double,
    val y2: Double,
    val xTarget: Double,
    val yResult: Double,
    val ratioT: Double,
    val slope: Double,
    val isExtrapolation: Boolean,
    val formulaSteps: List<String>
)

data class TwoPointRatioResult(
    val x1: Double,
    val y1: Double,
    val x2: Double,
    val y2: Double,
    val deltaX: Double,
    val deltaY: Double,
    val ratioAtoB: Double?,
    val slope: Double?,
    val euclideanDistance: Double,
    val angleDegrees: Double,
    val formulaSteps: List<String>
)

data class PercentageChangeResult(
    val baseValue: Double,
    val newValue: Double,
    val difference: Double,
    val percentChange: Double,
    val directionLabelTr: String,
    val formulaSteps: List<String>
)

data class MeanAnalysisResult(
    val count: Int,
    val arithmeticMean: Double,
    val weightedMean: Double,
    val minValue: Double,
    val maxValue: Double,
    val rangeValue: Double,
    val sumValues: Double,
    val sumWeights: Double,
    val sampleStdDev: Double?,
    val formulaSteps: List<String>,
    val medianValue: Double = arithmeticMean,
    val sampleVariance: Double? = null,
    val populationStdDev: Double? = null,
    val coefficientOfVariationPercent: Double? = null
)

data class UnitWeightResult(
    val materialName: String,
    val densityKgPerM3: Double,
    val volumeCm3: Double,
    val volumeM3: Double,
    val massKg: Double,
    val massGrams: Double,
    val massTons: Double,
    val weightForceNewton: Double,
    val weightForceKiloNewton: Double,
    val linearMassKgPerM: Double?,
    val formulaSteps: List<String>
)

data class Geometric2DResult(
    val shape: Geometric2DShape,
    val areaMm2: Double,
    val areaCm2: Double,
    val areaM2: Double,
    val perimeterMm: Double?,
    val momentOfInertiaIxCm4: Double?,
    val formulaSteps: List<String>
)

data class Geometric3DResult(
    val shape: Geometric3DShape,
    val volumeMm3: Double,
    val volumeCm3: Double,
    val volumeLiters: Double,
    val volumeM3: Double,
    val surfaceAreaCm2: Double?,
    val estimatedMassKg: Double?,
    val formulaSteps: List<String>
)

data class ToleranceBandResult(
    val nominalMm: Double,
    val upperDevMm: Double,
    val lowerDevMm: Double,
    val maxLimitMm: Double,
    val minLimitMm: Double,
    val toleranceWidthMm: Double,
    val midPointMm: Double,
    val pairMaxClearanceOrGapMm: Double?,
    val pairMinClearanceOrGapMm: Double?,
    val formulaSteps: List<String>
)

data class SafetyFactorResult(
    val limitValue: Double,
    val workingValue: Double,
    val safetyFactor: Double,
    val marginPercent: Double,
    val utilizationPercent: Double,
    val assessmentTr: String,
    val formulaSteps: List<String>
)

sealed class CommonCalcOutcome<out T> {
    data class Success<T>(val data: T) : CommonCalcOutcome<T>()
    data class ValidationError(val messageTr: String) : CommonCalcOutcome<Nothing>()
}

/**
 * P8 Ortak Teknik Hesaplamalar Motoru.
 * Mevcut Isıl Genleşme (HeatCalculator) ve ISO 286 Tolerans (ToleranceCalculator) motorlarını
 * kopyalamadan tamamlayıcı matematiksel, geometrik ve mühendislik yardımcı hesaplamaları sağlar.
 */
object CommonEngineeringCalculators {

    private fun fmt(v: Double, decimals: Int = 4): String =
        String.format(Locale.US, "%.${decimals}f", v).trimEnd('0').trimEnd('.')

    fun calculateLinearInterpolation(
        x1: Double,
        y1: Double,
        x2: Double,
        y2: Double,
        xTarget: Double
    ): CommonCalcOutcome<LinearInterpolationResult> {
        if (!x1.isFinite() || !y1.isFinite() || !x2.isFinite() || !y2.isFinite() || !xTarget.isFinite()) {
            return CommonCalcOutcome.ValidationError("Tüm enterpolasyon girdileri sonlu sayısal değer olmalıdır.")
        }
        val dx = x2 - x1
        if (abs(dx) < 1e-12) {
            return CommonCalcOutcome.ValidationError("x1 ve x2 değerleri aynı olamaz (sıfıra bölme hatası).")
        }
        val t = (xTarget - x1) / dx
        val slope = (y2 - y1) / dx
        val yRes = y1 + t * (y2 - y1)
        val minX = minOf(x1, x2)
        val maxX = maxOf(x1, x2)
        val isExtrap = xTarget < minX || xTarget > maxX
        val steps = listOf(
            "1. Oran t = (x - x1) / (x2 - x1) = (${fmt(xTarget)} - ${fmt(x1)}) / (${fmt(x2)} - ${fmt(x1)}) = ${fmt(t, 6)}",
            "2. Eğim m = (y2 - y1) / (x2 - x1) = ${fmt(slope, 6)}",
            "3. y = y1 + t · (y2 - y1) = ${fmt(y1)} + ${fmt(t, 6)} · (${fmt(y2 - y1)}) = ${fmt(yRes)}",
            if (isExtrap) "Uyarı: x değeri [x1, x2] aralığı dışındadır (Doğrusal ekstrapolasyon uygulandı)."
            else "Doğrulama: x değeri [x1, x2] aralığı içindedir (İç enterpolasyon)."
        )
        return CommonCalcOutcome.Success(
            LinearInterpolationResult(
                x1 = x1,
                y1 = y1,
                x2 = x2,
                y2 = y2,
                xTarget = xTarget,
                yResult = yRes,
                ratioT = t,
                slope = slope,
                isExtrapolation = isExtrap,
                formulaSteps = steps
            )
        )
    }

    fun calculateTwoPointRatio(
        x1: Double,
        y1: Double,
        x2: Double,
        y2: Double
    ): CommonCalcOutcome<TwoPointRatioResult> {
        if (!x1.isFinite() || !y1.isFinite() || !x2.isFinite() || !y2.isFinite()) {
            return CommonCalcOutcome.ValidationError("Koordinat değerleri geçerli sayılar olmalıdır.")
        }
        val dx = x2 - x1
        val dy = y2 - y1
        val ratio = if (abs(y1) > 1e-12) x1 / y1 else null
        val slope = if (abs(dx) > 1e-12) dy / dx else null
        val dist = hypot(dx, dy)
        val angleDeg = Math.toDegrees(atan2(dy, dx))
        val steps = buildList {
            add("Δx = x2 - x1 = ${fmt(dx)} | Δy = y2 - y1 = ${fmt(dy)}")
            add("İki Nokta Mesafesi d = √(Δx² + Δy²) = ${fmt(dist)}")
            add(if (slope != null) "Doğru Eğimi m = Δy / Δx = ${fmt(slope, 6)}" else "Doğru Eğimi: Düşey doğru (tanımsız)")
            add("Açı θ = atan2(Δy, Δx) = ${fmt(angleDeg, 2)}°")
            if (ratio != null) add("Nokta 1 Oranı (x1 / y1) = ${fmt(ratio, 4)} : 1")
        }
        return CommonCalcOutcome.Success(
            TwoPointRatioResult(
                x1 = x1,
                y1 = y1,
                x2 = x2,
                y2 = y2,
                deltaX = dx,
                deltaY = dy,
                ratioAtoB = ratio,
                slope = slope,
                euclideanDistance = dist,
                angleDegrees = angleDeg,
                formulaSteps = steps
            )
        )
    }

    fun calculatePercentageChange(
        baseValue: Double,
        newValue: Double
    ): CommonCalcOutcome<PercentageChangeResult> {
        if (!baseValue.isFinite() || !newValue.isFinite()) {
            return CommonCalcOutcome.ValidationError("Başlangıç ve yeni değer geçerli sayılar olmalıdır.")
        }
        if (abs(baseValue) < 1e-12) {
            return CommonCalcOutcome.ValidationError("Başlangıç değeri 0 olamaz (yüzde hesabı tanımsız).")
        }
        val diff = newValue - baseValue
        val pct = (diff / abs(baseValue)) * 100.0
        val dir = when {
            diff > 1e-12 -> "Artış (+)"
            diff < -1e-12 -> "Azalış (-)"
            else -> "Değişim Yok"
        }
        val steps = listOf(
            "1. Mutlak Fark ΔV = V2 - V1 = ${fmt(newValue)} - ${fmt(baseValue)} = ${fmt(diff)}",
            "2. Yüzde Değişim %Δ = (ΔV / |V1|) × 100 = ${fmt(pct, 3)}%",
            "3. Durum: $dir"
        )
        return CommonCalcOutcome.Success(
            PercentageChangeResult(
                baseValue = baseValue,
                newValue = newValue,
                difference = diff,
                percentChange = pct,
                directionLabelTr = dir,
                formulaSteps = steps
            )
        )
    }

    fun calculatePercentageTarget(baseValue: Double, percentDelta: Double): Double? {
        if (!baseValue.isFinite() || !percentDelta.isFinite()) return null
        return baseValue * (1.0 + percentDelta / 100.0)
    }

    fun calculateMeans(entries: List<WeightedValueEntry>): CommonCalcOutcome<MeanAnalysisResult> {
        if (entries.isEmpty()) {
            return CommonCalcOutcome.ValidationError("En az 1 geçerli sayısal veri girilmelidir.")
        }
        if (entries.any { !it.value.isFinite() || !it.weight.isFinite() || it.weight < 0.0 }) {
            return CommonCalcOutcome.ValidationError("Tüm değerler sonlu olmalı ve ağırlıklar negatif olmamalıdır.")
        }
        val n = entries.size
        val sumV = entries.sumOf { it.value }
        val sumW = entries.sumOf { it.weight }
        if (sumW <= 0.0) {
            return CommonCalcOutcome.ValidationError("Ağırlık toplamı 0'dan büyük olmalıdır.")
        }
        val arithMean = sumV / n
        val weightedMean = entries.sumOf { it.value * it.weight } / sumW
        val minVal = entries.minOf { it.value }
        val maxVal = entries.maxOf { it.value }
        val sortedVals = entries.map { it.value }.sorted()
        val medianVal = if (n % 2 == 1) {
            sortedVals[n / 2]
        } else {
            (sortedVals[n / 2 - 1] + sortedVals[n / 2]) / 2.0
        }
        val sqDiffSum = entries.sumOf { (it.value - arithMean).pow(2) }
        val popStdDev = sqrt(sqDiffSum / n)
        val sampleVar = if (n > 1) sqDiffSum / (n - 1) else null
        val stdDev = sampleVar?.let { sqrt(it) }
        val cvPercent = if (stdDev != null && abs(arithMean) > 1e-12) {
            (stdDev / abs(arithMean)) * 100.0
        } else {
            null
        }
        val steps = buildList {
            add("1. Veri Adedi n = $n | Toplam = ${fmt(sumV)}")
            add("2. Aritmetik Ortalama x̄ = Σx / n = ${fmt(arithMean, 4)} | Medyan = ${fmt(medianVal, 4)}")
            add("3. Ağırlıklı Ortalama x̄w = Σ(w·x) / Σw = ${fmt(entries.sumOf { it.value * it.weight })} / ${fmt(sumW)} = ${fmt(weightedMean, 4)}")
            add("4. Min = ${fmt(minVal)}, Maks = ${fmt(maxVal)}, Aralık (Range) = ${fmt(maxVal - minVal)}")
            add("5. Popülasyon Std. Sapma σ = ${fmt(popStdDev, 4)}")
            if (stdDev != null && sampleVar != null) {
                add("6. Örneklem Varyansı s² = ${fmt(sampleVar, 4)} | Standart Sapma s = ${fmt(stdDev, 4)}")
            }
            if (cvPercent != null) {
                add("7. Varyasyon Katsayısı CV = (s / |x̄|) × 100 = %${fmt(cvPercent, 2)}")
            }
        }
        return CommonCalcOutcome.Success(
            MeanAnalysisResult(
                count = n,
                arithmeticMean = arithMean,
                weightedMean = weightedMean,
                minValue = minVal,
                maxValue = maxVal,
                rangeValue = maxVal - minVal,
                sumValues = sumV,
                sumWeights = sumW,
                sampleStdDev = stdDev,
                formulaSteps = steps,
                medianValue = medianVal,
                sampleVariance = sampleVar,
                populationStdDev = popStdDev,
                coefficientOfVariationPercent = cvPercent
            )
        )
    }

    fun calculateUnitWeight(
        volumeCm3: Double,
        densityKgPerM3: Double,
        materialName: String = "Özel Malzeme",
        crossSectionAreaMm2: Double? = null
    ): CommonCalcOutcome<UnitWeightResult> {
        if (!volumeCm3.isFinite() || volumeCm3 <= 0.0) {
            return CommonCalcOutcome.ValidationError("Hacim (cm³) pozitif bir sayı olmalıdır.")
        }
        if (!densityKgPerM3.isFinite() || densityKgPerM3 <= 0.0) {
            return CommonCalcOutcome.ValidationError("Yoğunluk (kg/m³) pozitif bir sayı olmalıdır.")
        }
        val volumeM3 = volumeCm3 * 1e-6
        val massKg = densityKgPerM3 * volumeM3
        val massG = massKg * 1000.0
        val massTon = massKg / 1000.0
        val forceN = massKg * 9.80665
        val forceKn = forceN / 1000.0
        val linearMass = crossSectionAreaMm2?.takeIf { it.isFinite() && it > 0.0 }?.let { areaMm2 ->
            densityKgPerM3 * (areaMm2 * 1e-6)
        }
        val steps = buildList {
            add("1. Malzeme: $materialName | Yoğunluk ρ = ${fmt(densityKgPerM3, 1)} kg/m³")
            add("2. Hacim V = ${fmt(volumeCm3, 3)} cm³ = ${String.format(Locale.US, "%.6e", volumeM3)} m³")
            add("3. Kütle m = ρ · V = ${fmt(massKg, 4)} kg (${fmt(massG, 2)} g)")
            add("4. Ağırlık Kuvveti G = m · g = ${fmt(massKg, 4)} × 9.80665 = ${fmt(forceN, 2)} N (${fmt(forceKn, 4)} kN)")
            if (linearMass != null) {
                add("5. Birim Boy Kütlesi (A=${fmt(crossSectionAreaMm2!!, 1)} mm²): ${fmt(linearMass, 3)} kg/m")
            }
        }
        return CommonCalcOutcome.Success(
            UnitWeightResult(
                materialName = materialName,
                densityKgPerM3 = densityKgPerM3,
                volumeCm3 = volumeCm3,
                volumeM3 = volumeM3,
                massKg = massKg,
                massGrams = massG,
                massTons = massTon,
                weightForceNewton = forceN,
                weightForceKiloNewton = forceKn,
                linearMassKgPerM = linearMass,
                formulaSteps = steps
            )
        )
    }

    fun calculateGeometric2D(
        shape: Geometric2DShape,
        dimA: Double,
        dimB: Double = 0.0,
        dimC: Double = 0.0,
        sidesN: Int = 6
    ): CommonCalcOutcome<Geometric2DResult> {
        if (!dimA.isFinite() || dimA <= 0.0) {
            return CommonCalcOutcome.ValidationError("Ana ölçü pozitif olmalıdır.")
        }
        var areaMm2 = 0.0
        var perimMm: Double? = null
        var ixMm4: Double? = null
        val steps = mutableListOf<String>()

        when (shape) {
            Geometric2DShape.RECTANGLE -> {
                if (!dimB.isFinite() || dimB <= 0.0) return CommonCalcOutcome.ValidationError("Yükseklik h pozitif olmalıdır.")
                areaMm2 = dimA * dimB
                perimMm = 2.0 * (dimA + dimB)
                ixMm4 = (dimA * dimB.pow(3)) / 12.0
                steps += "Dikdörtgen: b = ${fmt(dimA)} mm, h = ${fmt(dimB)} mm"
                steps += "Alan A = b · h = ${fmt(areaMm2, 2)} mm² | Ix = b·h³/12"
            }
            Geometric2DShape.TRIANGLE -> {
                if (!dimB.isFinite() || dimB <= 0.0) return CommonCalcOutcome.ValidationError("Yükseklik h pozitif olmalıdır.")
                areaMm2 = 0.5 * dimA * dimB
                ixMm4 = (dimA * dimB.pow(3)) / 36.0
                steps += "Üçgen: Taban b = ${fmt(dimA)} mm, Yükseklik h = ${fmt(dimB)} mm"
                steps += "Alan A = (b · h) / 2 = ${fmt(areaMm2, 2)} mm² | Ix = b·h³/36"
            }
            Geometric2DShape.TRAPEZOID -> {
                if (!dimB.isFinite() || dimB <= 0.0 || !dimC.isFinite() || dimC <= 0.0) {
                    return CommonCalcOutcome.ValidationError("Alt taban, üst taban ve yükseklik pozitif olmalıdır.")
                }
                areaMm2 = ((dimA + dimB) / 2.0) * dimC
                steps += "Yamuk: a = ${fmt(dimA)} mm, b = ${fmt(dimB)} mm, h = ${fmt(dimC)} mm"
                steps += "Alan A = ((a + b) / 2) · h = ${fmt(areaMm2, 2)} mm²"
            }
            Geometric2DShape.CIRCLE -> {
                areaMm2 = (PI * dimA * dimA) / 4.0
                perimMm = PI * dimA
                ixMm4 = (PI * dimA.pow(4)) / 64.0
                steps += "Daire: Çap D = ${fmt(dimA)} mm"
                steps += "Alan A = π·D²/4 = ${fmt(areaMm2, 2)} mm² | Çevre = π·D = ${fmt(perimMm, 2)} mm"
            }
            Geometric2DShape.ANNULUS -> {
                if (!dimB.isFinite() || dimB < 0.0 || dimB >= dimA) {
                    return CommonCalcOutcome.ValidationError("İç çap d, 0 ≤ d < D olmalıdır.")
                }
                areaMm2 = (PI * (dimA * dimA - dimB * dimB)) / 4.0
                perimMm = PI * (dimA + dimB)
                ixMm4 = (PI * (dimA.pow(4) - dimB.pow(4))) / 64.0
                steps += "Halka Kesit: D = ${fmt(dimA)} mm, d = ${fmt(dimB)} mm"
                steps += "Alan A = π·(D² - d²)/4 = ${fmt(areaMm2, 2)} mm²"
            }
            Geometric2DShape.ELLIPSE -> {
                if (!dimB.isFinite() || dimB <= 0.0) return CommonCalcOutcome.ValidationError("İkinci yarı eksen b pozitif olmalıdır.")
                areaMm2 = PI * dimA * dimB
                // Ramanujan approximation for ellipse perimeter
                val hVal = ((dimA - dimB) / (dimA + dimB)).pow(2)
                perimMm = PI * (dimA + dimB) * (1.0 + (3.0 * hVal) / (10.0 + sqrt(4.0 - 3.0 * hVal)))
                ixMm4 = (PI * dimA * dimB.pow(3)) / 4.0
                steps += "Elips: Yarı eksenler a = ${fmt(dimA)} mm, b = ${fmt(dimB)} mm"
                steps += "Alan A = π·a·b = ${fmt(areaMm2, 2)} mm²"
            }
            Geometric2DShape.REGULAR_POLYGON -> {
                if (sidesN < 3) return CommonCalcOutcome.ValidationError("Kenar sayısı n ≥ 3 olmalıdır.")
                areaMm2 = (sidesN * dimA * dimA) / (4.0 * tan(PI / sidesN))
                perimMm = sidesN * dimA
                steps += "Düzgün $sidesN-gen: Kenar s = ${fmt(dimA)} mm"
                steps += "Alan A = (n·s²) / (4·tan(π/n)) = ${fmt(areaMm2, 2)} mm² | Çevre = ${fmt(perimMm, 2)} mm"
            }
        }

        return CommonCalcOutcome.Success(
            Geometric2DResult(
                shape = shape,
                areaMm2 = areaMm2,
                areaCm2 = areaMm2 / 100.0,
                areaM2 = areaMm2 / 1_000_000.0,
                perimeterMm = perimMm,
                momentOfInertiaIxCm4 = ixMm4?.div(10_000.0),
                formulaSteps = steps
            )
        )
    }

    fun calculateGeometric3D(
        shape: Geometric3DShape,
        dimA: Double,
        dimB: Double = 0.0,
        dimC: Double = 0.0,
        densityKgPerM3: Double? = null
    ): CommonCalcOutcome<Geometric3DResult> {
        if (!dimA.isFinite() || dimA <= 0.0) {
            return CommonCalcOutcome.ValidationError("Ana boyut pozitif olmalıdır.")
        }
        var volMm3 = 0.0
        var surfMm2: Double? = null
        val steps = mutableListOf<String>()

        when (shape) {
            Geometric3DShape.RECTANGULAR_PRISM -> {
                if (!dimB.isFinite() || dimB <= 0.0 || !dimC.isFinite() || dimC <= 0.0) {
                    return CommonCalcOutcome.ValidationError("a, b ve h boyutlarının tümü pozitif olmalıdır.")
                }
                volMm3 = dimA * dimB * dimC
                surfMm2 = 2.0 * (dimA * dimB + dimB * dimC + dimA * dimC)
                steps += "Prizma: a=${fmt(dimA)} mm, b=${fmt(dimB)} mm, h=${fmt(dimC)} mm"
            }
            Geometric3DShape.CYLINDER -> {
                if (!dimB.isFinite() || dimB <= 0.0) return CommonCalcOutcome.ValidationError("Yükseklik h pozitif olmalıdır.")
                val r = dimA / 2.0
                volMm3 = PI * r * r * dimB
                surfMm2 = 2.0 * PI * r * (r + dimB)
                steps += "Silindir: D=${fmt(dimA)} mm, h=${fmt(dimB)} mm"
            }
            Geometric3DShape.HOLLOW_CYLINDER -> {
                if (!dimB.isFinite() || dimB < 0.0 || dimB >= dimA || !dimC.isFinite() || dimC <= 0.0) {
                    return CommonCalcOutcome.ValidationError("İç çap d < D ve boy L > 0 olmalıdır.")
                }
                volMm3 = (PI * (dimA * dimA - dimB * dimB) / 4.0) * dimC
                surfMm2 = PI * (dimA + dimB) * dimC + 2.0 * (PI * (dimA * dimA - dimB * dimB) / 4.0)
                steps += "Boru: D=${fmt(dimA)} mm, d=${fmt(dimB)} mm, L=${fmt(dimC)} mm"
            }
            Geometric3DShape.CONE -> {
                if (!dimB.isFinite() || dimB <= 0.0) return CommonCalcOutcome.ValidationError("Yükseklik h pozitif olmalıdır.")
                val r = dimA / 2.0
                val slant = hypot(r, dimB)
                volMm3 = (PI * r * r * dimB) / 3.0
                surfMm2 = PI * r * (r + slant)
                steps += "Koni: Taban Çapı D=${fmt(dimA)} mm, h=${fmt(dimB)} mm"
            }
            Geometric3DShape.FRUSTUM_CONE -> {
                if (!dimB.isFinite() || dimB <= 0.0 || !dimC.isFinite() || dimC <= 0.0) {
                    return CommonCalcOutcome.ValidationError("Büyük çap D, küçük çap d ve yükseklik h pozitif olmalıdır.")
                }
                volMm3 = (PI * dimC / 12.0) * (dimA * dimA + dimA * dimB + dimB * dimB)
                val slant = hypot((dimA - dimB) / 2.0, dimC)
                surfMm2 = (PI / 4.0) * (dimA * dimA + dimB * dimB) + PI * ((dimA + dimB) / 2.0) * slant
                steps += "Kesik Koni: D=${fmt(dimA)} mm, d=${fmt(dimB)} mm, h=${fmt(dimC)} mm"
            }
            Geometric3DShape.SPHERE -> {
                val r = dimA / 2.0
                volMm3 = (4.0 / 3.0) * PI * r.pow(3)
                surfMm2 = PI * dimA * dimA
                steps += "Küre: Çap D=${fmt(dimA)} mm"
            }
        }

        val volCm3 = volMm3 / 1000.0
        val volL = volMm3 / 1_000_000.0
        val volM3 = volMm3 / 1_000_000_000.0
        val massKg = densityKgPerM3?.takeIf { it.isFinite() && it > 0.0 }?.let { it * volM3 }

        steps += "Hacim V = ${fmt(volCm3, 3)} cm³ (${fmt(volL, 4)} L | ${String.format(Locale.US, "%.4e", volM3)} m³)"
        if (surfMm2 != null) steps += "Toplam Yüzey Alanı = ${fmt(surfMm2 / 100.0, 2)} cm²"
        if (massKg != null) steps += "Tahmini Kütle (ρ=${fmt(densityKgPerM3!!, 1)} kg/m³) = ${fmt(massKg, 4)} kg"

        return CommonCalcOutcome.Success(
            Geometric3DResult(
                shape = shape,
                volumeMm3 = volMm3,
                volumeCm3 = volCm3,
                volumeLiters = volL,
                volumeM3 = volM3,
                surfaceAreaCm2 = surfMm2?.div(100.0),
                estimatedMassKg = massKg,
                formulaSteps = steps
            )
        )
    }

    fun calculateToleranceBand(
        nominalMm: Double,
        upperDevMm: Double,
        lowerDevMm: Double,
        matingUpperDevMm: Double? = null,
        matingLowerDevMm: Double? = null
    ): CommonCalcOutcome<ToleranceBandResult> {
        if (!nominalMm.isFinite() || nominalMm <= 0.0 || !upperDevMm.isFinite() || !lowerDevMm.isFinite()) {
            return CommonCalcOutcome.ValidationError("Nominal ölçü pozitif, sapmalar sonlu sayı olmalıdır.")
        }
        if (upperDevMm < lowerDevMm) {
            return CommonCalcOutcome.ValidationError("Üst sapma alt sapmadan küçük olamaz.")
        }
        val maxLim = nominalMm + upperDevMm
        val minLim = nominalMm + lowerDevMm
        val tol = upperDevMm - lowerDevMm
        val mid = (maxLim + minLim) / 2.0

        var pairMaxGap: Double? = null
        var pairMinGap: Double? = null
        if (matingUpperDevMm != null && matingLowerDevMm != null) {
            if (!matingUpperDevMm.isFinite() || !matingLowerDevMm.isFinite() || matingUpperDevMm < matingLowerDevMm) {
                return CommonCalcOutcome.ValidationError("Karşı parça üst sapması alt sapmasından küçük olamaz.")
            }
            val matingMax = nominalMm + matingUpperDevMm
            val matingMin = nominalMm + matingLowerDevMm
            pairMaxGap = maxLim - matingMin
            pairMinGap = minLim - matingMax
        }

        val steps = buildList {
            add("1. Maksimum Ölçü = ${fmt(nominalMm, 4)} + (${fmt(upperDevMm, 4)}) = ${fmt(maxLim, 4)} mm")
            add("2. Minimum Ölçü = ${fmt(nominalMm, 4)} + (${fmt(lowerDevMm, 4)}) = ${fmt(minLim, 4)} mm")
            add("3. Tolerans Bandı T = Üst − Alt = ${fmt(tol, 4)} mm (${fmt(tol * 1000.0, 1)} µm)")
            add("4. Orta Ölçü = ${fmt(mid, 4)} mm")
            if (pairMaxGap != null && pairMinGap != null) {
                add("5. Eşleşen Parça Farkı: Maks Boşluk = ${fmt(pairMaxGap, 4)} mm | Min Boşluk/Sıkılık = ${fmt(pairMinGap, 4)} mm")
            }
        }
        return CommonCalcOutcome.Success(
            ToleranceBandResult(
                nominalMm = nominalMm,
                upperDevMm = upperDevMm,
                lowerDevMm = lowerDevMm,
                maxLimitMm = maxLim,
                minLimitMm = minLim,
                toleranceWidthMm = tol,
                midPointMm = mid,
                pairMaxClearanceOrGapMm = pairMaxGap,
                pairMinClearanceOrGapMm = pairMinGap,
                formulaSteps = steps
            )
        )
    }

    fun calculateSafetyFactor(
        limitValue: Double,
        workingValue: Double,
        unitSymbol: String = "MPa"
    ): CommonCalcOutcome<SafetyFactorResult> {
        if (!limitValue.isFinite() || limitValue <= 0.0) {
            return CommonCalcOutcome.ValidationError("Sınır dayanım / kritik yük değeri pozitif olmalıdır.")
        }
        if (!workingValue.isFinite() || workingValue <= 0.0) {
            return CommonCalcOutcome.ValidationError("Çalışma gerilmesi / uygulanan yük pozitif olmalıdır.")
        }
        val fos = limitValue / workingValue
        val marginPct = (fos - 1.0) * 100.0
        val utilizationPct = (workingValue / limitValue) * 100.0
        val assessment = when {
            fos < 1.0 -> "YETERSİZ / RİSKLİ (FOS < 1.0 – Sınır aşıldı)"
            fos < 1.5 -> "SINIRDA / HASSAS TASARIM (1.0 ≤ FOS < 1.5)"
            fos <= 2.5 -> "STANDART GÜVENLİ (1.5 ≤ FOS ≤ 2.5)"
            else -> "YÜKSEK EMNİYET (FOS > 2.5)"
        }
        val steps = listOf(
            "1. Emniyet Katsayısı S = Sınır / Çalışma = ${fmt(limitValue)} $unitSymbol / ${fmt(workingValue)} $unitSymbol = ${fmt(fos, 3)}",
            "2. Emniyet Payı = (S - 1) × 100 = %${fmt(marginPct, 1)}",
            "3. Kapasite Kullanım Oranı = %${fmt(utilizationPct, 1)}",
            "4. Mühendislik Değerlendirmesi: $assessment"
        )
        return CommonCalcOutcome.Success(
            SafetyFactorResult(
                limitValue = limitValue,
                workingValue = workingValue,
                safetyFactor = fos,
                marginPercent = marginPct,
                utilizationPercent = utilizationPct,
                assessmentTr = assessment,
                formulaSteps = steps
            )
        )
    }

    fun buildUnifiedReport(
        title: String,
        inputs: List<Pair<String, String>>,
        formulas: List<EngineeringFormulaInfo>,
        steps: List<String>,
        primaryLabel: String,
        primaryValue: String,
        primaryUnit: String,
        extraItems: List<EngineeringParameterValue> = emptyList(),
        standardIds: List<String> = listOf("ISO_80000"),
        notes: String = ""
    ): UnifiedEngineeringReport {
        val inputModel = EngineeringInputModel(
            moduleKey = "shared_technical_calcs",
            titleTr = title,
            discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
            parameters = inputs.mapIndexed { idx, (label, v) ->
                EngineeringParameterValue(key = "in_$idx", labelTr = label, displayValue = v)
            },
            userNotes = notes
        )
        val outputModel = EngineeringOutputModel(
            moduleKey = "shared_technical_calcs",
            titleTr = title,
            discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
            primaryLabel = primaryLabel,
            primaryValue = primaryValue,
            primaryUnit = primaryUnit,
            items = extraItems,
            formulasUsed = formulas,
            steps = steps,
            standardReferenceIds = standardIds,
            technicalNotes = notes,
            origin = EngineeringResultOrigin.ENGINE_VERIFIED
        )
        return UnifiedEngineeringReport.fromCalculationOutput(inputModel, outputModel)
    }
}
