package com.example

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Looper
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.SealDatabase
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.SealCatalogRepository
import com.example.domain.recognition.AiChatTurn
import com.example.domain.recognition.ConfidenceLevel
import com.example.domain.recognition.MechanicalPartTaxonomy
import com.example.domain.recognition.MechanicalVisionGateway
import com.example.domain.recognition.NetworkConnectivityChecker
import com.example.domain.recognition.PartAnalysisJsonParser
import com.example.domain.recognition.PartAnalysisUiState
import com.example.domain.recognition.PartDimensionsInput
import com.example.domain.recognition.PartImageProcessor
import com.example.domain.recognition.PartModuleTarget
import com.example.domain.recognition.PartVisionException
import com.example.domain.recognition.PartVisualAnalysisResult
import com.example.domain.recognition.PhotoSourceType
import com.example.domain.recognition.SelectedPartPhoto
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.PartRecognitionViewModel
import com.example.ui.theme.KaplanMekanikTheme
import kotlinx.coroutines.delay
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

private class MutableConnectivityChecker(var online: Boolean = true) : NetworkConnectivityChecker {
    override fun isConnected(): Boolean = online
}

private class FakeMechanicalVisionGateway : MechanicalVisionGateway {
    var lastImageCount: Int = 0
    var lastUserNotes: String = ""
    var lastActiveAnalysisContext: PartVisualAnalysisResult? = null
    var lastCatalogContext: String? = null

    var analyzeHandler: suspend (List<Bitmap>, String, PartDimensionsInput?) -> Result<PartVisualAnalysisResult> = { _, _, _ ->
        Result.failure(PartVisionException("Tanımlı handler yok"))
    }

    var chatHandler: suspend (String, PartVisualAnalysisResult?, String?, List<AiChatTurn>) -> Result<String> = { q, _, _, _ ->
        Result.success("Yanıt: $q")
    }

    override suspend fun analyzePartImages(
        images: List<Bitmap>,
        userNotes: String,
        dimensionHint: PartDimensionsInput?
    ): Result<PartVisualAnalysisResult> {
        lastImageCount = images.size
        lastUserNotes = userNotes
        return analyzeHandler(images, userNotes, dimensionHint)
    }

    override suspend fun askFollowUpQuestion(
        question: String,
        activeAnalysis: PartVisualAnalysisResult?,
        catalogSummary: String?,
        chatHistory: List<AiChatTurn>
    ): Result<String> {
        lastActiveAnalysisContext = activeAnalysis
        lastCatalogContext = catalogSummary
        return chatHandler(question, activeAnalysis, catalogSummary, chatHistory)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class PartRecognitionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var bearingRepo: BearingCatalogRepository
    private lateinit var sealRepo: SealCatalogRepository
    private lateinit var connectivity: MutableConnectivityChecker
    private lateinit var fakeGateway: FakeMechanicalVisionGateway

    @Before
    fun setup() {
        runCatching {
            val field = androidx.core.content.FileProvider::class.java.getDeclaredField("sCache")
            field.isAccessible = true
            (field.get(null) as? MutableMap<*, *>)?.clear()
        }
        context = ApplicationProvider.getApplicationContext()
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
        connectivity = MutableConnectivityChecker(online = true)
        fakeGateway = FakeMechanicalVisionGateway()
    }

    @After
    fun teardown() {
        PartImageProcessor.clearTemporaryPartPhotos(context)
        appDb.close()
        sealDb.close()
    }

    private fun sampleBitmap(width: Int = 64, height: Int = 64): Bitmap {
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    }

    private fun makePhoto(
        id: String = "p1",
        source: PhotoSourceType = PhotoSourceType.GALLERY,
        tempPath: String? = null
    ) = SelectedPartPhoto(
        id = id,
        uri = null,
        bitmap = sampleBitmap(),
        compressedBytesCount = 48_000,
        sourceType = source,
        tempFilePath = tempPath
    )

    private fun createViewModel() = PartRecognitionViewModel(
        gateway = fakeGateway,
        connectivityChecker = connectivity,
        bearingRepository = bearingRepo,
        sealRepository = sealRepo
    )

    private fun waitForUiCondition(timeoutMs: Long = 5_000, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(20)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Expected condition was not met within $timeoutMs ms", predicate())
    }

    private fun scrollLazyColumnToTag(tag: String) {
        composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag(tag))
        composeRule.waitForIdle()
    }

