package com.example.domain.calculations

import com.example.data.repository.BeltCatalogData
import com.example.data.repository.BeltCategory
import com.example.data.repository.BeltProfileSpec
import com.example.data.repository.DailyDutyHours
import com.example.data.repository.LoadShockLevel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

enum class BeltDriveLayout(val label: String) {
    OPEN("Açık Kayış Sistemi"),
    CROSSED("Çapraz Kayış Sistemi")
}

data class SpeedDiameterResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val driverDiameterMm: Double = 0.0,
    val drivenDiameterMm: Double = 0.0,
    val inputRpm: Double = 0.0,
    val slipPercent: Double = 0.0,
    val idealOutputRpm: Double = 0.0,
    val actualOutputRpm: Double = 0.0,
    val slipRpmDifference: Double = 0.0,
    val transmissionRatio: Double = 0.0,
    val driverSpeedMps: Double = 0.0,
    val drivenSpeedMps: Double = 0.0,
    val isSynchronousNoSlip: Boolean = false,
    val formulas: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
)

data class BeltLengthResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val layout: BeltDriveLayout = BeltDriveLayout.OPEN,
    val largeDiameterMm: Double = 0.0,
    val smallDiameterMm: Double = 0.0,
    val centerDistanceMm: Double = 0.0,
    val approxLengthMm: Double = 0.0,
    val exactGeometricLengthMm: Double = 0.0,
    val smallPulleyWrapAngleDeg: Double = 180.0,
    val largePulleyWrapAngleDeg: Double = 180.0,
    val standardCommercialLengthMm: Int? = null,
    val nearestSmallerStandardMm: Int? = null,
    val nearestLargerStandardMm: Int? = null,
    val adjustedCenterDistanceMm: Double? = null,
    val centerDistanceDeltaMm: Double? = null,
    val selectedProfileCode: String = "",
    val catalogReference: String = "",
    val formulas: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
)

data class PulleyPowerTorqueResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val motorPowerKw: Double = 0.0,
    val inputRpm: Double = 0.0,
    val outputRpm: Double = 0.0,
    val serviceFactorKa: Double = 1.0,
    val estimatedEfficiency: Double = 0.95,
    val transmissionRatio: Double = 1.0,
    val inputTorqueNm: Double = 0.0,
    val designPowerKw: Double = 0.0,
    val outputPowerKw: Double = 0.0,
    val idealOutputTorqueNm: Double = 0.0,
    val outputTorqueNm: Double = 0.0,
    val formulas: List<String> = emptyList(),
    val steps: List<String> = emptyList()
)

data class BeltSelectionCandidate(
    val profile: BeltProfileSpec,
    val isCatalogVerified: Boolean,
    val isRecommended: Boolean,
    val beltCountOrWidthText: String,
    val numericCountOrRibs: Int?,
    val recommendedWidthMm: Double?,
    val unitRatedPowerKw: Double?,
    val effectiveUnitPowerKw: Double?,
    val calculatedBeltSpeedMps: Double,
    val wrapAngleDeg: Double,
    val wrapFactorC1: Double,
    val lengthFactorCL: Double,
    val standardLengthMm: Int?,
    val adjustedCenterDistanceMm: Double?,
    val notes: List<String>
)

data class BeltSelectionResult(
    val isValidInput: Boolean,
    val isPreliminaryOnly: Boolean,
    val missingOrInvalidInputs: List<String> = emptyList(),
    val designPowerKw: Double = 0.0,
    val serviceFactorKa: Double = 1.0,
    val ratio: Double = 1.0,
    val drivenDiameterMm: Double = 0.0,
    val beltSpeedMps: Double = 0.0,
    val wrapAngleDeg: Double = 180.0,
    val bestCandidate: BeltSelectionCandidate? = null,
    val candidates: List<BeltSelectionCandidate> = emptyList(),
    val statusMessage: String = "",
    val formulas: List<String> = emptyList(),
    val steps: List<String> = emptyList()
)

data class TensionForceResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val profileCode: String = "",
    val categoryLabel: String = "",
    val transmittedPowerKw: Double = 0.0,
    val beltSpeedMps: Double = 0.0,
    val wrapAngleDeg: Double = 180.0,
    val peripheralForceN: Double = 0.0,
    val centrifugalForceN: Double = 0.0,
    val tightSideForceF1N: Double = 0.0,
    val slackSideForceF2N: Double = 0.0,
    val staticPretensionFvN: Double = 0.0,
    val shaftRadialLoadFrN: Double = 0.0,
    val effectiveFrictionMuPrime: Double = 0.0,
    val formulas: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val notes: List<String> = emptyList()
)

object PulleyBeltUnitConverter {
    fun kwToMetricHp(kw: Double): Double = kw * 1.3596216
    fun metricHpToKw(ps: Double): Double = ps / 1.3596216
    fun kwToMechanicalHp(kw: Double): Double = kw * 1.341022
    fun mechanicalHpToKw(hp: Double): Double = hp / 1.341022

    fun mmToInch(mm: Double): Double = mm / 25.4
    fun inchToMm(inch: Double): Double = inch * 25.4

    fun mpsToFpm(mps: Double): Double = mps * 196.850394
    fun fpmToMps(fpm: Double): Double = fpm / 196.850394

    fun newtonToLbf(n: Double): Double = n / 4.4482216
    fun lbfToNewton(lbf: Double): Double = lbf * 4.4482216

    fun nmToLbFt(nm: Double): Double = nm / 1.3558179
    fun lbFtToNm(lbFt: Double): Double = lbFt * 1.3558179
}

object PulleyBeltCalculator {

