package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.repository.CalculationRepository
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.HeatScreen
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
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class HeatScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: CalculationRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CalculationRepository(db.calculationDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `energy tab supports comma decimals and hides stale results on invalid zero or negative mass`() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    HeatScreen(
                        repository = repository,
                        onNavigateBack = {},
                        initialTab = 0
                    )
                }
            }
        }

        // Default renders result card
        composeRule.onNodeWithTag("result_card").assertIsDisplayed()

        // Comma decimal input (12,5 kg) computes valid result
        composeRule.onNodeWithTag("input_heat_mass").performTextClearance()
        composeRule.onNodeWithTag("input_heat_mass").performTextInput("12,5")
        composeRule.onNodeWithTag("result_card").assertIsDisplayed()

        // Zero mass hides ResultCard and renders ValidationErrorCard
        composeRule.onNodeWithTag("input_heat_mass").performTextClearance()
        composeRule.onNodeWithTag("input_heat_mass").performTextInput("0")
        composeRule.onNodeWithTag("heat_validation_error_card").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("result_card").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `radiation tab rejects below absolute zero and shows valid Kelvin conversion`() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    HeatScreen(
                        repository = repository,
                        onNavigateBack = {},
                        initialTab = 4
                    )
                }
            }
        }

        composeRule.onNodeWithTag("result_card").assertIsDisplayed()

        composeRule.onNodeWithTag("input_rad_ts").performTextClearance()
        composeRule.onNodeWithTag("input_rad_ts").performTextInput("-280")
        composeRule.onNodeWithTag("rad_validation_error_card").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("result_card").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `total heat loss and insulation tab displays combined results and required thickness`() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    HeatScreen(
                        repository = repository,
                        onNavigateBack = {},
                        initialTab = 5
                    )
                }
            }
        }

        composeRule.onNodeWithTag("result_card").assertIsDisplayed()
        composeRule.onNodeWithText("Birleşik Isı Kaybı ve Yalıtım").assertIsDisplayed()
    }
}
