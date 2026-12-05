package com.example.domain.electrical

import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringParameterValue
import java.util.Locale
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * P2 Elektrik ve Elektronik Mühendisliği Hesaplama Motoru – Bölüm 2 (Araç 6..10):
 * 6. Transformatör Hesaplama (IEC 60076-1)
 * 7. Sigorta ve Şalter Seçimi & Koruma Koordinasyonu (IEC 60898-1 / 60947-2 / 60364-4-43)
 * 8. Güç Faktörü ve Kompanzasyon Hesaplama (IEC 61921)
 * 9. Elektriksel Güç ve Enerji Hesaplama (DC / 1~ / 3~)
 * 10. Direnç ve Devre Hesaplama (Seri/Paralel/Gerilim Bölücü & İletken Direnci)
 */
object ElectricalCalculatorsPowerProtection {

    private fun fmt(value: Double, decimals: Int = 2): String =
        String.format(Locale.US, "%.${decimals}f", value)

    private fun errorResult(
        moduleKey: String,
        titleTr: String,
        errors: List<String>,
        standards: List<String>
    ) = ElectricalCalculationResult(
        moduleKey = moduleKey,
        titleTr = titleTr,
        isValid = false,
        validationErrors = errors,
        standardReferences = standards,
        assumptionsAndWarnings = listOf("Geçersiz veya eksik girdi nedeniyle hesaplama durduruldu.")
    )

