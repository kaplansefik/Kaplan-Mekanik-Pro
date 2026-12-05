package com.example.domain.maintenance

import com.example.domain.platform.EngineeringFormulaInfo
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Arıza, Güvenilirlik (MTBF, MTTR, MTTF, Kullanılabilirlik, Arıza Oranı, Weibull)
 * ve OEE (Kullanılabilirlik, Performans, Kalite, Duruşlar, Vardiya Raporu) Motoru.
 */
object ReliabilityWeibullOeeCalculator {

    data class ReliabilityRequest(
        val operatingHours: Double = 2400.0,
        val failureCount: Int = 4,
        val totalRepairHours: Double = 12.0,
        val plannedProductionHours: Double = 2460.0,
        val nonRepairableUnitsCount: Int? = null,
        val nonRepairableTotalHours: Double? = null,
        val missionTimeHours: Double = 500.0,
        val weibullBeta: Double = 1.8,
        val weibullEtaHours: Double = 1200.0,
        val weibullMode: WeibullParameterMode = WeibullParameterMode.MANUAL_PARAMS,
        val failureTimesCsv: String = ""
    )

    data class WeibullFitOutput(
        val beta: Double,
        val etaHours: Double,
        val rSquared: Double,
        val sampleCount: Int
    )

    data class OeeRequest(
        val shiftLabel: String = "Vardiya 1 (Gündüz)",
        val plannedProductionMinutes: Double = 480.0,
        val scheduledPlannedDowntimeMinutes: Double = 30.0,
        val unplannedDowntimeMinutes: Double = 45.0,
        val idealCycleTimeSecPerUnit: Double = 24.0,
        val totalProducedUnits: Int = 920,
        val defectiveUnits: Int = 18
    )

    /**
     * Arıza / çalışma sürelerinden (saat) Benard medyan sıra yaklaşımı ve en küçük kareler
     * regresyonu ile Weibull 2-parametreli (β, η) tahmini.
     */
    fun estimateWeibullParametersFromFailureTimes(
        rawCsv: String
    ): Pair<WeibullFitOutput?, List<String>> {
        val tokens = rawCsv.split(",", ";", " ", "\n", "\t")
            .mapNotNull { it.trim().replace(',', '.').takeIf(String::isNotEmpty)?.toDoubleOrNull() }
        val errors = mutableListOf<String>()
        if (tokens.size < 3) {
            errors.add("Weibull parametre tahmini için virgül/boşluk ile ayrılmış en az 3 pozitif arıza süresi (saat) girilmelidir.")
            return null to errors
        }
        if (tokens.any { !it.isFinite() || it <= 0.0 }) {
            errors.add("Arıza sürelerinin tamamı 0'dan büyük sonlu sayılar olmalıdır.")
            return null to errors
        }
        val sorted = tokens.sorted()
        val k = sorted.size
        val xs = DoubleArray(k)
        val ys = DoubleArray(k)
        for (i in 0 until k) {
            val rank = (i + 1 - 0.3) / (k + 0.4)
            xs[i] = ln(sorted[i])
            ys[i] = ln(ln(1.0 / (1.0 - rank)))
        }
        val meanX = xs.average()
        val meanY = ys.average()
        var sxx = 0.0
        var syy = 0.0
        var sxy = 0.0
        for (i in 0 until k) {
            val dx = xs[i] - meanX
            val dy = ys[i] - meanY
            sxx += dx * dx
            syy += dy * dy
            sxy += dx * dy
        }
        if (sxx <= 1e-12) {
            errors.add("Girilen arıza sürelerinin tamamı aynı olduğundan Weibull eğimi (β) tahmin edilemez; en az iki farklı süre gerekir.")
            return null to errors
        }
        val beta = sxy / sxx
        if (!beta.isFinite() || beta <= 0.0) {
            errors.add("Tahmin edilen Weibull şekil parametresi (β) pozitif çıkmadı.")
            return null to errors
        }
        val intercept = meanY - beta * meanX
        val eta = exp(-intercept / beta)
        val rSquared = if (syy > 1e-12) ((sxy * sxy) / (sxx * syy)).coerceIn(0.0, 1.0) else 1.0
        if (!eta.isFinite() || eta <= 0.0) {
            errors.add("Tahmin edilen Weibull karakteristik ömür parametresi (η) geçersiz.")
            return null to errors
        }
        return WeibullFitOutput(
            beta = beta,
            etaHours = eta,
            rSquared = rSquared,
            sampleCount = k
        ) to emptyList()
    }