    // 1. Rulman fotoğrafı tanıma
    @Test
    fun `01 bearing photo recognition parses structured response and targets bearing catalog`() : Unit = runBlocking {
        val json = """
            {
              "partName": "Sabit Bilyalı Rulman",
              "categoryGroup": "MAKİNE ELEMANLARI",
              "partType": "Tek Sıralı Kapaksız Bilyalı Rulman",
              "moduleTarget": "BEARING_CATALOG",
              "physicalFeatures": ["İç bilezik", "Dış bilezik", "Çelik bilya kafesi"],
              "brandAndModel": "Görselden okunamadı",
              "productCodes": [],
              "probableApplications": ["Elektrik motorları", "Pompa milleri"],
              "undeterminedDetails": [],
              "confidenceScore": 0.89,
              "isBlurryOrAmbiguous": false,
              "imageQualityNote": "Net çekim.",
              "recommendedDimensionsPrompt": "Kumpas ile d, D ve B ölçülerini girin.",
              "alternatives": [],
              "chatSummary": "Sabit bilyalı rulman adayı."
            }
        """.trimIndent()

        fakeGateway.analyzeHandler = { _, _, _ -> Result.success(PartAnalysisJsonParser.parseStructuredResponse(json)) }

        val vm = createViewModel()
        vm.addProcessedPhoto(makePhoto("b1"))
        vm.analyzeSelectedPhotos()

        waitForUiCondition { vm.uiState.value.analysisState is PartAnalysisUiState.Success }

        val success = vm.uiState.value.analysisState as PartAnalysisUiState.Success
        assertEquals("Sabit Bilyalı Rulman", success.analysis.partName)
        assertEquals(PartModuleTarget.BEARING_CATALOG, success.analysis.moduleTarget)
        assertEquals(ConfidenceLevel.YUKSEK, success.analysis.confidenceLevel)
        assertEquals("bearing_catalog", success.catalogIntegration.targetModuleRoute)
        assertTrue(
            "Should warn that exact mm cannot come from photo alone",
            success.analysis.undeterminedDetails.any { it.contains("kumpas", ignoreCase = true) || it.contains("ölçek", ignoreCase = true) }
        )
    }

    // 2. Keçe fotoğrafı tanıma
    @Test
    fun `02 seal photo recognition targets seal catalog and prompts elastomer and lip check`() : Unit = runBlocking {
        val json = """
            {
              "partName": "Radyal Mil Yağ Keçesi",
              "categoryGroup": "MAKİNE ELEMANLARI",
              "partType": "Toz Dudaklı Elastomer Keçe",
              "moduleTarget": "SEAL_CATALOG",
              "physicalFeatures": ["Kauçuk kaplı dış çevre", "Yaylı ana sızdırmazlık dudağı", "İkincil toz dudağı"],
              "brandAndModel": "NOK",
              "productCodes": [],
              "probableApplications": ["Redüktör çıkış milleri", "Hidrolik motor şaftı"],
              "undeterminedDetails": ["Elastomer bileşimi (NBR vs FKM) görselden kesin ayrılmaz"],
              "confidenceScore": 0.84,
              "isBlurryOrAmbiguous": false,
              "imageQualityNote": "Dudak geometrisi net.",
              "recommendedDimensionsPrompt": "Mil çapı (d), yuva çapı (D) ve genişliği (b) ölçün.",
              "alternatives": [],
              "chatSummary": "Toz dudaklı mil keçesi."
            }
        """.trimIndent()

        fakeGateway.analyzeHandler = { _, _, _ -> Result.success(PartAnalysisJsonParser.parseStructuredResponse(json)) }

        val vm = createViewModel()
        vm.addProcessedPhoto(makePhoto("s1"))
        vm.analyzeSelectedPhotos()

        waitForUiCondition { vm.uiState.value.analysisState is PartAnalysisUiState.Success }
        val success = vm.uiState.value.analysisState as PartAnalysisUiState.Success
        assertEquals(PartModuleTarget.SEAL_CATALOG, success.analysis.moduleTarget)
        assertEquals("seal_catalog", success.catalogIntegration.targetModuleRoute)
        assertTrue(success.catalogIntegration.checkedCatalogName.contains("Keçe Kataloğu"))
    }