    /**
     * 3. Devir ve Kasnak Çapı Hesabı
     * n1 * D1 = n2 * D2 (+ opsiyonel kayış kayması s [%])
     */
    fun calculateSpeedAndDiameter(
        driverDiameterMm: Double?,
        drivenDiameterMm: Double?,
        inputRpm: Double?,
        slipPercent: Double = 0.0,
        isSynchronousBelt: Boolean = false
    ): SpeedDiameterResult {
        if (driverDiameterMm == null || driverDiameterMm <= 0.0) {
            return SpeedDiameterResult(isValid = false, errorMessage = "Sürücü kasnak çapı (D1) pozitif girilmelidir.")
        }
        if (drivenDiameterMm == null || drivenDiameterMm <= 0.0) {
            return SpeedDiameterResult(isValid = false, errorMessage = "Sürülen kasnak çapı (D2) pozitif girilmelidir.")
        }
        if (inputRpm == null || inputRpm <= 0.0) {
            return SpeedDiameterResult(isValid = false, errorMessage = "Giriş devri (n1) 0'dan büyük olmalıdır.")
        }
        if (slipPercent < 0.0 || slipPercent >= 30.0) {
            return SpeedDiameterResult(isValid = false, errorMessage = "Kayma oranı %0 ile %30 arasında olmalıdır.")
        }

        val effectiveSlip = if (isSynchronousBelt) 0.0 else slipPercent
        val ratio = drivenDiameterMm / driverDiameterMm
        val idealN2 = inputRpm * (driverDiameterMm / drivenDiameterMm)
        val actualN2 = idealN2 * (1.0 - effectiveSlip / 100.0)
        val slipDiff = idealN2 - actualN2

        val v1 = (PI * driverDiameterMm * inputRpm) / 60_000.0
        val v2 = (PI * drivenDiameterMm * actualN2) / 60_000.0

        val warnings = mutableListOf<String>()
        if (isSynchronousBelt && slipPercent > 0.0) {
            warnings.add("Triger/Senkron kayışta diş kavraması nedeniyle kayma fiziksel olarak %0 alınır.")
        }
        if (!isSynchronousBelt && effectiveSlip > 3.0) {
            warnings.add("Kayma oranı (%${fmt(effectiveSlip, 2)}) yüksek; gerginlik veya kayış adedi yetersiz kalabilir (normal çalışma %0.5–%2.0).")
        }
        if (v1 > 45.0) {
            warnings.add("Çevre hızı (${fmt(v1, 2)} m/s) standart dökme demir kasnak sınırını (35–40 m/s) aşıyor; dinamik balans veya çelik kasnak gerekir.")
        }

        val formulas = buildList {
            add("n1 × D1 = n2 × D2  ⇒  n2,ideal = n1 × (D1 / D2)")
            add("Aktarım Oranı: i = D2 / D1")
            add("Çevresel Hız: v = π × D × n / 60.000 [m/s]")
            if (effectiveSlip > 0.0) {
                add("Kaymalı Çıkış Devri: n2,gerçek = n2,ideal × (1 − s / 100)")
            }
        }

        val steps = buildList {
            add("1) Aktarım oranı: i = ${fmt(drivenDiameterMm, 2)} / ${fmt(driverDiameterMm, 2)} = ${fmt(ratio, 4)}")
            add("2) İdeal çıkış devri: n2,ideal = ${fmt(inputRpm, 1)} × (${fmt(driverDiameterMm, 2)} / ${fmt(drivenDiameterMm, 2)}) = ${fmt(idealN2, 2)} dev/dk")
            if (effectiveSlip > 0.0) {
                add("3) Kayma düzeltmesi (%${fmt(effectiveSlip, 2)}): n2,gerçek = ${fmt(idealN2, 2)} × (1 − ${fmt(effectiveSlip / 100.0, 4)}) = ${fmt(actualN2, 2)} dev/dk (Fark Δn = ${fmt(slipDiff, 2)} dev/dk)")
            } else {
                add("3) Kayma uygulanmadı (s = %0): n2 = ${fmt(actualN2, 2)} dev/dk")
            }
            add("4) Çevre hızları: v1 = ${fmt(v1, 2)} m/s • v2 = ${fmt(v2, 2)} m/s")
        }

        return SpeedDiameterResult(
            isValid = true,
            driverDiameterMm = driverDiameterMm,
            drivenDiameterMm = drivenDiameterMm,
            inputRpm = inputRpm,
            slipPercent = effectiveSlip,
            idealOutputRpm = idealN2,
            actualOutputRpm = actualN2,
            slipRpmDifference = slipDiff,
            transmissionRatio = ratio,
            driverSpeedMps = v1,
            drivenSpeedMps = v2,
            isSynchronousNoSlip = isSynchronousBelt,
            formulas = formulas,
            steps = steps,
            warnings = warnings
        )
    }

    /**
     * Helper to solve driven pulley diameter D2 given D1, n1, and desired output speed n2.
     */
    fun solveDrivenDiameterMm(
        driverDiameterMm: Double,
        inputRpm: Double,
        targetOutputRpm: Double,
        slipPercent: Double = 0.0
    ): Double? {
        if (driverDiameterMm <= 0.0 || inputRpm <= 0.0 || targetOutputRpm <= 0.0 || slipPercent >= 30.0) return null
        val slipFactor = (1.0 - slipPercent.coerceAtLeast(0.0) / 100.0)
        return driverDiameterMm * (inputRpm * slipFactor / targetOutputRpm)
    }

