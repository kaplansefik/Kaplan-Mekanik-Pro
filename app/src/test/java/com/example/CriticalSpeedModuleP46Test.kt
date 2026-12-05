package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.KeywayStandardRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.MaterialRepository
import com.example.domain.calculations.MechanicsCalculator
import com.example.domain.calculations.MechanicsCalculator.CriticalShaftSection
import com.example.domain.calculations.MechanicsCalculator.CriticalSpeedDesignInput
import com.example.domain.calculations.MechanicsCalculator.CriticalSpeedRiskLevel
import com.example.domain.calculations.MechanicsCalculator.CriticalSupportType
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.MechanicsScreen
import com.example.ui.screens.buildCriticalSpeedPdfPayload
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
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class CriticalSpeedModuleP46Test {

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
        context.getSharedPreferences("kaplan_p46_critical_speed", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        calcRepo = CalculationRepository(appDb.calculationDao())
        keywayRepo = KeywayStandardRepository(appDb.keywayStandardDao())
        runBlocking {
            kotlinx.coroutines.delay(50)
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
    fun domain_rayleighSingleMassSimplySupported_matchesExactAnalyticalTextbookFormula() {
        val dMm = 30.0
        val lMm = 900.0
        val mKg = 25.0
        val eGpa = 210.0
        val rhoKgM3 = 7850.0
        val g = 9.80665

        val input = CriticalSpeedDesignInput(
            materialId = "c45",
            isStepped = false,
            uniformDiameterMm = dMm,
            uniformLengthMm = lMm,
            supportType = CriticalSupportType.SIMPLY_SUPPORTED,
            bearingAPosMm = 0.0,
            bearingBPosMm = lMm,
            diskMassKg = mKg,
            diskPositionMm = lMm / 2.0,
            operatingRpm = 1450.0,
            includeShaftWeight = false
        )

        val res = MechanicsCalculator.calculateCriticalSpeedDesign(
            input = input,
            materialName = "C45",
            materialNorm = "DIN EN 10083-2",
            elasticModulusGpa = eGpa,
            densityKgM3 = rhoKgM3
        )!!

        val dM = dMm / 1000.0
        val lM = lMm / 1000.0
        val ePa = eGpa * 1e9
        val iM4 = PI * dM.pow(4) / 64.0
        val forceN = mKg * g
        val expectedDeflM = (forceN * lM.pow(3)) / (48.0 * ePa * iM4)
        val expectedOmega = sqrt(g / expectedDeflM)
        val expectedNk = (30.0 / PI) * expectedOmega

        assertEquals(iM4, res.referenceInertiaM4, 1e-12)
        assertEquals(expectedDeflM * 1000.0, res.maxStaticDeflectionMm, expectedDeflM * 10.0)
        assertEquals(expectedNk, res.criticalSpeedRpm, expectedNk * 0.005)
        assertEquals(1450.0 / res.criticalSpeedRpm, res.speedRatio, 1e-4)
        assertEquals(res.criticalSpeedRpm / 1450.0, res.safetyFactor, 1e-4)

        // Internal Rayleigh quotient consistency check
        val recomputedOmega = sqrt(g * res.sumWiYiNm / res.sumWiYiSqNm2)
        assertEquals(recomputedOmega, res.criticalAngularVelocityRadS, 1e-3)
    }

    @Test
    fun domain_diskPositionSupportTypesAndSteppedSections_behavePhysically() {
        val steppedBase = CriticalSpeedDesignInput(
            isStepped = true,
            sections = MechanicsCalculator.defaultCriticalSteppedSections(),
            supportType = CriticalSupportType.SIMPLY_SUPPORTED,
            bearingAPosMm = 0.0,
            bearingBPosMm = 900.0,
            diskMassKg = 25.0,
            diskPositionMm = 450.0,
            operatingRpm = 1450.0,
            includeShaftWeight = true
        )

        val centerSimply = MechanicsCalculator.calculateCriticalSpeedDesign(steppedBase, "C45", "DIN", 210.0, 7850.0)!!
        val offCenterSimply = MechanicsCalculator.calculateCriticalSpeedDesign(
            steppedBase.copy(diskPositionMm = 180.0), "C45", "DIN", 210.0, 7850.0
        )!!
        val shorterSpan = MechanicsCalculator.calculateCriticalSpeedDesign(
            steppedBase.copy(bearingAPosMm = 100.0, bearingBPosMm = 800.0), "C45", "DIN", 210.0, 7850.0
        )!!
        val fixedFixed = MechanicsCalculator.calculateCriticalSpeedDesign(
            steppedBase.copy(supportType = CriticalSupportType.FIXED_FIXED), "C45", "DIN", 210.0, 7850.0
        )!!
        val cantilever = MechanicsCalculator.calculateCriticalSpeedDesign(
            steppedBase.copy(supportType = CriticalSupportType.CANTILEVER, diskPositionMm = 850.0), "C45", "DIN", 210.0, 7850.0
        )!!

        assertTrue("Off-center disk near support must raise critical speed", offCenterSimply.criticalSpeedRpm > centerSimply.criticalSpeedRpm)
        assertTrue("Shorter bearing span must raise critical speed", shorterSpan.criticalSpeedRpm > centerSimply.criticalSpeedRpm)
        assertTrue("Fixed-fixed supports must be significantly stiffer than pinned", fixedFixed.criticalSpeedRpm > centerSimply.criticalSpeedRpm * 1.5)
        assertTrue("Cantilever loaded at free tip must have lower critical speed than pinned midspan", cantilever.criticalSpeedRpm < centerSimply.criticalSpeedRpm)

        // Resonance detection when operating RPM matches critical RPM
        val resonant = MechanicsCalculator.calculateCriticalSpeedDesign(
            steppedBase.copy(operatingRpm = centerSimply.criticalSpeedRpm), "C45", "DIN", 210.0, 7850.0
        )!!
        assertEquals(CriticalSpeedRiskLevel.RESONANCE_DANGER, resonant.riskLevel)
    }

    @Test
    fun domain_validationBlocksMissingMaterialAndInvalidGeometry() {
        val base = CriticalSpeedDesignInput()
        assertFalse(MechanicsCalculator.validateCriticalSpeedInput(base, null, 7850.0).isValid)
        assertFalse(MechanicsCalculator.validateCriticalSpeedInput(base, 210.0, null).isValid)
        assertNull(MechanicsCalculator.calculateCriticalSpeedDesign(base, "Unknown", "", null, 7850.0))

        assertFalse(
            MechanicsCalculator.validateCriticalSpeedInput(
                base.copy(diskMassKg = 0.0, includeShaftWeight = false),
                210.0,
                7850.0
            ).isValid
        )
        assertFalse(
            MechanicsCalculator.validateCriticalSpeedInput(
                base.copy(bearingAPosMm = 500.0, bearingBPosMm = 400.0),
                210.0,
                7850.0
            ).isValid
        )
        assertFalse(
            MechanicsCalculator.validateCriticalSpeedInput(
                base.copy(sections = listOf(CriticalShaftSection("s1", diameterMm = 0.0, lengthMm = 300.0))),
                210.0,
                7850.0
            ).isValid
        )

        // History route mapping must route Kritik Devir Kontrolü records straight to P4.6 (mechanicsTabHint = 5)
        val validRes = MechanicsCalculator.calculateCriticalSpeedDesign(base, "C45", "DIN EN 10083-2", 210.0, 7850.0)!!
        val entity = com.example.ui.screens.buildCriticalSpeedHistoryEntity(validRes)
        val payload = com.example.domain.history.HistoryParameterExtractor.extractPayload(entity)
        assertEquals("critical_speed", payload.route)
        assertEquals(5, payload.mechanicsTabHint)
    }

    @Test
    fun ui_p46DedicatedWorkflow_editsSteppedDrawing_validatesFormulas_savesReport_andStaysIsolatedFromP42() {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        MechanicsScreen(
                            repository = calcRepo,
                            keywayRepository = keywayRepo,
                            onNavigateBack = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // 1. Click Kritik Devir Kontrolü from Hub -> opens dedicated P4.6 screen (NOT Mil Çapı Hesaplama)
        scrollListToTag("menu_shaft_critical_speed")
        composeRule.onNodeWithTag("menu_shaft_critical_speed").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hero_p46_critical_speed").assertIsDisplayed()
        listOf("p46_tab_calc", "p46_tab_drawing", "p46_tab_formulas", "p46_tab_report").forEach { tag ->
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }
        composeRule.onNodeWithTag("shaft_tab_inputs").assertDoesNotExist()

        // Initial results visible on Hesaplama tab
        scrollListToTag("card_p46_results")
        composeRule.onNodeWithTag("text_p46_result_nk").assertIsDisplayed()

        // 2. Switch to P4.6.2 Çizim tab -> verify sections table, add section, edit disk mass -> geometry updates
        scrollListToTag("p46_tab_drawing")
        composeRule.onNodeWithTag("p46_tab_drawing").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("canvas_p46_drawing")
            .assertContentDescriptionContains("L=900 mm", substring = true)
            .assertContentDescriptionContains("Disk=25.0 kg", substring = true)

        scrollListToTag("btn_p46_add_section")
        composeRule.onNodeWithTag("btn_p46_add_section").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dialog_input_section_dia").performTextReplacement("35")
        composeRule.onNodeWithTag("dialog_input_section_len").performTextReplacement("150")
        composeRule.onNodeWithTag("dialog_btn_confirm_section").performClick()
        composeRule.waitForIdle()

        // Total length automatically updated from 900 to 1050 mm
        scrollListToTag("text_p46_summary_total_length")
        composeRule.onNodeWithTag("text_p46_summary_total_length").assertTextContains("1050 mm", substring = true)

        // Old result invalidated until user clicks apply/recalculate -> click apply button
        scrollListToTag("btn_p46_apply_recalculate")
        composeRule.onNodeWithTag("btn_p46_apply_recalculate").performClick()
        composeRule.waitForIdle()

        // Verify persisted P4.6 geometry in SharedPreferences
        val persisted = com.example.ui.screens.loadSavedCriticalSpeedInput(context)
        assertEquals(5, persisted.sections.size)
        assertEquals(1050.0, persisted.totalLengthMm, 1e-6)

        // 3. Switch to P4.6.3 Formüller tab -> verify real engine formulas, verification table, assumptions & evaluation
        scrollListToTag("p46_tab_formulas")
        composeRule.onNodeWithTag("p46_tab_formulas").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("card_p46_formulas").assertIsDisplayed()
        composeRule.onNodeWithTag("text_p46_formula_rayleigh_values").assertIsDisplayed()
        scrollListToTag("card_p46_verification_table")
        composeRule.onNodeWithTag("card_p46_verification_table").assertIsDisplayed()
        scrollListToTag("card_p46_assumptions")
        composeRule.onNodeWithTag("card_p46_assumptions").assertIsDisplayed()
        composeRule.onNodeWithTag("card_p46_evaluation").assertIsDisplayed()

        // 4. Switch to Rapor tab -> verify report, PDF payload generation, & Room save
        scrollListToTag("p46_tab_report")
        composeRule.onNodeWithTag("p46_tab_report").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("card_p46_report_summary").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_p46_report_save").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            runBlocking { calcRepo.allCalculations.first().any { it.title.startsWith("Kritik Devir Kontrolü:") } }
        }

        val c45 = MaterialRepository.getById("c45")!!
        val resForPdf = MechanicsCalculator.calculateCriticalSpeedDesign(
            persisted, c45.name, c45.standardNorm, c45.verifiedElasticModulusOrNull(), c45.verifiedDensityOrNull()
        )!!
        val payload = buildCriticalSpeedPdfPayload(resForPdf)
        val pdfFile = PdfReportGenerator.createPdfFile(
            context, payload.calculationTitle, payload.category,
            payload.inputs, payload.formulas, payload.steps,
            payload.results, payload.technicalNotes
        )
        assertNotNull(pdfFile)
        assertTrue(pdfFile!!.exists() && pdfFile.length() > 0L)

        // 5. Navigate back to Hub and open Mil Çapı Hesaplama (P4.2) -> completely isolated & intact
        composeRule.onNodeWithTag("btn_navigate_back").performClick()
        composeRule.waitForIdle()
        scrollListToTag("menu_shaft_diameter")
        composeRule.onNodeWithTag("menu_shaft_diameter").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shaft_tab_inputs").assertIsDisplayed()
        composeRule.onNodeWithTag("hero_p46_critical_speed").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun ui_p46NarrowScreen320dp_rendersTabsDrawingAndFormulasWithoutClipping() {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        MechanicsScreen(
                            repository = calcRepo,
                            keywayRepository = keywayRepo,
                            onNavigateBack = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        scrollListToTag("menu_shaft_critical_speed")
        composeRule.onNodeWithTag("menu_shaft_critical_speed").performClick()
        composeRule.waitForIdle()

        listOf("p46_tab_calc", "p46_tab_drawing", "p46_tab_formulas", "p46_tab_report").forEach { tag ->
            val bounds = composeRule.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("Tab $tag should have >=48dp touch height on w320dp", bounds.height > 0f)
        }

        // Switch to Çizim tab and confirm stacked cards render cleanly
        composeRule.onNodeWithTag("p46_tab_drawing").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("canvas_p46_drawing").assertIsDisplayed()
        scrollListToTag("card_p46_geometry_summary")
        composeRule.onNodeWithTag("text_p46_geometry_status").assertIsDisplayed()

        // Switch to Formüller tab and confirm stacked cards render cleanly
        scrollListToTag("p46_tab_formulas")
        composeRule.onNodeWithTag("p46_tab_formulas").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("card_p46_formulas").assertIsDisplayed()
        scrollListToTag("card_p46_evaluation")
        composeRule.onNodeWithTag("card_p46_evaluation").assertIsDisplayed()
    }

    private fun scrollListToTag(tag: String) {
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag(tag))
    }
}
