package com.example.domain.civil

import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.TechnicalStandardsRegistry
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

object CivilSteelCalculator {

    private const val STEEL_E_MPA = 210_000.0
    private const val GAMMA_M0 = 1.00
    private const val GAMMA_M1 = 1.00
    private const val GAMMA_M2 = 1.25

    fun calculateProfileStrengthAndBuckling(
        designation: String,
        steelGrade: CivilSteelGrade,
        axialForceKn: Double,     // + tension, - compression (or magnitude treated clearly via isCompression)
        isCompression: Boolean,
        bendingMomentYKnM: Double,
        bucklingLengthMeters: Double,
        elementLengthMeters: Double
    ): CivilCalculationResult {
        val profile = CivilSteelSectionsCatalog.findByDesignation(designation)
            ?: return CivilCalculationResult(
                moduleKey = "civil_steel_profile",
                titleTr = "Çelik Profil & Kesit Kontrolü",
                calculationCategoryTr = "İnşaat - Çelik Konstrüksiyon",
                isValid = false,
                primaryLabel = "Katalog Verisi Eksik",
                primaryValue = "Tablo Dışı Profil",
                primaryUnit = "",
                validationErrors = listOf(
                    TechnicalStandardsRegistry.buildMissingCatalogDataNotice(
                        "Özel/Ticari Çelik Profil '$designation' (Yalnızca doğrulanmış IPE, HEA, HEB, UPN tabloları dahildir)"
                    )
                ),
                standardReferences = listOf("EN_1993", "EN_10025")
            )

        val errors = mutableListOf<String>()
        if (!axialForceKn.isFinite() || axialForceKn < 0.0) errors.add("Eksenel kuvvet büyüklüğü N_Ed ≥ 0 kN olmalıdır.")
        if (!bendingMomentYKnM.isFinite() || bendingMomentYKnM < 0.0) errors.add("Eğilme momenti |M_y,Ed| ≥ 0 kN·m olmalıdır.")
        if (!bucklingLengthMeters.isFinite() || bucklingLengthMeters <= 0.0) errors.add("Burkulma boyu L_cr > 0 m olmalıdır.")
        if (!elementLengthMeters.isFinite() || elementLengthMeters <= 0.0) errors.add("Eleman boyu L > 0 m olmalıdır.")

        if (errors.isNotEmpty()) {
            return CivilCalculationResult(
                moduleKey = "civil_steel_profile",
                titleTr = "Çelik Profil & Kesit Kontrolü",
                calculationCategoryTr = "İnşaat - Çelik Konstrüksiyon",
                isValid = false,
                primaryLabel = "Hata",
                primaryValue = "Geçersiz Girdi",
                primaryUnit = "",
                validationErrors = errors,
                standardReferences = listOf("EN_1993", "EN_10025")
            )
        }

        val areaMm2 = profile.areaCm2 * 100.0
        val iyMm4 = profile.iyCm4 * 10_000.0
        val izMm4 = profile.izCm4 * 10_000.0
        val wyMm3 = profile.wyElCm3 * 1000.0

        val nEdN = axialForceKn * 1000.0
        val mEdNmm = bendingMomentYKnM * 1e6

        val sigmaAxialMpa = nEdN / areaMm2
        val sigmaBendMpa = mEdNmm / wyMm3
        val sigmaTotalMpa = sigmaAxialMpa + sigmaBendMpa

        val fydMpa = steelGrade.fyMpa / GAMMA_M0
        val nPlRdKn = (areaMm2 * fydMpa) / 1000.0
        val mElRdKnM = (wyMm3 * fydMpa) / 1e6

        val lCrMm = bucklingLengthMeters * 1000.0
        val nCrYKn = (PI * PI * STEEL_E_MPA * iyMm4) / (lCrMm * lCrMm) / 1000.0
        val nCrZKn = (PI * PI * STEEL_E_MPA * izMm4) / (lCrMm * lCrMm) / 1000.0
        val minNCrKn = min(nCrYKn, nCrZKn)

        // Eurocode 3 buckling reduction factor (curve b/c conservative alpha = 0.49)
        val lambdaBar = sqrt(nPlRdKn / minNCrKn)
        val alpha = 0.49 // curve c (safe preliminary)
        val phi = 0.5 * (1.0 + alpha * (lambdaBar - 0.2) + lambdaBar * lambdaBar)
        val chi = (1.0 / (phi + sqrt((phi * phi - lambdaBar * lambdaBar).coerceAtLeast(1e-9)))).coerceAtMost(1.0)
        val nBRdKn = chi * (areaMm2 * steelGrade.fyMpa / GAMMA_M1) / 1000.0

        val combinedRatio = if (isCompression && axialForceKn > 0.0) {
            (axialForceKn / nBRdKn) + (bendingMomentYKnM / mElRdKnM)
        } else {
            (axialForceKn / nPlRdKn) + (bendingMomentYKnM / mElRdKnM)
        }

        val totalWeightKg = profile.massKgPerM * elementLengthMeters
        val status = if (combinedRatio <= 1.0) {
            "Güvenli (Kullanım Oranı %${fmtCivil(combinedRatio * 100.0, 1)})"
        } else {
            "YETERSİZ (Kullanım Oranı %${fmtCivil(combinedRatio * 100.0, 1)} > %100)"
        }

        val warnings = mutableListOf(
            "Kesit değerleri EN 10365 / DIN 1025 / DIN 1026 tablolarından alınmıştır (γ_M0 = 1.00, γ_M1 = 1.00).",
            "Basınç burkulmasında zayıf eksen (z-z) ve burkulma eğrisi c (α = 0.49) güvenli ön kontrol olarak kullanılmıştır.",
            "Uzun kirişlerde Yanal Burulmalı Burkulma (LTB) ve yerel başlık/gövde narinlik sınıflandırması ayrıca doğrulanmalıdır."
        )
        if (combinedRatio > 1.0) {
            warnings.add("Kritik Uyarı: Birleşik kullanım oranı 1.0'ı aşmaktadır! Daha büyük kesit veya yüksek çelik kalitesi seçin.")
        }

        return CivilCalculationResult(
            moduleKey = "civil_steel_profile",
            titleTr = "Çelik Konstrüksiyon – ${profile.designation} Profil Kontrolü",
            calculationCategoryTr = "İnşaat - Çelik Konstrüksiyon",
            isValid = true,
            primaryLabel = "Kesit & Burkulma Kullanım Oranı",
            primaryValue = "${fmtCivil(combinedRatio * 100.0, 1)}%",
            primaryUnit = "(Sınır ≤ %100)",
            inputs = listOf(
                civilTextParam("profile", "Profil Kesiti", "${profile.designation} (${profile.family.labelTr})"),
                civilTextParam("grade", "Çelik Kalitesi", "${steelGrade.code} (fy=${steelGrade.fyMpa.toInt()} MPa)"),
                civilParam("n_ed", if (isCompression) "Basınç Kuvveti (N_c,Ed)" else "Çekme Kuvveti (N_t,Ed)", axialForceKn, 2, "kN"),
                civilParam("m_ed", "Eğilme Momenti (M_y,Ed)", bendingMomentYKnM, 2, "kN·m"),
                civilParam("l_cr", "Burkulma Boyu (L_cr)", bucklingLengthMeters, 2, "m"),
                civilParam("len", "Eleman Boyu (L)", elementLengthMeters, 2, "m")
            ),
            results = listOf(
                civilTextParam("dims", "Profil Ölçüleri (h×b×tw×tf)", "${profile.heightMm.toInt()}×${profile.widthMm.toInt()}×${profile.webThicknessMm}×${profile.flangeThicknessMm} mm"),
                civilParam("unit_mass", "Birim Profil Ağırlığı (G)", profile.massKgPerM, 2, "kg/m"),
                civilParam("total_mass", "Toplam Profil Ağırlığı", totalWeightKg, 1, "kg"),
                civilParam("area", "Kesit Alanı (A)", profile.areaCm2, 2, "cm²"),
                civilParam("iy", "Atalet Momenti (I_y / I_z)", profile.iyCm4, 1, "cm⁴ (I_z = ${fmtCivil(profile.izCm4, 1)} cm⁴)"),
                civilParam("wy", "Elastik Kesit Modülü (W_y / W_z)", profile.wyElCm3, 1, "cm³ (W_z = ${fmtCivil(profile.wzElCm3, 1)} cm³)"),
                civilParam("sigma_ax", if (isCompression) "Basınç Gerilmesi (σ_c)" else "Çekme Gerilmesi (σ_t)", sigmaAxialMpa, 2, "MPa"),
                civilParam("sigma_m", "Eğilme Gerilmesi (σ_m)", sigmaBendMpa, 2, "MPa"),
                civilParam("sigma_tot", "Toplam Gerilme / f_yd", sigmaTotalMpa, 2, "MPa (f_yd=${fmtCivil(fydMpa, 0)} MPa)"),
                civilParam("n_cr", "Euler Kritik Burkulma (N_cr,min)", minNCrKn, 1, "kN"),
                civilParam("n_b_rd", "EC3 Burkulma Dayanımı (N_b,Rd)", nBRdKn, 1, "kN (χ=${fmtCivil(chi, 3)})"),
                civilParam("m_rd", "Elastik Moment Dayanımı (M_el,Rd)", mElRdKnM, 1, "kN·m")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Normal & Eğilme Gerilmesi", "σ = N/A + M_y/W_el,y ≤ f_yd = f_y / γ_M0", standardReferenceId = "EN_1993"),
                EngineeringFormulaInfo("Euler & Eurocode 3 Burkulma", "N_cr = π²·E·I_z / L_cr²,  N_b,Rd = χ · A · f_y / γ_M1", standardReferenceId = "EN_1993")
            ),
            steps = listOf(
                "1) ${profile.designation}: G = ${profile.massKgPerM} kg/m, A = ${profile.areaCm2} cm², I_y = ${profile.iyCm4} cm⁴, W_y = ${profile.wyElCm3} cm³, I_z = ${profile.izCm4} cm⁴.",
                "2) Gerilmeler: σ_eksenel = ${fmtCivil(sigmaAxialMpa)} MPa, σ_eğilme = ${fmtCivil(sigmaBendMpa)} MPa, toplam = ${fmtCivil(sigmaTotalMpa)} MPa.",
                "3) Narinlik λ̄ = ${fmtCivil(lambdaBar, 3)}, azaltma faktörü χ = ${fmtCivil(chi, 3)} → N_b,Rd = ${fmtCivil(nBRdKn, 1)} kN.",
                "4) Birleşik kullanım oranı = %${fmtCivil(combinedRatio * 100.0, 1)}, toplam eleman ağırlığı = ${fmtCivil(totalWeightKg, 1)} kg."
            ),
            technicalExplanationTr = "${profile.designation} profili için standart kesit özellikleri, normal/eğilme gerilmeleri ve Eurocode 3 burkulma kontrolü hesaplandı.",
            assumptionsAndWarnings = warnings,
            standardReferences = listOf("EN_1993", "EN_10025"),
            statusBadgeTr = status
        )
    }

