package com.example.domain.calculations

import java.util.Locale
import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.pow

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
    val formulaSteps: String,
    val flowRateM3PerSec: Double = 0.0,
    val flowRateLitersPerMin: Double = 0.0,
    val flowAreaM2: Double = 0.0,
    val flowAreaMm2: Double = 0.0,
    val flowAreaCm2: Double = 0.0,
    val relativeRoughness: Double = 0.0,
    val dynamicPressurePa: Double = 0.0,
    val dynamicPressureKpa: Double = 0.0,
    val majorLossBar: Double = 0.0,
    val minorLossBar: Double = 0.0,
    val filterLossMeters: Double = 0.0,
    val totalLocalLossCoeffK: Double = 0.0,
    val staticHeadMeters: Double = 0.0,
    val requiredPumpHeadMeters: Double = 0.0,
    val requiredPumpPressureBar: Double = 0.0,
    val requiredHydraulicPowerKw: Double = 0.0,
    val requiredPumpPowerKw: Double = 0.0,
    val pumpEfficiencyPercent: Double = 75.0,
    val isValid: Boolean = true,
    val validationErrors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val assumptions: List<String> = emptyList()
)

enum class FlowRegime(val titleTr: String) {
    LAMINAR("Laminer Akış (Re < 2300)"),
    TRANSITION("Geçiş Bölgesi (2300 ≤ Re ≤ 4000)"),
    TURBULENT("Türbülanslı Akış (Re > 4000)")
}

object PipeFlowCalculator {

    private const val GRAVITY = 9.80665

