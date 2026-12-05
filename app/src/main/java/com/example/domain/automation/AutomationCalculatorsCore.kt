package com.example.domain.automation

import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringParameterValue
import java.util.Locale
import kotlin.math.ceil

/**
 * P3 Otomasyon ve Kontrol Mühendisliği Hesaplama Motoru – Bölüm 1 (Araç 1..5):
 * 1. PLC Giriş / Çıkış Hesaplama
 * 2. 4-20 mA Sinyal Hesaplama
 * 3. 0-10 V Sinyal Hesaplama
 * 4. PID Kontrol Hesaplama & Çevrimdışı Adım Simülasyonu
 * 5. Sensör Ölçeklendirme (PNP/NPN Dijital + Analog ADC)
 */
object AutomationCalculatorsCore {

    private fun fmt(value: Double, decimals: Int = 2): String =
        String.format(Locale.US, "%.${decimals}f", value)

    private fun errorResult(
        moduleKey: String,
        titleTr: String,
        errors: List<String>,
        standards: List<String>
    ) = AutomationCalculationResult(
        moduleKey = moduleKey,
        titleTr = titleTr,
        isValid = false,
        validationErrors = errors,
        standardReferences = standards,
        assumptionsAndWarnings = listOf("Geçersiz veya eksik girdi nedeniyle hesaplama durduruldu.")
    )

