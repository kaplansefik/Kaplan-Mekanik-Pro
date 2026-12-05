package com.example.domain.calculations

import kotlin.math.PI
import kotlin.math.sqrt

data class MotorResult(
    val mechanicalPowerKw: Double,
    val mechanicalPowerHp: Double,
    val ratedRpm: Double,
    val syncRpm: Double,
    val poleCount: Int,
    val slipPercent: Double,
    val motorTorqueNm: Double,
    val angularVelocityRadS: Double,
    val voltageVolts: Double,
    val currentAmps: Double,
    val powerFactorCosPhi: Double,
    val motorEfficiency: Double,
    val electricalActivePowerKw: Double,
    val gearboxRatio: Double,
    val gearboxEfficiency: Double,
    val outputRpm: Double,
    val outputTorqueNm: Double,
    val formulaSteps: String
)

object MotorCalculator {

    fun calculateMotor(
        powerKw: Double,
        ratedRpm: Double,
        poleCount: Int = 4,
        frequencyHz: Double = 50.0,
        voltageVolts: Double = 400.0,
        powerFactorCosPhi: Double = 0.85,
        motorEfficiencyPercent: Double = 90.0,
        gearboxRatio: Double = 1.0,
        gearboxEfficiencyPercent: Double = 95.0
    ): MotorResult {
        val P_mech = powerKw.coerceAtLeast(0.01)
        val n = ratedRpm.coerceAtLeast(1.0)
        val p = if (poleCount <= 0) 4 else poleCount
        val f = if (frequencyHz <= 0) 50.0 else frequencyHz
        val V = if (voltageVolts <= 0) 400.0 else voltageVolts
        val cosPhi = powerFactorCosPhi.coerceIn(0.1, 1.0)
        val etaM = (motorEfficiencyPercent / 100.0).coerceIn(0.1, 0.99)
        val ratio = if (gearboxRatio <= 0) 1.0 else gearboxRatio
        val etaG = (gearboxEfficiencyPercent / 100.0).coerceIn(0.1, 1.0)

        // 1. Senkron Devir: n_s = 120 * f / p
        val syncRpm = (120.0 * f) / p

        // 2. Kayma (Slip): s = (n_s - n) / n_s * 100
        val slip = ((syncRpm - n) / syncRpm) * 100.0

        // 3. Açısal Hız: ω = 2πn / 60
        val omega = (2.0 * PI * n) / 60.0

        // 4. Motor Mili Torku: T = P_watt / ω = 9549.3 * P_kW / n
        val torqueNm = (P_mech * 1000.0) / omega

        // 5. Üç Fazlı Elektriksel Aktif Güç: P_elek = P_mech / η_motor
        val pElekKw = P_mech / etaM

        // 6. Akım: I = P_elek / (√3 * V * cosφ)
        val current = (pElekKw * 1000.0) / (sqrt(3.0) * V * cosPhi)

        // 7. Redüktör Çıkışı:
        val nOut = n / ratio
        val tOut = torqueNm * ratio * etaG

        val steps = buildString {
            appendLine("1. Senkron Devir: n_s = 120·f / p = 120 × $f / $p = ${syncRpm.toInt()} d/dk")
            appendLine("2. Motor Kayması: s = (${syncRpm.toInt()} - ${n.toInt()}) / ${syncRpm.toInt()} = %${String.format("%.2f", slip)}")
            appendLine("3. Açısal Hız: ω = 2πn / 60 = ${String.format("%.2f", omega)} rad/s")
            appendLine("4. Motor Mili Torku: T = P / ω = 9550 × $P_mech / $n = ${String.format("%.2f", torqueNm)} N·m")
            appendLine("5. Üç Fazlı Çekilen Güç ve Akım:")
            appendLine("   P_elek = P_mek / η = $P_mech / ${String.format("%.2f", etaM)} = ${String.format("%.2f", pElekKw)} kW")
            appendLine("   I = P_elek / (√3·V·cosφ) = ${String.format("%.2f", current)} Amper (V = $V V, cosφ = $cosPhi)")
            if (ratio > 1.0) {
                appendLine("6. Redüktör Çıkışı (i = $ratio, η = %$gearboxEfficiencyPercent):")
                appendLine("   Çıkış Devri: n_çıkış = n / i = ${String.format("%.1f", nOut)} d/dk")
                appendLine("   Çıkış Torku: T_çıkış = T × i × η_red = ${String.format("%.1f", tOut)} N·m (${String.format("%.1f", tOut / 9.81)} kgf·m)")
            }
        }

        return MotorResult(
            mechanicalPowerKw = P_mech,
            mechanicalPowerHp = P_mech * 1.35962,
            ratedRpm = n,
            syncRpm = syncRpm,
            poleCount = p,
            slipPercent = slip,
            motorTorqueNm = torqueNm,
            angularVelocityRadS = omega,
            voltageVolts = V,
            currentAmps = current,
            powerFactorCosPhi = cosPhi,
            motorEfficiency = etaM,
            electricalActivePowerKw = pElekKw,
            gearboxRatio = ratio,
            gearboxEfficiency = etaG,
            outputRpm = nOut,
            outputTorqueNm = tOut,
            formulaSteps = steps
        )
    }
}
