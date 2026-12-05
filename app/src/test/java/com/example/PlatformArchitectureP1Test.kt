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
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.CalculationEntity
import com.example.data.db.FavoriteEntity
import com.example.data.db.SealDatabase
import com.example.data.membership.FreeAccessRegistry
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.domain.platform.AiVsEngineComparisonEntry
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringInputModel
import com.example.domain.platform.EngineeringOutputModel
import com.example.domain.platform.EngineeringParameterValue
import com.example.domain.platform.EngineeringResultOrigin
import com.example.domain.platform.EngineeringUnitSystem
import com.example.domain.platform.KaplanAiDisciplineContext
import com.example.domain.platform.ModuleAvailabilityStatus
import com.example.domain.platform.PlatformModuleRegistry
import com.example.domain.platform.PlatformPhase
import com.example.domain.platform.TechnicalStandardsRegistry
import com.example.domain.platform.UnifiedEngineeringReport
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.DisciplineHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MembershipUiState
import com.example.ui.theme.KaplanMekanikTheme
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class PlatformArchitectureP1Test {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var calcRepo: CalculationRepository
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

    @Test
    fun nineDisciplines_andRegistryIntegrity_areCompleteAndHonest() {
        val ordered = PlatformModuleRegistry.disciplinesOrdered()
        assertEquals(9, ordered.size)
        assertEquals(
            listOf(
                "Makine ve Mekanik Sistemler",
                "Elektrik ve Elektronik",
                "Akışkan Sistemleri (Hidrolik ve Pnömatik)",
                "Otomasyon ve Kontrol",
                "İmalat ve Üretim",
                "Bakım ve Güvenilirlik",
                "İnşaat ve Yapı Mühendisliği",
                "Ortak Mühendislik Araçları",
                "KAPLAN AI"
            ),
            ordered.map { it.titleTr }
        )
        assertEquals((1..9).toList(), ordered.map { it.orderNumber })

        // Every moduleKey and route must appear in strictly ONE discipline (zero duplication)
        val allModules = PlatformModuleRegistry.modules
        assertEquals(
            "Duplicate moduleKeys detected across PlatformModuleRegistry",
            allModules.size,
            allModules.map { it.moduleKey }.toSet().size
        )
        val activeModules = PlatformModuleRegistry.allActiveModules()
        assertEquals(
            "Duplicate active routes detected across PlatformModuleRegistry",
            activeModules.size,
            activeModules.mapNotNull { it.route }.toSet().size
        )

        // All existing active modules remain unlocked & navigable in exact single category
        val activeKeys = activeModules.map { it.moduleKey }.toSet()
        listOf(
            "gear", "reducer", "bearing", "bearing_catalog", "seal_catalog",
            "mechanics", "pulley_belt", "tolerance", "gdt", "motor",
            "pump", "pipe", "cylinder", "accumulator",
            "unit_converter", "materials", "diagrams", "heat", "history", "notes",
            "assistant", "part_recognition", "pdf_drawing_ai"
        ).forEach { expected ->
            assertTrue("Existing active module '$expected' must remain active", expected in activeKeys)
        }

        // All 62 roadmap modules (P1..P9) are now ACTIVE_READY and free-access
        assertTrue("hyd_valve_orifice_sizing must now be active", "hyd_valve_orifice_sizing" in activeKeys)
        val planned = PlatformModuleRegistry.allPlannedModules()
        assertTrue("No planned modules remain once P4 is completed", planned.isEmpty())

        assertFalse("No paywalled features exist", FreeAccessRegistry.isAnyFeaturePaywalled())
    }

    @Test
    fun engineeringUnitSystem_supportsAllMandatoryP1Units() {
        val supportMap = EngineeringUnitSystem.verifyAllMandatoryUnitsSupported()
        val missing = supportMap.filterValues { !it }.keys
        assertTrue("All mandatory P1 unit symbols must be supported, missing=$missing", missing.isEmpty())

        // Length
        assertEquals(1500.0, EngineeringUnitSystem.convertOrNull(1.5, "m", "mm")!!, 1e-6)
        assertEquals(2.5, EngineeringUnitSystem.convertOrNull(250.0, "cm", "m")!!, 1e-6)
        assertEquals(3500.0, EngineeringUnitSystem.convertOrNull(3.5, "km", "m")!!, 1e-6)

        // Area & Volume
        assertEquals(1_000_000.0, EngineeringUnitSystem.convertOrNull(1.0, "m²", "mm²")!!, 1e-3)
        assertEquals(1000.0, EngineeringUnitSystem.convertOrNull(1.0, "m³", "L")!!, 1e-6)

        // Mass with ton alias
        assertEquals(2000.0, EngineeringUnitSystem.convertOrNull(2.0, "ton", "kg")!!, 1e-6)
        assertEquals(500.0, EngineeringUnitSystem.convertOrNull(0.5, "kg", "g")!!, 1e-6)

        // Force & Torque with Nm alias
        assertEquals(12.5, EngineeringUnitSystem.convertOrNull(12500.0, "N", "kN")!!, 1e-6)
        assertEquals(0.45, EngineeringUnitSystem.convertOrNull(450.0, "Nm", "kN·m")!!, 1e-6)

        // Pressure
        assertEquals(100_000.0, EngineeringUnitSystem.convertOrNull(1.0, "bar", "Pa")!!, 1e-3)
        assertEquals(100.0, EngineeringUnitSystem.convertOrNull(1.0, "bar", "kPa")!!, 1e-6)
        assertEquals(1.0, EngineeringUnitSystem.convertOrNull(10.0, "bar", "MPa")!!, 1e-6)

        // Power with HP alias
        assertEquals(1000.0, EngineeringUnitSystem.convertOrNull(1.0, "kW", "W")!!, 1e-6)
        assertEquals(745.69987, EngineeringUnitSystem.convertOrNull(1.0, "HP", "W")!!, 1e-3)

        // Electrical V, A, Ω
        assertEquals(230_000.0, EngineeringUnitSystem.convertOrNull(230.0, "V", "mV")!!, 1e-3)
        assertEquals(15.0, EngineeringUnitSystem.convertOrNull(15000.0, "mA", "A")!!, 1e-6)
        assertEquals(4700.0, EngineeringUnitSystem.convertOrNull(4.7, "kΩ", "Ω")!!, 1e-3)

        // Temperature
        assertEquals(298.15, EngineeringUnitSystem.convertOrNull(25.0, "°C", "K")!!, 1e-4)

        // Flow & Speed
        assertEquals(60.0, EngineeringUnitSystem.convertOrNull(1000.0, "L/min", "m³/h")!!, 1e-6)
        assertEquals(25.0, EngineeringUnitSystem.convertOrNull(1500.0, "rpm", "Hz")!!, 1e-6)

        // Incompatible conversion fails cleanly
        val bad = EngineeringUnitSystem.convert(10.0, "V", "kg")
        assertTrue(bad is EngineeringUnitSystem.ConversionResult.IncompatibleOrUnknown)
    }

    @Test
    fun technicalStandardsRegistry_andUnifiedReport_andAiSeparation_areConsistent() {
        TechnicalStandardsRegistry.references.forEach { ref ->
            assertTrue("Standard number required", ref.standardNumber.isNotBlank())
            assertTrue("Source required", ref.source.isNotBlank())
            assertTrue("Version required", ref.versionOrRevision.isNotBlank())
            assertTrue("Data date required", ref.dataDate.isNotBlank())
            assertTrue("Scope required", ref.scopeTr.isNotBlank())
        }

        val notice = TechnicalStandardsRegistry.buildMissingCatalogDataNotice("Özel Kablo Tablosu")
        assertTrue(notice.contains("Veri Eksik"))
        assertTrue(notice.contains("Uydurma değer üretilmedi"))

        // Verify unified report + PDF output
        val input = EngineeringInputModel(
            moduleKey = "gear",
            titleTr = "Düz Dişli Ön Kontrol",
            discipline = EngineeringDiscipline.MECHANICAL,
            parameters = listOf(
                EngineeringParameterValue("m", "Modül", 2.0, "2.0", "mm"),
                EngineeringParameterValue("z1", "Pinyon Diş", 20.0, "20", "")
            ),
            userNotes = "Test platform raporu"
        )
        val output = EngineeringOutputModel(
            moduleKey = "gear",
            titleTr = "Düz Dişli Ön Kontrol",
            discipline = EngineeringDiscipline.MECHANICAL,
            primaryLabel = "Taksimat Çapı d1",
            primaryValue = "40.0",
            primaryUnit = "mm",
            items = listOf(EngineeringParameterValue("i", "Çevrim Oranı", 3.0, "3.0", "")),
            formulasUsed = listOf(EngineeringFormulaInfo("Taksimat Çapı", "d1 = m * z1", standardReferenceId = "DIN_3960")),
            standardReferenceIds = listOf("DIN_3960"),
            origin = EngineeringResultOrigin.ENGINE_VERIFIED
        )

        val report = UnifiedEngineeringReport.fromCalculationOutput(input, output)
        assertEquals(EngineeringDiscipline.MECHANICAL, report.discipline)
        assertEquals(EngineeringResultOrigin.ENGINE_VERIFIED, report.origin)
        assertTrue(report.buildCombinedTechnicalNotes().contains("Doğrulanmış Hesaplama Motoru"))
        val pdfFile = report.exportPdf(context, share = false)
        assertNotNull("Unified report must export non-null PDF", pdfFile)
        assertTrue("Exported PDF must exist and be non-empty", pdfFile!!.exists() && pdfFile.length() > 100L)
        pdfFile.delete()

        // Verify KAPLAN AI covers all 9 disciplines & separates engine vs AI estimate
        assertEquals(9, KaplanAiDisciplineContext.profiles.size)
        val comparison = AiVsEngineComparisonEntry(
            parameterNameTr = "Giriş Torku",
            engineVerifiedValue = 36.23,
            engineUnit = "Nm",
            aiEstimatedValue = 36.23,
            aiUnit = "N·m",
            noteTr = "Ön analiz"
        )
        assertEquals(EngineeringResultOrigin.ENGINE_VERIFIED, comparison.engineOrigin)
        assertEquals(EngineeringResultOrigin.AI_ESTIMATE, comparison.aiOrigin)
        assertEquals(0.0, comparison.relativeDifferencePercent()!!, 1e-6)
    }

    @Test
    fun homeScreen_displaysAll9Disciplines_andNavigatesWithoutInlineDuplicates() {
        val navigatedRoutes = mutableListOf<String>()
        didSetContent = true
        composeRule.setContent {
            if (keepMounted) {
                CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                    KaplanMekanikTheme {
                        ProvideKaplanLayoutInfo {
                            Box(modifier = Modifier.fillMaxSize()) {
                                HomeScreen(
                                    repository = calcRepo,
                                    favoriteRepository = favoriteRepo,
                                    membershipState = MembershipUiState(),
                                    onNavigate = { navigatedRoutes.add(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val listNode = composeRule.onNodeWithTag("dashboard_home_lazy_column")
        PlatformModuleRegistry.disciplinesOrdered().forEach { discipline ->
            listNode.performScrollToNode(hasTestTag("discipline_card_${discipline.id}"))
            composeRule.onNodeWithTag("discipline_card_${discipline.id}").assertIsDisplayed()
            composeRule.onNodeWithText("${discipline.orderNumber}. ${discipline.titleTr}", useUnmergedTree = true)
                .assertIsDisplayed()
            composeRule.onNodeWithTag("discipline_card_${discipline.id}").performClick()
        }

        assertEquals(
            PlatformModuleRegistry.disciplinesOrdered().map { "discipline:${it.id}" },
            navigatedRoutes
        )

        // Legacy duplicate inline widgets must NOT exist on Home
        composeRule.onNodeWithTag("category_tool_gear").assertDoesNotExist()
        composeRule.onNodeWithTag("category_tool_pump").assertDoesNotExist()
        composeRule.onNodeWithTag("category_header_fluid").assertDoesNotExist()
    }

    @Test
    fun disciplineHubScreen_showsActiveAndPlannedHonesty_onPhoneAndTablet() {
        val openedRoutes = mutableListOf<String>()
        var currentDiscipline by mutableStateOf(EngineeringDiscipline.ELECTRICAL_ELECTRONICS)
        didSetContent = true
        composeRule.setContent {
            if (keepMounted) {
                KaplanMekanikTheme {
                    Box(modifier = Modifier.size(width = 840.dp, height = 1000.dp)) {
                        ProvideKaplanLayoutInfo {
                            key(currentDiscipline) {
                                DisciplineHubScreen(
                                    discipline = currentDiscipline,
                                    membershipState = MembershipUiState(),
                                    onNavigateBack = {},
                                    onOpenRoute = { openedRoutes.add(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // P2 Electrical discipline now exposes all 10 active electrical tools + existing motor
        composeRule.onNodeWithTag("discipline_hub_banner_discipline_electrical").assertIsDisplayed()
        composeRule.onNodeWithTag("platform_active_module_elec_fundamentals").assertIsDisplayed().performClick()
        assertEquals(listOf("elec_fundamentals"), openedRoutes)

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("platform_active_module_motor"))
        composeRule.onNodeWithTag("platform_active_module_motor").assertIsDisplayed().performClick()
        assertEquals(listOf("elec_fundamentals", "motor"), openedRoutes)

        // P3 Automation discipline now exposes all 10 active automation tools
        currentDiscipline = EngineeringDiscipline.AUTOMATION_CONTROL
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("discipline_hub_banner_discipline_automation").assertIsDisplayed()
        composeRule.onNodeWithTag("platform_active_module_auto_plc_io").assertIsDisplayed().performClick()
        assertEquals(listOf("elec_fundamentals", "motor", "auto_plc_io"), openedRoutes)

        // P7 Civil discipline is now ACTIVE with 5 core civil/structural modules
        currentDiscipline = EngineeringDiscipline.CIVIL_STRUCTURAL
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("discipline_hub_banner_discipline_civil").assertIsDisplayed()
        composeRule.onNodeWithTag("platform_active_module_civil_beam_column_statics").assertIsDisplayed().performClick()
        assertEquals(listOf("elec_fundamentals", "motor", "auto_plc_io", "civil_beam_column_statics"), openedRoutes)

        // P4 completed: All 5 Hydraulic & Pneumatic modules are now ACTIVE_READY
        currentDiscipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC
        composeRule.waitForIdle()
        val hydPlanned = PlatformModuleRegistry.plannedModulesForDiscipline(EngineeringDiscipline.HYDRAULIC_PNEUMATIC)
        assertTrue("All P4 hydraulic/pneumatic modules are now active", hydPlanned.isEmpty())
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("platform_active_module_hyd_valve_orifice_sizing"))
        composeRule.onNodeWithTag("platform_active_module_hyd_valve_orifice_sizing").assertIsDisplayed().performClick()
        assertEquals(
            listOf("elec_fundamentals", "motor", "auto_plc_io", "civil_beam_column_statics", "hyd_valve_orifice_sizing"),
            openedRoutes
        )
    }

    @Test
    fun mechanicalHubScreen_listsAll9ToolsDirectlyWithoutP1Banner() {
        val openedRoutes = mutableListOf<String>()
        didSetContent = true
        composeRule.setContent {
            if (keepMounted) {
                KaplanMekanikTheme {
                    Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
                        ProvideKaplanLayoutInfo {
                            DisciplineHubScreen(
                                discipline = EngineeringDiscipline.MECHANICAL,
                                membershipState = MembershipUiState(),
                                onNavigateBack = {},
                                onOpenRoute = { openedRoutes.add(it) }
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Redundant P1 intro banner, P1 badge & repeated header must NOT exist for Mechanical
        composeRule.onNodeWithTag("discipline_hub_banner_discipline_mechanical").assertDoesNotExist()
        composeRule.onNodeWithText("P1 • Çok Disiplinli Mühendislik Altyapısı").assertDoesNotExist()
        composeRule.onNodeWithText("P1 • ÜCRETSİZ").assertDoesNotExist()
        composeRule.onNodeWithText("Aktif ve Kullanıma Hazır Modüller (9)").assertDoesNotExist()
        composeRule.onNodeWithText("9 Mühendislik Aracı").assertIsDisplayed()

        // All 9 Mechanical modules remain present and open their respective routes
        val expectedMechanicalKeys = listOf(
            "gear",
            "reducer",
            "bearing",
            "bearing_catalog",
            "seal_catalog",
            "mechanics",
            "pulley_belt",
            "tolerance",
            "gdt"
        )
        expectedMechanicalKeys.forEach { key ->
            composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("platform_active_module_$key"))
            composeRule.onNodeWithTag("platform_active_module_$key").assertIsDisplayed().performClick()
        }
        assertEquals(expectedMechanicalKeys, openedRoutes)
    }

    @Test
    fun homeMechanicalCategory_navigatesTo9ToolsWithoutInlineDuplicate_andReturnsBack() {
        var showingMechanicalHub by mutableStateOf(false)
        val navigatedFromHome = mutableListOf<String>()
        val openedTools = mutableListOf<String>()
        didSetContent = true

        composeRule.setContent {
            if (keepMounted) {
                CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                    KaplanMekanikTheme {
                        ProvideKaplanLayoutInfo {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (!showingMechanicalHub) {
                                    HomeScreen(
                                        repository = calcRepo,
                                        favoriteRepository = favoriteRepo,
                                        membershipState = MembershipUiState(),
                                        onNavigate = { route ->
                                            navigatedFromHome.add(route)
                                            if (route == "discipline:${EngineeringDiscipline.MECHANICAL.id}") {
                                                showingMechanicalHub = true
                                            }
                                        }
                                    )
                                } else {
                                    DisciplineHubScreen(
                                        discipline = EngineeringDiscipline.MECHANICAL,
                                        membershipState = MembershipUiState(),
                                        onNavigateBack = { showingMechanicalHub = false },
                                        onOpenRoute = { openedTools.add(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // 1. Home Mechanical category card shows compact summary + "9 Aktif Araç" + open arrow
        val listNode = composeRule.onNodeWithTag("dashboard_home_lazy_column")
        listNode.performScrollToNode(hasTestTag("category_card_mechanics"))
        composeRule.onNodeWithTag("category_card_mechanics").assertIsDisplayed()
        composeRule.onNodeWithText("1. Makine ve Mekanik Sistemler", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText(
            "Dişli, redüktör, rulman, mil/şaft, kama, keçe, kasnak-kayış, ISO 286 ve GD&T.",
            useUnmergedTree = true
        ).assertIsDisplayed()
        assertTrue(
            "Mechanical card must display 9 Aktif Araç count",
            composeRule.onAllNodesWithText("9 Aktif Araç", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "At least one category card open arrow must render",
            composeRule.onAllNodesWithContentDescription("Kategoriyi Aç", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )

        // Inline 7-tool list must NOT exist on HomeScreen
        listOf("gear", "reducer", "bearing", "bearing_catalog", "seal_catalog", "mechanics", "pulley_belt")
            .forEach { key ->
                composeRule.onNodeWithTag("category_tool_$key").assertDoesNotExist()
            }

        // 2. Tapping Mechanical category card navigates to detail screen instead of expanding inline
        composeRule.onNodeWithTag("category_card_mechanics").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf("discipline:${EngineeringDiscipline.MECHANICAL.id}"), navigatedFromHome)
        composeRule.onNodeWithTag("discipline_hub_screen_discipline_mechanical").assertIsDisplayed()
        composeRule.onNodeWithText("9 Mühendislik Aracı").assertIsDisplayed()

        // 3. All 9 active modules open from the detail screen
        val expectedMechanicalKeys = listOf(
            "gear",
            "reducer",
            "bearing",
            "bearing_catalog",
            "seal_catalog",
            "mechanics",
            "pulley_belt",
            "tolerance",
            "gdt"
        )
        expectedMechanicalKeys.forEach { key ->
            composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("platform_active_module_$key"))
            composeRule.onNodeWithTag("platform_active_module_$key").assertIsDisplayed().performClick()
        }
        assertEquals(expectedMechanicalKeys, openedTools)

        // 4. Back button in TopAppBar returns cleanly to HomeScreen and Hydraulic card navigates cleanly
        composeRule.onNodeWithTag("btn_navigate_back").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("category_card_mechanics").assertIsDisplayed()

        composeRule.onNodeWithTag("dashboard_home_lazy_column")
            .performScrollToNode(hasTestTag("discipline_card_discipline_hydraulic"))
        composeRule.onNodeWithTag("discipline_card_discipline_hydraulic").performClick()
        assertEquals(
            listOf(
                "discipline:${EngineeringDiscipline.MECHANICAL.id}",
                "discipline:${EngineeringDiscipline.HYDRAULIC_PNEUMATIC.id}"
            ),
            navigatedFromHome
        )
    }

    @Test
    fun all9Categories_openFromHome_displayExclusiveToolsAndStandards_andReturnToHome() {
        var currentDiscipline by mutableStateOf<EngineeringDiscipline?>(null)
        val openedToolRoutes = mutableListOf<String>()
        didSetContent = true

        composeRule.setContent {
            if (keepMounted) {
                CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                    KaplanMekanikTheme {
                        ProvideKaplanLayoutInfo {
                            Box(modifier = Modifier.fillMaxSize()) {
                                val disc = currentDiscipline
                                if (disc == null) {
                                    HomeScreen(
                                        repository = calcRepo,
                                        favoriteRepository = favoriteRepo,
                                        membershipState = MembershipUiState(),
                                        onNavigate = { route ->
                                            if (route.startsWith("discipline:")) {
                                                currentDiscipline = PlatformModuleRegistry.findDisciplineById(
                                                    route.removePrefix("discipline:")
                                                )
                                            }
                                        }
                                    )
                                } else {
                                    key(disc) {
                                        DisciplineHubScreen(
                                            discipline = disc,
                                            membershipState = MembershipUiState(),
                                            onNavigateBack = { currentDiscipline = null },
                                            onOpenRoute = { openedToolRoutes.add(it) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        PlatformModuleRegistry.disciplinesOrdered().forEach { discipline ->
            // Scroll and open category card from HomeScreen
            val homeList = composeRule.onNodeWithTag("dashboard_home_lazy_column")
            homeList.performScrollToNode(hasTestTag("discipline_card_${discipline.id}"))
            composeRule.onNodeWithTag("discipline_card_${discipline.id}").assertIsDisplayed().performClick()
            composeRule.waitForIdle()

            // Verify DisciplineHubScreen shows correct exclusive tools and planned tools
            composeRule.onNodeWithTag("discipline_hub_screen_${discipline.id}").assertIsDisplayed()
            val expectedActive = PlatformModuleRegistry.activeModulesForDiscipline(discipline)
            val expectedPlanned = PlatformModuleRegistry.plannedModulesForDiscipline(discipline)
            val hubScroll = composeRule.onNode(hasScrollAction())

            expectedActive.forEach { mod ->
                hubScroll.performScrollToNode(hasTestTag("platform_active_module_${mod.moduleKey}"))
                composeRule.onNodeWithTag("platform_active_module_${mod.moduleKey}").assertIsDisplayed()
                composeRule.onNodeWithTag("module_access_badge_${mod.moduleKey}", useUnmergedTree = true)
                    .assertIsDisplayed()
            }
            if (expectedActive.isNotEmpty()) {
                val firstActive = expectedActive.first()
                hubScroll.performScrollToNode(hasTestTag("platform_active_module_${firstActive.moduleKey}"))
                composeRule.onNodeWithTag("platform_active_module_${firstActive.moduleKey}").performClick()
                assertTrue(openedToolRoutes.last() == firstActive.route)
            }

            expectedPlanned.forEach { planned ->
                hubScroll.performScrollToNode(hasTestTag("platform_planned_module_${planned.moduleKey}"))
                composeRule.onNodeWithTag("platform_planned_module_${planned.moduleKey}").assertIsDisplayed()
            }

            // Ensure no active module from OTHER disciplines appears here
            val foreignModules = PlatformModuleRegistry.allActiveModules()
                .filter { it.discipline != discipline }
                .take(3)
            foreignModules.forEach { foreign ->
                composeRule.onNodeWithTag("platform_active_module_${foreign.moduleKey}").assertDoesNotExist()
            }

            // Return back to Home
            composeRule.onNodeWithTag("btn_navigate_back").assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("dashboard_home_lazy_column").assertIsDisplayed()
        }
    }

    @Test
    @Config(qualifiers = "w840dp-h1000dp-xxhdpi")
    fun bottomNavAndTabletRail_favoritesAndReportsLinks_workCleanly() {
        kotlinx.coroutines.runBlocking {
        // Seed one saved calculation and one favorite
        val savedId = calcRepo.save(
            CalculationEntity(
                title = "Dişli Kontrol Testi",
                category = "Dişli",
                inputSummary = "m=2 z1=20",
                resultSummary = "d1=40 mm",
                formulaUsed = "d1=m*z1",
                calculationSteps = "Adım 1",
                isFavorite = true
            )
        )
        favoriteRepo.toggleCalculationFavorite(
            CalculationEntity(
                id = savedId,
                title = "Dişli Kontrol Testi",
                category = "Dişli",
                inputSummary = "m=2 z1=20",
                resultSummary = "d1=40 mm",
                formulaUsed = "d1=m*z1",
                calculationSteps = "Adım 1",
                isFavorite = true
            )
        )

        var selectedTab by mutableStateOf(0)
        val openedRoutes = mutableListOf<String>()
        val openedFavs = mutableListOf<FavoriteEntity>()
        var screenWidth by mutableStateOf(393.dp)
        didSetContent = true

        composeRule.setContent {
            if (keepMounted) {
                CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                    KaplanMekanikTheme {
                        Box(modifier = Modifier.size(width = screenWidth, height = 852.dp)) {
                            ProvideKaplanLayoutInfo {
                                HomeScreen(
                                    repository = calcRepo,
                                    favoriteRepository = favoriteRepo,
                                    membershipState = MembershipUiState(),
                                    selectedTab = selectedTab,
                                    onTabSelected = { selectedTab = it },
                                    onNavigate = { openedRoutes.add(it) },
                                    onOpenFavorite = { openedFavs.add(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Phone bottom bar checks
        composeRule.onNodeWithTag("bottom_nav_tools").performClick()
        composeRule.waitForIdle()
        assertEquals(1, selectedTab)
        composeRule.onNodeWithText("Mühendislik Araçları").assertIsDisplayed()

        composeRule.onNodeWithTag("bottom_nav_favorites").performClick()
        composeRule.waitForIdle()
        assertEquals(2, selectedTab)
        composeRule.onNodeWithTag("favorites_list").assertIsDisplayed()
        composeRule.onNodeWithText("Dişli Kontrol Testi").performClick()
        assertEquals(1, openedFavs.size)

        composeRule.onNodeWithTag("bottom_nav_reports").performClick()
        composeRule.waitForIdle()
        assertEquals(3, selectedTab)
        composeRule.onNodeWithText("Yeniden Aç").performClick()
        assertEquals(listOf("gear"), openedRoutes)

        composeRule.onNodeWithTag("bottom_nav_settings").performClick()
        composeRule.waitForIdle()
        assertEquals(4, selectedTab)
        composeRule.onNodeWithText("Ayarlar ve Sistem").assertIsDisplayed()

        // Switch to 600dp tablet -> NavigationRail replaces BottomNavBar and preserves state
        selectedTab = 0
        screenWidth = 600.dp
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kaplan_navigation_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("kaplan_bottom_nav_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("rail_nav_tools").performClick()
        composeRule.waitForIdle()
        assertEquals(1, selectedTab)
        composeRule.onNodeWithTag("rail_nav_home").performClick()
        composeRule.waitForIdle()
        assertEquals(0, selectedTab)
        composeRule.onNodeWithTag("platform_9_disciplines_section").assertIsDisplayed()
        }
    }
}
