package com.example.domain.manufacturing

import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringParameterValue
import com.example.domain.platform.TechnicalStandardsRegistry
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

/**
 * 2. Kesici Takım ve Takım Seçimi Hesaplama Motoru
 * Kapsam: Matkap kesme hızı & uç konik girişi, freze takımı seçimi (ae/D, ağız),
 * ISO 1832 torna uç geometrisi & yüzey pürüzlülüğü, kesici takım malzemesi & kaplama rehberi,
 * Taylor takım ömrü (Vc * T^n = C) ve doğrulanmış katalog dürüstlüğü ile başlangıç aralıkları.
 */
object CuttingToolCalculator {

    data class DrillAndMillRequest(
        val drillDiameterMm: Double = 12.0,
        val drillPointAngleDeg: Double = 118.0,
        val drillCuttingSpeedMMin: Double = 70.0,
        val drillFeedPerRevMm: Double = 0.18,
        val holeDepthMm: Double = 36.0,
        val holeCount: Int = 10,
        val millingCutterDiameterMm: Double = 16.0,
        val millingOperationKind: MillingOperationKind = MillingOperationKind.SHOULDER_ROUGH
    )

    data class Iso1832DecodeResult(
        val rawCode: String,
        val shapeDescTr: String,
        val clearanceDescTr: String,
        val toleranceDescTr: String,
        val chipbreakerHoleTypeTr: String,
        val noseRadiusMm: Double?,
        val cornerRadiusNoteTr: String,
        val isRecognizedCode: Boolean
    )

    data class InsertGeometryRequest(
        val isoCode: String = "CNMG120408",
        val feedPerRevMm: Double = 0.25,
        val overrideNoseRadiusMm: Double? = null
    )

    data class ToolRecommendationRequest(
        val workpieceGroup: IsoWorkpieceGroup = IsoWorkpieceGroup.ISO_P,
        val toolMaterial: CuttingToolMaterialType = CuttingToolMaterialType.CARBIDE,
        val coating: ToolCoatingType = ToolCoatingType.TIALN,
        val toolDiameterMm: Double = 20.0
    )

    data class TaylorLifeRequest(
        val solveMode: TaylorSolveMode = TaylorSolveMode.LIFE_FROM_VC,
        val cuttingSpeedMMin: Double = 180.0,
        val taylorConstantC: Double = 320.0,
        val taylorExponentN: Double = 0.25,
        val compareNewCuttingSpeedMMin: Double? = 210.0,
        val targetToolLifeMin: Double = 30.0,
        val expVc1MMin: Double = 180.0,
        val expLife1Min: Double = 40.0,
        val expVc2MMin: Double = 240.0,
        val expLife2Min: Double = 12.0
    )

