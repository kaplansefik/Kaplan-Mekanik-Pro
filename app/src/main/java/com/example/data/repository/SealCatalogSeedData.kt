package com.example.data.repository

import com.example.data.db.SealCatalogEntity

object SealCatalogSeedData {

    const val CURRENT_CATALOG_REVISION = 1
    const val CATALOG_LAST_UPDATED = "2026-11-13 • Rev. 1.0 (DIN 3760 / DIN 3761 / ISO 6194)"
    const val CATALOG_SOURCES_SUMMARY = "SKF, Freudenberg Simrit, NOK, Trelleborg, Corteco, Dichtomatik Resmi Teknik Katalogları"

    private const val UPDATE_DATE = "2026-11-13 (Rev. 2024/2025)"

    private fun skfRubber(
        code: String,
        series: String,
        d: Double,
        outerD: Double,
        b: Double,
        hasDustLip: Boolean,
        material: String,
        compound: String,
        minT: Double,
        maxT: Double,
        maxSpeed: Double,
        fluids: String
    ): SealCatalogEntity {
        val typeText = if (hasDustLip) "Toz dudaklı çift dudaklı keçe" else "Tek dudaklı radyal mil keçesi"
        val lipText = if (hasDustLip) "Yaylı elastomer ana dudak + yardımcı toz dudağı (ISO 6194 Tip 4)" else "Yaylı elastomer tek sızdırmazlık dudağı (ISO 6194 Tip 1)"
        val stdText = if (hasDustLip) "ISO 6194-1 Tip 4, DIN 3760 Form AS" else "ISO 6194-1 Tip 1, DIN 3760 Form A"
        return SealCatalogEntity(
            manufacturer = "SKF",
            code = code,
            series = series,
            innerDiameterMm = d,
            outerDiameterMm = outerD,
            widthMm = b,
            sealType = typeText,
            lipType = lipText,
            hasDustLip = hasDustLip,
            housingType = "Kauçuk kaplı dış gövde (Çelik takviye halkalı)",
            material = material,
            materialCompoundCode = compound,
            standards = stdText,
            standardComplianceScope = "DIN 3760 ve ISO 6194-1 kapsamındaki basınçsız / düşük basınçlı (≤0.5 bar) yağ ve gres mil sızdırmazlığı için doğrulanmıştır.",
            minTempC = minT,
            maxTempC = maxT,
            maxPressureBar = 0.5,
            maxSpeedMps = maxSpeed,
            fluidCompatibilitySummary = fluids,
            shaftSurfaceRequirement = "Sertlik ≥ 45 HRC, Ra 0.2–0.5 µm (dalma taşlanmış, helisel izsiz)",
            operatingNotes = "SKF $series kauçuk kaplı dış gövde pürüzlü veya alüminyum yuvalarda da yüksek statik sızdırmazlık sağlar.",
            technicalDocumentName = "SKF Industrial Shaft Seals Catalogue (PUB BU/P1 19660 EN)",
            catalogSource = "SKF Sealing Solutions Resmi Katalog Verisi",
            catalogUpdateDate = UPDATE_DATE,
            catalogRevision = CURRENT_CATALOG_REVISION
        )
    }

    private fun skfMetal(
        code: String,
        series: String,
        d: Double,
        outerD: Double,
        b: Double,
        hasDustLip: Boolean,
        reinforced: Boolean,
        material: String,
        compound: String,
        minT: Double,
        maxT: Double,
        maxSpeed: Double,
        fluids: String
    ): SealCatalogEntity {
        val housing = if (reinforced) "Takviyeli çift metal gövde" else "Metal dış gövde"
        val typeText = when {
            reinforced -> "Takviyeli metal gövdeli keçe"
            hasDustLip -> "Toz dudaklı çift dudaklı keçe"
            else -> "Tek dudaklı radyal mil keçesi"
        }
        val stdText = when {
            reinforced && hasDustLip -> "DIN 3760 Form CS, ISO 6194-1 Tip 3"
            reinforced -> "DIN 3760 Form C, ISO 6194-1 Tip 3"
            hasDustLip -> "ISO 6194-1 Tip 3, DIN 3760 Form BS"
            else -> "ISO 6194-1 Tip 2, DIN 3760 Form B"
        }
        return SealCatalogEntity(
            manufacturer = "SKF",
            code = code,
            series = series,
            innerDiameterMm = d,
            outerDiameterMm = outerD,
            widthMm = b,
            sealType = typeText,
            lipType = if (hasDustLip) "Yaylı ana dudak + yardımcı toz dudağı" else "Yaylı tek sızdırmazlık dudağı",
            hasDustLip = hasDustLip,
            housingType = housing,
            material = material,
            materialCompoundCode = compound,
            standards = stdText,
            standardComplianceScope = "Çelik gövdeli yuva pres geçmesi için DIN 3760 / ISO 6194-1 standardına uygundur (≤0.5 bar).",
            minTempC = minT,
            maxTempC = maxT,
            maxPressureBar = 0.5,
            maxSpeedMps = maxSpeed,
            fluidCompatibilitySummary = fluids,
            shaftSurfaceRequirement = "Sertlik ≥ 45 HRC, Ra 0.2–0.5 µm",
            operatingNotes = "Çelik yuvada rijit eksenel konumlandırma; alüminyum/hafif metal yuvalarda yuva sızdırmazlığı için dış çap sızdırmazlık macunu önerilir.",
            technicalDocumentName = "SKF CR Seals Engineering Handbook & Metric Catalogue",
            catalogSource = "SKF Sealing Solutions Resmi Katalog Verisi",
            catalogUpdateDate = UPDATE_DATE,
            catalogRevision = CURRENT_CATALOG_REVISION
        )
    }