    private fun isFiniteNonNegative(v: Double): Boolean = !v.isNaN() && !v.isInfinite() && v >= 0.0
    private fun isFinitePositive(v: Double): Boolean = !v.isNaN() && !v.isInfinite() && v > 0.0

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
        filterLossBar: Double = 0.0, // Ek filtre direnci (bar)
        pumpEfficiencyPercent: Double = 75.0, // Pompa verimi (%)
        staticHeadMeters: Double = 0.0 // Statik kot farkı (m)
    ): PipeLossResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val assumptions = mutableListOf<String>()

        if (!isFinitePositive(innerDiameterMm)) {
            errors.add("Boru iç çapı (d) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFiniteNonNegative(lengthMeters)) {
            errors.add("Boru uzunluğu (L) negatif olamaz ve geçerli bir sayı olmalıdır.")
        }
        if (!isFinitePositive(flowRateM3PerHour)) {
            errors.add("Hacimsel debi (Q) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFinitePositive(fluidDensityKgM3)) {
            errors.add("Akışkan yoğunluğu (ρ) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFinitePositive(kinematicViscosityCSt)) {
            errors.add("Kinematik viskozite (ν) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFiniteNonNegative(roughnessMm)) {
            errors.add("Boru yüzey pürüzlülüğü (ε) negatif olamaz ve geçerli bir sayı olmalıdır.")
        }
        if (elbow90Count < 0 || elbow45Count < 0 || ballValveCount < 0 || gateValveCount < 0 || checkValveCount < 0) {
            errors.add("Dirsek ve vana adetleri negatif olamaz.")
        }
        if (!isFiniteNonNegative(filterLossBar)) {
            errors.add("Filtre/cihaz ek direnci negatif olamaz ve geçerli bir sayı olmalıdır.")
        }
        if (!isFinitePositive(pumpEfficiencyPercent) || pumpEfficiencyPercent > 100.0) {
            errors.add("Pompa verimi (η_pompa) %0'dan büyük ve en fazla %100 olmalıdır.")
        }
        if (!isFiniteNonNegative(staticHeadMeters)) {
            errors.add("Statik yükseklik (H_statik) negatif olamaz ve geçerli bir sayı olmalıdır.")
        }

        if (errors.isNotEmpty()) {
            val errorText = buildString {
                appendLine("GEÇERSİZ GİRDİ — HESAPLAMA DURDURULDU:")
                errors.forEach { appendLine("• $it") }
            }
            return PipeLossResult(
                innerDiameterMm = 0.0,
                lengthMeters = 0.0,
                flowRateM3PerHour = 0.0,
                fluidDensityKgM3 = 0.0,
                kinematicViscosityCSt = 0.0,
                roughnessMm = 0.0,
                flowVelocityMPerSec = 0.0,
                reynoldsNumber = 0.0,
                flowRegime = FlowRegime.LAMINAR,
                frictionFactor = 0.0,
                majorLossMeters = 0.0,
                minorLossMeters = 0.0,
                totalLossMeters = 0.0,
                totalLossBar = 0.0,
                totalLossKpa = 0.0,
                formulaSteps = errorText,
                isValid = false,
                validationErrors = errors
            )
        }

        val d = innerDiameterMm
        val dMeter = d / 1000.0
        val lengthM = lengthMeters
        val qM3s = flowRateM3PerHour / 3600.0
        val qLMin = flowRateM3PerHour * 1000.0 / 60.0
        val rho = fluidDensityKgM3
        val nu = kinematicViscosityCSt * 1e-6 // m²/s
        val eps = roughnessMm
        val epsMeter = eps / 1000.0
        val relRoughness = epsMeter / dMeter
        val etaPump = pumpEfficiencyPercent / 100.0

        // 1. Akış Kesit Alanı ve Ortalama Akış Hızı: A = π·d²/4, v = Q / A
        val areaM2 = (PI * dMeter.pow(2)) / 4.0
        val areaMm2 = (PI * d.pow(2)) / 4.0
        val areaCm2 = areaMm2 / 100.0
        val velocity = qM3s / areaM2

        // 2. Dinamik Basınç ve Hız Yüksekliği: p_din = 0.5 · ρ · v²
        val dynamicPressurePa = 0.5 * rho * velocity * velocity
        val dynamicPressureKpa = dynamicPressurePa / 1000.0
        val velocityHead = (velocity * velocity) / (2.0 * GRAVITY)

        // 3. Reynolds Sayısı: Re = v · d / ν
        val reynolds = (velocity * dMeter) / nu

        val regime = when {
            reynolds < 2300.0 -> FlowRegime.LAMINAR
            reynolds <= 4000.0 -> FlowRegime.TRANSITION
            else -> FlowRegime.TURBULENT
        }

        // 4. Darcy-Weisbach Sürtünme Katsayısı (f)
        val f = when (regime) {
            FlowRegime.LAMINAR -> {
                64.0 / reynolds
            }
            FlowRegime.TRANSITION -> {
                val fLam = 64.0 / 2300.0
                val termTurb = (epsMeter / (3.7 * dMeter)).pow(1.11) + (6.9 / 4000.0)
                val fTurb = (1.0 / (-1.8 * log10(termTurb))).pow(2)
                fLam + ((reynolds - 2300.0) / 1700.0) * (fTurb - fLam)
            }
            FlowRegime.TURBULENT -> {
                // Haaland Formülü: 1/√f = -1.8 * log10[ (ε / 3.7d)^1.11 + 6.9/Re ]
                val term = (epsMeter / (3.7 * dMeter)).pow(1.11) + (6.9 / reynolds)
                val invSqrtF = -1.8 * log10(term)
                1.0 / (invSqrtF * invSqrtF)
            }
        }

        // 5. Düz Boru Sürtünme Kaybı (Darcy-Weisbach): hf = f · (L / d) · (v² / 2g)
        val majorLossM = f * (lengthM / dMeter) * velocityHead
        val majorLossBar = (rho * GRAVITY * majorLossM) / 100_000.0

        // 6. Yerel Kayıplar: hm = ΣK · (v² / 2g)
        val sumK = (elbow90Count * 0.75) +
            (elbow45Count * 0.40) +
            (ballValveCount * 0.10) +
            (gateValveCount * 0.20) +
            (checkValveCount * 2.00)

        val minorLossM = sumK * velocityHead
        val minorLossBar = (rho * GRAVITY * minorLossM) / 100_000.0

        // 7. Ek Filtre/Cihaz Kaybı: H = ΔP(Pa) / (ρ·g)
        val filterLossM = (filterLossBar * 100_000.0) / (rho * GRAVITY)

        // 8. Toplam Basınç Kaybı
        val totalLossM = majorLossM + minorLossM + filterLossM
        val totalLossBar = (rho * GRAVITY * totalLossM) / 100_000.0
        val totalLossKpa = totalLossBar * 100.0

        // 9. Gerekli Pompa Basıncı ve Gücü
        val requiredPumpHeadM = totalLossM + staticHeadMeters
        val requiredPumpPressurePa = rho * GRAVITY * requiredPumpHeadM
        val requiredPumpPressureBar = requiredPumpPressurePa / 100_000.0
        val requiredHydPowerKw = (requiredPumpPressurePa * qM3s) / 1000.0
        val requiredPumpPowerKw = requiredHydPowerKw / etaPump

        // Uyarılar ve Varsayımlar
        when (regime) {
            FlowRegime.LAMINAR ->
                assumptions.add("Laminer akış rejimi (Re < 2300): Tam gelişmiş akışta sürtünme katsayısı Hagen-Poiseuille (f = 64/Re) ile pürüzlülükten bağımsız hesaplanmıştır.")
            FlowRegime.TRANSITION ->
                warnings.add("Akış geçiş bölgesindedir (2300 ≤ Re ≤ 4000). Bu bölgede akış kararsızdır ve kesin laminer veya türbülanslı kabul edilemez; f değeri sınır değerler arasında lineer interpolasyon ile tahmin edilmiştir.")
            FlowRegime.TURBULENT ->
                assumptions.add("Türbülanslı akış rejimi (Re > 4000): Sürtünme katsayısı Colebrook-White denklemine ≈%1.5 yakınsayan açık Haaland korelasyonu ile hesaplanmıştır.")
        }

        if (lengthM == 0.0) {
            warnings.add("Boru boyu L = 0 m girilmiştir; doğrusal sürtünme kaybı sıfır alınarak yalnızca yerel armatür/filtre kayıpları hesaplanmıştır.")
        }
        if (eps == 0.0) {
            assumptions.add("Yüzey pürüzlülüğü ε = 0 mm (hidrolik olarak pürüzsüz boru) kabul edilmiştir.")
        }
        if (relRoughness > 0.05) {
            warnings.add("Bağıl pürüzlülük (ε/d = ${fmt4(relRoughness)}) yüksek (> 0.05): Darcy-Weisbach Haaland korelasyonu standart mühendislik sınırının dışındadır.")
        }
        if (velocity > 5.0) {
            warnings.add("Yüksek akış hızı (v = ${fmt2(velocity)} m/s): Sıvı hatlarında erozyon, gürültü ve koç darbesi riski artar; emiş ≤ 1.5 m/s, basma 2.0–4.0 m/s önerilir.")
        }
        if (pumpEfficiencyPercent < 25.0) {
            warnings.add("Pompa verimi düşük (%${fmt1(pumpEfficiencyPercent)}): Mil gücü ihtiyacı belirgin biçimde artmaktadır.")
        }

        if (staticHeadMeters == 0.0) {
            assumptions.add("Statik kot farkı H_statik = 0 m (yalnızca sürtünme ve yerel kayıpları yenen pompa basıncı) ve pompa verimi η_pompa = %${fmt1(pumpEfficiencyPercent)} alınmıştır.")
        } else {
            assumptions.add("Statik kot farkı H_statik = ${fmt2(staticHeadMeters)} m ve pompa verimi η_pompa = %${fmt1(pumpEfficiencyPercent)} dahil edilmiştir.")
        }
        assumptions.add("Standart yerel kayıp katsayıları: 90° dirsek K=0.75, 45° dirsek K=0.40, küresel vana K=0.10, sürgülü vana K=0.20, çekvalf K=2.00.")

        val steps = buildString {
            appendLine("1. DEBİ VE KESİT ALANI:")
            appendLine("   • Debi: Q = ${fmt2(flowRateM3PerHour)} m³/h = ${fmt5(qM3s)} m³/s (${fmt1(qLMin)} L/dk)")
            appendLine("   • İç Kesit Alanı: A = π·d²/4 = ${fmt2(areaCm2)} cm² (${fmt1(areaMm2)} mm²)")
            appendLine("2. AKIŞ HIZI VE DİNAMİK BASINÇ:")
            appendLine("   • Ortalama Hız: v = Q / A = ${fmt3(velocity)} m/s")
            appendLine("   • Dinamik Basınç: p_din = ½·ρ·v² = ${fmt1(dynamicPressurePa)} Pa (${fmt3(dynamicPressureKpa)} kPa)")
            appendLine("3. REYNOLDS SAYISI VE AKIŞ REJİMİ:")
            appendLine("   • Re = v·d / ν = (${fmt3(velocity)} × ${fmt4(dMeter)}) / ${String.format(Locale.US, "%.2e", nu)} = ${fmt0(reynolds)}")
            appendLine("   • Rejim: ${regime.titleTr}")
            appendLine("4. DARCY-WEISBACH SÜRTÜNME KATSAYISI:")
            appendLine("   • Bağıl Pürüzlülük: ε/d = ${fmt5(relRoughness)} -> f = ${fmt4(f)}")
            appendLine("5. BASINÇ KAYIPLARI:")
            appendLine("   • Doğrusal Kayıp: hf = f·(L/d)·(v²/2g) = ${fmt3(majorLossM)} mSS (${fmt3(majorLossBar)} bar)")
            if (sumK > 0.0) {
                appendLine("   • Yerel Kayıplar: ΣK = ${fmt2(sumK)} -> hm = ΣK·(v²/2g) = ${fmt3(minorLossM)} mSS (${fmt3(minorLossBar)} bar)")
            }
            if (filterLossBar > 0.0) {
                appendLine("   • Ek Filtre/Cihaz Kaybı: ${fmt3(filterLossBar)} bar (${fmt3(filterLossM)} mSS)")
            }
            appendLine("   • Toplam Kayıp: ΔP = ${fmt3(totalLossBar)} bar (${fmt2(totalLossKpa)} kPa, ${fmt2(totalLossM)} mSS)")
            appendLine("6. GEREKLİ POMPA BASINCI VE GÜCÜ:")
            appendLine("   • Gerekli Pompa Basma Yüksekliği: H_pompa = ${fmt2(requiredPumpHeadM)} mSS (${fmt3(requiredPumpPressureBar)} bar)")
            appendLine("   • Hidrolik Güç: P_hid = ΔP·Q = ${fmt3(requiredHydPowerKw)} kW")
            appendLine("   • Pompa Mil Gücü (η=%${fmt1(pumpEfficiencyPercent)}): P_pompa = ${fmt3(requiredPumpPowerKw)} kW")
        }

        return PipeLossResult(
            innerDiameterMm = d,
            lengthMeters = lengthM,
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
            formulaSteps = steps,
            flowRateM3PerSec = qM3s,
            flowRateLitersPerMin = qLMin,
            flowAreaM2 = areaM2,
            flowAreaMm2 = areaMm2,
            flowAreaCm2 = areaCm2,
            relativeRoughness = relRoughness,
            dynamicPressurePa = dynamicPressurePa,
            dynamicPressureKpa = dynamicPressureKpa,
            majorLossBar = majorLossBar,
            minorLossBar = minorLossBar,
            filterLossMeters = filterLossM,
            totalLocalLossCoeffK = sumK,
            staticHeadMeters = staticHeadMeters,
            requiredPumpHeadMeters = requiredPumpHeadM,
            requiredPumpPressureBar = requiredPumpPressureBar,
            requiredHydraulicPowerKw = requiredHydPowerKw,
            requiredPumpPowerKw = requiredPumpPowerKw,
            pumpEfficiencyPercent = pumpEfficiencyPercent,
            isValid = true,
            validationErrors = emptyList(),
            warnings = warnings,
            assumptions = assumptions
        )
    }

    private fun fmt0(v: Double): String = String.format(Locale.US, "%.0f", v)
    private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
    private fun fmt3(v: Double): String = String.format(Locale.US, "%.3f", v)
    private fun fmt4(v: Double): String = String.format(Locale.US, "%.4f", v)
    private fun fmt5(v: Double): String = String.format(Locale.US, "%.5f", v)
}
