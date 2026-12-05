package com.example.domain.docanalysis

import com.example.data.db.BearingCatalogEntity
import com.example.data.db.SealCatalogEntity
import com.example.data.model.EngineeringMaterial
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.MaterialRepository
import com.example.data.repository.SealCatalogRepository
import com.example.domain.calculations.BearingDimensionMatchItem
import com.example.domain.calculations.BearingDimensionMatcher
import com.example.domain.calculations.SealDimensionMatchItem
import com.example.domain.calculations.SealSearchEngine

object TechMaterialAndToleranceVerifier {

    private val materialAliasMap: List<Pair<List<String>, List<String>>> = listOf(
        listOf("c45", "1.1191", "1.0503", "aisi 1045", "1045", "s45c") to listOf("c45", "1.1191"),
        listOf("42crmo4", "4140", "1.7225", "aisi 4140", "scm440") to listOf("42crmo4", "4140"),
        listOf("16mncr5", "1.7131", "5115", "aisi 5115", "20mncr5") to listOf("16mncr5", "1.7131"),
        listOf("s235jr", "st37", "st 37", "1.0037", "1.0038") to listOf("s235jr", "st 37"),
        listOf("s355j2", "s355jr", "st52", "st 52", "1.0570", "1.0577") to listOf("s355", "st 52"),
        listOf("aisi 304", "304l", "1.4301", "1.4307", "x5crni18-10", "ss304") to listOf("304", "1.4301"),
        listOf("aisi 316", "316l", "1.4401", "1.4404", "x5crnimo17-12-2", "ss316") to listOf("316", "1.4401")
    )

    fun matchMaterialInLibrary(
        materialRawText: String,
        heatTreatmentAndHardness: String,
        pageNumber: Int = 1,
        drawingZone: String = "Antet / Malzeme Alanı"
    ): DocMaterialIdentification? {
        val clean = materialRawText.trim()
        if (clean.isBlank() || clean.lowercase() in setOf("okunamadı", "belirsiz", "yok", "-", "n/a")) {
            return null
        }

        val lower = clean.lowercase()
        val library = MaterialRepository.materials

        // 1. Alias group match FIRST (EN / DIN / Werkstoff Nr. / AISI) so "AISI 4140" hits 42CrMo4 directly
        var matched: EngineeringMaterial? = null
        for ((aliases, targetKeys) in materialAliasMap) {
            if (aliases.any { alias -> containsTokenOrPhrase(lower, alias) }) {
                matched = library.firstOrNull { mat ->
                    val hay = "${mat.id} ${mat.name} ${mat.standardNorm}".lowercase()
                    targetKeys.any { hay.contains(it) }
                }
                if (matched != null) break
            }
        }

        // 2. Exact material ID or full name/norm match
        if (matched == null) {
            matched = library.firstOrNull { mat ->
                val nameLow = mat.name.lowercase()
                val normLow = mat.standardNorm.lowercase()
                val idLow = mat.id.lowercase()
                containsTokenOrPhrase(lower, idLow) ||
                    (lower.length >= 3 && (nameLow == lower || normLow == lower)) ||
                    tokenizeSpecificMaterialCodes(normLow).any { token -> containsTokenOrPhrase(lower, token) } ||
                    tokenizeSpecificMaterialCodes(nameLow).any { token -> containsTokenOrPhrase(lower, token) }
            }
        }

        return DocMaterialIdentification(
            detectedName = clean,
            heatTreatmentAndHardness = heatTreatmentAndHardness.ifBlank { "Belirtilmedi" },
            pageNumber = pageNumber,
            drawingZone = drawingZone,
            matchedLibraryMaterial = matched,
            verificationStatus = if (matched != null) {
                MaterialVerificationStatus.VERIFIED_IN_LIBRARY
            } else {
                MaterialVerificationStatus.NOT_FOUND_IN_LIBRARY
            }
        )
    }

    private val genericStandardStopWords = setOf(
        "din", "en", "iso", "aisi", "astm", "uns", "sae", "bs", "jis", "gost", "ts",
        "çelik", "celik", "paslanmaz", "yapı", "yapi", "imalat", "ıslah", "islah",
        "sementasyon", "yay", "döküm", "dokum", "alüminyum", "aluminyum", "saf",
        "bakır", "bakir", "pirinç", "pirinc", "titanyum", "bronz", "yaygın", "takım",
        "takim", "sıcak", "soğuk", "plastik", "elastomer", "veya", "ağır", "yüksek"
    )