    /**
     * 4. Kayış Uzunluğu Hesabı (Açık ve Çapraz Kayış)
     */
    fun calculateBeltLength(
        largeDiameterMm: Double?,
        smallDiameterMm: Double?,
        centerDistanceMm: Double?,
        layout: BeltDriveLayout,
        profile: BeltProfileSpec? = null
    ): BeltLengthResult {
        if (largeDiameterMm == null || largeDiameterMm <= 0.0) {
            return BeltLengthResult(isValid = false, errorMessage = "Büyük kasnak çapı (D) pozitif olmalıdır.")
        }
        if (smallDiameterMm == null || smallDiameterMm <= 0.0) {
            return BeltLengthResult(isValid = false, errorMessage = "Küçük kasnak çapı (d) pozitif olmalıdır.")
        }
        if (centerDistanceMm == null || centerDistanceMm <= 0.0) {
            return BeltLengthResult(isValid = false, errorMessage = "Mil merkezleri arası mesafe (C) pozitif olmalıdır.")
        }

        val bigD = max(largeDiameterMm, smallDiameterMm)
        val smallD = min(largeDiameterMm, smallDiameterMm)
        val minPhysicalC = (bigD + smallD) / 2.0 + 2.0
        if (centerDistanceMm <= (bigD + smallD) / 2.0) {
            return BeltLengthResult(
                isValid = false,
                errorMessage = "Kasnaklar çarpışıyor! Merkez mesafesi C > (D+d)/2 (${fmt((bigD + smallD) / 2.0, 1)} mm) olmalıdır."
            )
        }

        val warnings = mutableListOf<String>()
        if (largeDiameterMm < smallDiameterMm) {
            warnings.add("Girilen değerlerde D < d olduğu için büyük/küçük çap otomatik düzenlendi (D = ${fmt(bigD, 1)}, d = ${fmt(smallD, 1)} mm).")
        }

        val approxLen: Double
        val exactLen: Double
        val wrapSmallDeg: Double
        val wrapLargeDeg: Double
        val formulas = mutableListOf<String>()
        val steps = mutableListOf<String>()

        if (layout == BeltDriveLayout.OPEN) {
            approxLen = 2.0 * centerDistanceMm +
                (PI * (bigD + smallD)) / 2.0 +
                ((bigD - smallD) * (bigD - smallD)) / (4.0 * centerDistanceMm)

            val sinAlpha = ((bigD - smallD) / (2.0 * centerDistanceMm)).coerceIn(-0.999, 0.999)
            val alpha = asin(sinAlpha)
            val thetaSmall = PI - 2.0 * alpha
            val thetaLarge = PI + 2.0 * alpha
            exactLen = 2.0 * centerDistanceMm * cos(alpha) + (bigD * thetaLarge + smallD * thetaSmall) / 2.0
            wrapSmallDeg = Math.toDegrees(thetaSmall)
            wrapLargeDeg = Math.toDegrees(thetaLarge)

            formulas.add("Açık Kayış Yaklaşık: L = 2C + π(D+d)/2 + (D−d)²/(4C)")
            formulas.add("Açık Kayış Tam Geometrik: α = arcsin((D−d)/(2C)), L = 2C·cosα + (D·(π+2α) + d·(π−2α))/2")
            formulas.add("Küçük Kasnak Sarma Açısı: θ₁ = 180° − 2α")

            steps.add("1) Açık kayış yaklaşık formülü: L_yaklaşık = 2(${fmt(centerDistanceMm, 1)}) + π(${fmt(bigD, 1)}+${fmt(smallD, 1)})/2 + (${fmt(bigD - smallD, 1)})²/(4·${fmt(centerDistanceMm, 1)}) = ${fmt(approxLen, 2)} mm")
            steps.add("2) Tam geometrik kontrol: α = ${fmt(Math.toDegrees(alpha), 2)}°, L_tam = ${fmt(exactLen, 2)} mm, θ₁ = ${fmt(wrapSmallDeg, 1)}°")
        } else {
            // Crossed belt geometry: sin(alpha) = (D + d) / (2C)
            val sinAlpha = ((bigD + smallD) / (2.0 * centerDistanceMm)).coerceIn(-0.999, 0.999)
            val alpha = asin(sinAlpha)
            val theta = PI + 2.0 * alpha
            exactLen = 2.0 * centerDistanceMm * cos(alpha) + ((bigD + smallD) * theta) / 2.0
            approxLen = 2.0 * centerDistanceMm +
                (PI * (bigD + smallD)) / 2.0 +
                ((bigD + smallD) * (bigD + smallD)) / (4.0 * centerDistanceMm)
            wrapSmallDeg = Math.toDegrees(theta)
            wrapLargeDeg = Math.toDegrees(theta)

            formulas.add("Çapraz Kayış Tam Geometrik: α = arcsin((D+d)/(2C))")
            formulas.add("Çapraz Kayış Uzunluğu: L = 2C·cosα + (D+d)·(π + 2α)/2")
            formulas.add("Sarma Açıları: θ₁ = θ₂ = 180° + 2α")

            steps.add("1) Çapraz açı: α = arcsin((${fmt(bigD, 1)}+${fmt(smallD, 1)})/(2·${fmt(centerDistanceMm, 1)})) = ${fmt(Math.toDegrees(alpha), 2)}°")
            steps.add("2) Çapraz kayış geometrik uzunluğu: L_tam = ${fmt(exactLen, 2)} mm (Yaklaşık parabolik: ${fmt(approxLen, 2)} mm)")
            steps.add("3) Sarma açısı (her iki kasnak): θ₁ = θ₂ = ${fmt(wrapSmallDeg, 1)}°")

            if (profile != null && (profile.category == BeltCategory.SYNCHRONOUS || profile.category == BeltCategory.CLASSICAL_V || profile.category == BeltCategory.NARROW_V)) {
                warnings.add("Mühendislik Uyarısı: ${profile.category.shortLabel} profiller çapraz kayış olarak kısa merkez mesafede sürtünme ve burulma nedeniyle önerilmez; çapraz tahrik tipik olarak Düz Kayışlarda (ISO 22) uygulanır.")
            }
        }

        if (wrapSmallDeg < 120.0) {
            warnings.add("Küçük kasnak sarma açısı (${fmt(wrapSmallDeg, 1)}°) 120° altındadır; merkez mesafesini artırmanız önerilir.")
        }

        val activeProfile = profile ?: BeltCatalogData.profiles.first { it.code == "SPA" }
        val stdList = activeProfile.standardLengthsMm.sorted()
        val smallerStd = stdList.lastOrNull { it <= exactLen }
        val largerStd = stdList.firstOrNull { it >= exactLen }
        val nearestStd = stdList.minByOrNull { abs(it - exactLen) }

        val adjustedC = nearestStd?.let { stdL ->
            solveCenterDistanceForLength(
                largeDiameterMm = bigD,
                smallDiameterMm = smallD,
                beltLengthMm = stdL.toDouble(),
                layout = layout,
                minPhysicalC = minPhysicalC
            )
        }
        val deltaC = adjustedC?.let { it - centerDistanceMm }

        if (nearestStd != null && adjustedC != null) {
            steps.add("4) Katalog (${activeProfile.code} — ${activeProfile.standardRef}) en yakın standart uzunluk: L_std = $nearestStd mm")
            steps.add("5) Standart uzunluğa göre güncellenen merkez mesafesi: C_yeni = ${fmt(adjustedC, 2)} mm (ΔC = ${if ((deltaC ?: 0.0) >= 0) "+" else ""}${fmt(deltaC ?: 0.0, 2)} mm)")
        }

        return BeltLengthResult(
            isValid = true,
            layout = layout,
            largeDiameterMm = bigD,
            smallDiameterMm = smallD,
            centerDistanceMm = centerDistanceMm,
            approxLengthMm = approxLen,
            exactGeometricLengthMm = exactLen,
            smallPulleyWrapAngleDeg = wrapSmallDeg,
            largePulleyWrapAngleDeg = wrapLargeDeg,
            standardCommercialLengthMm = nearestStd,
            nearestSmallerStandardMm = smallerStd,
            nearestLargerStandardMm = largerStd,
            adjustedCenterDistanceMm = adjustedC,
            centerDistanceDeltaMm = deltaC,
            selectedProfileCode = activeProfile.code,
            catalogReference = "${activeProfile.manufacturer} • ${activeProfile.catalogDocument} (${activeProfile.updateDate})",
            formulas = formulas,
            steps = steps,
            warnings = warnings
        )
    }