    fun calculateSimpleBoltAndWeldConnection(
        shearForceVEdKn: Double,
        boltDiameter: CivilBoltDiameter,
        boltGrade: CivilBoltGrade,
        boltCount: Int,
        shearPlanes: Int,
        plateThicknessMm: Double,
        plateSteelGrade: CivilSteelGrade,
        weldThroatAMm: Double,
        weldTotalLengthMm: Double
    ): CivilCalculationResult {
        val errors = mutableListOf<String>()
        if (!shearForceVEdKn.isFinite() || shearForceVEdKn <= 0.0) errors.add("Bağlantı kesme kuvveti V_Ed > 0 kN olmalıdır.")
        if (boltCount <= 0) errors.add("Bulon adedi ≥ 1 olmalıdır.")
        if (shearPlanes <= 0 || shearPlanes > 2) errors.add("Kesme düzlemi sayısı 1 veya 2 olmalıdır.")
        if (!plateThicknessMm.isFinite() || plateThicknessMm <= 0.0) errors.add("Levha kalınlığı t_p > 0 mm olmalıdır.")
        if (!weldThroatAMm.isFinite() || weldThroatAMm < 2.0) errors.add("Kaynak boğaz kalınlığı a ≥ 2 mm olmalıdır.")
        if (!weldTotalLengthMm.isFinite() || weldTotalLengthMm <= 0.0) errors.add("Toplam etkin kaynak boyu L_w > 0 mm olmalıdır.")

        if (errors.isNotEmpty()) {
            return CivilCalculationResult(
                moduleKey = "civil_steel_profile",
                titleTr = "Basit Çelik Bağlantı Kontrolü (Bulon & Kaynak)",
                calculationCategoryTr = "İnşaat - Çelik Konstrüksiyon",
                isValid = false,
                primaryLabel = "Hata",
                primaryValue = "Geçersiz Girdi",
                primaryUnit = "",
                validationErrors = errors,
                standardReferences = listOf("EN_1993_1_8", "EN_10025")
            )
        }

        // EN 1993-1-8 Bolt shear capacity per plane: F_v,Rd = alpha_v * f_ub * A_s / gamma_M2
        val alphaV = if (boltGrade == CivilBoltGrade.B10_9) 0.5 else 0.6
        val fVRdSingleKn = (alphaV * boltGrade.fubMpa * boltDiameter.tensileStressAreaMm2 / GAMMA_M2) / 1000.0
        val totalBoltShearRdKn = fVRdSingleKn * boltCount * shearPlanes

        // Bearing check (standard minimum edge/pitch assumption k1=2.0, alpha_b=0.5 -> conservative front check)
        val fBRdSingleKn = (2.0 * 0.5 * plateSteelGrade.fuMpa * boltDiameter.nominalMm * plateThicknessMm / GAMMA_M2) / 1000.0
        val totalBoltBearingRdKn = fBRdSingleKn * boltCount
        val governingBoltGroupRdKn = min(totalBoltShearRdKn, totalBoltBearingRdKn)

        // Fillet weld check EN 1993-1-8: f_vw,d = (fu / sqrt(3)) / (beta_w * gamma_M2)
        val betaW = when (plateSteelGrade) {
            CivilSteelGrade.S235 -> 0.80
            CivilSteelGrade.S275 -> 0.85
            CivilSteelGrade.S355 -> 0.90
        }
        val fVwdMpa = (plateSteelGrade.fuMpa / sqrt(3.0)) / (betaW * GAMMA_M2)
        val weldCapacityKn = (fVwdMpa * weldThroatAMm * weldTotalLengthMm) / 1000.0

        val boltRatio = shearForceVEdKn / governingBoltGroupRdKn
        val weldRatio = shearForceVEdKn / weldCapacityKn
        val allSafe = boltRatio <= 1.0 && weldRatio <= 1.0

        val status = if (allSafe) {
            "Bulon (%${fmtCivil(boltRatio * 100.0, 1)}) & Kaynak (%${fmtCivil(weldRatio * 100.0, 1)}) Yeterli"
        } else {
            "Bağlantı Yetersiz — Kapasite Aşıldı"
        }

        return CivilCalculationResult(
            moduleKey = "civil_steel_profile",
            titleTr = "Basit Çelik Bağlantı Kontrolü (Bulon & Kaynak)",
            calculationCategoryTr = "İnşaat - Çelik Konstrüksiyon",
            isValid = true,
            primaryLabel = "Bulon Grubu Tasarım Dayanımı",
            primaryValue = fmtCivil(governingBoltGroupRdKn, 1),
            primaryUnit = "kN (Kaynak: ${fmtCivil(weldCapacityKn, 1)} kN)",
            inputs = listOf(
                civilParam("v_ed", "Kesme Yükü (V_Ed)", shearForceVEdKn, 1, "kN"),
                civilTextParam("bolt", "Bulon", "$boltCount × ${boltDiameter.label} (${boltGrade.code}), $shearPlanes düzlem"),
                civilParam("tp", "Levha Kalınlığı (${plateSteelGrade.code})", plateThicknessMm, 1, "mm"),
                civilParam("weld_a", "Kaynak Boğaz / Boy", weldThroatAMm, 1, "mm (L_w=${weldTotalLengthMm.toInt()} mm)")
            ),
            results = listOf(
                civilParam("fv_single", "Tek Bulon Kesme Dayanımı (F_v,Rd)", fVRdSingleKn, 2, "kN"),
                civilParam("fv_group", "Toplam Bulon Kesme Dayanımı", totalBoltShearRdKn, 1, "kN"),
                civilParam("fb_group", "Toplam Levha Ezilme Dayanımı (F_b,Rd)", totalBoltBearingRdKn, 1, "kN"),
                civilParam("bolt_util", "Bulon Grubu Kullanım Oranı", boltRatio * 100.0, 1, "%"),
                civilParam("f_vwd", "Kaynak Tasarım Dayanımı (f_vw,d)", fVwdMpa, 1, "MPa"),
                civilParam("weld_rd", "Köşe Kaynak Toplam Kapasitesi", weldCapacityKn, 1, "kN"),
                civilParam("weld_util", "Kaynak Kullanım Oranı", weldRatio * 100.0, 1, "%")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Bulon Kesme (EN 1993-1-8)", "F_v,Rd = α_v · f_ub · A_s / γ_M2 (γ_M2 = 1.25)", standardReferenceId = "EN_1993_1_8"),
                EngineeringFormulaInfo("Köşe Kaynak (EN 1993-1-8)", "F_w,Rd = f_vw,d · a · L_w,  f_vw,d = (f_u/√3)/(β_w · γ_M2)", standardReferenceId = "EN_1993_1_8")
            ),
            steps = listOf(
                "1) ${boltDiameter.label} (${boltGrade.code}): A_s = ${boltDiameter.tensileStressAreaMm2} mm², tek kesmede F_v,Rd = ${fmtCivil(fVRdSingleKn, 2)} kN.",
                "2) Toplam bulon grubu kesme = ${fmtCivil(totalBoltShearRdKn, 1)} kN, levha ezilme = ${fmtCivil(totalBoltBearingRdKn, 1)} kN → Etkin = ${fmtCivil(governingBoltGroupRdKn, 1)} kN.",
                "3) Köşe kaynak f_vw,d = ${fmtCivil(fVwdMpa, 1)} MPa (β_w = $betaW) → Kaynak kapasitesi = ${fmtCivil(weldCapacityKn, 1)} kN."
            ),
            technicalExplanationTr = "EN 1993-1-8 esaslarına göre basit kesme birleşiminde bulon kesme/ezilme ve köşe kaynak dayanımı kontrol edildi.",
            assumptionsAndWarnings = listOf(
                "Ezilme kontrolünde standart kenar/hatve yerleşimi (e1 ≥ 1.5·d0, p1 ≥ 2.5·d0 → α_b = 0.5, k1 = 2.0) varsayılmıştır.",
                "Eksantrik yüklenen birleşimlerde moment dağılımı ve net kesit yırtılması (block tearing) ayrıca hesaplanmalıdır.",
                "Özel üretici ankraj veya yüksek dayanımlı tork kontrollü ön yüklemeli (HV) bulonlar için üretici kataloğu esas alınmalıdır."
            ),
            standardReferences = listOf("EN_1993_1_8", "EN_10025"),
            statusBadgeTr = status
        )
    }

