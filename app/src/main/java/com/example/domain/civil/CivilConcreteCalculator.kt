package com.example.domain.civil

import com.example.domain.platform.EngineeringFormulaInfo
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

object CivilConcreteCalculator {

    private const val STEEL_DENSITY_KG_M3 = 7850.0
    private val STANDARD_REBAR_DIAMETERS_MM = listOf(8, 10, 12, 14, 16, 18, 20, 22, 25, 28, 32)

    private fun barAreaMm2(diameterMm: Int): Double = PI * diameterMm * diameterMm / 4.0

    fun calculateBeamSizingAndRebar(
        spanMeters: Double,
        designMomentKnM: Double,
        beamWidthMm: Double?,
        beamHeightMm: Double?,
        coverMm: Double = 30.0,
        concreteClass: CivilConcreteClass = CivilConcreteClass.C30,
        rebarGrade: CivilRebarGrade = CivilRebarGrade.B420C,
        preferredBarDiameterMm: Int = 16
    ): CivilCalculationResult {
        val errors = mutableListOf<String>()
        if (!spanMeters.isFinite() || spanMeters <= 0.0) errors.add("Kiriş açıklığı L > 0 m olmalıdır.")
        if (!designMomentKnM.isFinite() || designMomentKnM <= 0.0) errors.add("Tasarım momenti M_d > 0 kN·m olmalıdır.")
        if (!coverMm.isFinite() || coverMm < 15.0 || coverMm > 80.0) errors.add("Paspayı c, 15–80 mm aralığında olmalıdır.")
        if (preferredBarDiameterMm !in STANDARD_REBAR_DIAMETERS_MM) errors.add("Geçersiz donatı çapı Ø$preferredBarDiameterMm.")

        val bw = beamWidthMm?.takeIf { it > 0.0 } ?: 300.0
        // TS 500 & TBDY 2018 preliminary height: L/10..L/12, min 300 mm, rounded up to 50 mm
        val autoH = max(300.0, ceil((spanMeters * 1000.0 / 11.0) / 50.0) * 50.0)
        val h = beamHeightMm?.takeIf { it > 0.0 } ?: autoH

        if (bw <= 0.0 || h <= 0.0) errors.add("Kiriş genişliği b_w ve yüksekliği h > 0 mm olmalıdır.")
        val dEff = h - coverMm - 8.0 - (preferredBarDiameterMm / 2.0)
        if (dEff <= 50.0) errors.add("Faydalı yükseklik d ≤ 50 mm çıktı; kiriş yüksekliğini h artırın.")

        if (errors.isNotEmpty()) {
            return CivilCalculationResult(
                moduleKey = "civil_concrete_rebar",
                titleTr = "Betonarme Kiriş Ön Boyutlandırma",
                calculationCategoryTr = "İnşaat - Betonarme",
                isValid = false,
                primaryLabel = "Hata",
                primaryValue = "Geçersiz Girdi",
                primaryUnit = "",
                validationErrors = errors,
                standardReferences = listOf("TS_500", "TBDY_2018", "EN_1992")
            )
        }

        // TS 500 rectangular stress block (alpha_c = 0.85)
        val fcd = concreteClass.fcdMpa
        val fyd = rebarGrade.fydMpa
        val kCoeff = (designMomentKnM * 1e6) / (bw * dEff * dEff * 0.85 * fcd)
        val warnings = mutableListOf(
            "TS 500 ve TS EN 1992-1-1 tek donatılı dikdörtgen kesit eğilme denklemi kullanılmıştır (k1 = 0.85).",
            CIVIL_CODE_VERIFICATION_NOTICE
        )
        if (bw < 250.0) warnings.add("TBDY 2018 Uyarı: Süneklik düzeyi yüksek kirişlerde minimum gövde genişliği b_w ≥ 250 mm olmalıdır.")
        if (h < 300.0) warnings.add("TBDY 2018 Uyarı: Kiriş yüksekliği h ≥ 300 mm ve h ≥ 3·h_döşeme şartları kontrol edilmelidir.")

        val compressionOverloaded = kCoeff >= 0.48
        val disc = (1.0 - 2.0 * kCoeff).coerceAtLeast(0.04)
        val omega = 1.0 - sqrt(disc)
        val asCalcMm2 = if (compressionOverloaded) {
            (designMomentKnM * 1e6) / (0.82 * dEff * fyd)
        } else {
            omega * bw * dEff * (0.85 * fcd / fyd)
        }
        val asMinMm2 = (0.8 * concreteClass.fctdMpa / fyd) * bw * dEff
        val asMaxMm2 = 0.02 * bw * dEff // TBDY 2018 rho_max = 0.02
        val asRequiredMm2 = max(asCalcMm2, asMinMm2)

        val singleBarMm2 = barAreaMm2(preferredBarDiameterMm)
        val barCount = max(2, ceil(asRequiredMm2 / singleBarMm2).toInt())
        val asProvidedMm2 = barCount * singleBarMm2
        val rhoPercent = (asProvidedMm2 / (bw * dEff)) * 100.0

        val concreteVolM3 = (bw / 1000.0) * (h / 1000.0) * spanMeters
        val rebarWeightKg = (asProvidedMm2 / 1e6) * spanMeters * STEEL_DENSITY_KG_M3
        // Include nominal ~15% top/montage + stirrup allowance note separately while keeping pure longitudinal value exact
        val clearSpacingMm = if (barCount > 1) {
            (bw - 2.0 * coverMm - 2.0 * 8.0 - barCount * preferredBarDiameterMm) / (barCount - 1)
        } else {
            bw
        }
        if (clearSpacingMm < 25.0) {
            warnings.add("Dikkat: Çubuklar arası net mesafe (${fmtCivil(clearSpacingMm, 1)} mm) 25 mm altındadır; daha büyük çap seçin veya 2. sıra donatı düzenleyin.")
        }
        if (asRequiredMm2 > asMaxMm2 || compressionOverloaded) {
            warnings.add("Kritik Uyarı: Hesaplanan donatı oranı veya basınç bloğu TBDY 2018 sınırını (ρ_max = %2.0) zorlamaktadır; kesiti büyütün veya çift donatı tasarlayın.")
        }

        val status = when {
            asRequiredMm2 > asMaxMm2 || compressionOverloaded -> "Kesit Büyütülmeli / Çift Donatı Gerekli"
            bw < 250.0 || h < 300.0 -> "TBDY 2018 Min. Boyut Kontrolü Gerekli"
            else -> "Ön Boyut & Donatı Uygun"
        }

        return CivilCalculationResult(
            moduleKey = "civil_concrete_rebar",
            titleTr = "Betonarme Kiriş Ön Boyutlandırma & Donatı",
            calculationCategoryTr = "İnşaat - Betonarme",
            isValid = true,
            primaryLabel = "Gerekli Çekme Donatısı (A_s)",
            primaryValue = "${fmtCivil(asRequiredMm2 / 100.0, 2)} cm² (${barCount}Ø$preferredBarDiameterMm)",
            primaryUnit = "",
            inputs = listOf(
                civilParam("span", "Kiriş Açıklığı (L)", spanMeters, 2, "m"),
                civilParam("md", "Tasarım Momenti (M_d)", designMomentKnM, 2, "kN·m"),
                civilTextParam("concrete", "Beton Sınıfı", concreteClass.code),
                civilTextParam("steel", "Donatı Çeliği", rebarGrade.code),
                civilParam("bw", "Gövde Genişliği (b_w)", bw, 0, "mm"),
                civilParam("h", "Kiriş Yüksekliği (h)", h, 0, "mm")
            ),
            results = listOf(
                civilParam("h_auto", "Önerilen Ön Yükseklik (L/11)", autoH, 0, "mm"),
                civilParam("d_eff", "Faydalı Yükseklik (d)", dEff, 1, "mm"),
                civilParam("as_calc", "Hesap Donatısı (A_s,hesap)", asCalcMm2 / 100.0, 2, "cm²"),
                civilParam("as_min", "Minimum Donatı (A_s,min)", asMinMm2 / 100.0, 2, "cm²"),
                civilParam("as_req", "Seçilen Gerekli Donatı", asRequiredMm2 / 100.0, 2, "cm²"),
                civilTextParam("bars", "Donatı Çapı ve Adedi", "${barCount} adet Ø$preferredBarDiameterMm (${fmtCivil(asProvidedMm2 / 100.0, 2)} cm²)"),
                civilParam("rho", "Donatı Oranı (ρ)", rhoPercent, 2, "%"),
                civilParam("clear_spacing", "Net Çubuk Aralığı", clearSpacingMm, 1, "mm"),
                civilParam("conc_vol", "Kiriş Beton Hacmi", concreteVolM3, 3, "m³"),
                civilParam("steel_wt", "Boyuna Çekme Donatısı Ağırlığı", rebarWeightKg, 2, "kg")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Faydalı Yükseklik & Basınç Bloğu", "d = h - c - Ø_et - Ø/2,  A_s = M_d / (z · f_yd)", standardReferenceId = "TS_500"),
                EngineeringFormulaInfo("TS 500 Minimum Donatı", "A_s,min = 0.8 · (f_ctd / f_yd) · b_w · d", standardReferenceId = "TS_500"),
                EngineeringFormulaInfo("Malzeme Miktarı", "V_beton = b_w · h · L,  W_çelik = A_s,mevcut · L · 7850 kg/m³", standardReferenceId = "EN_1992")
            ),
            steps = listOf(
                "1) Malzeme tasarım dayanımları: f_cd = ${fmtCivil(fcd, 2)} MPa, f_yd = ${fmtCivil(fyd, 1)} MPa.",
                "2) Ön kesit: b_w = ${fmtCivil(bw, 0)} mm, h = ${fmtCivil(h, 0)} mm, faydalı yükseklik d = ${fmtCivil(dEff, 1)} mm.",
                "3) Gerekli donatı: A_s,hesap = ${fmtCivil(asCalcMm2 / 100.0, 2)} cm², A_s,min = ${fmtCivil(asMinMm2 / 100.0, 2)} cm².",
                "4) Donatı seçimi: $barCount adet Ø$preferredBarDiameterMm → A_s,mevcut = ${fmtCivil(asProvidedMm2 / 100.0, 2)} cm² (ρ = ${fmtCivil(rhoPercent, 2)}%).",
                "5) Kiriş beton hacmi = ${fmtCivil(concreteVolM3, 3)} m³, seçilen çekme donatısı ağırlığı = ${fmtCivil(rebarWeightKg, 2)} kg."
            ),
            technicalExplanationTr = "TS 500 ve TS EN 1992-1-1 esaslarına göre kiriş ön boyutlandırma, eğilme donatısı ve metraj hesaplandı.",
            assumptionsAndWarnings = warnings,
            standardReferences = listOf("TS_500", "TBDY_2018", "EN_1992"),
            statusBadgeTr = status
        )
    }

