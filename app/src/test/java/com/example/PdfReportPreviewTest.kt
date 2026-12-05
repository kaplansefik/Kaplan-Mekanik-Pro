package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.example.data.db.CalculationEntity
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.shared.PdfReportPreviewScreen
import com.example.ui.theme.KaplanMekanikTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w480dp-h850dp-xhdpi")
class PdfReportPreviewTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleRecord() = CalculationEntity(
        id = 42L,
        title = "Helisel Dişli Mukavemet Hesabı",
        category = "Mekanik",
        inputSummary = "Güç: 15 kW | Devir: 1450 rpm | Modül: 3 mm",
        formulaUsed = "Ft = 2000 * T / d",
        calculationSteps = "1. Tork hesaplandı: 98.8 Nm\n2. Teğetsel kuvvet doğrulandı",
        resultSummary = "Emniyet Katsayısı: 1.68 | Bölüm Çapı: 120 mm",
        timestamp = 1795782000000L,
        isFavorite = false
    )

    @Test
    fun pdfPreview_rendersRealRecordAcrossPages_zoom_search_fullscreen_favorite_and_settings() {
        var favoritedId: Long? = null
        var favoritedValue: Boolean? = null

        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    PdfReportPreviewScreen(
                        record = sampleRecord(),
                        bundleTitle = "Helisel Dişli Mukavemet Hesabı",
                        userDisplayName = "Ahmet Demir",
                        onToggleFavorite = { calc, nextFav ->
                            favoritedId = calc.id
                            favoritedValue = nextFav
                        },
                        onNavigateBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Page 1 shows real user & record data
        composeRule.onNodeWithTag("pdf_preview_title").assertIsDisplayed()
        composeRule.onNodeWithTag("pdf_metadata_card").assertIsDisplayed()
        composeRule.onNodeWithText("Kullanıcı: Ahmet Demir").assertIsDisplayed()
        composeRule.onNodeWithText("Güç: 15 kW", substring = true).assertIsDisplayed()

        // Zoom in and out updates zoom label
        composeRule.onNodeWithTag("pdf_zoom_label").assertTextContains("100%")
        composeRule.onNodeWithTag("btn_pdf_zoom_in").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pdf_zoom_label").assertTextContains("125%")
        composeRule.onNodeWithTag("btn_pdf_zoom_out").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pdf_zoom_label").assertTextContains("100%")

        // Page 2 & Page 3 show real formulas and results
        composeRule.onNodeWithTag("btn_pdf_next_page").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pdf_page_indicator").assertTextContains("2 / 4")
        composeRule.onNodeWithText("Ft = 2000 * T / d", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("btn_pdf_next_page").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pdf_page_indicator").assertTextContains("3 / 4")
        composeRule.onNodeWithText("1.68", substring = true).assertIsDisplayed()

        // Search finds match across pages and navigates to page 2
        composeRule.onNodeWithTag("btn_pdf_search").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_pdf_search").performTextInput("Ft = 2000")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pdf_search_match_label").assertTextContains("Sayfa 2")
        composeRule.onNodeWithTag("pdf_page_indicator").assertTextContains("2 / 4")

        // Favorite toggle calls repository persistence callback
        composeRule.onNodeWithTag("btn_pdf_favorite").performClick()
        composeRule.waitForIdle()
        assertEquals(42L, favoritedId)
        assertEquals(true, favoritedValue)

        // Settings dialog edits company header & engineer name and updates A4 preview
        composeRule.onNodeWithTag("btn_pdf_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dialog_pdf_settings").assertIsDisplayed()
        composeRule.onNodeWithTag("input_pdf_engineer_name").performTextReplacement("Ahmet Demir Müh.")
        composeRule.onNodeWithTag("btn_pdf_settings_save").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Kullanıcı: Ahmet Demir Müh.").assertIsDisplayed()

        // Fullscreen hides bottom bar & metadata header, exit restores them
        composeRule.onNodeWithTag("btn_pdf_fullscreen").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("pdf_metadata_card").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("btn_pdf_fullscreen").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pdf_metadata_card").assertIsDisplayed()
    }
}