    private fun tokenizeSpecificMaterialCodes(text: String): List<String> {
        return text.split('/', ' ', ',', '(', ')')
            .map { it.trim().lowercase() }
            .filter { token ->
                token.length >= 3 &&
                    token !in genericStandardStopWords &&
                    token.any { it.isDigit() }
            }
    }

    private fun containsTokenOrPhrase(haystack: String, needle: String): Boolean {
        val pattern = Regex("(?<![a-z0-9])${Regex.escape(needle.lowercase())}(?![a-z0-9])")
        return pattern.containsMatchIn(haystack)
    }

    fun enrichGdtStandardReferences(entries: List<DocGdtEntry>): List<DocGdtEntry> {
        return entries.map { entry ->
            val charLow = entry.characteristic.lowercase()
            val sym = entry.symbol.trim()
            val resolvedStandard = when {
                entry.standardReference.isNotBlank() && entry.standardReference.lowercase() != "belirtilmedi" ->
                    entry.standardReference
                charLow.contains("geçme") || charLow.contains("boyutsal") ||
                    Regex("[A-Za-z]{1,2}\\d{1,2}").containsMatchIn(entry.toleranceValueText) ->
                    "ISO 286-1:2010 & ISO 286-2:2010 (Delik/Mil Sınır ve Geçmeleri)"
                charLow.contains("dairesellik") || charLow.contains("silindiriklik") ||
                    charLow.contains("paralellik") || charLow.contains("diklik") ||
                    charLow.contains("konum") || charLow.contains("salgı") ||
                    sym in setOf("○", "⌭", "//", "⊥", "⌖", "↗", "⌰") ->
                    "ISO 1101:2017 (Geometrik Mamul Özellikleri - GPS / GD&T)"
                else -> "ISO 1101:2017 / ISO 286-1:2010 (Ön Değerlendirme)"
            }
            val resolvedMeaning = entry.meaningExplanation.ifBlank {
                describeGdtSymbolFallback(entry.characteristic, sym)
            }
            entry.copy(
                standardReference = resolvedStandard,
                meaningExplanation = resolvedMeaning
            )
        }
    }