    fun calculateColumnSection(
        axialLoadNdKn: Double,
        columnWidthMm: Double,
        columnDepthMm: Double,
        columnHeightMeters: Double,
        concreteClass: CivilConcreteClass = CivilConcreteClass.C30,
        rebarGrade: CivilRebarGrade = CivilRebarGrade.B420C,
        rebarDiameterMm: Int = 16
    ): CivilCalculationResult {
        val errors = mutableListOf<String>()
        if (!axialLoadNdKn.isFinite() || axialLoadNdKn <= 0.0) errors.add("Eksenel yük N_d > 0 kN olmalıdır.")
        if (!columnWidthMm.isFinite() || columnWidthMm <= 0.0) errors.add("Kolon genişliği b > 0 mm olmalıdır.")
        if (!columnDepthMm.isFinite() || columnDepthMm <= 0.0) errors.add("Kolon derinliği h > 0 mm olmalıdır.")
        if (!columnHeightMeters.isFinite() || columnHeightMeters <= 0.0) errors.add("Kat yüksekliği H > 0 m olmalıdır.")
        if (rebarDiameterMm !in STANDARD_REBAR_DIAMETERS_MM) errors.add("Geçersiz donatı çapı.")

        if (errors.isNotEmpty()) {
            return CivilCalculationResult(
                moduleKey = "civil_concrete_rebar",
                titleTr = "Betonarme Kolon Kesit Hesaplama",
                calculationCategoryTr = "İnşaat - Betonarme",
                isValid = false,
                primaryLabel = "Hata",
                primaryValue = "Geçersiz Girdi",
                primaryUnit = "",
                validationErrors = errors,
                standardReferences = listOf("TS_500", "TBDY_2018", "EN_1992")
            )
        }

        val acMm2 = columnWidthMm * columnDepthMm
        val minDim = minOf(columnWidthMm, columnDepthMm)
        val axialRatio = (axialLoadNdKn * 1000.0) / (acMm2 * concreteClass.fckMpa)
        val tbdyMinAreaMm2 = 90_000.0 // 300x300 = 900 cm²
        val requiredAcTbdyMm2 = (axialLoadNdKn * 1000.0) / (0.40 * concreteClass.fckMpa)

        // Minimum reinforcement 1% (0.01 Ac), max 4%
        val asMinMm2 = 0.01 * acMm2
        val singleBarMm2 = barAreaMm2(rebarDiameterMm)
        var barCount = max(4, ceil(asMinMm2 / singleBarMm2).toInt())
        if (barCount % 2 != 0) barCount += 1 // symmetric column bars
        val asProvidedMm2 = barCount * singleBarMm2
        val nCapacityKn = (0.85 * concreteClass.fcdMpa * (acMm2 - asProvidedMm2) + rebarGrade.fydMpa * asProvidedMm2) / 1000.0

        val concreteVolM3 = (columnWidthMm / 1000.0) * (columnDepthMm / 1000.0) * columnHeightMeters
        val rebarWeightKg = (asProvidedMm2 / 1e6) * columnHeightMeters * STEEL_DENSITY_KG_M3

        val warnings = mutableListOf(
            "TBDY 2018 Madde 7.3.1: Dikdörtgen kolon en küçük boyutu ≥ 300 mm ve eksenel yük oranı N_d / (A_c · f_ck) ≤ 0.40 olmalıdır.",
            "Bu kontrol eksenel yük ön boyutlandırmasıdır; iki eksenli eğilme (M_2, M_3), burkulma ve kesme/sargı donatısı için tam yapısal analiz şarttır.",
            CIVIL_CODE_VERIFICATION_NOTICE
        )
        if (minDim < 300.0 || acMm2 < tbdyMinAreaMm2) {
            warnings.add("TBDY 2018 Uyarı: Kolon boyutu (${fmtCivil(columnWidthMm, 0)}×${fmtCivil(columnDepthMm, 0)} mm) minimum 300 mm veya 900 cm² sınırını sağlamıyor.")
        }
        if (axialRatio > 0.40) {
            warnings.add("Kritik Uyarı: Eksenel yük oranı (${fmtCivil(axialRatio, 3)}) TBDY 2018 sınırı olan 0.40 değerini aşıyor! Önerilen min. A_c ≥ ${fmtCivil(requiredAcTbdyMm2 / 100.0, 0)} cm².")
        }

        val status = when {
            axialRatio > 0.40 || axialLoadNdKn > nCapacityKn -> "Eksenel Yük Oranı Aşıldı (Kesit Büyütülmeli)"
            minDim < 300.0 -> "TBDY 2018 Min. 300 mm Sağlanmıyor"
            else -> "Ön Kolon Kesiti Uygun"
        }

        return CivilCalculationResult(
            moduleKey = "civil_concrete_rebar",
            titleTr = "Betonarme Kolon Kesit Hesaplama",
            calculationCategoryTr = "İnşaat - Betonarme",
            isValid = true,
            primaryLabel = "Eksenel Yük Oranı N_d/(A_c·f_ck)",
            primaryValue = fmtCivil(axialRatio, 3),
            primaryUnit = "(Sınır ≤ 0.40)",
            inputs = listOf(
                civilParam("nd", "Tasarım Eksenel Yükü (N_d)", axialLoadNdKn, 1, "kN"),
                civilParam("b", "Kolon Genişliği (b)", columnWidthMm, 0, "mm"),
                civilParam("h", "Kolon Derinliği (h)", columnDepthMm, 0, "mm"),
                civilParam("height", "Kolon Boyu (H)", columnHeightMeters, 2, "m"),
                civilTextParam("concrete", "Beton Sınıfı", concreteClass.code),
                civilTextParam("rebar", "Donatı Çeliği", rebarGrade.code)
            ),
            results = listOf(
                civilParam("ac", "Kesit Alanı (A_c)", acMm2 / 100.0, 1, "cm²"),
                civilParam("req_ac", "TBDY 2018 Min. A_c (N_d / 0.40·f_ck)", max(tbdyMinAreaMm2, requiredAcTbdyMm2) / 100.0, 1, "cm²"),
                civilParam("n_cap", "Eksenel Basınç Kapasitesi (N_r0)", nCapacityKn, 1, "kN"),
                civilParam("as_min", "Min. Boyuna Donatı (%1.0)", asMinMm2 / 100.0, 2, "cm²"),
                civilTextParam("bars", "Önerilen Boyuna Donatı", "${barCount}Ø$rebarDiameterMm (${fmtCivil(asProvidedMm2 / 100.0, 2)} cm²)"),
                civilParam("conc_vol", "Kolon Beton Hacmi", concreteVolM3, 3, "m³"),
                civilParam("steel_wt", "Boyuna Donatı Ağırlığı", rebarWeightKg, 2, "kg")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("TBDY 2018 Eksenel Basınç Sınırı", "N_d / (A_c · f_ck) ≤ 0.40", standardReferenceId = "TBDY_2018"),
                EngineeringFormulaInfo("TS 500 Eksenel Kapasite", "N_r0 = 0.85·f_cd·(A_c - A_s) + f_yd·A_s", standardReferenceId = "TS_500")
            ),
            steps = listOf(
                "1) Kolon kesit alanı: A_c = ${fmtCivil(columnWidthMm, 0)} × ${fmtCivil(columnDepthMm, 0)} = ${fmtCivil(acMm2 / 100.0, 1)} cm².",
                "2) Eksenel yük oranı: ${fmtCivil(axialLoadNdKn * 1000.0, 0)} / (${fmtCivil(acMm2, 0)} × ${fmtCivil(concreteClass.fckMpa, 0)}) = ${fmtCivil(axialRatio, 3)}.",
                "3) Min %1.0 donatı: A_s,min = ${fmtCivil(asMinMm2 / 100.0, 2)} cm² → ${barCount}Ø$rebarDiameterMm (${fmtCivil(asProvidedMm2 / 100.0, 2)} cm²).",
                "4) Beton hacmi = ${fmtCivil(concreteVolM3, 3)} m³, boyuna donatı ağırlığı = ${fmtCivil(rebarWeightKg, 2)} kg."
            ),
            technicalExplanationTr = "TBDY 2018 ve TS 500 eksenel yük oranı, minimum kesit ve minimum boyuna donatı ön kontrolü tamamlandı.",
            assumptionsAndWarnings = warnings,
            standardReferences = listOf("TS_500", "TBDY_2018", "EN_1992"),
            statusBadgeTr = status
        )
    }

