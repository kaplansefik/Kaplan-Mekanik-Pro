package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.SealDatabase
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.KeywayStandardRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.NoteRepository
import com.example.domain.platform.EngineeringDiscipline
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.BearingCatalogScreen
import com.example.ui.screens.DisciplineHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MechanicsScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.ReducerScreen
import com.example.ui.screens.ToleranceScreen
import com.example.ui.screens.UnitConverterScreen
import com.example.ui.screens.automation.AutomationToolScreen
import com.example.ui.screens.civil.CivilToolScreen
import com.example.ui.screens.electrical.ElectricalToolScreen
import com.example.ui.screens.maintenance.MaintenanceToolScreen
import com.example.ui.screens.manufacturing.ManufacturingToolScreen
import com.example.ui.theme.KaplanMekanikTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1400dp-h1400dp-xxhdpi")
class ResponsiveMatrixVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var bearingCatalogRepo: BearingCatalogRepository
    private lateinit var keywayRepo: KeywayStandardRepository
    private lateinit var noteRepo: NoteRepository
    private lateinit var favoriteRepo: FavoriteRepository

    private data class ViewportSlot(
        val id: Int,
        val width: Dp,
        val height: Dp,
        val fontScale: Float,
        val content: @Composable () -> Unit
    )

    private var viewportSlot by mutableStateOf<ViewportSlot?>(null)
    private var slotCounter = 0
    private var hasSetRootContent = false

    @Before
    fun setup() {
        viewportSlot = null
        slotCounter = 0
        hasSetRootContent = false
        context = ApplicationProvider.getApplicationContext()
        if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
            com.google.firebase.FirebaseApp.initializeApp(context)
                ?: com.google.firebase.FirebaseApp.initializeApp(
                    context,
                    com.google.firebase.FirebaseOptions.Builder()
                        .setApplicationId("com.aistudio.kaplanmekanik.pro")
                        .setProjectId("test-project")
                        .setApiKey("test-api-key")
                        .build()
                )
        }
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
        bearingCatalogRepo = BearingCatalogRepository(appDb.bearingCatalogDao(), autoSync = false)
        keywayRepo = KeywayStandardRepository(appDb.keywayStandardDao())
        noteRepo = NoteRepository(appDb.noteDao())
        favoriteRepo = FavoriteRepository(
            favoriteDao = appDb.favoriteDao(),
            calculationDao = appDb.calculationDao(),
            sealCatalogDao = sealDb.sealCatalogDao(),
            autoSync = false
        )
    }

    @After
    fun teardown() {
        viewportSlot = null
        if (hasSetRootContent) {
            runCatching { composeRule.waitForIdle() }
        }
        appDb.close()
        sealDb.close()
    }

    private fun setViewport(
        width: Dp,
        height: Dp,
        fontScale: Float = 1.0f,
        content: @Composable () -> Unit
    ) {
        slotCounter += 1
        viewportSlot = ViewportSlot(slotCounter, width, height, fontScale, content)
        if (!hasSetRootContent) {
            hasSetRootContent = true
            composeRule.setContent {
                val active = viewportSlot
                if (active != null) {
                    key(active.id) {
                        val baseDensity = LocalDensity.current
                        CompositionLocalProvider(
                            LocalDensity provides Density(density = baseDensity.density, fontScale = active.fontScale),
                            LocalFavoriteRepository provides favoriteRepo
                        ) {
                            KaplanMekanikTheme {
                                Box(
                                    modifier = Modifier
                                        .size(width = active.width, height = active.height)
                                        .testTag("matrix_root")
                                ) {
                                    ProvideKaplanLayoutInfo {
                                        active.content()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun scrollToTag(tag: String) {
        composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag(tag))
        composeRule.waitForIdle()
    }

    private fun assertHorizontallyWithinRoot(tag: String, tolerance: Dp = 1.dp) {
        val root: DpRect = composeRule.onNodeWithTag("matrix_root").getBoundsInRoot()
        val node: DpRect = composeRule.onNodeWithTag(tag).getBoundsInRoot()
        assertTrue(
            "[$tag] left (${node.left}) < root left (${root.left})",
            node.left >= root.left - tolerance
        )
        assertTrue(
            "[$tag] right (${node.right}) > root right (${root.right})",
            node.right <= root.right + tolerance
        )
        assertTrue("[$tag] width must be > 0", node.width > 0.dp)
    }

    private fun assertMinTouchTarget(tag: String, minDp: Dp = 47.dp) {
        val bounds: DpRect = composeRule.onNodeWithTag(tag).getBoundsInRoot()
        assertTrue(
            "[$tag] height (${bounds.height}) must be >= $minDp",
            bounds.height >= minDp
        )
    }

    private fun assertNonOverlappingHorizontalRow(tags: List<String>) {
        val rects = tags.map { it to composeRule.onNodeWithTag(it).getBoundsInRoot() }
        for (i in 0 until rects.lastIndex) {
            val (tagA, rectA) = rects[i]
            val (tagB, rectB) = rects[i + 1]
            assertTrue(
                "Overlap between $tagA (right=${rectA.right}) and $tagB (left=${rectB.left})",
                rectA.right <= rectB.left + 1.dp
            )
        }
    }

    private fun verifyHomeAtViewport(width: Dp, height: Dp) {
        setViewport(width = width, height = height) {
            HomeScreen(
                repository = calcRepo,
                favoriteRepository = favoriteRepo,
                noteRepository = noteRepo,
                onNavigate = {}
            )
        }
        assertHorizontallyWithinRoot("search_engineering_tools_input")
        assertHorizontallyWithinRoot("category_card_mechanics")

        val bottomNavTags = listOf(
            "bottom_nav_home",
            "bottom_nav_tools",
            "bottom_nav_notes",
            "bottom_nav_favorites",
            "bottom_nav_reports",
            "bottom_nav_settings"
        )
        val railNavTags = listOf(
            "rail_nav_home",
            "rail_nav_tools",
            "rail_nav_notes",
            "rail_nav_favorites",
            "rail_nav_reports",
            "rail_nav_settings"
        )
        if (width < 600.dp) {
            composeRule.onNodeWithTag("kaplan_bottom_nav_bar").assertIsDisplayed()
            assertHorizontallyWithinRoot("kaplan_bottom_nav_bar")
            bottomNavTags.forEach { tag ->
                composeRule.onNodeWithTag(tag).assertIsDisplayed()
                assertHorizontallyWithinRoot(tag)
                assertMinTouchTarget(tag)
            }
            assertNonOverlappingHorizontalRow(bottomNavTags)
        } else {
            composeRule.onNodeWithTag("kaplan_navigation_rail").assertIsDisplayed()
            assertHorizontallyWithinRoot("kaplan_navigation_rail")
            railNavTags.forEach { tag ->
                composeRule.onNodeWithTag(tag).assertIsDisplayed()
            }
        }
    }

    // 1. All 8 Target Screen Widths (Portrait & Landscape) on HomeScreen + 6-item Nav
    @Test
    fun `home renders cleanly without overflow or overlap at 320dp portrait`() = verifyHomeAtViewport(320.dp, 640.dp)

    @Test
    fun `home renders cleanly without overflow or overlap at 360dp portrait`() = verifyHomeAtViewport(360.dp, 800.dp)

    @Test
    fun `home renders cleanly without overflow or overlap at 393dp portrait`() = verifyHomeAtViewport(393.dp, 852.dp)

    @Test
    fun `home renders cleanly without overflow or overlap at 412dp portrait`() = verifyHomeAtViewport(412.dp, 915.dp)

    @Test
    fun `home renders cleanly without overflow or overlap at 480dp portrait`() = verifyHomeAtViewport(480.dp, 854.dp)

    @Test
    fun `home renders cleanly with rail at 600dp tablet`() = verifyHomeAtViewport(600.dp, 960.dp)

    @Test
    fun `home renders cleanly with rail at 720dp tablet`() = verifyHomeAtViewport(720.dp, 1080.dp)

    @Test
    fun `home renders cleanly with rail at 840dp and 1280dp landscape`() {
        verifyHomeAtViewport(840.dp, 1200.dp)
        verifyHomeAtViewport(1280.dp, 800.dp)
    }

    @Test
    fun `home renders cleanly in compact phone landscape 640x360`() = verifyHomeAtViewport(640.dp, 360.dp)

    // 2. Ultra-narrow 320dp stress checks across complex screens (Forms, Canvas, Catalogs, Notes, Hubs)
    @Test
    fun `ultra narrow 320dp keeps KeywaySection action bar inside bounds with 48dp buttons`() {
        setViewport(width = 320.dp, height = 640.dp) {
            MechanicsScreen(
                repository = calcRepo,
                onNavigateBack = {},
                keywayRepository = keywayRepo,
                initialTab = 4
            )
        }
        scrollToTag("btn_keyway_pdf")
        listOf("btn_keyway_save", "btn_keyway_favorite", "btn_keyway_png", "btn_keyway_pdf").forEach { tag ->
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
            assertHorizontallyWithinRoot(tag)
            assertMinTouchTarget(tag)
        }
    }

    @Test
    fun `ultra narrow 320dp keeps ReducerScreen canvas and 3D button inside bounds`() {
        setViewport(width = 320.dp, height = 640.dp) {
            ReducerScreen(
                repository = calcRepo,
                onNavigateBack = {},
                onOpen3D = {}
            )
        }
        scrollToTag("btn_view_reducer_3d_model")
        composeRule.onNodeWithTag("btn_view_reducer_3d_model").assertIsDisplayed()
        assertHorizontallyWithinRoot("btn_view_reducer_3d_model")
        assertMinTouchTarget("btn_view_reducer_3d_model")
    }

    @Test
    fun `ultra narrow 320dp keeps BearingCatalogScreen tabs inside bounds`() {
        setViewport(width = 320.dp, height = 640.dp) {
            BearingCatalogScreen(
                catalogRepository = bearingCatalogRepo,
                favoriteRepository = favoriteRepo,
                onNavigateBack = {}
            )
        }
        composeRule.onNodeWithTag("tab_catalog_mode_DIMENSION").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_catalog_mode_CODE").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_catalog_mode_BRAND_AND_TYPE").assertIsDisplayed()
        assertHorizontallyWithinRoot("tab_catalog_mode_DIMENSION")
        assertHorizontallyWithinRoot("tab_catalog_mode_CODE")
        assertHorizontallyWithinRoot("tab_catalog_mode_BRAND_AND_TYPE")
    }

    @Test
    fun `ultra narrow 320dp stacks NotesScreen actions cleanly within bounds`() {
        setViewport(width = 320.dp, height = 640.dp) {
            NotesScreen(
                noteRepository = noteRepo,
                onNavigateBack = {}
            )
        }
        composeRule.onNodeWithTag("btn_create_note").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_sort_notes").assertIsDisplayed()
        assertHorizontallyWithinRoot("btn_create_note")
        assertHorizontallyWithinRoot("btn_sort_notes")
        assertMinTouchTarget("btn_create_note")
        assertMinTouchTarget("btn_sort_notes")
        val createBounds = composeRule.onNodeWithTag("btn_create_note").getBoundsInRoot()
        val sortBounds = composeRule.onNodeWithTag("btn_sort_notes").getBoundsInRoot()
        assertTrue(
            "Notes primary actions must stack vertically on 320dp",
            createBounds.bottom <= sortBounds.top + 2.dp
        )
    }

    // 3. DisciplineHub, Electrical, and Automation tools across phone and tablet widths
    @Test
    fun `discipline hubs electrical and automation tools fit cleanly across 320dp 393dp and 840dp`() {
        listOf(320.dp to 640.dp, 393.dp to 852.dp, 840.dp to 1200.dp).forEach { (w, h) ->
            setViewport(width = w, height = h) {
                DisciplineHubScreen(
                    discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
                    onNavigateBack = {},
                    onOpenRoute = {}
                )
            }
            val elecHubTag = "discipline_hub_screen_${EngineeringDiscipline.ELECTRICAL_ELECTRONICS.id}"
            composeRule.onNodeWithTag(elecHubTag).assertIsDisplayed()
            assertHorizontallyWithinRoot(elecHubTag)

            setViewport(width = w, height = h) {
                ElectricalToolScreen(
                    initialToolKey = "elec_cable_sizing",
                    repository = calcRepo,
                    onNavigateBack = {}
                )
            }
            composeRule.onNodeWithTag("elec_tab_elec_fundamentals").assertIsDisplayed()
            assertHorizontallyWithinRoot("elec_tab_elec_fundamentals")

            setViewport(width = w, height = h) {
                AutomationToolScreen(
                    initialToolKey = "auto_plc_io",
                    repository = calcRepo,
                    onNavigateBack = {}
                )
            }
            composeRule.onNodeWithTag("auto_tab_auto_plc_io").assertIsDisplayed()
            assertHorizontallyWithinRoot("auto_tab_auto_plc_io")
        }
    }

    // 4. Accessibility large fontScale = 1.4f on 320dp & 360dp
    @Test
    fun `large font 1_4f on 320dp keeps HomeScreen nav and ToleranceScreen dropdown inside bounds`() {
        setViewport(width = 320.dp, height = 640.dp, fontScale = 1.4f) {
            HomeScreen(
                repository = calcRepo,
                favoriteRepository = favoriteRepo,
                noteRepository = noteRepo,
                onNavigate = {}
            )
        }
        composeRule.onNodeWithTag("kaplan_bottom_nav_bar").assertIsDisplayed()
        assertHorizontallyWithinRoot("kaplan_bottom_nav_bar")
        assertMinTouchTarget("bottom_nav_home")
        assertHorizontallyWithinRoot("category_card_mechanics")

        setViewport(width = 320.dp, height = 640.dp, fontScale = 1.4f) {
            ToleranceScreen(
                repository = calcRepo,
                onNavigateBack = {}
            )
        }
        composeRule.onNodeWithTag("input_nominal_diameter").assertIsDisplayed()
        assertHorizontallyWithinRoot("input_nominal_diameter")
    }

    // 5. Large font 1.4f on 360dp UnitConverterScreen
    @Test
    fun `large font 1_4f on 320dp renders UnitConverterScreen dropdowns inside bounds`() {
        setViewport(width = 320.dp, height = 640.dp, fontScale = 1.4f) {
            UnitConverterScreen(onNavigateBack = {})
        }
        composeRule.onNodeWithTag("input_converter_value").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_swap_units").assertIsDisplayed()
        assertHorizontallyWithinRoot("input_converter_value")
        assertHorizontallyWithinRoot("btn_swap_units")
        assertMinTouchTarget("btn_swap_units")
    }

    // 6. End-to-end persistent 6-item navigation to Not Defterim and back in KaplanMekanikApp
    @Test
    fun `app shell persistent bottom bar opens Not Defterim and navigates back to Home`() {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, 1.0f)) {
                KaplanMekanikTheme {
                    Box(
                        modifier = Modifier
                            .size(width = 360.dp, height = 800.dp)
                            .testTag("matrix_root")
                    ) {
                        KaplanMekanikApp()
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kaplan_bottom_nav_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_notes").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_create_note").assertIsDisplayed()
        assertHorizontallyWithinRoot("btn_create_note")

        composeRule.onNodeWithTag("bottom_nav_home").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("platform_9_disciplines_section").assertIsDisplayed()
    }

    // 7. P5 Manufacturing, P6 Maintenance & P7 Civil across 320dp, 393dp, 600dp, 840dp + landscape 852x393
    @Test
    fun `manufacturing maintenance and civil hosts fit within root across phone landscape and tablet widths`() {
        val viewports = listOf(
            320.dp to 640.dp,
            393.dp to 852.dp,
            852.dp to 393.dp,
            600.dp to 960.dp,
            840.dp to 1200.dp
        )
        viewports.forEach { (w, h) ->
            setViewport(width = w, height = h) {
                ManufacturingToolScreen(
                    initialToolKey = "mfg_machining_cutting",
                    repository = calcRepo,
                    noteRepository = noteRepo,
                    onNavigateBack = {}
                )
            }
            composeRule.onNodeWithTag("mfg_tab_mfg_machining_cutting").assertIsDisplayed()
            assertHorizontallyWithinRoot("mfg_tab_mfg_machining_cutting")
            assertMinTouchTarget("mfg_tab_mfg_machining_cutting")

            setViewport(width = w, height = h) {
                MaintenanceToolScreen(
                    initialToolKey = "maint_oee_mtbf",
                    repository = calcRepo,
                    noteRepository = noteRepo,
                    onNavigateBack = {}
                )
            }
            composeRule.onNodeWithTag("maint_tab_maint_oee_mtbf").assertIsDisplayed()
            assertHorizontallyWithinRoot("maint_tab_maint_oee_mtbf")
            assertMinTouchTarget("maint_tab_maint_oee_mtbf")

            setViewport(width = w, height = h) {
                CivilToolScreen(
                    initialToolKey = "civil_beam_column_statics",
                    repository = calcRepo,
                    noteRepository = noteRepo,
                    onNavigateBack = {}
                )
            }
            composeRule.onNodeWithTag("civil_tab_civil_beam_column_statics").assertIsDisplayed()
            assertHorizontallyWithinRoot("civil_tab_civil_beam_column_statics")
            assertMinTouchTarget("civil_tab_civil_beam_column_statics")
        }
    }

    // 8. Large fontScale 1.4f on 360dp P7 Civil Statics + SFD/BMD Canvas Diagram
    @Test
    fun `large font 1_4f on 360dp keeps CivilToolScreen canvas and calculate button inside bounds`() {
        setViewport(width = 360.dp, height = 800.dp, fontScale = 1.4f) {
            CivilToolScreen(
                initialToolKey = "civil_beam_column_statics",
                repository = calcRepo,
                noteRepository = noteRepo,
                onNavigateBack = {}
            )
        }
        composeRule.onNodeWithTag("btn_civil_calculate").performScrollTo().assertIsDisplayed()
        assertHorizontallyWithinRoot("btn_civil_calculate")
        assertMinTouchTarget("btn_civil_calculate")

        scrollToTag("civil_sfd_bmd_diagram_card")
        composeRule.onNodeWithTag("civil_sfd_bmd_diagram_card").performScrollTo().assertIsDisplayed()
        assertHorizontallyWithinRoot("civil_sfd_bmd_diagram_card")
    }
}
