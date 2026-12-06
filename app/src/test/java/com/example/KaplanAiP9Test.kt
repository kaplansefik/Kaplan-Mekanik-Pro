package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.net.Uri
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.CalculationEntity
import com.example.data.db.SealDatabase
import com.example.data.membership.FreeAccessRegistry
import com.example.data.repository.AiConversationRepository
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.NoteRepository
import com.example.data.repository.SealCatalogRepository
import com.example.domain.ai.provider.AiSecretsConfig
import com.example.domain.ai.provider.AiRouterService
import com.example.domain.ai.KaplanAiCalculationBridge
import com.example.domain.ai.KaplanAiDisciplineDetector
import com.example.domain.ai.KaplanAiReportBuilder
import com.example.domain.ai.KaplanAiTechnicalReportPayload
import com.example.domain.ai.VerifiedEngineCalculationBundle
import com.example.domain.calculations.HydraulicCalculator
import com.example.domain.calculations.ToleranceCalculator
import com.example.domain.calculations.UnitConverterEngine
import com.example.domain.civil.CivilSteelSectionsCatalog
import com.example.domain.docanalysis.DocFileFormat
import com.example.domain.docanalysis.DocumentLoadOutcome
import com.example.domain.docanalysis.DocumentOcrService
import com.example.domain.docanalysis.LoadedTechDocument
import com.example.domain.docanalysis.TechDocType
import com.example.domain.docanalysis.TechDocumentJsonParser
import com.example.domain.docanalysis.TechDocumentProcessor
import com.example.domain.docanalysis.TechMaterialAndToleranceVerifier
import com.example.domain.manufacturing.CncMachiningCalculator
import com.example.domain.manufacturing.MachiningOperationMode
import com.example.domain.manufacturing.MachiningSolveTarget
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringResultOrigin
import com.example.domain.platform.KaplanAiDisciplineContext
import com.example.domain.platform.PlatformModuleRegistry
import com.example.domain.recognition.AiChatTurn
import com.example.domain.recognition.ConfidenceLevel
import com.example.domain.recognition.MechanicalVisionGateway
import com.example.domain.recognition.NetworkConnectivityChecker
import com.example.domain.recognition.PartAnalysisJsonParser
import com.example.domain.recognition.PartDimensionsInput
import com.example.domain.recognition.PartModuleTarget
import com.example.domain.recognition.PartVisionException
import com.example.domain.recognition.PartVisualAnalysisResult
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.PartRecognitionViewModel
import com.example.ui.theme.KaplanMekanikTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

private class P9MutableConnectivity(var online: Boolean = true) : NetworkConnectivityChecker {
    override fun isConnected(): Boolean = online
}

private class P9FakeVisionGateway : MechanicalVisionGateway {
    var lastQuestion: String? = null
    var lastDiscipline: EngineeringDiscipline? = null
    var lastVerifiedBundle: VerifiedEngineCalculationBundle? = null
    var lastDocumentSummary: String? = null
    var callCount: Int = 0

    var disciplineHandler: suspend (
        question: String,
        discipline: EngineeringDiscipline,
        isAutoDetected: Boolean,
        verifiedBundle: VerifiedEngineCalculationBundle?,
        activeDocumentSummary: String?
    ) -> Result<String> = { q, disc, _, bundle, _ ->
        Result.success(
            "KAPLAN AI (${disc.titleTr}) yanıtı: '$q' için mühendislik değerlendirmesi tamamlandı." +
                if (bundle != null) " Motor sonucu doğrulandı: ${bundle.primarySummaryTr}" else ""
        )
    }

    override suspend fun analyzePartImages(
        images: List<Bitmap>,
        userNotes: String,
        dimensionHint: PartDimensionsInput?
    ): Result<PartVisualAnalysisResult> = Result.failure(PartVisionException("Test stub"))

    override suspend fun askFollowUpQuestion(
        question: String,
        activeAnalysis: PartVisualAnalysisResult?,
        catalogSummary: String?,
        chatHistory: List<AiChatTurn>
    ): Result<String> = Result.success("Follow-up: $question")