    fun calculateDrillAndMill(req: DrillAndMillRequest): ManufacturingCalculationResult {
        val errors = mutableListOf<String>()
        if (!req.drillDiameterMm.isFinite() || req.drillDiameterMm <= 0.0) {
            errors.add("Matkap çapı (D) sıfırdan büyük olmalıdır.")
        }
        if (!req.drillPointAngleDeg.isFinite() || req.drillPointAngleDeg <= 10.0 || req.drillPointAngleDeg >= 179.0) {
            errors.add("Matkap uç açısı 10° ile 179° arasında olmalıdır (örn. 118° veya 140°).")
        }
        if (!req.drillCuttingSpeedMMin.isFinite() || req.drillCuttingSpeedMMin <= 0.0) {
            errors.add("Matkap kesme hızı (Vc) sıfırdan büyük olmalıdır.")
        }
        if (!req.drillFeedPerRevMm.isFinite() || req.drillFeedPerRevMm <= 0.0) {
            errors.add("Matkap devir başına ilerleme (fn) sıfırdan büyük olmalıdır.")
        }
        if (!req.holeDepthMm.isFinite() || req.holeDepthMm <= 0.0) {
            errors.add("Delik derinliği sıfırdan büyük olmalıdır.")
        }
        if (req.holeCount <= 0) {
            errors.add("Delik adedi en az 1 olmalıdır.")
        }
        if (!req.millingCutterDiameterMm.isFinite() || req.millingCutterDiameterMm <= 0.0) {
            errors.add("Freze takımı çapı (D) sıfırdan büyük olmalıdır.")
        }

        val standards = listOf("DIN_6580", "ISO_13399", "MFG_TOOL_CATALOG_GAP")
        if (errors.isNotEmpty()) {
            return mfgErrorResult(
                moduleKey = "mfg_cutting_tools",
                titleTr = "Matkap & Freze Takımı Seçimi",
                errors = errors,
                standardIds = standards
            )
        }

        val rpm = (1000.0 * req.drillCuttingSpeedMMin) / (PI * req.drillDiameterMm)
        val vfMmMin = rpm * req.drillFeedPerRevMm
        val halfAngleRad = Math.toRadians(req.drillPointAngleDeg / 2.0)
        // Matkap uç konik boyu lc = D / (2 * tan(κ/2))
        val tipAllowanceMm = req.drillDiameterMm / (2.0 * tan(halfAngleRad))
        val effectiveHoleTravelMm = req.holeDepthMm + tipAllowanceMm + 2.0 // +2 mm emniyet yaklaşma
        val singleHoleTimeMin = effectiveHoleTravelMm / vfMmMin
        val totalDrillingTimeMin = (effectiveHoleTravelMm * req.holeCount) / vfMmMin

        val suggestedMillAeMin = when (req.millingOperationKind) {
            MillingOperationKind.SLOTTING -> req.millingCutterDiameterMm
            MillingOperationKind.SHOULDER_ROUGH -> req.millingCutterDiameterMm * 0.25
            MillingOperationKind.HSM_TROCHOIDAL -> req.millingCutterDiameterMm * 0.05
            MillingOperationKind.FACE_MILLING -> req.millingCutterDiameterMm * 0.60
            MillingOperationKind.FINISHING -> req.millingCutterDiameterMm * 0.02
        }
        val suggestedMillAeMax = when (req.millingOperationKind) {
            MillingOperationKind.SLOTTING -> req.millingCutterDiameterMm
            MillingOperationKind.SHOULDER_ROUGH -> req.millingCutterDiameterMm * 0.50
            MillingOperationKind.HSM_TROCHOIDAL -> req.millingCutterDiameterMm * 0.15
            MillingOperationKind.FACE_MILLING -> req.millingCutterDiameterMm * 0.80
            MillingOperationKind.FINISHING -> req.millingCutterDiameterMm * 0.10
        }
        val ldRatioWarning = if (req.holeDepthMm / req.drillDiameterMm > 5.0) {
            "Delik L/D oranı = ${fmtMfg(req.holeDepthMm / req.drillDiameterMm, 1)} (> 5xD): gagalama (peck drilling) veya içten soğutmalı karbür matkap gereklidir."
        } else {
            "Delik L/D oranı = ${fmtMfg(req.holeDepthMm / req.drillDiameterMm, 1)} (≤ 5xD standart delme)."
        }

        return ManufacturingCalculationResult(
            moduleKey = "mfg_cutting_tools",
            titleTr = "Matkap Kesme Hızı & Freze Takımı Seçimi",
            isValid = true,
            primaryLabel = "Matkap Devri (n) / İlerleme (Vf)",
            primaryValue = "${fmtMfg(rpm, 0)} rpm • ${fmtMfg(vfMmMin, 1)}",
            primaryUnit = "mm/dak",
            inputs = listOf(
                mfgParam("drill_d", "Matkap Çapı (D)", fmtMfg(req.drillDiameterMm), "mm", req.drillDiameterMm),
                mfgParam("drill_kappa", "Uç Açısı (κ)", fmtMfg(req.drillPointAngleDeg, 0), "°", req.drillPointAngleDeg),
                mfgParam("drill_vc_fn", "Matkap Vc / fn", "${fmtMfg(req.drillCuttingSpeedMMin)} m/dak • ${fmtMfg(req.drillFeedPerRevMm, 3)} mm/dev"),
                mfgParam("drill_holes", "Delik Derinliği × Adet", "${fmtMfg(req.holeDepthMm)} mm × ${req.holeCount}", "delik", req.holeCount.toDouble()),
                mfgParam("mill_kind", "Freze Operasyonu (D=${fmtMfg(req.millingCutterDiameterMm)} mm)", req.millingOperationKind.labelTr)
            ),
            results = listOf(
                mfgParam("drill_rpm", "Matkap Devri (n)", fmtMfg(rpm, 0), "rpm", rpm),
                mfgParam("drill_vf", "Matkap İlerleme Hızı (Vf)", fmtMfg(vfMmMin), "mm/dak", vfMmMin),
                mfgParam("drill_tip", "Uç Konik Giriş Payı (lc)", fmtMfg(tipAllowanceMm), "mm", tipAllowanceMm),
                mfgParam("drill_single", "Tek Delik Etkin Yol / Süre", "${fmtMfg(effectiveHoleTravelMm)} mm", "(${fmtMfg(singleHoleTimeMin * 60.0, 1)} s)", singleHoleTimeMin * 60.0),
                mfgParam("drill_total", "Toplam Delme Süresi (${req.holeCount} delik)", fmtMfg(totalDrillingTimeMin, 2), "dak (boşta hareket hariç)", totalDrillingTimeMin),
                mfgParam("mill_ae", "Freze Yanal Stepover (ae)", "${fmtMfg(suggestedMillAeMin)} – ${fmtMfg(suggestedMillAeMax)}", "mm", suggestedMillAeMin),
                mfgParam("mill_flutes", "Freze Ağız / Takım Rehberi", req.millingOperationKind.fluteGuidanceTr)
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Matkap Devri ve İlerlemesi", "n = (1000 · Vc) / (π · D)  |  Vf = n · fn", "DIN 6580"),
                EngineeringFormulaInfo("Matkap Uç Konik Payı", "lc = D / (2 · tan(κ / 2))", "Standart Matkap Geometrisi")
            ),
            steps = listOf(
                "1) n = (1000 × ${fmtMfg(req.drillCuttingSpeedMMin)}) / (π × ${fmtMfg(req.drillDiameterMm)}) = ${fmtMfg(rpm, 0)} rpm",
                "2) Vf = ${fmtMfg(rpm, 0)} × ${fmtMfg(req.drillFeedPerRevMm, 3)} = ${fmtMfg(vfMmMin)} mm/dak",
                "3) Konik uç payı lc = ${fmtMfg(req.drillDiameterMm)} / (2 × tan(${fmtMfg(req.drillPointAngleDeg / 2.0)}°)) = ${fmtMfg(tipAllowanceMm)} mm",
                "4) Freze ${req.millingOperationKind.labelTr} için ${req.millingOperationKind.recommendedAeOverDRangeTr} → ae = ${fmtMfg(suggestedMillAeMin)}..${fmtMfg(suggestedMillAeMax)} mm"
            ),
            standardReferences = standards,
            assumptionsAndWarnings = listOf(
                ldRatioWarning,
                "Delme süresine tezgah hızlı G00 pozisyonlama ve takım değiştirme süreleri dahil değildir.",
                TechnicalStandardsRegistry.buildMissingCatalogDataNotice("Üretici Marka Özel Matkap/Freze Serileri")
            ),
            hasCatalogDataGapNotice = true,
            technicalExplanationTr = "Matkap uç konik giriş payı açık deliklerde tam çap çıkışı için kritik olup delme süresine ve freze operasyon türüne göre başlangıç ae/D seçimi üretilmiştir."
        )
    }