    suspend fun crossMatchCatalogs(
        analysis: TechDocumentAnalysisResult,
        bearingRepository: BearingCatalogRepository?,
        sealRepository: SealCatalogRepository?
    ): TechDocCatalogCrossMatch {
        val bearingCodes = mutableListOf<BearingCatalogEntity>()
        val bearingDims = mutableListOf<BearingDimensionMatchItem>()
        val sealCodes = mutableListOf<SealCatalogEntity>()
        val sealDims = mutableListOf<SealDimensionMatchItem>()

        val bearingCandidates = analysis.catalogEntries.filter {
            it.partCategory.contains("rulman", ignoreCase = true) ||
                it.partCategory.contains("bearing", ignoreCase = true)
        }
        val sealCandidates = analysis.catalogEntries.filter {
            it.partCategory.contains("keçe", ignoreCase = true) ||
                it.partCategory.contains("seal", ignoreCase = true) ||
                it.partCategory.contains("sızdırmaz", ignoreCase = true)
        }

        if (bearingRepository != null && (bearingCandidates.isNotEmpty() ||
                analysis.detectedPartCategoryHint.contains("rulman", ignoreCase = true))
        ) {
            val allBearings = bearingRepository.getAllSnapshot()
            for (row in bearingCandidates) {
                val queryNorm = normalizeCode(row.productCode)
                if (queryNorm.length >= 3) {
                    allBearings.filter { b ->
                        val bNorm = normalizeCode(b.code)
                        bNorm == queryNorm || bNorm.contains(queryNorm) || queryNorm.contains(bNorm)
                    }.forEach { hit ->
                        if (bearingCodes.none { it.code == hit.code && it.manufacturer == hit.manufacturer }) {
                            bearingCodes.add(hit)
                        }
                    }
                }
                if (row.innerDiameterMm != null || row.outerDiameterMm != null) {
                    val search = BearingDimensionMatcher.matchBearings(
                        catalog = allBearings,
                        innerDiameterMm = row.innerDiameterMm,
                        outerDiameterMm = row.outerDiameterMm,
                        widthMm = row.widthMm,
                        toleranceMm = 0.5
                    )
                    (search.exactMatches + search.nearMatches.take(2)).forEach { item ->
                        if (bearingDims.none { it.bearing.code == item.bearing.code && it.bearing.manufacturer == item.bearing.manufacturer }) {
                            bearingDims.add(item)
                        }
                    }
                }
            }
        }

        if (sealRepository != null && (sealCandidates.isNotEmpty() ||
                analysis.detectedPartCategoryHint.contains("keçe", ignoreCase = true))
        ) {
            val allSeals = sealRepository.getAllSnapshot()
            for (row in sealCandidates) {
                val queryNorm = normalizeCode(row.productCode)
                if (queryNorm.length >= 3) {
                    allSeals.filter { s ->
                        val sNorm = normalizeCode(s.code)
                        sNorm == queryNorm || sNorm.contains(queryNorm) || queryNorm.contains(sNorm)
                    }.forEach { hit ->
                        if (sealCodes.none { it.code == hit.code && it.manufacturer == hit.manufacturer }) {
                            sealCodes.add(hit)
                        }
                    }
                }
                if (row.innerDiameterMm != null || row.outerDiameterMm != null) {
                    val search = SealSearchEngine.searchByDimensions(
                        catalog = allSeals,
                        innerDiameterMm = row.innerDiameterMm,
                        outerDiameterMm = row.outerDiameterMm,
                        widthMm = row.widthMm,
                        toleranceMm = 0.5
                    )
                    (search.exactMatches + search.nearMatches.take(2)).forEach { item ->
                        if (sealDims.none { it.seal.code == item.seal.code && it.seal.manufacturer == item.seal.manufacturer }) {
                            sealDims.add(item)
                        }
                    }
                }
            }
        }

        return TechDocCatalogCrossMatch(
            matchedBearingCodes = bearingCodes,
            matchedBearingDimensions = bearingDims,
            matchedSealCodes = sealCodes,
            matchedSealDimensions = sealDims
        )
    }

