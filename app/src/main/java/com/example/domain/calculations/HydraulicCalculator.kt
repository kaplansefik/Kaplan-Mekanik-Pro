package com.example.domain.calculations

import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.pow

data class CylinderResult(
    val pistonDiameterMm: Double,
    val rodDiameterMm: Double,
    val strokeMm: Double,
    val pressureBar: Double,
    val isDoubleActing: Boolean,
    val strokeTimeSec: Double,
    val pushAreaCm2: Double,
    val pullAreaCm2: Double,
    val pushForceKn: Double,
    val pushForceKg: Double,
    val pullForceKn: Double,
    val pullForceKg: Double,
    val chamberVolumeLiters: Double,
    val rodSideVolumeLiters: Double,
    val speedMPerSec: Double,
    val requiredFlowLPerMin: Double,
    val airConsumptionLiters: Double, // Serbest hava tüketimi (Anr)
    val formulaSteps: String
)

data class PumpResult(
    val flowM3PerHour: Double,
    val flowLitersPerMin: Double,
    val headMeters: Double,
    val densityKgM3: Double,
    val pumpEfficiency: Double, // 0.0 - 1.0
    val motorEfficiency: Double,
    val pipeDiameterMm: Double,
    val hydraulicPowerKw: Double,
    val shaftPowerKw: Double,
    val electricMotorInputKw: Double,
    val pressureDiffBar: Double,
    val fluidVelocityMPerSec: Double,
    val pumpTypeRecommendation: String,
    val formulaSteps: String
)

data class AccumulatorResult(
    val prechargePressureBar: Double, // P0
    val minWorkingPressureBar: Double, // P1
    val maxWorkingPressureBar: Double, // P2
    val deltaVolumeLiters: Double, // ΔV
    val isAdiabatic: Boolean, // n = 1.4 (hızlı) veya n = 1.0 (izotermik yavaş)
    val polytropicExponent: Double,
    val nominalGasVolumeV0Liters: Double,
    val gasVolumeAtP1Liters: Double,
    val gasVolumeAtP2Liters: Double,
    val storedEnergyKj: Double,
    val formulaSteps: String
)

object HydraulicCalculator {