    private data class ProfileEvaluationSnapshot(
        val profile: SteelSectionProfile,
        val nPlRdKn: Double,
        val nBRdKn: Double,
        val mElRdKnM: Double,
        val combinedRatio: Double,
        val chi: Double,
        val totalMassKg: Double
    )

    private fun evaluateSnapshot(
        profile: SteelSectionProfile,
        steelGrade: CivilSteelGrade,
        axialForceKn: Double,
        isCompression: Boolean,
        bendingMomentYKnM: Double,
        bucklingLengthMeters: Double,
        elementLengthMeters: Double
    ): ProfileEvaluationSnapshot {
        val areaMm2 = profile.areaCm2 * 100.0
        val iyMm4 = profile.iyCm4 * 10_000.0
        val izMm4 = profile.izCm4 * 10_000.0
        val wyMm3 = profile.wyElCm3 * 1000.0
        val fydMpa = steelGrade.fyMpa / GAMMA_M0
        val nPlRdKn = (areaMm2 * fydMpa) / 1000.0
        val mElRdKnM = (wyMm3 * fydMpa) / 1e6
        val lCrMm = bucklingLengthMeters * 1000.0
        val nCrMinKn = min(
            (PI * PI * STEEL_E_MPA * iyMm4) / (lCrMm * lCrMm) / 1000.0,
            (PI * PI * STEEL_E_MPA * izMm4) / (lCrMm * lCrMm) / 1000.0
        )
        val lambdaBar = sqrt(nPlRdKn / nCrMinKn)
        val alpha = 0.49
        val phi = 0.5 * (1.0 + alpha * (lambdaBar - 0.2) + lambdaBar * lambdaBar)
        val chi = (1.0 / (phi + sqrt((phi * phi - lambdaBar * lambdaBar).coerceAtLeast(1e-9)))).coerceAtMost(1.0)
        val nBRdKn = chi * (areaMm2 * steelGrade.fyMpa / GAMMA_M1) / 1000.0
        val combinedRatio = if (isCompression && axialForceKn > 0.0) {
            (axialForceKn / nBRdKn) + (bendingMomentYKnM / mElRdKnM)
        } else {
            (axialForceKn / nPlRdKn) + (bendingMomentYKnM / mElRdKnM)
        }
        return ProfileEvaluationSnapshot(
            profile = profile,
            nPlRdKn = nPlRdKn,
            nBRdKn = nBRdKn,
            mElRdKnM = mElRdKnM,
            combinedRatio = combinedRatio,
            chi = chi,
            totalMassKg = profile.massKgPerM * elementLengthMeters
        )
    }

