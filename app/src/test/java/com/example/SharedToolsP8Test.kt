package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.CalculationEntity
import com.example.data.db.SealDatabase
import com.example.data.model.MaterialCategory
import com.example.data.model.MaterialP8Group
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.MaterialRepository
import com.example.data.repository.NoteRepository
import com.example.domain.calculations.UnitConverterEngine
import com.example.domain.pdf.PdfReportGenerator
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringUnitSystem
import com.example.domain.platform.ModuleAvailabilityStatus
import com.example.domain.platform.PlatformModuleRegistry
import com.example.domain.platform.StandardBody
import com.example.domain.platform.TechnicalStandardsRegistry
import com.example.domain.shared.CommonCalcOutcome
import com.example.domain.shared.CommonEngineeringCalculators
import com.example.domain.shared.Geometric2DShape
import com.example.domain.shared.Geometric3DShape
import com.example.domain.shared.WeightedValueEntry
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.DiagramsScreen
import com.example.ui.screens.DisciplineHubScreen
import com.example.ui.screens.MaterialLibraryScreen
import com.example.ui.screens.UnitConverterScreen
import com.example.ui.screens.shared.SharedCalcTab
import com.example.ui.screens.shared.SharedReportPackScreen
import com.example.ui.screens.shared.SharedTechnicalCalcsScreen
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class SharedToolsP8Test {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var noteRepo: NoteRepository
    private lateinit var favoriteRepo: FavoriteRepository

    private var keepMounted by mutableStateOf(true)
    private var didSetContent = false

    @Before
    fun setup() {
        keepMounted = true
        didSetContent = false
        context = ApplicationProvider.getApplicationContext()
        appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        sealDb = Room.inMemoryDatabaseBuilder(context, SealDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        calcRepo = CalculationRepository(appDb.calculationDao())
        noteRepo = NoteRepository(appDb.noteDao())
        favoriteRepo = FavoriteRepository(
            favoriteDao = appDb.favoriteDao(),
            calculationDao = appDb.calculationDao(),
            sealCatalogDao = sealDb.sealCatalogDao(),
            autoSync = false
        )
    }

    @After
    fun tearDown() {
        keepMounted = false
        if (didSetContent) {
            composeRule.waitForIdle()
        }
        appDb.close()
        sealDb.close()
    }

    private fun assertSuccessValue(
        value: Double,
        from: String,
        to: String,
        expected: Double,
        tolerance: Double = 1e-3,
        preferredCategoryId: String? = null
    ) {
        val res = EngineeringUnitSystem.convert(value, from, to, preferredCategoryId)
        assertTrue("Expected Success converting $value $from -> $to, got $res", res is EngineeringUnitSystem.ConversionResult.Success)
        val actual = (res as EngineeringUnitSystem.ConversionResult.Success).value
        assertEquals("Mismatch converting $value $from -> $to", expected, actual, tolerance)
    }

    @Test
    fun unitConverterEngine_allP8CategoriesAliasesAndTemperatureOffsets_areExact() {
        // Length
        assertSuccessValue(1.0, "inch", "mm", 25.4)
        assertSuccessValue(1.0, "feet", "m", 0.3048)
        assertSuccessValue(2.5, "km", "m", 2500.0)

        // Area
        assertSuccessValue(1.0, "m²", "cm²", 10_000.0)
        assertSuccessValue(1.0, "cm2", "mm2", 100.0)

        // Volume
        assertSuccessValue(1.0, "m³", "litre", 1000.0)
        assertSuccessValue(1.0, "L", "cm³", 1000.0)
        assertSuccessValue(1.0, "cm3", "mm3", 1000.0)

        // Mass & Force
        assertSuccessValue(2.0, "ton", "kg", 2000.0)
        assertSuccessValue(500.0, "mg", "g", 0.5)
        assertSuccessValue(1.0, "kN", "N", 1000.0)
        assertSuccessValue(1.0, "kgf", "N", 9.80665)

        // Torque
        assertSuccessValue(15.0, "Nm", "Nmm", 15_000.0)
        assertSuccessValue(1.2, "kNm", "Nm", 1200.0)

        // Pressure & Stress
        assertSuccessValue(1.0, "bar", "kPa", 100.0, preferredCategoryId = "pressure")
        assertSuccessValue(1.0, "MPa", "bar", 10.0, preferredCategoryId = "pressure")
        assertSuccessValue(2.0, "GPa", "MPa", 2000.0, preferredCategoryId = "stress")
        assertSuccessValue(100.0, "psi", "Pa", 689_476.0, tolerance = 5.0, preferredCategoryId = "pressure")

        // Power & Energy
        assertSuccessValue(1.0, "kW", "W", 1000.0)
        assertSuccessValue(10.0, "HP", "kW", 7.4569987, tolerance = 1e-4)
        assertSuccessValue(1.0, "kWh", "kJ", 3600.0)
        assertSuccessValue(1.0, "Wh", "J", 3600.0)

        // Temperature offset conversions
        assertSuccessValue(0.0, "°C", "°F", 32.0)
        assertSuccessValue(100.0, "°C", "°F", 212.0)
        assertSuccessValue(0.0, "°C", "K", 273.15)
        assertSuccessValue(-40.0, "°F", "°C", -40.0)
        assertSuccessValue(300.0, "K", "°C", 26.85)

        // Angular velocity, Linear speed, Flow rate
        assertSuccessValue(60.0, "rpm", "rad/s", 2.0 * PI, tolerance = 1e-4, preferredCategoryId = "angular_velocity")
        assertSuccessValue(1000.0, "mm/s", "m/s", 1.0)
        assertSuccessValue(10.0, "m/s", "km/h", 36.0)
        assertSuccessValue(60.0, "L/min", "m³/h", 3.6)
        assertSuccessValue(3600.0, "m³/h", "m³/s", 1.0)

        // Density & Viscosity (all 16 requested P8 quantities + extra engineering categories present)
        val requiredP8CategoryIds = setOf(
            "length", "area", "volume", "mass", "force", "pressure", "stress",
            "energy", "power", "torque", "temperature", "flow_rate", "speed",
            "angular_velocity", "density", "dynamic_viscosity", "kinematic_viscosity"
        )
        val presentCategoryIds = UnitConverterEngine.categories.map { it.id }.toSet()
        assertTrue(UnitConverterEngine.categories.size >= 16)
        assertTrue("All P8 unit categories must exist", presentCategoryIds.containsAll(requiredP8CategoryIds))
        assertSuccessValue(7.85, "g/cm³", "kg/m³", 7850.0)
        assertSuccessValue(1.0, "t/m³", "kg/m³", 1000.0)
        assertSuccessValue(1000.0, "cP", "Pa·s", 1.0)
        assertSuccessValue(250.0, "mpa.s", "cP", 250.0)
        assertSuccessValue(46.0, "cSt", "mm²/s", 46.0)
        assertSuccessValue(1000.0, "cSt", "m²/s", 0.001, tolerance = 1e-6)

        // New pressure, stress & flow units
        assertSuccessValue(1.0, "kgf/cm²", "bar", 0.980665, tolerance = 1e-4, preferredCategoryId = "pressure")
        assertSuccessValue(1.0, "kgf/mm²", "MPa", 9.80665, tolerance = 1e-4, preferredCategoryId = "stress")
        assertSuccessValue(1.0, "m³/dak", "L/min", 1000.0, tolerance = 1e-3, preferredCategoryId = "flow_rate")
        assertSuccessValue(100.0, "CFM", "m³/h", 169.901, tolerance = 0.05, preferredCategoryId = "flow_rate")

        // Incompatible unit pair check
        val bad = EngineeringUnitSystem.convert(10.0, "Nm", "bar")
        assertTrue(bad is EngineeringUnitSystem.ConversionResult.IncompatibleOrUnknown)
    }

    @Test
    fun materialLibrary_all9Groups_sourcesAndStrictNullHonesty_areEnforced() {
        // Ensure zero duplicate IDs across entire repository (prevents LazyColumn key crash)
        val allIds = MaterialRepository.materials.map { it.id }
        assertEquals("All material IDs must be unique", allIds.size, allIds.toSet().size)

        val nineGroups = listOf(
            MaterialP8Group.STRUCTURAL_STEELS,
            MaterialP8Group.QUENCHED_TEMPERED_STEELS,
            MaterialP8Group.TOOL_STEELS,
            MaterialP8Group.STAINLESS_STEELS,
            MaterialP8Group.ALUMINUM_ALLOYS,
            MaterialP8Group.COPPER_ALLOYS,
            MaterialP8Group.CAST_IRONS,
            MaterialP8Group.POLYMERS,
            MaterialP8Group.TECHNICAL_PLASTICS
        )
        nineGroups.forEach { grp ->
            val items = MaterialRepository.searchByGroup(query = "", group = grp)
            assertTrue("Group ${grp.titleTr} must not be empty", items.isNotEmpty())
        }

        // Brass & Bronze explicitly searchable by Turkish category names and populated
        val brassItems = MaterialRepository.searchByGroup(query = "pirinç")
        val bronzeItems = MaterialRepository.searchByGroup(query = "bronz")
        assertTrue(brassItems.any { it.category == MaterialCategory.BRASS })
        assertTrue(bronzeItems.any { it.category == MaterialCategory.BRONZE })

        MaterialRepository.materials.forEach { mat ->
            assertTrue(
                "Material ${mat.id} must expose a resolved data source",
                MaterialRepository.resolvedDataSource(mat).isNotBlank()
            )
        }

        val gg20 = MaterialRepository.materials.first { it.id == "gg20" }
        assertTrue("yieldStrength" in gg20.unverifiedPropertyKeys)
        assertNull("Cast iron yieldStrength must return null when unverified", gg20.verifiedYieldStrengthOrNull())
        assertNotNull("Cast iron tensileStrength should be verified", gg20.verifiedTensileStrengthOrNull())

        val pc = MaterialRepository.materials.first { it.id == "pc_polycarbonate" }
        assertNull("Amorphous PC Tg should not be presented as crystalline meltingPoint", pc.verifiedMeltingPointOrNull())
    }

    @Test
    fun technicalStandardsRegistry_bodiesDisciplinesAndCopyrightNotice_areConsistent() {
        val requiredBodies = listOf(
            StandardBody.ISO,
            StandardBody.DIN,
            StandardBody.EN,
            StandardBody.TS,
            StandardBody.IEC,
            StandardBody.ASTM
        )
        requiredBodies.forEach { body ->
            val matches = TechnicalStandardsRegistry.filterStandards(body = body)
            assertTrue("StandardBody ${body.code} must have at least 1 reference", matches.isNotEmpty())
        }

        TechnicalStandardsRegistry.references.forEach { ref ->
            assertTrue(ref.standardNumber.isNotBlank())
            assertTrue(ref.versionOrRevision.isNotBlank())
            assertTrue(ref.dataDate.isNotBlank())
            assertTrue(ref.source.isNotBlank())
            assertTrue(ref.scopeTr.isNotBlank())
            assertTrue(ref.disciplines.isNotEmpty())
        }

        assertTrue(TechnicalStandardsRegistry.COPYRIGHT_TRANSPARENCY_NOTICE_TR.contains("tam standart metinleri"))

        val category8 = PlatformModuleRegistry.modulesForDiscipline(EngineeringDiscipline.SHARED_ENGINEERING_TOOLS)
        assertEquals(8, category8.size)
        assertTrue(category8.all { it.status == ModuleAvailabilityStatus.ACTIVE_READY })
    }

    @Test
    fun commonEngineeringCalculators_mathGeometryToleranceSafety_andPdfBundle_workAccurately() = runBlocking {
        // 1. Linear interpolation + extrapolation + zero-dx validation
        val interp = CommonEngineeringCalculators.calculateLinearInterpolation(10.0, 20.0, 30.0, 60.0, 20.0)
        assertTrue(interp is CommonCalcOutcome.Success)
        val interpData = (interp as CommonCalcOutcome.Success).data
        assertEquals(40.0, interpData.yResult, 1e-6)
        assertFalse(interpData.isExtrapolation)

        val extrap = CommonEngineeringCalculators.calculateLinearInterpolation(10.0, 20.0, 30.0, 60.0, 40.0)
        assertTrue((extrap as CommonCalcOutcome.Success).data.isExtrapolation)
        assertEquals(80.0, extrap.data.yResult, 1e-6)

        assertTrue(
            CommonEngineeringCalculators.calculateLinearInterpolation(10.0, 20.0, 10.0, 60.0, 15.0)
                is CommonCalcOutcome.ValidationError
        )

        // 2. Two-point ratio & percentage change
        val ratio = CommonEngineeringCalculators.calculateTwoPointRatio(0.0, 0.0, 3.0, 4.0) as CommonCalcOutcome.Success
        assertEquals(5.0, ratio.data.euclideanDistance, 1e-6)
        assertEquals(4.0 / 3.0, ratio.data.slope ?: 0.0, 1e-6)

        val pct = CommonEngineeringCalculators.calculatePercentageChange(200.0, 250.0) as CommonCalcOutcome.Success
        assertEquals(25.0, pct.data.percentChange, 1e-6)
        assertEquals(230.0, CommonEngineeringCalculators.calculatePercentageTarget(200.0, 15.0) ?: 0.0, 1e-6)
        assertTrue(CommonEngineeringCalculators.calculatePercentageChange(0.0, 100.0) is CommonCalcOutcome.ValidationError)

        // 3. Means & statistics (arithmetic, weighted, median, variance, std dev, CV%)
        val means = CommonEngineeringCalculators.calculateMeans(
            listOf(
                WeightedValueEntry(10.0, 1.0),
                WeightedValueEntry(20.0, 3.0),
                WeightedValueEntry(30.0, 1.0)
            )
        ) as CommonCalcOutcome.Success
        assertEquals(20.0, means.data.arithmeticMean, 1e-6)
        assertEquals(20.0, means.data.weightedMean, 1e-6)
        assertEquals(20.0, means.data.medianValue, 1e-6)
        assertEquals(100.0, means.data.sampleVariance ?: 0.0, 1e-6)
        assertEquals(10.0, means.data.sampleStdDev ?: 0.0, 1e-6)
        assertEquals(50.0, means.data.coefficientOfVariationPercent ?: 0.0, 1e-6)
        assertNotNull(means.data.populationStdDev)

        // 4. Unit weight & 2D / 3D geometry
        val weight = CommonEngineeringCalculators.calculateUnitWeight(1000.0, 7850.0, "S355J2", 1000.0) as CommonCalcOutcome.Success
        assertEquals(7.85, weight.data.massKg, 1e-4)
        assertEquals(7.85, weight.data.linearMassKgPerM ?: 0.0, 1e-4)

        val rect = CommonEngineeringCalculators.calculateGeometric2D(Geometric2DShape.RECTANGLE, 100.0, 50.0) as CommonCalcOutcome.Success
        assertEquals(5000.0, rect.data.areaMm2, 1e-6)
        assertEquals(300.0, rect.data.perimeterMm ?: 0.0, 1e-6)

        val cyl = CommonEngineeringCalculators.calculateGeometric3D(Geometric3DShape.CYLINDER, 100.0, 100.0, densityKgPerM3 = 7850.0) as CommonCalcOutcome.Success
        assertEquals(PI * 2500.0 * 100.0, cyl.data.volumeMm3, 1.0)
        assertTrue((cyl.data.estimatedMassKg ?: 0.0) > 6.0)

        // 5. Tolerance band & Safety factor
        val tol = CommonEngineeringCalculators.calculateToleranceBand(50.0, 0.025, 0.0, -0.009, -0.025) as CommonCalcOutcome.Success
        assertEquals(0.025, tol.data.toleranceWidthMm, 1e-6)
        assertEquals(0.050, tol.data.pairMaxClearanceOrGapMm ?: 0.0, 1e-6)
        assertEquals(0.009, tol.data.pairMinClearanceOrGapMm ?: 0.0, 1e-6)

        val fos = CommonEngineeringCalculators.calculateSafetyFactor(355.0, 177.5, "MPa") as CommonCalcOutcome.Success
        assertEquals(2.0, fos.data.safetyFactor, 1e-6)
        assertEquals(50.0, fos.data.utilizationPercent, 1e-4)

        // 6. Unified Report & Repository Integration & Batch A4 PDF
        val report = CommonEngineeringCalculators.buildUnifiedReport(
            title = "Emniyet Katsayısı",
            inputs = listOf("Sınır" to "355 MPa", "Çalışma" to "177.5 MPa"),
            formulas = listOf(EngineeringFormulaInfo("FOS", "S = R / σ")),
            steps = fos.data.formulaSteps,
            primaryLabel = "Emniyet Katsayısı",
            primaryValue = "2.000",
            primaryUnit = ""
        )
        val singlePdf = report.exportPdf(context, share = false)
        assertNotNull(singlePdf)
        assertTrue(singlePdf!!.exists() && singlePdf.length() > 0L)

        val savedId = calcRepo.save(
            CalculationEntity(
                title = "Enterpolasyon Test",
                category = "Ortak Teknik Hesaplamalar",
                inputSummary = "x1=10, x2=30",
                resultSummary = "y=40",
                formulaUsed = "y = y1 + t*(y2-y1)"
            )
        )
        assertTrue(savedId > 0L)
        assertEquals("shared_technical_calcs", FavoriteKeyBuilder.inferModuleKey("Ortak Teknik Hesaplamalar", "Ortak Teknik Hesaplamalar"))
        assertEquals("shared_formula_audit_pack", FavoriteKeyBuilder.inferModuleKey("Proje Paketi", "Proje Paketi"))

        val allCalcs = calcRepo.allCalculations.first()
        val bundlePdf = PdfReportGenerator.createMultiCalculationBundlePdf(
            context = context,
            bundleTitle = "P8 Doğrulama Paketi",
            records = allCalcs,
            share = false
        )
        assertNotNull(bundlePdf)
        assertTrue(bundlePdf!!.exists() && bundlePdf.length() > 0L)
    }

    @Test
    fun unitConverterScreen_searchesAndDisplaysConvertedResult() {
        didSetContent = true
        composeRule.setContent {
            if (keepMounted) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        UnitConverterScreen(onNavigateBack = {})
                    }
                }
            }
        }

        composeRule.onNodeWithTag("search_bar_unit_converter").performTextReplacement("Tork")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cat_chip_torque").assertIsDisplayed().performClick()
        // Comma decimal input in Turkish should compute cleanly without error
        composeRule.onNodeWithTag("input_converter_value").performTextReplacement("12,5")
        composeRule.onNodeWithTag("btn_swap_units").performClick()
        composeRule.onNodeWithTag("unit_converter_primary_result").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_copy_converter_result").assertIsDisplayed()

        // Invalid input triggers inline error banner
        composeRule.onNodeWithTag("input_converter_value").performTextReplacement("abc")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unit_converter_error_banner").assertIsDisplayed()

        // Temperature below absolute zero displays physics warning
        composeRule.onNodeWithTag("search_bar_unit_converter").performTextReplacement("Sıcaklık")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cat_chip_temperature").performClick()
        composeRule.onNodeWithTag("input_converter_value").performTextReplacement("-300")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unit_converter_abs_zero_warning").assertIsDisplayed()
    }

    @Test
    fun materialLibraryScreen_shows9Groups_copperSubFilters_unverifiedDash_andStandardsTab() {
        didSetContent = true
        composeRule.setContent {
            if (keepMounted) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        MaterialLibraryScreen(
                            onNavigateBack = {},
                            noteRepository = noteRepo
                        )
                    }
                }
            }
        }

        // Verify Copper Alloys sub-filter chips for Pirinç & Bronz
        composeRule.onNodeWithTag("material_group_chip_${MaterialP8Group.COPPER_ALLOYS.name}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("copper_sub_chip_${MaterialCategory.BRASS.name}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("material_card_cuzn39pb3").assertIsDisplayed()

        composeRule.onNodeWithTag("copper_sub_chip_${MaterialCategory.BRONZE.name}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("material_card_cusn8").assertIsDisplayed()

        // Verify group filter & strict null-honesty card for gg20
        composeRule.onNodeWithTag("material_group_chip_${MaterialP8Group.CAST_IRONS.name}")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("material_card_gg20").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodesWithText("Standart veri yok", substring = true).fetchSemanticsNodes().isNotEmpty()
        )

        // Switch to Standards tab and verify ISO filter & copyright transparency notice
        composeRule.onNodeWithTag("tab_standards_library").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("std_body_chip_ISO").assertIsDisplayed().performClick()
        composeRule.onNodeWithText(TechnicalStandardsRegistry.COPYRIGHT_TRANSPARENCY_NOTICE_TR).assertIsDisplayed()
    }

    @Test
    fun diagramsScreen_switchesToNewP8InteractiveTabsCleanly() {
        didSetContent = true
        composeRule.setContent {
            if (keepMounted) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        DiagramsScreen(onNavigateBack = {})
                    }
                }
            }
        }

        composeRule.onNodeWithTag("diagrams_tab_5").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("diagram_geometry_card").assertIsDisplayed()
        composeRule.onNodeWithText("Temel Geometrik Şekiller ve Teknik Ölçülendirme").assertIsDisplayed()
        composeRule.onNodeWithTag("diag_geom_shape_1").performClick()

        composeRule.onNodeWithTag("diagrams_tab_6").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("diagram_cross_section_card").assertIsDisplayed()
        composeRule.onNodeWithText("Kesit Çizimleri ve Teknik Şemalar").assertIsDisplayed()
        composeRule.onNodeWithTag("diag_section_type_1").performClick()

        composeRule.onNodeWithTag("diagrams_tab_7").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("diagram_calc_result_card").assertIsDisplayed()
        composeRule.onNodeWithText("Hesap Sonuç Diyagramları").assertIsDisplayed()
        composeRule.onNodeWithTag("diag_result_mode_1").performClick()

        // Verify transparent CAD compatibility notice is present
        composeRule.onNodeWithTag("diagrams_cad_honesty_note").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun sharedTechnicalCalcsScreen_phoneLayout_presetsMeansAndToleranceBridge() {
        var openedTolerance = false

        didSetContent = true
        composeRule.setContent {
            if (keepMounted) {
                CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                    KaplanMekanikTheme {
                        ProvideKaplanLayoutInfo {
                            SharedTechnicalCalcsScreen(
                                repository = calcRepo,
                                onOpenTolerance = { openedTolerance = true },
                                onNavigateBack = {}
                            )
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithTag("shared_technical_calcs_screen").assertIsDisplayed()

        // Check enhanced statistical metrics in MEANS tab
        composeRule.onNodeWithTag("shared_calc_tab_${SharedCalcTab.MEANS.key}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodesWithText("Medyan (Ortanca)", substring = true).fetchSemanticsNodes().isNotEmpty()
        )

        // Check resolved material presets (aisi304, al6061t6, cuetp) in UNIT_WEIGHT tab
        composeRule.onNodeWithTag("shared_calc_tab_${SharedCalcTab.UNIT_WEIGHT.key}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unit_weight_mat_aisi304").performScrollTo().performClick()
        composeRule.onNodeWithTag("unit_weight_mat_al6061t6").performScrollTo().performClick()

        // Check tolerance bridge
        composeRule.onNodeWithTag("shared_calc_tab_${SharedCalcTab.TOLERANCE_BRIDGE.key}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_open_iso286_tolerance")
            .performScrollTo()
            .performClick()
        assertTrue(openedTolerance)
    }

    @Test
    fun disciplineHubScreen_exposesSharedToolsQuickAccessRoutes() {
        var openedRoute = ""
        didSetContent = true
        composeRule.setContent {
            if (keepMounted) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        DisciplineHubScreen(
                            discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
                            onNavigateBack = {},
                            onOpenRoute = { openedRoute = it }
                        )
                    }
                }
            }
        }

        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("hub_shared_tools_quick_access"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_quick_route_unit_converter")
            .performScrollTo()
            .performClick()
        assertEquals("unit_converter", openedRoute)
    }

    @Test
    @Config(qualifiers = "w840dp-h1000dp-xxhdpi")
    fun sharedTechnicalCalcsScreen_tabletLayout_triggersBridgesAiConverterAndNote() {
        var openedThermal = false
        var openedConverter = false
        var askedAiPrompt = ""

        didSetContent = true
        composeRule.setContent {
            if (keepMounted) {
                CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                    KaplanMekanikTheme {
                        ProvideKaplanLayoutInfo {
                            SharedTechnicalCalcsScreen(
                                repository = calcRepo,
                                noteRepository = noteRepo,
                                onOpenThermalExpansion = { openedThermal = true },
                                onOpenUnitConverter = { openedConverter = true },
                                onAskKaplanAi = { askedAiPrompt = it },
                                onNavigateBack = {}
                            )
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithTag("shared_calc_tab_${SharedCalcTab.SAFETY_THERMAL.key}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_open_thermal_expansion")
            .performScrollTo()
            .performClick()
        assertTrue(openedThermal)

        composeRule.onNodeWithTag("btn_shared_open_unit_converter")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("btn_shared_ask_ai")
            .performScrollTo()
            .performClick()
        assertTrue(openedConverter)
        assertTrue(askedAiPrompt.contains("Emniyet Katsayısı"))

        composeRule.onNodeWithTag("btn_shared_save_note")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        val notes = runBlocking { noteRepo.allNotes.first() }
        assertTrue(notes.isNotEmpty())
    }

    @Test
    fun sharedReportPackScreen_selectsCalculationsAndExportsNoteAndPdf() = runBlocking {
        val id1 = calcRepo.save(
            CalculationEntity(
                title = "Silindir Kuvveti",
                category = "Hidrolik",
                inputSummary = "D=100mm, P=160bar",
                resultSummary = "F=125.66 kN",
                formulaUsed = "F = P * A"
            )
        )
        didSetContent = true
        composeRule.setContent {
            if (keepMounted) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        SharedReportPackScreen(
                            repository = calcRepo,
                            noteRepository = noteRepo,
                            onNavigateBack = {}
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pack_select_calc_$id1").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_pack_save_note").performClick()
        composeRule.waitForIdle()

        val notes = noteRepo.allNotes.first()
        assertTrue(notes.any { it.title.contains("Proje Paketi") })
    }
}