    // 3. Dişli fotoğrafı tanıma
    @Test
    fun `03 gear photo recognition routes to gear module and estimates module from dimension inputs`() : Unit = runBlocking {
        val json = """
            {
              "partName": "Helis Dişli Çark",
              "categoryGroup": "MAKİNE ELEMANLARI",
              "partType": "Helisel Alın Dişli",
              "moduleTarget": "GEAR",
              "physicalFeatures": ["Eğimli helis diş formu", "Kamalı göbek deliği"],
              "brandAndModel": "Görselden okunamadı",
              "productCodes": [],
              "probableApplications": ["Endüstriyel redüktör", "Şanzıman"],
              "undeterminedDetails": ["Modül ve helis açısı"],
              "confidenceScore": 0.82,
              "isBlurryOrAmbiguous": false,
              "imageQualityNote": "Diş profili net.",
              "recommendedDimensionsPrompt": "Diş üstü çapı (da) ve diş sayısını (z) girin.",
              "alternatives": [],
              "chatSummary": "Helis dişli"
            }
        """.trimIndent()

        fakeGateway.analyzeHandler = { _, _, _ -> Result.success(PartAnalysisJsonParser.parseStructuredResponse(json)) }

        val vm = createViewModel()
        vm.addProcessedPhoto(makePhoto("g1"))
        vm.updateDimensionsInput(PartDimensionsInput(outerDiameterMm = "108", extraSpec = "z=25"))
        vm.analyzeSelectedPhotos()

        waitForUiCondition { vm.uiState.value.analysisState is PartAnalysisUiState.Success }
        val success = vm.uiState.value.analysisState as PartAnalysisUiState.Success
        assertEquals(PartModuleTarget.GEAR, success.analysis.moduleTarget)
        assertEquals("gear", success.catalogIntegration.targetModuleRoute)
        assertTrue(success.catalogIntegration.moduleGuidance.contains("4.00") || success.catalogIntegration.moduleGuidance.contains("4,00"))
    }

    // 4. Kasnak fotoğrafı tanıma
    @Test
    fun `04 pulley photo recognition routes to pulley belt calculation module`() : Unit = runBlocking {
        val json = """
            {
              "partName": "Çok Kanallı V Kasnak",
              "categoryGroup": "MAKİNE ELEMANLARI",
              "partType": "SPB 3 Kanallı Konik Burçlu Kasnak",
              "moduleTarget": "PULLEY_BELT",
              "physicalFeatures": ["3 adet V-kanal oyuğu", "Taper-Lock burç yuvası"],
              "brandAndModel": "Görselden okunamadı",
              "productCodes": [],
              "probableApplications": ["Vantilatör tahriki", "Kompresör"],
              "undeterminedDetails": ["Etkin adım çapı"],
              "confidenceScore": 0.86,
              "isBlurryOrAmbiguous": false,
              "imageQualityNote": "Kanallar net görünüyor.",
              "recommendedDimensionsPrompt": "Kasnak dış çapı ve kanal sayısını girin.",
              "alternatives": [],
              "chatSummary": "3 kanallı V kasnak"
            }
        """.trimIndent()

        fakeGateway.analyzeHandler = { _, _, _ -> Result.success(PartAnalysisJsonParser.parseStructuredResponse(json)) }

        val vm = createViewModel()
        vm.addProcessedPhoto(makePhoto("pl1"))
        vm.analyzeSelectedPhotos()

        waitForUiCondition { vm.uiState.value.analysisState is PartAnalysisUiState.Success }
        val success = vm.uiState.value.analysisState as PartAnalysisUiState.Success
        assertEquals(PartModuleTarget.PULLEY_BELT, success.analysis.moduleTarget)
        assertEquals("pulley_belt", success.catalogIntegration.targetModuleRoute)
    }

