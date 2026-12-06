package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.FavoriteEntity
import com.example.data.db.SealDatabase
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.NoteRepository
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.KaplanMekanikTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class AllToolsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var favRepo: FavoriteRepository
    private lateinit var noteRepo: NoteRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setProjectId("demo-no-project")
                    .setApplicationId("1:1234567890:android:alltoolstest")
                    .setApiKey("AIzaSyDemoAllToolsTestKeyOnly")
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
        favRepo = FavoriteRepository(
            favoriteDao = appDb.favoriteDao(),
            calculationDao = appDb.calculationDao(),
            sealCatalogDao = sealDb.sealCatalogDao(),
            autoSync = false
        )
        noteRepo = NoteRepository(appDb.noteDao())
    }

    @After
    fun teardown() {
        appDb.close()
        sealDb.close()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun allToolsTab_rendersReferenceLayout_filtersAll61Tools_andNavigatesCleanly() {
        runBlocking {
            favRepo.addFavoriteIfAbsent(
                FavoriteEntity(
                    uniqueKey = "TOOL|GEAR",
                    itemType = "Dişli Hesaplama",
                    moduleKey = "gear",
                    title = "Dişli Hesaplama",
                    subtitle = "Düz ve helisel dişli hesabı"
                )
            )
        }

        val openedRoutes = mutableListOf<String>()
        var selectedTab by mutableIntStateOf(0)
        var hostView: View? = null

        composeRule.setContent {
            hostView = LocalView.current
            CompositionLocalProvider(LocalFavoriteRepository provides favRepo) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        Box(modifier = Modifier.fillMaxSize()) {
                            HomeScreen(
                                repository = calcRepo,
                                favoriteRepository = favRepo,
                                noteRepository = noteRepo,
                                selectedTab = selectedTab,
                                onTabSelected = { selectedTab = it },
                                onNavigate = { openedRoutes += it }
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // 1. Home dashboard stays intact before switching to All Tools
        composeRule.onNodeWithTag("platform_9_disciplines_section").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_tools_section").assertIsDisplayed()

        // 2. Navigate to Tüm Araçlar via Bottom Nav
        composeRule.onNodeWithTag("bottom_nav_tools").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(1, selectedTab)

        // Capture visual verification screenshot
        saveScreenshot(hostView, "all_tools_redesigned_preview.png")

        // 3. Verify Header, Brand, Title, Search, Filter & 10 Category Boxes
        composeRule.onNodeWithTag("all_tools_top_header").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_all_tools_back").assertIsDisplayed()
        composeRule.onNodeWithTag("all_tools_brand_emblem").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_all_tools_notifications").assertIsDisplayed()
        composeRule.onNodeWithTag("all_tools_page_title").assertIsDisplayed()
        composeRule.onNodeWithText("Mühendislik Araçları", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("(61 Araç)", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("all_tools_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_all_tools_advanced_filter").assertIsDisplayed()

        composeRule.onNodeWithTag("all_tools_category_dropdown_selector").performClick()
        composeRule.waitForIdle()
        val expectedCategories = listOf(
            "all", "mechanical", "electrical", "fluid", "automation",
            "manufacturing", "maintenance", "civil", "shared", "favorites"
        )
        expectedCategories.forEach { catId ->
            composeRule.onNodeWithTag("dropdown_cat_$catId").assertIsDisplayed()
        }
        // Dismiss dropdown
        composeRule.onNodeWithTag("all_tools_category_dropdown_selector").performClick()
        composeRule.waitForIdle()

        // 4. Verify all 8 Popular Tools render & navigate cleanly
        val listNode = composeRule.onNodeWithTag("all_tools_lazy_column")
        val popularRoutes = listOf(
            "gear", "reducer", "bearing", "bearing_catalog",
            "seal_catalog", "mechanics", "keyway", "gear_catalog"
        )
        popularRoutes.forEach { route ->
            listNode.performScrollToNode(hasTestTag("all_tools_card_$route"))
            composeRule.onNodeWithTag("all_tools_card_$route").assertIsDisplayed().performClick()
        }
        assertEquals(popularRoutes, openedRoutes)

        // 5. Verify non-mechanical tools from the 61-tool pool remain reachable when scrolling
        listNode.performScrollToNode(hasTestTag("all_tools_card_elec_fundamentals"))
        composeRule.onNodeWithTag("all_tools_card_elec_fundamentals").assertIsDisplayed()
        listNode.performScrollToNode(hasTestTag("all_tools_card_civil_beam_column_statics"))
        composeRule.onNodeWithTag("all_tools_card_civil_beam_column_statics").assertIsDisplayed()
        listNode.performScrollToNode(hasTestTag("all_tools_card_assistant"))
        composeRule.onNodeWithTag("all_tools_card_assistant").assertIsDisplayed()

        // 6. Scroll back to category dropdown & test category filtering (Electrical + Favorites)
        listNode.performScrollToNode(hasTestTag("all_tools_category_grid"))
        composeRule.onNodeWithTag("all_tools_category_dropdown_selector").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dropdown_cat_electrical").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("all_tools_card_elec_fundamentals").assertIsDisplayed()
        composeRule.onNodeWithTag("all_tools_card_pump").assertDoesNotExist()

        composeRule.onNodeWithTag("all_tools_category_dropdown_selector").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dropdown_cat_favorites").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("all_tools_card_gear").assertIsDisplayed()
        composeRule.onNodeWithTag("all_tools_card_elec_fundamentals").assertDoesNotExist()

        // 7. Reset to Tümü and verify search + clear
        composeRule.onNodeWithTag("all_tools_category_dropdown_selector").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dropdown_cat_all").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("all_tools_search_input").performTextInput("kama")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("all_tools_card_keyway").assertIsDisplayed()
        composeRule.onNodeWithTag("all_tools_card_mechanics").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_clear_all_tools_search").performClick()
        composeRule.waitForIdle()

        // 8. Verify Sort dropdown (A -> Z) and Advanced Filter KAPLAN AI
        composeRule.onNodeWithTag("btn_all_tools_sort").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sort_option_alpha_asc").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_all_tools_advanced_filter").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("filter_dialog_kaplan_ai").performClick()
        composeRule.onNodeWithTag("btn_filter_dialog_apply").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("all_tools_card_assistant").assertIsDisplayed()
        composeRule.onNodeWithTag("all_tools_card_pump").assertDoesNotExist()

        // 9. Verify Back button returns to Home Tab 0 cleanly
        composeRule.onNodeWithTag("btn_all_tools_back").performClick()
        composeRule.waitForIdle()
        assertEquals(0, selectedTab)
        composeRule.onNodeWithTag("platform_9_disciplines_section").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w1280dp-h1280dp-xxhdpi")
    fun allToolsTab_adaptsAcross320dpAnd840dpWithoutHorizontalOverflow() {
        val viewports = listOf(320.dp to 640.dp, 840.dp to 1000.dp)
        val viewportIdx = mutableIntStateOf(0)
        composeRule.setContent {
            val (w, h) = viewports[viewportIdx.intValue]
            CompositionLocalProvider(LocalFavoriteRepository provides favRepo) {
                KaplanMekanikTheme {
                    Box(
                        modifier = Modifier
                            .size(width = w, height = h)
                            .testTag("all_tools_viewport_root")
                    ) {
                        ProvideKaplanLayoutInfo {
                            HomeScreen(
                                repository = calcRepo,
                                favoriteRepository = favRepo,
                                noteRepository = noteRepo,
                                selectedTab = 1,
                                onNavigate = {}
                            )
                        }
                    }
                }
            }
        }

        viewports.indices.forEach { idx ->
            viewportIdx.intValue = idx
            composeRule.waitForIdle()
            val listNode = composeRule.onNodeWithTag("all_tools_lazy_column")
            listNode.performScrollToNode(hasTestTag("all_tools_top_header"))
            composeRule.waitForIdle()
            val rootBounds = composeRule.onNodeWithTag("all_tools_viewport_root").getBoundsInRoot()
            listOf("all_tools_search_input", "btn_all_tools_advanced_filter", "all_tools_category_dropdown_selector").forEach { tag ->
                val bounds = composeRule.onNodeWithTag(tag).getBoundsInRoot()
                assertTrue("$tag overflows left at viewport $idx", bounds.left >= rootBounds.left - 1.dp)
                assertTrue("$tag overflows right at viewport $idx", bounds.right <= rootBounds.right + 1.dp)
            }
            listNode.performScrollToNode(hasTestTag("all_tools_card_gear"))
            composeRule.waitForIdle()
            val cardBounds = composeRule.onNodeWithTag("all_tools_card_gear").getBoundsInRoot()
            assertTrue("all_tools_card_gear overflows left at viewport $idx", cardBounds.left >= rootBounds.left - 1.dp)
            assertTrue("all_tools_card_gear overflows right at viewport $idx", cardBounds.right <= rootBounds.right + 1.dp)
        }
    }

    private fun saveScreenshot(view: View?, filename: String) {
        val candidates = listOf(
            File(".aistudio/artifacts/brain/8ecd6353-084d-4155-8fbb-69e97919c718"),
            File("../.aistudio/artifacts/brain/8ecd6353-084d-4155-8fbb-69e97919c718"),
            File("/app/applet/.aistudio/artifacts/brain/8ecd6353-084d-4155-8fbb-69e97919c718")
        )
        val artifactDir = candidates.firstOrNull { it.exists() } ?: return
        val outFile = File(artifactDir, filename)
        composeRule.runOnIdle {
            val target = view ?: return@runOnIdle
            val w = target.width.coerceAtLeast(1)
            val h = target.height.coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            target.draw(canvas)
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
        }
    }
}
