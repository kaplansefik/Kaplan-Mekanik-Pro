package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.SealDatabase
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.domain.electrical.ElectricalCalculatorsPowerProtection
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.electrical.ElectricalToolScreen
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
class ElectricalUiAndIntegrationP2Test {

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
    fun allTenElectricalTools_composeUiValidationHistoryAndPdfExport_workCorrectly() {
        // 1. Unified PDF generation check
        val sampleResult = ElectricalCalculatorsPowerProtection.calculateCircuitResistance(
            resistorValuesOhm = listOf(100.0, 220.0, 330.0),
            supplyVoltageVolts = 24.0
        )
        val pdfFile = sampleResult.toUnifiedReport("P2 PDF Kontrol").exportPdf(context, share = false)
        assertNotNull(pdfFile)
        assertTrue(pdfFile!!.exists() && pdfFile.length() > 100L)
        pdfFile.delete()

        // 2. Compose UI step-through across all 10 electrical tabs on Tablet width (840dp)
        didSetContent = true
        composeRule.setContent {
            if (keepMounted) {
                CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                    KaplanMekanikTheme {
                        Box(modifier = Modifier.size(width = 840.dp, height = 1000.dp)) {
                            ProvideKaplanLayoutInfo {
                                ElectricalToolScreen(
                                    initialToolKey = "elec_fundamentals",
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
        composeRule.onNodeWithTag("electrical_tool_host_screen").assertIsDisplayed()

        // Breaker selection defaults must honestly say KESİNLEŞMEDİ – EKSİK VERİ
        composeRule.onNodeWithTag("elec_tab_elec_breaker_selection").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText(
            "KESİNLEŞMEDİ – EKSİK VERİ (Yalnızca nominal akıma göre ön seçim yapıldı)",
            substring = true,
            useUnmergedTree = true
        )[0].assertIsDisplayed()

        // Invalid input on Cable Sizing renders validation error card cleanly
        composeRule.onNodeWithTag("elec_tab_elec_cable_sizing").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_cable_current").performTextReplacement("-10")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("electrical_validation_error_card").assertIsDisplayed()

        // Step through all remaining tools to guarantee zero Compose crashes
        listOf(
            "elec_voltage_drop",
            "elec_motor",
            "elec_three_phase",
            "elec_transformer",
            "elec_power_factor",
            "elec_power_energy",
            "elec_resistor_circuit"
        ).forEach { key ->
            composeRule.onNodeWithTag("elec_tab_$key").performClick()
            composeRule.waitForIdle()
        }

        // Persist calculation into Room History via ResultCard action
        composeRule.onNodeWithTag("btn_save_result").performClick()
        composeRule.waitForIdle()
        val savedList = runBlocking { calcRepo.allCalculations.first() }
        assertTrue("Calculation must persist into Room history", savedList.any { it.title == "Direnç ve Devre Hesaplama" })
    }
}
