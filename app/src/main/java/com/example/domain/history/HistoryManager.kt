package com.example.domain.history

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.db.CalculationEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.Collator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

enum class HistorySortOption(val label: String) {
    DATE_DESC("Tarih (En Yeni)"),
    DATE_ASC("Tarih (En Eski)"),
    NAME_ASC("Ada Göre (A-Z)"),
    NAME_DESC("Ada Göre (Z-A)"),
    CATEGORY_ASC("Kategoriye Göre")
}

enum class HistoryResultType(val label: String) {
    ALL("Tüm Sonuçlar"),
    SAFE("Emniyetli / Uygun"),
    WARNING_RISK("Uyarı / Limit"),
    FORCE_TORQUE("Kuvvet / Tork / Gerilme"),
    POWER_FLOW("Güç / Debi / Basınç"),
    LIFE_DIMENSION("Ömür / Ölçü / Verim")
}

enum class HistoryDatePreset(val label: String) {
    ALL("Tüm Tarihler"),
    TODAY("Bugün"),
    LAST_7_DAYS("Son 7 Gün"),
    THIS_MONTH("Bu Ay"),
    CUSTOM("Özel Aralık")
}

data class HistoryPrefillPayload(
    val sourceCalculationId: Long,
    val route: String,
    val title: String,
    val category: String,
    val params: Map<String, String>,
    val rawInputSummary: String,
    val isHelicalHint: Boolean = false,
    val mechanicsTabHint: Int = 0
)

object HistoryPrefillBus {
    private val pendingPayload = AtomicReference<HistoryPrefillPayload?>(null)
    private val saveAsNewEntry = AtomicBoolean(false)

    fun setPending(payload: HistoryPrefillPayload) {
        pendingPayload.set(payload)
        saveAsNewEntry.set(true)
    }

    fun peekPending(): HistoryPrefillPayload? = pendingPayload.get()

    fun consumeForRoute(route: String): HistoryPrefillPayload? {
        val current = pendingPayload.get() ?: return null
        return if (current.route == route) {
            pendingPayload.compareAndSet(current, null)
            current
        } else {
            null
        }
    }

    fun consumeForAnyRoutes(vararg routes: String): HistoryPrefillPayload? {
        val current = pendingPayload.get() ?: return null
        return if (current.route in routes) {
            pendingPayload.compareAndSet(current, null)
            current
        } else {
            null
        }
    }

    fun consumeSaveAsNew(): Boolean = saveAsNewEntry.getAndSet(false)

    fun clear() {
        pendingPayload.set(null)
        saveAsNewEntry.set(false)
    }
}

object HistoryFilterEngine {

    private val trLocale = Locale("tr", "TR")