    /**
     * Solves exact center distance C for a target standard commercial belt length using bisection
     * on the exact geometric length function (accurate for both Open and Crossed layouts).
     */
    fun solveCenterDistanceForLength(
        largeDiameterMm: Double,
        smallDiameterMm: Double,
        beltLengthMm: Double,
        layout: BeltDriveLayout,
        minPhysicalC: Double = (largeDiameterMm + smallDiameterMm) / 2.0 + 1.0
    ): Double? {
        fun exactLenAtC(c: Double): Double {
            return if (layout == BeltDriveLayout.OPEN) {
                val sinA = ((largeDiameterMm - smallDiameterMm) / (2.0 * c)).coerceIn(-0.999, 0.999)
                val a = asin(sinA)
                2.0 * c * cos(a) + (largeDiameterMm * (PI + 2.0 * a) + smallDiameterMm * (PI - 2.0 * a)) / 2.0
            } else {
                val sinA = ((largeDiameterMm + smallDiameterMm) / (2.0 * c)).coerceIn(-0.999, 0.999)
                val a = asin(sinA)
                2.0 * c * cos(a) + ((largeDiameterMm + smallDiameterMm) * (PI + 2.0 * a)) / 2.0
            }
        }

        if (exactLenAtC(minPhysicalC) > beltLengthMm) return null
        var low = minPhysicalC
        var high = max(beltLengthMm, minPhysicalC + 10.0)
        repeat(50) {
            val mid = (low + high) / 2.0
            if (exactLenAtC(mid) < beltLengthMm) low = mid else high = mid
        }
        return (low + high) / 2.0
    }

    /**
     * 6. Güç ve Tork Hesabı
     * T = 9550 * P / n
     * Servis faktörü K_A ve aktarım verimi η ayrı parametreler olarak hesaplanır.
     */
    fun calculatePowerAndTorque(
        motorPowerKw: Double?,
        inputRpm: Double?,
        outputRpm: Double?,
        serviceFactorKa: Double?,
        efficiency: Double
    ): PulleyPowerTorqueResult {
        if (motorPowerKw == null || motorPowerKw <= 0.0) {
            return PulleyPowerTorqueResult(isValid = false, errorMessage = "Motor gücü (P) 0'dan büyük girilmelidir.")
        }
        if (inputRpm == null || inputRpm <= 0.0) {
            return PulleyPowerTorqueResult(isValid = false, errorMessage = "Motor devri (n1) 0'dan büyük girilmelidir.")
        }
        if (outputRpm == null || outputRpm <= 0.0) {
            return PulleyPowerTorqueResult(isValid = false, errorMessage = "Çıkış devri (n2) 0'dan büyük girilmelidir.")
        }
        if (serviceFactorKa == null || serviceFactorKa < 0.8 || serviceFactorKa > 3.0) {
            return PulleyPowerTorqueResult(isValid = false, errorMessage = "Servis faktörü (K_A) 0.80 ile 3.00 arasında olmalıdır.")
        }
        if (efficiency <= 0.5 || efficiency > 1.0) {
            return PulleyPowerTorqueResult(isValid = false, errorMessage = "Tahmini verim (η) %50 ile %100 arasında olmalıdır.")
        }

        val ratio = inputRpm / outputRpm
        val inputTorque = 9550.0 * motorPowerKw / inputRpm
        val designPower = motorPowerKw * serviceFactorKa
        val outputPower = motorPowerKw * efficiency
        val idealOutTorque = 9550.0 * motorPowerKw / outputRpm
        val outputTorque = 9550.0 * outputPower / outputRpm

        val formulas = listOf(
            "Giriş Torku: T1 = 9550 × P / n1 [Nm]",
            "Tasarım Gücü: Pd = P × K_A [kW]",
            "Çıkış Gücü (Verimli): P2 = P × η [kW]",
            "Çıkış Torku: T2 = 9550 × (P × η) / n2 [Nm]"
        )

        val steps = listOf(
            "1) Aktarım oranı: i = ${fmt(inputRpm, 1)} / ${fmt(outputRpm, 1)} = ${fmt(ratio, 4)}",
            "2) Giriş torku: T1 = 9550 × ${fmt(motorPowerKw, 2)} / ${fmt(inputRpm, 1)} = ${fmt(inputTorque, 2)} Nm",
            "3) Tasarım gücü (K_A = ${fmt(serviceFactorKa, 2)}): Pd = ${fmt(motorPowerKw, 2)} × ${fmt(serviceFactorKa, 2)} = ${fmt(designPower, 2)} kW",
            "4) Çıkış gücü ve torku (η = %${fmt(efficiency * 100.0, 1)}): P2 = ${fmt(outputPower, 2)} kW • T2 = 9550 × ${fmt(outputPower, 2)} / ${fmt(outputRpm, 1)} = ${fmt(outputTorque, 2)} Nm (kayıpsız: ${fmt(idealOutTorque, 2)} Nm)"
        )

        return PulleyPowerTorqueResult(
            isValid = true,
            motorPowerKw = motorPowerKw,
            inputRpm = inputRpm,
            outputRpm = outputRpm,
            serviceFactorKa = serviceFactorKa,
            estimatedEfficiency = efficiency,
            transmissionRatio = ratio,
            inputTorqueNm = inputTorque,
            designPowerKw = designPower,
            outputPowerKw = outputPower,
            idealOutputTorqueNm = idealOutTorque,
            outputTorqueNm = outputTorque,
            formulas = formulas,
            steps = steps
        )
    }

