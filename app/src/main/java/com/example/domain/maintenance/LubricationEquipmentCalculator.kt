package com.example.domain.maintenance

import com.example.domain.platform.EngineeringFormulaInfo
import kotlin.math.max
import kotlin.math.pow

/**
 * Yağlama & Ekipman Takibi Hesaplama Yardımcısı:
 * - SKF/FAG genel rulman gres miktarı formülü: G = 0.005 * D * B (gram)
 * - Hız/çap (n * dm), rulman tipi (kb), sıcaklık (>70°C her +15°C'de yarılanma)
 *   ve kirlilik faktörü (fc) ile yaklaşık yeniden gresleme aralığı (tf)
 * - Çalışma saati bazlı sonraki bakım kalan saat kontrolü
 * - Ticari üretici TDS katalog boşluğu şeffaf bildirimi
 */
object LubricationEquipmentCalculator {

    const val MANUFACTURER_LUBRICANT_NOTICE =
        "Markaya özel gres/yağ katkı paketleri ve rulman üreticisine özel kesin relubrikasyon katsayıları (örn. SKF/FAG özel tablo düzeltmeleri) çevrimdışı pakete dahil değildir; üretici veri sayfası (TDS) ve ekipman kılavuzu esas alınmalıdır."

    data class LubricationRequest(
        val equipmentName: String = "Konveyör Tahrik Ünitesi",
        val boreDiameterDMm: Double = 50.0,
        val outerDiameterDMm: Double = 90.0,
        val widthBMm: Double = 20.0,
        val speedRpm: Double = 1480.0,
        val operatingTempCelsius: Double = 70.0,
        val bearingType: LubricationBearingType = LubricationBearingType.DEEP_GROOVE_BALL,
        val contamination: ContaminationCondition = ContaminationCondition.MODERATE,
        val sideRelubrication: Boolean = false,
        val preferredGreaseOrOilSpec: String = "ISO VG 46 / Lityum Kompleks NLGI 2",
        val currentOperatingHours: Double = 1420.0,
        val lastServiceOperatingHours: Double = 1000.0
    )