    fun compareProfiles(
        designationA: String,
        designationB: String,
        steelGrade: CivilSteelGrade,
        axialForceKn: Double,
        isCompression: Boolean,
        bendingMomentYKnM: Double,
        bucklingLengthMeters: Double,
        elementLengthMeters: Double
    ): CivilCalculationResult {
        val profA = CivilSteelSectionsCatalog.findByDesignation(designationA)
        val profB = CivilSteelSectionsCatalog.findByDesignation(designationB)
        if (profA == null || profB == null) {
            val missingName = if (profA == null) designationA else designationB
            return CivilCalculationResult(
                moduleKey = "civil_steel_profile",
                titleTr = "Çelik Profil Karşılaştırması",
                calculationCategoryTr = "İnşaat - Çelik Konstrüksiyon",
                isValid = false,
                primaryLabel = "Katalog Verisi Eksik",
                primaryValue = "Tablo Dışı Profil",
                primaryUnit = "",
                validationErrors = listOf(
                    TechnicalStandardsRegistry.buildMissingCatalogDataNotice(
                        "Çelik Profil '$missingName' (Yalnızca doğrulanmış IPE, HEA, HEB, UPN tabloları dahildir)"
                    )
                ),
                standardReferences = listOf("EN_1993", "EN_10025")
            )
        }

        val errors = mutableListOf<String>()
        if (!axialForceKn.isFinite() || axialForceKn < 0.0) errors.add("Eksenel kuvvet büyüklüğü N_Ed ≥ 0 kN olmalıdır.")
        if (!bendingMomentYKnM.isFinite() || bendingMomentYKnM < 0.0) errors.add("Eğilme momenti |M_y,Ed| ≥ 0 kN·m olmalıdır.")
        if (!bucklingLengthMeters.isFinite() || bucklingLengthMeters <= 0.0) errors.add("Burkulma boyu L_cr > 0 m olmalıdır.")
        if (!elementLengthMeters.isFinite() || elementLengthMeters <= 0.0) errors.add("Eleman boyu L > 0 m olmalıdır.")
        if (errors.isNotEmpty()) {
            return CivilCalculationResult(
                moduleKey = "civil_steel_profile",
                titleTr = "Çelik Profil Karşılaştırması",
                calculationCategoryTr = "İnşaat - Çelik Konstrüksiyon",
                isValid = false,
                primaryLabel = "Hata",
                primaryValue = "Geçersiz Girdi",
                primaryUnit = "",
                validationErrors = errors,
                standardReferences = listOf("EN_1993", "EN_10025")
            )
        }

        val snapA = evaluateSnapshot(profA, steelGrade, axialForceKn, isCompression, bendingMomentYKnM, bucklingLengthMeters, elementLengthMeters)
        val snapB = evaluateSnapshot(profB, steelGrade, axialForceKn, isCompression, bendingMomentYKnM, bucklingLengthMeters, elementLengthMeters)

        fun fmtDelta(a: Double, b: Double, decimals: Int = 1): String {
            val diff = b - a
            val sign = if (diff >= 0) "+" else ""
            val pct = if (abs(a) > 1e-9) " (${sign}${fmtCivil((diff / a) * 100.0, 1)}%)" else ""
            return "$sign${fmtCivil(diff, decimals)}$pct"
        }

        val metrics = listOf(
            CivilSteelComparisonMetric("Birim Ağırlık G", fmtCivil(profA.massKgPerM, 1), fmtCivil(profB.massKgPerM, 1), fmtDelta(profA.massKgPerM, profB.massKgPerM, 1), "kg/m"),
            CivilSteelComparisonMetric("Toplam Ağırlık (L)", fmtCivil(snapA.totalMassKg, 1), fmtCivil(snapB.totalMassKg, 1), fmtDelta(snapA.totalMassKg, snapB.totalMassKg, 1), "kg"),
            CivilSteelComparisonMetric("Kesit Alanı A", fmtCivil(profA.areaCm2, 1), fmtCivil(profB.areaCm2, 1), fmtDelta(profA.areaCm2, profB.areaCm2, 1), "cm²"),
            CivilSteelComparisonMetric("Atalet Momenti Iy", fmtCivil(profA.iyCm4, 0), fmtCivil(profB.iyCm4, 0), fmtDelta(profA.iyCm4, profB.iyCm4, 0), "cm⁴"),
            CivilSteelComparisonMetric("Atalet Momenti Iz", fmtCivil(profA.izCm4, 0), fmtCivil(profB.izCm4, 0), fmtDelta(profA.izCm4, profB.izCm4, 0), "cm⁴"),
            CivilSteelComparisonMetric("Kesit Modülü Wy", fmtCivil(profA.wyElCm3, 1), fmtCivil(profB.wyElCm3, 1), fmtDelta(profA.wyElCm3, profB.wyElCm3, 1), "cm³"),
            CivilSteelComparisonMetric("EC3 Burkulma Nb,Rd", fmtCivil(snapA.nBRdKn, 1), fmtCivil(snapB.nBRdKn, 1), fmtDelta(snapA.nBRdKn, snapB.nBRdKn, 1), "kN"),
            CivilSteelComparisonMetric("Moment Mel,Rd", fmtCivil(snapA.mElRdKnM, 1), fmtCivil(snapB.mElRdKnM, 1), fmtDelta(snapA.mElRdKnM, snapB.mElRdKnM, 1), "kN·m"),
            CivilSteelComparisonMetric("Kullanım Oranı", "${fmtCivil(snapA.combinedRatio * 100.0, 1)}%", "${fmtCivil(snapB.combinedRatio * 100.0, 1)}%", fmtDelta(snapA.combinedRatio * 100.0, snapB.combinedRatio * 100.0, 1), "%")
        )

        val aOk = snapA.combinedRatio <= 1.0
        val bOk = snapB.combinedRatio <= 1.0
        val lighterProfile = if (profA.massKgPerM <= profB.massKgPerM) profA.designation else profB.designation
        val recommendationTr = when {
            aOk && bOk -> {
                val best = if (profA.massKgPerM <= profB.massKgPerM) profA.designation else profB.designation
                val diffKg = abs(snapA.totalMassKg - snapB.totalMassKg)
                "Her iki profil de güvenli (≤%100). $best seçimi toplamda ${fmtCivil(diffKg, 1)} kg daha hafiftir."
            }
            aOk && !bOk -> "${profA.designation} güvenli (%${fmtCivil(snapA.combinedRatio * 100.0, 1)}), ${profB.designation} kapasiteyi aşıyor."
            !aOk && bOk -> "${profB.designation} güvenli (%${fmtCivil(snapB.combinedRatio * 100.0, 1)}), ${profA.designation} kapasiteyi aşıyor."
            else -> "Her iki profil de %100 kullanım sınırını aşıyor; daha yüksek kesit seçilmelidir."
        }
        val statusBadge = if (aOk || bOk) {
            "Karşılaştırma Tamamlandı • Hafif Profil: $lighterProfile"
        } else {
            "YETERSİZ – Her İki Profil Kapasite Dışı"
        }

        return CivilCalculationResult(
            moduleKey = "civil_steel_profile",
            titleTr = "Çelik Profil Karşılaştırması (${profA.designation} vs ${profB.designation})",
            calculationCategoryTr = "İnşaat - Çelik Konstrüksiyon",
            isValid = true,
            primaryLabel = "Ekonomik & Güvenli Kesit Özeti",
            primaryValue = if (aOk && bOk) lighterProfile else if (aOk) profA.designation else if (bOk) profB.designation else "Yetersiz",
            primaryUnit = "(%${fmtCivil(snapA.combinedRatio * 100.0, 1)} vs %${fmtCivil(snapB.combinedRatio * 100.0, 1)})",
            inputs = listOf(
                civilTextParam("prof_a", "Profil A", "${profA.designation} (${profA.massKgPerM} kg/m)"),
                civilTextParam("prof_b", "Profil B", "${profB.designation} (${profB.massKgPerM} kg/m)"),
                civilTextParam("grade", "Çelik Kalitesi", "${steelGrade.code} (fy=${steelGrade.fyMpa.toInt()} MPa)"),
                civilParam("n_ed", if (isCompression) "Basınç Kuvveti (N_c,Ed)" else "Çekme Kuvveti (N_t,Ed)", axialForceKn, 2, "kN"),
                civilParam("m_ed", "Eğilme Momenti (M_y,Ed)", bendingMomentYKnM, 2, "kN·m"),
                civilParam("l_cr", "Burkulma Boyu (L_cr / L)", bucklingLengthMeters, 2, "m / ${fmtCivil(elementLengthMeters, 2)} m")
            ),
            results = listOf(
                civilTextParam("summary", "Mühendislik Değerlendirmesi", recommendationTr),
                civilParam("mass_a", "${profA.designation} Toplam Ağırlık", snapA.totalMassKg, 1, "kg (${profA.massKgPerM} kg/m)"),
                civilParam("mass_b", "${profB.designation} Toplam Ağırlık", snapB.totalMassKg, 1, "kg (${profB.massKgPerM} kg/m)"),
                civilParam("mass_diff", "Ağırlık Farkı (B − A)", snapB.totalMassKg - snapA.totalMassKg, 1, "kg (${fmtCivil(profB.massKgPerM - profA.massKgPerM, 1)} kg/m)"),
                civilParam("util_a", "${profA.designation} Kullanım Oranı", snapA.combinedRatio * 100.0, 1, "% (Nb,Rd=${fmtCivil(snapA.nBRdKn, 1)} kN)"),
                civilParam("util_b", "${profB.designation} Kullanım Oranı", snapB.combinedRatio * 100.0, 1, "% (Nb,Rd=${fmtCivil(snapB.nBRdKn, 1)} kN)"),
                civilParam("iy_cmp", "Eğilme Rijitliği Iy (A / B)", profA.iyCm4, 0, "cm⁴ vs ${fmtCivil(profB.iyCm4, 0)} cm⁴"),
                civilParam("iz_cmp", "Zayıf Eksen Iz (A / B)", profA.izCm4, 0, "cm⁴ vs ${fmtCivil(profB.izCm4, 0)} cm⁴")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Karşılaştırma Esası (EN 1993-1-1)", "Kullanım = N_Ed/N_b,Rd + M_y,Ed/M_el,Rd ≤ 1.0,  ΔG = G_B - G_A", standardReferenceId = "EN_1993")
            ),
            steps = listOf(
                "1) ${profA.designation}: G = ${profA.massKgPerM} kg/m, Iy = ${profA.iyCm4} cm⁴, Nb,Rd = ${fmtCivil(snapA.nBRdKn, 1)} kN → %${fmtCivil(snapA.combinedRatio * 100.0, 1)}.",
                "2) ${profB.designation}: G = ${profB.massKgPerM} kg/m, Iy = ${profB.iyCm4} cm⁴, Nb,Rd = ${fmtCivil(snapB.nBRdKn, 1)} kN → %${fmtCivil(snapB.combinedRatio * 100.0, 1)}.",
                "3) Fark (B − A): ${fmtDelta(profA.massKgPerM, profB.massKgPerM, 1)} kg/m, toplam L=${fmtCivil(elementLengthMeters, 2)} m için ${fmtCivil(snapB.totalMassKg - snapA.totalMassKg, 1)} kg."
            ),
            technicalExplanationTr = recommendationTr,
            assumptionsAndWarnings = listOf(
                "Tüm kesit özellikleri EN 10365 / DIN 1025 / DIN 1026 doğrulanmış profil tablolarından alınmıştır.",
                "Karşılaştırmada zayıf eksen burkulma eğrisi c (α=0.49) kullanılmıştır; yanal burulmalı burkulma (LTB) ve birleşim detayları ayrıca kontrol edilmelidir."
            ),
            standardReferences = listOf("EN_1993", "EN_10025"),
            statusBadgeTr = statusBadge,
            comparisonMetrics = metrics
        )
    }
}