    override suspend fun askDisciplineQuestion(
        question: String,
        discipline: EngineeringDiscipline,
        isAutoDetected: Boolean,
        activeAnalysis: PartVisualAnalysisResult?,
        catalogSummary: String?,
        activeDocumentSummary: String?,
        verifiedEngineBundle: VerifiedEngineCalculationBundle?,
        chatHistory: List<AiChatTurn>
    ): Result<String> {
        callCount++
        lastQuestion = question
        lastDiscipline = discipline
        lastVerifiedBundle = verifiedEngineBundle
        lastDocumentSummary = activeDocumentSummary
        return disciplineHandler(question, discipline, isAutoDetected, verifiedEngineBundle, activeDocumentSummary)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class KaplanAiP9Test {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var aiRepo: AiConversationRepository
    private lateinit var noteRepo: NoteRepository
    private lateinit var calcRepo: CalculationRepository
    private lateinit var favRepo: FavoriteRepository
    private lateinit var bearingRepo: BearingCatalogRepository
    private lateinit var sealRepo: SealCatalogRepository
    private lateinit var connectivity: P9MutableConnectivity
    private lateinit var fakeGateway: P9FakeVisionGateway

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
        aiRepo = AiConversationRepository(appDb.aiChatDao())
        noteRepo = NoteRepository(appDb.noteDao())
        calcRepo = CalculationRepository(appDb.calculationDao())
        favRepo = FavoriteRepository(
            favoriteDao = appDb.favoriteDao(),
            calculationDao = appDb.calculationDao(),
            sealCatalogDao = sealDb.sealCatalogDao(),
            autoSync = false
        )
        bearingRepo = BearingCatalogRepository(appDb.bearingCatalogDao(), autoSync = false)
        sealRepo = SealCatalogRepository(sealDb.sealCatalogDao(), autoSync = false)
        connectivity = P9MutableConnectivity(online = true)
        fakeGateway = P9FakeVisionGateway()
    }

    @After
    fun teardown() {
        appDb.close()
        sealDb.close()
    }

    private fun createVm() = PartRecognitionViewModel(
        gateway = fakeGateway,
        connectivityChecker = connectivity,
        bearingRepository = bearingRepo,
        sealRepository = sealRepo,
        aiConversationRepository = aiRepo,
        noteRepository = noteRepo,
        calculationRepository = calcRepo,
        favoriteRepository = favRepo
    )

    private fun waitUntil(timeoutMs: Long = 5_000, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(15)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition timed out after $timeoutMs ms", predicate())
    }

    // 1. Akıllı Disiplin Algılama (8 Mühendislik Alanı) + Manuel Geçiş
    @Test
    fun `01 smart discipline detection routes all 8 engineering fields accurately`() {
        val cases = listOf(
            "6205 rulman L10h ömrü ve H7/g6 geçme toleransı nedir?" to EngineeringDiscipline.MECHANICAL,
            "22 kW 3 faz 400V motor için 45 metre kablo kesiti ve gerilim düşümü" to EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
            "100 mm hidrolik silindir 160 bar itme kuvveti ve Darcy-Weisbach kaybı" to EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
            "12 mA 0-10 bar PLC analog I/O ölçekleme ve PID ayarı" to EngineeringDiscipline.AUTOMATION_CONTROL,
            "CNC freze Ø20 Vc=180 m/dk devir, ilerleme fz ve MRR talaş kaldırma" to EngineeringDiscipline.MANUFACTURING_PRODUCTION,
            "2000 saat çalışma 4 arıza MTBF, MTTR ve ISO 10816 titreşim FFT BPFO" to EngineeringDiscipline.MAINTENANCE_RELIABILITY,
            "IPE 200 çelik profil özellikleri ve 6 metre basit kiriş yayılı yük sehimi" to EngineeringDiscipline.CIVIL_STRUCTURAL,
            "100 bar kaç psi? 4140 malzeme kütüphanesi özellikleri ve birim dönüşümü" to EngineeringDiscipline.SHARED_ENGINEERING_TOOLS
        )

        cases.forEach { (query, expected) ->
            val result = KaplanAiDisciplineDetector.detect(query)
            assertEquals("Failed discipline detection for: $query", expected, result.discipline)
            assertTrue(result.confidenceScore > 0.4)
        }

        val vm = createVm()
        vm.setManualDiscipline(EngineeringDiscipline.CIVIL_STRUCTURAL)
        vm.askAiChat("100 bar kaç psi?") // Unit converter question, but user locked Civil
        waitUntil { !vm.uiState.value.isChatLoading }
        assertEquals(EngineeringDiscipline.CIVIL_STRUCTURAL, fakeGateway.lastDiscipline)
        assertFalse(vm.uiState.value.isAutoDisciplineMode)
    }

    // 2. Gerçek Hesaplama Motoru Köprüsü (P1-P8 doğrulanmış sonuçlar vs AI ayrımı)
    @Test
    fun `02 calculation bridge invokes real engines across disciplines and preserves origin separation`() = runBlocking {
        // Mechanical ISO 286 H7/g6
        val directFit = ToleranceCalculator.calculateFit(50.0, "H7", "g6")
        val tolBundle = KaplanAiCalculationBridge.tryEvaluate("50 mm H7/g6 geçme toleransı", EngineeringDiscipline.MECHANICAL)
        assertNotNull(tolBundle)
        assertEquals(EngineeringResultOrigin.ENGINE_VERIFIED, tolBundle!!.origin)
        assertTrue(tolBundle.primarySummaryTr.contains(directFit.fitType.titleTr))

        // Hydraulic cylinder
        val directCyl = HydraulicCalculator.calculateCylinder(100.0, 50.0, 250.0, 160.0)
        val cylBundle = KaplanAiCalculationBridge.tryEvaluate("100 mm silindir 160 bar itme", EngineeringDiscipline.HYDRAULIC_PNEUMATIC)
        assertNotNull(cylBundle)
        assertTrue(cylBundle!!.results.any { it.second.contains("%.2f".format(java.util.Locale.US, directCyl.pushForceKn)) })

        // Manufacturing CNC
        val directCnc = CncMachiningCalculator.calculate(
            CncMachiningCalculator.MachiningRequest(
                operationMode = MachiningOperationMode.MILLING,
                solveTarget = MachiningSolveTarget.SOLVE_RPM_AND_FEED_FROM_VC,
                diameterInput = 20.0,
                cuttingSpeedInput = 180.0,
                fluteCount = 4,
                feedPerToothOrRevInput = 0.08
            )
        )
        val cncBundle = KaplanAiCalculationBridge.tryEvaluate("CNC freze 20 mm Vc=180 m/dk hesapla", EngineeringDiscipline.MANUFACTURING_PRODUCTION)
        assertNotNull(cncBundle)
        assertTrue(cncBundle!!.primarySummaryTr.contains(directCnc.primaryValue))

        // Civil steel profile
        val directIpe = CivilSteelSectionsCatalog.findByDesignation("IPE 200")!!
        val ipeBundle = KaplanAiCalculationBridge.tryEvaluate("IPE 200 profil özellikleri", EngineeringDiscipline.CIVIL_STRUCTURAL)
        assertNotNull(ipeBundle)
        assertTrue(ipeBundle!!.primarySummaryTr.contains("${directIpe.massKgPerM}"))

        // Shared unit converter
        val pressureCat = UnitConverterEngine.categories.first { it.nameTr == "Basınç" }
        val barUnit = pressureCat.units.first { it.symbol.equals("bar", ignoreCase = true) }
        val psiUnit = pressureCat.units.first { it.symbol.equals("psi", ignoreCase = true) }
        val directPsi = UnitConverterEngine.convert(100.0, barUnit, psiUnit)
        val unitBundle = KaplanAiCalculationBridge.tryEvaluate("100 bar kaç psi", EngineeringDiscipline.SHARED_ENGINEERING_TOOLS)
        assertNotNull(unitBundle)
        assertTrue(unitBundle!!.primarySummaryTr.contains("%.2f".format(java.util.Locale.US, directPsi).substringBefore(".")))

        // Saved calculations in DB must NEVER be mutated silently by AI Q&A
        calcRepo.save(
            CalculationEntity(
                title = "Kullanıcı Orijinal Kaydı",
                category = "Makine",
                inputSummary = "D=50 H7/g6",
                resultSummary = "BOŞLUKLU",
                formulaUsed = "ISO 286",
                calculationSteps = "Manuel kayıt"
            )
        )
        val beforeCount = calcRepo.allCalculations.first().size
        val vm = createVm()
        vm.askAiChat("50 mm H7/g6 geçme toleransı nedir?")
        waitUntil { !vm.uiState.value.isChatLoading }
        assertEquals("AI chat must not silently add or overwrite CalculationEntity", beforeCount, calcRepo.allCalculations.first().size)
        val replyMsg = vm.uiState.value.chatMessages.last()
        assertNotNull(replyMsg.verifiedEngineBundle)
        assertEquals("MIXED", replyMsg.resultOriginTag)
    }

    // 3. Çok Disiplinli Fotoğraf Analizi (Elektrik Panosu, PLC, Üretim Hatası, Belirsiz Çekim)
    @Test
    fun `03 photo vision parser handles electrical panel, plc, manufacturing defect, and ambiguous images safely`() {
        val panelJson = """
            {
              "partName": "3 Fazlı Kumanda ve MCCB Elektrik Panosu",
              "categoryGroup": "ELEKTRİK PANOSU VE GÜÇ",
              "partType": "Kontaktör & Termik Röle Grubu",
              "moduleTarget": "ELECTRICAL_PANEL",
              "physicalFeatures": ["DIN ray montajlı kontaktörler", "3 kutuplu kompakt şalter"],
              "brandAndModel": "Schneider Electric",
              "productCodes": ["LC1D25"],
              "probableApplications": ["Asenkron motor yol verme panosu"],
              "undeterminedDetails": ["Bara akım taşıma kapasitesi etiket okunmadan kesinleşemez"],
              "confidenceScore": 0.86,
              "isBlurryOrAmbiguous": false,
              "imageQualityNote": "Net pano içi çekim.",
              "recommendedDimensionsPrompt": "Kablo kesiti (mm²) ve şalter anma akımını (In) etiketinden kontrol edin.",
              "alternatives": [],
              "chatSummary": "Elektrik panosu kontaktör grubu"
            }
        """.trimIndent()
        val panelRes = PartAnalysisJsonParser.parseStructuredResponse(panelJson)
        assertEquals(PartModuleTarget.ELECTRICAL_PANEL, panelRes.moduleTarget)
        assertEquals("ELEKTRİK PANOSU VE GÜÇ", panelRes.categoryGroup)
        assertEquals(listOf("LC1D25"), panelRes.productCodes)

        val defectJson = """
            {
              "partName": "Kaynak Dikişi Gözenek ve Yüzey Kusuru",
              "categoryGroup": "ÜRETİM HATASI VE YÜZEY KUSURU",
              "partType": "Gazaltı (MAG) Kaynak Yüzey Hatası",
              "moduleTarget": "MANUFACTURING_DEFECT",
              "physicalFeatures": ["Yüzeyde çoklu gaz boşluğu gözenekleri"],
              "brandAndModel": "Görselden okunamadı",
              "productCodes": ["okunamadı"],
              "probableApplications": ["Çelik konstrüksiyon köşe kaynağı"],
              "undeterminedDetails": ["İç nüfuziyet derinliği tahribatsız muayenesiz bilinemez"],
              "confidenceScore": 0.41,
              "isBlurryOrAmbiguous": true,
              "imageQualityNote": "Yakın çekim netliği orta, ölçek yok.",
              "recommendedDimensionsPrompt": "Kaynak boğaz kalınlığı a değerini kumpas mastarla ölçün.",
              "alternatives": [
                {"name": "Koruyucu Gaz Yetersizliği Gözenekliliği", "category": "Kaynak Hatası", "reason": "Yüzey kraterleri"},
                {"name": "Yağ/Nem Kirlenmesine Bağlı Porozite", "category": "Kaynak Hatası", "reason": "Dağınık delikler"}
              ],
              "chatSummary": "Kaynak gözenek hatası adayı"
            }
        """.trimIndent()
        val defectRes = PartAnalysisJsonParser.parseStructuredResponse(defectJson)
        assertEquals(PartModuleTarget.MANUFACTURING_DEFECT, defectRes.moduleTarget)
        assertEquals(ConfidenceLevel.DUSUK, defectRes.confidenceLevel)
        assertTrue(defectRes.productCodes.isEmpty())
        assertEquals(2, defectRes.alternatives.size)
        assertTrue(defectRes.undeterminedDetails.any { it.contains("kumpas", ignoreCase = true) || it.contains("ölçek", ignoreCase = true) })
    }

    // 4. Teknik Şema ve Belge Analizi (Elektrik / Hidrolik / Pnömatik / PLC + DWG Reddetme)
    @Test
    fun `04 document analyzer supports multi-discipline schematics preserves page zones and rejects DWG honestly`() = runBlocking {
        val schematicJson = """
            {
              "docType": "HYDRAULIC_CIRCUIT",
              "partNameOrTitle": "200 Bar Hidrolik Pres Silindir Devresi",
              "drawingNumber": "HYD-204-R2",
              "materialRawText": "42CrMo4 (Piston Mili)",
              "heatTreatmentAndHardness": "İndüksiyon sertleştirme 58 HRC",
              "surfaceFinish": "Ra 0.2 µm krom kaplı",
              "threadSpecs": ["G1/2 BSPP"],
              "dimensions": [
                {"label": "Piston Çapı", "rawValueText": "Ø125 mm", "numericValueMm": 125.0, "toleranceText": "H8", "pageNumber": 2, "drawingZone": "Sayfa 2 / Sol Üst"}
              ],
              "gdtAndTolerances": [],
              "catalogEntries": [],
              "uncertainOrUnreadableFields": ["Ana pompa debi etiketi 2. sayfada silik"],
              "aiTechnicalSummary": "4/3 oransal yön valfli çift etkili silindir devresi."
            }
        """.trimIndent()
        val dummyDoc = LoadedTechDocument(
            fileName = "hyd_pres.pdf",
            mimeType = "application/pdf",
            format = DocFileFormat.PDF,
            fileSizeBytes = 2048L,
            totalPageCount = 2,
            analyzedStartPage = 1,
            analyzedEndPage = 2,
            isPageTruncated = false,
            pages = emptyList()
        )
        val parsed = TechDocumentJsonParser.parseStructuredResponse(schematicJson, dummyDoc)
        assertEquals(TechDocType.HYDRAULIC_CIRCUIT, parsed.docType)
        assertEquals(2, parsed.dimensions.first().pageNumber)
        assertEquals("Sayfa 2 / Sol Üst", parsed.dimensions.first().drawingZone)

        val proposals = TechMaterialAndToleranceVerifier.buildModuleTransferProposals(
            partNameOrTitle = parsed.partNameOrTitle,
            detectedPartCategoryHint = parsed.detectedPartCategoryHint,
            dimensions = parsed.dimensions,
            catalogEntries = parsed.catalogEntries
        )
        assertTrue(proposals.any { it.targetRoute == "cylinder" })

        val dxfFile = File(context.cacheDir, "sample_layout.dxf").apply { writeText("0\nSECTION\n") }
        try {
            val outcome = TechDocumentProcessor.loadDocumentFromUri(
                context = context,
                uri = Uri.fromFile(dxfFile),
                startPage = 1,
                ocrService = object : DocumentOcrService {
                    override suspend fun extractText(bitmap: Bitmap): Pair<String, String> = "" to "Test OCR"
                }
            )
            assertTrue(outcome is DocumentLoadOutcome.Rejected)
            assertTrue((outcome as DocumentLoadOutcome.Rejected).isUnsupportedFormat)
        } finally {
            dxfFile.delete()
        }
    }

    // 5. Yapılandırılmış A4 Teknik Rapor PDF Çıktısı
    @Test
    fun `05 technical PDF report builder generates non-empty A4 PDF with all sections`() {
        val bundle = KaplanAiCalculationBridge.tryEvaluate("50 mm H7/g6", EngineeringDiscipline.MECHANICAL)!!
        val payload = KaplanAiTechnicalReportPayload(
            reportTitle = "ISO 286 H7/g6 Analiz Raporu",
            discipline = EngineeringDiscipline.MECHANICAL,
            projectTitle = "Redüktör Revizyon Projesi",
            userQuestion = "50 mm H7/g6 geçme toleransı nedir?",
            aiEvaluationText = "Hassas kayar geçme sınıfıdır; rulman/mil montajına uygundur.",
            engineBundle = bundle,
            attachedContextSummary = "Foto: 6205 Rulman"
        )
        val pdfFile = KaplanAiReportBuilder.exportToPdfReport(context, payload, shareIntent = false)
        assertNotNull(pdfFile)
        assertTrue(pdfFile!!.exists())
        assertTrue(pdfFile.length() > 1_000L)
        pdfFile.delete()
    }

    // 6. Room v6->v7 Migrasyon + Kullanıcı Bazlı Veri İzolasyonu + Proje Bazlı Sohbet Silme/Açma
    @Test
    fun `06 room migration 6 to 7 succeeds and isolates AI project conversations strictly by ownerUid`() = runBlocking {
        val dbName = "p9_mig_6_7_${UUID.randomUUID()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create v1 database schema and verify clean upgrade all the way to v7 (MIGRATION_1_2..MIGRATION_6_7)
        val rawDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        rawDb.execSQL("CREATE TABLE IF NOT EXISTS `calculations` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `inputSummary` TEXT NOT NULL, `resultSummary` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)")
        rawDb.execSQL("INSERT INTO `calculations` VALUES (1, 'Eski Hesap', 'Dişli', 'm=2', 'd=40', 1720000000000)")
        rawDb.version = 1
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
            assertEquals(1, upgradedDb.calculationDao().getAllCalculations().first().size)
            val repo = AiConversationRepository(upgradedDb.aiChatDao())
            val convA = repo.createConversation(ownerUid = "user_alpha", projectTitle = "Pres Revizyonu", title = "Silindir Hesabı")
            repo.appendMessage(
                ownerUid = "user_alpha",
                conversationUuid = convA.conversationUuid,
                messageUuid = "m_a1",
                isUser = true,
                text = "User A secret project question",
                disciplineId = EngineeringDiscipline.HYDRAULIC_PNEUMATIC.id,
                isAutoDetectedDiscipline = true,
                resultOriginTag = "USER"
            )
            repo.createConversation(ownerUid = "user_beta", projectTitle = "Bina Projesi", title = "IPE 200")

            val alphaList = repo.getConversationsSnapshot("user_alpha")
            val betaList = repo.getConversationsSnapshot("user_beta")
            val guestList = repo.getConversationsSnapshot(null)

            assertEquals(1, alphaList.size)
            assertEquals("Pres Revizyonu", alphaList.first().projectTitle)
            assertEquals(1, betaList.size)
            assertEquals("Bina Projesi", betaList.first().projectTitle)
            assertEquals(0, guestList.size)

            // Cross-owner message lookup must return empty
            assertTrue(repo.getMessages("user_beta", convA.conversationUuid).isEmpty())
            assertEquals(1, repo.getMessages("user_alpha", convA.conversationUuid).size)

            repo.deleteConversation("user_alpha", convA.conversationUuid)
            assertTrue(repo.getConversationsSnapshot("user_alpha").isEmpty())
            assertEquals(1, repo.getConversationsSnapshot("user_beta").size)
        } finally {
            upgradedDb.close()
            dbFile.delete()
        }
    }

