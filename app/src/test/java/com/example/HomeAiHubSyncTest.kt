package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.SealDatabase
import com.example.data.membership.AiCapacityConfig
import com.example.data.membership.FreeAccessRegistry
import com.example.data.membership.UserProfile
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.SealCatalogRepository
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.PlatformModuleRegistry
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.DisciplineHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MembershipUiState
import com.example.ui.theme.KaplanMekanikTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class HomeAiHubSyncTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var favoriteRepo: FavoriteRepository
    private var keepMounted by mutableStateOf(true)

    @Before
    fun setup() {
        keepMounted = true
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
        composeRule.waitForIdle()
        appDb.close()
        sealDb.close()
    }

    @Test
    fun homeScreen_displaysKaplanAiCategoryAndNavigatesTo3Tools() {
        val navigatedRoutes = mutableListOf<String>()
        var showAiHub by mutableStateOf(false)

        composeRule.setContent {
            if (keepMounted) {
                CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                    KaplanMekanikTheme {
                        ProvideKaplanLayoutInfo {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (!showAiHub) {
                                    HomeScreen(
                                        repository = calcRepo,
                                        favoriteRepository = favoriteRepo,
                                        membershipState = MembershipUiState(),
                                        onNavigate = { route ->
                                            navigatedRoutes.add(route)
                                            if (route == "discipline:${EngineeringDiscipline.KAPLAN_AI.id}") {
                                                showAiHub = true
                                            }
                                        }
                                    )
                                } else {
                                    DisciplineHubScreen(
                                        discipline = EngineeringDiscipline.KAPLAN_AI,
                                        membershipState = MembershipUiState(),
                                        onNavigateBack = { showAiHub = false },
                                        onOpenRoute = { navigatedRoutes.add(it) }
                                    )
                                }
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
        }

        // Verify 9. KAPLAN AI card sits on a clean row without overlapping 8. Ortak Mühendislik Araçları
        val sharedBounds = composeRule.onNodeWithTag("discipline_card_discipline_shared_tools").getBoundsInRoot()
        val aiBounds = composeRule.onNodeWithTag("discipline_card_discipline_kaplan_ai").getBoundsInRoot()
        assertTrue(
            "9. KAPLAN AI (${aiBounds.top}) must not overlap 8. Ortak Mühendislik Araçları (${sharedBounds.bottom})",
            aiBounds.top >= sharedBounds.bottom - 1.dp || abs(aiBounds.top.value - sharedBounds.top.value) <= 12f
        )

        composeRule.onNodeWithText("9. KAPLAN AI", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("ai_hub_status_badge", useUnmergedTree = true).assertTextEquals("ÜCRETSİZ")

        // Open 9. KAPLAN AI detail screen
        composeRule.onNodeWithTag("discipline_card_discipline_kaplan_ai").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("discipline_hub_screen_discipline_kaplan_ai").assertIsDisplayed()
        composeRule.onNodeWithText("KAPLAN AI Mühendislik Asistanı", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Fotoğraftan Mekanik Parça Tanıma", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Teknik PDF ve Çizim Analizi", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("module_access_badge_assistant", useUnmergedTree = true).assertTextEquals("ÜCRETSİZ")
        composeRule.onNodeWithTag("module_access_badge_part_recognition", useUnmergedTree = true).assertTextEquals("ÜCRETSİZ")
        composeRule.onNodeWithTag("module_access_badge_pdf_drawing_ai", useUnmergedTree = true).assertTextEquals("ÜCRETSİZ")

        composeRule.onNodeWithTag("platform_active_module_assistant").performClick()
        composeRule.onNodeWithTag("platform_active_module_part_recognition").performClick()
        composeRule.onNodeWithTag("platform_active_module_pdf_drawing_ai").performClick()

        assertEquals(
            listOf("discipline:discipline_kaplan_ai", "assistant", "part_recognition", "pdf_drawing_ai"),
            navigatedRoutes
        )
    }

    @Test
    fun homeAiHub_synchronizesWithSuspendedAccountState() {
        val suspendedProfile = UserProfile(
            id = "u_1",
            userId = "u_1",
            accountStatus = UserProfile.ACCOUNT_STATUS_SUSPENDED
        )
        var showAiHub by mutableStateOf(false)

        composeRule.setContent {
            if (keepMounted) {
                CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                    KaplanMekanikTheme {
                        ProvideKaplanLayoutInfo {
                            Box(modifier = Modifier.fillMaxSize()) {
                                val state = MembershipUiState(
                                    isSignedIn = true,
                                    profile = suspendedProfile
                                )
                                if (!showAiHub) {
                                    HomeScreen(
                                        repository = calcRepo,
                                        favoriteRepository = favoriteRepo,
                                        membershipState = state,
                                        onNavigate = { route ->
                                            if (route == "discipline:${EngineeringDiscipline.KAPLAN_AI.id}") {
                                                showAiHub = true
                                            }
                                        }
                                    )
                                } else {
                                    DisciplineHubScreen(
                                        discipline = EngineeringDiscipline.KAPLAN_AI,
                                        membershipState = state,
                                        onNavigateBack = { showAiHub = false },
                                        onOpenRoute = {}
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val listNode = composeRule.onNodeWithTag("dashboard_home_lazy_column")
        listNode.performScrollToNode(hasTestTag("discipline_card_discipline_kaplan_ai"))
        composeRule.onNodeWithTag("ai_hub_status_badge", useUnmergedTree = true).assertTextEquals("ASKIDA")

        composeRule.onNodeWithTag("discipline_card_discipline_kaplan_ai").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("module_access_badge_assistant", useUnmergedTree = true).assertTextEquals("ASKIDA")
        composeRule.onNodeWithTag("module_access_badge_part_recognition", useUnmergedTree = true).assertTextEquals("ASKIDA")
        composeRule.onNodeWithTag("module_access_badge_pdf_drawing_ai", useUnmergedTree = true).assertTextEquals("ASKIDA")

        // Offline mechanical tools must stay free even when cloud AI account is suspended
        assertEquals(
            "ÜCRETSİZ",
            FreeAccessRegistry.resolveAccessBadge("gear", isSuspended = true, aiServiceEnabled = true)
        )
    }

    @Test
    fun homeAiHub_synchronizesWithMaintenanceModeState() {
        var showAiHub by mutableStateOf(false)
        composeRule.setContent {
            if (keepMounted) {
                CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                    KaplanMekanikTheme {
                        ProvideKaplanLayoutInfo {
                            Box(modifier = Modifier.fillMaxSize()) {
                                val state = MembershipUiState(
                                    aiCapacityConfig = AiCapacityConfig(aiServiceEnabled = false)
                                )
                                if (!showAiHub) {
                                    HomeScreen(
                                        repository = calcRepo,
                                        favoriteRepository = favoriteRepo,
                                        membershipState = state,
                                        onNavigate = { route ->
                                            if (route == "discipline:${EngineeringDiscipline.KAPLAN_AI.id}") {
                                                showAiHub = true
                                            }
                                        }
                                    )
                                } else {
                                    DisciplineHubScreen(
                                        discipline = EngineeringDiscipline.KAPLAN_AI,
                                        membershipState = state,
                                        onNavigateBack = { showAiHub = false },
                                        onOpenRoute = {}
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val listNode = composeRule.onNodeWithTag("dashboard_home_lazy_column")
        listNode.performScrollToNode(hasTestTag("discipline_card_discipline_kaplan_ai"))
        composeRule.onNodeWithTag("ai_hub_status_badge", useUnmergedTree = true).assertTextEquals("BAKIMDA")

        composeRule.onNodeWithTag("discipline_card_discipline_kaplan_ai").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("module_access_badge_assistant", useUnmergedTree = true).assertTextEquals("BAKIMDA")
        composeRule.onNodeWithTag("module_access_badge_part_recognition", useUnmergedTree = true).assertTextEquals("BAKIMDA")
        composeRule.onNodeWithTag("module_access_badge_pdf_drawing_ai", useUnmergedTree = true).assertTextEquals("BAKIMDA")
    }

    @Test
    fun assistantScreen_opensDeepLinkedInitialModeTabs() {
        val bearingRepo = BearingCatalogRepository(appDb.bearingCatalogDao())
        val sealRepo = SealCatalogRepository(sealDb.sealCatalogDao(), autoSync = false)

        composeRule.setContent {
            if (keepMounted) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AssistantScreen(
                                onNavigateBack = {},
                                bearingCatalogRepository = bearingRepo,
                                sealCatalogRepository = sealRepo,
                                initialModeTab = 2
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("p5_mode_tab_doc").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_p5_pick_pdf").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_p5_pick_image").assertIsDisplayed()

        // Switch to Parça Tanıma tab and confirm upload controls render
        composeRule.onNodeWithTag("p4_mode_tab_vision").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_p4_camera").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_p4_gallery").assertIsDisplayed()
    }
}