    fun decodeIso1832(rawCode: String): Iso1832DecodeResult {
        val clean = rawCode.trim().uppercase().replace(" ", "").replace("-", "")
        if (clean.length < 4) {
            return Iso1832DecodeResult(
                rawCode = rawCode,
                shapeDescTr = "Geçersiz veya çok kısa ISO 1832 kodu",
                clearanceDescTr = "En az ilk 4 harf (örn. CNMG, WNMG, CCMT, DCMT) gereklidir.",
                toleranceDescTr = "—",
                chipbreakerHoleTypeTr = "—",
                noseRadiusMm = null,
                cornerRadiusNoteTr = "Kod çözümlenemedi.",
                isRecognizedCode = false
            )
        }
        val shape = when (clean[0]) {
            'C' -> "C – 80° Eşkenar Dörtgen (Kaba & yarı finiş en yaygın)"
            'D' -> "D – 55° Eşkenar Dörtgen (Profil & kopya tornalama)"
            'W' -> "W – 80° Trigon (Ekonomik 6 kesme kenarı, kaba)"
            'V' -> "V – 35° Sivri Eşkenar (Dar kanal & ince profil)"
            'T' -> "T – 60° Eşkenar Üçgen (Genel iç/dış tornalama)"
            'S' -> "S – 90° Kare (Ağır kaba & yüksek kenar mukavemeti)"
            'R' -> "R – Yuvarlak (Ağır darbeli kaba & yüksek ilerleme)"
            else -> "${clean[0]} – Özel / Tanımsız Uç Şekli (ISO 1832 kontrol ediniz)"
        }
        val clearance = when (clean[1]) {
            'N' -> "N – 0° Boşluk Açısı (Negatif uç, çift taraflı ekonomiklik)"
            'C' -> "C – 7° Boşluk Açısı (Pozitif uç, düşük kesme kuvveti / iç çap)"
            'P' -> "P – 11° Pozitif Boşluk Açısı (İnce cidarlı / alüminyum)"
            'E' -> "E – 20° Yüksek Pozitif Açılı Uç"
            'B' -> "B – 5° Boşluk Açısı"
            else -> "${clean[1]} – Diğer Boşluk Açısı"
        }
        val tolerance = when (clean[2]) {
            'M' -> "M – Preslenip sinterlenmiş orta tolerans (en yaygın)"
            'G' -> "G – Taşlanmış yüksek hassasiyetli uç (finishing)"
            'E' -> "E – Çok dar hassasiyetli taşlanmış uç"
            'U' -> "U – Kaba toleranslı sinterlenmiş uç"
            else -> "${clean[2]} – Standart tolerans sınıfı"
        }
        val clamping = when (clean[3]) {
            'G' -> "G – Silindirik delikli ve çift taraflı talaş kırıcılı"
            'T' -> "T – Havşalı vida delikli, tek taraflı talaş kırıcılı"
            'M' -> "M – Delikli ve tek taraflı talaş kırıcılı"
            'W' -> "W – Havşa delikli, talaş kırıcısız"
            'A' -> "A – Delikli, talaş kırıcısız"
            else -> "${clean[3]} – Özel sıkma/talaş kırıcı tipi"
        }

        // Son 2 rakam genellikle köşe radyüsünü verir (örn 04 -> 0.4, 08 -> 0.8, 12 -> 1.2 mm)
        val radiusCode = if (clean.length >= 10 && clean[8].isDigit() && clean[9].isDigit()) {
            clean.substring(8, 10)
        } else if (clean.length >= 8 && clean.takeLast(2).all { it.isDigit() }) {
            clean.takeLast(2)
        } else null

        val noseRadiusMm = when (radiusCode) {
            "00" -> 0.0
            "01" -> 0.1
            "02" -> 0.2
            "04" -> 0.4
            "08" -> 0.8
            "12" -> 1.2
            "16" -> 1.6
            "24" -> 2.4
            else -> null
        }
        val radiusNote = if (noseRadiusMm != null && noseRadiusMm > 0.0) {
            "Kod sonu ($radiusCode) → Köşe radyüsü rε = ${fmtMfg(noseRadiusMm, 2)} mm"
        } else {
            "Köşe radyüsü koddan otomatik çıkarılamadı; manuel rε girişi kullanılabilir."
        }
        return Iso1832DecodeResult(
            rawCode = clean,
            shapeDescTr = shape,
            clearanceDescTr = clearance,
            toleranceDescTr = tolerance,
            chipbreakerHoleTypeTr = clamping,
            noseRadiusMm = noseRadiusMm,
            cornerRadiusNoteTr = radiusNote,
            isRecognizedCode = clean[0] in setOf('C', 'D', 'W', 'V', 'T', 'S', 'R')
        )
    }

