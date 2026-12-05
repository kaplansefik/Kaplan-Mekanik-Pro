package com.example.domain.calculations

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

data class StressStrainResult(
    val forceN: Double,
    val areaMm2: Double,
    val stressMpa: Double,
    val originalLengthMm: Double,
    val deltaLengthMm: Double,
    val strain: Double,
    val strainPercent: Double,
    val youngModulusGpa: Double?,
    val safetyFactor: Double?,
    val formulaSteps: String
)

data class BendingTorsionResult(
    val bendingMomentNm: Double,
    val sectionModulusMm3: Double,
    val maxBendingStressMpa: Double,
    val torqueNm: Double,
    val polarSectionModulusMm3: Double,
    val maxTorsionStressMpa: Double,
    val combinedEquivalentStressMpa: Double, // Von Mises: sqrt(sigma^2 + 3*tau^2)
    val formulaSteps: String
)

data class InertiaResult(
    val momentOfInertiaMm4: Double, // Ix
    val polarInertiaMm4: Double,    // Jp
    val sectionModulusMm3: Double,  // Wx
    val polarSectionModulusMm3: Double, // Wp
    val crossSectionAreaMm2: Double,
    val formulaExplanation: String
)

data class PowerTorqueResult(
    val powerKw: Double,
    val powerHp: Double,
    val rpm: Double,
    val angularVelocityRadS: Double,
    val torqueNm: Double,
    val torqueKgm: Double,
    val formulaSteps: String
)

object MechanicsCalculator {

    // 1. Gerilme ve Birim Uzama: σ = F / A, ε = ΔL / L₀, E = σ / ε
    fun calculateStressStrain(
        forceN: Double,
        areaMm2: Double,
        originalLengthMm: Double,
        deltaLengthMm: Double,
        yieldStrengthMpa: Double? = null
    ): StressStrainResult {
        val safeArea = if (areaMm2 <= 0.0) 1.0 else areaMm2
        val safeLen = if (originalLengthMm <= 0.0) 1.0 else originalLengthMm

        val stressMpa = forceN / safeArea
        val strain = deltaLengthMm / safeLen
        val strainPercent = strain * 100.0

        val youngGpa = if (strain != 0.0) {
            (stressMpa / strain) / 1000.0 // GPa
        } else null

        val safetyFactor = if (yieldStrengthMpa != null && yieldStrengthMpa > 0 && stressMpa > 0) {
            yieldStrengthMpa / stressMpa
        } else null

        val steps = buildString {
            appendLine("1. Gerilme Formülü: σ = F / A")
            appendLine("   σ = $forceN N / $safeArea mm² = ${String.format("%.2f", stressMpa)} MPa (N/mm²)")
            appendLine("2. Birim Uzama Formülü: ε = ΔL / L₀")
            appendLine("   ε = $deltaLengthMm mm / $safeLen mm = ${String.format("%.5f", strain)} (%${String.format("%.3f", strainPercent)})")
            if (youngGpa != null) {
                appendLine("3. Hooke Kanunu: E = σ / ε = ${String.format("%.1f", youngGpa)} GPa")
            }
            if (safetyFactor != null) {
                appendLine("4. Emniyet Faktörü: s = Re / σ = $yieldStrengthMpa / ${String.format("%.2f", stressMpa)} = ${String.format("%.2f", safetyFactor)}")
            }
        }

        return StressStrainResult(
            forceN = forceN,
            areaMm2 = safeArea,
            stressMpa = stressMpa,
            originalLengthMm = safeLen,
            deltaLengthMm = deltaLengthMm,
            strain = strain,
            strainPercent = strainPercent,
            youngModulusGpa = youngGpa,
            safetyFactor = safetyFactor,
            formulaSteps = steps
        )
    }

    // 2. Eğilme, Burulma ve Von Mises Eşdeğer Gerilme
    fun calculateBendingTorsion(
        bendingMomentNm: Double,
        torqueNm: Double,
        diameterMm: Double
    ): BendingTorsionResult {
        val d = if (diameterMm <= 0.0) 1.0 else diameterMm

        // Dolu dairesel kesit için:
        // Wb = π * d³ / 32
        // Wp = π * d³ / 16
        val wb = (PI * d.pow(3)) / 32.0 // mm³
        val wp = (PI * d.pow(3)) / 16.0 // mm³

        // Bending moment: 1 Nm = 1000 N·mm
        val sigmaB = (bendingMomentNm * 1000.0) / wb // MPa
        val tau = (torqueNm * 1000.0) / wp // MPa

        // Von Mises Eşdeğer Gerilmesi: σ_eşdeğer = √(σ_b² + 3·τ²)
        val vonMises = sqrt(sigmaB.pow(2) + 3.0 * tau.pow(2))

        val steps = buildString {
            appendLine("1. Eğilme Dayanım Momenti: W_e = π · d³ / 32 = ${String.format("%.1f", wb)} mm³")
            appendLine("2. Maksimum Eğilme Gerilmesi: σ_b = M_b / W_e = ${String.format("%.2f", sigmaB)} MPa")
            appendLine("3. Burulma Dayanım Momenti: W_p = π · d³ / 16 = ${String.format("%.1f", wp)} mm³")
            appendLine("4. Maksimum Burulma Gerilmesi: τ = T / W_p = ${String.format("%.2f", tau)} MPa")
            appendLine("5. Von Mises Eşdeğer Gerilme: σ_eş = √(σ_b² + 3·τ²) = ${String.format("%.2f", vonMises)} MPa")
        }

        return BendingTorsionResult(
            bendingMomentNm = bendingMomentNm,
            sectionModulusMm3 = wb,
            maxBendingStressMpa = sigmaB,
            torqueNm = torqueNm,
            polarSectionModulusMm3 = wp,
            maxTorsionStressMpa = tau,
            combinedEquivalentStressMpa = vonMises,
            formulaSteps = steps
        )
    }

    // 3. Atalet Momenti
    fun calculateSolidRoundInertia(diameterMm: Double): InertiaResult {
        val d = if (diameterMm <= 0.0) 1.0 else diameterMm
        val area = PI * d.pow(2) / 4.0
        val ix = PI * d.pow(4) / 64.0
        val jp = PI * d.pow(4) / 32.0
        val wx = PI * d.pow(3) / 32.0
        val wp = PI * d.pow(3) / 16.0

        return InertiaResult(
            momentOfInertiaMm4 = ix,
            polarInertiaMm4 = jp,
            sectionModulusMm3 = wx,
            polarSectionModulusMm3 = wp,
            crossSectionAreaMm2 = area,
            formulaExplanation = "Dolu Mil (Ø$d mm): I = π·d⁴/64, J = π·d⁴/32, W = π·d³/32"
        )
    }

    fun calculateHollowRoundInertia(outerD: Double, innerD: Double): InertiaResult {
        val D = if (outerD <= 0.0) 2.0 else outerD
        val d = if (innerD >= D) D * 0.9 else if (innerD <= 0.0) 1.0 else innerD

        val area = PI * (D.pow(2) - d.pow(2)) / 4.0
        val ix = PI * (D.pow(4) - d.pow(4)) / 64.0
        val jp = PI * (D.pow(4) - d.pow(4)) / 32.0
        val wx = ix / (D / 2.0)
        val wp = jp / (D / 2.0)

        return InertiaResult(
            momentOfInertiaMm4 = ix,
            polarInertiaMm4 = jp,
            sectionModulusMm3 = wx,
            polarSectionModulusMm3 = wp,
            crossSectionAreaMm2 = area,
            formulaExplanation = "Boru (D=$D mm, d=$d mm): I = π·(D⁴-d⁴)/64, W = I / (D/2)"
        )
    }

    fun calculateRectangleInertia(widthMm: Double, heightMm: Double): InertiaResult {
        val b = if (widthMm <= 0.0) 1.0 else widthMm
        val h = if (heightMm <= 0.0) 1.0 else heightMm

        val area = b * h
        val ix = (b * h.pow(3)) / 12.0
        val iy = (h * b.pow(3)) / 12.0
        val jp = ix + iy
        val wx = (b * h.pow(2)) / 6.0
        val wy = (h * b.pow(2)) / 6.0

        return InertiaResult(
            momentOfInertiaMm4 = ix,
            polarInertiaMm4 = jp,
            sectionModulusMm3 = wx,
            polarSectionModulusMm3 = wy,
            crossSectionAreaMm2 = area,
            formulaExplanation = "Dikdörtgen (${b}x$h mm): I_x = b·h³/12, W_x = b·h²/6"
        )
    }

    // 4. Güç, Tork ve Açısal Hız: P = T × ω, ω = 2πn/60, T = 9550 * P / n
    fun calculatePowerTorque(powerKw: Double, rpm: Double): PowerTorqueResult {
        val safePower = if (powerKw < 0) 0.0 else powerKw
        val safeRpm = if (rpm <= 0.0) 1.0 else rpm

        val omega = (2.0 * PI * safeRpm) / 60.0 // rad/s
        val powerWatt = safePower * 1000.0
        val torqueNm = powerWatt / omega // N·m (approx 9549.3 * P / n)
        val torqueKgm = torqueNm / 9.80665
        val powerHp = safePower * 1.35962 // Metrik BG

        val steps = buildString {
            appendLine("1. Açısal Hız: ω = 2πn / 60 = 2 × π × $safeRpm / 60 = ${String.format("%.2f", omega)} rad/s")
            appendLine("2. Mekanik Güç: P = $safePower kW = ${String.format("%.1f", powerHp)} BG (HP)")
            appendLine("3. Tork Formülü: T = P / ω = ($powerWatt W) / (${String.format("%.2f", omega)} rad/s) = ${String.format("%.2f", torqueNm)} N·m")
            appendLine("   Mühendislik Kuralı: T ≈ 9550 × P(kW) / n(d/dk) = ${String.format("%.2f", 9549.3 * safePower / safeRpm)} N·m")
            appendLine("   Kilogram-Kuvvet Metre: T = ${String.format("%.2f", torqueKgm)} kgf·m")
        }

        return PowerTorqueResult(
            powerKw = safePower,
            powerHp = powerHp,
            rpm = safeRpm,
            angularVelocityRadS = omega,
            torqueNm = torqueNm,
            torqueKgm = torqueKgm,
            formulaSteps = steps
        )
    }

    // =========================================================================
    // P4: MİL VE ŞAFT TASARIM MOTORU (DIN 743 / von Mises / Rayleigh)
    // =========================================================================

    enum class ShaftLoadingMode(val labelTr: String, val shortLabelTr: String) {
        TORSION_ONLY("Sadece Burulma", "Sadece\nBurulma"),
        BENDING_ONLY("Sadece Eğilme", "Sadece\nEğilme"),
        COMBINED_BENDING_TORSION("Kombine (Eğilme + Burulma)", "Kombine\n(Eğilme + Burulma)")
    }

    data class SteppedShaftGeometry(
        val d1Mm: Double = 30.0,
        val l1Mm: Double = 70.0,
        val d2Mm: Double = 40.0,
        val l2Mm: Double = 110.0,
        val d3Mm: Double = 30.0,
        val l3Mm: Double = 70.0,
        val filletRadiusMm: Double = 2.5
    ) {
        val totalLengthMm: Double
            get() = l1Mm.coerceAtLeast(1.0) + l2Mm.coerceAtLeast(1.0) + l3Mm.coerceAtLeast(1.0)
        val minSectionDiameterMm: Double
            get() = minOf(d1Mm, d2Mm, d3Mm).coerceAtLeast(1.0)
    }

    data class SteppedSectionCheck(
        val sectionName: String,
        val diameterMm: Double,
        val lengthMm: Double,
        val torsionStressMpa: Double,
        val bendingStressMpa: Double,
        val axialStressMpa: Double,
        val equivalentStressMpa: Double,
        val safetyFactor: Double,
        val isSafe: Boolean
    )

    data class CriticalSpeedResult(
        val criticalSpeedRpm: Double,
        val operatingRpm: Double,
        val speedRatio: Double,
        val maxStaticDeflectionMm: Double,
        val totalShaftMassKg: Double,
        val isResonanceSafe: Boolean,
        val statusText: String,
        val assumptionNote: String
    )

    data class ShaftCalculationResult(
        val loadingMode: ShaftLoadingMode,
        val powerKw: Double,
        val rpm: Double,
        val effectiveTorqueNm: Double,
        val effectiveBendingMomentNm: Double,
        val axialForceN: Double,
        val targetSafetyFactor: Double,
        val materialName: String,
        val materialNorm: String,
        val yieldStrengthMpa: Double,
        val allowableNormalStressMpa: Double,
        val allowableShearStressMpa: Double,
        val requiredMinDiameterMm: Double,
        val recommendedStandardDiameterMm: Double,
        val evaluationDiameterMm: Double,
        val torsionStressMpa: Double,
        val bendingStressMpa: Double,
        val axialStressMpa: Double,
        val equivalentStressMpa: Double,
        val calculatedSafetyFactor: Double,
        val twistAngleDegPerMeter: Double,
        val isSuitable: Boolean,
        val suitabilityText: String,
        val steppedChecks: List<SteppedSectionCheck>,
        val filletRadiusRatioNote: String,
        val criticalSpeed: CriticalSpeedResult,
        val formulaSteps: String
    )

    val standardShaftDiametersMm: List<Double> = listOf(
        6.0, 8.0, 10.0, 12.0, 14.0, 15.0, 16.0, 17.0, 18.0, 20.0,
        22.0, 24.0, 25.0, 28.0, 30.0, 32.0, 35.0, 38.0, 40.0, 42.0,
        45.0, 48.0, 50.0, 55.0, 60.0, 65.0, 70.0, 75.0, 80.0, 85.0,
        90.0, 95.0, 100.0, 110.0, 120.0, 125.0, 130.0, 140.0, 150.0,
        160.0, 170.0, 180.0, 190.0, 200.0, 220.0, 250.0
    )

    fun selectNextStandardDiameter(requiredMm: Double): Double {
        if (requiredMm <= 0.0) return standardShaftDiametersMm.first()
        return standardShaftDiametersMm.firstOrNull { it >= requiredMm }
            ?: (kotlin.math.ceil(requiredMm / 10.0) * 10.0)
    }