    /**
     * 7. Kayış Seçim Asistanı
     * Doğrulanmış üretici kapasite tablolarını kullanır.
     * Eksik giriş veya katalog sınırı dışındaki değerlerde kesin model/adet önermez, ön hesaplama uyarısı verir.
     */
    fun selectBeltAndCount(
        motorPowerKw: Double?,
        inputRpm: Double?,
        outputRpm: Double?,
        smallPulleyDiaMm: Double?,
        centerDistanceMm: Double?,
        dailyHours: DailyDutyHours,
        loadShock: LoadShockLevel,
        preferredCategory: BeltCategory? = null
    ): BeltSelectionResult {
        val missing = mutableListOf<String>()
        if (motorPowerKw == null || motorPowerKw <= 0.0) missing.add("Motor gücü (kW)")
        if (inputRpm == null || inputRpm <= 0.0) missing.add("Motor devri (d/dk)")
        if (outputRpm == null || outputRpm <= 0.0) missing.add("Çıkış devri (d/dk)")
        if (smallPulleyDiaMm == null || smallPulleyDiaMm <= 0.0) missing.add("Küçük kasnak çapı d1 (mm)")
        if (centerDistanceMm == null || centerDistanceMm <= 0.0) missing.add("Mil merkez mesafesi C (mm)")

        val serviceFactor = BeltCatalogData.getServiceFactor(dailyHours, loadShock)

        if (missing.isNotEmpty()) {
            return BeltSelectionResult(
                isValidInput = false,
                isPreliminaryOnly = true,
                missingOrInvalidInputs = missing,
                serviceFactorKa = serviceFactor,
                statusMessage = "Kesin kayış seçimi ve adet hesabı için eksik verileri giriniz: ${missing.joinToString(", ")}.",
                formulas = listOf("Pd = P × K_A", "z = ⌈Pd / (Pr × C1 × CL)⌉")
            )
        }

        val pKw = motorPowerKw!!
        val n1 = inputRpm!!
        val n2 = outputRpm!!
        val d1 = smallPulleyDiaMm!!
        val cMm = centerDistanceMm!!

        val ratio = n1 / n2
        val bigRatio = if (ratio >= 1.0) ratio else 1.0 / ratio
        val d2 = d1 * ratio
        val largeD = max(d1, d2)
        val smallD = min(d1, d2)

        if (cMm <= (largeD + smallD) / 2.0 + 2.0) {
            return BeltSelectionResult(
                isValidInput = false,
                isPreliminaryOnly = true,
                missingOrInvalidInputs = listOf("Merkez mesafesi C (${fmt(cMm, 1)} mm) kasnak toplam yarıçapından küçük!"),
                serviceFactorKa = serviceFactor,
                statusMessage = "Geçersiz geometri: C > (D1+D2)/2 (${fmt((largeD + smallD) / 2.0 + 2.0, 1)} mm) olmalıdır."
            )
        }

        val designPower = pKw * serviceFactor
        val beltSpeed = (PI * smallD * min(n1, if (ratio < 1.0) n2 else n1)) / 60_000.0
        val smallRpm = if (d1 <= d2) n1 else n2
        val sinAlpha = ((largeD - smallD) / (2.0 * cMm)).coerceIn(-0.999, 0.999)
        val wrapAngleDeg = Math.toDegrees(PI - 2.0 * asin(sinAlpha))

        val pool = if (preferredCategory != null) {
            BeltCatalogData.getProfilesByCategory(preferredCategory)
        } else {
            BeltCatalogData.profiles
        }

        val candidates = pool.map { profile ->
            evaluateCandidateProfile(
                profile = profile,
                designPowerKw = designPower,
                smallDiaMm = smallD,
                largeDiaMm = largeD,
                smallRpm = smallRpm,
                centerDistanceMm = cMm,
                wrapAngleDeg = wrapAngleDeg,
                ratio = bigRatio
            )
        }.sortedWith(
            compareByDescending<BeltSelectionCandidate> { it.isRecommended }
                .thenByDescending { it.isCatalogVerified }
                .thenBy { it.numericCountOrRibs ?: Int.MAX_VALUE }
        )

        val recommended = candidates.firstOrNull { it.isRecommended }
        val isPreliminary = recommended == null

        val status = if (recommended != null) {
            "Doğrulanmış katalog verisiyle önerilen çözüm: ${recommended.profile.code} • ${recommended.beltCountOrWidthText} (L_std = ${recommended.standardLengthMm ?: "-"} mm)."
        } else {
            "ÖN HESAPLAMA: Girilen çap/hız/güç için seçilen kategoride doğrudan katalog sınırı içinde uygun eşleşme bulunamadı. Kasnak çapını veya kayış kategorisini kontrol ediniz."
        }

        val formulas = listOf(
            "Tasarım Gücü: Pd = P × K_A = ${fmt(pKw, 2)} × ${fmt(serviceFactor, 2)} = ${fmt(designPower, 2)} kW",
            "Gerekli Kayış / Yiv Sayısı: z = ⌈Pd / (Pr × C1 × CL)⌉",
            "Çevre Hızı: v = π × d_min × n_hızlı / 60.000 = ${fmt(beltSpeed, 2)} m/s"
        )

        val steps = buildList {
            add("1) Tasarım gücü: Pd = ${fmt(designPower, 2)} kW (K_A = ${fmt(serviceFactor, 2)})")
            add("2) Sürülen kasnak çapı: D2 = d1 × (n1/n2) = ${fmt(d2, 1)} mm • Küçük kasnak sarma açısı θ₁ = ${fmt(wrapAngleDeg, 1)}°")
            if (recommended != null) {
                add("3) En uygun profil: ${recommended.profile.code} (${recommended.profile.manufacturer}) → Pr = ${fmt(recommended.unitRatedPowerKw ?: 0.0, 2)} kW, düzeltilmiş Peff = ${fmt(recommended.effectiveUnitPowerKw ?: 0.0, 2)} kW")
                add("4) Önerilen adet/genişlik: ${recommended.beltCountOrWidthText}")
            } else {
                add("3) Uygun doğrudan katalog önerisi bulunamadı — sonuç ön hesaplama olarak işaretlendi.")
            }
        }

        return BeltSelectionResult(
            isValidInput = true,
            isPreliminaryOnly = isPreliminary,
            designPowerKw = designPower,
            serviceFactorKa = serviceFactor,
            ratio = ratio,
            drivenDiameterMm = d2,
            beltSpeedMps = beltSpeed,
            wrapAngleDeg = wrapAngleDeg,
            bestCandidate = recommended,
            candidates = candidates,
            statusMessage = status,
            formulas = formulas,
            steps = steps
        )
    }

