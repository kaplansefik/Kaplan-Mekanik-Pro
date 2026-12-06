package com.example.domain.calculations

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class SpurGearResult(
    val moduleMm: Double,
    val z1: Int,
    val z2: Int,
    val pressureAngleDeg: Double,
    val faceWidthMm: Double,
    val inputRpm: Double,
    val inputPowerKw: Double,
    val gearRatio: Double,
    val outputRpm: Double,
    val pitchDiameter1Mm: Double,
    val pitchDiameter2Mm: Double,
    val tipDiameter1Mm: Double,
    val tipDiameter2Mm: Double,
    val rootDiameter1Mm: Double,
    val rootDiameter2Mm: Double,
    val baseDiameter1Mm: Double,
    val baseDiameter2Mm: Double,
    val toothHeightMm: Double,
    val centerDistanceMm: Double,
    val pitchVelocityMPerSec: Double,
    val inputTorqueNm: Double,
    val outputTorqueNm: Double,
    val tangentialForceN: Double,
    val radialForceN: Double,
    val normalForceN: Double,
    val minTeethNoUndercut: Int,
    val hasUndercutRisk: Boolean,
    val faceWidthRatio: Double,
    val estimatedBendingStressMpa: Double,
    val estimatedContactStressMpa: Double,
    val materialName: String,
    val allowableBendingStressMpa: Double,
    val allowableContactStressMpa: Double,
    val bendingSafetyFactorNf: Double,
    val contactSafetyFactorNh: Double,
    val materialWarning: String?,
    val evaluationMethod: String,
    val formulaSteps: String
)

data class HelicalGearResult(
    val normalModuleMm: Double,
    val transverseModuleMm: Double,
    val z1: Int,
    val z2: Int,
    val helixAngleDeg: Double,
    val normalPressureAngleDeg: Double,
    val transversePressureAngleDeg: Double,
    val faceWidthMm: Double,
    val inputRpm: Double,
    val inputPowerKw: Double,
    val gearRatio: Double,
    val outputRpm: Double,
    val pitchDiameter1Mm: Double,
    val pitchDiameter2Mm: Double,
    val tipDiameter1Mm: Double,
    val tipDiameter2Mm: Double,
    val centerDistanceMm: Double,
    val pitchVelocityMPerSec: Double,
    val inputTorqueNm: Double,
    val outputTorqueNm: Double,
    val tangentialForceFtN: Double,
    val axialForceFaN: Double,
    val radialForceFrN: Double,
    val normalForceFnN: Double,
    val virtualTeethZ1: Double,
    val hasUndercutRisk: Boolean,
    val estimatedBendingStressMpa: Double,
    val estimatedContactStressMpa: Double,
    val materialName: String,
    val allowableBendingStressMpa: Double,
    val allowableContactStressMpa: Double,
    val bendingSafetyFactorNf: Double,
    val contactSafetyFactorNh: Double,
    val materialWarning: String?,
    val evaluationMethod: String,
    val formulaSteps: String
)

internal data class GearMaterialProps(
    val allowableBendingMpa: Double,
    val allowableContactMpa: Double,
    val warning: String?
)

object GearCalculator {

    private fun resolveMaterialProps(matName: String): GearMaterialProps {
        val lower = matName.lowercase()
        return when {
            lower.contains("c45") || lower.contains("1.0503") || lower.contains("1.1191") ->
                GearMaterialProps(220.0, 550.0, null)
            lower.contains("16mncr5") || lower.contains("1.7131") ->
                GearMaterialProps(350.0, 1100.0, null)
            lower.contains("42crmo4") || lower.contains("1.7225") ->
                GearMaterialProps(380.0, 950.0, null)
            lower.contains("8620") || lower.contains("1.6523") ->
                GearMaterialProps(320.0, 1050.0, null)
            lower.contains("poliamid") || lower.contains("pa66") ->
                GearMaterialProps(45.0, 90.0, "Dikkat: Poliamid malzeme plastik esaslıdır, yüksek sıcaklıkta yük kapasitesi düşer.")
            else ->
                GearMaterialProps(200.0, 500.0, "KRİTİK TASARIM UYARISI: ${matName} için doğrulanmış malzeme dayanım verisi bulunamadı. 200/500 MPa değerleri yalnızca yazılımın geçici ön değerlendirme varsayımıdır; gerçek malzeme sertifikası ve ısıl işlem doğrulanmadan emniyet faktörleri tasarım/onay amacıyla KULLANILMAMALIDIR.")
        }
    }