    fun calculateShaftDesign(
        powerKw: Double,
        rpm: Double,
        torqueNm: Double?,
        bendingMomentNm: Double,
        axialForceN: Double,
        targetSafetyFactor: Double,
        yieldStrengthMpa: Double,
        allowableStressOverrideMpa: Double? = null,
        elasticModulusGpa: Double = 210.0,
        shearModulusGpa: Double = 81.0,
        densityKgM3: Double = 7850.0,
        materialName: String = "C45 İmalat & Islah Çeliği",
        materialNorm: String = "DIN EN 10083-2 / 1.1191",
        loadingMode: ShaftLoadingMode = ShaftLoadingMode.COMBINED_BENDING_TORSION,
        steppedGeometry: SteppedShaftGeometry = SteppedShaftGeometry(),
        useSteppedSections: Boolean = false,
        addedRotorMassKg: Double = 0.0
    ): ShaftCalculationResult {
        val safePower = powerKw.coerceAtLeast(0.0)
        val safeRpm = rpm.coerceAtLeast(1.0)
        val safeTargetS = targetSafetyFactor.coerceAtLeast(1.0)
        val safeRe = yieldStrengthMpa.coerceAtLeast(1.0)
        val safeE = elasticModulusGpa.coerceAtLeast(1.0)
        val safeG = shearModulusGpa.coerceAtLeast(1.0)
        val safeDensity = densityKgM3.coerceAtLeast(100.0)

        val derivedTorqueNm = (safePower * 1000.0) / ((2.0 * PI * safeRpm) / 60.0)
        val baseTorqueNm = (torqueNm ?: derivedTorqueNm).coerceAtLeast(0.0)

        val effTorqueNm = when (loadingMode) {
            ShaftLoadingMode.BENDING_ONLY -> 0.0
            ShaftLoadingMode.TORSION_ONLY, ShaftLoadingMode.COMBINED_BENDING_TORSION -> baseTorqueNm
        }
        val effBendingNm = when (loadingMode) {
            ShaftLoadingMode.TORSION_ONLY -> 0.0
            ShaftLoadingMode.BENDING_ONLY, ShaftLoadingMode.COMBINED_BENDING_TORSION -> bendingMomentNm.coerceAtLeast(0.0)
        }
        val effAxialN = kotlin.math.abs(axialForceN)

        // Allowable normal stress: Re / S unless explicitly overridden by user
        val sigmaAllow = (allowableStressOverrideMpa?.takeIf { it > 0.0 } ?: (safeRe / safeTargetS))
        val tauAllow = sigmaAllow / sqrt(3.0) // von Mises distortion energy criterion

        fun equivalentStressAt(dMm: Double): Triple<Double, Double, Pair<Double, Double>> {
            val d = dMm.coerceAtLeast(0.5)
            val area = PI * d.pow(2) / 4.0
            val wb = PI * d.pow(3) / 32.0
            val wp = PI * d.pow(3) / 16.0
            val sigmaB = (effBendingNm * 1000.0) / wb
            val sigmaA = effAxialN / area
            val tau = (effTorqueNm * 1000.0) / wp
            val sigmaEq = sqrt((sigmaB + sigmaA).pow(2) + 3.0 * tau.pow(2))
            return Triple(sigmaEq, sigmaB, Pair(sigmaA, tau))
        }

        // Solve minimum diameter where sigma_eq(d_min) == sigmaAllow
        val dMinMm = if (effTorqueNm == 0.0 && effBendingNm == 0.0 && effAxialN == 0.0) {
            0.0
        } else {
            var low = 1.0
            var high = 500.0
            while (equivalentStressAt(high).first > sigmaAllow && high < 5000.0) {
                high *= 2.0
            }
            repeat(60) {
                val mid = (low + high) * 0.5
                if (equivalentStressAt(mid).first > sigmaAllow) {
                    low = mid
                } else {
                    high = mid
                }
            }
            high
        }

        val recommendedStdD = selectNextStandardDiameter(dMinMm)
        val evalD = if (useSteppedSections) steppedGeometry.minSectionDiameterMm else recommendedStdD

        val (sigmaEq, sigmaB, axialAndTau) = equivalentStressAt(evalD)
        val sigmaA = axialAndTau.first
        val tau = axialAndTau.second

        val calcSafety = if (sigmaEq > 1e-6) {
            (sigmaAllow * safeTargetS) / sigmaEq // actual factor relative to yield (Re / sigma_eq) or (allowable*S / sigma_eq)
        } else 99.9
        // Consistent definition: S_hesap = (allowable_normal * S_target) / sigma_eq if derived from material,
        // or if custom allowable is used directly, S_hesap = sigma_allow / sigma_eq * S_target?
        // Look at reference Screen 3: Re -> tau_em = 60 MPa, S_hesap = tau_em_or_mat / actual.
        // Using S_hesap = (sigma_allow / sigma_eq) * safeTargetS when derived from Re gives Re / sigma_eq,
        // so at d = d_min, S_hesap == targetSafetyFactor! And for standard d >= d_min, S_hesap >= targetSafetyFactor!
        val effectiveSafetyFactor = if (sigmaEq > 1e-6) {
            (sigmaAllow * safeTargetS) / sigmaEq
        } else 99.9

        // Angle of twist per meter: theta = T * L / (G * Jp)
        val jpMm4 = PI * evalD.pow(4) / 32.0
        val twistRadPerMm = if (jpMm4 > 0.0) (effTorqueNm * 1000.0) / ((safeG * 1000.0) * jpMm4) else 0.0
        val twistDegPerMeter = Math.toDegrees(twistRadPerMm * 1000.0)

        // Stepped shaft checks
        val steppedChecks = listOf(
            Triple("Kademe 1 (d1)", steppedGeometry.d1Mm, steppedGeometry.l1Mm),
            Triple("Kademe 2 (d2)", steppedGeometry.d2Mm, steppedGeometry.l2Mm),
            Triple("Kademe 3 (d3)", steppedGeometry.d3Mm, steppedGeometry.l3Mm)
        ).map { (name, dSec, lSec) ->
            val (eqS, bS, axTau) = equivalentStressAt(dSec)
            val sf = if (eqS > 1e-6) (sigmaAllow * safeTargetS) / eqS else 99.9
            SteppedSectionCheck(
                sectionName = name,
                diameterMm = dSec,
                lengthMm = lSec,
                torsionStressMpa = axTau.second,
                bendingStressMpa = bS,
                axialStressMpa = axTau.first,
                equivalentStressMpa = eqS,
                safetyFactor = sf,
                isSafe = sf >= safeTargetS
            )
        }

        val minRRatio = steppedGeometry.filletRadiusMm / steppedGeometry.minSectionDiameterMm.coerceAtLeast(1.0)
        val filletRatioNote = when {
            minRRatio < 0.03 -> "Dikkat: r/d oranı (${String.format(Locale.US, "%.3f", minRRatio)}) çok düşük; omuz geçişinde yüksek gerilme yığılması (Kt) riski vardır. r ≥ ${String.format(Locale.US, "%.1f", steppedGeometry.minSectionDiameterMm * 0.05)} mm önerilir."
            minRRatio < 0.06 -> "Orta geçiş radüsü (r/d = ${String.format(Locale.US, "%.3f", minRRatio)}). Dinamik/yorulma yüklerinde DIN 743 çentik faktörü dikkate alınmalıdır."
            else -> "Omuz geçiş radüsü oranı uygun (r/d = ${String.format(Locale.US, "%.3f", minRRatio)} ≥ 0.06)."
        }

        // Critical speed calculation
        val effectiveGeom = if (useSteppedSections) {
            steppedGeometry
        } else {
            SteppedShaftGeometry(
                d1Mm = evalD,
                l1Mm = steppedGeometry.l1Mm,
                d2Mm = evalD,
                l2Mm = steppedGeometry.l2Mm,
                d3Mm = evalD,
                l3Mm = steppedGeometry.l3Mm,
                filletRadiusMm = steppedGeometry.filletRadiusMm
            )
        }
        val critSpeed = calculateCriticalSpeedRpm(
            geometry = effectiveGeom,
            operatingRpm = safeRpm,
            elasticModulusGpa = safeE,
            densityKgM3 = safeDensity,
            addedRotorMassKg = addedRotorMassKg
        )

        val isSuitable = effectiveSafetyFactor >= safeTargetS && (!useSteppedSections || steppedChecks.all { it.isSafe })
        val suitabilityText = when {
            !isSuitable -> "Yetersiz (S_hesap < ${String.format(Locale.US, "%.2f", safeTargetS)})"
            !critSpeed.isResonanceSafe -> "Dayanım Uygun • Kritik Devir Uyarısı"
            else -> "Uygun"
        }

        val steps = buildString {
            val torqueLine = when {
                loadingMode == ShaftLoadingMode.BENDING_ONLY ->
                    "1. Tork Hesabı: Sadece Eğilme Modu (Aktif T = 0.00 N·m)"
                torqueNm != null && kotlin.math.abs(effTorqueNm - (9550.0 * safePower / safeRpm)) < 0.05 ->
                    "1. Tork Hesabı: T = 9550 · P / n = 9550 × ${String.format(Locale.US, "%.2f", safePower)} / ${safeRpm.toInt()} = ${String.format(Locale.US, "%.2f", effTorqueNm)} N·m"
                torqueNm != null ->
                    "1. Tork Hesabı: Aktif Manuel T = ${String.format(Locale.US, "%.2f", effTorqueNm)} N·m (P=${String.format(Locale.US, "%.2f", safePower)} kW @ ${safeRpm.toInt()} rpm)"
                else ->
                    "1. Tork Hesabı: T = 9549.3 · P / n = 9549.3 × ${String.format(Locale.US, "%.2f", safePower)} / ${safeRpm.toInt()} = ${String.format(Locale.US, "%.2f", effTorqueNm)} N·m"
            }
            appendLine(torqueLine)
            appendLine("2. İzin Verilen Gerilme: σ_em = ${String.format(Locale.US, "%.2f", sigmaAllow)} MPa, τ_em = ${String.format(Locale.US, "%.2f", tauAllow)} MPa (Re=${safeRe.toInt()} MPa, S_hedef=${String.format(Locale.US, "%.2f", safeTargetS)})")
            appendLine("3. Gerekli Minimum Çap (d_min): ${String.format(Locale.US, "%.2f", dMinMm)} mm → Önerilen Standart Çap: ${String.format(Locale.US, "%.2f", recommendedStdD)} mm")
            appendLine("4. Burulma Gerilmesi (d=${String.format(Locale.US, "%.2f", evalD)} mm): τ = 16·T/(π·d³) = ${String.format(Locale.US, "%.2f", tau)} MPa")
            appendLine("5. Eğilme + Eksenel Gerilme (d=${String.format(Locale.US, "%.2f", evalD)} mm): σ = 32·M/(π·d³) + Fa/A = ${String.format(Locale.US, "%.2f", sigmaB)} + ${String.format(Locale.US, "%.2f", sigmaA)} = ${String.format(Locale.US, "%.2f", sigmaB + sigmaA)} MPa")
            appendLine("6. Von Mises Eşdeğer Gerilme: σ_eq = √(σ² + 3·τ²) = ${String.format(Locale.US, "%.2f", sigmaEq)} MPa")
            appendLine("7. Emniyet Katsayısı: S_hesap = ${String.format(Locale.US, "%.2f", effectiveSafetyFactor)} ($suitabilityText)")
            appendLine("8. Kritik Devir (Rayleigh): n_k = ${String.format(Locale.US, "%,.0f", critSpeed.criticalSpeedRpm)} rpm (Oran n/n_k = ${String.format(Locale.US, "%.2f", critSpeed.speedRatio)})")
        }

        return ShaftCalculationResult(
            loadingMode = loadingMode,
            powerKw = safePower,
            rpm = safeRpm,
            effectiveTorqueNm = effTorqueNm,
            effectiveBendingMomentNm = effBendingNm,
            axialForceN = effAxialN,
            targetSafetyFactor = safeTargetS,
            materialName = materialName,
            materialNorm = materialNorm,
            yieldStrengthMpa = safeRe,
            allowableNormalStressMpa = sigmaAllow,
            allowableShearStressMpa = tauAllow,
            requiredMinDiameterMm = dMinMm,
            recommendedStandardDiameterMm = recommendedStdD,
            evaluationDiameterMm = evalD,
            torsionStressMpa = tau,
            bendingStressMpa = sigmaB,
            axialStressMpa = sigmaA,
            equivalentStressMpa = sigmaEq,
            calculatedSafetyFactor = effectiveSafetyFactor,
            twistAngleDegPerMeter = twistDegPerMeter,
            isSuitable = isSuitable,
            suitabilityText = suitabilityText,
            steppedChecks = steppedChecks,
            filletRadiusRatioNote = filletRatioNote,
            criticalSpeed = critSpeed,
            formulaSteps = steps
        )
    }

    /**
     * Rayleigh static-deflection approximation for the first lateral critical speed
     * of a simply supported (pinned-pinned) 3-segment stepped shaft with optional central rotor mass.
     */
    fun calculateCriticalSpeedRpm(
        geometry: SteppedShaftGeometry,
        operatingRpm: Double,
        elasticModulusGpa: Double = 210.0,
        densityKgM3: Double = 7850.0,
        addedRotorMassKg: Double = 0.0
    ): CriticalSpeedResult {
        val l1 = geometry.l1Mm.coerceAtLeast(1.0)
        val l2 = geometry.l2Mm.coerceAtLeast(1.0)
        val l3 = geometry.l3Mm.coerceAtLeast(1.0)
        val totalL = l1 + l2 + l3
        val eMpa = (elasticModulusGpa.coerceAtLeast(1.0)) * 1000.0 // N/mm^2
        val gMmS2 = 9806.65

        val segments = 60
        val dx = totalL / segments
        val xMid = DoubleArray(segments)
        val dmKg = DoubleArray(segments)
        val eiNmm2 = DoubleArray(segments)

        var totalShaftMass = 0.0
        for (i in 0 until segments) {
            val x = (i + 0.5) * dx
            xMid[i] = x
            val d = when {
                x <= l1 -> geometry.d1Mm.coerceAtLeast(1.0)
                x <= l1 + l2 -> geometry.d2Mm.coerceAtLeast(1.0)
                else -> geometry.d3Mm.coerceAtLeast(1.0)
            }
            val areaMm2 = PI * d.pow(2) / 4.0
            val ixMm4 = PI * d.pow(4) / 64.0
            val segMass = densityKgM3 * (areaMm2 * dx * 1e-9)
            totalShaftMass += segMass
            dmKg[i] = segMass
            eiNmm2[i] = eMpa * ixMm4
        }

        // Add optional lumped rotor mass at shaft mid-span
        val safeRotorKg = addedRotorMassKg.coerceAtLeast(0.0)
        if (safeRotorKg > 0.0) {
            dmKg[segments / 2] += safeRotorKg
        }

        // Static gravity deflection under dmKg * g using pinned-pinned influence function:
        // For unit load P at x = a:
        // y(x) = P * b * x * (L^2 - b^2 - x^2) / (6 * E_eff * I_eff * L) wouldn't capture stepped I(x).
        // Exact Euler-Bernoulli curvature M(x) / EI(x) double integration:
        val loadN = DoubleArray(segments) { idx -> dmKg[idx] * 9.80665 }
        var totalWeightN = 0.0
        var momentRightSum = 0.0
        for (i in 0 until segments) {
            totalWeightN += loadN[i]
            momentRightSum += loadN[i] * xMid[i]
        }
        val reactionRightN = momentRightSum / totalL
        val reactionLeftN = totalWeightN - reactionRightN

        // Bending moment M(x) at segment midpoints -> curvature kappa(x) = M(x) / EI(x)
        val kappa = DoubleArray(segments)
        for (i in 0 until segments) {
            val x = xMid[i]
            var m = reactionLeftN * x
            for (j in 0 until i) {
                m -= loadN[j] * (x - xMid[j])
            }
            kappa[i] = m / eiNmm2[i]
        }

        // Integrate curvature twice to get raw deflection w(x) with w(0)=0, then subtract linear term so w(L)=0
        val slope = DoubleArray(segments + 1)
        val rawDeflection = DoubleArray(segments + 1)
        for (i in 0 until segments) {
            slope[i + 1] = slope[i] + kappa[i] * dx
            rawDeflection[i + 1] = rawDeflection[i] + 0.5 * (slope[i] + slope[i + 1]) * dx
        }
        val endOffset = rawDeflection[segments]
        val yMm = DoubleArray(segments)
        var maxDeflectionMm = 0.0
        for (i in 0 until segments) {
            val xFrac = xMid[i] / totalL
            val yLeft = rawDeflection[i] - endOffset * (i.toDouble() / segments)
            val yRight = rawDeflection[i + 1] - endOffset * ((i + 1).toDouble() / segments)
            val y = kotlin.math.abs(0.5 * (yLeft + yRight))
            yMm[i] = y
            if (y > maxDeflectionMm) maxDeflectionMm = y
        }

        var num = 0.0
        var den = 0.0
        for (i in 0 until segments) {
            num += dmKg[i] * yMm[i]
            den += dmKg[i] * yMm[i] * yMm[i]
        }

        val criticalRpm = if (den > 1e-18) {
            val omegaCrit = sqrt(gMmS2 * num / den)
            (30.0 / PI) * omegaCrit
        } else 99999.0

        val ratio = operatingRpm / criticalRpm.coerceAtLeast(1.0)
        val isSafe = ratio <= 0.70 || ratio >= 1.30
        val statusText = when {
            ratio <= 0.70 -> "Güvenli (Alt Kritik: n ≤ 0,70·n_k)"
            ratio < 1.30 -> "Dikkat: Rezonans Bölgesine Yakın (0,70 < n/n_k < 1,30)"
            else -> "Üst Kritik Bölge (n ≥ 1,30·n_k — Hızlanma Geçişi Kontrollü Olmalı)"
        }

        return CriticalSpeedResult(
            criticalSpeedRpm = criticalRpm,
            operatingRpm = operatingRpm,
            speedRatio = ratio,
            maxStaticDeflectionMm = maxDeflectionMm,
            totalShaftMassKg = totalShaftMass + safeRotorKg,
            isResonanceSafe = isSafe,
            statusText = statusText,
            assumptionNote = "İki uçtan basit mesnetli kademeli Euler-Bernoulli mili (Rayleigh yöntemi, L=${totalL.toInt()} mm)."
        )
    }

    // =========================================================================
    // P4.6: KRİTİK DEVİR KONTROLÜ MOTORU (RAYLEIGH + KADEMELİ EULER-BERNOULLİ)
    // =========================================================================

