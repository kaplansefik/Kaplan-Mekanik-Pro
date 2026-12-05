package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.SealDatabase
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.SealCatalogRepository
import com.example.domain.docanalysis.DocFileFormat
import com.example.domain.docanalysis.DocModuleTransferProposal
import com.example.domain.docanalysis.DocumentLoadOutcome
import com.example.domain.docanalysis.DocumentOcrService
import com.example.domain.docanalysis.LoadedTechDocument
import com.example.domain.docanalysis.MaterialVerificationStatus
import com.example.domain.docanalysis.TechDocPageArtifact
import com.example.domain.docanalysis.TechDocumentAnalysisResult
import com.example.domain.docanalysis.TechDocumentJsonParser
import com.example.domain.docanalysis.TechDocumentLimits
import com.example.domain.docanalysis.TechDocumentProcessor
import com.example.domain.docanalysis.TechDocumentUiState
import com.example.domain.docanalysis.TechDocumentVisionGateway
import com.example.domain.docanalysis.TechMaterialAndToleranceVerifier
import com.example.domain.recognition.NetworkConnectivityChecker
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.TechDocumentViewModel
import com.example.ui.theme.KaplanMekanikTheme
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import kotlinx.coroutines.delay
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
import java.io.FileOutputStream

private class DocTestConnectivityChecker(var online: Boolean = true) : NetworkConnectivityChecker {
    override fun isConnected(): Boolean = online
}

private class FakeDocOcrService(
    var ocrResult: Pair<String, String> = "" to "Fake OCR Hazir"
) : DocumentOcrService {
    var callCount: Int = 0
    override suspend fun extractText(bitmap: Bitmap): Pair<String, String> {
        callCount += 1
        return ocrResult
    }
}

private class FakeTechDocVisionGateway : TechDocumentVisionGateway {
    var lastLoadedDoc: LoadedTechDocument? = null
    var handler: suspend (LoadedTechDocument) -> Result<TechDocumentAnalysisResult> = { doc ->
        Result.failure(IllegalStateException("Handler tanimlanmadi: ${doc.fileName}"))
    }

    override suspend fun analyzeDocument(document: LoadedTechDocument): Result<TechDocumentAnalysisResult> {
        lastLoadedDoc = document
        return handler(document)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class TechDocumentAnalysisTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var bearingRepo: BearingCatalogRepository
    private lateinit var sealRepo: SealCatalogRepository
    private lateinit var connectivity: DocTestConnectivityChecker
    private lateinit var fakeOcr: FakeDocOcrService
    private lateinit var fakeGateway: FakeTechDocVisionGateway

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        PDFBoxResourceLoader.init(context)
        appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sealDb = Room.inMemoryDatabaseBuilder(context, SealDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        bearingRepo = BearingCatalogRepository(appDb.bearingCatalogDao())
        sealRepo = SealCatalogRepository(sealDb.sealCatalogDao(), autoSync = false)
        runBlocking {
            bearingRepo.syncVerifiedCatalog()
            sealRepo.syncVerifiedCatalog()
        }
        connectivity = DocTestConnectivityChecker(online = true)
        fakeOcr = FakeDocOcrService()
        fakeGateway = FakeTechDocVisionGateway()
    }

    @After
    fun teardown() {
        TechDocumentProcessor.clearAllTempDocFiles(context)
        appDb.close()
        sealDb.close()
    }

    private fun createViewModel(): TechDocumentViewModel {
        return TechDocumentViewModel(
            gateway = fakeGateway,
            connectivityChecker = connectivity,
            ocrService = fakeOcr,
            bearingRepository = bearingRepo,
            sealRepository = sealRepo
        )
    }

    private fun createTempPdf(fileName: String, pageLines: List<String>): File {
        val dir = File(context.cacheDir, "p5_test_pdfs").apply { mkdirs() }
        val file = File(dir, fileName)
        PDDocument().use { doc ->
            pageLines.forEach { text ->
                val page = PDPage()
                doc.addPage(page)
                PDPageContentStream(doc, page).use { cs ->
                    cs.beginText()
                    cs.setFont(PDType1Font.HELVETICA, 12f)
                    cs.newLineAtOffset(50f, 700f)
                    cs.showText(text)
                    cs.endText()
                }
            }
            doc.save(file)
        }
        return file
    }

    private fun createTempPng(fileName: String, width: Int, height: Int): File {
        val dir = File(context.cacheDir, "p5_test_imgs").apply { mkdirs() }
        val file = File(dir, fileName)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        return file
    }

    private suspend fun waitForCondition(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!predicate()) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (System.currentTimeMillis() - start > timeoutMs) {
                throw AssertionError("Timed out waiting for P5 UI/ViewModel state condition.")
            }
            delay(25)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    private fun scrollLazyColumnToTag(tag: String) {
        composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag(tag))
        composeRule.waitForIdle()
    }

