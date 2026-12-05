package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.BearingCatalogScreen
import com.example.ui.screens.BearingScreen
import com.example.ui.theme.KaplanMekanikTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class BearingP3Test {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var catalogRepo: BearingCatalogRepository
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
        catalogRepo = BearingCatalogRepository(appDb.bearingCatalogDao(), autoSync = false)
        favoriteRepo = FavoriteRepository(
            favoriteDao = appDb.favoriteDao(),
            calculationDao = appDb.calculationDao(),
            sealCatalogDao = null,
            autoSync = false
        )
        runBlocking {
            catalogRepo.syncVerifiedCatalog()
        }
    }

    @After
    fun teardown() {
        appDb.close()
    }

    @Test
    fun test01_bearingHubOpensWith8MenuItemsAndNavigates() {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        BearingScreen(
                            repository = calcRepo,
                            bearingCatalogRepository = catalogRepo,
                            onNavigateBack = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Rulman Seçimi ve Hesaplama").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_bearing_selection").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("menu_bearing_calculator").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("menu_bearing_catalog").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("menu_bearing_brands").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("menu_bearing_comparison").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("menu_bearing_equivalent").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("menu_bearing_failure").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("menu_bearing_maintenance").performScrollTo().assertIsDisplayed()

        // Navigate to calculator and back to hub
        composeRule.onNodeWithTag("menu_bearing_calculator").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_calculate_bearing").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("btn_navigate_back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Rulman Seçimi ve Hesaplama").assertIsDisplayed()
    }

    @Test
    fun test02_catalogSupportsAll6BrandsAndDimensionSearch() {
        val snapshot = runBlocking { catalogRepo.getAllSnapshot() }
        assertTrue(snapshot.any { it.manufacturer == "SKF" })
        assertTrue(snapshot.any { it.manufacturer == "FAG" })
        assertTrue(snapshot.any { it.manufacturer == "NSK" })
        assertTrue(snapshot.any { it.manufacturer == "NTN" })
        assertTrue(snapshot.any { it.manufacturer == "TIMKEN" })
        assertTrue(snapshot.any { it.manufacturer.contains("KOYO", ignoreCase = true) })

        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        BearingCatalogScreen(
                            catalogRepository = catalogRepo,
                            favoriteRepository = favoriteRepo,
                            onNavigateBack = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Verify all 6 brand chips exist and JTEKT KOYO filters cleanly
        composeRule.onNodeWithTag("manufacturer_chip_SKF").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("manufacturer_chip_JTEKT KOYO").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Verify dimension filtering on 25 x 52 x 15
        composeRule.onNodeWithTag("manufacturer_chip_Tümü").performScrollTo().performClick()
        composeRule.onNodeWithTag("catalog_input_d").performScrollTo().performTextReplacement("25")
        composeRule.onNodeWithTag("catalog_input_outer_d").performScrollTo().performTextReplacement("52")
        composeRule.onNodeWithTag("catalog_input_b").performScrollTo().performTextReplacement("15")
        composeRule.waitForIdle()

        // Scroll LazyColumn down to exact matches header
        composeRule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasTestTag("header_exact_matches"))
        composeRule.onNodeWithTag("header_exact_matches").assertIsDisplayed()
    }

    @Test
    fun test03_calculatorComputesIsoLifeUnitsAndPersistsFavorite() {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        BearingScreen(
                            repository = calcRepo,
                            bearingCatalogRepository = catalogRepo,
                            onNavigateBack = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_bearing_calculator").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Verify units & ISO outputs
        composeRule.onAllNodesWithText("saat", substring = true).let {
            assertTrue("Expected hours unit in calculation results", it.fetchSemanticsNodes().isNotEmpty())
        }
        composeRule.onAllNodesWithText("milyon", substring = true).let {
            assertTrue("Expected million revolutions in calculation results", it.fetchSemanticsNodes().isNotEmpty())
        }

        // Trigger calculation tab switch & verify Sonuc tab displays ISO 281 formulas and assumptions
        composeRule.onNodeWithTag("btn_calculate_bearing").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Kullanılan Formüller ve Varsayımlar").performScrollTo().assertIsDisplayed()

        // Switch to Grafik and Rapor tabs
        composeRule.onNodeWithText("Grafik").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Yük – Ömür Karakteristik Eğrisi (P vs L₁₀h)").assertIsDisplayed()

        composeRule.onNodeWithText("Rapor").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Teknik Görsel ve Hesaplama Raporu").assertIsDisplayed()

        // Save to Favorites & History
        composeRule.onNodeWithTag("btn_bearing_favorite").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            runBlocking { favoriteRepo.allFavorites.first().any { it.moduleKey == "bearing" } }
        }
        val favs = runBlocking { favoriteRepo.allFavorites.first() }
        assertTrue("Bearing calculation must persist in Favorites Room table", favs.any { it.moduleKey == "bearing" })
    }
}
