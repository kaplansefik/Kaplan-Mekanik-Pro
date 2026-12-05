package com.example.data.repository

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.db.BearingCatalogEntity
import com.example.data.db.CalculationDao
import com.example.data.db.CalculationEntity
import com.example.data.db.FavoriteDao
import com.example.data.db.FavoriteEntity
import com.example.data.db.SealCatalogDao
import com.example.data.db.SealCatalogEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

val LocalFavoriteRepository = staticCompositionLocalOf<FavoriteRepository?> { null }

object FavoriteKeyBuilder {

    fun forBearing(manufacturer: String, code: String): String {
        return "BEARING|${manufacturer.trim().uppercase()}|${code.trim().uppercase()}"
    }

    fun forSeal(manufacturer: String, code: String): String {
        return "SEAL|${manufacturer.trim().uppercase()}|${code.trim().uppercase()}"
    }

    fun forCalculation(moduleKey: String, title: String, inputSummary: String): String {
        val cleanModule = moduleKey.trim().lowercase()
        val cleanTitle = title.trim().lowercase()
        val cleanInput = inputSummary.trim().lowercase()
        return "CALC|$cleanModule|$cleanTitle|$cleanInput"
    }

    fun inferModuleKey(title: String, category: String): String {
        val combined = "$title $category".lowercase()
        return when {
            combined.contains("plc giriş") || combined.contains("plc i/o") -> "auto_plc_io"
            combined.contains("4-20 ma") || combined.contains("4–20 ma") -> "auto_4_20_ma"
            combined.contains("0-10 v") || combined.contains("0–10 v") -> "auto_0_10_v"
            combined.contains("pid kontrol") -> "auto_pid_control"
            combined.contains("sensör ölçeklendirme") -> "auto_sensor_scaling"
            combined.contains("motor sürücü") || combined.contains("vfd") -> "auto_motor_drive"
            combined.contains("encoder") -> "auto_encoder_rpm"
            combined.contains("röle ve kontaktör") || combined.contains("kontaktör") -> "auto_relay_contactor"
            combined.contains("endüstriyel haberleşme") || combined.contains("modbus") || combined.contains("profinet") -> "auto_industrial_comm"
            combined.contains("otomasyon zamanlama") -> "auto_timing"
            combined.contains("cnc ve talaşlı imalat") || combined.contains("talaşlı imalat") -> "mfg_machining_cutting"
            combined.contains("kesici takım") || combined.contains("taylor") || combined.contains("iso 1832") -> "mfg_cutting_tools"
            combined.contains("sac işleme") || combined.contains("sac açınım") || combined.contains("abkant") -> "mfg_sheet_bending"
            combined.contains("kaynak mühendisliği") || combined.contains("kaynak dikiş") -> "mfg_welding_strength"
            combined.contains("üretim ve maliyet") || combined.contains("üretim süresi, maliyet") -> "mfg_production_cost"
            combined.contains("mtbf") || combined.contains("mttr") || combined.contains("weibull") || combined.contains("oee") || combined.contains("güvenilirlik analizi") -> "maint_oee_mtbf"
            combined.contains("iso 10816") || combined.contains("crest factor") || combined.contains("bpfo") || combined.contains("bpfi") || combined.contains("fft spektrum") || combined.contains("kestirimci bakım") || combined.contains("yağ analizi") -> "maint_vibration_iso10816"
            combined.contains("yağlama") || combined.contains("gres") || combined.contains("ekipman kimlik") -> "maint_lubrication_equipment"
            combined.contains("bakım plan") || combined.contains("periyodik bakım") || combined.contains("kontrol listesi") -> "maint_planning_calendar"
            combined.contains("iş emri") || combined.contains("arıza raporu") || combined.contains("bakım raporları") -> "maint_reports_workorders"
            combined.contains("statik ve mukavemet") || combined.contains("kiriş") && combined.contains("sehim") -> "civil_beam_column_statics"
            combined.contains("betonarme") || combined.contains("donatı") || combined.contains("döşeme kalınlığı") -> "civil_concrete_rebar"
            combined.contains("çelik konstrüksiyon") || combined.contains("ipe") || combined.contains("hea") || combined.contains("heb") || combined.contains("upn") || combined.contains("bulon") -> "civil_steel_profile"
            combined.contains("temel ve zemin") || combined.contains("taban basıncı") || combined.contains("zemin emniyet") -> "civil_foundation_soil"
            combined.contains("yapı malzemesi ve metraj") || combined.contains("kalıp") && combined.contains("metraj") -> "civil_materials_quantity"
            combined.contains("kablo kesit") -> "elec_cable_sizing"
            combined.contains("gerilim düşüm") -> "elec_voltage_drop"
            combined.contains("transformatör") -> "elec_transformer"
            combined.contains("sigorta") || combined.contains("şalter") -> "elec_breaker_selection"
            combined.contains("kompanzasyon") || combined.contains("güç faktör") -> "elec_power_factor"
            combined.contains("üç faz") -> "elec_three_phase"
            combined.contains("elektriksel temel") || combined.contains("ohm") -> "elec_fundamentals"
            combined.contains("elektriksel güç") -> "elec_power_energy"
            combined.contains("direnç ve devre") -> "elec_resistor_circuit"
            combined.contains("elektrik motoru") -> "elec_motor"
            combined.contains("kama") || combined.contains("din 6885") -> "keyway"
            category.lowercase().contains("dişli") || title.lowercase().contains("dişli") -> "gear"
            category.lowercase().contains("redüktör") || title.lowercase().contains("redüktör") -> "reducer"
            category.lowercase().contains("rulman katalog") -> "bearing_catalog"
            category.lowercase().contains("rulman") -> "bearing"
            category.lowercase().contains("keçe") || category.lowercase().contains("seal") -> "seal_catalog"
            category.lowercase().contains("kasnak") || category.lowercase().contains("kayış") -> "pulley_belt"
            combined.contains("eğilme hesabı") -> "bending"
            category.lowercase().contains("mukavemet") -> "mechanics"
            category.lowercase().contains("tolerans") || category.lowercase().contains("iso 286") -> "tolerance"
            combined.contains("oransal valf") || combined.contains("kv/cv") || combined.contains("kv / cv") || combined.contains("pnömatik hava") || combined.contains("hava tüketimi") || combined.contains("hyd_valve_orifice_sizing") -> "hyd_valve_orifice_sizing"
            category.lowercase().contains("silindir") || category.lowercase().contains("hidrolik") -> "cylinder"
            category.lowercase().contains("pompa") -> "pump"
            category.lowercase().contains("akümülatör") -> "accumulator"
            category.lowercase().contains("boru") -> "pipe"
            category.lowercase().contains("motor") -> "motor"
            category.lowercase().contains("ortak teknik") || title.lowercase().contains("enterpolasyon") || title.lowercase().contains("ağırlıklı ortalama") || title.lowercase().contains("birim ağırlık") || title.lowercase().contains("2d geometri") || title.lowercase().contains("3d hacim") || title.lowercase().contains("emniyet katsayısı") || title.lowercase().contains("tolerans farkı") -> "shared_technical_calcs"
            category.lowercase().contains("proje paketi") || title.lowercase().contains("çoklu rapor") -> "shared_formula_audit_pack"
            category.lowercase().contains("sıcaklık") || category.lowercase().contains("ısı") -> "heat"
            else -> category.trim().lowercase().ifBlank { "calculation" }
        }
    }

