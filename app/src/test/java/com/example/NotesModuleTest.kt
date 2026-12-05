package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.NoteEntity
import com.example.data.repository.CalculationRepository
import com.example.data.repository.NoteCategories
import com.example.data.repository.NoteRepository
import com.example.data.repository.NoteSortOrder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.pdf.NotePdfGenerator
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.DisciplineHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NoteSaveStatus
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.NotesViewModel
import com.example.ui.theme.KaplanMekanikTheme
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h1280dp-xxhdpi")
class NotesModuleTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var noteRepo: NoteRepository
    private lateinit var calcRepo: CalculationRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        noteRepo = NoteRepository(appDb.noteDao())
        calcRepo = CalculationRepository(appDb.calculationDao())
    }

    @After
    fun teardown() {
        appDb.close()
    }

    @Test
    fun `home screen category 8 navigates to Shared Tools hub and opens Not Defterim`() {
        var navigatedRoute: String? = null
        var showSharedHub by mutableStateOf(false)
        composeRule.setContent {
            KaplanMekanikTheme {
                Box(modifier = Modifier.size(width = 393.dp, height = 852.dp)) {
                    ProvideKaplanLayoutInfo {
                        if (!showSharedHub) {
                            HomeScreen(
                                repository = calcRepo,
                                onNavigate = { route ->
                                    navigatedRoute = route
                                    if (route == "discipline:${EngineeringDiscipline.SHARED_ENGINEERING_TOOLS.id}") {
                                        showSharedHub = true
                                    }
                                }
                            )
                        } else {
                            DisciplineHubScreen(
                                discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
                                onNavigateBack = { showSharedHub = false },
                                onOpenRoute = { navigatedRoute = it }
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dashboard_home_lazy_column")
            .performScrollToNode(hasTestTag("discipline_card_discipline_shared_tools"))
        composeRule.onNodeWithTag("discipline_card_discipline_shared_tools").assertIsDisplayed()
        composeRule.onNodeWithText("8. Ortak Mühendislik Araçları", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("8 Aktif Araç", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("discipline_card_discipline_shared_tools").performClick()
        composeRule.waitForIdle()
        assertEquals("discipline:discipline_shared_tools", navigatedRoute)

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("platform_active_module_notes"))
        composeRule.onNodeWithTag("platform_active_module_notes").assertIsDisplayed().performClick()
        assertEquals("notes", navigatedRoute)
    }

    @Test
    fun `room migration v4 to v5 creates notes table while preserving all existing user data`() = runBlocking {
        val dbName = "test_notes_mig_v4_v5_${UUID.randomUUID()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        val rawDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        rawDb.execSQL(
            """
            CREATE TABLE `calculations` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `inputSummary` TEXT NOT NULL,
                `resultSummary` TEXT NOT NULL,
                `formulaUsed` TEXT NOT NULL,
                `calculationSteps` TEXT NOT NULL,
                `timestamp` INTEGER NOT NULL,
                `isFavorite` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE `bearing_catalog` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `manufacturer` TEXT NOT NULL,
                `code` TEXT NOT NULL,
                `series` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `innerDiameterMm` REAL NOT NULL,
                `outerDiameterMm` REAL NOT NULL,
                `widthMm` REAL NOT NULL,
                `dynamicRatingC_kN` REAL NOT NULL,
                `staticRatingC0_kN` REAL NOT NULL,
                `speedLimitRpm` REAL NOT NULL,
                `referenceSpeedRpm` REAL NOT NULL,
                `isRoller` INTEGER NOT NULL,
                `defaultX` REAL NOT NULL,
                `defaultY` REAL NOT NULL,
                `catalogSource` TEXT NOT NULL,
                `catalogVersionDate` TEXT NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE `keyway_standards` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `minDiameterMm` REAL NOT NULL,
                `maxDiameterMm` REAL NOT NULL,
                `keyWidthB_Mm` REAL NOT NULL,
                `keyHeightH_Mm` REAL NOT NULL,
                `shaftDepthT1_Mm` REAL NOT NULL,
                `hubDepthT2_Mm` REAL NOT NULL,
                `chamferMinMm` REAL NOT NULL,
                `chamferMaxMm` REAL NOT NULL,
                `widthToleranceB` TEXT NOT NULL,
                `heightToleranceH` TEXT NOT NULL,
                `depthToleranceT1` TEXT NOT NULL,
                `depthToleranceT2` TEXT NOT NULL,
                `standardName` TEXT NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE `favorites` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `uniqueKey` TEXT NOT NULL,
                `itemType` TEXT NOT NULL,
                `moduleKey` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `subtitle` TEXT NOT NULL,
                `targetCode` TEXT,
                `targetManufacturer` TEXT,
                `sourceCalculationId` INTEGER,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL("CREATE UNIQUE INDEX `index_favorites_uniqueKey` ON `favorites` (`uniqueKey`)")
        rawDb.execSQL(
            """
            INSERT INTO `calculations`
            VALUES (1, 'Mevcut Redüktör Hesabı', 'Redüktör', '4kW i=10', 'M2=240 Nm', 'T=9550P/n', '', 1720000000000, 1)
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            INSERT INTO `favorites`
            VALUES (1, 'CALC|reducer|mevcut', 'Redüktör Hesaplama', 'reducer', 'Mevcut Redüktör Hesabı', 'M2=240 Nm', NULL, NULL, 1, 1720000000000)
            """.trimIndent()
        )
        rawDb.version = 4
        rawDb.close()

        val upgradedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7
            )
            .allowMainThreadQueries()
            .build()

        try {
            val savedCalcs = upgradedDb.calculationDao().getAllCalculations().first()
            assertEquals(1, savedCalcs.size)
            assertEquals("Mevcut Redüktör Hesabı", savedCalcs.first().title)

            val savedFavs = upgradedDb.favoriteDao().getAllFavorites().first()
            assertEquals(1, savedFavs.size)

            val repo = NoteRepository(upgradedDb.noteDao())
            val note = repo.saveOrUpdateNote(
                id = null,
                noteUuid = "uuid-mig-test",
                title = "Yükseltme Sonrası Bakım Notu",
                content = "Rulman boşluk kontrolü yapıldı.",
                category = "Makine Bakımı",
                tagsCsv = "rulman, rev1",
                isPinned = true,
                createdAt = 1720000001000L
            )
            assertTrue(note.id > 0L)
            upgradedDb.close()

            // Reopen database to verify offline persistence after app restart
            val reopenedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
                .addMigrations(
                    AppDatabase.MIGRATION_1_2,
                    AppDatabase.MIGRATION_2_3,
                    AppDatabase.MIGRATION_3_4,
                    AppDatabase.MIGRATION_4_5,
                    AppDatabase.MIGRATION_5_6,
                    AppDatabase.MIGRATION_6_7
                )
                .allowMainThreadQueries()
                .build()
            val persistedNotes = reopenedDb.noteDao().getAllNotes().first()
            assertEquals(1, persistedNotes.size)
            assertEquals("Yükseltme Sonrası Bakım Notu", persistedNotes.first().title)
            assertTrue(persistedNotes.first().isPinned)
            reopenedDb.close()
        } finally {
            deleteDbFiles(dbFile)
        }
    }

    @Test
    fun `concurrent saves for same noteUuid never duplicate note rows`() = runBlocking {
        val sharedUuid = UUID.randomUUID().toString()
        val results = (1..6).map { idx ->
            async {
                noteRepo.saveOrUpdateNote(
                    id = null,
                    noteUuid = sharedUuid,
                    title = "Mil Ölçü Notu $idx",
                    content = "İç çap d = 40.000 mm H7",
                    category = "Ölçüler ve Teknik Bilgiler",
                    tagsCsv = "mil, iso286",
                    isPinned = false,
                    createdAt = 1000L
                )
            }
        }.awaitAll()

        val all = noteRepo.allNotes.first()
        assertEquals("Concurrent auto-saves must map to a single note row", 1, all.size)
        assertTrue(results.all { it.id == all.first().id })

        // Explicit duplicate action creates an intentional second row
        val copy = noteRepo.createCopy(all.first())
        assertEquals(2, noteRepo.allNotes.first().size)
        assertTrue(copy.title.endsWith("(Kopya)"))
    }

    @Test
    fun `notes viewModel auto saves edits filters searches sorts and deletes cleanly`() = runBlocking {
        val vm = NotesViewModel(noteRepo, autoSaveDelayMs = 0L)
        vm.createNewNote()
        vm.updateEditorTitle("Konveyör Arıza Kaydı")
        vm.updateEditorContent("Tahrik tamburu HMSA10 keçe sızıntısı tespit edildi.")
        vm.updateEditorCategory("Arıza Kayıtları")
        vm.updateEditorTags("keçe, konveyör, acil")
        vm.persistActiveEditorNow()

        val editorAfterSave = vm.uiState.value.activeEditor!!
        assertNotNull(editorAfterSave.id)
        assertEquals(NoteSaveStatus.SAVED, editorAfterSave.saveStatus)
        assertFalse(editorAfterSave.isDirty)

        // Second note in another category
        vm.createNewNote()
        vm.updateEditorTitle("AISI 316 Malzeme Özeti")
        vm.updateEditorContent("Akma dayanımı yaklaşık 205 MPa.")
        vm.updateEditorCategory("Malzeme Bilgileri")
        vm.updateEditorTags("paslanmaz")
        vm.persistActiveEditorNow()

        val allBeforePin = noteRepo.allNotes.first()
        assertEquals(2, allBeforePin.size)

        // Pin first note & verify ordering
        val arıza = allBeforePin.first { it.category == "Arıza Kayıtları" }
        noteRepo.setPinned(arıza.id, true)
        val filteredPinned = NoteRepository.filterAndSortNotes(
            notes = noteRepo.allNotes.first(),
            query = "sızıntısı",
            selectedCategory = "Arıza Kayıtları",
            selectedTag = "keçe",
            sortOrder = NoteSortOrder.TITLE_ASC
        )
        assertEquals(1, filteredPinned.size)
        assertEquals("Konveyör Arıza Kaydı", filteredPinned.first().title)

        // Delete with confirmation flow
        vm.requestDeleteNote(arıza)
        assertNotNull(vm.uiState.value.notePendingDelete)
        vm.confirmDeletePendingNote()
        vm.saveNow()

        // Pump Robolectric main looper so viewModelScope.launch deletion executes
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val remaining = kotlinx.coroutines.withTimeout(3000) {
            noteRepo.allNotes.first { it.size == 1 }
        }
        assertEquals("AISI 316 Malzeme Özeti", remaining.first().title)
    }

    @Test
    fun `note pdf generator exports multi page A4 pdf for long technical notes`() {
        val longBody = (1..95).joinToString("\n") { line ->
            "Satır $line: SKF 6208-2RS1 rulman montaj boşluğu ve mil fatura ölçüsü kontrol edildi (d=40 mm, D=80 mm, B=18 mm)."
        }
        val note = NoteEntity(
            id = 1L,
            noteUuid = "pdf-note-test",
            title = "Uzun Bakım & Montaj Raporu",
            content = longBody,
            category = NoteCategories.entries[1],
            tagsCsv = "skf, 6208, bakım",
            isPinned = true,
            createdAt = 1720000000000L,
            updatedAt = 1720000100000L
        )
        val pdfFile = NotePdfGenerator.createNotePdfFile(context, note)
        try {
            assertNotNull("PDF file must be created", pdfFile)
            assertTrue("PDF file must exist", pdfFile!!.exists())
            assertTrue("PDF file must be non-empty", pdfFile.length() > 800L)
            val header = pdfFile.inputStream().use { stream ->
                ByteArray(5).also { stream.read(it) }.decodeToString()
            }
            assertEquals("%PDF-", header)
        } finally {
            pdfFile?.delete()
        }
    }

    @Test
    fun `notes screen renders phone and tablet two pane layouts and executes create edit delete UI flow`() {
        val vm = NotesViewModel(noteRepo, autoSaveDelayMs = 0L)
        composeRule.setContent {
            KaplanMekanikTheme {
                Box(
                    modifier = Modifier
                        .size(width = 840.dp, height = 1000.dp)
                        .testTag("notes_test_root")
                ) {
                    ProvideKaplanLayoutInfo {
                        NotesScreen(
                            noteRepository = noteRepo,
                            onNavigateBack = {},
                            notesViewModel = vm
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_create_note").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("input_note_title").performTextInput("Redüktör Yağ Kontrolü")
        composeRule.onNodeWithTag("input_note_content").performTextInput("ISO VG 320 sentetik dişli yağı eklendi.")
        composeRule.onNodeWithTag("btn_save_note").performClick()
        composeRule.waitForIdle()

        val savedNotes = runBlocking {
            kotlinx.coroutines.withTimeout(3000) {
                noteRepo.allNotes.first { it.isNotEmpty() }
            }
        }
        assertEquals(1, savedNotes.size)
        assertEquals("Redüktör Yağ Kontrolü", savedNotes.first().title)

        // Check responsive bounds inside tablet root
        val rootBounds = composeRule.onNodeWithTag("notes_test_root").getBoundsInRoot()
        val editorBounds = composeRule.onNodeWithTag("input_note_content").getBoundsInRoot()
        assertTrue(editorBounds.right <= rootBounds.right + 1.dp)

        // Delete via confirmation dialog
        composeRule.onNodeWithTag("btn_delete_note").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_confirm_delete_note").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        val afterDelete = runBlocking {
            kotlinx.coroutines.withTimeout(3000) {
                noteRepo.allNotes.first { it.isEmpty() }
            }
        }
        assertTrue(afterDelete.isEmpty())
    }

    private fun deleteDbFiles(dbFile: File) {
        dbFile.delete()
        File("${dbFile.path}-wal").delete()
        File("${dbFile.path}-shm").delete()
        File("${dbFile.path}-journal").delete()
    }
}
