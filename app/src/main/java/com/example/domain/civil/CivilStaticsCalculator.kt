package com.example.domain.civil

import com.example.domain.platform.EngineeringFormulaInfo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

object CivilStaticsCalculator {

    data class SectionProperties(
        val areaMm2: Double,
        val iyMm4: Double,
        val wyMm3: Double,
        val yMaxMm: Double,
        val centroidFromBottomMm: Double
    )

    fun computeSectionProperties(
        shape: CivilSectionShape,
        dim1Mm: Double, // rect width b | circle D | hollow B | T flange bf
        dim2Mm: Double, // rect height h | unused | hollow H | T flange tf
        dim3Mm: Double = 0.0, // unused | unused | hollow t | T web bw
        dim4Mm: Double = 0.0  // unused | unused | unused | T total height h
    ): Result<SectionProperties> {
        return when (shape) {
            CivilSectionShape.RECTANGULAR -> {
                if (dim1Mm <= 0.0 || dim2Mm <= 0.0) {
                    Result.failure(IllegalArgumentException("Dikdörtgen kesit için b ve h > 0 olmalıdır."))
                } else {
                    val area = dim1Mm * dim2Mm
                    val iy = (dim1Mm * dim2Mm.pow(3)) / 12.0
                    val yMax = dim2Mm / 2.0
                    val wy = iy / yMax
                    Result.success(SectionProperties(area, iy, wy, yMax, yMax))
                }
            }
            CivilSectionShape.CIRCULAR -> {
                if (dim1Mm <= 0.0) {
                    Result.failure(IllegalArgumentException("Dairesel kesit için çap D > 0 olmalıdır."))
                } else {
                    val r = dim1Mm / 2.0
                    val area = PI * r * r
                    val iy = (PI * dim1Mm.pow(4)) / 64.0
                    val wy = (PI * dim1Mm.pow(3)) / 32.0
                    Result.success(SectionProperties(area, iy, wy, r, r))
                }
            }
            CivilSectionShape.HOLLOW_BOX -> {
                val bi = dim1Mm - 2.0 * dim3Mm
                val hi = dim2Mm - 2.0 * dim3Mm
                if (dim1Mm <= 0.0 || dim2Mm <= 0.0 || dim3Mm <= 0.0 || bi <= 0.0 || hi <= 0.0) {
                    Result.failure(IllegalArgumentException("Kutu kesit için B, H, t > 0 ve 2·t < min(B, H) olmalıdır."))
                } else {
                    val area = dim1Mm * dim2Mm - bi * hi
                    val iy = (dim1Mm * dim2Mm.pow(3) - bi * hi.pow(3)) / 12.0
                    val yMax = dim2Mm / 2.0
                    val wy = iy / yMax
                    Result.success(SectionProperties(area, iy, wy, yMax, yMax))
                }
            }
            CivilSectionShape.T_SECTION -> {
                // bf = dim1Mm, tf = dim2Mm, bw = dim3Mm, h = dim4Mm
                val hw = dim4Mm - dim2Mm
                if (dim1Mm <= 0.0 || dim2Mm <= 0.0 || dim3Mm <= 0.0 || dim4Mm <= dim2Mm) {
                    Result.failure(IllegalArgumentException("T-kesit için bf, tf, bw > 0 ve toplam yükseklik h > tf olmalıdır."))
                } else {
                    val aFlange = dim1Mm * dim2Mm
                    val yFlange = dim4Mm - dim2Mm / 2.0
                    val aWeb = dim3Mm * hw
                    val yWeb = hw / 2.0
                    val totalArea = aFlange + aWeb
                    val yc = (aFlange * yFlange + aWeb * yWeb) / totalArea
                    val iFlange = (dim1Mm * dim2Mm.pow(3)) / 12.0 + aFlange * (yFlange - yc).pow(2)
                    val iWeb = (dim3Mm * hw.pow(3)) / 12.0 + aWeb * (yc - yWeb).pow(2)
                    val iy = iFlange + iWeb
                    val yMax = max(yc, dim4Mm - yc)
                    val wy = iy / yMax
                    Result.success(SectionProperties(totalArea, iy, wy, yMax, yc))
                }
            }
        }
    }