    fun calculateSpurGear(
        module: Double,
        z1: Int,
        z2: Int,
        inputRpm: Double,
        inputPowerKw: Double,
        pressureAngleDeg: Double = 20.0,
        faceWidthMm: Double = 30.0,
        efficiency: Double = 0.98,
        materialName: String = "C45 (1.0503)"
    ): SpurGearResult {
        val m = module.coerceAtLeast(0.1)
        val teeth1 = z1.coerceAtLeast(6)
        val teeth2 = z2.coerceAtLeast(6)
        val n1 = inputRpm.coerceAtLeast(1.0)
        val power = inputPowerKw.coerceAtLeast(0.01)
        val alphaDeg = pressureAngleDeg.coerceIn(10.0, 35.0)
        val alphaRad = Math.toRadians(alphaDeg)
        val b = faceWidthMm.coerceAtLeast(1.0)
        val eff = efficiency.coerceIn(0.8, 1.0)

        // 1. Hatve ve Dış Çaplar: d = m·Z, da = m·(Z+2), df = m·(Z-2.5)
        val d1 = m * teeth1
        val d2 = m * teeth2
        val da1 = m * (teeth1 + 2)
        val da2 = m * (teeth2 + 2)
        val df1 = m * (teeth1 - 2.5)
        val df2 = m * (teeth2 - 2.5)
        val db1 = d1 * cos(alphaRad)
        val db2 = d2 * cos(alphaRad)
        val h = 2.25 * m

        // 2. Merkez Mesafesi ve Oran: a = (d1 + d2) / 2, i = Z2 / Z1
        val a = (d1 + d2) / 2.0
        val i = teeth2.toDouble() / teeth1.toDouble()
        val n2 = n1 / i

        // 3. Tork ve Güç: T = 9550·P / n
        val t1 = (9550.0 * power) / n1
        val t2 = t1 * i * eff

        // 4. Çevresel Hız: v = π·d·n / 60000 (m/s)
        val v = (PI * d1 * n1) / 60000.0

        // 5. Kuvvetler: Ft = 2000·T / d (N), Fr = Ft·tan(α), Fn = Ft / cos(α)
        val ft = (2000.0 * t1) / d1
        val fr = ft * tan(alphaRad)
        val fn = ft / cos(alphaRad)

        // 6. Alttan Kesilme Kontrolü: Zmin = 2 / sin²(α)
        val sinAlpha = sin(alphaRad)
        val zMin = (2.0 / (sinAlpha * sinAlpha)).toInt()
        val hasUndercut = teeth1 < zMin

        // 7. Diş Genişliği Oranı ve Ön Gerilme Değerlendirmeleri
        val psiM = b / m
        // Lewis form faktörü yaklaşık (20° standart): Y_F ≈ 0.154 - 0.912 / Z
        val yF = (0.154 - 0.912 / teeth1.toDouble()).coerceAtLeast(0.08)
        val sigmaF = ft / (b * m * yF)

        // Hertzian temas gerilmesi ön tahmini (çelik-çelik, Ze ≈ 190 MPa^0.5)
        val ze = 189.8
        val sigmaH = ze * sqrt((ft * (i + 1.0)) / (b * d1 * i * sin(2.0 * alphaRad).coerceAtLeast(0.01)))

        // 8. Malzeme ve Güvenlik Faktörleri
        val matProps = resolveMaterialProps(materialName)
        val allowableBending = matProps.allowableBendingMpa
        val allowableContact = matProps.allowableContactMpa
        val nf = if (sigmaF > 0.0) allowableBending / sigmaF else 999.0
        val nh = if (sigmaH > 0.0) allowableContact / sigmaH else 999.0

        val evalMethod = "Ön Değerlendirme (Lewis & Hertz yaklaşımları - ISO 6336-3 / AGMA 2001 ön inceleme)"

        val steps = buildString {
            appendLine("1. ÇAP VE GEOMETRİ HESAPLAMALARI:")
            appendLine("   • Pinyon Hatve Çapı: d₁ = m × Z₁ = $m × $teeth1 = ${String.format("%.2f", d1)} mm")
            appendLine("   • Çark Hatve Çapı: d₂ = m × Z₂ = $m × $teeth2 = ${String.format("%.2f", d2)} mm")
            appendLine("   • Pinyon Dış Çapı: da₁ = m × (Z₁ + 2) = $m × (${teeth1 + 2}) = ${String.format("%.2f", da1)} mm")
            appendLine("   • Çark Dış Çapı: da₂ = m × (Z₂ + 2) = $m × (${teeth2 + 2}) = ${String.format("%.2f", da2)} mm")
            appendLine("   • Diş Dibi Çapları: df₁ = ${String.format("%.2f", df1)} mm, df₂ = ${String.format("%.2f", df2)} mm")
            appendLine("   • Taban Dairesi Çapları: db₁ = ${String.format("%.2f", db1)} mm, db₂ = ${String.format("%.2f", db2)} mm")
            appendLine("   • Toplam Diş Yüksekliği: h = 2.25 × m = ${String.format("%.2f", h)} mm")
            appendLine("   • Eksen/Merkez Mesafesi: a = (d₁ + d₂) / 2 = ($d1 + $d2) / 2 = ${String.format("%.2f", a)} mm")
            appendLine()
            appendLine("2. KİNEMATİK VE TORK:")
            appendLine("   • Dişli Oranı: i = Z₂ / Z₁ = $teeth2 / $teeth1 = ${String.format("%.3f", i)}")
            appendLine("   • Çıkış Devri: n₂ = n₁ / i = $n1 / ${String.format("%.3f", i)} = ${String.format("%.1f", n2)} d/dk")
            appendLine("   • Giriş Torku: T₁ = 9550 × P / n₁ = 9550 × $power / $n1 = ${String.format("%.2f", t1)} N·m")
            appendLine("   • Çıkış Torku (η=%${(eff * 100).toInt()}): T₂ = T₁ × i × η = ${String.format("%.2f", t2)} N·m")
            appendLine("   • Çevresel Çizgisel Hız: v = π·d₁·n₁ / 60000 = ${String.format("%.2f", v)} m/s")
            appendLine()
            appendLine("3. DİŞ KUVVETLERİ:")
            appendLine("   • Teğetsel Kuvvet: Ft = 2000 × T₁ / d₁ = ${String.format("%.1f", ft)} N")
            appendLine("   • Radyal Kuvvet: Fr = Ft × tan(α) = ${String.format("%.1f", fr)} N")
            appendLine("   • Normal Bileşke Kuvveti: Fn = Ft / cos(α) = ${String.format("%.1f", fn)} N")
            appendLine()
            appendLine("4. MUKAVEMET VE GÜVENLİK KONTROLLERİ:")
            appendLine("   • Alttan Kesilme Limiti: Zmin = 2/sin²($alphaDeg°) ≈ $zMin diş (Pinyon: $teeth1 diş -> ${if (hasUndercut) "DİKKAT: Alttan kesilme riski var!" else "Uygun, kesilme yok."})")
            appendLine("   • Diş Genişliği / Modül Oranı: b/m = ${String.format("%.1f", psiM)} (Tavsiye edilen aralık: 8 - 16)")
            appendLine("   • Diş Dibi Eğilme Gerilmesi (Lewis): σF ≈ ${String.format("%.1f", sigmaF)} MPa")
            appendLine("   • Yüzey Temas Gerilmesi (Hertz): σH ≈ ${String.format("%.1f", sigmaH)} MPa")
            appendLine("   • Seçilen Malzeme: $materialName")
            appendLine("   • İzin Verilen Eğilme Dayanımı (σ_FP): $allowableBending MPa")
            appendLine("   • İzin Verilen Temas Dayanımı (σ_HP): $allowableContact MPa")
            appendLine("   • Eğilme Emniyet Faktörü (n_F = σ_FP / σ_F): ${String.format("%.2f", nf)}")
            appendLine("   • Temas Emniyet Faktörü (n_H = σ_HP / σ_H): ${String.format("%.2f", nh)}")
            if (matProps.warning != null) {
                appendLine("   • UYARI: ${matProps.warning}")
            }
            appendLine()
            appendLine("5. HESAPLAMA YÖNTEMİ:")
            appendLine("   • $evalMethod")
        }

        return SpurGearResult(
            moduleMm = m,
            z1 = teeth1,
            z2 = teeth2,
            pressureAngleDeg = alphaDeg,
            faceWidthMm = b,
            inputRpm = n1,
            inputPowerKw = power,
            gearRatio = i,
            outputRpm = n2,
            pitchDiameter1Mm = d1,
            pitchDiameter2Mm = d2,
            tipDiameter1Mm = da1,
            tipDiameter2Mm = da2,
            rootDiameter1Mm = df1,
            rootDiameter2Mm = df2,
            baseDiameter1Mm = db1,
            baseDiameter2Mm = db2,
            toothHeightMm = h,
            centerDistanceMm = a,
            pitchVelocityMPerSec = v,
            inputTorqueNm = t1,
            outputTorqueNm = t2,
            tangentialForceN = ft,
            radialForceN = fr,
            normalForceN = fn,
            minTeethNoUndercut = zMin,
            hasUndercutRisk = hasUndercut,
            faceWidthRatio = psiM,
            estimatedBendingStressMpa = sigmaF,
            estimatedContactStressMpa = sigmaH,
            materialName = materialName,
            allowableBendingStressMpa = allowableBending,
            allowableContactStressMpa = allowableContact,
            bendingSafetyFactorNf = nf,
            contactSafetyFactorNh = nh,
            materialWarning = matProps.warning,
            evaluationMethod = evalMethod,
            formulaSteps = steps
        )
    }