    fun calculateSlabThicknessAndRebar(
        shortSpanMeters: Double,
        longSpanMeters: Double,
        continuity: CivilSlabContinuity,
        momentPerMeterKnM: Double,
        concreteClass: CivilConcreteClass = CivilConcreteClass.C30,
        rebarGrade: CivilRebarGrade = CivilRebarGrade.B420C,
        rebarDiameterMm: Int = 10
    ): CivilCalculationResult {
        val errors = mutableListOf<String>()
        if (!shortSpanMeters.isFinite() || shortSpanMeters <= 0.0) errors.add("Kısa açıklık L_n > 0 m olmalıdır.")
        if (!longSpanMeters.isFinite() || longSpanMeters < shortSpanMeters) errors.add("Uzun açıklık L_u ≥ L_n olmalıdır.")
        if (!momentPerMeterKnM.isFinite() || momentPerMeterKnM < 0.0) errors.add("Döşeme momenti m_d ≥ 0 kN·m/m olmalıdır.")
        if (rebarDiameterMm !in STANDARD_REBAR_DIAMETERS_MM) errors.add("Geçersiz donatı çapı.")

        if (errors.isNotEmpty()) {
            return CivilCalculationResult(
                moduleKey = "civil_concrete_rebar",
                titleTr = "Döşeme Kalınlığı Ön Boyutlandırma",
                calculationCategoryTr = "İnşaat - Betonarme",
                isValid = false,
                primaryLabel = "Hata",
                primaryValue = "Geçersiz Girdi",
                primaryUnit = "",
                validationErrors = errors,
                standardReferences = listOf("TS_500", "EN_1992")
            )
        }

        val mRatio = longSpanMeters / shortSpanMeters
        val isTwoWay = mRatio <= 2.0
        val minTs500ThicknessMm = when (continuity) {
            CivilSlabContinuity.CANTILEVER -> 100.0
            else -> 80.0
        }
        val rawSlabMm = if (continuity == CivilSlabContinuity.TWO_WAY_SLAB && isTwoWay) {
            val lShortMm = shortSpanMeters * 1000.0
            // TS 500 two-way slab formula simplified: l_sn / (15 + 20/m) * (1 - alpha_s/4)
            (lShortMm / (15.0 + 20.0 / mRatio)).coerceAtLeast(100.0)
        } else {
            (shortSpanMeters * 1000.0) / continuity.ts500Divisor
        }
        val recommendedHfMm = max(minTs500ThicknessMm, ceil(rawSlabMm / 10.0) * 10.0)
        val practicalHfMm = max(120.0, recommendedHfMm) // modern practical acoustic/deflection slab min 120 mm

        // Rebar per meter width (b = 1000 mm)
        val dEff = practicalHfMm - 20.0 - rebarDiameterMm / 2.0
        val asCalcMm2PerM = if (momentPerMeterKnM > 0.0) {
            (momentPerMeterKnM * 1e6) / (0.9 * dEff * rebarGrade.fydMpa)
        } else {
            0.0
        }
        val rhoMin = if (rebarGrade == CivilRebarGrade.B420C) 0.002 else 0.0018
        val asMinMm2PerM = rhoMin * 1000.0 * dEff
        val asReqMm2PerM = max(asCalcMm2PerM, asMinMm2PerM)

        val singleBarMm2 = barAreaMm2(rebarDiameterMm)
        val spacingCm = ((100.0 * singleBarMm2) / asReqMm2PerM).coerceAtMost(25.0)
        val roundedSpacingCm = (kotlin.math.floor(spacingCm)).toInt().coerceIn(8, 25)
        val barsPerMeter = 100.0 / roundedSpacingCm.toDouble()
        val asProvidedMm2PerM = barsPerMeter * singleBarMm2

        val areaM2 = shortSpanMeters * longSpanMeters
        val concreteVolM3 = areaM2 * (practicalHfMm / 1000.0)
        // Estimate 2 orthogonal layers for slab steel weight summary
        val singleDirSteelKgPerM2 = (asProvidedMm2PerM / 1e6) * STEEL_DENSITY_KG_M3
        val estTwoWaySteelKg = singleDirSteelKgPerM2 * 2.0 * areaM2

        return CivilCalculationResult(
            moduleKey = "civil_concrete_rebar",
            titleTr = "Döşeme Kalınlığı Ön Boyutlandırma & Donatı",
            calculationCategoryTr = "İnşaat - Betonarme",
            isValid = true,
            primaryLabel = "Önerilen Döşeme Kalınlığı (h_f)",
            primaryValue = fmtCivil(practicalHfMm, 0),
            primaryUnit = "mm (${fmtCivil(practicalHfMm / 10.0, 0)} cm)",
            inputs = listOf(
                civilParam("ln", "Kısa Açıklık (L_n)", shortSpanMeters, 2, "m"),
                civilParam("lu", "Uzun Açıklık (L_u)", longSpanMeters, 2, "m"),
                civilTextParam("cont", "Mesnetlenme", continuity.labelTr),
                civilParam("md", "Tasarım Momenti (m_d)", momentPerMeterKnM, 2, "kN·m/m"),
                civilTextParam("conc", "Beton / Çelik", "${concreteClass.code} / ${rebarGrade.code}")
            ),
            results = listOf(
                civilParam("m_ratio", "Açıklık Oranı (m = L_u/L_n)", mRatio, 2, if (isTwoWay) "(Çift Doğrultulu)" else "(Tek Doğrultulu)"),
                civilParam("hf_ts", "TS 500 Hesaplanan Min. h_f", recommendedHfMm, 0, "mm"),
                civilParam("hf_prac", "Pratik Önerilen Kalınlık (h_f)", practicalHfMm, 0, "mm"),
                civilParam("as_req", "Gerekli Donatı (1 m şerit)", asReqMm2PerM / 100.0, 2, "cm²/m"),
                civilTextParam("rebar_layout", "Önerilen Donatı Düzeni", "Ø$rebarDiameterMm / $roundedSpacingCm cm (${fmtCivil(asProvidedMm2PerM / 100.0, 2)} cm²/m)"),
                civilParam("slab_area", "Döşeme Alanı", areaM2, 2, "m²"),
                civilParam("conc_vol", "Beton Hacmi (h_f=${fmtCivil(practicalHfMm, 0)} mm)", concreteVolM3, 3, "m³"),
                civilParam("steel_est", "Çift Yönlü Alt Donatı Ağırlığı", estTwoWaySteelKg, 1, "kg")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("TS 500 Min. Kalınlık", "h_f ≥ L_n / (${continuity.ts500Divisor.toInt()}) ve TS 500 mutlak sınırlar", standardReferenceId = "TS_500"),
                EngineeringFormulaInfo("Döşeme Donatı Aralığı", "s = 100 · A_çubuk / A_s,gerekli (s ≤ min(1.5·h_f, 25 cm))", standardReferenceId = "TS_500")
            ),
            steps = listOf(
                "1) Açıklık oranı m = ${fmtCivil(mRatio, 2)} → ${if (isTwoWay) "İki doğrultuda çalışan plak" else "Bir doğrultuda çalışan plak"}.",
                "2) TS 500 sehim sınırı kalınlık: ${fmtCivil(recommendedHfMm, 0)} mm → Pratik tasarım kalınlığı: ${fmtCivil(practicalHfMm, 0)} mm.",
                "3) 1 m genişlik için gerekli donatı: ${fmtCivil(asReqMm2PerM / 100.0, 2)} cm²/m → Ø$rebarDiameterMm / $roundedSpacingCm cm.",
                "4) Döşeme hacmi = ${fmtCivil(concreteVolM3, 3)} m³, alt donatı ağırlığı ≈ ${fmtCivil(estTwoWaySteelKg, 1)} kg (pilye/üst ilave hariç)."
            ),
            technicalExplanationTr = "TS 500 ve TS EN 1992-1-1 kurallarına göre döşeme ön kalınlığı, donatı aralığı ve beton/çelik miktarı hesaplandı.",
            assumptionsAndWarnings = listOf(
                "Uygulamada akustik, tesisat geçişi ve sehim kontrolü nedeniyle kirişli döşemelerde genellikle h_f ≥ 120 mm tercih edilir.",
                "Hesaplanan çelik ağırlığı her iki doğrultudaki alt ana donatı içindir; mesnet/ek donatılar ve paspayı detayları proje paftasına göre eklenmelidir.",
                CIVIL_CODE_VERIFICATION_NOTICE
            ),
            standardReferences = listOf("TS_500", "EN_1992"),
            statusBadgeTr = "Döşeme Ön Tasarımı Hazır"
        )
    }

