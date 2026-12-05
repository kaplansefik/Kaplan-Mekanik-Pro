package com.example.domain.civil

import com.example.domain.platform.EngineeringFormulaInfo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

object CivilFoundationSoilCalculator {

    private const val STEEL_DENSITY_KG_M3 = 7850.0
    private val ALLOWED_REBAR_DIAMETERS = listOf(10, 12, 14, 16, 18, 20, 22, 25)

    fun calculateFoundationAndExcavation(
        foundationType: CivilFoundationType,
        axialLoadNKn: Double,              // Servis / karakteristik eksenel yük N (kN)
        momentMKnm: Double,                // Tek eksen eğilme momenti M (kN·m)
        soilReportVerified: Boolean,       // Saha zemin etüt raporu doğrulandı mı?
        allowableBearingKpa: Double?,      // q_em (kN/m² = kPa)
        footingLengthLM: Double?,          // Tekil L (m) veya Sürekli analiz boyu L (m)
        footingWidthBM: Double?,           // Genişlik B (m)
        footingHeightHM: Double,           // Temel yüksekliği h (m)
        excavationDepthMeters: Double,     // Kazı derinliği H_kazı (m)
        workingMarginMeters: Double = 0.50,// Çalışma payı (her iki taraftan, m)
        leanConcreteThicknessMeters: Double = 0.10, // Grobeton kalınlığı (m)
        concreteClass: CivilConcreteClass = CivilConcreteClass.C30,
        rebarGrade: CivilRebarGrade = CivilRebarGrade.B420C,
        rebarDiameterMm: Int = 14,
        soilClass: CivilSoilClass = CivilSoilClass.UNSPECIFIED,
        frictionAngleDeg: Double? = null,
        cohesionKpa: Double? = null,
        groundwaterDepthMeters: Double? = null,
        soilUnitWeightKnM3: Double? = null
    ): CivilCalculationResult {
        val errors = mutableListOf<String>()
        if (!axialLoadNKn.isFinite() || axialLoadNKn <= 0.0) errors.add("Eksenel yük N > 0 kN olmalıdır.")
        if (!momentMKnm.isFinite() || momentMKnm < 0.0) errors.add("Moment |M| ≥ 0 kN·m olmalıdır.")
        if (!footingHeightHM.isFinite() || footingHeightHM <= 0.0) errors.add("Temel kalınlığı h > 0 m olmalıdır.")
        if (!excavationDepthMeters.isFinite() || excavationDepthMeters < footingHeightHM) {
            errors.add("Kazı derinliği H_kazı ≥ temel yüksekliği h olmalıdır.")
        }
        if (!workingMarginMeters.isFinite() || workingMarginMeters < 0.0) {
            errors.add("Kazı çalışma payı ≥ 0 m olmalıdır.")
        }
        if (!leanConcreteThicknessMeters.isFinite() || leanConcreteThicknessMeters < 0.0) {
            errors.add("Grobeton kalınlığı ≥ 0 m olmalıdır.")
        }
        if (allowableBearingKpa != null && (!allowableBearingKpa.isFinite() || allowableBearingKpa <= 0.0)) {
            errors.add("Zemin emniyet gerilmesi q_em > 0 kN/m² olmalıdır.")
        }
        if (rebarDiameterMm !in ALLOWED_REBAR_DIAMETERS) {
            errors.add("Geçersiz temel donatı çapı Ø$rebarDiameterMm.")
        }
        if (frictionAngleDeg != null && (!frictionAngleDeg.isFinite() || frictionAngleDeg < 0.0 || frictionAngleDeg > 50.0)) {
            errors.add("İçsel sürtünme açısı φ, 0°–50° aralığında olmalıdır.")
        }
        if (cohesionKpa != null && (!cohesionKpa.isFinite() || cohesionKpa < 0.0)) {
            errors.add("Kohezyon c ≥ 0 kPa olmalıdır.")
        }
        if (groundwaterDepthMeters != null && (!groundwaterDepthMeters.isFinite() || groundwaterDepthMeters < 0.0)) {
            errors.add("Yeraltı suyu derinliği (YAS) ≥ 0 m olmalıdır.")
        }
        if (soilUnitWeightKnM3 != null && (!soilUnitWeightKnM3.isFinite() || soilUnitWeightKnM3 < 10.0 || soilUnitWeightKnM3 > 26.0)) {
            errors.add("Zemin birim hacim ağırlığı γ, 10–26 kN/m³ aralığında olmalıdır.")
        }

        // CRITICAL HONESTY GUARD:
        // Zemin parametreleri bilinmeden taşıma gücü veya temel güvenliği hakkında kesin sonuç VERİLMEZ.
        if (allowableBearingKpa == null || allowableBearingKpa <= 0.0) {
            return CivilCalculationResult(
                moduleKey = "civil_foundation_soil",
                titleTr = "Temel ve Zemin Hesaplamaları",
                calculationCategoryTr = "İnşaat - Temel ve Zemin",
                isValid = false,
                primaryLabel = "Zemin Verisi Eksik",
                primaryValue = "Taşıma Gücü Hesaplanamaz",
                primaryUnit = "",
                validationErrors = listOf(
                    "Zemin emniyet gerilmesi (q_em) girilmeden temel alanı, taban basıncı güvenliği veya taşıma gücü hakkında kesin sonuç üretilemez.",
                    CIVIL_SOIL_STUDY_REQUIRED_NOTICE
                ) + errors,
                assumptionsAndWarnings = listOf(
                    "Lütfen jeoteknik zemin etüt raporundan alınan doğrulanmış q_em (kN/m²) değerini girin; opsiyonel zemin sınıfı, φ, c, γ ve YAS verilerini ekleyin."
                ),
                standardReferences = listOf("CIVIL_GEOTECH_DATA_GAP", "EN_1997", "TS_500", "TBDY_2018")
            )
        }

        if (errors.isNotEmpty()) {
            return CivilCalculationResult(
                moduleKey = "civil_foundation_soil",
                titleTr = "Temel ve Zemin Hesaplamaları",
                calculationCategoryTr = "İnşaat - Temel ve Zemin",
                isValid = false,
                primaryLabel = "Hata",
                primaryValue = "Geçersiz Girdi",
                primaryUnit = "",
                validationErrors = errors,
                standardReferences = listOf("CIVIL_GEOTECH_DATA_GAP", "EN_1997", "TS_500", "TBDY_2018")
            )
        }

        // Required footing area & dimensions
        val requiredAreaM2 = axialLoadNKn / allowableBearingKpa
        val (bMeters, lMeters) = when (foundationType) {
            CivilFoundationType.ISOLATED_PAD -> {
                val bAuto = ceil((kotlin.math.sqrt(requiredAreaM2 * 1.10)) * 20.0) / 20.0
                val lAuto = ceil((requiredAreaM2 * 1.10 / bAuto) * 20.0) / 20.0
                val b = (footingWidthBM?.takeIf { it > 0.0 } ?: max(1.0, bAuto))
                val l = (footingLengthLM?.takeIf { it > 0.0 } ?: max(b, lAuto))
                b to l
            }
            CivilFoundationType.STRIP_FOOTING -> {
                val lStrip = footingLengthLM?.takeIf { it > 0.0 } ?: 1.0
                val bAuto = ceil(((axialLoadNKn / (allowableBearingKpa * lStrip)) * 1.10) * 20.0) / 20.0
                val b = footingWidthBM?.takeIf { it > 0.0 } ?: max(0.8, bAuto)
                b to lStrip
            }
        }

        val footingAreaM2 = bMeters * lMeters
        // Self-weight of footing approx: V * 25 kN/m³
        val selfWeightKn = footingAreaM2 * footingHeightHM * 25.0
        val totalAxialNKn = axialLoadNKn + selfWeightKn

        // Base pressure distribution
        val eccentricityAxisLen = if (foundationType == CivilFoundationType.ISOLATED_PAD) lMeters else bMeters
        val eccentricityM = if (totalAxialNKn > 0.0) abs(momentMKnm) / totalAxialNKn else 0.0
        val kernLimitM = eccentricityAxisLen / 6.0
        val qAvgKpa = totalAxialNKn / footingAreaM2
        val stressAmplification = 6.0 * eccentricityM / eccentricityAxisLen
        val qMaxKpa = qAvgKpa * (1.0 + stressAmplification)
        val qMinKpa = qAvgKpa * (1.0 - stressAmplification)
        val bearingSafetyFactor = if (qMaxKpa > 1e-9) allowableBearingKpa / qMaxKpa else 999.0

        // Earthworks, Concrete, Formwork & Rebar Quantity (Preliminary)
        val concreteVolM3 = footingAreaM2 * footingHeightHM
        val leanConcreteVolM3 = (bMeters + 0.20) * (lMeters + 0.20) * leanConcreteThicknessMeters
        val formworkAreaM2 = when (foundationType) {
            CivilFoundationType.ISOLATED_PAD -> 2.0 * (bMeters + lMeters) * footingHeightHM
            CivilFoundationType.STRIP_FOOTING -> 2.0 * lMeters * footingHeightHM
        }
        val excWidthM = bMeters + 2.0 * workingMarginMeters
        val excLengthM = lMeters + 2.0 * workingMarginMeters
        val excavationVolM3 = excWidthM * excLengthM * excavationDepthMeters
        val backfillVolM3 = max(0.0, excavationVolM3 - concreteVolM3 - leanConcreteVolM3)

        // Preliminary bottom reinforcement mesh estimate (TS 500 flexural cantilever check + 0.0018*b*d min)
        val footingHeightMm = footingHeightHM * 1000.0
        val dEffMm = max(120.0, footingHeightMm - 50.0 - rebarDiameterMm)
        val cantileverArmM = max(0.15, (eccentricityAxisLen - 0.40) / 2.0)
        val cantileverMomentKnMPerM = 1.45 * qMaxKpa * cantileverArmM * cantileverArmM / 2.0
        val asCalcMm2PerM = (cantileverMomentKnMPerM * 1e6) / (0.9 * dEffMm * rebarGrade.fydMpa)
        val asMinMm2PerM = 0.0018 * 1000.0 * dEffMm
        val asReqMm2PerM = max(asCalcMm2PerM, asMinMm2PerM)
        val singleBarAreaMm2 = PI * rebarDiameterMm * rebarDiameterMm / 4.0
        val unitBarMassKgM = (singleBarAreaMm2 / 1e6) * STEEL_DENSITY_KG_M3
        val spacingCm = floor((100.0 * singleBarAreaMm2) / asReqMm2PerM).toInt().coerceIn(10, 25)
        val countAlongB = max(2, ceil((bMeters * 100.0) / spacingCm).toInt() + 1)
        val countAlongL = max(2, ceil((lMeters * 100.0) / spacingCm).toInt() + 1)
        val barLenX = (bMeters - 0.10).coerceAtLeast(0.30)
        val barLenY = (lMeters - 0.10).coerceAtLeast(0.30)
        val bottomRebarWeightKg = ((countAlongL * barLenX) + (countAlongB * barLenY)) * unitBarMassKgM
        val steelIntensityKgM3 = if (concreteVolM3 > 0.0) bottomRebarWeightKg / concreteVolM3 else 0.0

        val noUplift = eccentricityM <= kernLimitM && qMinKpa >= 0.0
        val bearingOk = qMaxKpa <= allowableBearingKpa && noUplift

        // Honesty status badge strictly distinguishes unverified trial inputs from verified geotech reports
        val statusBadge = if (!soilReportVerified) {
            "ÖN TAHMİN – ZEMİN ETÜDÜ DOĞRULANMADI (Kesin Güvenlik Onayı Verilemez)"
        } else if (bearingOk) {
            "Taban Basıncı Güvenli (q_max ≤ q_em, SF=${fmtCivil(bearingSafetyFactor, 2)})"
        } else if (!noUplift) {
            "GÜVENSİZ – Temel Altında Açılma / Eksantrisite Sınırı Aşıldı (e > L/6)"
        } else {
            "GÜVENSİZ – Zemin Emniyet Gerilmesi Aşıldı (q_max > q_em)"
        }

        val warnings = mutableListOf<String>()
        if (!soilReportVerified) {
            warnings.add("ZORUNLU UYARI: Zemin etüt raporu doğrulanmadı olarak işaretli. Hesaplanan boyutlar ve gerilmeler kesin güvenlik sonucu DEĞİLDİR!")
        }
        if (qMaxKpa > allowableBearingKpa) {
            warnings.add("Uyarı: Maksimum taban basıncı (${fmtCivil(qMaxKpa, 1)} kPa) girilen q_em (${fmtCivil(allowableBearingKpa, 1)} kPa) değerini aşıyor!")
        }
        if (!noUplift) {
            warnings.add("Uyarı: Eksantrisite e = ${fmtCivil(eccentricityM, 3)} m > çekirdek sınırı (${fmtCivil(kernLimitM, 3)} m); temel tabanında gerilme sıfırlanması / açılma oluşuyor.")
        }
        if (groundwaterDepthMeters != null && groundwaterDepthMeters <= excavationDepthMeters) {
            warnings.add("Kritik Geoteknik Uyarı: Yeraltı suyu derinliği (${fmtCivil(groundwaterDepthMeters, 2)} m) kazı derinliğinin (${fmtCivil(excavationDepthMeters, 2)} m) içinde veya üzerindedir! Susuzlaştırma, kaldırma kuvveti ve efektif gerilme düşüşü dikkate alınmalıdır.")
        }
        if (soilClass == CivilSoilClass.ZE || soilClass == CivilSoilClass.ZF) {
            warnings.add("TBDY 2018 Zemin Sınıfı Uyarı: ${soilClass.code} sınıfı zeminlerde sıvılaşma, oturma ve sahaya özel zemin davranış analizi zorunludur.")
        }
        warnings.add("Temel kendi ağırlığı (${fmtCivil(selfWeightKn, 1)} kN) taban basıncı hesabına dahil edilmiştir; temel üzerindeki zemin dolgu ağırlığı, zımbalama (V_pd) ve TBDY 2018 deprem yüklemeleri tam analizde ayrıca kontrol edilmelidir.")
        warnings.add(CIVIL_CODE_VERIFICATION_NOTICE)

        val geotechSummary = buildList {
            if (soilClass != CivilSoilClass.UNSPECIFIED) add("Sınıf=${soilClass.code}")
            if (frictionAngleDeg != null) add("φ=${fmtCivil(frictionAngleDeg, 1)}°")
            if (cohesionKpa != null) add("c=${fmtCivil(cohesionKpa, 1)} kPa")
            if (soilUnitWeightKnM3 != null) add("γ=${fmtCivil(soilUnitWeightKnM3, 1)} kN/m³")
            if (groundwaterDepthMeters != null) add("YAS=${fmtCivil(groundwaterDepthMeters, 2)} m")
        }.joinToString(" • ").ifBlank { "Ek jeoteknik parametre girilmedi" }

        return CivilCalculationResult(
            moduleKey = "civil_foundation_soil",
            titleTr = "Temel ve Zemin Hesaplamaları (${foundationType.labelTr})",
            calculationCategoryTr = "İnşaat - Temel ve Zemin",
            isValid = true,
            primaryLabel = if (soilReportVerified) "Maks. Taban Basıncı (q_max)" else "Ön Tahmin Taban Basıncı (q_max)",
            primaryValue = fmtCivil(qMaxKpa, 1),
            primaryUnit = "kPa (q_em = ${fmtCivil(allowableBearingKpa, 1)} kPa)",
            inputs = buildList {
                add(civilTextParam("ftype", "Temel Tipi", foundationType.labelTr))
                add(civilParam("n_load", "Üst Yapı Eksenel Yükü (N)", axialLoadNKn, 1, "kN"))
                add(civilParam("m_load", "Eğilme Momenti (M)", momentMKnm, 1, "kN·m"))
                add(civilParam("q_em", "Zemin Emniyet Gerilmesi (q_em)", allowableBearingKpa, 1, "kPa"))
                add(civilTextParam("geo_ok", "Zemin Etüt Onayı", if (soilReportVerified) "Doğrulandı" else "Doğrulanmadı (Ön Tahmin)"))
                add(civilTextParam("geo_params", "Jeoteknik Giriş Verileri", geotechSummary))
                add(civilParam("b_l", "Temel Planı (B × L)", bMeters, 2, "m × ${fmtCivil(lMeters, 2)} m (h=${fmtCivil(footingHeightHM, 2)} m)"))
                add(civilTextParam("rc_grade", "Beton / Donatı Sınıfı", "${concreteClass.code} / ${rebarGrade.code} (Ø$rebarDiameterMm)"))
            },
            results = listOf(
                civilParam("a_req", "Gerekli Min. Temel Alanı (N / q_em)", requiredAreaM2, 2, "m²"),
                civilParam("a_prov", "Seçilen Temel Alanı (B × L)", footingAreaM2, 2, "m²"),
                civilParam("self_wt", "Temel Zatî Ağırlığı", selfWeightKn, 1, "kN"),
                civilParam("q_avg", "Ortalama Taban Basıncı (q_ort)", qAvgKpa, 1, "kPa"),
                civilParam("q_max", "Maksimum Taban Basıncı (q_max)", qMaxKpa, 1, "kPa"),
                civilParam("q_min", "Minimum Taban Basıncı (q_min)", qMinKpa, 1, "kPa"),
                civilParam("bearing_sf", "Zemin Taşıma Oranı (q_em / q_max)", bearingSafetyFactor, 2, if (bearingSafetyFactor >= 1.0) "(Uygun ≥ 1.0)" else "(Aşıldı < 1.0)"),
                civilParam("ecc", "Eksantrisite (e = M / N_top)", eccentricityM, 3, "m (Sınır ≤ ${fmtCivil(kernLimitM, 3)} m)"),
                civilParam("conc_vol", "Temel Beton Hacmi", concreteVolM3, 2, "m³"),
                civilParam("lean_vol", "Grobeton Hacmi", leanConcreteVolM3, 2, "m³"),
                civilParam("form_area", "Temel Kalıp Alanı", formworkAreaM2, 2, "m²"),
                civilTextParam("rebar_layout", "Önerilen Alt Izgara Donatısı", "Ø$rebarDiameterMm / $spacingCm cm çift yön (${fmtCivil(asReqMm2PerM / 100.0, 2)} cm²/m)"),
                civilParam("rebar_kg", "Temel Alt Donatı Ön Metrajı", bottomRebarWeightKg, 1, "kg (~${fmtCivil(steelIntensityKgM3, 0)} kg/m³)"),
                civilParam("exc_vol", "Kazı Hacmi (Çalışma Paylı)", excavationVolM3, 2, "m³"),
                civilParam("backfill_vol", "Geri Dolgu Hacmi", backfillVolM3, 2, "m³")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Gerekli Alan & Taban Basıncı", "A_req = N / q_em,  q_max,min = (N_top / A) · (1 ± 6e / L),  SF = q_em / q_max", standardReferenceId = "EN_1997"),
                EngineeringFormulaInfo("Temel Beton, Kalıp & Donatı Metrajı", "V_b = B·L·h,  A_k = 2(B+L)·h,  A_s = max(M_d/(0.9·d·f_yd), 0.0018·b·d)", standardReferenceId = "TS_500"),
                EngineeringFormulaInfo("Kazı ve Dolgu Hacmi", "V_kazı = (B+2c)(L+2c)·H_kazı,  V_dolgu = V_kazı - V_beton - V_grobeton", standardReferenceId = "TBDY_2018")
            ),
            steps = listOf(
                "1) Min. alan: A_req = ${fmtCivil(axialLoadNKn, 1)} / ${fmtCivil(allowableBearingKpa, 1)} = ${fmtCivil(requiredAreaM2, 2)} m² → Seçilen B×L = ${fmtCivil(bMeters, 2)}×${fmtCivil(lMeters, 2)} m (${fmtCivil(footingAreaM2, 2)} m²).",
                "2) Toplam düşey yük = ${fmtCivil(totalAxialNKn, 1)} kN, eksantrisite e = ${fmtCivil(eccentricityM, 3)} m (SF_zemin = ${fmtCivil(bearingSafetyFactor, 2)}).",
                "3) Taban basınçları: q_ort = ${fmtCivil(qAvgKpa, 1)} kPa, q_max = ${fmtCivil(qMaxKpa, 1)} kPa, q_min = ${fmtCivil(qMinKpa, 1)} kPa.",
                "4) Beton & Donatı Metrajı: Beton = ${fmtCivil(concreteVolM3, 2)} m³, Grobeton = ${fmtCivil(leanConcreteVolM3, 2)} m³, Kalıp = ${fmtCivil(formworkAreaM2, 2)} m², Alt Donatı (Ø$rebarDiameterMm/$spacingCm cm) ≈ ${fmtCivil(bottomRebarWeightKg, 1)} kg.",
                "5) Toprak işleri: Kazı = ${fmtCivil(excavationVolM3, 2)} m³, Geri Dolgu = ${fmtCivil(backfillVolM3, 2)} m³."
            ),
            technicalExplanationTr = "Temel alanı, taban basıncı dağılımı, eksantrisite kontrolü ile beton, kalıp, donatı ve kazı/dolgu metrajı hesaplandı.",
            assumptionsAndWarnings = warnings,
            standardReferences = listOf("CIVIL_GEOTECH_DATA_GAP", "EN_1997", "TS_500", "TBDY_2018"),
            safetyOrHonestyNoticeTr = if (!soilReportVerified) CIVIL_SOIL_STUDY_REQUIRED_NOTICE else null,
            statusBadgeTr = statusBadge
        )
    }
}
