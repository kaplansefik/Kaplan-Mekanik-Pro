package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
import com.example.domain.calculations.MechanicsCalculator.TorsionSectionType
import com.example.domain.history.HistoryParameterExtractor
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.MechanicsScreen
import com.example.ui.screens.buildTorsionPdfReportPayload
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
class TorsionModuleP47Test {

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
        context.getSharedPreferences("kaplan_p47_torsion", Context.MODE_PRIVATE)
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
    fun domain_solidShaftAnalyticalFormulasAndUnitConversions_areExact() {
        val pKw = 15.0
        val rpm = 1450.0
        val dMm = 30.0
        val lenMm = 500.0
        val gGpa = 81.0
        val reMpa = 370.0
        val sTarget = 2.0

        val res = MechanicsCalculator.calculateTorsionDesign(
            powerKw = pKw,
            rpm = rpm,
            autoTorqueFromPower = true,
            manualTorqueNm = null,
            sectionType = TorsionSectionType.SOLID,
            outerDiameterMm = dMm,
            innerDiameterMm = null,
            lengthMm = lenMm,
            materialId = "c45",
            materialName = "C45 İmalat & Islah Çeliği",
            materialNorm = "DIN EN 10083-2",
            materialYieldStrengthMpa = reMpa,
            materialShearModulusGpa = gGpa,
            useCustomShearModulus = false,
            customShearModulusGpa = null,
            targetSafetyFactor = sTarget,
            useCustomAllowableShear = false,
            customAllowableShearMpa = null
        )
        assertNotNull(res)
        val r = res!!

        val expectedT = 9550.0 * pKw / rpm
        val expectedJ = PI * dMm.pow(4) / 32.0
        val expectedTau = (16.0 * (expectedT * 1000.0)) / (PI * dMm.pow(3))
        val expectedThetaRad = ((expectedT * 1000.0) * lenMm) / ((gGpa * 1000.0) * expectedJ)
        val expectedThetaDeg = Math.toDegrees(expectedThetaRad)
        val expectedAllowTau = (reMpa / sqrt(3.0)) / sTarget
        val expectedDMin = ((16.0 * (expectedT * 1000.0)) / (PI * expectedAllowTau)).pow(1.0 / 3.0)

        assertEquals(expectedT, r.torqueNm, 1e-6)
        assertEquals(expectedJ, r.polarInertiaMm4, 1e-6)
        assertEquals(expectedJ * 1e-12, r.polarInertiaM4, 1e-15)
        assertEquals(expectedTau, r.shearStressMpa, 1e-6)
        assertEquals(expectedThetaRad, r.twistAngleRad, 1e-9)
        assertEquals(expectedThetaDeg, r.twistAngleDeg, 1e-6)
        assertEquals(expectedThetaDeg / 0.5, r.twistAngleDegPerMeter, 1e-6)
        assertEquals(expectedDMin, r.requiredMinDiameterMm, 1e-6)
        assertTrue(r.isSuitable)

        // Increasing shaft length scales total twist proportionally while twist-per-meter stays invariant
        val doubleLen = MechanicsCalculator.calculateTorsionDesign(
            powerKw = pKw, rpm = rpm, autoTorqueFromPower = true, manualTorqueNm = null,
            sectionType = TorsionSectionType.SOLID, outerDiameterMm = dMm, innerDiameterMm = null,
            lengthMm = 1000.0, materialId = "c45", materialName = "C45", materialNorm = "DIN",
            materialYieldStrengthMpa = reMpa, materialShearModulusGpa = gGpa,
            useCustomShearModulus = false, customShearModulusGpa = null,
            targetSafetyFactor = sTarget, useCustomAllowableShear = false, customAllowableShearMpa = null
        )!!
        assertEquals(r.twistAngleDeg * 2.0, doubleLen.twistAngleDeg, 1e-6)
        assertEquals(r.twistAngleDegPerMeter, doubleLen.twistAngleDegPerMeter, 1e-6)
    }