    // 5. Üzerinde ürün kodu bulunan parça tanıma (ve okunamayan kodların filtrelenmesi)
    @Test
    fun `05 coded part recognition reads legible code and matches catalog while rejecting placeholder hallucinations`() : Unit = runBlocking {
        // Test hallucination placeholder filter first
        val fakeCodeJson = """
            {
              "partName": "Rulman",
              "categoryGroup": "MAKİNE ELEMANLARI",
              "partType": "Sabit Bilyalı Rulman",
              "moduleTarget": "BEARING_CATALOG",
              "physicalFeatures": ["Metal kafes"],
              "brandAndModel": "Yok",
              "productCodes": ["Okunamadı", "N/A", "-"],
              "probableApplications": ["Genel"],
              "undeterminedDetails": [],
              "confidenceScore": 0.72,
              "isBlurryOrAmbiguous": false,
              "imageQualityNote": "Yazı okunamıyor.",
              "recommendedDimensionsPrompt": "Kumpasla ölçün.",
              "alternatives": [],
              "chatSummary": "Rulman"
            }
        """.trimIndent()
        val parsedFiltered = PartAnalysisJsonParser.parseStructuredResponse(fakeCodeJson)
        assertTrue("Placeholder product codes must be discarded", parsedFiltered.productCodes.isEmpty())
        assertEquals("Görselden okunamadı", parsedFiltered.brandAndModel)

        // Now test legible code matching Room catalog (e.g. SKF 6205)
        val codedJson = """
            {
              "partName": "Sabit Bilyalı Rulman",
              "categoryGroup": "MAKİNE ELEMANLARI",
              "partType": "6200 Serisi Çift Keçeli Rulman",
              "moduleTarget": "BEARING_CATALOG",
              "physicalFeatures": ["Siyah NBR yan kapak", "Lazer baskılı 6205-2RS1 kodu"],
              "brandAndModel": "SKF",
              "productCodes": ["6205-2RS1"],
              "probableApplications": ["Elektrik motorları"],
              "undeterminedDetails": [],
              "confidenceScore": 0.94,
              "isBlurryOrAmbiguous": false,
              "imageQualityNote": "Kod lazer markalaması çok net.",
              "recommendedDimensionsPrompt": "Montaj için d=25, D=52, B=15 mm teyit ediniz.",
              "alternatives": [],
              "chatSummary": "SKF 6205-2RS1 rulman"
            }
        """.trimIndent()

        fakeGateway.analyzeHandler = { _, _, _ -> Result.success(PartAnalysisJsonParser.parseStructuredResponse(codedJson)) }

        val vm = createViewModel()
        vm.addProcessedPhoto(makePhoto("coded1"))
        vm.analyzeSelectedPhotos()

        waitForUiCondition { vm.uiState.value.analysisState is PartAnalysisUiState.Success }
        val success = vm.uiState.value.analysisState as PartAnalysisUiState.Success
        assertEquals(listOf("6205-2RS1"), success.analysis.productCodes)
        assertTrue(
            "Bearing catalog must match 6205 code from legible laser marking",
            success.catalogIntegration.bearingCodeMatches.any { it.code.contains("6205") }
        )
    }

    // 6. Bulanık fotoğraf analizi
    @Test
    fun `06 blurry photo caps confidence and renders ambiguity warning with alternatives in UI`() {
        val blurryJson = """
            {
              "partName": "Silindirik Makaralı veya Bilyalı Rulman (Belirsiz)",
              "categoryGroup": "MAKİNE ELEMANLARI",
              "partType": "Netlik yetersizliği nedeniyle seri doğrulanamadı",
              "moduleTarget": "BEARING_CATALOG",
              "physicalFeatures": ["Dairesel metal bilezik silueti"],
              "brandAndModel": "Okunamadı",
              "productCodes": [],
              "probableApplications": ["Genel dönen eleman"],
              "undeterminedDetails": ["İç tasarım bilyalı/makaralı ayrımı", "Kodlar okunamıyor"],
              "confidenceScore": 0.90,
              "isBlurryOrAmbiguous": true,
              "imageQualityNote": "Görüntü ciddi şekilde bulanık ve odak dışı; net açıdan tekrar çekiniz.",
              "recommendedDimensionsPrompt": "Kumpas ölçüsü zorunludur.",
              "alternatives": [
                {"name": "Sabit Bilyalı Rulman", "category": "MAKİNE ELEMANLARI", "reason": "Kapalı dış siluet benzerliği"},
                {"name": "Radyal Mil Keçesi", "category": "MAKİNE ELEMANLARI", "reason": "Dış gövde halka formu"}
              ],
              "chatSummary": "Bulanık görsel"
            }
        """.trimIndent()

        val parsed = PartAnalysisJsonParser.parseStructuredResponse(blurryJson)
        // Parser enforces confidence cap <= 0.55 when isBlurryOrAmbiguous == true
        assertTrue("Blurry image confidence must be capped, was ${parsed.confidenceScore}", parsed.confidenceScore <= 0.60)
        assertEquals(ConfidenceLevel.ORTA, parsed.confidenceLevel)
        assertTrue(parsed.isBlurryOrAmbiguous)
        assertEquals(2, parsed.alternatives.size)

        fakeGateway.analyzeHandler = { _, _, _ -> Result.success(parsed) }

        val vm = createViewModel()
        vm.addProcessedPhoto(makePhoto("blur1"))

        composeRule.setContent {
            KaplanMekanikTheme {
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier.size(
                        width = 393.dp,
                        height = 851.dp
                    )
                ) {
                    ProvideKaplanLayoutInfo {
                        AssistantScreen(
                            onNavigateBack = {},
                            bearingCatalogRepository = bearingRepo,
                            sealCatalogRepository = sealRepo,
                            partViewModel = vm,
                            initialModeTab = 1
                        )
                    }
                }
            }
        }

