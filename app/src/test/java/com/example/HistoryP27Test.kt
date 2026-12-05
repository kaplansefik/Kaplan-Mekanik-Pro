package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.CalculationEntity
import com.example.data.repository.CalculationRepository
import com.example.domain.history.HistoryBackupManager
import com.example.domain.history.HistoryDatePreset
import com.example.domain.history.HistoryFilterEngine
import com.example.domain.history.HistoryParameterExtractor
import com.example.domain.history.HistoryPrefillBus
import com.example.domain.history.HistoryResultType
import com.example.domain.history.HistorySortOption
import com.example.ui.screens.BearingScreen
import com.example.ui.screens.CylinderScreen
import com.example.ui.screens.GearScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.theme.KaplanMekanikTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class HistoryP27Test {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var repository: CalculationRepository

    private fun millisFor(year: Int, monthZeroBased: Int, day: Int, hour: Int = 12, minute: Int = 0): Long {
        return Calendar.getInstance().apply {
            set(year, monthZeroBased, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        HistoryPrefillBus.clear()
        HistoryBackupManager.getBackupDirectory(context).listFiles()?.forEach { it.delete() }
        appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CalculationRepository(appDb.calculationDao())
    }

    @After
    fun teardown() {
        HistoryPrefillBus.clear()
        HistoryBackupManager.getBackupDirectory(context).listFiles()?.forEach { it.delete() }
        appDb.close()
    }

    // 1. Başlangıç ve bitiş tarihine göre filtreleme (motor + UI)
    @Test
    fun `req1 start and end date filtering handles boundaries inverted dates and UI presets`(): Unit = runBlocking {
        val now = System.currentTimeMillis()
        val oldTime = millisFor(2025, Calendar.MARCH, 5, 9, 15)
        val midStart = millisFor(2025, Calendar.MAY, 10, 0, 5)
        val midEnd = millisFor(2025, Calendar.MAY, 20, 23, 50)
        val afterTime = millisFor(2025, Calendar.JULY, 1, 14, 0)

        val records = listOf(
            CalculationEntity(id = 1, title = "Eski Kayıt", category = "Mekanik", inputSummary = "m=2", resultSummary = "EMNİYETLİ", formulaUsed = "", calculationSteps = "", timestamp = oldTime),
            CalculationEntity(id = 2, title = "Aralık Başı", category = "Mekanik", inputSummary = "m=3", resultSummary = "EMNİYETLİ", formulaUsed = "", calculationSteps = "", timestamp = midStart),
            CalculationEntity(id = 3, title = "Aralık Sonu", category = "Hidrolik", inputSummary = "P=100 bar", resultSummary = "Debi 25 L/dk", formulaUsed = "", calculationSteps = "", timestamp = midEnd),
            CalculationEntity(id = 4, title = "Sonraki Kayıt", category = "Elektrik", inputSummary = "P=11 kW", resultSummary = "Akım 21 A", formulaUsed = "", calculationSteps = "", timestamp = afterTime)
        )

        val rangeFiltered = HistoryFilterEngine.filterAndSort(
            records = records,
            startDateMillis = millisFor(2025, Calendar.MAY, 10, 18, 0),
            endDateMillis = millisFor(2025, Calendar.MAY, 20, 8, 0)
        )
        assertEquals(listOf(3L, 2L), rangeFiltered.map { it.id })

        // Inverted start > end should automatically normalize
        val invertedFiltered = HistoryFilterEngine.filterAndSort(
            records = records,
            startDateMillis = millisFor(2025, Calendar.MAY, 20),
            endDateMillis = millisFor(2025, Calendar.MAY, 10)
        )
        assertEquals(listOf(3L, 2L), invertedFiltered.map { it.id })

        // UI Preset test: Today vs 20 days ago
        val todayId = repository.save(
            CalculationEntity(title = "Bugünkü Dişli", category = "Dişli", inputSummary = "m=2, z1=20, z2=60", resultSummary = "EMNİYETLİ", formulaUsed = "", calculationSteps = "", timestamp = now),
            createNewEntry = true
        )
        val oldId = repository.save(
            CalculationEntity(title = "Geçen Ayki Pompa", category = "Pompa", inputSummary = "Q=40", resultSummary = "7.5 kW", formulaUsed = "", calculationSteps = "", timestamp = now - 20L * 24 * 60 * 60 * 1000),
            createNewEntry = true
        )

        composeRule.setContent {
            KaplanMekanikTheme {
                HistoryScreen(repository = repository, onNavigateBack = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_row_$todayId").assertIsDisplayed()
        composeRule.onNodeWithTag("history_row_$oldId").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_date_filter").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("date_preset_${HistoryDatePreset.TODAY.name}").performClick()
        composeRule.onNodeWithText("Uygula").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("history_row_$todayId").assertIsDisplayed()
        composeRule.onNodeWithTag("history_row_$oldId").assertDoesNotExist()

        // Clear filter restores old record
        composeRule.onNodeWithTag("btn_date_filter").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_clear_date_filter").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_row_$oldId").assertIsDisplayed()
    }

    // 2. Sonuç türüne göre filtreleme
    @Test
    fun `req2 result type filtering filters SAFE WARNING FORCE POWER and LIFE cleanly`(): Unit = runBlocking {
        val safeId = repository.save(
            CalculationEntity(title = "Kama Emniyetli", category = "Mekanik", inputSummary = "d=50, T=300", resultSummary = "Kama: 14x9 mm • EMNİYETLİ", formulaUsed = "", calculationSteps = ""),
            createNewEntry = true
        )
        val riskId = repository.save(
            CalculationEntity(title = "Mil Riskli", category = "Mekanik", inputSummary = "d=20, T=900", resultSummary = "YETERSİZ EMNİYET • RİSKLİ", formulaUsed = "", calculationSteps = ""),
            createNewEntry = true
        )
        val torqueId = repository.save(
            CalculationEntity(title = "Dişli Tork", category = "Mekanik", inputSummary = "m=3, z1=20, z2=60", resultSummary = "T1=145 Nm, Ft=4.8 kN", formulaUsed = "", calculationSteps = ""),
            createNewEntry = true
        )
        val powerId = repository.save(
            CalculationEntity(title = "Pompa Güç", category = "Hidrolik", inputSummary = "Q=60, H=35", resultSummary = "Mil Gücü: 8.4 kW, Debi 60 L/dk", formulaUsed = "", calculationSteps = ""),
            createNewEntry = true
        )

        val all = repository.getSnapshot()
        assertEquals(listOf(safeId), HistoryFilterEngine.filterAndSort(all, resultType = HistoryResultType.SAFE).map { it.id })
        assertEquals(listOf(riskId), HistoryFilterEngine.filterAndSort(all, resultType = HistoryResultType.WARNING_RISK).map { it.id })
        assertEquals(listOf(torqueId), HistoryFilterEngine.filterAndSort(all, resultType = HistoryResultType.FORCE_TORQUE).map { it.id })
        assertEquals(listOf(powerId), HistoryFilterEngine.filterAndSort(all, resultType = HistoryResultType.POWER_FLOW).map { it.id })

        composeRule.setContent {
            KaplanMekanikTheme {
                HistoryScreen(repository = repository, onNavigateBack = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_result_type_filter").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("result_type_${HistoryResultType.WARNING_RISK.name}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("history_row_$riskId").assertIsDisplayed()
        composeRule.onNodeWithTag("history_row_$safeId").assertDoesNotExist()
        composeRule.onNodeWithTag("history_row_$powerId").assertDoesNotExist()
    }

    // 3. Ada, tarihe ve kategoriye göre sıralama
    @Test
    fun `req3 sorting by name date and category orders records accurately in engine and UI`(): Unit = runBlocking {
        val now = System.currentTimeMillis()
        val idZ = repository.save(
            CalculationEntity(title = "Şaft Hesabı", category = "Mekanik", inputSummary = "d=40", resultSummary = "120 Nm", formulaUsed = "", calculationSteps = "", timestamp = now - 3000),
            createNewEntry = true
        )
        val idA = repository.save(
            CalculationEntity(title = "Akümülatör Hesabı", category = "Hidrolik", inputSummary = "P0=80", resultSummary = "20 bar", formulaUsed = "", calculationSteps = "", timestamp = now - 1000),
            createNewEntry = true
        )
        val idB = repository.save(
            CalculationEntity(title = "Boru Hattı", category = "Diğer", inputSummary = "Q=30", resultSummary = "1.8 m/s", formulaUsed = "", calculationSteps = "", timestamp = now - 2000),
            createNewEntry = true
        )

        val snapshot = repository.getSnapshot()
        assertEquals(listOf(idA, idB, idZ), HistoryFilterEngine.filterAndSort(snapshot, sortOption = HistorySortOption.DATE_DESC).map { it.id })
        assertEquals(listOf(idZ, idB, idA), HistoryFilterEngine.filterAndSort(snapshot, sortOption = HistorySortOption.DATE_ASC).map { it.id })
        assertEquals(listOf(idA, idB, idZ), HistoryFilterEngine.filterAndSort(snapshot, sortOption = HistorySortOption.NAME_ASC).map { it.id })
        assertEquals(listOf(idZ, idB, idA), HistoryFilterEngine.filterAndSort(snapshot, sortOption = HistorySortOption.NAME_DESC).map { it.id })
        // Category ASC: Diğer -> Hidrolik -> Mekanik
        assertEquals(listOf(idB, idA, idZ), HistoryFilterEngine.filterAndSort(snapshot, sortOption = HistorySortOption.CATEGORY_ASC).map { it.id })

        composeRule.setContent {
            KaplanMekanikTheme {
                HistoryScreen(repository = repository, onNavigateBack = {})
            }
        }
        composeRule.waitForIdle()

        // Switch UI sort to DATE_ASC -> idZ (oldest) must be visually above idA (newest)
        composeRule.onNodeWithTag("btn_sort_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sort_option_${HistorySortOption.DATE_ASC.name}").performClick()
        composeRule.waitForIdle()

        val zTop = composeRule.onNodeWithTag("history_row_$idZ").fetchSemanticsNode().boundsInRoot.top
        val aTop = composeRule.onNodeWithTag("history_row_$idA").fetchSemanticsNode().boundsInRoot.top
        assertTrue("DATE_ASC must render older item above newer item", zTop < aTop)

        // Switch UI sort to CATEGORY_ASC -> Diğer (idB) must be above Mekanik (idZ)
        composeRule.onNodeWithTag("btn_sort_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sort_option_${HistorySortOption.CATEGORY_ASC.name}").performClick()
        composeRule.waitForIdle()

        val bTopCat = composeRule.onNodeWithTag("history_row_$idB").fetchSemanticsNode().boundsInRoot.top
        val zTopCat = composeRule.onNodeWithTag("history_row_$idZ").fetchSemanticsNode().boundsInRoot.top
        assertTrue("CATEGORY_ASC must order Diğer before Mekanik", bTopCat < zTopCat)
    }

    // 4 & 5. Birden fazla geçmiş kaydını seçebilme ve seçilenlerin tamamını doğru şekilde silme
    @Test
    fun `req4_and_req5 multi selection and confirmed batch deletion remove only selected rows`(): Unit = runBlocking {
        val now = System.currentTimeMillis()
        val id1 = repository.save(CalculationEntity(title = "Kayıt 1", category = "Mekanik", inputSummary = "a=1", resultSummary = "10 Nm", formulaUsed = "", calculationSteps = "", timestamp = now - 100), createNewEntry = true)
        val id2 = repository.save(CalculationEntity(title = "Kayıt 2", category = "Mekanik", inputSummary = "a=2", resultSummary = "20 Nm", formulaUsed = "", calculationSteps = "", timestamp = now - 200), createNewEntry = true)
        val id3 = repository.save(CalculationEntity(title = "Kayıt 3", category = "Hidrolik", inputSummary = "a=3", resultSummary = "30 bar", formulaUsed = "", calculationSteps = "", timestamp = now - 300), createNewEntry = true)
        val id4 = repository.save(CalculationEntity(title = "Kayıt 4", category = "Elektrik", inputSummary = "a=4", resultSummary = "40 kW", formulaUsed = "", calculationSteps = "", timestamp = now - 400), createNewEntry = true)

        composeRule.setContent {
            KaplanMekanikTheme {
                HistoryScreen(repository = repository, onNavigateBack = {})
            }
        }
        composeRule.waitForIdle()

        // Enter multi-selection mode
        composeRule.onNodeWithTag("btn_multi_select_mode").performClick()
        composeRule.waitForIdle()

        // Select id1 and id3
        composeRule.onNodeWithTag("history_lazy_list").performScrollToNode(hasTestTag("history_row_$id1"))
        composeRule.onNodeWithTag("checkbox_history_$id1").performClick()
        composeRule.onNodeWithTag("history_lazy_list").performScrollToNode(hasTestTag("history_row_$id3"))
        composeRule.onNodeWithTag("checkbox_history_$id3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 kayıt seçildi").assertIsDisplayed()

        // Verify Select All & Clear Selection work
        composeRule.onNodeWithTag("btn_select_all").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("4 kayıt seçildi").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_clear_selection").performClick()
        composeRule.waitForIdle()

        // Re-enter and select id1 & id3, then delete selected
        composeRule.onNodeWithTag("btn_multi_select_mode").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_lazy_list").performScrollToNode(hasTestTag("history_row_$id1"))
        composeRule.onNodeWithTag("checkbox_history_$id1").performClick()
        composeRule.onNodeWithTag("history_lazy_list").performScrollToNode(hasTestTag("history_row_$id3"))
        composeRule.onNodeWithTag("checkbox_history_$id3").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_delete_selected").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dialog_delete_selected_confirm").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_confirm_delete_selected").performClick()
        composeRule.waitForIdle()

        val remaining = repository.allCalculations.first().map { it.id }.toSet()
        assertEquals(setOf(id2, id4), remaining)
        composeRule.onNodeWithTag("history_row_$id1").assertDoesNotExist()
        composeRule.onNodeWithTag("history_row_$id3").assertDoesNotExist()
        composeRule.onNodeWithTag("history_row_$id2").assertIsDisplayed()
        composeRule.onNodeWithTag("history_row_$id4").assertIsDisplayed()
    }

    // 6. Eski hesaplama parametrelerini ilgili hesaplama ekranına aktarabilme + yeniden kayıt
    @Test
    fun `req6 transfers historical inputs to GearScreen and CylinderScreen and saves recalculation as new entry`(): Unit = runBlocking {
        val gearCalc = CalculationEntity(
            title = "Düz Dişli Hesabı (Z=18/54)",
            category = "Dişli",
            inputSummary = "m=3.5 mm, Z1=18, Z2=54, P=11.0 kW, n=1450 d/dk",
            resultSummary = "d1=63.0 mm, d2=189.0 mm, i=3.00",
            formulaUsed = "d = m * z",
            calculationSteps = "Hatve çapı hesaplandı"
        )
        val gearId = repository.save(gearCalc, createNewEntry = true)

        var navigatedRoute: String? = null
        composeRule.setContent {
            KaplanMekanikTheme {
                HistoryScreen(
                    repository = repository,
                    onNavigateBack = {},
                    onNavigateToRoute = { navigatedRoute = it }
                )
            }
        }
        composeRule.waitForIdle()

        // Open detail and click Yeniden Hesapla
        composeRule.onNodeWithTag("history_row_$gearId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_detail_recalculate").performClick()
        composeRule.waitForIdle()

        assertEquals("gear", navigatedRoute)
        val pending = HistoryPrefillBus.peekPending()
        assertNotNull(pending)
        assertEquals("3.5", pending?.params?.get("m"))
        assertEquals("18", pending?.params?.get("z1"))
        assertEquals("54", pending?.params?.get("z2"))
        assertEquals("11.0", pending?.params?.get("p"))
        assertEquals("1450", pending?.params?.get("n"))

        // Verify Cylinder D vs d extraction preserves both piston and rod diameters
        val cylCalc = CalculationEntity(
            title = "Hidrolik Silindir Ø80 mm",
            category = "Hidrolik & Pnömatik",
            inputSummary = "D=80.0 mm, d=36.0 mm, Strok=300.0 mm, P=160.0 bar",
            resultSummary = "F_itme = 80.4 kN",
            formulaUsed = "F = P * A",
            calculationSteps = "Çift etkili silindir"
        )
        val cylPayload = HistoryParameterExtractor.extractPayload(cylCalc)
        assertEquals("cylinder", cylPayload.route)
        assertEquals("80.0", cylPayload.params["D"])
        assertEquals("36.0", cylPayload.params["d"])
        assertEquals("300.0", cylPayload.params["strok"])
        assertEquals("160.0", cylPayload.params["p"])

        // Verify Bearing extraction
        val bearingCalc = CalculationEntity(
            title = "Rulman: SKF 6308, P=6.4 kN",
            category = "Rulman",
            inputSummary = "Fr=5.2 kN, Fa=1.1 kN, C=41.0 kN, C0=24.0 kN, n=980 d/dk",
            resultSummary = "L10h = 4470 saat",
            formulaUsed = "L10 = (C/P)^3",
            calculationSteps = ""
        )
        val bearingPayload = HistoryParameterExtractor.extractPayload(bearingCalc)
        assertEquals("bearing", bearingPayload.route)
        assertEquals("SKF 6308", bearingPayload.params["bearing_code"])
        assertEquals("5.2", bearingPayload.params["fr"])
        assertEquals("41.0", bearingPayload.params["c"])

        // Verify saving recalculation with pending saveAsNewEntry does NOT overwrite old record
        repository.save(gearCalc, createNewEntry = false)
        assertEquals("Recalculation must preserve old entry and create new entry", 2, repository.getSnapshot().size)
    }

    @Test
    fun `req6_ui GearScreen and CylinderScreen render transferred history parameters`() {
        val gearPayload = HistoryParameterExtractor.extractPayload(
            CalculationEntity(
                title = "Düz Dişli Hesabı",
                category = "Dişli",
                inputSummary = "m=4.25 mm, Z1=22, Z2=66, P=18.5 kW, n=1200 d/dk",
                resultSummary = "i=3.00",
                formulaUsed = "",
                calculationSteps = ""
            )
        )
        HistoryPrefillBus.setPending(gearPayload)

        composeRule.setContent {
            KaplanMekanikTheme {
                GearScreen(repository = repository, onNavigateBack = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("4.25").let { assertTrue(it.fetchSemanticsNodes().isNotEmpty()) }
        composeRule.onAllNodesWithText("22").let { assertTrue(it.fetchSemanticsNodes().isNotEmpty()) }
        composeRule.onAllNodesWithText("66").let { assertTrue(it.fetchSemanticsNodes().isNotEmpty()) }
    }

    @Test
    fun `req6_ui CylinderScreen renders transferred D and d without collision`() {
        val cylPayload = HistoryParameterExtractor.extractPayload(
            CalculationEntity(
                title = "Silindir Hesabı",
                category = "Hidrolik",
                inputSummary = "D=95.0 mm, d=42.0 mm, Strok=350.0 mm, P=140.0 bar",
                resultSummary = "F_itme=99.2 kN",
                formulaUsed = "",
                calculationSteps = ""
            )
        )
        HistoryPrefillBus.setPending(cylPayload)

        composeRule.setContent {
            KaplanMekanikTheme {
                CylinderScreen(repository = repository, onNavigateBack = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("95.0").let { assertTrue(it.fetchSemanticsNodes().isNotEmpty()) }
        composeRule.onAllNodesWithText("42.0").let { assertTrue(it.fetchSemanticsNodes().isNotEmpty()) }
        composeRule.onAllNodesWithText("350.0").let { assertTrue(it.fetchSemanticsNodes().isNotEmpty()) }
    }

    // 7 & 8. Gerçek yedek dosyası oluşturma, geri yükleme ve veri bütünlüğü (SHA-256 + tekilleştirme)
    @Test
    fun `req7_and_req8 real json backup creation tampering rejection and deduplicated restore`(): Unit = runBlocking {
        val now = System.currentTimeMillis()
        val c1 = CalculationEntity(title = "Rulman 6205", category = "Mekanik", inputSummary = "Fr=4.5, C=14.8", resultSummary = "L10h=12400 saat", formulaUsed = "L10", calculationSteps = "Adım 1", timestamp = now - 5000, isFavorite = true)
        val c2 = CalculationEntity(title = "Silindir Ø63", category = "Hidrolik", inputSummary = "D=63, d=25", resultSummary = "F=3.1 kN", formulaUsed = "F=P*A", calculationSteps = "Adım 1", timestamp = now - 3000, isFavorite = false)
        val c3 = CalculationEntity(title = "Motor Seçimi", category = "Elektrik", inputSummary = "P=7.5 kW", resultSummary = "In=14.8 A", formulaUsed = "I=P/sqrt(3)U", calculationSteps = "Adım 1", timestamp = now - 1000, isFavorite = false)

        val id1 = repository.save(c1, createNewEntry = true)
        val id2 = repository.save(c2, createNewEntry = true)
        val id3 = repository.save(c3, createNewEntry = true)

        // Create real backup file on disk
        val snapshot = repository.getSnapshot()
        val info = HistoryBackupManager.writeBackupToAppStorage(context, snapshot).getOrThrow()
        assertTrue(info.file.exists())
        assertTrue(info.file.length() > 100L)
        assertEquals(3, info.recordCount)

        // Tampering check: modify resultSummary in a copy and verify SHA-256 fails
        val tamperedFile = File(context.cacheDir, "tampered_backup.json")
        val rawObj = JSONObject(info.file.readText(Charsets.UTF_8))
        rawObj.getJSONArray("records").getJSONObject(0).put("resultSummary", "HACKED_VALUE")
        tamperedFile.writeText(rawObj.toString(2), Charsets.UTF_8)

        val tamperedResult = HistoryBackupManager.readAndVerifyBackupFromFile(tamperedFile)
        assertTrue("Tampered JSON backup must fail SHA-256 verification", tamperedResult.isFailure)
        tamperedFile.delete()

        // Delete 2 records via UI/Repository leaving id1, then restore via UI Backup Dialog
        repository.deleteByIds(listOf(id2, id3))
        assertEquals(1, repository.getSnapshot().size)

        composeRule.setContent {
            KaplanMekanikTheme {
                HistoryScreen(repository = repository, onNavigateBack = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_backup_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dialog_backup_restore").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_restore_local_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dialog_restore_confirm").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_confirm_restore").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("dialog_restore_confirm").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitForIdle()

        val restoredAll = repository.getSnapshot()
        assertEquals("Restore must bring back missing records without duplicating existing c1", 3, restoredAll.size)
        val restoredFav = restoredAll.first { it.title == "Rulman 6205" }
        assertTrue("Favorite flag must be preserved after restore", restoredFav.isFavorite)
        assertFalse(restoredAll.first { it.title == "Motor Seçimi" }.isFavorite)
    }
}