    // =========================================================================
    // 1. PLC GİRİŞ / ÇIKIŞ HESAPLAMA
    // =========================================================================
    fun calculatePlcIo(
        diCount: Int,
        doCount: Int,
        aiCount: Int,
        aoCount: Int,
        spareRatioPercent: Double = 20.0,
        diModuleChannels: Int = 16,
        doModuleChannels: Int = 16,
        aiModuleChannels: Int = 8,
        aoModuleChannels: Int = 4,
        selectedVendorNote: String = "Genel IEC 61131-3 Planlama"
    ): AutomationCalculationResult {
        val errors = mutableListOf<String>()
        if (diCount < 0 || doCount < 0 || aiCount < 0 || aoCount < 0) {
            errors.add("Giriş/çıkış sayıları negatif olamaz.")
        }
        if (diCount + doCount + aiCount + aoCount == 0) {
            errors.add("En az 1 adet DI, DO, AI veya AO noktası girilmelidir.")
        }
        if (!spareRatioPercent.isFinite() || spareRatioPercent < 0.0 || spareRatioPercent > 100.0) {
            errors.add("Yedek I/O oranı %0 ile %100 arasında olmalıdır.")
        }
        if (diModuleChannels <= 0 || doModuleChannels <= 0 || aiModuleChannels <= 0 || aoModuleChannels <= 0) {
            errors.add("Modül kanal kapasiteleri > 0 olmalıdır.")
        }
        if (errors.isNotEmpty()) {
            return errorResult("auto_plc_io", "PLC Giriş / Çıkış Hesaplama", errors, listOf("IEC_61131_3"))
        }

        val factor = 1.0 + spareRatioPercent / 100.0
        val reqDi = ceil(diCount * factor).toInt()
        val reqDo = ceil(doCount * factor).toInt()
        val reqAi = ceil(aiCount * factor).toInt()
        val reqAo = ceil(aoCount * factor).toInt()

        val diModules = if (reqDi == 0) 0 else ceil(reqDi.toDouble() / diModuleChannels).toInt()
        val doModules = if (reqDo == 0) 0 else ceil(reqDo.toDouble() / doModuleChannels).toInt()
        val aiModules = if (reqAi == 0) 0 else ceil(reqAi.toDouble() / aiModuleChannels).toInt()
        val aoModules = if (reqAo == 0) 0 else ceil(reqAo.toDouble() / aoModuleChannels).toInt()

        val totalRawIo = diCount + doCount + aiCount + aoCount
        val totalRequiredWithSpare = reqDi + reqDo + reqAi + reqAo
        val totalModules = diModules + doModules + aiModules + aoModules
        val totalInstalledChannels =
            diModules * diModuleChannels + doModules * doModuleChannels +
                aiModules * aiModuleChannels + aoModules * aoModuleChannels
        val actualSpareChannels = totalInstalledChannels - totalRawIo
        val actualSparePct = if (totalInstalledChannels > 0) {
            (actualSpareChannels.toDouble() / totalInstalledChannels) * 100.0
        } else 0.0

        val warnings = mutableListOf(
            "ÜRETİCİ KATALOG NOTU: Gerçek donanım siparişi için Siemens (S7-1200/1500), Schneider (M221/M340/M580), Omron (NX/NJ) veya Mitsubishi (iQ-F/iQ-R) resmi kataloglarından arka panel güç tüketimi (mA @ 5V/24V), rack/slot sınırları ve akım/gerilim kanal tipleri doğrulanmalıdır.",
            "Bu araç genel kanal kapasitesi planlaması yapar; doğrulanmamış üretici sipariş kodu (MLFB/Part No.) otomatik uydurulmaz."
        )
        if (actualSparePct < spareRatioPercent && totalRawIo > 0) {
            warnings.add("Bilgi: Yuvarlama nedeniyle toplam yedek oranı (%${fmt(actualSparePct, 1)}) hedeflenen oranın (%${fmt(spareRatioPercent, 0)}) altında kalabilir; modül eklemeyi değerlendirin.")
        }

        return AutomationCalculationResult(
            moduleKey = "auto_plc_io",
            titleTr = "PLC Giriş / Çıkış Hesaplama",
            isValid = true,
            primaryLabel = "Toplam I/O Modülü / Kurulu Kanal",
            primaryValue = "$totalModules Modül ($totalInstalledChannels Kanal)",
            primaryUnit = "",
            inputs = listOf(
                EngineeringParameterValue("raw", "Ham Saha I/O (DI/DO/AI/AO)", totalRawIo.toDouble(), "$diCount DI / $doCount DO / $aiCount AI / $aoCount AO ($totalRawIo)"),
                EngineeringParameterValue("spare", "Hedef Yedek Oranı", spareRatioPercent, "%${fmt(spareRatioPercent, 0)}"),
                EngineeringParameterValue("caps", "Modül Kanal Boyutları", displayValue = "$diModuleChannels DI / $doModuleChannels DO / $aiModuleChannels AI / $aoModuleChannels AO"),
                EngineeringParameterValue("vendor", "Hedef Platform", displayValue = selectedVendorNote)
            ),
            results = listOf(
                EngineeringParameterValue("tot_raw", "Ham Toplam Saha Noktası", totalRawIo.toDouble(), "$totalRawIo", "nokta"),
                EngineeringParameterValue("tot_req", "Yedekli Planlanan I/O", totalRequiredWithSpare.toDouble(), "$totalRequiredWithSpare", "kanal"),
                EngineeringParameterValue("di_mod", "DI Modül / Kurulu Kanal", diModules.toDouble(), "$diModules adet (${diModules * diModuleChannels} kanal)"),
                EngineeringParameterValue("do_mod", "DO Modül / Kurulu Kanal", doModules.toDouble(), "$doModules adet (${doModules * doModuleChannels} kanal)"),
                EngineeringParameterValue("ai_mod", "AI Modül / Kurulu Kanal", aiModules.toDouble(), "$aiModules adet (${aiModules * aiModuleChannels} kanal)"),
                EngineeringParameterValue("ao_mod", "AO Modül / Kurulu Kanal", aoModules.toDouble(), "$aoModules adet (${aoModules * aoModuleChannels} kanal)"),
                EngineeringParameterValue("tot_mod", "Toplam Genişleme Modülü", totalModules.toDouble(), "$totalModules", "modül"),
                EngineeringParameterValue("cap_sum", "PLC Kapasite Özeti (Yedek)", actualSpareChannels.toDouble(), "$actualSpareChannels boş (%${fmt(actualSparePct, 1)})")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Yedekli Kanal Sayısı", "N_plan = ceil(N_saha × (1 + %Yedek / 100))", "Her I/O tipi için ayrı uygulanır", "IEC_61131_3"),
                EngineeringFormulaInfo("Modül Adedi", "M = ceil(N_plan / Kanal_Modül)", "Tam sayı yukarı yuvarlama", "IEC_61131_3")
            ),
            steps = listOf(
                "Ham I/O = $diCount + $doCount + $aiCount + $aoCount = $totalRawIo",
                "Yedekli hedef (%${fmt(spareRatioPercent, 0)}) = $reqDi DI, $reqDo DO, $reqAi AI, $reqAo AO",
                "Modül dağılımı: $diModules DI + $doModules DO + $aiModules AI + $aoModules AO = $totalModules modül ($totalInstalledChannels kurulu kanal)"
            ),
            standardReferences = listOf("IEC_61131_3"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "$totalRawIo saha noktası ve %${fmt(spareRatioPercent, 0)} yedek hedefi için $totalModules adet I/O modülü ($totalInstalledChannels kanal, $actualSpareChannels yedek kanal) planlanmıştır."
        )
    }

    // =========================================================================
    // 2. 4-20 mA SİNYAL HESAPLAMA
    // =========================================================================
    fun calculate4To20Ma(
        direction: AnalogDirection,
        inputSignalOrValue: Double,
        rangeMin: Double,
        rangeMax: Double,
        engineeringUnit: String = "bar",
        loopResistanceOhms: Double? = null
    ): AutomationCalculationResult {
        val errors = mutableListOf<String>()
        if (!rangeMin.isFinite() || !rangeMax.isFinite() || rangeMax <= rangeMin) {
            errors.add("Ölçüm aralığı üst sınırı (Max), alt sınırdan (Min) büyük olmalıdır.")
        }
        if (!inputSignalOrValue.isFinite()) {
            errors.add("Girilen sinyal veya fiziksel değer geçerli bir sayı olmalıdır.")
        }
        if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL && (inputSignalOrValue < 0.0 || inputSignalOrValue > 24.0)) {
            errors.add("4–20 mA akım okuması geçerli sensör döngüsü sınırında (0..24 mA) olmalıdır.")
        }
        if (loopResistanceOhms != null && (!loopResistanceOhms.isFinite() || loopResistanceOhms < 0.0)) {
            errors.add("Döngü direnci negatif olamaz.")
        }
        if (errors.isNotEmpty()) {
            return errorResult("auto_4_20_ma", "4-20 mA Sinyal Hesaplama", errors, listOf("NAMUR_NE43", "IEC_61131_3"))
        }

        val span = rangeMax - rangeMin
        val currentMa: Double
        val physicalVal: Double
        val pct: Double

        if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) {
            currentMa = inputSignalOrValue
            pct = ((currentMa - 4.0) / 16.0) * 100.0
            physicalVal = rangeMin + ((currentMa - 4.0) / 16.0) * span
        } else {
            physicalVal = inputSignalOrValue
            pct = ((physicalVal - rangeMin) / span) * 100.0
            currentMa = 4.0 + (pct / 100.0) * 16.0
        }

