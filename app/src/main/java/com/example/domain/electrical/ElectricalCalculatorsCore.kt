package com.example.domain.electrical

import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringParameterValue
import com.example.domain.platform.EngineeringUnitSystem
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sqrt

/**
 * P2 Elektrik ve Elektronik Mühendisliği Hesaplama Motoru – Bölüm 1 (Araç 1..5):
 * 1. Elektriksel Temel Hesaplamalar (Ohm Kanunu, V, I, R, P, E)
 * 2. Kablo Kesiti Hesaplama (IEC 60364-5-52 / TS)
 * 3. Gerilim Düşümü Hesaplama (Tek faz / Üç faz)
 * 4. Elektrik Motoru Hesaplama (IEC 60034-1)
 * 5. Üç Fazlı Sistem Hesaplama (Hat/Faz gerilimi, P, Q, S, cosφ)
 */
object ElectricalCalculatorsCore {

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
    // 1. ELEKTRİKSEL TEMEL HESAPLAMALAR (Ohm Kanunu, V, I, R, P, E)
    // =========================================================================
    fun calculateFundamentals(
        mode: FundamentalsSolveMode,
        voltageVolts: Double? = null,
        currentAmps: Double? = null,
        resistanceOhms: Double? = null,
        powerWatts: Double? = null,
        durationHours: Double = 1.0,
        powerFactorCosPhi: Double = 1.0
    ): ElectricalCalculationResult {
        val errors = mutableListOf<String>()
        if (durationHours < 0.0 || !durationHours.isFinite()) {
            errors.add("Çalışma süresi (saat) 0 veya pozitif olmalıdır.")
        }
        if (powerFactorCosPhi <= 0.0 || powerFactorCosPhi > 1.0 || !powerFactorCosPhi.isFinite()) {
            errors.add("Güç faktörü (cosφ) 0 ile 1 arasında olmalıdır.")
        }

        val v: Double
        val i: Double
        val r: Double
        val apparentOrDcP: Double

        when (mode) {
            FundamentalsSolveMode.GIVEN_V_AND_R -> {
                val inV = voltageVolts
                val inR = resistanceOhms
                if (inV == null || !inV.isFinite() || inV <= 0.0) errors.add("Gerilim (V) > 0 olmalıdır.")
                if (inR == null || !inR.isFinite() || inR <= 0.0) errors.add("Direnç (R) > 0 olmalıdır.")
                if (errors.isNotEmpty()) {
                    return errorResult("elec_fundamentals", "Elektriksel Temel Hesaplamalar", errors, listOf("ISO_80000"))
                }
                v = inV!!
                r = inR!!
                i = v / r
                apparentOrDcP = v * i * powerFactorCosPhi
            }
            FundamentalsSolveMode.GIVEN_V_AND_I -> {
                val inV = voltageVolts
                val inI = currentAmps
                if (inV == null || !inV.isFinite() || inV <= 0.0) errors.add("Gerilim (V) > 0 olmalıdır.")
                if (inI == null || !inI.isFinite() || inI <= 0.0) errors.add("Akım (I) > 0 olmalıdır.")
                if (errors.isNotEmpty()) {
                    return errorResult("elec_fundamentals", "Elektriksel Temel Hesaplamalar", errors, listOf("ISO_80000"))
                }
                v = inV!!
                i = inI!!
                r = v / i
                apparentOrDcP = v * i * powerFactorCosPhi
            }
            FundamentalsSolveMode.GIVEN_I_AND_R -> {
                val inI = currentAmps
                val inR = resistanceOhms
                if (inI == null || !inI.isFinite() || inI <= 0.0) errors.add("Akım (I) > 0 olmalıdır.")
                if (inR == null || !inR.isFinite() || inR <= 0.0) errors.add("Direnç (R) > 0 olmalıdır.")
                if (errors.isNotEmpty()) {
                    return errorResult("elec_fundamentals", "Elektriksel Temel Hesaplamalar", errors, listOf("ISO_80000"))
                }
                i = inI!!
                r = inR!!
                v = i * r
                apparentOrDcP = i * i * r * powerFactorCosPhi
            }
            FundamentalsSolveMode.GIVEN_P_AND_V -> {
                val inP = powerWatts
                val inV = voltageVolts
                if (inP == null || !inP.isFinite() || inP <= 0.0) errors.add("Güç (P) > 0 olmalıdır.")
                if (inV == null || !inV.isFinite() || inV <= 0.0) errors.add("Gerilim (V) > 0 olmalıdır.")
                if (errors.isNotEmpty()) {
                    return errorResult("elec_fundamentals", "Elektriksel Temel Hesaplamalar", errors, listOf("ISO_80000"))
                }
                apparentOrDcP = inP!!
                v = inV!!
                i = apparentOrDcP / (v * powerFactorCosPhi)
                r = v / i
            }
        }

        val powerKw = EngineeringUnitSystem.convertOrNull(apparentOrDcP, "W", "kW") ?: (apparentOrDcP / 1000.0)
        val energyKwh = powerKw * durationHours
        val energyMj = energyKwh * 3.6

        return ElectricalCalculationResult(
            moduleKey = "elec_fundamentals",
            titleTr = "Elektriksel Temel Hesaplamalar",
            isValid = true,
            primaryLabel = "Aktif Güç (P)",
            primaryValue = if (apparentOrDcP >= 1000.0) fmt(powerKw, 3) else fmt(apparentOrDcP, 2),
            primaryUnit = if (apparentOrDcP >= 1000.0) "kW" else "W",
            inputs = listOf(
                EngineeringParameterValue("mode", "Çözüm Modu", displayValue = mode.labelTr),
                EngineeringParameterValue("cos_phi", "Güç Faktörü (cosφ)", powerFactorCosPhi, fmt(powerFactorCosPhi, 2)),
                EngineeringParameterValue("duration", "Süre (t)", durationHours, fmt(durationHours, 2), "saat")
            ),
            results = listOf(
                EngineeringParameterValue("V", "Gerilim (V)", v, fmt(v, 2), "V"),
                EngineeringParameterValue("I", "Akım (I)", i, fmt(i, 3), "A"),
                EngineeringParameterValue("R", "Eşdeğer Direnç / Empedans (R)", r, fmt(r, 3), "Ω"),
                EngineeringParameterValue("P_w", "Elektriksel Güç (W)", apparentOrDcP, fmt(apparentOrDcP, 2), "W"),
                EngineeringParameterValue("P_kw", "Elektriksel Güç (kW)", powerKw, fmt(powerKw, 4), "kW"),
                EngineeringParameterValue("E_kwh", "Enerji Tüketimi (E)", energyKwh, fmt(energyKwh, 4), "kWh"),
                EngineeringParameterValue("E_mj", "Enerji (MJ)", energyMj, fmt(energyMj, 3), "MJ")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Ohm Kanunu", "V = I · R", "İdeal ohmik yük varsayımı altında", "ISO_80000"),
                EngineeringFormulaInfo("Elektriksel Güç", "P = V · I · cosφ = I² · R", "DC ve tek faz AC aktif güç", "ISO_80000"),
                EngineeringFormulaInfo("Enerji", "E(kWh) = P(kW) · t(h)", "1 kWh = 3.6 MJ", "ISO_80000")
            ),
            steps = listOf(
                "V = ${fmt(v, 2)} V, I = ${fmt(i, 3)} A, R = ${fmt(r, 3)} Ω",
                "P = ${fmt(apparentOrDcP, 2)} W (${fmt(powerKw, 4)} kW)",
                "E = ${fmt(powerKw, 4)} kW × ${fmt(durationHours, 2)} h = ${fmt(energyKwh, 4)} kWh"
            ),
            standardReferences = listOf("ISO_80000"),
            assumptionsAndWarnings = buildList {
                add("DC devrelerde cosφ = 1.0 kullanılır; AC endüktif yüklerde R değeri etkin empedans (|Z|) olarak yorumlanmalıdır.")
                if (i > 16.0) add("Akım değeri 16 A üzerindedir; iletken kesiti ve sigorta doğrulamasını mutlaka yapınız.")
            },
            technicalExplanationTr = "Ohm kanunu ve güç/enerji temel bağıntıları kullanılarak devre elektriksel büyüklükleri doğrulanmıştır."
        )
    }