    fun buildModuleTransferProposals(
        partNameOrTitle: String,
        detectedPartCategoryHint: String,
        dimensions: List<DocExtractedDimension>,
        catalogEntries: List<DocCatalogTableRow>
    ): List<DocModuleTransferProposal> {
        val proposals = mutableListOf<DocModuleTransferProposal>()
        val combinedText = buildString {
            append(partNameOrTitle).append(" ")
            append(detectedPartCategoryHint).append(" ")
            dimensions.forEach { append(it.label).append(" ") }
            catalogEntries.forEach { append(it.partCategory).append(" ") }
        }.lowercase()

        val firstDiameter = dimensions.firstOrNull {
            it.kind == DimensionKind.DIAMETER || it.label.contains("çap", ignoreCase = true)
        }
        val firstKeyway = dimensions.firstOrNull {
            it.kind == DimensionKind.KEYWAY_SLOT || it.label.contains("kama", ignoreCase = true) || it.label.contains("kanal", ignoreCase = true)
        }
        val firstLength = dimensions.firstOrNull { it.kind == DimensionKind.LENGTH }

        // 1. Bearing catalog
        val firstBearingRow = catalogEntries.firstOrNull { it.partCategory.contains("rulman", ignoreCase = true) }
        if (firstBearingRow != null || combinedText.contains("rulman") || combinedText.contains("bearing")) {
            val params = buildList {
                firstBearingRow?.productCode?.takeIf { it.isNotBlank() }?.let { add("Rulman Kodu" to it) }
                firstBearingRow?.innerDiameterMm?.let { add("İç Çap (d)" to "$it mm") }
                firstBearingRow?.outerDiameterMm?.let { add("Dış Çap (D)" to "$it mm") }
                firstBearingRow?.widthMm?.let { add("Genişlik (B)" to "$it mm") }
                if (firstBearingRow == null && firstDiameter?.nominalMm != null) {
                    add("Çıkarılan Çap" to "${firstDiameter.nominalMm} mm")
                }
            }
            proposals.add(
                DocModuleTransferProposal(
                    id = "proposal_bearing",
                    targetRoute = "bearing_catalog",
                    targetModuleName = "Rulman Kataloğu",
                    reason = "Belgede rulman bilgileri / ölçüleri tespit edildi.",
                    sourcePageNumber = firstBearingRow?.pageNumber ?: firstDiameter?.pageNumber ?: 1,
                    drawingZone = firstBearingRow?.drawingZone ?: firstDiameter?.drawingZone ?: "Teknik Resim",
                    extractedParameters = params.ifEmpty { listOf("Hedef Modül" to "Rulman Kataloğu") },
                    prefillBearingD = firstBearingRow?.innerDiameterMm ?: firstDiameter?.nominalMm,
                    prefillBearingOuterD = firstBearingRow?.outerDiameterMm,
                    prefillBearingWidth = firstBearingRow?.widthMm,
                    prefillBearingCode = firstBearingRow?.productCode
                )
            )
        }

        // 2. Seal catalog
        val firstSealRow = catalogEntries.firstOrNull {
            it.partCategory.contains("keçe", ignoreCase = true) || it.partCategory.contains("seal", ignoreCase = true)
        }
        if (firstSealRow != null || combinedText.contains("keçe") || combinedText.contains("seal") || combinedText.contains("simmerring")) {
            val params = buildList {
                firstSealRow?.productCode?.takeIf { it.isNotBlank() }?.let { add("Keçe Kodu" to it) }
                firstSealRow?.innerDiameterMm?.let { add("Mil Çapı (d)" to "$it mm") }
                firstSealRow?.outerDiameterMm?.let { add("Yuva Çapı (D)" to "$it mm") }
                firstSealRow?.widthMm?.let { add("Genişlik (b)" to "$it mm") }
                firstSealRow?.materialInfo?.takeIf { it.isNotBlank() }?.let { add("Malzeme" to it) }
            }
            proposals.add(
                DocModuleTransferProposal(
                    id = "proposal_seal",
                    targetRoute = "seal_catalog",
                    targetModuleName = "Keçe Kataloğu",
                    reason = "Belgede yağ keçesi / sızdırmazlık bilgileri tespit edildi.",
                    sourcePageNumber = firstSealRow?.pageNumber ?: 1,
                    drawingZone = firstSealRow?.drawingZone ?: "Teknik Resim",
                    extractedParameters = params.ifEmpty { listOf("Hedef Modül" to "Keçe Kataloğu") },
                    prefillSealD = firstSealRow?.innerDiameterMm ?: firstDiameter?.nominalMm,
                    prefillSealOuterD = firstSealRow?.outerDiameterMm,
                    prefillSealWidth = firstSealRow?.widthMm,
                    prefillSealCode = firstSealRow?.productCode
                )
            )
        }

        // 3. Gear calculation
        val firstGearRow = catalogEntries.firstOrNull { it.partCategory.contains("dişli", ignoreCase = true) }
        if (firstGearRow != null || combinedText.contains("dişli") || combinedText.contains("gear") || combinedText.contains("modül")) {
            val params = buildList {
                firstDiameter?.nominalMm?.let { add("Dış / Referans Çap" to "$it mm") }
                firstGearRow?.dimensionsSummary?.takeIf { it.isNotBlank() }?.let { add("Dişli Bilgisi" to it) }
            }
            proposals.add(
                DocModuleTransferProposal(
                    id = "proposal_gear",
                    targetRoute = "gear",
                    targetModuleName = "Dişli Hesaplama",
                    reason = "Belgede dişli geometrisi veya katalog verisi tespit edildi.",
                    sourcePageNumber = firstGearRow?.pageNumber ?: firstDiameter?.pageNumber ?: 1,
                    drawingZone = firstGearRow?.drawingZone ?: firstDiameter?.drawingZone ?: "Teknik Resim",
                    extractedParameters = params.ifEmpty { listOf("Hedef Modül" to "Dişli Hesaplama") },
                    prefillGearOuterD = firstDiameter?.nominalMm
                )
            )
        }

        // 4. Keyway connection (DIN 6885)
        if (firstKeyway != null || combinedText.contains("kama") || combinedText.contains("din 6885")) {
            val params = buildList {
                firstDiameter?.nominalMm?.let { add("Mil Çapı (d)" to "$it mm") }
                firstKeyway?.let { add(it.label to it.rawValueText) }
                firstLength?.nominalMm?.let { add("Boy / Göbek (L)" to "$it mm") }
            }
            proposals.add(
                DocModuleTransferProposal(
                    id = "proposal_keyway",
                    targetRoute = "keyway",
                    targetModuleName = "Kama ve Mil Bağlantıları",
                    reason = "Belgede kama kanalı / DIN 6885 kama ölçüleri tespit edildi.",
                    sourcePageNumber = firstKeyway?.pageNumber ?: firstDiameter?.pageNumber ?: 1,
                    drawingZone = firstKeyway?.drawingZone ?: "Kama Kanalı Detayı",
                    extractedParameters = params.ifEmpty { listOf("Hedef Modül" to "Kama ve Mil Bağlantıları") },
                    prefillShaftDiameterMm = firstDiameter?.nominalMm,
                    prefillKeywayLengthMm = firstLength?.nominalMm
                )
            )
        }

        // 5. Shaft & Mechanics calculation
        if (combinedText.contains("mil") || combinedText.contains("şaft") || combinedText.contains("shaft")) {
            val params = buildList {
                firstDiameter?.nominalMm?.let { add("Mil Çapı (d)" to "$it mm") }
                firstLength?.nominalMm?.let { add("Mil Boyu (L)" to "$it mm") }
            }
            proposals.add(
                DocModuleTransferProposal(
                    id = "proposal_shaft",
                    targetRoute = "mechanics",
                    targetModuleName = "Mil ve Şaft Hesaplama",
                    reason = "Belgede mil / şaft çap ve boy ölçüleri tespit edildi.",
                    sourcePageNumber = firstDiameter?.pageNumber ?: 1,
                    drawingZone = firstDiameter?.drawingZone ?: "Ana Görünüş",
                    extractedParameters = params.ifEmpty { listOf("Hedef Modül" to "Mil ve Şaft Hesaplama") },
                    prefillShaftDiameterMm = firstDiameter?.nominalMm
                )
            )
        }

        // 6. Pulley & Belt calculation
        val firstPulleyRow = catalogEntries.firstOrNull {
            it.partCategory.contains("kasnak", ignoreCase = true) || it.partCategory.contains("kayış", ignoreCase = true)
        }
        if (firstPulleyRow != null || combinedText.contains("kasnak") || combinedText.contains("kayış") || combinedText.contains("pulley") || combinedText.contains("belt")) {
            val params = buildList {
                firstPulleyRow?.productCode?.takeIf { it.isNotBlank() }?.let { add("Kayış / Kasnak Kodu" to it) }
                firstDiameter?.nominalMm?.let { add("Kasnak Çapı" to "$it mm") }
                firstPulleyRow?.dimensionsSummary?.takeIf { it.isNotBlank() }?.let { add("Ölçü Özeti" to it) }
            }
            proposals.add(
                DocModuleTransferProposal(
                    id = "proposal_pulley_belt",
                    targetRoute = "pulley_belt",
                    targetModuleName = "Kasnak ve Kayış Hesaplama",
                    reason = "Belgede kayış / kasnak aktarım bilgileri tespit edildi.",
                    sourcePageNumber = firstPulleyRow?.pageNumber ?: firstDiameter?.pageNumber ?: 1,
                    drawingZone = firstPulleyRow?.drawingZone ?: "Teknik Çizim / Katalog",
                    extractedParameters = params.ifEmpty { listOf("Hedef Modül" to "Kasnak ve Kayış Hesaplama") },
                    prefillPulleyD = firstDiameter?.nominalMm
                )
            )
        }

        // 7. Electrical schematic -> Kablo Kesiti / Sigorta Seçimi
        if (combinedText.contains("elektrik") || combinedText.contains("şema") || combinedText.contains("kablo") || combinedText.contains("sigorta") || combinedText.contains("şalter") || combinedText.contains("tek hat")) {
            proposals.add(
                DocModuleTransferProposal(
                    id = "proposal_electrical_cable",
                    targetRoute = "elec_cable_sizing",
                    targetModuleName = "Kablo Kesiti Hesaplama",
                    reason = "Belgede elektrik şeması / kablo ve güç devresi bilgileri tespit edildi.",
                    sourcePageNumber = 1,
                    drawingZone = "Elektrik Devre Şeması",
                    extractedParameters = listOf("Hedef Modül" to "Kablo Kesiti & Gerilim Düşümü")
                )
            )
        }

        // 8. PLC wiring -> PLC I/O / 4-20 mA
        if (combinedText.contains("plc") || combinedText.contains("i/o") || combinedText.contains("4-20") || combinedText.contains("sensör")) {
            proposals.add(
                DocModuleTransferProposal(
                    id = "proposal_plc_io",
                    targetRoute = "auto_plc_io",
                    targetModuleName = "PLC Giriş / Çıkış Hesaplama",
                    reason = "Belgede PLC bağlantı / I-O veya sensör şeması tespit edildi.",
                    sourcePageNumber = 1,
                    drawingZone = "PLC Bağlantı Şeması",
                    extractedParameters = listOf("Hedef Modül" to "PLC I/O Planlama")
                )
            )
        }

        // 9. Hydraulic & Pneumatic circuits -> Silindir / Boru
        if (combinedText.contains("hidrolik") || combinedText.contains("pnömatik") || combinedText.contains("silindir") || combinedText.contains("valf")) {
            proposals.add(
                DocModuleTransferProposal(
                    id = "proposal_hydraulic_circuit",
                    targetRoute = "cylinder",
                    targetModuleName = "Piston ve Silindir / Hidrolik",
                    reason = "Belgede hidrolik veya pnömatik devre elemanları tespit edildi.",
                    sourcePageNumber = 1,
                    drawingZone = "Hidrolik / Pnömatik Devre",
                    extractedParameters = listOf("Hedef Modül" to "Silindir & Akışkan Sistemleri")
                )
            )
        }

        // 10. Structural steel profiles (IPE/HEA/HEB/UPN)
        if (combinedText.contains("ipe") || combinedText.contains("hea") || combinedText.contains("heb") || combinedText.contains("upn") || combinedText.contains("çelik konstrüksiyon")) {
            proposals.add(
                DocModuleTransferProposal(
                    id = "proposal_civil_steel",
                    targetRoute = "civil_steel_profile",
                    targetModuleName = "Çelik Konstrüksiyon & Profil Kataloğu",
                    reason = "Belgede yapısal çelik profil kesitleri (IPE/HEA/HEB/UPN) tespit edildi.",
                    sourcePageNumber = 1,
                    drawingZone = "Çelik Kesit / Antet",
                    extractedParameters = listOf("Hedef Modül" to "Çelik Profil Kataloğu")
                )
            )
        }

        return proposals.distinctBy { it.targetRoute }
    }

