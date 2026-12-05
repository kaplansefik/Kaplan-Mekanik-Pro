package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.CalculationEntity
import com.example.data.db.FavoriteEntity
import com.example.data.db.SealDatabase
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.KaplanBottomNavigationBar
import com.example.ui.screens.MechanicalCategoryDetailScreen
import com.example.ui.theme.KaplanMekanikTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.flow.first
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
class MechanicalCategoryDetailP17Test {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var favoriteRepo: FavoriteRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setProjectId("demo-no-project")
                    .setApplicationId("1:1234567890:android:mechp17test")
                    .setApiKey("AIzaSyDemoMechP17KeyOnly")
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

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun mechanicalCategoryP17_rendersReferenceScreen_filtersRealData_andRoutesAllTools() = runBlocking {
        // Seed real Room favorite + calculation history before rendering
        favoriteRepo.addFavoriteIfAbsent(
            FavoriteEntity(
                uniqueKey = "TOOL|PULLEY_BELT",
                itemType = "Kasnak ve Kayış Hesaplama",
                moduleKey = "pulley_belt",
                title = "Kasnak ve Kayış Hesaplama",
                subtitle = "V-kayış, triger, Poly-V ve düz kayış çevre hızı, boy ve eksen hesabı"
            )
        )
        calcRepo.save(
            CalculationEntity(
                title = "Dişli Hesabı",
                category = "Dişli",
                inputSummary = "m=2, z1=20",
                resultSummary = "d1=40 mm",
                timestamp = 1_000L
            )
        )
        calcRepo.save(
            CalculationEntity(
                title = "Rulman Ömür Hesabı",
                category = "Rulman",
                inputSummary = "C=25 kN, P=4 kN",
                resultSummary = "L10h=18500 h",
                timestamp = 2_000L
            )
        )

        val openedRoutes = mutableListOf<String>()
        var backClicks = 0
        var hostView: View? = null

        composeRule.setContent {
            hostView = LocalView.current
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF070B12))
                        ) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                MechanicalCategoryDetailScreen(
                                    favoriteRepository = favoriteRepo,
                                    calculationRepository = calcRepo,
                                    onNavigateBack = { backClicks++ },
                                    onOpenRoute = { openedRoutes += it }
                                )
                            }
                            KaplanBottomNavigationBar(
                                selectedTab = -1,
                                onTabSelected = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Capture full-screen P17 screenshot
        saveScreenshot(hostView, "mechanical_category_p17.png")

        // Verify top header, hero banner, search bar, 4 filters, 4 quick actions, bottom nav
        composeRule.onNodeWithTag("mech_cat_top_header").assertIsDisplayed()
        composeRule.onNodeWithTag("mech_header_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_category_back").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_category_favorite").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_category_more").assertIsDisplayed()
        composeRule.onNodeWithTag("mech_cat_hero_banner").assertIsDisplayed()
        composeRule.onNodeWithText("9 Mühendislik Aracı").assertIsDisplayed()
        composeRule.onNodeWithTag("category_tool_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("mech_filter_all").assertIsDisplayed()
        composeRule.onNodeWithTag("mech_filter_popular").assertIsDisplayed()
        composeRule.onNodeWithTag("mech_filter_favorites").assertIsDisplayed()
        composeRule.onNodeWithTag("mech_filter_recent").assertIsDisplayed()
        composeRule.onNodeWithTag("mech_bottom_quick_access").assertIsDisplayed()
        composeRule.onNodeWithTag("kaplan_bottom_nav_bar").assertIsDisplayed()

        // Verify all 9 real mechanical tools open their real routes
        val expectedKeys = listOf(
            "mechanics",
            "gear",
            "reducer",
            "bearing",
            "bearing_catalog",
            "seal_catalog",
            "pulley_belt",
            "tolerance",
            "gdt"
        )
        expectedKeys.forEach { key ->
            composeRule.onNodeWithTag("mechanical_tools_lazy_column").performScrollToNode(hasTestTag("platform_active_module_$key"))
            composeRule.onNodeWithTag("platform_active_module_$key").assertIsDisplayed().performClick()
        }
        assertEquals(expectedKeys, openedRoutes)

        // Verify bottom 4 quick access tiles route to real modules
        openedRoutes.clear()
        composeRule.onNodeWithTag("mech_quick_calc").performClick()
        composeRule.onNodeWithTag("mech_quick_standards").performClick()
        composeRule.onNodeWithTag("mech_quick_tables").performClick()
        composeRule.onNodeWithTag("mech_quick_design_guide").performClick()
        assertEquals(listOf("mechanics", "standards", "materials", "diagrams"), openedRoutes)

        // Verify Favorites filter uses real Room favorites
        composeRule.onNodeWithTag("mech_filter_favorites").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("platform_active_module_pulley_belt").assertIsDisplayed()
        composeRule.onNodeWithTag("platform_active_module_seal_catalog").assertDoesNotExist()

        // Verify Recent filter uses real Room CalculationRepository history
        composeRule.onNodeWithTag("mech_filter_recent").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("platform_active_module_bearing").assertIsDisplayed()
        composeRule.onNodeWithTag("platform_active_module_gear").assertIsDisplayed()
        composeRule.onNodeWithTag("platform_active_module_seal_catalog").assertDoesNotExist()

        // Verify Popular filter and Search filtering
        composeRule.onNodeWithTag("mech_filter_popular").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("platform_active_module_gear").assertIsDisplayed()

        composeRule.onNodeWithTag("mech_filter_all").performClick()
        composeRule.onNodeWithTag("category_tool_search_input").performTextInput("keçe")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("platform_active_module_seal_catalog").assertIsDisplayed()
        composeRule.onNodeWithTag("platform_active_module_gear").assertDoesNotExist()

        // Clear search & test bookmarking gear into Room favorites
        composeRule.onNodeWithTag("btn_clear_category_search").performClick()
        composeRule.onNodeWithTag("tool_fav_gear").performClick()
        composeRule.waitForIdle()
        val favKeys = favoriteRepo.favoriteUniqueKeys.first()
        assertTrue("TOOL|GEAR should be persisted in Room favorites", "TOOL|GEAR" in favKeys)

        // Verify back button works
        composeRule.onNodeWithTag("btn_category_back").performClick()
        assertEquals(1, backClicks)
    }

    private fun saveScreenshot(view: View?, filename: String) {
        val candidates = listOf(
            File(".aistudio/artifacts/brain/ea2bb480-8117-4cf7-a336-ff45da9a251b"),
            File("../.aistudio/artifacts/brain/ea2bb480-8117-4cf7-a336-ff45da9a251b"),
            File("/app/applet/.aistudio/artifacts/brain/ea2bb480-8117-4cf7-a336-ff45da9a251b")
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
