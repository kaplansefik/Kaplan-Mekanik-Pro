package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.core.content.FileProvider
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.CalculationEntity
import com.example.data.db.SealDatabase
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.BeltCatalogData
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.KeywayStandardRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.SealCatalogRepository
import com.example.domain.calculations.BearingCalculator
import com.example.domain.calculations.BearingCategory
import com.example.domain.calculations.BearingDimensionMatcher
import com.example.domain.calculations.BeltDriveLayout
import com.example.domain.calculations.DailyOperatingHours
import com.example.domain.calculations.GearCalculator
import com.example.domain.calculations.HeatCalculator
import com.example.domain.calculations.HydraulicCalculator
import com.example.domain.calculations.KeywayCalculator
import com.example.domain.calculations.KeywaySafetyTier
import com.example.domain.calculations.LoadCharacteristic
import com.example.domain.calculations.MechanicsCalculator
import com.example.domain.calculations.MotorCalculator
import com.example.domain.calculations.PipeFlowCalculator
import com.example.domain.calculations.PulleyBeltCalculator
import com.example.domain.calculations.ReducerCalculator
import com.example.domain.calculations.ReducerType
import com.example.domain.calculations.SealSearchEngine
import com.example.domain.calculations.StartFrequency
import com.example.domain.calculations.ToleranceCalculator
import com.example.domain.calculations.UnitConverterEngine
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.BearingScreen
import com.example.ui.screens.GearScreen
import com.example.ui.screens.MechanicsScreen
import com.example.ui.screens.ReducerScreen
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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.tan

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h1280dp-xxhdpi")
class SystemQaVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var bearingCatalogRepo: BearingCatalogRepository
    private lateinit var sealRepo: SealCatalogRepository
    private lateinit var keywayRepo: KeywayStandardRepository
    private lateinit var favoriteRepo: FavoriteRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sealDb = Room.inMemoryDatabaseBuilder(context, SealDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        calcRepo = CalculationRepository(appDb.calculationDao())
        bearingCatalogRepo = BearingCatalogRepository(appDb.bearingCatalogDao())
        sealRepo = SealCatalogRepository(sealDb.sealCatalogDao(), autoSync = false)
        keywayRepo = KeywayStandardRepository(appDb.keywayStandardDao())
        favoriteRepo = FavoriteRepository(
            favoriteDao = appDb.favoriteDao(),
            calculationDao = appDb.calculationDao(),
            sealCatalogDao = sealDb.sealCatalogDao(),
            autoSync = false
        )
        runBlocking {
            bearingCatalogRepo.syncVerifiedCatalog()
            sealRepo.syncVerifiedCatalog()
            keywayRepo.syncVerifiedStandards()
        }
    }

    @After
    fun teardown() {
        appDb.close()
        sealDb.close()
    }

    private fun assertFiniteNonNegative(name: String, value: Double) {
        assertFalse("$name must not be NaN", value.isNaN())
        assertFalse("$name must not be Infinite", value.isInfinite())
        assertTrue("$name ($value) must be >= 0", value >= 0.0)
    }

    @Test
    fun `01 gear calculator formulas and zero negative guards verify cleanly`() {
        val spur = GearCalculator.calculateSpurGear(
            module = 2.5,
            z1 = 20,
            z2 = 50,
            inputRpm = 1500.0,
            inputPowerKw = 7.5,
            pressureAngleDeg = 20.0,
            faceWidthMm = 28.0,
            efficiency = 0.98
        )
        assertEquals(50.0, spur.pitchDiameter1Mm, 1e-6)
        assertEquals(125.0, spur.pitchDiameter2Mm, 1e-6)
        assertEquals(55.0, spur.tipDiameter1Mm, 1e-6)
        assertEquals(130.0, spur.tipDiameter2Mm, 1e-6)
        assertEquals(87.5, spur.centerDistanceMm, 1e-6)
        assertEquals(2.5, spur.gearRatio, 1e-6)
        assertEquals(600.0, spur.outputRpm, 1e-6)
        val expectedT1 = (9550.0 * 7.5) / 1500.0
        assertEquals(expectedT1, spur.inputTorqueNm, 1e-6)
        assertEquals(expectedT1 * 2.5 * 0.98, spur.outputTorqueNm, 1e-6)
        val expectedFt = (2000.0 * expectedT1) / 50.0
        assertEquals(expectedFt, spur.tangentialForceN, 1e-3)
        assertEquals(expectedFt * tan(Math.toRadians(20.0)), spur.radialForceN, 1e-3)

        val helical = GearCalculator.calculateHelicalGear(
            normalModule = 2.0,
            z1 = 18,
            z2 = 36,
            helixAngleDeg = 15.0,
            inputRpm = 1450.0,
            inputPowerKw = 5.5
        )
        val cosBeta = cos(Math.toRadians(15.0))
        assertEquals(2.0 / cosBeta, helical.transverseModuleMm, 1e-6)
        assertEquals(36.0 / cosBeta, helical.pitchDiameter1Mm, 1e-4)
        assertTrue("Axial force must be positive when helixAngle > 0", helical.axialForceFaN > 0.0)

        val guarded = GearCalculator.calculateSpurGear(
            module = -5.0,
            z1 = 0,
            z2 = -10,
            inputRpm = 0.0,
            inputPowerKw = -2.0,
            pressureAngleDeg = 0.0,
            faceWidthMm = -3.0,
            efficiency = 0.0
        )
        assertFiniteNonNegative("guarded.pitchDiameter1Mm", guarded.pitchDiameter1Mm)
        assertFiniteNonNegative("guarded.outputRpm", guarded.outputRpm)
        assertFiniteNonNegative("guarded.tangentialForceN", guarded.tangentialForceN)
        assertTrue("Small clamped z1=6 must flag undercut risk", guarded.hasUndercutRisk)
    }

    @Test
    fun `02 reducer and bearing calculators satisfy ISO and mechanical engineering formulas`() {
        val red = ReducerCalculator.calculateReducer(
            motorPowerKw = 4.0,
            motorRpm = 1450.0,
            explicitRatio = 15.0,
            stageCount = 2,
            efficiencyPercent = 94.0,
            type = ReducerType.HELICAL,
            loadType = LoadCharacteristic.MODERATE,
            dailyHours = DailyOperatingHours.NORMAL,
            starts = StartFrequency.LOW,
            customServiceFactor = 1.5
        )
        assertEquals(15.0, red.totalRatio, 1e-6)
        assertEquals(1450.0 / 15.0, red.actualOutputRpm, 1e-4)
        assertEquals(0.94, red.totalEfficiency, 1e-6)
        val tIn = (9550.0 * 4.0) / 1450.0
        val tOut = (9550.0 * (4.0 * 0.94)) / (1450.0 / 15.0)
        assertEquals(tIn, red.inputTorqueNm, 1e-4)
        assertEquals(tOut, red.outputTorqueNm, 1e-4)
        assertEquals(tOut * 1.5, red.requiredNominalTorqueNm, 1e-4)
        assertEquals(2, red.stages.size)

        val ball = BearingCalculator.calculateBearingLife(
            radialLoadFr_kN = 3.5,
            axialLoadFa_kN = 0.0,
            dynamicRatingC_kN = 14.8,
            staticRatingC0_kN = 7.8,
            operatingRpm = 1450.0,
            targetHours = 20000.0,
            category = BearingCategory.DEEP_GROOVE_BALL,
            speedLimitRpm = 8500.0
        )
        val expectedL10 = Math.pow(14.8 / 3.5, 3.0)
        val expectedL10h = (1_000_000.0 / (60.0 * 1450.0)) * expectedL10
        assertEquals(expectedL10, ball.lifeL10RevolutionsMillions, 1e-4)
        assertEquals(expectedL10h, ball.lifeL10hHours, 1e-2)
        assertTrue(ball.isSpeedSafe)

        val roller = BearingCalculator.calculateBearingLife(
            radialLoadFr_kN = 10.0,
            axialLoadFa_kN = 0.0,
            dynamicRatingC_kN = 50.0,
            staticRatingC0_kN = 20.0,
            operatingRpm = 5000.0,
            category = BearingCategory.CYLINDRICAL_ROLLER,
            speedLimitRpm = 3000.0
        )
        assertEquals(Math.pow(5.0, 10.0 / 3.0), roller.lifeL10RevolutionsMillions, 1e-4)
        assertFalse(roller.isSpeedSafe)

        val zeroBearing = BearingCalculator.calculateBearingLife(
            radialLoadFr_kN = -1.0,
            axialLoadFa_kN = -5.0,
            dynamicRatingC_kN = 0.0,
            staticRatingC0_kN = 0.0,
            operatingRpm = 0.0
        )
        assertFiniteNonNegative("zeroBearing.lifeL10hHours", zeroBearing.lifeL10hHours)
        assertFiniteNonNegative("zeroBearing.staticSafetyFactorS0", zeroBearing.staticSafetyFactorS0)
    }

    @Test
    fun `03 mechanics keyway and pulley belt calculators enforce physical limits and safety tiers`() {
        val pt = MechanicsCalculator.calculatePowerTorque(powerKw = 11.0, rpm = 1450.0)
        assertEquals((9550.0 * 11.0) / 1450.0, pt.torqueNm, 0.2)

        val hollowInvalid = MechanicsCalculator.calculateHollowRoundInertia(outerD = 40.0, innerD = 45.0)
        assertFiniteNonNegative("hollowInvalid.momentOfInertiaMm4", hollowInvalid.momentOfInertiaMm4)

        val bt = MechanicsCalculator.calculateBendingTorsion(
            bendingMomentNm = 200.0,
            torqueNm = 150.0,
            diameterMm = 30.0
        )
        val expectedW = PI * 27000.0 / 32.0
        val expectedSigma = 200_000.0 / expectedW
        val expectedTau = 150_000.0 / (PI * 27000.0 / 16.0)
        val expectedVonMises = kotlin.math.sqrt(expectedSigma * expectedSigma + 3.0 * expectedTau * expectedTau)
        assertEquals(expectedVonMises, bt.combinedEquivalentStressMpa, 0.05)

        val keyStd = runBlocking { keywayRepo.findForDiameter(50.0) }
        assertNotNull("DIN 6885-1 entry for d=50mm must exist offline", keyStd)
        assertEquals(14.0, keyStd!!.keyWidthB_Mm, 1e-6)
        assertEquals(9.0, keyStd.keyHeightH_Mm, 1e-6)

        val safeKey = KeywayCalculator.calculate(
            shaftDiameterMm = 50.0,
            manualStandard = keyStd,
            torqueNm = 200.0,
            allowableShearMpa = 80.0,
            allowableCrushingMpa = 120.0,
            hubLengthMm = 70.0
        )
        assertTrue(safeKey.isAllChecksPassed)
        assertEquals(KeywaySafetyTier.SAFE_GREEN, safeKey.safetyTier)

        val unsafeKey = KeywayCalculator.calculate(
            shaftDiameterMm = 50.0,
            manualStandard = keyStd,
            torqueNm = 5000.0,
            allowableShearMpa = 80.0,
            allowableCrushingMpa = 120.0,
            hubLengthMm = 40.0
        )
        assertEquals(KeywaySafetyTier.UNSAFE_RED, unsafeKey.safetyTier)
        assertFalse(unsafeKey.isAllChecksPassed)

        val spa = BeltCatalogData.getProfileByCode("SPA")!!
        val beltLen = PulleyBeltCalculator.calculateBeltLength(
            largeDiameterMm = 250.0,
            smallDiameterMm = 125.0,
            centerDistanceMm = 450.0,
            layout = BeltDriveLayout.OPEN,
            profile = spa
        )
        assertTrue(beltLen.isValid)
        val expectedOpenLen = 2.0 * 450.0 + (PI / 2.0) * (125.0 + 250.0) + ((250.0 - 125.0) * (250.0 - 125.0)) / (4.0 * 450.0)
        assertEquals(expectedOpenLen, beltLen.approxLengthMm, 1e-2)

        val invalidPulley = PulleyBeltCalculator.calculateBeltLength(
            largeDiameterMm = 200.0,
            smallDiameterMm = 200.0,
            centerDistanceMm = 150.0,
            layout = BeltDriveLayout.OPEN,
            profile = spa
        )
        assertFalse("Colliding pulleys must report invalid", invalidPulley.isValid)
    }

    @Test
    fun `04 hydraulic pipe motor heat tolerance and unit converter engines validate math and guards`() {
        val negPump = HydraulicCalculator.calculatePump(flowM3PerHour = -20.0, headMeters = 30.0)
        assertEquals(0.0, negPump.flowM3PerHour, 1e-6)
        assertEquals(0.0, negPump.hydraulicPowerKw, 1e-6)
        assertEquals(0.0, negPump.electricMotorInputKw, 1e-6)
        assertEquals(0.0, negPump.fluidVelocityMPerSec, 1e-6)

        val cyl = HydraulicCalculator.calculateCylinder(
            pistonDiameterMm = 100.0,
            rodDiameterMm = 50.0,
            strokeMm = 250.0,
            pressureBar = 160.0
        )
        assertTrue("Push force must exceed pull force", cyl.pushForceKn > cyl.pullForceKn)

        val laminar = PipeFlowCalculator.calculatePipeLoss(
            innerDiameterMm = 20.0,
            lengthMeters = 10.0,
            flowRateM3PerHour = 0.05,
            kinematicViscosityCSt = 50.0
        )
        assertTrue("Re < 2300 must use laminar f = 64/Re", abs(laminar.frictionFactor - 64.0 / laminar.reynoldsNumber) < 1e-4)

        val motor = MotorCalculator.calculateMotor(powerKw = 7.5, ratedRpm = 1450.0, poleCount = 4, frequencyHz = 50.0)
        assertEquals(1500.0, motor.syncRpm, 1e-6)
        assertEquals(3.3333, motor.slipPercent, 0.01)

        val heat = HeatCalculator.calculateHeatEnergy(massKg = 10.0, specificHeatJPerKgK = 4186.0, deltaTCelsius = 50.0, durationSeconds = 3600.0)
        assertEquals(2093.0, heat.heatEnergyKiloJoules, 0.1)

        val fit = ToleranceCalculator.calculateFit(50.0, "H7", "g6")
        assertNotNull(fit.minClearanceMicrons)
        assertTrue("H7/g6 must be clearance fit (min clearance > 0)", (fit.minClearanceMicrons ?: 0.0) > 0.0)

        val lenCat = UnitConverterEngine.categories.first { it.id == "length" }
        val mm = lenCat.units.first { it.symbol == "mm" }
        val inch = lenCat.units.first { it.symbol == "in" }
        assertEquals(1.0, UnitConverterEngine.convert(25.4, mm, inch), 1e-5)

        val tempCat = UnitConverterEngine.categories.first { it.id == "temperature" }
        val cUnit = tempCat.units.first { it.symbol == "°C" }
        val fUnit = tempCat.units.first { it.symbol == "°F" }
        assertEquals(212.0, UnitConverterEngine.convert(100.0, cUnit, fUnit), 1e-5)
        assertEquals(0.0, UnitConverterEngine.convert(32.0, fUnit, cUnit), 1e-5)
    }

    @Test
    fun `05 favorites and offline catalogs work across all 9 required modules and survive db reopen`() = runBlocking {
        val allBearings = bearingCatalogRepo.allBearings.first()
        assertTrue("Bearing catalog must have preloaded records offline", allBearings.size >= 20)
        val dimMatch = BearingDimensionMatcher.matchBearings(
            catalog = allBearings,
            innerDiameterMm = 25.0,
            outerDiameterMm = 52.0,
            widthMm = 15.0
        )
        assertTrue("6205 bearing must match offline by dimensions 25x52x15", dimMatch.exactMatches.any { it.bearing.code.contains("6205") })

        val allSeals = sealRepo.allSeals.first()
        assertTrue("Seal catalog must have preloaded records offline", allSeals.size >= 15)
        val sealSearch = SealSearchEngine.searchByDimensions(
            catalog = allSeals,
            innerDiameterMm = 35.0,
            outerDiameterMm = 52.0,
            widthMm = 7.0
        )
        assertTrue("35x52x7 seal must match offline", sealSearch.exactMatches.isNotEmpty())

        val appDbFile = File(context.cacheDir, "qa_verify_app_${System.currentTimeMillis()}.db")
        val sealDbFile = File(context.cacheDir, "qa_verify_seal_${System.currentTimeMillis()}.db")
        if (appDbFile.exists()) appDbFile.delete()
        if (sealDbFile.exists()) sealDbFile.delete()

        try {
            val db1 = Room.databaseBuilder(context, AppDatabase::class.java, appDbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val sdb1 = Room.databaseBuilder(context, SealDatabase::class.java, sealDbFile.absolutePath)
                .allowMainThreadQueries()
                .build()

            val favRepo1 = FavoriteRepository(db1.favoriteDao(), db1.calculationDao(), sdb1.sealCatalogDao(), autoSync = false)
            val calcRepo1 = CalculationRepository(db1.calculationDao())
            val bearing = allBearings.first { it.code.contains("6205") }
            val seal = allSeals.first()

            assertTrue(favRepo1.toggleBearingFavorite(bearing).getOrThrow())
            assertTrue(favRepo1.toggleSealFavorite(seal).getOrThrow())
            val moduleSamples = listOf(
                "gear" to CalculationEntity(title = "Düz Dişli", category = "Dişli", inputSummary = "m=2 z1=20 z2=40", resultSummary = "i=2.0", formulaUsed = "d=m*z", calculationSteps = ""),
                "reducer" to CalculationEntity(title = "Redüktör", category = "Redüktör", inputSummary = "4kW i=15", resultSummary = "T=370 Nm", formulaUsed = "T=9550P/n", calculationSteps = ""),
                "bearing" to CalculationEntity(title = "Rulman Ömrü", category = "Rulman", inputSummary = "Fr=3.5kN C=14.8kN", resultSummary = "L10h=869h", formulaUsed = "L10=(C/P)^p", calculationSteps = ""),
                "mechanics" to CalculationEntity(title = "Mil Eğilme & Burulma", category = "Mukavemet", inputSummary = "Mb=200Nm T=150Nm d=30mm", resultSummary = "σ_eq=124MPa", formulaUsed = "Von Mises", calculationSteps = ""),
                "keyway" to CalculationEntity(title = "Kama Bağlantısı", category = "Kama", inputSummary = "d=50mm T=200Nm", resultSummary = "14x9 EMNİYETLİ", formulaUsed = "DIN 6885-1", calculationSteps = ""),
                "pulley_belt" to CalculationEntity(title = "Kasnak Kayış", category = "Kasnak & Kayış", inputSummary = "D1=125 D2=250 a=450", resultSummary = "L=1498mm", formulaUsed = "V-Kayış", calculationSteps = "")
            )
            moduleSamples.forEach { (key, calc) ->
                assertTrue("Module $key favorite insert failed", favRepo1.toggleCalculationFavorite(calc, explicitModuleKey = key).getOrThrow())
            }
            calcRepo1.save(
                CalculationEntity(
                    title = "Geçmiş Kontrol Hesabı",
                    category = "Pompa",
                    inputSummary = "Q=25 H=45",
                    resultSummary = "P=4.5 kW",
                    formulaUsed = "P=ρgQH",
                    calculationSteps = ""
                )
            )

            assertFalse("Duplicate bearing favorite must be blocked", favRepo1.addBearingFavorite(bearing).getOrThrow())
            val firstCount = favRepo1.allFavorites.first().size
            assertEquals(8, firstCount)

            db1.close()
            sdb1.close()

            val db2 = Room.databaseBuilder(context, AppDatabase::class.java, appDbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val sdb2 = Room.databaseBuilder(context, SealDatabase::class.java, sealDbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val favRepo2 = FavoriteRepository(db2.favoriteDao(), db2.calculationDao(), sdb2.sealCatalogDao(), autoSync = false)
            val persistedFavs = favRepo2.allFavorites.first()
            val persistedCalcs = db2.calculationDao().getAllCalculations().first()

            assertEquals(8, persistedFavs.size)
            assertTrue(persistedCalcs.any { it.title == "Geçmiş Kontrol Hesabı" })

            val gearFav = persistedFavs.first { it.moduleKey == "gear" }
            favRepo2.removeFavorite(gearFav).getOrThrow()
            assertEquals(7, favRepo2.allFavorites.first().size)

            db2.close()
            sdb2.close()
        } finally {
            appDbFile.delete()
            sealDbFile.delete()
        }
    }

    @Test
    fun `06 manifest permissions fileprovider paths security and absence of API keys verify cleanly`() {
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_PROVIDERS
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertFalse("READ_EXTERNAL_STORAGE must NOT be declared", perms.contains(android.Manifest.permission.READ_EXTERNAL_STORAGE))
        assertFalse("READ_MEDIA_IMAGES must NOT be declared", perms.contains("android.permission.READ_MEDIA_IMAGES"))
        assertFalse("READ_MEDIA_VIDEO must NOT be declared", perms.contains("android.permission.READ_MEDIA_VIDEO"))
        assertTrue("INTERNET permission required for Firebase AI", perms.contains(android.Manifest.permission.INTERNET))
        assertTrue("CAMERA permission expected for P4 photo capture", perms.contains(android.Manifest.permission.CAMERA))

        val fp = pkgInfo.providers?.firstOrNull { it.name.contains("FileProvider") }
        assertNotNull("FileProvider must be configured", fp)
        assertFalse("FileProvider must not be exported", fp!!.exported)
        assertTrue("FileProvider must grant temporary URI permissions", fp.grantUriPermissions)

        val resetFileProviderCache = {
            runCatching {
                val field = androidx.core.content.FileProvider::class.java.getDeclaredField("sCache")
                field.isAccessible = true
                (field.get(null) as? MutableMap<*, *>)?.clear()
            }
        }

        // Reset AndroidX FileProvider static sCache (Robolectric rotates temp dataDir per test method while sharing sandbox sCache)
        resetFileProviderCache()
        try {
            // Verify every cache subdirectory shared by the app resolves via FileProvider without throwing
            listOf("reports", "part_photos", "models3d", "technical_drawings", "drawings").forEach { sub ->
                val dir = File(context.cacheDir, sub).apply { mkdirs() }
                val probe = File(dir, "qa_probe.tmp").apply { writeText("ok") }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", probe)
                assertTrue("FileProvider URI for $sub must contain authority", uri.toString().contains(context.packageName))
                probe.delete()
            }
        } finally {
            resetFileProviderCache()
        }

        val fieldNames = BuildConfig::class.java.declaredFields.map { it.name }
        assertFalse("Client app must not expose GEMINI_API_KEY in BuildConfig", fieldNames.contains("GEMINI_API_KEY"))
    }

    private fun assertHorizontallyWithinRoot(tag: String, tolerance: Dp = 1.dp) {
        val rootBounds: DpRect = composeRule.onNodeWithTag("qa_responsive_root").getBoundsInRoot()
        val nodeBounds: DpRect = composeRule.onNodeWithTag(tag).getBoundsInRoot()
        assertTrue("Node '$tag' overflows left", nodeBounds.left >= rootBounds.left - tolerance)
        assertTrue("Node '$tag' overflows right (${nodeBounds.right} > ${rootBounds.right})", nodeBounds.right <= rootBounds.right + tolerance)
        assertTrue("Node '$tag' width must be > 0", nodeBounds.width > 0.dp)
    }

    @Test
    fun `07 core calculation and assistant screens adapt across 360dp 600dp 840dp landscape and large font without overflow`() {
        val viewports = listOf(
            Triple(360.dp, 640.dp, 1.4f),
            Triple(393.dp, 851.dp, 1.0f),
            Triple(600.dp, 960.dp, 1.0f),
            Triple(840.dp, 1200.dp, 1.0f),
            Triple(840.dp, 360.dp, 1.0f)
        )

        val currentViewportIdx = androidx.compose.runtime.mutableIntStateOf(0)
        val currentScreenIdx = androidx.compose.runtime.mutableIntStateOf(0)

        composeRule.setContent {
            val (w, h, scale) = viewports[currentViewportIdx.intValue]
            val screenIdx = currentScreenIdx.intValue
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = scale),
                LocalFavoriteRepository provides favoriteRepo
            ) {
                KaplanMekanikTheme {
                    Box(
                        modifier = Modifier
                            .size(width = w, height = h)
                            .testTag("qa_responsive_root")
                    ) {
                        ProvideKaplanLayoutInfo {
                            when (screenIdx) {
                                0 -> GearScreen(repository = calcRepo, onNavigateBack = {})
                                1 -> ReducerScreen(repository = calcRepo, onNavigateBack = {})
                                2 -> BearingScreen(repository = calcRepo, onNavigateBack = {})
                                3 -> MechanicsScreen(repository = calcRepo, keywayRepository = keywayRepo, onNavigateBack = {})
                                else -> AssistantScreen(
                                    onNavigateBack = {},
                                    bearingCatalogRepository = bearingCatalogRepo,
                                    sealCatalogRepository = sealRepo
                                )
                            }
                        }
                    }
                }
            }
        }

        for (vIdx in viewports.indices) {
            currentViewportIdx.intValue = vIdx

            // 0..3: Core calculation screens
            for (sIdx in 0..3) {
                currentScreenIdx.intValue = sIdx
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("btn_navigate_back").assertIsDisplayed()
                assertHorizontallyWithinRoot("btn_navigate_back")
            }

            // 4: Assistant screen (Chat + P4 Vision + P5 Doc tabs)
            currentScreenIdx.intValue = 4
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("p4_mode_tab_chat").assertIsDisplayed()
            composeRule.onNodeWithTag("p4_mode_tab_vision").assertIsDisplayed()
            composeRule.onNodeWithTag("p5_mode_tab_doc").assertIsDisplayed()
            assertHorizontallyWithinRoot("p4_mode_tab_chat")
            assertHorizontallyWithinRoot("p5_mode_tab_doc")
        }
    }
}
