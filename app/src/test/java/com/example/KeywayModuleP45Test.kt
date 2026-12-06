package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.KeywayStandardRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.domain.calculations.KeywayCalculator
import com.example.domain.calculations.KeywayOperatingCondition
import com.example.domain.calculations.KeywaySafetyTier
import com.example.domain.calculations.KeywayType
import com.example.domain.drawing.KeywayTechnicalDrawingGenerator
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.MechanicsScreen
import com.example.ui.theme.KaplanMekanikTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class KeywayModuleP45Test {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var keywayRepo: KeywayStandardRepository
    private lateinit var favoriteRepo: FavoriteRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        calcRepo = CalculationRepository(appDb.calculationDao())
        keywayRepo = KeywayStandardRepository(appDb.keywayStandardDao(), autoSync = false)
        runBlocking {
            keywayRepo.syncVerifiedStandards()
        }
        favoriteRepo = FavoriteRepository(
            favoriteDao = appDb.favoriteDao(),
            calculationDao = appDb.calculationDao(),
            sealCatalogDao = null,
            autoSync = false
        )
    }

    @After
    fun teardown() {
        appDb.close()
    }

    private fun launchKeywayScreen() {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        MechanicsScreen(
                            repository = calcRepo,
                            keywayRepository = keywayRepo,
                            initialTab = 4,
                            onNavigateBack = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun domain_din6885AutoLookupAndOutOfRangeBoundaries_areAccurate() {
        val pairs = listOf(
            6.0 to (2.0 to 2.0),
            20.0 to (6.0 to 6.0),
            30.0 to (8.0 to 7.0),
            40.0 to (12.0 to 8.0),
            45.0 to (14.0 to 9.0),
            200.0 to (45.0 to 25.0)
        )
        pairs.forEach { (d, expectedBH) ->
            val res = KeywayCalculator.calculate(
                shaftDiameterMm = d,
                torqueNm = 150.0,
                allowableShearMpa = 74.0,
                allowableCrushingMpa = 113.6,
                hubLengthMm = 80.0,
                deductRoundedEnds = true
            )
            assertEquals("Width b for d=$d", expectedBH.first, res.keyWidthB_Mm, 0.01)
            assertEquals("Height h for d=$d", expectedBH.second, res.keyHeightH_Mm, 0.01)
            assertTrue("d=$d must be inside DIN 6885-1", res.standardVerification.isDiameterInStandardRange)
        }

        val tooSmall = KeywayCalculator.calculate(shaftDiameterMm = 5.0, torqueNm = 10.0)
        assertNull(tooSmall.matchedStandard)
        assertEquals("ARALIK DIŞI", tooSmall.safetyStatusLabel)
        assertEquals(KeywaySafetyTier.UNSAFE_RED, tooSmall.safetyTier)

        val tooLarge = KeywayCalculator.calculate(shaftDiameterMm = 250.0, torqueNm = 1000.0)
        assertNull(tooLarge.matchedStandard)
        assertEquals("ARALIK DIŞI", tooLarge.safetyStatusLabel)
        assertEquals(KeywaySafetyTier.UNSAFE_RED, tooLarge.safetyTier)
    }

    @Test
    fun domain_keyTypeFormABC_effectiveLengthAndOperatingFactorKa_computeCorrectly() {
        val baseTorque = 240.0
        val d = 40.0 // b=12, h=8
        val fixedLen = 40.0

        val resA = KeywayCalculator.calculate(
            shaftDiameterMm = d,
            manualLengthMm = fixedLen,
            keyType = KeywayType.PARALLEL_FORM_A,
            torqueNm = baseTorque,
            allowableShearMpa = 74.0,
            allowableCrushingMpa = 113.6,
            hubLengthMm = 60.0,
            deductRoundedEnds = true
        )
        val resB = KeywayCalculator.calculate(
            shaftDiameterMm = d,
            manualLengthMm = fixedLen,
            keyType = KeywayType.PARALLEL_FORM_B,
            torqueNm = baseTorque,
            allowableShearMpa = 74.0,
            allowableCrushingMpa = 113.6,
            hubLengthMm = 60.0,
            deductRoundedEnds = true
        )
        val resC = KeywayCalculator.calculate(
            shaftDiameterMm = d,
            manualLengthMm = fixedLen,
            keyType = KeywayType.PARALLEL_FORM_C,
            torqueNm = baseTorque,
            allowableShearMpa = 74.0,
            allowableCrushingMpa = 113.6,
            hubLengthMm = 60.0,
            deductRoundedEnds = true
        )

        // Form A: 40 - 12 = 28 mm, Form C: 40 - 6 = 34 mm, Form B: 40 mm
        assertEquals(28.0, resA.effectiveContactLengthMm ?: 0.0, 0.01)
        assertEquals(40.0, resB.effectiveContactLengthMm ?: 0.0, 0.01)
        assertEquals(34.0, resC.effectiveContactLengthMm ?: 0.0, 0.01)

        // Smaller effective contact area in Form A leads to higher stress than Form C and Form B
        assertTrue(resA.actualCrushingStressMpa!! > resC.actualCrushingStressMpa!!)
        assertTrue(resC.actualCrushingStressMpa!! > resB.actualCrushingStressMpa!!)

        // Operating condition K_A = 1.75 increases design torque and required length
        val resSteady = KeywayCalculator.calculate(
            shaftDiameterMm = d,
            keyType = KeywayType.PARALLEL_FORM_A,
            torqueNm = baseTorque,
            allowableShearMpa = 74.0,
            allowableCrushingMpa = 113.6,
            hubLengthMm = 80.0,
            operatingCondition = KeywayOperatingCondition.STEADY,
            deductRoundedEnds = true
        )
        val resHeavy = KeywayCalculator.calculate(
            shaftDiameterMm = d,
            keyType = KeywayType.PARALLEL_FORM_A,
            torqueNm = baseTorque,
            allowableShearMpa = 74.0,
            allowableCrushingMpa = 113.6,
            hubLengthMm = 80.0,
            operatingCondition = KeywayOperatingCondition.HEAVY_SHOCK,
            deductRoundedEnds = true
        )
        assertEquals(baseTorque, resSteady.designTorqueNm ?: 0.0, 0.01)
        assertEquals(baseTorque * 1.75, resHeavy.designTorqueNm ?: 0.0, 0.01)
        assertTrue(resHeavy.requiredMinLengthMm!! > resSteady.requiredMinLengthMm!!)
    }

    @Test
    fun domain_gg25UnverifiedMaterial_doesNotFabricateYieldStrength() {
        assertNull("GG-25 has no verified yield strength and must return null", KeywayCalculator.resolveAllowableStresses("gg25"))
        assertNull(
            "Shaft+Hub triplet with GG-25 must return null instead of inventing values",
            KeywayCalculator.resolveShaftKeyHubAllowableStresses("c45", "gg25", "c45")
        )
        val reason = KeywayCalculator.getUnverifiedMaterialReason("gg25")
        assertNotNull(reason)
        assertTrue(reason!!.contains("EN-GJL-250") || reason.contains("GG-25"))
    }

    @Test
    fun domain_pdfAndShareGeneration_createValid2PageEngineeringReport() {
        val stress = KeywayCalculator.resolveShaftKeyHubAllowableStresses("c45", "s355j2", "c45")!!
        val res = KeywayCalculator.calculate(
            shaftDiameterMm = 30.0,
            keyType = KeywayType.PARALLEL_FORM_C,
            torqueNm = 110.0,
            allowableShearMpa = stress.first,
            allowableCrushingMpa = stress.second,
            hubLengthMm = 50.0,
            operatingCondition = KeywayOperatingCondition.LIGHT_SHOCK,
            deductRoundedEnds = true,
            shaftMaterialNote = "C45 (1.0503)",
            hubMaterialNote = "S355J2 (1.0577)"
        )
        val shareText = KeywayTechnicalDrawingGenerator.buildKeywayShareText(res)
        assertTrue(shareText.contains("DIN 6885-C"))
        assertTrue(shareText.contains("L_etkin"))
        assertTrue(shareText.contains("Roloff/Matek"))

        val pdfFile = KeywayTechnicalDrawingGenerator.createKeywayPdfFile(context, res)
        assertNotNull("PDF file must be created", pdfFile)
        assertTrue("PDF file must exist and be non-empty", pdfFile!!.exists() && pdfFile.length() > 500L)
        assertTrue("PDF file name must end with .pdf", pdfFile.name.endsWith(".pdf"))
        com.tom_roush.pdfbox.pdmodel.PDDocument.load(pdfFile).use { doc ->
            assertEquals("Keyway engineering PDF must contain 2 pages", 2, doc.numberOfPages)
        }
        pdfFile.delete()
    }

    @Test
    fun ui_tabsDiameterSyncCustomOverrideResetAndGg25Honesty_allWorkEndToEnd() {
        launchKeywayScreen()

        // Hero & 4 tabs displayed
        composeRule.onNodeWithTag("text_keyway_hero_title").assertIsDisplayed()
        composeRule.onNodeWithTag("keyway_tab_calc").assertIsDisplayed()
        composeRule.onNodeWithTag("keyway_tab_standards").assertIsDisplayed()
        composeRule.onNodeWithTag("keyway_tab_drawing").assertIsDisplayed()
        composeRule.onNodeWithTag("keyway_tab_report").assertIsDisplayed()

        // Default d=45 -> 14 x 9 mm
        composeRule.onNodeWithTag("text_keyway_recommended_size").performScrollTo().assertTextContains("14 × 9", substring = true)

        // Change diameter via Ø30 mm chip -> auto-updates b x h to 8 x 7
        composeRule.onNodeWithTag("input_keyway_shaft_d").performScrollTo()
        composeRule.onNodeWithTag("chip_keyway_d_30").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("text_keyway_recommended_size").performScrollTo().assertTextContains("8 × 7", substring = true)

        // Edit custom width b=10 (non-standard for d=30) -> triggers STANDART DIŞI + reset button
        composeRule.onNodeWithTag("input_keyway_width_b").performScrollTo().performTextReplacement("10")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("badge_keyway_status").performScrollTo().assertTextContains("STANDART DIŞI", substring = true)
        composeRule.onNodeWithTag("text_keyway_nonstandard_hint").performScrollTo().assertIsDisplayed()

        // Reset back to DIN 6885 standard
        composeRule.onNodeWithTag("btn_keyway_reset_standard").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("text_keyway_recommended_size").performScrollTo().assertTextContains("8 × 7", substring = true)

        // Switch key type to Form C & Operating Condition to Heavy Shock
        composeRule.onNodeWithTag("btn_key_type_c").performScrollTo().performClick()
        composeRule.onNodeWithTag("chip_shaft_mat_c45").performScrollTo()
        composeRule.onNodeWithTag("btn_key_cond_heavy").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("banner_keyway_used_standard").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Kullanılan Standart: DIN 6885-C").assertIsDisplayed()

        // Select GG-25 hub -> must show honest missing-data warning banner and manual stress inputs
        composeRule.onNodeWithTag("input_keyway_min_shear_s").performScrollTo()
        composeRule.onNodeWithTag("chip_hub_mat_gg25").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("banner_missing_material_data").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("input_keyway_shear_allow").performScrollTo().performTextReplacement("70")
        composeRule.onNodeWithTag("input_keyway_crush_allow").performScrollTo().performTextReplacement("100")
        composeRule.waitForIdle()

        // Switch to Standartlar tab
        composeRule.onNodeWithTag("keyway_tab_standards").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("panel_keyway_standards_tab").assertIsDisplayed()

        // Switch to Çizim tab
        composeRule.onNodeWithTag("keyway_tab_drawing").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("panel_keyway_drawing_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_keyway_technical_drawing").assertIsDisplayed()

        // Switch to Rapor tab and save + favorite
        composeRule.onNodeWithTag("keyway_tab_report").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("panel_keyway_report_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_keyway_report_save").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_keyway_report_favorite").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_top_favorite").performClick()
        composeRule.waitForIdle()

        runBlocking {
            val savedHistory = calcRepo.getSnapshot()
            assertTrue("Calculation history must store keyway result", savedHistory.any { it.category == "Kama Hesaplama" })
            val favKeys = favoriteRepo.favoriteUniqueKeys.first()
            assertTrue("Tool bookmark TOOL|keyway must exist", "TOOL|keyway" in favKeys)
            assertTrue("Calculation favorite for keyway must exist", favKeys.any { it.startsWith("CALC|keyway|") })
        }
    }

    @Test
    fun domain_invalidCustomCrossSectionDimensions_areRejectedWithoutSilentStandardFallback() {
        val base = mapOf(
            "shaftDiameterMm" to 40.0,
            "torqueNm" to 120.0,
            "allowableShearMpa" to 74.0,
            "allowableCrushingMpa" to 113.6,
            "hubLengthMm" to 60.0
        )
        val results = listOf(
            KeywayCalculator.calculate(
                shaftDiameterMm = base.getValue("shaftDiameterMm"),
                torqueNm = base.getValue("torqueNm"),
                allowableShearMpa = base.getValue("allowableShearMpa"),
                allowableCrushingMpa = base.getValue("allowableCrushingMpa"),
                hubLengthMm = base.getValue("hubLengthMm"),
                customWidthB_Mm = -1.0
            ),
            KeywayCalculator.calculate(
                shaftDiameterMm = base.getValue("shaftDiameterMm"),
                torqueNm = base.getValue("torqueNm"),
                allowableShearMpa = base.getValue("allowableShearMpa"),
                allowableCrushingMpa = base.getValue("allowableCrushingMpa"),
                hubLengthMm = base.getValue("hubLengthMm"),
                customHeightH_Mm = 0.0
            ),
            KeywayCalculator.calculate(
                shaftDiameterMm = base.getValue("shaftDiameterMm"),
                torqueNm = base.getValue("torqueNm"),
                allowableShearMpa = base.getValue("allowableShearMpa"),
                allowableCrushingMpa = base.getValue("allowableCrushingMpa"),
                hubLengthMm = base.getValue("hubLengthMm"),
                customShaftDepthT1_Mm = Double.NaN
            ),
            KeywayCalculator.calculate(
                shaftDiameterMm = base.getValue("shaftDiameterMm"),
                torqueNm = base.getValue("torqueNm"),
                allowableShearMpa = base.getValue("allowableShearMpa"),
                allowableCrushingMpa = base.getValue("allowableCrushingMpa"),
                hubLengthMm = base.getValue("hubLengthMm"),
                customHubDepthT2_Mm = Double.POSITIVE_INFINITY
            )
        )

        results.forEach { result ->
            assertEquals(KeywaySafetyTier.UNSAFE_RED, result.safetyTier)
            assertFalse(result.isAllChecksPassed)
            assertTrue(result.failedChecks.any { it.contains("Geçersiz Özel") })
        }
    }

    @Test
    fun domain_manualKeyLengthExceedingHub_isReportedAndContactIsCapped() {
        val result = KeywayCalculator.calculate(
            shaftDiameterMm = 40.0,
            manualLengthMm = 70.0,
            keyType = KeywayType.PARALLEL_FORM_B,
            torqueNm = 120.0,
            allowableShearMpa = 74.0,
            allowableCrushingMpa = 113.6,
            hubLengthMm = 60.0,
            deductRoundedEnds = true
        )

        assertEquals(70.0, result.recommendedStandardLengthMm ?: 0.0, 0.01)
        assertEquals(60.0, result.effectiveContactLengthMm ?: 0.0, 0.01)
        assertTrue(result.exceedsHubLength)
        assertEquals(KeywaySafetyTier.UNSAFE_RED, result.safetyTier)
        assertFalse(result.isAllChecksPassed)
        assertTrue(result.failedChecks.any { it.contains("göbek uzunluğunu") })
    }

}