    fun calculateHelicalGear(
        normalModule: Double,
        z1: Int,
        z2: Int,
        helixAngleDeg: Double,
        normalPressureAngleDeg: Double = 20.0,
        faceWidthMm: Double = 40.0,
        inputRpm: Double = 1450.0,
        inputPowerKw: Double = 7.5,
        efficiency: Double = 0.98,
        materialName: String = "C45 (1.0503)"
    ): HelicalGearResult {
        val mn = normalModule.coerceAtLeast(0.1)
        val teeth1 = z1.coerceAtLeast(6)
        val teeth2 = z2.coerceAtLeast(6)
        val betaDeg = helixAngleDeg.coerceIn(0.0, 45.0)
        val betaRad = Math.toRadians(betaDeg)
        val alphaNDeg = normalPressureAngleDeg.coerceIn(10.0, 35.0)
        val alphaNRad = Math.toRadians(alphaNDeg)
        val b = faceWidthMm.coerceAtLeast(1.0)
        val n1 = inputRpm.coerceAtLeast(1.0)
        val power = inputPowerKw.coerceAtLeast(0.01)
        val eff = efficiency.coerceIn(0.8, 1.0)

        // 1. Enine Modül: mt = mn / cos(β)
        val cosBeta = cos(betaRad).coerceAtLeast(0.001)
        val mt = mn / cosBeta

        // 2. Enine Basınç Açısı: tan(αt) = tan(αn) / cos(β)
        val tanAlphaT = tan(alphaNRad) / cosBeta
        val alphaTRad = atan(tanAlphaT)
        val alphaTDeg = Math.toDegrees(alphaTRad)

        // 3. Hatve ve Dış Çaplar: d = mt·Z, da = d + 2·mn
        val d1 = mt * teeth1
        val d2 = mt * teeth2
        val da1 = d1 + 2.0 * mn
        val da2 = d2 + 2.0 * mn

        // 4. Eksen Mesafesi ve Dişli Oranı: a = (d1 + d2) / 2
        val a = (d1 + d2) / 2.0
        val i = teeth2.toDouble() / teeth1.toDouble()
        val n2 = n1 / i

        // 5. Torklar: T = 9550·P / n
        val t1 = (9550.0 * power) / n1
        val t2 = t1 * i * eff

        // 6. Çevresel Hız: v = π·d₁·n₁ / 60000
        val v = (PI * d1 * n1) / 60000.0

        // 7. Kuvvetler:
        // Teğetsel: Ft = 2000·T₁ / d₁
        // Eksenel: Fa = Ft·tan(β)
        // Radyal: Fr = Ft·tan(αt) = Ft·tan(αn) / cos(β)
        // Normal: Fn = Ft / (cos(αn)·cos(β))
        val ft = (2000.0 * t1) / d1
        val fa = ft * tan(betaRad)
        val fr = ft * tanAlphaT
        val fn = ft / (cos(alphaNRad) * cosBeta)

        // 8. Sanal Diş Sayısı ve Alttan Kesilme: Zv = Z / cos³(β)
        val cosBeta3 = cosBeta * cosBeta * cosBeta
        val zv1 = teeth1 / cosBeta3
        val hasUndercut = zv1 < 17.0

        // 9. Ön Gerilme Değerlendirmeleri
        val yF = (0.154 - 0.912 / zv1).coerceAtLeast(0.08)
        val sigmaF = (ft * yF) / (b * mn * cosBeta)

        val ze = 189.8
        val sigmaH = ze * sqrt((ft * (i + 1.0)) / (b * d1 * i * sin(2.0 * alphaTRad).coerceAtLeast(0.01)))

        // 10. Malzeme ve Güvenlik Faktörleri
        val matProps = resolveMaterialProps(materialName)
        val allowableBending = matProps.allowableBendingMpa
        val allowableContact = matProps.allowableContactMpa
        val nf = if (sigmaF > 0.0) allowableBending / sigmaF else 999.0
        val nh = if (sigmaH > 0.0) allowableContact / sigmaH else 999.0

        val evalMethod = "Ön Değerlendirme (Helisel Lewis & Hertz - ISO 6336-3 / AGMA 2001 ön inceleme)"

        val steps = buildString {
            appendLine("1. ENİNE PARAMETRELER VE ÇAPLAR:")
            appendLine("   • Normal Modül: mn = $mn mm, Helis Açısı: β = $betaDeg°")
            appendLine("   • Enine Modül: mt = mn / cos(β) = $mn / ${String.format("%.4f", cosBeta)} = ${String.format("%.3f", mt)} mm")
            appendLine("   • Enine Basınç Açısı: tan(αt) = tan(αn)/cos(β) -> αt = ${String.format("%.2f", alphaTDeg)}° (αn = $alphaNDeg°)")
            appendLine("   • Pinyon Hatve Çapı: d₁ = mt × Z₁ = ${String.format("%.3f", mt)} × $teeth1 = ${String.format("%.2f", d1)} mm")
            appendLine("   • Çark Hatve Çapı: d₂ = mt × Z₂ = ${String.format("%.3f", mt)} × $teeth2 = ${String.format("%.2f", d2)} mm")
            appendLine("   • Dış Çaplar: da₁ = ${String.format("%.2f", da1)} mm, da₂ = ${String.format("%.2f", da2)} mm")
            appendLine("   • Eksen Mesafesi: a = (d₁ + d₂) / 2 = ${String.format("%.2f", a)} mm")
            appendLine()
            appendLine("2. HIZ VE TORK AKTARIMI:")
            appendLine("   • Dişli Oranı: i = Z₂ / Z₁ = $teeth2 / $teeth1 = ${String.format("%.3f", i)}")
            appendLine("   • Çıkış Devri: n₂ = n₁ / i = ${String.format("%.1f", n2)} d/dk")
            appendLine("   • Giriş Torku: T₁ = 9550 × $power / $n1 = ${String.format("%.2f", t1)} N·m")
            appendLine("   • Çıkış Torku (η=%${(eff * 100).toInt()}): T₂ = ${String.format("%.2f", t2)} N·m")
            appendLine("   • Çevresel Hız: v = ${String.format("%.2f", v)} m/s")
            appendLine()
            appendLine("3. HELİSEL DİŞ KUVVETLERİ (3-BOYUTLU VEKTÖR):")
            appendLine("   • Teğetsel Kuvvet (Ft): Ft = 2000 × T₁ / d₁ = ${String.format("%.1f", ft)} N")
            appendLine("   • Eksenel Kuvvet (Fa): Fa = Ft × tan(β) = ${String.format("%.1f", fa)} N (Yataklama için kritik!)")
            appendLine("   • Radyal Kuvvet (Fr): Fr = Ft × tan(αt) = ${String.format("%.1f", fr)} N")
            appendLine("   • Normal Bileşke Kuvvet (Fn): Fn = Ft / (cos(αn)·cos(β)) = ${String.format("%.1f", fn)} N")
            appendLine()
            appendLine("4. MUKAVEMET VE GÜVENLİK KONTROLLERİ:")
            appendLine("   • Eşdeğer Sanal Diş Sayısı: Zv₁ = Z₁ / cos³(β) = ${String.format("%.1f", zv1)} (Kesilme sınırı ≈ 17)")
            appendLine("   • Alttan Kesilme Durumu: ${if (hasUndercut) "DİKKAT: Zv1 < 17, alttan kesilme riski var!" else "Uygun, kesilme yok."}")
            appendLine("   • Diş Dibi Eğilme Gerilmesi: σF ≈ ${String.format("%.1f", sigmaF)} MPa")
            appendLine("   • Yüzey Temas Gerilmesi (Hertz): σH ≈ ${String.format("%.1f", sigmaH)} MPa")
            appendLine("   • Seçilen Malzeme: $materialName")
            appendLine("   • İzin Verilen Eğilme Dayanımı (σ_FP): $allowableBending MPa")
            appendLine("   • İzin Verilen Temas Dayanımı (σ_HP): $allowableContact MPa")
            appendLine("   • Eğilme Emniyet Faktörü (n_F = σ_FP / σ_F): ${String.format("%.2f", nf)}")
            appendLine("   • Temas Emniyet Faktörü (n_H = σ_HP / σ_H): ${String.format("%.2f", nh)}")
            if (matProps.warning != null) {
                appendLine("   • UYARI: ${matProps.warning}")
            }
            appendLine()
            appendLine("5. HESAPLAMA YÖNTEMİ:")
            appendLine("   • $evalMethod")
        }

        return HelicalGearResult(
            normalModuleMm = mn,
            transverseModuleMm = mt,
            z1 = teeth1,
            z2 = teeth2,
            helixAngleDeg = betaDeg,
            normalPressureAngleDeg = alphaNDeg,
            transversePressureAngleDeg = alphaTDeg,
            faceWidthMm = b,
            inputRpm = n1,
            inputPowerKw = power,
            gearRatio = i,
            outputRpm = n2,
            pitchDiameter1Mm = d1,
            pitchDiameter2Mm = d2,
            tipDiameter1Mm = da1,
            tipDiameter2Mm = da2,
            centerDistanceMm = a,
            pitchVelocityMPerSec = v,
            inputTorqueNm = t1,
            outputTorqueNm = t2,
            tangentialForceFtN = ft,
            axialForceFaN = fa,
            radialForceFrN = fr,
            normalForceFnN = fn,
            virtualTeethZ1 = zv1,
            hasUndercutRisk = hasUndercut,
            estimatedBendingStressMpa = sigmaF,
            estimatedContactStressMpa = sigmaH,
            materialName = materialName,
            allowableBendingStressMpa = allowableBending,
            allowableContactStressMpa = allowableContact,
            bendingSafetyFactorNf = nf,
            contactSafetyFactorNh = nh,
            materialWarning = matProps.warning,
            evaluationMethod = evalMethod,
            formulaSteps = steps
        )
    }
}