    // 1. Tek sayfalı teknik PDF
    @Test
    fun `01 single page technical PDF extracts embedded text and completes structured analysis`(): Unit = runBlocking {
        val pdfFile = createTempPdf(
            fileName = "tahrik_mili_v2.pdf",
            pageLines = listOf("Cizim No: KMP-1042 Malzeme: C45 Mil Capi d=40 mm L=220 mm")
        )
        val loadOutcome = TechDocumentProcessor.loadPdfFile(
            context = context,
            pdfFile = pdfFile,
            fileName = "tahrik_mili_v2.pdf",
            ocrService = fakeOcr
        )
        assertTrue(loadOutcome is DocumentLoadOutcome.Success)
        val doc = (loadOutcome as DocumentLoadOutcome.Success).document
        assertEquals(1, doc.totalPageCount)
        assertEquals(1, doc.analyzedStartPage)
        assertEquals(1, doc.analyzedEndPage)
        assertFalse(doc.isPageTruncated)
        assertTrue(doc.pages.first().embeddedPdfText.contains("KMP-1042"))

        val singlePageJson = """
            {
              "partNameOrTitle": "Tahrik Mili",
              "drawingNumber": "KMP-1042",
              "docType": "TECHNICAL_DRAWING",
              "detectedPartCategoryHint": "Mil",
              "materialRawText": "C45",
              "heatTreatmentAndHardness": "Normalizasyon",
              "threadSpecs": ["M16x2 - 6g"],
              "dimensions": [
                {"label": "Mil Çapı", "rawValueText": "Ø40", "nominalMm": 40.0, "toleranceText": "h6", "kind": "DIAMETER", "pageNumber": 1, "drawingZone": "Ana Görünüş"},
                {"label": "Toplam Boy", "rawValueText": "220 mm", "nominalMm": 220.0, "toleranceText": "±0.2", "kind": "LENGTH", "pageNumber": 1, "drawingZone": "Ana Görünüş"}
              ],
              "gdtAndTolerances": [],
              "surfaceRoughness": [{"symbolOrRa": "Ra 1.6", "locationNote": "Rulman yatağı", "standardReference": "ISO 1302", "pageNumber": 1, "drawingZone": "Bölge A"}],
              "weldSymbols": [],
              "catalogEntries": [],
              "uncertainOrUnreadableFields": [],
              "aiTechnicalSummary": "Tek sayfalı C45 tahrik mili çizimi incelendi."
            }
        """.trimIndent()

        fakeGateway.handler = { loaded -> Result.success(TechDocumentJsonParser.parseStructuredResponse(singlePageJson, loaded)) }

        val vm = createViewModel()
        vm.setLoadedDocument(doc)
        vm.analyzeCurrentDocument()
        waitForCondition { vm.uiState.value.uiState is TechDocumentUiState.Success }

        val success = vm.uiState.value.uiState as TechDocumentUiState.Success
        assertEquals("Tahrik Mili", success.analysis.partNameOrTitle)
        assertEquals("KMP-1042", success.analysis.drawingNumber)
        assertEquals(1, success.analysis.dimensions.first().pageNumber)
        assertEquals(MaterialVerificationStatus.VERIFIED_IN_LIBRARY, success.analysis.materialVerification?.verificationStatus)
    }

