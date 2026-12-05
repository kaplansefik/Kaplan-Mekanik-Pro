package com.example.domain.manufacturing

import com.example.domain.platform.EngineeringFormulaInfo
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * 4. Kaynak Mühendisliği Hesaplama Motoru
 * Kapsam:
 * - Kaynak dikişi uzunluğu (sürekli / aralıklı), köşe kaynak bacak z / boğaz a = z / √2,
 *   V/X alın kaynağı kesit alanı Aw, kaynak metrajı ve dolgu hacmi.
 * - Tel / elektrot tüketimi (ergime/döşeme verimi), koruyucu gaz tüketimi, kaynak süresi ve maliyet.
 * - KRİTİK GÜVENLİK KAPISI: Yapısal çelik sınıfı, tasarım yükü (F_Ed) ve kısmi güvenlik katsayısı
 *   (γ_M2) eksiksiz verilmeden ASLA kesin yapısal dayanım / güvenlik onayı vermez.
 */
object WeldingEngineeringCalculator {

    data class WeldingRequest(
        val process: WeldingProcessType = WeldingProcessType.GMAW_MIG_MAG,
        val jointType: WeldJointType = WeldJointType.FILLET,
        val isIntermittentWeld: Boolean = false,
        val continuousLengthMm: Double = 1000.0,
        val intermittentStitchCount: Int = 10,
        val intermittentStitchLengthMm: Double = 50.0,
        val filletSideCount: Int = 1,
        val filletInputIsThroatA: Boolean = false,
        val filletSizeMm: Double = 5.0,
        val plateThicknessMm: Double = 10.0,
        val buttRootGapMm: Double = 2.0,
        val buttBevelAngleDeg: Double = 60.0,
        val passCount: Int = 1,
        val travelSpeedMmMin: Double = 320.0,
        val materialPreset: WeldMaterialPreset? = null,
        val fillerDensityGcm3: Double = 7.85,
        val basePlateWidthMm: Double? = null,
        val customDepositionEfficiency: Double? = null,
        val shieldingGasFlowLMin: Double = 15.0,
        val fillerCostPerKg: Double = 140.0,
        val gasCostPerM3: Double = 180.0,
        val laborHourlyCost: Double = 650.0,
        val includeStructuralCheck: Boolean = false,
        val steelPreset: WeldSteelPreset = WeldSteelPreset.NONE_OMITTED,
        val designForceKn: Double? = null,
        val gammaM2: Double? = 1.25
    )