    @Test
    fun domain_promptReferenceExample_15kW_1450rpm_40mm_900mm_81GPa_matchesExpectedValues() {
        val res = MechanicsCalculator.calculateTorsionDesign(
            powerKw = 15.0,
            rpm = 1450.0,
            autoTorqueFromPower = true,
            manualTorqueNm = null,
            sectionType = TorsionSectionType.SOLID,
            outerDiameterMm = 40.0,
            innerDiameterMm = null,
            lengthMm = 900.0,
            materialId = "c45",
            materialName = "C45 İmalat & Islah Çeliği",
            materialNorm = "DIN EN 10083-2",
            materialYieldStrengthMpa = 370.0,
            materialShearModulusGpa = 81.0,
            useCustomShearModulus = false,
            customShearModulusGpa = null,
            targetSafetyFactor = 2.0,
            useCustomAllowableShear = false,
            customAllowableShearMpa = null
        )
        assertNotNull(res)
        val r = res!!
        assertEquals(98.79, r.torqueNm, 0.05)
        assertEquals(7.86, r.shearStressMpa, 0.05)
        assertEquals(251327.4, r.polarInertiaMm4, 0.5)
        assertEquals(0.250, r.twistAngleDeg, 0.005)
        assertEquals(0.00437, r.twistAngleRad, 0.0001)
        assertTrue(r.isSuitable)
    }

    @Test
    fun domain_customAllowableShear_doesNotDoubleApplySafetyFactor() {
        val customAllowable = 60.0
        val resWithS2 = MechanicsCalculator.calculateTorsionDesign(
            powerKw = 15.0,
            rpm = 1450.0,
            autoTorqueFromPower = true,
            manualTorqueNm = null,
            sectionType = TorsionSectionType.SOLID,
            outerDiameterMm = 40.0,
            innerDiameterMm = null,
            lengthMm = 900.0,
            materialId = "c45",
            materialName = "C45",
            materialNorm = "DIN",
            materialYieldStrengthMpa = 370.0,
            materialShearModulusGpa = 81.0,
            useCustomShearModulus = false,
            customShearModulusGpa = null,
            targetSafetyFactor = 2.0,
            useCustomAllowableShear = true,
            customAllowableShearMpa = customAllowable
        )!!
        val torqueNmm = resWithS2.torqueNm * 1000.0
        val expectedDMinNoDoubleS = ((16.0 * torqueNmm) / (PI * customAllowable)).pow(1.0 / 3.0)
        assertEquals(expectedDMinNoDoubleS, resWithS2.requiredMinDiameterMm, 1e-6)
        assertEquals(customAllowable, resWithS2.allowableShearStressMpa, 1e-6)
    }

    @Test
    fun domain_hollowVsSolidComparisonAndHollowMinDiameter_arePhysicallyConsistent() {
        val solid = MechanicsCalculator.calculateTorsionDesign(
            powerKw = 22.0, rpm = 960.0, autoTorqueFromPower = true, manualTorqueNm = null,
            sectionType = TorsionSectionType.SOLID, outerDiameterMm = 40.0, innerDiameterMm = null,
            lengthMm = 800.0, materialId = "c45", materialName = "C45", materialNorm = "DIN",
            materialYieldStrengthMpa = 370.0, materialShearModulusGpa = 81.0,
            useCustomShearModulus = false, customShearModulusGpa = null,
            targetSafetyFactor = 2.0, useCustomAllowableShear = false, customAllowableShearMpa = null
        )!!
        val hollow = MechanicsCalculator.calculateTorsionDesign(
            powerKw = 22.0, rpm = 960.0, autoTorqueFromPower = true, manualTorqueNm = null,
            sectionType = TorsionSectionType.HOLLOW, outerDiameterMm = 40.0, innerDiameterMm = 28.0,
            lengthMm = 800.0, materialId = "c45", materialName = "C45", materialNorm = "DIN",
            materialYieldStrengthMpa = 370.0, materialShearModulusGpa = 81.0,
            useCustomShearModulus = false, customShearModulusGpa = null,
            targetSafetyFactor = 2.0, useCustomAllowableShear = false, customAllowableShearMpa = null
        )!!

        val expectedJHollow = PI * (40.0.pow(4) - 28.0.pow(4)) / 32.0
        val expectedTauHollow = (hollow.torqueNm * 1000.0) * 20.0 / expectedJHollow
        assertEquals(expectedJHollow, hollow.polarInertiaMm4, 1e-6)
        assertEquals(expectedTauHollow, hollow.shearStressMpa, 1e-6)
        assertTrue(hollow.polarInertiaMm4 < solid.polarInertiaMm4)
        assertTrue(hollow.shearStressMpa > solid.shearStressMpa)
        assertTrue(hollow.twistAngleDeg > solid.twistAngleDeg)
        assertTrue(hollow.requiredMinDiameterMm > solid.requiredMinDiameterMm)

        val checkAtMin = MechanicsCalculator.calculateTorsionDesign(
            powerKw = 22.0, rpm = 960.0, autoTorqueFromPower = true, manualTorqueNm = null,
            sectionType = TorsionSectionType.HOLLOW,
            outerDiameterMm = hollow.requiredMinDiameterMm,
            innerDiameterMm = 28.0,
            lengthMm = 800.0, materialId = "c45", materialName = "C45", materialNorm = "DIN",
            materialYieldStrengthMpa = 370.0, materialShearModulusGpa = 81.0,
            useCustomShearModulus = false, customShearModulusGpa = null,
            targetSafetyFactor = 2.0, useCustomAllowableShear = false, customAllowableShearMpa = null
        )!!
        assertEquals(hollow.allowableShearStressMpa, checkAtMin.shearStressMpa, 0.05)
    }