    fun calculateInsertGeometry(req: InsertGeometryRequest): ManufacturingCalculationResult {
        val errors = mutableListOf<String>()
        val decoded = decodeIso1832(req.isoCode)
        val rEps = req.overrideNoseRadiusMm ?: decoded.noseRadiusMm

        if (req.isoCode.isBlank()) {
            errors.add("ISO 1832 uç kodu boş bırakılamaz (örn. CNMG120408).")
        }
        if (rEps == null || !rEps.isFinite() || rEps <= 0.0) {
            errors.add("Köşe radyüsü (rε) pozitif olmalıdır (örn. 0.4 veya 0.8 mm).")
        }
        if (!req.feedPerRevMm.isFinite() || req.feedPerRevMm <= 0.0) {
            errors.add("Devir başına ilerleme (fn) sıfırdan büyük olmalıdır.")
        }

        val standards = listOf("ISO_1832", "ISO_13399")
        if (errors.isNotEmpty()) {
            return mfgErrorResult("mfg_cutting_tools", "Torna Uç Geometrisi (ISO 1832)", errors, standards)
        }

        val radiusMm = rEps!!
        // Teorik kinematik pürüzlülük: Rmax (Rt) ≈ fn^2 / (8 * rε) mm -> * 1000 µm; Ra ≈ Rmax / 4
        val rMaxMicron = ((req.feedPerRevMm * req.feedPerRevMm) / (8.0 * radiusMm)) * 1000.0
        val raMicron = rMaxMicron / 4.0
        // Pratik kural: fn <= 0.5 * rε önerilir (talaş kırıcı verimi ve yüzey kalitesi için)
        val maxRecommendedFeedMm = radiusMm * 0.5
        val warnings = mutableListOf<String>()
        if (req.feedPerRevMm > maxRecommendedFeedMm) {
            warnings.add("İlerleme fn (${fmtMfg(req.feedPerRevMm, 3)} mm/dev), pratik üst sınır olan 0.5·rε (${fmtMfg(maxRecommendedFeedMm, 2)} mm/dev) değerini aşıyor; kaba yüzey veya uç kırılma riski oluşabilir.")
        }
        warnings.add("Hesaplanan Ra / Rmax değerleri yalnızca teorik kinematik pürüzlülüktür; gerçek yüzey kalitesi yığma kenar (BUE), titreşim ve talaş kırıcı geometrisine bağlıdır.")
        if (!decoded.isRecognizedCode) {
            warnings.add("Girilen kod başlangıcı standart ISO 1832 yaygın harfleriyle eşleşmedi; yalnızca geometrik rε hesabı üretildi.")
        }

        return ManufacturingCalculationResult(
            moduleKey = "mfg_cutting_tools",
            titleTr = "Torna Uç Geometrisi & Yüzey Pürüzlülüğü (${decoded.rawCode})",
            isValid = true,
            primaryLabel = "Teorik Yüzey Pürüzlülüğü (Ra / Rmax)",
            primaryValue = "Ra ≈ ${fmtMfg(raMicron, 2)} µm",
            primaryUnit = "(Rmax ≈ ${fmtMfg(rMaxMicron, 2)} µm)",
            inputs = listOf(
                mfgParam("iso_code", "ISO 1832 Kodu", decoded.rawCode),
                mfgParam("re", "Köşe Radyüsü (rε)", fmtMfg(radiusMm, 2), "mm", radiusMm),
                mfgParam("fn", "İlerleme (fn)", fmtMfg(req.feedPerRevMm, 3), "mm/dev", req.feedPerRevMm)
            ),
            results = listOf(
                mfgParam("iso_shape", "1. Harf (Şekil)", decoded.shapeDescTr),
                mfgParam("iso_clear", "2. Harf (Boşluk)", decoded.clearanceDescTr),
                mfgParam("iso_tol", "3. Harf (Tolerans)", decoded.toleranceDescTr),
                mfgParam("iso_clamp", "4. Harf (Sıkma / Tip)", decoded.chipbreakerHoleTypeTr),
                mfgParam("rmax", "Teorik Rmax (Rt)", fmtMfg(rMaxMicron, 2), "µm", rMaxMicron),
                mfgParam("ra", "Teorik Ra (≈ Rmax/4)", fmtMfg(raMicron, 2), "µm", raMicron),
                mfgParam("fn_max", "Pratik Üst İlerleme Sınırı (0.5·rε)", fmtMfg(maxRecommendedFeedMm, 2), "mm/dev", maxRecommendedFeedMm)
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Teorik Kinematik Pürüzlülük", "Rmax ≈ (fn² / (8 · rε)) · 1000 [µm]  |  Ra ≈ Rmax / 4", "ISO 1832 / Talaşlı İmalat Teorisi")
            ),
            steps = listOf(
                "1) ISO 1832 ayrıştırması: ${decoded.cornerRadiusNoteTr}",
                "2) Rmax = (${fmtMfg(req.feedPerRevMm, 3)}² / (8 × ${fmtMfg(radiusMm, 2)})) × 1000 = ${fmtMfg(rMaxMicron, 2)} µm",
                "3) Ra ≈ ${fmtMfg(rMaxMicron, 2)} / 4 = ${fmtMfg(raMicron, 2)} µm"
            ),
            standardReferences = standards,
            assumptionsAndWarnings = warnings,
            technicalExplanationTr = "ISO 1832 uç kodundan şekil, boşluk açısı, sıkma tipi ve köşe radyüsü çözümlenmiş; seçilen ilerleme için teorik yüzey pürüzlülüğü hesaplanmıştır."
        )
    }