    enum class CriticalCalculationMethod(val labelTr: String) {
        RAYLEIGH("Rayleigh Yöntemi")
    }

    enum class CriticalSupportType(
        val labelTr: String,
        val shortLabelTr: String,
        val requiresTwoBearings: Boolean
    ) {
        SIMPLY_SUPPORTED("İki Yataklı (Basit Mesnet)", "İki Yataklı (Basit)", true),
        FIXED_FIXED("İki Uçtan Ankastre", "Ankastre – Ankastre", true),
        CANTILEVER("Konsol (Tek Uç Ankastre)", "Konsol (Ankastre)", false)
    }

    enum class CriticalSpeedRiskLevel(
        val statusBadgeTr: String,
        val detailTr: String,
        val riskTableLabelTr: String
    ) {
        SAFE("UYGUN", "Rezonans Riski Yok", "Yok"),
        CAUTION("DİKKAT", "Rezonans Sınırına Yakın", "Orta (Dikkat)"),
        RESONANCE_DANGER("TEHLİKE", "Rezonans Riski", "Yüksek"),
        SUPERCRITICAL("DİKKAT", "Üst Kritik Bölge", "Geçiş Gerekli")
    }

    data class CriticalShaftSection(
        val id: String,
        val diameterMm: Double,
        val lengthMm: Double,
        val description: String = ""
    ) {
        val momentOfInertiaMm4: Double
            get() = PI * diameterMm.pow(4) / 64.0

        val momentOfInertiaM4: Double
            get() = momentOfInertiaMm4 * 1e-12
    }

    data class CriticalSpeedDesignInput(
        val method: CriticalCalculationMethod = CriticalCalculationMethod.RAYLEIGH,
        val materialId: String = "c45",
        val isStepped: Boolean = true,
        val uniformDiameterMm: Double = 30.0,
        val uniformLengthMm: Double = 900.0,
        val sections: List<CriticalShaftSection> = defaultCriticalSteppedSections(),
        val supportType: CriticalSupportType = CriticalSupportType.SIMPLY_SUPPORTED,
        val bearingAPosMm: Double = 0.0,
        val bearingBPosMm: Double = 900.0,
        val diskMassKg: Double = 25.0,
        val diskPositionMm: Double = 500.0,
        val diskDiameterMm: Double = 300.0,
        val diskWidthMm: Double = 80.0,
        val operatingRpm: Double = 1450.0,
        val includeShaftWeight: Boolean = true
    ) {
        fun activeSections(): List<CriticalShaftSection> = if (isStepped) {
            sections
        } else {
            listOf(
                CriticalShaftSection(
                    id = "uniform",
                    diameterMm = uniformDiameterMm,
                    lengthMm = uniformLengthMm,
                    description = "Sabit çaplı mil"
                )
            )
        }

        val totalLengthMm: Double
            get() = activeSections().sumOf { it.lengthMm.coerceAtLeast(0.0) }
    }

    fun defaultCriticalSteppedSections(): List<CriticalShaftSection> = listOf(
        CriticalShaftSection(id = "sec_1", diameterMm = 30.0, lengthMm = 200.0, description = "Giriş bölümü (A–L1)"),
        CriticalShaftSection(id = "sec_2", diameterMm = 40.0, lengthMm = 300.0, description = "Disk öncesi (L2)"),
        CriticalShaftSection(id = "sec_3", diameterMm = 50.0, lengthMm = 200.0, description = "Disk / Ana bölüm (L3)"),
        CriticalShaftSection(id = "sec_4", diameterMm = 40.0, lengthMm = 200.0, description = "Çıkış bölümü (L4–B)")
    )

    data class CriticalSpeedValidationResult(
        val isValid: Boolean,
        val errors: List<String>,
        val warnings: List<String> = emptyList()
    )

    data class CriticalSpeedSectionSummary(
        val index: Int,
        val diameterMm: Double,
        val lengthMm: Double,
        val description: String,
        val startMm: Double,
        val endMm: Double,
        val inertiaMm4: Double,
        val inertiaM4: Double,
        val shaftMassKg: Double
    )

    data class CriticalSpeedDesignResult(
        val input: CriticalSpeedDesignInput,
        val materialName: String,
        val materialNorm: String,
        val elasticModulusGpa: Double,
        val densityKgM3: Double,
        val sectionsSummary: List<CriticalSpeedSectionSummary>,
        val totalLengthMm: Double,
        val bearingSpanMm: Double,
        val minDiameterMm: Double,
        val maxDiameterMm: Double,
        val referenceDiameterMm: Double,
        val referenceInertiaM4: Double,
        val criticalSpeedRpm: Double,
        val criticalAngularVelocityRadS: Double,
        val operatingRpm: Double,
        val speedRatio: Double,
        val safetyFactor: Double,
        val maxStaticDeflectionMm: Double,
        val diskDeflectionMm: Double,
        val allowableDeflectionMm: Double,
        val isDeflectionWithinLimit: Boolean,
        val shaftSelfMassKg: Double,
        val diskMassKg: Double,
        val totalEffectiveMassKg: Double,
        val sumWiYiNm: Double,
        val sumWiYiSqNm2: Double,
        val gravityMps2: Double,
        val riskLevel: CriticalSpeedRiskLevel,
        val deflectionCurvePoints: List<Pair<Double, Double>>, // (xMm, normalizedDeflection 0..1)
        val assumptions: List<String>,
        val evaluationNotes: List<String>,
        val finalConclusionText: String
    )

    fun validateCriticalSpeedInput(
        input: CriticalSpeedDesignInput,
        elasticModulusGpa: Double?,
        densityKgM3: Double?
    ): CriticalSpeedValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (elasticModulusGpa == null || elasticModulusGpa <= 0.0) {
            errors.add("Seçilen malzeme için doğrulanmış Elastisite Modülü (E) bulunamadı.")
        }
        if (densityKgM3 == null || densityKgM3 <= 0.0) {
            errors.add("Seçilen malzeme için doğrulanmış Yoğunluk (ρ) bulunamadı.")
        }

        val activeSections = input.activeSections()
        if (activeSections.isEmpty()) {
            errors.add("En az 1 mil bölümü tanımlanmalıdır.")
        } else {
            activeSections.forEachIndexed { idx, sec ->
                if (!sec.diameterMm.isFinite() || sec.diameterMm <= 0.0) {
                    errors.add("Bölüm ${idx + 1} çapı (d) 0'dan büyük olmalıdır.")
                }
                if (!sec.lengthMm.isFinite() || sec.lengthMm <= 0.0) {
                    errors.add("Bölüm ${idx + 1} uzunluğu (L) 0'dan büyük olmalıdır.")
                }
            }
        }

        val totalL = activeSections.sumOf { it.lengthMm.coerceAtLeast(0.0) }
        if (totalL <= 0.0) {
            errors.add("Toplam mil uzunluğu (L) 0'dan büyük olmalıdır.")
        }

        if (!input.bearingAPosMm.isFinite() || input.bearingAPosMm < 0.0 || input.bearingAPosMm > totalL) {
            errors.add("A yatak konumu 0 ile toplam boy (${totalL.toInt()} mm) arasında olmalıdır.")
        }

        if (input.supportType.requiresTwoBearings) {
            if (!input.bearingBPosMm.isFinite() || input.bearingBPosMm < 0.0 || input.bearingBPosMm > totalL) {
                errors.add("B yatak konumu 0 ile toplam boy (${totalL.toInt()} mm) arasında olmalıdır.")
            } else if (input.bearingBPosMm - input.bearingAPosMm < 10.0) {
                errors.add("B yatağı, A yatağından en az 10 mm sağda olmalıdır (xB > xA).")
            }
        } else {
            if (input.bearingAPosMm >= totalL - 10.0) {
                errors.add("Konsol mesnette A ankastre konumu serbest uçtan en az 10 mm içeride olmalıdır.")
            }
        }

        if (!input.diskMassKg.isFinite() || input.diskMassKg < 0.0) {
            errors.add("Disk / kasnak kütlesi negatif olamaz.")
        }
        if (input.diskMassKg == 0.0 && !input.includeShaftWeight) {
            errors.add("Disk kütlesi 0 kg iken mil ağırlığı hariç tutulamaz (en az bir kütle gereklidir).")
        }
        if (!input.diskPositionMm.isFinite() || input.diskPositionMm < 0.0 || input.diskPositionMm > totalL) {
            errors.add("Disk konumu 0 ile toplam boy (${totalL.toInt()} mm) arasında olmalıdır.")
        }
        if (!input.diskDiameterMm.isFinite() || input.diskDiameterMm <= 0.0) {
            errors.add("Disk dış çapı (D) 0'dan büyük olmalıdır.")
        }
        if (!input.diskWidthMm.isFinite() || input.diskWidthMm <= 0.0) {
            errors.add("Disk genişliği (b) 0'dan büyük olmalıdır.")
        }
        if (!input.operatingRpm.isFinite() || input.operatingRpm <= 0.0) {
            errors.add("Çalışma devri (n) 0'dan büyük olmalıdır.")
        }

        if (errors.isEmpty() && activeSections.any { it.diameterMm > input.diskDiameterMm }) {
            warnings.add("Disk çapı (D) yerel mil çapından küçük görünüyor.")
        }