    @Test
    fun domain_invalidAndBoundaryInputs_areRejectedWithoutFakeNumbers() {
        // innerDiameter >= outerDiameter
        val vHollowBad = MechanicsCalculator.validateTorsionInput(
            powerKw = 10.0, rpm = 1450.0, autoTorqueFromPower = true, manualTorqueNm = null,
            sectionType = TorsionSectionType.HOLLOW, outerDiameterMm = 30.0, innerDiameterMm = 30.0,
            lengthMm = 500.0, useCustomShearModulus = false, customShearModulusGpa = null,
            materialShearModulusGpa = 81.0, targetSafetyFactor = 2.0,
            useCustomAllowableShear = false, customAllowableShearMpa = null, materialYieldStrengthMpa = 370.0
        )
        assertFalse(vHollowBad.isValid)
        assertTrue(vHollowBad.innerDiameterError)

        assertNull(
            MechanicsCalculator.calculateTorsionDesign(
                powerKw = 10.0, rpm = 1450.0, autoTorqueFromPower = true, manualTorqueNm = null,
                sectionType = TorsionSectionType.HOLLOW, outerDiameterMm = 30.0, innerDiameterMm = 32.0,
                lengthMm = 500.0, materialId = "c45", materialName = "C45", materialNorm = "DIN",
                materialYieldStrengthMpa = 370.0, materialShearModulusGpa = 81.0,
                useCustomShearModulus = false, customShearModulusGpa = null,
                targetSafetyFactor = 2.0, useCustomAllowableShear = false, customAllowableShearMpa = null
            )
        )

        // Zero RPM, zero length, zero diameter, safety < 1.0
        val vMultiBad = MechanicsCalculator.validateTorsionInput(
            powerKw = 0.0, rpm = 0.0, autoTorqueFromPower = true, manualTorqueNm = null,
            sectionType = TorsionSectionType.SOLID, outerDiameterMm = -5.0, innerDiameterMm = null,
            lengthMm = 0.0, useCustomShearModulus = true, customShearModulusGpa = 0.0,
            materialShearModulusGpa = 81.0, targetSafetyFactor = 0.8,
            useCustomAllowableShear = false, customAllowableShearMpa = null, materialYieldStrengthMpa = null
        )
        assertFalse(vMultiBad.isValid)
        assertTrue(vMultiBad.powerError)
        assertTrue(vMultiBad.rpmError)
        assertTrue(vMultiBad.outerDiameterError)
        assertTrue(vMultiBad.lengthError)
        assertTrue(vMultiBad.shearModulusError)
        assertTrue(vMultiBad.safetyFactorError)
        assertTrue(vMultiBad.materialError)

        // Unsupported / unverified material properties must never be fabricated
        val gg25 = MaterialRepository.materials.firstOrNull { it.verifiedYieldStrengthOrNull() == null }
        if (gg25 != null) {
            val vUnverified = MechanicsCalculator.validateTorsionInput(
                powerKw = 15.0, rpm = 1450.0, autoTorqueFromPower = true, manualTorqueNm = null,
                sectionType = TorsionSectionType.SOLID, outerDiameterMm = 40.0, innerDiameterMm = null,
                lengthMm = 900.0, useCustomShearModulus = false,
                customShearModulusGpa = null, materialShearModulusGpa = gg25.verifiedShearModulusOrNull(),
                targetSafetyFactor = 2.0, useCustomAllowableShear = false, customAllowableShearMpa = null,
                materialYieldStrengthMpa = gg25.verifiedYieldStrengthOrNull()
            )
            assertFalse(vUnverified.isValid)
            assertTrue(vUnverified.materialError)
            assertNull(
                MechanicsCalculator.calculateTorsionDesign(
                    powerKw = 15.0, rpm = 1450.0, autoTorqueFromPower = true, manualTorqueNm = null,
                    sectionType = TorsionSectionType.SOLID, outerDiameterMm = 40.0, innerDiameterMm = null,
                    lengthMm = 900.0, materialId = gg25.id, materialName = gg25.name, materialNorm = gg25.standardNorm,
                    materialYieldStrengthMpa = gg25.verifiedYieldStrengthOrNull(),
                    materialShearModulusGpa = gg25.verifiedShearModulusOrNull(),
                    useCustomShearModulus = false, customShearModulusGpa = null,
                    targetSafetyFactor = 2.0, useCustomAllowableShear = false, customAllowableShearMpa = null
                )
            )
        }
    }

