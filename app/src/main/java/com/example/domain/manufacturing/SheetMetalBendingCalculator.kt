package com.example.domain.manufacturing

import com.example.domain.platform.EngineeringFormulaInfo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.tan

/**
 * 3. Sac İşleme ve Büküm Hesaplama Motoru (DIN 6935 & Abkant Hava Bükümü)
 * Kapsam: Sac açınım boyu, büküm payı (BA), dış gerileme (OSSB), büküm düzeltmesi (BD),
 * iç büküm yarıçapı (ri), K-faktörü tahmini/override, V-kalıp seçimi, minimum flanş,
 * doğal hava bükümü radyüsü ve abkant büküm kuvveti (kN / metrik tonf).
 */
object SheetMetalBendingCalculator {

    private val standardVDiesMm = listOf(4, 6, 8, 10, 12, 16, 20, 24, 25, 32, 40, 50, 63, 80, 100, 125)

    data class BendingRequest(
        val materialPreset: SheetMetalMaterialPreset = SheetMetalMaterialPreset.S235_LOW_CARBON,
        val customTensileStrengthMpa: Double = 380.0,
        val customDensityGcm3: Double = 7.85,
        val bendingMode: BendingMode = BendingMode.AIR_BENDING,
        val thicknessMm: Double = 3.0,
        val bendAngleDeg: Double = 90.0,
        val insideRadiusMm: Double = 3.0,
        val useAutoKFactor: Boolean = true,
        val manualKFactor: Double = 0.40,
        val flange1ExternalMm: Double = 50.0,
        val flange2ExternalMm: Double = 80.0,
        val extraFlangesTotalMm: Double = 0.0,
        val bendCount: Int = 1,
        val bendLineLengthMm: Double = 1000.0,
        val blankWidthMm: Double? = null,
        val blankQuantity: Int = 1,
        val nestingScrapPercent: Double = 0.0,
        val useAutoVDie: Boolean = true,
        val manualVDieMm: Double = 24.0
    )

    /**
     * r_i / t oranına ve malzeme davranışına dayalı referans K-faktörü önerisi.
     * Varsayım olarak kullanıcıya açıkça sunulur.
     */
    fun recommendKFactor(thicknessMm: Double, insideRadiusMm: Double, preset: SheetMetalMaterialPreset): Double {
        if (thicknessMm <= 0.0) return preset.typicalKFactorAirBend
        val ratio = insideRadiusMm / thicknessMm
        val base = when {
            ratio < 0.5 -> 0.33
            ratio < 1.0 -> 0.36
            ratio <= 2.0 -> 0.40
            ratio <= 4.0 -> 0.44
            else -> 0.47
        }
        val offset = when (preset) {
            SheetMetalMaterialPreset.ALUMINUM_5052_5754 -> -0.02
            SheetMetalMaterialPreset.STAINLESS_304 -> 0.02
            else -> 0.0
        }
        return (base + offset).coerceIn(0.25, 0.50)
    }

    fun recommendVDieMm(thicknessMm: Double): Double {
        val targetRatio = when {
            thicknessMm <= 2.5 -> 6.0 * thicknessMm
            thicknessMm <= 8.0 -> 8.0 * thicknessMm
            thicknessMm <= 12.0 -> 10.0 * thicknessMm
            else -> 12.0 * thicknessMm
        }
        return standardVDiesMm.minByOrNull { abs(it - targetRatio) }?.toDouble() ?: (8.0 * thicknessMm)
    }