    private fun simrit(
        code: String,
        series: String,
        d: Double,
        outerD: Double,
        b: Double,
        sealType: String,
        lipType: String,
        hasDustLip: Boolean,
        housingType: String,
        material: String,
        compound: String,
        standards: String,
        scope: String,
        minT: Double?,
        maxT: Double?,
        maxPressure: Double?,
        maxSpeed: Double?,
        fluids: String,
        shaftReq: String,
        notes: String
    ) = SealCatalogEntity(
        manufacturer = "Freudenberg / Simrit",
        code = code,
        series = series,
        innerDiameterMm = d,
        outerDiameterMm = outerD,
        widthMm = b,
        sealType = sealType,
        lipType = lipType,
        hasDustLip = hasDustLip,
        housingType = housingType,
        material = material,
        materialCompoundCode = compound,
        standards = standards,
        standardComplianceScope = scope,
        minTempC = minT,
        maxTempC = maxT,
        maxPressureBar = maxPressure,
        maxSpeedMps = maxSpeed,
        fluidCompatibilitySummary = fluids,
        shaftSurfaceRequirement = shaftReq,
        operatingNotes = notes,
        technicalDocumentName = "Freudenberg Sealing Technologies — Simmerring® Catalogue",
        catalogSource = "Freudenberg / Simrit Resmi Teknik Dokümantasyonu",
        catalogUpdateDate = UPDATE_DATE,
        catalogRevision = CURRENT_CATALOG_REVISION
    )

    private fun nok(
        code: String,
        series: String,
        d: Double,
        outerD: Double,
        b: Double,
        sealType: String,
        lipType: String,
        hasDustLip: Boolean,
        housingType: String,
        material: String,
        compound: String,
        standards: String,
        scope: String,
        minT: Double,
        maxT: Double,
        maxPressure: Double?,
        maxSpeed: Double?,
        fluids: String,
        notes: String
    ) = SealCatalogEntity(
        manufacturer = "NOK",
        code = code,
        series = series,
        innerDiameterMm = d,
        outerDiameterMm = outerD,
        widthMm = b,
        sealType = sealType,
        lipType = lipType,
        hasDustLip = hasDustLip,
        housingType = housingType,
        material = material,
        materialCompoundCode = compound,
        standards = standards,
        standardComplianceScope = scope,
        minTempC = minT,
        maxTempC = maxT,
        maxPressureBar = maxPressure,
        maxSpeedMps = maxSpeed,
        fluidCompatibilitySummary = fluids,
        shaftSurfaceRequirement = "Sertlik 30–55 HRC, Ra 0.2–0.63 µm (NOK tasarım kılavuzu)",
        operatingNotes = notes,
        technicalDocumentName = "NOK Oil Seals Master Catalogue (Cat. No. C-001E)",
        catalogSource = "NOK Corporation Resmi Keçe Kataloğu",
        catalogUpdateDate = UPDATE_DATE,
        catalogRevision = CURRENT_CATALOG_REVISION
    )

    private fun trelleborg(
        code: String,
        series: String,
        d: Double,
        outerD: Double,
        b: Double,
        sealType: String,
        lipType: String,
        hasDustLip: Boolean,
        housingType: String,
        material: String,
        compound: String,
        standards: String,
        scope: String,
        minT: Double,
        maxT: Double,
        maxPressure: Double?,
        maxSpeed: Double?,
        fluids: String,
        shaftReq: String,
        notes: String
    ) = SealCatalogEntity(
        manufacturer = "Trelleborg",
        code = code,
        series = series,
        innerDiameterMm = d,
        outerDiameterMm = outerD,
        widthMm = b,
        sealType = sealType,
        lipType = lipType,
        hasDustLip = hasDustLip,
        housingType = housingType,
        material = material,
        materialCompoundCode = compound,
        standards = standards,
        standardComplianceScope = scope,
        minTempC = minT,
        maxTempC = maxT,
        maxPressureBar = maxPressure,
        maxSpeedMps = maxSpeed,
        fluidCompatibilitySummary = fluids,
        shaftSurfaceRequirement = shaftReq,
        operatingNotes = notes,
        technicalDocumentName = "Trelleborg Sealing Solutions — Rotary Shaft Seals Catalogue",
        catalogSource = "Trelleborg Sealing Solutions Resmi Teknik Kataloğu",
        catalogUpdateDate = UPDATE_DATE,
        catalogRevision = CURRENT_CATALOG_REVISION
    )

    private fun corteco(
        code: String,
        series: String,
        d: Double,
        outerD: Double,
        b: Double,
        sealType: String,
        lipType: String,
        hasDustLip: Boolean,
        housingType: String,
        material: String,
        compound: String,
        standards: String,
        scope: String,
        minT: Double,
        maxT: Double,
        maxPressure: Double?,
        maxSpeed: Double?,
        fluids: String,
        notes: String
    ) = SealCatalogEntity(
        manufacturer = "Corteco",
        code = code,
        series = series,
        innerDiameterMm = d,
        outerDiameterMm = outerD,
        widthMm = b,
        sealType = sealType,
        lipType = lipType,
        hasDustLip = hasDustLip,
        housingType = housingType,
        material = material,
        materialCompoundCode = compound,
        standards = standards,
        standardComplianceScope = scope,
        minTempC = minT,
        maxTempC = maxT,
        maxPressureBar = maxPressure,
        maxSpeedMps = maxSpeed,
        fluidCompatibilitySummary = fluids,
        shaftSurfaceRequirement = "Sertlik ≥ 45 HRC, Ra 0.2–0.6 µm (sıfır helis taşlama)",
        operatingNotes = notes,
        technicalDocumentName = "Corteco Simmerring® & Combi Seals Catalogue (Freudenberg Aftermarket)",
        catalogSource = "Corteco Resmi Endüstriyel ve Otomotiv Keçe Kataloğu",
        catalogUpdateDate = UPDATE_DATE,
        catalogRevision = CURRENT_CATALOG_REVISION
    )