    // 1. PİSTON VE SİLİNDİR
    fun calculateCylinder(
        pistonDiameterMm: Double,
        rodDiameterMm: Double,
        strokeMm: Double,
        pressureBar: Double,
        isDoubleActing: Boolean = true,
        strokeTimeSec: Double = 2.0
    ): CylinderResult {
        val D = if (pistonDiameterMm <= 0.0) 50.0 else pistonDiameterMm
        val d = if (rodDiameterMm >= D) D * 0.5 else if (rodDiameterMm < 0.0) 0.0 else rodDiameterMm
        val s = if (strokeMm <= 0.0) 100.0 else strokeMm
        val P = if (pressureBar <= 0.0) 10.0 else pressureBar
        val t = if (strokeTimeSec <= 0.0) 1.0 else strokeTimeSec

        // Piston Alanı: A1 = π * D² / 4 (mm²) -> cm² için / 100
        val pushAreaMm2 = PI * D.pow(2) / 4.0
        val pushAreaCm2 = pushAreaMm2 / 100.0

        // Mil Tarafı Alan: A2 = π * (D² - d²) / 4 (mm²)
        val pullAreaMm2 = PI * (D.pow(2) - d.pow(2)) / 4.0
        val pullAreaCm2 = pullAreaMm2 / 100.0

        // Kuvvet: F = P * A
        // P (bar) = 0.1 N/mm² = 10 N/cm²
        // F(N) = P(bar) * 10 * A(cm²)
        val pushForceN = P * 10.0 * pushAreaCm2
        val pushForceKn = pushForceN / 1000.0
        val pushForceKg = pushForceN / 9.80665

        val pullForceN = if (isDoubleActing) P * 10.0 * pullAreaCm2 else 0.0
        val pullForceKn = pullForceN / 1000.0
        val pullForceKg = pullForceN / 9.80665

        // Hacim (Litre): V = A * s
        // 1 Litre = 1000 cm³ = 1.000.000 mm³
        val pushVolL = (pushAreaMm2 * s) / 1_000_000.0
        val pullVolL = if (isDoubleActing) (pullAreaMm2 * s) / 1_000_000.0 else 0.0

        // Piston hızı (m/s)
        val speedMPerSec = (s / 1000.0) / t

        // Gerekli hidrolik debi: Q = A * v (L/dk)
        // Q (L/dk) = (A_cm² * v_cm/s * 60) / 1000 = pushVolL * (60 / t)
        val requiredFlowLPerMin = pushVolL * (60.0 / t)

        // Pnömatikte serbest hava tüketimi (ANR): V_anr = V_geo * (P + 1.013) / 1.013
        val airConsumptionL = (pushVolL + pullVolL) * ((P + 1.013) / 1.013)

        val steps = buildString {
            appendLine("1. Piston İtme Alanı: A₁ = π·D²/4 = π·$D²/4 = ${String.format("%.2f", pushAreaCm2)} cm²")
            appendLine("2. Mil Tarafı Çekme Alanı: A₂ = π·(D²-d²)/4 = ${String.format("%.2f", pullAreaCm2)} cm²")
            appendLine("3. İtme Kuvveti (F = P × A₁):")
            appendLine("   F_itme = $P bar × ${String.format("%.2f", pushAreaCm2)} cm² × 10 = ${String.format("%.2f", pushForceKn)} kN (${String.format("%.1f", pushForceKg)} kgf)")
            if (isDoubleActing) {
                appendLine("4. Çekme Kuvveti: F_çekme = $P bar × ${String.format("%.2f", pullAreaCm2)} cm² × 10 = ${String.format("%.2f", pullForceKn)} kN (${String.format("%.1f", pullForceKg)} kgf)")
            }
            appendLine("5. Silindir Hacmi: V₁ = ${String.format("%.3f", pushVolL)} Litre (${String.format("%.1f", pushVolL * 1000)} cm³)")
            appendLine("6. Piston Hızı ve Debi: v = ${String.format("%.2f", speedMPerSec)} m/s, Q_gerekli = ${String.format("%.1f", requiredFlowLPerMin)} L/dk")
        }

        return CylinderResult(
            pistonDiameterMm = D,
            rodDiameterMm = d,
            strokeMm = s,
            pressureBar = P,
            isDoubleActing = isDoubleActing,
            strokeTimeSec = t,
            pushAreaCm2 = pushAreaCm2,
            pullAreaCm2 = pullAreaCm2,
            pushForceKn = pushForceKn,
            pushForceKg = pushForceKg,
            pullForceKn = pullForceKn,
            pullForceKg = pullForceKg,
            chamberVolumeLiters = pushVolL,
            rodSideVolumeLiters = pullVolL,
            speedMPerSec = speedMPerSec,
            requiredFlowLPerMin = requiredFlowLPerMin,
            airConsumptionLiters = airConsumptionL,
            formulaSteps = steps
        )
    }