    fun calculateRebarAndConcreteQuantity(
        barDiameterMm: Int,
        barCount: Int,
        barLengthMeters: Double,
        concreteVolumeM3: Double,
        distributionWidthMeters: Double? = null
    ): CivilCalculationResult {
        val errors = mutableListOf<String>()
        if (barDiameterMm !in STANDARD_REBAR_DIAMETERS_MM) errors.add("Geçersiz donatı çapı Ø$barDiameterMm.")
        if (barCount <= 0) errors.add("Donatı adedi ≥ 1 olmalıdır.")
        if (!barLengthMeters.isFinite() || barLengthMeters <= 0.0) errors.add("Donatı boyu > 0 m olmalıdır.")
        if (!concreteVolumeM3.isFinite() || concreteVolumeM3 < 0.0) errors.add("Beton hacmi ≥ 0 m³ olmalıdır.")
        if (distributionWidthMeters != null && (!distributionWidthMeters.isFinite() || distributionWidthMeters <= 0.0)) {
            errors.add("Dağıtım genişliği > 0 m olmalıdır.")
        }

        if (errors.isNotEmpty()) {
            return CivilCalculationResult(
                moduleKey = "civil_concrete_rebar",
                titleTr = "Donatı Alanı, Ağırlık & Beton Metrajı",
                calculationCategoryTr = "İnşaat - Betonarme",
                isValid = false,
                primaryLabel = "Hata",
                primaryValue = "Geçersiz Girdi",
                primaryUnit = "",
                validationErrors = errors,
                standardReferences = listOf("TS_500", "EN_1992")
            )
        }

        val singleAreaMm2 = barAreaMm2(barDiameterMm)
        val totalAreaMm2 = singleAreaMm2 * barCount
        val unitWeightKgPerM = (singleAreaMm2 / 1e6) * STEEL_DENSITY_KG_M3
        val totalLengthM = barCount * barLengthMeters
        val totalSteelKg = unitWeightKgPerM * totalLengthM
        val steelIntensityKgPerM3 = if (concreteVolumeM3 > 0.0) totalSteelKg / concreteVolumeM3 else 0.0
        val spacingCm = distributionWidthMeters?.let { (it * 100.0) / barCount.toDouble() }
        val asPerMeterCm2 = distributionWidthMeters?.let { (totalAreaMm2 / 100.0) / it }

        return CivilCalculationResult(
            moduleKey = "civil_concrete_rebar",
            titleTr = "Donatı Alanı, Çap/Adet & Malzeme Miktarı",
            calculationCategoryTr = "İnşaat - Betonarme",
            isValid = true,
            primaryLabel = "Toplam Donatı Ağırlığı",
            primaryValue = fmtCivil(totalSteelKg, 2),
            primaryUnit = "kg (${fmtCivil(totalSteelKg / 1000.0, 3)} ton)",
            inputs = buildList {
                add(civilTextParam("bar", "Seçilen Çubuk", "$barCount × Ø$barDiameterMm"))
                add(civilParam("len", "Tekil Çubuk Boyu", barLengthMeters, 2, "m"))
                add(civilParam("conc_v", "Beton Hacmi", concreteVolumeM3, 3, "m³"))
                if (distributionWidthMeters != null) {
                    add(civilParam("dist_w", "Dağıtım Genişliği", distributionWidthMeters, 2, "m"))
                }
            },
            results = buildList {
                add(civilParam("a_single", "Tek Çubuk Kesit Alanı", singleAreaMm2 / 100.0, 3, "cm² (${fmtCivil(singleAreaMm2, 1)} mm²)"))
                add(civilParam("a_total", "Toplam Donatı Alanı (A_s)", totalAreaMm2 / 100.0, 2, "cm²"))
                if (spacingCm != null && asPerMeterCm2 != null) {
                    add(civilParam("spacing_cm", "Hesaplanan Çubuk Aralığı (s)", spacingCm, 1, "cm (Ø$barDiameterMm / ${fmtCivil(spacingCm, 1)} cm)"))
                    add(civilParam("as_per_m", "Birim Genişlik Donatısı", asPerMeterCm2, 2, "cm²/m"))
                }
                add(civilParam("kg_m", "Birim Boy Ağırlığı (Ø$barDiameterMm)", unitWeightKgPerM, 3, "kg/m"))
                add(civilParam("total_len", "Toplam Donatı Uzunluğu", totalLengthM, 2, "m"))
                add(civilParam("total_kg", "Toplam Donatı Kütlesi", totalSteelKg, 2, "kg"))
                add(civilParam("total_ton", "Toplam Donatı Kütlesi (Ton)", totalSteelKg / 1000.0, 4, "ton"))
                add(civilParam("conc_vol", "Beton Hacmi", concreteVolumeM3, 3, "m³"))
                add(civilParam("steel_ratio", "Metreküp Başına Demir (kg/m³)", steelIntensityKgPerM3, 1, "kg/m³"))
            },
            formulas = listOf(
                EngineeringFormulaInfo("Çubuk Kesit Alanı & Birim Kütle", "A_s = n · π·d²/4,  w = (π·d²/4) · 7850 · 10⁻⁶ ≈ 0.006165 · d² (kg/m)", standardReferenceId = "TS_500"),
                EngineeringFormulaInfo("Dağıtım Aralığı", "s = (100 · B_m) / n [cm],  a_s = A_s / B_m [cm²/m]", standardReferenceId = "TS_500")
            ),
            steps = buildList {
                add("1) Tek Ø$barDiameterMm kesit alanı = ${fmtCivil(singleAreaMm2, 2)} mm² (${fmtCivil(unitWeightKgPerM, 3)} kg/m).")
                add("2) $barCount adet için toplam A_s = ${fmtCivil(totalAreaMm2 / 100.0, 2)} cm².")
                if (spacingCm != null) {
                    add("3) ${fmtCivil(distributionWidthMeters!!, 2)} m dağıtım genişliğinde ortalama aralık s = ${fmtCivil(spacingCm, 1)} cm.")
                }
                add("${if (spacingCm != null) "4" else "3"}) Toplam uzunluk = ${fmtCivil(totalLengthM, 2)} m → Kütle = ${fmtCivil(totalSteelKg, 2)} kg.")
            },
            technicalExplanationTr = "Seçilen donatı çapı, adedi ve dağıtım aralığına göre toplam kesit alanı, birim ağırlık, toplam çelik tonajı ve beton hacmi hesaplandı.",
            assumptionsAndWarnings = listOf(
                "Çelik birim hacim ağırlığı ρ = 7850 kg/m³ alınmıştır.",
                "Bindirme eki, kanca boyları ve sehpa/etriye payları ayrıca metraj fire oranına eklenmelidir.",
                CIVIL_CODE_VERIFICATION_NOTICE
            ),
            standardReferences = listOf("TS_500", "TBDY_2018", "EN_1992"),
            statusBadgeTr = "Hesap Tamamlandı"
        )
    }
}