    private fun evaluateCandidateProfile(
        profile: BeltProfileSpec,
        designPowerKw: Double,
        smallDiaMm: Double,
        largeDiaMm: Double,
        smallRpm: Double,
        centerDistanceMm: Double,
        wrapAngleDeg: Double,
        ratio: Double
    ): BeltSelectionCandidate {
        val notes = mutableListOf<String>()
        val speedMps = (PI * smallDiaMm * smallRpm) / 60_000.0
        val isSync = profile.category == BeltCategory.SYNCHRONOUS

        val lengthRes = calculateBeltLength(
            largeDiameterMm = largeDiaMm,
            smallDiameterMm = smallDiaMm,
            centerDistanceMm = centerDistanceMm,
            layout = BeltDriveLayout.OPEN,
            profile = profile
        )
        val stdLen = lengthRes.standardCommercialLengthMm
        val c1 = BeltCatalogData.getWrapAngleFactorC1(wrapAngleDeg, isSync)
        val cL = BeltCatalogData.getLengthCorrectionFactor(profile, (stdLen ?: lengthRes.exactGeometricLengthMm.toInt()).toDouble())

        var validGeometryAndTable = true
        if (smallDiaMm < profile.minPulleyDiaMm - 0.1) {
            validGeometryAndTable = false
            notes.add("Küçük çap (${fmt(smallDiaMm, 1)} mm) katalog alt sınırının altında (d_min = ${fmt(profile.minPulleyDiaMm, 1)} mm).")
        }
        if (speedMps > profile.maxSpeedMps) {
            validGeometryAndTable = false
            notes.add("Kayış hızı (${fmt(speedMps, 2)} m/s) profil sınırını (${fmt(profile.maxSpeedMps, 0)} m/s) aşıyor.")
        }

        val unitPower = BeltCatalogData.lookupVerifiedUnitPowerKw(profile, smallDiaMm, smallRpm)
        if (unitPower == null) {
            validGeometryAndTable = false
            notes.add("Girilen çap/devir çifti doğrulanmış katalog güç tablosu aralığı dışındadır.")
        }

        if (!validGeometryAndTable || unitPower == null) {
            return BeltSelectionCandidate(
                profile = profile,
                isCatalogVerified = false,
                isRecommended = false,
                beltCountOrWidthText = "Katalog Dışı (Ön Bilgi)",
                numericCountOrRibs = null,
                recommendedWidthMm = null,
                unitRatedPowerKw = null,
                effectiveUnitPowerKw = null,
                calculatedBeltSpeedMps = speedMps,
                wrapAngleDeg = wrapAngleDeg,
                wrapFactorC1 = c1,
                lengthFactorCL = cL,
                standardLengthMm = stdLen,
                adjustedCenterDistanceMm = lengthRes.adjustedCenterDistanceMm,
                notes = notes
            )
        }

        val ratioSmallBonus = if (!isSync && ratio > 1.25) 1.04 else 1.0
        val effUnitPower = unitPower * c1 * cL * ratioSmallBonus

        var recommended = true
        val countOrWidthText: String
        var countNum: Int? = null
        var recWidthMm: Double? = null

        when (profile.category) {
            BeltCategory.CLASSICAL_V, BeltCategory.NARROW_V -> {
                val z = ceil(designPowerKw / effUnitPower).toInt().coerceAtLeast(1)
                countNum = z
                countOrWidthText = "$z Adet ${profile.code} Kayış"
                if (z > 10) {
                    recommended = false
                    notes.add("$z adet kayış aşırı çoklu kanallıdır; daha büyük kesit profili tercih edilmelidir.")
                }
            }
            BeltCategory.POLY_V -> {
                val ribs = ceil(designPowerKw / effUnitPower).toInt().coerceAtLeast(2)
                // Standard Poly-V rib counts: 4, 6, 8, 10, 12, 16, 20, 24
                val stdRibs = listOf(4, 6, 8, 10, 12, 16, 20, 24, 30, 36).firstOrNull { it >= ribs } ?: ribs
                countNum = stdRibs
                recWidthMm = stdRibs * (profile.groovePitchMm ?: profile.topWidthMm)
                countOrWidthText = "$stdRibs Yiv (${stdRibs}${profile.code} • ${fmt(recWidthMm, 1)} mm)"
                if (stdRibs > 30) {
                    recommended = false
                    notes.add("Yiv sayısı 30'u aştığı için daha büyük Poly-V adımı seçilmelidir.")
                }
            }
            BeltCategory.SYNCHRONOUS -> {
                val baseWidth = profile.topWidthMm
                val reqWidth = baseWidth * (designPowerKw / effUnitPower)
                // Standard width steps relative to pitch family
                val stdWidths = when {
                    profile.code.contains("5M") -> listOf(9.0, 15.0, 25.0, 35.0, 50.0)
                    profile.code.contains("8M") -> listOf(20.0, 30.0, 50.0, 85.0)
                    profile.code.contains("14M") -> listOf(40.0, 55.0, 85.0, 115.0, 170.0)
                    profile.code.startsWith("L") -> listOf(12.7, 19.05, 25.4, 38.1, 50.8)
                    else -> listOf(25.4, 38.1, 50.8, 76.2)
                }
                val chosenW = stdWidths.firstOrNull { it >= reqWidth }
                if (chosenW == null) {
                    recommended = false
                    recWidthMm = reqWidth
                    countOrWidthText = "Gerekli ~${fmt(reqWidth, 1)} mm (Katalog max genişliğini aşıyor)"
                    notes.add("Bu adım için gerekli kayış genişliği standart max kataloğu aşıyor.")
                } else {
                    recWidthMm = chosenW
                    countNum = ceil(chosenW / 10.0).toInt()
                    countOrWidthText = "Genişlik ${fmt(chosenW, 1)} mm (${profile.code}-${chosenW.toInt()})"
                }
            }
            BeltCategory.FLAT -> {
                // Unit power table is per 10 mm width
                val reqWidth = (designPowerKw / effUnitPower) * 10.0
                val stdWidth = listOf(20.0, 25.0, 30.0, 40.0, 50.0, 60.0, 80.0, 100.0, 120.0, 150.0, 200.0, 250.0)
                    .firstOrNull { it >= reqWidth }
                if (stdWidth == null) {
                    recommended = false
                    recWidthMm = reqWidth
                    countOrWidthText = "~${fmt(reqWidth, 1)} mm (250 mm üstü — özel üretim)"
                    notes.add("250 mm standart katalog genişliği aşılıyor.")
                } else {
                    recWidthMm = stdWidth
                    countNum = (stdWidth / 10.0).toInt()
                    countOrWidthText = "Genişlik ${stdWidth.toInt()} mm (${profile.code})"
                }
            }
        }

        if (recommended) {
            notes.add("Katalog sınırı ve hız/çap kriterleri doğrulandı (${profile.manufacturer}).")
        }

        return BeltSelectionCandidate(
            profile = profile,
            isCatalogVerified = true,
            isRecommended = recommended,
            beltCountOrWidthText = countOrWidthText,
            numericCountOrRibs = countNum,
            recommendedWidthMm = recWidthMm,
            unitRatedPowerKw = unitPower,
            effectiveUnitPowerKw = effUnitPower,
            calculatedBeltSpeedMps = speedMps,
            wrapAngleDeg = wrapAngleDeg,
            wrapFactorC1 = c1,
            lengthFactorCL = cL,
            standardLengthMm = stdLen,
            adjustedCenterDistanceMm = lengthRes.adjustedCenterDistanceMm,
            notes = notes
        )
    }