        return CriticalSpeedValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }

    fun calculateCriticalSpeedDesign(
        input: CriticalSpeedDesignInput,
        materialName: String,
        materialNorm: String,
        elasticModulusGpa: Double?,
        densityKgM3: Double?
    ): CriticalSpeedDesignResult? {
        val validation = validateCriticalSpeedInput(input, elasticModulusGpa, densityKgM3)
        if (!validation.isValid || elasticModulusGpa == null || densityKgM3 == null) {
            return null
        }

        val g = 9.80665 // m/s^2
        val activeSections = input.activeSections()
        val totalL = activeSections.sumOf { it.lengthMm }
        val eMpa = elasticModulusGpa * 1000.0 // N/mm^2

        var cursorMm = 0.0
        val summaries = activeSections.mapIndexed { idx, sec ->
            val start = cursorMm
            val end = cursorMm + sec.lengthMm
            cursorMm = end
            val areaMm2 = PI * sec.diameterMm.pow(2) / 4.0
            val secMassKg = densityKgM3 * (areaMm2 * sec.lengthMm * 1e-9)
            CriticalSpeedSectionSummary(
                index = idx + 1,
                diameterMm = sec.diameterMm,
                lengthMm = sec.lengthMm,
                description = sec.description.ifBlank { "Bölüm ${idx + 1}" },
                startMm = start,
                endMm = end,
                inertiaMm4 = sec.momentOfInertiaMm4,
                inertiaM4 = sec.momentOfInertiaM4,
                shaftMassKg = secMassKg
            )
        }

        val segments = 180
        val dx = totalL / segments
        val xMid = DoubleArray(segments)
        val dmShaftKg = DoubleArray(segments)
        val dmModeKg = DoubleArray(segments)
        val eiNmm2 = DoubleArray(segments)

        var shaftMassTotal = 0.0
        for (i in 0 until segments) {
            val x = (i + 0.5) * dx
            xMid[i] = x
            val sec = summaries.firstOrNull { x <= it.endMm + 1e-9 } ?: summaries.last()
            val d = sec.diameterMm
            val areaMm2 = PI * d.pow(2) / 4.0
            val ixMm4 = PI * d.pow(4) / 64.0
            val segShaftKg = densityKgM3 * (areaMm2 * dx * 1e-9)
            shaftMassTotal += segShaftKg
            dmShaftKg[i] = segShaftKg
            dmModeKg[i] = if (input.includeShaftWeight) segShaftKg else 0.0
            eiNmm2[i] = eMpa * ixMm4
        }

        // Distribute discrete disk mass smoothly onto neighboring segment(s) at diskPositionMm
        val diskKg = input.diskMassKg
        if (diskKg > 0.0) {
            val clampedPos = input.diskPositionMm.coerceIn(xMid.first(), xMid.last())
            val exactIdx = ((clampedPos / dx) - 0.5).coerceIn(0.0, (segments - 1).toDouble())
            val i0 = kotlin.math.floor(exactIdx).toInt().coerceIn(0, segments - 1)
            val i1 = (i0 + 1).coerceIn(0, segments - 1)
            val frac = (exactIdx - i0).coerceIn(0.0, 1.0)
            dmModeKg[i0] += diskKg * (1.0 - frac)
            dmModeKg[i1] += diskKg * frac
        }

        // Static gravity deflection under physical downward weights (for exact static sag reporting)
        val staticLoadN = DoubleArray(segments) { idx -> dmModeKg[idx] * g }
        val staticYmm = solveSteppedBeamDeflectionMm(
            xMid = xMid,
            loadN = staticLoadN,
            eiNmm2 = eiNmm2,
            dx = dx,
            totalL = totalL,
            supportType = input.supportType,
            xA = input.bearingAPosMm,
            xB = input.bearingBPosMm
        )

        // Fundamental mode deflection shape (reverse gravity sign on overhangs if two-bearing span has overhangs)
        val modeLoadN = DoubleArray(segments) { idx ->
            val x = xMid[idx]
            val sign = if (input.supportType.requiresTwoBearings &&
                (x < input.bearingAPosMm || x > input.bearingBPosMm)
            ) -1.0 else 1.0
            dmModeKg[idx] * g * sign
        }
        val modeYmm = solveSteppedBeamDeflectionMm(
            xMid = xMid,
            loadN = modeLoadN,
            eiNmm2 = eiNmm2,
            dx = dx,
            totalL = totalL,
            supportType = input.supportType,
            xA = input.bearingAPosMm,
            xB = input.bearingBPosMm
        )

        var sumWiYiNm = 0.0
        var sumWiYiSqNm2 = 0.0
        for (i in 0 until segments) {
            val wiN = dmModeKg[i] * g
            val yiM = abs(modeYmm[i]) / 1000.0
            sumWiYiNm += wiN * yiM
            sumWiYiSqNm2 += wiN * yiM * yiM
        }

        val omegaRadS = if (sumWiYiSqNm2 > 1e-24 && sumWiYiNm > 0.0) {
            sqrt(g * sumWiYiNm / sumWiYiSqNm2)
        } else 0.0
        val criticalRpm = (30.0 / PI) * omegaRadS

        val maxStaticDeflectionMm = staticYmm.maxOfOrNull { abs(it) } ?: 0.0
        val diskSegIdx = ((input.diskPositionMm / totalL) * segments).toInt().coerceIn(0, segments - 1)
        val diskDeflectionMm = abs(staticYmm[diskSegIdx])

        val spanMm = if (input.supportType.requiresTwoBearings) {
            (input.bearingBPosMm - input.bearingAPosMm).coerceAtLeast(1.0)
        } else {
            (totalL - input.bearingAPosMm).coerceAtLeast(1.0)
        }
        val allowableDeflectionMm = spanMm / 500.0
        val deflectionOk = maxStaticDeflectionMm <= allowableDeflectionMm

        val ratio = if (criticalRpm > 0.0) input.operatingRpm / criticalRpm else 999.0
        val safetyFactor = if (input.operatingRpm > 0.0) criticalRpm / input.operatingRpm else 999.0

        val riskLevel = when {
            ratio <= 0.70 -> CriticalSpeedRiskLevel.SAFE
            ratio < 1.00 -> CriticalSpeedRiskLevel.CAUTION
            ratio < 1.30 -> CriticalSpeedRiskLevel.RESONANCE_DANGER
            else -> CriticalSpeedRiskLevel.SUPERCRITICAL
        }

        val maxModeMag = modeYmm.maxOfOrNull { abs(it) }?.takeIf { it > 1e-12 } ?: 1.0
        val curvePoints = (0..36).map { k ->
            val frac = k / 36.0
            val idx = (frac * (segments - 1)).toInt().coerceIn(0, segments - 1)
            Pair(xMid[idx], abs(modeYmm[idx]) / maxModeMag)
        }

        val diskSection = summaries.firstOrNull {
            input.diskPositionMm >= it.startMm - 1e-6 && input.diskPositionMm <= it.endMm + 1e-6
        } ?: summaries.last()

        val assumptions = buildList {
            add("Mil, Euler-Bernoulli kiriş teorisiyle modellenmiştir.")
            add("Malzeme lineer elastik ve izotropik kabul edilmiştir (E = ${elasticModulusGpa.toInt()} GPa).")
            add("Sönüm (damping) ve jiroskopik etkiler ihmal edilmiştir.")
            add(
                when (input.supportType) {
                    CriticalSupportType.SIMPLY_SUPPORTED -> "Yataklar ideal basit mesnet (moment taşımayan noktasal destek) kabul edilmiştir."
                    CriticalSupportType.FIXED_FIXED -> "Yataklar ideal ankastre mesnet (sıfır eğim ve sıfır sehim) kabul edilmiştir."
                    CriticalSupportType.CANTILEVER -> "A yatağı ideal ankastre, sağ uç serbest konsol kabul edilmiştir."
                }
            )
            add("Rayleigh tek mod yaklaşımıyla 1. yanal kritik devir hesaplanmıştır.")
            add("Disk (${String.format(Locale.US, "%.1f", input.diskMassKg)} kg) rijit ve tekil kütle olarak x = ${input.diskPositionMm.toInt()} mm konumuna etkitilmiştir.")
            add(
                if (input.includeShaftWeight) {
                    "Mil özkütlesi (ρ = ${densityKgM3.toInt()} kg/m³) ve kendi ağırlığı hesaba dahil edilmiştir."
                } else {
                    "Mil kendi ağırlığı kullanıcı seçimiyle hesaba dahil edilmemiştir (yalnızca disk kütlesi)."
                }
            )
        }

        val evaluationNotes = buildList {
            add(
                "Devir oranı (n / n_k) = ${String.format(Locale.US, "%.2f", ratio)} " +
                    when (riskLevel) {
                        CriticalSpeedRiskLevel.SAFE -> "olup 0,70 sınırının altındadır."
                        CriticalSpeedRiskLevel.CAUTION -> "olup 0,70 – 1,00 dikkat aralığındadır."
                        CriticalSpeedRiskLevel.RESONANCE_DANGER -> "olup 1,00 rezonans bölgesindedir!"
                        CriticalSpeedRiskLevel.SUPERCRITICAL -> "olup 1,30 üzeri üst kritik bölgededir."
                    }
            )
            add(
                if (riskLevel == CriticalSpeedRiskLevel.SAFE) "Sistem, kritik devirden yeterli uzaklıktadır."
                else if (riskLevel == CriticalSpeedRiskLevel.SUPERCRITICAL) "Çalışma hızı 1. kritik devrin üzerindedir; kalkış/duruşta kritik devirden hızlı geçilmelidir."
                else "Mil sertliği artırılmalı, mesnet aralığı kısaltılmalı veya çalışma devri düşürülmelidir."
            )
            add(
                "Statik sehim (δ_maks = ${String.format(Locale.US, "%.3f", maxStaticDeflectionMm)} mm) " +
                    if (deflectionOk) "≤ L_mesnet/500 (${String.format(Locale.US, "%.2f", allowableDeflectionMm)} mm) sınırındadır."
                    else "> L_mesnet/500 (${String.format(Locale.US, "%.2f", allowableDeflectionMm)} mm) sınırını aşmaktadır."
            )
            add(
                when (riskLevel) {
                    CriticalSpeedRiskLevel.SAFE -> "Rezonans riski bulunmamaktadır (S = ${String.format(Locale.US, "%.2f", safetyFactor)})."
                    CriticalSpeedRiskLevel.CAUTION -> "Rezonans riski yakındır (S = ${String.format(Locale.US, "%.2f", safetyFactor)}); ek emniyet önerilir."
                    CriticalSpeedRiskLevel.RESONANCE_DANGER -> "Yüksek rezonans tehlikesi mevcuttur (S = ${String.format(Locale.US, "%.2f", safetyFactor)})."
                    CriticalSpeedRiskLevel.SUPERCRITICAL -> "Üst kritik rejimde dinamik dengeleme (G2.5) önerilir."
                }
            )
        }

        val conclusionText = when (riskLevel) {
            CriticalSpeedRiskLevel.SAFE -> "Mevcut tasarım, verilen çalışma devri için uygundur. Rezonans riski bulunmamaktadır."
            CriticalSpeedRiskLevel.CAUTION -> "Mevcut tasarım dikkat bölgesindedir (0,70 < n/n_k < 1,00). Mil çapını büyütmeniz veya mesnet aralığını kısaltmanız önerilir."
            CriticalSpeedRiskLevel.RESONANCE_DANGER -> "UYARI: Çalışma devri kritik devir rezonans bölgesindedir! Tasarım revizyonu zorunludur."
            CriticalSpeedRiskLevel.SUPERCRITICAL -> "Sistem üst kritik bölgede çalışmaktadır (n ≥ 1,30·n_k). Geçiş hızı ve sönüm kontrolü sağlanmalıdır."
        }

        return CriticalSpeedDesignResult(
            input = input,
            materialName = materialName,
            materialNorm = materialNorm,
            elasticModulusGpa = elasticModulusGpa,
            densityKgM3 = densityKgM3,
            sectionsSummary = summaries,
            totalLengthMm = totalL,
            bearingSpanMm = spanMm,
            minDiameterMm = summaries.minOf { it.diameterMm },
            maxDiameterMm = summaries.maxOf { it.diameterMm },
            referenceDiameterMm = diskSection.diameterMm,
            referenceInertiaM4 = diskSection.inertiaM4,
            criticalSpeedRpm = criticalRpm,
            criticalAngularVelocityRadS = omegaRadS,
            operatingRpm = input.operatingRpm,
            speedRatio = ratio,
            safetyFactor = safetyFactor,
            maxStaticDeflectionMm = maxStaticDeflectionMm,
            diskDeflectionMm = diskDeflectionMm,
            allowableDeflectionMm = allowableDeflectionMm,
            isDeflectionWithinLimit = deflectionOk,
            shaftSelfMassKg = shaftMassTotal,
            diskMassKg = diskKg,
            totalEffectiveMassKg = (if (input.includeShaftWeight) shaftMassTotal else 0.0) + diskKg,
            sumWiYiNm = sumWiYiNm,
            sumWiYiSqNm2 = sumWiYiSqNm2,
            gravityMps2 = g,
            riskLevel = riskLevel,
            deflectionCurvePoints = curvePoints,
            assumptions = assumptions,
            evaluationNotes = evaluationNotes,
            finalConclusionText = conclusionText
        )
    }

    private fun solveSteppedBeamDeflectionMm(
        xMid: DoubleArray,
        loadN: DoubleArray,
        eiNmm2: DoubleArray,
        dx: Double,
        totalL: Double,
        supportType: CriticalSupportType,
        xA: Double,
        xB: Double
    ): DoubleArray {
        val n = xMid.size
        if (n == 0) return DoubleArray(0)

        return when (supportType) {
            CriticalSupportType.SIMPLY_SUPPORTED -> {
                val span = (xB - xA).coerceAtLeast(1.0)
                var totalLoad = 0.0
                var momentAboutA = 0.0
                for (i in 0 until n) {
                    totalLoad += loadN[i]
                    momentAboutA += loadN[i] * (xMid[i] - xA)
                }
                val rB = momentAboutA / span
                val rA = totalLoad - rB

                val kappa = DoubleArray(n)
                for (i in 0 until n) {
                    val x = xMid[i]
                    var m = 0.0
                    for (j in 0 until n) {
                        if (xMid[j] < x) {
                            m -= loadN[j] * (x - xMid[j])
                        }
                    }
                    if (x > xA) m += rA * (x - xA)
                    if (x > xB) m += rB * (x - xB)
                    kappa[i] = m / eiNmm2[i]
                }

                // Integrate curvature twice from x = 0 with u(0)=0, u'(0)=0
                val slope = DoubleArray(n + 1)
                val u = DoubleArray(n + 1)
                for (i in 0 until n) {
                    slope[i + 1] = slope[i] + kappa[i] * dx
                    u[i + 1] = u[i] + 0.5 * (slope[i] + slope[i + 1]) * dx
                }

                fun interpU(xTarget: Double): Double {
                    val f = (xTarget / dx).coerceIn(0.0, n.toDouble())
                    val i0 = kotlin.math.floor(f).toInt().coerceIn(0, n)
                    val i1 = (i0 + 1).coerceIn(0, n)
                    val t = f - i0
                    return u[i0] * (1.0 - t) + u[i1] * t
                }

                val uA = interpU(xA)
                val uB = interpU(xB)
                val c1 = -(uB - uA) / span
                val c0 = -uA - c1 * xA

                DoubleArray(n) { i ->
                    val uMid = 0.5 * (u[i] + u[i + 1])
                    uMid + c0 + c1 * xMid[i]
                }
            }

            CriticalSupportType.FIXED_FIXED -> {
                val span = (xB - xA).coerceAtLeast(1.0)
                // Compute interior simply-supported bending moment inside [xA, xB] for interior loads,
                // then solve 2x2 flexibility equations for clamped end moments Ma and Mb so slope(xA)=slope(xB)=0.
                var loadInt = 0.0
                var momAInt = 0.0
                for (i in 0 until n) {
                    val x = xMid[i]
                    if (x in xA..xB) {
                        loadInt += loadN[i]
                        momAInt += loadN[i] * (x - xA)
                    }
                }
                val rB0 = momAInt / span
                val rA0 = loadInt - rB0

                val mSs = DoubleArray(n)
                var a11 = 0.0
                var a12 = 0.0
                var a22 = 0.0
                var b1 = 0.0
                var b2 = 0.0

                for (i in 0 until n) {
                    val x = xMid[i]
                    if (x in xA..xB) {
                        var m = rA0 * (x - xA)
                        for (j in 0 until n) {
                            if (xMid[j] in xA..x) {
                                m -= loadN[j] * (x - xMid[j])
                            }
                        }
                        mSs[i] = m
                        val t = ((x - xA) / span).coerceIn(0.0, 1.0)
                        val omt = 1.0 - t
                        val invEiDx = dx / eiNmm2[i]
                        a11 += omt * omt * invEiDx
                        a12 += omt * t * invEiDx
                        a22 += t * t * invEiDx
                        b1 -= m * omt * invEiDx
                        b2 -= m * t * invEiDx
                    }
                }

                val det = a11 * a22 - a12 * a12
                val mA = if (abs(det) > 1e-24) (b1 * a22 - b2 * a12) / det else 0.0
                val mB = if (abs(det) > 1e-24) (a11 * b2 - a12 * b1) / det else 0.0

                val yOut = DoubleArray(n)

                // Left cantilever overhang (x < xA)
                val leftIdx = (0 until n).filter { xMid[it] < xA }
                if (leftIdx.isNotEmpty()) {
                    var sl = 0.0
                    var w = 0.0
                    for (i in leftIdx.reversed()) {
                        val x = xMid[i]
                        var m = 0.0
                        for (j in leftIdx) {
                            if (xMid[j] < x) m += loadN[j] * (x - xMid[j])
                        }
                        val k = m / eiNmm2[i]
                        val slNext = sl + k * dx
                        val wNext = w + 0.5 * (sl + slNext) * dx
                        yOut[i] = 0.5 * (w + wNext)
                        sl = slNext
                        w = wNext
                    }
                }

                // Interior clamped span [xA, xB]
                val intIdx = (0 until n).filter { xMid[it] in xA..xB }
                if (intIdx.isNotEmpty()) {
                    val mFirst = intIdx.first()
                    val mCount = intIdx.size
                    val uSpan = DoubleArray(mCount + 1)
                    val slSpan = DoubleArray(mCount + 1)
                    for (kIdx in 0 until mCount) {
                        val i = intIdx[kIdx]
                        val t = ((xMid[i] - xA) / span).coerceIn(0.0, 1.0)
                        val mTot = mSs[i] + mA * (1.0 - t) + mB * t
                        val kap = mTot / eiNmm2[i]
                        slSpan[kIdx + 1] = slSpan[kIdx] + kap * dx
                        uSpan[kIdx + 1] = uSpan[kIdx] + 0.5 * (slSpan[kIdx] + slSpan[kIdx + 1]) * dx
                    }
                    val uEnd = uSpan[mCount]
                    for (kIdx in 0 until mCount) {
                        val i = mFirst + kIdx
                        val wMid = 0.5 * (uSpan[kIdx] + uSpan[kIdx + 1])
                        val frac = (kIdx + 0.5) / mCount
                        yOut[i] = wMid - uEnd * frac
                    }
                }

                // Right cantilever overhang (x > xB)
                val rightIdx = (0 until n).filter { xMid[it] > xB }
                if (rightIdx.isNotEmpty()) {
                    var sl = 0.0
                    var w = 0.0
                    for (i in rightIdx) {
                        val x = xMid[i]
                        var m = 0.0
                        for (j in rightIdx) {
                            if (xMid[j] > x) m += loadN[j] * (xMid[j] - x)
                        }
                        val k = m / eiNmm2[i]
                        val slNext = sl + k * dx
                        val wNext = w + 0.5 * (sl + slNext) * dx
                        yOut[i] = 0.5 * (w + wNext)
                        sl = slNext
                        w = wNext
                    }
                }
                yOut
            }

            CriticalSupportType.CANTILEVER -> {
                val yOut = DoubleArray(n)
                // Right of clamp xA -> free tip at totalL
                val rightIdx = (0 until n).filter { xMid[it] >= xA }
                var slR = 0.0
                var wR = 0.0
                for (i in rightIdx) {
                    val x = xMid[i]
                    var m = 0.0
                    for (j in rightIdx) {
                        if (xMid[j] > x) m += loadN[j] * (xMid[j] - x)
                    }
                    val k = m / eiNmm2[i]
                    val slNext = slR + k * dx
                    val wNext = wR + 0.5 * (slR + slNext) * dx
                    yOut[i] = 0.5 * (wR + wNext)
                    slR = slNext
                    wR = wNext
                }
                // Left of clamp xA (if clamp shifted inward)
                val leftIdx = (0 until n).filter { xMid[it] < xA }
                var slL = 0.0
                var wL = 0.0
                for (i in leftIdx.reversed()) {
                    val x = xMid[i]
                    var m = 0.0
                    for (j in leftIdx) {
                        if (xMid[j] < x) m += loadN[j] * (x - xMid[j])
                    }
                    val k = m / eiNmm2[i]
                    val slNext = slL + k * dx
                    val wNext = wL + 0.5 * (slL + slNext) * dx
                    yOut[i] = 0.5 * (wL + wNext)
                    slL = slNext
                    wL = wNext
                }
                yOut
            }
        }
    }

    // =========================================================================
    // P4.7: BURULMA HESAPLAMA MOTORU (DOLU & İÇİ BOŞ DAİRESEL MİL)
    // =========================================================================

    enum class TorsionSectionType(val labelTr: String, val shortLabelTr: String) {
        SOLID("Dolu Dairesel Mil", "Dolu Mil"),
        HOLLOW("İçi Boş Dairesel Mil", "İçi Boş Mil")
    }

    data class TorsionDesignInput(
        val autoTorqueFromPower: Boolean = true,
        val powerKw: Double = 15.0,
        val rpm: Double = 1450.0,
        val manualTorqueNm: Double = 98.79,
        val sectionType: TorsionSectionType = TorsionSectionType.SOLID,
        val outerDiameterMm: Double = 40.0,
        val innerDiameterMm: Double = 20.0,
        val lengthMm: Double = 900.0,
        val materialId: String = "c45",
        val useCustomShearModulus: Boolean = false,
        val customShearModulusGpa: Double = 81.0,
        val targetSafetyFactor: Double = 2.0,
        val useCustomAllowableShear: Boolean = false,
        val customAllowableShearMpa: Double = 106.81
    )

    data class TorsionValidationResult(
        val errors: List<String> = emptyList(),
        val powerError: Boolean = false,
        val rpmError: Boolean = false,
        val torqueError: Boolean = false,
        val outerDiameterError: Boolean = false,
        val innerDiameterError: Boolean = false,
        val lengthError: Boolean = false,
        val shearModulusError: Boolean = false,
        val safetyFactorError: Boolean = false,
        val allowableShearError: Boolean = false,
        val materialError: Boolean = false
    ) {
        val isValid: Boolean get() = errors.isEmpty()
    }

    data class TorsionDesignResult(
        val autoTorqueFromPower: Boolean,
        val powerKw: Double,
        val rpm: Double,
        val torqueNm: Double,
        val sectionType: TorsionSectionType,
        val outerDiameterMm: Double,
        val innerDiameterMm: Double,
        val lengthMm: Double,
        val materialId: String,
        val materialName: String,
        val materialNorm: String,
        val yieldStrengthMpa: Double?,
        val shearYieldStressMpa: Double?,
        val shearModulusGpa: Double,
        val targetSafetyFactor: Double,
        val allowableShearStressMpa: Double,
        val useCustomAllowableShear: Boolean,
        val crossSectionAreaMm2: Double,
        val polarInertiaMm4: Double,
        val polarInertiaM4: Double,
        val polarSectionModulusMm3: Double,
        val shearStressMpa: Double,
        val twistAngleRad: Double,
        val twistAngleDeg: Double,
        val twistAngleDegPerMeter: Double,
        val twistAngleRadPerMeter: Double,
        val requiredMinDiameterMm: Double,
        val recommendedStandardDiameterMm: Double,
        val calculatedSafetyFactor: Double,
        val stressUtilizationRatio: Double,
        val isStressSafe: Boolean,
        val isSafetyFactorSafe: Boolean,
        val isSuitable: Boolean,
        val suitabilityText: String,
        val suitabilityReason: String,
        val formulaSteps: List<String>
    )

    fun validateTorsionInput(
        powerKw: Double?,
        rpm: Double?,
        autoTorqueFromPower: Boolean,
        manualTorqueNm: Double?,
        sectionType: TorsionSectionType,
        outerDiameterMm: Double?,
        innerDiameterMm: Double?,
        lengthMm: Double?,
        useCustomShearModulus: Boolean,
        customShearModulusGpa: Double?,
        materialShearModulusGpa: Double?,
        targetSafetyFactor: Double?,
        useCustomAllowableShear: Boolean,
        customAllowableShearMpa: Double?,
        materialYieldStrengthMpa: Double?
    ): TorsionValidationResult {
        val errors = mutableListOf<String>()

        val powerErr = autoTorqueFromPower && (powerKw == null || !powerKw.isFinite() || powerKw <= 0.0)
        if (powerErr) {
            errors.add("Aktarılan güç (P) sıfırdan büyük geçerli bir değer olmalıdır.")
        }

        val rpmErr = autoTorqueFromPower && (rpm == null || !rpm.isFinite() || rpm <= 0.0)
        if (rpmErr) {
            errors.add("Devir sayısı (n) sıfırdan büyük geçerli bir değer olmalıdır.")
        }

        val torqueErr = !autoTorqueFromPower && (manualTorqueNm == null || !manualTorqueNm.isFinite() || manualTorqueNm <= 0.0)
        if (torqueErr) {
            errors.add("Manuel tork (T) sıfırdan büyük olmalıdır.")
        }

        val outerDiaErr = outerDiameterMm == null || !outerDiameterMm.isFinite() || outerDiameterMm <= 0.0
        if (outerDiaErr) {
            errors.add("Mil dış çapı (d) sıfırdan büyük olmalıdır.")
        }

        val innerDiaErr = sectionType == TorsionSectionType.HOLLOW && (
            innerDiameterMm == null ||
                !innerDiameterMm.isFinite() ||
                innerDiameterMm <= 0.0 ||
                (outerDiameterMm != null && outerDiameterMm.isFinite() && outerDiameterMm > 0.0 && innerDiameterMm >= outerDiameterMm)
            )
        if (innerDiaErr) {
            val msg = if (innerDiameterMm != null && outerDiameterMm != null && innerDiameterMm >= outerDiameterMm) {
                "İçi boş milde iç çap (d_iç), dış çaptan (D) küçük olmalıdır."
            } else {
                "İçi boş mil için iç çap (d_iç) sıfırdan büyük olmalıdır."
            }
            errors.add(msg)
        }

        val lengthErr = lengthMm == null || !lengthMm.isFinite() || lengthMm <= 0.0
        if (lengthErr) {
            errors.add("Mil uzunluğu (L) sıfırdan büyük olmalıdır.")
        }

        val resolvedG = if (useCustomShearModulus) customShearModulusGpa else materialShearModulusGpa
        val shearModErr = resolvedG == null || !resolvedG.isFinite() || resolvedG <= 0.0
        if (shearModErr) {
            errors.add(
                if (useCustomShearModulus) "Kayma modülü (G) sıfırdan büyük olmalıdır."
                else "Seçili malzemenin doğrulanmış kayma modülü (G) eksik."
            )
        }

        val safetyErr = targetSafetyFactor == null || !targetSafetyFactor.isFinite() || targetSafetyFactor < 1.0
        if (safetyErr) {
            errors.add("Emniyet katsayısı (S) en az 1.00 olmalıdır.")
        }

        val materialErr = !useCustomAllowableShear && (materialYieldStrengthMpa == null || !materialYieldStrengthMpa.isFinite() || materialYieldStrengthMpa <= 0.0)
        if (materialErr) {
            errors.add("Seçili malzemenin doğrulanmış akma dayanımı (Re) eksik; özel τ_em giriniz.")
        }

        val allowErr = useCustomAllowableShear && (customAllowableShearMpa == null || !customAllowableShearMpa.isFinite() || customAllowableShearMpa <= 0.0)
        if (allowErr) {
            errors.add("İzin verilen kayma gerilmesi (τ_em) sıfırdan büyük olmalıdır.")
        }

        return TorsionValidationResult(
            errors = errors,
            powerError = powerErr,
            rpmError = rpmErr,
            torqueError = torqueErr,
            outerDiameterError = outerDiaErr,
            innerDiameterError = innerDiaErr,
            lengthError = lengthErr,
            shearModulusError = shearModErr,
            safetyFactorError = safetyErr,
            allowableShearError = allowErr,
            materialError = materialErr
        )
    }

    fun calculateTorsionDesign(
        powerKw: Double?,
        rpm: Double?,
        autoTorqueFromPower: Boolean,
        manualTorqueNm: Double?,
        sectionType: TorsionSectionType,
        outerDiameterMm: Double?,
        innerDiameterMm: Double?,
        lengthMm: Double?,
        materialId: String,
        materialName: String,
        materialNorm: String,
        materialYieldStrengthMpa: Double?,
        materialShearModulusGpa: Double?,
        useCustomShearModulus: Boolean,
        customShearModulusGpa: Double?,
        targetSafetyFactor: Double?,
        useCustomAllowableShear: Boolean,
        customAllowableShearMpa: Double?
    ): TorsionDesignResult? {
        val validation = validateTorsionInput(
            powerKw = powerKw,
            rpm = rpm,
            autoTorqueFromPower = autoTorqueFromPower,
            manualTorqueNm = manualTorqueNm,
            sectionType = sectionType,
            outerDiameterMm = outerDiameterMm,
            innerDiameterMm = innerDiameterMm,
            lengthMm = lengthMm,
            useCustomShearModulus = useCustomShearModulus,
            customShearModulusGpa = customShearModulusGpa,
            materialShearModulusGpa = materialShearModulusGpa,
            targetSafetyFactor = targetSafetyFactor,
            useCustomAllowableShear = useCustomAllowableShear,
            customAllowableShearMpa = customAllowableShearMpa,
            materialYieldStrengthMpa = materialYieldStrengthMpa
        )
        if (!validation.isValid) return null

        val pKw = (powerKw ?: 0.0).coerceAtLeast(0.0)
        val nRpm = (rpm ?: 0.0).coerceAtLeast(0.0)
        val torqueNm = if (autoTorqueFromPower) {
            9550.0 * pKw / nRpm
        } else {
            manualTorqueNm!!
        }
        val torqueNmm = torqueNm * 1000.0

        val dOuter = outerDiameterMm!!
        val dInner = if (sectionType == TorsionSectionType.HOLLOW) innerDiameterMm!! else 0.0
        val lenMm = lengthMm!!
        val gGpa = if (useCustomShearModulus) customShearModulusGpa!! else materialShearModulusGpa!!
        val sTarget = targetSafetyFactor!!

        val shearYieldMpa = materialYieldStrengthMpa?.takeIf { it > 0.0 }?.let { it / sqrt(3.0) }
        val allowableShearMpa = if (useCustomAllowableShear) {
            customAllowableShearMpa!!
        } else {
            shearYieldMpa!! / sTarget
        }

        // Cross-section properties (Dolu vs İçi Boş)
        val areaMm2: Double
        val polarJmm4: Double
        val polarWpMm3: Double
        if (sectionType == TorsionSectionType.SOLID) {
            areaMm2 = PI * dOuter.pow(2) / 4.0
            polarJmm4 = PI * dOuter.pow(4) / 32.0
            polarWpMm3 = PI * dOuter.pow(3) / 16.0
        } else {
            areaMm2 = PI * (dOuter.pow(2) - dInner.pow(2)) / 4.0
            polarJmm4 = PI * (dOuter.pow(4) - dInner.pow(4)) / 32.0
            polarWpMm3 = polarJmm4 / (dOuter / 2.0)
        }
        val polarJm4 = polarJmm4 * 1e-12

        // Shear stress: τ = T * (D/2) / J = T_Nmm / Wp (MPa)
        val tauMpa = torqueNmm / polarWpMm3

        // Twist angle: θ = T * L / (G * J)
        // T in N·mm (= torqueNm * 1000), L in mm, G in N/mm² (= gGpa * 1000), J in mm⁴
        val twistRad = (torqueNmm * lenMm) / ((gGpa * 1000.0) * polarJmm4)
        val twistDeg = Math.toDegrees(twistRad)
        val lengthMeters = lenMm / 1000.0
        val twistDegPerM = twistDeg / lengthMeters
        val twistRadPerM = twistRad / lengthMeters

        // Required minimum outer diameter (d_min) at τ_em
        val solidDMin = ((16.0 * torqueNmm) / (PI * allowableShearMpa)).pow(1.0 / 3.0)
        val reqMinDiaMm = if (sectionType == TorsionSectionType.SOLID) {
            solidDMin
        } else {
            // Solve 16 * T_Nmm * D / (π * (D⁴ - d_iç⁴)) = τ_em for D > d_iç (strictly decreasing in D)
            var low = dInner + 1e-6
            var high = maxOf(dInner * 2.0, solidDMin * 1.5, dInner + 10.0)
            while ((16.0 * torqueNmm * high) / (PI * (high.pow(4) - dInner.pow(4))) > allowableShearMpa) {
                high *= 2.0
                if (high > 1e6) break
            }
            repeat(64) {
                val mid = 0.5 * (low + high)
                val tauMid = (16.0 * torqueNmm * mid) / (PI * (mid.pow(4) - dInner.pow(4)))
                if (tauMid > allowableShearMpa) {
                    low = mid
                } else {
                    high = mid
                }
            }
            0.5 * (low + high)
        }
        val recStdDiaMm = standardShaftDiametersMm.firstOrNull { it >= reqMinDiaMm }
            ?: (kotlin.math.ceil(reqMinDiaMm / 10.0) * 10.0)

        // Safety factor: τ_akma / τ (when material Re verified) or τ_em / τ * S_hedef fallback
        val calcSafety = if (shearYieldMpa != null) {
            shearYieldMpa / tauMpa.coerceAtLeast(1e-9)
        } else {
            (allowableShearMpa / tauMpa.coerceAtLeast(1e-9)) * sTarget
        }
        val stressRatio = tauMpa / allowableShearMpa.coerceAtLeast(1e-9)

        val isStressSafe = tauMpa <= allowableShearMpa + 1e-6
        val isSafetySafe = if (useCustomAllowableShear) {
            isStressSafe
        } else {
            calcSafety >= sTarget - 1e-4
        }
        val isSuitable = isStressSafe && isSafetySafe

        val suitabilityText = if (isSuitable) "UYGUN" else "YETERSİZ"
        val suitabilityReason = when {
            isSuitable && twistDegPerM > 1.0 ->
                "Gerilme sınırı içinde (τ ≤ τ_em), ancak burulma açısı ${String.format(Locale.US, "%.2f", twistDegPerM)} °/m (> 1.0 °/m rijitlik kontrolü önerilir)."
            isSuitable ->
                "Burulma kayma gerilmesi izin verilen sınırın altında (τ = ${String.format(Locale.US, "%.2f", tauMpa)} ≤ ${String.format(Locale.US, "%.2f", allowableShearMpa)} MPa)."
            else ->
                "Burulma kayma gerilmesi izin verilen sınırı aşıyor (τ = ${String.format(Locale.US, "%.2f", tauMpa)} > ${String.format(Locale.US, "%.2f", allowableShearMpa)} MPa). Çapı en az ${String.format(Locale.US, "%.2f", reqMinDiaMm)} mm yapınız."
        }

        val steps = buildList {
            if (autoTorqueFromPower) {
                add("1. Tork Hesabı: T = 9550 × P / n = 9550 × ${String.format(Locale.US, "%.2f", pKw)} / ${String.format(Locale.US, "%.0f", nRpm)} = ${String.format(Locale.US, "%.2f", torqueNm)} N·m (${String.format(Locale.US, "%.0f", torqueNmm)} N·mm)")
            } else {
                add("1. Tanımlı Tork: T = ${String.format(Locale.US, "%.2f", torqueNm)} N·m (${String.format(Locale.US, "%.0f", torqueNmm)} N·mm)")
            }
            if (sectionType == TorsionSectionType.SOLID) {
                add("2. Kutupsal Atalet Momenti (Dolu Mil): J = π·d⁴ / 32 = π × ${String.format(Locale.US, "%.2f", dOuter)}⁴ / 32 = ${String.format(Locale.US, "%.1f", polarJmm4)} mm⁴")
                add("3. Burulma Direnç Momenti: Wp = π·d³ / 16 = ${String.format(Locale.US, "%.1f", polarWpMm3)} mm³")
                add("4. Burulma Kayma Gerilmesi: τ = 16·T / (π·d³) = ${String.format(Locale.US, "%.2f", tauMpa)} MPa")
            } else {
                add("2. Kutupsal Atalet Momenti (İçi Boş Mil): J = π·(D⁴ − d_iç⁴) / 32 = π × (${String.format(Locale.US, "%.2f", dOuter)}⁴ − ${String.format(Locale.US, "%.2f", dInner)}⁴) / 32 = ${String.format(Locale.US, "%.1f", polarJmm4)} mm⁴")
                add("3. Burulma Direnç Momenti: Wp = J / (D/2) = ${String.format(Locale.US, "%.1f", polarWpMm3)} mm³")
                add("4. Burulma Kayma Gerilmesi: τ = T·(D/2) / J = ${String.format(Locale.US, "%.2f", tauMpa)} MPa")
            }
            add("5. Burulma Açısı: θ = T·L / (G·J) = ${String.format(Locale.US, "%.5f", twistRad)} rad = ${String.format(Locale.US, "%.3f", twistDeg)}° (${String.format(Locale.US, "%.3f", twistDegPerM)} °/m)")
            add("6. Minimum Çap ve Kontrol: d_min = ${String.format(Locale.US, "%.2f", reqMinDiaMm)} mm | τ = ${String.format(Locale.US, "%.2f", tauMpa)} MPa vs τ_em = ${String.format(Locale.US, "%.2f", allowableShearMpa)} MPa → $suitabilityText")
        }

        return TorsionDesignResult(
            autoTorqueFromPower = autoTorqueFromPower,
            powerKw = pKw,
            rpm = nRpm,
            torqueNm = torqueNm,
            sectionType = sectionType,
            outerDiameterMm = dOuter,
            innerDiameterMm = dInner,
            lengthMm = lenMm,
            materialId = materialId,
            materialName = materialName,
            materialNorm = materialNorm,
            yieldStrengthMpa = materialYieldStrengthMpa,
            shearYieldStressMpa = shearYieldMpa,
            shearModulusGpa = gGpa,
            targetSafetyFactor = sTarget,
            allowableShearStressMpa = allowableShearMpa,
            useCustomAllowableShear = useCustomAllowableShear,
            crossSectionAreaMm2 = areaMm2,
            polarInertiaMm4 = polarJmm4,
            polarInertiaM4 = polarJm4,
            polarSectionModulusMm3 = polarWpMm3,
            shearStressMpa = tauMpa,
            twistAngleRad = twistRad,
            twistAngleDeg = twistDeg,
            twistAngleDegPerMeter = twistDegPerM,
            twistAngleRadPerMeter = twistRadPerM,
            requiredMinDiameterMm = reqMinDiaMm,
            recommendedStandardDiameterMm = recStdDiaMm,
            calculatedSafetyFactor = calcSafety,
            stressUtilizationRatio = stressRatio,
            isStressSafe = isStressSafe,
            isSafetyFactorSafe = isSafetySafe,
            isSuitable = isSuitable,
            suitabilityText = suitabilityText,
            suitabilityReason = suitabilityReason,
            formulaSteps = steps
        )
    }

    // =========================================================================
    // P4.8: EĞİLME HESAPLAMA MOTORU (SABİT / KADEMELİ MİL, NOKTASAL / YAYILI YÜK)
    // =========================================================================

    enum class BendingSupportType(
        val labelTr: String,
        val shortLabelTr: String,
        val requiresTwoBearings: Boolean
    ) {
        SIMPLY_SUPPORTED("İki Yataklı (Basit Mesnet)", "İki Yataklı (Basit)", true),
        FIXED_FIXED("İki Uçtan Ankastre Mesnet", "Ankastre – Ankastre", true),
        CANTILEVER("Konsol (Tek Uç Ankastre)", "Konsol (Ankastre)", false)
    }

    enum class BendingLoadType(val labelTr: String, val shortLabelTr: String) {
        POINT("Noktasal Yük (F)", "Noktasal Yük"),
        UNIFORM("Yayılı Yük (q)", "Yayılı Yük")
    }

    enum class BendingForceUnit(val symbol: String, val factorToN: Double) {
        NEWTON("N", 1.0),
        KILONEWTON("kN", 1000.0)
    }

    enum class BendingLengthUnit(val symbol: String, val factorToMm: Double) {
        MM("mm", 1.0),
        METER("m", 1000.0)
    }

    enum class BendingElasticUnit(val symbol: String, val factorToGpa: Double) {
        GPA("GPa", 1.0),
        MPA("MPa", 0.001)
    }

    fun convertForceToNewton(value: Double, unit: BendingForceUnit): Double = value * unit.factorToN

    fun convertNewtonToForceUnit(forceN: Double, unit: BendingForceUnit): Double = forceN / unit.factorToN

    fun convertLengthToMm(value: Double, unit: BendingLengthUnit): Double = value * unit.factorToMm

    fun convertMmToLengthUnit(lengthMm: Double, unit: BendingLengthUnit): Double = lengthMm / unit.factorToMm

    fun convertElasticToGpa(value: Double, unit: BendingElasticUnit): Double = value * unit.factorToGpa

    fun convertGpaToElasticUnit(elasticGpa: Double, unit: BendingElasticUnit): Double = elasticGpa / unit.factorToGpa

    data class BendingShaftSection(
        val id: String,
        val diameterMm: Double,
        val lengthMm: Double,
        val description: String = ""
    ) {
        val momentOfInertiaMm4: Double
            get() = PI * diameterMm.pow(4) / 64.0

        val sectionModulusMm3: Double
            get() = PI * diameterMm.pow(3) / 32.0
    }

    fun defaultBendingSteppedSections(): List<BendingShaftSection> = listOf(
        BendingShaftSection(id = "bsec_1", diameterMm = 40.0, lengthMm = 250.0, description = "Sol yatak kademesi"),
        BendingShaftSection(id = "bsec_2", diameterMm = 55.0, lengthMm = 500.0, description = "Ana yükleme gövdesi"),
        BendingShaftSection(id = "bsec_3", diameterMm = 40.0, lengthMm = 250.0, description = "Sağ yatak kademesi")
    )

    data class BendingDesignInput(
        val materialId: String = "c45",
        val isStepped: Boolean = false,
        val uniformDiameterMm: Double = 50.0,
        val uniformLengthMm: Double = 1000.0,
        val sections: List<BendingShaftSection> = defaultBendingSteppedSections(),
        val supportType: BendingSupportType = BendingSupportType.SIMPLY_SUPPORTED,
        val bearingAPosMm: Double = 0.0,
        val bearingBPosMm: Double = 1000.0,
        val loadType: BendingLoadType = BendingLoadType.POINT,
        val forceN: Double = 5000.0,
        val loadPositionMm: Double = 500.0,
        val useCustomElasticModulus: Boolean = false,
        val customElasticModulusGpa: Double = 210.0,
        val targetSafetyFactor: Double = 2.0,
        val useCustomAllowableBending: Boolean = false,
        val customAllowableBendingMpa: Double = 185.0
    ) {
        fun activeSections(): List<BendingShaftSection> = if (isStepped) {
            sections
        } else {
            listOf(
                BendingShaftSection(
                    id = "uniform",
                    diameterMm = uniformDiameterMm,
                    lengthMm = uniformLengthMm,
                    description = "Sabit çaplı mil"
                )
            )
        }

        val totalLengthMm: Double
            get() = activeSections().sumOf { it.lengthMm.coerceAtLeast(0.0) }
    }

    data class BendingValidationResult(
        val errors: List<String> = emptyList(),
        val materialError: Boolean = false,
        val elasticModulusError: Boolean = false,
        val diameterError: Boolean = false,
        val lengthError: Boolean = false,
        val bearingPosError: Boolean = false,
        val forceError: Boolean = false,
        val loadPositionError: Boolean = false,
        val safetyFactorError: Boolean = false,
        val allowableBendingError: Boolean = false,
        val steppedGeometryError: Boolean = false
    ) {
        val isValid: Boolean get() = errors.isEmpty()
    }

    data class BendingSectionCheck(
        val index: Int,
        val description: String,
        val startMm: Double,
        val endMm: Double,
        val diameterMm: Double,
        val lengthMm: Double,
        val momentOfInertiaMm4: Double,
        val sectionModulusMm3: Double,
        val localMaxMomentNmm: Double,
        val bendingStressMpa: Double,
        val requiredMinDiameterMm: Double,
        val safetyFactor: Double,
        val isSafe: Boolean
    )

    data class BendingCurveSample(
        val xMm: Double,
        val momentNmm: Double,
        val deflectionMm: Double,
        val slopeRad: Double
    )

    data class BendingDesignResult(
        val input: BendingDesignInput,
        val materialName: String,
        val materialNorm: String,
        val yieldStrengthMpa: Double?,
        val elasticModulusGpa: Double,
        val totalLengthMm: Double,
        val bearingSpanMm: Double,
        val loadSpanMm: Double,
        val loadIntensityNPerMm: Double,
        val reactionAN: Double,
        val reactionBN: Double,
        val maxMomentNmm: Double,
        val maxMomentNm: Double,
        val maxMomentLocationMm: Double,
        val momentOfInertiaMm4: Double,
        val sectionModulusMm3: Double,
        val governingDiameterMm: Double,
        val minDiameterInShaftMm: Double,
        val maxDiameterInShaftMm: Double,
        val maxBendingStressMpa: Double,
        val maxDeflectionMm: Double,
        val maxDeflectionLocationMm: Double,
        val allowableDeflectionMm: Double,
        val maxSlopeRad: Double,
        val maxSlopeDeg: Double,
        val requiredMinDiameterMm: Double,
        val recommendedStandardDiameterMm: Double,
        val allowableBendingStressMpa: Double,
        val targetSafetyFactor: Double,
        val calculatedSafetyFactor: Double,
        val useCustomAllowableBending: Boolean,
        val isStressSafe: Boolean,
        val isDeflectionSafe: Boolean,
        val isSafetyFactorSafe: Boolean,
        val isDiameterSafe: Boolean,
        val isSuitable: Boolean,
        val suitabilityText: String,
        val suitabilityReason: String,
        val isMidspanSimplySupportedPointCase: Boolean,
        val formulaEquationSummary: String,
        val steppedChecks: List<BendingSectionCheck>,
        val curveSamples: List<BendingCurveSample>,
        val formulaSteps: List<String>,
        val evaluationNotes: List<String>,
        val assumptions: List<String>
    )

    fun validateBendingInput(
        input: BendingDesignInput,
        materialElasticModulusGpa: Double?,
        materialYieldStrengthMpa: Double?
    ): BendingValidationResult {
        val errors = mutableListOf<String>()

        val resolvedE = if (input.useCustomElasticModulus) input.customElasticModulusGpa else materialElasticModulusGpa
        val elasticErr = resolvedE == null || !resolvedE.isFinite() || resolvedE <= 0.0
        if (elasticErr) {
            errors.add(
                if (input.useCustomElasticModulus) "Elastisite modülü (E) sıfırdan büyük geçerli bir sayı olmalıdır."
                else "Seçili malzemenin doğrulanmış elastisite modülü (E) eksik; özel E değeri giriniz."
            )
        }

        val matErr = !input.useCustomAllowableBending &&
            (materialYieldStrengthMpa == null || !materialYieldStrengthMpa.isFinite() || materialYieldStrengthMpa <= 0.0)
        if (matErr) {
            errors.add("Seçili malzemenin doğrulanmış akma dayanımı (Re) eksik; özel σ_em giriniz.")
        }

        val sections = input.activeSections()
        var diaErr = false
        var lenErr = false
        var steppedErr = false
        if (sections.isEmpty()) {
            steppedErr = true
            errors.add("En az bir mil bölümü tanımlanmalıdır.")
        } else if (!input.isStepped) {
            val sec = sections.first()
            if (!sec.diameterMm.isFinite() || sec.diameterMm <= 0.0) {
                diaErr = true
                errors.add("Mil çapı (d) sıfırdan büyük olmalıdır.")
            }
            if (!sec.lengthMm.isFinite() || sec.lengthMm <= 0.0) {
                lenErr = true
                errors.add("Mil uzunluğu (L) sıfırdan büyük olmalıdır.")
            }
        } else {
            sections.forEachIndexed { idx, sec ->
                if (!sec.diameterMm.isFinite() || sec.diameterMm <= 0.0) {
                    steppedErr = true
                    diaErr = true
                    errors.add("Kademe ${idx + 1} çapı sıfırdan büyük olmalıdır.")
                }
                if (!sec.lengthMm.isFinite() || sec.lengthMm <= 0.0) {
                    steppedErr = true
                    lenErr = true
                    errors.add("Kademe ${idx + 1} uzunluğu sıfırdan büyük olmalıdır.")
                }
            }
        }

        val totalL = sections.sumOf { it.lengthMm.coerceAtLeast(0.0) }
        var bearingErr = false
        if (totalL > 0.0) {
            if (!input.bearingAPosMm.isFinite() || input.bearingAPosMm < 0.0 || input.bearingAPosMm > totalL) {
                bearingErr = true
                errors.add("A yatağı konumu 0 ile toplam mil uzunluğu (${totalL.toInt()} mm) arasında olmalıdır.")
            }
            if (input.supportType.requiresTwoBearings) {
                if (!input.bearingBPosMm.isFinite() || input.bearingBPosMm < 0.0 || input.bearingBPosMm > totalL) {
                    bearingErr = true
                    errors.add("B yatağı konumu 0 ile toplam mil uzunluğu (${totalL.toInt()} mm) arasında olmalıdır.")
                } else if (input.bearingBPosMm - input.bearingAPosMm < 10.0) {
                    bearingErr = true
                    errors.add("Mesnetler arası mesafe (xB − xA) en az 10 mm olmalıdır.")
                }
            } else {
                if (input.bearingAPosMm >= totalL - 10.0) {
                    bearingErr = true
                    errors.add("Konsol mesnette A ankastre konumu sağ uçtan en az 10 mm içeride olmalıdır.")
                }
            }
        }

        val forceErr = !input.forceN.isFinite() || input.forceN <= 0.0
        if (forceErr) {
            errors.add("Kuvvet büyüklüğü (F) sıfırdan büyük olmalıdır.")
        }

        val loadPosErr = input.loadType == BendingLoadType.POINT && totalL > 0.0 && (
            !input.loadPositionMm.isFinite() ||
                input.loadPositionMm < 0.0 ||
                input.loadPositionMm > totalL ||
                (input.supportType == BendingSupportType.CANTILEVER && abs(input.loadPositionMm - input.bearingAPosMm) < 1e-6)
            )
        if (loadPosErr) {
            errors.add(
                if (input.supportType == BendingSupportType.CANTILEVER && abs(input.loadPositionMm - input.bearingAPosMm) < 1e-6) {
                    "Konsol mesnette noktasal yük, ankastre mesnet (xA) dışında uygulanmalıdır."
                } else {
                    "Kuvvet uygulama konumu 0 ile ${totalL.toInt()} mm arasında olmalıdır."
                }
            )
        }

        val safetyErr = !input.targetSafetyFactor.isFinite() || input.targetSafetyFactor < 1.0
        if (safetyErr) {
            errors.add("Emniyet katsayısı (S) en az 1.00 olmalıdır.")
        }

        val allowErr = input.useCustomAllowableBending &&
            (!input.customAllowableBendingMpa.isFinite() || input.customAllowableBendingMpa <= 0.0)
        if (allowErr) {
            errors.add("İzin verilen eğilme gerilmesi (σ_em) sıfırdan büyük olmalıdır.")
        }

        return BendingValidationResult(
            errors = errors,
            materialError = matErr,
            elasticModulusError = elasticErr,
            diameterError = diaErr,
            lengthError = lenErr,
            bearingPosError = bearingErr,
            forceError = forceErr,
            loadPositionError = loadPosErr,
            safetyFactorError = safetyErr,
            allowableBendingError = allowErr,
            steppedGeometryError = steppedErr
        )
    }

    fun calculateBendingDesign(
        input: BendingDesignInput,
        materialName: String,
        materialNorm: String,
        materialElasticModulusGpa: Double?,
        materialYieldStrengthMpa: Double?
    ): BendingDesignResult? {
        val validation = validateBendingInput(input, materialElasticModulusGpa, materialYieldStrengthMpa)
        if (!validation.isValid) return null

        val eGpa = if (input.useCustomElasticModulus) input.customElasticModulusGpa else materialElasticModulusGpa!!
        val eMpa = eGpa * 1000.0
        val sTarget = input.targetSafetyFactor
        val verifiedRe = materialYieldStrengthMpa?.takeIf { it.isFinite() && it > 0.0 }
        val allowableBendingMpa = if (input.useCustomAllowableBending) {
            input.customAllowableBendingMpa
        } else {
            verifiedRe!! / sTarget
        }

        val activeSections = input.activeSections()
        val totalL = activeSections.sumOf { it.lengthMm }
        val xA = input.bearingAPosMm
        val xB = if (input.supportType.requiresTwoBearings) input.bearingBPosMm else totalL
        val bearingSpanMm = if (input.supportType.requiresTwoBearings) (xB - xA) else (totalL - xA)
        val forceN = input.forceN

        // Active uniform load span: [xA, xB] for 2-bearing or [xA, totalL] for cantilever
        val loadSpanStart = xA
        val loadSpanEnd = if (input.supportType.requiresTwoBearings) xB else totalL
        val loadSpanMm = (loadSpanEnd - loadSpanStart).coerceAtLeast(1.0)
        val uniformQ = if (input.loadType == BendingLoadType.UNIFORM) forceN / loadSpanMm else 0.0

        // Build section intervals along 0..totalL
        var cursorMm = 0.0
        data class SecSpan(val idx: Int, val sec: BendingShaftSection, val start: Double, val end: Double)
        val secSpans = activeSections.mapIndexed { idx, sec ->
            val st = cursorMm
            val en = cursorMm + sec.lengthMm
            cursorMm = en
            SecSpan(idx + 1, sec, st, en)
        }

        fun inertiaAt(x: Double): Double {
            val sp = secSpans.firstOrNull { x <= it.end + 1e-9 } ?: secSpans.last()
            return sp.sec.momentOfInertiaMm4
        }

        // Discretize shaft with N = 240 segments for general Euler-Bernoulli Moment / Slope / Deflection curves
        val segCount = 240
        val dx = totalL / segCount
        val xNodes = DoubleArray(segCount + 1) { i -> i * dx }
        val xMid = DoubleArray(segCount) { i -> (i + 0.5) * dx }
        val eiMid = DoubleArray(segCount) { i -> eMpa * inertiaAt(xMid[i]) }

        // Static reactions and analytical moment function M(x) at any x in [0..totalL]
        val reactionA: Double
        val reactionB: Double
        val momentAtNode = DoubleArray(segCount + 1)

        when (input.supportType) {
            BendingSupportType.SIMPLY_SUPPORTED -> {
                if (input.loadType == BendingLoadType.POINT) {
                    val xf = input.loadPositionMm
                    reactionB = forceN * (xf - xA) / bearingSpanMm
                    reactionA = forceN - reactionB
                    for (i in 0..segCount) {
                        val x = xNodes[i]
                        var m = 0.0
                        if (x > xA) m += reactionA * (x - xA)
                        if (x > xB) m += reactionB * (x - xB)
                        if (x > xf) m -= forceN * (x - xf)
                        momentAtNode[i] = m
                    }
                } else {
                    reactionA = 0.5 * forceN
                    reactionB = 0.5 * forceN
                    for (i in 0..segCount) {
                        val x = xNodes[i]
                        momentAtNode[i] = if (x in xA..xB) {
                            val u = x - xA
                            reactionA * u - 0.5 * uniformQ * u * u
                        } else 0.0
                    }
                }
            }

            BendingSupportType.CANTILEVER -> {
                reactionA = forceN
                reactionB = 0.0
                if (input.loadType == BendingLoadType.POINT) {
                    val xf = input.loadPositionMm
                    for (i in 0..segCount) {
                        val x = xNodes[i]
                        momentAtNode[i] = when {
                            xf >= xA && x in xA..xf -> -forceN * (xf - x)
                            xf < xA && x in xf..xA -> -forceN * (x - xf)
                            else -> 0.0
                        }
                    }
                } else {
                    for (i in 0..segCount) {
                        val x = xNodes[i]
                        momentAtNode[i] = if (x >= xA) {
                            val rem = (totalL - x).coerceAtLeast(0.0)
                            -0.5 * uniformQ * rem * rem
                        } else 0.0
                    }
                }
            }

            BendingSupportType.FIXED_FIXED -> {
                // Base statically determinate interior moment M0(x) + 2x2 flexibility solve for Ma, Mb
                fun baseMoment(x: Double): Double {
                    return if (input.loadType == BendingLoadType.POINT) {
                        val xf = input.loadPositionMm
                        when {
                            x < xA && xf < xA -> if (x >= xf) -forceN * (x - xf) else 0.0
                            x > xB && xf > xB -> if (x <= xf) -forceN * (xf - x) else 0.0
                            x in xA..xB -> {
                                val rBi = if (xf in xA..xB) forceN * (xf - xA) / bearingSpanMm else 0.0
                                val rAi = if (xf in xA..xB) forceN - rBi else 0.0
                                var m = rAi * (x - xA)
                                if (xf in xA..xB && x > xf) m -= forceN * (x - xf)
                                m
                            }
                            else -> 0.0
                        }
                    } else {
                        if (x in xA..xB) {
                            val u = x - xA
                            0.5 * forceN * u - 0.5 * uniformQ * u * u
                        } else 0.0
                    }
                }

                var a11 = 0.0
                var a12 = 0.0
                var a22 = 0.0
                var b1 = 0.0
                var b2 = 0.0
                for (i in 0 until segCount) {
                    val x = xMid[i]
                    if (x in xA..xB) {
                        val m0 = baseMoment(x)
                        val t = ((x - xA) / bearingSpanMm).coerceIn(0.0, 1.0)
                        val omt = 1.0 - t
                        val invEiDx = dx / eiMid[i]
                        a11 += omt * omt * invEiDx
                        a12 += omt * t * invEiDx
                        a22 += t * t * invEiDx
                        b1 -= m0 * omt * invEiDx
                        b2 -= m0 * t * invEiDx
                    }
                }
                val det = a11 * a22 - a12 * a12
                val mEndA = if (abs(det) > 1e-24) (b1 * a22 - b2 * a12) / det else 0.0
                val mEndB = if (abs(det) > 1e-24) (a11 * b2 - a12 * b1) / det else 0.0

                val xf = input.loadPositionMm
                if (input.loadType == BendingLoadType.POINT) {
                    if (xf in xA..xB) {
                        val rBi0 = forceN * (xf - xA) / bearingSpanMm
                        val rAi0 = forceN - rBi0
                        reactionA = rAi0 - (mEndB - mEndA) / bearingSpanMm
                        reactionB = forceN - reactionA
                    } else if (xf < xA) {
                        reactionA = forceN
                        reactionB = 0.0
                    } else {
                        reactionA = 0.0
                        reactionB = forceN
                    }
                } else {
                    reactionA = 0.5 * forceN - (mEndB - mEndA) / bearingSpanMm
                    reactionB = forceN - reactionA
                }

                for (i in 0..segCount) {
                    val x = xNodes[i]
                    momentAtNode[i] = if (x in xA..xB) {
                        val t = ((x - xA) / bearingSpanMm).coerceIn(0.0, 1.0)
                        baseMoment(x) + mEndA * (1.0 - t) + mEndB * t
                    } else {
                        baseMoment(x)
                    }
                }
            }
        }

        // Helper to evaluate analytical moment at arbitrary x (for exact peak at xf & stepped section boundaries)
        fun evalMomentAt(xTarget: Double): Double {
            val f = (xTarget / dx).coerceIn(0.0, segCount.toDouble())
            val i0 = kotlin.math.floor(f).toInt().coerceIn(0, segCount)
            val i1 = (i0 + 1).coerceIn(0, segCount)
            val t = f - i0
            // Note: for point load on SIMPLY_SUPPORTED / FIXED_FIXED, compute exact peak if target == xf
            if (input.loadType == BendingLoadType.POINT && abs(xTarget - input.loadPositionMm) < 1e-6) {
                return when (input.supportType) {
                    BendingSupportType.SIMPLY_SUPPORTED -> {
                        var m = 0.0
                        if (xTarget > xA) m += reactionA * (xTarget - xA)
                        if (xTarget > xB) m += reactionB * (xTarget - xB)
                        m
                    }
                    BendingSupportType.CANTILEVER -> if (xTarget <= xA) 0.0 else -forceN * (input.loadPositionMm - xTarget)
                    BendingSupportType.FIXED_FIXED -> {
                        if (xTarget in xA..xB) {
                            val a = xTarget - xA
                            val b = xB - xTarget
                            if (!input.isStepped) {
                                2.0 * forceN * a * a * b * b / bearingSpanMm.pow(3)
                            } else {
                                momentAtNode[i0] * (1.0 - t) + momentAtNode[i1] * t
                            }
                        } else 0.0
                    }
                }
            }
            return momentAtNode[i0] * (1.0 - t) + momentAtNode[i1] * t
        }

        // Integrate curvature kappa = -M / (E*I) so downward positive load yields downward (positive magnitude) sag curve
        val slopeAtNode = DoubleArray(segCount + 1)
        val deflAtNode = DoubleArray(segCount + 1)

        when (input.supportType) {
            BendingSupportType.SIMPLY_SUPPORTED -> {
                val rawSlope = DoubleArray(segCount + 1)
                val rawU = DoubleArray(segCount + 1)
                for (i in 0 until segCount) {
                    val k0 = momentAtNode[i] / eiMid[i]
                    val k1 = momentAtNode[i + 1] / eiMid[i]
                    val kAvg = 0.5 * (k0 + k1)
                    rawSlope[i + 1] = rawSlope[i] + kAvg * dx
                    rawU[i + 1] = rawU[i] + 0.5 * (rawSlope[i] + rawSlope[i + 1]) * dx
                }
                fun interpU(xt: Double): Double {
                    val f = (xt / dx).coerceIn(0.0, segCount.toDouble())
                    val i0 = kotlin.math.floor(f).toInt().coerceIn(0, segCount)
                    val i1 = (i0 + 1).coerceIn(0, segCount)
                    val t = f - i0
                    return rawU[i0] * (1.0 - t) + rawU[i1] * t
                }
                val uA = interpU(xA)
                val uB = interpU(xB)
                val c1 = -(uB - uA) / bearingSpanMm
                val c0 = -uA - c1 * xA
                for (i in 0..segCount) {
                    // Notice: positive moment bends downward so rawU is upward-concave; negate so downward sag is positive for curve display
                    val v = -(rawU[i] + c0 + c1 * xNodes[i])
                    deflAtNode[i] = v
                    slopeAtNode[i] = -(rawSlope[i] + c1)
                }
            }

            BendingSupportType.CANTILEVER -> {
                // Zero slope & zero deflection at x = xA
                val aIdx = kotlin.math.round(xA / dx).toInt().coerceIn(0, segCount)
                for (i in aIdx until segCount) {
                    val k0 = -momentAtNode[i] / eiMid[i]
                    val k1 = -momentAtNode[i + 1] / eiMid[i]
                    slopeAtNode[i + 1] = slopeAtNode[i] + 0.5 * (k0 + k1) * dx
                    deflAtNode[i + 1] = deflAtNode[i] + 0.5 * (slopeAtNode[i] + slopeAtNode[i + 1]) * dx
                }
                for (i in aIdx downTo 1) {
                    val k0 = -momentAtNode[i] / eiMid[i - 1]
                    val k1 = -momentAtNode[i - 1] / eiMid[i - 1]
                    slopeAtNode[i - 1] = slopeAtNode[i] - 0.5 * (k0 + k1) * dx
                    deflAtNode[i - 1] = deflAtNode[i] - 0.5 * (slopeAtNode[i] + slopeAtNode[i - 1]) * dx
                }
            }

            BendingSupportType.FIXED_FIXED -> {
                val aIdx = kotlin.math.round(xA / dx).toInt().coerceIn(0, segCount)
                val bIdx = kotlin.math.round(xB / dx).toInt().coerceIn(aIdx + 1, segCount)
                for (i in aIdx until bIdx) {
                    val k0 = -momentAtNode[i] / eiMid[i]
                    val k1 = -momentAtNode[i + 1] / eiMid[i]
                    slopeAtNode[i + 1] = slopeAtNode[i] + 0.5 * (k0 + k1) * dx
                    deflAtNode[i + 1] = deflAtNode[i] + 0.5 * (slopeAtNode[i] + slopeAtNode[i + 1]) * dx
                }
                // Enforce linear drift correction if discretization residual exists at xB
                val driftEnd = deflAtNode[bIdx]
                val spanIdx = (bIdx - aIdx).coerceAtLeast(1)
                for (i in aIdx..bIdx) {
                    val frac = (i - aIdx).toDouble() / spanIdx
                    deflAtNode[i] -= driftEnd * frac
                    slopeAtNode[i] -= driftEnd / bearingSpanMm
                }
                // Overhangs (left of xA, right of xB) start with zero slope/deflection at clamp
                for (i in bIdx until segCount) {
                    val k0 = -momentAtNode[i] / eiMid[i]
                    val k1 = -momentAtNode[i + 1] / eiMid[i]
                    slopeAtNode[i + 1] = slopeAtNode[i] + 0.5 * (k0 + k1) * dx
                    deflAtNode[i + 1] = deflAtNode[i] + 0.5 * (slopeAtNode[i] + slopeAtNode[i + 1]) * dx
                }
                for (i in aIdx downTo 1) {
                    val k0 = -momentAtNode[i] / eiMid[i - 1]
                    val k1 = -momentAtNode[i - 1] / eiMid[i - 1]
                    slopeAtNode[i - 1] = slopeAtNode[i] - 0.5 * (k0 + k1) * dx
                    deflAtNode[i - 1] = deflAtNode[i] - 0.5 * (slopeAtNode[i] + slopeAtNode[i - 1]) * dx
                }
            }
        }

        // Exact analytical override for constant-diameter interior main-span canonical formulas
        val loadInsideTwoBearing = input.supportType.requiresTwoBearings &&
            (input.loadType == BendingLoadType.UNIFORM || input.loadPositionMm in (xA - 1e-6)..(xB + 1e-6))
        val loadRightOfCantilever = input.supportType == BendingSupportType.CANTILEVER &&
            (input.loadType == BendingLoadType.UNIFORM || input.loadPositionMm >= xA - 1e-6)
        val isUniformConstMainSpan = !input.isStepped && (loadInsideTwoBearing || loadRightOfCantilever)

        val isMidspanSimplySupportedPointCase = input.supportType == BendingSupportType.SIMPLY_SUPPORTED &&
            input.loadType == BendingLoadType.POINT &&
            abs(input.loadPositionMm - 0.5 * (xA + xB)) <= 1e-3

        val numericMaxM = maxOf(
            momentAtNode.maxOf { abs(it) },
            abs(evalMomentAt(input.loadPositionMm))
        )
        var numericMaxMomentX = xNodes[momentAtNode.indices.maxByOrNull { abs(momentAtNode[it]) } ?: 0]
        if (input.loadType == BendingLoadType.POINT && abs(evalMomentAt(input.loadPositionMm)) >= numericMaxM - 1e-6) {
            numericMaxMomentX = input.loadPositionMm
        }
        val numericMaxDefl = deflAtNode.maxOf { abs(it) }
        val numericMaxDeflIdx = deflAtNode.indices.maxByOrNull { abs(deflAtNode[it]) } ?: 0
        val numericMaxDeflX = xNodes[numericMaxDeflIdx]
        val numericMaxSlope = slopeAtNode.maxOf { abs(it) }

        val maxMomentNmm: Double
        val maxMomentLocMm: Double
        val maxDeflectionMm: Double
        val maxDeflLocMm: Double
        val maxSlopeRad: Double

        if (isUniformConstMainSpan) {
            val iConst = activeSections.first().momentOfInertiaMm4
            val eiConst = eMpa * iConst
            when (input.supportType) {
                BendingSupportType.SIMPLY_SUPPORTED -> {
                    if (input.loadType == BendingLoadType.POINT) {
                        val a = (input.loadPositionMm - xA).coerceIn(0.0, bearingSpanMm)
                        val b = (xB - input.loadPositionMm).coerceIn(0.0, bearingSpanMm)
                        maxMomentNmm = forceN * a * b / bearingSpanMm
                        maxMomentLocMm = input.loadPositionMm
                        val l = bearingSpanMm
                        if (a >= b) {
                            maxDeflLocMm = xA + sqrt((l * l - b * b) / 3.0)
                            maxDeflectionMm = forceN * b * (l * l - b * b).pow(1.5) / (9.0 * sqrt(3.0) * eiConst * l)
                        } else {
                            maxDeflLocMm = xB - sqrt((l * l - a * a) / 3.0)
                            maxDeflectionMm = forceN * a * (l * l - a * a).pow(1.5) / (9.0 * sqrt(3.0) * eiConst * l)
                        }
                        val thA = forceN * a * b * (l + b) / (6.0 * eiConst * l)
                        val thB = forceN * a * b * (l + a) / (6.0 * eiConst * l)
                        maxSlopeRad = maxOf(thA, thB)
                    } else {
                        val l = bearingSpanMm
                        maxMomentNmm = forceN * l / 8.0
                        maxMomentLocMm = 0.5 * (xA + xB)
                        maxDeflectionMm = 5.0 * forceN * l.pow(3) / (384.0 * eiConst)
                        maxDeflLocMm = 0.5 * (xA + xB)
                        maxSlopeRad = forceN * l * l / (24.0 * eiConst)
                    }
                }

                BendingSupportType.CANTILEVER -> {
                    if (input.loadType == BendingLoadType.POINT) {
                        val a = (input.loadPositionMm - xA).coerceAtLeast(0.0)
                        val lEff = bearingSpanMm
                        maxMomentNmm = forceN * a
                        maxMomentLocMm = xA
                        maxDeflectionMm = forceN * a * a * (3.0 * lEff - a) / (6.0 * eiConst)
                        maxDeflLocMm = totalL
                        maxSlopeRad = forceN * a * a / (2.0 * eiConst)
                    } else {
                        val lEff = bearingSpanMm
                        maxMomentNmm = forceN * lEff / 2.0
                        maxMomentLocMm = xA
                        maxDeflectionMm = forceN * lEff.pow(3) / (8.0 * eiConst)
                        maxDeflLocMm = totalL
                        maxSlopeRad = forceN * lEff * lEff / (6.0 * eiConst)
                    }
                }

                BendingSupportType.FIXED_FIXED -> {
                    val l = bearingSpanMm
                    if (input.loadType == BendingLoadType.POINT) {
                        val a = (input.loadPositionMm - xA).coerceIn(0.0, l)
                        val b = (xB - input.loadPositionMm).coerceIn(0.0, l)
                        val mA = forceN * a * b * b / (l * l)
                        val mB = forceN * a * a * b / (l * l)
                        val mF = 2.0 * forceN * a * a * b * b / l.pow(3)
                        maxMomentNmm = maxOf(mA, mB, mF)
                        maxMomentLocMm = when {
                            mA >= mB && mA >= mF -> xA
                            mB >= mA && mB >= mF -> xB
                            else -> input.loadPositionMm
                        }
                        if (a >= b) {
                            maxDeflLocMm = xA + 2.0 * a * l / (3.0 * a + b)
                            maxDeflectionMm = 2.0 * forceN * a.pow(3) * b.pow(2) / (3.0 * eiConst * (3.0 * a + b).pow(2))
                        } else {
                            maxDeflLocMm = xB - 2.0 * b * l / (3.0 * b + a)
                            maxDeflectionMm = 2.0 * forceN * b.pow(3) * a.pow(2) / (3.0 * eiConst * (3.0 * b + a).pow(2))
                        }
                        maxSlopeRad = numericMaxSlope
                    } else {
                        maxMomentNmm = forceN * l / 12.0
                        maxMomentLocMm = xA
                        maxDeflectionMm = forceN * l.pow(3) / (384.0 * eiConst)
                        maxDeflLocMm = 0.5 * (xA + xB)
                        maxSlopeRad = numericMaxSlope
                    }
                }
            }
        } else {
            maxMomentNmm = numericMaxM
            maxMomentLocMm = numericMaxMomentX
            maxDeflectionMm = numericMaxDefl
            maxDeflLocMm = numericMaxDeflX
            maxSlopeRad = numericMaxSlope
        }

        // Per-section engineering check (handles both constant and stepped shafts accurately)
        val steppedChecks = secSpans.map { sp ->
            var localMaxM = 0.0
            for (i in 0..segCount) {
                val x = xNodes[i]
                if (x >= sp.start - 1e-6 && x <= sp.end + 1e-6) {
                    localMaxM = maxOf(localMaxM, abs(momentAtNode[i]))
                }
            }
            if (input.loadType == BendingLoadType.POINT &&
                input.loadPositionMm >= sp.start - 1e-6 &&
                input.loadPositionMm <= sp.end + 1e-6
            ) {
                localMaxM = maxOf(localMaxM, abs(evalMomentAt(input.loadPositionMm)))
            }
            localMaxM = maxOf(localMaxM, abs(evalMomentAt(sp.start)), abs(evalMomentAt(sp.end)))

            val iMm4 = sp.sec.momentOfInertiaMm4
            val wMm3 = sp.sec.sectionModulusMm3
            val sigma = localMaxM / wMm3
            val dMin = ((32.0 * localMaxM) / (PI * allowableBendingMpa)).pow(1.0 / 3.0)
            val sf = if (verifiedRe != null) {
                verifiedRe / sigma.coerceAtLeast(1e-9)
            } else {
                (allowableBendingMpa / sigma.coerceAtLeast(1e-9)) * sTarget
            }
            val secSafe = (sigma <= allowableBendingMpa + 1e-6) &&
                (sp.sec.diameterMm + 1e-6 >= dMin) &&
                (input.useCustomAllowableBending || sf >= sTarget - 1e-4)

            BendingSectionCheck(
                index = sp.idx,
                description = sp.sec.description.ifBlank { "Kademe ${sp.idx}" },
                startMm = sp.start,
                endMm = sp.end,
                diameterMm = sp.sec.diameterMm,
                lengthMm = sp.sec.lengthMm,
                momentOfInertiaMm4 = iMm4,
                sectionModulusMm3 = wMm3,
                localMaxMomentNmm = localMaxM,
                bendingStressMpa = sigma,
                requiredMinDiameterMm = dMin,
                safetyFactor = sf,
                isSafe = secSafe
            )
        }

        val governingSec = steppedChecks.maxByOrNull { it.bendingStressMpa } ?: steppedChecks.first()
        val maxBendingStressMpa = governingSec.bendingStressMpa
        val momentOfInertiaMm4 = governingSec.momentOfInertiaMm4
        val sectionModulusMm3 = governingSec.sectionModulusMm3
        val governingDiameterMm = governingSec.diameterMm
        val minDiaInShaft = activeSections.minOf { it.diameterMm }
        val maxDiaInShaft = activeSections.maxOf { it.diameterMm }

        val reqMinDiaGlobalMm = ((32.0 * maxMomentNmm) / (PI * allowableBendingMpa)).pow(1.0 / 3.0)
        val governingReqMinDiaMm = maxOf(reqMinDiaGlobalMm, steppedChecks.maxOf { it.requiredMinDiameterMm })
        val recStdDiaMm = selectNextStandardDiameter(governingReqMinDiaMm)

        val calculatedSafety = if (verifiedRe != null) {
            verifiedRe / maxBendingStressMpa.coerceAtLeast(1e-9)
        } else {
            (allowableBendingMpa / maxBendingStressMpa.coerceAtLeast(1e-9)) * sTarget
        }

        val maxSlopeDeg = Math.toDegrees(maxSlopeRad)
        val allowableDeflectionMm = bearingSpanMm / 500.0

        val isStressSafe = maxBendingStressMpa <= allowableBendingMpa + 1e-6
        val isDeflectionSafe = maxDeflectionMm <= allowableDeflectionMm + 1e-6
        val isSafetySafe = if (input.useCustomAllowableBending) {
            isStressSafe
        } else {
            calculatedSafety >= sTarget - 1e-4
        }
        val isDiameterSafe = steppedChecks.all { it.diameterMm + 1e-6 >= it.requiredMinDiameterMm } &&
            (!input.isStepped || governingDiameterMm + 1e-6 >= governingSec.requiredMinDiameterMm) &&
            (input.isStepped || governingDiameterMm + 1e-6 >= reqMinDiaGlobalMm)

        val isSuitable = isStressSafe && isDeflectionSafe && isSafetySafe && isDiameterSafe
        val suitabilityText = if (isSuitable) "UYGUN" else "YETERSİZ"

        val failedReasons = buildList {
            if (!isStressSafe) add("σ_maks (${String.format(Locale.US, "%.2f", maxBendingStressMpa)} MPa) > σ_em (${String.format(Locale.US, "%.2f", allowableBendingMpa)} MPa)")
            if (!isDeflectionSafe) add("δ_maks (${String.format(Locale.US, "%.3f", maxDeflectionMm)} mm) > L/500 (${String.format(Locale.US, "%.3f", allowableDeflectionMm)} mm)")
            if (!isSafetySafe) add("Emniyet katsayısı (S_hesap = ${String.format(Locale.US, "%.2f", calculatedSafety)}) < S_hedef (${String.format(Locale.US, "%.2f", sTarget)})")
            if (!isDiameterSafe) add("Seçilen çap (Ø${String.format(Locale.US, "%.1f", governingDiameterMm)} mm) < d_min (${String.format(Locale.US, "%.2f", governingSec.requiredMinDiameterMm)} mm)")
        }

        val suitabilityReason = if (isSuitable) {
            "Eğilme gerilmesi (σ = ${String.format(Locale.US, "%.2f", maxBendingStressMpa)} ≤ ${String.format(Locale.US, "%.2f", allowableBendingMpa)} MPa), sehim (δ = ${String.format(Locale.US, "%.3f", maxDeflectionMm)} ≤ ${String.format(Locale.US, "%.3f", allowableDeflectionMm)} mm) ve emniyet katsayısı (S = ${String.format(Locale.US, "%.2f", calculatedSafety)}) tüm kriterleri sağlamaktadır."
        } else {
            "Tasarım sınır dışı: ${failedReasons.joinToString("; ")}."
        }

        val formulaEqSummary = when {
            input.supportType == BendingSupportType.SIMPLY_SUPPORTED && input.loadType == BendingLoadType.POINT && isMidspanSimplySupportedPointCase ->
                "Basit mesnetli ortadan tekil yük: Mmax = F·L / 4, δmax = F·L³ / (48·E·I)"
            input.supportType == BendingSupportType.SIMPLY_SUPPORTED && input.loadType == BendingLoadType.POINT ->
                "Basit mesnetli kaçık tekil yük (a, b): Mmax = F·a·b / L, δmax = F·b·(L²−b²)³/² / (9√3·E·I·L)"
            input.supportType == BendingSupportType.SIMPLY_SUPPORTED && input.loadType == BendingLoadType.UNIFORM ->
                "Basit mesnetli yayılı yük: Mmax = q·L² / 8, δmax = 5·q·L⁴ / (384·E·I)"
            input.supportType == BendingSupportType.CANTILEVER && input.loadType == BendingLoadType.POINT ->
                "Konsol tekil yük (a): Mmax = F·a, δmax = F·a²·(3L−a) / (6·E·I)"
            input.supportType == BendingSupportType.CANTILEVER && input.loadType == BendingLoadType.UNIFORM ->
                "Konsol yayılı yük: Mmax = q·L² / 2, δmax = q·L⁴ / (8·E·I)"
            input.supportType == BendingSupportType.FIXED_FIXED && input.loadType == BendingLoadType.POINT ->
                "Ankastre–Ankastre tekil yük: MA = F·a·b²/L², MB = F·a²·b/L², Euler-Bernoulli integrasyonu"
            else ->
                "Ankastre–Ankastre yayılı yük: Mmax = q·L² / 12, δmax = q·L⁴ / (384·E·I)"
        }

        // Curve samples (49 points evenly spaced + load peak)
        val sampleStep = (segCount / 48).coerceAtLeast(1)
        val curveSamples = (0..segCount step sampleStep).map { idx ->
            BendingCurveSample(
                xMm = xNodes[idx],
                momentNmm = momentAtNode[idx],
                deflectionMm = deflAtNode[idx],
                slopeRad = slopeAtNode[idx]
            )
        }

        val steps = buildList {
            add("1. Kesit Özellikleri (Ø${String.format(Locale.US, "%.1f", governingDiameterMm)} mm): I = π·d⁴/64 = ${String.format(Locale.US, "%.1f", momentOfInertiaMm4)} mm⁴, W = π·d³/32 = ${String.format(Locale.US, "%.1f", sectionModulusMm3)} mm³")
            add("2. Eğilme Momenti ($formulaEqSummary): Mmax = ${String.format(Locale.US, "%.0f", maxMomentNmm)} N·mm (${String.format(Locale.US, "%.2f", maxMomentNmm / 1000.0)} N·m)")
            add("3. Maksimum Eğilme Gerilmesi: σ_maks = Mmax / W = ${String.format(Locale.US, "%.2f", maxBendingStressMpa)} MPa (İzin verilen σ_em = ${String.format(Locale.US, "%.2f", allowableBendingMpa)} MPa)")
            add("4. Maksimum Sehim ve Eğim: δ_maks = ${String.format(Locale.US, "%.4f", maxDeflectionMm)} mm (Sınır L/500 = ${String.format(Locale.US, "%.3f", allowableDeflectionMm)} mm) | θ_maks = ${String.format(Locale.US, "%.4f", maxSlopeDeg)}°")
            add("5. Gerekli Min. Çap & Emniyet: d_min = (32·Mmax / (π·σ_em))^(1/3) = ${String.format(Locale.US, "%.2f", governingSec.requiredMinDiameterMm)} mm | S_hesap = ${String.format(Locale.US, "%.2f", calculatedSafety)} → $suitabilityText")
        }

        val evaluationNotes = buildList {
            add(
                if (isStressSafe) "Eğilme gerilmesi (σ = ${String.format(Locale.US, "%.2f", maxBendingStressMpa)} MPa) izin verilen sınır (σ_em = ${String.format(Locale.US, "%.2f", allowableBendingMpa)} MPa) altındadır."
                else "UYARI: Eğilme gerilmesi (σ = ${String.format(Locale.US, "%.2f", maxBendingStressMpa)} MPa) izin verilen sınırı (${String.format(Locale.US, "%.2f", allowableBendingMpa)} MPa) aşmaktadır!"
            )
            add(
                if (isDeflectionSafe) "Maksimum sehim (δ = ${String.format(Locale.US, "%.3f", maxDeflectionMm)} mm) ≤ L/500 (${String.format(Locale.US, "%.3f", allowableDeflectionMm)} mm) sınırı içindedir."
                else "UYARI: Maksimum sehim (δ = ${String.format(Locale.US, "%.3f", maxDeflectionMm)} mm) > L/500 (${String.format(Locale.US, "%.3f", allowableDeflectionMm)} mm) rijitlik sınırını aşmaktadır!"
            )
            add(
                if (isSafetySafe) "Hesaplanan emniyet katsayısı S = ${String.format(Locale.US, "%.2f", calculatedSafety)} ≥ ${String.format(Locale.US, "%.2f", sTarget)} kriterini sağlamaktadır."
                else "UYARI: Hesaplanan emniyet katsayısı S = ${String.format(Locale.US, "%.2f", calculatedSafety)} hedef değerin (${String.format(Locale.US, "%.2f", sTarget)}) altındadır!"
            )
            add(
                if (isDiameterSafe) "Seçilen mil çapı (Ø${String.format(Locale.US, "%.1f", governingDiameterMm)} mm) gerekli minimum çap (d_min = ${String.format(Locale.US, "%.2f", governingSec.requiredMinDiameterMm)} mm) şartını karşılar."
                else "UYARI: Seçilen mil çapı (Ø${String.format(Locale.US, "%.1f", governingDiameterMm)} mm) gerekli minimum çaptan (d_min = ${String.format(Locale.US, "%.2f", governingSec.requiredMinDiameterMm)} mm) küçüktür!"
            )
        }

        val assumptions = listOf(
            "Euler-Bernoulli lineer elastik kiriş teorisi kullanılmıştır (küçük sehimler ve kayma deformasyonu ihmal).",
            "Malzeme verisi MaterialRepository ($materialName, $materialNorm) üzerinden alınmıştır; E = ${String.format(Locale.US, "%.1f", eGpa)} GPa (${String.format(Locale.US, "%.0f", eMpa)} MPa).",
            "İzin verilen eğilme gerilmesi: ${if (input.useCustomAllowableBending) "kullanıcı tarafından tanımlanmış σ_em = ${String.format(Locale.US, "%.2f", allowableBendingMpa)} MPa" else "doğrulanmış akma dayanımından σ_em = Re / S = ${String.format(Locale.US, "%.2f", allowableBendingMpa)} MPa (S iki kez uygulanmaz)"}.",
            "Rijitlik / sehim doğrulama sınırı genel mil tasarımı için L_mesnet / 500 (${String.format(Locale.US, "%.3f", allowableDeflectionMm)} mm) kabul edilmiştir.",
            if (input.isStepped) "Kademeli mil için her kademe ayrı I_k ve W_k ile değerlendirilmiş ve eğilme çizgisi değişken kesit rijitliğiyle (EI(x)) çözülmüştür."
            else "Sabit çaplı dairesel kesit (I = π·d⁴/64, W = π·d³/32) kullanılmıştır."
        )

        return BendingDesignResult(
            input = input,
            materialName = materialName,
            materialNorm = materialNorm,
            yieldStrengthMpa = verifiedRe,
            elasticModulusGpa = eGpa,
            totalLengthMm = totalL,
            bearingSpanMm = bearingSpanMm,
            loadSpanMm = loadSpanMm,
            loadIntensityNPerMm = uniformQ,
            reactionAN = reactionA,
            reactionBN = reactionB,
            maxMomentNmm = maxMomentNmm,
            maxMomentNm = maxMomentNmm / 1000.0,
            maxMomentLocationMm = maxMomentLocMm,
            momentOfInertiaMm4 = momentOfInertiaMm4,
            sectionModulusMm3 = sectionModulusMm3,
            governingDiameterMm = governingDiameterMm,
            minDiameterInShaftMm = minDiaInShaft,
            maxDiameterInShaftMm = maxDiaInShaft,
            maxBendingStressMpa = maxBendingStressMpa,
            maxDeflectionMm = maxDeflectionMm,
            maxDeflectionLocationMm = maxDeflLocMm,
            allowableDeflectionMm = allowableDeflectionMm,
            maxSlopeRad = maxSlopeRad,
            maxSlopeDeg = maxSlopeDeg,
            requiredMinDiameterMm = governingSec.requiredMinDiameterMm,
            recommendedStandardDiameterMm = recStdDiaMm,
            allowableBendingStressMpa = allowableBendingMpa,
            targetSafetyFactor = sTarget,
            calculatedSafetyFactor = calculatedSafety,
            useCustomAllowableBending = input.useCustomAllowableBending,
            isStressSafe = isStressSafe,
            isDeflectionSafe = isDeflectionSafe,
            isSafetyFactorSafe = isSafetySafe,
            isDiameterSafe = isDiameterSafe,
            isSuitable = isSuitable,
            suitabilityText = suitabilityText,
            suitabilityReason = suitabilityReason,
            isMidspanSimplySupportedPointCase = isMidspanSimplySupportedPointCase,
            formulaEquationSummary = formulaEqSummary,
            steppedChecks = steppedChecks,
            curveSamples = curveSamples,
            formulaSteps = steps,
            evaluationNotes = evaluationNotes,
            assumptions = assumptions
        )
    }
}