    // 2. Çok sayfalı katalog PDF
    @Test
    fun `02 multi page catalog PDF handles 10 pages safely with 8-page window and start-page pagination`(): Unit = runBlocking {
        val pages = (1..10).map { p -> "KAPLAN Katalog Sayfa $p - SKF 6205 d=25 D=52 B=15" }
        val pdfFile = createTempPdf("rulman_katalog_10s.pdf", pages)

        val window1Outcome = TechDocumentProcessor.loadPdfFile(
            context = context,
            pdfFile = pdfFile,
            fileName = "rulman_katalog_10s.pdf",
            startPage = 1,
            ocrService = fakeOcr
        )
        assertTrue(window1Outcome is DocumentLoadOutcome.Success)
        val doc1 = (window1Outcome as DocumentLoadOutcome.Success).document
        assertEquals(10, doc1.totalPageCount)
        assertEquals(1, doc1.analyzedStartPage)
        assertEquals(8, doc1.analyzedEndPage)
        assertTrue(doc1.isPageTruncated)
        assertEquals(8, doc1.pages.size)

        // Start from page 3 -> covers pages 3..10 cleanly
        val window2Outcome = TechDocumentProcessor.loadPdfFile(
            context = context,
            pdfFile = pdfFile,
            fileName = "rulman_katalog_10s.pdf",
            startPage = 3,
            ocrService = fakeOcr
        )
        val doc2 = (window2Outcome as DocumentLoadOutcome.Success).document
        assertEquals(3, doc2.analyzedStartPage)
        assertEquals(10, doc2.analyzedEndPage)
        assertEquals(8, doc2.pages.size)
        assertTrue(doc2.pages.first().embeddedPdfText.contains("Sayfa 3"))
        assertTrue(doc2.pages.last().embeddedPdfText.contains("Sayfa 10"))

        val parsed = TechDocumentJsonParser.parseStructuredResponse(
            """{"partNameOrTitle": "SKF Rulman Kataloğu", "docType": "MANUFACTURER_CATALOG", "detectedPartCategoryHint": "Rulman", "uncertainOrUnreadableFields": []}""",
            doc2
        )
        assertTrue(parsed.uncertainOrUnreadableFields.any { it.contains("10 sayfa") && it.contains("Sayfa 3–10") })
    }

    // 3. Ölçülendirilmiş mil çizimi
    @Test
    fun `03 dimensioned shaft drawing extracts diameter keyway length and zone provenance`(): Unit = runBlocking {
        val shaftDoc = LoadedTechDocument(
            fileName = "ana_mil_kesit.pdf",
            mimeType = "application/pdf",
            format = DocFileFormat.PDF,
            fileSizeBytes = 140_000L,
            totalPageCount = 1,
            analyzedStartPage = 1,
            analyzedEndPage = 1,
            isPageTruncated = false,
            pages = listOf(
                TechDocPageArtifact(
                    pageNumber = 1,
                    embeddedPdfText = "Ø40 h6 Mil | Kama 12x8x60 DIN 6885 | Boy L=185 mm | M20x2.5",
                    ocrRawText = "",
                    ocrEngineNote = "PDF vektör",
                    bitmap = null,
                    imageWidthPx = 1200,
                    imageHeightPx = 900,
                    isLowResolution = false
                )
            )
        )

        val shaftJson = """
            {
              "partNameOrTitle": "Redüktör Giriş Mili",
              "drawingNumber": "DRW-M40-09",
              "docType": "TECHNICAL_DRAWING",
              "detectedPartCategoryHint": "Mil ve Kama",
              "materialRawText": "42CrMo4",
              "heatTreatmentAndHardness": "Islahlı 28-32 HRC",
              "threadSpecs": ["M20x2.5 - 6g"],
              "dimensions": [
                {"label": "Ana Yataklama Çapı", "rawValueText": "Ø40 mm", "nominalMm": 40.0, "toleranceText": "h6", "kind": "DIAMETER", "pageNumber": 1, "drawingZone": "Ana Görünüş"},
                {"label": "Kama Kanalı", "rawValueText": "12 x 8 x 60 mm", "nominalMm": 60.0, "toleranceText": "N9", "kind": "KEYWAY_SLOT", "pageNumber": 1, "drawingZone": "Kesit A-A"},
                {"label": "Toplam Mil Boyu", "rawValueText": "185 mm", "nominalMm": 185.0, "toleranceText": "±0.1", "kind": "LENGTH", "pageNumber": 1, "drawingZone": "Ana Görünüş"}
              ],
              "gdtAndTolerances": [],
              "surfaceRoughness": [],
              "weldSymbols": [],
              "catalogEntries": [],
              "uncertainOrUnreadableFields": [],
              "aiTechnicalSummary": "40 mm mil ve DIN 6885 kama kanalı ölçüleri doğrulandı."
            }
        """.trimIndent()

        val result = TechDocumentJsonParser.parseStructuredResponse(shaftJson, shaftDoc)
        assertEquals(3, result.dimensions.size)
        assertEquals("Kesit A-A", result.dimensions[1].drawingZone)
        assertTrue(result.threadSpecs.contains("M20x2.5 - 6g"))
        assertTrue(result.moduleProposals.any { it.targetRoute == "keyway" && it.prefillShaftDiameterMm == 40.0 })
        assertTrue(result.moduleProposals.any { it.targetRoute == "mechanics" && it.prefillShaftDiameterMm == 40.0 })
    }