    /**
     * 8. Gerginlik ve Kuvvet Hesabı
     * Kullanılan kayış tipi (V, Dar-V, Poly-V, Triger, Düz) ve üretici verilerine bağlı:
     * - Aktarılan çevresel kuvvet Fu = 1000 * P / v
     * - Santrifüj kuvveti Fc = m' * v^2
     * - Sıkı taraf F1, Gevşek taraf F2
     * - Ön gerilme kuvveti Fv = (F1 + F2 - 2*Fc) / 2
     * - Kasnak miline gelen radyal yük Fr = sqrt(F1^2 + F2^2 - 2*F1*F2*cos(theta1))
     */
    fun calculateTensionsAndForces(
        transmittedPowerKw: Double?,
        beltSpeedMps: Double?,
        wrapAngleDeg: Double?,
        beltCountOrRibs: Int,
        profile: BeltProfileSpec
    ): TensionForceResult {
        if (transmittedPowerKw == null || transmittedPowerKw <= 0.0) {
            return TensionForceResult(isValid = false, errorMessage = "Aktarılan güç (P) pozitif olmalıdır.")
        }
        if (beltSpeedMps == null || beltSpeedMps <= 0.0) {
            return TensionForceResult(isValid = false, errorMessage = "Kayış hızı (v) 0'dan büyük olmalıdır.")
        }
        if (wrapAngleDeg == null || wrapAngleDeg <= 30.0 || wrapAngleDeg > 240.0) {
            return TensionForceResult(isValid = false, errorMessage = "Sarma açısı (θ1) 30°–240° aralığında olmalıdır.")
        }

        val count = beltCountOrRibs.coerceAtLeast(1)
        val fu = (1000.0 * transmittedPowerKw) / beltSpeedMps

        val totalMassPerMeter = when (profile.category) {
            BeltCategory.CLASSICAL_V, BeltCategory.NARROW_V, BeltCategory.POLY_V -> profile.massPerMeterKg * count
            BeltCategory.FLAT -> profile.massPerMeterKg * (count.coerceAtLeast(1)) // here count = width/10mm chunks
            BeltCategory.SYNCHRONOUS -> profile.massPerMeterKg
        }
        val fc = totalMassPerMeter * beltSpeedMps * beltSpeedMps
        val thetaRad = Math.toRadians(wrapAngleDeg)

        val f1: Double
        val f2: Double
        val muPrime: Double
        val notes = mutableListOf<String>()

        if (profile.category == BeltCategory.SYNCHRONOUS) {
            // Synchronous belts transmit load by tooth shear; slack-side static pretension is typically 15%-20% of Fu
            muPrime = profile.frictionCoeffMu
            val f2Useful = 0.18 * fu
            f2 = f2Useful + fc
            f1 = fu + f2
            notes.add("Senkron/Triger kayışta tork diş kavramasıyla aktarıldığı için gevşek taraf gerginliği (~0.18·Fu + Fc) baz alınmıştır (Gates/Optibelt montaj kılavuzu).")
        } else {
            // Eytelwein wedge friction: mu' = mu / sin(beta / 2) for V & Poly-V; flat = mu
            muPrime = if (profile.grooveAngleDeg > 5.0) {
                profile.frictionCoeffMu / sin(Math.toRadians(profile.grooveAngleDeg / 2.0))
            } else {
                profile.frictionCoeffMu
            }
            val ePower = exp(muPrime * thetaRad).coerceAtLeast(1.05)
            f1 = fu * (ePower / (ePower - 1.0)) + fc
            f2 = fu * (1.0 / (ePower - 1.0)) + fc
            notes.add("Sürtünme esaslı Eytelwein bağıntısı uygulandı (μ' = ${fmt(muPrime, 3)}, katalog μ = ${fmt(profile.frictionCoeffMu, 2)}, oluk açısı = ${fmt(profile.grooveAngleDeg, 0)}°).")
        }

        val staticFv = ((f1 + f2) / 2.0 - fc).coerceAtLeast(0.0)
        // Resultant radial load on shaft: Fr = sqrt(F1^2 + F2^2 - 2*F1*F2*cos(theta))
        val radialFr = sqrt((f1 * f1 + f2 * f2 - 2.0 * f1 * f2 * cos(thetaRad)).coerceAtLeast(0.0))

        if (beltSpeedMps > profile.maxSpeedMps) {
            notes.add("Uyarı: Çevre hızı (${fmt(beltSpeedMps, 2)} m/s) profil sınırını (${fmt(profile.maxSpeedMps, 0)} m/s) aşıyor; santrifüj kuvveti yüksek.")
        }

        val formulas = buildList {
            add("Çevresel Kuvvet: Fu = 1000 × P / v [N]")
            add("Santrifüj Kuvveti: Fc = q_toplam × v² [N]")
            if (profile.category == BeltCategory.SYNCHRONOUS) {
                add("Senkron Kayış: F2 ≈ 0.18·Fu + Fc ,  F1 = Fu + F2")
            } else {
                add("Eytelwein: F1 = Fu·[e^(μ'θ) / (e^(μ'θ)−1)] + Fc ,  F2 = F1 − Fu")
            }
            add("Ön Gerilme Kuvveti (taraf başı): Fv = (F1 + F2 − 2Fc) / 2")
            add("Mil Radyal Yükü: Fr = √(F1² + F2² − 2·F1·F2·cos θ1)")
        }

        val steps = listOf(
            "1) Çevresel kuvvet: Fu = 1000 × ${fmt(transmittedPowerKw, 2)} / ${fmt(beltSpeedMps, 2)} = ${fmt(fu, 1)} N",
            "2) Santrifüj kuvveti (q_top = ${fmt(totalMassPerMeter, 3)} kg/m): Fc = ${fmt(fc, 1)} N",
            "3) Sıkı taraf kuvveti F1 = ${fmt(f1, 1)} N • Gevşek taraf kuvveti F2 = ${fmt(f2, 1)} N",
            "4) Statik ön gerilme (kol başı): Fv = ${fmt(staticFv, 1)} N (Toplam aks gerilmesi ≈ ${fmt(2.0 * staticFv, 1)} N)",
            "5) Kasnak miline gelen net radyal yük: Fr = ${fmt(radialFr, 1)} N (${fmt(radialFr / 1000.0, 2)} kN)"
        )

        return TensionForceResult(
            isValid = true,
            profileCode = profile.code,
            categoryLabel = profile.category.label,
            transmittedPowerKw = transmittedPowerKw,
            beltSpeedMps = beltSpeedMps,
            wrapAngleDeg = wrapAngleDeg,
            peripheralForceN = fu,
            centrifugalForceN = fc,
            tightSideForceF1N = f1,
            slackSideForceF2N = f2,
            staticPretensionFvN = staticFv,
            shaftRadialLoadFrN = radialFr,
            effectiveFrictionMuPrime = muPrime,
            formulas = formulas,
            steps = steps,
            notes = notes
        )
    }

    private fun fmt(value: Double, decimals: Int): String {
        return String.format("%.${decimals}f", value)
    }
}
