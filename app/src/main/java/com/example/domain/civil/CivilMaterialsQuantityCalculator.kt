package com.example.domain.civil

import com.example.domain.platform.EngineeringFormulaInfo
import kotlin.math.max

object CivilMaterialsQuantityCalculator {

    fun calculateProjectQuantityAndCost(
        concreteNetM3: Double,
        formworkNetM2: Double,
        rebarNetKg: Double,
        wallGrossM2: Double,
        openingsM2: Double,
        plasterCoatsAreaM2: Double,
        paintAreaM2: Double,
        screedFloorAreaM2: Double,
        screedThicknessCm: Double,
        wastePercent: Double,
        concreteUnitPrice: Double,
        formworkUnitPrice: Double,
        rebarUnitPricePerKg: Double,
        wallUnitPricePerM2: Double,
        plasterPaintUnitPricePerM2: Double,
        screedUnitPricePerM3: Double,
        ceramicCladdingAreaM2: Double = 0.0,
        ceramicUnitPricePerM2: Double = 0.0
    ): CivilCalculationResult {
        val errors = mutableListOf<String>()
        listOf(
            "Beton hacmi" to concreteNetM3,
            "Kalıp alanı" to formworkNetM2,
            "Donatı ağırlığı" to rebarNetKg,
            "Brüt duvar alanı" to wallGrossM2,
            "Boşluk alanı" to openingsM2,
            "Sıva alanı" to plasterCoatsAreaM2,
            "Boya alanı" to paintAreaM2,
            "Şap/döşeme alanı" to screedFloorAreaM2,
            "Şap kalınlığı" to screedThicknessCm,
            "Seramik/kaplama alanı" to ceramicCladdingAreaM2
        ).forEach { (label, v) ->
            if (!v.isFinite() || v < 0.0) errors.add("$label ≥ 0 olmalıdır.")
        }
        if (openingsM2 > wallGrossM2) {
            errors.add("Kapı/pencere boşlukları toplamı ($openingsM2 m²) brüt duvar alanını ($wallGrossM2 m²) aşamaz.")
        }
        if (!wastePercent.isFinite() || wastePercent < 0.0 || wastePercent > 50.0) {
            errors.add("Fire oranı %0 – %50 aralığında olmalıdır.")
        }

        if (errors.isNotEmpty()) {
            return CivilCalculationResult(
                moduleKey = "civil_materials_quantity",
                titleTr = "Yapı Malzemesi ve Metraj Hesaplama",
                calculationCategoryTr = "İnşaat - Metraj ve Maliyet",
                isValid = false,
                primaryLabel = "Hata",
                primaryValue = "Geçersiz Girdi",
                primaryUnit = "",
                validationErrors = errors,
                standardReferences = listOf("TS_EN_1991", "TS_500")
            )
        }

        val wasteFactor = 1.0 + (wastePercent / 100.0)
        val wallNetM2 = max(0.0, wallGrossM2 - openingsM2)
        val screedNetM3 = screedFloorAreaM2 * (screedThicknessCm / 100.0)

        val concWithWasteM3 = concreteNetM3 * wasteFactor
        val formWithWasteM2 = formworkNetM2 * wasteFactor
        val rebarWithWasteKg = rebarNetKg * wasteFactor
        val wallWithWasteM2 = wallNetM2 * wasteFactor
        val plasterWithWasteM2 = plasterCoatsAreaM2 * wasteFactor
        val paintWithWasteM2 = paintAreaM2 * wasteFactor
        val screedWithWasteM3 = screedNetM3 * wasteFactor
        val ceramicWithWasteM2 = ceramicCladdingAreaM2 * wasteFactor

        // Reference material consumptions (informational)
        val estPaintLiters = paintWithWasteM2 * 0.18
        val estAdhesiveKg = ceramicWithWasteM2 * 4.5

        val costConcrete = concWithWasteM3 * concreteUnitPrice.coerceAtLeast(0.0)
        val costFormwork = formWithWasteM2 * formworkUnitPrice.coerceAtLeast(0.0)
        val costRebar = rebarWithWasteKg * rebarUnitPricePerKg.coerceAtLeast(0.0)
        val costWall = wallWithWasteM2 * wallUnitPricePerM2.coerceAtLeast(0.0)
        val costPlasterPaint = (plasterWithWasteM2 + paintWithWasteM2) * plasterPaintUnitPricePerM2.coerceAtLeast(0.0)
        val costScreed = screedWithWasteM3 * screedUnitPricePerM3.coerceAtLeast(0.0)
        val costCeramic = ceramicWithWasteM2 * ceramicUnitPricePerM2.coerceAtLeast(0.0)

        val roughStructureCost = costConcrete + costFormwork + costRebar
        val finishingCost = costWall + costPlasterPaint + costScreed + costCeramic
        val totalCost = roughStructureCost + finishingCost

        return CivilCalculationResult(
            moduleKey = "civil_materials_quantity",
            titleTr = "Yapı Malzemesi ve Metraj Hesaplama",
            calculationCategoryTr = "İnşaat - Metraj ve Maliyet",
            isValid = true,
            primaryLabel = "Fireli Toplam Keşif Maliyeti",
            primaryValue = fmtCivil(totalCost, 2),
            primaryUnit = "TL",
            inputs = listOf(
                civilParam("conc_net", "Net Beton Hacmi", concreteNetM3, 2, "m³"),
                civilParam("form_net", "Net Kalıp Alanı", formworkNetM2, 2, "m²"),
                civilParam("rebar_net", "Net Donatı Ağırlığı", rebarNetKg, 1, "kg"),
                civilParam("wall_net", "Net Duvar Alanı (Brüt - Boşluk)", wallNetM2, 2, "m²"),
                civilParam("plaster_net", "Sıva / Boya Alanı", plasterCoatsAreaM2, 2, "m² (Boya: ${fmtCivil(paintAreaM2, 1)} m²)"),
                civilParam("screed_area", "Şap Alanı × Kalınlık", screedFloorAreaM2, 2, "m² × ${fmtCivil(screedThicknessCm, 1)} cm"),
                civilParam("ceramic_net", "Net Seramik / Kaplama Alanı", ceramicCladdingAreaM2, 2, "m²"),
                civilParam("waste", "Fire Oranı", wastePercent, 1, "%")
            ),
            results = buildList {
                add(civilParam("conc_w", "Fireli Beton Metrajı", concWithWasteM3, 2, "m³ (${fmtCivil(costConcrete, 0)} TL)"))
                add(civilParam("form_w", "Fireli Kalıp Alanı", formWithWasteM2, 2, "m² (${fmtCivil(costFormwork, 0)} TL)"))
                add(civilParam("rebar_w", "Fireli Donatı Ağırlığı", rebarWithWasteKg, 1, "kg (${fmtCivil(rebarWithWasteKg / 1000.0, 3)} ton • ${fmtCivil(costRebar, 0)} TL)"))
                add(civilParam("wall_w", "Fireli Duvar Metrajı", wallWithWasteM2, 2, "m² (${fmtCivil(costWall, 0)} TL)"))
                add(civilParam("plaster_w", "Fireli Sıva Metrajı", plasterWithWasteM2, 2, "m²"))
                add(civilParam("paint_w", "Fireli Boya Metrajı", paintWithWasteM2, 2, "m² (~${fmtCivil(estPaintLiters, 1)} L 2 kat)"))
                add(civilParam("plaster_paint_cost", "Sıva + Boya Tutarı", costPlasterPaint, 2, "TL"))
                add(civilParam("screed_w", "Fireli Şap Hacmi", screedWithWasteM3, 2, "m³ (${fmtCivil(costScreed, 0)} TL)"))
                add(civilParam("ceramic_w", "Fireli Seramik / Kaplama", ceramicWithWasteM2, 2, "m² (~${fmtCivil(estAdhesiveKg, 0)} kg yapıştırıcı • ${fmtCivil(costCeramic, 0)} TL)"))
                add(civilParam("rough_cost", "Kaba Yapı Keşif Tutarı", roughStructureCost, 2, "TL"))
                add(civilParam("finish_cost", "İnce Yapı & Kaplama Tutarı", finishingCost, 2, "TL"))
                add(civilParam("total_cost", "Toplam Malzeme Maliyeti (Keşif Özeti)", totalCost, 2, "TL"))
            },
            formulas = listOf(
                EngineeringFormulaInfo("Fireli Metraj & Maliyet", "Q_brüt = Q_net · (1 + Fire%/100),  Tutar = Σ(Q_brüt,i · Birim_Fiyat_i)", standardReferenceId = "TS_EN_1991"),
                EngineeringFormulaInfo("Net Duvar & Şap Hacmi", "A_duvar = A_brüt - A_boşluk,  V_şap = A_döşeme · (t_şap / 100)", standardReferenceId = "TS_500")
            ),
            steps = listOf(
                "1) Fire çarpanı = 1 + ${fmtCivil(wastePercent, 1)}/100 = ${fmtCivil(wasteFactor, 3)}.",
                "2) Kaba yapı: Beton ${fmtCivil(concWithWasteM3, 2)} m³, Kalıp ${fmtCivil(formWithWasteM2, 2)} m², Donatı ${fmtCivil(rebarWithWasteKg, 1)} kg → ${fmtCivil(roughStructureCost, 2)} TL.",
                "3) İnce işler: Duvar ${fmtCivil(wallWithWasteM2, 2)} m², Sıva ${fmtCivil(plasterWithWasteM2, 2)} m², Boya ${fmtCivil(paintWithWasteM2, 2)} m², Şap ${fmtCivil(screedWithWasteM3, 2)} m³, Seramik/Kaplama ${fmtCivil(ceramicWithWasteM2, 2)} m² → ${fmtCivil(finishingCost, 2)} TL.",
                "4) Toplam keşif özeti = ${fmtCivil(totalCost, 2)} TL."
            ),
            technicalExplanationTr = "Yapısal ve mimari kalemlerin net metrajları fire oranıyla çarpılarak seramik/kaplama dahil miktar ve toplam keşif maliyet dökümü oluşturuldu.",
            assumptionsAndWarnings = listOf(
                "Birim fiyatlar kullanıcının girdiği güncel piyasa/poz birim fiyatlarına dayanır; uygulama öncesinde Çevre, Şehircilik ve İklim Değişikliği Bakanlığı birim fiyatları veya tedarikçi teklifleri ile teyit edilmelidir.",
                "Boya (0.18 L/m²) ve seramik yapıştırıcı harcı (4.5 kg/m²) sarfiyat değerleri bilgilendirme amaçlı yaklaşık referanstır; ürün teknik föyüne göre doğrulanmalıdır."
            ),
            standardReferences = listOf("TS_500", "TS_EN_1991"),
            statusBadgeTr = "Metraj & Keşif Özeti Hazır"
        )
    }
}