    fun calculate(req: BendingRequest): ManufacturingCalculationResult {
        val errors = mutableListOf<String>()
        val tensileMpa = if (req.materialPreset == SheetMetalMaterialPreset.CUSTOM) {
            req.customTensileStrengthMpa
        } else {
            req.materialPreset.defaultTensileMpa
        }
        val densityGcm3 = if (req.materialPreset == SheetMetalMaterialPreset.CUSTOM) {
            req.customDensityGcm3
        } else {
            req.materialPreset.densityGcm3
        }
        val effectiveBlankWidthMm = req.blankWidthMm ?: req.bendLineLengthMm

        if (!req.thicknessMm.isFinite() || req.thicknessMm <= 0.0) {
            errors.add("Sac kalınlığı (t) sıfırdan büyük olmalıdır.")
        }
        if (!req.bendAngleDeg.isFinite() || req.bendAngleDeg <= 0.0 || req.bendAngleDeg >= 180.0) {
            errors.add("Büküm açısı (θ) 0° ile 180° arasında olmalıdır (örn. 90° dik açı).")
        }
        if (!req.insideRadiusMm.isFinite() || req.insideRadiusMm < 0.0) {
            errors.add("İç büküm yarıçapı (ri) negatif olamaz.")
        }
        val kFactor = if (req.useAutoKFactor) {
            recommendKFactor(req.thicknessMm, req.insideRadiusMm, req.materialPreset)
        } else {
            req.manualKFactor
        }
        if (!kFactor.isFinite() || kFactor <= 0.0 || kFactor > 0.55) {
            errors.add("K-faktörü 0 ile 0.55 arasında olmalıdır (genellikle 0.30–0.50).")
        }
        if (!req.flange1ExternalMm.isFinite() || req.flange1ExternalMm <= 0.0 ||
            !req.flange2ExternalMm.isFinite() || req.flange2ExternalMm <= 0.0
        ) {
            errors.add("Dış flanş ölçüleri (L1, L2) sıfırdan büyük olmalıdır.")
        }
        if (!req.extraFlangesTotalMm.isFinite() || req.extraFlangesTotalMm < 0.0) {
            errors.add("İlave flanş uzunlukları toplamı negatif olamaz.")
        }
        if (req.bendCount <= 0) {
            errors.add("Büküm sayısı en az 1 olmalıdır.")
        }
        if (!req.bendLineLengthMm.isFinite() || req.bendLineLengthMm <= 0.0) {
            errors.add("Büküm hattı boyu (Lb) sıfırdan büyük olmalıdır.")
        }
        if (!effectiveBlankWidthMm.isFinite() || effectiveBlankWidthMm <= 0.0) {
            errors.add("Sac kesim genişliği (W) sıfırdan büyük olmalıdır.")
        }
        if (req.blankQuantity <= 0) {
            errors.add("Sac kesim parça adedi en az 1 olmalıdır.")
        }
        if (!req.nestingScrapPercent.isFinite() || req.nestingScrapPercent < 0.0 || req.nestingScrapPercent >= 80.0) {
            errors.add("Kesim / nesting fire payı %0 ile %80 arasında olmalıdır.")
        }
        if (!tensileMpa.isFinite() || tensileMpa <= 0.0) {
            errors.add("Malzeme çekme dayanımı (Rm) sıfırdan büyük olmalıdır.")
        }
        if (!densityGcm3.isFinite() || densityGcm3 <= 0.0) {
            errors.add("Malzeme yoğunluğu (ρ) sıfırdan büyük olmalıdır.")
        }

        val vDieMm = if (req.useAutoVDie) recommendVDieMm(req.thicknessMm) else req.manualVDieMm
        if (!vDieMm.isFinite() || vDieMm <= 0.0) {
            errors.add("V-kalıp açıklığı (V) sıfırdan büyük olmalıdır.")
        }

        val standards = listOf("DIN_6935", "EN_10025")
        if (errors.isNotEmpty()) {
            return mfgErrorResult(
                moduleKey = "mfg_sheet_bending",
                titleTr = "Sac İşleme ve Büküm Hesaplama",
                errors = errors,
                standardIds = standards
            )
        }

        // Büküm Payı (BA) ve Dış Gerileme (OSSB) & Büküm Düzeltmesi (BD)
        val angleRad = Math.toRadians(req.bendAngleDeg)
        val neutralRadiusMm = req.insideRadiusMm + kFactor * req.thicknessMm
        val bendAllowanceMm = angleRad * neutralRadiusMm
        val ossbMm = tan(angleRad / 2.0) * (req.insideRadiusMm + req.thicknessMm)
        val bendDeductionMm = 2.0 * ossbMm - bendAllowanceMm

        val sumFlangesMm = req.flange1ExternalMm + req.flange2ExternalMm + req.extraFlangesTotalMm
        val flatLengthMm = sumFlangesMm - (req.bendCount * bendDeductionMm)

        // Sac kesim alanı ve ağırlık hesabı (1 mm * 1 m² = 1 dm³; ρ [g/cm³] = ρ [kg/dm³])
        val unitAreaWeightKgM2 = req.thicknessMm * densityGcm3
        val singleBlankAreaM2 = (flatLengthMm * effectiveBlankWidthMm) / 1_000_000.0
        val singleBlankWeightKg = (flatLengthMm * effectiveBlankWidthMm * req.thicknessMm * densityGcm3) / 1_000_000.0
        val batchNetWeightKg = singleBlankWeightKg * req.blankQuantity
        val batchGrossWeightKg = batchNetWeightKg * (1.0 + req.nestingScrapPercent / 100.0)

        // V-Kalıp parametreleri
        val vOverTRatio = vDieMm / req.thicknessMm
        val naturalInsideRadiusAirMm = 0.16 * vDieMm
        val practicalMinInsideFlangeMm = 0.7 * vDieMm

        // Abkant hava büküm kuvveti: F_air [kN] = (1.42 * Rm [MPa] * Lb [mm] * t² [mm²]) / (1000 * V [mm])
        val airBendingForceKn = (1.42 * tensileMpa * req.bendLineLengthMm * req.thicknessMm * req.thicknessMm) /
            (1000.0 * vDieMm)
        val modeMultiplier = when (req.bendingMode) {
            BendingMode.AIR_BENDING -> 1.0
            BendingMode.BOTTOMING -> 3.5
            BendingMode.COINING -> 8.0
        }
        val estimatedForceKn = airBendingForceKn * modeMultiplier
        val estimatedForceTonf = estimatedForceKn / 9.80665
        val forcePerMeterKnM = estimatedForceKn / (req.bendLineLengthMm / 1000.0)
        val forcePerMeterTonM = forcePerMeterKnM / 9.80665

        val warnings = mutableListOf<String>()
        if (flatLengthMm <= 0.0) {
            return mfgErrorResult(
                moduleKey = "mfg_sheet_bending",
                titleTr = "Sac İşleme ve Büküm Hesaplama",
                errors = listOf("Hesaplanan sac açınım boyu sıfır veya negatif çıktı (${fmtMfg(flatLengthMm)} mm). Girilen flanş ölçüleri çok küçük veya büküm sayısı uyumsuz."),
                standardIds = standards
            )
        }
        if (vOverTRatio < 6.0) {
            warnings.add("V / t oranı = ${fmtMfg(vOverTRatio, 1)} (< 6t): Kalıp açıklığı çok dar! Abkant tonajı aşırı yükselir, kalıp kenarında derin iz kalır ve dış lifte çatlama riski oluşur.")
        } else if (vOverTRatio > 12.0) {
            warnings.add("V / t oranı = ${fmtMfg(vOverTRatio, 1)} (> 12t): Kalıp açıklığı geniş; doğal iç yarıçap büyür ve büküm açısı tutarlılığı azalabilir.")
        }
        if (req.flange1ExternalMm < practicalMinInsideFlangeMm || req.flange2ExternalMm < practicalMinInsideFlangeMm) {
            warnings.add("Flanşlardan biri önerilen minimum destek boyundan (~${fmtMfg(practicalMinInsideFlangeMm)} mm ≈ 0.7·V) küçük! Sac büküm sırasında V-kalıp içine düşebilir.")
        }
        if (req.insideRadiusMm < req.thicknessMm * 0.8 &&
            req.materialPreset in setOf(SheetMetalMaterialPreset.ALUMINUM_6061_T6, SheetMetalMaterialPreset.S355_HIGH_STRENGTH)
        ) {
            warnings.add("${req.materialPreset.labelTr} için iç yarıçap (ri < 0.8·t) çok keskin; çatlama olmaması için ri ≥ 1.5t–2.5t ve hadde yönüne dik büküm değerlendirin.")
        }
        if (req.bendingMode == BendingMode.AIR_BENDING && abs(req.insideRadiusMm - naturalInsideRadiusAirMm) > req.thicknessMm) {
            warnings.add("Hava bükümünde doğal iç yarıçap V-kalıba bağlı olarak yaklaşık ~0.16·V = ${fmtMfg(naturalInsideRadiusAirMm)} mm civarında oluşur; açınım hesabını bu doğal yarıçapla kontrol edin.")
        }
        if (req.bendingMode != BendingMode.AIR_BENDING) {
            warnings.add("${req.bendingMode.labelTr} seçildi: Tonaj çarpanı (~${modeMultiplier}×) yaklaşık ön kestirimdir; pres kapasitesini ve kalıp maksimum izin verilen kN/m yükünü mutlaka kontrol edin.")
        }
        warnings.add(
            "Kullanılan Varsayımlar: K = ${fmtMfg(kFactor, 3)} (${if (req.useAutoKFactor) "malzeme + ri/t tahmini" else "manuel"}), Rm = ${fmtMfg(tensileMpa, 0)} MPa, ρ = ${fmtMfg(densityGcm3, 2)} g/cm³, V = ${fmtMfg(vDieMm, 0)} mm; gerçek açınım atölyede deneme bükümüyle kalibre edilmelidir."
        )

        return ManufacturingCalculationResult(
            moduleKey = "mfg_sheet_bending",
            titleTr = "Sac Açınım Boyu, Kesim Ağırlığı & Abkant Kuvveti",
            isValid = true,
            primaryLabel = "Açınım (L_flat) / Abkant Tonajı / Kesim Ağırlığı",
            primaryValue = "${fmtMfg(flatLengthMm, 2)} mm • ${fmtMfg(estimatedForceTonf, 1)} tonf",
            primaryUnit = "• ${fmtMfg(singleBlankWeightKg, 3)} kg/adet (${fmtMfg(estimatedForceKn, 1)} kN)",
            inputs = listOf(
                mfgParam("material", "Malzeme & Rm / ρ", req.materialPreset.labelTr, "(Rm=${fmtMfg(tensileMpa, 0)} MPa, ρ=${fmtMfg(densityGcm3, 2)} g/cm³)", tensileMpa),
                mfgParam("mode", "Büküm Yöntemi", req.bendingMode.labelTr, ""),
                mfgParam("t_angle", "Sac Kalınlığı (t) / Açı (θ)", "${fmtMfg(req.thicknessMm, 2)} mm", "/ ${fmtMfg(req.bendAngleDeg, 1)}°", req.thicknessMm),
                mfgParam("ri_k", "İç Yarıçap (ri) / K-Faktörü", "${fmtMfg(req.insideRadiusMm, 2)} mm", "/ K=${fmtMfg(kFactor, 3)}", kFactor),
                mfgParam("flanges", "Dış Flanşlar (L1 + L2 + Ek)", "${fmtMfg(req.flange1ExternalMm)} + ${fmtMfg(req.flange2ExternalMm)} + ${fmtMfg(req.extraFlangesTotalMm)}", "mm (${req.bendCount} büküm)", sumFlangesMm),
                mfgParam("lb_w", "Büküm Boyu (Lb) / Kesim Genişliği (W)", "${fmtMfg(req.bendLineLengthMm, 0)} mm", "/ W=${fmtMfg(effectiveBlankWidthMm, 0)} mm (${req.blankQuantity} adet)", effectiveBlankWidthMm),
                mfgParam("v_die", "V-Kalıp Açıklığı (V)", fmtMfg(vDieMm, 1), "mm (${fmtMfg(vOverTRatio, 1)}×t)", vDieMm)
            ),
            results = listOf(
                mfgParam("flat_len", "Toplam Açınım Boyu (L_flat)", fmtMfg(flatLengthMm, 2), "mm", flatLengthMm),
                mfgParam("ba", "Büküm Payı (BA)", fmtMfg(bendAllowanceMm, 3), "mm / büküm", bendAllowanceMm),
                mfgParam("ossb", "Dış Gerileme (OSSB)", fmtMfg(ossbMm, 3), "mm", ossbMm),
                mfgParam("bd", "Büküm Düzeltmesi (BD)", fmtMfg(bendDeductionMm, 3), "mm / büküm", bendDeductionMm),
                mfgParam("unit_area_kg_m2", "Sac Birim Alan Ağırlığı", fmtMfg(unitAreaWeightKgM2, 3), "kg/m²", unitAreaWeightKgM2),
                mfgParam("blank_area_m2", "Tek Parça Kesim Alanı", fmtMfg(singleBlankAreaM2, 4), "m² (${fmtMfg(flatLengthMm, 1)}×${fmtMfg(effectiveBlankWidthMm, 1)} mm)", singleBlankAreaM2),
                mfgParam("single_blank_kg", "Tek Parça Sac Kesim Ağırlığı", fmtMfg(singleBlankWeightKg, 3), "kg (${fmtMfg(singleBlankWeightKg * 1000.0, 1)} g)", singleBlankWeightKg),
                mfgParam("batch_blank_kg", "Toplam Sac Kesim Ağırlığı (${req.blankQuantity} adet)", fmtMfg(batchGrossWeightKg, 3), if (req.nestingScrapPercent > 0.0) "kg (Net: ${fmtMfg(batchNetWeightKg, 3)} kg + %${fmtMfg(req.nestingScrapPercent, 1)} fire)" else "kg", batchGrossWeightKg),
                mfgParam("force_kn", "Gerekli Abkant Kuvveti (F)", "${fmtMfg(estimatedForceKn, 1)} kN", "(${fmtMfg(estimatedForceTonf, 2)} tonf)", estimatedForceKn),
                mfgParam("force_per_m", "Birim Boy Başına Yük", "${fmtMfg(forcePerMeterKnM, 1)} kN/m", "(${fmtMfg(forcePerMeterTonM, 2)} ton/m)", forcePerMeterKnM),
                mfgParam("rec_v_die", "Önerilen V-Kalıp / Doğal ri", "${fmtMfg(recommendVDieMm(req.thicknessMm), 0)} mm", "(Doğal ri ≈ ${fmtMfg(naturalInsideRadiusAirMm, 2)} mm)", naturalInsideRadiusAirMm),
                mfgParam("b_min", "Minimum Flanş Boyu (0.7·V)", fmtMfg(practicalMinInsideFlangeMm, 1), "mm", practicalMinInsideFlangeMm)
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Büküm Payı (BA)", "BA = (π · θ / 180) · (ri + K · t)", "DIN 6935 / Nötr Eksen"),
                EngineeringFormulaInfo("Dış Gerileme & Büküm Düzeltmesi", "OSSB = tan(θ / 2) · (ri + t)  |  BD = 2 · OSSB − BA", "DIN 6935 Dış Ölçü"),
                EngineeringFormulaInfo("Sac Açınım Boyu", "L_flat = ∑L_dış − N_büküm · BD", "Sac Açınımı"),
                EngineeringFormulaInfo("Sac Kesim Ağırlığı", "m_sac = (L_flat · W · t · ρ) / 10⁶ [kg]  |  w_m² = t · ρ [kg/m²]", "Geometrik Kütle"),
                EngineeringFormulaInfo("Hava Bükümü Abkant Kuvveti", "F [kN] = (1.42 · Rm · Lb · t²) / (1000 · V)  |  tonf = F / 9.80665", "Abkant Pres Mekaniği")
            ),
            steps = listOf(
                "1) Nötr eksen yarıçapı r_n = ${fmtMfg(req.insideRadiusMm)} + ${fmtMfg(kFactor, 3)} × ${fmtMfg(req.thicknessMm)} = ${fmtMfg(neutralRadiusMm, 3)} mm",
                "2) BA = ${fmtMfg(bendAllowanceMm, 3)} mm | OSSB = ${fmtMfg(ossbMm, 3)} mm | BD = ${fmtMfg(bendDeductionMm, 3)} mm",
                "3) L_flat = ${fmtMfg(sumFlangesMm)} − (${req.bendCount} × ${fmtMfg(bendDeductionMm, 3)}) = ${fmtMfg(flatLengthMm, 2)} mm",
                "4) Sac kesim ağırlığı (${fmtMfg(flatLengthMm, 1)} × ${fmtMfg(effectiveBlankWidthMm, 1)} × ${fmtMfg(req.thicknessMm, 2)} mm, ρ=${fmtMfg(densityGcm3, 2)} g/cm³) = ${fmtMfg(singleBlankWeightKg, 3)} kg/adet (${fmtMfg(unitAreaWeightKgM2, 2)} kg/m²) | Toplam = ${fmtMfg(batchGrossWeightKg, 3)} kg",
                "5) V = ${fmtMfg(vDieMm, 0)} mm (${fmtMfg(vOverTRatio, 1)}t), b_min ≈ ${fmtMfg(practicalMinInsideFlangeMm, 1)} mm | Abkant F = ${fmtMfg(estimatedForceKn, 1)} kN (${fmtMfg(estimatedForceTonf, 2)} tonf)"
            ),
            standardReferences = standards,
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "Dış ölçülendirme esaslı DIN 6935 büküm düzeltmesi (BD) ile sac açınım boyu, tek parça/seri sac kesim ağırlığı, V-kalıp güvenliği ve abkant tonaj ihtiyacı hesaplanmıştır."
        )
    }
}