    fun normalizeStartOfDay(timeMillis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timeMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun normalizeEndOfDay(timeMillis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timeMillis
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }

    fun resolveDatePresetRange(
        preset: HistoryDatePreset,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Long?, Long?> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return when (preset) {
            HistoryDatePreset.ALL -> null to null
            HistoryDatePreset.TODAY -> {
                val start = normalizeStartOfDay(nowMillis)
                val end = normalizeEndOfDay(nowMillis)
                start to end
            }
            HistoryDatePreset.LAST_7_DAYS -> {
                val end = normalizeEndOfDay(nowMillis)
                cal.add(Calendar.DAY_OF_YEAR, -6)
                val start = normalizeStartOfDay(cal.timeInMillis)
                start to end
            }
            HistoryDatePreset.THIS_MONTH -> {
                val end = normalizeEndOfDay(nowMillis)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = normalizeStartOfDay(cal.timeInMillis)
                start to end
            }
            HistoryDatePreset.CUSTOM -> null to null
        }
    }

    fun matchesCategory(item: CalculationEntity, selectedCategory: String): Boolean {
        if (selectedCategory == "Tümü") return true
        val catLower = item.category.lowercase(trLocale)
        val titleLower = item.title.lowercase(trLocale)
        val combined = "$catLower $titleLower"
        return when (selectedCategory) {
            "Mekanik" -> catLower.contains("mekanik") ||
                catLower.contains("rulman") ||
                catLower.contains("dişli") ||
                catLower.contains("kasnak") ||
                catLower.contains("kayış") ||
                catLower.contains("redüktör") ||
                catLower.contains("mukavemet") ||
                catLower.contains("tolerans") ||
                catLower.contains("mil") ||
                catLower.contains("kama") ||
                titleLower.contains("rulman") ||
                titleLower.contains("dişli") ||
                titleLower.contains("mil") ||
                titleLower.contains("şaft") ||
                titleLower.contains("kayış") ||
                titleLower.contains("kasnak") ||
                titleLower.contains("redüktör") ||
                titleLower.contains("kama")
            "Elektrik" -> combined.contains("elektrik") ||
                combined.contains("motor") ||
                combined.contains("akım") ||
                combined.contains("kablo") ||
                combined.contains("gerilim") ||
                combined.contains("trafo") ||
                combined.contains("faz") ||
                combined.contains("sigorta") ||
                combined.contains("kompanzasyon")
            "Hidrolik" -> combined.contains("hidrolik") ||
                combined.contains("pnömatik") ||
                combined.contains("silindir") ||
                combined.contains("piston") ||
                combined.contains("pompa") ||
                combined.contains("boru") ||
                combined.contains("akümülatör") ||
                combined.contains("valf")
            "Otomasyon" -> combined.contains("otomasyon") ||
                combined.contains("plc") ||
                combined.contains("pid") ||
                combined.contains("4-20") ||
                combined.contains("0-10") ||
                combined.contains("sensör") ||
                combined.contains("encoder") ||
                combined.contains("modbus") ||
                combined.contains("vfd")
            "İmalat" -> combined.contains("imalat") ||
                combined.contains("üretim") ||
                combined.contains("cnc") ||
                combined.contains("talaş") ||
                combined.contains("kesici") ||
                combined.contains("sac") ||
                combined.contains("kaynak")
            "İnşaat" -> combined.contains("inşaat") ||
                combined.contains("beton") ||
                combined.contains("çelik") ||
                combined.contains("kiriş") ||
                combined.contains("kolon") ||
                combined.contains("temel") ||
                combined.contains("zemin") ||
                combined.contains("metraj")
            else -> !matchesCategory(item, "Mekanik") &&
                !matchesCategory(item, "Elektrik") &&
                !matchesCategory(item, "Hidrolik") &&
                !matchesCategory(item, "Otomasyon") &&
                !matchesCategory(item, "İmalat") &&
                !matchesCategory(item, "İnşaat")
        }
    }

    fun matchesResultType(item: CalculationEntity, resultType: HistoryResultType): Boolean {
        if (resultType == HistoryResultType.ALL) return true
        val resLower = item.resultSummary.lowercase(trLocale)
        val stepsLower = item.calculationSteps.lowercase(trLocale)
        val combined = "$resLower $stepsLower"
        return when (resultType) {
            HistoryResultType.ALL -> true
            HistoryResultType.SAFE -> resLower.contains("emniyetli") ||
                resLower.contains("uygun") ||
                resLower.contains("güvenli") ||
                resLower.contains("geçti") ||
                resLower.contains("yeterli") ||
                resLower.contains("ok") ||
                stepsLower.contains("emniyetli") ||
                stepsLower.contains("uygundur")
            HistoryResultType.WARNING_RISK -> resLower.contains("yetersiz") ||
                resLower.contains("emniyetsiz") ||
                resLower.contains("risk") ||
                resLower.contains("uyarı") ||
                resLower.contains("aşım") ||
                resLower.contains("kritik") ||
                resLower.contains("tehlike") ||
                resLower.contains("uygun değil") ||
                stepsLower.contains("yetersiz") ||
                stepsLower.contains("sınır aşıldı")
            HistoryResultType.FORCE_TORQUE -> resLower.contains("nm") ||
                resLower.contains("n·m") ||
                resLower.contains("kn") ||
                resLower.contains("mpa") ||
                Regex("\\b\\d+[.,]?\\d*\\s*n\\b").containsMatchIn(resLower) ||
                resLower.contains("f_itme") ||
                resLower.contains("ft=") ||
                resLower.contains("σ") ||
                resLower.contains("τ")
            HistoryResultType.POWER_FLOW -> resLower.contains("kw") ||
                resLower.contains("hp") ||
                resLower.contains("bar") ||
                resLower.contains("l/dk") ||
                resLower.contains("m³/h") ||
                resLower.contains("debi") ||
                resLower.contains("akım") ||
                Regex("\\b\\d+[.,]?\\d*\\s*a\\b").containsMatchIn(resLower)
            HistoryResultType.LIFE_DIMENSION -> resLower.contains("saat") ||
                resLower.contains("l10") ||
                resLower.contains("mm") ||
                resLower.contains("%") ||
                resLower.contains("rpm") ||
                resLower.contains("d/dk") ||
                resLower.contains("i=") ||
                resLower.contains("verim")
        }
    }

    fun filterAndSort(
        records: List<CalculationEntity>,
        searchQuery: String = "",
        selectedCategory: String = "Tümü",
        resultType: HistoryResultType = HistoryResultType.ALL,
        startDateMillis: Long? = null,
        endDateMillis: Long? = null,
        sortOption: HistorySortOption = HistorySortOption.DATE_DESC
    ): List<CalculationEntity> {
        val rawStart = startDateMillis?.let { normalizeStartOfDay(it) }
        val rawEnd = endDateMillis?.let { normalizeEndOfDay(it) }
        val effectiveStart = if (rawStart != null && rawEnd != null && rawStart > rawEnd) normalizeStartOfDay(rawEnd) else rawStart
        val effectiveEnd = if (rawStart != null && rawEnd != null && rawStart > rawEnd) normalizeEndOfDay(rawStart) else rawEnd

        val filtered = records.filter { item ->
            val catOk = matchesCategory(item, selectedCategory)
            val resultOk = matchesResultType(item, resultType)
            val queryOk = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.category.contains(searchQuery, ignoreCase = true) ||
                item.inputSummary.contains(searchQuery, ignoreCase = true) ||
                item.resultSummary.contains(searchQuery, ignoreCase = true) ||
                item.formulaUsed.contains(searchQuery, ignoreCase = true)
            val startOk = effectiveStart == null || item.timestamp >= effectiveStart
            val endOk = effectiveEnd == null || item.timestamp <= effectiveEnd
            catOk && resultOk && queryOk && startOk && endOk
        }

        val collator = Collator.getInstance(trLocale).apply {
            strength = Collator.PRIMARY
        }

        return when (sortOption) {
            HistorySortOption.DATE_DESC -> filtered.sortedByDescending { it.timestamp }
            HistorySortOption.DATE_ASC -> filtered.sortedBy { it.timestamp }
            HistorySortOption.NAME_ASC -> filtered.sortedWith { a, b ->
                val cmp = collator.compare(a.title, b.title)
                if (cmp != 0) cmp else b.timestamp.compareTo(a.timestamp)
            }
            HistorySortOption.NAME_DESC -> filtered.sortedWith { a, b ->
                val cmp = collator.compare(b.title, a.title)
                if (cmp != 0) cmp else b.timestamp.compareTo(a.timestamp)
            }
            HistorySortOption.CATEGORY_ASC -> filtered.sortedWith { a, b ->
                val cmp = collator.compare(a.category, b.category)
                if (cmp != 0) cmp else b.timestamp.compareTo(a.timestamp)
            }
        }
    }
}

object HistoryParameterExtractor {

