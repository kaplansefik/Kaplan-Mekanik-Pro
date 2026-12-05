package com.example.domain.recognition

import com.example.data.db.BearingCatalogEntity
import com.example.data.db.SealCatalogEntity
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.SealCatalogRepository
import com.example.domain.calculations.BearingDimensionMatcher
import com.example.domain.calculations.SealSearchEngine

object PartCatalogMatcher {

    suspend fun matchAnalysisWithCatalogs(
        analysis: PartVisualAnalysisResult,
        dimensions: PartDimensionsInput,
        bearingRepository: BearingCatalogRepository?,
        sealRepository: SealCatalogRepository?
    ): PartCatalogIntegrationResult {
        val target = analysis.moduleTarget
        val d = dimensions.parsedInnerDiameter()
        val outerD = dimensions.parsedOuterDiameter()
        val width = dimensions.parsedWidth()
        val hasDimensionInput = d != null || outerD != null || width != null

        return when (target) {
            PartModuleTarget.BEARING_CATALOG -> {
                val codeMatches = mutableListOf<BearingCatalogEntity>()
                if (bearingRepository != null) {
                    val allBearings = bearingRepository.getAllSnapshot()
                    if (analysis.productCodes.isNotEmpty()) {
                        for (rawCode in analysis.productCodes) {
                            val normalizedQuery = normalizeCodeToken(rawCode)
                            allBearings.filter { b ->
                                val codeNorm = normalizeCodeToken(b.code)
                                codeNorm == normalizedQuery ||
                                    codeNorm.contains(normalizedQuery) ||
                                    normalizedQuery.contains(codeNorm)
                            }.forEach { hit ->
                                if (codeMatches.none { it.id == hit.id && it.code == hit.code && it.manufacturer == hit.manufacturer }) {
                                    codeMatches.add(hit)
                                }
                            }
                        }
                    }

                    val dimSearch = if (hasDimensionInput) {
                        BearingDimensionMatcher.matchBearings(
                            catalog = allBearings,
                            innerDiameterMm = d,
                            outerDiameterMm = outerD,
                            widthMm = width,
                            toleranceMm = 0.5
                        )
                    } else null

                    PartCatalogIntegrationResult(
                        catalogChecked = true,
                        checkedCatalogName = "Rulman Kataloğu (SKF, FAG, NSK, NTN, TIMKEN, KOYO)",
                        bearingExactMatches = dimSearch?.exactMatches.orEmpty(),
                        bearingNearMatches = dimSearch?.nearMatches.orEmpty(),
                        bearingCodeMatches = codeMatches,
                        targetModuleRoute = PartModuleTarget.BEARING_CATALOG.route,
                        targetModuleLabel = "Rulman Kataloğunu Aç",
                        moduleGuidance = buildString {
                            if (codeMatches.isEmpty() && !hasDimensionInput) {
                                append("Görsel tek başına kesin ölçü garantisi vermez. Kumpas ile iç çap (d), dış çap (D) ve genişlik (B) değerlerini girerek rulman kataloğunda birebir arama yapabilirsiniz.")
                            } else if (dimSearch != null && dimSearch.exactMatches.isNotEmpty()) {
                                append("Girilen ölçülere göre Rulman Kataloğunda ${dimSearch.exactMatches.size} adet tam eşleşme bulundu.")
                            } else if (codeMatches.isNotEmpty()) {
                                append("Okunan ürün koduna göre katalogda ${codeMatches.size} adet aday kayıt bulundu; kumpas ölçüsü ile teyit ediniz.")
                            } else {
                                append("Girilen ölçüler için tam eşleşme bulunamadı; yakın toleranslı alternatifler veya Rulman Kataloğu incelenebilir.")
                            }
                        }
                    )
                } else {
                    PartCatalogIntegrationResult(
                        catalogChecked = false,
                        checkedCatalogName = "Rulman Kataloğu",
                        targetModuleRoute = PartModuleTarget.BEARING_CATALOG.route,
                        targetModuleLabel = "Rulman Kataloğunu Aç",
                        moduleGuidance = "Rulman Kataloğuna geçerek kod veya kumpas ölçüsüyle arama yapabilirsiniz."
                    )
                }
            }

            PartModuleTarget.SEAL_CATALOG -> {
                val codeMatches = mutableListOf<SealCatalogEntity>()
                if (sealRepository != null) {
                    val allSeals = sealRepository.getAllSnapshot()
                    if (analysis.productCodes.isNotEmpty()) {
                        for (rawCode in analysis.productCodes) {
                            val normalizedQuery = normalizeCodeToken(rawCode)
                            allSeals.filter { s ->
                                val codeNorm = normalizeCodeToken(s.code)
                                codeNorm == normalizedQuery ||
                                    codeNorm.contains(normalizedQuery) ||
                                    normalizedQuery.contains(codeNorm)
                            }.forEach { hit ->
                                if (codeMatches.none { it.id == hit.id && it.code == hit.code && it.manufacturer == hit.manufacturer }) {
                                    codeMatches.add(hit)
                                }
                            }
                        }
                    }

                    val dimSearch = if (hasDimensionInput) {
                        SealSearchEngine.searchByDimensions(
                            catalog = allSeals,
                            innerDiameterMm = d,
                            outerDiameterMm = outerD,
                            widthMm = width,
                            toleranceMm = 0.5
                        )
                    } else null

                    PartCatalogIntegrationResult(
                        catalogChecked = true,
                        checkedCatalogName = "Keçe Kataloğu (SKF, Simrit/Freudenberg, NOK, Trelleborg, Corteco, Dichtomatik)",
                        sealExactMatches = dimSearch?.exactMatches.orEmpty(),
                        sealNearMatches = dimSearch?.nearMatches.orEmpty(),
                        sealCodeMatches = codeMatches,
                        targetModuleRoute = PartModuleTarget.SEAL_CATALOG.route,
                        targetModuleLabel = "Keçe Kataloğunu Aç",
                        moduleGuidance = buildString {
                            if (codeMatches.isEmpty() && !hasDimensionInput) {
                                append("Keçe elastomer malzemesi (NBR/FKM/PTFE) ve kesin ölçüler için mil çapı (d), yuva dış çapı (D) ve genişliği (b) kumpasla girin.")
                            } else if (dimSearch != null && dimSearch.exactMatches.isNotEmpty()) {
                                append("Girilen ölçülere uyan ${dimSearch.exactMatches.size} adet standart keçe (malzeme ve dudak tipiyle) listelendi.")
                            } else if (codeMatches.isNotEmpty()) {
                                append("Okunan keçe koduna göre katalogda ${codeMatches.size} adet eşleşen ürün bulundu.")
                            } else {
                                append("Girilen ölçüler için katalogda tam eşleşme yok; yakın ölçüler ve Keçe Kataloğu incelenebilir.")
                            }
                        }
                    )
                } else {
                    PartCatalogIntegrationResult(
                        catalogChecked = false,
                        checkedCatalogName = "Keçe Kataloğu",
                        targetModuleRoute = PartModuleTarget.SEAL_CATALOG.route,
                        targetModuleLabel = "Keçe Kataloğunu Aç",
                        moduleGuidance = "Keçe Kataloğu ekranından d×D×b ve malzeme filtrelemesi yapabilirsiniz."
                    )
                }
            }

            PartModuleTarget.GEAR -> PartCatalogIntegrationResult(
                catalogChecked = true,
                checkedCatalogName = "Dişli Hesaplama Modülü",
                targetModuleRoute = "gear",
                targetModuleLabel = "Dişli Hesaplamaya Git",
                moduleGuidance = buildString {
                    append("Diş sayısı (z) ve diş üstü çapı (da) biliniyorsa modül tahmini (m ≈ da / (z + 2)) ve kuvvet analizleri için Dişli Hesaplama modülüne geçin.")
                    dimensions.parsedOuterDiameter()?.let { da ->
                        val zHint = dimensions.extraSpec.filter { it.isDigit() }.toIntOrNull()
                        if (zHint != null && zHint > 4) {
                            val estM = da / (zHint + 2.0)
                            append(" Girilen verilere göre yaklaşık modül ön değeri m ≈ ${String.format("%.2f", estM)} mm'dir (kumpas + diş mastarı ile doğrulayın).")
                        }
                    }
                }
            )

            PartModuleTarget.PULLEY_BELT -> PartCatalogIntegrationResult(
                catalogChecked = true,
                checkedCatalogName = "Kasnak ve Kayış Hesaplama Modülü",
                targetModuleRoute = "pulley_belt",
                targetModuleLabel = "Kasnak & Kayış Hesaplamaya Git",
                moduleGuidance = "Kayış profilini (SPZ/SPA/SPB/SPC, triger HTD/T veya Poly-V PK/PJ) sırt genişliği ve kanal geometrisine göre seçip Kasnak & Kayış modülünde devir, boy ve gerginlik hesabı yapabilirsiniz."
            )

            PartModuleTarget.MECHANICS_KEYWAY -> PartCatalogIntegrationResult(
                catalogChecked = true,
                checkedCatalogName = "Mil ve Şaft / Kama Bağlantıları (DIN 6885)",
                targetModuleRoute = "keyway",
                targetModuleLabel = "Mil & Kama Hesaplamaya Git",
                moduleGuidance = "DIN 6885 kama genişliği (b×h) ve emniyet doğrulaması için kumpasla ölçülen mil çapını (d), göbek boyunu (L) ve iletilen torku (Nm) Mil ve Kama modülüne girin."
            )

            PartModuleTarget.MECHANICS_SHAFT -> PartCatalogIntegrationResult(
                catalogChecked = true,
                checkedCatalogName = "Mil ve Şaft Hesaplama Modülü",
                targetModuleRoute = "mechanics",
                targetModuleLabel = "Mil ve Şaft Modülüne Git",
                moduleGuidance = "Mil kesit mukavemeti, burulma, eğilme veya DIN 6885 kama bağlantısı için gerçek mil çapı, açıklık ve tork değerlerini girin."
            )

            PartModuleTarget.PUMP -> PartCatalogIntegrationResult(
                catalogChecked = true,
                checkedCatalogName = "Pompa Hesaplamaları",
                targetModuleRoute = "pump",
                targetModuleLabel = "Pompa Modülüne Git",
                moduleGuidance = "Hidrolik güç, debi (m³/h) ve basma yüksekliği (mSS) analizleri için Pompa Hesaplamaları modülüne geçebilirsiniz."
            )

            PartModuleTarget.CYLINDER -> PartCatalogIntegrationResult(
                catalogChecked = true,
                checkedCatalogName = "Piston ve Silindir Modülü",
                targetModuleRoute = "cylinder",
                targetModuleLabel = "Silindir Modülüne Git",
                moduleGuidance = "Piston iç çapı, mil çapı, strok ve çalışma basıncına göre itme/çekme kuvveti hesabı için Silindir modülüne geçin."
            )

            PartModuleTarget.PIPE -> PartCatalogIntegrationResult(
                catalogChecked = true,
                checkedCatalogName = "Boru & Hidrolik Kayıp Modülü",
                targetModuleRoute = "pipe",
                targetModuleLabel = "Boru & Akış Modülüne Git",
                moduleGuidance = "Bağlantı iç çapı ve hat basıncı için Boru & Basınç Kaybı modülünden yararlanabilirsiniz."
            )

            PartModuleTarget.MOTOR -> PartCatalogIntegrationResult(
                catalogChecked = true,
                checkedCatalogName = "Motor & Redüktör Modülü",
                targetModuleRoute = "motor",
                targetModuleLabel = "Motor Hesaplamaya Git",
                moduleGuidance = "Motor gücü (kW), devir (rpm), tork ve 3 faz akım değerleri için Motor modülüne geçebilirsiniz."
            )

            PartModuleTarget.REDUCER -> PartCatalogIntegrationResult(
                catalogChecked = true,
                checkedCatalogName = "Redüktör Hesaplama Modülü",
                targetModuleRoute = "reducer",
                targetModuleLabel = "Redüktör Modülüne Git",
                moduleGuidance = "Çevrim oranı, servis faktörü (fs) ve çıkış torku doğrulaması için Redüktör Hesaplama modülüne geçin."
            )

            PartModuleTarget.ELECTRICAL_PANEL -> PartCatalogIntegrationResult(
                catalogChecked = true,
                checkedCatalogName = "Elektrik Pano & Şalt Modülü",
                targetModuleRoute = "elec_breaker_selection",
                targetModuleLabel = "Sigorta / Kablo Modülüne Git",
                moduleGuidance = "Pano şalter, kontaktör, kablo kesiti (IEC 60364) ve gerilim düşümü kontrolleri için Elektrik modüllerini kullanabilirsiniz."
            )

            PartModuleTarget.PLC_AUTOMATION -> PartCatalogIntegrationResult(
                catalogChecked = true,
                checkedCatalogName = "PLC & Otomasyon Modülü",
                targetModuleRoute = "auto_plc_io",
                targetModuleLabel = "PLC I/O Modülüne Git",
                moduleGuidance = "PLC giriş/çıkış haritası, 4–20 mA / 0–10 V sensör ölçekleme ve kontaktör sürücü kontrolleri için Otomasyon modüllerine geçin."
            )

            PartModuleTarget.MANUFACTURING_DEFECT -> PartCatalogIntegrationResult(
                catalogChecked = true,
                checkedCatalogName = "İmalat Kalite & Talaş/Kaynak Modülü",
                targetModuleRoute = "mfg_machining_cutting",
                targetModuleLabel = "İmalat Parametre Modülüne Git",
                moduleGuidance = "Talaşlı imalat tırlama/aşınma kök nedeni, kesici takım ömrü veya ISO 5817 kaynak kalite doğrulaması için İmalat modüllerini açın."
            )

            PartModuleTarget.NONE -> PartCatalogIntegrationResult(
                catalogChecked = false,
                checkedCatalogName = "Genel Mühendislik Değerlendirmesi",
                targetModuleRoute = null,
                targetModuleLabel = "",
                moduleGuidance = "Ek ölçü veya alternatif etiket bilgisi girerek daha net parça sınıflandırması yapabilirsiniz."
            )
        }
    }

    private fun normalizeCodeToken(raw: String): String {
        return raw.uppercase()
            .replace(" ", "")
            .replace("-", "")
            .replace("/", "")
            .replace(".", "")
    }
}
