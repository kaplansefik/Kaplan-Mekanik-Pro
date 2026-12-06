package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.SealDatabase
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.domain.calculations.ToleranceCalculator
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.ToleranceClassCatalog
import com.example.ui.screens.ToleranceScreen
import com.example.ui.theme.KaplanMekanikTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1280dp-h1280dp-xxhdpi")
class ToleranceDropdownTest {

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
        appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sealDb = Room.inMemoryDatabaseBuilder(context, SealDatabase::class.java)
            .allowMainThreadQueries()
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

    private fun setToleranceScreen(
        width: Dp = 900.dp,
        height: Dp = 900.dp,
        fontScale: Float = 1.0f,
        content: @Composable () -> Unit = {
            ToleranceScreen(
                repository = calcRepo,
                onNavigateBack = {}
            )
        }
    ) {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
                LocalFavoriteRepository provides favoriteRepo
            ) {
                KaplanMekanikTheme {
                    Box(modifier = Modifier.size(width, height)) {
                        ProvideKaplanLayoutInfo {
                            content()
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun scrollVerticalListToTag(tag: String) {
        composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag(tag))
        composeRule.waitForIdle()
    }

    @Test
    fun `all 10 hole and 11 shaft options have unique explanations and valid ISO 286 positions`() {
        val holeCodes = ToleranceClassCatalog.holeOptions.map { it.code }
        assertEquals(
            listOf("H6", "H7", "H8", "H9", "H11", "F7", "F8", "G7", "JS7", "P7"),
            holeCodes
        )
        val shaftCodes = ToleranceClassCatalog.shaftOptions.map { it.code }
        assertEquals(
            listOf("g6", "h6", "k6", "m6", "n6", "p6", "r6", "s6", "f7", "e8", "js6"),
            shaftCodes
        )

        assertEquals(
            ToleranceClassCatalog.holeOptions.size,
            ToleranceClassCatalog.holeOptions.map { it.menuSummary }.toSet().size
        )
        assertEquals(
            ToleranceClassCatalog.holeOptions.size,
            ToleranceClassCatalog.holeOptions.map { it.letterExplanation }.toSet().size
        )
        assertEquals(
            ToleranceClassCatalog.shaftOptions.size,
            ToleranceClassCatalog.shaftOptions.map { it.menuSummary }.toSet().size
        )
        assertEquals(
            ToleranceClassCatalog.shaftOptions.size,
            ToleranceClassCatalog.shaftOptions.map { it.letterExplanation }.toSet().size
        )

        val d = 50.0
        listOf("H6", "H7", "H8", "H9", "H11").forEach { code ->
            val (es, ei) = ToleranceCalculator.getHoleDeviations(code, d)
            val grade = code.drop(1).toInt()
            assertEquals("Hole $code EI must be 0", 0.0, ei, 0.01)
            assertEquals("Hole $code ES must equal IT$grade", ToleranceCalculator.getITGradeMicrons(grade, d), es, 0.01)
        }
        listOf("F7", "F8", "G7").forEach { code ->
            val (es, ei) = ToleranceCalculator.getHoleDeviations(code, d)
            assertTrue("Hole $code EI must be > 0", ei > 0.0)
            assertTrue("Hole $code ES must be > EI", es > ei)
        }
        val (jsHoleEs, jsHoleEi) = ToleranceCalculator.getHoleDeviations("JS7", d)
        assertEquals(jsHoleEs, -jsHoleEi, 0.01)
        assertTrue(jsHoleEs > 0.0)

        val (pHoleEs, pHoleEi) = ToleranceCalculator.getHoleDeviations("P7", d)
        assertTrue("Hole P7 ES must be < 0", pHoleEs < 0.0)
        assertTrue("Hole P7 EI must be < ES", pHoleEi < pHoleEs)

        val (e8Es, e8Ei) = ToleranceCalculator.getShaftDeviations("e8", d)
        val (f7Es, f7Ei) = ToleranceCalculator.getShaftDeviations("f7", d)
        val (g6Es, g6Ei) = ToleranceCalculator.getShaftDeviations("g6", d)
        val (h6Es, h6Ei) = ToleranceCalculator.getShaftDeviations("h6", d)
        assertTrue(e8Es < f7Es && e8Ei < f7Ei)
        assertTrue(f7Es < g6Es && f7Ei < g6Ei)
        assertTrue(g6Es < 0.0 && g6Ei < g6Es)
        assertEquals(0.0, h6Es, 0.01)
        assertEquals(-ToleranceCalculator.getITGradeMicrons(6, d), h6Ei, 0.01)

        val (k6Es, k6Ei) = ToleranceCalculator.getShaftDeviations("k6", d)
        val (m6Es, m6Ei) = ToleranceCalculator.getShaftDeviations("m6", d)
        val (n6Es, n6Ei) = ToleranceCalculator.getShaftDeviations("n6", d)
        val (p6Es, p6Ei) = ToleranceCalculator.getShaftDeviations("p6", d)
        val (r6Es, r6Ei) = ToleranceCalculator.getShaftDeviations("r6", d)
        val (s6Es, s6Ei) = ToleranceCalculator.getShaftDeviations("s6", d)
        assertTrue(k6Ei >= 0.0 && k6Es > k6Ei)
        assertTrue(m6Ei > k6Ei && n6Ei > m6Ei && p6Ei > n6Ei && r6Ei > p6Ei && s6Ei > r6Ei)

        val (jsShaftEs, jsShaftEi) = ToleranceCalculator.getShaftDeviations("js6", d)
        assertEquals(jsShaftEs, -jsShaftEi, 0.01)
        assertTrue(jsShaftEs > 0.0)

        assertNotEquals(
            ToleranceCalculator.getHoleDeviations("H7", d),
            ToleranceCalculator.getShaftDeviations("h6", d)
        )
        assertNotEquals(
            ToleranceCalculator.getHoleDeviations("P7", d),
            ToleranceCalculator.getShaftDeviations("p6", d)
        )
    }

    @Test
    fun `default selections show dedicated explanation cards with live ISO 286 values`() {
        setToleranceScreen()

        composeRule.onNodeWithTag("dropdown_hole_tolerance").assertIsDisplayed()
        composeRule.onNodeWithTag("dropdown_shaft_tolerance").assertIsDisplayed()
        composeRule.onNodeWithTag("hole_chip_H7").assertDoesNotExist()
        composeRule.onNodeWithTag("shaft_chip_g6").assertDoesNotExist()

        composeRule.onNodeWithText("H7 – Delik toleransı").assertIsDisplayed()
        composeRule.onNodeWithText("H konumu (Delik): Alt sapma sıfırdır (EI = 0)", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("IT7: Tolerans kalite sınıfı 7'dir.", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Gerçek sapmalar (ISO 286): Üst sapma ES = +25 µm, Alt sapma EI = 0 µm (IT7 = 25 µm)").assertIsDisplayed()

        scrollVerticalListToTag("shaft_tolerance_description")
        composeRule.onNodeWithText("g6 – Mil toleransı").assertIsDisplayed()
        composeRule.onNodeWithText("g konumu (Mil): Küçük harf g mil tolerans bölgesi sıfır çizgisinin hemen altında", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("IT6: Tolerans kalite sınıfı 6'dır.", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Gerçek sapmalar (ISO 286): Üst sapma es = -9 µm, Alt sapma ei = -25 µm (IT6 = 16 µm)").assertIsDisplayed()

        val defaultFit = ToleranceCalculator.calculateFit(50.0, "H7", "g6")
        composeRule.onNodeWithText("Ø50.0 H7/g6").assertIsDisplayed()
        composeRule.onAllNodesWithText("${defaultFit.maxClearanceMicrons?.toInt()} µm").onFirst().assertIsDisplayed()
    }

    @Test
    fun `user can open menus and select every hole and shaft option independently even after scrolling`() {
        setToleranceScreen(width = 393.dp, height = 800.dp)

        // 1..5: Open Hole menu and select H6, H8, F7, JS7 (and check shaft stays g6)
        listOf("H6", "H8", "F7", "JS7", "P7", "H7").forEach { code ->
            scrollVerticalListToTag("dropdown_hole_tolerance")
            composeRule.onNodeWithTag("dropdown_hole_tolerance").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("hole_option_$code").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Menu closes and selected option + card update; shaft remains g6
            composeRule.onNodeWithTag("hole_option_$code").assertDoesNotExist()
            composeRule.onNodeWithText("$code – Delik toleransı").assertIsDisplayed()
            scrollVerticalListToTag("tolerance_band_canvas")
            composeRule.onNodeWithText("Turuncu: Delik ($code)", substring = true).assertIsDisplayed()
            composeRule.onNodeWithText("Gümüş: Mil (g6)", substring = true).assertIsDisplayed()
        }

        // 6..10: Scroll down to Shaft menu and select h6, k6, p6, js6 (hole stays H7)
        listOf("h6", "k6", "p6", "js6", "s6").forEach { code ->
            scrollVerticalListToTag("dropdown_shaft_tolerance")
            composeRule.onNodeWithTag("dropdown_shaft_tolerance").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("shaft_option_$code").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("shaft_option_$code").assertDoesNotExist()
            composeRule.onNodeWithText("$code – Mil toleransı").assertIsDisplayed()
            scrollVerticalListToTag("tolerance_band_canvas")
            composeRule.onNodeWithText("Turuncu: Delik (H7)", substring = true).assertIsDisplayed()
            composeRule.onNodeWithText("Gümüş: Mil ($code)", substring = true).assertIsDisplayed()
        }

        // 11: Scroll screen down to results and back up, then change hole again to F8
        scrollVerticalListToTag("result_card")
        composeRule.onNodeWithText("Ø50.0 H7/s6").assertIsDisplayed()

        scrollVerticalListToTag("dropdown_hole_tolerance")
        composeRule.onNodeWithTag("dropdown_hole_tolerance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hole_option_F8").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("F8 – Delik toleransı").assertIsDisplayed()
        scrollVerticalListToTag("result_card")
        composeRule.onNodeWithText("Ø50.0 F8/s6").assertIsDisplayed()

        // 12: Open and close menus repeatedly without stale state
        scrollVerticalListToTag("dropdown_hole_tolerance")
        composeRule.onNodeWithTag("dropdown_hole_tolerance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hole_option_H6").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("dropdown_hole_tolerance").performClick()
        composeRule.waitForIdle()

        scrollVerticalListToTag("dropdown_shaft_tolerance")
        composeRule.onNodeWithTag("dropdown_shaft_tolerance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shaft_option_e8").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("e8 – Mil toleransı").assertIsDisplayed()
        scrollVerticalListToTag("result_card")
        composeRule.onNodeWithText("Ø50.0 F8/e8").assertIsDisplayed()
    }

    @Test
    fun `exhaustive selection across all 10 hole and all 11 shaft classes updates diagram and fit result`() {
        setToleranceScreen(width = 1100.dp, height = 1000.dp)

        ToleranceClassCatalog.holeOptions.forEach { option ->
            composeRule.onNodeWithTag("dropdown_hole_tolerance").performClick()
            composeRule.onNodeWithTag("hole_option_${option.code}").performScrollTo().performClick()

            composeRule.onNodeWithText(option.cardHeader).assertIsDisplayed()
            composeRule.onNodeWithText(option.letterExplanation, substring = true).assertIsDisplayed()
            composeRule.onNodeWithText(option.itGradeExplanation, substring = true).assertIsDisplayed()
            composeRule.onNodeWithText("Turuncu: Delik (${option.code})", substring = true).assertIsDisplayed()
        }

        composeRule.onNodeWithTag("dropdown_hole_tolerance").performClick()
        composeRule.onNodeWithTag("hole_option_JS7").performScrollTo().performClick()
        composeRule.onNodeWithText("Gerçek sapmalar (ISO 286): Üst sapma ES = +12.5 µm, Alt sapma EI = -12.5 µm (IT7 = 25 µm)").assertIsDisplayed()

        composeRule.onNodeWithTag("dropdown_hole_tolerance").performClick()
        composeRule.onNodeWithTag("hole_option_H7").performScrollTo().performClick()

        ToleranceClassCatalog.shaftOptions.forEach { option ->
            composeRule.onNodeWithTag("dropdown_shaft_tolerance").performClick()
            composeRule.onNodeWithTag("shaft_option_${option.code}").performScrollTo().performClick()

            composeRule.onNodeWithText(option.cardHeader).assertIsDisplayed()
            composeRule.onNodeWithText(option.letterExplanation, substring = true).assertIsDisplayed()
            composeRule.onNodeWithText(option.itGradeExplanation, substring = true).assertIsDisplayed()
            composeRule.onNodeWithText("Gümüş: Mil (${option.code})", substring = true).assertIsDisplayed()
        }

        composeRule.onNodeWithTag("dropdown_shaft_tolerance").performClick()
        composeRule.onNodeWithTag("shaft_option_s6").performScrollTo().performClick()
        val fitH7s6 = ToleranceCalculator.calculateFit(50.0, "H7", "s6")
        composeRule.onNodeWithText("Ø50.0 H7/s6").assertIsDisplayed()
        composeRule.onNodeWithText("Sıkı Geçme").assertIsDisplayed()
        composeRule.onAllNodesWithText("${fitH7s6.maxInterferenceMicrons?.toInt()} µm").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("tolerance_band_canvas").assertIsDisplayed()
    }

    @Test
    fun `changing nominal diameter updates ISO 286 explanations and results dynamically`() {
        setToleranceScreen()

        composeRule.onNodeWithTag("input_nominal_diameter").performTextReplacement("80")
        val fit80 = ToleranceCalculator.calculateFit(80.0, "H7", "g6")

        composeRule.onNodeWithText("Gerçek sapmalar (ISO 286): Üst sapma ES = +30 µm, Alt sapma EI = 0 µm (IT7 = 30 µm)").assertIsDisplayed()
        composeRule.onNodeWithText("Gerçek sapmalar (ISO 286): Üst sapma es = -10 µm, Alt sapma ei = -29 µm (IT6 = 19 µm)").assertIsDisplayed()
        composeRule.onNodeWithText("Ø80.0 H7/g6").assertIsDisplayed()
        composeRule.onAllNodesWithText("${fit80.maxClearanceMicrons?.toInt()} µm").onFirst().assertIsDisplayed()
    }

    @Test
    fun `dropdown cards and explanation cards wrap cleanly on 360dp narrow phone without clipping`() {
        setToleranceScreen(width = 360.dp, height = 780.dp, fontScale = 1.2f)

        scrollVerticalListToTag("dropdown_hole_tolerance")
        composeRule.onNodeWithTag("dropdown_hole_tolerance").assertIsDisplayed()
        composeRule.onNodeWithTag("hole_tolerance_description").assertIsDisplayed()

        val holeBounds = composeRule.onNodeWithTag("dropdown_hole_tolerance").getBoundsInRoot()
        val holeDescBounds = composeRule.onNodeWithTag("hole_tolerance_description").getBoundsInRoot()
        assertTrue(holeBounds.left >= 0.dp && holeBounds.right <= 360.dp)
        assertTrue(holeDescBounds.left >= 0.dp && holeDescBounds.right <= 360.dp)

        scrollVerticalListToTag("dropdown_shaft_tolerance")
        composeRule.onNodeWithTag("dropdown_shaft_tolerance").assertIsDisplayed()
        val shaftBounds = composeRule.onNodeWithTag("dropdown_shaft_tolerance").getBoundsInRoot()
        assertTrue(shaftBounds.left >= 0.dp && shaftBounds.right <= 360.dp)

        scrollVerticalListToTag("shaft_tolerance_description")
        composeRule.onNodeWithTag("shaft_tolerance_description").assertIsDisplayed()
        val shaftDescBounds = composeRule.onNodeWithTag("shaft_tolerance_description").getBoundsInRoot()
        assertTrue(shaftDescBounds.left >= 0.dp && shaftDescBounds.right <= 360.dp)
    }

    @Test
    fun `invalid inputs suppress stale results and custom ISO 286 classes plus comma decimals calculate accurately`() {
        setToleranceScreen()

        // Comma decimal input "50,5" falls into (50, 80] step where H7/g6 is 10..59 um
        composeRule.onNodeWithTag("input_nominal_diameter").performTextReplacement("50,5")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Ø50.5 H7/g6").assertIsDisplayed()
        composeRule.onAllNodesWithText("59 µm").onFirst().assertIsDisplayed()

        // Invalid out-of-range diameter (> 500 mm) suppresses ResultCard and shows error card
        composeRule.onNodeWithTag("input_nominal_diameter").performTextReplacement("550")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tolerance_validation_error_card").assertIsDisplayed()
        composeRule.onNodeWithTag("result_card").assertDoesNotExist()

        // Restore valid diameter 50 and toggle custom ISO 286 class entry
        composeRule.onNodeWithTag("input_nominal_diameter").performTextReplacement("50")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("switch_custom_tolerance_class").performClick()
        composeRule.waitForIdle()

        // Unsupported hole class "Q7" is strictly rejected without fallback
        composeRule.onNodeWithTag("input_custom_hole_class").performTextReplacement("Q7")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tolerance_validation_error_card").assertIsDisplayed()
        composeRule.onNodeWithTag("result_card").assertDoesNotExist()

        // Valid custom ISO 286 classes A11 / h11 at D=50 -> Clearance 320..640 um
        composeRule.onNodeWithTag("input_custom_hole_class").performTextReplacement("A11")
        composeRule.onNodeWithTag("input_custom_shaft_class").performTextReplacement("h11")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Ø50.0 A11/h11").assertIsDisplayed()
        composeRule.onAllNodesWithText("640 µm").onFirst().assertIsDisplayed()
    }
}