        val siemensRaw = ((pct / 100.0) * 27648.0).toInt()
        val namurStatus = when {
            currentMa < 3.6 -> "ARIZA / KOPUK HAT (NAMUR NE 43 < 3.6 mA)"
            currentMa < 4.0 -> "ALT ÖLÇÜM SINIRI ALTI (3.6..4.0 mA)"
            currentMa > 20.5 -> "ÜST SINIR AŞIMI / SENSÖR SATÜRASYONU (> 20.5 mA)"
            else -> "NORMAL ÖLÇÜM ARALIĞI (4.0..20.0 mA)"
        }

        val warnings = mutableListOf(
            "NAMUR NE 43 uyarısı: 3.6 mA altı hat kopması/kısa devre, 20.5 mA üstü sensör arıza/aşım bölgesi olarak izlenmelidir."
        )
        val results = mutableListOf(
            EngineeringParameterValue("cur_ma", "Sinyal Akımı (I)", currentMa, fmt(currentMa, 3), "mA"),
            EngineeringParameterValue("phys", "Fiziksel Değer (Y)", physicalVal, fmt(physicalVal, 3), engineeringUnit),
            EngineeringParameterValue("pct", "Ölçek Yüzdesi (%)", pct, "%${fmt(pct, 2)}"),
            EngineeringParameterValue("span", "Ölçüm Aralığı (Span)", span, fmt(span, 2), engineeringUnit),
            EngineeringParameterValue("adc_siemens", "Siemens Ham ADC (0..27648)", siemensRaw.toDouble(), "$siemensRaw"),
            EngineeringParameterValue("diag", "NAMUR NE 43 Teşhis", displayValue = namurStatus)
        )
        if (loopResistanceOhms != null) {
            val dropAt20Ma = 0.020 * loopResistanceOhms
            results.add(EngineeringParameterValue("v_drop", "20 mA Döngü Gerilim Düşümü", dropAt20Ma, fmt(dropAt20Ma, 2), "V"))
            if (dropAt20Ma > 12.0) {
                warnings.add("DİKKAT: 20 mA akımda hat + giriş direnci düşümü (${fmt(dropAt20Ma, 1)} V) yüksek; 24 V DC kaynak + transmitter min. çalışma gerilimini (genelde ≥ 10–12 V) doğrulayın.")
            }
        }