    // =========================================================================
    // 2. KABLO KESİTİ HESAPLAMA (IEC 60364-5-52 / TS HD 60364-5-52)
    // =========================================================================
    fun calculateCableSizing(
        material: ConductorMaterial,
        phaseSystem: ElectricalPhaseSystem,
        insulation: InsulationType,
        installationMethod: CableInstallationMethod,
        loadCurrentAmps: Double? = null,
        powerKw: Double? = null,
        voltageVolts: Double = phaseSystem.defaultVoltageV,
        cosPhi: Double = 0.85,
        lengthMeters: Double,
        maxVoltageDropPercent: Double = 3.0,
        ambientTempC: Double = 30.0,
        groupedCircuitCount: Int = 1
    ): ElectricalCalculationResult {
        val errors = mutableListOf<String>()
        if (!voltageVolts.isFinite() || voltageVolts <= 0.0) errors.add("Hat/faz gerilimi > 0 V olmalıdır.")
        if (!cosPhi.isFinite() || cosPhi <= 0.0 || cosPhi > 1.0) errors.add("Güç faktörü cosφ (0, 1] aralığında olmalıdır.")
        if (!lengthMeters.isFinite() || lengthMeters <= 0.0) errors.add("Kablo uzunluğu > 0 m olmalıdır.")
        if (!maxVoltageDropPercent.isFinite() || maxVoltageDropPercent <= 0.0 || maxVoltageDropPercent > 15.0) {
            errors.add("İzin verilen gerilim düşümü %0 ile %15 arasında olmalıdır.")
        }

        val kt = Iec60364ReferenceTables.ambientTempCorrectionKt(ambientTempC, insulation)
        if (kt == null) {
            errors.add("Ortam sıcaklığı ($ambientTempC °C), ${insulation.labelTr} kablo sınırı (10..${(insulation.maxConductorTempC - 10).toInt()} °C) dışındadır.")
        }
        val kg = Iec60364ReferenceTables.groupingCorrectionKg(groupedCircuitCount)
        if (kg == null) {
            errors.add("Gruplama devre sayısı en az 1 olmalıdır.")
        }

        val ib: Double = when {
            loadCurrentAmps != null -> {
                if (!loadCurrentAmps.isFinite() || loadCurrentAmps <= 0.0) {
                    errors.add("Yük akımı > 0 A olmalıdır.")
                    0.0
                } else {
                    loadCurrentAmps
                }
            }
            powerKw != null -> {
                if (!powerKw.isFinite() || powerKw <= 0.0) {
                    errors.add("Yük gücü > 0 kW olmalıdır.")
                    0.0
                } else if (voltageVolts > 0.0 && cosPhi > 0.0) {
                    val factor = if (phaseSystem == ElectricalPhaseSystem.THREE_PHASE) sqrt(3.0) else 1.0
                    (powerKw * 1000.0) / (factor * voltageVolts * cosPhi)
                } else 0.0
            }
            else -> {
                errors.add("Yük akımı (A) veya yük gücü (kW) girilmelidir.")
                0.0
            }
        }

        if (errors.isNotEmpty()) {
            return errorResult("elec_cable_sizing", "Kablo Kesiti Hesaplama", errors, listOf("IEC_60364"))
        }

        val safeKt = kt!!
        val safeKg = kg!!
        val totalDerating = safeKt * safeKg
        val requiredTableIz30 = ib / totalDerating

        // 1. Akım taşıma kapasitesine göre kesit
        val ampacityMatchingSections = Iec60364ReferenceTables.standardSectionsMm2.filter { s ->
            val cap30 = Iec60364ReferenceTables.baseAmpacity30C(s, material, phaseSystem, insulation, installationMethod)
                ?: 0.0
            cap30 >= requiredTableIz30
        }
        val minAmpacitySection = ampacityMatchingSections.firstOrNull()

        // 2. Gerilim düşümüne göre teorik minimum kesit
        val deltaUAllowV = voltageVolts * (maxVoltageDropPercent / 100.0)
        val theoreticalDropSectionMm2 =
            (phaseSystem.phaseFactor * lengthMeters * ib * cosPhi) / (material.conductivity20 * deltaUAllowV)
        val dropMatchingSection = Iec60364ReferenceTables.standardSectionsMm2.firstOrNull {
            it >= theoreticalDropSectionMm2
        }

        if (minAmpacitySection == null || dropMatchingSection == null) {
            return ElectricalCalculationResult(
                moduleKey = "elec_cable_sizing",
                titleTr = "Kablo Kesiti Hesaplama",
                isValid = false,
                validationErrors = listOf(
                    "Hesaplanan yük (${fmt(ib, 1)} A / düzeltilmiş ${fmt(requiredTableIz30, 1)} A veya teorik ${fmt(theoreticalDropSectionMm2, 1)} mm²) tek damarlı tablo üst sınırını (240 mm²) aşmaktadır. Paralel kablo veya bara sistemi gereklidir."
                ),
                standardReferences = listOf("IEC_60364"),
                assumptionsAndWarnings = listOf("Tablo dışı kesitler için uydurma tahmin üretilmedi.")
            )
        }

        val selectedSection = maxOf(minAmpacitySection, dropMatchingSection)
        val base30Selected = Iec60364ReferenceTables.baseAmpacity30C(
            selectedSection, material, phaseSystem, insulation, installationMethod
        ) ?: 0.0
        val effectiveAmpacityIz = base30Selected * totalDerating

        val actualDropV = (phaseSystem.phaseFactor * lengthMeters * ib * cosPhi) /
            (material.conductivity20 * selectedSection)
        val actualDropPct = (actualDropV / voltageVolts) * 100.0
        val governingCriterion = if (dropMatchingSection > minAmpacitySection) {
            "Gerilim Düşümü Belirleyici"
        } else {
            "Akım Taşıma Kapasitesi (k_T·k_G) Belirleyici"
        }

        val warnings = mutableListOf(
            "Döşeme (${installationMethod.code}), ortam sıcaklığı ($ambientTempC °C → k_T=${fmt(safeKt, 2)}) ve gruplama ($groupedCircuitCount devre → k_G=${fmt(safeKg, 2)}) düzeltmeleri uygulandı.",
            "Kısa devre termik dayanımı (I²t ≤ k²S²) seçilen koruma şalterinin kesme süresine bağlıdır; şalter koordinasyon ekranında ayrıca doğrulanmalıdır.",
            "Kesin tesisat ve pano imalatı öncesinde yetkili elektrik mühendisi onayı gereklidir."
        )
        if (material == ConductorMaterial.ALUMINUM && selectedSection < 16.0) {
            warnings.add("UYARI (IEC 60364 / TS): Alüminyum güç kabloları mekanik dayanım ve klemens teması nedeniyle uygulamada en az 16 mm² kesitten başlatılmalıdır.")
        }

        return ElectricalCalculationResult(
            moduleKey = "elec_cable_sizing",
            titleTr = "Kablo Kesiti Hesaplama",
            isValid = true,
            primaryLabel = "Önerilen Standart Kesit ($governingCriterion)",
            primaryValue = "${if (selectedSection % 1.0 == 0.0) selectedSection.toInt() else selectedSection}",
            primaryUnit = "mm² ${if (material == ConductorMaterial.COPPER) "Cu" else "Al"}",
            inputs = listOf(
                EngineeringParameterValue("mat", "İletken & Yalıtım", displayValue = "${material.labelTr} • ${insulation.labelTr}"),
                EngineeringParameterValue("phase", "Sistem & Gerilim", voltageVolts, "${phaseSystem.labelTr}, ${fmt(voltageVolts, 0)}", "V"),
                EngineeringParameterValue("install", "Döşeme Yöntemi", displayValue = installationMethod.labelTr),
                EngineeringParameterValue("ib", "Tasarım Akımı (Ib)", ib, fmt(ib, 2), "A"),
                EngineeringParameterValue("len", "Hat Uzunluğu (L)", lengthMeters, fmt(lengthMeters, 1), "m"),
                EngineeringParameterValue("temp", "Ortam / Gruplama", displayValue = "${fmt(ambientTempC, 0)} °C • $groupedCircuitCount devre")
            ),
            results = listOf(
                EngineeringParameterValue("sel_s", "Seçilen Standart Kablo Kesiti (S)", selectedSection, fmt(selectedSection, 1), "mm²"),
                EngineeringParameterValue("min_s_amp", "Akım Kapasitesi Min. Kesit", minAmpacitySection, fmt(minAmpacitySection, 1), "mm²"),
                EngineeringParameterValue("min_s_du", "Gerilim Düşümü Min. Kesit (Teorik)", theoreticalDropSectionMm2, fmt(theoreticalDropSectionMm2, 2), "mm²"),
                EngineeringParameterValue("iz_eff", "Düzeltilmiş Taşıma Kapasitesi (Iz)", effectiveAmpacityIz, fmt(effectiveAmpacityIz, 1), "A"),
                EngineeringParameterValue("kt", "Sıcaklık Düzeltme Katsayısı (k_T)", safeKt, fmt(safeKt, 2)),
                EngineeringParameterValue("kg", "Gruplama Düzeltme Katsayısı (k_G)", safeKg, fmt(safeKg, 2)),
                EngineeringParameterValue("du_v", "Gerçek Gerilim Düşümü (ΔU)", actualDropV, fmt(actualDropV, 2), "V"),
                EngineeringParameterValue("du_pct", "Gerçek Gerilim Düşümü (%ΔU)", actualDropPct, "%${fmt(actualDropPct, 2)}")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Düzeltilmiş Kapasite", "Iz,eff = Iz,30°C × k_T × k_G ≥ Ib", "IEC 60364-5-52 döşeme ve ortam düzeltmesi", "IEC_60364"),
                EngineeringFormulaInfo(
                    "Gerilim Düşümü Kesiti",
                    "S ≥ (${if (phaseSystem == ElectricalPhaseSystem.SINGLE_PHASE) "2" else "√3"} · L · Ib · cosφ) / (γ · ΔU_izin)",
                    "γ_Cu = 56, γ_Al = 35 m/(Ω·mm²)",
                    "IEC_60364"
                )
            ),
            steps = listOf(
                "Tasarım Akımı Ib = ${fmt(ib, 2)} A",
                "Toplam Düzeltme = ${fmt(safeKt, 2)} × ${fmt(safeKg, 2)} = ${fmt(totalDerating, 3)} → Gereken Tablo Iz ≥ ${fmt(requiredTableIz30, 1)} A",
                "Akım kriteri kesiti = ${fmt(minAmpacitySection, 1)} mm² | Gerilim düşümü min = ${fmt(theoreticalDropSectionMm2, 2)} mm² (${fmt(dropMatchingSection, 1)} mm²)",
                "Seçilen S = ${fmt(selectedSection, 1)} mm² → Iz,eff = ${fmt(effectiveAmpacityIz, 1)} A, %ΔU = %${fmt(actualDropPct, 2)}"
            ),
            standardReferences = listOf("IEC_60364", "IEC_60038"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "Seçilen ${fmt(selectedSection, 1)} mm² ${material.labelTr} kesiti hem ortam/gruplama düzeltmeli akım kapasitesi hem de %${fmt(maxVoltageDropPercent, 1)} gerilim düşümü sınırını sağlamaktadır."
        )
    }

    // =========================================================================
    // 3. GERİLİM DÜŞÜMÜ HESAPLAMA (Tek Faz / Üç Faz)
    // =========================================================================
    fun calculateVoltageDrop(
        material: ConductorMaterial,
        phaseSystem: ElectricalPhaseSystem,
        crossSectionMm2: Double,
        lengthMeters: Double,
        currentAmps: Double,
        voltageVolts: Double = phaseSystem.defaultVoltageV,
        cosPhi: Double = 0.85,
        reactanceOhmPerKm: Double = 0.08,
        conductorTempC: Double = 20.0
    ): ElectricalCalculationResult {
        val errors = mutableListOf<String>()
        if (!crossSectionMm2.isFinite() || crossSectionMm2 <= 0.0) errors.add("Kablo kesiti (S) > 0 mm² olmalıdır.")
        if (!lengthMeters.isFinite() || lengthMeters <= 0.0) errors.add("Hat uzunluğu (L) > 0 m olmalıdır.")
        if (!currentAmps.isFinite() || currentAmps <= 0.0) errors.add("Akım (I) > 0 A olmalıdır.")
        if (!voltageVolts.isFinite() || voltageVolts <= 0.0) errors.add("Anma gerilimi (Un) > 0 V olmalıdır.")
        if (!cosPhi.isFinite() || cosPhi <= 0.0 || cosPhi > 1.0) errors.add("cosφ (0, 1] aralığında olmalıdır.")
        if (!reactanceOhmPerKm.isFinite() || reactanceOhmPerKm < 0.0) errors.add("Reaktans (X') negatif olamaz.")
        if (!conductorTempC.isFinite() || conductorTempC < -20.0 || conductorTempC > 120.0) {
            errors.add("İletken çalışma sıcaklığı -20 °C .. 120 °C aralığında olmalıdır.")
        }
        if (errors.isNotEmpty()) {
            return errorResult("elec_voltage_drop", "Gerilim Düşümü Hesaplama", errors, listOf("IEC_60364"))
        }

        // Sıcaklık düzeltmeli özdirenç: ρ(T) = ρ20 * (1 + α*(T - 20))
        val rhoAtTemp = material.resistivity20 * (1.0 + material.tempCoeffAlpha * (conductorTempC - 20.0))
        val lineResistanceOhm = (rhoAtTemp * lengthMeters) / crossSectionMm2
        val lineReactanceOhm = (reactanceOhmPerKm / 1000.0) * lengthMeters
        val sinPhi = sqrt((1.0 - cosPhi * cosPhi).coerceAtLeast(0.0))

        val deltaUVolts = phaseSystem.phaseFactor * currentAmps *
            (lineResistanceOhm * cosPhi + lineReactanceOhm * sinPhi)
        val deltaUPercent = (deltaUVolts / voltageVolts) * 100.0
        val loadEndVoltage = (voltageVolts - deltaUVolts).coerceAtLeast(0.0)

        val statusEval = when {
            deltaUPercent <= 3.0 -> "Aydınlatma (%3) ve Kuvvet (%5) Sınırlarına Uygun"
            deltaUPercent <= 5.0 -> "Kuvvet Tesisatı (%5) Sınırına Uygun (Aydınlatma %3 Üstünde)"
            else -> "SINIR AŞILDI (> %5) – Kesit Artırılmalı"
        }

        val warnings = mutableListOf(
            "IEC 60364-5-52 bilgilendirme sınırları: Aydınlatma devreleri için ≤ %3, diğer güç devreleri için ≤ %5 önerilir."
        )
        if (deltaUPercent > 5.0) {
            warnings.add("UYARI: Gerilim düşümü %${fmt(deltaUPercent, 2)} ile %5 sınırını aşmaktadır; daha büyük kesit seçin.")
        }

        return ElectricalCalculationResult(
            moduleKey = "elec_voltage_drop",
            titleTr = "Gerilim Düşümü Hesaplama",
            isValid = true,
            primaryLabel = "Gerilim Düşümü (%ΔU / ΔU)",
            primaryValue = "%${fmt(deltaUPercent, 2)} (${fmt(deltaUVolts, 2)} V)",
            primaryUnit = "",
            inputs = listOf(
                EngineeringParameterValue("sys", "Sistem & İletken", displayValue = "${phaseSystem.labelTr} • ${material.labelTr}"),
                EngineeringParameterValue("sec", "Kesit & Uzunluk", displayValue = "${fmt(crossSectionMm2, 1)} mm² • ${fmt(lengthMeters, 1)} m"),
                EngineeringParameterValue("cur", "Akım & Gerilim", currentAmps, "${fmt(currentAmps, 2)} A @ ${fmt(voltageVolts, 0)} V"),
                EngineeringParameterValue("pf", "cosφ / Sıcaklık", cosPhi, "cosφ=${fmt(cosPhi, 2)} • ${fmt(conductorTempC, 0)} °C")
            ),
            results = listOf(
                EngineeringParameterValue("du_v", "Gerilim Düşümü (ΔU)", deltaUVolts, fmt(deltaUVolts, 2), "V"),
                EngineeringParameterValue("du_pct", "Yüzde Gerilim Düşümü (%ΔU)", deltaUPercent, "%${fmt(deltaUPercent, 2)}"),
                EngineeringParameterValue("u_load", "Yük Ucu Gerilimi", loadEndVoltage, fmt(loadEndVoltage, 2), "V"),
                EngineeringParameterValue("r_line", "Tek Damar Hat Direnci (R_L)", lineResistanceOhm, fmt(lineResistanceOhm, 4), "Ω"),
                EngineeringParameterValue("x_line", "Tek Damar Hat Reaktansı (X_L)", lineReactanceOhm, fmt(lineReactanceOhm, 4), "Ω"),
                EngineeringParameterValue("eval", "Değerlendirme", displayValue = statusEval)
            ),
            formulas = listOf(
                EngineeringFormulaInfo(
                    "Gerilim Düşümü Denklemi",
                    "ΔU = ${if (phaseSystem == ElectricalPhaseSystem.SINGLE_PHASE) "2" else "√3"} · I · (R_L · cosφ + X_L · sinφ)",
                    "R_L = ρ(T) · L / S, X_L = X' · L / 1000",
                    "IEC_60364"
                ),
                EngineeringFormulaInfo("Yüzde Oran", "%ΔU = (ΔU / Un) × 100", "Un anma gerilimi", "IEC_60364")
            ),
            steps = listOf(
                "R_L = ${fmt(lineResistanceOhm, 4)} Ω (${fmt(conductorTempC, 0)} °C sıcaklıkta), X_L = ${fmt(lineReactanceOhm, 4)} Ω",
                "ΔU = ${fmt(deltaUVolts, 2)} V → %ΔU = %${fmt(deltaUPercent, 2)}",
                "Yük Ucu Gerilimi = ${fmt(loadEndVoltage, 2)} V ($statusEval)"
            ),
            standardReferences = listOf("IEC_60364", "IEC_60038"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = statusEval
        )
    }

    // =========================================================================
    // 4. ELEKTRİK MOTORU HESAPLAMA (IEC 60034-1, 1 Faz & 3 Faz)
    // =========================================================================
    fun calculateElectricalMotor(
        mechanicalPowerKw: Double,
        voltageVolts: Double,
        phaseSystem: ElectricalPhaseSystem,
        cosPhi: Double,
        efficiencyPercent: Double,
        ratedRpm: Double,
        poleCount: Int = 4,
        frequencyHz: Double = 50.0
    ): ElectricalCalculationResult {
        val errors = mutableListOf<String>()
        if (!mechanicalPowerKw.isFinite() || mechanicalPowerKw <= 0.0) errors.add("Motor gücü > 0 kW olmalıdır.")
        if (!voltageVolts.isFinite() || voltageVolts <= 0.0) errors.add("Gerilim > 0 V olmalıdır.")
        if (!cosPhi.isFinite() || cosPhi <= 0.0 || cosPhi > 1.0) errors.add("Güç faktörü (cosφ) (0, 1] aralığında olmalıdır.")
        if (!efficiencyPercent.isFinite() || efficiencyPercent <= 0.0 || efficiencyPercent > 100.0) errors.add("Motor verimi (0, 100] % aralığında olmalıdır.")
        if (!ratedRpm.isFinite() || ratedRpm <= 0.0) errors.add("Anma devri > 0 rpm olmalıdır.")
        if (poleCount < 2 || poleCount % 2 != 0) errors.add("Kutup sayısı (2p) pozitif çift tam sayı olmalıdır.")
        if (!frequencyHz.isFinite() || frequencyHz <= 0.0) errors.add("Frekans > 0 Hz olmalıdır.")
        if (errors.isNotEmpty()) {
            return errorResult("elec_motor", "Elektrik Motoru Hesaplama", errors, listOf("IEC_60034"))
        }

        val eta = efficiencyPercent / 100.0
        val electricalInputKw = mechanicalPowerKw / eta
        val apparentPowerKva = electricalInputKw / cosPhi
        val reactivePowerKvar = apparentPowerKva * sqrt((1.0 - cosPhi * cosPhi).coerceAtLeast(0.0))

        val phaseDivider = if (phaseSystem == ElectricalPhaseSystem.THREE_PHASE) sqrt(3.0) else 1.0
        val currentAmps = (electricalInputKw * 1000.0) / (phaseDivider * voltageVolts * cosPhi)

        val syncRpm = (120.0 * frequencyHz) / poleCount
        val slipPercent = if (syncRpm > ratedRpm) ((syncRpm - ratedRpm) / syncRpm) * 100.0 else 0.0
        val shaftTorqueNm = (9549.3 * mechanicalPowerKw) / ratedRpm
        val mechanicalPowerHp = EngineeringUnitSystem.convertOrNull(mechanicalPowerKw, "kW", "HP")
            ?: (mechanicalPowerKw * 1.341022)

        val warnings = mutableListOf(
            "Dolaylı/direkt (DOL) kalkışta demeraj akımı anma akımının yaklaşık 5–7 katına çıkabilir; kablo ve şalter seçiminde kalkış eğrisi (Tip C/D veya motor koruma) dikkate alınmalıdır."
        )
        if (ratedRpm > syncRpm) {
            warnings.add("Bilgi: Girilen devir (${ratedRpm.toInt()} rpm) 50 Hz senkron devrinden (${syncRpm.toInt()} rpm) yüksek; VFD frekans kontrolü varsayılıyor.")
        }

        return ElectricalCalculationResult(
            moduleKey = "elec_motor",
            titleTr = "Elektrik Motoru Hesaplama",
            isValid = true,
            primaryLabel = "Anma Motor Akımı (I_n)",
            primaryValue = fmt(currentAmps, 2),
            primaryUnit = "A",
            inputs = listOf(
                EngineeringParameterValue("p_kw", "Mekanik Mil Gücü (P_mek)", mechanicalPowerKw, "${fmt(mechanicalPowerKw, 2)} kW (${fmt(mechanicalPowerHp, 2)} HP)"),
                EngineeringParameterValue("sys", "Faz & Gerilim", voltageVolts, "${phaseSystem.labelTr}, ${fmt(voltageVolts, 0)}", "V"),
                EngineeringParameterValue("pf_eta", "cosφ / Verim (η)", cosPhi, "cosφ=${fmt(cosPhi, 2)} • η=%${fmt(efficiencyPercent, 1)}"),
                EngineeringParameterValue("rpm", "Devir & Kutup", ratedRpm, "${fmt(ratedRpm, 0)} rpm ($poleCount kutup @ ${fmt(frequencyHz, 0)} Hz)")
            ),
            results = listOf(
                EngineeringParameterValue("in", "Çekilen Anma Akımı (I_n)", currentAmps, fmt(currentAmps, 2), "A"),
                EngineeringParameterValue("t_nm", "Mil Anma Torku (T)", shaftTorqueNm, fmt(shaftTorqueNm, 2), "Nm"),
                EngineeringParameterValue("p_el", "Şebekeden Çekilen Aktif Güç (P_el)", electricalInputKw, fmt(electricalInputKw, 2), "kW"),
                EngineeringParameterValue("s_kva", "Görünür Güç (S)", apparentPowerKva, fmt(apparentPowerKva, 2), "kVA"),
                EngineeringParameterValue("q_kvar", "Reaktif Güç (Q)", reactivePowerKvar, fmt(reactivePowerKvar, 2), "kVAr"),
                EngineeringParameterValue("ns", "Senkron Devir (n_s)", syncRpm, fmt(syncRpm, 0), "rpm"),
                EngineeringParameterValue("slip", "Kayma (s)", slipPercent, "%${fmt(slipPercent, 2)}")
            ),
            formulas = listOf(
                EngineeringFormulaInfo(
                    "Motor Anma Akımı",
                    "I_n = P_mek / (${if (phaseSystem == ElectricalPhaseSystem.THREE_PHASE) "√3 · U" else "U"} · cosφ · η)",
                    "IEC 60034-1 motor güç dengesi",
                    "IEC_60034"
                ),
                EngineeringFormulaInfo("Mil Torku", "T = 9549.3 × P_mek(kW) / n(rpm)", "Döner mil mekanik torku", "IEC_60034"),
                EngineeringFormulaInfo("Senkron Devir", "n_s = 120 × f / 2p", "Stator döner alan hızı", "IEC_60034")
            ),
            steps = listOf(
                "P_el = ${fmt(mechanicalPowerKw, 2)} / ${fmt(eta, 3)} = ${fmt(electricalInputKw, 3)} kW",
                "I_n = ${fmt(currentAmps, 2)} A, T = ${fmt(shaftTorqueNm, 2)} Nm",
                "S = ${fmt(apparentPowerKva, 2)} kVA, Q = ${fmt(reactivePowerKvar, 2)} kVAr"
            ),
            standardReferences = listOf("IEC_60034", "IEC_60038"),
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "Motor tam yük akımı ${fmt(currentAmps, 2)} A, şaft torku ${fmt(shaftTorqueNm, 2)} Nm ve şebeke aktif talebi ${fmt(electricalInputKw, 2)} kW olarak hesaplanmıştır."
        )
    }

    // =========================================================================
    // 5. ÜÇ FAZLI SİSTEM HESAPLAMA (Hat/Faz Gerilimi, P, Q, S, cosφ)
    // =========================================================================
    fun calculateThreePhaseSystem(
        lineVoltageVolts: Double,
        lineCurrentAmps: Double,
        cosPhi: Double,
        isDeltaConnection: Boolean = false
    ): ElectricalCalculationResult {
        val errors = mutableListOf<String>()
        if (!lineVoltageVolts.isFinite() || lineVoltageVolts <= 0.0) errors.add("Hat gerilimi (U_L) > 0 V olmalıdır.")
        if (!lineCurrentAmps.isFinite() || lineCurrentAmps <= 0.0) errors.add("Hat akımı (I_L) > 0 A olmalıdır.")
        if (!cosPhi.isFinite() || cosPhi <= 0.0 || cosPhi > 1.0) errors.add("Güç faktörü (cosφ) (0, 1] aralığında olmalıdır.")
        if (errors.isNotEmpty()) {
            return errorResult("elec_three_phase", "Üç Fazlı Sistem Hesaplama", errors, listOf("IEC_60038"))
        }

        val root3 = sqrt(3.0)
        val phaseVoltageV = if (isDeltaConnection) lineVoltageVolts else lineVoltageVolts / root3
        val phaseCurrentA = if (isDeltaConnection) lineCurrentAmps / root3 else lineCurrentAmps

        val apparentS_va = root3 * lineVoltageVolts * lineCurrentAmps
        val apparentS_kva = apparentS_va / 1000.0
        val activeP_kw = apparentS_kva * cosPhi
        val sinPhi = sqrt((1.0 - cosPhi * cosPhi).coerceAtLeast(0.0))
        val reactiveQ_kvar = apparentS_kva * sinPhi
        val phiDeg = Math.toDegrees(kotlin.math.acos(cosPhi.coerceIn(-1.0, 1.0)))

        return ElectricalCalculationResult(
            moduleKey = "elec_three_phase",
            titleTr = "Üç Fazlı Sistem Hesaplama",
            isValid = true,
            primaryLabel = "Aktif Güç (P)",
            primaryValue = fmt(activeP_kw, 3),
            primaryUnit = "kW",
            inputs = listOf(
                EngineeringParameterValue("conn", "Bağlantı Tipi", displayValue = if (isDeltaConnection) "Üçgen (Δ)" else "Yıldız (Y)"),
                EngineeringParameterValue("ul", "Hat Gerilimi (U_L)", lineVoltageVolts, fmt(lineVoltageVolts, 1), "V"),
                EngineeringParameterValue("il", "Hat Akımı (I_L)", lineCurrentAmps, fmt(lineCurrentAmps, 2), "A"),
                EngineeringParameterValue("pf", "Güç Faktörü (cosφ)", cosPhi, fmt(cosPhi, 3))
            ),
            results = listOf(
                EngineeringParameterValue("p", "Aktif Güç (P)", activeP_kw, fmt(activeP_kw, 3), "kW"),
                EngineeringParameterValue("s", "Görünür Güç (S)", apparentS_kva, fmt(apparentS_kva, 3), "kVA"),
                EngineeringParameterValue("q", "Reaktif Güç (Q)", reactiveQ_kvar, fmt(reactiveQ_kvar, 3), "kVAr"),
                EngineeringParameterValue("u_ph", "Faz Gerilimi (U_ph)", phaseVoltageV, fmt(phaseVoltageV, 2), "V"),
                EngineeringParameterValue("i_ph", "Faz Akımı (I_ph)", phaseCurrentA, fmt(phaseCurrentA, 2), "A"),
                EngineeringParameterValue("phi", "Faz Açısı (φ)", phiDeg, fmt(phiDeg, 2), "°")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Üç Faz Aktif / Görünür / Reaktif Güç", "S = √3·U_L·I_L | P = S·cosφ | Q = S·sinφ", "Simetrik dengeli 3 faz sistem", "IEC_60038"),
                EngineeringFormulaInfo(
                    if (isDeltaConnection) "Üçgen (Δ) İlişkisi" else "Yıldız (Y) İlişkisi",
                    if (isDeltaConnection) "U_ph = U_L, I_ph = I_L / √3" else "U_ph = U_L / √3, I_ph = I_L",
                    "Dengeli faz dağılımı",
                    "IEC_60038"
                )
            ),
            steps = listOf(
                "S = √3 × ${fmt(lineVoltageVolts, 1)} × ${fmt(lineCurrentAmps, 2)} / 1000 = ${fmt(apparentS_kva, 3)} kVA",
                "P = ${fmt(apparentS_kva, 3)} × ${fmt(cosPhi, 3)} = ${fmt(activeP_kw, 3)} kW",
                "Q = ${fmt(apparentS_kva, 3)} × ${fmt(sinPhi, 3)} = ${fmt(reactiveQ_kvar, 3)} kVAr"
            ),
            standardReferences = listOf("IEC_60038", "ISO_80000"),
            assumptionsAndWarnings = listOf(
                "Dengeli 3 faz simetrik yük ve harmoniksiz sinüzoidal dalga şekli varsayılmıştır.",
                "Faz açısı φ = ${fmt(phiDeg, 1)}°; dengesiz faz akımlarında nötr akımı ayrıca kontrol edilmelidir."
            ),
            technicalExplanationTr = "${if (isDeltaConnection) "Üçgen" else "Yıldız"} bağlantılı simetrik 3 fazlı yükte görünür güç ${fmt(apparentS_kva, 2)} kVA, aktif güç ${fmt(activeP_kw, 2)} kW elde edilmiştir."
        )
    }
}
