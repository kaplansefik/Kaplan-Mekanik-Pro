package com.example.domain.automation

import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringParameterValue
import java.util.Locale
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sqrt

/**
 * P3 Otomasyon ve Kontrol Mühendisliği Hesaplama Motoru – Bölüm 2 (Araç 6..10):
 * 6. Motor Sürücü (VFD) Hesaplama
 * 7. Encoder ve Devir Hesaplama
 * 8. Röle ve Kontaktör Seçim Yardımcısı
 * 9. Endüstriyel Haberleşme Araçları (Modbus RTU/TCP, RS-485, PROFINET, EtherNet/IP)
 * 10. Otomasyon Zamanlama Hesaplama (PLC Scan, Konveyör, TON/TOF)
 */
object AutomationCalculatorsMotionComm {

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
    // 6. MOTOR SÜRÜCÜ (VFD) HESAPLAMA
    // =========================================================================
    fun calculateMotorDrive(
        motorPowerKw: Double,
        motorVoltageVolts: Double,
        motorCurrentAmps: Double,
        ratedFreqHz: Double = 50.0,
        targetFreqHz: Double = 50.0,
        poleCount: Int = 4,
        loadProfile: VfdLoadProfile = VfdLoadProfile.CONSTANT_TORQUE,
        ambientTempC: Double = 40.0,
        altitudeMeters: Double = 500.0
    ): AutomationCalculationResult {
        val errors = mutableListOf<String>()
        if (!motorPowerKw.isFinite() || motorPowerKw <= 0.0) errors.add("Motor gücü > 0 kW olmalıdır.")
        if (!motorVoltageVolts.isFinite() || motorVoltageVolts <= 0.0) errors.add("Motor gerilimi > 0 V olmalıdır.")
        if (!motorCurrentAmps.isFinite() || motorCurrentAmps <= 0.0) errors.add("Motor nominal akımı > 0 A olmalıdır.")
        if (!ratedFreqHz.isFinite() || ratedFreqHz <= 0.0) errors.add("Anma frekansı > 0 Hz olmalıdır.")
        if (!targetFreqHz.isFinite() || targetFreqHz < 0.0) errors.add("Hedef frekans ≥ 0 Hz olmalıdır.")
        if (poleCount < 2 || poleCount % 2 != 0) errors.add("Kutup sayısı (2p) pozitif çift tam sayı olmalıdır.")
        if (!ambientTempC.isFinite() || ambientTempC < -20.0 || ambientTempC > 70.0) errors.add("Pano ortam sıcaklığı -20..70 °C olmalıdır.")
        if (!altitudeMeters.isFinite() || altitudeMeters < 0.0) errors.add("Rakım ≥ 0 m olmalıdır.")
        if (errors.isNotEmpty()) {
            return errorResult("auto_motor_drive", "Motor Sürücü (VFD) Hesaplama", errors, listOf("IEC_61800", "IEC_60034"))
        }

        // Ortam & rakım derating (IEC 61800 tipik: >40°C için %1.5/°C, >1000m için %1/100m)
        val tempDerating = if (ambientTempC > 40.0) (1.0 - (ambientTempC - 40.0) * 0.015).coerceAtLeast(0.5) else 1.0
        val altDerating = if (altitudeMeters > 1000.0) (1.0 - ((altitudeMeters - 1000.0) / 100.0) * 0.01).coerceAtLeast(0.6) else 1.0
        val totalDerating = tempDerating * altDerating

        val requiredContinuousVfdCurrent = (motorCurrentAmps * loadProfile.currentMarginFactor) / totalDerating
        val requiredVfdPowerRawKw = (motorPowerKw * loadProfile.currentMarginFactor) / totalDerating
        val recommendedStandardKw = AutomationReferenceTables.standardVfdRatingsKw.firstOrNull { it >= requiredVfdPowerRawKw }

        val syncRpmRated = (120.0 * ratedFreqHz) / poleCount
        val syncRpmTarget = (120.0 * targetFreqHz) / poleCount
        val vfRatio = motorVoltageVolts / ratedFreqHz
        val estimatedOutputVolts = (vfRatio * targetFreqHz).coerceAtMost(motorVoltageVolts)
        val apparentKva = (sqrt(3.0) * motorVoltageVolts * requiredContinuousVfdCurrent) / 1000.0
        val fieldWeakening = targetFreqHz > ratedFreqHz

        val warnings = mutableListOf(
            "KATALOG & UYGULAMA NOTU: Kesin VFD seçimi için üretici katalogları (ör. Siemens SINAMICS, ABB ACS, Schneider Altivar, Danfoss, Yaskawa) ile yük ataleti, rejeneratif frenleme direnci, motor kablosu uzunluğu (du/dt filtre), THDi ve EMC sınıfı dikkate alınmalıdır.",
            "Uygulama yük sınıfı: ${loadProfile.labelTr} → ${loadProfile.overloadNoteTr}."
        )
        if (fieldWeakening) {
            warnings.add("ALAN ZAYIFLAMA BÖLGESİ (${fmt(targetFreqHz, 1)} Hz > ${fmt(ratedFreqHz, 1)} Hz): Gerilim $motorVoltageVolts V değerinde sabit kalır; motor mil torku yaklaşık $ratedFreqHz/f oranında düşer.")
        } else if (targetFreqHz in 0.1..20.0) {
            warnings.add("DÜŞÜK FREKANS UYARISI (${fmt(targetFreqHz, 1)} Hz): Kendinden fanlı motorlarda soğutma azalır; harici cebri fan veya PTC termistör izleme önerilir.")
        }
        if (recommendedStandardKw == null) {
            warnings.add("Hesaplanan güç (${fmt(requiredVfdPowerRawKw, 1)} kW) standart 160 kW hızlı tabloyu aşıyor; modüler kabin tipi sürücü kataloğuna bakınız.")
        }

        return AutomationCalculationResult(
            moduleKey = "auto_motor_drive",
            titleTr = "Motor Sürücü (VFD) Hesaplama",
            isValid = true,
            primaryLabel = "Gereken Sürekli Sürücü Akımı / Önerilen Güç",
            primaryValue = "${fmt(requiredContinuousVfdCurrent, 2)} A (${recommendedStandardKw?.let { fmt(it, 2) } ?: ">160"} kW)",
            primaryUnit = "",
            inputs = listOf(
                EngineeringParameterValue("pm", "Motor Anma Gücü / Gerilimi", motorPowerKw, "${fmt(motorPowerKw, 2)} kW @ ${fmt(motorVoltageVolts, 0)} V"),
                EngineeringParameterValue("im", "Motor Anma Akımı (In)", motorCurrentAmps, fmt(motorCurrentAmps, 2), "A"),
                EngineeringParameterValue("freq", "Anma / Hedef Frekans", targetFreqHz, "${fmt(ratedFreqHz, 1)} Hz → ${fmt(targetFreqHz, 1)} Hz"),
                EngineeringParameterValue("prof", "Yük Rejimi & Çevre", displayValue = "${loadProfile.labelTr} (${fmt(ambientTempC, 0)} °C, ${fmt(altitudeMeters, 0)} m)")
            ),
            results = listOf(
                EngineeringParameterValue("i_vfd", "Gereken Sürekli Sürücü Akımı", requiredContinuousVfdCurrent, fmt(requiredContinuousVfdCurrent, 2), "A"),
                EngineeringParameterValue("p_vfd_req", "Gereken Güç Sınıfı (Derating Dahil)", requiredVfdPowerRawKw, fmt(requiredVfdPowerRawKw, 2), "kW"),
                EngineeringParameterValue("p_vfd_std", "Standart Üst Sürücü Kademesi", recommendedStandardKw, recommendedStandardKw?.let { "${fmt(it, 2)} kW" } ?: "Özel Kabin (>160 kW)"),
                EngineeringParameterValue("kva", "Görünür Kapasite (3~)", apparentKva, fmt(apparentKva, 2), "kVA"),
                EngineeringParameterValue("rpm_t", "Hedef Senkron Devir", syncRpmTarget, fmt(syncRpmTarget, 0), "rpm"),
                EngineeringParameterValue("vf", "V/f Oranı / Çıkış Gerilimi", vfRatio, "${fmt(vfRatio, 2)} V/Hz (~${fmt(estimatedOutputVolts, 0)} V)"),
                EngineeringParameterValue("derate", "Toplam Çevre Düşüm Faktörü", totalDerating, fmt(totalDerating, 3))
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Sürücü Akım Boyutlandırma", "I_VFD ≥ (I_motor × K_rejim) / (k_temp × k_alt)", "Sabit/Ağır tork ve çevre düşümü", "IEC_61800"),
                EngineeringFormulaInfo("Hedef Senkron Devir", "n_s = 120 × f_hedef / 2p", "Anma devri @ ${fmt(ratedFreqHz, 0)} Hz = ${fmt(syncRpmRated, 0)} rpm", "IEC_60034")
            ),
            steps = listOf(
                "Çevre düşümü: k_temp=${fmt(tempDerating, 3)}, k_alt=${fmt(altDerating, 3)} → toplam=${fmt(totalDerating, 3)}",
                "I_VFD = (${fmt(motorCurrentAmps, 2)} × ${fmt(loadProfile.currentMarginFactor, 2)}) / ${fmt(totalDerating, 3)} = ${fmt(requiredContinuousVfdCurrent, 2)} A",
                "Hedef hız = ${fmt(syncRpmTarget, 0)} rpm, tahmini çıkış gerilimi = ${fmt(estimatedOutputVolts, 0)} V"
            ),
            standardReferences = listOf("IEC_61800", "IEC_60034"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "${fmt(motorPowerKw, 2)} kW motor (${loadProfile.labelTr}) için ortam/rakım düzeltmeli gereken minimum VFD akımı ${fmt(requiredContinuousVfdCurrent, 2)} A olup, üretici katalog doğrulaması şarttır."
        )
    }

    // =========================================================================
    // 7. ENCODER VE DEVİR HESAPLAMA
    // =========================================================================
    fun calculateEncoderRpm(
        ppr: Int,
        rpmOrFrequencyInput: Double,
        isInputFrequencyHz: Boolean = false,
        quadratureMultiplier: Int = 4, // 1x or 4x A/B edge
        wheelDiameterOrLeadMm: Double? = null,
        isLeadScrewNotWheel: Boolean = false
    ): AutomationCalculationResult {
        val errors = mutableListOf<String>()
        if (ppr <= 0) errors.add("Encoder darbe sayısı (PPR) > 0 olmalıdır.")
        if (!rpmOrFrequencyInput.isFinite() || rpmOrFrequencyInput < 0.0) {
            errors.add("Devir (rpm) veya darbe frekansı (Hz) negatif olamaz.")
        }
        if (quadratureMultiplier !in listOf(1, 2, 4)) errors.add("Kuadratür çarpanı 1, 2 veya 4 olmalıdır.")
        if (wheelDiameterOrLeadMm != null && (!wheelDiameterOrLeadMm.isFinite() || wheelDiameterOrLeadMm <= 0.0)) {
            errors.add("Çap / hatve değeri > 0 mm olmalıdır.")
        }
        if (errors.isNotEmpty()) {
            return errorResult("auto_encoder_rpm", "Encoder ve Devir Hesaplama", errors, listOf("IEC_61131_3"))
        }

        val rpm: Double
        val channelFreqHz: Double
        if (isInputFrequencyHz) {
            channelFreqHz = rpmOrFrequencyInput
            rpm = (channelFreqHz * 60.0) / ppr
        } else {
            rpm = rpmOrFrequencyInput
            channelFreqHz = (ppr * rpm) / 60.0
        }

        val effectiveCountsPerRev = ppr.toDouble() * quadratureMultiplier
        val effectiveCountRateHz = channelFreqHz * quadratureMultiplier
        val angularResDeg = 360.0 / effectiveCountsPerRev
        val rps = rpm / 60.0

        val results = mutableListOf(
            EngineeringParameterValue("rpm", "Mil Devri (n)", rpm, fmt(rpm, 2), "rpm"),
            EngineeringParameterValue("f_ch", "Tek Kanal Darbe Frekansı (f_A)", channelFreqHz, fmt(channelFreqHz, 2), "Hz"),
            EngineeringParameterValue("f_eff", "${quadratureMultiplier}× Kuadratür Sayım Hızı", effectiveCountRateHz, fmt(effectiveCountRateHz, 2), "Hz"),
            EngineeringParameterValue("cpr", "Devir Başı Etkin Sayım", effectiveCountsPerRev, fmt(effectiveCountsPerRev, 0), "darbe/dev"),
            EngineeringParameterValue("ang", "Açısal Çözünürlük", angularResDeg, fmt(angularResDeg, 4), "°/darbe")
        )

        val steps = mutableListOf(
            "n = ${fmt(rpm, 2)} rpm (${fmt(rps, 3)} dev/s) ↔ f_A = ${fmt(channelFreqHz, 2)} Hz",
            "${quadratureMultiplier}× Kenar Çözme → ${fmt(effectiveCountRateHz, 2)} Hz (${fmt(angularResDeg, 4)}°/adım)"
        )

        if (wheelDiameterOrLeadMm != null) {
            val mmPerRev = if (isLeadScrewNotWheel) wheelDiameterOrLeadMm else PI * wheelDiameterOrLeadMm
            val linearSpeedMmS = mmPerRev * rps
            val linearSpeedMMin = (linearSpeedMmS * 60.0) / 1000.0
            val linearResMicron = (mmPerRev / effectiveCountsPerRev) * 1000.0
            results.add(EngineeringParameterValue("v_lin_ms", "Lineer Hız", linearSpeedMmS, fmt(linearSpeedMmS, 2), "mm/s"))
            results.add(EngineeringParameterValue("v_lin_mmin", "Lineer Hız (m/dk)", linearSpeedMMin, fmt(linearSpeedMMin, 2), "m/dk"))
            results.add(EngineeringParameterValue("lin_res", "Lineer Çözünürlük", linearResMicron, fmt(linearResMicron, 2), "μm/adım"))
            steps.add("Lineer = ${fmt(linearSpeedMmS, 2)} mm/s (${fmt(linearSpeedMMin, 2)} m/dk), Çözünürlük = ${fmt(linearResMicron, 2)} μm/adım")
        }

        val warnings = mutableListOf(
            "PLC yüksek hızlı sayıcı (HSC) girişinin maksimum kHz sınırını (${fmt(channelFreqHz / 1000.0, 2)} kHz kanal / ${fmt(effectiveCountRateHz / 1000.0, 2)} kHz ${quadratureMultiplier}× mod) mutlaka doğrulayın."
        )
        if (channelFreqHz > 100_000.0) {
            warnings.add("YÜKSEK FREKANS UYARISI (> 100 kHz): RS-422 Line Driver (diferansiyel A+/A-, B+/B-) çıkışı ve ekranlı twisted-pair kablo kullanılmalıdır; HTL Push-Pull uzun kabloda kenar bozulması yapar.")
        }

        return AutomationCalculationResult(
            moduleKey = "auto_encoder_rpm",
            titleTr = "Encoder ve Devir Hesaplama",
            isValid = true,
            primaryLabel = if (isInputFrequencyHz) "Hesaplanan Devir (n)" else "Tek Kanal Darbe Frekansı",
            primaryValue = if (isInputFrequencyHz) fmt(rpm, 2) else fmt(channelFreqHz, 2),
            primaryUnit = if (isInputFrequencyHz) "rpm" else "Hz",
            inputs = listOf(
                EngineeringParameterValue("ppr", "Encoder PPR", ppr.toDouble(), "$ppr PPR"),
                EngineeringParameterValue("quad", "Çözme Modu", quadratureMultiplier.toDouble(), "${quadratureMultiplier}× Kuadratür"),
                EngineeringParameterValue("in", if (isInputFrequencyHz) "Darbe Frekansı" else "Mil Devri", rpmOrFrequencyInput, fmt(rpmOrFrequencyInput, 2), if (isInputFrequencyHz) "Hz" else "rpm")
            ),
            results = results,
            formulas = listOf(
                EngineeringFormulaInfo("Encoder Frekansı", "f_A (Hz) = (PPR × n) / 60", "A ve B kanalları arasında 90° faz farkı", "IEC_61131_3"),
                EngineeringFormulaInfo("Kuadratür Sayım", "f_etkin = M × f_A  (M = 1, 2 veya 4)", "4× modda A ve B düşen/yükselen kenarlar sayılır", "IEC_61131_3")
            ),
            steps = steps,
            standardReferences = listOf("IEC_61131_3"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "$ppr PPR encoder ${fmt(rpm, 1)} rpm devrinde kanal başına ${fmt(channelFreqHz, 1)} Hz (${quadratureMultiplier}× modda ${fmt(effectiveCountRateHz, 1)} Hz) sinyal üretir."
        )
    }

    // =========================================================================
    // 8. RÖLE VE KONTAKTÖR SEÇİM YARDIMCISI
    // =========================================================================
    fun calculateRelayContactor(
        category: ContactorUtilizationCategory,
        loadCurrentAmps: Double,
        loadVoltageVolts: Double,
        coilVoltageText: String = "24V DC"
    ): AutomationCalculationResult {
        val errors = mutableListOf<String>()
        if (!loadCurrentAmps.isFinite() || loadCurrentAmps <= 0.0) errors.add("Yük akımı (Ie) > 0 A olmalıdır.")
        if (!loadVoltageVolts.isFinite() || loadVoltageVolts <= 0.0) errors.add("Yük gerilimi (Ue) > 0 V olmalıdır.")
        if (errors.isNotEmpty()) {
            return errorResult("auto_relay_contactor", "Röle ve Kontaktör Seçim Yardımcısı", errors, listOf("IEC_60947_4_1"))
        }

        val requiredDesignCurrent = loadCurrentAmps * category.safetyMultiplier
        val suggestedFrame = AutomationReferenceTables.standardContactorFramesA.firstOrNull { it >= requiredDesignCurrent }
        val deviceClass = if (loadCurrentAmps <= 10.0 && (category == ContactorUtilizationCategory.AC1 || category == ContactorUtilizationCategory.AC15 || category == ContactorUtilizationCategory.DC1)) {
            "Endüstriyel Arayüz / Güç Rölesi veya Mini Kontaktör"
        } else {
            "Endüstriyel Güç Kontaktörü (IEC 60947-4-1)"
        }

        val surgeNote = if (category.isInductive) {
            "Endüktif yük/bobin için DC tarafta ters paralel diyot (1N4007), AC tarafta RC snübber / varistör ark sönümleyici kullanın."
        } else {
            "Omik yükte ark enerjisi düşüktür; kategori anma değeri geçerlidir."
        }

        val warnings = mutableListOf(
            "KATALOG DOĞRULAMA UYARISI: Seçilen kademe genel IEC 60947-4-1 ön boyutlandırmasıdır. Üretici kataloğundan (ör. LC1D, 3RT2, AF serisi) gerçek kullanım ömrü eğrisi ve Tip 1 / Tip 2 kısa devre koordinasyonu doğrulanmalıdır.",
            surgeNote
        )
        if (suggestedFrame == null) {
            warnings.add("Hesaplanan tasarım akımı (${fmt(requiredDesignCurrent, 1)} A) standart 400 A kontaktör tablosunu aşıyor; yüksek akım baralı kontaktör veya şalter kullanın.")
        }

        return AutomationCalculationResult(
            moduleKey = "auto_relay_contactor",
            titleTr = "Röle ve Kontaktör Seçim Yardımcısı",
            isValid = true,
            primaryLabel = "Önerilen Min. Kontaktör / Röle Kademesi",
            primaryValue = suggestedFrame?.let { "${fmt(it, 0)} A (${category.code})" } ?: "> 400 A (${category.code})",
            primaryUnit = "",
            inputs = listOf(
                EngineeringParameterValue("cat", "IEC Kullanım Kategorisi", displayValue = category.labelTr),
                EngineeringParameterValue("ie_ue", "Yük Akımı / Gerilimi", loadCurrentAmps, "${fmt(loadCurrentAmps, 2)} A @ ${fmt(loadVoltageVolts, 0)} V"),
                EngineeringParameterValue("coil", "Bobin Beslemesi", displayValue = coilVoltageText)
            ),
            results = listOf(
                EngineeringParameterValue("cls", "Cihaz Sınıfı Önerisi", displayValue = deviceClass),
                EngineeringParameterValue("i_des", "Güvenlik Çarpanlı Tasarım Akımı", requiredDesignCurrent, fmt(requiredDesignCurrent, 2), "A"),
                EngineeringParameterValue("frame", "Standart Üst Anma Kademesi (Ie)", suggestedFrame, suggestedFrame?.let { "${fmt(it, 0)} A" } ?: "Özel (>400 A)"),
                EngineeringParameterValue("coil_note", "Bobin Seçimi", displayValue = "$coilVoltageText bobin + yardımcı kontak (1NO/1NC)"),
                EngineeringParameterValue("supp", "Ark & Geçici Gerilim Koruması", displayValue = surgeNote)
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Kategori Güvenlik Ölçütü", "I_katalog ≥ I_yük × K_kategori (K=${fmt(category.safetyMultiplier, 2)})", category.labelTr, "IEC_60947_4_1")
            ),
            steps = listOf(
                "I_tasarım = ${fmt(loadCurrentAmps, 2)} × ${fmt(category.safetyMultiplier, 2)} = ${fmt(requiredDesignCurrent, 2)} A",
                "Önerilen standart çerçeve = ${suggestedFrame?.let { "${fmt(it, 0)} A" } ?: ">400 A"}"
            ),
            standardReferences = listOf("IEC_60947_4_1"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "${category.code} yük kategorisinde ${fmt(loadCurrentAmps, 2)} A akım için en az ${suggestedFrame?.let { "${fmt(it, 0)} A" } ?: ">400 A"} ($coilVoltageText bobinli) $deviceClass ön seçimi önerilir."
        )
    }

    // =========================================================================
    // 9. ENDÜSTRİYEL HABERLEŞME ARAÇLARI (ÇEVRİMDIŞI PAKET & ADRESLEME)
    // =========================================================================
    fun calculateIndustrialComm(
        protocol: IndustrialProtocolType,
        slaveOrUnitId: Int = 1,
        modbusFunction: ModbusFunctionOption = ModbusFunctionOption.READ_HOLDING,
        zeroBasedAddress: Int = 100,
        quantityOrValue: Int = 2,
        baudRateBps: Int = 9600,
        updateCycleMs: Double = 4.0,
        watchdogMultiplier: Int = 3
    ): AutomationCalculationResult {
        val errors = mutableListOf<String>()
        if (protocol == IndustrialProtocolType.MODBUS_RTU || protocol == IndustrialProtocolType.MODBUS_TCP) {
            if (slaveOrUnitId !in 1..247) errors.add("Modbus Slave / Unit ID 1..247 aralığında olmalıdır.")
            if (zeroBasedAddress !in 0..65535) errors.add("Yazmaç adresi 0..65535 aralığında olmalıdır.")
            if (quantityOrValue !in 0..65535) errors.add("Adet / Değer 0..65535 aralığında olmalıdır.")
            if ((modbusFunction == ModbusFunctionOption.READ_HOLDING || modbusFunction == ModbusFunctionOption.READ_COILS) && quantityOrValue < 1) {
                errors.add("Okuma fonksiyonlarında adet ≥ 1 olmalıdır.")
            }
        }
        if (baudRateBps <= 0) errors.add("Baud hızı > 0 bps olmalıdır.")
        if (!updateCycleMs.isFinite() || updateCycleMs <= 0.0) errors.add("Güncelleme çevrim süresi > 0 ms olmalıdır.")
        if (watchdogMultiplier < 1) errors.add("Watchdog çarpanı ≥ 1 olmalıdır.")
        if (errors.isNotEmpty()) {
            return errorResult("auto_industrial_comm", "Endüstriyel Haberleşme Araçları", errors, listOf("IEC_61158", "TIA_EIA_485"))
        }

        val results = mutableListOf<EngineeringParameterValue>()
        val steps = mutableListOf<String>()
        val warnings = mutableListOf(
            "DONANIM BAĞLANTI UYARISI: Bu araç çevrimdışı protokol rehberi, adresleme ve örnek paket üreticisidir; gerçek sahadaki PLC/RTU cihazıyla iletişim KURULMAMIŞTIR ve canlı test sonucu olarak değerlendirilemez."
        )

        val primaryLabel: String
        val primaryValue: String

        when (protocol) {
            IndustrialProtocolType.MODBUS_RTU -> {
                val pdu = byteArrayOf(
                    slaveOrUnitId.toByte(),
                    modbusFunction.codeInt.toByte(),
                    ((zeroBasedAddress ushr 8) and 0xFF).toByte(),
                    (zeroBasedAddress and 0xFF).toByte(),
                    ((quantityOrValue ushr 8) and 0xFF).toByte(),
                    (quantityOrValue and 0xFF).toByte()
                )
                val crc = AutomationReferenceTables.modbusCrc16(pdu)
                val crcLo = crc and 0xFF
                val crcHi = (crc ushr 8) and 0xFF
                val fullFrame = pdu + byteArrayOf(crcLo.toByte(), crcHi.toByte())
                val hexPacket = fullFrame.joinToString(" ") { String.format(Locale.US, "%02X", it.toInt() and 0xFF) }
                val modiconAddr = modbusFunction.modiconPrefix + zeroBasedAddress

                // 11 bit/byte (1 start, 8 data, 1 parity/stop, 1 stop) -> t_char = 11 / baud
                val charTimeMs = (11.0 / baudRateBps) * 1000.0
                val t35Ms = if (baudRateBps > 19200) 1.75 else 3.5 * charTimeMs
                val frameAirTimeMs = fullFrame.size * charTimeMs

                primaryLabel = "Modbus RTU Örnek Paket (CRC-16 Dahil)"
                primaryValue = hexPacket
                results.add(EngineeringParameterValue("pkt", "Örnek İstek Paketi (Hex)", displayValue = hexPacket))
                results.add(EngineeringParameterValue("crc", "Modbus CRC-16 (Lo-Hi)", displayValue = String.format(Locale.US, "0x%04X (Lo=%02X Hi=%02X)", crc, crcLo, crcHi)))
                results.add(EngineeringParameterValue("addr", "0-Tabanlı PDU / Modicon Adres", displayValue = "$zeroBasedAddress ↔ $modiconAddr"))
                results.add(EngineeringParameterValue("t35", "3.5 Karakter Sessiz Aralık (t3.5)", t35Ms, fmt(t35Ms, 3), "ms"))
                results.add(EngineeringParameterValue("air", "8 Byte İletim Süresi (${baudRateBps} bps)", frameAirTimeMs, fmt(frameAirTimeMs, 2), "ms"))
                steps.add("PDU = ${pdu.joinToString(" ") { String.format(Locale.US, "%02X", it.toInt() and 0xFF) }}")
                steps.add("CRC-16 (0xA001, Little-Endian) = ${String.format(Locale.US, "%02X %02X", crcLo, crcHi)}")
            }

            IndustrialProtocolType.MODBUS_TCP -> {
                val pdu = byteArrayOf(
                    slaveOrUnitId.toByte(),
                    modbusFunction.codeInt.toByte(),
                    ((zeroBasedAddress ushr 8) and 0xFF).toByte(),
                    (zeroBasedAddress and 0xFF).toByte(),
                    ((quantityOrValue ushr 8) and 0xFF).toByte(),
                    (quantityOrValue and 0xFF).toByte()
                )
                val mbap = byteArrayOf(0x00, 0x01, 0x00, 0x00, 0x00, 0x06) // Tx=1, Proto=0, Len=6
                val fullTcp = mbap + pdu
                val hexPacket = fullTcp.joinToString(" ") { String.format(Locale.US, "%02X", it.toInt() and 0xFF) }
                val modiconAddr = modbusFunction.modiconPrefix + zeroBasedAddress

                primaryLabel = "Modbus TCP (MBAP + PDU, Port 502)"
                primaryValue = hexPacket
                results.add(EngineeringParameterValue("pkt", "Örnek TCP Çerçevesi (Hex)", displayValue = hexPacket))
                results.add(EngineeringParameterValue("mbap", "MBAP Başlığı (6 Byte)", displayValue = "TxID=0001, Proto=0000, Len=0006, UnitID=${String.format(Locale.US, "%02X", slaveOrUnitId)}"))
                results.add(EngineeringParameterValue("addr", "PDU / Modicon Adres", displayValue = "$zeroBasedAddress ↔ $modiconAddr"))
                results.add(EngineeringParameterValue("port", "Varsayılan TCP Portu", 502.0, "502 (CRC yok; TCP checksum kullanır)"))
                steps.add("MBAP (6B) + UnitID(1B) + FC(${modbusFunction.codeHex}) + Addr/Val(4B) = 12 Byte")
            }

            IndustrialProtocolType.RS485 -> {
                val recommendedCable = "120 Ω empedanslı ekranlı bükümlü çift (Belden 3105A vb.), A/B/GND"
                val maxDistGuide = when {
                    baudRateBps <= 19200 -> "~1000–1200 m (kapasiteye bağlı)"
                    baudRateBps <= 115200 -> "~300–500 m"
                    else -> "< 100 m (yüksek hız)"
                }
                primaryLabel = "RS-485 Topoloji Özeti (${baudRateBps} bps)"
                primaryValue = "120 Ω Sonlandırma • $maxDistGuide"
                results.add(EngineeringParameterValue("bus", "Hat Topolojisi", displayValue = "Daisy-Chain (Yıldız bağlantı önerilmez; stub < 1 m)"))
                results.add(EngineeringParameterValue("term", "Hat Sonlandırma", displayValue = "Yalnızca en baştaki ve en sondaki iki uca 120 Ω direnç"))
                results.add(EngineeringParameterValue("bias", "Fail-Safe Polarizasyon", displayValue = "A(+) → +5V (560–680 Ω), B(-) → GND (560–680 Ω)"))
                results.add(EngineeringParameterValue("dist", "Tipik Mesafe Rehberi", displayValue = maxDistGuide))
                results.add(EngineeringParameterValue("cable", "Kablo Seçimi", displayValue = recommendedCable))
                steps.add("Baud=$baudRateBps bps → Tipik mesafe $maxDistGuide, standart 32 Unit-Load sınırı (1/8 UL entegrelerle 256 düğüm).")
            }

            IndustrialProtocolType.PROFINET -> {
                val watchdogMs = updateCycleMs * watchdogMultiplier
                primaryLabel = "PROFINET Watchdog Süresi"
                primaryValue = "${fmt(watchdogMs, 1)} ms"
                results.add(EngineeringParameterValue("layer", "Haberleşme Katmanı", displayValue = "Gerçek Zamanlı Ethernet Layer-2 (RT EtherType 0x8892)"))
                results.add(EngineeringParameterValue("id", "Cihaz Kimliği", displayValue = "Station Name (Device Name) + MAC + GSDML Dosyası"))
                results.add(EngineeringParameterValue("upd", "IO Güncelleme Döngüsü (T_update)", updateCycleMs, fmt(updateCycleMs, 2), "ms"))
                results.add(EngineeringParameterValue("wd", "Watchdog Zaman Aşımı ($watchdogMultiplier × T_update)", watchdogMs, fmt(watchdogMs, 2), "ms"))
                results.add(EngineeringParameterValue("ports", "PROFINET Portları", displayValue = "UDP 34962, 34963, 34964"))
                steps.add("Watchdog = $watchdogMultiplier × ${fmt(updateCycleMs, 2)} ms = ${fmt(watchdogMs, 2)} ms")
            }

            IndustrialProtocolType.ETHERNET_IP -> {
                val rpiMs = updateCycleMs
                val timeoutMs = rpiMs * watchdogMultiplier.coerceAtLeast(4)
                primaryLabel = "EtherNet/IP (CIP) RPI & Zaman Aşımı"
                primaryValue = "RPI=${fmt(rpiMs, 1)} ms (Timeout=${fmt(timeoutMs, 1)} ms)"
                results.add(EngineeringParameterValue("obj", "CIP Adresleme Modeli", displayValue = "Class / Instance / Attribute (Örn. Assembly Class 0x04)"))
                results.add(EngineeringParameterValue("ports", "TCP / UDP Portları", displayValue = "TCP 44818 (Explicit Mesaj) • UDP 2222 (Implicit Real-Time I/O)"))
                results.add(EngineeringParameterValue("rpi", "İstenen Paket Aralığı (RPI)", rpiMs, fmt(rpiMs, 2), "ms"))
                results.add(EngineeringParameterValue("to", "Bağlantı Zaman Aşımı (≥ 4×RPI)", timeoutMs, fmt(timeoutMs, 2), "ms"))
                results.add(EngineeringParameterValue("eds", "Cihaz Tanım Dosyası", displayValue = "Üretici EDS (Electronic Data Sheet) gerekir"))
                steps.add("RPI = ${fmt(rpiMs, 2)} ms → CIP IO zaman aşımı = ${fmt(timeoutMs, 2)} ms")
            }
        }

        return AutomationCalculationResult(
            moduleKey = "auto_industrial_comm",
            titleTr = "Endüstriyel Haberleşme (${protocol.labelTr})",
            isValid = true,
            primaryLabel = primaryLabel,
            primaryValue = primaryValue,
            primaryUnit = "",
            inputs = listOf(
                EngineeringParameterValue("proto", "Protokol", displayValue = protocol.labelTr),
                EngineeringParameterValue("phys", "Fiziksel / Port", displayValue = protocol.defaultPortOrPhysical)
            ),
            results = results,
            formulas = listOf(
                EngineeringFormulaInfo("Modbus CRC-16", "Polinom 0xA001, Başlangıç 0xFFFF (Lo Byte önce)", "RTU veri bütünlüğü doğrulama kodu", "IEC_61158"),
                EngineeringFormulaInfo("RS-485 & PROFINET", "t3.5 = 3.5 × (11 / Baud) | T_wd = Mult × T_update", "Çerçeve sonu ve gerçek zamanlı watchdog", "TIA_EIA_485")
            ),
            steps = steps,
            standardReferences = listOf("IEC_61158", "TIA_EIA_485"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "${protocol.labelTr} için çevrimdışı protokol parametreleri ve örnek çerçeve hesaplandı; gerçek cihaz bağlantısı simüle edilmedi."
        )
    }

    // =========================================================================
    // 10. OTOMASYON ZAMANLAMA HESAPLAMA
    // =========================================================================
    fun calculateAutomationTiming(
        plcScanTimeMs: Double,
        inputFilterMs: Double = 3.0,
        outputSwitchMs: Double = 5.0,
        conveyorSpeedMPerMin: Double = 30.0,
        partLengthMm: Double = 100.0,
        partPitchMm: Double = 250.0,
        timerSetpointSec: Double = 2.5
    ): AutomationCalculationResult {
        val errors = mutableListOf<String>()
        if (!plcScanTimeMs.isFinite() || plcScanTimeMs <= 0.0) errors.add("PLC tarama süresi (T_scan) > 0 ms olmalıdır.")
        if (!inputFilterMs.isFinite() || inputFilterMs < 0.0) errors.add("Giriş filtre süresi ≥ 0 ms olmalıdır.")
        if (!outputSwitchMs.isFinite() || outputSwitchMs < 0.0) errors.add("Çıkış anahtarlama gecikmesi ≥ 0 ms olmalıdır.")
        if (!conveyorSpeedMPerMin.isFinite() || conveyorSpeedMPerMin <= 0.0) errors.add("Konveyör hızı > 0 m/dk olmalıdır.")
        if (!partLengthMm.isFinite() || partLengthMm <= 0.0) errors.add("Parça boyu > 0 mm olmalıdır.")
        if (!partPitchMm.isFinite() || partPitchMm < partLengthMm) errors.add("Parça hatvesi (Pitch) ≥ Parça boyu olmalıdır.")
        if (!timerSetpointSec.isFinite() || timerSetpointSec < 0.0) errors.add("Zamanlayıcı süresi ≥ 0 s olmalıdır.")
        if (errors.isNotEmpty()) {
            return errorResult("auto_timing", "Otomasyon Zamanlama Hesaplama", errors, listOf("IEC_61131_3"))
        }

        // En kötü durum (Worst-case) PLC tepki süresi: t_in + 2*T_scan + t_out
        val worstCaseResponseMs = inputFilterMs + 2.0 * plcScanTimeMs + outputSwitchMs
        val bestCaseResponseMs = inputFilterMs + plcScanTimeMs + outputSwitchMs

        val speedMmPerMs = (conveyorSpeedMPerMin * 1000.0) / 60_000.0 // m/dk -> mm/ms
        val sensorPulseWidthMs = partLengthMm / speedMmPerMs
        val partCycleTimeMs = partPitchMm / speedMmPerMs
        val throughputPartsPerMin = 60_000.0 / partCycleTimeMs
        val positionOvershootMm = worstCaseResponseMs * speedMmPerMs
        val detectionSafe = sensorPulseWidthMs >= worstCaseResponseMs
        val timerMs = timerSetpointSec * 1000.0

        val warnings = mutableListOf<String>()
        if (!detectionSafe) {
            warnings.add("KAÇIRMA RİSKİ: Parça sensör tetikleme penceresi (${fmt(sensorPulseWidthMs, 1)} ms) en kötü durum PLC tepki süresinden (${fmt(worstCaseResponseMs, 1)} ms) kısa! Giriş filtresini düşürün veya hızlı kesme (Interrupt) kullanın.")
        } else {
            warnings.add("Algılama zamanlaması güvenli: Sensör darbe süresi (${fmt(sensorPulseWidthMs, 1)} ms) ≥ PLC en kötü tepki (${fmt(worstCaseResponseMs, 1)} ms).")
        }

        return AutomationCalculationResult(
            moduleKey = "auto_timing",
            titleTr = "Otomasyon Zamanlama Hesaplama",
            isValid = true,
            primaryLabel = "En Kötü Durum Sistem Tepkisi",
            primaryValue = fmt(worstCaseResponseMs, 2),
            primaryUnit = "ms",
            inputs = listOf(
                EngineeringParameterValue("scan", "PLC Tarama / Filtre / Çıkış", displayValue = "${fmt(plcScanTimeMs, 1)} / ${fmt(inputFilterMs, 1)} / ${fmt(outputSwitchMs, 1)} ms"),
                EngineeringParameterValue("conv", "Konveyör Hızı", conveyorSpeedMPerMin, fmt(conveyorSpeedMPerMin, 2), "m/dk"),
                EngineeringParameterValue("part", "Parça Boyu / Hatve", displayValue = "${fmt(partLengthMm, 1)} mm / ${fmt(partPitchMm, 1)} mm")
            ),
            results = listOf(
                EngineeringParameterValue("t_worst", "En Kötü Durum Tepki (t_in + 2·T_scan + t_out)", worstCaseResponseMs, fmt(worstCaseResponseMs, 2), "ms"),
                EngineeringParameterValue("t_best", "En İyi Durum Tepki (t_in + T_scan + t_out)", bestCaseResponseMs, fmt(bestCaseResponseMs, 2), "ms"),
                EngineeringParameterValue("pulse_w", "Sensör Tetikleme Süresi", sensorPulseWidthMs, fmt(sensorPulseWidthMs, 2), "ms"),
                EngineeringParameterValue("overshoot", "Tepki Gecikmesi Kayması", positionOvershootMm, fmt(positionOvershootMm, 2), "mm"),
                EngineeringParameterValue("takt", "Parça Çevrim / Hat Kapasitesi", throughputPartsPerMin, "${fmt(partCycleTimeMs, 1)} ms (${fmt(throughputPartsPerMin, 1)} adet/dk)"),
                EngineeringParameterValue("iec_t", "IEC TON/TOF Ayarı", timerMs, "T#${fmt(timerSetpointSec, 2)}s (${fmt(timerMs, 0)} ms)")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("PLC En Kötü Tepki Süresi", "t_max = t_filtre + 2 × T_tarama + t_çıkış", "Giriş değişiminin taramadan hemen sonra gelmesi durumu", "IEC_61131_3"),
                EngineeringFormulaInfo("Hat Hızı & Darbe Genişliği", "v(mm/ms) = v(m/dk)/60  |  t_darbe = L_parça / v", "Konveyör parça penceresi", "IEC_61131_3")
            ),
            steps = listOf(
                "t_max = ${fmt(inputFilterMs, 1)} + 2×${fmt(plcScanTimeMs, 1)} + ${fmt(outputSwitchMs, 1)} = ${fmt(worstCaseResponseMs, 2)} ms",
                "v = ${fmt(speedMmPerMs, 3)} mm/ms → Kayma = ${fmt(positionOvershootMm, 2)} mm, Hat = ${fmt(throughputPartsPerMin, 1)} parça/dk"
            ),
            standardReferences = listOf("IEC_61131_3"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "PLC en kötü tepki süresi ${fmt(worstCaseResponseMs, 2)} ms, hat kayması ${fmt(positionOvershootMm, 2)} mm ve konveyör kapasitesi ${fmt(throughputPartsPerMin, 1)} parça/dk hesaplanmıştır."
        )
    }
}