    fun calculateReliabilityAndWeibull(req: ReliabilityRequest): MaintenanceCalculationResult {
        val errors = mutableListOf<String>()
        if (!req.operatingHours.isFinite() || req.operatingHours <= 0.0) {
            errors.add("Toplam net çalışma süresi (T_op) 0'dan büyük olmalıdır.")
        }
        if (req.failureCount <= 0) {
            errors.add("Onarılabilir sistem MTBF/MTTR hesabı için arıza adedi (N) ≥ 1 girilmelidir (0 arıza varsa sıfır-arıza istatistiksel güven alt sınırı gerekir).")
        }
        if (!req.totalRepairHours.isFinite() || req.totalRepairHours < 0.0) {
            errors.add("Toplam onarım süresi (T_onarım) negatif olamaz.")
        }
        if (!req.plannedProductionHours.isFinite() || req.plannedProductionHours < req.operatingHours) {
            errors.add("Planlanan üretim süresi (T_plan) net çalışma süresinden küçük olamaz.")
        }
        if (!req.missionTimeHours.isFinite() || req.missionTimeHours < 0.0) {
            errors.add("Görev / analiz süresi (t) negatif olamaz.")
        }

        var fittedWeibull: WeibullFitOutput? = null
        val effectiveBeta: Double
        val effectiveEta: Double
        if (req.weibullMode == WeibullParameterMode.FIT_FROM_FAILURE_TIMES) {
            val (fitOut, fitErrors) = estimateWeibullParametersFromFailureTimes(req.failureTimesCsv)
            if (fitErrors.isNotEmpty() || fitOut == null) {
                errors.addAll(fitErrors)
                effectiveBeta = 1.0
                effectiveEta = 100.0
            } else {
                fittedWeibull = fitOut
                effectiveBeta = fitOut.beta
                effectiveEta = fitOut.etaHours
            }
        } else {
            if (!req.weibullBeta.isFinite() || req.weibullBeta <= 0.0) {
                errors.add("Weibull şekil parametresi (β) 0'dan büyük olmalıdır.")
            }
            if (!req.weibullEtaHours.isFinite() || req.weibullEtaHours <= 0.0) {
                errors.add("Weibull karakteristik ömür parametresi (η) 0'dan büyük olmalıdır.")
            }
            effectiveBeta = req.weibullBeta
            effectiveEta = req.weibullEtaHours
        }

        if (req.nonRepairableUnitsCount != null && req.nonRepairableUnitsCount <= 0) {
            errors.add("Onarılamaz birim sayısı ≥ 1 olmalıdır.")
        }
        if (req.nonRepairableTotalHours != null && (!req.nonRepairableTotalHours.isFinite() || req.nonRepairableTotalHours <= 0.0)) {
            errors.add("Onarılamaz toplam çalışma saati > 0 olmalıdır.")
        }

        if (errors.isNotEmpty()) {
            return invalidMaintenanceResult(
                moduleKey = "maint_oee_mtbf",
                titleTr = "Arıza, Güvenilirlik ve Weibull Analizi",
                categoryTr = "Bakım & Güvenilirlik",
                errors = errors,
                standards = listOf("ISO_14224", "IEC_60300_3_5")
            )
        }

        val nf = req.failureCount.toDouble()
        val mtbf = req.operatingHours / nf
        val mttr = req.totalRepairHours / nf
        val failureRatePerHour = nf / req.operatingHours
        val failureRatePerMillionHours = failureRatePerHour * 1_000_000.0

        // Arıza sıklığı ve duruş analizi
        val totalDowntimeHours = (req.plannedProductionHours - req.operatingHours).coerceAtLeast(0.0)
        val nonRepairDowntimeHours = (totalDowntimeHours - req.totalRepairHours).coerceAtLeast(0.0)
        val mdtHours = totalDowntimeHours / nf
        val failureFreqPerHour = nf / req.plannedProductionHours
        val failureFreqPer1000Hours = failureFreqPerHour * 1000.0
        val projectedAnnualFailures = failureFreqPerHour * 8760.0

        val hasExplicitUnitsMttf = req.nonRepairableUnitsCount != null && req.nonRepairableTotalHours != null
        val mttf = if (hasExplicitUnitsMttf) {
            req.nonRepairableTotalHours!! / req.nonRepairableUnitsCount!!.toDouble()
        } else {
            // Sabit arıza oranı varsayımında onarılamaz ortalama ömür: MTTF = 1 / λ
            1.0 / failureRatePerHour
        }

        val inherentAvailabilityPct = (mtbf / (mtbf + mttr)) * 100.0
        val operationalAvailabilityPct = (req.operatingHours / req.plannedProductionHours) * 100.0
        val unavailabilityPct = (100.0 - operationalAvailabilityPct).coerceAtLeast(0.0)
        val expReliabilityPct = exp(-failureRatePerHour * req.missionTimeHours) * 100.0

        // Weibull Analizi
        val ratio = req.missionTimeHours / effectiveEta
        val weibullR = exp(-ratio.pow(effectiveBeta))
        val weibullRPct = weibullR * 100.0
        val weibullFPct = (1.0 - weibullR) * 100.0
        val hazardRatePerHour = if (req.missionTimeHours == 0.0 && effectiveBeta < 1.0) {
            Double.POSITIVE_INFINITY
        } else {
            (effectiveBeta / effectiveEta) *
                (if (req.missionTimeHours == 0.0) 0.0 else ratio.pow(effectiveBeta - 1.0))
        }
        val weibullPdf = if (hazardRatePerHour.isFinite()) hazardRatePerHour * weibullR else 0.0
        val b10Life = effectiveEta * (-ln(0.90)).pow(1.0 / effectiveBeta)
        val b50Life = effectiveEta * (ln(2.0)).pow(1.0 / effectiveBeta)
        val weibullMeanLife = effectiveEta * gamma(1.0 + 1.0 / effectiveBeta)

        val bathtubPhaseTr = when {
            effectiveBeta < 0.95 -> "Erken Arıza / Bebeklik Dönemi (β < 1: arıza hızı zamanla azalıyor)"
            effectiveBeta <= 1.05 -> "Rastgele Sabit Arıza Dönemi (β ≈ 1: üstel dağılımla eşdeğer)"
            else -> "Yorulma / Aşınma Dönemi (β > 1: koruyucu periyodik değişim önerilir)"
        }

        val warnings = mutableListOf(
            "Üstel güvenilirlik R_exp(t), çalışma süresi boyunca sabit arıza oranı (λ = sabit, β = 1) varsayımına dayanır.",
            if (hasExplicitUnitsMttf) {
                "MTTF değeri girilen ${req.nonRepairableUnitsCount} adet onarılamaz birim test toplamı (${fmtMaint(req.nonRepairableTotalHours!!, 1)} h) üzerinden hesaplandı."
            } else {
                "Ayrı onarılamaz birim sayısı girilmediği için MTTF = 1 / λ = MTBF varsayımı kullanıldı."
            },
            "Weibull faz yorumu: $bathtubPhaseTr"
        )
        fittedWeibull?.let { fit ->
            warnings.add(
                "Weibull parametre tahmini (${fit.sampleCount} arıza süresi, Benard Medyan Sıra Yöntemi): β = ${fmtMaint(fit.beta, 3)}, η = ${fmtMaint(fit.etaHours, 1)} h, R² = ${fmtMaint(fit.rSquared, 3)}."
            )
        }
        if (req.totalRepairHours > totalDowntimeHours + 1e-6) {
            warnings.add(
                "Not: Toplam onarım süresi (${fmtMaint(req.totalRepairHours, 1)} h), T_plan − T_op farkından (${fmtMaint(totalDowntimeHours, 1)} h) büyük girilmiş; paralel onarım veya plan dışı mesai içeriyor olabilir."
            )
        }
        if (inherentAvailabilityPct < 90.0) {
            warnings.add("Doğal kullanılabilirlik %90 altında (${fmtMaint(inherentAvailabilityPct, 2)}%); MTTR azaltma veya kök neden analizi (RCA) gerekir.")
        }

        val inputsList = buildList {
            add(maintParam("op_h", "Net Çalışma Süresi (T_op)", req.operatingHours, 1, "saat"))
            add(maintParam("nf", "Arıza Sayısı (N)", nf, 0, "adet"))
            add(maintParam("rep_h", "Toplam Onarım Süresi", req.totalRepairHours, 2, "saat"))
            add(maintParam("plan_h", "Planlanan Süre (T_plan)", req.plannedProductionHours, 1, "saat"))
            add(maintParam("mission_t", "Analiz / Görev Süresi (t)", req.missionTimeHours, 1, "saat"))
            add(maintParam("beta", if (fittedWeibull != null) "Tahmin Edilen Weibull β" else "Weibull Şekil Parametresi (β)", effectiveBeta, 3, ""))
            add(maintParam("eta", if (fittedWeibull != null) "Tahmin Edilen Weibull η" else "Weibull Karakteristik Ömür (η)", effectiveEta, 1, "saat"))
            if (hasExplicitUnitsMttf) {
                add(maintParam("units", "Onarılamaz Birim Adedi", req.nonRepairableUnitsCount!!.toDouble(), 0, "adet"))
                add(maintParam("units_h", "Birim Toplam Test Süresi", req.nonRepairableTotalHours!!, 1, "saat"))
            }
        }

        val resultsList = buildList {
            add(maintParam("mtbf", "MTBF (Arızalar Arası Ort. Süre)", mtbf, 2, "saat"))
            add(maintParam("mttr", "MTTR (Ortalama Onarım Süresi)", mttr, 2, "saat"))
            add(maintParam("mttf", "MTTF (Ort. Arızaya Kadar Süre)", mttf, 2, "saat"))
            add(maintParam("lambda", "Arıza Oranı (λ)", failureRatePerHour, 6, "arıza/saat"))
            add(maintParam("lambda_fpmh", "Arıza Oranı (10⁶ saatte)", failureRatePerMillionHours, 1, "FPMH"))
            add(maintParam("freq_kh", "Arıza Sıklığı (1000 h'te)", failureFreqPer1000Hours, 2, "arıza/1000h"))
            add(maintParam("annual_fail", "Yıllık Tahmini Arıza Sıklığı", projectedAnnualFailures, 1, "arıza/yıl"))
            add(maintParam("total_down_h", "Toplam Duruş Süresi (T_plan − T_op)", totalDowntimeHours, 2, "saat"))
            add(maintParam("mdt", "MDT (Arıza Başı Ort. Duruş)", mdtHours, 2, "saat"))
            add(maintParam("other_down_h", "İdari / Lojistik Bekleme Duruşu", nonRepairDowntimeHours, 2, "saat"))
            add(maintParam("avail_i", "İçsel Kullanılabilirlik (A_i)", inherentAvailabilityPct, 2, "%"))
            add(maintParam("avail_o", "Operasyonel Kullanılabilirlik (A_o)", operationalAvailabilityPct, 2, "%"))
            add(maintParam("unavail_pct", "Duruş / Kullanılamazlık Oranı (U)", unavailabilityPct, 2, "%"))
            add(maintParam("r_exp", "Üstel Güvenilirlik R_exp(t)", expReliabilityPct, 2, "%"))
            if (fittedWeibull != null) {
                add(maintParam("fit_beta", "Weibull Regresyon Şekil (β̂)", fittedWeibull.beta, 3, ""))
                add(maintParam("fit_eta", "Weibull Regresyon Ölçek (η̂)", fittedWeibull.etaHours, 1, "saat"))
                add(maintParam("fit_r2", "Weibull Uyum Katsayısı (R²)", fittedWeibull.rSquared, 3, ""))
            }
            add(maintParam("r_weibull", "Weibull Güvenilirlik R_W(t)", weibullRPct, 2, "%"))
            add(maintParam("f_weibull", "Weibull Kümülatif Arıza F(t)", weibullFPct, 2, "%"))
            add(
                maintParam(
                    key = "h_weibull",
                    labelTr = "Weibull Anlık Tehlike Oranı h(t)",
                    value = if (hazardRatePerHour.isFinite()) hazardRatePerHour else 0.0,
                    decimals = 6,
                    unit = "1/saat",
                    textOverride = if (hazardRatePerHour.isFinite()) null else "∞ (t=0, β<1)"
                )
            )
            add(maintParam("b10", "Weibull B10 Ömrü (%10 Arıza)", b10Life, 1, "saat"))
            add(maintParam("b50", "Weibull B50 Medyan Ömrü", b50Life, 1, "saat"))
            add(maintParam("weibull_mean", "Weibull Ortalama Ömür (MTTF_W)", weibullMeanLife, 1, "saat"))
            add(maintTextParam("phase", "Weibull Ömür Fazı", bathtubPhaseTr))
        }

        val formulas = buildList {
            add(EngineeringFormulaInfo("MTBF & MTTR & MDT", "MTBF = T_op / N ; MTTR = T_onarım / N ; MDT = (T_plan − T_op) / N", "ISO 14224"))
            add(EngineeringFormulaInfo("Arıza Oranı ve Sıklığı", "λ = N / T_op ; f_1000 = 1000 · N / T_plan ; U = 1 − A_o", "ISO 14224"))
            add(EngineeringFormulaInfo("Kullanılabilirlik", "A_i = MTBF / (MTBF + MTTR) ; A_o = T_op / T_plan", "ISO 14224"))
            add(EngineeringFormulaInfo("Üstel Güvenilirlik", "R_exp(t) = exp(-λ · t)", "IEC 60300-3-5"))
            add(EngineeringFormulaInfo("Weibull Güvenilirlik & Tehlike", "R(t) = exp(-(t/η)^β) ; h(t) = (β/η)·(t/η)^(β-1)", "IEC 60300-3-5"))
            if (fittedWeibull != null) {
                add(EngineeringFormulaInfo("Weibull Parametre Analizi (Benard)", "F_i = (i − 0.3)/(k + 0.4) ; ln(ln(1/(1−F_i))) = β·ln(t_i) − β·ln(η)", "Regresyon Uyumu"))
            }
            add(EngineeringFormulaInfo("Weibull B10 & Ortalama Ömür", "B10 = η·(-ln 0.9)^(1/β) ; μ = η·Γ(1 + 1/β)", "Weibull Dağılımı"))
        }

        val steps = buildList {
            add("1. MTBF = ${fmtMaint(req.operatingHours, 1)} / ${req.failureCount} = ${fmtMaint(mtbf, 2)} saat ; MTTR = ${fmtMaint(req.totalRepairHours, 2)} / ${req.failureCount} = ${fmtMaint(mttr, 2)} saat")
            add("2. Duruş Analizi: T_duruş = ${fmtMaint(totalDowntimeHours, 1)} saat (MDT = ${fmtMaint(mdtHours, 2)} h/arıza), İdari/Lojistik Bekleme = ${fmtMaint(nonRepairDowntimeHours, 2)} h")
            add("3. Arıza Sıklığı = ${fmtMaint(failureFreqPer1000Hours, 2)} arıza/1000h ; A_i = %${fmtMaint(inherentAvailabilityPct, 2)}, A_o = %${fmtMaint(operationalAvailabilityPct, 2)}, U = %${fmtMaint(unavailabilityPct, 2)}")
            add("4. R_exp(${fmtMaint(req.missionTimeHours, 0)} h) = exp(-${fmtMaint(failureRatePerHour, 6)} × ${fmtMaint(req.missionTimeHours, 0)}) = %${fmtMaint(expReliabilityPct, 2)}")
            if (fittedWeibull != null) {
                add("5. Weibull Fit (${fittedWeibull.sampleCount} nokta): β̂ = ${fmtMaint(effectiveBeta, 3)}, η̂ = ${fmtMaint(effectiveEta, 1)} h (R² = ${fmtMaint(fittedWeibull.rSquared, 3)})")
            }
            add("${if (fittedWeibull != null) "6" else "5"}. R_Weibull(${fmtMaint(req.missionTimeHours, 0)} h) = exp(-(${fmtMaint(req.missionTimeHours, 1)}/${fmtMaint(effectiveEta, 1)})^${fmtMaint(effectiveBeta, 2)}) = %${fmtMaint(weibullRPct, 2)}")
            add("${if (fittedWeibull != null) "7" else "6"}. f(t) = ${fmtMaint(weibullPdf, 6)} 1/saat ; B10 = ${fmtMaint(b10Life, 1)} saat ; B50 = ${fmtMaint(b50Life, 1)} saat")
        }

        return MaintenanceCalculationResult(
            moduleKey = "maint_oee_mtbf",
            titleTr = "Arıza, Güvenilirlik ve Weibull Analizi",
            calculationCategoryTr = "Güvenilirlik Analizi",
            isValid = true,
            primaryLabel = "MTBF / A_i",
            primaryValue = "${fmtMaint(mtbf, 1)} h | %${fmtMaint(inherentAvailabilityPct, 1)}",
            primaryUnit = "",
            inputs = inputsList,
            results = resultsList,
            formulas = formulas,
            steps = steps,
            technicalExplanationTr = "MTBF, MTTR, MTTF, arıza sıklığı, duruş analizi, içsel/operasyonel kullanılabilirlik ve Weibull (β=${fmtMaint(effectiveBeta, 2)}, η=${fmtMaint(effectiveEta, 0)} h) parametre analizi hesaplandı.",
            assumptionsAndWarnings = warnings,
            standardReferences = listOf("ISO_14224", "IEC_60300_3_5"),
            zoneStatusLabelTr = if (inherentAvailabilityPct >= 95.0) "Yüksek Güvenilirlik" else if (inherentAvailabilityPct >= 90.0) "Kabul Edilebilir" else "İyileştirme Gerekli"
        )
    }