    @Test
    fun ui_hubTorsionRoute_solidHollowStaleInvalidationVerificationAndPdf_workEndToEnd() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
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

        // Navigate via existing Hub card (menu_shaft_torsion) without touching other modules
        scrollListToTag("menu_shaft_torsion")
        composeRule.onNodeWithTag("menu_shaft_torsion").performClick()
        composeRule.waitForIdle()

        // Verify dedicated P4.7 Torsion screen opened with default reference example (15 kW, 1450 d/d, Ø40 mm, L=900 mm)
        composeRule.onNodeWithTag("hero_p47_torsion").assertIsDisplayed()
        composeRule.onNodeWithTag("input_p47_power_kw").assertIsDisplayed()
        composeRule.onNodeWithTag("input_p47_outer_dia").assertIsDisplayed()

        scrollListToTag("card_p47_results")
        composeRule.onNodeWithTag("text_p47_torque").assertTextContains("98.79", substring = true)
        composeRule.onNodeWithTag("text_p47_shear_stress").assertTextContains("7.86", substring = true)
        composeRule.onNodeWithTag("text_p47_twist_angle").assertTextContains("0.250", substring = true)
        composeRule.onNodeWithTag("text_p47_suitability").assertTextContains("UYGUN")

        // Edit power to 30 kW @ 1450 d/d -> old results MUST invalidate immediately while live canvas updates
        scrollListToTag("input_p47_power_kw")
        composeRule.onNodeWithTag("input_p47_power_kw").performTextReplacement("30")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_p47_torque_nm").assertTextContains("197.59", substring = true)

        scrollListToTag("canvas_p47_preview")
        composeRule.onNodeWithTag("canvas_p47_preview")
            .assertContentDescriptionContains("T=197.59 N·m", substring = true)

        scrollListToTag("card_p47_stale_warning")
        composeRule.onNodeWithTag("card_p47_stale_warning").assertIsDisplayed()
        composeRule.onNodeWithTag("card_p47_results").assertDoesNotExist()
        composeRule.onNodeWithTag("text_p47_suitability").assertDoesNotExist()

        // Click Hesapla -> fresh results appear
        scrollListToTag("btn_p47_calculate")
        composeRule.onNodeWithTag("btn_p47_calculate").performClick()
        composeRule.waitForIdle()

        scrollListToTag("card_p47_results")
        composeRule.onNodeWithTag("text_p47_torque").assertTextContains("197.59", substring = true)
        composeRule.onNodeWithTag("text_p47_suitability").assertTextContains("UYGUN")

        // Switch to Hollow Shaft -> stale warning triggers again, inner diameter appears and live drawing updates
        scrollListToTag("btn_p47_section_hollow")
        composeRule.onNodeWithTag("btn_p47_section_hollow").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_p47_inner_dia").assertIsDisplayed()
        composeRule.onNodeWithTag("input_p47_inner_dia").performTextReplacement("22")
        composeRule.waitForIdle()