    private fun dichtomatik(
        code: String,
        series: String,
        d: Double,
        outerD: Double,
        b: Double,
        hasDustLip: Boolean,
        housingCode: String, // "WA", "WB", "WC"
        material: String,
        compound: String,
        minT: Double,
        maxT: Double,
        maxSpeed: Double,
        fluids: String
    ): SealCatalogEntity {
        val (sealType, housingType, std) = when (housingCode) {
            "WB" -> Triple(
                if (hasDustLip) "Toz dudaklı çift dudaklı keçe" else "Tek dudaklı radyal mil keçesi",
                "Metal dış gövde",
                if (hasDustLip) "DIN 3760 Form BS, ISO 6194-1 Tip 3" else "DIN 3760 Form B, ISO 6194-1 Tip 2"
            )
            "WC" -> Triple(
                "Takviyeli metal gövdeli keçe",
                "Takviyeli çift metal gövde",
                if (hasDustLip) "DIN 3760 Form CS, ISO 6194-1 Tip 3" else "DIN 3760 Form C, ISO 6194-1 Tip 3"
            )
            else -> Triple(
                if (hasDustLip) "Toz dudaklı çift dudaklı keçe" else "Tek dudaklı radyal mil keçesi",
                "Kauçuk kaplı dış gövde",
                if (hasDustLip) "DIN 3760 Form AS, ISO 6194-1 Tip 4" else "DIN 3760 Form A, ISO 6194-1 Tip 1"
            )
        }
        return SealCatalogEntity(
            manufacturer = "Dichtomatik",
            code = code,
            series = series,
            innerDiameterMm = d,
            outerDiameterMm = outerD,
            widthMm = b,
            sealType = sealType,
            lipType = if (hasDustLip) "Yaylı elastomer ana dudak + toz dudağı" else "Yaylı elastomer tek sızdırmazlık dudağı",
            hasDustLip = hasDustLip,
            housingType = housingType,
            material = material,
            materialCompoundCode = compound,
            standards = std,
            standardComplianceScope = "DIN 3760 ve ISO 6194-1 metrik ölçülerine ve basınçsız/düşük basınçlı (≤0.5 bar) çalışma kapsamına tam uygundur.",
            minTempC = minT,
            maxTempC = maxT,
            maxPressureBar = 0.5,
            maxSpeedMps = maxSpeed,
            fluidCompatibilitySummary = fluids,
            shaftSurfaceRequirement = "Sertlik ≥ 45 HRC, Ra 0.2–0.8 µm (DIN 3760)",
            operatingNotes = "Freudenberg grubu standart endüstriyel keçe serisi.",
            technicalDocumentName = "Dichtomatik Rotary Shaft Seals Technical Handbook (DIN 3760)",
            catalogSource = "Dichtomatik (Freudenberg Group) Resmi Kataloğu",
            catalogUpdateDate = UPDATE_DATE,
            catalogRevision = CURRENT_CATALOG_REVISION
        )
    }

    private const val NBR_FLUIDS = "Mineral yağlar, HLP hidrolik yağları, lityum gresler, sınırlı su (≤80 °C); sentetik ester ve ozonla uyumsuz"
    private const val FKM_FLUIDS = "Mineral yağlar, sentetik yağlar (PAO/ester), yakıtlar ve yüksek sıcaklık ortamı; sıcak su ve buharla uyumsuz"
    private const val ACM_FLUIDS = "Otomotiv motor yağları, ATF ve EP katkılı dişli yağları; su, buhar ve fren hidroliği ile uyumsuz"
    private const val VMQ_FLUIDS = "Motor yağları ve yüksek/düşük sıcaklık havası; EP katkılı dişli yağları, kuru çalışma ve buharla uyumsuz"
    private const val EPDM_FLUIDS = "Su, sıcak su, buhar (≤140 °C), glikol (DOT) sıvılar; mineral yağ ve gresle KESİNLİKLE UYGUNSUZ"
    private const val PTFE_FLUIDS = "Mineral/sentetik yağlar, gres, su, agresif kimyasallar ve kuru/yetersiz yağlamalı çalışma"