        return AutomationCalculationResult(
            moduleKey = "auto_4_20_ma",
            titleTr = "4-20 mA Sinyal Hesaplama",
            isValid = true,
            primaryLabel = if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) "Fiziksel Ölçüm Değeri" else "Gereken Çıkış Akımı",
            primaryValue = if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) fmt(physicalVal, 3) else fmt(currentMa, 3),
            primaryUnit = if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) engineeringUnit else "mA",
            inputs = listOf(
                EngineeringParameterValue("dir", "Hesap Yönü", displayValue = direction.labelTr),
                EngineeringParameterValue("rng", "Ölçüm Aralığı (Min..Max)", displayValue = "${fmt(rangeMin, 2)} .. ${fmt(rangeMax, 2)} $engineeringUnit"),
                EngineeringParameterValue("in", "Girdi", inputSignalOrValue, fmt(inputSignalOrValue, 3), if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) "mA" else engineeringUnit)
            ),
            results = results,
            formulas = listOf(
                EngineeringFormulaInfo("4–20 mA Doğrusal Ölçekleme", "Y = Y_min + ((I - 4) / 16) × (Y_max - Y_min)", "Canlı sıfır (Live Zero = 4 mA) standart döngüsü", "NAMUR_NE43"),
                EngineeringFormulaInfo("Yüzde Oranı", "% = ((I - 4) / 16) × 100", "4 mA = %0, 12 mA = %50, 20 mA = %100", "IEC_61131_3")
            ),
            steps = listOf(
                "Span = ${fmt(rangeMax, 2)} - ${fmt(rangeMin, 2)} = ${fmt(span, 2)} $engineeringUnit",
                "I = ${fmt(currentMa, 3)} mA ↔ %${fmt(pct, 2)} ↔ Y = ${fmt(physicalVal, 3)} $engineeringUnit"
            ),
            standardReferences = listOf("NAMUR_NE43", "IEC_61131_3"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "${fmt(currentMa, 3)} mA akımı, [${fmt(rangeMin, 2)}..${fmt(rangeMax, 2)}] $engineeringUnit aralığında %${fmt(pct, 2)} oranına ve ${fmt(physicalVal, 3)} $engineeringUnit değerine karşılık gelir ($namurStatus)."
        )
    }

    // =========================================================================
    // 3. 0-10 V SİNYAL HESAPLAMA
    // =========================================================================
    fun calculate0To10V(
        direction: AnalogDirection,
        inputVoltageOrValue: Double,
        rangeMin: Double,
        rangeMax: Double,
        engineeringUnit: String = "rpm"
    ): AutomationCalculationResult {
        val errors = mutableListOf<String>()
        if (!rangeMin.isFinite() || !rangeMax.isFinite() || rangeMax <= rangeMin) {
            errors.add("Ölçüm aralığı üst sınırı (Max), alt sınırdan (Min) büyük olmalıdır.")
        }
        if (!inputVoltageOrValue.isFinite()) {
            errors.add("Geçerli bir sayısal girdi girilmelidir.")
        }
        if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL && (inputVoltageOrValue < 0.0 || inputVoltageOrValue > 12.0)) {
            errors.add("0–10 V giriş gerilimi [0, 12] V aralığında olmalıdır.")
        }
        if (errors.isNotEmpty()) {
            return errorResult("auto_0_10_v", "0-10 V Sinyal Hesaplama", errors, listOf("IEC_61131_3"))
        }

        val span = rangeMax - rangeMin
        val voltageV: Double
        val physicalVal: Double
        val pct: Double

        if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) {
            voltageV = inputVoltageOrValue
            pct = (voltageV / 10.0) * 100.0
            physicalVal = rangeMin + (voltageV / 10.0) * span
        } else {
            physicalVal = inputVoltageOrValue
            pct = ((physicalVal - rangeMin) / span) * 100.0
            voltageV = (pct / 100.0) * 10.0
        }

        val siemensRaw = ((pct / 100.0) * 27648.0).toInt()
        val adc12 = ((pct / 100.0) * 4095.0).toInt()
        val warnings = mutableListOf(
            "0–10 V sinyali kablo direnci ve EMI gürültüsüne duyarlıdır; uzun mesafelerde blendajlı kablo veya 4–20 mA tercih edilmelidir.",
            "Canlı sıfır (Live Zero) bulunmadığı için 0.0 V değeri hem '0' ölçümünü hem de kopuk kabloyu temsil edebilir."
        )
        if (voltageV > 10.0 || voltageV < 0.0) {
            warnings.add("UYARI: Sinyal (${fmt(voltageV, 2)} V) standart 0–10 V sınırını aşıyor; PLC analog kartı taşma (overflow) verebilir.")
        }

        return AutomationCalculationResult(
            moduleKey = "auto_0_10_v",
            titleTr = "0-10 V Sinyal Hesaplama",
            isValid = true,
            primaryLabel = if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) "Ölçeklendirilmiş Değer" else "Gereken Sinyal Gerilimi",
            primaryValue = if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) fmt(physicalVal, 3) else fmt(voltageV, 3),
            primaryUnit = if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) engineeringUnit else "V",
            inputs = listOf(
                EngineeringParameterValue("dir", "Hesap Yönü", displayValue = direction.labelTr),
                EngineeringParameterValue("rng", "Ölçüm Aralığı", displayValue = "${fmt(rangeMin, 2)} .. ${fmt(rangeMax, 2)} $engineeringUnit"),
                EngineeringParameterValue("in", "Girdi", inputVoltageOrValue, fmt(inputVoltageOrValue, 3), if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) "V" else engineeringUnit)
            ),
            results = listOf(
                EngineeringParameterValue("v_sig", "Sinyal Gerilimi (U)", voltageV, fmt(voltageV, 3), "V"),
                EngineeringParameterValue("phys", "Ölçekli Fiziksel Değer (Y)", physicalVal, fmt(physicalVal, 3), engineeringUnit),
                EngineeringParameterValue("pct", "Sinyal Yüzdesi (%)", pct, "%${fmt(pct, 2)}"),
                EngineeringParameterValue("raw_s7", "Siemens Ham Değer (0..27648)", siemensRaw.toDouble(), "$siemensRaw"),
                EngineeringParameterValue("raw_12", "12-Bit ADC (0..4095)", adc12.toDouble(), "$adc12")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("0–10 V Doğrusal Ölçekleme", "Y = Y_min + (U / 10) × (Y_max - Y_min)", "10 V = %100 tam skala", "IEC_61131_3"),
                EngineeringFormulaInfo("Sinyal Yüzdesi", "% = (U / 10) × 100", "Oransal gerilim sinyali", "IEC_61131_3")
            ),
            steps = listOf(
                "U = ${fmt(voltageV, 3)} V → % = ${fmt(pct, 2)}%",
                "Y = ${fmt(rangeMin, 2)} + (${fmt(voltageV, 3)}/10) × ${fmt(span, 2)} = ${fmt(physicalVal, 3)} $engineeringUnit"
            ),
            standardReferences = listOf("IEC_61131_3"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "${fmt(voltageV, 3)} V gerilimi %${fmt(pct, 2)} seviyesinde olup ${fmt(physicalVal, 3)} $engineeringUnit fiziksel büyüklüğüne eşittir."
        )
    }

    // =========================================================================
    // 4. PID KONTROL HESAPLAMA (YALNIZCA HESAPLAMA VE SİMÜLASYON)
    // =========================================================================
    fun calculatePidControl(
        setpoint: Double,
        measuredValue: Double,
        kp: Double,
        ki: Double,
        kd: Double,
        timeStepSec: Double,
        previousError: Double = 0.0,
        accumulatedIntegral: Double = 0.0,
        minOutputPct: Double = 0.0,
        maxOutputPct: Double = 100.0
    ): AutomationCalculationResult {
        val errors = mutableListOf<String>()
        if (!setpoint.isFinite() || !measuredValue.isFinite()) errors.add("Set değeri (SP) ve ölçülen değer (PV) geçerli sayı olmalıdır.")
        if (!kp.isFinite() || kp < 0.0) errors.add("Oransal kazanç (Kp) negatif olamaz.")
        if (!ki.isFinite() || ki < 0.0) errors.add("İntegral kazancı (Ki) negatif olamaz.")
        if (!kd.isFinite() || kd < 0.0) errors.add("Türev kazancı (Kd) negatif olamaz.")
        if (!timeStepSec.isFinite() || timeStepSec <= 0.0) errors.add("Zaman adımı (Δt) > 0 saniye olmalıdır.")
        if (!previousError.isFinite() || !accumulatedIntegral.isFinite()) errors.add("Önceki hata ve integral toplamı geçerli sayı olmalıdır.")
        if (!minOutputPct.isFinite() || !maxOutputPct.isFinite() || maxOutputPct <= minOutputPct) {
            errors.add("Çıkış üst sınırı alt sınırdan büyük olmalıdır.")
        }
        if (errors.isNotEmpty()) {
            return errorResult("auto_pid_control", "PID Kontrol Hesaplama", errors, listOf("IEC_61131_3"))
        }

        val currentError = setpoint - measuredValue
        val pTerm = kp * currentError
        val updatedIntegral = accumulatedIntegral + currentError * timeStepSec
        val iTerm = ki * updatedIntegral
        val dTerm = kd * ((currentError - previousError) / timeStepSec)
        val rawOutput = pTerm + iTerm + dTerm
        val clampedOutput = rawOutput.coerceIn(minOutputPct, maxOutputPct)
        val isSaturated = rawOutput != clampedOutput

        // Basit 5 adımlı kapalı çevrim matematiksel simülasyon önizlemesi (1. mertebe proses modeli: τ = max(2*Δt, 2.0 s), K_plant = 1.0)
        val simTau = maxOf(2.0 * timeStepSec, 2.0)
        var simPv = measuredValue
        var simIntegral = accumulatedIntegral
        var simPrevErr = previousError
        val simTrace = buildList {
            for (stepIdx in 1..5) {
                val err = setpoint - simPv
                simIntegral += err * timeStepSec
                val u = (kp * err + ki * simIntegral + kd * ((err - simPrevErr) / timeStepSec))
                    .coerceIn(minOutputPct, maxOutputPct)
                simPv += ((u * (setpoint.coerceAtLeast(1.0) / 100.0) - simPv) / simTau) * timeStepSec
                simPrevErr = err
                add("Adım $stepIdx (t=${fmt(stepIdx * timeStepSec, 2)}s): u=%${fmt(u, 1)}, sim_PV=${fmt(simPv, 2)}")
            }
        }

        val warnings = mutableListOf(
            "ÖNEMLİ UYARI: Bu araç gerçek zamanlı bir PLC/PID kontrol cihazı DEĞİLDİR; yalnızca çevrimdışı ayrık PID hesaplama ve matematiksel simülasyon yapar.",
            "Saha devreye alımında anti-windup (integral sarma koruması), türev filtresi ve proses güvenliği kilitleri PLC tarafında uygulanmalıdır."
        )
        if (isSaturated) {
            warnings.add("Çıkış doyuma ulaştı: Ham toplam (${fmt(rawOutput, 2)}) [${fmt(minOutputPct, 0)}..${fmt(maxOutputPct, 0)}] sınırına kırpıldı.")
        }

        return AutomationCalculationResult(
            moduleKey = "auto_pid_control",
            titleTr = "PID Kontrol Hesaplama (Simülasyon)",
            isValid = true,
            primaryLabel = "Kontrol Çıkışı (u)",
            primaryValue = fmt(clampedOutput, 2),
            primaryUnit = "%",
            inputs = listOf(
                EngineeringParameterValue("sp_pv", "Set (SP) / Ölçülen (PV)", displayValue = "${fmt(setpoint, 2)} / ${fmt(measuredValue, 2)}"),
                EngineeringParameterValue("gains", "PID Parametreleri", displayValue = "Kp=${fmt(kp, 3)}, Ki=${fmt(ki, 3)}, Kd=${fmt(kd, 3)}"),
                EngineeringParameterValue("dt", "Zaman Adımı (Δt)", timeStepSec, fmt(timeStepSec, 3), "s")
            ),
            results = listOf(
                EngineeringParameterValue("err", "Anlık Hata (e = SP - PV)", currentError, fmt(currentError, 3)),
                EngineeringParameterValue("p_term", "Oransal Bileşen (P)", pTerm, fmt(pTerm, 3)),
                EngineeringParameterValue("i_term", "İntegral Bileşen (I)", iTerm, fmt(iTerm, 3)),
                EngineeringParameterValue("d_term", "Türev Bileşen (D)", dTerm, fmt(dTerm, 3)),
                EngineeringParameterValue("u_raw", "Ham PID Toplamı", rawOutput, fmt(rawOutput, 3), "%"),
                EngineeringParameterValue("u_out", "Sınırlı Kontrol Çıkışı (u)", clampedOutput, fmt(clampedOutput, 2), "%"),
                EngineeringParameterValue("sim_mode", "Çalışma Modu", displayValue = "Yalnızca Hesaplama & Simülasyon (Donanım Bağlı Değil)")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Ayrık PID Denklemi", "u(k) = Kp·e(k) + Ki·Σ(e·Δt) + Kd·(e(k) - e(k-1))/Δt", "e(k) = SP - PV", "IEC_61131_3")
            ),
            steps = listOf(
                "e = ${fmt(setpoint, 2)} - ${fmt(measuredValue, 2)} = ${fmt(currentError, 3)}",
                "P = ${fmt(pTerm, 3)}, I = ${fmt(iTerm, 3)}, D = ${fmt(dTerm, 3)} → Ham u = ${fmt(rawOutput, 3)}%",
                "Sınırlı u = ${fmt(clampedOutput, 2)}%"
            ) + simTrace,
            standardReferences = listOf("IEC_61131_3"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "Hata e=${fmt(currentError, 3)} için hesaplanan ayrık PID kontrol çıkışı %${fmt(clampedOutput, 2)} olup, 5 adımlı matematiksel model izi oluşturulmuştur."
        )
    }

    // =========================================================================
    // 5. SENSÖR ÖLÇEKLENDİRME (PNP/NPN + ANALOG ADC)
    // =========================================================================
    fun calculateSensorScaling(
        signalKind: SensorSignalKind,
        adcResolution: PlcAdcResolution,
        rawOrSwitchInput: Double,
        physicalMin: Double,
        physicalMax: Double,
        physicalUnit: String = "mm",
        switchingFreqHz: Double = 100.0,
        plcScanTimeMs: Double = 5.0
    ): AutomationCalculationResult {
        val errors = mutableListOf<String>()
        if (!rawOrSwitchInput.isFinite()) errors.add("Girdi değeri geçerli bir sayı olmalıdır.")
        if (signalKind == SensorSignalKind.ANALOG_4_20_MA || signalKind == SensorSignalKind.ANALOG_0_10_V) {
            if (!physicalMax.isFinite() || !physicalMin.isFinite() || physicalMax <= physicalMin) {
                errors.add("Fiziksel ölçek üst sınırı (Max), alt sınırdan (Min) büyük olmalıdır.")
            }
            if (rawOrSwitchInput < 0.0 || rawOrSwitchInput > adcResolution.maxRaw.toDouble()) {
                errors.add("Ham ADC sayıcı değeri [0, ${adcResolution.maxRaw}] aralığında olmalıdır.")
            }
        } else {
            if (!switchingFreqHz.isFinite() || switchingFreqHz <= 0.0) errors.add("Anahtarlama frekansı > 0 Hz olmalıdır.")
            if (!plcScanTimeMs.isFinite() || plcScanTimeMs <= 0.0) errors.add("PLC tarama süresi > 0 ms olmalıdır.")
        }
        if (errors.isNotEmpty()) {
            return errorResult("auto_sensor_scaling", "Sensör Ölçeklendirme", errors, listOf("IEC_61131_3"))
        }

        if (signalKind == SensorSignalKind.DIGITAL_PNP || signalKind == SensorSignalKind.DIGITAL_NPN) {
            val isPnp = signalKind == SensorSignalKind.DIGITAL_PNP
            val periodMs = 1000.0 / switchingFreqHz
            val minRequiredScanMs = periodMs / 2.0 // Nyquist: 1 darbe kaçırılmaması için yarı periyot
            val scanAdequate = plcScanTimeMs <= minRequiredScanMs
            val wiringNote = if (isPnp) {
                "PNP (Sourcing): Kahverengi +24V, Mavi 0V, Siyah Sinyal → PLC Sinking (M ortak) DI girişine bağlanır."
            } else {
                "NPN (Sinking): Kahverengi +24V, Mavi 0V, Siyah Sinyal → PLC Sourcing (+24V ortak) DI girişine bağlanır."
            }

            return AutomationCalculationResult(
                moduleKey = "auto_sensor_scaling",
                titleTr = "Sensör Ölçeklendirme (Dijital PNP/NPN)",
                isValid = true,
                primaryLabel = "PLC Tarama / Frekans Uygunluğu",
                primaryValue = if (scanAdequate) "UYGUN (Nyquist OK)" else "YETERSİZ (HSC Gerekli)",
                primaryUnit = "",
                inputs = listOf(
                    EngineeringParameterValue("kind", "Sensör Tipi", displayValue = signalKind.labelTr),
                    EngineeringParameterValue("f", "Anahtarlama Frekansı", switchingFreqHz, fmt(switchingFreqHz, 1), "Hz"),
                    EngineeringParameterValue("scan", "PLC Tarama Süresi", plcScanTimeMs, fmt(plcScanTimeMs, 2), "ms")
                ),
                results = listOf(
                    EngineeringParameterValue("wiring", "Bağlantı Topolojisi", displayValue = wiringNote),
                    EngineeringParameterValue("period", "Sinyal Periyodu (T = 1/f)", periodMs, fmt(periodMs, 3), "ms"),
                    EngineeringParameterValue("max_scan", "Maks. Güvenli PLC Tarama Süresi (T/2)", minRequiredScanMs, fmt(minRequiredScanMs, 3), "ms"),
                    EngineeringParameterValue("status", "Algılama Durumu", displayValue = if (scanAdequate) "Standart DI okuma yeterli" else "Standart tarama darbe kaçırır; HSC hızlı sayıcı veya kesme (Interrupt) kullanın")
                ),
                formulas = listOf(
                    EngineeringFormulaInfo("Nyquist Tarama Kuralı", "t_scan ≤ T_sinyal / 2 = 500 / f_sensör (ms)", "%50 görev döngüsü varsayımı", "IEC_61131_3")
                ),
                steps = listOf(
                    "T_sinyal = 1000 / ${fmt(switchingFreqHz, 1)} = ${fmt(periodMs, 3)} ms",
                    "Maks. tarama sınırı = ${fmt(minRequiredScanMs, 3)} ms vs Mevcut ${fmt(plcScanTimeMs, 2)} ms"
                ),
                standardReferences = listOf("IEC_61131_3"),
                assumptionsAndWarnings = listOf(
                    wiringNote,
                    "Darbe süresi asimetrikse (görev döngüsü < %50) en kısa ON süresinin yarısı baz alınmalıdır."
                ),
                technicalExplanationTr = "${signalKind.labelTr} için ${fmt(switchingFreqHz, 1)} Hz frekansında darbe kaçırmadan algılama için tarama süresi ≤ ${fmt(minRequiredScanMs, 2)} ms olmalıdır."
            )
        }

        // Analog ADC Ölçekleme
        val spanRaw = (adcResolution.maxRaw - adcResolution.minRaw).toDouble()
        val ratio = (rawOrSwitchInput - adcResolution.minRaw) / spanRaw
        val scaledVal = physicalMin + ratio * (physicalMax - physicalMin)
        val resPerBit = (physicalMax - physicalMin) / spanRaw
        val pct = ratio * 100.0
        val equivSignal = if (signalKind == SensorSignalKind.ANALOG_4_20_MA) {
            "${fmt(4.0 + ratio * 16.0, 3)} mA"
        } else {
            "${fmt(ratio * 10.0, 3)} V"
        }

        return AutomationCalculationResult(
            moduleKey = "auto_sensor_scaling",
            titleTr = "Sensör Ölçeklendirme (Analog ADC)",
            isValid = true,
            primaryLabel = "Ölçekli Fiziksel Değer",
            primaryValue = fmt(scaledVal, 3),
            primaryUnit = physicalUnit,
            inputs = listOf(
                EngineeringParameterValue("kind", "Sensör Sinyali", displayValue = signalKind.labelTr),
                EngineeringParameterValue("adc", "PLC ADC Çözünürlüğü", displayValue = adcResolution.labelTr),
                EngineeringParameterValue("raw", "Ham ADC Sayısı", rawOrSwitchInput, fmt(rawOrSwitchInput, 0)),
                EngineeringParameterValue("rng", "Fiziksel Aralık", displayValue = "${fmt(physicalMin, 2)} .. ${fmt(physicalMax, 2)} $physicalUnit")
            ),
            results = listOf(
                EngineeringParameterValue("val", "Ölçekli Değer", scaledVal, fmt(scaledVal, 3), physicalUnit),
                EngineeringParameterValue("pct", "Ölçek Yüzdesi", pct, "%${fmt(pct, 2)}"),
                EngineeringParameterValue("sig_eq", "Karşılık Gelen Analog Sinyal", displayValue = equivSignal),
                EngineeringParameterValue("res", "Adım Başına Çözünürlük", resPerBit, fmt(resPerBit, 5), "$physicalUnit/sayım")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("PLC Doğrusal Ölçekleme (NORM_X / SCALE_X)", "Y = Y_min + ((RAW - RAW_min)/(RAW_max - RAW_min)) × (Y_max - Y_min)", adcResolution.labelTr, "IEC_61131_3")
            ),
            steps = listOf(
                "Normalize oran = ${fmt(rawOrSwitchInput, 0)} / ${adcResolution.maxRaw} = ${fmt(ratio, 5)}",
                "Y = ${fmt(scaledVal, 3)} $physicalUnit (1 adım = ${fmt(resPerBit, 5)} $physicalUnit)"
            ),
            standardReferences = listOf("IEC_61131_3"),
            assumptionsAndWarnings = listOf(
                "Sensör lineer kabul edilmiştir; termokupl/PT100 gibi doğrusal olmayan sensörlerde PLC linearized kart veya polinomial tablo kullanın."
            ),
            technicalExplanationTr = "Ham ADC=${fmt(rawOrSwitchInput, 0)} değeri, ${adcResolution.labelTr} ölçeğinde %${fmt(pct, 2)} ($equivSignal) ve ${fmt(scaledVal, 3)} $physicalUnit olarak hesaplanmıştır."
        )
    }
}