    fun mapCalculationToRoute(calc: CalculationEntity): String {
        val lower = (calc.title + " " + calc.category).lowercase(Locale("tr", "TR"))
        return when {
            lower.contains("dişli") || lower.contains("gear") -> "gear"
            lower.contains("redüktör") || lower.contains("reducer") -> "reducer"
            lower.contains("rulman katalog") -> "bearing_catalog"
            lower.contains("keçe") || lower.contains("seal") -> "seal_catalog"
            lower.contains("kasnak") || lower.contains("kayış") || lower.contains("pulley") || lower.contains("belt") -> "pulley_belt"
            lower.contains("rulman") || lower.contains("bearing") -> "bearing"
            lower.contains("tolerans") || lower.contains("iso 286") || lower.contains("fit") -> "tolerance"
            lower.contains("gd&t") || lower.contains("geometrik") -> "gdt"
            lower.contains("kama") -> "keyway"
            lower.contains("kritik devir") -> "critical_speed"
            lower.contains("burulma hesabı") -> "torsion"
            lower.contains("eğilme hesabı") -> "bending"
            lower.contains("mukavemet") || lower.contains("mechanic") || lower.contains("gerilme") || lower.contains("burulma") || lower.contains("eğilme") || lower.contains("mil") || lower.contains("şaft") || lower.contains("atalet") || lower.contains("güç & tork") -> "mechanics"
            lower.contains("malzeme") || lower.contains("material") -> "materials"
            lower.contains("diyagram") || lower.contains("diagram") || lower.contains("faz") -> "diagrams"
            lower.contains("birim") || lower.contains("unit") -> "unit_converter"
            lower.contains("ısı") || lower.contains("sıcaklık") || lower.contains("genleşme") || lower.contains("iletim") || lower.contains("taşınım") -> "heat"
            lower.contains("oransal valf") || lower.contains("kv/cv") || lower.contains("kv / cv") || lower.contains("pnömatik hava") || lower.contains("hava tüketimi") -> "hyd_valve_orifice_sizing"
            lower.contains("silindir") || lower.contains("piston") || lower.contains("cylinder") -> "cylinder"
            lower.contains("pompa") || lower.contains("pump") -> "pump"
            lower.contains("akümülatör") || lower.contains("accumulator") -> "accumulator"
            lower.contains("boru") || lower.contains("pipe") -> "pipe"
            lower.contains("plc giriş") || lower.contains("plc i/o") -> "auto_plc_io"
            lower.contains("4-20 ma") || lower.contains("4–20 ma") -> "auto_4_20_ma"
            lower.contains("0-10 v") || lower.contains("0–10 v") -> "auto_0_10_v"
            lower.contains("pid kontrol") -> "auto_pid_control"
            lower.contains("sensör ölçeklendirme") -> "auto_sensor_scaling"
            lower.contains("motor sürücü") || lower.contains("vfd") -> "auto_motor_drive"
            lower.contains("encoder") -> "auto_encoder_rpm"
            lower.contains("röle ve kontaktör") || lower.contains("kontaktör") -> "auto_relay_contactor"
            lower.contains("endüstriyel haberleşme") || lower.contains("modbus") || lower.contains("profinet") -> "auto_industrial_comm"
            lower.contains("otomasyon zamanlama") -> "auto_timing"
            lower.contains("cnc ve talaşlı imalat") || lower.contains("talaşlı imalat") -> "mfg_machining_cutting"
            lower.contains("kesici takım") || lower.contains("taylor") || lower.contains("iso 1832") -> "mfg_cutting_tools"
            lower.contains("sac işleme") || lower.contains("sac açınım") || lower.contains("abkant") -> "mfg_sheet_bending"
            lower.contains("kaynak mühendisliği") || lower.contains("kaynak dikiş") -> "mfg_welding_strength"
            lower.contains("üretim ve maliyet") || lower.contains("üretim süresi, maliyet") -> "mfg_production_cost"
            lower.contains("mtbf") || lower.contains("mttr") || lower.contains("weibull") || lower.contains("oee") || lower.contains("güvenilirlik") -> "maint_oee_mtbf"
            lower.contains("iso 10816") || lower.contains("crest factor") || lower.contains("bpfo") || lower.contains("bpfi") || lower.contains("fft") || lower.contains("kestirimci") || lower.contains("yağ analizi") -> "maint_vibration_iso10816"
            lower.contains("yağlama") || lower.contains("gres") || lower.contains("ekipman kimlik") -> "maint_lubrication_equipment"
            lower.contains("bakım plan") || lower.contains("periyodik bakım") || lower.contains("kontrol listesi") -> "maint_planning_calendar"
            lower.contains("iş emri") || lower.contains("arıza raporu") -> "maint_reports_workorders"
            lower.contains("statik ve mukavemet") || lower.contains("mesnet tepkisi") || (lower.contains("kiriş") && lower.contains("sehim")) -> "civil_beam_column_statics"
            lower.contains("betonarme") || lower.contains("kolon kesit") || lower.contains("döşeme kalınlığı") -> "civil_concrete_rebar"
            lower.contains("çelik konstrüksiyon") || lower.contains("bulon & kaynak") || lower.contains("ipe ") || lower.contains("hea ") || lower.contains("heb ") || lower.contains("upn ") -> "civil_steel_profile"
            lower.contains("temel ve zemin") || lower.contains("taban basıncı") || lower.contains("kazı") -> "civil_foundation_soil"
            lower.contains("yapı malzemesi ve metraj") || lower.contains("şap") || lower.contains("sıva") -> "civil_materials_quantity"
            lower.contains("elektriksel temel") || lower.contains("ohm") -> "elec_fundamentals"
            lower.contains("kablo kesit") -> "elec_cable_sizing"
            lower.contains("gerilim düşüm") -> "elec_voltage_drop"
            lower.contains("elektrik motoru") -> "elec_motor"
            lower.contains("motor") && lower.contains("redüktör") -> "motor"
            lower.contains("motor") -> "motor"
            lower.contains("üç faz") -> "elec_three_phase"
            lower.contains("transformatör") -> "elec_transformer"
            lower.contains("sigorta") || lower.contains("şalter") -> "elec_breaker_selection"
            else -> "history"
        }
    }