    fun calculateMaterialAndCoatingGuide(req: ToolRecommendationRequest): ManufacturingCalculationResult {
        if (!req.toolDiameterMm.isFinite() || req.toolDiameterMm <= 0.0) {
            return mfgErrorResult(
                "mfg_cutting_tools",
                "Kesici Takım Malzemesi & Kaplama Seçimi",
                listOf("Takım çapı (D) sıfırdan büyük olmalıdır."),
                listOf("DIN_6580", "MFG_TOOL_CATALOG_GAP")
            )
        }

        val scale = req.toolMaterial.speedMultiplierVsCarbide
        val vcLow = req.workpieceGroup.suggestedVcMinMMin * scale
        val vcHigh = req.workpieceGroup.suggestedVcMaxMMin * scale
        val rpmLow = (1000.0 * vcLow) / (PI * req.toolDiameterMm)
        val rpmHigh = (1000.0 * vcHigh) / (PI * req.toolDiameterMm)

        val compatibilityWarnings = mutableListOf<String>()
        if (req.workpieceGroup in setOf(IsoWorkpieceGroup.ISO_P, IsoWorkpieceGroup.ISO_M, IsoWorkpieceGroup.ISO_K) &&
            req.toolMaterial == CuttingToolMaterialType.PCD
        ) {
            compatibilityWarnings.add("KRİTİK UYARI: PCD (Elmas) kesici uçlar demir esaslı alaşımlarla (çelik/dökme demir) yüksek sıcaklıkta karbon difüzyonu yaparak hızla aşınır! Bunun yerine Karbür veya CBN kullanın.")
        }
        if (req.workpieceGroup == IsoWorkpieceGroup.ISO_N && req.coating in setOf(ToolCoatingType.TIALN, ToolCoatingType.TIN)) {
            compatibilityWarnings.add("Alüminyum (ISO N) işlemede TiAlN/AlTiN kaplamadaki alüminyum, iş parçasıyla soğuk kaynaşma (BUE) yapabilir; kaplamasız parlak karbür, ZrN veya DLC tercih edilmelidir.")
        }
        if (req.toolMaterial == CuttingToolMaterialType.HSS && req.coating == ToolCoatingType.CVD_AL2O3) {
            compatibilityWarnings.add("CVD kaplama ~1000 °C proses sıcaklığı gerektirir; HSS takımlara değil yalnızca karbür altlıklara uygulanır.")
        }
        compatibilityWarnings.add(
            "Üretici Katalog Verisi Şeffaflığı: Gösterilen Vc ve devir aralıkları yalnızca genel ISO malzeme sınıfı başlangıç rehberidir; belirli bir üreticinin ticari uç/kalite (grade) kodu için doğrulanmış kesin katalog parametresi yerine geçmez."
        )
        compatibilityWarnings.add(TechnicalStandardsRegistry.buildMissingCatalogDataNotice("${req.workpieceGroup.code} / ${req.toolMaterial.name}"))

        return ManufacturingCalculationResult(
            moduleKey = "mfg_cutting_tools",
            titleTr = "Kesici Takım Malzemesi, Kaplama & Başlangıç Önerisi",
            isValid = true,
            primaryLabel = "Genel Başlangıç Vc Aralığı (Katalog Dışı Rehber)",
            primaryValue = "${fmtMfg(vcLow, 0)} – ${fmtMfg(vcHigh, 0)}",
            primaryUnit = "m/dak",
            inputs = listOf(
                mfgParam("wp_group", "İş Parçası Grubu", req.workpieceGroup.labelTr),
                mfgParam("tool_mat", "Takım Malzemesi", req.toolMaterial.labelTr),
                mfgParam("coating", "Kaplama Türü", req.coating.labelTr),
                mfgParam("tool_d", "Takım Çapı (D)", fmtMfg(req.toolDiameterMm), "mm", req.toolDiameterMm)
            ),
            results = listOf(
                mfgParam("vc_guide", "Tahmini Vc Başlangıç Aralığı", "${fmtMfg(vcLow, 0)} – ${fmtMfg(vcHigh, 0)}", "m/dak", vcLow),
                mfgParam("rpm_guide", "Karşılık Gelen Devir Aralığı (n)", "${fmtMfg(rpmLow, 0)} – ${fmtMfg(rpmHigh, 0)}", "rpm", rpmLow),
                mfgParam("iso13399_dc", "ISO 13399 Geometrik Sembol Eşlemesi", "DC = ${fmtMfg(req.toolDiameterMm)} mm", "(RE, APMX, LF, ZEFP sözlüğü)"),
                mfgParam("coat_spec", "Kaplama Oksidasyon Sınırı / Sertlik", "${req.coating.oxidationLimitC} °C", req.coating.hardnessHvApprox),
                mfgParam("mat_spec", "Takım Malzemesi Sıcaklık / Taylor n", req.toolMaterial.maxTempNoteTr, req.toolMaterial.typicalTaylorNRangeTr),
                mfgParam("coat_note", "Kaplama Uygulama Notu", req.coating.applicationNoteTr),
                mfgParam("kc11", "Önerilen Özgül Kesme Kuvveti (kc1.1)", fmtMfg(req.workpieceGroup.sampleKc11Mpa, 0), "MPa (yaklaşık)", req.workpieceGroup.sampleKc11Mpa)
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Genel Devir Karşılığı", "n = (1000 · Vc) / (π · DC)", "DIN 6580 / ISO 13399 DC")
            ),
            steps = listOf(
                "1) ${req.workpieceGroup.code} grubu temel karbür referans aralığı: ${fmtMfg(req.workpieceGroup.suggestedVcMinMMin, 0)}–${fmtMfg(req.workpieceGroup.suggestedVcMaxMMin, 0)} m/dak",
                "2) Takım malzemesi çarpanı (${req.toolMaterial.speedMultiplierVsCarbide}×) → ${fmtMfg(vcLow, 0)}–${fmtMfg(vcHigh, 0)} m/dak",
                "3) ISO 13399 DC = ${fmtMfg(req.toolDiameterMm)} mm için n = ${fmtMfg(rpmLow, 0)}..${fmtMfg(rpmHigh, 0)} rpm (Not: ISO 13399 yalnızca parametre sözlüğüdür)"
            ),
            standardReferences = listOf("DIN_6580", "ISO_13399", "ISO_3685", "MFG_TOOL_CATALOG_GAP"),
            assumptionsAndWarnings = compatibilityWarnings,
            hasCatalogDataGapNotice = true,
            technicalExplanationTr = "Malzeme grubu, takım altlığı ve kaplama uyumu kontrol edilmiş; ISO 13399 yalnızca geometrik veri sözlüğü (DC, RE, APMX, LF) olarak referans alınmış ve üretici katalog verisi eksikliği şeffaf biçimde belirtilmiştir."
        )
    }

