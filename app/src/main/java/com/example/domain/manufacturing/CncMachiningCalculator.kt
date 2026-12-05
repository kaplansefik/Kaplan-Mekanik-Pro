package com.example.domain.manufacturing

import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringParameterValue
import kotlin.math.PI

enum class MachiningSolveTarget(val labelTr: String) {
    SOLVE_RPM_AND_FEED_FROM_VC("Vc → Devir (RPM) & İlerleme Hesapla"),
    SOLVE_VC_AND_FZ_FROM_RPM("RPM & Vf → Kesme Hızı (Vc) & fz Hesapla")
}

/**
 * 1. CNC ve Talaşlı İmalat Hesaplama Motoru
 * Kapsam: Torna & Freze kesme hızı (Vc), devir (n), ilerleme hızı (Vf), diş başına ilerleme (fz),
 * talaş derinliği (ap), talaş genişliği (ae), talaş kaldırma oranı (MRR / Q), takım yolu mesafesi (L),
 * işleme süresi (tm), özgül kesme gücü (Pc) ve Metrik ↔ İnç/SFM birim dönüşümü.
 */
object CncMachiningCalculator {

    private const val MM_PER_INCH = 25.4
    private const val M_PER_FT = 0.3048

    data class MachiningRequest(
        val operationMode: MachiningOperationMode = MachiningOperationMode.MILLING,
        val solveTarget: MachiningSolveTarget = MachiningSolveTarget.SOLVE_RPM_AND_FEED_FROM_VC,
        val unitSystem: MachiningUnitSystem = MachiningUnitSystem.METRIC,
        val diameterInput: Double = 50.0,
        val cuttingSpeedInput: Double = 180.0,
        val rpmInput: Double = 1146.0,
        val fluteCount: Int = 4,
        val feedPerToothOrRevInput: Double = 0.08,
        val tableFeedRateInput: Double = 366.7,
        val depthOfCutApInput: Double = 2.0,
        val widthOfCutAeInput: Double = 20.0,
        val cutLengthInput: Double = 150.0,
        val approachLengthInput: Double = 5.0,
        val overrunLengthInput: Double = 5.0,
        val numberOfPasses: Int = 2,
        val specificCuttingForceKcMpa: Double? = 2100.0,
        val spindleEfficiencyEta: Double = 0.85
    )

