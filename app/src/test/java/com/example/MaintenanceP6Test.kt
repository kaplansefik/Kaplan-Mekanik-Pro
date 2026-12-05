package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.CalculationEntity
import com.example.data.db.MaintenanceEquipmentEntity
import com.example.data.db.MaintenanceMeasurementEntity
import com.example.data.db.MaintenancePlanEntity
import com.example.data.db.MaintenanceWorkOrderEntity
import com.example.data.db.SealDatabase
import com.example.data.membership.FreeAccessRegistry
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.MaintenanceRepository
import com.example.data.repository.NoteRepository
import com.example.domain.maintenance.ContaminationCondition
import com.example.domain.maintenance.IsoMachineGroup
import com.example.domain.maintenance.LubricationBearingType
import com.example.domain.maintenance.LubricationEquipmentCalculator
import com.example.domain.maintenance.MachineSupportType
import com.example.domain.maintenance.MaintenanceNotificationHelper
import com.example.domain.maintenance.MaintenancePeriodType
import com.example.domain.maintenance.MaintenanceReminderReceiver
import com.example.domain.maintenance.MaintenanceScheduleCalculator
import com.example.domain.maintenance.MaintenanceSparePartItem
import com.example.domain.maintenance.MaintenanceSparePartsCodec
import com.example.domain.maintenance.PredictiveMaintenanceCalculator
import com.example.domain.maintenance.ReliabilityWeibullOeeCalculator
import com.example.domain.maintenance.WeibullParameterMode
import com.example.domain.pdf.PdfReportGenerator
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringResultOrigin
import com.example.domain.platform.EngineeringUnitSystem
import com.example.domain.platform.ModuleAvailabilityStatus
import com.example.domain.platform.PlatformModuleRegistry
import com.example.domain.platform.StandardVerificationStatus
import com.example.domain.platform.TechnicalStandardsRegistry
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.maintenance.MaintenanceToolRoute
import com.example.ui.screens.maintenance.MaintenanceToolScreen
import com.example.ui.theme.KaplanMekanikTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1000dp-h1300dp-xxhdpi")
class MaintenanceP6Test {

    private val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var noteRepo: NoteRepository
    private lateinit var maintRepo: MaintenanceRepository
    private lateinit var favoriteRepo: FavoriteRepository