    // 4. Rulman teknik çizimi & Room Katalog eşleştirmesi
    @Test
    fun `04 bearing technical drawing cross-matches SKF bearing code and dimensions in Room catalog`(): Unit = runBlocking {
        val bearingDoc = LoadedTechDocument(
            fileName = "skf_6205_datasheet.pdf",
            mimeType = "application/pdf",
            format = DocFileFormat.PDF,
            fileSizeBytes = 210_000L,
            totalPageCount = 2,
            analyzedStartPage = 1,
            analyzedEndPage = 2,
            isPageTruncated = false,
            pages = listOf(
                TechDocPageArtifact(1, "SKF 6205 Sabit Bilyalı Rulman 25x52x15 C=14.8 kN", "", "PDF", null, 1200, 1400, false)
            )
        )

        val bearingJson = """
            {
              "partNameOrTitle": "SKF 6205 Teknik Datasheet",
              "drawingNumber": "SKF-6205-2RS",
              "docType": "MANUFACTURER_CATALOG",
              "detectedPartCategoryHint": "Rulman",
              "materialRawText": "",
              "heatTreatmentAndHardness": "",
              "threadSpecs": [],
              "dimensions": [
                {"label": "İç Çap d", "rawValueText": "25 mm", "nominalMm": 25.0, "toleranceText": "", "kind": "BORE", "pageNumber": 1, "drawingZone": "Ölçü Tablosu"}
              ],
              "gdtAndTolerances": [],
              "surfaceRoughness": [],
              "weldSymbols": [],
              "catalogEntries": [
                {
                  "partCategory": "Rulman",
                  "productCode": "6205",
                  "manufacturer": "SKF",
                  "innerDiameterMm": 25.0,
                  "outerDiameterMm": 52.0,
                  "widthMm": 15.0,
                  "dimensionsSummary": "25 × 52 × 15 mm",
                  "materialInfo": "100Cr6 Rulman Çeliği",
                  "loadCapacityOrRating": "C=14.8 kN / C0=7.8 kN",
                  "speedLimit": "15000 rpm",
                  "operatingTemp": "-30°C .. +110°C",
                  "pressureLimit": "",
                  "mountingNotes": "Mil geçmesi k5, yuva H7",
                  "pageNumber": 1,
                  "drawingZone": "Katalog Tablosu 1"
                }
              ],
              "uncertainOrUnreadableFields": [],
              "aiTechnicalSummary": "SKF 6205 rulman katalog verileri ayıklandı."
            }
        """.trimIndent()

        fakeGateway.handler = { doc -> Result.success(TechDocumentJsonParser.parseStructuredResponse(bearingJson, doc)) }
        val vm = createViewModel()
        vm.setLoadedDocument(bearingDoc)
        vm.analyzeCurrentDocument()
        waitForCondition { vm.uiState.value.uiState is TechDocumentUiState.Success }

        val success = vm.uiState.value.uiState as TechDocumentUiState.Success
        assertTrue(success.catalogMatches.matchedBearingCodes.any { it.code.contains("6205") })
        assertTrue(success.catalogMatches.matchedBearingDimensions.any { it.bearing.innerDiameterMm == 25.0 && it.bearing.outerDiameterMm == 52.0 })
    }