    fun extractPayload(calc: CalculationEntity): HistoryPrefillPayload {
        val route = mapCalculationToRoute(calc)
        val params = linkedMapOf<String, String>()
        val sourceText = "${calc.inputSummary}, ${calc.title}"
        val trLocale = Locale("tr", "TR")

        // Match key=value or key: value pairs
        val keyValueRegex = Regex("([A-Za-zÇĞİÖŞÜçğıöşüΔΩηρβσ_0-9]+)\\s*[=:]\\s*([%°]?\\s*[-+]?[0-9]+(?:[.,][0-9]+)?(?:/[0-9]+)?|[A-Za-z0-9_.-]+)")
        keyValueRegex.findAll(calc.inputSummary).forEach { match ->
            val rawKeyExact = match.groupValues[1].trim()
            val rawKeyLower = rawKeyExact.lowercase(trLocale)
            val rawVal = match.groupValues[2].trim()
                .removePrefix("%")
                .removeSuffix("°")
                .replace(",", ".")
                .trim()
            if (rawKeyExact.isNotEmpty() && rawVal.isNotEmpty()) {
                params[rawKeyExact] = rawVal
                if (rawKeyLower != rawKeyExact) {
                    params.putIfAbsent(rawKeyLower, rawVal)
                }
                if (rawKeyLower == "z" && rawVal.contains("/")) {
                    val parts = rawVal.split("/")
                    if (parts.size == 2) {
                        params["z1"] = parts[0].trim()
                        params["z2"] = parts[1].trim()
                    }
                }
            }
        }

        // Extract Ø50mm or Ø63 style tokens from title/input
        val diaRegex = Regex("Ø\\s*([0-9]+(?:[.,][0-9]+)?)")
        diaRegex.find(sourceText)?.let { m ->
            val dia = m.groupValues[1].replace(",", ".")
            params.putIfAbsent("diameter_hint", dia)
        }

        // Extract bearing code from title like "Rulman: SKF 6205, P=..."
        if (route == "bearing") {
            val codeMatch = Regex("Rulman:\\s*([^,]+)").find(calc.title)
            codeMatch?.groupValues?.getOrNull(1)?.trim()?.let { code ->
                params["bearing_code"] = code
            }
        }

        val lowerTitle = calc.title.lowercase(trLocale)
        val isHelical = lowerTitle.contains("helisel") || params.containsKey("mn") || params.containsKey("β")
        val mechTab = when {
            lowerTitle.contains("burulma hesabı") || route == "torsion" -> 6
            lowerTitle.contains("eğilme hesabı") || route == "bending" -> 7
            lowerTitle.contains("burulma") || lowerTitle.contains("eğilme") || params.containsKey("mb") || params.containsKey("t") -> 1
            lowerTitle.contains("atalet") || params.containsKey("ix") -> 2
            lowerTitle.contains("güç") && lowerTitle.contains("tork") -> 3
            lowerTitle.contains("kama") || route == "keyway" -> 4
            lowerTitle.contains("kritik devir") || route == "critical_speed" -> 5
            else -> 0
        }

        return HistoryPrefillPayload(
            sourceCalculationId = calc.id,
            route = route,
            title = calc.title,
            category = calc.category,
            params = params,
            rawInputSummary = calc.inputSummary,
            isHelicalHint = isHelical,
            mechanicsTabHint = mechTab
        )
    }
}

data class BackupFileInfo(
    val file: File,
    val fileName: String,
    val sizeBytes: Long,
    val createdAtMillis: Long,
    val recordCount: Int,
    val checksumShort: String
)

data class VerifiedBackupData(
    val version: Int,
    val createdAtMillis: Long,
    val checksumSha256: String,
    val records: List<CalculationEntity>
)

object HistoryBackupManager {
    private const val BACKUP_FORMAT_ID = "kaplan_history_backup"
    private const val BACKUP_VERSION = 1
    private const val BACKUP_DIR_NAME = "history_backups"