    fun calculateLubrication(req: LubricationRequest): MaintenanceCalculationResult {
        val errors = mutableListOf<String>()
        if (!req.boreDiameterDMm.isFinite() || req.boreDiameterDMm <= 0.0) errors.add("Rulman iç çapı (d) 0'dan büyük olmalıdır.")
        if (!req.outerDiameterDMm.isFinite() || req.outerDiameterDMm <= req.boreDiameterDMm) {
            errors.add("Rulman dış çapı (D), iç çaptan (d) büyük olmalıdır.")
        }
        if (!req.widthBMm.isFinite() || req.widthBMm <= 0.0) errors.add("Rulman genişliği (B) 0'dan büyük olmalıdır.")
        if (!req.speedRpm.isFinite() || req.speedRpm <= 0.0) errors.add("Çalışma devri (n) 0'dan büyük olmalıdır.")
        if (!req.operatingTempCelsius.isFinite() || req.operatingTempCelsius < -40.0 || req.operatingTempCelsius > 250.0) {
            errors.add("Çalışma sıcaklığı -40°C ile 250°C arasında olmalıdır.")
        }
        if (!req.currentOperatingHours.isFinite() || req.currentOperatingHours < 0.0 ||
            !req.lastServiceOperatingHours.isFinite() || req.lastServiceOperatingHours < 0.0 ||
            req.currentOperatingHours < req.lastServiceOperatingHours
        ) {
            errors.add("Mevcut çalışma saati, son bakım çalışma saatinden küçük ve negatif olamaz.")
        }

        if (errors.isNotEmpty()) {
            return invalidMaintenanceResult(
                moduleKey = "maint_lubrication_equipment",
                titleTr = "Rulman Yağlama ve Çalışma Saati Takibi",
                categoryTr = "Yağlama & Ekipman",
                errors = errors,
                standards = listOf("DIN_51519_LUBRICATION", "MAINT_LUBRICANT_CATALOG_GAP")
            )
        }

        val dm = 0.5 * (req.boreDiameterDMm + req.outerDiameterDMm)
        val nDm = req.speedRpm * dm

        // SKF genel gres dolum / yeniden yağlama miktarı: G = 0.005*D*B (dikey/yan beslemede ~0.002*D*B)
        val greaseCoefficient = if (req.sideRelubrication) 0.002 else 0.005
        val greaseQuantityGrams = greaseCoefficient * req.outerDiameterDMm * req.widthBMm

        // Baz relubrikasyon aralığı (SKF/FAG kılavuz eğrisine uyumlu mühendislik yaklaşımı):
        // tf_base ≈ k_b * ( (14_000_000 / (n * sqrt(d))) - 4 * d ) (saat cinsinden)
        val rawCurve = req.bearingType.typeFactorKb *
            ((14_000_000.0 / (req.speedRpm * kotlin.math.sqrt(req.boreDiameterDMm))) - 4.0 * req.boreDiameterDMm)
        val baseIntervalHours = max(100.0, rawCurve.coerceAtMost(25000.0))

        // Sıcaklık düzeltme faktörü f_T: 70°C üzeri her +15°C için aralık yarıya düşer
        val tempExcess = max(0.0, req.operatingTempCelsius - 70.0)
        val tempFactor = 0.5.pow(tempExcess / 15.0)
        val effectiveIntervalHours = max(50.0, baseIntervalHours * tempFactor * req.contamination.factorFc)

        val elapsedSinceService = req.currentOperatingHours - req.lastServiceOperatingHours
        val remainingHours = effectiveIntervalHours - elapsedSinceService
        val nextServiceAtHours = req.lastServiceOperatingHours + effectiveIntervalHours

        val dueStatus = when {
            remainingHours <= 0.0 -> "SÜRESİ DOLDU (${fmtMaint(-remainingHours, 0)} saat gecikme)"
            remainingHours <= effectiveIntervalHours * 0.15 -> "YAKLAŞIYOR (${fmtMaint(remainingHours, 0)} saat kaldı)"
            else -> "UYGUN (${fmtMaint(remainingHours, 0)} saat kaldı)"
        }

        // Devir faktörü n·dm ile genel ISO VG önerisi
        val isoVgHint = when {
            nDm >= 300_000.0 -> "Yüksek n·dm: Düşük/Orta viskozite (ISO VG 32 – 68) veya sentetik bazlı yüksek devir gresi"
            nDm >= 100_000.0 -> "Orta n·dm: Standart ISO VG 68 – 150 veya Lityum Kompleks NLGI 2 gres"
            else -> "Düşük n·dm (Ağır yük): Yüksek viskozite ISO VG 150 – 320 / EP katkılı NLGI 2 gres"
        }

        val warnings = mutableListOf(
            MANUFACTURER_LUBRICANT_NOTICE,
            "ISO VG / Gres sınıfı notu: $isoVgHint"
        )
        if (req.operatingTempCelsius > 70.0) {
            warnings.add("Yatak sıcaklığı ${fmtMaint(req.operatingTempCelsius, 1)}°C > 70°C olduğu için yağlama aralığına ${fmtMaint(tempFactor, 2)}x sıcaklık düşüm katsayısı uygulandı.")
        }

        val inputs = listOf(
            maintTextParam("eq", "Ekipman", req.equipmentName.ifBlank { "Ekipman" }),
            maintParam("d", "Rulman İç Çapı (d)", req.boreDiameterDMm, 1, "mm"),
            maintParam("D", "Rulman Dış Çapı (D)", req.outerDiameterDMm, 1, "mm"),
            maintParam("B", "Rulman Genişliği (B)", req.widthBMm, 1, "mm"),
            maintParam("n", "Çalışma Devri (n)", req.speedRpm, 0, "rpm"),
            maintParam("temp", "Çalışma Sıcaklığı", req.operatingTempCelsius, 1, "°C"),
            maintTextParam("spec", "Seçili Yağ / Gres", req.preferredGreaseOrOilSpec),
            maintParam("curr_h", "Mevcut Çalışma Saati", req.currentOperatingHours, 0, "saat"),
            maintParam("last_h", "Son Yağlama Saati", req.lastServiceOperatingHours, 0, "saat")
        )

        val results = listOf(
            maintParam("grease_g", "Önerilen Gres Miktarı (G)", greaseQuantityGrams, 1, "gram"),
            maintParam("interval_h", "Etkin Yağlama Aralığı (t_f)", effectiveIntervalHours, 0, "saat"),
            maintParam("next_h", "Sonraki Bakım Saati", nextServiceAtHours, 0, "saat"),
            maintParam("rem_h", "Kalan Çalışma Süresi", remainingHours, 0, "saat"),
            maintParam("ndm", "Hız Faktörü (n · d_m)", nDm, 0, "mm·d/dk"),
            maintParam("ft", "Sıcaklık Düzeltme Faktörü (f_T)", tempFactor, 2, ""),
            maintTextParam("due", "Çalışma Saati Durumu", dueStatus),
            maintTextParam("vg_hint", "Genel Viskozite Rehberi", isoVgHint)
        )

        val formulas = listOf(
            EngineeringFormulaInfo("Gres Miktarı (SKF Genel)", "G = ${if (req.sideRelubrication) "0.002" else "0.005"} · D · B", "gram cinsinden yeniden yağlama dozajı"),
            EngineeringFormulaInfo("Temel Aralık & Sıcaklık Düzeltmesi", "t_f = t_baz · 0.5^((T−70)/15) · f_c", "70°C üzeri her +15°C'de yarılanma kuralı")
        )

        return MaintenanceCalculationResult(
            moduleKey = "maint_lubrication_equipment",
            titleTr = "Rulman Yağlama ve Çalışma Saati Analizi",
            calculationCategoryTr = "Yağlama & Ekipman",
            isValid = true,
            primaryLabel = "Gres / Yağlama Aralığı",
            primaryValue = "${fmtMaint(greaseQuantityGrams, 1)} g | ${fmtMaint(effectiveIntervalHours, 0)} h",
            primaryUnit = "",
            inputs = inputs,
            results = results,
            formulas = formulas,
            steps = listOf(
                "1. Gres dozajı G = $greaseCoefficient × ${fmtMaint(req.outerDiameterDMm, 1)} × ${fmtMaint(req.widthBMm, 1)} = ${fmtMaint(greaseQuantityGrams, 1)} g",
                "2. Hız faktörü n·d_m = ${fmtMaint(req.speedRpm, 0)} × ${fmtMaint(dm, 1)} = ${fmtMaint(nDm, 0)} mm·d/dk",
                "3. Etkin yeniden yağlama aralığı t_f = ${fmtMaint(effectiveIntervalHours, 0)} saat (f_T=${fmtMaint(tempFactor, 2)}, f_c=${fmtMaint(req.contamination.factorFc, 1)})",
                "4. Sonraki yağlama: ${fmtMaint(nextServiceAtHours, 0)} saat ($dueStatus)"
            ),
            technicalExplanationTr = "Rulman geometrisi, devir, sıcaklık ve ortam kirliliği için gres dozajı ve çalışma saati bazlı yeniden yağlama aralığı hesaplandı.",
            assumptionsAndWarnings = warnings,
            standardReferences = listOf("DIN_51519_LUBRICATION", "MAINT_LUBRICANT_CATALOG_GAP"),
            safetyOrHonestyNoticeTr = MANUFACTURER_LUBRICANT_NOTICE,
            zoneStatusLabelTr = dueStatus
        )
    }
}
