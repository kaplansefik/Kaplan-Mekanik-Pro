package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.repository.CalculationRepository
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.DashboardTopHeader
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.KaplanMekanikTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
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
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class HomeHeaderVisualAndInteractionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var calcRepo: CalculationRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setProjectId("demo-no-project")
                    .setApplicationId("1:1234567890:android:headerpreviewtest")
                    .setApiKey("AIzaSyDemoHeaderPreviewKeyOnly")
                    .build()
            )
        }
        appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        calcRepo = CalculationRepository(appDb.calculationDao())
    }

    @After
    fun teardown() {
        appDb.close()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun headerButtonsSymbolsAndSearch_areInteractiveAndRenderPreviewScreenshot() {
        var drawerOpened = 0
        var notificationOpened = 0
        val clickedRoutes = mutableListOf<String>()
        var currentSearch = ""
        var hostView: View? = null

        composeRule.setContent {
            hostView = LocalView.current
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .background(Color(0xFF070B12))
                    ) {
                        DashboardTopHeader(
                            onNotificationClick = { notificationOpened++ },
                            onSettingsClick = {},
                            modifier = Modifier.testTag("preview_header_root"),
                            onOpenDrawer = { drawerOpened++ },
                            searchQuery = currentSearch,
                            onSearchQueryChange = { currentSearch = it },
                            onEngineeringSymbolNavigate = { clickedRoutes += it }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val headerBottomPx = with(context.resources.displayMetrics) {
            (composeRule.onNodeWithTag("preview_header_root").getBoundsInRoot().bottom.value * density).toInt()
        }
        saveScreenshot(hostView, "home_header_preview.png", cropHeightPx = headerBottomPx)

        composeRule.onNodeWithTag("header_metallic_background").assertIsDisplayed()
        val logoBounds = composeRule.onNodeWithTag("official_brand_emblem").getBoundsInRoot()
        assertTrue(
            "Logo must keep 1:1 square aspect ratio",
            abs((logoBounds.right.value - logoBounds.left.value) - (logoBounds.bottom.value - logoBounds.top.value)) <= 1f
        )

        composeRule.onNodeWithTag("btn_open_drawer").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("btn_top_notifications").assertIsDisplayed().performClick()
        assertEquals(1, drawerOpened)
        assertEquals(1, notificationOpened)

        val expectedSymbolRoutes = listOf(
            "header_symbol_mechanics" to "discipline:mechanics",
            "header_symbol_drafting" to "diagrams",
            "header_symbol_bearing" to "bearing_catalog",
            "header_symbol_ai" to "assistant",
            "header_symbol_engineer" to "discipline:maintenance",
            "header_symbol_ruler" to "unit_converter"
        )
        expectedSymbolRoutes.forEach { (tag, _) ->
            composeRule.onNodeWithTag(tag).assertIsDisplayed().performClick()
        }
        assertEquals(expectedSymbolRoutes.map { it.second }, clickedRoutes)

        composeRule.onNodeWithTag("search_engineering_tools_input")
            .assertIsDisplayed()
            .performTextInput("rulman")
        composeRule.waitForIdle()
        assertEquals("rulman", currentSearch)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun fullHomeScreen_fitsAllSectionsWithoutOverlapAndSavesPreviewScreenshot() {
        var hostView: View? = null
        composeRule.setContent {
            hostView = LocalView.current
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    Box(modifier = Modifier.fillMaxSize()) {
                        HomeScreen(
                            repository = calcRepo,
                            onNavigate = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("header_metallic_background").assertIsDisplayed()
        composeRule.onNodeWithTag("engineering_symbols_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("search_engineering_tools_input").assertIsDisplayed()
        composeRule.onNodeWithTag("platform_9_disciplines_section").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_tools_section").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_membership_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("kaplan_bottom_nav_bar").assertIsDisplayed()

        val searchBottom = composeRule.onNodeWithTag("search_engineering_tools_input").getBoundsInRoot().bottom.value
        val gridTop = composeRule.onNodeWithTag("platform_9_disciplines_section").getBoundsInRoot().top.value
        assertTrue(
            "Header search bar (bottom=$searchBottom) must not overlap 9-category grid (top=$gridTop)",
            searchBottom <= gridTop + 4f
        )

        saveScreenshot(hostView, "home_screen_header_v2.png")
    }

    private fun saveScreenshot(view: View?, filename: String, cropHeightPx: Int? = null) {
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
            val fullBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(fullBitmap)
            target.draw(canvas)
            val finalHeight = cropHeightPx?.coerceIn(1, h) ?: h
            val bitmap = if (finalHeight < h) {
                Bitmap.createBitmap(fullBitmap, 0, 0, w, finalHeight)
            } else {
                fullBitmap
            }
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
        }
    }
}