    fun calculate(req: MachiningRequest): ManufacturingCalculationResult {
        val errors = mutableListOf<String>()
        if (!req.diameterInput.isFinite() || req.diameterInput <= 0.0) {
            errors.add("Çap (D) sıfırdan büyük olmalıdır.")
        }
        if (req.solveTarget == MachiningSolveTarget.SOLVE_RPM_AND_FEED_FROM_VC) {
            if (!req.cuttingSpeedInput.isFinite() || req.cuttingSpeedInput <= 0.0) {
                errors.add("Kesme hızı (Vc) sıfırdan büyük olmalıdır.")
            }
            if (!req.feedPerToothOrRevInput.isFinite() || req.feedPerToothOrRevInput <= 0.0) {
                val label = if (req.operationMode == MachiningOperationMode.MILLING) "Diş başına ilerleme (fz)" else "Devir başına ilerleme (fn)"
                errors.add("$label sıfırdan büyük olmalıdır.")
            }
        } else {
            if (!req.rpmInput.isFinite() || req.rpmInput <= 0.0) {
                errors.add("İş mili devri (n / RPM) sıfırdan büyük olmalıdır.")
            }
            if (!req.tableFeedRateInput.isFinite() || req.tableFeedRateInput <= 0.0) {
                errors.add("İlerleme hızı (Vf) sıfırdan büyük olmalıdır.")
            }
        }
        if (req.operationMode == MachiningOperationMode.MILLING && req.fluteCount <= 0) {
            errors.add("Freze kesici ağız / diş sayısı (z) en az 1 olmalıdır.")
        }
        if (!req.depthOfCutApInput.isFinite() || req.depthOfCutApInput <= 0.0) {
            errors.add("Talaş derinliği (ap) sıfırdan büyük olmalıdır.")
        }
        if (req.operationMode == MachiningOperationMode.MILLING &&
            (!req.widthOfCutAeInput.isFinite() || req.widthOfCutAeInput <= 0.0)
        ) {
            errors.add("Talaş genişliği / yanal stepover (ae) sıfırdan büyük olmalıdır.")
        }
        if (!req.cutLengthInput.isFinite() || req.cutLengthInput <= 0.0) {
            errors.add("İşleme kesme mesafesi sıfırdan büyük olmalıdır.")
        }
        if (!req.approachLengthInput.isFinite() || req.approachLengthInput < 0.0) {
            errors.add("Yaklaşma mesafesi negatif olamaz.")
        }
        if (!req.overrunLengthInput.isFinite() || req.overrunLengthInput < 0.0) {
            errors.add("Çıkış / aşma mesafesi negatif olamaz.")
        }
        if (req.numberOfPasses <= 0) {
            errors.add("Paso sayısı en az 1 olmalıdır.")
        }
        if (req.specificCuttingForceKcMpa != null &&
            (!req.specificCuttingForceKcMpa.isFinite() || req.specificCuttingForceKcMpa <= 0.0)
        ) {
            errors.add("Özgül kesme kuvveti (kc) sıfırdan büyük olmalıdır.")
        }
        if (!req.spindleEfficiencyEta.isFinite() || req.spindleEfficiencyEta <= 0.0 || req.spindleEfficiencyEta > 1.0) {
            errors.add("Tezgah iş mili verimi (η) 0 ile 1 arasında olmalıdır.")
        }

        val standards = listOf("DIN_6580", "ISO_286_1")
        if (errors.isNotEmpty()) {
            return mfgErrorResult(
                moduleKey = "mfg_machining_cutting",
                titleTr = "CNC ve Talaşlı İmalat (${req.operationMode.labelTr})",
                errors = errors,
                standardIds = standards
            )
        }

        val isImperial = req.unitSystem == MachiningUnitSystem.IMPERIAL
        val dMm = if (isImperial) req.diameterInput * MM_PER_INCH else req.diameterInput
        val apMm = if (isImperial) req.depthOfCutApInput * MM_PER_INCH else req.depthOfCutApInput
        val aeMm = if (req.operationMode == MachiningOperationMode.MILLING) {
            if (isImperial) req.widthOfCutAeInput * MM_PER_INCH else req.widthOfCutAeInput
        } else {
            0.0
        }
        val cutLengthMm = if (isImperial) req.cutLengthInput * MM_PER_INCH else req.cutLengthInput
        val approachMm = if (isImperial) req.approachLengthInput * MM_PER_INCH else req.approachLengthInput
        val overrunMm = if (isImperial) req.overrunLengthInput * MM_PER_INCH else req.overrunLengthInput
        val effectiveZ = if (req.operationMode == MachiningOperationMode.MILLING) req.fluteCount else 1

        val vcMMin: Double
        val rpm: Double
        val fzOrFnMm: Double
        val vfMmMin: Double

        if (req.solveTarget == MachiningSolveTarget.SOLVE_RPM_AND_FEED_FROM_VC) {
            vcMMin = if (isImperial) req.cuttingSpeedInput * M_PER_FT else req.cuttingSpeedInput
            rpm = (1000.0 * vcMMin) / (PI * dMm)
            fzOrFnMm = if (isImperial) req.feedPerToothOrRevInput * MM_PER_INCH else req.feedPerToothOrRevInput
            vfMmMin = rpm * effectiveZ * fzOrFnMm
        } else {
            rpm = req.rpmInput
            vcMMin = (PI * dMm * rpm) / 1000.0
            vfMmMin = if (isImperial) req.tableFeedRateInput * MM_PER_INCH else req.tableFeedRateInput
            fzOrFnMm = vfMmMin / (rpm * effectiveZ)
        }

        val fnMmRev = if (req.operationMode == MachiningOperationMode.MILLING) fzOrFnMm * effectiveZ else fzOrFnMm

        // Talaş kaldırma oranı MRR (cm³/dak):
        // Freze: Q = (ap * ae * Vf) / 1000 [mm³/dak -> cm³/dak]
        // Torna: Q = Vc [m/dak] * fn [mm/dev] * ap [mm]  (1 m/dak = 1000 mm/dak -> /1000 ile tam cm³/dak)
        val mrrCm3Min = if (req.operationMode == MachiningOperationMode.MILLING) {
            (apMm * aeMm * vfMmMin) / 1000.0
        } else {
            vcMMin * fnMmRev * apMm
        }

        // Birim dönüşüm karşılıkları
        val vcSfm = vcMMin / M_PER_FT
        val vfIpm = vfMmMin / MM_PER_INCH
        val mrrIn3Min = mrrCm3Min / 16.387064
        val fzOrFnIn = fzOrFnMm / MM_PER_INCH

        // Takım yolu mesafesi ve işleme süresi
        val singlePassMm = cutLengthMm + approachMm + overrunMm
        val totalPathMm = singlePassMm * req.numberOfPasses
        val netCutLengthTotalMm = cutLengthMm * req.numberOfPasses
        val netCutTimeMin = netCutLengthTotalMm / vfMmMin
        val removedChipVolumeCm3 = mrrCm3Min * netCutTimeMin
        val removedChipVolumeIn3 = removedChipVolumeCm3 / 16.387064
        val machiningTimeMin = totalPathMm / vfMmMin
        val machiningTimeSec = machiningTimeMin * 60.0

        // Kesme gücü Pc = (Q [cm³/dak] * kc [MPa]) / (60_000 * η)  [kW]
        val netCuttingPowerKw = req.specificCuttingForceKcMpa?.let { kc ->
            (mrrCm3Min * kc) / 60_000.0
        }
        val spindleMotorPowerKw = netCuttingPowerKw?.let { it / req.spindleEfficiencyEta }
        val torqueNm = spindleMotorPowerKw?.let { pKw ->
            (9549.2966 * pKw) / rpm
        }

        val warnings = mutableListOf<String>()
        if (req.operationMode == MachiningOperationMode.MILLING && aeMm > dMm) {
            warnings.add("Talaş genişliği (ae = ${fmtMfg(aeMm)} mm), takım çapından (D = ${fmtMfg(dMm)} mm) büyük olamaz; pratik kavrama en fazla 1.0·D ile sınırlandırılmalıdır.")
        }
        if (req.operationMode == MachiningOperationMode.TURNING && dMm < 2.0 * apMm) {
            warnings.add("Talaş derinliği (ap) iş parçası yarıçapına çok yakın veya büyük; parça esnemesi ve bağlama rijitliği kontrol edilmelidir.")
        }
        if (rpm > 24000.0) {
            warnings.add("Hesaplanan devir (${fmtMfg(rpm, 0)} rpm) standart CNC iş mili devir sınırını aşabilir; tezgah maksimum RPM ve takım balans sınıfını doğrulayın.")
        }
        if (req.specificCuttingForceKcMpa == null) {
            warnings.add("Özgül kesme kuvveti (kc) girilmediği için net kesme gücü hesabı üretilmedi.")
        } else {
            warnings.add("Güç tahmini kc = ${fmtMfg(req.specificCuttingForceKcMpa, 0)} MPa ve iş mili verimi η = ${fmtMfg(req.spindleEfficiencyEta, 2)} varsayımına dayanır; gerçek talaş kaldırma gücü talaş açısı ve uç aşınmasına bağlı değişir.")
        }

        val formulas = buildList {
            add(EngineeringFormulaInfo("Kesme Hızı / Devir", "Vc = (π · D · n) / 1000  |  n = (1000 · Vc) / (π · D)", "DIN 6580 / ISO 3002"))
            if (req.operationMode == MachiningOperationMode.MILLING) {
                add(EngineeringFormulaInfo("Freze İlerleme Hızı", "Vf = n · z · fz  |  fz = Vf / (n · z)", "DIN 6580"))
                add(EngineeringFormulaInfo("Talaş Kaldırma Oranı & Hacmi", "Q = (ap · ae · Vf) / 1000 [cm³/dak]  |  V_talaş = Q · (L_kesme · N_paso / Vf)", "ISO 3002"))
            } else {
                add(EngineeringFormulaInfo("Torna İlerleme Hızı", "Vf = n · fn [mm/dak]", "DIN 6580"))
                add(EngineeringFormulaInfo("Talaş Kaldırma Oranı & Hacmi", "Q = Vc · fn · ap [cm³/dak]  |  V_talaş = Q · (L_kesme · N_paso / Vf)", "ISO 3002"))
            }
            add(EngineeringFormulaInfo("Takım Yolu & İşleme Süresi", "L = N_paso · (L_kesme + L_yaklaşma + L_çıkış)  |  tm = L / Vf", "CNC Çevrim Temeli"))
            if (netCuttingPowerKw != null) {
                add(EngineeringFormulaInfo("Kesme & İş Mili Gücü", "Pc = (Q · kc) / 60000 [kW]  |  Pm = Pc / η", "Kienzle Yaklaşımı"))
            }
        }

        val steps = buildList {
            add("1) Çap D = ${fmtMfg(dMm)} mm (${fmtMfg(dMm / MM_PER_INCH, 3)} in)")
            add("2) Vc = ${fmtMfg(vcMMin)} m/dak (${fmtMfg(vcSfm)} ft/dak SFM) ↔ n = ${fmtMfg(rpm, 0)} rpm")
            if (req.operationMode == MachiningOperationMode.MILLING) {
                add("3) fz = ${fmtMfg(fzOrFnMm, 4)} mm/diş → Vf = ${fmtMfg(rpm, 0)} × $effectiveZ × ${fmtMfg(fzOrFnMm, 4)} = ${fmtMfg(vfMmMin)} mm/dak (${fmtMfg(vfIpm)} in/dak)")
                add("4) MRR (Q) = (${fmtMfg(apMm)} × ${fmtMfg(aeMm)} × ${fmtMfg(vfMmMin)}) / 1000 = ${fmtMfg(mrrCm3Min)} cm³/dak (${fmtMfg(mrrIn3Min, 3)} in³/dak) | V_talaş = ${fmtMfg(removedChipVolumeCm3, 2)} cm³")
            } else {
                add("3) fn = ${fmtMfg(fnMmRev, 4)} mm/dev → Vf = ${fmtMfg(rpm, 0)} × ${fmtMfg(fnMmRev, 4)} = ${fmtMfg(vfMmMin)} mm/dak (${fmtMfg(vfIpm)} in/dak)")
                add("4) MRR (Q) = ${fmtMfg(vcMMin)} × ${fmtMfg(fnMmRev, 4)} × ${fmtMfg(apMm)} = ${fmtMfg(mrrCm3Min)} cm³/dak (${fmtMfg(mrrIn3Min, 3)} in³/dak) | V_talaş = ${fmtMfg(removedChipVolumeCm3, 2)} cm³")
            }
            add("5) Takım yolu L = ${req.numberOfPasses} × (${fmtMfg(cutLengthMm)} + ${fmtMfg(approachMm)} + ${fmtMfg(overrunMm)}) = ${fmtMfg(totalPathMm)} mm → tm = ${fmtMfg(machiningTimeMin, 3)} dak (${fmtMfg(machiningTimeSec, 1)} s)")
            if (netCuttingPowerKw != null && spindleMotorPowerKw != null && torqueNm != null) {
                add("6) Net Kesme Gücü Pc = ${fmtMfg(netCuttingPowerKw)} kW | İş Mili Pm = ${fmtMfg(spindleMotorPowerKw)} kW | Tork ≈ ${fmtMfg(torqueNm)} N·m")
            }
        }

        val inputs = buildList {
            add(mfgParam("op", "Operasyon", req.operationMode.labelTr))
            add(mfgParam("unit_sys", "Birim Sistemi", req.unitSystem.labelTr))
            add(mfgParam("d", if (req.operationMode == MachiningOperationMode.MILLING) "Takım Çapı (D)" else "İş Parçası Çapı (D)", fmtMfg(req.diameterInput, 3), req.unitSystem.lengthUnit, req.diameterInput))
            if (req.solveTarget == MachiningSolveTarget.SOLVE_RPM_AND_FEED_FROM_VC) {
                add(mfgParam("in_vc", "Kesme Hızı (Vc)", fmtMfg(req.cuttingSpeedInput), req.unitSystem.speedUnit, req.cuttingSpeedInput))
                add(mfgParam("in_f", if (req.operationMode == MachiningOperationMode.MILLING) "Diş Başına İlerleme (fz)" else "Devir Başına İlerleme (fn)", fmtMfg(req.feedPerToothOrRevInput, 4), req.unitSystem.feedPerRevUnit, req.feedPerToothOrRevInput))
            } else {
                add(mfgParam("in_rpm", "İş Mili Devri (n)", fmtMfg(req.rpmInput, 0), "rpm", req.rpmInput))
                add(mfgParam("in_vf", "İlerleme Hızı (Vf)", fmtMfg(req.tableFeedRateInput), req.unitSystem.feedRateUnit, req.tableFeedRateInput))
            }
            if (req.operationMode == MachiningOperationMode.MILLING) {
                add(mfgParam("z", "Kesici Diş Sayısı (z)", "$effectiveZ", "ağız", effectiveZ.toDouble()))
                add(mfgParam("ae", "Talaş Genişliği (ae)", fmtMfg(req.widthOfCutAeInput, 3), req.unitSystem.lengthUnit, req.widthOfCutAeInput))
            }
            add(mfgParam("ap", "Talaş Derinliği (ap)", fmtMfg(req.depthOfCutApInput, 3), req.unitSystem.lengthUnit, req.depthOfCutApInput))
            add(mfgParam("path_in", "Kesme Boyu + Yaklaşma + Çıkış", "${fmtMfg(req.cutLengthInput)} + ${fmtMfg(req.approachLengthInput)} + ${fmtMfg(req.overrunLengthInput)}", req.unitSystem.lengthUnit, req.cutLengthInput))
            add(mfgParam("passes", "Paso Sayısı", "${req.numberOfPasses}", "paso", req.numberOfPasses.toDouble()))
        }

        val results = buildList {
            add(mfgParam("rpm", "İş Mili Devri (n)", fmtMfg(rpm, 0), "rpm", rpm))
            add(mfgParam("vc", "Kesme Hızı (Vc)", "${fmtMfg(vcMMin)} m/dak", "(${fmtMfg(vcSfm)} SFM)", vcMMin))
            add(mfgParam("vf", "İlerleme Hızı (Vf)", "${fmtMfg(vfMmMin)} mm/dak", "(${fmtMfg(vfIpm)} IPM)", vfMmMin))
            if (req.operationMode == MachiningOperationMode.MILLING) {
                add(mfgParam("fz", "Diş Başına İlerleme (fz)", fmtMfg(fzOrFnMm, 4), "mm/diş (${fmtMfg(fzOrFnIn, 5)} in/diş)", fzOrFnMm))
                add(mfgParam("fn", "Devir Başına İlerleme (fn)", fmtMfg(fnMmRev, 4), "mm/dev", fnMmRev))
            } else {
                add(mfgParam("fn", "Devir Başına İlerleme (fn)", fmtMfg(fnMmRev, 4), "mm/dev (${fmtMfg(fzOrFnIn, 5)} in/dev)", fnMmRev))
            }
            add(mfgParam("mrr", "Talaş Kaldırma Oranı (MRR)", "${fmtMfg(mrrCm3Min)} cm³/dak", "(${fmtMfg(mrrIn3Min, 3)} in³/dak)", mrrCm3Min))
            add(mfgParam("mrr_vol", "Toplam Talaş Kaldırma Miktarı", "${fmtMfg(removedChipVolumeCm3, 2)} cm³", "(${fmtMfg(removedChipVolumeIn3, 3)} in³)", removedChipVolumeCm3))
            add(mfgParam("path_total", "Toplam Takım Yolu (L)", fmtMfg(totalPathMm), "mm (${fmtMfg(totalPathMm / MM_PER_INCH, 2)} in)", totalPathMm))
            add(mfgParam("time_min", "İşleme Süresi (tm)", "${fmtMfg(machiningTimeMin, 3)} dak", "(${fmtMfg(machiningTimeSec, 1)} s)", machiningTimeMin))
            netCuttingPowerKw?.let { add(mfgParam("pc_kw", "Net Kesme Gücü (Pc)", fmtMfg(it), "kW", it)) }
            spindleMotorPowerKw?.let { add(mfgParam("pm_kw", "Gerekli İş Mili Gücü (Pm)", fmtMfg(it), "kW", it)) }
            torqueNm?.let { add(mfgParam("torque_nm", "Kesme Torku (M)", fmtMfg(it), "N·m", it)) }
        }

        val primaryLabel: String
        val primaryVal: String
        val primaryUnit: String
        if (req.solveTarget == MachiningSolveTarget.SOLVE_RPM_AND_FEED_FROM_VC) {
            primaryLabel = "İş Mili Devri (n) / İlerleme (Vf)"
            primaryVal = "${fmtMfg(rpm, 0)} rpm • ${fmtMfg(vfMmMin, 1)}"
            primaryUnit = "mm/dak"
        } else {
            primaryLabel = "Kesme Hızı (Vc) / MRR"
            primaryVal = "${fmtMfg(vcMMin, 1)} m/dak • ${fmtMfg(mrrCm3Min, 2)}"
            primaryUnit = "cm³/dak"
        }

        return ManufacturingCalculationResult(
            moduleKey = "mfg_machining_cutting",
            titleTr = "CNC ve Talaşlı İmalat (${req.operationMode.labelTr})",
            isValid = true,
            primaryLabel = primaryLabel,
            primaryValue = primaryVal,
            primaryUnit = primaryUnit,
            inputs = inputs,
            results = results,
            formulas = formulas,
            steps = steps,
            standardReferences = standards,
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "Takım/iş parçası çapına bağlı kinematik kesme hızı, paso stratejisiyle talaş debisi (MRR) ve yaklaşma/çıkış payı dahil CNC işleme çevrim süresi hesaplandı."
        )
    }
}