    fun itemTypeForModuleKey(moduleKey: String, fallbackCategory: String = ""): String {
        return when (moduleKey.lowercase()) {
            "auto_plc_io" -> "PLC Giriş / Çıkış Hesaplama"
            "auto_4_20_ma" -> "4-20 mA Sinyal Hesaplama"
            "auto_0_10_v" -> "0-10 V Sinyal Hesaplama"
            "auto_pid_control" -> "PID Kontrol Hesaplama"
            "auto_sensor_scaling" -> "Sensör Ölçeklendirme"
            "auto_motor_drive" -> "Motor Sürücü (VFD) Hesaplama"
            "auto_encoder_rpm" -> "Encoder ve Devir Hesaplama"
            "auto_relay_contactor" -> "Röle ve Kontaktör Seçim Yardımcısı"
            "auto_industrial_comm" -> "Endüstriyel Haberleşme Araçları"
            "auto_timing" -> "Otomasyon Zamanlama Hesaplama"
            "mfg_machining_cutting" -> "CNC ve Talaşlı İmalat"
            "mfg_cutting_tools" -> "Kesici Takım ve Takım Seçimi"
            "mfg_sheet_bending" -> "Sac İşleme ve Büküm"
            "mfg_welding_strength" -> "Kaynak Mühendisliği"
            "mfg_production_cost" -> "Üretim ve Maliyet Hesaplama"
            "maint_oee_mtbf" -> "Arıza, Güvenilirlik, Weibull & OEE"
            "maint_vibration_iso10816" -> "Kestirimci Bakım & Titreşim Analizi"
            "maint_lubrication_equipment" -> "Yağlama ve Ekipman Takibi"
            "maint_planning_calendar" -> "Bakım Planlama & Kontrol Listeleri"
            "maint_reports_workorders" -> "Bakım Raporları & İş Emirleri"
            "civil_beam_column_statics" -> "Statik ve Mukavemet Hesaplamaları"
            "civil_concrete_rebar" -> "Betonarme Hesaplamaları"
            "civil_steel_profile" -> "Çelik Konstrüksiyon & Profil Kataloğu"
            "civil_foundation_soil" -> "Temel ve Zemin Hesaplamaları"
            "civil_materials_quantity" -> "Yapı Malzemesi ve Metraj"
            "elec_fundamentals" -> "Elektriksel Temel Hesaplama"
            "elec_cable_sizing" -> "Kablo Kesiti Hesaplama"
            "elec_voltage_drop" -> "Gerilim Düşümü Hesaplama"
            "elec_motor" -> "Elektrik Motoru Hesaplama"
            "elec_three_phase" -> "Üç Fazlı Sistem Hesaplama"
            "elec_transformer" -> "Transformatör Hesaplama"
            "elec_breaker_selection" -> "Sigorta ve Şalter Seçimi"
            "elec_power_factor" -> "Güç Faktörü ve Kompanzasyon"
            "elec_power_energy" -> "Elektriksel Güç ve Enerji"
            "elec_resistor_circuit" -> "Direnç ve Devre Hesaplama"
            "bearing_catalog" -> "Rulman Kataloğu"
            "seal_catalog" -> "Keçe Kataloğu"
            "gear" -> "Dişli Hesaplama"
            "reducer" -> "Redüktör Hesaplama"
            "bearing" -> "Rulman Hesaplama"
            "mechanics" -> "Mil ve Şaft Hesaplama"
            "bending" -> "Eğilme Hesaplama"
            "keyway" -> "Kama Hesaplama"
            "pulley_belt" -> "Kasnak ve Kayış Hesaplama"
            "tolerance" -> "Tolerans Hesaplama"
            "cylinder" -> "Silindir Hesaplama"
            "pump" -> "Pompa Hesaplama"
            "accumulator" -> "Akümülatör Hesaplama"
            "pipe" -> "Boru Hesaplama"
            "hyd_valve_orifice_sizing" -> "Oransal Valf (Kv/Cv) & Pnömatik Hava Tüketimi"
            "motor" -> "Motor Hesaplama"
            "heat" -> "Isı & Sıcaklık Hesaplama"
            "shared_technical_calcs" -> "Ortak Teknik Hesaplama"
            "shared_formula_audit_pack" -> "Proje Rapor Paketi"
            else -> if (fallbackCategory.isNotBlank()) "${fallbackCategory.trim()} Hesaplama" else "Mühendislik Hesaplaması"
        }
    }
}