        scrollListToTag("canvas_p47_preview")
        composeRule.onNodeWithTag("canvas_p47_preview")
            .assertContentDescriptionContains("İçi Boş Mil", substring = true)
        composeRule.onNodeWithTag("canvas_p47_preview")
            .assertContentDescriptionContains("Ød_iç=22", substring = true)
        composeRule.onNodeWithTag("card_p47_results").assertDoesNotExist()

        // Boundary validation test: d_iç >= D (45 >= 40) triggers error banner and blocks results
        scrollListToTag("input_p47_inner_dia")
        composeRule.onNodeWithTag("input_p47_inner_dia").performTextReplacement("45")
        composeRule.waitForIdle()
        scrollListToTag("card_p47_validation_errors")
        composeRule.onNodeWithTag("card_p47_validation_errors").assertIsDisplayed()
        composeRule.onNodeWithTag("card_p47_results").assertDoesNotExist()

        // Restore valid hollow inner diameter (24 mm) and recalculate
        scrollListToTag("input_p47_inner_dia")
        composeRule.onNodeWithTag("input_p47_inner_dia").performTextReplacement("24")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("card_p47_validation_errors").assertDoesNotExist()
        scrollListToTag("btn_p47_calculate")
        composeRule.onNodeWithTag("btn_p47_calculate").performClick()
        composeRule.waitForIdle()

        // Verify Tab 1 (Çizim) shows dual torque arrows, hollow dims, all 9 verification rows & verdict
        scrollListToTag("p47_tab_drawing")
        composeRule.onNodeWithTag("p47_tab_drawing").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("canvas_p47_full").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_p47_full")
            .assertContentDescriptionContains("çift yönlü tork okları", substring = true)
        composeRule.onNodeWithTag("canvas_p47_full")
            .assertContentDescriptionContains("İçi Boş Mil", substring = true)
        composeRule.onNodeWithTag("canvas_p47_full")
            .assertContentDescriptionContains("ØD=40 mm", substring = true)
        composeRule.onNodeWithTag("canvas_p47_full")
            .assertContentDescriptionContains("Ød_iç=24 mm", substring = true)
        composeRule.onNodeWithTag("canvas_p47_full")
            .assertContentDescriptionContains("L=900 mm", substring = true)
        composeRule.onNodeWithTag("canvas_p47_full")
            .assertContentDescriptionContains("197.59 N·m", substring = true)

        composeRule.onNodeWithTag("card_p47_verification_table").assertExists()
        listOf(
            "verif_p47_torque",
            "verif_p47_shear",
            "verif_p47_allowable",
            "verif_p47_safety",
            "verif_p47_twist",
            "verif_p47_twist_per_len",
            "verif_p47_min_dia",
            "verif_p47_selected_dia",
            "verif_p47_status"
        ).forEach { rowTag ->
            composeRule.onNodeWithTag(rowTag).assertExists()
        }
        composeRule.onNodeWithTag("card_p47_verdict_banner").assertExists()
        composeRule.onNodeWithTag("text_p47_verdict_summary").assertTextContains("Sonuç:", substring = true)

        // Verify Tab 2 (Formüller) shows all 5 live formula blocks, outer-surface hollow note, canvas, 9-row table, eval summary & assumptions
        scrollListToTag("p47_tab_formulas")
        composeRule.onNodeWithTag("p47_tab_formulas").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("card_p47_formula_torque")
            .assertIsDisplayed()
            .assert(hasAnyDescendant(hasText("197.59", substring = true)))
        composeRule.onNodeWithTag("card_p47_formula_inertia").assertExists()
        composeRule.onNodeWithTag("card_p47_formula_shear")
            .assertExists()
            .assert(hasAnyDescendant(hasText("dış yüzeyde", substring = true)))
        composeRule.onNodeWithTag("card_p47_formula_twist")
            .assertExists()
            .assert(hasAnyDescendant(hasText("rad", substring = true)))
        composeRule.onNodeWithTag("card_p47_formula_safety")
            .assertExists()
            .assert(hasAnyDescendant(hasText("iki kez uygulanmaz", substring = true)))
        composeRule.onNodeWithTag("canvas_p47_formula_drawing").assertExists()
        composeRule.onNodeWithTag("card_p47_verification_table").assertExists()
        composeRule.onNodeWithTag("verif_p47_torque")
            .assert(hasAnyDescendant(hasText("197.59", substring = true)))
        composeRule.onNodeWithTag("card_p47_eval_summary").assertExists()
        composeRule.onNodeWithTag("card_p47_assumptions").assertExists()