    // 2. POMPA HESAPLAMALARI: P_hid = ρ * g * Q * H, P_mil = P_hid / η
    fun calculatePump(
        flowM3PerHour: Double,
        headMeters: Double,
        densityKgM3: Double = 1000.0, // Su için 1000 kg/m³
        pumpEfficiencyPercent: Double = 75.0,
        motorEfficiencyPercent: Double = 90.0,
        pipeDiameterMm: Double = 50.0
    ): PumpResult {
        val qSafe = flowM3PerHour.coerceAtLeast(0.0)
        val Q_m3s = qSafe / 3600.0 // m³/s
        val Q_lpm = qSafe * 1000.0 / 60.0 // L/min
        val H = if (headMeters < 0) 0.0 else headMeters
        val rho = if (densityKgM3 <= 0) 1000.0 else densityKgM3
        val etaPump = (pumpEfficiencyPercent / 100.0).coerceIn(0.1, 0.99)
        val etaMotor = (motorEfficiencyPercent / 100.0).coerceIn(0.1, 0.99)
        val d = if (pipeDiameterMm <= 0) 25.0 else pipeDiameterMm

        val g = 9.80665

        // Hidrolik Güç (Watt): P = ρ * g * Q * H
        val hydWatt = rho * g * Q_m3s * H
        val hydKw = hydWatt / 1000.0

        // Pompa Mil Gücü
        val shaftKw = hydKw / etaPump

        // Elektrik Motoru Giriş Gücü
        val motorInputKw = shaftKw / etaMotor

        // Basınç Farkı: ΔP = ρ * g * H (Pa) -> bar
        val pressBar = (rho * g * H) / 100_000.0

        // Boru Akış Hızı: v = Q / A (m/s)
        val pipeAreaM2 = PI * (d / 1000.0).pow(2) / 4.0
        val velocity = if (pipeAreaM2 > 0) Q_m3s / pipeAreaM2 else 0.0

        val recommendation = when {
            pressBar > 50 -> "Yüksek Basınç: Eksenel Pistonlu veya Çok Kademeli Yüksek Basınç Pompası önerilir."
            qSafe > 100 && headMeters < 30 -> "Yüksek Debi / Düşük Basma: Eksenel veya Karışık Akışlı Santrifüj Pompa önerilir."
            pressBar in 10.0..50.0 -> "Endüstriyel Hidrolik: Dişli Pompa veya Paletli (Vane) Pompa uygundur."
            else -> "Standart Genel Amaçlı: Tek Kademeli Uçtan Emişli Santrifüj Pompa önerilir."
        }

        val steps = buildString {
            appendLine("1. Hidrolik Güç: P_hid = ρ × g × Q × H")
            appendLine("   P_hid = $rho kg/m³ × 9.81 m/s² × ${String.format("%.4f", Q_m3s)} m³/s × $H m")
            appendLine("   P_hid = ${String.format("%.2f", hydKw)} kW (${String.format("%.2f", hydKw * 1.36)} HP)")
            appendLine("2. Pompa Mil Gücü (η_pompa = %$pumpEfficiencyPercent):")
            appendLine("   P_mil = P_hid / η = ${String.format("%.2f", hydKw)} / ${String.format("%.2f", etaPump)} = ${String.format("%.2f", shaftKw)} kW")
            appendLine("3. Elektrik Motoru Giriş Gücü (η_motor = %$motorEfficiencyPercent):")
            appendLine("   P_elek = P_mil / η_motor = ${String.format("%.2f", shaftKw)} / ${String.format("%.2f", etaMotor)} = ${String.format("%.2f", motorInputKw)} kW")
            appendLine("4. Basınç Farkı: ΔP = ρ·g·H = ${String.format("%.2f", pressBar)} bar (${String.format("%.1f", pressBar * 100)} kPa)")
            appendLine("5. Boru İçi Akış Hızı (Ø$d mm): v = ${String.format("%.2f", velocity)} m/s")
        }

        return PumpResult(
            flowM3PerHour = qSafe,
            flowLitersPerMin = Q_lpm,
            headMeters = H,
            densityKgM3 = rho,
            pumpEfficiency = etaPump,
            motorEfficiency = etaMotor,
            pipeDiameterMm = d,
            hydraulicPowerKw = hydKw,
            shaftPowerKw = shaftKw,
            electricMotorInputKw = motorInputKw,
            pressureDiffBar = pressBar,
            fluidVelocityMPerSec = velocity,
            pumpTypeRecommendation = recommendation,
            formulaSteps = steps
        )
    }