    fun calculateOee(req: OeeRequest): MaintenanceCalculationResult {
        val errors = mutableListOf<String>()
        if (!req.plannedProductionMinutes.isFinite() || req.plannedProductionMinutes <= 0.0) {
            errors.add("Planlanan üretim süresi (T_plan) 0'dan büyük olmalıdır.")
        }
        if (!req.scheduledPlannedDowntimeMinutes.isFinite() || req.scheduledPlannedDowntimeMinutes < 0.0) {
            errors.add("Planlı duruş süresi negatif olamaz.")
        }
        if (!req.unplannedDowntimeMinutes.isFinite() || req.unplannedDowntimeMinutes < 0.0) {
            errors.add("Plansız duruş süresi negatif olamaz.")
        }
        if (req.plannedProductionMinutes > 0.0 && req.unplannedDowntimeMinutes >= req.plannedProductionMinutes) {
            errors.add("Plansız duruş süresi, planlanan üretim süresine eşit veya büyük olduğunda net çalışma süresi 0 veya negatif olur.")
        }
        if (!req.idealCycleTimeSecPerUnit.isFinite() || req.idealCycleTimeSecPerUnit <= 0.0) {
            errors.add("İdeal çevrim süresi (t_c) 0'dan büyük olmalıdır.")
        }
        if (req.totalProducedUnits <= 0) {
            errors.add("Toplam üretim adedi ≥ 1 olmalıdır.")
        }
        if (req.defectiveUnits < 0 || req.defectiveUnits > req.totalProducedUnits) {
            errors.add("Hatalı ürün sayısı 0 ile toplam üretim adedi arasında olmalıdır.")
        }

        if (errors.isNotEmpty()) {
            return invalidMaintenanceResult(
                moduleKey = "maint_oee_mtbf",
                titleTr = "OEE ve Vardiya Performans Raporu",
                categoryTr = "OEE Analizi",
                errors = errors,
                standards = listOf("ISO_22400_2")
            )
        }

        val shiftName = req.shiftLabel.trim().ifBlank { "Standart Vardiya" }
        val runTimeMin = req.plannedProductionMinutes - req.unplannedDowntimeMinutes
        val availability = runTimeMin / req.plannedProductionMinutes
        val theoreticalTotalMinutes = (req.idealCycleTimeSecPerUnit * req.totalProducedUnits.toDouble()) / 60.0
        val performanceRaw = theoreticalTotalMinutes / runTimeMin
        val goodUnits = req.totalProducedUnits - req.defectiveUnits
        val quality = goodUnits.toDouble() / req.totalProducedUnits.toDouble()

        val oee = availability * performanceRaw * quality
        val availabilityPct = availability * 100.0
        val performancePct = performanceRaw * 100.0
        val qualityPct = quality * 100.0
        val oeePct = oee * 100.0

        val totalCalendarMin = req.plannedProductionMinutes + req.scheduledPlannedDowntimeMinutes
        val teepPct = if (totalCalendarMin > 0.0) {
            (runTimeMin / totalCalendarMin) * performanceRaw * quality * 100.0
        } else oeePct
        val scrapRatePct = (req.defectiveUnits.toDouble() / req.totalProducedUnits.toDouble()) * 100.0

        // Kayıp Zaman Analizi (ISO 22400-2 / Altı Büyük Kayıp Zaman Dağılımı)
        val netValueMin = (req.idealCycleTimeSecPerUnit * goodUnits.toDouble()) / 60.0
        val downtimeLossMin = req.unplannedDowntimeMinutes
        val downtimeLossPct = (downtimeLossMin / req.plannedProductionMinutes) * 100.0
        val speedLossMin = (runTimeMin - theoreticalTotalMinutes).coerceAtLeast(0.0)
        val speedLossPct = (speedLossMin / req.plannedProductionMinutes) * 100.0
        val qualityLossMin = (req.idealCycleTimeSecPerUnit * req.defectiveUnits.toDouble()) / 60.0
        val qualityLossPct = (qualityLossMin / req.plannedProductionMinutes) * 100.0
        val totalOeeLossMin = (req.plannedProductionMinutes - netValueMin).coerceAtLeast(0.0)
        val totalOeeLossPct = (totalOeeLossMin / req.plannedProductionMinutes) * 100.0
        val totalCalendarLossMin = totalOeeLossMin + req.scheduledPlannedDowntimeMinutes

        val warnings = mutableListOf<String>()
        if (performanceRaw > 1.0) {
            warnings.add("Performans %100'ü aştı (%${fmtMaint(performancePct, 1)}). İdeal çevrim süresi (${fmtMaint(req.idealCycleTimeSecPerUnit, 1)} sn/adet) gerçek maksimum tezgah hızından yavaş girilmiş olabilir; hız kaybı 0.0 dak alındı.")
        }
        if (oeePct >= 85.0) {
            warnings.add("Dünya Sınıfı OEE Hedefi (≥ %85) karşılanıyor.")
        } else if (oeePct >= 65.0) {
            warnings.add("Orta-iyi OEE seviyesi (%${fmtMaint(oeePct, 1)}); en düşük alt bileşene odaklanılmalı.")
        } else {
            warnings.add("Düşük OEE (%${fmtMaint(oeePct, 1)}): Plansız duruşlar (${fmtMaint(downtimeLossMin, 1)} dak, %${fmtMaint(downtimeLossPct, 1)}) ve hız/kalite kayıpları öncelikli iyileştirme alanıdır.")
        }

        val inputs = listOf(
            maintTextParam("shift", "Vardiya / Dönem", shiftName),
            maintParam("t_plan", "Planlanan Üretim Süresi", req.plannedProductionMinutes, 1, "dak"),
            maintParam("t_pd", "Planlı Duruş (Vardiya Dışı/Bakım)", req.scheduledPlannedDowntimeMinutes, 1, "dak"),
            maintParam("t_ud", "Plansız Duruş (Arıza/Ayar)", req.unplannedDowntimeMinutes, 1, "dak"),
            maintParam("tc", "İdeal Çevrim Süresi", req.idealCycleTimeSecPerUnit, 2, "sn/adet"),
            maintParam("q_tot", "Toplam Üretim Adedi", req.totalProducedUnits.toDouble(), 0, "adet"),
            maintParam("q_bad", "Hatalı / Hurda Ürün Adedi", req.defectiveUnits.toDouble(), 0, "adet")
        )

        val results = listOf(
            maintParam("oee", "Genel Ekipman Etkinliği (OEE)", oeePct, 2, "%"),
            maintParam("avail", "Kullanılabilirlik (Availability)", availabilityPct, 2, "%"),
            maintParam("perf", "Performans (Performance)", performancePct, 2, "%"),
            maintParam("qual", "Kalite Oranı (Quality)", qualityPct, 2, "%"),
            maintParam("run_min", "Net Çalışma Süresi", runTimeMin, 1, "dak"),
            maintParam("net_value_min", "Katma Değerli Üretim Süresi", netValueMin, 1, "dak"),
            maintParam("loss_downtime_min", "Duruş Kaybı Süresi (Plansız)", downtimeLossMin, 1, "dak"),
            maintParam("loss_downtime_pct", "Duruş Kaybı Oranı", downtimeLossPct, 1, "%"),
            maintParam("loss_speed_min", "Hız / Performans Kaybı Süresi", speedLossMin, 1, "dak"),
            maintParam("loss_speed_pct", "Hız Kaybı Oranı", speedLossPct, 1, "%"),
            maintParam("loss_quality_min", "Kalite / Hurda Kaybı Süresi", qualityLossMin, 1, "dak"),
            maintParam("loss_quality_pct", "Kalite Kaybı Oranı", qualityLossPct, 1, "%"),
            maintParam("loss_total_min", "Toplam OEE Kayıp Süresi", totalOeeLossMin, 1, "dak"),
            maintParam("loss_calendar_total_min", "Planlı Duruş Dahil Takvim Kaybı", totalCalendarLossMin, 1, "dak"),
            maintParam("q_good", "Sağlam Ürün Adedi", goodUnits.toDouble(), 0, "adet"),
            maintParam("scrap_pct", "Hatalı Ürün / Hurda Oranı", scrapRatePct, 2, "%"),
            maintParam("teep", "TEEP (Planlı Duruş Dahil Etkinlik)", teepPct, 2, "%")
        )

        val formulas = listOf(
            EngineeringFormulaInfo("Kullanılabilirlik (A)", "A = (T_plan − T_plansız_duruş) / T_plan", "ISO 22400-2"),
            EngineeringFormulaInfo("Performans (P)", "P = (t_ideal × Q_toplam) / (60 × T_çalışma)", "ISO 22400-2"),
            EngineeringFormulaInfo("Kalite Oranı (Q)", "Q = (Q_toplam − Q_hatalı) / Q_toplam", "ISO 22400-2"),
            EngineeringFormulaInfo("Kayıp Zaman Analizi", "L_hız = T_çalışma − (t_c·Q_top/60) ; L_kalite = t_c·Q_bad/60 ; L_top = T_plan − T_net", "Altı Büyük Kayıp"),
            EngineeringFormulaInfo("OEE & TEEP", "OEE = A × P × Q ; TEEP = (T_çalışma / (T_plan + T_planlı_duruş)) × P × Q", "ISO 22400-2")
        )

        val steps = listOf(
            "1. Net Çalışma = ${fmtMaint(req.plannedProductionMinutes, 1)} − ${fmtMaint(req.unplannedDowntimeMinutes, 1)} = ${fmtMaint(runTimeMin, 1)} dak",
            "2. A = ${fmtMaint(runTimeMin, 1)} / ${fmtMaint(req.plannedProductionMinutes, 1)} = %${fmtMaint(availabilityPct, 2)}",
            "3. P = (${fmtMaint(req.idealCycleTimeSecPerUnit, 2)} × ${req.totalProducedUnits}) / (60 × ${fmtMaint(runTimeMin, 1)}) = %${fmtMaint(performancePct, 2)}",
            "4. Q = $goodUnits / ${req.totalProducedUnits} = %${fmtMaint(qualityPct, 2)}",
            "5. OEE = %${fmtMaint(availabilityPct, 2)} × %${fmtMaint(performancePct, 2)} × %${fmtMaint(qualityPct, 2)} = %${fmtMaint(oeePct, 2)}",
            "6. Kayıp Zaman Analizi: Duruş=${fmtMaint(downtimeLossMin, 1)} dak, Hız=${fmtMaint(speedLossMin, 1)} dak, Kalite=${fmtMaint(qualityLossMin, 1)} dak -> Toplam OEE Kaybı=${fmtMaint(totalOeeLossMin, 1)} dak (%${fmtMaint(totalOeeLossPct, 1)})"
        )

        return MaintenanceCalculationResult(
            moduleKey = "maint_oee_mtbf",
            titleTr = "OEE ve Vardiya Performans Raporu ($shiftName)",
            calculationCategoryTr = "OEE Analizi",
            isValid = true,
            primaryLabel = "OEE ($shiftName)",
            primaryValue = fmtMaint(oeePct, 2),
            primaryUnit = "%",
            inputs = inputs,
            results = results,
            formulas = formulas,
            steps = steps,
            technicalExplanationTr = "$shiftName vardiyası için ISO 22400-2 esaslı Kullanılabilirlik (%${fmtMaint(availabilityPct, 1)}), Performans (%${fmtMaint(performancePct, 1)}), Kalite (%${fmtMaint(qualityPct, 1)}) ve kayıp zaman dağılımı (${fmtMaint(totalOeeLossMin, 1)} dak toplam kayıp) hesaplandı.",
            assumptionsAndWarnings = warnings,
            standardReferences = listOf("ISO_22400_2"),
            zoneStatusLabelTr = when {
                oeePct >= 85.0 -> "Dünya Sınıfı (≥ %85)"
                oeePct >= 65.0 -> "Orta-İyi Seviye"
                else -> "Düşük Verim (< %65)"
            }
        )
    }