    private fun describeGdtSymbolFallback(characteristic: String, symbol: String): String {
        val c = characteristic.lowercase()
        return when {
            symbol == "○" || c.contains("dairesellik") ->
                "Dairesellik (Roundness, ISO 1101): Silindir veya koni kesitinin tam daireden sapma sınırını belirler."
            symbol == "⌭" || c.contains("silindiriklik") ->
                "Silindiriklik (Cylindricity, ISO 1101): Dairesellik, doğrusallık ve paralelliği kapsayan üç boyutlu silindir form toleransı."
            symbol == "//" || c.contains("paralellik") ->
                "Paralellik (Parallelism, ISO 1101): Elemanın referans datum düzlemine veya eksenine paralel kalma sınırı."
            symbol == "⊥" || c.contains("diklik") ->
                "Diklik (Perpendicularity, ISO 1101): Yüzey veya eksenin referans datuma 90° diklik tolerans bölgesi."
            symbol == "⌖" || c.contains("konum") ->
                "Konum (True Position, ISO 1101): Delik veya pim ekseninin teorik tam konuma göre izin verilen sapma çapı."
            symbol == "↗" || symbol == "⌰" || c.contains("salgı") ->
                "Salgı (Runout / Total Runout, ISO 1101): Parça datum ekseni etrafında 360° döndürülürken yüzeydeki maksimum ibre sapması."
            else -> "Boyutsal veya geometrik tolerans şartı; standart sınırları teknik resme göre kontrol edilmelidir."
        }
    }

    private fun tokenizeCode(text: String): List<String> {
        return text.split('/', ' ', ',', '(', ')').map { it.trim() }.filter { it.isNotBlank() }
    }

    private fun normalizeCode(raw: String): String {
        return raw.uppercase().replace(" ", "").replace("-", "").replace("/", "").replace(".", "")
    }
}