    fun calculate(req: WeldingRequest): ManufacturingCalculationResult {
        val errors = mutableListOf<String>()
        val effectiveDensityGcm3 = req.materialPreset
            ?.takeIf { it != WeldMaterialPreset.CUSTOM }
            ?.densityGcm3
            ?: req.fillerDensityGcm3

        if (req.isIntermittentWeld) {
            if (req.intermittentStitchCount <= 0 || !req.intermittentStitchLengthMm.isFinite() || req.intermittentStitchLengthMm <= 0.0) {
                errors.add("Aralıklı kaynak için dikiş adedi (≥1) ve tek dikiş boyu (>0 mm) geçerli olmalıdır.")
            }
        } else {
            if (!req.continuousLengthMm.isFinite() || req.continuousLengthMm <= 0.0) {
                errors.add("Kaynak dikiş uzunluğu sıfırdan büyük olmalıdır.")
            }
        }

        if (req.jointType == WeldJointType.FILLET) {
            if (!req.filletSizeMm.isFinite() || req.filletSizeMm <= 0.0) {
                errors.add("Köşe kaynak ölçüsü (z veya a) sıfırdan büyük olmalıdır.")
            }
            if (req.filletSideCount !in 1..2) {
                errors.add("Köşe kaynak taraf sayısı 1 veya 2 olmalıdır.")
            }
            if (!req.plateThicknessMm.isFinite() || req.plateThicknessMm < 0.0) {
                errors.add("Ana parça sac kalınlığı (t) negatif olamaz.")
            }
        } else {
            if (!req.plateThicknessMm.isFinite() || req.plateThicknessMm <= 0.0) {
                errors.add("Alın kaynağı için parça kalınlığı (t) sıfırdan büyük olmalıdır.")
            }
            if (!req.buttRootGapMm.isFinite() || req.buttRootGapMm < 0.0) {
                errors.add("Kök açıklığı (b) negatif olamaz.")
            }
            if (!req.buttBevelAngleDeg.isFinite() || req.buttBevelAngleDeg <= 10.0 || req.buttBevelAngleDeg >= 120.0) {
                errors.add("Kaynak ağzı toplam açısı (α) 10° ile 120° arasında olmalıdır.")
            }
        }

        if (req.basePlateWidthMm != null && (!req.basePlateWidthMm.isFinite() || req.basePlateWidthMm <= 0.0)) {
            errors.add("Ana parça genişliği (W) girilmişse sıfırdan büyük olmalıdır.")
        }
        if (req.passCount <= 0) errors.add("Paso sayısı en az 1 olmalıdır.")
        if (!req.travelSpeedMmMin.isFinite() || req.travelSpeedMmMin <= 0.0) {
            errors.add("Kaynak ilerleme hızı sıfırdan büyük olmalıdır.")
        }
        if (!effectiveDensityGcm3.isFinite() || effectiveDensityGcm3 <= 0.0) {
            errors.add("Dolgu ve ana malzeme yoğunluğu (ρ) sıfırdan büyük olmalıdır.")
        }
        val efficiency = req.customDepositionEfficiency ?: req.process.typicalDepositionEfficiency
        if (!efficiency.isFinite() || efficiency <= 0.1 || efficiency > 1.0) {
            errors.add("Döşeme / ergime verimi (η) 0.10 ile 1.00 arasında olmalıdır.")
        }
        if (req.process.requiresShieldingGas && (!req.shieldingGasFlowLMin.isFinite() || req.shieldingGasFlowLMin < 0.0)) {
            errors.add("Koruyucu gaz debisi negatif olamaz.")
        }

        val standards = listOf("ISO_5817", "ISO_3834", "EN_1993_1_8")
        if (errors.isNotEmpty()) {
            return mfgErrorResult(
                moduleKey = "mfg_welding_strength",
                titleTr = "Kaynak Mühendisliği (${req.process.code})",
                errors = errors,
                standardIds = standards
            )
        }

        // 1. Etkin dikiş uzunluğu
        val singleLineWeldLengthMm = if (req.isIntermittentWeld) {
            req.intermittentStitchCount * req.intermittentStitchLengthMm
        } else {
            req.continuousLengthMm
        }
        val totalWeldLengthMm = if (req.jointType == WeldJointType.FILLET) {
            singleLineWeldLengthMm * req.filletSideCount
        } else {
            singleLineWeldLengthMm
        }
        val totalWeldMeters = totalWeldLengthMm / 1000.0

        // 2. Kesit alanı Aw [mm²]
        val throatAMm: Double?
        val legZMm: Double?
        val areaMm2PerSeam: Double
        if (req.jointType == WeldJointType.FILLET) {
            if (req.filletInputIsThroatA) {
                throatAMm = req.filletSizeMm
                legZMm = req.filletSizeMm * sqrt(2.0)
            } else {
                legZMm = req.filletSizeMm
                throatAMm = req.filletSizeMm / sqrt(2.0)
            }
            // Geometrik üçgen + %10 konveks dışbükey dolgu pekiştirmesi
            areaMm2PerSeam = 0.5 * legZMm * legZMm * 1.10
        } else {
            throatAMm = req.plateThicknessMm
            legZMm = null
            val halfBevelRad = Math.toRadians(req.buttBevelAngleDeg / 2.0)
            areaMm2PerSeam = if (req.jointType == WeldJointType.BUTT_SINGLE_V) {
                val grooveWidthTop = req.buttRootGapMm + 2.0 * req.plateThicknessMm * tan(halfBevelRad)
                val capArea = (2.0 / 3.0) * (grooveWidthTop + 2.0) * 1.8 // ~1.8 mm kep yüksekliği varsayımı
                (req.buttRootGapMm * req.plateThicknessMm) + (req.plateThicknessMm * req.plateThicknessMm * tan(halfBevelRad)) + capArea
            } else {
                val halfT = req.plateThicknessMm / 2.0
                val grooveWidthTop = req.buttRootGapMm + 2.0 * halfT * tan(halfBevelRad)
                val capArea = (2.0 / 3.0) * (grooveWidthTop + 2.0) * 1.5
                (req.buttRootGapMm * req.plateThicknessMm) + 2.0 * (halfT * halfT * tan(halfBevelRad)) + 2.0 * capArea
            }
        }

        // 3. Hacim, birim ağırlık ve dolgu tüketimi
        val weldVolumeCm3 = (areaMm2PerSeam * totalWeldLengthMm) / 1000.0
        val depositedMetalKg = (weldVolumeCm3 * effectiveDensityGcm3) / 1000.0
        val consumableRequiredKg = depositedMetalKg / efficiency

        // Birim boy başına kaynak ağırlığı (1 mm² × 1 m = 1 cm³)
        val weldUnitWeightKgPerM = (areaMm2PerSeam * effectiveDensityGcm3) / 1000.0
        val consumableUnitWeightKgPerM = weldUnitWeightKgPerM / efficiency
        val plateUnitWeightKgPerM2 = if (req.plateThicknessMm > 0.0) req.plateThicknessMm * effectiveDensityGcm3 else null
        val basePlateLinearKgPerM = if (req.plateThicknessMm > 0.0 && req.basePlateWidthMm != null) {
            (req.plateThicknessMm * req.basePlateWidthMm * effectiveDensityGcm3) / 1000.0
        } else null
        val basePlateTotalKg = basePlateLinearKgPerM?.let { it * (singleLineWeldLengthMm / 1000.0) }

        // 4. Süre & Koruyucu Gaz
        val totalTorchTravelMm = totalWeldLengthMm * req.passCount
        val arcTimeMin = totalTorchTravelMm / req.travelSpeedMmMin
        val totalOperationTimeMin = arcTimeMin / req.process.typicalArcOnDutyRatio
        val totalOperationHours = totalOperationTimeMin / 60.0

        val effectiveGasFlowLMin = if (req.process.requiresShieldingGas) req.shieldingGasFlowLMin else 0.0
        val shieldingGasLiters = effectiveGasFlowLMin * arcTimeMin
        val shieldingGasM3 = shieldingGasLiters / 1000.0

        // 5. Maliyet Tahmini
        val fillerCost = consumableRequiredKg * req.fillerCostPerKg.coerceAtLeast(0.0)
        val gasCost = shieldingGasM3 * req.gasCostPerM3.coerceAtLeast(0.0)
        val laborCost = totalOperationHours * req.laborHourlyCost.coerceAtLeast(0.0)
        val totalCost = fillerCost + gasCost + laborCost

        // 6. Yapısal Güvenlik Kapısı (EN 1993-1-8)
        val warnings = mutableListOf<String>()
        var safetyGateNotice: String? = null
        var structuralResultText: String? = null
        var structuralUtilizationPct: Double? = null

        val hasAllStructuralInputs = req.includeStructuralCheck &&
            req.jointType == WeldJointType.FILLET &&
            req.steelPreset != WeldSteelPreset.NONE_OMITTED &&
            req.designForceKn != null && req.designForceKn.isFinite() && req.designForceKn > 0.0 &&
            req.gammaM2 != null && req.gammaM2.isFinite() && req.gammaM2 > 0.0

        if (!req.includeStructuralCheck) {
            safetyGateNotice = "Yapısal dayanım kontrolü seçilmedi. Bu çıktı YALNIZCA geometrik metraj, birim ağırlık, dolgu/gaz tüketimi ve maliyet tahmini sunar; taşıma kapasitesi onayı yerine geçmez."
        } else if (req.jointType != WeldJointType.FILLET) {
            safetyGateNotice = "Alın kaynaklarında yapısal dayanım; tam nüfuziyet (full penetration) WPS kalifikasyonu ve ISO 5817 / EN 1993-1-8 tahribatsız muayene (RT/UT) şartına bağlıdır. Otomatik GEÇER yapısal onay üretilmedi."
        } else if (!hasAllStructuralInputs) {
            safetyGateNotice = "Yetersiz yapısal veri: Malzeme sınıfı (fu, βw), tasarım yükü (F_Ed) ve kısmi güvenlik katsayısı (γM2) eksiksiz girilmeden kaynak güvenliği kesin olarak onaylanamaz."
        } else {
            val fvwDMpa = (req.steelPreset.fuMpa / sqrt(3.0)) / (req.steelPreset.betaW * req.gammaM2!!)
            val throatVal = throatAMm!!
            val capacityKn = (fvwDMpa * throatVal * totalWeldLengthMm) / 1000.0
            val utilization = (req.designForceKn!! / capacityKn) * 100.0
            structuralUtilizationPct = utilization
            structuralResultText = if (utilization <= 100.0) {
                "EN 1993-1-8 Basit Kesme Kontrolü: Yeterli Görünüyor (%${fmtMfg(utilization, 1)}) — WPS/NDT Doğrulaması Gereklidir"
            } else {
                "EN 1993-1-8 Basit Kesme Kontrolü: YETERSİZ! (%${fmtMfg(utilization, 1)} > %100)"
            }
            if (utilization > 100.0) {
                safetyGateNotice = "UYARI: Tasarım yükü (${fmtMfg(req.designForceKn)} kN), basit kesme kapasitesini (${fmtMfg(capacityKn)} kN) aşıyor! Boğaz kalınlığını (a) veya dikiş boyunu artırın."
            } else {
                warnings.add("EN 1993-1-8 basitleştirilmiş yöntemi salt kesme/eksenel tasarım içindir; eksantrik moment/burulma ve yorulma yükleri ayrıca tahkik edilmelidir (ISO 5817 Kalite Seviyesi B/C & ISO 3834).")
            }
        }

        warnings.add("Köşe kaynak alanı %10 konveks dışbükey dolgu varsayımı, yoğunluk ρ = ${fmtMfg(effectiveDensityGcm3, 2)} g/cm³, proses döşeme verimi η = %${fmtMfg(efficiency * 100.0, 0)} ve Arc-On oranı = %${fmtMfg(req.process.typicalArcOnDutyRatio * 100.0, 0)} varsayımlarına dayanır.")
        if (req.jointType == WeldJointType.FILLET && throatAMm != null && throatAMm < 3.0) {
            warnings.add("EN 1993-1-8 uyarınca yapısal çelik birleşimlerde köşe kaynak boğaz kalınlığı genellikle a ≥ 3.0 mm önerilir.")
        }

        val formulas = buildList {
            add(EngineeringFormulaInfo("Köşe Kaynak Boğazı & Kesit", "a = z / √2  |  Aw ≈ 0.5 · z² · 1.10 [mm²]", "EN 1993-1-8 / Kaynak Geometrisi"))
            add(EngineeringFormulaInfo("Kaynak Birim Ağırlık & Dolgu", "q_kaynak = (Aw · ρ) / 1000 [kg/m]  |  m_tüketim = (Aw · Lw · ρ / 10⁶) / η", "ISO 3834 / Proses Verimi"))
            if (plateUnitWeightKgPerM2 != null) {
                add(EngineeringFormulaInfo("Malzeme / Sac Birim Ağırlığı", "w_sac = t · ρ [kg/m²]  |  q_lama = (t · W · ρ) / 1000 [kg/m]", "Malzeme Kütle Hesabı"))
            }
            add(EngineeringFormulaInfo("Ark Süresi & Gaz Tüketimi", "t_ark = (Lw · N_paso) / v_kaynak  |  V_gaz = Q_gaz · t_ark", "Kaynak Maliyet Analizi"))
            if (structuralUtilizationPct != null) {
                add(EngineeringFormulaInfo("EN 1993-1-8 Köşe Kaynak Dayanımı", "fvw,d = (fu / √3) / (βw · γM2)  |  Fw,Rd = fvw,d · a · Lw", "EN 1993-1-8 Bölüm 4.5.3.3"))
            }
        }

        val steps = buildList {
            add("1) Etkin kaynak dikiş metrajı Lw = ${fmtMfg(totalWeldLengthMm, 0)} mm (${fmtMfg(totalWeldMeters, 2)} m) | ρ = ${fmtMfg(effectiveDensityGcm3, 2)} g/cm³")
            if (legZMm != null && throatAMm != null) {
                add("2) Köşe bacak z = ${fmtMfg(legZMm, 2)} mm ↔ Boğaz a = ${fmtMfg(throatAMm, 2)} mm | Aw ≈ ${fmtMfg(areaMm2PerSeam, 2)} mm²")
            } else {
                add("2) Alın ağzı kesit alanı Aw ≈ ${fmtMfg(areaMm2PerSeam, 2)} mm²")
            }
            add("3) Birim ağırlık: Dikiş = ${fmtMfg(weldUnitWeightKgPerM, 3)} kg/m (${fmtMfg(weldUnitWeightKgPerM * 1000.0, 1)} g/m) | Tel/Elektrot = ${fmtMfg(consumableUnitWeightKgPerM, 3)} kg/m")
            add("4) Toplam kaynak metali = ${fmtMfg(depositedMetalKg, 3)} kg → Gereken tel/elektrot (η=${fmtMfg(efficiency, 2)}) = ${fmtMfg(consumableRequiredKg, 3)} kg")
            if (basePlateLinearKgPerM != null && basePlateTotalKg != null) {
                add("5) Ana parça birim ağırlığı = ${fmtMfg(basePlateLinearKgPerM, 2)} kg/m (${fmtMfg(plateUnitWeightKgPerM2 ?: 0.0, 2)} kg/m²) → Toplam ana parça = ${fmtMfg(basePlateTotalKg, 2)} kg")
            }
            add("6) Ark süresi = ${fmtMfg(arcTimeMin, 2)} dak | Toplam operasyon = ${fmtMfg(totalOperationTimeMin, 1)} dak | Gaz = ${fmtMfg(shieldingGasLiters, 1)} L | Maliyet = ${fmtMfg(totalCost, 2)} ₺")
            if (structuralResultText != null) {
                add("7) $structuralResultText")
            }
        }

        val results = buildList {
            add(mfgParam("lw_m", "Toplam Kaynak Metrajı (Lw)", fmtMfg(totalWeldMeters, 2), "m (${fmtMfg(totalWeldLengthMm, 0)} mm)", totalWeldMeters))
            legZMm?.let { add(mfgParam("leg_z", "Köşe Kaynak Bacağı (z)", fmtMfg(it, 2), "mm", it)) }
            throatAMm?.let { add(mfgParam("throat_a", "Boğaz Kalınlığı (a)", fmtMfg(it, 2), "mm", it)) }
            add(mfgParam("area_aw", "Kaynak Kesit Alanı (Aw)", fmtMfg(areaMm2PerSeam, 2), "mm²", areaMm2PerSeam))
            add(mfgParam("weld_unit_kg_m", "Kaynak Metali Birim Ağırlığı", fmtMfg(weldUnitWeightKgPerM, 3), "kg/m (${fmtMfg(weldUnitWeightKgPerM * 1000.0, 1)} g/m)", weldUnitWeightKgPerM))
            add(mfgParam("cons_unit_kg_m", "Tel/Elektrot Tüketim Birim Ağırlığı", fmtMfg(consumableUnitWeightKgPerM, 3), "kg/m", consumableUnitWeightKgPerM))
            add(mfgParam("cons_kg", "Toplam Dolgu / Tel / Elektrot", fmtMfg(consumableRequiredKg, 3), "kg (net metal: ${fmtMfg(depositedMetalKg, 3)} kg)", consumableRequiredKg))
            plateUnitWeightKgPerM2?.let {
                add(mfgParam("plate_unit_kg_m2", "Ana Malzeme Sac Birim Ağırlığı (t=${fmtMfg(req.plateThicknessMm, 1)} mm)", fmtMfg(it, 2), "kg/m²", it))
            }
            if (basePlateLinearKgPerM != null && basePlateTotalKg != null) {
                add(mfgParam("plate_linear_kg_m", "Ana Parça Doğrusal Birim Ağırlığı", fmtMfg(basePlateLinearKgPerM, 2), "kg/m (Toplam: ${fmtMfg(basePlateTotalKg, 2)} kg)", basePlateLinearKgPerM))
            }
            add(mfgParam("gas_l", "Koruyucu Gaz Tüketimi", if (req.process.requiresShieldingGas) "${fmtMfg(shieldingGasLiters, 1)} L" else "Gerekmez (0 L)", if (req.process.requiresShieldingGas) "(${fmtMfg(shieldingGasM3, 3)} m³)" else "", shieldingGasLiters))
            add(mfgParam("arc_min", "Ark Süresi / Toplam İşçilik", "${fmtMfg(arcTimeMin, 2)} dak ark", "/ ${fmtMfg(totalOperationTimeMin, 1)} dak toplam", totalOperationTimeMin))
            add(mfgParam("total_cost", "Tahmini Toplam Kaynak Maliyeti", fmtMfg(totalCost, 2), "₺", totalCost))
            structuralResultText?.let { add(mfgParam("struct_check", "Yapısal Ön Kontrol (EN 1993-1-8)", it, "", structuralUtilizationPct)) }
        }

        val matLabel = req.materialPreset?.labelTr ?: "Özel / Varsayılan (${fmtMfg(effectiveDensityGcm3, 2)} g/cm³)"
        val inputs = buildList {
            add(mfgParam("process_joint", "Kaynak Yöntemi / Birleşim", req.process.labelTr, req.jointType.labelTr))
            add(mfgParam("material_rho", "Dolgu / Ana Malzeme & Yoğunluk", matLabel, "ρ = ${fmtMfg(effectiveDensityGcm3, 2)} g/cm³", effectiveDensityGcm3))
            add(mfgParam("seam_layout", "Dikiş Düzeni", if (req.isIntermittentWeld) "Aralıklı (${req.intermittentStitchCount} × ${fmtMfg(req.intermittentStitchLengthMm, 0)} mm)" else "Sürekli (${fmtMfg(req.continuousLengthMm, 0)} mm)", if (req.jointType == WeldJointType.FILLET) "${req.filletSideCount} taraf" else "", totalWeldLengthMm))
            add(mfgParam("speed_pass", "İlerleme Hızı / Paso", "${fmtMfg(req.travelSpeedMmMin, 0)} mm/dak", "${req.passCount} paso", req.travelSpeedMmMin))
            if (req.includeStructuralCheck) {
                add(mfgParam("struct_input", "Yapısal Kontrol Girdisi", req.steelPreset.labelTr, "F_Ed=${req.designForceKn?.let { fmtMfg(it, 1) } ?: "Yok"} kN, γM2=${req.gammaM2 ?: "Yok"}", req.designForceKn))
            }
        }

        return ManufacturingCalculationResult(
            moduleKey = "mfg_welding_strength",
            titleTr = "Kaynak Mühendisliği (${req.process.code})",
            isValid = true,
            primaryLabel = "Tel / Elektrot İhtiyacı • Birim Ağırlık • Maliyet",
            primaryValue = "${fmtMfg(consumableRequiredKg, 3)} kg (${fmtMfg(weldUnitWeightKgPerM, 3)} kg/m)",
            primaryUnit = "• ${fmtMfg(totalCost, 2)} ₺",
            inputs = inputs,
            results = results,
            formulas = formulas,
            steps = steps,
            standardReferences = standards,
            assumptionsAndWarnings = warnings,
            safetyGateBlockedNoticeTr = safetyGateNotice,
            technicalExplanationTr = "Kaynak kesit geometrisi, malzeme yoğunluğuna göre dikiş ve ana parça birim ağırlıkları (kg/m, kg/m²), ergime verimine bağlı dolgu/gaz tüketimi, ark süresi ve (eksiksiz girdi varsa) EN 1993-1-8 köşe kaynak ön kontrolü hesaplanmıştır."
        )
    }
}