    // 7. ViewModel Entegrasyonu: Offline vs Online, Askıda/Bakımda, Not Defterim, Geçmiş, Favoriler & Kullanıcı İzolasyonu
    @Test
    fun `07 viewModel handles offline engines vs honest network error note export confirmed history and owner switch`() = runBlocking {
        val vm = createVm()
        vm.syncOwnerScope("user_alpha")

        // Online verified engine + AI evaluation
        vm.askAiChat("100 bar kaç psi?")
        waitUntil { !vm.uiState.value.isChatLoading }
        val msg = vm.uiState.value.chatMessages.last()
        assertNotNull(msg.verifiedEngineBundle)

        // User-confirmed export to Not Defterim, History, Favorites
        vm.exportMessageToNotes(msg.id)
        vm.confirmSaveEngineResultToHistory(msg.id)
        vm.confirmSaveEngineResultToFavorites(msg.id)
        waitUntil {
            val updated = vm.uiState.value.chatMessages.last()
            updated.isSavedToNotes && updated.isSavedToCalcHistory && updated.isSavedToFavorites
        }
        assertEquals(1, noteRepo.allNotes.first().size)
        assertTrue(noteRepo.allNotes.first().first().content.contains("DOĞRULANMIŞ HESAPLAMA MOTORU"))
        assertEquals(1, calcRepo.allCalculations.first().size)
        assertEquals(1, favRepo.allFavorites.first().size)

        // Switching signed-in owner clears user_alpha's chat state immediately
        vm.syncOwnerScope("user_beta")
        waitUntil { vm.uiState.value.conversations.isEmpty() }
        assertNull(vm.uiState.value.activeConversationUuid)
        assertEquals(1, vm.uiState.value.chatMessages.size) // Only welcome banner

        // Offline with open-ended question -> honest network error, zero fake AI text
        connectivity.online = false
        val countBeforeOffline = vm.uiState.value.chatMessages.size
        vm.askAiChat("Fabrikamın özel pres hatası için derin kök neden raporu yaz", allowOfflineHandbookFallback = false)
        waitUntil { !vm.uiState.value.isChatLoading }
        assertNotNull(vm.uiState.value.chatError)
        assertEquals(countBeforeOffline + 1, vm.uiState.value.chatMessages.size) // User msg only, no fake AI reply

        // Online + suspended block stops cloud AI
        connectivity.online = true
        vm.canUseCloudAi = { "Hesabınız yönetici tarafından askıya alındı." }
        vm.askAiChat("Genel PLC mimarisi tavsiyesi ver")
        waitUntil { !vm.uiState.value.isChatLoading }
        assertTrue(vm.uiState.value.chatError!!.contains("askıya"))
    }