class FavoriteRepository(
    private val favoriteDao: FavoriteDao,
    private val calculationDao: CalculationDao? = null,
    private val sealCatalogDao: SealCatalogDao? = null,
    autoSync: Boolean = true
) {
    private val writeMutex = Mutex()

    private val initialSyncJob: Job? = if (autoSync) {
        CoroutineScope(Dispatchers.IO).launch {
            syncLegacyFavoritesSafe()
        }
    } else {
        null
    }

    val allFavorites: Flow<List<FavoriteEntity>> = favoriteDao.getAllFavorites()

    val favoriteUniqueKeys: Flow<Set<String>> = favoriteDao.getAllUniqueKeys().map { it.toSet() }

    fun getFavoritesByModule(moduleKey: String): Flow<List<FavoriteEntity>> =
        favoriteDao.getFavoritesByModule(moduleKey)

    suspend fun awaitInitialSync() {
        initialSyncJob?.join()
    }

    /**
     * Synchronizes any pre-existing favorites stored inside `calculations.isFavorite = 1`
     * or `seal_catalog.isFavorite = 1` without overwriting or duplicating user favorites.
     */
    suspend fun syncLegacyFavoritesSafe(): Result<Unit> = runCatchingDb {
        writeMutex.withLock {
            val favCalcs = calculationDao?.getFavoriteCalculationsSnapshot().orEmpty()
            for (calc in favCalcs) {
                val moduleKey = FavoriteKeyBuilder.inferModuleKey(calc.title, calc.category)
                val uniqueKey = FavoriteKeyBuilder.forCalculation(moduleKey, calc.title, calc.inputSummary)
                favoriteDao.insertIgnore(
                    FavoriteEntity(
                        uniqueKey = uniqueKey,
                        itemType = FavoriteKeyBuilder.itemTypeForModuleKey(moduleKey, calc.category),
                        moduleKey = moduleKey,
                        title = calc.title,
                        subtitle = calc.resultSummary,
                        sourceCalculationId = calc.id,
                        createdAt = calc.timestamp
                    )
                )
            }

            val favSeals = sealCatalogDao?.getFavoriteSealsSnapshot().orEmpty()
            for (seal in favSeals) {
                val uniqueKey = FavoriteKeyBuilder.forSeal(seal.manufacturer, seal.code)
                favoriteDao.insertIgnore(
                    FavoriteEntity(
                        uniqueKey = uniqueKey,
                        itemType = "Keçe Kataloğu",
                        moduleKey = "seal_catalog",
                        title = "${seal.manufacturer} ${seal.code}",
                        subtitle = buildSealSubtitle(seal),
                        targetCode = seal.code,
                        targetManufacturer = seal.manufacturer,
                        createdAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    /**
     * Inserts a favorite entity safely without duplicates.
     * Returns true if inserted, false if it already existed.
     */
    suspend fun addFavoriteIfAbsent(entity: FavoriteEntity): Result<Boolean> = runCatchingDb {
        writeMutex.withLock {
            val insertedId = favoriteDao.insertIgnore(entity)
            insertedId != -1L
        }
    }

    suspend fun toggleBookmark(
        uniqueKey: String,
        itemType: String,
        moduleKey: String,
        title: String,
        subtitle: String
    ): Result<Boolean> = runCatchingDb {
        writeMutex.withLock {
            val exists = favoriteDao.existsByUniqueKey(uniqueKey)
            if (exists) {
                favoriteDao.deleteByUniqueKey(uniqueKey)
                false
            } else {
                favoriteDao.insertIgnore(
                    FavoriteEntity(
                        uniqueKey = uniqueKey,
                        itemType = itemType,
                        moduleKey = moduleKey,
                        title = title,
                        subtitle = subtitle,
                        createdAt = System.currentTimeMillis()
                    )
                )
                true
            }
        }
    }

    suspend fun toggleBearingFavorite(bearing: BearingCatalogEntity): Result<Boolean> = runCatchingDb {
        writeMutex.withLock {
            val key = FavoriteKeyBuilder.forBearing(bearing.manufacturer, bearing.code)
            val exists = favoriteDao.existsByUniqueKey(key)
            if (exists) {
                favoriteDao.deleteByUniqueKey(key)
                false
            } else {
                val bStr = if (bearing.widthMm % 1.0 == 0.0) bearing.widthMm.toInt().toString() else bearing.widthMm.toString()
                favoriteDao.insertIgnore(
                    FavoriteEntity(
                        uniqueKey = key,
                        itemType = "Rulman Kataloğu",
                        moduleKey = "bearing_catalog",
                        title = "${bearing.manufacturer} ${bearing.code}",
                        subtitle = "${bearing.innerDiameterMm.toInt()}×${bearing.outerDiameterMm.toInt()}×$bStr mm • ${bearing.category} • C=${bearing.dynamicRatingC_kN} kN",
                        targetCode = bearing.code,
                        targetManufacturer = bearing.manufacturer,
                        createdAt = System.currentTimeMillis()
                    )
                )
                true
            }
        }
    }

    suspend fun addBearingFavorite(bearing: BearingCatalogEntity): Result<Boolean> = runCatchingDb {
        writeMutex.withLock {
            val key = FavoriteKeyBuilder.forBearing(bearing.manufacturer, bearing.code)
            val bStr = if (bearing.widthMm % 1.0 == 0.0) bearing.widthMm.toInt().toString() else bearing.widthMm.toString()
            val rowId = favoriteDao.insertIgnore(
                FavoriteEntity(
                    uniqueKey = key,
                    itemType = "Rulman Kataloğu",
                    moduleKey = "bearing_catalog",
                    title = "${bearing.manufacturer} ${bearing.code}",
                    subtitle = "${bearing.innerDiameterMm.toInt()}×${bearing.outerDiameterMm.toInt()}×$bStr mm • ${bearing.category} • C=${bearing.dynamicRatingC_kN} kN",
                    targetCode = bearing.code,
                    targetManufacturer = bearing.manufacturer,
                    createdAt = System.currentTimeMillis()
                )
            )
            rowId != -1L
        }
    }

    suspend fun toggleSealFavorite(seal: SealCatalogEntity): Result<Boolean> = runCatchingDb {
        writeMutex.withLock {
            val key = FavoriteKeyBuilder.forSeal(seal.manufacturer, seal.code)
            val existsInFavTable = favoriteDao.existsByUniqueKey(key)
            val nowFavorite = !existsInFavTable
            sealCatalogDao?.setFavorite(seal.id, nowFavorite)
            if (nowFavorite) {
                favoriteDao.insertIgnore(
                    FavoriteEntity(
                        uniqueKey = key,
                        itemType = "Keçe Kataloğu",
                        moduleKey = "seal_catalog",
                        title = "${seal.manufacturer} ${seal.code}",
                        subtitle = buildSealSubtitle(seal),
                        targetCode = seal.code,
                        targetManufacturer = seal.manufacturer,
                        createdAt = System.currentTimeMillis()
                    )
                )
            } else {
                favoriteDao.deleteByUniqueKey(key)
            }
            nowFavorite
        }
    }

    suspend fun addSealFavorite(seal: SealCatalogEntity): Result<Boolean> = runCatchingDb {
        writeMutex.withLock {
            val key = FavoriteKeyBuilder.forSeal(seal.manufacturer, seal.code)
            sealCatalogDao?.setFavorite(seal.id, true)
            val rowId = favoriteDao.insertIgnore(
                FavoriteEntity(
                    uniqueKey = key,
                    itemType = "Keçe Kataloğu",
                    moduleKey = "seal_catalog",
                    title = "${seal.manufacturer} ${seal.code}",
                    subtitle = buildSealSubtitle(seal),
                    targetCode = seal.code,
                    targetManufacturer = seal.manufacturer,
                    createdAt = System.currentTimeMillis()
                )
            )
            rowId != -1L
        }
    }

    /**
     * Toggles a calculation favorite from any calculator screen or history screen.
     * Prevents duplicate entries in both `calculations` and `favorites` tables.
     */
    suspend fun toggleCalculationFavorite(
        calculation: CalculationEntity,
        explicitModuleKey: String? = null,
        explicitItemType: String? = null
    ): Result<Boolean> = runCatchingDb {
        writeMutex.withLock {
            val moduleKey = explicitModuleKey ?: FavoriteKeyBuilder.inferModuleKey(calculation.title, calculation.category)
            val itemType = explicitItemType ?: FavoriteKeyBuilder.itemTypeForModuleKey(moduleKey, calculation.category)
            val key = FavoriteKeyBuilder.forCalculation(moduleKey, calculation.title, calculation.inputSummary)

            val existingFavById = if (calculation.id > 0L) favoriteDao.getByCalculationId(calculation.id) else null
            val existingFavByKey = favoriteDao.getByUniqueKey(key)
            val currentlyFavorited = existingFavById != null || existingFavByKey != null

            if (currentlyFavorited) {
                existingFavById?.let { favoriteDao.deleteById(it.id) }
                existingFavByKey?.let { favoriteDao.deleteById(it.id) }
                if (calculation.id > 0L) {
                    calculationDao?.updateFavorite(calculation.id, false)
                }
                existingFavByKey?.sourceCalculationId?.let { cid ->
                    calculationDao?.updateFavorite(cid, false)
                }
                false
            } else {
                val calcId = ensureCalculationPersisted(calculation, isFavorite = true)
                favoriteDao.insertIgnore(
                    FavoriteEntity(
                        uniqueKey = key,
                        itemType = itemType,
                        moduleKey = moduleKey,
                        title = calculation.title,
                        subtitle = calculation.resultSummary,
                        sourceCalculationId = calcId,
                        createdAt = System.currentTimeMillis()
                    )
                )
                true
            }
        }
    }

    suspend fun addCalculationFavorite(
        calculation: CalculationEntity,
        explicitModuleKey: String? = null,
        explicitItemType: String? = null
    ): Result<Boolean> = runCatchingDb {
        writeMutex.withLock {
            val moduleKey = explicitModuleKey ?: FavoriteKeyBuilder.inferModuleKey(calculation.title, calculation.category)
            val itemType = explicitItemType ?: FavoriteKeyBuilder.itemTypeForModuleKey(moduleKey, calculation.category)
            val key = FavoriteKeyBuilder.forCalculation(moduleKey, calculation.title, calculation.inputSummary)
            val calcId = ensureCalculationPersisted(calculation, isFavorite = true)
            val rowId = favoriteDao.insertIgnore(
                FavoriteEntity(
                    uniqueKey = key,
                    itemType = itemType,
                    moduleKey = moduleKey,
                    title = calculation.title,
                    subtitle = calculation.resultSummary,
                    sourceCalculationId = calcId,
                    createdAt = System.currentTimeMillis()
                )
            )
            rowId != -1L
        }
    }

    suspend fun removeFavorite(favorite: FavoriteEntity): Result<Unit> = runCatchingDb {
        writeMutex.withLock {
            favoriteDao.deleteById(favorite.id)
            if (favorite.sourceCalculationId != null) {
                calculationDao?.updateFavorite(favorite.sourceCalculationId, false)
            }
            if (favorite.moduleKey == "seal_catalog" && !favorite.targetCode.isNullOrBlank()) {
                val seal = if (!favorite.targetManufacturer.isNullOrBlank()) {
                    sealCatalogDao?.getByManufacturerAndCode(favorite.targetManufacturer, favorite.targetCode)
                        ?: sealCatalogDao?.getByCode(favorite.targetCode)
                } else {
                    sealCatalogDao?.getByCode(favorite.targetCode)
                }
                if (seal != null) {
                    sealCatalogDao?.setFavorite(seal.id, false)
                }
            }
        }
    }

    suspend fun isFavorite(uniqueKey: String): Boolean {
        return try {
            favoriteDao.existsByUniqueKey(uniqueKey)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            false
        }
    }

    private suspend fun ensureCalculationPersisted(
        calculation: CalculationEntity,
        isFavorite: Boolean
    ): Long? {
        val dao = calculationDao ?: return if (calculation.id > 0L) calculation.id else null
        if (calculation.id > 0L) {
            dao.updateFavorite(calculation.id, isFavorite)
            return calculation.id
        }
        val existing = dao.findExistingCalculation(
            title = calculation.title,
            category = calculation.category,
            inputSummary = calculation.inputSummary
        )
        return if (existing != null) {
            dao.updateFavorite(existing.id, isFavorite)
            existing.id
        } else {
            dao.insertCalculation(
                calculation.copy(
                    id = 0,
                    isFavorite = isFavorite,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    private fun buildSealSubtitle(seal: SealCatalogEntity): String {
        val dStr = if (seal.innerDiameterMm % 1.0 == 0.0) seal.innerDiameterMm.toInt().toString() else seal.innerDiameterMm.toString()
        val odStr = if (seal.outerDiameterMm % 1.0 == 0.0) seal.outerDiameterMm.toInt().toString() else seal.outerDiameterMm.toString()
        val bStr = if (seal.widthMm % 1.0 == 0.0) seal.widthMm.toInt().toString() else seal.widthMm.toString()
        return "$dStr×$odStr×$bStr mm • ${seal.material} • ${seal.sealType}"
    }

    private suspend inline fun <T> runCatchingDb(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }
}
