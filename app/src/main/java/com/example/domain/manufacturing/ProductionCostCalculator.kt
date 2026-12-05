package com.example.domain.manufacturing

import com.example.domain.platform.EngineeringFormulaInfo
import kotlin.math.ceil

/**
 * 5. Üretim ve Maliyet Hesaplama Motoru
 * Kapsam: Kurulum (setup) + çevrim süresi ile parça üretim süresi, makine çalışma süresi,
 * işçilik maliyeti, makine saat maliyeti, malzeme maliyeti & fire/hurda etkisi,
 * birim parça maliyeti, toplam seri üretim maliyeti, üretim kapasitesi & makine doluluk oranı.
 */
object ProductionCostCalculator {

    data class ProductionCostRequest(
        val lotGoodQuantity: Int = 500,
        val setupTimeMin: Double = 45.0,
        val cycleTimeSec: Double = 72.0,
        val loadUnloadTimeSec: Double = 18.0,
        val targetCycleTimeSec: Double? = null,
        val scrapRatePercent: Double = 3.0,
        val materialCostPerGrossPart: Double = 85.0,
        val scrapRecoveryPerPart: Double = 8.0,
        val machineHourlyRate: Double = 950.0,
        val laborHourlyRate: Double = 450.0,
        val operatorMachinesCount: Int = 1,
        val shiftHours: Double = 8.0,
        val shiftsPerDay: Int = 2,
        val workingDaysPerMonth: Int = 22,
        val availabilityEfficiencyRatio: Double = 0.85
    )