    fun calculateBeamAndStrength(
        supportType: CivilBeamSupportType,
        loadType: CivilLoadType,
        spanMeters: Double,
        udlKnPerM: Double,
        pointLoadKn: Double,
        pointLoadDistanceMeters: Double,
        axialForceKn: Double,
        sectionShape: CivilSectionShape,
        dim1Mm: Double,
        dim2Mm: Double,
        dim3Mm: Double = 0.0,
        dim4Mm: Double = 0.0,
        elasticModulusGpa: Double = 210.0,
        allowableStressMpa: Double? = null
    ): CivilCalculationResult {
        val errors = mutableListOf<String>()
        if (!spanMeters.isFinite() || spanMeters <= 0.0) errors.add("Kiriş açıklığı L > 0 m olmalıdır.")
        if (!elasticModulusGpa.isFinite() || elasticModulusGpa <= 0.0) errors.add("Elastisite modülü E > 0 GPa olmalıdır.")
        if (!axialForceKn.isFinite()) errors.add("Normal kuvvet (N) geçerli bir sayı olmalıdır.")

        val q = if (loadType == CivilLoadType.POINT_LOAD) 0.0 else udlKnPerM
        val p = if (loadType == CivilLoadType.UNIFORM_UDL) 0.0 else pointLoadKn
        if (loadType != CivilLoadType.POINT_LOAD && (!q.isFinite() || q < 0.0)) {
            errors.add("Yayılı yük q ≥ 0 kN/m olmalıdır.")
        }
        if (loadType != CivilLoadType.UNIFORM_UDL && (!p.isFinite() || p < 0.0)) {
            errors.add("Tekil yük P ≥ 0 kN olmalıdır.")
        }
        if (q == 0.0 && p == 0.0 && abs(axialForceKn) == 0.0) {
            errors.add("En az bir yük (q, P veya N) sıfırdan farklı girilmelidir.")
        }

        val a = if (loadType == CivilLoadType.UNIFORM_UDL) spanMeters / 2.0 else pointLoadDistanceMeters
        if (loadType != CivilLoadType.UNIFORM_UDL && (!a.isFinite() || a < 0.0 || a > spanMeters)) {
            errors.add("Tekil yük mesafesi a, 0 ≤ a ≤ L ($spanMeters m) aralığında olmalıdır.")
        }
        if (allowableStressMpa != null && (!allowableStressMpa.isFinite() || allowableStressMpa <= 0.0)) {
            errors.add("Emniyet gerilmesi σ_em > 0 MPa olmalıdır.")
        }

        val sectionRes = computeSectionProperties(sectionShape, dim1Mm, dim2Mm, dim3Mm, dim4Mm)
        sectionRes.exceptionOrNull()?.let { errors.add(it.message ?: "Kesit boyutları geçersiz.") }

        if (errors.isNotEmpty()) {
            return CivilCalculationResult(
                moduleKey = "civil_beam_column_statics",
                titleTr = "Statik ve Mukavemet Hesaplamaları",
                calculationCategoryTr = "İnşaat - Statik",
                isValid = false,
                primaryLabel = "Hata",
                primaryValue = "Geçersiz Girdi",
                primaryUnit = "",
                validationErrors = errors,
                standardReferences = listOf("TS_EN_1991", "EN_1990")
            )
        }

        val sec = sectionRes.getOrThrow()
        val l = spanMeters
        val bDist = (l - a).coerceAtLeast(0.0)
        val eMpa = elasticModulusGpa * 1000.0
        val eiKnM2 = (eMpa * sec.iyMm4) / 1e9 // (N/mm² * mm⁴) = N·mm² -> /1e9 = kN·m²

        // Support reactions & end moments (sign convention: positive upward R, hogging M_end negative)
        var rA = 0.0
        var rB = 0.0
        var mAEnd = 0.0
        var mBEnd = 0.0

        when (supportType) {
            CivilBeamSupportType.SIMPLY_SUPPORTED -> {
                rA = q * l / 2.0 + (p * bDist / l)
                rB = q * l / 2.0 + (p * a / l)
            }
            CivilBeamSupportType.CANTILEVER -> {
                // Fixed at A (x = 0), free at B (x = L)
                rA = q * l + p
                rB = 0.0
                mAEnd = -(q * l * l / 2.0 + p * a)
            }
            CivilBeamSupportType.FIXED_FIXED -> {
                val rAq = q * l / 2.0
                val rBq = q * l / 2.0
                val mAq = -(q * l * l / 12.0)
                val mBq = -(q * l * l / 12.0)

                val rAp = if (l > 0) p * bDist * bDist * (3.0 * a + bDist) / (l * l * l) else 0.0
                val rBp = if (l > 0) p * a * a * (a + 3.0 * bDist) / (l * l * l) else 0.0
                val mAp = if (l > 0) -(p * a * bDist * bDist / (l * l)) else 0.0
                val mBp = if (l > 0) -(p * a * a * bDist / (l * l)) else 0.0

                rA = rAq + rAp
                rB = rBq + rBp
                mAEnd = mAq + mAp
                mBEnd = mBq + mBp
            }
        }

        // Sample 41 points for shear & moment diagrams and find exact extrema
        val samples = 40
        val diagramPoints = (0..samples).map { idx ->
            val x = l * idx.toDouble() / samples.toDouble()
            val vFromPoint = if (p > 0.0 && x >= a - 1e-9) -p else 0.0
            val mFromPoint = if (p > 0.0 && x >= a - 1e-9) -p * (x - a) else 0.0
            val v = rA - q * x + vFromPoint
            val m = mAEnd + rA * x - (q * x * x / 2.0) + mFromPoint
            CivilDiagramPoint(xMeters = x, shearKn = v, momentKnM = m)
        }

        // Exact critical x positions (ends, point-load location, zero-shear point)
        val criticalXs = mutableListOf(0.0, l, a, (a - 1e-6).coerceAtLeast(0.0), (a + 1e-6).coerceAtMost(l))
        if (q > 1e-9) {
            val xZeroLeft = rA / q
            if (xZeroLeft in 0.0..a) criticalXs.add(xZeroLeft)
            val xZeroRight = (rA - p) / q
            if (xZeroRight in a..l) criticalXs.add(xZeroRight)
        }

        var maxAbsShear = 0.0
        var maxPosMoment = 0.0
        var minNegMoment = 0.0
        criticalXs.forEach { x ->
            val vBefore = rA - q * x - if (p > 0.0 && x > a + 1e-9) p else 0.0
            val vAfter = rA - q * x - if (p > 0.0 && x >= a - 1e-9) p else 0.0
            val mAtX = mAEnd + rA * x - (q * x * x / 2.0) - if (p > 0.0 && x >= a) p * (x - a) else 0.0
            maxAbsShear = maxOf(maxAbsShear, abs(vBefore), abs(vAfter))
            if (mAtX > maxPosMoment) maxPosMoment = mAtX
            if (mAtX < minNegMoment) minNegMoment = mAtX
        }
        val maxAbsMoment = max(abs(maxPosMoment), abs(minNegMoment))

        // Deflection calculation (mm)
        val deltaUdlMm = when (supportType) {
            CivilBeamSupportType.SIMPLY_SUPPORTED -> (5.0 * q * l.pow(4)) / (384.0 * eiKnM2) * 1000.0
            CivilBeamSupportType.CANTILEVER -> (q * l.pow(4)) / (8.0 * eiKnM2) * 1000.0
            CivilBeamSupportType.FIXED_FIXED -> (q * l.pow(4)) / (384.0 * eiKnM2) * 1000.0
        }
        val deltaPointMm = if (p <= 0.0) {
            0.0
        } else {
            when (supportType) {
                CivilBeamSupportType.SIMPLY_SUPPORTED -> {
                    val longSeg = max(a, bDist)
                    val shortSeg = l - longSeg
                    val factor = (l * l - shortSeg * shortSeg)
                    if (factor <= 0.0) 0.0
                    else (p * shortSeg * factor.pow(1.5)) / (9.0 * sqrt(3.0) * eiKnM2 * l) * 1000.0
                }
                CivilBeamSupportType.CANTILEVER -> {
                    (p * a * a * (3.0 * l - a)) / (6.0 * eiKnM2) * 1000.0
                }
                CivilBeamSupportType.FIXED_FIXED -> {
                    // Max deflection for fixed-fixed beam with point load at a
                    val (aa, bb) = if (a <= bDist) a to bDist else bDist to a
                    if (3.0 * l - 2.0 * aa <= 0.0) 0.0
                    else (2.0 * p * aa * aa * bb.pow(3)) / (3.0 * eiKnM2 * (3.0 * l - 2.0 * aa).pow(2)) * 1000.0
                }
            }
        }
        val maxDeflectionMm = deltaUdlMm + deltaPointMm
        val deflectionLimitL250Mm = (l * 1000.0) / 250.0
        val deflectionLimitL300Mm = (l * 1000.0) / 300.0

        // Stresses (MPa = N/mm²)
        val axialStressMpa = abs(axialForceKn) * 1000.0 / sec.areaMm2
        val bendingStressMpa = (maxAbsMoment * 1e6) / sec.wyMm3
        val combinedNormalStressMpa = axialStressMpa + bendingStressMpa
        val totalVerticalLoadKn = q * l + p
        val totalHeightMm = when (sectionShape) {
            CivilSectionShape.RECTANGULAR, CivilSectionShape.HOLLOW_BOX -> dim2Mm
            CivilSectionShape.CIRCULAR -> dim1Mm
            CivilSectionShape.T_SECTION -> dim4Mm
        }
        val centroidFromTopMm = (totalHeightMm - sec.centroidFromBottomMm).coerceAtLeast(0.0)
        val safetyFactor = allowableStressMpa?.let { allow ->
            if (combinedNormalStressMpa > 1e-9) allow / combinedNormalStressMpa else 999.0
        }

        val stressOk = allowableStressMpa?.let { combinedNormalStressMpa <= it }
        val statusText = buildString {
            append(if (maxDeflectionMm <= deflectionLimitL250Mm) "Sehim L/250 Sınırında" else "Sehim L/250 Aşıldı")
            if (stressOk != null && safetyFactor != null) {
                append(" • ")
                append(
                    if (stressOk) "Gerilme Emniyetli (SF=${fmtCivil(safetyFactor, 2)})"
                    else "Emniyet Gerilmesi Aşıldı (SF=${fmtCivil(safetyFactor, 2)})"
                )
            }
        }

        val inputsList = buildList {
            add(civilTextParam("support", "Mesnet Tipi", supportType.labelTr))
            add(civilTextParam("load_type", "Yükleme Tipi", loadType.labelTr))
            add(civilParam("span", "Açıklık (L)", l, 2, "m"))
            if (q > 0.0) add(civilParam("udl", "Yayılı Yük (q)", q, 2, "kN/m"))
            if (p > 0.0) {
                add(civilParam("point_load", "Tekil Yük (P)", p, 2, "kN"))
                add(civilParam("point_dist", "Tekil Yük Konumu (a)", a, 2, "m"))
            }
            if (abs(axialForceKn) > 0.0) add(civilParam("axial_n", "Normal Kuvvet (N)", axialForceKn, 2, "kN"))
            add(civilTextParam("section_shape", "Kesit Şekli", sectionShape.labelTr))
            add(civilParam("e_mod", "Elastisite Modülü (E)", elasticModulusGpa, 1, "GPa"))
        }

        val resultsList = buildList {
            add(civilParam("total_v", "Toplam Düşey Yük (q·L + P)", totalVerticalLoadKn, 2, "kN"))
            add(civilParam("ra", "Sol Mesnet Tepkisi (R_A)", rA, 2, "kN"))
            if (supportType != CivilBeamSupportType.CANTILEVER) {
                add(civilParam("rb", "Sağ Mesnet Tepkisi (R_B)", rB, 2, "kN"))
            }
            if (abs(mAEnd) > 1e-6) {
                add(civilParam("ma", "Sol Ankastre Momenti (M_A)", mAEnd, 2, "kN·m"))
            }
            if (abs(mBEnd) > 1e-6) {
                add(civilParam("mb", "Sağ Ankastre Momenti (M_B)", mBEnd, 2, "kN·m"))
            }
            add(civilParam("vmax", "Maks. Kesme Kuvveti (|V_max|)", maxAbsShear, 2, "kN"))
            add(civilParam("mmax", "Maks. Eğilme Momenti (|M_max|)", maxAbsMoment, 2, "kN·m"))
            add(civilParam("mpos", "Maks. Pozitif Açıklık Momenti", maxPosMoment, 2, "kN·m"))
            add(civilParam("delta", "Maks. Sehim (δ_max)", maxDeflectionMm, 3, "mm"))
            add(civilParam("delta_l250", "Sınır Sehim (L / 250)", deflectionLimitL250Mm, 2, "mm"))
            add(civilParam("delta_l300", "Sınır Sehim (L / 300)", deflectionLimitL300Mm, 2, "mm"))
            add(civilParam("area", "Kesit Alanı (A)", sec.areaMm2 / 100.0, 2, "cm²"))
            add(civilParam("yc", "Ağırlık Merkezi (Alttan y_c)", sec.centroidFromBottomMm, 1, "mm (Üstten: ${fmtCivil(centroidFromTopMm, 1)} mm)"))
            add(civilParam("ymax", "En Uzak Lif Mesafesi (y_max)", sec.yMaxMm, 1, "mm"))
            add(civilParam("iy", "Atalet Momenti (I_y)", sec.iyMm4 / 10_000.0, 2, "cm⁴"))
            add(civilParam("wy", "Elastik Kesit Modülü (W_y)", sec.wyMm3 / 1000.0, 2, "cm³"))
            add(civilParam("sigma_n", "Normal Gerilme (σ_N = N/A)", axialStressMpa, 2, "MPa"))
            add(civilParam("sigma_b", "Eğilme Gerilmesi (σ_b = M/W)", bendingStressMpa, 2, "MPa"))
            add(civilParam("sigma_tot", "Toplam Normal Gerilme (σ_max)", combinedNormalStressMpa, 2, "MPa"))
            if (allowableStressMpa != null && safetyFactor != null) {
                add(civilParam("sigma_allow", "Emniyet Gerilmesi (σ_em)", allowableStressMpa, 2, "MPa"))
                add(
                    civilParam(
                        "safety_factor",
                        "Emniyet Katsayısı (SF = σ_em / σ_max)",
                        safetyFactor,
                        2,
                        if (safetyFactor >= 1.0) "(Güvenli ≥ 1.0)" else "(Yetersiz < 1.0)"
                    )
                )
            }
        }

        val formulas = buildList {
            when (supportType) {
                CivilBeamSupportType.SIMPLY_SUPPORTED -> add(
                    EngineeringFormulaInfo(
                        nameTr = "Basit Mesnetli Kiriş",
                        equation = "M_max(q) = q·L²/8,  M_max(P) = P·a·b/L,  δ_q = 5qL⁴/(384EI)",
                        standardReferenceId = "TS_EN_1991"
                    )
                )
                CivilBeamSupportType.CANTILEVER -> add(
                    EngineeringFormulaInfo(
                        nameTr = "Ankastre Konsol Kiriş",
                        equation = "M_A = -(q·L²/2 + P·a),  R_A = q·L + P,  δ_ucu = qL⁴/(8EI) + P·a²(3L-a)/(6EI)",
                        standardReferenceId = "EN_1990"
                    )
                )
                CivilBeamSupportType.FIXED_FIXED -> add(
                    EngineeringFormulaInfo(
                        nameTr = "İki Ucu Ankastre Kiriş",
                        equation = "M_A(q) = M_B(q) = -qL²/12,  M_açıklık(q) = +qL²/24,  δ_q = qL⁴/(384EI)",
                        standardReferenceId = "EN_1990"
                    )
                )
            }
            add(
                EngineeringFormulaInfo(
                    nameTr = "Ağırlık Merkezi, Kesit & Emniyet Katsayısı",
                    equation = "y_c = Σ(A_i·y_i)/ΣA_i,  W_y = I_y / y_max,  σ = N/A + M/W_y,  SF = σ_em / σ_max",
                    standardReferenceId = "EN_1993"
                )
            )
        }

        val steps = buildList {
            add("1) Kesit özellikleri: A = ${fmtCivil(sec.areaMm2 / 100.0)} cm², y_c = ${fmtCivil(sec.centroidFromBottomMm, 1)} mm (alttan), I_y = ${fmtCivil(sec.iyMm4 / 10_000.0)} cm⁴, W_y = ${fmtCivil(sec.wyMm3 / 1000.0)} cm³.")
            add("2) Düşey denge & mesnet tepkileri: ΣF_y = ${fmtCivil(totalVerticalLoadKn)} kN, R_A = ${fmtCivil(rA)} kN" + if (supportType != CivilBeamSupportType.CANTILEVER) ", R_B = ${fmtCivil(rB)} kN." else ", M_A = ${fmtCivil(mAEnd)} kN·m.")
            add("3) Maksimum kesit tesirleri: |V_max| = ${fmtCivil(maxAbsShear)} kN, |M_max| = ${fmtCivil(maxAbsMoment)} kN·m.")
            add("4) Eğilme rijitliği EI = ${fmtCivil(eiKnM2)} kN·m² → δ_max = ${fmtCivil(maxDeflectionMm, 3)} mm (L/250 = ${fmtCivil(deflectionLimitL250Mm)} mm).")
            add("5) Gerilmeler: σ_N = ${fmtCivil(axialStressMpa)} MPa, σ_b = ${fmtCivil(bendingStressMpa)} MPa, σ_toplam = ${fmtCivil(combinedNormalStressMpa)} MPa.")
            if (safetyFactor != null) {
                add("6) Emniyet kontrolü: SF = ${fmtCivil(allowableStressMpa ?: 0.0)} / ${fmtCivil(combinedNormalStressMpa)} = ${fmtCivil(safetyFactor, 2)}.")
            }
        }

        val warnings = mutableListOf(
            "Hesaplar lineer elastik kiriş teorisi (Euler-Bernoulli) ve kayma şekil değiştirmesi ihmal edilerek yapılmıştır.",
            "Birleşik yüklemede (q + P) maksimum sehim, tekil bileşen sehimlerinin süperpozisyonu ile güvenli tarafta hesaplanmıştır.",
            CIVIL_CODE_VERIFICATION_NOTICE
        )
        if (maxDeflectionMm > deflectionLimitL250Mm) {
            warnings.add("Dikkat: Hesaplanan sehim (${fmtCivil(maxDeflectionMm)} mm) L/250 sınırını (${fmtCivil(deflectionLimitL250Mm)} mm) aşmaktadır.")
        }
        if (stressOk == false) {
            warnings.add("Kritik Uyarı: Toplam gerilme (${fmtCivil(combinedNormalStressMpa)} MPa) girilen emniyet gerilmesini (${fmtCivil(allowableStressMpa ?: 0.0)} MPa) aşmaktadır!")
        }

        return CivilCalculationResult(
            moduleKey = "civil_beam_column_statics",
            titleTr = "Statik ve Mukavemet Hesaplamaları",
            calculationCategoryTr = "İnşaat - Statik",
            isValid = true,
            primaryLabel = "Maks. Eğilme Momenti (|M_max|)",
            primaryValue = fmtCivil(maxAbsMoment, 2),
            primaryUnit = "kN·m",
            inputs = inputsList,
            results = resultsList,
            formulas = formulas,
            steps = steps,
            technicalExplanationTr = "${supportType.labelTr} için mesnet tepkileri, kesme kuvveti V(x), eğilme momenti M(x), sehim ve kesit gerilmeleri hesaplandı.",
            assumptionsAndWarnings = warnings,
            standardReferences = listOf("EN_1990", "TS_EN_1991", "EN_1993"),
            statusBadgeTr = statusText,
            diagramPoints = diagramPoints,
            spanMeters = l
        )
    }
}