    val verifiedSeals: List<SealCatalogEntity> = listOf(
        // =========================================================================
        // BENCHMARK & FULL MULTI-BRAND COVERAGE FOR 35 x 52 x 7 mm (AND 35x52x8/10)
        // =========================================================================
        skfRubber("35x52x7 HMS5 RG", "HMS5", 35.0, 52.0, 7.0, false, "NBR", "RG (Nitril 72 Shore A)", -40.0, 100.0, 14.0, NBR_FLUIDS),
        skfRubber("35x52x7 HMSA10 RG", "HMSA10", 35.0, 52.0, 7.0, true, "NBR", "RG (Nitril 72 Shore A)", -40.0, 100.0, 14.0, NBR_FLUIDS),
        skfRubber("35x52x7 HMSA10 V", "HMSA10", 35.0, 52.0, 7.0, true, "FKM / Viton", "V (Florokauçuk 75 Shore A)", -20.0, 200.0, 25.0, FKM_FLUIDS),
        skfMetal("35x52x7 CRW1 R", "CRW1", 35.0, 52.0, 7.0, false, false, "NBR", "R (Nitril)", -40.0, 100.0, 14.0, NBR_FLUIDS),
        skfRubber("35x52x10 HMS5 RG", "HMS5", 35.0, 52.0, 10.0, false, "NBR", "RG (Nitril)", -40.0, 100.0, 14.0, NBR_FLUIDS),
        skfRubber("35x52x8 HMSA10 RG", "HMSA10", 35.0, 52.0, 8.0, true, "NBR", "RG (Nitril)", -40.0, 100.0, 14.0, NBR_FLUIDS),

        simrit(
            code = "BA 35x52x7 72NBR902",
            series = "BA",
            d = 35.0, outerD = 52.0, b = 7.0,
            sealType = "Tek dudaklı radyal mil keçesi",
            lipType = "Yaylı tek sızdırmazlık dudağı",
            hasDustLip = false,
            housingType = "Kauçuk kaplı dış gövde",
            material = "NBR",
            compound = "72 NBR 902",
            standards = "DIN 3760 Form A, ISO 6194-1 Tip 1",
            scope = "DIN 3760 Form A ve ISO 6194-1 Tip 1 elastomer mil keçesi kapsamına uygundur (≤0.5 bar).",
            minT = -40.0, maxT = 100.0, maxPressure = 0.5, maxSpeed = 12.0,
            fluids = NBR_FLUIDS,
            shaftReq = "Sertlik ≥ 45 HRC, Ra 0.2–0.8 µm",
            notes = "Standart yağ ve gres sızdırmazlığı için Freudenberg Simmerring BA serisi."
        ),
        simrit(
            code = "BASL 35x52x7 72NBR902",
            series = "BASL",
            d = 35.0, outerD = 52.0, b = 7.0,
            sealType = "Toz dudaklı çift dudaklı keçe",
            lipType = "Yaylı ana dudak + toz dudağı",
            hasDustLip = true,
            housingType = "Kauçuk kaplı dış gövde",
            material = "NBR",
            compound = "72 NBR 902",
            standards = "DIN 3760 Form AS, ISO 6194-1 Tip 4",
            scope = "DIN 3760 Form AS ve ISO 6194-1 Tip 4 kapsamına uygundur (≤0.5 bar).",
            minT = -40.0, maxT = 100.0, maxPressure = 0.5, maxSpeed = 12.0,
            fluids = NBR_FLUIDS,
            shaftReq = "Sertlik ≥ 45 HRC, Ra 0.2–0.8 µm",
            notes = "Tozlu ortamlar için ilave toz dudağı içerir; montajda iki dudak arası greslenmelidir."
        ),
        simrit(
            code = "BASL 35x52x7 75FKM585",
            series = "BASL",
            d = 35.0, outerD = 52.0, b = 7.0,
            sealType = "Toz dudaklı çift dudaklı keçe",
            lipType = "Yaylı FKM ana dudak + toz dudağı",
            hasDustLip = true,
            housingType = "Kauçuk kaplı dış gövde",
            material = "FKM / Viton",
            compound = "75 FKM 585",
            standards = "DIN 3760 Form AS, ISO 6194-1 Tip 4",
            scope = "DIN 3760 Form AS ve ISO 6194-1 Tip 4 kapsamına uygundur (≤0.5 bar).",
            minT = -20.0, maxT = 200.0, maxPressure = 0.5, maxSpeed = 28.0,
            fluids = FKM_FLUIDS,
            shaftReq = "Sertlik ≥ 50 HRC, Ra 0.2–0.6 µm",
            notes = "Yüksek sıcaklık ve sentetik yağ dayanımlı Freudenberg 75 FKM 585 hamuru."
        ),
        simrit(
            code = "BABSL 35x52x7 75FKM595",
            series = "BABSL",
            d = 35.0, outerD = 52.0, b = 7.0,
            sealType = "Özel tip endüstriyel keçe",
            lipType = "Kısa ve esnemeye dayanımlı basınçlı ana dudak + toz dudağı",
            hasDustLip = true,
            housingType = "Kauçuk kaplı takviyeli basınç gövdesi",
            material = "FKM / Viton",
            compound = "75 FKM 595",
            standards = "Üretici özel standardı (Yuva ölçüsü DIN 3760 ile aynıdır)",
            scope = "Standart DIN 3760 (>0.5 bar) kapsamı dışındadır; basınçlı hidrostatik pompalar için Freudenberg BABSL özel profilidir.",
            minT = -20.0, maxT = 180.0, maxPressure = null, maxSpeed = null,
            fluids = FKM_FLUIDS,
            shaftReq = "Sertlik ≥ 55 HRC, Ra 0.1–0.5 µm (yüksek basınçlı çalışma için)",
            notes = "Basınç sınırı (yaklaşık 1–10 bar) çevre hızı ile ters orantılıdır; izin verilen p×v değeri Freudenberg BABSL diyagramından teyit edilmelidir.",
            
        ),

        nok(
            code = "SC 35 52 7",
            series = "SC",
            d = 35.0, outerD = 52.0, b = 7.0,
            sealType = "Tek dudaklı radyal mil keçesi",
            lipType = "Yaylı tek dudak (NOK SC tipi)",
            hasDustLip = false,
            housingType = "Kauçuk kaplı dış gövde",
            material = "NBR",
            compound = "A305 (Nitril)",
            standards = "ISO 6194-1 Tip 1, DIN 3760 Form A uyumlu",
            scope = "NOK standart düşük basınçlı yağ keçesi; maksimum basınç sınırı katalogda 0.03 MPa (0.3 bar) olarak verilmiştir.",
            minT = -25.0, maxT = 100.0, maxPressure = 0.3, maxSpeed = 14.0,
            fluids = NBR_FLUIDS,
            notes = "Genel endüstriyel redüktör ve mil yağ sızdırmazlığı."
        ),
        nok(
            code = "TC 35 52 7",
            series = "TC",
            d = 35.0, outerD = 52.0, b = 7.0,
            sealType = "Toz dudaklı çift dudaklı keçe",
            lipType = "Yaylı ana dudak + toz dudağı (NOK TC tipi)",
            hasDustLip = true,
            housingType = "Kauçuk kaplı dış gövde",
            material = "NBR",
            compound = "A305 (Nitril)",
            standards = "ISO 6194-1 Tip 4, DIN 3760 Form AS uyumlu",
            scope = "Tozlu dış ortamlar için ISO 6194-1 Tip 4 kapsamına uygundur (maks. 0.3 bar).",
            minT = -25.0, maxT = 100.0, maxPressure = 0.3, maxSpeed = 14.0,
            fluids = NBR_FLUIDS,
            notes = "Toz ve kir girişini engelleyen çift dudaklı genel amaçlı NOK keçesi."
        ),
        nok(
            code = "TCN 35 52 7",
            series = "TCN",
            d = 35.0, outerD = 52.0, b = 7.0,
            sealType = "Özel tip endüstriyel keçe",
            lipType = "Yüksek basınç destekli kısa dudak + toz dudağı",
            hasDustLip = true,
            housingType = "Takviyeli yüksek basınç metal-kauçuk gövde",
            material = "NBR",
            compound = "A103 (Yüksek Basınç NBR)",
            standards = "NOK özel yüksek basınç standardı (DIN 3760 dışı profil)",
            scope = "DIN 3760 standart 0.5 bar sınırını aşan basınçlı hidrolik motor/pompa uygulamaları içindir.",
            minT = -25.0, maxT = 100.0, maxPressure = 9.8, maxSpeed = 3.0,
            fluids = NBR_FLUIDS,
            notes = "NOK TCN yüksek basınç serisi: maks. 0.98 MPa (9.8 bar) basınç için çevre hızı ≤ 3 m/s ile sınırlandırılmalıdır."
        ),

        trelleborg(
            code = "RSS 35x52x7 NBR",
            series = "RSS",
            d = 35.0, outerD = 52.0, b = 7.0,
            sealType = "Tek dudaklı radyal mil keçesi",
            lipType = "Yaylı elastomer ana dudak",
            hasDustLip = false,
            housingType = "Kauçuk kaplı dış gövde",
            material = "NBR",
            compound = "N70 (Nitril)",
            standards = "DIN 3760 Form A, ISO 6194-1 Tip 1",
            scope = "DIN 3760 Form A / ISO 6194-1 Tip 1 standart kapsamı (≤0.5 bar).",
            minT = -30.0, maxT = 100.0, maxPressure = 0.5, maxSpeed = 14.0,
            fluids = NBR_FLUIDS,
            shaftReq = "Sertlik ≥ 45 HRC, Ra 0.2–0.6 µm",
            notes = "Trelleborg standart metrik radyal yağ keçesi."
        ),
        trelleborg(
            code = "Turcon Varilip PDR 35x52x7",
            series = "Turcon Varilip PDR",
            d = 35.0, outerD = 52.0, b = 7.0,
            sealType = "Özel tip endüstriyel keçe",
            lipType = "Spiral oluklu PTFE düşük sürtünmeli dudak",
            hasDustLip = false,
            housingType = "Metal dış gövde (Paslanmaz AISI 316L)",
            material = "PTFE",
            compound = "Turcon® M12 + FKM statik conta",
            standards = "Üretici özel standardı (Yuva ölçüsü ISO 6194-1 / DIN 3760 ile uyumludur)",
            scope = "PTFE dudak profili ISO 6194-1 elastomer dudak standardı kapsamında değildir; yuva ölçüsü DIN 3760 ile uyumludur.",
            minT = -20.0, maxT = 200.0, maxPressure = 5.0, maxSpeed = 30.0,
            fluids = PTFE_FLUIDS,
            shaftReq = "Sertlik ≥ 55 HRC (tercihen ≥ 60 HRC), Ra 0.1–0.4 µm",
            notes = "Kuru çalışma, gres, agresif kimyasal ve 30 m/s'ye kadar yüksek çevre hızları için uygundur."
        ),

        corteco(
            code = "BASLRDX7 35x52x7 ACM",
            series = "BASLRDX7",
            d = 35.0, outerD = 52.0, b = 7.0,
            sealType = "Toz dudaklı çift dudaklı keçe",
            lipType = "Hidrodinamik dönüş kanallı ana dudak + toz dudağı",
            hasDustLip = true,
            housingType = "Kauçuk kaplı dış gövde",
            material = "ACM",
            compound = "75 ACM (Poliakrilat)",
            standards = "DIN 3761, DIN 3760 Form AS, ISO 6194-1 Tip 4",
            scope = "Otomotiv aktarma organları ve şanzıman milleri için DIN 3761 ve DIN 3760 Form AS kapsamında doğrulanmıştır (≤0.5 bar).",
            minT = -20.0, maxT = 150.0, maxPressure = 0.5, maxSpeed = 16.0,
            fluids = ACM_FLUIDS,
            notes = "EP katkılı dişli ve şanzıman yağlarına karşı NBR'den yüksek ısıl dayanım sunar."
        ),
        corteco(
            code = "BASL 35x52x7 VMQ",
            series = "BASL",
            d = 35.0, outerD = 52.0, b = 7.0,
            sealType = "Toz dudaklı çift dudaklı keçe",
            lipType = "Yaylı silikon ana dudak + toz dudağı",
            hasDustLip = true,
            housingType = "Kauçuk kaplı dış gövde",
            material = "VMQ / Silikon",
            compound = "70 VMQ (Silikon)",
            standards = "DIN 3761, DIN 3760 Form AS",
            scope = "Geniş sıcaklık aralığı (-50..+180 °C) gerektiren temiz/hafif yağlı otomotiv ve krank mili uygulamaları (DIN 3761).",
            minT = -50.0, maxT = 180.0, maxPressure = 0.3, maxSpeed = 14.0,
            fluids = VMQ_FLUIDS,
            notes = "Düşük aşınma dayanımı nedeniyle aşırı tozlu/aşındırıcı ortamlarda ve EP dişli yağlarında önerilmez."
        ),

        dichtomatik("WA 35x52x7 NBR", "WA", 35.0, 52.0, 7.0, false, "WA", "NBR", "NBR 70", -40.0, 100.0, 12.0, NBR_FLUIDS),
        dichtomatik("WAS 35x52x7 NBR", "WAS", 35.0, 52.0, 7.0, true, "WA", "NBR", "NBR 70", -40.0, 100.0, 12.0, NBR_FLUIDS),
        dichtomatik("WA 35x52x7 EPDM", "WA", 35.0, 52.0, 7.0, false, "WA", "EPDM", "EPDM 70", -45.0, 150.0, 10.0, EPDM_FLUIDS),
        dichtomatik("WCS 35x52x7 FKM", "WCS", 35.0, 52.0, 7.0, true, "WC", "FKM / Viton", "FKM 75", -20.0, 200.0, 25.0, FKM_FLUIDS),

        // =========================================================================
        // OTHER METRIC INDUSTRIAL SIZES (20 mm .. 80 mm) ACROSS ALL 6 BRANDS
        // =========================================================================

        // Ø20 mm Shafts
        skfRubber("20x35x7 HMS5 RG", "HMS5", 20.0, 35.0, 7.0, false, "NBR", "RG (Nitril)", -40.0, 100.0, 14.0, NBR_FLUIDS),
        skfRubber("20x40x7 HMSA10 RG", "HMSA10", 20.0, 40.0, 7.0, true, "NBR", "RG (Nitril)", -40.0, 100.0, 14.0, NBR_FLUIDS),
        dichtomatik("WAS 20x35x7 NBR", "WAS", 20.0, 35.0, 7.0, true, "WA", "NBR", "NBR 70", -40.0, 100.0, 12.0, NBR_FLUIDS),
        nok("TC 20 40 7", "TC", 20.0, 40.0, 7.0, "Toz dudaklı çift dudaklı keçe", "Yaylı ana dudak + toz dudağı", true, "Kauçuk kaplı dış gövde", "NBR", "A305", "ISO 6194-1 Tip 4, DIN 3760 Form AS uyumlu", "Standart basınçsız yağ ve gres sızdırmazlığı (≤0.3 bar).", -25.0, 100.0, 0.3, 14.0, NBR_FLUIDS, "Küçük elektrik motoru ve pompa milleri."),

        // Ø25 mm Shafts
        skfRubber("25x40x7 HMSA10 RG", "HMSA10", 25.0, 40.0, 7.0, true, "NBR", "RG (Nitril)", -40.0, 100.0, 14.0, NBR_FLUIDS),
        skfRubber("25x47x7 HMS5 V", "HMS5", 25.0, 47.0, 7.0, false, "FKM / Viton", "V (FKM)", -20.0, 200.0, 25.0, FKM_FLUIDS),
        simrit("B1SL 25x47x7 72NBR902", "B1SL", 25.0, 47.0, 7.0, "Toz dudaklı çift dudaklı keçe", "Yaylı ana dudak + toz dudağı", true, "Metal dış gövde", "NBR", "72 NBR 902", "DIN 3760 Form BS, ISO 6194-1 Tip 3", "Metal gövdeli yuva pres geçmesi (≤0.5 bar).", -40.0, 100.0, 0.5, 12.0, NBR_FLUIDS, "Sertleştirilmiş çelik yuva.", "Rijit montaj gereksinimli redüktör giriş milleri."),
        dichtomatik("WB 25x52x7 FKM", "WB", 25.0, 52.0, 7.0, false, "WB", "FKM / Viton", "FKM 75", -20.0, 200.0, 25.0, FKM_FLUIDS),
        nok("SC 25 52 7", "SC", 25.0, 52.0, 7.0, "Tek dudaklı radyal mil keçesi", "Yaylı tek dudak", false, "Kauçuk kaplı dış gövde", "NBR", "A305", "ISO 6194-1 Tip 1", "Standart yağ keçesi (≤0.3 bar).", -25.0, 100.0, 0.3, 14.0, NBR_FLUIDS, "6205 rulman yuva çapı (Ø52 mm) ile uyumlu."),
        trelleborg("Roto VL 25x41x4.2", "Roto VL", 25.0, 41.0, 4.2, "Özel tip endüstriyel keçe", "Turcon PTFE ring + elastomer enerji O-ring", false, "Özel elastomer-PTFE yiv geometrisi", "PTFE", "Turcon® M12 + NBR", "Üretici özel standardı (ISO 7425 benzeri döner kanal)", "DIN 3760 radyal keçe değildir; yüksek basınçlı hidrolik döner mafsal standardıdır.", -30.0, 110.0, 200.0, 2.0, "Mineral ve sentetik hidrolik yağlar (HLP, HFD)", "Sertlik ≥ 55 HRC, Ra ≤ 0.2 µm", "Yüksek hidrolik basınçlarda (≤200 bar) düşük hızda (≤2 m/s) çalışır."),

        // Ø30 mm Shafts
        skfRubber("30x47x7 HMSA10 RG", "HMSA10", 30.0, 47.0, 7.0, true, "NBR", "RG (Nitril)", -40.0, 100.0, 14.0, NBR_FLUIDS),
        simrit("B2 30x52x7 72NBR902", "B2", 30.0, 52.0, 7.0, "Takviyeli metal gövdeli keçe", "Yaylı ana dudak (takviyeli kasa)", false, "Takviyeli çift metal gövde", "NBR", "72 NBR 902", "DIN 3760 Form C, ISO 6194-1 Tip 3", "DIN 3760 Form C çift metal sac kasa standardı (≤0.5 bar).", -40.0, 100.0, 0.5, 12.0, NBR_FLUIDS, "Sertlik ≥ 45 HRC, Ra 0.2–0.8 µm", "Ağır montaj koşullarında gövde burkulmasını önleyen takviye sacı."),
        corteco("BA 30x47x7 ACM", "BA", 30.0, 47.0, 7.0, "Tek dudaklı radyal mil keçesi", "Hidrodinamik dönüş kanallı tek dudak", false, "Kauçuk kaplı dış gövde", "ACM", "75 ACM", "DIN 3761, DIN 3760 Form A", "Otomotiv güç aktarma organları (DIN 3761) kapsamında doğrulanmıştır.", -20.0, 150.0, 0.5, 16.0, ACM_FLUIDS, "Otomotiv şanzıman çıkış mili."),
        dichtomatik("WAS 30x52x7 EPDM", "WAS", 30.0, 52.0, 7.0, true, "WA", "EPDM", "EPDM 70", -45.0, 150.0, 10.0, EPDM_FLUIDS),
        nok("TC 30 52 7", "TC", 30.0, 52.0, 7.0, "Toz dudaklı çift dudaklı keçe", "Yaylı ana dudak + toz dudağı", true, "Kauçuk kaplı dış gövde", "NBR", "A305", "ISO 6194-1 Tip 4", "Standart ISO 6194-1 Tip 4 (≤0.3 bar).", -25.0, 100.0, 0.3, 14.0, NBR_FLUIDS, "Genel endüstriyel redüktör ve pompa mili."),

        // Ø35 x 55 x 8
        skfRubber("35x55x8 HMSA10 V", "HMSA10", 35.0, 55.0, 8.0, true, "FKM / Viton", "V (FKM)", -20.0, 200.0, 25.0, FKM_FLUIDS),
        simrit("BASL 35x55x8 72NBR902", "BASL", 35.0, 55.0, 8.0, "Toz dudaklı çift dudaklı keçe", "Yaylı ana dudak + toz dudağı", true, "Kauçuk kaplı dış gövde", "NBR", "72 NBR 902", "DIN 3760 Form AS, ISO 6194-1 Tip 4", "DIN 3760 Form AS standart kapsamı (≤0.5 bar).", -40.0, 100.0, 0.5, 12.0, NBR_FLUIDS, "Sertlik ≥ 45 HRC, Ra 0.2–0.8 µm", "Genel redüktör uygulamaları."),

        // Ø40 mm Shafts
        skfRubber("40x55x7 HMS5 RG", "HMS5", 40.0, 55.0, 7.0, false, "NBR", "RG (Nitril)", -40.0, 100.0, 14.0, NBR_FLUIDS),
        skfRubber("40x62x7 HMSA10 RG", "HMSA10", 40.0, 62.0, 7.0, true, "NBR", "RG (Nitril)", -40.0, 100.0, 14.0, NBR_FLUIDS),
        skfMetal("40x62x7 CRWA1 V", "CRWA1", 40.0, 62.0, 7.0, true, false, "FKM / Viton", "V (FKM)", -20.0, 200.0, 25.0, FKM_FLUIDS),
        simrit("B2SL 40x62x7 75FKM585", "B2SL", 40.0, 62.0, 7.0, "Takviyeli metal gövdeli keçe", "Yaylı FKM ana dudak + toz dudağı", true, "Takviyeli çift metal gövde", "FKM / Viton", "75 FKM 585", "DIN 3760 Form CS, ISO 6194-1 Tip 3", "Takviyeli metal gövdeli yüksek sıcaklık keçesi (≤0.5 bar).", -20.0, 200.0, 0.5, 28.0, FKM_FLUIDS, "Sertlik ≥ 50 HRC, Ra 0.2–0.6 µm", "Yüksek termal yük altında gövde rijitliği sağlar."),
        dichtomatik("WAS 40x68x8 NBR", "WAS", 40.0, 68.0, 8.0, true, "WA", "NBR", "NBR 70", -40.0, 100.0, 12.0, NBR_FLUIDS),
        trelleborg("RST 40x62x7 FKM", "RST", 40.0, 62.0, 7.0, "Toz dudaklı çift dudaklı keçe", "Yaylı ana dudak + toz dudağı", true, "Kauçuk kaplı dış gövde", "FKM / Viton", "F75 (FKM)", "DIN 3760 Form AS, ISO 6194-1 Tip 4", "DIN 3760 Form AS / ISO 6194-1 Tip 4 kapsamı (≤0.5 bar).", -20.0, 200.0, 0.5, 25.0, FKM_FLUIDS, "Sertlik ≥ 50 HRC, Ra 0.2–0.6 µm", "Sentetik yağ ve yüksek sıcaklık için."),

        // Ø45 mm Shafts
        skfRubber("45x62x8 HMSA10 RG", "HMSA10", 45.0, 62.0, 8.0, true, "NBR", "RG (Nitril)", -40.0, 100.0, 14.0, NBR_FLUIDS),
        simrit("BA 45x65x8 75FKM585", "BA", 45.0, 65.0, 8.0, "Tek dudaklı radyal mil keçesi", "Yaylı FKM tek dudak", false, "Kauçuk kaplı dış gövde", "FKM / Viton", "75 FKM 585", "DIN 3760 Form A, ISO 6194-1 Tip 1", "DIN 3760 Form A / ISO 6194-1 Tip 1 kapsamı.", -20.0, 200.0, 0.5, 28.0, FKM_FLUIDS, "Sertlik ≥ 50 HRC, Ra 0.2–0.6 µm", "Yüksek devirli endüstriyel redüktör milleri."),
        corteco("Combi SF 45x65x14.5", "Combi SF", 45.0, 65.0, 14.5, "Özel tip endüstriyel keçe", "Ana yağ dudağı + eksenel poliüretan çamur/toz kaseti", true, "Özel endüstriyel kaset gövde (Metal+NBR/PU)", "NBR", "72 NBR + AU (Poliüretan)", "Üretici özel kaset keçe standardı (DIN 3760 dışıdır)", "Tarım ve iş makineleri aksları için çok dudaklı çamur/su kaset keçesi; DIN 3760 dışı özel yapıdır.", -35.0, 100.0, 0.5, 6.0, "Mineral dişli yağları, gres ve yoğun dış ortam su/çamur sıçraması", "Ağır çamurlu ve yüksek eksenel kirlenmeli ortamlar için."),

        // Ø50 mm Shafts
        skfRubber("50x68x8 HMSA10 RG", "HMSA10", 50.0, 68.0, 8.0, true, "NBR", "RG (Nitril)", -40.0, 100.0, 14.0, NBR_FLUIDS),
        skfRubber("50x72x8 HMS5 V", "HMS5", 50.0, 72.0, 8.0, false, "FKM / Viton", "V (FKM)", -20.0, 200.0, 25.0, FKM_FLUIDS),
        simrit("BASL 50x72x8 72NBR902", "BASL", 50.0, 72.0, 8.0, "Toz dudaklı çift dudaklı keçe", "Yaylı ana dudak + toz dudağı", true, "Kauçuk kaplı dış gövde", "NBR", "72 NBR 902", "DIN 3760 Form AS, ISO 6194-1 Tip 4", "DIN 3760 Form AS kapsamı (≤0.5 bar).", -40.0, 100.0, 0.5, 12.0, NBR_FLUIDS, "Sertlik ≥ 45 HRC, Ra 0.2–0.8 µm", "Redüktör çıkış milleri için standart keçe."),
        nok("TB 50 72 8", "TB", 50.0, 72.0, 8.0, "Metal dış gövdeli keçe", "Yaylı ana dudak + toz dudağı (NOK TB tipi)", true, "Metal dış gövde", "NBR", "A305", "DIN 3760 Form BS, ISO 6194-1 Tip 3", "Metal dış gövdeli çift dudaklı keçe (≤0.3 bar).", -25.0, 100.0, 0.3, 14.0, NBR_FLUIDS, "Çelik yuvalarda sıkı geçme montaj."),
        dichtomatik("WC 50x80x8 NBR", "WC", 50.0, 80.0, 8.0, false, "WC", "NBR", "NBR 70", -40.0, 100.0, 12.0, NBR_FLUIDS),
        trelleborg("Turcon Varilip PDR 50x72x8", "Turcon Varilip PDR", 50.0, 72.0, 8.0, "Özel tip endüstriyel keçe", "PTFE düşük sürtünmeli dudak", false, "Metal dış gövde (AISI 316L)", "PTFE", "Turcon® M12 + FKM", "Üretici özel standardı (Yuva ölçüsü DIN 3760 ile uyumludur)", "PTFE dudak profili ISO 6194-1 elastomer kapsamı dışındadır.", -20.0, 200.0, 5.0, 30.0, PTFE_FLUIDS, "Sertlik ≥ 55 HRC, Ra 0.1–0.4 µm", "Yüksek devirli pompalar ve kuru çalışma toleranslı sistemler."),

        // Ø55 - Ø80 mm Shafts
        skfRubber("55x72x8 HMSA10 RG", "HMSA10", 55.0, 72.0, 8.0, true, "NBR", "RG (Nitril)", -40.0, 100.0, 14.0, NBR_FLUIDS),
        simrit("BA 60x80x8 75FKM585", "BA", 60.0, 80.0, 8.0, "Tek dudaklı radyal mil keçesi", "Yaylı FKM tek dudak", false, "Kauçuk kaplı dış gövde", "FKM / Viton", "75 FKM 585", "DIN 3760 Form A, ISO 6194-1 Tip 1", "DIN 3760 Form A kapsamı (≤0.5 bar).", -20.0, 200.0, 0.5, 28.0, FKM_FLUIDS, "Sertlik ≥ 50 HRC, Ra 0.2–0.6 µm", "Yüksek sıcaklık ve kimyasal dayanım."),
        corteco("B1SL 60x80x8 VMQ", "B1SL", 60.0, 80.0, 8.0, "Metal dış gövdeli keçe", "Silikon ana dudak + toz dudağı", true, "Metal dış gövde", "VMQ / Silikon", "70 VMQ", "DIN 3761, DIN 3760 Form BS", "DIN 3761 / DIN 3760 Form BS kapsamı.", -50.0, 180.0, 0.3, 14.0, VMQ_FLUIDS, "Düşük ve yüksek sıcaklık ortamları."),
        dichtomatik("WAS 65x85x10 NBR", "WAS", 65.0, 85.0, 10.0, true, "WA", "NBR", "NBR 70", -40.0, 100.0, 12.0, NBR_FLUIDS),
        skfMetal("70x90x10 CRWH1 R", "CRWH1", 70.0, 90.0, 10.0, false, true, "NBR", "R (Nitril)", -40.0, 100.0, 14.0, NBR_FLUIDS),
        nok("TC 70 90 10", "TC", 70.0, 90.0, 10.0, "Toz dudaklı çift dudaklı keçe", "Yaylı ana dudak + toz dudağı", true, "Kauçuk kaplı dış gövde", "FKM / Viton", "F357 (FKM)", "ISO 6194-1 Tip 4", "ISO 6194-1 Tip 4 yüksek sıcaklık (≤0.3 bar).", -20.0, 200.0, 0.3, 25.0, FKM_FLUIDS, "Yüksek hızlı büyük çaplı sanayi milleri."),
        trelleborg("Roto Glyd Ring TG 70x85.5x6.3", "Roto Glyd Ring", 70.0, 85.5, 6.3, "Özel tip endüstriyel keçe", "Turcon PTFE ring + elastomer O-ring (çift etkili)", false, "Özel hidrolik döner kanal", "PTFE", "Turcon® M12 + NBR", "Üretici özel hidrolik döner keçe standardı (ISO 7425 benzeri)", "DIN 3760 radyal mil keçesi değildir; yüksek basınçlı döner hidrolik mafsal kapsamındadır.", -30.0, 110.0, 300.0, 2.0, "Mineral ve sentetik hidrolik yağlar", "Sertlik ≥ 55 HRC, Ra ≤ 0.2 µm", "300 bar'a kadar döner hidrolik basınç dayanımı (çevre hızı ≤ 2 m/s)."),
        simrit("B2SL 80x100x10 72NBR902", "B2SL", 80.0, 100.0, 10.0, "Takviyeli metal gövdeli keçe", "Yaylı ana dudak + toz dudağı", true, "Takviyeli çift metal gövde", "NBR", "72 NBR 902", "DIN 3760 Form CS, ISO 6194-1 Tip 3", "DIN 3760 Form CS ağır hizmet çift metal gövde standardı.", -40.0, 100.0, 0.5, 12.0, NBR_FLUIDS, "Sertlik ≥ 45 HRC, Ra 0.2–0.8 µm", "Büyük çaplı ağır sanayi redüktör ve tambur milleri."),
        dichtomatik("WAS 80x100x10 EPDM", "WAS", 80.0, 100.0, 10.0, true, "WA", "EPDM", "EPDM 70", -45.0, 150.0, 10.0, EPDM_FLUIDS)
    )
}