    fun calculateTaylorToolLife(req: TaylorLifeRequest): ManufacturingCalculationResult {
        val standards = listOf("ISO_3685")

        return when (req.solveMode) {
            TaylorSolveMode.LIFE_FROM_VC -> {
                val errors = mutableListOf<String>()
                if (!req.cuttingSpeedMMin.isFinite() || req.cuttingSpeedMMin <= 0.0) {
                    errors.add("Kesme hızı (Vc) sıfırdan büyük olmalıdır.")
                }
                if (!req.taylorConstantC.isFinite() || req.taylorConstantC <= 0.0) {
                    errors.add("Taylor sabiti (C) sıfırdan büyük olmalıdır.")
                }
                if (!req.taylorExponentN.isFinite() || req.taylorExponentN <= 0.0 || req.taylorExponentN >= 1.0) {
                    errors.add("Taylor üssü (n) 0 ile 1 arasında olmalıdır (örn. HSS ~0.12, Karbür ~0.25, Seramik ~0.45).")
                }
                if (req.compareNewCuttingSpeedMMin != null &&
                    (!req.compareNewCuttingSpeedMMin.isFinite() || req.compareNewCuttingSpeedMMin <= 0.0)
                ) {
                    errors.add("Karşılaştırma kesme hızı (Vc2) sıfırdan büyük olmalıdır.")
                }
                if (errors.isNotEmpty()) {
                    return mfgErrorResult("mfg_cutting_tools", "Taylor Takım Ömrü Hesaplama", errors, standards)
                }

                // Vc * T^n = C => T = (C / Vc)^(1/n)
                val toolLifeMin = (req.taylorConstantC / req.cuttingSpeedMMin).pow(1.0 / req.taylorExponentN)
                val newLifeMin = req.compareNewCuttingSpeedMMin?.let { vc2 ->
                    (req.taylorConstantC / vc2).pow(1.0 / req.taylorExponentN)
                }
                val changePct = newLifeMin?.let { ((it - toolLifeMin) / toolLifeMin) * 100.0 }

                val warnings = mutableListOf(
                    "Taylor denklemi sabit ilerleme (fn), sabit talaş derinliği (ap) ve belirli bir krater/yan aşınma kriteri (örn. ISO 3685 VB = 0.3 mm) için deneysel olarak geçerlidir.",
                    "C ve n katsayıları iş parçası sertliği, soğutma sıvısı ve kaplamaya göre değişir; girilen değerler kullanıcı veya tezgah deneyi varsayımıdır."
                )
                if (toolLifeMin > 1000.0) {
                    warnings.add("Hesaplanan T > 1000 dakika çıktı; çok düşük kesme hızlarında BUE veya mikro kırılma baskın olabileceğinden Taylor log-lineer bölgesi dışına çıkılabilir.")
                } else if (toolLifeMin < 3.0) {
                    warnings.add("Hesaplanan takım ömrü çok kısa (< 3 dak)! Termal yumuşama nedeniyle kesme hızını düşürmeniz önerilir.")
                }

                ManufacturingCalculationResult(
                    moduleKey = "mfg_cutting_tools",
                    titleTr = "Taylor Takım Ömrü Hesaplama (ISO 3685)",
                    isValid = true,
                    primaryLabel = "Beklenen Takım Ömrü (T)",
                    primaryValue = fmtMfg(toolLifeMin, 2),
                    primaryUnit = "dakika",
                    inputs = buildList {
                        add(mfgParam("vc1", "Kesme Hızı (Vc1)", fmtMfg(req.cuttingSpeedMMin), "m/dak", req.cuttingSpeedMMin))
                        add(mfgParam("c", "Taylor Sabiti (C)", fmtMfg(req.taylorConstantC), "m/dak (T=1 dak)", req.taylorConstantC))
                        add(mfgParam("n", "Taylor Üssü (n)", fmtMfg(req.taylorExponentN, 3), "", req.taylorExponentN))
                        req.compareNewCuttingSpeedMMin?.let {
                            add(mfgParam("vc2", "Karşılaştırma Hızı (Vc2)", fmtMfg(it), "m/dak", it))
                        }
                    },
                    results = buildList {
                        add(mfgParam("t1_min", "Takım Ömrü T1", fmtMfg(toolLifeMin, 2), "dakika", toolLifeMin))
                        add(mfgParam("t1_hr", "Saatlik Karşılığı", fmtMfg(toolLifeMin / 60.0, 2), "saat", toolLifeMin / 60.0))
                        if (newLifeMin != null && changePct != null) {
                            add(mfgParam("t2_min", "Vc2 İçin Takım Ömrü (T2)", fmtMfg(newLifeMin, 2), "dakika", newLifeMin))
                            add(mfgParam("delta_pct", "Ömür Değişimi (ΔT)", String.format("%+.1f%%", changePct), "", changePct))
                        }
                    },
                    formulas = listOf(
                        EngineeringFormulaInfo("Taylor Takım Ömrü Denklemi", "Vc · Tⁿ = C  ⇒  T = (C / Vc)^(1/n)", "ISO 3685")
                    ),
                    steps = buildList {
                        add("1) T1 = (${fmtMfg(req.taylorConstantC)} / ${fmtMfg(req.cuttingSpeedMMin)})^(1 / ${fmtMfg(req.taylorExponentN, 3)}) = ${fmtMfg(toolLifeMin, 2)} dakika")
                        if (req.compareNewCuttingSpeedMMin != null && newLifeMin != null && changePct != null) {
                            add("2) Vc2 = ${fmtMfg(req.compareNewCuttingSpeedMMin)} m/dak → T2 = ${fmtMfg(newLifeMin, 2)} dakika (${String.format("%+.1f%%", changePct)})")
                        }
                    },
                    standardReferences = standards,
                    assumptionsAndWarnings = warnings,
                    technicalExplanationTr = "ISO 3685 Taylor modeli kullanılarak kesme hızı değişiminin takım ömrü üzerindeki üstel etkisi analiz edildi."
                )
            }

            TaylorSolveMode.VC_FOR_TARGET_LIFE -> {
                val errors = mutableListOf<String>()
                if (!req.targetToolLifeMin.isFinite() || req.targetToolLifeMin <= 0.0) {
                    errors.add("Hedef takım ömrü (T_hedef) sıfırdan büyük olmalıdır.")
                }
                if (!req.taylorConstantC.isFinite() || req.taylorConstantC <= 0.0) {
                    errors.add("Taylor sabiti (C) sıfırdan büyük olmalıdır.")
                }
                if (!req.taylorExponentN.isFinite() || req.taylorExponentN <= 0.0 || req.taylorExponentN >= 1.0) {
                    errors.add("Taylor üssü (n) 0 ile 1 arasında olmalıdır.")
                }
                if (errors.isNotEmpty()) {
                    return mfgErrorResult("mfg_cutting_tools", "Taylor Hedef Ömür → Kesme Hızı", errors, standards)
                }

                // Vc = C / T^n
                val targetVc = req.taylorConstantC / req.targetToolLifeMin.pow(req.taylorExponentN)
                val vc15Min = req.taylorConstantC / 15.0.pow(req.taylorExponentN)
                val vc60Min = req.taylorConstantC / 60.0.pow(req.taylorExponentN)

                ManufacturingCalculationResult(
                    moduleKey = "mfg_cutting_tools",
                    titleTr = "Taylor Hedef Ömürden Kesme Hızı (ISO 3685)",
                    isValid = true,
                    primaryLabel = "Hedef Kesme Hızı (Vc_hedef)",
                    primaryValue = fmtMfg(targetVc, 2),
                    primaryUnit = "m/dak",
                    inputs = listOf(
                        mfgParam("t_target", "Hedef Takım Ömrü (T)", fmtMfg(req.targetToolLifeMin, 1), "dakika", req.targetToolLifeMin),
                        mfgParam("c", "Taylor Sabiti (C)", fmtMfg(req.taylorConstantC), "m/dak", req.taylorConstantC),
                        mfgParam("n", "Taylor Üssü (n)", fmtMfg(req.taylorExponentN, 3), "", req.taylorExponentN)
                    ),
                    results = listOf(
                        mfgParam("vc_target", "Gerekli Kesme Hızı (Vc)", fmtMfg(targetVc, 2), "m/dak", targetVc),
                        mfgParam("vc_15", "Referans 15 Dakikalık Ömür Hızı (V15)", fmtMfg(vc15Min, 2), "m/dak", vc15Min),
                        mfgParam("vc_60", "Referans 60 Dakikalık Ömür Hızı (V60)", fmtMfg(vc60Min, 2), "m/dak", vc60Min)
                    ),
                    formulas = listOf(
                        EngineeringFormulaInfo("Hedef Ömür Kesme Hızı", "Vc = C / Tⁿ", "ISO 3685")
                    ),
                    steps = listOf(
                        "1) Vc = ${fmtMfg(req.taylorConstantC)} / ${fmtMfg(req.targetToolLifeMin, 1)}^${fmtMfg(req.taylorExponentN, 3)} = ${fmtMfg(targetVc, 2)} m/dak",
                        "2) Kıyas referansları: V15 = ${fmtMfg(vc15Min, 2)} m/dak | V60 = ${fmtMfg(vc60Min, 2)} m/dak"
                    ),
                    standardReferences = standards,
                    assumptionsAndWarnings = listOf(
                        "Hesaplanan Vc yalnızca girilen C ve n katsayılarının deneysel olarak geçerli olduğu ilerleme/talaş derinliği penceresinde doğrudur."
                    ),
                    technicalExplanationTr = "Belirlenen takım değiştirme ömrü T için önerilen hedef kesme hızı ISO 3685 ters Taylor bağıntısıyla çözüldü."
                )
            }

            TaylorSolveMode.CALIBRATE_FROM_TWO_TESTS -> {
                val errors = mutableListOf<String>()
                if (!req.expVc1MMin.isFinite() || req.expVc1MMin <= 0.0 ||
                    !req.expVc2MMin.isFinite() || req.expVc2MMin <= 0.0
                ) {
                    errors.add("Deney kesme hızları (Vc1 ve Vc2) sıfırdan büyük olmalıdır.")
                }
                if (!req.expLife1Min.isFinite() || req.expLife1Min <= 0.0 ||
                    !req.expLife2Min.isFinite() || req.expLife2Min <= 0.0
                ) {
                    errors.add("Deney takım ömürleri (T1 ve T2) sıfırdan büyük olmalıdır.")
                }
                if (req.expVc1MMin == req.expVc2MMin || req.expLife1Min == req.expLife2Min) {
                    errors.add("İki deney noktası birbirinden farklı kesme hızı ve ömre sahip olmalıdır.")
                } else if ((req.expVc2MMin > req.expVc1MMin && req.expLife2Min >= req.expLife1Min) ||
                    (req.expVc1MMin > req.expVc2MMin && req.expLife1Min >= req.expLife2Min)
                ) {
                    errors.add("Fiziksel Taylor davranışı gereği yüksek kesme hızında takım ömrü daha kısa olmalıdır (Vc2 > Vc1 ⇒ T2 < T1).")
                }
                if (errors.isNotEmpty()) {
                    return mfgErrorResult("mfg_cutting_tools", "Taylor Katsayı Kalibrasyonu (C & n)", errors, standards)
                }

                val nCal = ln(req.expVc1MMin / req.expVc2MMin) / ln(req.expLife2Min / req.expLife1Min)
                if (!nCal.isFinite() || nCal <= 0.0 || nCal >= 1.0) {
                    return mfgErrorResult(
                        "mfg_cutting_tools",
                        "Taylor Katsayı Kalibrasyonu (C & n)",
                        listOf("Hesaplanan Taylor üssü n = ${fmtMfg(nCal, 3)} fiziksel aralığın (0 < n < 1) dışında çıktı; deney verilerini kontrol edin."),
                        standards
                    )
                }
                val cCal = req.expVc1MMin * req.expLife1Min.pow(nCal)
                val v15 = cCal / 15.0.pow(nCal)
                val v60 = cCal / 60.0.pow(nCal)

                ManufacturingCalculationResult(
                    moduleKey = "mfg_cutting_tools",
                    titleTr = "2 Deney Noktasından Taylor Kalibrasyonu (C & n)",
                    isValid = true,
                    primaryLabel = "Kalibre Edilen Taylor Katsayıları",
                    primaryValue = "n = ${fmtMfg(nCal, 3)} • C = ${fmtMfg(cCal, 1)}",
                    primaryUnit = "m/dak",
                    inputs = listOf(
                        mfgParam("exp1", "Deney Noktası 1 (Vc1, T1)", "${fmtMfg(req.expVc1MMin, 1)} m/dak", "${fmtMfg(req.expLife1Min, 1)} dak", req.expVc1MMin),
                        mfgParam("exp2", "Deney Noktası 2 (Vc2, T2)", "${fmtMfg(req.expVc2MMin, 1)} m/dak", "${fmtMfg(req.expLife2Min, 1)} dak", req.expVc2MMin)
                    ),
                    results = listOf(
                        mfgParam("cal_n", "Kalibre Taylor Üssü (n)", fmtMfg(nCal, 4), "", nCal),
                        mfgParam("cal_c", "Kalibre Taylor Sabiti (C)", fmtMfg(cCal, 2), "m/dak (T=1 dak)", cCal),
                        mfgParam("cal_v15", "Tahmini 15 dak Ömür Hızı (V15)", fmtMfg(v15, 2), "m/dak", v15),
                        mfgParam("cal_v60", "Tahmini 60 dak Ömür Hızı (V60)", fmtMfg(v60, 2), "m/dak", v60)
                    ),
                    formulas = listOf(
                        EngineeringFormulaInfo("Taylor Üssü ve Sabiti", "n = ln(Vc1 / Vc2) / ln(T2 / T1)  |  C = Vc1 · T1ⁿ", "ISO 3685 Kalibrasyon")
                    ),
                    steps = listOf(
                        "1) n = ln(${fmtMfg(req.expVc1MMin)} / ${fmtMfg(req.expVc2MMin)}) / ln(${fmtMfg(req.expLife2Min)} / ${fmtMfg(req.expLife1Min)}) = ${fmtMfg(nCal, 4)}",
                        "2) C = ${fmtMfg(req.expVc1MMin)} × ${fmtMfg(req.expLife1Min)}^${fmtMfg(nCal, 4)} = ${fmtMfg(cCal, 2)} m/dak",
                        "3) V15 = ${fmtMfg(v15, 2)} m/dak | V60 = ${fmtMfg(v60, 2)} m/dak"
                    ),
                    standardReferences = standards,
                    assumptionsAndWarnings = listOf(
                        "İki noktalı kalibrasyon yalnızca test yapılan fn, ap, soğutma ve aşınma kriteri (örn. VB = 0.3 mm) için geçerlidir; yüksek güven için 3–4 kesme hızında tekrar testi önerilir."
                    ),
                    technicalExplanationTr = "İki gerçek tezgah aşınma deney noktasından ampirik Taylor eğrisi katsayıları (n ve C) log-lineer çözümle kalibre edildi."
                )
            }
        }
    }
}