    private val dbLifecycleRule = object : ExternalResource() {
        override fun before() {
            context = ApplicationProvider.getApplicationContext()
            appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            sealDb = Room.inMemoryDatabaseBuilder(context, SealDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            calcRepo = CalculationRepository(appDb.calculationDao())
            noteRepo = NoteRepository(appDb.noteDao())
            maintRepo = MaintenanceRepository(appDb.maintenanceDao())
            favoriteRepo = FavoriteRepository(
                favoriteDao = appDb.favoriteDao(),
                calculationDao = appDb.calculationDao(),
                sealCatalogDao = sealDb.sealCatalogDao(),
                autoSync = false
            )
        }

        override fun after() {
            if (::appDb.isInitialized) appDb.close()
            if (::sealDb.isInitialized) sealDb.close()
        }
    }

    @get:Rule
    val testRules: TestRule = RuleChain.outerRule(dbLifecycleRule).around(composeRule)

    @Before
    fun setup() = Unit

    @After
    fun teardown() = Unit

    @Test
    fun `01 reliability mtbf mttr mttf availability failure rate and weibull match formulas`() {
        val res = ReliabilityWeibullOeeCalculator.calculateReliabilityAndWeibull(
            ReliabilityWeibullOeeCalculator.ReliabilityRequest(
                operatingHours = 2400.0,
                failureCount = 4,
                totalRepairHours = 12.0,
                plannedProductionHours = 2500.0,
                nonRepairableUnitsCount = 10,
                nonRepairableTotalHours = 8500.0,
                missionTimeHours = 500.0,
                weibullBeta = 2.0,
                weibullEtaHours = 1000.0
            )
        )
        assertTrue(res.isValid)
        val mtbf = res.results.first { it.key == "mtbf" }.numericValue!!
        val mttr = res.results.first { it.key == "mttr" }.numericValue!!
        val mttf = res.results.first { it.key == "mttf" }.numericValue!!
        val lambda = res.results.first { it.key == "lambda" }.numericValue!!
        val availI = res.results.first { it.key == "avail_i" }.numericValue!!
        val availO = res.results.first { it.key == "avail_o" }.numericValue!!
        val rExp = res.results.first { it.key == "r_exp" }.numericValue!!
        val rWeibull = res.results.first { it.key == "r_weibull" }.numericValue!!
        val b10 = res.results.first { it.key == "b10" }.numericValue!!
        val b50 = res.results.first { it.key == "b50" }.numericValue!!

        assertEquals(600.0, mtbf, 0.01)
        assertEquals(3.0, mttr, 0.01)
        assertEquals(850.0, mttf, 0.01)
        assertEquals(4.0 / 2400.0, lambda, 1e-6)
        assertEquals((600.0 / 603.0) * 100.0, availI, 0.01)
        assertEquals((2400.0 / 2500.0) * 100.0, availO, 0.01)
        assertEquals(exp(-(4.0 / 2400.0) * 500.0) * 100.0, rExp, 0.02)
        // Weibull beta=2, eta=1000, t=500 -> R = exp(-0.25) * 100 = 77.880078%
        assertEquals(exp(-0.25) * 100.0, rWeibull, 0.02)
        assertEquals(1000.0 * (-ln(0.90)).pow(0.5), b10, 0.1)
        assertEquals(1000.0 * ln(2.0).pow(0.5), b50, 0.1)

        // Boundary failure guard: 0 failures or negative operating hours rejected
        val invalid = ReliabilityWeibullOeeCalculator.calculateReliabilityAndWeibull(
            ReliabilityWeibullOeeCalculator.ReliabilityRequest(
                operatingHours = 100.0,
                failureCount = 0,
                totalRepairHours = -1.0
            )
        )
        assertFalse(invalid.isValid)
        assertTrue(invalid.validationErrors.size >= 2)
    }

    @Test
    fun `02 oee availability performance quality teep and boundary guards verify cleanly`() {
        val oeeRes = ReliabilityWeibullOeeCalculator.calculateOee(
            ReliabilityWeibullOeeCalculator.OeeRequest(
                shiftLabel = "Vardiya B",
                plannedProductionMinutes = 450.0,
                scheduledPlannedDowntimeMinutes = 30.0,
                unplannedDowntimeMinutes = 50.0,
                idealCycleTimeSecPerUnit = 20.0,
                totalProducedUnits = 1000,
                defectiveUnits = 20
            )
        )
        assertTrue(oeeRes.isValid)
        val avail = oeeRes.results.first { it.key == "avail" }.numericValue!!
        val perf = oeeRes.results.first { it.key == "perf" }.numericValue!!
        val qual = oeeRes.results.first { it.key == "qual" }.numericValue!!
        val oee = oeeRes.results.first { it.key == "oee" }.numericValue!!
        val teep = oeeRes.results.first { it.key == "teep" }.numericValue!!

        // run=400, A=400/450=88.889%, P=(20*1000)/(60*400)=83.333%, Q=980/1000=98%, OEE=72.5926%
        assertEquals(88.889, avail, 0.02)
        assertEquals(83.333, perf, 0.02)
        assertEquals(98.0, qual, 0.01)
        assertEquals((400.0 / 450.0) * (20000.0 / 24000.0) * 0.98 * 100.0, oee, 0.02)
        assertEquals((400.0 / 480.0) * (20000.0 / 24000.0) * 0.98 * 100.0, teep, 0.02)

        val invalid = ReliabilityWeibullOeeCalculator.calculateOee(
            ReliabilityWeibullOeeCalculator.OeeRequest(
                plannedProductionMinutes = 400.0,
                unplannedDowntimeMinutes = 420.0,
                totalProducedUnits = 10,
                defectiveUnits = 15
            )
        )
        assertFalse(invalid.isValid)
        assertTrue(invalid.validationErrors.size >= 2)
    }

    @Test
    fun `03 iso 10816 vibration zones crest factor bearing fault freqs fft dft peaks and temp oil check`() {
        // 1. ISO 10816 Group 2 Rigid: A<=1.4, B<=2.8, C<=4.5, D>4.5
        val zoneC = PredictiveMaintenanceCalculator.evaluateVibrationSeverity(
            PredictiveMaintenanceCalculator.VibrationSeverityRequest(
                machineGroup = IsoMachineGroup.GROUP_2_MEDIUM_15_300KW,
                supportType = MachineSupportType.RIGID,
                rmsVelocityMmS = 3.6,
                peakValue = 23.4, // CF = 6.5 (> 6.0 impact warning)
                speedRpm = 1500.0
            )
        )
        assertTrue(zoneC.isValid)
        assertTrue(zoneC.zoneStatusLabelTr!!.contains("Bölge C"))
        assertEquals(6.5, zoneC.results.first { it.key == "cf" }.numericValue!!, 0.01)
        assertEquals(PredictiveMaintenanceCalculator.SENSOR_HONESTY_DISCLOSURE, zoneC.safetyOrHonestyNoticeTr)
        assertTrue(zoneC.assumptionsAndWarnings.any { it.contains("Crest Factor") })

        // 2. Bearing fault frequencies (BPFO/BPFI/BSF/FTF)
        val n = 1500.0
        val fr = n / 60.0 // 25 Hz
        val nb = 9
        val bd = 8.0
        val pd = 40.0
        val alphaDeg = 0.0
        val ratioCos = (bd / pd) * cos(Math.toRadians(alphaDeg)) // 0.2
        val bfRes = PredictiveMaintenanceCalculator.calculateBearingFaultFrequencies(
            PredictiveMaintenanceCalculator.BearingFaultFrequencyRequest(
                shaftRpm = n,
                rollingElementCountNb = nb,
                ballDiameterBdMm = bd,
                pitchDiameterPdMm = pd,
                contactAngleDeg = alphaDeg
            )
        )
        assertTrue(bfRes.isValid)
        assertEquals(0.5 * fr * (1.0 - ratioCos), bfRes.results.first { it.key == "ftf" }.numericValue!!, 0.01)
        assertEquals(4.5 * fr * (1.0 - ratioCos), bfRes.results.first { it.key == "bpfo" }.numericValue!!, 0.01)
        assertEquals(4.5 * fr * (1.0 + ratioCos), bfRes.results.first { it.key == "bpfi" }.numericValue!!, 0.01)
        assertEquals((pd / (2.0 * bd)) * fr * (1.0 - ratioCos * ratioCos), bfRes.results.first { it.key == "bsf" }.numericValue!!, 0.01)

        // 3. Real DFT on synthetic dual-tone waveform (fs=256 Hz, N=64, 24 Hz & 80 Hz)
        val fs = 256.0
        val samplesCsv = (0 until 64).joinToString(",") { k ->
            val t = k / fs
            val y = 3.0 * sin(2.0 * PI * 24.0 * t) + 1.2 * sin(2.0 * PI * 80.0 * t)
            y.toString()
        }
        val fftOut = PredictiveMaintenanceCalculator.evaluateFftSamples(
            PredictiveMaintenanceCalculator.FftAnalysisRequest(
                samplingRateHz = fs,
                rawSamplesCsv = samplesCsv,
                shaftRpm = 1440.0, // 1X = 24 Hz
                targetBpfoHz = 80.0,
                targetBpfiHz = 60.0 // 3*60 = 180 Hz > Nyquist 128 Hz triggers warning
            )
        )
        assertTrue(fftOut.calculationResult.isValid)
        assertEquals(24.0, fftOut.topPeaks[0].frequencyHz, 0.5)
        assertEquals(3.0, fftOut.topPeaks[0].amplitude, 0.05)
        assertTrue(fftOut.topPeaks[0].matchLabel?.contains("1X") == true)
        assertEquals(80.0, fftOut.topPeaks[1].frequencyHz, 0.5)
        assertEquals("BPFO", fftOut.topPeaks[1].matchLabel)
        assertTrue(fftOut.calculationResult.assumptionsAndWarnings.any { it.contains("Nyquist") })

        // 4. Temperature & Oil deviation (> 10% ISO VG deviation + alarm status)
        val tempOil = PredictiveMaintenanceCalculator.evaluateTemperatureAndOil(
            PredictiveMaintenanceCalculator.TempAndOilRequest(
                bearingTempCelsius = 83.0,
                ambientTempCelsius = 25.0,
                alarmTempCelsius = 80.0,
                tripTempCelsius = 95.0,
                measuredViscosityCst40 = 38.0,
                nominalIsoVg = 46.0,
                waterContentPpm = 350.0,
                wearDebrisNormal = false
            )
        )
        assertTrue(tempOil.isValid)
        assertEquals(58.0, tempOil.results.first { it.key == "dt" }.numericValue!!, 0.1)
        assertEquals("UYARI (Alarm Sınırında)", tempOil.results.first { it.key == "t_stat" }.displayValue)
        assertTrue(tempOil.assumptionsAndWarnings.any { it.contains("±%10") })
    }

    @Test
    fun `04 bearing grease dosage relubrication interval temperature halving and manufacturer catalog honesty`() {
        val resAt70 = LubricationEquipmentCalculator.calculateLubrication(
            LubricationEquipmentCalculator.LubricationRequest(
                boreDiameterDMm = 50.0,
                outerDiameterDMm = 90.0,
                widthBMm = 20.0,
                speedRpm = 1480.0,
                operatingTempCelsius = 70.0,
                bearingType = LubricationBearingType.DEEP_GROOVE_BALL,
                contamination = ContaminationCondition.CLEAN,
                currentOperatingHours = 1200.0,
                lastServiceOperatingHours = 1000.0
            )
        )
        assertTrue(resAt70.isValid)
        // G = 0.005 * 90 * 20 = 9.0 g
        assertEquals(9.0, resAt70.results.first { it.key == "grease_g" }.numericValue!!, 0.01)
        assertEquals(LubricationEquipmentCalculator.MANUFACTURER_LUBRICANT_NOTICE, resAt70.safetyOrHonestyNoticeTr)
        val interval70 = resAt70.results.first { it.key == "interval_h" }.numericValue!!

        // At +15°C (85°C), effective interval halves vs 70°C!
        val resAt85 = LubricationEquipmentCalculator.calculateLubrication(
            LubricationEquipmentCalculator.LubricationRequest(
                boreDiameterDMm = 50.0,
                outerDiameterDMm = 90.0,
                widthBMm = 20.0,
                speedRpm = 1480.0,
                operatingTempCelsius = 85.0,
                bearingType = LubricationBearingType.DEEP_GROOVE_BALL,
                contamination = ContaminationCondition.CLEAN,
                currentOperatingHours = 1200.0,
                lastServiceOperatingHours = 1000.0
            )
        )
        assertTrue(resAt85.isValid)
        val interval85 = resAt85.results.first { it.key == "interval_h" }.numericValue!!
        assertEquals(interval70 * 0.5, interval85, 2.0)
        assertEquals(0.5, resAt85.results.first { it.key == "ft" }.numericValue!!, 0.01)
    }

    @Test
    fun `05 room migration 5 to 6 preserves existing data and enforces strict user ownerUid isolation`() {
        val dbName = "kaplan_migration_5_6_test.db"
        context.deleteDatabase(dbName)
        try {
            // Create raw SQLite schema v5 (legacy calculations & notes)
            val helper = FrameworkSQLiteOpenHelperFactory().create(
                SupportSQLiteOpenHelper.Configuration.builder(context)
                    .name(dbName)
                    .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `calculations` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `inputSummary` TEXT NOT NULL, `resultSummary` TEXT NOT NULL, `formulaUsed` TEXT NOT NULL, `calculationSteps` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `bearing_catalog` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `manufacturer` TEXT NOT NULL, `code` TEXT NOT NULL, `series` TEXT NOT NULL, `category` TEXT NOT NULL, `innerDiameterMm` REAL NOT NULL, `outerDiameterMm` REAL NOT NULL, `widthMm` REAL NOT NULL, `dynamicRatingC_kN` REAL NOT NULL, `staticRatingC0_kN` REAL NOT NULL, `speedLimitRpm` REAL NOT NULL, `referenceSpeedRpm` REAL NOT NULL, `isRoller` INTEGER NOT NULL, `defaultX` REAL NOT NULL, `defaultY` REAL NOT NULL, `catalogSource` TEXT NOT NULL, `catalogVersionDate` TEXT NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `keyway_standards` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `minDiameterMm` REAL NOT NULL, `maxDiameterMm` REAL NOT NULL, `keyWidthB_Mm` REAL NOT NULL, `keyHeightH_Mm` REAL NOT NULL, `shaftDepthT1_Mm` REAL NOT NULL, `hubDepthT2_Mm` REAL NOT NULL, `chamferMinMm` REAL NOT NULL, `chamferMaxMm` REAL NOT NULL, `widthToleranceB` TEXT NOT NULL, `heightToleranceH` TEXT NOT NULL, `depthToleranceT1` TEXT NOT NULL, `depthToleranceT2` TEXT NOT NULL, `standardName` TEXT NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `favorites` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uniqueKey` TEXT NOT NULL, `itemType` TEXT NOT NULL, `moduleKey` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `targetCode` TEXT, `targetManufacturer` TEXT, `sourceCalculationId` INTEGER, `createdAt` INTEGER NOT NULL)"
                            )
                            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_favorites_uniqueKey` ON `favorites` (`uniqueKey`)")
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `noteUuid` TEXT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `category` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `isPinned` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)"
                            )
                            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_notes_noteUuid` ON `notes` (`noteUuid`)")
                            db.execSQL(
                                "INSERT INTO `calculations` (`title`, `category`, `inputSummary`, `resultSummary`, `formulaUsed`, `calculationSteps`, `timestamp`, `isFavorite`) VALUES ('Mevcut Disli Hesabi', 'Disli', 'm=3, z=24', 'd=72 mm', 'd=m*z', 'Adim 1', 123456, 1)"
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    })
                    .build()
            )
            helper.writableDatabase.close()

            // Reopen with Room v6 + MIGRATION_5_6
            val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
                .addMigrations(
                    AppDatabase.MIGRATION_1_2,
                    AppDatabase.MIGRATION_2_3,
                    AppDatabase.MIGRATION_3_4,
                    AppDatabase.MIGRATION_4_5,
                    AppDatabase.MIGRATION_5_6,
                    AppDatabase.MIGRATION_6_7
                )
                .allowMainThreadQueries()
                .build()

            runBlocking {
                val legacyCalcs = migratedDb.calculationDao().getAllCalculations().first()
                assertEquals(1, legacyCalcs.size)
                assertEquals("Mevcut Disli Hesabi", legacyCalcs.first().title)

                val repo = MaintenanceRepository(migratedDb.maintenanceDao())
                val uidA = "firebase_uid_alpha"
                val uidB = "firebase_uid_beta"

                repo.saveEquipment(uidA, MaintenanceEquipmentEntity(ownerUid = "", assetCode = "A-01", name = "Kullanici A Torna", location = "Hol A", modelSerial = "S-1", operatingHours = 1200.0))
                repo.saveEquipment(uidB, MaintenanceEquipmentEntity(ownerUid = "", assetCode = "B-02", name = "Kullanici B Pres", location = "Hol B", modelSerial = "P-9", operatingHours = 300.0))
                repo.saveEquipment(null, MaintenanceEquipmentEntity(ownerUid = "", assetCode = "G-03", name = "Misafir Pompa", location = "Depo", modelSerial = "G-1", operatingHours = 50.0))

                val listA = repo.observeEquipment(uidA).first()
                val listB = repo.observeEquipment(uidB).first()
                val listGuest = repo.observeEquipment(null).first()
                assertEquals(1, listA.size)
                assertEquals("A-01", listA.first().assetCode)
                assertEquals(1, listB.size)
                assertEquals("B-02", listB.first().assetCode)
                assertEquals(1, listGuest.size)
                assertEquals("G-03", listGuest.first().assetCode)

                // Plan checklist toggle + complete & rollover scoped to uidA
                val planId = repo.savePlan(
                    uidA,
                    MaintenancePlanEntity(
                        ownerUid = "",
                        equipmentName = "Kullanici A Torna",
                        title = "Haftalik Kontrol",
                        periodType = MaintenancePeriodType.WEEKLY.name,
                        intervalDays = 7,
                        nextDueTimestamp = 10_000L,
                        checklistSerialized = "[ ] Kayis gerginligi\n[ ] Yag seviyesi"
                    )
                )
                val savedPlan = repo.getPlansSnapshot(uidA).first { it.id == planId }
                val toggled = repo.togglePlanChecklistItem(uidA, savedPlan, 0)
                assertTrue(MaintenanceRepository.parseChecklist(toggled.checklistSerialized)[0].checked)
                val rolled = repo.completePlanAndRollNextDue(uidA, toggled, nowMillis = 50_000L)
                assertTrue(rolled.nextDueTimestamp > 50_000L)
                assertFalse(MaintenanceRepository.parseChecklist(rolled.checklistSerialized)[0].checked)

                // uidB sees zero plans
                assertEquals(0, repo.getPlansSnapshot(uidB).size)

                // Measurements & Work Orders strict user isolation
                repo.recordMeasurement(uidA, MaintenanceMeasurementEntity(ownerUid = "", equipmentName = "A-01", measurementType = "VIBRATION_RMS", primaryValue = 1.9, unit = "mm/s", zoneOrStatus = "Bölge B"))
                repo.saveWorkOrder(uidB, MaintenanceWorkOrderEntity(ownerUid = "", equipmentName = "B-02", reportType = "FAILURE_REPORT", title = "Hidrolik Kacak", description = "Hortum degisimi"))
                assertEquals(1, repo.observeMeasurements(uidA).first().size)
                assertEquals(0, repo.observeMeasurements(uidB).first().size)
                assertEquals(0, repo.observeWorkOrders(uidA).first().size)
                assertEquals(1, repo.observeWorkOrders(uidB).first().size)
            }
            migratedDb.close()
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `06 maintenance notifications pdf export platform registry and unit conversions verify`() {
        // 1. Registry & Standards & Free Access
        val maintModules = PlatformModuleRegistry.modules.filter {
            it.discipline == EngineeringDiscipline.MAINTENANCE_RELIABILITY
        }
        assertEquals(5, maintModules.size)
        assertTrue(maintModules.all { it.status == ModuleAvailabilityStatus.ACTIVE_READY })
        assertTrue(maintModules.all { FreeAccessRegistry.isModuleFreeForMember(it.moduleKey) })
        assertEquals(
            StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE,
            TechnicalStandardsRegistry.findById("ISO_10816")?.verificationStatus
        )
        assertEquals(
            StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE,
            TechnicalStandardsRegistry.findById("ISO_14224")?.verificationStatus
        )
        assertEquals(
            StandardVerificationStatus.COMMERCIAL_CATALOG_UNAVAILABLE,
            TechnicalStandardsRegistry.findById("MAINT_LUBRICANT_CATALOG_GAP")?.verificationStatus
        )

        // 2. Unit System checks for vibration velocity & hours
        val vibConv = EngineeringUnitSystem.convert(25.4, "mm/s", "in/s") as EngineeringUnitSystem.ConversionResult.Success
        assertEquals(1.0, vibConv.value, 0.001)
        val timeConv = EngineeringUnitSystem.convert(2.0, "saat", "min") as EngineeringUnitSystem.ConversionResult.Success
        assertEquals(120.0, timeConv.value, 0.01)

        // 3. Favorite inference + UnifiedReport
        val relRes = ReliabilityWeibullOeeCalculator.calculateReliabilityAndWeibull(ReliabilityWeibullOeeCalculator.ReliabilityRequest())
        assertEquals("maint_oee_mtbf", FavoriteKeyBuilder.inferModuleKey(relRes.titleTr, relRes.calculationCategoryTr))
        assertEquals(EngineeringResultOrigin.ENGINE_VERIFIED, relRes.toUnifiedReport().origin)

        // 4. Android Notification Channel + BroadcastReceiver + Notification posted in Robolectric
        MaintenanceNotificationHelper.ensureChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertNotNull(nm.getNotificationChannel(MaintenanceNotificationHelper.CHANNEL_ID))

        val scheduled = MaintenanceNotificationHelper.schedulePlanReminder(
            context = context,
            notificationId = 6789,
            title = "Test Bakim Plan",
            body = "Ekipman A kontrol listesi",
            triggerAtMillis = System.currentTimeMillis() + 60_000L
        )
        assertTrue(scheduled)

        val receiver = MaintenanceReminderReceiver()
        val rxIntent = Intent(context, MaintenanceReminderReceiver::class.java).apply {
            putExtra(MaintenanceNotificationHelper.EXTRA_NOTIF_ID, 6789)
            putExtra(MaintenanceNotificationHelper.EXTRA_TITLE, "Test Bakim Plan")
            putExtra(MaintenanceNotificationHelper.EXTRA_BODY, "Ekipman A kontrol listesi")
        }
        // Without POST_NOTIFICATIONS on SDK 33+, receiver must fail safely without crashing
        assertFalse(MaintenanceNotificationHelper.showReminderNotification(context, 6789, "Test", "Body"))
        // With runtime POST_NOTIFICATIONS granted, receiver posts notification cleanly
        Shadows.shadowOf(context.applicationContext as Application)
            .grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        receiver.onReceive(context, rxIntent)
        val shadowNm = Shadows.shadowOf(nm)
        assertNotNull(shadowNm.getNotification(6789))

        // 5. PDF export verification
        val pdfFile: File? = PdfReportGenerator.createPdfFile(
            context = context,
            calculationTitle = "Arıza ve MTBF/MTTR Bakım Raporu",
            category = "Bakım & Güvenilirlik",
            inputs = listOf("Ekipman" to "MK-101", "Duruş" to "3.0 saat"),
            formulas = listOf("MTBF = T_op / N"),
            steps = listOf("1. Arıza raporu işlendi"),
            results = listOf("MTBF" to "600 saat", "MTTR" to "3.0 saat"),
            technicalNotes = "P6 Test PDF"
        )
        assertNotNull(pdfFile)
        assertTrue(pdfFile!!.exists() && pdfFile.length() > 100L)
        pdfFile.delete()
    }

    private fun scrollToTag(tag: String) {
        val scrollers = composeRule.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        )
        val count = scrollers.fetchSemanticsNodes().size
        for (i in 0 until count) {
            try {
                scrollers[i].performScrollToNode(hasTestTag(tag))
                composeRule.waitForIdle()
                break
            } catch (_: Throwable) {
                // Target tag is not in this scrollable pane; try next pane
            }
        }
        try {
            composeRule.onNodeWithTag(tag).performScrollTo()
        } catch (_: Throwable) {
            // Node already brought into view by performScrollToNode
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `07 maintenance host ui switches all 5 tabs creates work order and integrates notes ai converter on phone`() {
        var askedAiPrompt = ""
        var converterOpened = false

        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
                        ProvideKaplanLayoutInfo {
                            MaintenanceToolScreen(
                                initialToolKey = MaintenanceToolRoute.RELIABILITY_OEE.key,
                                repository = calcRepo,
                                maintenanceRepository = maintRepo,
                                ownerUid = "uid_phone_test",
                                noteRepository = noteRepo,
                                onOpenUnitConverter = { converterOpened = true },
                                onAskKaplanAi = { askedAiPrompt = it },
                                onNavigateBack = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("maintenance_tool_host_screen").assertIsDisplayed()

        // Tab 1: Reliability Calculate + Note + AI + Unit Converter
        scrollToTag("btn_maint_calculate")
        composeRule.onNodeWithTag("btn_maint_calculate").performClick()
        composeRule.waitForIdle()

        scrollToTag("btn_maint_save_note")
        composeRule.onNodeWithTag("btn_maint_save_note").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { noteRepo.allNotes.first().isNotEmpty() }
        }

        scrollToTag("btn_maint_ask_ai")
        composeRule.onNodeWithTag("btn_maint_ask_ai").performClick()
        assertTrue(askedAiPrompt.contains("Bakım ve Güvenilirlik"))

        scrollToTag("btn_maint_unit_converter")
        composeRule.onNodeWithTag("btn_maint_unit_converter").performClick()
        assertTrue(converterOpened)

        // Tab 2: Predictive Maintenance (sensor honesty banner visible)
        composeRule.onNodeWithTag("maint_tab_${MaintenanceToolRoute.PREDICTIVE.key}").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("maint_predictive_sensor_disclosure").assertIsDisplayed()

        // Tab 3: Lubrication & Equipment
        composeRule.onNodeWithTag("maint_tab_${MaintenanceToolRoute.LUBRICATION_EQUIP.key}").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("maint_lubricant_catalog_notice").assertIsDisplayed()

        // Tab 4: Planning & Calendar -> add plan into Room
        composeRule.onNodeWithTag("maint_tab_${MaintenanceToolRoute.PLANNING_CALENDAR.key}").performScrollTo().performClick()
        composeRule.waitForIdle()
        scrollToTag("btn_maint_save_plan")
        composeRule.onNodeWithTag("btn_maint_save_plan").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { maintRepo.getPlansSnapshot("uid_phone_test").isNotEmpty() }
        }

        // Tab 5: Reports & Work Orders -> create work order into Room
        composeRule.onNodeWithTag("maint_tab_${MaintenanceToolRoute.REPORTS_WORK_ORDERS.key}").performScrollTo().performClick()
        composeRule.waitForIdle()
        scrollToTag("btn_maint_create_work_order")
        composeRule.onNodeWithTag("btn_maint_create_work_order").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { maintRepo.observeWorkOrders("uid_phone_test").first().isNotEmpty() }
        }
    }

    @Test
    fun `08 maintenance host ui displays predictive sensor disclosure and planning calendar safely on tablet 840x1200`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    Box(modifier = Modifier.size(width = 840.dp, height = 1200.dp)) {
                        ProvideKaplanLayoutInfo {
                            MaintenanceToolScreen(
                                initialToolKey = MaintenanceToolRoute.PREDICTIVE.key,
                                repository = calcRepo,
                                maintenanceRepository = maintRepo,
                                ownerUid = "uid_tablet_test",
                                noteRepository = noteRepo,
                                onOpenUnitConverter = {},
                                onAskKaplanAi = {},
                                onNavigateBack = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("maintenance_tool_host_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("maint_predictive_sensor_disclosure").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_maint_calculate").assertIsDisplayed()

        composeRule.onNodeWithTag("maint_tab_${MaintenanceToolRoute.REPORTS_WORK_ORDERS.key}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("maint_pdf_reports_hub_card").assertIsDisplayed()
    }

    @Test
    fun `09 weibull failure times fit failure frequency downtime analysis and oee loss time analysis verify`() {
        // 1. Weibull parameter fit from observed failure times
        val relFit = ReliabilityWeibullOeeCalculator.calculateReliabilityAndWeibull(
            ReliabilityWeibullOeeCalculator.ReliabilityRequest(
                operatingHours = 2400.0,
                failureCount = 4,
                totalRepairHours = 12.0,
                plannedProductionHours = 2500.0,
                missionTimeHours = 500.0,
                weibullMode = WeibullParameterMode.FIT_FROM_FAILURE_TIMES,
                failureTimesCsv = "420, 780, 950, 1340, 1820"
            )
        )
        assertTrue(relFit.isValid)
        val fitBeta = relFit.results.first { it.key == "fit_beta" }.numericValue!!
        val fitEta = relFit.results.first { it.key == "fit_eta" }.numericValue!!
        val fitR2 = relFit.results.first { it.key == "fit_r2" }.numericValue!!
        assertTrue(fitBeta > 1.0 && fitBeta < 4.0)
        assertTrue(fitEta > 800.0 && fitEta < 1600.0)
        assertTrue(fitR2 > 0.85)

        // Arıza sıklığı ve duruş analizi doğrulaması
        // N=4, T_plan=2500, T_op=2400, T_rep=12 -> down=100 h, mdt=25 h, other=88 h, freq_kh=1.6, unavail=4%
        assertEquals(1.6, relFit.results.first { it.key == "freq_kh" }.numericValue!!, 0.01)
        assertEquals(100.0, relFit.results.first { it.key == "total_down_h" }.numericValue!!, 0.01)
        assertEquals(25.0, relFit.results.first { it.key == "mdt" }.numericValue!!, 0.01)
        assertEquals(88.0, relFit.results.first { it.key == "other_down_h" }.numericValue!!, 0.01)
        assertEquals(4.0, relFit.results.first { it.key == "unavail_pct" }.numericValue!!, 0.01)

        // Invalid failure times guards (< 3 samples, identical samples, negative sample)
        val (_, errTooFew) = ReliabilityWeibullOeeCalculator.estimateWeibullParametersFromFailureTimes("100, 200")
        assertTrue(errTooFew.isNotEmpty())
        val (_, errIdentical) = ReliabilityWeibullOeeCalculator.estimateWeibullParametersFromFailureTimes("500, 500, 500")
        assertTrue(errIdentical.isNotEmpty())
        val (_, errNegative) = ReliabilityWeibullOeeCalculator.estimateWeibullParametersFromFailureTimes("100, -50, 300")
        assertTrue(errNegative.isNotEmpty())

        // 2. OEE Kayıp Zaman Analizi doğrulaması
        // T_plan=450, unplanned=50 -> run=400; ideal=20sn, Q=1000 -> theoretical=333.33 min -> speedLoss=66.67 min
        // bad=20 -> qualLoss = 20*20/60 = 6.667 min; good=980 -> netValue = 980*20/60 = 326.667 min
        // Total OEE loss = 50 + 66.667 + 6.667 = 123.333 min = 450 - 326.667
        val oeeLossRes = ReliabilityWeibullOeeCalculator.calculateOee(
            ReliabilityWeibullOeeCalculator.OeeRequest(
                plannedProductionMinutes = 450.0,
                scheduledPlannedDowntimeMinutes = 30.0,
                unplannedDowntimeMinutes = 50.0,
                idealCycleTimeSecPerUnit = 20.0,
                totalProducedUnits = 1000,
                defectiveUnits = 20
            )
        )
        assertTrue(oeeLossRes.isValid)
        val netMin = oeeLossRes.results.first { it.key == "net_value_min" }.numericValue!!
        val downLossMin = oeeLossRes.results.first { it.key == "loss_downtime_min" }.numericValue!!
        val speedLossMin = oeeLossRes.results.first { it.key == "loss_speed_min" }.numericValue!!
        val qualLossMin = oeeLossRes.results.first { it.key == "loss_quality_min" }.numericValue!!
        val totalLossMin = oeeLossRes.results.first { it.key == "loss_total_min" }.numericValue!!
        val calLossMin = oeeLossRes.results.first { it.key == "loss_calendar_total_min" }.numericValue!!

        assertEquals(326.67, netMin, 0.05)
        assertEquals(50.0, downLossMin, 0.01)
        assertEquals(66.67, speedLossMin, 0.05)
        assertEquals(6.67, qualLossMin, 0.05)
        assertEquals(downLossMin + speedLossMin + qualLossMin, totalLossMin, 0.05)
        assertEquals(450.0, netMin + totalLossMin, 0.05)
        assertEquals(totalLossMin + 30.0, calLossMin, 0.05)
    }

    @Test
    fun `10 spare parts codec stock persistence schedule validation and fft simulation honesty verify`() {
        // 1. Legacy CSV backward compatibility + structured SPV1 codec
        val legacy = MaintenanceSparePartsCodec.parse("6210-2Z Rulman, 45x65x10 Keçe")
        assertEquals(2, legacy.size)
        assertEquals("6210-2Z Rulman", legacy[0].name)

        val structured = listOf(
            MaintenanceSparePartItem("BRG-6210", "Rulman", stockQuantity = 2, minStockThreshold = 1, unit = "adet"),
            MaintenanceSparePartItem("SEAL-45", "Keçe", stockQuantity = 1, minStockThreshold = 1, unit = "adet")
        )
        assertFalse(structured[0].isLowStock)
        assertTrue(structured[1].isLowStock)
        val serialized = MaintenanceSparePartsCodec.serialize(structured)
        val reparsed = MaintenanceSparePartsCodec.parse(serialized)
        assertEquals(structured, reparsed)

        // Persistent Room DB close & reopen check for spare part stock decrement/increment
        val dbName = "kaplan_p6_spare_persist_test.db"
        context.deleteDatabase(dbName)
        try {
            val db1 = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
                .addMigrations(
                    AppDatabase.MIGRATION_1_2,
                    AppDatabase.MIGRATION_2_3,
                    AppDatabase.MIGRATION_3_4,
                    AppDatabase.MIGRATION_4_5,
                    AppDatabase.MIGRATION_5_6,
                    AppDatabase.MIGRATION_6_7
                )
                .allowMainThreadQueries()
                .build()
            val eqId = runBlocking {
                val repo1 = MaintenanceRepository(db1.maintenanceDao())
                val insertedId = repo1.saveEquipment(
                    "uid_persist",
                    MaintenanceEquipmentEntity(
                        ownerUid = "",
                        assetCode = "EQ-99",
                        name = "Ana Kompresör",
                        location = "Kompresör Dairesi",
                        modelSerial = "GA-55",
                        operatingHours = 3200.0,
                        sparePartsCsv = serialized
                    )
                )
                val eq = repo1.observeEquipment("uid_persist").first().first { it.id == insertedId }
                repo1.adjustEquipmentSparePartStock("uid_persist", eq, 0, -1)
                insertedId
            }
            db1.close()

            val db2 = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
                .addMigrations(
                    AppDatabase.MIGRATION_1_2,
                    AppDatabase.MIGRATION_2_3,
                    AppDatabase.MIGRATION_3_4,
                    AppDatabase.MIGRATION_4_5,
                    AppDatabase.MIGRATION_5_6,
                    AppDatabase.MIGRATION_6_7
                )
                .allowMainThreadQueries()
                .build()
            runBlocking {
                val repo2 = MaintenanceRepository(db2.maintenanceDao())
                val reloaded = repo2.observeEquipment("uid_persist").first().first { it.id == eqId }
                val parts = MaintenanceSparePartsCodec.parse(reloaded.sparePartsCsv)
                assertEquals(1, parts[0].stockQuantity)
                assertTrue(parts[0].isLowStock)
            }
            db2.close()
        } finally {
            context.deleteDatabase(dbName)
        }

        // 2. Schedule validation & date/duration arithmetic
        assertEquals(null, MaintenanceScheduleCalculator.validateIntervalDays(""))
        assertEquals(null, MaintenanceScheduleCalculator.validateIntervalDays("0"))
        assertEquals(null, MaintenanceScheduleCalculator.validateIntervalDays("-7"))
        assertEquals(null, MaintenanceScheduleCalculator.validateIntervalDays("9999"))
        assertEquals(14, MaintenanceScheduleCalculator.validateIntervalDays("14"))

        val baseTime = 1_704_067_200_000L // 2024-01-01 00:00 UTC (leap year)
        val annualSched = MaintenanceScheduleCalculator.computeNextDueTimestamp(baseTime, MaintenancePeriodType.ANNUAL, 365)
        assertTrue(annualSched.isValid)
        // 2024 is leap year -> 366 days between 2024-01-01 and 2025-01-01
        assertTrue(annualSched.remainingDays in 365L..366L)
        val overdueEval = MaintenanceScheduleCalculator.evaluateDueStatus(baseTime - 2 * 86_400_000L, baseTime)
        assertTrue(overdueEval.isOverdue)
        assertTrue(overdueEval.statusLabelTr.contains("GECİKTİ"))

        // 3. FFT Simulation vs Manual honesty tag verification
        val fs = 256.0
        val csv = (0 until 32).joinToString(",") { k -> sin(2.0 * PI * 24.0 * (k / fs)).toString() }
        val simOut = PredictiveMaintenanceCalculator.evaluateFftSamples(
            PredictiveMaintenanceCalculator.FftAnalysisRequest(
                samplingRateHz = fs,
                rawSamplesCsv = csv,
                isSimulatedInput = true
            )
        )
        assertTrue(simOut.calculationResult.isValid)
        assertTrue(simOut.calculationResult.safetyOrHonestyNoticeTr!!.contains("SİMÜLASYON"))
        assertTrue(simOut.calculationResult.results.any { it.displayValue.contains("Simülasyon Örneği") })

        val manualOut = PredictiveMaintenanceCalculator.evaluateFftSamples(
            PredictiveMaintenanceCalculator.FftAnalysisRequest(
                samplingRateHz = fs,
                rawSamplesCsv = csv,
                isSimulatedInput = false
            )
        )
        assertTrue(manualOut.calculationResult.isValid)
        assertTrue(manualOut.calculationResult.results.any { it.displayValue.contains("Manuel Ölçüm Girişi") })
    }

    @Test
    fun `11 ui verifies weibull fit fft simulation flag spare stock adjustment and work order filter`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    Box(modifier = Modifier.size(width = 840.dp, height = 1200.dp)) {
                        ProvideKaplanLayoutInfo {
                            MaintenanceToolScreen(
                                initialToolKey = MaintenanceToolRoute.RELIABILITY_OEE.key,
                                repository = calcRepo,
                                maintenanceRepository = maintRepo,
                                ownerUid = "uid_p6_extra_ui",
                                noteRepository = noteRepo,
                                onOpenUnitConverter = {},
                                onAskKaplanAi = {},
                                onNavigateBack = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // 1. Switch to FIT_FROM_FAILURE_TIMES mode on Reliability tab
        composeRule.onNodeWithTag("maint_weibull_mode_${WeibullParameterMode.FIT_FROM_FAILURE_TIMES.name}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_maint_weibull_failures_csv").assertIsDisplayed()

        // 2. Switch to Predictive -> FFT -> click simulation fill -> log peak measurement
        composeRule.onNodeWithTag("maint_tab_${MaintenanceToolRoute.PREDICTIVE.key}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("maint_pred_mode_FFT_SPECTRUM").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_maint_fft_fill_educational").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("maint_fft_spectrum_card").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_maint_log_measurement").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { maintRepo.observeMeasurements("uid_p6_extra_ui").first().any { it.measurementType == "FFT_PEAK" } }
        }
        val fftSaved = runBlocking { maintRepo.observeMeasurements("uid_p6_extra_ui").first().first { it.measurementType == "FFT_PEAK" } }
        assertTrue(fftSaved.notes.contains("SİMÜLASYON"))

        // 3. Switch to Lubrication & Equipment -> save equipment -> decrement spare part stock
        composeRule.onNodeWithTag("maint_tab_${MaintenanceToolRoute.LUBRICATION_EQUIP.key}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_maint_save_equipment").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { maintRepo.observeEquipment("uid_p6_extra_ui").first().isNotEmpty() }
        }
        val eqId = runBlocking { maintRepo.observeEquipment("uid_p6_extra_ui").first().first().id }
        scrollToTag("btn_maint_spare_dec_${eqId}_0")
        composeRule.onNodeWithTag("btn_maint_spare_dec_${eqId}_0").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking {
                val eq = maintRepo.observeEquipment("uid_p6_extra_ui").first().first { it.id == eqId }
                MaintenanceSparePartsCodec.parse(eq.sparePartsCsv).first().stockQuantity == 1
            }
        }

        // 4. Switch to Reports & Work Orders -> create order -> verify KPI summary & filter chips
        composeRule.onNodeWithTag("maint_tab_${MaintenanceToolRoute.REPORTS_WORK_ORDERS.key}").performClick()
        composeRule.waitForIdle()
        scrollToTag("btn_maint_create_work_order")
        composeRule.onNodeWithTag("btn_maint_create_work_order").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { maintRepo.observeWorkOrders("uid_p6_extra_ui").first().isNotEmpty() }
        }
        scrollToTag("maint_wo_kpi_summary")
        composeRule.onNodeWithTag("maint_wo_kpi_summary").assertIsDisplayed()
        scrollToTag("maint_wo_filter_OPEN")
        composeRule.onNodeWithTag("maint_wo_filter_OPEN").performClick()
        composeRule.waitForIdle()
    }
}