    /**
     * Lanczos gamma approximation for x > 0 (accurate < 1e-7 for Weibull MTTF = eta * Gamma(1 + 1/beta)).
     */
    private fun gamma(z: Double): Double {
        if (z < 0.5) return PI / (sin(PI * z) * gamma(1.0 - z))
        val p = doubleArrayOf(
            676.5203681218851, -1259.1392167224028,
            771.3234287776531, -176.6150291621406,
            12.507343278686905, -0.13857109526572012,
            9.984369578019572e-6, 1.5056327351493116e-7
        )
        val zn = z - 1.0
        var x = 0.9999999999998099
        for (i in p.indices) {
            x += p[i] / (zn + i + 1)
        }
        val t = zn + p.size - 0.5
        return sqrt(2.0 * PI) * t.pow(zn + 0.5) * exp(-t) * x
    }
}

internal fun invalidMaintenanceResult(
    moduleKey: String,
    titleTr: String,
    categoryTr: String,
    errors: List<String>,
    standards: List<String>
): MaintenanceCalculationResult = MaintenanceCalculationResult(
    moduleKey = moduleKey,
    titleTr = titleTr,
    calculationCategoryTr = categoryTr,
    isValid = false,
    primaryLabel = "Doğrulama Hatası",
    primaryValue = "Geçersiz Girdi",
    primaryUnit = "",
    validationErrors = errors,
    standardReferences = standards,
    assumptionsAndWarnings = listOf("Tüm girdi değerleri geçerli aralıkta olana kadar hesaplama üretilmez.")
)