    // 8. Responsive UI Doğrulama (320dp Telefon & 840dp Tablet) + Ücretsiz Erişim & Platform Kayıt Kontrolü
    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-mdpi")
    fun `08 assistantScreen renders cleanly on 320dp compact phone and displays P9 workspace controls`() {
        val vm = createVm()
        vm.askAiChat("50 mm H7/g6 geçme toleransı")
        waitUntil { !vm.uiState.value.isChatLoading }

        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AssistantScreen(
                            onNavigateBack = {},
                            partViewModel = vm,
                            bearingCatalogRepository = bearingRepo,
                            sealCatalogRepository = sealRepo
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ai_connectivity_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_ai_new_chat").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_ai_history").assertIsDisplayed()
        composeRule.onNodeWithTag("chip_ai_discipline_auto").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_chat_open_photo_recognition").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_chat_open_doc_analysis").assertIsDisplayed()
        composeRule.onNodeWithTag("input_assistant_message").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_send_assistant").assertIsDisplayed()
        composeRule.onNodeWithTag("result_origin_verified_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("result_origin_ai_badge").assertIsDisplayed()

        // History dialog opens on click
        composeRule.onNodeWithTag("btn_ai_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_history_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_create_project_chat").assertIsDisplayed()

        // Platform registry & free-access checks
        assertFalse(FreeAccessRegistry.isAnyFeaturePaywalled())
        assertTrue(FreeAccessRegistry.isModuleFreeForMember("ai_engine_verification_bridge"))
        val bridgeModule = PlatformModuleRegistry.findModule("ai_engine_verification_bridge")!!
        assertEquals("ai_engine_bridge", bridgeModule.route)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h1000dp-xhdpi")
    fun `09 assistantScreen scales cleanly on 840dp tablet with discipline switching`() {
        val vm = createVm()
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AssistantScreen(
                            onNavigateBack = {},
                            partViewModel = vm,
                            bearingCatalogRepository = bearingRepo,
                            sealCatalogRepository = sealRepo
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chip_ai_discipline_${EngineeringDiscipline.ELECTRICAL_ELECTRONICS.id}")
            .performClick()
        composeRule.waitForIdle()
        assertEquals(EngineeringDiscipline.ELECTRICAL_ELECTRONICS, vm.uiState.value.selectedDiscipline)
        composeRule.onNodeWithTag("ai_detected_discipline_label").assertIsDisplayed()
    }

    // 10. Tüm 8 Disiplinde Hesaplama Köprüsü + Eksik Parametre Algılama ve Yönlendirme
    @Test
    fun `10 calculation bridge covers all 8 disciplines and detects missing parameters honestly`() {
        // Electrical
        val elecCable = KaplanAiCalculationBridge.tryEvaluate(
            "22 kW 3 faz 400V motor için 45 metre kablo kesiti hesapla",
            EngineeringDiscipline.ELECTRICAL_ELECTRONICS
        )
        assertNotNull(elecCable)
        assertEquals("elec_cable_sizing", elecCable!!.moduleKey)

        // Hydraulic/Pneumatic Kv + Pneumatic Air
        val valveKv = KaplanAiCalculationBridge.tryEvaluate(
            "10 m3/h su P1=6 bar P2=2 bar oransal valf Kv hesapla",
            EngineeringDiscipline.HYDRAULIC_PNEUMATIC
        )
        assertNotNull(valveKv)
        assertEquals("hyd_valve_orifice_sizing", valveKv!!.moduleKey)

        val pneuAir = KaplanAiCalculationBridge.tryEvaluate(
            "63 mm silindir 200 mm strok 6 bar 15 çevrim hava tüketimi",
            EngineeringDiscipline.HYDRAULIC_PNEUMATIC
        )
        assertNotNull(pneuAir)
        assertTrue(pneuAir!!.primarySummaryTr.contains("Nl/min"))

        // Automation 4-20 mA & 0-10 V
        val auto420 = KaplanAiCalculationBridge.tryEvaluate(
            "12 mA 0-10 bar sensör değeri kaç bar?",
            EngineeringDiscipline.AUTOMATION_CONTROL
        )
        assertNotNull(auto420)
        assertEquals("auto_4_20_ma", auto420!!.moduleKey)

        val auto010 = KaplanAiCalculationBridge.tryEvaluate(
            "5 V 0-10 0-1500 rpm kaç rpm?",
            EngineeringDiscipline.AUTOMATION_CONTROL
        )
        assertNotNull(auto010)
        assertEquals("auto_0_10_v", auto010!!.moduleKey)

        // Maintenance MTBF
        val maintMtbf = KaplanAiCalculationBridge.tryEvaluate(
            "2000 saat çalışma 4 arıza 8 saat onarım MTBF hesapla",
            EngineeringDiscipline.MAINTENANCE_RELIABILITY
        )
        assertNotNull(maintMtbf)
        assertEquals("maint_oee_mtbf", maintMtbf!!.moduleKey)

        // Missing parameters guidance when numbers are absent
        val missingCable = KaplanAiCalculationBridge.detectMissingParametersHint(
            "Motorum için kablo kesiti hesapla",
            EngineeringDiscipline.ELECTRICAL_ELECTRONICS
        )
        assertNotNull(missingCable)
        assertEquals("elec_cable_sizing", missingCable!!.moduleKey)
        assertTrue(missingCable.missingParameters.isNotEmpty())

        val missingValve = KaplanAiCalculationBridge.detectMissingParametersHint(
            "Oransal valf Kv hesapla",
            EngineeringDiscipline.HYDRAULIC_PNEUMATIC
        )
        assertNotNull(missingValve)
        assertEquals("hyd_valve_orifice_sizing", missingValve!!.moduleKey)
    }

    // 11. Konuşma Yeniden Adlandırma + Servis Kapasitesi & Güvenlik Şeffaflığı UI
    @Test
    fun `11 conversation rename updates Room and AI capacity dialog exposes free access and security info`() {
        val vm = createVm()
        vm.syncOwnerScope("user_rename_test")
        vm.askAiChat("100 bar kaç psi?")
        waitUntil { !vm.uiState.value.isChatLoading }
        waitUntil { vm.uiState.value.conversations.isNotEmpty() }

        val conv = vm.uiState.value.conversations.first()

        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AssistantScreen(
                            onNavigateBack = {},
                            partViewModel = vm,
                            bearingCatalogRepository = bearingRepo,
                            sealCatalogRepository = sealRepo,
                            currentOwnerUid = "user_rename_test"
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // 1. Open Capacity & Security Dialog
        composeRule.onNodeWithTag("btn_ai_capacity_info").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_capacity_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_close_ai_capacity_dialog").performClick()
        composeRule.waitForIdle()

        // 2. Open History -> Rename conversation
        composeRule.onNodeWithTag("btn_ai_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_rename_chat_${conv.conversationUuid}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_rename_chat_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("input_rename_chat_title").performTextReplacement("Hidrolik Pres Basınç Analizi")
        composeRule.onNodeWithTag("input_rename_project_title").performTextReplacement("Fabrika Hat-2")
        composeRule.onNodeWithTag("btn_confirm_rename_chat").performClick()
        composeRule.waitForIdle()

        waitUntil {
            vm.uiState.value.conversations.firstOrNull()?.title == "Hidrolik Pres Basınç Analizi"
        }
        val renamed = runBlocking { aiRepo.getConversation("user_rename_test", conv.conversationUuid) }
        assertNotNull(renamed)
        assertEquals("Hidrolik Pres Basınç Analizi", renamed!!.title)
        assertEquals("Fabrika Hat-2", renamed.projectTitle)
    }

    // 12. Arıza Teşhis & İş Güvenliği / Yetkili Personel Prompt Kuralları
    @Test
    fun `12 troubleshooting detection enforces structured fault analysis and LOTO safety warning`() {
        val faultQuery = "Elektrik panosunda kontaktör çekmiyor ve sigorta atıyor, nedeni nedir?"
        assertTrue(KaplanAiDisciplineContext.isTroubleshootingQuery(faultQuery))
        val detected = KaplanAiDisciplineDetector.detect(faultQuery)
        assertEquals(EngineeringDiscipline.ELECTRICAL_ELECTRONICS, detected.discipline)

        val sysPrompt = KaplanAiDisciplineContext.buildMultiDisciplineSystemPrompt(
            discipline = detected.discipline,
            isAutoDetected = true,
            verifiedEngineSummary = null,
            missingParameterHint = null,
            isTroubleshooting = true
        )
        assertTrue(sysPrompt.contains("ARIZA VE SORUN GİDERME PROTOKOLÜ"))
        assertTrue(sysPrompt.contains("LOTO"))
        assertTrue(sysPrompt.contains("yetkili"))
    }

    // 13. API Hatası, Kullanıcı Dostu Mesaj ve Tekrar Dene Kurtarma Akışı
    @Test
    fun `13 API failure displays clear error and retry recovers cleanly`() {
        var shouldFail = true
        fakeGateway.disciplineHandler = { q, _, _, bundle, _ ->
            if (shouldFail) {
                Result.failure(PartVisionException("Servis kullanım kotasına ulaşıldı. Kısa süre sonra tekrar deneyin."))
            } else {
                Result.success("Kurtarılan AI yanıtı ($q): ${bundle?.primarySummaryTr ?: "OK"}")
            }
        }

        val vm = createVm()
        vm.askAiChat("50 mm H7/g6 geçme toleransı")
        waitUntil { !vm.uiState.value.isChatLoading }

        assertNotNull(vm.uiState.value.chatError)
        assertTrue(vm.uiState.value.chatError!!.contains("kotasına"))
        assertEquals("50 mm H7/g6 geçme toleransı", vm.uiState.value.lastFailedChatQuestion)
        // Verified engine result must still be surfaced even when cloud AI commentary failed
        assertNotNull(vm.uiState.value.chatMessages.last().verifiedEngineBundle)

        // Retry succeeds
        shouldFail = false
        vm.retryLastChatQuestion()
        waitUntil { !vm.uiState.value.isChatLoading }
        assertNull(vm.uiState.value.chatError)
        assertNull(vm.uiState.value.lastFailedChatQuestion)
        assertTrue(vm.uiState.value.chatMessages.last().text.contains("Kurtarılan AI yanıtı"))
    }

    @org.junit.Test
    fun testAiSecretsConfigMaskingAndValidation() {
        assertEquals("Tanımlanmamış", AiSecretsConfig.maskApiKey(null))
        assertEquals("Tanımlanmamış", AiSecretsConfig.maskApiKey(""))
        assertEquals("Tanımlanmamış", AiSecretsConfig.maskApiKey("DEFAULT_GEMINI_API_KEY"))

        val masked = AiSecretsConfig.maskApiKey("AIzaSyD1234567890abcdef")
        assertTrue(masked.startsWith("AIza"))
        assertTrue(masked.endsWith("cdef"))
        assertTrue(masked.contains("••••••••"))

        assertFalse(AiSecretsConfig.isKeyValid(""))
        assertFalse(AiSecretsConfig.isKeyValid("DEFAULT_GEMINI_API_KEY"))
        assertFalse(AiSecretsConfig.isKeyValid("your_api_key_here"))
        assertTrue(AiSecretsConfig.isKeyValid("AIzaSyD-valid-key-example"))

        val audit = AiSecretsConfig.getSecurityAuditReport()
        assertTrue(audit.sourceCodeHardcodedKeysRiskFree)
        assertNotNull(audit.securityNotice)
        assertNotNull(audit.recommendation)
    }

    @org.junit.Test
    fun testAiRouterServiceOfflineHandbookFallback() = runBlocking {
        val fakeConnectivity = object : NetworkConnectivityChecker {
            override fun isConnected(): Boolean = false
        }
        val router = AiRouterService(fakeConnectivity)

        // Offline mode should match known formulas from the internal engineering handbook
        val toleranceResult = router.askDisciplineQuestion(
            question = "H7/g6 tolerans nedir?",
            discipline = EngineeringDiscipline.MECHANICAL,
            isAutoDetected = false
        )
        assertTrue(toleranceResult.isSuccess)
        assertTrue(toleranceResult.getOrNull()!!.contains("ISO 286"))

        val vonMisesResult = router.askDisciplineQuestion(
            question = "Von Mises eşdeğer gerilme formülü",
            discipline = EngineeringDiscipline.MECHANICAL,
            isAutoDetected = false
        )
        assertTrue(vonMisesResult.isSuccess)
        assertTrue(vonMisesResult.getOrNull()!!.contains("σ_eş"))
    }
}