        scrollLazyColumnToTag("btn_p4_analyze")
        composeRule.onNodeWithTag("btn_p4_analyze").performClick()
        waitForUiCondition { vm.uiState.value.analysisState is PartAnalysisUiState.Success }
        composeRule.waitForIdle()

        scrollLazyColumnToTag("p4_result_card")
        composeRule.onNodeWithText("Belirsizlik / Görsel Netliği Uyarısı", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Alternatif Parça İhtimalleri", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    // 7. Birden fazla fotoğraf analizi
    @Test
    fun `07 multi photo analysis sends all photos to multimodal gateway and allows removing individual photo`() : Unit = runBlocking {
        val vm = createViewModel()
        val p1 = makePhoto("multi_1", PhotoSourceType.GALLERY)
        val p2 = makePhoto("multi_2", PhotoSourceType.CAMERA)
        val p3 = makePhoto("multi_3", PhotoSourceType.GALLERY)
        vm.addProcessedPhoto(p1)
        vm.addProcessedPhoto(p2)
        vm.addProcessedPhoto(p3)
        assertEquals(3, vm.uiState.value.photos.size)

        // Remove mis-selected second photo
        vm.removePhoto("multi_2")
        assertEquals(2, vm.uiState.value.photos.size)
        assertFalse(vm.uiState.value.photos.any { it.id == "multi_2" })

        val multiJson = """
            {
              "partName": "Rulman Yatağı (Yataklı Rulman UCP)",
              "categoryGroup": "MAKİNE ELEMANLARI",
              "partType": "Döküm Gövdeli Yataklı Rulman",
              "moduleTarget": "BEARING_CATALOG",
              "physicalFeatures": ["İki civata montaj kulaklı döküm gövde", "Oynak iç rulman"],
              "brandAndModel": "FAG",
              "productCodes": ["UCP 205"],
              "probableApplications": ["Konveyör bant başlıkları"],
              "undeterminedDetails": [],
              "confidenceScore": 0.91,
              "isBlurryOrAmbiguous": false,
              "imageQualityNote": "Ön ve yan açı birlikte doğrulandı.",
              "recommendedDimensionsPrompt": "Mil çapını ölçün.",
              "alternatives": [],
              "chatSummary": "UCP yataklı rulman"
            }
        """.trimIndent()
        fakeGateway.analyzeHandler = { imgs, _, _ ->
            Result.success(PartAnalysisJsonParser.parseStructuredResponse(multiJson))
        }

        vm.analyzeSelectedPhotos()
        waitForUiCondition { vm.uiState.value.analysisState is PartAnalysisUiState.Success }
        assertEquals(2, fakeGateway.lastImageCount)
    }

    // 8. Ölçü girerek katalog eşleştirme (rulman & keçe + görsel tahmin ayrımı)
    @Test
    fun `08 entering caliper dimensions matches bearing and seal catalogs while keeping visual guess separate`() : Unit = runBlocking {
        val bearingJson = """
            {
              "partName": "Sabit Bilyalı Rulman",
              "categoryGroup": "MAKİNE ELEMANLARI",
              "partType": "Rulman",
              "moduleTarget": "BEARING_CATALOG",
              "physicalFeatures": ["Metal bilezik"],
              "brandAndModel": "Okunamadı",
              "productCodes": [],
              "probableApplications": ["Motor"],
              "undeterminedDetails": [],
              "confidenceScore": 0.80,
              "isBlurryOrAmbiguous": false,
              "imageQualityNote": "Net.",
              "recommendedDimensionsPrompt": "d, D, B girin.",
              "alternatives": [],
              "chatSummary": "Rulman"
            }
        """.trimIndent()
        fakeGateway.analyzeHandler = { _, _, _ -> Result.success(PartAnalysisJsonParser.parseStructuredResponse(bearingJson)) }

        val vm = createViewModel()
        vm.addProcessedPhoto(makePhoto("dim1"))
        vm.analyzeSelectedPhotos()
        waitForUiCondition { vm.uiState.value.analysisState is PartAnalysisUiState.Success }

        // Before dimension input: zero bearing exact matches (separation of visual guess vs catalog match)
        val initialSuccess = vm.uiState.value.analysisState as PartAnalysisUiState.Success
        assertTrue(initialSuccess.catalogIntegration.bearingExactMatches.isEmpty())
        assertTrue(initialSuccess.catalogIntegration.isVisualOnlyNotice.contains("katalogda kesin parça eşleşmesi değildir"))

        // Now user enters 25 x 52 x 15 caliper dimensions -> matches 6205 series!
        vm.updateDimensionsInput(PartDimensionsInput(innerDiameterMm = "25", outerDiameterMm = "52", widthMm = "15"))
        vm.applyDimensionsToCatalogMatch()
        waitForUiCondition {
            (vm.uiState.value.analysisState as? PartAnalysisUiState.Success)
                ?.catalogIntegration?.bearingExactMatches?.isNotEmpty() == true
        }
        val bearingUpdated = vm.uiState.value.analysisState as PartAnalysisUiState.Success
        assertTrue(bearingUpdated.catalogIntegration.bearingExactMatches.any { it.bearing.code.contains("6205") })

        // Now verify Seal Catalog match on 35 x 52 x 7
        val sealJson = """
            {
              "partName": "Yağ Keçesi",
              "categoryGroup": "MAKİNE ELEMANLARI",
              "partType": "Radyal Mil Keçesi",
              "moduleTarget": "SEAL_CATALOG",
              "physicalFeatures": ["Elastomer dudak"],
              "brandAndModel": "Okunamadı",
              "productCodes": [],
              "probableApplications": ["Şaft sızdırmazlığı"],
              "undeterminedDetails": [],
              "confidenceScore": 0.83,
              "isBlurryOrAmbiguous": false,
              "imageQualityNote": "Net.",
              "recommendedDimensionsPrompt": "d, D, b girin.",
              "alternatives": [],
              "chatSummary": "Keçe"
            }
        """.trimIndent()
        fakeGateway.analyzeHandler = { _, _, _ -> Result.success(PartAnalysisJsonParser.parseStructuredResponse(sealJson)) }
        vm.updateDimensionsInput(PartDimensionsInput(innerDiameterMm = "35", outerDiameterMm = "52", widthMm = "7"))
        vm.analyzeSelectedPhotos()
        waitForUiCondition {
            (vm.uiState.value.analysisState as? PartAnalysisUiState.Success)
                ?.catalogIntegration?.sealExactMatches?.isNotEmpty() == true
        }
        val sealSuccess = vm.uiState.value.analysisState as PartAnalysisUiState.Success
        assertTrue(sealSuccess.catalogIntegration.sealExactMatches.any { it.seal.innerDiameterMm == 35.0 && it.seal.outerDiameterMm == 52.0 })
    }

    // 9. Yanlış veya belirsiz parça tanıma
    @Test
    fun `09 ambiguous or non-matching part never fabricates codes or mm measurements and provides alternatives`() {
        val ambiguousJson = """
            {
              "partName": "Mekanik Bağlantı / Belirsiz Gövde Parçası",
              "categoryGroup": "DİĞER",
              "partType": "Net sınıflandırılamayan metalik parça",
              "moduleTarget": "NONE",
              "physicalFeatures": ["Silindirik işlenmiş yüzey"],
              "brandAndModel": "-",
              "productCodes": ["belirsiz"],
              "probableApplications": ["Genel makine montajı"],
              "undeterminedDetails": ["İç yapı ve parça kimliği görselden doğrulanamadı"],
              "confidenceScore": 0.22,
              "isBlurryOrAmbiguous": true,
              "imageQualityNote": "Parça endüstriyel açıdan belirsiz; yakın çekim veya farklı açı önerilir.",
              "recommendedDimensionsPrompt": "Mil çapı, dış çap ve boy ölçülerini kumpasla giriniz.",
              "alternatives": [
                {"name": "Mil / Burç", "category": "MAKİNE ELEMANLARI", "reason": "Silindirik dış geometri"},
                {"name": "Pnömatik Rekor", "category": "HİDROLİK VE PNÖMATİK", "reason": "Metal bağlantı gövdesi"}
              ],
              "chatSummary": "Belirsiz parça"
            }
        """.trimIndent()

        val result = PartAnalysisJsonParser.parseStructuredResponse(ambiguousJson)
        assertEquals(ConfidenceLevel.BELIRSIZ, result.confidenceLevel)
        assertTrue(result.productCodes.isEmpty())
        assertEquals("Görselden okunamadı", result.brandAndModel)
        assertEquals(2, result.alternatives.size)
        assertTrue(result.undeterminedDetails.any { it.contains("kumpas", ignoreCase = true) })
    }

    // 10. İnternet bağlantısı kesilmesi
    @Test
    fun `10 offline network disconnection surfaces real error and retry succeeds when back online without mock results`() : Unit = runBlocking {
        connectivity.online = false
        val vm = createViewModel()
        vm.addProcessedPhoto(makePhoto("net1"))

        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    AssistantScreen(
                        onNavigateBack = {},
                        bearingCatalogRepository = bearingRepo,
                        sealCatalogRepository = sealRepo,
                        partViewModel = vm,
                        initialModeTab = 1
                    )
                }
            }
        }

        scrollLazyColumnToTag("btn_p4_analyze")
        composeRule.onNodeWithTag("btn_p4_analyze").performClick()
        waitForUiCondition { vm.uiState.value.analysisState is PartAnalysisUiState.Error }
        composeRule.waitForIdle()

        val errState = vm.uiState.value.analysisState as PartAnalysisUiState.Error
        assertTrue(errState.isNetworkError)
        assertTrue(errState.canRetry)
        scrollLazyColumnToTag("p4_error_card")
        composeRule.onNodeWithTag("p4_error_card").assertIsDisplayed()
        scrollLazyColumnToTag("btn_p4_retry")
        composeRule.onNodeWithTag("btn_p4_retry").assertIsDisplayed()

        // Restore connectivity & tap Retry -> real analysis completes cleanly
        connectivity.online = true
        val okJson = """
            {
              "partName": "Elektrik Motoru",
              "categoryGroup": "DİĞER",
              "partType": "Üç Fazlı Asenkron Motor",
              "moduleTarget": "MOTOR",
              "physicalFeatures": ["Soğutma kanatçıklı gövde", "Klemens kutusu"],
              "brandAndModel": "ABB",
              "productCodes": [],
              "probableApplications": ["Pompa tahriki", "Fan"],
              "undeterminedDetails": [],
              "confidenceScore": 0.90,
              "isBlurryOrAmbiguous": false,
              "imageQualityNote": "Net.",
              "recommendedDimensionsPrompt": "Etiketten kW ve devir bilgisini not edin.",
              "alternatives": [],
              "chatSummary": "Elektrik motoru"
            }
        """.trimIndent()
        fakeGateway.analyzeHandler = { _, _, _ -> Result.success(PartAnalysisJsonParser.parseStructuredResponse(okJson)) }

        composeRule.onNodeWithTag("btn_p4_retry").performClick()
        waitForUiCondition { vm.uiState.value.analysisState is PartAnalysisUiState.Success }
        composeRule.waitForIdle()
        scrollLazyColumnToTag("p4_result_card")
        composeRule.onNodeWithTag("p4_result_card").assertIsDisplayed()
    }

    // 11. API hatası (hem görsel analiz hem KAPLAN AI sohbet takip soruları)
    @Test
    fun `11 API error never returns fake analysis and follow-up chat preserves visual context with error retry`() : Unit = runBlocking {
        fakeGateway.analyzeHandler = { _, _, _ ->
            Result.failure(PartVisionException("HTTP 503 Servis geçici olarak kullanılamıyor", isNetworkError = false))
        }

        val vm = createViewModel()
        vm.addProcessedPhoto(makePhoto("api1"))
        vm.analyzeSelectedPhotos()

        waitForUiCondition { vm.uiState.value.analysisState is PartAnalysisUiState.Error }
        val apiErr = vm.uiState.value.analysisState as PartAnalysisUiState.Error
        assertFalse(apiErr.isNetworkError)
        assertTrue(apiErr.message.contains("503"))
        assertEquals(null, vm.uiState.value.activeAnalysis)

        // Recover with valid bearing analysis, then verify follow-up AI chat passes activeAnalysis & handles API failure
        val okJson = """
            {
              "partName": "Sabit Bilyalı Rulman",
              "categoryGroup": "MAKİNE ELEMANLARI",
              "partType": "6205 Rulman",
              "moduleTarget": "BEARING_CATALOG",
              "physicalFeatures": ["Bilya"],
              "brandAndModel": "SKF",
              "productCodes": ["6205"],
              "probableApplications": ["Motor"],
              "undeterminedDetails": [],
              "confidenceScore": 0.92,
              "isBlurryOrAmbiguous": false,
              "imageQualityNote": "Net",
              "recommendedDimensionsPrompt": "d, D, B girin",
              "alternatives": [],
              "chatSummary": "SKF 6205"
            }
        """.trimIndent()
        fakeGateway.analyzeHandler = { _, _, _ -> Result.success(PartAnalysisJsonParser.parseStructuredResponse(okJson)) }
        vm.analyzeSelectedPhotos()
        waitForUiCondition { vm.uiState.value.analysisState is PartAnalysisUiState.Success }

        // Chat API failure first -> surfaces chatError + retry
        fakeGateway.chatHandler = { _, _, _, _ ->
            Result.failure(PartVisionException("HTTP 429 Kota aşıldı"))
        }
        vm.askAiChat(MechanicalPartTaxonomy.followUpQuestions.first())
        waitForUiCondition { !vm.uiState.value.isChatLoading }
        assertNotNull(vm.uiState.value.chatError)
        assertTrue(vm.uiState.value.chatError!!.contains("429"))
        assertEquals("Sabit Bilyalı Rulman", fakeGateway.lastActiveAnalysisContext?.partName)

        // Retry chat -> succeeds cleanly with context preserved
        fakeGateway.chatHandler = { q, active, _, _ ->
            Result.success("${active?.partName} için yanıt: Eksenel ve radyal yük taşır.")
        }
        vm.retryLastChatQuestion()
        waitForUiCondition { !vm.uiState.value.isChatLoading && vm.uiState.value.chatError == null }
        assertTrue(vm.uiState.value.chatMessages.last().text.contains("Sabit Bilyalı Rulman için yanıt"))
    }

    // 12. Fotoğrafın galeriden ve kameradan yüklenmesi (temp cache lifecycle + URI processing + UI controls)
    @Test
    fun `12 camera FileProvider temporary file lifecycle, gallery URI compression, and UI flows work cleanly`() : Unit = runBlocking {
        // 1. Verify temp camera URI creation & private cache path (no permanent external storage)
        val (cameraUri, tempPath) = PartImageProcessor.createTempCameraUri(context)
        assertTrue(cameraUri.toString().contains(context.packageName))
        val tempFile = File(tempPath)
        val bmp = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888)
        FileOutputStream(tempFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        assertTrue(tempFile.exists())

        // 2. Process via URI (Gallery & Camera pipeline)
        val fileUri = Uri.fromFile(tempFile)
        val galleryProcessed = PartImageProcessor.processImageUri(
            context = context,
            uri = fileUri,
            sourceType = PhotoSourceType.GALLERY,
            tempFilePath = tempPath
        )
        assertTrue(galleryProcessed.isSuccess)
        val photoObj = galleryProcessed.getOrThrow()
        assertTrue(photoObj.compressedBytesCount > 0)

        // 3. Adding & removing photo from ViewModel deletes temporary camera cache file immediately
        val vm = createViewModel()
        vm.addProcessedPhoto(photoObj)
        assertEquals(1, vm.uiState.value.photos.size)
        vm.removePhoto(photoObj.id)
        assertEquals(0, vm.uiState.value.photos.size)
        assertFalse("Temporary photo file must be deleted on removal", tempFile.exists())

        // 4. Verify UI renders camera & gallery buttons cleanly and empty-photo analyze button is disabled
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    AssistantScreen(
                        onNavigateBack = {},
                        bearingCatalogRepository = bearingRepo,
                        sealCatalogRepository = sealRepo,
                        partViewModel = vm
                    )
                }
            }
        }

        // Default Chat tab keeps input_assistant_message & btn_send_assistant displayed
        composeRule.onNodeWithTag("input_assistant_message").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_send_assistant").assertIsDisplayed()

        // Switch via camera shortcut to P4 Vision tab
        composeRule.onNodeWithTag("btn_chat_open_photo_recognition").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_p4_camera").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_p4_gallery").assertIsDisplayed()
        scrollLazyColumnToTag("btn_p4_analyze")
        composeRule.onNodeWithTag("btn_p4_analyze").assertIsNotEnabled()
    }
}
