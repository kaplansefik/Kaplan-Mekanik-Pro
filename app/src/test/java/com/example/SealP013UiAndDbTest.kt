package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.SealDatabase
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.SealCatalogRepository
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.SealCatalogScreen
import com.example.ui.theme.KaplanMekanikTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w840dp-h1200dp-xxhdpi")
class SealP013UiAndDbTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var calcRepo: CalculationRepository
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

    private fun setSealContent(initialSelectedCode: String? = null, initialSelectedManufacturer: String? = null) {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    Box(modifier = Modifier.size(width = 840.dp, height = 1200.dp)) {
                        ProvideKaplanLayoutInfo {
                            SealCatalogScreen(
                                sealRepository = sealRepo,
                                favoriteRepository = favoriteRepo,
                                onNavigateBack = {},
                                initialSelectedSealCode = initialSelectedCode,
                                initialSelectedManufacturer = initialSelectedManufacturer
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun scrollLazyListToText(text: String) {
        composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasText(text))
        composeRule.waitForIdle()
    }

    @Test
    fun `seal catalog screen opens searches dimensions converts cm rejects negative input and opens detail`() {
        runBlocking { sealRepo.syncVerifiedCatalog() }
        setSealContent()

        composeRule.onNodeWithTag("tab_seal_DIMENSION").assertIsDisplayed()
        composeRule.onNodeWithTag("header_seal_exact_matches").assertIsDisplayed()

        // Switch unit to CM and enter 3.5 x 5.2 x 0.7 -> converts to 35x52x7 mm exact match
        composeRule.onNodeWithTag("seal_unit_CM").performScrollTo().performClick()
        composeRule.onNodeWithTag("seal_input_d").performTextReplacement("3.5")
        composeRule.onNodeWithTag("seal_input_outer_d").performTextReplacement("5.2")
        composeRule.onNodeWithTag("seal_input_b").performTextReplacement("0.7")
        composeRule.onNodeWithTag("seal_unit_conversion_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_seal_dimension_search").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("header_seal_exact_matches").assertIsDisplayed()

        // Invalid negative diameter displays warning banner instead of crashing or guessing
        composeRule.onNodeWithTag("seal_input_d").performScrollTo().performTextReplacement("-5")
        composeRule.onNodeWithTag("btn_seal_dimension_search").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("banner_seal_missing_input").assertIsDisplayed()

        // Switch to Brand & Type tab -> shows catalog scope banner & verified type chips
        composeRule.onNodeWithTag("tab_seal_BRAND_AND_TYPE").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("banner_seal_catalog_scope").assertIsDisplayed()
        composeRule.onNodeWithTag("seal_type_DOUBLE_LIP_DUST").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Open Code tab, search HMSA10, scroll to result card, and open detail dialog
        composeRule.onNodeWithTag("seal_type_ALL").performScrollTo().performClick()
        composeRule.onNodeWithTag("tab_seal_CODE").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_seal_code_input").performScrollTo().performTextReplacement("35x52x7 HMSA10 RG")
        composeRule.waitForIdle()
        scrollLazyListToText("Detay & Kesit")
        composeRule.onAllNodesWithText("Detay & Kesit").onFirst().performClick()
        composeRule.waitForIdle()
        composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onLast()
            .performScrollToNode(hasText("TEKNİK KATALOG VERİLERİ"))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Keçe Türü").assertExists()
        composeRule.onNodeWithText("Teknik Doküman").assertExists()
        composeRule.onNodeWithText("Veri Kaynağı").assertExists()
    }
}
