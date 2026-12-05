package com.example.domain.calculations

import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

data class PipeLossResult(
    val innerDiameterMm: Double,
    val lengthMeters: Double,
    val flowRateM3PerHour: Double,
    val fluidDensityKgM3: Double,
    val kinematicViscosityCSt: Double, // mm²/s = 10⁻⁶ m²/s
    val roughnessMm: Double, // Boru pürüzlülüğü ε
    val flowVelocityMPerSec: Double,
    val reynoldsNumber: Double,
    val flowRegime: FlowRegime,
    val frictionFactor: Double, // Darcy-Weisbach f
    val majorLossMeters: Double, // Düz boru sürtünme kaybı hf (m)
    val minorLossMeters: Double, // Yerel vana/dirsek kayıpları hm (m)
    val totalLossMeters: Double, // h_toplam (mSS)
    val totalLossBar: Double, // bar
    val totalLossKpa: Double, // kPa
    val formulaSteps: String
)

enum class FlowRegime(val titleTr: String) {
    LAMINAR("Laminer Akış (Re < 2300)"),
    TRANSITION("Geçiş Bölgesi (2300 ≤ Re ≤ 4000)"),
    TURBULENT("Türbülanslı Akış (Re > 4000)")
}

object PipeFlowCalculator {

    fun calculatePipeLoss(
        innerDiameterMm: Double,
        lengthMeters: Double,
        flowRateM3PerHour: Double,
        fluidDensityKgM3: Double = 1000.0, // Su
        kinematicViscosityCSt: Double = 1.0, // 20°C su için 1.0 cSt
        roughnessMm: Double = 0.045, // Ticari çelik boru
        elbow90Count: Int = 0, // K = 0.75
        elbow45Count: Int = 0, // K = 0.40
        ballValveCount: Int = 0, // K = 0.10
        gateValveCount: Int = 0, // K = 0.20
        checkValveCount: Int = 0, // K = 2.00
        filterLossBar: Double = 0.0 // Ek filtre direnci
    ): PipeLossResult {
        val d = if (innerDiameterMm <= 0) 50.0 else innerDiameterMm
        val dMeter = d / 1000.0
        val L = if (lengthMeters < 0) 0.0 else lengthMeters
        val Q_m3s = (flowRateM3PerHour / 3600.0).coerceAtLeast(0.00001)
        val rho = if (fluidDensityKgM3 <= 0) 1000.0 else fluidDensityKgM3
        val nu = (kinematicViscosityCSt * 1e-6).coerceAtLeast(1e-7) // m²/s
        val eps = if (roughnessMm < 0) 0.045 else roughnessMm
        val epsMeter = eps / 1000.0
        val g = 9.80665

        // 1. Kesit Alanı ve Akış Hızı: v = 4Q / (π·d²)
        val area = (PI * dMeter.pow(2)) / 4.0
        val velocity = Q_m3s / area

        // 2. Reynolds Sayısı: Re = v · d / ν
        val reynolds = (velocity * dMeter) / nu

        val regime = when {
            reynolds < 2300 -> FlowRegime.LAMINAR
            reynolds in 2300.0..4000.0 -> FlowRegime.TRANSITION
            else -> FlowRegime.TURBULENT
        }

        // 3. Darcy-Weisbach Sürtünme Katsayısı (f)
        val f = when (regime) {
            FlowRegime.LAMINAR -> {
                64.0 / reynolds.coerceAtLeast(1.0)
            }
            FlowRegime.TRANSITION -> {
                // İnterpolasyon
                val fLam = 64.0 / 2300.0
                val term = ((epsMeter / (3.7 * dMeter)).pow(1.11)) + (6.9 / 4000.0)
                val fTurb = (1.0 / (-1.8 * log10(term))).pow(2)
                fLam + (reynolds - 2300.0) / 1700.0 * (fTurb - fLam)
            }
            FlowRegime.TURBULENT -> {
                // Haaland Formülü: 1/√f = -1.8 * log10[ (ε / 3.7d)^1.11 + 6.9/Re ]
                val relativeRoughness = epsMeter / (3.7 * dMeter)
                val term = relativeRoughness.pow(1.11) + (6.9 / reynolds)
                val invSqrtF = -1.8 * log10(term)
                1.0 / (invSqrtF * invSqrtF)
            }
        }

        // 4. Düz Boru Sürtünme Kaybı (Darcy-Weisbach): hf = f · (L / d) · (v² / 2g) (mSS)
        val velocityHead = (velocity * velocity) / (2.0 * g)
        val majorLossM = f * (L / dMeter) * velocityHead

        // 5. Yerel Kayıplar: hm = ΣK · (v² / 2g)
        val sumK = (elbow90Count * 0.75) +
                (elbow45Count * 0.40) +
                (ballValveCount * 0.10) +
                (gateValveCount * 0.20) +
                (checkValveCount * 2.00)

        val minorLossM = sumK * velocityHead

        // Filtre kaybını mSS'ye çevirme: ΔP (bar) = ρ·g·H / 100_000 => H = ΔP * 100_000 / (ρ·g)
        val filterLossM = (filterLossBar * 100_000.0) / (rho * g)

        val totalLossM = majorLossM + minorLossM + filterLossM
        val totalLossBar = (rho * g * totalLossM) / 100_000.0
        val totalLossKpa = totalLossBar * 100.0

        val steps = buildString {
            appendLine("1. Akış Hızı: v = 4Q / (π·d²) = ${String.format("%.2f", velocity)} m/s")
            appendLine("2. Reynolds Sayısı: Re = v·d / ν = ${String.format("%.0f", reynolds)} (${regime.titleTr})")
            appendLine("3. Darcy Sürtünme Katsayısı: f = ${String.format("%.4f", f)} (Bağıl pürüzlülük ε/d = ${String.format("%.5f", eps / d)})")
            appendLine("4. Düz Boru Kaybı: hf = f·(L/d)·(v²/2g) = ${String.format("%.2f", majorLossM)} mSS")
            if (sumK > 0) {
                appendLine("5. Yerel Kayıplar: ΣK = ${String.format("%.2f", sumK)} -> hm = ΣK·(v²/2g) = ${String.format("%.2f", minorLossM)} mSS")
            }
            if (filterLossBar > 0) {
                appendLine("6. Ek Filtre Kaybı: $filterLossBar bar (${String.format("%.2f", filterLossM)} mSS)")
            }
            appendLine("7. Toplam Basınç Kaybı: ΔP = ${String.format("%.3f", totalLossBar)} bar (${String.format("%.1f", totalLossKpa)} kPa, ${String.format("%.2f", totalLossM)} mSS)")
        }

        return PipeLossResult(
            innerDiameterMm = d,
            lengthMeters = L,
            flowRateM3PerHour = flowRateM3PerHour,
            fluidDensityKgM3 = rho,
            kinematicViscosityCSt = kinematicViscosityCSt,
            roughnessMm = eps,
            flowVelocityMPerSec = velocity,
            reynoldsNumber = reynolds,
            flowRegime = regime,
            frictionFactor = f,
            majorLossMeters = majorLossM,
            minorLossMeters = minorLossM,
            totalLossMeters = totalLossM,
            totalLossBar = totalLossBar,
            totalLossKpa = totalLossKpa,
            formulaSteps = steps
        )
    }
}