    // 5. GD&T sembolleri bulunan çizim
    @Test
    fun `05 drawing with GDT symbols maps ISO 1101 and ISO 286 standards and flags uncertain symbols`(): Unit = runBlocking {
        val gdtDoc = LoadedTechDocument(
            fileName = "gdt_mil_yatagi.png",
            mimeType = "image/png",
            format = DocFileFormat.PNG,
            fileSizeBytes = 120_000L,
            totalPageCount = 1,
            analyzedStartPage = 1,
            analyzedEndPage = 1,
            isPageTruncated = false,
            pages = listOf(TechDocPageArtifact(1, "", "○ 0.02 | ⊥ 0.03 A", "OCR", null, 1000, 800, false))
        )

        val gdtJson = """
            {
              "partNameOrTitle": "Yatak Kovanı",
              "drawingNumber": "GDT-501",
              "docType": "TECHNICAL_DRAWING",
              "detectedPartCategoryHint": "Mil Yatağı",
              "materialRawText": "S355J2",
              "gdtAndTolerances": [
                {"characteristic": "Dairesellik", "symbol": "○", "toleranceValueText": "0.02 mm", "datumReferences": "", "meaningExplanation": "Kesit tam daireden 0.02 mm sapamaz.", "standardReference": "", "isUncertainFromImage": false, "pageNumber": 1, "drawingZone": "Ana Görünüş"},
                {"characteristic": "Silindiriklik", "symbol": "⌭", "toleranceValueText": "0.015 mm", "datumReferences": "", "meaningExplanation": "", "standardReference": "", "isUncertainFromImage": false, "pageNumber": 1, "drawingZone": "Ana Görünüş"},
                {"characteristic": "Diklik", "symbol": "⊥", "toleranceValueText": "0.03 mm", "datumReferences": "A", "meaningExplanation": "", "standardReference": "", "isUncertainFromImage": false, "pageNumber": 1, "drawingZone": "Flanş Yüzeyi"},
                {"characteristic": "Salgı", "symbol": "↗", "toleranceValueText": "0.04 mm?", "datumReferences": "A-B", "meaningExplanation": "", "standardReference": "", "isUncertainFromImage": true, "pageNumber": 1, "drawingZone": "Sağ Kenar"},
                {"characteristic": "Geçme / Boyutsal Tolerans", "symbol": "Ø", "toleranceValueText": "45 H7/g6", "datumReferences": "", "meaningExplanation": "", "standardReference": "", "isUncertainFromImage": false, "pageNumber": 1, "drawingZone": "Yatak Deliği"}
              ],
              "uncertainOrUnreadableFields": ["Sağ kenar salgı toleransı değeri net okunamadı (0.04?)"],
              "aiTechnicalSummary": "GD&T ve geçme toleransları ISO 1101 ve ISO 286 kapsamındadır."
            }
        """.trimIndent()

        val result = TechDocumentJsonParser.parseStructuredResponse(gdtJson, gdtDoc)
        assertEquals(5, result.gdtAndTolerances.size)
        assertTrue(result.gdtAndTolerances[0].standardReference.contains("ISO 1101"))
        assertTrue(result.gdtAndTolerances[1].meaningExplanation.contains("Silindiriklik"))
        assertTrue(result.gdtAndTolerances[3].isUncertainFromImage)
        assertTrue(result.gdtAndTolerances[4].standardReference.contains("ISO 286"))
    }

