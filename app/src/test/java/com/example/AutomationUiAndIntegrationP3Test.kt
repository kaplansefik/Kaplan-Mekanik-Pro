package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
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
import com.example.domain.automation.AutomationCalculatorsCore
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.automation.AutomationToolScreen
import com.example.ui.theme.KaplanMekanikTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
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
class AutomationUiAndIntegrationP3Test {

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
    fun allTenAutomationTools_explicitCalculateValidationHistoryAndPdfExport_workCorrectly() {
        // 1. Unified PDF generation check
        val sampleResult = AutomationCalculatorsCore.calculatePidControl(
            setpoint = 100.0,
            measuredValue = 80.0,
            kp = 2.0,
            ki = 0.5,
            kd = 0.1,
            timeStepSec = 0.1
        )
        val pdfFile = sampleResult.toUnifiedReport("P3 PDF Kontrol").exportPdf(context, share = false)
        assertNotNull(pdfFile)
        assertTrue(pdfFile!!.exists() && pdfFile.length() > 100L)
        pdfFile.delete()

        // 2. Compose UI step-through across all 10 automation tabs on Tablet width (840dp)
        didSetContent = true
        composeRule.setContent {
            if (keepMounted) {
                CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                    KaplanMekanikTheme {
                        Box(modifier = Modifier.size(width = 840.dp, height = 1000.dp)) {
                            ProvideKaplanLayoutInfo {
                                AutomationToolScreen(
                                    initialToolKey = "auto_plc_io",
                                    repository = calcRepo,
                                    onNavigateBack = {}
                                )
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("automation_tool_host_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("plc_vendor_notice_banner").assertIsDisplayed()

        // Switch to 4-20 mA, edit value, press explicit Hesapla button, verify update to 10.000 bar (20 mA)
        composeRule.onNodeWithTag("auto_tab_auto_4_20_ma").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_4_20_value").performTextReplacement("20")
        composeRule.onNodeWithTag("btn_auto_calculate").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("10.000 bar", substring = true, useUnmergedTree = true)[0].assertIsDisplayed()

        // Invalid input on 4-20 mA + clicking Hesapla renders validation error card cleanly
        composeRule.onNodeWithTag("input_4_20_value").performTextReplacement("30")
        composeRule.onNodeWithTag("btn_auto_calculate").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("automation_validation_error_card").assertIsDisplayed()

        // PID tab MUST explicitly warn that it is NOT a real-time controller
        composeRule.onNodeWithTag("auto_tab_auto_pid_control").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pid_simulation_disclaimer_banner").assertIsDisplayed()

        // Industrial Comm tab MUST explicitly warn that no live hardware connection was established
        composeRule.onNodeWithTag("auto_tab_auto_industrial_comm").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("comm_offline_disclaimer_banner").assertIsDisplayed()

        // Step through remaining tools to guarantee zero Compose crashes
        listOf(
            "auto_0_10_v",
            "auto_sensor_scaling",
            "auto_motor_drive",
            "auto_encoder_rpm",
            "auto_relay_contactor",
            "auto_timing"
        ).forEach { key ->
            composeRule.onNodeWithTag("auto_tab_$key").performScrollTo().performClick()
            composeRule.waitForIdle()
        }

        // Persist final tool (Otomasyon Zamanlama Hesaplama) into Room History
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex))
            .performScrollToNode(hasTestTag("btn_save_result"))
        composeRule.onNodeWithTag("btn_save_result").performScrollTo().performClick()
        composeRule.waitForIdle()
        val savedList = runBlocking { calcRepo.allCalculations.first() }
        assertTrue("Calculation must persist into Room history", savedList.any { it.title == "Otomasyon Zamanlama Hesaplama" })
    }
}
