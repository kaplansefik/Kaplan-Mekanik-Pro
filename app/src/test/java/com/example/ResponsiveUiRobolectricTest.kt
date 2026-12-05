package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.SealCatalogRepository
import com.example.ui.components.KaplanLayoutInfo
import com.example.ui.components.KaplanWindowWidthClass
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.BearingCatalogScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MotorScreen
import com.example.ui.screens.PulleyBeltScreen
import com.example.ui.screens.PumpScreen
import com.example.ui.screens.SealCatalogScreen
import com.example.ui.screens.ToleranceScreen
import com.example.ui.screens.UnitConverterScreen
import com.example.ui.theme.KaplanMekanikTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h1280dp-xxhdpi")
class ResponsiveUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var bearingCatalogRepo: BearingCatalogRepository
    private lateinit var sealRepo: SealCatalogRepository
    private lateinit var favoriteRepo: FavoriteRepository

    @Before
    fun setup() {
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
        bearingCatalogRepo = BearingCatalogRepository(appDb.bearingCatalogDao(), autoSync = false)
        sealRepo = SealCatalogRepository(sealDb.sealCatalogDao(), autoSync = false)
        favoriteRepo = FavoriteRepository(
            favoriteDao = appDb.favoriteDao(),
            calculationDao = appDb.calculationDao(),
            sealCatalogDao = sealDb.sealCatalogDao(),
            autoSync = false
        )
    }

    @After
    fun teardown() {
        appDb.close()
        sealDb.close()
    }

    private fun setResponsiveContent(
        width: Dp,
        height: Dp,
        fontScale: Float = 1.0f,
        content: @Composable () -> Unit
    ) {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
                LocalFavoriteRepository provides favoriteRepo
            ) {
                KaplanMekanikTheme {
                    Box(
                        modifier = Modifier
                            .size(width = width, height = height)
                            .testTag("responsive_test_root")
                    ) {
                        ProvideKaplanLayoutInfo {
                            content()
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun scrollVerticalListToTag(tag: String) {
        composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag(tag))
        composeRule.waitForIdle()
    }

    private fun assertHorizontallyWithinRoot(tag: String, tolerance: Dp = 1.dp) {
        val rootBounds: DpRect = composeRule.onNodeWithTag("responsive_test_root").getBoundsInRoot()
        val nodeBounds: DpRect = composeRule.onNodeWithTag(tag).getBoundsInRoot()
        assertTrue(
            "Node '$tag' left (${nodeBounds.left}) must be >= root left (${rootBounds.left})",
            nodeBounds.left >= rootBounds.left - tolerance
        )
        assertTrue(
            "Node '$tag' right (${nodeBounds.right}) overflows root right (${rootBounds.right})",
            nodeBounds.right <= rootBounds.right + tolerance
        )
        assertTrue("Node '$tag' width must be positive", nodeBounds.width > 0.dp)
    }

    private fun assertFullyWithinRoot(tag: String, tolerance: Dp = 1.dp) {
        assertHorizontallyWithinRoot(tag, tolerance)
        val rootBounds: DpRect = composeRule.onNodeWithTag("responsive_test_root").getBoundsInRoot()
        val nodeBounds: DpRect = composeRule.onNodeWithTag(tag).getBoundsInRoot()
        assertTrue(
            "Node '$tag' top (${nodeBounds.top}) must be >= root top (${rootBounds.top})",
            nodeBounds.top >= rootBounds.top - tolerance
        )
        assertTrue(
            "Node '$tag' bottom (${nodeBounds.bottom}) overflows root bottom (${rootBounds.bottom})",
            nodeBounds.bottom <= rootBounds.bottom + tolerance
        )
        assertTrue("Node '$tag' height must be positive", nodeBounds.height > 0.dp)
    }

    // 1. Breakpoint, grid column & font-scale rules across all target device sizes
    @Test
    fun `layout info computes correct breakpoints and grid columns for all device sizes`() {
        val smallPhone = KaplanLayoutInfo(360.dp, 800.dp, KaplanWindowWidthClass.Compact, 1.0f)
        assertTrue(smallPhone.isCompact)
        assertTrue(smallPhone.isNarrowPhone)
        assertFalse(smallPhone.useNavigationRail)
        assertFalse(smallPhone.isTwoPane)
        assertEquals(1, smallPhone.cardGridColumns)
        assertEquals(2, smallPhone.categoryGridColumns)

        val stdPhone = KaplanLayoutInfo(393.dp, 852.dp, KaplanWindowWidthClass.Compact, 1.0f)
        assertFalse(stdPhone.isNarrowPhone)
        assertFalse(stdPhone.useNavigationRail)
        assertEquals(2, stdPhone.categoryGridColumns)

        val smallTablet = KaplanLayoutInfo(600.dp, 960.dp, KaplanWindowWidthClass.Medium, 1.0f)
        assertTrue(smallTablet.isMedium)
        assertTrue(smallTablet.useNavigationRail)
        assertFalse(smallTablet.isTwoPane)
        assertEquals(2, smallTablet.cardGridColumns)

        val largeTablet = KaplanLayoutInfo(840.dp, 1200.dp, KaplanWindowWidthClass.Expanded, 1.0f)
        assertTrue(largeTablet.isExpanded)
        assertTrue(largeTablet.useNavigationRail)
        assertTrue(largeTablet.isTwoPane)
        assertEquals(2, largeTablet.cardGridColumns)

        val wideLandscapeTablet = KaplanLayoutInfo(1200.dp, 840.dp, KaplanWindowWidthClass.Expanded, 1.0f)
        assertTrue(wideLandscapeTablet.isLandscape)
        assertEquals(3, wideLandscapeTablet.cardGridColumns)
        assertEquals(4, wideLandscapeTablet.categoryGridColumns)

        val landscapePhone = KaplanLayoutInfo(800.dp, 360.dp, KaplanWindowWidthClass.Medium, 1.0f)
        assertTrue(landscapePhone.isLandscape)
        assertTrue(landscapePhone.useNavigationRail)
        assertTrue(landscapePhone.isTwoPane)
        assertTrue(landscapePhone.viewportHeight <= 260.dp)

        val largeFontNarrowPhone = KaplanLayoutInfo(360.dp, 800.dp, KaplanWindowWidthClass.Compact, 1.4f)
        assertTrue(largeFontNarrowPhone.isLargeFont)
        assertEquals(1, largeFontNarrowPhone.categoryGridColumns)
    }

    // 2. 360dp small phone portrait: BottomNavigationBar + no clipping on HomeScreen
    @Test
    fun `small phone 360dp shows bottom navigation bar and keeps home elements inside bounds`() {
        setResponsiveContent(width = 360.dp, height = 800.dp) {
            HomeScreen(
                repository = calcRepo,
                favoriteRepository = favoriteRepo,
                onNavigate = {}
            )
        }

        composeRule.onNodeWithTag("kaplan_bottom_nav_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("kaplan_navigation_rail").assertDoesNotExist()
        composeRule.onNodeWithTag("bottom_nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_favorites").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_settings").assertIsDisplayed()

        assertFullyWithinRoot("kaplan_bottom_nav_bar")
        assertHorizontallyWithinRoot("category_card_mechanics")
        assertHorizontallyWithinRoot("search_engineering_tools_input")
    }

    // 3. 393dp standard phone: PulleyBeltScreen + ResultCard controls fit cleanly
    @Test
    fun `standard phone 393dp renders PulleyBeltScreen and ResultCard without horizontal overflow`() {
        setResponsiveContent(width = 393.dp, height = 852.dp) {
            PulleyBeltScreen(
                repository = calcRepo,
                onNavigateBack = {}
            )
        }

        composeRule.onNodeWithTag("tab_pulley_speed_diameter").assertIsDisplayed()
        composeRule.onNodeWithTag("pulley_input_d1").assertIsDisplayed()
        composeRule.onNodeWithTag("pulley_input_d2").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_solve_d2").performScrollTo().assertIsDisplayed()

        assertHorizontallyWithinRoot("pulley_input_d1")
        assertHorizontallyWithinRoot("pulley_input_d2")
        assertHorizontallyWithinRoot("btn_solve_d2")

        composeRule.onNodeWithTag("result_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_export_pdf").performScrollTo().assertIsDisplayed()
        assertHorizontallyWithinRoot("result_card")
        assertHorizontallyWithinRoot("btn_export_pdf")
        assertHorizontallyWithinRoot("btn_favorite_result")
    }

    // 4a. 600dp tablet: NavigationRail displayed, BottomNavigationBar hidden
    @Test
    fun `tablet 600dp switches HomeScreen to NavigationRail without bottom bar`() {
        setResponsiveContent(width = 600.dp, height = 960.dp) {
            HomeScreen(
                repository = calcRepo,
                favoriteRepository = favoriteRepo,
                onNavigate = {}
            )
        }
        composeRule.onNodeWithTag("kaplan_navigation_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("kaplan_bottom_nav_bar").assertDoesNotExist()
        assertFullyWithinRoot("kaplan_navigation_rail")
        assertHorizontallyWithinRoot("category_card_mechanics")
    }

    // 4b. 840dp tablet: Two-pane side-by-side PumpScreen calculator layout
    @Test
    fun `tablet 840dp shows PumpScreen two-pane calculator side by side within bounds`() {
        setResponsiveContent(width = 840.dp, height = 1200.dp) {
            PumpScreen(
                repository = calcRepo,
                onNavigateBack = {}
            )
        }

        composeRule.onNodeWithTag("input_pump_flow").assertIsDisplayed()
        composeRule.onNodeWithTag("result_card").assertIsDisplayed()
        assertFullyWithinRoot("input_pump_flow")
        assertHorizontallyWithinRoot("result_card")

        val leftInputBounds = composeRule.onNodeWithTag("input_pump_flow").getBoundsInRoot()
        val rightResultBounds = composeRule.onNodeWithTag("result_card").getBoundsInRoot()
        assertTrue(
            "Tablet two-pane layout must place input (${leftInputBounds.right}) to the left of result card (${rightResultBounds.left})",
            leftInputBounds.right <= rightResultBounds.left + 2.dp
        )
    }

    // 5a. Landscape phone 800x360: HomeScreen NavigationRail
    @Test
    fun `landscape 800x360 renders HomeScreen with NavigationRail cleanly`() {
        setResponsiveContent(width = 800.dp, height = 360.dp) {
            HomeScreen(
                repository = calcRepo,
                favoriteRepository = favoriteRepo,
                onNavigate = {}
            )
        }
        composeRule.onNodeWithTag("kaplan_navigation_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("kaplan_bottom_nav_bar").assertDoesNotExist()
        assertFullyWithinRoot("kaplan_navigation_rail")
    }

    // 5b. Landscape phone 800x360: ToleranceScreen two-pane without clipping
    @Test
    fun `landscape 800x360 renders ToleranceScreen two-pane cleanly without clipping`() {
        setResponsiveContent(width = 800.dp, height = 360.dp) {
            ToleranceScreen(
                repository = calcRepo,
                onNavigateBack = {}
            )
        }
        composeRule.onNodeWithTag("input_nominal_diameter").assertIsDisplayed()
        composeRule.onNodeWithTag("result_card").assertIsDisplayed()
        assertHorizontallyWithinRoot("input_nominal_diameter")
        assertHorizontallyWithinRoot("result_card")
    }

    // 6a. Accessibility Large Font (1.4f) on 360dp narrow phone: MotorScreen stacks paired fields
    @Test
    fun `narrow phone 360dp with fontScale 1_4f stacks paired fields on MotorScreen without overflow`() {
        setResponsiveContent(width = 360.dp, height = 800.dp, fontScale = 1.4f) {
            MotorScreen(
                repository = calcRepo,
                onNavigateBack = {}
            )
        }

        composeRule.onNodeWithTag("input_motor_power").assertIsDisplayed()
        scrollVerticalListToTag("input_motor_cosphi")
        composeRule.onNodeWithTag("input_motor_volt").assertIsDisplayed()
        composeRule.onNodeWithTag("input_motor_cosphi").assertIsDisplayed()

        assertHorizontallyWithinRoot("input_motor_volt")
        assertHorizontallyWithinRoot("input_motor_cosphi")

        val voltBounds = composeRule.onNodeWithTag("input_motor_volt").getBoundsInRoot()
        val cosPhiBounds = composeRule.onNodeWithTag("input_motor_cosphi").getBoundsInRoot()
        assertTrue(
            "With fontScale=1.4f, ResponsiveTwoColumnPair must stack vertically (volt.bottom=${voltBounds.bottom} <= cosphi.top=${cosPhiBounds.top})",
            voltBounds.bottom <= cosPhiBounds.top + 4.dp
        )

        scrollVerticalListToTag("result_card")
        composeRule.onNodeWithTag("result_card").assertIsDisplayed()
        assertHorizontallyWithinRoot("result_card")
    }

    // 6b. Accessibility Large Font (1.4f) on 360dp narrow phone: UnitConverterScreen stays within bounds
    @Test
    fun `narrow phone 360dp with fontScale 1_4f renders UnitConverterScreen without overflow`() {
        setResponsiveContent(width = 360.dp, height = 800.dp, fontScale = 1.4f) {
            UnitConverterScreen(onNavigateBack = {})
        }
        composeRule.onNodeWithTag("input_converter_value").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_swap_units").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_copy_converter_result").assertIsDisplayed()
        assertHorizontallyWithinRoot("input_converter_value")
        assertHorizontallyWithinRoot("btn_swap_units")
        assertHorizontallyWithinRoot("btn_copy_converter_result")
    }

    // 7. IME / Keyboard reduced viewport (360x420): Assistant input and send button stay accessible
    @Test
    fun `ime reduced viewport 360x420 keeps AssistantScreen input bar and 48dp send button inside bounds`() {
        setResponsiveContent(width = 360.dp, height = 420.dp) {
            AssistantScreen(onNavigateBack = {})
        }

        composeRule.onNodeWithTag("input_assistant_message").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_send_assistant").assertIsDisplayed()
        assertFullyWithinRoot("input_assistant_message")
        assertFullyWithinRoot("btn_send_assistant")

        val sendBounds = composeRule.onNodeWithTag("btn_send_assistant").getBoundsInRoot()
        assertTrue(
            "Send button touch height (${sendBounds.height}) must be at least 48dp",
            sendBounds.height >= 47.dp
        )
    }

    // 8a. BearingCatalogScreen responsive layout on 360dp compact phone
    @Test
    fun `bearing catalog 360dp renders tabs and controls within bounds`() {
        setResponsiveContent(width = 360.dp, height = 800.dp) {
            BearingCatalogScreen(
                catalogRepository = bearingCatalogRepo,
                favoriteRepository = favoriteRepo,
                onNavigateBack = {}
            )
        }
        composeRule.onNodeWithTag("tab_catalog_mode_DIMENSION").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_catalog_mode_BRAND_AND_TYPE").assertIsDisplayed()
        assertHorizontallyWithinRoot("tab_catalog_mode_DIMENSION")
        assertHorizontallyWithinRoot("tab_catalog_mode_BRAND_AND_TYPE")
    }

    // 8b. SealCatalogScreen responsive layout on 840dp tablet
    @Test
    fun `seal catalog 840dp renders dimension search cleanly within bounds`() {
        setResponsiveContent(width = 840.dp, height = 1200.dp) {
            SealCatalogScreen(
                sealRepository = sealRepo,
                favoriteRepository = favoriteRepo,
                onNavigateBack = {}
            )
        }
        composeRule.onNodeWithTag("tab_seal_DIMENSION").assertIsDisplayed()
        scrollVerticalListToTag("btn_seal_dimension_search")
        composeRule.onNodeWithTag("btn_seal_dimension_search").assertIsDisplayed()
        assertHorizontallyWithinRoot("btn_seal_dimension_search")
    }

    // 8c. PumpScreen ResultCard favorite toggle persists in Room database on 1200x840 tablet
    @Test
    fun `pump screen ResultCard favorite persists to Room database on tablet layout`() = runBlocking {
        setResponsiveContent(width = 1200.dp, height = 840.dp) {
            PumpScreen(
                repository = calcRepo,
                onNavigateBack = {}
            )
        }
        composeRule.onNodeWithTag("btn_favorite_result").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        val savedFavs = kotlinx.coroutines.withTimeout(5_000) {
            favoriteRepo.allFavorites.first { it.isNotEmpty() }
        }
        assertEquals(1, savedFavs.size)
        assertTrue(savedFavs.first().title.contains("Pompa"))
    }
}