    // 6. Malzeme bilgisi bulunan teknik resim + bilinmeyen malzeme davranışı
    @Test
    fun `06 material verification matches MaterialRepository alloys and refuses inventing unknown alloy data`(): Unit = runBlocking {
        val match4140 = TechMaterialAndToleranceVerifier.matchMaterialInLibrary("AISI 4140 / 42CrMo4", "30 HRC", pageNumber = 1)
        assertNotNull(match4140)
        assertEquals(MaterialVerificationStatus.VERIFIED_IN_LIBRARY, match4140!!.verificationStatus)
        assertNotNull(match4140.matchedLibraryMaterial)
        assertTrue(match4140.matchedLibraryMaterial!!.yieldStrength > 500.0)

        val match304 = TechMaterialAndToleranceVerifier.matchMaterialInLibrary("1.4301 Paslanmaz", "", pageNumber = 1)
        assertEquals(MaterialVerificationStatus.VERIFIED_IN_LIBRARY, match304?.verificationStatus)

        val unknownAlloy = TechMaterialAndToleranceVerifier.matchMaterialInLibrary("XY-999 Süper Bilinmeyen Alaşım", "", pageNumber = 1)
        assertNotNull(unknownAlloy)
        assertEquals(MaterialVerificationStatus.NOT_FOUND_IN_LIBRARY, unknownAlloy!!.verificationStatus)
        assertNull(unknownAlloy.matchedLibraryMaterial)
    }