    // 3. AKÜMÜLATÖR HESAPLAMALARI (Gazlı Hidrolik Akümülatör)
    fun calculateAccumulator(
        prechargeP0Bar: Double,
        minP1Bar: Double,
        maxP2Bar: Double,
        deltaVLiters: Double,
        isAdiabatic: Boolean = true
    ): AccumulatorResult {
        // P0 <= 0.9 * P1 kuralı (DIN standardı)
        val p0 = prechargeP0Bar.coerceAtLeast(1.0)
        val p1 = minP1Bar.coerceAtLeast(p0 + 1.0)
        val p2 = maxP2Bar.coerceAtLeast(p1 + 1.0)
        val deltaV = deltaVLiters.coerceAtLeast(0.1)

        val n = if (isAdiabatic) 1.4 else 1.0 // Adyabatik Azot n=1.4, İzotermik n=1.0

        // Formül: V0 = ΔV / [ (P0/P1)^(1/n) - (P0/P2)^(1/n) ]
        val term1 = (p0 / p1).pow(1.0 / n)
        val term2 = (p0 / p2).pow(1.0 / n)
        val denom = (term1 - term2).coerceAtLeast(0.0001)

        val v0 = deltaV / denom
        val v1 = v0 * (p0 / p1).pow(1.0 / n)
        val v2 = v0 * (p0 / p2).pow(1.0 / n)

        // Depolanan Enerji: E = (P1*V1 - P2*V2) / (n - 1)  (n!=1) veya P*V*ln(P2/P1) (n=1)
        val energyKj = if (isAdiabatic) {
            val p1Pa = p1 * 100_000.0
            val p2Pa = p2 * 100_000.0
            val v1M3 = v1 / 1000.0
            val v2M3 = v2 / 1000.0
            val w = (p1Pa * v1M3 - p2Pa * v2M3) / (n - 1.0)
            kotlin.math.abs(w) / 1000.0
        } else {
            val p0Pa = p0 * 100_000.0
            val v0M3 = v0 / 1000.0
            (p0Pa * v0M3 * ln(p2 / p1)) / 1000.0
        }

        val steps = buildString {
            appendLine("1. Politropik Durum Değişimi: n = $n (${if (isAdiabatic) "Adyabatik Hızlı Çevrim" else "İzotermik Yavaş Çevrim"})")
            appendLine("2. Gaz Kanunu: P₀·V₀ⁿ = P₁·V₁ⁿ = P₂·V₂ⁿ")
            appendLine("3. Gerekli Anma Gaz Hacmi (V₀):")
            appendLine("   V₀ = ΔV / [ (P₀/P₁)^(1/n) - (P₀/P₂)^(1/n) ]")
            appendLine("   V₀ = $deltaV / [ (${String.format("%.3f", term1)} - ${String.format("%.3f", term2)}) ] = ${String.format("%.2f", v0)} Litre")
            appendLine("4. P₁ ve P₂ anındaki Gaz Hacimleri: V₁ = ${String.format("%.2f", v1)} L, V₂ = ${String.format("%.2f", v2)} L")
            appendLine("5. Teorik Depolanan Enerji: E = ${String.format("%.2f", energyKj)} kJ")
            if (p0 > 0.9 * p1) {
                appendLine("⚠️ UYARI: Ön dolum basıncı P₀ ($p0 bar), min çalışma basıncının %90'ından (${String.format("%.1f", 0.9 * p1)} bar) büyük! Diyafram ömrü için P₀ ≤ 0.9·P₁ seçilmelidir.")
            }
        }

        return AccumulatorResult(
            prechargePressureBar = p0,
            minWorkingPressureBar = p1,
            maxWorkingPressureBar = p2,
            deltaVolumeLiters = deltaV,
            isAdiabatic = isAdiabatic,
            polytropicExponent = n,
            nominalGasVolumeV0Liters = v0,
            gasVolumeAtP1Liters = v1,
            gasVolumeAtP2Liters = v2,
            storedEnergyKj = energyKj,
            formulaSteps = steps
        )
    }
}