    // =========================================================================
    // 6. TRANSFORMATÖR HESAPLAMA (IEC 60076-1)
    // =========================================================================
    fun calculateTransformer(
        primaryVoltageVolts: Double,
        secondaryVoltageVolts: Double,
        ratedPowerKva: Double,
        phaseSystem: ElectricalPhaseSystem = ElectricalPhaseSystem.THREE_PHASE,
        loadFactorBeta: Double = 1.0,
        cosPhi: Double = 0.85,
        noLoadLossP0Watts: Double = 0.0,
        loadLossPcuWatts: Double = 0.0,
        impedanceUkPercent: Double? = null
    ): ElectricalCalculationResult {
        val errors = mutableListOf<String>()
        if (!primaryVoltageVolts.isFinite() || primaryVoltageVolts <= 0.0) errors.add("Primer gerilim (U1) > 0 V olmalıdır.")
        if (!secondaryVoltageVolts.isFinite() || secondaryVoltageVolts <= 0.0) errors.add("Sekonder gerilim (U2) > 0 V olmalıdır.")
        if (!ratedPowerKva.isFinite() || ratedPowerKva <= 0.0) errors.add("Anma gücü (Sn) > 0 kVA olmalıdır.")
        if (!loadFactorBeta.isFinite() || loadFactorBeta <= 0.0 || loadFactorBeta > 1.5) errors.add("Yüklenme oranı (β) (0, 1.5] aralığında olmalıdır.")
        if (!cosPhi.isFinite() || cosPhi <= 0.0 || cosPhi > 1.0) errors.add("cosφ (0, 1] aralığında olmalıdır.")
        if (!noLoadLossP0Watts.isFinite() || noLoadLossP0Watts < 0.0) errors.add("Boşta kayıp (P0) negatif olamaz.")
        if (!loadLossPcuWatts.isFinite() || loadLossPcuWatts < 0.0) errors.add("Yükte kayıp (Pcu) negatif olamaz.")
        if (impedanceUkPercent != null && (!impedanceUkPercent.isFinite() || impedanceUkPercent <= 0.0 || impedanceUkPercent >= 100.0)) {
            errors.add("Kısa devre empedans gerilimi (uk%) 0 ile 100 arasında olmalıdır.")
        }
        if (errors.isNotEmpty()) {
            return errorResult("elec_transformer", "Transformatör Hesaplama", errors, listOf("IEC_60076"))
        }

        val phaseDivider = if (phaseSystem == ElectricalPhaseSystem.THREE_PHASE) sqrt(3.0) else 1.0
        val turnsRatio = primaryVoltageVolts / secondaryVoltageVolts
        val ratedI1 = (ratedPowerKva * 1000.0) / (phaseDivider * primaryVoltageVolts)
        val ratedI2 = (ratedPowerKva * 1000.0) / (phaseDivider * secondaryVoltageVolts)
        val operatingI1 = ratedI1 * loadFactorBeta
        val operatingI2 = ratedI2 * loadFactorBeta

        val activeOutputKw = ratedPowerKva * loadFactorBeta * cosPhi
        val totalLossKw = (noLoadLossP0Watts + loadFactorBeta * loadFactorBeta * loadLossPcuWatts) / 1000.0
        val efficiencyPct = (activeOutputKw / (activeOutputKw + totalLossKw)) * 100.0

        val shortCircuitSecKa: Double? = impedanceUkPercent?.let { uk ->
            (ratedI2 / (uk / 100.0)) / 1000.0
        }

        val results = mutableListOf(
            EngineeringParameterValue("ratio", "Dönüşüm Oranı (k = U1/U2)", turnsRatio, fmt(turnsRatio, 4)),
            EngineeringParameterValue("i1_n", "Anma Primer Akımı (I1n)", ratedI1, fmt(ratedI1, 2), "A"),
            EngineeringParameterValue("i2_n", "Anma Sekonder Akımı (I2n)", ratedI2, fmt(ratedI2, 2), "A"),
            EngineeringParameterValue("i2_op", "Çalışma Sekonder Akımı (β·I2n)", operatingI2, fmt(operatingI2, 2), "A"),
            EngineeringParameterValue("p_out", "Aktif Çıkış Gücü (P2)", activeOutputKw, fmt(activeOutputKw, 2), "kW"),
            EngineeringParameterValue("losses", "Toplam Kayıp (P0 + β²·Pcu)", totalLossKw, fmt(totalLossKw, 3), "kW"),
            EngineeringParameterValue("eff", "Verim (η)", efficiencyPct, "%${fmt(efficiencyPct, 2)}")
        )

        val warnings = mutableListOf<String>()
        if (noLoadLossP0Watts == 0.0 && loadLossPcuWatts == 0.0) {
            warnings.add("Kayıp verileri (P0 ve Pcu) 0 girildiği için verim ideal (%100) gösterilmiştir; gerçek katalog P0/Pcu değerlerini giriniz.")
        }
        if (shortCircuitSecKa != null) {
            results.add(
                EngineeringParameterValue("ik_sec", "Sekonder İdeal Kısa Devre Akımı (Ik)", shortCircuitSecKa, fmt(shortCircuitSecKa, 2), "kA")
            )
            warnings.add("Hesaplanan Ik değeri sonsuz baralı primer şebeke varsayımı ile teorik üst sınırdır; şalt cihazı seçiminde emniyetle kullanılmalıdır.")
        } else {
            results.add(
                EngineeringParameterValue("ik_sec", "Sekonder Kısa Devre Akımı (Ik)", displayValue = "Veri eksik (uk% girilmedi)")
            )
            warnings.add("Kısa devre empedansı (uk%) girilmediği için kısa devre akımı üretilmedi.")
        }

        return ElectricalCalculationResult(
            moduleKey = "elec_transformer",
            titleTr = "Transformatör Hesaplama",
            isValid = true,
            primaryLabel = "Anma Sekonder Akımı (I2n) / Oran",
            primaryValue = "${fmt(ratedI2, 1)} A (k=${fmt(turnsRatio, 2)})",
            primaryUnit = "",
            inputs = listOf(
                EngineeringParameterValue("sys", "Sistem", displayValue = phaseSystem.labelTr),
                EngineeringParameterValue("sn", "Anma Gücü (Sn)", ratedPowerKva, fmt(ratedPowerKva, 1), "kVA"),
                EngineeringParameterValue("u1_u2", "Gerilimler (U1 / U2)", displayValue = "${fmt(primaryVoltageVolts, 0)} V / ${fmt(secondaryVoltageVolts, 0)} V"),
                EngineeringParameterValue("beta_pf", "Yük (β) / cosφ", displayValue = "%${fmt(loadFactorBeta * 100.0, 0)} • cosφ=${fmt(cosPhi, 2)}"),
                EngineeringParameterValue("oper_i1", "Çalışma Primer Akımı", operatingI1, fmt(operatingI1, 2), "A")
            ),
            results = results,
            formulas = listOf(
                EngineeringFormulaInfo("Dönüşüm Oranı", "k = U1 / U2", "Primer-sekonder hat gerilimi oranı", "IEC_60076"),
                EngineeringFormulaInfo(
                    "Anma Akımları",
                    "I = Sn / (${if (phaseSystem == ElectricalPhaseSystem.THREE_PHASE) "√3 · U" else "U"})",
                    "Primer ve sekonder anma akımları",
                    "IEC_60076"
                ),
                EngineeringFormulaInfo("Transformatör Verimi", "η = (β·Sn·cosφ) / (β·Sn·cosφ + P0 + β²·Pcu)", "Yük kaybı karenin fonksiyonudur", "IEC_60076"),
                EngineeringFormulaInfo("İdeal Kısa Devre Akımı", "Ik = I2n / (uk% / 100)", "Sonsuz primer güç varsayımı altında", "IEC_60909")
            ),
            steps = listOf(
                "k = ${fmt(primaryVoltageVolts, 0)} / ${fmt(secondaryVoltageVolts, 0)} = ${fmt(turnsRatio, 4)}",
                "I1n = ${fmt(ratedI1, 2)} A, I2n = ${fmt(ratedI2, 2)} A",
                "η = %${fmt(efficiencyPct, 2)} (P_kayıp = ${fmt(totalLossKw, 3)} kW)"
            ),
            standardReferences = listOf("IEC_60076", "IEC_60038"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "${fmt(ratedPowerKva, 0)} kVA transformatörün dönüşüm oranı ${fmt(turnsRatio, 2)}, anma sekonder akımı ${fmt(ratedI2, 1)} A ve seçilen yükte verimi %${fmt(efficiencyPct, 2)} olarak hesaplanmıştır."
        )
    }

    // =========================================================================
    // 7. SİGORTA VE ŞALTER SEÇİMİ & KORUMA KOORDİNASYONU (IEC 60364-4-43 / 60898 / 60947-2)
    // =========================================================================
    fun calculateBreakerSelection(
        loadCurrentIbAmps: Double,
        deviceType: ProtectionDeviceType,
        cableAmpacityIzAmps: Double? = null,
        prospectiveShortCircuitKa: Double? = null,
        breakerBreakingCapacityIcuKa: Double? = null,
        explicitNominalRatingInAmps: Double? = null
    ): ElectricalCalculationResult {
        val errors = mutableListOf<String>()
        if (!loadCurrentIbAmps.isFinite() || loadCurrentIbAmps <= 0.0) {
            errors.add("Yük tasarım akımı (Ib) > 0 A olmalıdır.")
        }
        if (cableAmpacityIzAmps != null && (!cableAmpacityIzAmps.isFinite() || cableAmpacityIzAmps <= 0.0)) {
            errors.add("Kablo düzeltilmiş akım taşıma kapasitesi (Iz) > 0 A olmalıdır.")
        }
        if (prospectiveShortCircuitKa != null && (!prospectiveShortCircuitKa.isFinite() || prospectiveShortCircuitKa <= 0.0)) {
            errors.add("Nokta kısa devre akımı (Ik) > 0 kA olmalıdır.")
        }
        if (breakerBreakingCapacityIcuKa != null && (!breakerBreakingCapacityIcuKa.isFinite() || breakerBreakingCapacityIcuKa <= 0.0)) {
            errors.add("Kesme kapasitesi (Icu / Icn) > 0 kA olmalıdır.")
        }
        if (explicitNominalRatingInAmps != null && (!explicitNominalRatingInAmps.isFinite() || explicitNominalRatingInAmps <= 0.0)) {
            errors.add("Seçilen anma akımı (In) > 0 A olmalıdır.")
        }
        if (errors.isNotEmpty()) {
            return errorResult("elec_breaker_selection", "Sigorta ve Şalter Seçimi", errors, listOf("IEC_60898", "IEC_60947_2"))
        }

        // Otomatik önerilen en küçük standart In >= Ib
        val suggestedIn = explicitNominalRatingInAmps
            ?: Iec60364ReferenceTables.standardBreakerRatingsA.firstOrNull { it >= loadCurrentIbAmps }

        if (suggestedIn == null) {
            return errorResult(
                "elec_breaker_selection",
                "Sigorta ve Şalter Seçimi",
                listOf("Yük akımı (${fmt(loadCurrentIbAmps, 1)} A) standart 630 A koruma cihazı serisini aşıyor; ACB (Açık Tip Şalter) seçimi gereklidir."),
                listOf("IEC_60947_2")
            )
        }

        // IEC 60364-4-43 kural 1: Ib <= In <= Iz
        val ibLessThanIn = loadCurrentIbAmps <= suggestedIn
        val overloadI2Factor = when (deviceType) {
            ProtectionDeviceType.NH_GG -> 1.60
            else -> 1.45 // IEC 60898 MCB / IEC 60947 MCCB termik kesme faktörü
        }
        val conventionalTripI2 = overloadI2Factor * suggestedIn

        val cableCoordPassed: Boolean?
        val cableCoordStatusText: String
        if (cableAmpacityIzAmps == null) {
            cableCoordPassed = null
            cableCoordStatusText = "VERİ EKSİK – Kablo taşıma kapasitesi (Iz) girilmediği için Ib ≤ In ≤ Iz doğrulaması yapılmadı"
        } else {
            val inBelowIz = suggestedIn <= cableAmpacityIzAmps
            val i2Check = conventionalTripI2 <= 1.45 * cableAmpacityIzAmps
            cableCoordPassed = ibLessThanIn && inBelowIz && i2Check
            cableCoordStatusText = when {
                !ibLessThanIn -> "BAŞARISIZ – Seçilen In (${fmt(suggestedIn, 0)} A) < Yük akımı Ib (${fmt(loadCurrentIbAmps, 1)} A)"
                !inBelowIz -> "BAŞARISIZ – In (${fmt(suggestedIn, 0)} A) > Kablo Kapasitesi Iz (${fmt(cableAmpacityIzAmps, 1)} A)! Kabloyu koruyamaz"
                !i2Check -> "BAŞARISIZ – Kesme akımı I2 (${fmt(conventionalTripI2, 1)} A) > 1.45 × Iz (${fmt(1.45 * cableAmpacityIzAmps, 1)} A)"
                else -> "DOĞRULANDI – Ib (${fmt(loadCurrentIbAmps, 1)} A) ≤ In (${fmt(suggestedIn, 0)} A) ≤ Iz (${fmt(cableAmpacityIzAmps, 1)} A)"
            }
        }

        // IEC kısa devre kontrolü: Ik ve Icu İKİSİ BİRDEN sağlanmadan asla doğrulanmış gösterilmez!
        val shortCircuitPassed: Boolean?
        val shortCircuitStatusText: String
        if (prospectiveShortCircuitKa == null || breakerBreakingCapacityIcuKa == null) {
            shortCircuitPassed = null
            shortCircuitStatusText = "VERİ EKSİK – Kısa devre akımı (Ik) veya kesme kapasitesi (Icu) girilmediğinden kısa devre dayanımı DOĞRULANAMADI"
        } else {
            shortCircuitPassed = breakerBreakingCapacityIcuKa >= prospectiveShortCircuitKa
            shortCircuitStatusText = if (shortCircuitPassed) {
                "DOĞRULANDI – Cihaz Icu (${fmt(breakerBreakingCapacityIcuKa, 1)} kA) ≥ Nokta Ik (${fmt(prospectiveShortCircuitKa, 1)} kA)"
            } else {
                "YETERSİZ (TEHLİKELİ) – Icu (${fmt(breakerBreakingCapacityIcuKa, 1)} kA) < Ik (${fmt(prospectiveShortCircuitKa, 1)} kA)! Daha yüksek Icu seçin"
            }
        }

        val overallStatusLabel = when {
            cableCoordPassed == false || shortCircuitPassed == false ->
                "UYGUN DEĞİL – KORUMA KRİTERİ SAĞLANMADI"
            cableCoordPassed == true && shortCircuitPassed == true ->
                "ÖN KOORDİNASYON UYGUN (Mühendis Onayı Şarttır)"
            else ->
                "KESİNLEŞMEDİ – EKSİK VERİ (Yalnızca nominal akıma göre ön seçim yapıldı)"
        }

        val warnings = mutableListOf(
            "DİKKAT: Koruma cihazı seçimi yalnızca nominal yük akımına (Ib) göre kesinleştirilemez.",
            "IEC 60364-4-43 gereği kablo akım taşıma kapasitesi (Iz), nokta kısa devre akımı (Ik), kesme kapasitesi (Icu/Icn) ve selektivite/I²t enerji kontrolü zorunludur.",
            "Bu sonuç güvenlik açısından kritiktir; pano imalatı ve devreye alma öncesinde yetkili elektrik mühendisi onayı gerektirir."
        )
        if (cableCoordPassed == null || shortCircuitPassed == null) {
            warnings.add("Eksik veri tespit edildi: İz ve/veya Ik/Icu değerleri girilmeden şalter seçimi kesinleşmiş kabul edilemez.")
        }

        return ElectricalCalculationResult(
            moduleKey = "elec_breaker_selection",
            titleTr = "Sigorta ve Şalter Seçimi",
            isValid = true,
            primaryLabel = "Ön Önerilen Anma Akımı (In) / Durum",
            primaryValue = "${fmt(suggestedIn, 0)} A (${deviceType.labelTr})",
            primaryUnit = "",
            inputs = listOf(
                EngineeringParameterValue("ib", "Yük Tasarım Akımı (Ib)", loadCurrentIbAmps, fmt(loadCurrentIbAmps, 2), "A"),
                EngineeringParameterValue("dev", "Cihaz Tipi", displayValue = deviceType.labelTr),
                EngineeringParameterValue("iz_in", "Kablo Kapasitesi (Iz)", cableAmpacityIzAmps, cableAmpacityIzAmps?.let { fmt(it, 1) } ?: "Girilmedi", if (cableAmpacityIzAmps != null) "A" else ""),
                EngineeringParameterValue("ik_in", "Nokta Kısa Devre (Ik)", prospectiveShortCircuitKa, prospectiveShortCircuitKa?.let { fmt(it, 2) } ?: "Girilmedi", if (prospectiveShortCircuitKa != null) "kA" else ""),
                EngineeringParameterValue("icu_in", "Cihaz Kesme Kapasitesi (Icu)", breakerBreakingCapacityIcuKa, breakerBreakingCapacityIcuKa?.let { fmt(it, 2) } ?: "Girilmedi", if (breakerBreakingCapacityIcuKa != null) "kA" else "")
            ),
            results = listOf(
                EngineeringParameterValue("in_sel", "Standart Nominal Akım (In)", suggestedIn, fmt(suggestedIn, 0), "A"),
                EngineeringParameterValue("i2_trip", "Büyük Test / Kesme Akımı (I2)", conventionalTripI2, fmt(conventionalTripI2, 1), "A"),
                EngineeringParameterValue("coord_cable", "Kablo & Aşırı Yük Koordinasyonu", displayValue = cableCoordStatusText),
                EngineeringParameterValue("coord_sc", "Kısa Devre Kesme Doğrulaması", displayValue = shortCircuitStatusText),
                EngineeringParameterValue("overall", "Genel Onay Durumu", displayValue = overallStatusLabel)
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Aşırı Yük Koordinasyon Şartı 1", "Ib ≤ In ≤ Iz", "IEC 60364-4-43 kablo aşırı yük koruması", "IEC_60364"),
                EngineeringFormulaInfo("Aşırı Yük Koordinasyon Şartı 2", "I2 ≤ 1.45 × Iz", "MCB/MCCB için I2 = 1.45·In; NH gG sigorta için ~1.60·In", "IEC_60898"),
                EngineeringFormulaInfo("Kısa Devre Dayanım Şartı", "Icu (veya Icn) ≥ Ik,3faz_nokta", "IEC 60947-2 / IEC 60898-1 kesme kapasitesi", "IEC_60947_2")
            ),
            steps = listOf(
                "Yük akımı Ib = ${fmt(loadCurrentIbAmps, 2)} A → Standart değer In = ${fmt(suggestedIn, 0)} A",
                "Kablo koordinasyonu: $cableCoordStatusText",
                "Kısa devre doğrulaması: $shortCircuitStatusText",
                "Durum: $overallStatusLabel"
            ),
            standardReferences = listOf("IEC_60364", "IEC_60898", "IEC_60947_2", "IEC_60909"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = overallStatusLabel
        )
    }

    // =========================================================================
    // 8. GÜÇ FAKTÖRÜ VE KOMPANZASYON HESAPLAMA (IEC 61921)
    // =========================================================================
    fun calculatePowerFactorCompensation(
        activePowerKw: Double,
        currentCosPhi: Double,
        targetCosPhi: Double,
        voltageVolts: Double = 400.0,
        frequencyHz: Double = 50.0,
        isThreePhase: Boolean = true
    ): ElectricalCalculationResult {
        val errors = mutableListOf<String>()
        if (!activePowerKw.isFinite() || activePowerKw <= 0.0) errors.add("Aktif güç (P) > 0 kW olmalıdır.")
        if (!currentCosPhi.isFinite() || currentCosPhi <= 0.0 || currentCosPhi > 1.0) errors.add("Mevcut cosφ1 (0, 1] aralığında olmalıdır.")
        if (!targetCosPhi.isFinite() || targetCosPhi <= 0.0 || targetCosPhi > 1.0) errors.add("Hedef cosφ2 (0, 1] aralığında olmalıdır.")
        if (!voltageVolts.isFinite() || voltageVolts <= 0.0) errors.add("Gerilim > 0 V olmalıdır.")
        if (!frequencyHz.isFinite() || frequencyHz <= 0.0) errors.add("Frekans > 0 Hz olmalıdır.")
        if (errors.isNotEmpty()) {
            return errorResult("elec_power_factor", "Güç Faktörü ve Kompanzasyon", errors, listOf("IEC_61921"))
        }

        val phi1 = acos(currentCosPhi.coerceIn(-1.0, 1.0))
        val phi2 = acos(targetCosPhi.coerceIn(-1.0, 1.0))
        val tan1 = tan(phi1)
        val tan2 = tan(phi2)
        val deltaTan = (tan1 - tan2).coerceAtLeast(0.0)
        val requiredQcKvar = activePowerKw * deltaTan

        val sBeforeKva = activePowerKw / currentCosPhi
        val sAfterKva = activePowerKw / maxOf(currentCosPhi, targetCosPhi)
        val divFactor = if (isThreePhase) sqrt(3.0) else 1.0
        val iBeforeA = (sBeforeKva * 1000.0) / (divFactor * voltageVolts)
        val iAfterA = (sAfterKva * 1000.0) / (divFactor * voltageVolts)
        val currentSavingA = (iBeforeA - iAfterA).coerceAtLeast(0.0)

        // Kapasitans C (μF): 3 faz üçgen bağlı eşdeğer faz başı C_phase = Q_c / (3 * 2πf * U²)
        val qcVar = requiredQcKvar * 1000.0
        val omega = 2.0 * PI * frequencyHz
        val capacitanceMicroF = if (qcVar == 0.0) 0.0 else if (isThreePhase) {
            (qcVar / (3.0 * omega * voltageVolts * voltageVolts)) * 1e6
        } else {
            (qcVar / (omega * voltageVolts * voltageVolts)) * 1e6
        }

        val warnings = mutableListOf(
            "Şebekede yüksek harmonik (THD_V > %3 veya VFD sürücüler) bulunuyorsa detuned (harmonik filtre reaktörlü, örn. %7) kondansatör kademesi seçilmelidir."
        )
        if (currentCosPhi >= targetCosPhi) {
            warnings.add("Bilgi: Mevcut güç faktörü (${fmt(currentCosPhi, 2)}) zaten hedef değerden (${fmt(targetCosPhi, 2)}) büyük veya eşit olduğu için kondansatör ihtiyacı 0 kVAr çıkmıştır.")
        }

        return ElectricalCalculationResult(
            moduleKey = "elec_power_factor",
            titleTr = "Güç Faktörü ve Kompanzasyon",
            isValid = true,
            primaryLabel = "Gereken Kondansatör Gücü (Q_c)",
            primaryValue = fmt(requiredQcKvar, 2),
            primaryUnit = "kVAr",
            inputs = listOf(
                EngineeringParameterValue("p", "Aktif Yük Gücü (P)", activePowerKw, fmt(activePowerKw, 2), "kW"),
                EngineeringParameterValue("pf1", "Mevcut Güç Faktörü (cosφ1)", currentCosPhi, fmt(currentCosPhi, 3)),
                EngineeringParameterValue("pf2", "Hedef Güç Faktörü (cosφ2)", targetCosPhi, fmt(targetCosPhi, 3)),
                EngineeringParameterValue("vf", "Gerilim / Frekans", voltageVolts, "${fmt(voltageVolts, 0)} V • ${fmt(frequencyHz, 0)} Hz")
            ),
            results = listOf(
                EngineeringParameterValue("qc", "Gereken Kondansatör Gücü (Qc)", requiredQcKvar, fmt(requiredQcKvar, 2), "kVAr"),
                EngineeringParameterValue("k_tan", "Çarpan (tanφ1 - tanφ2)", deltaTan, fmt(deltaTan, 4)),
                EngineeringParameterValue("i_before", "Kompanzasyon Öncesi Akım (I1)", iBeforeA, fmt(iBeforeA, 2), "A"),
                EngineeringParameterValue("i_after", "Kompanzasyon Sonrası Akım (I2)", iAfterA, fmt(iAfterA, 2), "A"),
                EngineeringParameterValue("i_save", "Akım Azalması (ΔI)", currentSavingA, fmt(currentSavingA, 2), "A"),
                EngineeringParameterValue("s_save", "Görünür Güç Tasarrufu (ΔS)", (sBeforeKva - sAfterKva).coerceAtLeast(0.0), fmt((sBeforeKva - sAfterKva).coerceAtLeast(0.0), 2), "kVA"),
                EngineeringParameterValue("cap", if (isThreePhase) "Üçgen Kol Başı Kapasite (C_Δ)" else "Kapasite (C)", capacitanceMicroF, fmt(capacitanceMicroF, 2), "μF")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Reaktif Güç İhtiyacı", "Qc = P · (tanφ1 - tanφ2)", "φ = arccos(cosφ)", "IEC_61921"),
                EngineeringFormulaInfo("Kondansatör Kapasitesi", if (isThreePhase) "C_Δ = Qc / (3 · 2πf · U²)" else "C = Qc / (2πf · U²)", "Sinüzoidal gerilim varsayımı", "IEC_61921")
            ),
            steps = listOf(
                "tanφ1 = ${fmt(tan1, 4)}, tanφ2 = ${fmt(tan2, 4)} → Fark = ${fmt(deltaTan, 4)}",
                "Qc = ${fmt(activePowerKw, 2)} × ${fmt(deltaTan, 4)} = ${fmt(requiredQcKvar, 2)} kVAr",
                "Hat akımı ${fmt(iBeforeA, 2)} A → ${fmt(iAfterA, 2)} A (ΔI = ${fmt(currentSavingA, 2)} A)"
            ),
            standardReferences = listOf("IEC_61921", "IEC_60038"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "cosφ değerini ${fmt(currentCosPhi, 2)} seviyesinden ${fmt(targetCosPhi, 2)} hedefine çıkarmak için ${fmt(requiredQcKvar, 2)} kVAr reaktif kompanzasyon gücü gerekmektedir."
        )
    }

    // =========================================================================
    // 9. ELEKTRİKSEL GÜÇ VE ENERJİ HESAPLAMA (DC / 1~ / 3~ + Tüketim)
    // =========================================================================
    fun calculatePowerAndEnergy(
        voltageVolts: Double,
        currentAmps: Double,
        mode: String = "3_PHASE", // "DC", "1_PHASE", "3_PHASE"
        cosPhi: Double = 0.85,
        hoursPerDay: Double = 8.0,
        daysCount: Double = 30.0,
        tariffPerKwh: Double? = null
    ): ElectricalCalculationResult {
        val errors = mutableListOf<String>()
        if (!voltageVolts.isFinite() || voltageVolts <= 0.0) errors.add("Gerilim > 0 V olmalıdır.")
        if (!currentAmps.isFinite() || currentAmps <= 0.0) errors.add("Akım > 0 A olmalıdır.")
        if (!cosPhi.isFinite() || cosPhi <= 0.0 || cosPhi > 1.0) errors.add("cosφ (0, 1] aralığında olmalıdır.")
        if (!hoursPerDay.isFinite() || hoursPerDay < 0.0 || hoursPerDay > 24.0) errors.add("Günlük çalışma süresi 0..24 saat olmalıdır.")
        if (!daysCount.isFinite() || daysCount < 0.0) errors.add("Gün sayısı ≥ 0 olmalıdır.")
        if (tariffPerKwh != null && (!tariffPerKwh.isFinite() || tariffPerKwh < 0.0)) errors.add("Birim fiyat negatif olamaz.")
        if (errors.isNotEmpty()) {
            return errorResult("elec_power_energy", "Elektriksel Güç ve Enerji", errors, listOf("ISO_80000"))
        }

        val effectivePf = if (mode == "DC") 1.0 else cosPhi
        val factor = if (mode == "3_PHASE") sqrt(3.0) else 1.0
        val apparentVa = factor * voltageVolts * currentAmps
        val activeW = apparentVa * effectivePf
        val activeKw = activeW / 1000.0
        val apparentKva = apparentVa / 1000.0
        val reactiveKvar = apparentKva * sqrt((1.0 - effectivePf * effectivePf).coerceAtLeast(0.0))

        val dailyKwh = activeKw * hoursPerDay
        val totalKwh = dailyKwh * daysCount
        val totalMj = totalKwh * 3.6

        val results = mutableListOf(
            EngineeringParameterValue("p_kw", "Aktif Güç (P)", activeKw, fmt(activeKw, 3), "kW"),
            EngineeringParameterValue("p_w", "Aktif Güç (W)", activeW, fmt(activeW, 1), "W"),
            EngineeringParameterValue("s_kva", "Görünür Güç (S)", apparentKva, fmt(apparentKva, 3), "kVA"),
            EngineeringParameterValue("q_kvar", "Reaktif Güç (Q)", reactiveKvar, fmt(reactiveKvar, 3), "kVAr"),
            EngineeringParameterValue("e_day", "Günlük Enerji Tüketimi", dailyKwh, fmt(dailyKwh, 2), "kWh/gün"),
            EngineeringParameterValue("e_tot", "Toplam Dönem Enerjisi (${fmt(daysCount, 0)} gün)", totalKwh, fmt(totalKwh, 2), "kWh"),
            EngineeringParameterValue("e_mj", "Toplam Enerji (SI)", totalMj, fmt(totalMj, 2), "MJ")
        )
        if (tariffPerKwh != null) {
            val estimatedCost = totalKwh * tariffPerKwh
            results.add(EngineeringParameterValue("cost", "Tahmini Enerji Tutarı", estimatedCost, fmt(estimatedCost, 2), "TL/birim"))
        }

        val modeTitle = when (mode) {
            "DC" -> "Doğru Akım (DC)"
            "1_PHASE" -> "Tek Faz AC (1~)"
            else -> "Üç Faz AC (3~)"
        }

        return ElectricalCalculationResult(
            moduleKey = "elec_power_energy",
            titleTr = "Elektriksel Güç ve Enerji",
            isValid = true,
            primaryLabel = "Toplam Enerji Tüketimi / Aktif Güç",
            primaryValue = "${fmt(totalKwh, 2)} kWh (${fmt(activeKw, 2)} kW)",
            primaryUnit = "",
            inputs = listOf(
                EngineeringParameterValue("m", "Besleme Tipi", displayValue = modeTitle),
                EngineeringParameterValue("vi", "Gerilim & Akım", displayValue = "${fmt(voltageVolts, 0)} V • ${fmt(currentAmps, 2)} A"),
                EngineeringParameterValue("pf", "cosφ / Çalışma", displayValue = "cosφ=${fmt(effectivePf, 2)} • ${fmt(hoursPerDay, 1)} h/gün × ${fmt(daysCount, 0)} gün")
            ),
            results = results,
            formulas = listOf(
                EngineeringFormulaInfo("Güç", if (mode == "3_PHASE") "P = √3 · U · I · cosφ" else "P = U · I · cosφ", modeTitle, "ISO_80000"),
                EngineeringFormulaInfo("Enerji", "E = P(kW) × h/gün × gün", "1 kWh = 3.6 MJ", "ISO_80000")
            ),
            steps = listOf(
                "P = ${fmt(activeKw, 3)} kW, S = ${fmt(apparentKva, 3)} kVA",
                "Günlük = ${fmt(dailyKwh, 2)} kWh, Toplam = ${fmt(totalKwh, 2)} kWh"
            ),
            standardReferences = listOf("ISO_80000", "IEC_60038"),
            assumptionsAndWarnings = listOf(
                if (tariffPerKwh == null) "Birim enerji fiyatı girilmediği için maliyet satırı oluşturulmadı (uydurma tarife kullanılmaz)."
                else "Maliyet yalnızca girilen birim fiyat (${fmt(tariffPerKwh, 2)}) üzerinden hesaplanmıştır; vergi/dağıtım bedeli hariçtir.",
                "Sabit yük profili varsayılmıştır."
            ),
            technicalExplanationTr = "$modeTitle sistemde aktif güç ${fmt(activeKw, 3)} kW, toplam tüketim ${fmt(totalKwh, 2)} kWh olarak hesaplanmıştır."
        )
    }

    // =========================================================================
    // 10. DİRENÇ VE DEVRE HESAPLAMA (Seri / Paralel / Gerilim Bölücü + İletken)
    // =========================================================================
    fun calculateCircuitResistance(
        resistorValuesOhm: List<Double>,
        supplyVoltageVolts: Double = 24.0,
        wireLengthMeters: Double? = null,
        wireSectionMm2: Double? = null,
        wireMaterial: ConductorMaterial = ConductorMaterial.COPPER,
        wireTempC: Double = 20.0
    ): ElectricalCalculationResult {
        val errors = mutableListOf<String>()
        if (resistorValuesOhm.size < 2) {
            errors.add("Seri/paralel hesaplama için en az 2 geçerli direnç değeri (> 0 Ω) girilmelidir.")
        }
        if (resistorValuesOhm.any { !it.isFinite() || it <= 0.0 }) {
            errors.add("Tüm direnç değerleri > 0 Ω olmalıdır.")
        }
        if (!supplyVoltageVolts.isFinite() || supplyVoltageVolts <= 0.0) {
            errors.add("Kaynak gerilimi > 0 V olmalıdır.")
        }
        if (wireLengthMeters != null && (!wireLengthMeters.isFinite() || wireLengthMeters <= 0.0)) {
            errors.add("İletken boyu > 0 m olmalıdır.")
        }
        if (wireSectionMm2 != null && (!wireSectionMm2.isFinite() || wireSectionMm2 <= 0.0)) {
            errors.add("İletken kesiti > 0 mm² olmalıdır.")
        }
        if (errors.isNotEmpty()) {
            return errorResult("elec_resistor_circuit", "Direnç ve Devre Hesaplama", errors, listOf("ISO_80000"))
        }

        val rSeries = resistorValuesOhm.sum()
        val invSum = resistorValuesOhm.sumOf { 1.0 / it }
        val rParallel = 1.0 / invSum

        val iSeries = supplyVoltageVolts / rSeries
        val pSeriesW = supplyVoltageVolts * iSeries
        val iParallel = supplyVoltageVolts / rParallel
        val pParallelW = supplyVoltageVolts * iParallel

        // İlk 2 dirençten gerilim bölücü (R2 üzerindeki çıkış gerilimi)
        val r1 = resistorValuesOhm[0]
        val r2 = resistorValuesOhm[1]
        val vDividerOut = supplyVoltageVolts * (r2 / (r1 + r2))

        val results = mutableListOf(
            EngineeringParameterValue("r_ser", "Seri Eşdeğer Direnç (R_seri)", rSeries, fmt(rSeries, 3), "Ω"),
            EngineeringParameterValue("r_par", "Paralel Eşdeğer Direnç (R_par)", rParallel, fmt(rParallel, 4), "Ω"),
            EngineeringParameterValue("i_ser", "Seri Devre Akımı / Gücü", iSeries, "${fmt(iSeries, 4)} A (${fmt(pSeriesW, 3)} W)"),
            EngineeringParameterValue("i_par", "Paralel Devre Toplam Akımı / Gücü", iParallel, "${fmt(iParallel, 4)} A (${fmt(pParallelW, 3)} W)"),
            EngineeringParameterValue("v_div", "Gerilim Bölücü Çıkışı V_R2 (R1–R2)", vDividerOut, fmt(vDividerOut, 3), "V")
        )

        val steps = mutableListOf(
            "R_seri = ${resistorValuesOhm.joinToString(" + ") { fmt(it, 2) }} = ${fmt(rSeries, 3)} Ω",
            "1/R_par = Σ(1/Ri) → R_par = ${fmt(rParallel, 4)} Ω",
            "Gerilim Bölücü (R1=${fmt(r1, 2)} Ω, R2=${fmt(r2, 2)} Ω): V_R2 = ${fmt(vDividerOut, 3)} V"
        )

        if (wireLengthMeters != null && wireSectionMm2 != null) {
            val rho = wireMaterial.resistivity20 * (1.0 + wireMaterial.tempCoeffAlpha * (wireTempC - 20.0))
            val rWire = (rho * wireLengthMeters) / wireSectionMm2
            results.add(EngineeringParameterValue("r_wire", "İletken DC Direnci (${wireMaterial.labelTr})", rWire, fmt(rWire, 5), "Ω"))
            steps.add("İletken R = ρ(${fmt(wireTempC, 0)}°C) × ${fmt(wireLengthMeters, 1)} / ${fmt(wireSectionMm2, 1)} = ${fmt(rWire, 5)} Ω")
        }

        return ElectricalCalculationResult(
            moduleKey = "elec_resistor_circuit",
            titleTr = "Direnç ve Devre Hesaplama",
            isValid = true,
            primaryLabel = "Seri / Paralel Eşdeğer Direnç",
            primaryValue = "${fmt(rSeries, 2)} Ω / ${fmt(rParallel, 2)} Ω",
            primaryUnit = "",
            inputs = listOf(
                EngineeringParameterValue("res", "Dirençler (Ω)", displayValue = resistorValuesOhm.joinToString(", ") { "${fmt(it, 2)} Ω" }),
                EngineeringParameterValue("v_in", "Uygulanan Gerilim (V)", supplyVoltageVolts, fmt(supplyVoltageVolts, 2), "V")
            ),
            results = results,
            formulas = listOf(
                EngineeringFormulaInfo("Seri ve Paralel Direnç", "R_s = ΣRi  |  1/R_p = Σ(1/Ri)", "Lineer ohmik elemanlar", "ISO_80000"),
                EngineeringFormulaInfo("Gerilim Bölücü", "V_out = V_in × R2 / (R1 + R2)", "Yüksüz çıkış gerilimi", "ISO_80000"),
                EngineeringFormulaInfo("İletken Direnci", "R = ρ(T) · L / A", "ρ(T) = ρ20 · [1 + α(T - 20)]", "ISO_80000")
            ),
            steps = steps,
            standardReferences = listOf("ISO_80000"),
            assumptionsAndWarnings = listOf(
                "Direnç güç dağılımını (I²R) fiziksel direncin Watt anma değeriyle mutlaka karşılaştırın.",
                "Gerilim bölücü çıkışı yüksüz durum içindir; çıkışa yük bağlanırsa R2 ile paralel eşdeğer düşer."
            ),
            technicalExplanationTr = "Seri eşdeğer ${fmt(rSeries, 3)} Ω, paralel eşdeğer ${fmt(rParallel, 4)} Ω ve R2 gerilim bölücü çıkışı ${fmt(vDividerOut, 3)} V olarak hesaplanmıştır."
        )
    }
}