        // Switch to Tab 3 (Rapor) and save to History & Favorites + verify History route mapping
        scrollListToTag("p47_tab_report")
        composeRule.onNodeWithTag("p47_tab_report").performClick()
        composeRule.waitForIdle()
        scrollListToTag("card_p47_report_summary")
        composeRule.onNodeWithTag("card_p47_report_summary").assertIsDisplayed()
        scrollListToTag("btn_p47_report_save")
        composeRule.onNodeWithTag("btn_p47_report_save").performClick()

        composeRule.waitUntil(timeoutMillis = 5000) {
            runBlocking { favoriteRepo.allFavorites.first().any { it.moduleKey == "torsion" } }
        }
        val calcs = runBlocking { calcRepo.allCalculations.first() }
        val savedTorsion = calcs.firstOrNull { it.title.startsWith("Burulma Hesabı:") }
        assertNotNull("Expected saved torsion calculation in Room history", savedTorsion)
        assertEquals("torsion", HistoryParameterExtractor.mapCalculationToRoute(savedTorsion!!))
        assertEquals(6, HistoryParameterExtractor.extractPayload(savedTorsion).mechanicsTabHint)

        // Verify PDF generation produces a valid real multi-page A4 PDF file from Torsion result
        val c45 = MaterialRepository.getById("c45")!!
        val resForPdf = MechanicsCalculator.calculateTorsionDesign(
            powerKw = 30.0, rpm = 1450.0, autoTorqueFromPower = true, manualTorqueNm = null,
            sectionType = TorsionSectionType.HOLLOW, outerDiameterMm = 40.0, innerDiameterMm = 24.0,
            lengthMm = 900.0, materialId = c45.id, materialName = c45.name, materialNorm = c45.standardNorm,
            materialYieldStrengthMpa = c45.verifiedYieldStrengthOrNull(),
            materialShearModulusGpa = c45.verifiedShearModulusOrNull(),
            useCustomShearModulus = false, customShearModulusGpa = null,
            targetSafetyFactor = 2.0, useCustomAllowableShear = false, customAllowableShearMpa = null
        )!!
        val payload = buildTorsionPdfReportPayload(resForPdf)
        val pdfFile = PdfReportGenerator.createPdfFile(
            context = context,
            calculationTitle = payload.calculationTitle,
            category = payload.category,
            inputs = payload.inputs,
            formulas = payload.formulas,
            steps = payload.steps,
            results = payload.results,
            technicalNotes = payload.technicalNotes
        )
        assertNotNull(pdfFile)
        assertTrue(pdfFile!!.exists() && pdfFile.length() > 1024L)
    }

    @Test
    fun pdfP47_solidHollowAndUnsafeMultiPageA4_verifyPageCountGeometryAndDrawingStreams() {
        val c45 = MaterialRepository.getById("c45")!!

        val solidRes = MechanicsCalculator.calculateTorsionDesign(
            powerKw = 15.0, rpm = 1450.0, autoTorqueFromPower = true, manualTorqueNm = null,
            sectionType = TorsionSectionType.SOLID, outerDiameterMm = 40.0, innerDiameterMm = null,
            lengthMm = 900.0, materialId = c45.id, materialName = c45.name, materialNorm = c45.standardNorm,
            materialYieldStrengthMpa = c45.verifiedYieldStrengthOrNull(),
            materialShearModulusGpa = c45.verifiedShearModulusOrNull(),
            useCustomShearModulus = false, customShearModulusGpa = null,
            targetSafetyFactor = 2.0, useCustomAllowableShear = false, customAllowableShearMpa = null
        )!!

        val solidConfig = PdfReportGenerator.TorsionEngineeringPdfConfig(
            reportTitle = "Burulma Hesaplama Mühendislik Raporu",
            reportNumber = "KP-P4.7-20261203-015",
            dateTimeText = "03.12.2026 12:00",
            preparedBy = "Şefik Kaplan",
            projectCompany = "Kaplan Mekanik Pro A.Ş.",
            description = "Dolu mil C45 burulma dayanımı ve açı kontrolü; Türkçe karakterler: ğüşıöçĞÜŞİÖÇ."
        )
        val solidPdf = PdfReportGenerator.createTorsionEngineeringPdf(context, solidRes, solidConfig)
        assertNotNull(solidPdf)
        val sPdf = solidPdf!!
        assertTrue(sPdf.file.exists() && sPdf.sizeBytes > 2048L)
        assertTrue("Expected multi-page A4 report, got ${sPdf.pageCount}", sPdf.pageCount >= 2)

        com.tom_roush.pdfbox.pdmodel.PDDocument.load(sPdf.file).use { doc ->
            assertEquals(sPdf.pageCount, doc.numberOfPages)
            for (i in 0 until doc.numberOfPages) {
                val media = doc.getPage(i).mediaBox
                assertEquals(595f, media.width, 1.0f)
                assertEquals(842f, media.height, 1.0f)
                assertTrue("Expected non-empty content stream on page ${i + 1}", doc.getPage(i).hasContents())
            }
        }

        val flattenedSections = sPdf.pageSectionTitles.flatten()
        assertTrue(flattenedSections.any { it.contains("Kapak") })
        assertTrue(flattenedSections.any { it.contains("GİRİŞ") })
        assertTrue(flattenedSections.any { it.contains("Teknik Çizim") })
        assertTrue(flattenedSections.any { it.contains("SONUÇLARI") })
        assertTrue(flattenedSections.any { it.contains("FORMÜLLER") })
        assertTrue(flattenedSections.any { it.contains("Doğrulama") })
        assertTrue(flattenedSections.any { it.contains("VARSAYIMLAR") })

        // Hollow & Unsafe (YETERSİZ) report
        val hollowUnsafeRes = MechanicsCalculator.calculateTorsionDesign(
            powerKw = 45.0, rpm = 950.0, autoTorqueFromPower = true, manualTorqueNm = null,
            sectionType = TorsionSectionType.HOLLOW, outerDiameterMm = 26.0, innerDiameterMm = 20.0,
            lengthMm = 1200.0, materialId = c45.id, materialName = c45.name, materialNorm = c45.standardNorm,
            materialYieldStrengthMpa = c45.verifiedYieldStrengthOrNull(),
            materialShearModulusGpa = c45.verifiedShearModulusOrNull(),
            useCustomShearModulus = false, customShearModulusGpa = null,
            targetSafetyFactor = 2.0, useCustomAllowableShear = false, customAllowableShearMpa = null
        )!!
        assertFalse(hollowUnsafeRes.isSuitable)

        val hollowPdf = PdfReportGenerator.createTorsionEngineeringPdf(
            context = context,
            result = hollowUnsafeRes,
            config = solidConfig.copy(
                reportNumber = "KP-P4.7-20261203-016",
                description = "İçi boş mil yetersiz kesit testi."
            )
        )
        assertNotNull(hollowPdf)
        assertTrue(hollowPdf!!.file.exists() && hollowPdf.sizeBytes > 2048L)
        assertTrue(hollowPdf.pageCount >= 2)
        println("P47_PDF_PAGE_COUNT solid=${sPdf.pageCount} hollow=${hollowPdf.pageCount}")

        // Reduced sections toggle shrinks page count cleanly
        val compactPdf = PdfReportGenerator.createTorsionEngineeringPdf(
            context = context,
            result = solidRes,
            config = solidConfig.copy(
                sections = PdfReportGenerator.TorsionSectionSelection(
                    includeCover = true,
                    includeInputs = false,
                    includeDrawing = false,
                    includeResults = true,
                    includeFormulas = false,
                    includeVerification = false,
                    includeAssumptions = false
                )
            )
        )
        assertNotNull(compactPdf)
        assertEquals(1, compactPdf!!.pageCount)

        // Print & Share helpers execute safely
        val shareOk = PdfReportGenerator.sharePdfFile(context, sPdf.file, "Test", "Body")
        assertTrue(shareOk)
        // PrintManager call should return a clean pair without throwing
        PdfReportGenerator.printPdfFile(context, sPdf.file, "Burulma Test")
    }

    @Test
    fun uiP47_4_reportTabPreviewMultiPageAndStaleGuard_workEndToEnd() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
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

        scrollListToTag("menu_shaft_torsion")
        composeRule.onNodeWithTag("menu_shaft_torsion").performClick()
        composeRule.waitForIdle()

        // Go directly to Tab 3 (Rapor) for active default session (15 kW, 1450 d/d, Ø40 mm)
        composeRule.onNodeWithTag("p47_tab_report").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("card_p47_report_config").assertIsDisplayed()
        composeRule.onNodeWithTag("input_p47_report_title").assertIsDisplayed()
        composeRule.onNodeWithTag("input_p47_report_no").assertTextContains("KP-P4.7-", substring = true)

        // Refresh report number and verify metadata & sections cards
        composeRule.onNodeWithTag("btn_p47_refresh_report_no").performClick()
        composeRule.waitForIdle()

        scrollListToTag("card_p47_report_sections")
        composeRule.onNodeWithTag("chk_p47_sec_cover").assertExists()
        composeRule.onNodeWithTag("chk_p47_sec_drawing").assertExists()
        composeRule.onNodeWithTag("chk_p47_sec_verification").assertExists()

        // Generate real PDF via Kaydet (PDF)
        scrollListToTag("btn_p47_report_pdf")
        composeRule.onNodeWithTag("btn_p47_report_pdf").performClick()
        composeRule.waitForIdle()

        scrollListToTag("card_p47_pdf_status")
        composeRule.onNodeWithTag("card_p47_pdf_status").assertIsDisplayed()
        composeRule.onNodeWithTag("text_p47_pdf_page_count").assertTextContains("Sayfa", substring = true)

        // Open A4 Multi-Page PDF Önizleme Modal
        scrollListToTag("btn_p47_report_preview")
        composeRule.onNodeWithTag("btn_p47_report_preview").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dialog_p47_pdf_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("text_p47_preview_page_indicator").assertTextContains("1 /", substring = true)
        composeRule.onNodeWithTag("canvas_p47_preview_a4").assertExists()

        // Switch to page 2 in preview and verify footer updates
        composeRule.onNodeWithTag("btn_p47_preview_page_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("text_p47_preview_page_indicator").assertTextContains("2 /", substring = true)
        composeRule.onNodeWithTag("text_p47_preview_footer_page").assertTextContains("Sayfa 2 /", substring = true)

        // Close preview
        composeRule.onNodeWithTag("btn_p47_preview_close").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dialog_p47_pdf_preview").assertDoesNotExist()

        // Modify an input -> old PDF/results become stale, Rapor tab blocks export until Hesapla
        scrollListToTag("p47_tab_calc")
        composeRule.onNodeWithTag("p47_tab_calc").performClick()
        composeRule.waitForIdle()
        scrollListToTag("input_p47_power_kw")
        composeRule.onNodeWithTag("input_p47_power_kw").performTextReplacement("22")
        composeRule.waitForIdle()

        scrollListToTag("p47_tab_report")
        composeRule.onNodeWithTag("p47_tab_report").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("card_p47_stale_warning").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_p47_report_preview").assertDoesNotExist()
        composeRule.onNodeWithTag("btn_p47_report_pdf").assertDoesNotExist()
        composeRule.onNodeWithTag("card_p47_pdf_status").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-mdpi")
    fun ui_narrowScreen320dp_rendersTorsionTabsAndVerificationTableWithoutCrash() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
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
        scrollListToTag("menu_shaft_torsion")
        composeRule.onNodeWithTag("menu_shaft_torsion").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hero_p47_torsion").assertIsDisplayed()
        composeRule.onNodeWithTag("p47_tab_drawing").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("canvas_p47_full").assertIsDisplayed()
        composeRule.onNodeWithTag("card_p47_verification_table").assertExists()
        composeRule.onNodeWithTag("p47_tab_report").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("card_p47_report_config").assertIsDisplayed()
    }

    private fun scrollListToTag(tag: String) {
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag(tag))
    }
}
