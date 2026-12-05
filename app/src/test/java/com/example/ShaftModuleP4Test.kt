package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.CalculationEntity
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.KeywayStandardRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.MaterialRepository
import com.example.domain.calculations.MechanicsCalculator
import com.example.domain.calculations.MechanicsCalculator.ShaftLoadingMode
import com.example.domain.calculations.MechanicsCalculator.SteppedShaftGeometry
import com.example.domain.history.HistoryParameterExtractor
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.MechanicsScreen
import com.example.ui.screens.buildShaftHistoryEntity
import com.example.ui.screens.buildShaftPdfReportPayload
import com.example.ui.screens.buildShaftShareReportText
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
import kotlin.math.PI
import kotlin.math.cbrt
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class ShaftModuleP4Test {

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
        keywayRepo = KeywayStandardRepository(appDb.keywayStandardDao())
        runBlocking {
            kotlinx.coroutines.delay(100)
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

    @Test
    fun domain_torsionBendingCombinedAndAxialFormulas_matchEngineeringMechanics() {
        val torsionRes = MechanicsCalculator.calculateShaftDesign(
            powerKw = 15.0,
            rpm = 1450.0,
            torqueNm = null,
            bendingMomentNm = 420.0,
            axialForceN = 0.0,
            targetSafetyFactor = 2.0,
            yieldStrengthMpa = 355.0,
            loadingMode = ShaftLoadingMode.TORSION_ONLY
        )
        assertEquals(0.0, torsionRes.effectiveBendingMomentNm, 1e-6)
        assertEquals(0.0, torsionRes.bendingStressMpa, 1e-6)
        assertEquals(98.79, torsionRes.effectiveTorqueNm, 0.05)

        val sigmaAllow = 355.0 / 2.0
        val expectedTorsionDMin = cbrt((16.0 * sqrt(3.0) * torsionRes.effectiveTorqueNm * 1000.0) / (PI * sigmaAllow))
        assertEquals(expectedTorsionDMin, torsionRes.requiredMinDiameterMm, 0.05)
        assertTrue(torsionRes.recommendedStandardDiameterMm >= torsionRes.requiredMinDiameterMm)

        val bendingRes = MechanicsCalculator.calculateShaftDesign(
            powerKw = 15.0,
            rpm = 1450.0,
            torqueNm = null,
            bendingMomentNm = 420.0,
            axialForceN = 0.0,
            targetSafetyFactor = 2.0,
            yieldStrengthMpa = 355.0,
            loadingMode = ShaftLoadingMode.BENDING_ONLY
        )
        assertEquals(0.0, bendingRes.effectiveTorqueNm, 1e-6)
        assertEquals(0.0, bendingRes.torsionStressMpa, 1e-6)
        val expectedBendDMin = cbrt((32.0 * 420.0 * 1000.0) / (PI * sigmaAllow))
        assertEquals(expectedBendDMin, bendingRes.requiredMinDiameterMm, 0.05)

        val combinedNoAxial = MechanicsCalculator.calculateShaftDesign(
            powerKw = 15.0,
            rpm = 1450.0,
            torqueNm = null,
            bendingMomentNm = 420.0,
            axialForceN = 0.0,
            targetSafetyFactor = 2.0,
            yieldStrengthMpa = 355.0,
            loadingMode = ShaftLoadingMode.COMBINED_BENDING_TORSION
        )
        val combinedWithAxial = MechanicsCalculator.calculateShaftDesign(
            powerKw = 15.0,
            rpm = 1450.0,
            torqueNm = null,
            bendingMomentNm = 420.0,
            axialForceN = 12000.0,
            targetSafetyFactor = 2.0,
            yieldStrengthMpa = 355.0,
            loadingMode = ShaftLoadingMode.COMBINED_BENDING_TORSION
        )
        assertTrue(combinedWithAxial.requiredMinDiameterMm > combinedNoAxial.requiredMinDiameterMm)
        assertTrue(combinedWithAxial.axialStressMpa > 0.0)
        assertTrue(combinedWithAxial.isSuitable)
    }

    @Test
    fun domain_steppedGeometryFilletWarningAndRayleighCriticalSpeed_behaveAccurately() {
        val weakGeom = SteppedShaftGeometry(
            d1Mm = 18.0,
            l1Mm = 120.0,
            d2Mm = 45.0,
            l2Mm = 260.0,
            d3Mm = 32.0,
            l3Mm = 120.0,
            filletRadiusMm = 0.4
        )
        val steppedRes = MechanicsCalculator.calculateShaftDesign(
            powerKw = 22.0,
            rpm = 1450.0,
            torqueNm = null,
            bendingMomentNm = 500.0,
            axialForceN = 0.0,
            targetSafetyFactor = 2.0,
            yieldStrengthMpa = 355.0,
            loadingMode = ShaftLoadingMode.COMBINED_BENDING_TORSION,
            steppedGeometry = weakGeom,
            useSteppedSections = true,
            addedRotorMassKg = 35.0
        )
        assertEquals(3, steppedRes.steppedChecks.size)
        assertFalse("Weak d1=18mm section should fail safety check", steppedRes.isSuitable)
        assertTrue(steppedRes.filletRadiusRatioNote.contains("Kt", ignoreCase = true))

        val slenderCrit = MechanicsCalculator.calculateCriticalSpeedRpm(
            geometry = SteppedShaftGeometry(d1Mm = 25.0, l1Mm = 300.0, d2Mm = 25.0, l2Mm = 400.0, d3Mm = 25.0, l3Mm = 300.0),
            operatingRpm = 1450.0,
            addedRotorMassKg = 40.0
        )
        val stifferCrit = MechanicsCalculator.calculateCriticalSpeedRpm(
            geometry = SteppedShaftGeometry(d1Mm = 50.0, l1Mm = 300.0, d2Mm = 50.0, l2Mm = 400.0, d3Mm = 50.0, l3Mm = 300.0),
            operatingRpm = 1450.0,
            addedRotorMassKg = 40.0
        )
        assertTrue(stifferCrit.criticalSpeedRpm > slenderCrit.criticalSpeedRpm)

        val steppedGeomForCrit = SteppedShaftGeometry(d1Mm = 30.0, l1Mm = 300.0, d2Mm = 35.0, l2Mm = 400.0, d3Mm = 30.0, l3Mm = 300.0)
        val steppedCritBase = MechanicsCalculator.calculateCriticalSpeedRpm(
            geometry = steppedGeomForCrit,
            operatingRpm = 1000.0,
            addedRotorMassKg = 40.0
        )
        val resonantCrit = MechanicsCalculator.calculateCriticalSpeedRpm(
            geometry = steppedGeomForCrit,
            operatingRpm = steppedCritBase.criticalSpeedRpm,
            addedRotorMassKg = 40.0
        )
        assertFalse("Operating near critical speed must trigger resonance warning", resonantCrit.isResonanceSafe)
    }

    @Test
    fun domain_historyParameterExtractor_parsesShaftRecordWithoutCommaCorruption() {
        val calc = CalculationEntity(
            title = "Mil ve Şaft: Ø40 mm (Sadece Burulma)",
            category = "Mukavemet",
            inputSummary = "P=15.00 kW, n=1450 rpm, T=98.79 Nm, Mb=0.00 Nm, Fa=1200 N, C45 İmalat & Islah Çeliği",
            resultSummary = "d_min=24.10 mm, d_std=25.00 mm, σ_eq=112.00 MPa, S=3.17"
        )
        val payload = HistoryParameterExtractor.extractPayload(calc)
        assertEquals("mechanics", payload.route)
        assertEquals("15.00", payload.params["p"])
        assertEquals("1450", payload.params["n"])
        assertEquals("1200", payload.params["fa"])
    }

    @Test
    fun ui_hubRenders9MenuItems5Tabs_andExecutesFullWorkflowWithoutIso281Misattribution() {
        var guideOpened = false
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        MechanicsScreen(
                            repository = calcRepo,
                            keywayRepository = keywayRepo,
                            onOpenGuide = { guideOpened = true },
                            onNavigateBack = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Screen 1: Hub 5 quick tabs
        listOf(
            "shaft_hub_tab_calc",
            "shaft_hub_tab_standards",
            "shaft_hub_tab_materials",
            "shaft_hub_tab_catalog",
            "shaft_hub_tab_guide"
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }

        // Screen 1: 9 menu options
        val menuTags = listOf(
            "menu_shaft_diameter",
            "menu_shaft_stepped",
            "menu_shaft_torsion",
            "menu_shaft_bending",
            "menu_shaft_combined",
            "menu_shaft_critical_speed",
            "menu_shaft_material",
            "menu_shaft_keyway",
            "menu_shaft_pdf_report"
        )
        menuTags.forEach { tag ->
            composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
                .onFirst()
                .performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }

        // Open Mil Çapı Hesaplama (P4.2) from Hub -> Calculator Inputs -> Calculate -> Results
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag("menu_shaft_diameter"))
        composeRule.onNodeWithTag("menu_shaft_diameter").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("input_shaft_power_kw").assertIsDisplayed()
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag("btn_shaft_calculate"))
        composeRule.onNodeWithTag("btn_shaft_calculate").performClick()
        composeRule.waitForIdle()

        // Results view: verify standards card exists and does not falsely cite ISO 281 as a shaft standard
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag("card_shaft_standards"))
        composeRule.onNodeWithTag("card_shaft_standards").assertIsDisplayed()
        composeRule.onNodeWithText("DIN 743, von Mises, DIN 6885-1, ISO 286").assertIsDisplayed()
        composeRule.onNodeWithText("ISO 281", substring = true).assertDoesNotExist()

        // Save to Favorites & History
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag("btn_shaft_favorite"))
        composeRule.onNodeWithTag("btn_shaft_favorite").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            runBlocking { favoriteRepo.allFavorites.first().any { it.moduleKey == "mechanics" } }
        }
        val calcs = runBlocking { calcRepo.allCalculations.first() }
        assertTrue("Expected saved shaft calculation in Room history", calcs.any { it.title.startsWith("Mil ve Şaft:") })

        // Back to Hub and test Standards + Materials + Catalog + Rehber + Keyway
        composeRule.onNodeWithTag("btn_navigate_back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shaft_hub_tab_standards").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Mil ve Şaft Tasarım Standartları").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_navigate_back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shaft_hub_tab_materials").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_shaft_material_search").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_navigate_back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shaft_hub_tab_catalog").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Standart Mil Çapları ve DIN 6885 Kama Kataloğu").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_navigate_back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shaft_hub_tab_guide").performClick()
        assertTrue("Rehber tab should invoke onOpenGuide callback", guideOpened)

        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag("menu_shaft_keyway"))
        composeRule.onNodeWithTag("menu_shaft_keyway").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_keyway_save").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-mdpi")
    fun ui_narrow320dpViewport_keepsShaftCalculatorAndResultActionsWithinBoundsAnd48dp() {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        Box(
                            modifier = Modifier
                                .size(width = 320.dp, height = 640.dp)
                                .testTag("p4_narrow_root")
                        ) {
                            MechanicsScreen(
                                repository = calcRepo,
                                keywayRepository = keywayRepo,
                                initialTab = 0,
                                onNavigateBack = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        listOf(
            "shaft_hub_tab_calc",
            "shaft_hub_tab_standards",
            "shaft_hub_tab_materials",
            "shaft_hub_tab_catalog",
            "shaft_hub_tab_guide"
        ).forEach { tag ->
            assertNodeWithinBoundsAndMinHeight(tag)
        }
        composeRule.onNodeWithTag("shaft_hub_tab_calc").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag("btn_shaft_calculate"))
        assertNodeWithinBoundsAndMinHeight("btn_shaft_calculate")

        composeRule.onNodeWithTag("btn_shaft_calculate").performClick()
        composeRule.waitForIdle()

        listOf("btn_shaft_favorite", "btn_shaft_share", "btn_shaft_pdf").forEach { tag ->
            composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
                .onFirst()
                .performScrollToNode(hasTestTag(tag))
            assertNodeWithinBoundsAndMinHeight(tag)
        }
    }

    @Test
    fun ui_p42_allInputFields_autoAndManualTorque9550_loadingMode_material_geometryAndValidation() {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        MechanicsScreen(
                            repository = calcRepo,
                            keywayRepository = keywayRepo,
                            initialTab = 1,
                            onNavigateBack = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // 1. 4 navigation tabs
        listOf("shaft_tab_inputs", "shaft_tab_results", "shaft_tab_drawing", "shaft_tab_report").forEach { tag ->
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }

        // 2. All Load & Working Parameters fields + Auto Torque (T = 9550 * P / n)
        listOf(
            "input_shaft_power_kw",
            "input_shaft_rpm",
            "input_shaft_torque_nm",
            "input_shaft_bending_nm",
            "input_shaft_axial_n",
            "input_shaft_safety",
            "btn_shaft_material_picker",
            "input_shaft_allowable_mpa"
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
        }

        composeRule.onNodeWithTag("input_shaft_power_kw").performScrollTo().performTextReplacement("30")
        composeRule.onNodeWithTag("input_shaft_rpm").performScrollTo().performTextReplacement("1500")
        composeRule.waitForIdle()
        // T = 9550 * 30 / 1500 = 191.00
        composeRule.onNodeWithTag("input_shaft_torque_nm").assertTextContains("191.00")

        // Switch to Manual by typing directly into Torque, then change Power -> Manual Torque stays intact
        composeRule.onNodeWithTag("input_shaft_torque_nm").performScrollTo().performTextReplacement("250.00")
        composeRule.onNodeWithTag("input_shaft_power_kw").performScrollTo().performTextReplacement("20")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_shaft_torque_nm").assertTextContains("250.00")

        // Tap Auto Torque button -> recalculates T = 9550 * 20 / 1500 = 127.33
        composeRule.onNodeWithTag("btn_shaft_auto_torque").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_shaft_torque_nm").assertTextContains("127.33")

        // 3. Verified Material Selection (C45, S235, S355, 42CrMo4, Paslanmaz)
        composeRule.onNodeWithTag("btn_shaft_material_picker").performScrollTo().performClick()
        composeRule.waitForIdle()
        listOf(
            "shaft_quick_material_c45",
            "shaft_quick_material_s235jr",
            "shaft_quick_material_s355j2",
            "shaft_quick_material_4140",
            "shaft_quick_material_aisi304",
            "shaft_quick_material_aisi316"
        ).forEach { chipTag ->
            composeRule.onNodeWithTag(chipTag).assertExists()
        }
        // Select 42CrMo4 (Re=750 MPa, S=2.00 -> sigma_em=375.00 MPa)
        composeRule.onNodeWithTag("shaft_quick_material_4140").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_shaft_allowable_mpa").performScrollTo().assertTextContains("375.00")

        // 4. Loading Mode Selection
        scrollListToTag("shaft_load_torsion")
        composeRule.onNodeWithTag("shaft_load_torsion").performClick()
        composeRule.waitForIdle()
        scrollListToTag("text_shaft_active_formula")
        composeRule.onNodeWithTag("text_shaft_active_formula").assertTextContains("16·T", substring = true)

        scrollListToTag("shaft_load_bending")
        composeRule.onNodeWithTag("shaft_load_bending").performClick()
        composeRule.waitForIdle()
        scrollListToTag("text_shaft_active_formula")
        composeRule.onNodeWithTag("text_shaft_active_formula").assertTextContains("32·M", substring = true)

        scrollListToTag("shaft_load_combined")
        composeRule.onNodeWithTag("shaft_load_combined").performClick()
        composeRule.waitForIdle()
        scrollListToTag("text_shaft_active_formula")
        composeRule.onNodeWithTag("text_shaft_active_formula").assertTextContains("σ_eq", substring = true)

        // 5. Stepped Shaft Geometry live CAD update + collapsible toggle
        scrollListToTag("canvas_shaft_geometry")
        composeRule.onNodeWithTag("canvas_shaft_geometry").assertIsDisplayed()
        scrollListToTag("input_shaft_d2")
        composeRule.onNodeWithTag("input_shaft_d2").performTextReplacement("44")
        scrollListToTag("input_shaft_l2")
        composeRule.onNodeWithTag("input_shaft_l2").performTextReplacement("120")
        composeRule.waitForIdle()
        scrollListToTag("canvas_shaft_geometry")
        composeRule.onNodeWithTag("canvas_shaft_geometry")
            .assertContentDescriptionContains("d2=44 mm", substring = true)
        composeRule.onNodeWithTag("canvas_shaft_geometry")
            .assertContentDescriptionContains("L2=120 mm", substring = true)

        // Collapse and re-expand Geometry section
        scrollListToTag("btn_toggle_geometry_section")
        composeRule.onNodeWithTag("btn_toggle_geometry_section").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("canvas_shaft_geometry").assertDoesNotExist()
        scrollListToTag("btn_toggle_geometry_section")
        composeRule.onNodeWithTag("btn_toggle_geometry_section").performClick()
        composeRule.waitForIdle()
        scrollListToTag("canvas_shaft_geometry")
        composeRule.onNodeWithTag("canvas_shaft_geometry").assertIsDisplayed()

        // 6. Validation blocks invalid inputs (zero rpm, negative diameter) before engine navigation
        scrollListToTag("input_shaft_rpm")
        composeRule.onNodeWithTag("input_shaft_rpm").performTextReplacement("0")
        scrollListToTag("input_shaft_d1")
        composeRule.onNodeWithTag("input_shaft_d1").performTextReplacement("-10")
        scrollListToTag("btn_shaft_calculate")
        composeRule.onNodeWithTag("btn_shaft_calculate").performClick()
        composeRule.waitForIdle()
        scrollListToTag("card_shaft_validation_error")
        composeRule.onNodeWithTag("card_shaft_validation_error").assertIsDisplayed()
        composeRule.onNodeWithTag("card_shaft_standards").assertDoesNotExist()

        // Fix invalid fields -> Hesapla invokes engine and opens Sonuçlar
        scrollListToTag("input_shaft_rpm")
        composeRule.onNodeWithTag("input_shaft_rpm").performTextReplacement("1500")
        scrollListToTag("input_shaft_d1")
        composeRule.onNodeWithTag("input_shaft_d1").performTextReplacement("25")
        scrollListToTag("btn_shaft_calculate")
        composeRule.onNodeWithTag("btn_shaft_calculate").performClick()
        composeRule.waitForIdle()
        scrollListToTag("card_shaft_standards")
        composeRule.onNodeWithTag("card_shaft_standards").assertIsDisplayed()
    }

    @Test
    fun ui_p43_resultsScreen_rendersDynamicMetricsFormulasBlueStandardsAndCollapsiblePanel() {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        MechanicsScreen(
                            repository = calcRepo,
                            keywayRepository = keywayRepo,
                            initialTab = 1,
                            onNavigateBack = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Enter custom inputs: P=30 kW, n=1500 rpm -> T = 9550*30/1500 = 191.00 Nm, M=500 Nm
        composeRule.onNodeWithTag("input_shaft_power_kw").performScrollTo().performTextReplacement("30")
        composeRule.onNodeWithTag("input_shaft_rpm").performScrollTo().performTextReplacement("1500")
        composeRule.onNodeWithTag("input_shaft_bending_nm").performScrollTo().performTextReplacement("500")
        composeRule.waitForIdle()

        scrollListToTag("btn_shaft_calculate")
        composeRule.onNodeWithTag("btn_shaft_calculate").performClick()
        composeRule.waitForIdle()

        // 1. Hero banner & Results card
        composeRule.onNodeWithTag("text_results_hero_title").assertIsDisplayed()
        composeRule.onNodeWithTag("text_results_hero_title").assertTextContains("Hesaplama Sonuçları")

        scrollListToTag("card_shaft_results")
        listOf(
            "text_result_d_min",
            "text_result_d_std",
            "text_result_tau",
            "text_result_sigma",
            "text_result_sigma_eq",
            "text_result_safety",
            "text_result_suitability",
            "canvas_shaft_cross_section",
            "canvas_shaft_result_3d"
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }

        // Verify values are computed dynamically from user inputs (not hardcoded reference image numbers)
        val expected = MechanicsCalculator.calculateShaftDesign(
            powerKw = 30.0,
            rpm = 1500.0,
            torqueNm = 191.0,
            bendingMomentNm = 500.0,
            axialForceN = 0.0,
            targetSafetyFactor = 2.0,
            yieldStrengthMpa = 370.0
        )
        composeRule.onNodeWithTag("text_result_d_min")
            .assertTextContains("${String.format(java.util.Locale.US, "%.2f", expected.requiredMinDiameterMm)} mm", substring = false)
        composeRule.onNodeWithTag("text_result_d_std")
            .assertTextContains("${String.format(java.util.Locale.US, "%.2f", expected.recommendedStandardDiameterMm)} mm", substring = false)
        composeRule.onNodeWithTag("text_result_tau")
            .assertTextContains("${String.format(java.util.Locale.US, "%.2f", expected.torsionStressMpa)} MPa", substring = false)
        composeRule.onNodeWithTag("text_result_sigma")
            .assertTextContains("${String.format(java.util.Locale.US, "%.2f", expected.bendingStressMpa)} MPa", substring = false)
        composeRule.onNodeWithTag("text_result_sigma_eq")
            .assertTextContains("${String.format(java.util.Locale.US, "%.2f", expected.equivalentStressMpa)} MPa", substring = false)
        composeRule.onNodeWithTag("text_result_safety")
            .assertTextContains(String.format(java.util.Locale.US, "%.2f", expected.calculatedSafetyFactor), substring = false)
        composeRule.onNodeWithTag("text_result_suitability").assertTextContains("Uygun", substring = true)

        // 2. Collapsible Calculation Details (Formüller) card
        scrollListToTag("card_shaft_formulas")
        composeRule.onNodeWithTag("text_formula_torque")
            .assertIsDisplayed()
            .assertTextContains("T = 191.00 N·m", substring = false)
        composeRule.onNodeWithTag("text_formula_torsion")
            .assertIsDisplayed()
            .assertTextContains("${String.format(java.util.Locale.US, "%.2f", expected.torsionStressMpa)} MPa", substring = true)
        composeRule.onNodeWithTag("text_formula_bending")
            .assertIsDisplayed()
            .assertTextContains("${String.format(java.util.Locale.US, "%.2f", expected.bendingStressMpa)} MPa", substring = true)
        composeRule.onNodeWithTag("text_formula_vonmises")
            .assertIsDisplayed()
            .assertTextContains("${String.format(java.util.Locale.US, "%.2f", expected.equivalentStressMpa)} MPa", substring = true)
        composeRule.onNodeWithTag("text_formula_safety")
            .assertIsDisplayed()
            .assertTextContains(String.format(java.util.Locale.US, "%.2f", expected.calculatedSafetyFactor), substring = true)

        // Collapse and re-expand formulas panel
        composeRule.onNodeWithTag("btn_toggle_details_section").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("text_formula_torque").assertDoesNotExist()
        composeRule.onNodeWithTag("btn_toggle_details_section").performClick()
        composeRule.waitForIdle()
        scrollListToTag("text_formula_torque")
        composeRule.onNodeWithTag("text_formula_torque").assertIsDisplayed()

        // 2b. Compact Critical Speed & Twist Angle Summary Strip
        scrollListToTag("card_shaft_critical_summary")
        composeRule.onNodeWithTag("card_shaft_critical_summary").assertIsDisplayed()

        // 3. Blue Standards & Material card
        scrollListToTag("card_shaft_standards")
        composeRule.onNodeWithTag("card_shaft_standards").assertIsDisplayed()
        composeRule.onNodeWithText("Kullanılan Standartlar ve Malzeme").assertIsDisplayed()
        composeRule.onNodeWithText("DIN 743, von Mises, DIN 6885-1, ISO 286").assertIsDisplayed()
        composeRule.onNodeWithText("Akma Dayanımı (Re): 370 MPa", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("ISO 281", substring = true).assertDoesNotExist()

        // 4. Bottom 3 Action Buttons
        listOf("btn_shaft_favorite", "btn_shaft_share", "btn_shaft_pdf").forEach { tag ->
            scrollListToTag(tag)
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }
    }

    @Test
    fun ui_p43_crossTabConsistency_resultsDrawingReportPdfAndHistoryStaySynchronizedOnRecalc() {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        MechanicsScreen(
                            repository = calcRepo,
                            keywayRepository = keywayRepo,
                            initialTab = 1,
                            onNavigateBack = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // --- SESSION 1: Suitable design with custom geometry & inputs ---
        composeRule.onNodeWithTag("input_shaft_power_kw").performScrollTo().performTextReplacement("22")
        composeRule.onNodeWithTag("input_shaft_rpm").performScrollTo().performTextReplacement("1200")
        composeRule.onNodeWithTag("input_shaft_bending_nm").performScrollTo().performTextReplacement("350")
        composeRule.onNodeWithTag("input_shaft_safety").performScrollTo().performTextReplacement("2.00")
        scrollListToTag("input_shaft_d1")
        composeRule.onNodeWithTag("input_shaft_d1").performTextReplacement("32")
        composeRule.onNodeWithTag("input_shaft_d2").performTextReplacement("42")
        composeRule.onNodeWithTag("input_shaft_d3").performTextReplacement("34")
        composeRule.onNodeWithTag("input_shaft_l1").performTextReplacement("75")
        composeRule.onNodeWithTag("input_shaft_l2").performTextReplacement("110")
        composeRule.onNodeWithTag("input_shaft_l3").performTextReplacement("85")
        composeRule.waitForIdle()

        val geom1 = SteppedShaftGeometry(
            d1Mm = 32.0, l1Mm = 75.0,
            d2Mm = 42.0, l2Mm = 110.0,
            d3Mm = 34.0, l3Mm = 85.0,
            filletRadiusMm = 2.5
        )
        val expected1 = MechanicsCalculator.calculateShaftDesign(
            powerKw = 22.0,
            rpm = 1200.0,
            torqueNm = (9550.0 * 22.0) / 1200.0,
            bendingMomentNm = 350.0,
            axialForceN = 0.0,
            targetSafetyFactor = 2.0,
            yieldStrengthMpa = 370.0,
            steppedGeometry = geom1,
            useSteppedSections = false
        )
        assertTrue(expected1.isSuitable)

        val dMinStr1 = String.format(java.util.Locale.US, "%.2f mm", expected1.requiredMinDiameterMm)
        val dStdStr1 = String.format(java.util.Locale.US, "%.2f mm", expected1.recommendedStandardDiameterMm)
        val tauStr1 = String.format(java.util.Locale.US, "%.2f MPa", expected1.torsionStressMpa)
        val sigmaStr1 = String.format(java.util.Locale.US, "%.2f MPa", expected1.bendingStressMpa)
        val eqStr1 = String.format(java.util.Locale.US, "%.2f MPa", expected1.equivalentStressMpa)
        val safetyStr1 = String.format(java.util.Locale.US, "%.2f", expected1.calculatedSafetyFactor)

        // Calculate -> Open Tab 1 (Sonuçlar)
        scrollListToTag("btn_shaft_calculate")
        composeRule.onNodeWithTag("btn_shaft_calculate").performClick()
        composeRule.waitForIdle()

        scrollListToTag("card_shaft_results")
        composeRule.onNodeWithTag("text_result_d_min").assertTextContains(dMinStr1, substring = false)
        composeRule.onNodeWithTag("text_result_d_std").assertTextContains(dStdStr1, substring = false)
        composeRule.onNodeWithTag("text_result_tau").assertTextContains(tauStr1, substring = false)
        composeRule.onNodeWithTag("text_result_sigma").assertTextContains(sigmaStr1, substring = false)
        composeRule.onNodeWithTag("text_result_sigma_eq").assertTextContains(eqStr1, substring = false)
        composeRule.onNodeWithTag("text_result_safety").assertTextContains(safetyStr1, substring = false)
        composeRule.onNodeWithTag("text_result_suitability").assertTextContains(expected1.suitabilityText, substring = false)

        // Switch to Tab 2 (Çizim) -> Verify exact d1..d3, L1..L3, loading mode, material, safety, suitability
        scrollListToTag("shaft_tab_drawing")
        composeRule.onNodeWithTag("shaft_tab_drawing").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("canvas_shaft_geometry")
            .assertIsDisplayed()
            .assertContentDescriptionContains("d1=32 mm", substring = true)
            .assertContentDescriptionContains("d2=42 mm", substring = true)
            .assertContentDescriptionContains("d3=34 mm", substring = true)
            .assertContentDescriptionContains("L1=75 mm", substring = true)
            .assertContentDescriptionContains("L2=110 mm", substring = true)
            .assertContentDescriptionContains("L3=85 mm", substring = true)
        composeRule.onNodeWithTag("text_drawing_diameters").assertTextContains("32 / 42 / 34 mm", substring = true)
        composeRule.onNodeWithTag("text_drawing_lengths").assertTextContains("75 / 110 / 85 mm", substring = true)
        composeRule.onNodeWithTag("text_drawing_diameter_summary").assertTextContains(dMinStr1, substring = true)
        composeRule.onNodeWithTag("text_drawing_diameter_summary").assertTextContains(dStdStr1, substring = true)
        composeRule.onNodeWithTag("text_drawing_context").assertTextContains(expected1.loadingMode.labelTr, substring = true)
        composeRule.onNodeWithTag("text_drawing_context").assertTextContains(expected1.materialName, substring = true)
        composeRule.onNodeWithTag("text_drawing_suitability").assertTextContains(safetyStr1, substring = true)
        composeRule.onNodeWithTag("text_drawing_suitability").assertTextContains(expected1.suitabilityText, substring = true)

        // Switch to Tab 3 (Rapor) -> Verify exact same numbers, geometry, material, safety, suitability
        scrollListToTag("shaft_tab_report")
        composeRule.onNodeWithTag("shaft_tab_report").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("text_report_suitability").assertTextContains(expected1.suitabilityText, substring = false)
        composeRule.onNodeWithTag("text_report_loading_mode").assertTextContains(expected1.loadingMode.labelTr, substring = true)
        composeRule.onNodeWithTag("text_report_material").assertTextContains(expected1.materialName, substring = true)
        composeRule.onNodeWithTag("text_report_target_safety").assertTextContains("2.00", substring = true)
        composeRule.onNodeWithTag("text_report_geometry").assertTextContains("d1=32, d2=42, d3=34 mm", substring = true)
        composeRule.onNodeWithTag("text_report_geometry").assertTextContains("L1=75, L2=110, L3=85 mm", substring = true)
        scrollListToTag("card_report_results")
        composeRule.onNodeWithTag("text_report_d_min").assertTextContains(dMinStr1, substring = false)
        composeRule.onNodeWithTag("text_report_d_std").assertTextContains(dStdStr1, substring = false)
        composeRule.onNodeWithTag("text_report_tau").assertTextContains(tauStr1, substring = false)
        composeRule.onNodeWithTag("text_report_sigma").assertTextContains(sigmaStr1, substring = false)
        composeRule.onNodeWithTag("text_report_sigma_eq").assertTextContains(eqStr1, substring = false)
        composeRule.onNodeWithTag("text_report_safety").assertTextContains(safetyStr1, substring = false)
        composeRule.onNodeWithTag("text_report_suitability_value").assertTextContains(expected1.suitabilityText, substring = false)

        // Verify central PDF payload, PDF file creation, Share text, and Room History entity
        val pdfPayload1 = buildShaftPdfReportPayload(expected1, geom1, useSteppedSections = false)
        assertTrue(pdfPayload1.results.contains("Gerekli Min. Mil Çapı (d_min)" to dMinStr1))
        assertTrue(pdfPayload1.results.contains("Önerilen Standart Çap" to dStdStr1))
        assertTrue(pdfPayload1.results.contains("Burulma Gerilmesi (τ)" to tauStr1))
        assertTrue(pdfPayload1.results.contains("Eğilme Gerilmesi (σ_b)" to sigmaStr1))
        assertTrue(pdfPayload1.results.contains("Von Mises Eşdeğer Gerilme (σ_eq)" to eqStr1))
        assertTrue(pdfPayload1.results.contains("Emniyet Katsayısı (S_hesap)" to safetyStr1))
        assertTrue(pdfPayload1.results.contains("Uygunluk Değerlendirmesi" to expected1.suitabilityText))
        val pdfFile1 = PdfReportGenerator.createPdfFile(
            context, pdfPayload1.calculationTitle, pdfPayload1.category,
            pdfPayload1.inputs, pdfPayload1.formulas, pdfPayload1.steps,
            pdfPayload1.results, pdfPayload1.technicalNotes
        )
        assertNotNull("PDF file should be generated", pdfFile1)
        assertTrue(pdfFile1!!.exists() && pdfFile1.length() > 0L)

        composeRule.onNodeWithTag("btn_shaft_report_save").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            runBlocking { calcRepo.allCalculations.first().any { it.resultSummary.contains(eqStr1) } }
        }
        val saved1 = runBlocking { calcRepo.allCalculations.first().first { it.resultSummary.contains(eqStr1) } }
        assertTrue(saved1.resultSummary.contains(dMinStr1))
        assertTrue(saved1.resultSummary.contains(safetyStr1))
        assertTrue(saved1.resultSummary.contains(expected1.suitabilityText))
        assertTrue(saved1.inputSummary.contains("d1=32 mm"))
        assertTrue(saved1.inputSummary.contains("L2=110 mm"))

        // --- SESSION 2: Change inputs -> stepped mode + undersized d1 -> INSUFFICIENT safety -> Recalculate ---
        scrollListToTag("shaft_tab_inputs")
        composeRule.onNodeWithTag("shaft_tab_inputs").performClick()
        composeRule.waitForIdle()
        scrollListToTag("btn_shaft_material_picker")
        composeRule.onNodeWithTag("btn_shaft_material_picker").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shaft_quick_material_s235jr").performClick() // Re = 235 MPa
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("input_shaft_bending_nm").performScrollTo().performTextReplacement("750")
        composeRule.onNodeWithTag("input_shaft_safety").performScrollTo().performTextReplacement("2.50")
        scrollListToTag("switch_stepped_shaft")
        composeRule.onNodeWithTag("switch_stepped_shaft").performClick()
        scrollListToTag("input_shaft_d1")
        composeRule.onNodeWithTag("input_shaft_d1").performTextReplacement("18")
        composeRule.onNodeWithTag("input_shaft_l1").performTextReplacement("90")
        composeRule.waitForIdle()

        val s235 = MaterialRepository.getById("s235jr")!!
        val geom2 = SteppedShaftGeometry(
            d1Mm = 18.0, l1Mm = 90.0,
            d2Mm = 42.0, l2Mm = 110.0,
            d3Mm = 34.0, l3Mm = 85.0,
            filletRadiusMm = 2.5
        )
        val expected2 = MechanicsCalculator.calculateShaftDesign(
            powerKw = 22.0,
            rpm = 1200.0,
            torqueNm = (9550.0 * 22.0) / 1200.0,
            bendingMomentNm = 750.0,
            axialForceN = 0.0,
            targetSafetyFactor = 2.5,
            yieldStrengthMpa = s235.yieldStrength,
            materialName = s235.name,
            materialNorm = s235.standardNorm,
            steppedGeometry = geom2,
            useSteppedSections = true
        )
        assertFalse("Undersized stepped d1=18mm must produce insufficient safety", expected2.isSuitable)
        assertTrue(expected2.suitabilityText.startsWith("Yetersiz"))

        val dMinStr2 = String.format(java.util.Locale.US, "%.2f mm", expected2.requiredMinDiameterMm)
        val eqStr2 = String.format(java.util.Locale.US, "%.2f MPa", expected2.equivalentStressMpa)
        val safetyStr2 = String.format(java.util.Locale.US, "%.2f", expected2.calculatedSafetyFactor)

        // Recalculate -> Tab 1 (Sonuçlar)
        scrollListToTag("btn_shaft_calculate")
        composeRule.onNodeWithTag("btn_shaft_calculate").performClick()
        composeRule.waitForIdle()

        scrollListToTag("card_shaft_results")
        composeRule.onNodeWithTag("text_result_d_min").assertTextContains(dMinStr2, substring = false)
        composeRule.onNodeWithTag("text_result_sigma_eq").assertTextContains(eqStr2, substring = false)
        composeRule.onNodeWithTag("text_result_safety").assertTextContains(safetyStr2, substring = false)
        composeRule.onNodeWithTag("text_result_suitability").assertTextContains("Yetersiz", substring = true)

        // Tab 2 (Çizim) updates immediately with new d1=18, L1=90, S235JR, and "Yetersiz"
        scrollListToTag("shaft_tab_drawing")
        composeRule.onNodeWithTag("shaft_tab_drawing").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("canvas_shaft_geometry")
            .assertContentDescriptionContains("d1=18 mm", substring = true)
            .assertContentDescriptionContains("L1=90 mm", substring = true)
        composeRule.onNodeWithTag("text_drawing_diameters").assertTextContains("18 / 42 / 34 mm", substring = true)
        composeRule.onNodeWithTag("text_drawing_lengths").assertTextContains("90 / 110 / 85 mm", substring = true)
        composeRule.onNodeWithTag("text_drawing_context").assertTextContains(s235.name, substring = true)
        composeRule.onNodeWithTag("text_drawing_suitability").assertTextContains("Yetersiz", substring = true)

        // Tab 3 (Rapor) updates identically with "Yetersiz", S235JR, d1=18, and new stresses
        scrollListToTag("shaft_tab_report")
        composeRule.onNodeWithTag("shaft_tab_report").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("text_report_suitability").assertTextContains("Yetersiz", substring = true)
        composeRule.onNodeWithTag("text_report_material").assertTextContains(s235.name, substring = true)
        composeRule.onNodeWithTag("text_report_geometry").assertTextContains("d1=18, d2=42, d3=34 mm", substring = true)
        scrollListToTag("card_report_results")
        composeRule.onNodeWithTag("text_report_d_min").assertTextContains(dMinStr2, substring = false)
        composeRule.onNodeWithTag("text_report_sigma_eq").assertTextContains(eqStr2, substring = false)
        composeRule.onNodeWithTag("text_report_safety").assertTextContains(safetyStr2, substring = false)
        composeRule.onNodeWithTag("text_report_suitability_value").assertTextContains("Yetersiz", substring = true)

        // PDF payload, Share text & History entity all reflect Insufficient ("Yetersiz")
        val pdfPayload2 = buildShaftPdfReportPayload(expected2, geom2, useSteppedSections = true)
        assertTrue(pdfPayload2.results.contains("Von Mises Eşdeğer Gerilme (σ_eq)" to eqStr2))
        assertTrue(pdfPayload2.results.contains("Emniyet Katsayısı (S_hesap)" to safetyStr2))
        assertTrue(pdfPayload2.results.contains("Uygunluk Değerlendirmesi" to expected2.suitabilityText))

        val shareText2 = buildShaftShareReportText("Mil Çapı Hesaplama", expected2, geom2)
        assertTrue(shareText2.contains(eqStr2))
        assertTrue(shareText2.contains(expected2.suitabilityText))

        val histEntity2 = buildShaftHistoryEntity(expected2, geom2)
        assertTrue(histEntity2.resultSummary.contains(eqStr2))
        assertTrue(histEntity2.resultSummary.contains("Yetersiz"))
    }

    private fun scrollListToTag(tag: String) {
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag(tag))
    }

    private fun assertNodeWithinBoundsAndMinHeight(tag: String, tolerance: Dp = 1.dp) {
        composeRule.onNodeWithTag(tag).assertIsDisplayed()
        val root: DpRect = composeRule.onNodeWithTag("p4_narrow_root").getBoundsInRoot()
        val node: DpRect = composeRule.onNodeWithTag(tag).getBoundsInRoot()
        assertTrue("[$tag] left (${node.left}) < root left (${root.left})", node.left >= root.left - tolerance)
        assertTrue("[$tag] right (${node.right}) > root right (${root.right})", node.right <= root.right + tolerance)
        assertTrue("[$tag] width (${node.width}) must be > 0", node.width > 0.dp)
        assertTrue("[$tag] height (${node.height}) must be >= 47.dp", node.height >= 47.dp)
    }
}