    fun calculate(req: ProductionCostRequest): ManufacturingCalculationResult {
        val errors = mutableListOf<String>()
        if (req.lotGoodQuantity <= 0) {
            errors.add("İstenen sağlam seri üretim adedi en az 1 olmalıdır.")
        }
        if (!req.setupTimeMin.isFinite() || req.setupTimeMin < 0.0) {
            errors.add("Kurulum (setup) süresi negatif olamaz.")
        }
        if (!req.cycleTimeSec.isFinite() || req.cycleTimeSec <= 0.0) {
            errors.add("Parça işleme çevrim süresi sıfırdan büyük olmalıdır.")
        }
        if (!req.loadUnloadTimeSec.isFinite() || req.loadUnloadTimeSec < 0.0) {
            errors.add("Yükleme / boşaltma süresi negatif olamaz.")
        }
        if (req.targetCycleTimeSec != null && (!req.targetCycleTimeSec.isFinite() || req.targetCycleTimeSec <= 0.0)) {
            errors.add("Hedef / standart çevrim süresi girilmişse sıfırdan büyük olmalıdır.")
        }
        if (!req.scrapRatePercent.isFinite() || req.scrapRatePercent < 0.0 || req.scrapRatePercent >= 99.0) {
            errors.add("Fire oranı %0 ile %99 arasında olmalıdır.")
        }
        if (!req.materialCostPerGrossPart.isFinite() || req.materialCostPerGrossPart < 0.0 ||
            !req.scrapRecoveryPerPart.isFinite() || req.scrapRecoveryPerPart < 0.0
        ) {
            errors.add("Malzeme ve hurda geri kazanım değerleri negatif olamaz.")
        }
        if (!req.machineHourlyRate.isFinite() || req.machineHourlyRate < 0.0 ||
            !req.laborHourlyRate.isFinite() || req.laborHourlyRate < 0.0
        ) {
            errors.add("Makine ve işçilik saatlik maliyetleri negatif olamaz.")
        }
        if (req.operatorMachinesCount <= 0) {
            errors.add("Bir operatörün baktığı tezgah sayısı en az 1 olmalıdır.")
        }
        if (!req.shiftHours.isFinite() || req.shiftHours <= 0.0 || req.shiftHours > 24.0) {
            errors.add("Vardiya süresi 0 ile 24 saat arasında olmalıdır.")
        }
        if (req.shiftsPerDay <= 0 || req.shiftsPerDay > 3) {
            errors.add("Günlük vardiya sayısı 1 ile 3 arasında olmalıdır.")
        }
        if (req.workingDaysPerMonth <= 0 || req.workingDaysPerMonth > 31) {
            errors.add("Aylık çalışma günü 1 ile 31 arasında olmalıdır.")
        }
        if (!req.availabilityEfficiencyRatio.isFinite() || req.availabilityEfficiencyRatio <= 0.0 || req.availabilityEfficiencyRatio > 1.0) {
            errors.add("Makine kullanılabilirlik / hat verimlilik faktörü 0 ile 1 arasında olmalıdır.")
        }

        val standards = listOf("ISO_22400_2")
        if (errors.isNotEmpty()) {
            return mfgErrorResult(
                moduleKey = "mfg_production_cost",
                titleTr = "Üretim Süresi, Maliyet & Kapasite Hesaplama",
                errors = errors,
                standardIds = standards
            )
        }

        val scrapRatio = req.scrapRatePercent / 100.0
        val yieldRatio = 1.0 - scrapRatio
        // İstenen sağlam parça adedi için üretilmesi gereken brüt parça adedi
        val grossQuantity = ceil(req.lotGoodQuantity / yieldRatio).toInt().coerceAtLeast(req.lotGoodQuantity)
        val scrapCount = (grossQuantity - req.lotGoodQuantity).coerceAtLeast(0)

        // Süreler
        val cyclePlusLoadSec = req.cycleTimeSec + req.loadUnloadTimeSec
        val setupTimePerGoodPartSec = (req.setupTimeMin * 60.0) / req.lotGoodQuantity
        val totalRuntimeGrossMin = (req.setupTimeMin) + (grossQuantity * cyclePlusLoadSec / 60.0)
        val totalRuntimeHours = totalRuntimeGrossMin / 60.0
        val effectiveUnitTimeMin = totalRuntimeGrossMin / req.lotGoodQuantity
        val effectiveUnitTimeSec = effectiveUnitTimeMin * 60.0

        // Maliyet bileşenleri
        val effectiveLaborRatePerMachine = req.laborHourlyRate / req.operatorMachinesCount.toDouble()
        val machineCostTotal = totalRuntimeHours * req.machineHourlyRate
        val laborCostTotal = totalRuntimeHours * effectiveLaborRatePerMachine
        val grossMaterialCostTotal = grossQuantity * req.materialCostPerGrossPart
        val scrapCreditTotal = scrapCount * req.scrapRecoveryPerPart
        val netMaterialCostTotal = (grossMaterialCostTotal - scrapCreditTotal).coerceAtLeast(0.0)
        val totalBatchCost = machineCostTotal + laborCostTotal + netMaterialCostTotal

        // Sağlam parça başına birim maliyet dağılımı
        val unitCostPerGoodPart = totalBatchCost / req.lotGoodQuantity.toDouble()
        val unitMachineCost = machineCostTotal / req.lotGoodQuantity.toDouble()
        val unitLaborCost = laborCostTotal / req.lotGoodQuantity.toDouble()
        val unitMaterialNetCost = netMaterialCostTotal / req.lotGoodQuantity.toDouble()
        // Firenin birim maliyete eklediği ek yük
        val scrapExtraMaterialCost = (scrapCount * (req.materialCostPerGrossPart - req.scrapRecoveryPerPart).coerceAtLeast(0.0)) +
            (scrapCount * (cyclePlusLoadSec / 3600.0) * (req.machineHourlyRate + effectiveLaborRatePerMachine))
        val setupCostTotal = (req.setupTimeMin / 60.0) * (req.machineHourlyRate + effectiveLaborRatePerMachine)

        // Kapasite Analizi
        val partsPerHourGross = 3600.0 / cyclePlusLoadSec
        val goodPartsPerHourSteady = partsPerHourGross * yieldRatio * req.availabilityEfficiencyRatio
        val monthlyAvailableHours = req.shiftHours * req.shiftsPerDay * req.workingDaysPerMonth * req.availabilityEfficiencyRatio
        val goodPartsPerShift = goodPartsPerHourSteady * req.shiftHours
        val goodPartsPerMonthCapacity = goodPartsPerHourSteady * (req.shiftHours * req.shiftsPerDay * req.workingDaysPerMonth)
        val lotOccupancyPercent = (totalRuntimeHours / monthlyAvailableHours) * 100.0

        // Verimlilik Analizi (ISO 22400-2: Kullanılabilirlik × Performans × Kalite + İşgücü Verimliliği)
        val availabilityPct = req.availabilityEfficiencyRatio * 100.0
        val qualityPct = yieldRatio * 100.0
        val performanceRatio = req.targetCycleTimeSec?.let { it / cyclePlusLoadSec } ?: 1.0
        val performancePct = performanceRatio * 100.0
        val oeeEfficiencyPct = (req.availabilityEfficiencyRatio * performanceRatio * yieldRatio) * 100.0
        val machiningValueSharePct = (req.cycleTimeSec / cyclePlusLoadSec) * 100.0
        val lotTimeEfficiencyPct = ((req.lotGoodQuantity * req.cycleTimeSec / 60.0) / totalRuntimeGrossMin) * 100.0
        val laborProductivityPartsPerManHour = (req.lotGoodQuantity / totalRuntimeHours) * req.operatorMachinesCount

        val warnings = mutableListOf<String>()
        if (req.scrapRatePercent >= 10.0) {
            warnings.add("Fire oranı (%${fmtMfg(req.scrapRatePercent, 1)}) yüksek; ekstra hammadde ve işleme süresi maliyetinin ciddi bölümü hurdadan kaynaklanıyor.")
        }
        if (setupCostTotal > totalBatchCost * 0.25) {
            warnings.add("Kurulum (setup) maliyeti toplam parti maliyetinin %${fmtMfg((setupCostTotal / totalBatchCost) * 100.0, 1)}'ini oluşturuyor; parti büyüklüğünü artırmak veya SMED ile kurulumu kısaltmak birim maliyeti düşürür.")
        }
        if (lotOccupancyPercent > 100.0) {
            warnings.add("Bu sipariş tek makinenin aylık kullanılabilir kapasitesini (%${fmtMfg(lotOccupancyPercent, 1)}) aşıyor! Paralel tezgah veya fazla mesai planlanmalıdır.")
        }
        if (req.targetCycleTimeSec != null && performancePct < 85.0) {
            warnings.add("Çevrim performans oranı (%${fmtMfg(performancePct, 1)}) hedefin altında: fiili parça çevrimi (${fmtMfg(cyclePlusLoadSec, 1)} s), standart hedefin (${fmtMfg(req.targetCycleTimeSec, 1)} s) üzerinde.")
        }
        warnings.add("Sabit maliyet varsayımı: Takım yıpranma maliyeti ve fikstür amortismanı makine saat ücretine dahil kabul edilmiştir; vardiya kapasitesinde kullanılabilirlik OEE faktörü = %${fmtMfg(availabilityPct, 0)} uygulanmıştır.")

        val formulas = listOf(
            EngineeringFormulaInfo("Fire Dahil Brüt Adet", "N_brüt = ⌈N_sağlam / (1 − r_fire)⌉", "Kalite Verimi"),
            EngineeringFormulaInfo("Parça Başı & Toplam Süre", "t_parça_etkin = T_toplam / N_sağlam  |  T_mak = (t_setup / 60) + N_brüt · (t_döngü / 3600)", "ISO 22400-2 Çevrim"),
            EngineeringFormulaInfo("Birim Parça Maliyeti", "C_birim = (C_makine + C_işçilik + C_malzeme_net) / N_sağlam", "Üretim Maliyet Muhasebesi"),
            EngineeringFormulaInfo("Saatlik & Aylık Kapasite", "K_saat = (3600 / (t_ç + t_y)) · (1 − r_fire) · η_kullanım", "Kapasite Planlama"),
            EngineeringFormulaInfo("Etkin Verimlilik (ISO 22400-2 OEE)", "OEE = A · P · Q  |  P = t_hedef / t_fiili  |  V_işgücü = N_sağlam / (T_mak / N_tezgah)", "Verimlilik Analizi")
        )

        val steps = listOf(
            "1) Fire %${fmtMfg(req.scrapRatePercent, 1)} için $grossQuantity adet brüt üretim ($scrapCount adet fire) gerekir.",
            "2) Toplam üretim süresi = ${fmtMfg(req.setupTimeMin, 1)} dak setup + ${fmtMfg((grossQuantity * cyclePlusLoadSec) / 60.0, 1)} dak işleme = ${fmtMfg(totalRuntimeHours, 2)} saat (Parça başı etkin = ${fmtMfg(effectiveUnitTimeMin, 2)} dak = ${fmtMfg(effectiveUnitTimeSec, 1)} sn)",
            "3) Maliyetler → Makine: ${fmtMfg(machineCostTotal, 2)} ₺ | İşçilik: ${fmtMfg(laborCostTotal, 2)} ₺ | Net Malzeme: ${fmtMfg(netMaterialCostTotal, 2)} ₺",
            "4) Toplam Parti = ${fmtMfg(totalBatchCost, 2)} ₺ → Birim Maliyet = ${fmtMfg(unitCostPerGoodPart, 2)} ₺/adet (Fire etkisi: ${fmtMfg(scrapExtraMaterialCost, 2)} ₺)",
            "5) Kapasite ≈ ${fmtMfg(goodPartsPerHourSteady, 1)} parça/saat (${fmtMfg(goodPartsPerShift, 0)}/vardiya) | Aylık doluluk = %${fmtMfg(lotOccupancyPercent, 1)}",
            "6) Verimlilik: A=%${fmtMfg(availabilityPct, 1)} × P=%${fmtMfg(performancePct, 1)} × Q=%${fmtMfg(qualityPct, 1)} → OEE=%${fmtMfg(oeeEfficiencyPct, 1)} | İşgücü Verimi=${fmtMfg(laborProductivityPartsPerManHour, 1)} parça/adam-saat"
        )

        return ManufacturingCalculationResult(
            moduleKey = "mfg_production_cost",
            titleTr = "Üretim Süresi, Maliyet, Kapasite & Verimlilik",
            isValid = true,
            primaryLabel = "Birim Maliyet / Toplam Maliyet / Verimlilik",
            primaryValue = "${fmtMfg(unitCostPerGoodPart, 2)} ₺/adet • ${fmtMfg(totalBatchCost, 0)} ₺",
            primaryUnit = "• OEE %${fmtMfg(oeeEfficiencyPct, 1)} (${req.lotGoodQuantity} adet)",
            inputs = buildList {
                add(mfgParam("lot_scrap", "Sağlam Seri Adedi / Fire Oranı", "${req.lotGoodQuantity} adet", "(%${fmtMfg(req.scrapRatePercent, 1)} fire)", req.lotGoodQuantity.toDouble()))
                add(mfgParam("times", "Setup / Çevrim / Yükleme", "${fmtMfg(req.setupTimeMin, 1)} dak", "/ ${fmtMfg(req.cycleTimeSec, 1)}s + ${fmtMfg(req.loadUnloadTimeSec, 1)}s", cyclePlusLoadSec))
                req.targetCycleTimeSec?.let {
                    add(mfgParam("target_cycle", "Hedef Standart Çevrim Süresi", fmtMfg(it, 1), "sn/adet", it))
                }
                add(mfgParam("mat_scrap", "Malzeme / Hurda İadesi", "${fmtMfg(req.materialCostPerGrossPart, 2)} ₺", "(Hurda -${fmtMfg(req.scrapRecoveryPerPart, 2)} ₺)", req.materialCostPerGrossPart))
                add(mfgParam("rates", "Makine / İşçilik Saat Ücreti", "${fmtMfg(req.machineHourlyRate, 0)} ₺/h", "/ ${fmtMfg(req.laborHourlyRate, 0)} ₺/h (${req.operatorMachinesCount} tezgah)", req.machineHourlyRate))
                add(mfgParam("shift_plan", "Vardiya Planı", "${req.shiftHours}h × ${req.shiftsPerDay} vardiya × ${req.workingDaysPerMonth} gün", "(A=%${fmtMfg(availabilityPct, 0)})", monthlyAvailableHours))
            },
            results = listOf(
                mfgParam("unit_cost", "Birim Parça Maliyeti (Toplam)", fmtMfg(unitCostPerGoodPart, 2), "₺/adet", unitCostPerGoodPart),
                mfgParam("unit_split", "Birim Dağılım (Malz. / Mak. / İşç.)", "${fmtMfg(unitMaterialNetCost, 2)} / ${fmtMfg(unitMachineCost, 2)} / ${fmtMfg(unitLaborCost, 2)}", "₺/adet", unitCostPerGoodPart),
                mfgParam("batch_cost", "Toplam Seri Üretim Maliyeti", fmtMfg(totalBatchCost, 2), "₺", totalBatchCost),
                mfgParam("setup_scrap", "Kurulum (Setup) & Fire Maliyeti", "${fmtMfg(setupCostTotal, 2)} ₺ setup", "/ ${fmtMfg(scrapExtraMaterialCost, 2)} ₺ fire", setupCostTotal + scrapExtraMaterialCost),
                mfgParam("gross_qty", "Gerekli Brüt Üretim / Fire Adedi", "$grossQuantity adet brüt", "($scrapCount fire)", grossQuantity.toDouble()),
                mfgParam("unit_time_min", "Parça Başı Üretim Süresi (Setup+Fire Dahil)", fmtMfg(effectiveUnitTimeMin, 2), "dak/adet (${fmtMfg(effectiveUnitTimeSec, 1)} sn; saf döngü: ${fmtMfg(cyclePlusLoadSec, 1)} sn)", effectiveUnitTimeMin),
                mfgParam("runtime_h", "Toplam Makine Üretim Süresi", fmtMfg(totalRuntimeHours, 2), "saat (${fmtMfg(totalRuntimeGrossMin, 1)} dak)", totalRuntimeHours),
                mfgParam("cap_shift", "Saatlik / Vardiya Üretim Kapasitesi", "${fmtMfg(goodPartsPerHourSteady, 1)} adet/saat", "(${fmtMfg(goodPartsPerShift, 0)} adet/vardiya)", goodPartsPerHourSteady),
                mfgParam("cap_month", "Aylık Kapasite & Sipariş Doluluğu", "${fmtMfg(goodPartsPerMonthCapacity, 0)} adet/ay", "(%${fmtMfg(lotOccupancyPercent, 1)} doluluk)", lotOccupancyPercent),
                mfgParam("oee_efficiency", "Verimlilik (OEE = A×P×Q)", "%${fmtMfg(oeeEfficiencyPct, 1)}", "(A=%${fmtMfg(availabilityPct, 0)}, P=%${fmtMfg(performancePct, 0)}, Q=%${fmtMfg(qualityPct, 1)})", oeeEfficiencyPct),
                mfgParam("labor_prod", "İşgücü & Kesme Zamanı Verimliliği", "${fmtMfg(laborProductivityPartsPerManHour, 1)} adet/adam-saat", "(Kesme payı: %${fmtMfg(machiningValueSharePct, 1)}, Lot verimi: %${fmtMfg(lotTimeEfficiencyPct, 1)})", laborProductivityPartsPerManHour)
            ),
            formulas = formulas,
            steps = steps,
            standardReferences = standards,
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "Parti büyüklüğü, kurulum süresi, fire oranı ve vardiya takvimi üzerinden parça başı/toplam üretim süresi, birim parça maliyeti, kapasite doluluğu ve ISO 22400-2 verimlilik bileşenleri (A, P, Q, OEE) hesaplanmıştır."
        )
    }
}