    // 7. Düşük çözünürlüklü belge
    @Test
    fun `07 low resolution PNG drawing displays low resolution warning banner and uncertainty warning`(): Unit = runBlocking {
        val tinyImg = createTempPng("low_res_drawing.png", width = 180, height = 140)
        val outcome = TechDocumentProcessor.loadImageFile(
            imageFile = tinyImg,
            fileName = "low_res_drawing.png",
            format = DocFileFormat.PNG,
            ocrService = fakeOcr
        )
        assertTrue(outcome is DocumentLoadOutcome.Success)
        val doc = (outcome as DocumentLoadOutcome.Success).document
        assertTrue(doc.hasLowResolutionPages())
        assertTrue(doc.pages.first().lowResolutionWarning?.contains("180×140") == true)

        val res = TechDocumentJsonParser.parseStructuredResponse(
            """{"partNameOrTitle": "Bulanık Çizim", "uncertainOrUnreadableFields": ["Ana çap değeri silik"]}""",
            doc
        )
        assertTrue(res.uncertainOrUnreadableFields.any { it.contains("düşük çözünürlüklü", ignoreCase = true) })

        val vm = createViewModel()
        vm.setLoadedDocument(doc)

        composeRule.setContent {
            KaplanMekanikTheme {
                Box(modifier = Modifier.size(width = 412.dp, height = 900.dp)) {
                    ProvideKaplanLayoutInfo {
                        AssistantScreen(
                            onNavigateBack = {},
                            bearingCatalogRepository = bearingRepo,
                            sealCatalogRepository = sealRepo,
                            techDocViewModel = vm,
                            initialModeTab = 2
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        scrollLazyColumnToTag("p5_loaded_doc_card")
        composeRule.onNodeWithText("düşük çözünürlüklü", substring = true, ignoreCase = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    // 8. Okunamayan ölçüler & desteklenmeyen CAD (DWG/DXF) dürüst reddi
    @Test
    fun `08 unreadable placeholders are stripped and unsupported DWG DXF CAD files request PDF or image export`(): Unit = runBlocking {
        val dwgCheck = TechDocumentLimits.validateFileMeta("govde_rev3.dwg", "application/acad", 1_500_000L)
        assertTrue(dwgCheck is TechDocumentLimits.ValidationOutcome.UnsupportedCad)
        val dwgMsg = (dwgCheck as TechDocumentLimits.ValidationOutcome.UnsupportedCad).message
        assertTrue(dwgMsg.contains("DWG") && dwgMsg.contains("PDF") && dwgMsg.contains("PNG/JPG"))

        val dxfCheck = TechDocumentLimits.validateFileMeta("flans.dxf", null, 800_000L)
        assertTrue(dxfCheck is TechDocumentLimits.ValidationOutcome.UnsupportedCad)

        val stubDoc = LoadedTechDocument(
            fileName = "silik_antet.jpg",
            mimeType = "image/jpeg",
            format = DocFileFormat.JPG,
            fileSizeBytes = 90_000L,
            totalPageCount = 1,
            analyzedStartPage = 1,
            analyzedEndPage = 1,
            isPageTruncated = false,
            pages = listOf(TechDocPageArtifact(1, "", "", "OCR", null, 800, 600, false))
        )
        val placeholderJson = """
            {
              "partNameOrTitle": "Kapak Flanşı",
              "drawingNumber": "Okunamadı",
              "materialRawText": "Belirsiz",
              "dimensions": [
                {"label": "Silik Ölçü", "rawValueText": "okunamadı", "nominalMm": 0, "kind": "DIAMETER", "pageNumber": 1},
                {"label": "Dış Çap", "rawValueText": "Ø120 mm", "nominalMm": 120.0, "kind": "DIAMETER", "pageNumber": 1}
              ],
              "uncertainOrUnreadableFields": ["Resim numarası ve antet malzeme alanı silik olduğu için okunamadı."]
            }
        """.trimIndent()

        val parsed = TechDocumentJsonParser.parseStructuredResponse(placeholderJson, stubDoc)
        assertEquals("Belgeden okunamadı", parsed.drawingNumber)
        assertEquals("Belirtilmedi / Okunamadı", parsed.materialRawText)
        assertEquals(1, parsed.dimensions.size)
        assertEquals("Ø120 mm", parsed.dimensions.first().rawValueText)
    }

    // 9. Büyük PDF dosyası
    @Test
    fun `09 oversized PDF exceeding 20 MB safety limit is safely rejected without memory crash`(): Unit = runBlocking {
        val hugeSize = 24L * 1024L * 1024L
        val check = TechDocumentLimits.validateFileMeta("dev_katalog.pdf", "application/pdf", hugeSize)
        assertTrue(check is TechDocumentLimits.ValidationOutcome.InvalidFile)
        assertTrue((check as TechDocumentLimits.ValidationOutcome.InvalidFile).message.contains("20 MB"))

        val fakeLargeFile = File(context.cacheDir, "mock_large.pdf").apply { writeText("small") }
        val rejectOutcome = TechDocumentProcessor.loadPdfFile(
            context = context,
            pdfFile = fakeLargeFile,
            fileName = "mock_large.pdf",
            fileSizeBytes = hugeSize,
            ocrService = fakeOcr
        )
        assertTrue(rejectOutcome is DocumentLoadOutcome.Rejected)
        assertTrue((rejectOutcome as DocumentLoadOutcome.Rejected).message.contains("20 MB"))
    }

    // 10. PDF raporu oluşturma
    @Test
    fun `10 exportAnalysisToPdf produces valid A4 engineering PDF report file`(): Unit = runBlocking {
        val doc = LoadedTechDocument(
            fileName = "kapak_cizimi.pdf",
            mimeType = "application/pdf",
            format = DocFileFormat.PDF,
            fileSizeBytes = 105_000L,
            totalPageCount = 1,
            analyzedStartPage = 1,
            analyzedEndPage = 1,
            isPageTruncated = false,
            pages = listOf(TechDocPageArtifact(1, "C45 Rulman Kapağı Ø62 H7", "", "PDF", null, 1000, 1200, false))
        )
        val json = """
            {
              "partNameOrTitle": "Rulman Yatak Kapağı",
              "drawingNumber": "KMP-YK-08",
              "docType": "TECHNICAL_DRAWING",
              "detectedPartCategoryHint": "Rulman Yatağı",
              "materialRawText": "C45",
              "dimensions": [{"label": "Yuva Çapı", "rawValueText": "Ø62 H7", "nominalMm": 62.0, "kind": "BORE", "pageNumber": 1, "drawingZone": "Kesit A-A"}],
              "gdtAndTolerances": [{"characteristic": "Diklik", "symbol": "⊥", "toleranceValueText": "0.02 mm", "datumReferences": "A", "pageNumber": 1}],
              "aiTechnicalSummary": "Özet tamamlandı."
            }
        """.trimIndent()
        fakeGateway.handler = { d -> Result.success(TechDocumentJsonParser.parseStructuredResponse(json, d)) }

        val vm = createViewModel()
        vm.setLoadedDocument(doc)
        vm.analyzeCurrentDocument()
        waitForCondition { vm.uiState.value.uiState is TechDocumentUiState.Success }

        val outFile = vm.exportAnalysisToPdf(context)
        assertNotNull("Generated PDF report file must not be null", outFile)
        assertTrue(outFile!!.exists())
        assertTrue(outFile.length() > 500L)
        assertTrue(outFile.name.endsWith(".pdf"))
    }

    // 11. Belgeden mevcut modüle veri aktarma ve kullanıcı onayı
    @Test
    fun `11 transferring extracted document values requires explicit user approval dialog before module handoff`(): Unit = runBlocking {
        val doc = LoadedTechDocument(
            fileName = "kama_mil_rev1.pdf",
            mimeType = "application/pdf",
            format = DocFileFormat.PDF,
            fileSizeBytes = 132_000L,
            totalPageCount = 1,
            analyzedStartPage = 1,
            analyzedEndPage = 1,
            isPageTruncated = false,
            pages = listOf(TechDocPageArtifact(1, "Mil Ø45 mm Kama DIN 6885", "", "PDF", null, 1200, 900, false))
        )
        val json = """
            {
              "partNameOrTitle": "Kamalı Tahrik Mili",
              "drawingNumber": "KM-45",
              "docType": "TECHNICAL_DRAWING",
              "detectedPartCategoryHint": "Kama ve Mil",
              "materialRawText": "42CrMo4",
              "dimensions": [
                {"label": "Mil Çapı", "rawValueText": "Ø45 mm", "nominalMm": 45.0, "toleranceText": "k6", "kind": "DIAMETER", "pageNumber": 1, "drawingZone": "Ana Görünüş"},
                {"label": "Kama Kanalı", "rawValueText": "14 x 9 x 70", "nominalMm": 70.0, "kind": "KEYWAY_SLOT", "pageNumber": 1, "drawingZone": "Kesit B-B"}
              ],
              "aiTechnicalSummary": "Mil çapı 45 mm ve kama kanalı tespit edildi."
            }
        """.trimIndent()
        fakeGateway.handler = { d -> Result.success(TechDocumentJsonParser.parseStructuredResponse(json, d)) }

        val vm = createViewModel()
        vm.setLoadedDocument(doc)
        var approvedProposal: DocModuleTransferProposal? = null

        composeRule.setContent {
            KaplanMekanikTheme {
                Box(modifier = Modifier.size(width = 412.dp, height = 900.dp)) {
                    ProvideKaplanLayoutInfo {
                        AssistantScreen(
                            onNavigateBack = {},
                            bearingCatalogRepository = bearingRepo,
                            sealCatalogRepository = sealRepo,
                            techDocViewModel = vm,
                            onTransferDocProposal = { approvedProposal = it },
                            initialModeTab = 2
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        scrollLazyColumnToTag("btn_p5_analyze")
        composeRule.onNodeWithTag("btn_p5_analyze").performClick()
        waitForCondition { vm.uiState.value.uiState is TechDocumentUiState.Success }
        composeRule.waitForIdle()

        // Tap transfer button -> MUST show confirmation dialog and NOT transfer yet!
        composeRule.onNodeWithTag("btn_p5_transfer_keyway").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertNull("Module transfer MUST NOT happen before user confirms!", approvedProposal)
        composeRule.onNodeWithTag("p5_transfer_confirm_dialog").assertIsDisplayed()

        // Cancel first -> still nothing transferred
        composeRule.onNodeWithTag("btn_p5_cancel_transfer").performClick()
        composeRule.waitForIdle()
        assertNull(approvedProposal)
        composeRule.onNodeWithTag("p5_transfer_confirm_dialog").assertDoesNotExist()

        // Re-open and explicitly approve -> transfers extracted diameter & closes dialog
        composeRule.onNodeWithTag("btn_p5_transfer_keyway").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_p5_confirm_transfer").performClick()
        composeRule.waitForIdle()

        assertNotNull(approvedProposal)
        assertEquals("keyway", approvedProposal!!.targetRoute)
        assertEquals(45.0, approvedProposal!!.prefillShaftDiameterMm!!, 0.01)
    }
}