    fun computeRecordsSha256(recordsArray: JSONArray): String {
        val canonical = buildString {
            for (i in 0 until recordsArray.length()) {
                val obj = recordsArray.getJSONObject(i)
                append(obj.optString("title"))
                append('|')
                append(obj.optString("category"))
                append('|')
                append(obj.optString("inputSummary"))
                append('|')
                append(obj.optString("resultSummary"))
                append('|')
                append(obj.optString("formulaUsed"))
                append('|')
                append(obj.optString("calculationSteps"))
                append('|')
                append(obj.optLong("timestamp"))
                append('|')
                append(obj.optBoolean("isFavorite"))
                append('\n')
            }
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun createBackupJson(
        records: List<CalculationEntity>,
        createdAtMillis: Long = System.currentTimeMillis()
    ): Pair<String, String> {
        val recordsArray = JSONArray()
        records.forEach { entity ->
            val obj = JSONObject().apply {
                put("id", entity.id)
                put("title", entity.title)
                put("category", entity.category)
                put("inputSummary", entity.inputSummary)
                put("resultSummary", entity.resultSummary)
                put("formulaUsed", entity.formulaUsed)
                put("calculationSteps", entity.calculationSteps)
                put("timestamp", entity.timestamp)
                put("isFavorite", entity.isFavorite)
            }
            recordsArray.put(obj)
        }
        val checksum = computeRecordsSha256(recordsArray)
        val root = JSONObject().apply {
            put("format", BACKUP_FORMAT_ID)
            put("version", BACKUP_VERSION)
            put("createdAt", createdAtMillis)
            put("recordCount", records.size)
            put("checksumSha256", checksum)
            put("records", recordsArray)
        }
        return root.toString(2) to checksum
    }

    fun parseAndVerifyBackup(rawJson: String): Result<VerifiedBackupData> {
        return runCatching {
            require(rawJson.isNotBlank()) { "Yedek dosyası boş." }
            val root = JSONObject(rawJson)
            val format = root.optString("format", "")
            require(format == BACKUP_FORMAT_ID) { "Geçersiz yedek dosya biçimi." }
            val version = root.optInt("version", -1)
            require(version == BACKUP_VERSION) { "Desteklenmeyen yedek sürümü: $version" }
            val expectedCount = root.optInt("recordCount", -1)
            val expectedSha = root.optString("checksumSha256", "")
            val createdAt = root.optLong("createdAt", 0L)
            val recordsArray = root.optJSONArray("records")
                ?: throw IllegalArgumentException("Yedek dosyasında kayıt listesi bulunamadı.")

            require(expectedCount == recordsArray.length()) {
                "Kayıt sayısı uyuşmuyor (Beklenen: $expectedCount, Bulunan: ${recordsArray.length()})."
            }

            val actualSha = computeRecordsSha256(recordsArray)
            require(expectedSha.isNotBlank() && actualSha.equals(expectedSha, ignoreCase = true)) {
                "Veri bütünlüğü doğrulaması (SHA-256) başarısız. Dosya bozulmuş veya değiştirilmiş olabilir."
            }

            val parsedRecords = buildList {
                for (i in 0 until recordsArray.length()) {
                    val obj = recordsArray.getJSONObject(i)
                    val title = obj.optString("title", "").trim()
                    val category = obj.optString("category", "").trim()
                    val timestamp = obj.optLong("timestamp", 0L)
                    require(title.isNotEmpty() && category.isNotEmpty() && timestamp > 0L) {
                        "Yedek içinde bozuk kayıt tespit edildi (sıra: ${i + 1})."
                    }
                    add(
                        CalculationEntity(
                            id = 0L,
                            title = title,
                            category = category,
                            inputSummary = obj.optString("inputSummary", ""),
                            resultSummary = obj.optString("resultSummary", ""),
                            formulaUsed = obj.optString("formulaUsed", ""),
                            calculationSteps = obj.optString("calculationSteps", ""),
                            timestamp = timestamp,
                            isFavorite = obj.optBoolean("isFavorite", false)
                        )
                    )
                }
            }

            VerifiedBackupData(
                version = version,
                createdAtMillis = createdAt,
                checksumSha256 = actualSha,
                records = parsedRecords
            )
        }
    }

    fun getBackupDirectory(context: Context): File {
        val dir = File(context.filesDir, BACKUP_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun writeBackupToAppStorage(
        context: Context,
        records: List<CalculationEntity>
    ): Result<BackupFileInfo> {
        return runCatching {
            val now = System.currentTimeMillis()
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(now))
            val file = File(getBackupDirectory(context), "kaplan_history_backup_$stamp.json")
            val (json, sha) = createBackupJson(records, now)
            file.writeText(json, Charsets.UTF_8)
            BackupFileInfo(
                file = file,
                fileName = file.name,
                sizeBytes = file.length(),
                createdAtMillis = now,
                recordCount = records.size,
                checksumShort = sha.take(12)
            )
        }
    }

    fun writeBackupToUri(
        context: Context,
        uri: Uri,
        records: List<CalculationEntity>
    ): Result<String> {
        return runCatching {
            val (json, sha) = createBackupJson(records)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: throw IllegalStateException("Dosya yazma akışı açılamadı.")
            sha.take(12)
        }
    }

    fun readAndVerifyBackupFromUri(context: Context, uri: Uri): Result<VerifiedBackupData> {
        return runCatching {
            val content = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: throw IllegalStateException("Yedek dosyası okunamadı.")
            parseAndVerifyBackup(content).getOrThrow()
        }
    }

    fun readAndVerifyBackupFromFile(file: File): Result<VerifiedBackupData> {
        return runCatching {
            require(file.exists() && file.canRead()) { "Yedek dosyası bulunamadı." }
            parseAndVerifyBackup(file.readText(Charsets.UTF_8)).getOrThrow()
        }
    }

    fun listLocalBackupFiles(context: Context): List<BackupFileInfo> {
        val dir = getBackupDirectory(context)
        val files = dir.listFiles { f -> f.isFile && f.extension.equals("json", ignoreCase = true) }
            ?: return emptyList()
        return files.sortedByDescending { it.lastModified() }.mapNotNull { file ->
            val verified = readAndVerifyBackupFromFile(file).getOrNull()
            if (verified != null) {
                BackupFileInfo(
                    file = file,
                    fileName = file.name,
                    sizeBytes = file.length(),
                    createdAtMillis = verified.createdAtMillis.takeIf { it > 0L } ?: file.lastModified(),
                    recordCount = verified.records.size,
                    checksumShort = verified.checksumSha256.take(12)
                )
            } else {
                null
            }
        }
    }

    fun shareBackupFile(context: Context, file: File): Result<Unit> {
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Kaplan Mekanik Pro - Hesaplama Geçmişi Yedeği")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Yedeği Paylaş"))
        }
    }

    fun calculateActualStorageLabel(context: Context): String {
        val dbFile = context.getDatabasePath("kaplan_mekanik_db")
        val dbWal = File("${dbFile.absolutePath}-wal")
        val dbShm = File("${dbFile.absolutePath}-shm")
        val backupDir = getBackupDirectory(context)
        val reportsDir = File(context.filesDir, "reports")

        var totalBytes = 0L
        if (dbFile.exists()) totalBytes += dbFile.length()
        if (dbWal.exists()) totalBytes += dbWal.length()
        if (dbShm.exists()) totalBytes += dbShm.length()
        backupDir.listFiles()?.forEach { if (it.isFile) totalBytes += it.length() }
        reportsDir.listFiles()?.forEach { if (it.isFile) totalBytes += it.length() }

        return when {
            totalBytes <= 0L -> "0 KB"
            totalBytes < 1024L * 1024L -> String.format(Locale.US, "%.0f KB", (totalBytes / 1024.0).coerceAtLeast(1.0))
            else -> String.format(Locale.US, "%.2f MB", totalBytes / (1024.0 * 1024.0))
        }
    }
}
