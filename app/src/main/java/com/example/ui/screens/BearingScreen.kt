package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.AppDatabase
import com.example.data.db.BearingCatalogEntity
import com.example.data.db.CalculationEntity
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.LocalFavoriteRepository
import com.example.domain.calculations.BearingCalculationResult
import com.example.domain.calculations.BearingCalculator
import com.example.domain.calculations.BearingCategory
import com.example.domain.history.HistoryPrefillBus
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningOrange
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

enum class BearingScreenView {
    HUB,
    SELECTION,
    CATALOG,
    CALCULATOR
}

@Composable
fun BearingScreen(
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    onOpenCatalog: (() -> Unit)? = null,
    onOpenDimensionFinder: (() -> Unit)? = null,
    catalogBearing: BearingCatalogEntity? = null,
    bearingCatalogRepository: BearingCatalogRepository? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val favoriteRepository = LocalFavoriteRepository.current

    val activeCatalogRepo = remember(bearingCatalogRepository, context) {
        bearingCatalogRepository ?: runCatching {
            BearingCatalogRepository(AppDatabase.getDatabase(context).bearingCatalogDao())
        }.getOrNull()
    }

    LaunchedEffect(activeCatalogRepo) {
        activeCatalogRepo?.syncVerifiedCatalog()
    }

    val allCatalogBearings by remember(activeCatalogRepo) {
        activeCatalogRepo?.allBearings ?: flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val favoriteKeys by remember(favoriteRepository) {
        favoriteRepository?.favoriteUniqueKeys ?: flowOf(emptySet())
    }.collectAsState(initial = emptySet())

    // Check history prefill
    val historyPrefill = remember { HistoryPrefillBus.consumeForRoute("bearing") }
    val pMap = historyPrefill?.params.orEmpty()

    var activeView by remember {
        mutableStateOf(
            if (catalogBearing != null || historyPrefill != null) BearingScreenView.CALCULATOR
            else BearingScreenView.HUB
        )
    }

    var activeBearingEntity by remember { mutableStateOf(catalogBearing) }
    var selectedCategory by remember { mutableStateOf(BearingCategory.DEEP_GROOVE_BALL) }
    var selectedBearingCode by remember { mutableStateOf(pMap["bearing_code"] ?: "6205") }
    var speedLimitRpm by remember { mutableStateOf<Double?>(15000.0) }

    // Calculator Inputs
    var dynCapacityC by remember { mutableStateOf(pMap["c"] ?: "14.8") }
    var statCapacityC0 by remember { mutableStateOf(pMap["c0"] ?: "7.8") }
    var frLoadKn by remember { mutableStateOf(pMap["fr"] ?: "4.5") }
    var faLoadKn by remember { mutableStateOf(pMap["fa"] ?: "1.2") }
    var equivLoadPInput by remember { mutableStateOf("4.5") }
    var rpmInput by remember { mutableStateOf(pMap["n"] ?: "1800") }
    var targetHoursInput by remember { mutableStateOf("20000") }
    var reliabilityPercent by remember { mutableStateOf("90") }
    var operatingCondition by remember { mutableStateOf(BearingOperatingCondition.NORMAL_INDUSTRIAL) }

    var isAdvancedMode by remember { mutableStateOf(false) }
    var customX by remember { mutableStateOf("") }
    var customY by remember { mutableStateOf("") }
    var activeCalcTab by remember { mutableIntStateOf(0) } // 0: Hesaplama, 1: Sonuç, 2: Grafik, 3: Rapor
    var isCalculationSaved by remember { mutableStateOf(false) }

    // Catalog Filter State (for in-screen CATALOG view)
    var catalogTabMode by remember { mutableIntStateOf(0) } // 0: Arama, 1: Seriler, 2: Markalar, 3: Favoriler
    var catalogFilterD by remember { mutableStateOf("25") }
    var catalogFilterOuterD by remember { mutableStateOf("52") }
    var catalogFilterB by remember { mutableStateOf("15") }
    var catalogSearchText by remember { mutableStateOf("") }
    var catalogBrandFilter by remember { mutableStateOf("Tümü") }
    var catalogTypeFilter by remember { mutableStateOf("Tümü") }
    var catalogSeriesFilter by remember { mutableStateOf("Tümü") }
    var selectedCatalogBearing by remember { mutableStateOf<BearingCatalogEntity?>(null) }
    var detailDialogBearing by remember { mutableStateOf<BearingCatalogEntity?>(null) }

    fun applyBearingToCalculator(b: BearingCatalogEntity) {
        activeBearingEntity = b
        selectedCategory = when {
            b.category.contains("Açısal", ignoreCase = true) || b.category.contains("Eğik", ignoreCase = true) -> BearingCategory.ANGULAR_CONTACT_BALL
            b.category.contains("Silindirik", ignoreCase = true) -> BearingCategory.CYLINDRICAL_ROLLER
            b.category.contains("Konik", ignoreCase = true) -> BearingCategory.TAPERED_ROLLER
            b.category.contains("Oynak", ignoreCase = true) -> BearingCategory.SPHERICAL_ROLLER
            b.category.contains("Eksenel", ignoreCase = true) -> BearingCategory.THRUST_BALL
            else -> BearingCategory.DEEP_GROOVE_BALL
        }
        selectedBearingCode = "${b.manufacturer} ${b.code}"
        dynCapacityC = b.dynamicRatingC_kN.toString()
        statCapacityC0 = b.staticRatingC0_kN.toString()
        speedLimitRpm = b.speedLimitRpm
        catalogFilterD = b.innerDiameterMm.toInt().toString()
        catalogFilterOuterD = b.outerDiameterMm.toInt().toString()
        catalogFilterB = b.widthMm.toInt().toString()
        isCalculationSaved = false
    }

    LaunchedEffect(catalogBearing) {
        if (catalogBearing != null) {
            applyBearingToCalculator(catalogBearing)
        }
    }

    // Back handler
    BackHandler(enabled = activeView != BearingScreenView.HUB) {
        activeView = BearingScreenView.HUB
    }

    // Dialog states
    var showFailureAnalysisDialog by remember { mutableStateOf(false) }
    var showMaintenanceGuideDialog by remember { mutableStateOf(false) }
    var showComparisonDialog by remember { mutableStateOf(false) }
    var showEquivalentDialog by remember { mutableStateOf(false) }
    var showStandardsDialog by remember { mutableStateOf(false) }

    // Real ISO 281 + ISO 76 Engine Calculation
    val cVal = dynCapacityC.replace(",", ".").toDoubleOrNull() ?: 14.8
    val c0Val = statCapacityC0.replace(",", ".").toDoubleOrNull() ?: 7.8
    val frVal = frLoadKn.replace(",", ".").toDoubleOrNull() ?: 4.5
    val faVal = faLoadKn.replace(",", ".").toDoubleOrNull() ?: 1.2
    val pDirectVal = equivLoadPInput.replace(",", ".").toDoubleOrNull() ?: 4.5
    val nVal = rpmInput.replace(",", ".").toDoubleOrNull() ?: 1800.0
    val targetHVal = targetHoursInput.replace(",", ".").toDoubleOrNull() ?: 20000.0
    val relVal = reliabilityPercent.replace(",", ".").toDoubleOrNull() ?: 90.0

    val calcResult = remember(
        selectedCategory, selectedBearingCode, cVal, c0Val, frVal, faVal, pDirectVal,
        nVal, targetHVal, isAdvancedMode, customX, customY, speedLimitRpm
    ) {
        if (isAdvancedMode) {
            BearingCalculator.calculateBearingLife(
                radialLoadFr_kN = frVal,
                axialLoadFa_kN = faVal,
                dynamicRatingC_kN = cVal,
                staticRatingC0_kN = c0Val,
                operatingRpm = nVal,
                targetHours = targetHVal,
                category = selectedCategory,
                customX = customX.replace(",", ".").toDoubleOrNull(),
                customY = customY.replace(",", ".").toDoubleOrNull(),
                bearingCode = selectedBearingCode,
                speedLimitRpm = speedLimitRpm
            )
        } else {
            // In Temel mode, user enters Equivalent Load P directly (Fr = P, Fa = 0, X=1, Y=0)
            BearingCalculator.calculateBearingLife(
                radialLoadFr_kN = pDirectVal,
                axialLoadFa_kN = 0.0,
                dynamicRatingC_kN = cVal,
                staticRatingC0_kN = c0Val,
                operatingRpm = nVal,
                targetHours = targetHVal,
                category = selectedCategory,
                customX = 1.0,
                customY = 0.0,
                bearingCode = selectedBearingCode,
                speedLimitRpm = speedLimitRpm
            )
        }
    }

    val a1Factor = reliabilityA1Factor(relVal)
    val aIsoFactor = operatingCondition.aIsoFactor
    val lnmRevsMillions = calcResult.lifeL10RevolutionsMillions * a1Factor * aIsoFactor
    val lnmhHours = calcResult.lifeL10hHours * a1Factor * aIsoFactor
    val loadRatioCp = cVal / calcResult.equivalentDynamicLoadP_kN.coerceAtLeast(0.001)

    val toolFavKey = "TOOL|bearing"
    val isToolFavorited = toolFavKey in favoriteKeys

    val currentCalcEntity = remember(calcResult, selectedBearingCode, lnmhHours, relVal) {
        CalculationEntity(
            title = "Rulman: $selectedBearingCode",
            category = "Rulman",
            inputSummary = "C=${calcResult.dynamicRatingC_kN} kN, C0=${calcResult.staticRatingC0_kN} kN, P=${String.format("%.3f", calcResult.equivalentDynamicLoadP_kN)} kN, n=${calcResult.operatingRpm.toInt()} rpm",
            resultSummary = "L10h=${String.format("%.0f", calcResult.lifeL10hHours)} saat, Lnmh=${String.format("%.0f", lnmhHours)} saat (%${relVal.toInt()}), s0=${String.format("%.2f", calcResult.staticSafetyFactorS0)}",
            formulaUsed = "L10=(C/P)^p, Lnm=a1*aISO*L10, L10h=(10^6/(60*n))*L10, s0=C0/P0",
            calculationSteps = calcResult.formulaSteps
        )
    }

    val calcFavKey = remember(currentCalcEntity) {
        FavoriteKeyBuilder.forCalculation("bearing", currentCalcEntity.title, currentCalcEntity.inputSummary)
    }
    val isCalcFavorited = calcFavKey in favoriteKeys || isCalculationSaved

    fun saveAndFavoriteCalculation() {
        coroutineScope.launch {
            repository.save(currentCalcEntity)
            val favRepo = favoriteRepository
            if (favRepo != null) {
                favRepo.toggleCalculationFavorite(
                    calculation = currentCalcEntity,
                    explicitModuleKey = "bearing",
                    explicitItemType = "Rulman Hesaplama"
                ).onSuccess { nowFav ->
                    isCalculationSaved = nowFav
                    Toast.makeText(
                        context,
                        if (nowFav) "Rulman hesabı favorilere eklendi ve geçmişe kaydedildi" else "Favorilerden çıkarıldı",
                        Toast.LENGTH_SHORT
                    ).show()
                }.onFailure {
                    isCalculationSaved = true
                    Toast.makeText(context, "Hesaplama geçmişe kaydedildi", Toast.LENGTH_SHORT).show()
                }
            } else {
                isCalculationSaved = true
                Toast.makeText(context, "Hesaplama geçmişe kaydedildi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun shareCalculation() {
        val reportText = """
            KAPLAN MEKANİK PRO - RULMAN HESAPLAMA RAPORU
            Rulman: $selectedBearingCode (${selectedCategory.label})
            ---------------------------------------------------
            GİRİŞ PARAMETRELERİ:
            • Dinamik Yük Kapasitesi (C): ${calcResult.dynamicRatingC_kN} kN
            • Statik Yük Kapasitesi (C0): ${calcResult.staticRatingC0_kN} kN
            • Eşdeğer Dinamik Yük (P): ${String.format("%.3f", calcResult.equivalentDynamicLoadP_kN)} kN
            • Çalışma Devri (n): ${calcResult.operatingRpm.toInt()} rpm
            • Güvenilirlik (R): %$reliabilityPercent (a1=$a1Factor)
            • Çalışma Koşulu: ${operatingCondition.label} (a_ISO=$aIsoFactor)
            ---------------------------------------------------
            HESAPLAMA SONUÇLARI (ISO 281 & ISO 76):
            • Temel Nominal Ömür (L10h): ${String.format("%,.0f", calcResult.lifeL10hHours)} saat
            • Düzeltilmiş Ömür (Lnmh): ${String.format("%,.0f", lnmhHours)} saat
            • Ömür (Milyon Devir L10): ${String.format("%.3f", calcResult.lifeL10RevolutionsMillions)} milyon
            • Statik Emniyet (s0): ${String.format("%.2f", calcResult.staticSafetyFactorS0)}
            • Yükleme Oranı (C/P): ${String.format("%.2f", loadRatioCp)}
            • Değerlendirme: ${calcResult.engineeringAdvice}
        """.trimIndent()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, reportText)
        }
        context.startActivity(Intent.createChooser(intent, "Rulman Raporunu Paylaş"))
    }

    fun exportPdfReport() {
        val resultRows = listOf(
            Pair("Temel Nominal Ömür (L10h)", "${String.format("%,.0f", calcResult.lifeL10hHours)} saat"),
            Pair("Düzeltilmiş Nominal Ömür (Lnmh)", "${String.format("%,.0f", lnmhHours)} saat"),
            Pair("Milyon Devir Ömrü (L10 / Lnm)", "${String.format("%.3f", calcResult.lifeL10RevolutionsMillions)} / ${String.format("%.3f", lnmRevsMillions)} milyon"),
            Pair("Statik Emniyet Katsayısı (s0)", String.format("%.2f", calcResult.staticSafetyFactorS0)),
            Pair("Eşdeğer Dinamik Yük (P)", "${String.format("%.3f", calcResult.equivalentDynamicLoadP_kN)} kN"),
            Pair("Yükleme Oranı (C/P)", String.format("%.2f", loadRatioCp)),
            Pair("Gerekli Min. Dinamik Kapasite (C_req)", "${String.format("%.2f", calcResult.requiredDynamicRatingC_kN)} kN")
        )
        PdfReportGenerator.generateAndShareReport(
            context = context,
            calculationTitle = "Rulman Ömür ve Kapasite Raporu ($selectedBearingCode)",
            category = "Makine ve Mekanik Sistemler",
            inputs = listOf(
                Pair("Rulman Kodu & Tipi", "$selectedBearingCode (${selectedCategory.label})"),
                Pair("Dinamik Yük Kapasitesi (C)", "${calcResult.dynamicRatingC_kN} kN"),
                Pair("Statik Yük Kapasitesi (C0)", "${calcResult.staticRatingC0_kN} kN"),
                Pair("Radyal / Eşdeğer Yük", "${String.format("%.3f", calcResult.equivalentDynamicLoadP_kN)} kN"),
                Pair("Çalışma Devri (n)", "${calcResult.operatingRpm.toInt()} d/dk"),
                Pair("Hedef Ömür (Lh)", "${calcResult.targetHours.toInt()} saat"),
                Pair("Güvenilirlik (R) & Koşul", "%$reliabilityPercent (a1=$a1Factor), ${operatingCondition.label} (a_ISO=$aIsoFactor)")
            ),
            formulas = listOf(
                "ISO 281 Nominal Ömür: L10 = (C / P)^p (Bilyalı: p=3, Makaralı: p=10/3)",
                "ISO 281 Saat Ömrü: L10h = (10^6 / (60 × n)) × L10",
                "ISO 281 Düzeltilmiş Ömür: Lnm = a1 × a_ISO × L10",
                "ISO 76 Statik Emniyet: s0 = C0 / P0"
            ),
            steps = calcResult.formulaSteps.lines() + listOf(
                "Düzeltilmiş Ömür: Lnmh = $a1Factor × $aIsoFactor × ${String.format("%.0f", calcResult.lifeL10hHours)} = ${String.format("%.0f", lnmhHours)} saat"
            ),
            results = resultRows,
            technicalNotes = "${calcResult.engineeringAdvice} Kaynak: ISO 281, ISO 76, ${activeBearingEntity?.catalogSource ?: "Doğrulanmış yerel rulman kataloğu"}. Üreticiye özel doğrulanmamış katsayı varsayılmamıştır."
        )
    }

    val layoutInfo = LocalKaplanLayoutInfo.current

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF060709))
        ) {
            // ==========================================
            // TOP HEADER (Consistent Kaplan Branding)
            // ==========================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F))))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (activeView != BearingScreenView.HUB) activeView = BearingScreenView.HUB
                            else onNavigateBack()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_navigate_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    BearingEmblemBadge(modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "KAPLAN",
                            style = TextStyle(
                                brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFE5E7EB), Color(0xFF9CA3AF))),
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                        )
                        Text(
                            text = "MEKANİK PRO",
                            color = KaplanOrangePrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                IconButton(
                    onClick = {
                        coroutineScope.launch {
                            favoriteRepository?.toggleBookmark(
                                uniqueKey = toolFavKey,
                                itemType = "Araç",
                                moduleKey = "bearing",
                                title = "Rulman Seçimi ve Hesaplama",
                                subtitle = "Rulman kataloğu, seçim, ömür ve yük analizi"
                            )?.onSuccess { added ->
                                Toast.makeText(
                                    context,
                                    if (added) "Rulman modülü favorilere eklendi" else "Favorilerden çıkarıldı",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isToolFavorited) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "Favori",
                        tint = if (isToolFavorited) KaplanOrangePrimary else Color(0xFFD4D8DF),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // ==========================================
            // MAIN VIEWPORT CONTENT
            // ==========================================
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.wideContentMaxWidth)
                        .fillMaxSize()
                ) {
                    when (activeView) {
                        BearingScreenView.HUB -> BearingHubContent(
                            onOpenSelection = { activeView = BearingScreenView.SELECTION },
                            onOpenCalculator = { activeView = BearingScreenView.CALCULATOR },
                            onOpenCatalog = {
                                if (onOpenCatalog != null) onOpenCatalog()
                                else {
                                    catalogTabMode = 0
                                    activeView = BearingScreenView.CATALOG
                                }
                            },
                            onOpenBrandSearch = {
                                if (onOpenCatalog != null) onOpenCatalog()
                                else {
                                    catalogTabMode = 2
                                    activeView = BearingScreenView.CATALOG
                                }
                            },
                            onOpenComparison = { showComparisonDialog = true },
                            onOpenEquivalent = { showEquivalentDialog = true },
                            onOpenFailureAnalysis = { showFailureAnalysisDialog = true },
                            onOpenMaintenance = { showMaintenanceGuideDialog = true },
                            onOpenStandards = { showStandardsDialog = true }
                        )

                        BearingScreenView.SELECTION -> BearingSelectionByLoadContent(
                            allBearings = allCatalogBearings,
                            onSelectBearing = { chosen ->
                                applyBearingToCalculator(chosen)
                                activeView = BearingScreenView.CALCULATOR
                            }
                        )

                        BearingScreenView.CATALOG -> BearingInScreenCatalogContent(
                            allBearings = allCatalogBearings,
                            favoriteKeys = favoriteKeys,
                            tabMode = catalogTabMode,
                            onTabModeChange = { catalogTabMode = it },
                            searchText = catalogSearchText,
                            onSearchTextChange = { catalogSearchText = it },
                            innerD = catalogFilterD,
                            outerD = catalogFilterOuterD,
                            widthB = catalogFilterB,
                            onInnerDChange = { catalogFilterD = it },
                            onOuterDChange = { catalogFilterOuterD = it },
                            onWidthBChange = { catalogFilterB = it },
                            brandFilter = catalogBrandFilter,
                            onBrandFilterChange = { catalogBrandFilter = it },
                            typeFilter = catalogTypeFilter,
                            onTypeFilterChange = { catalogTypeFilter = it },
                            seriesFilter = catalogSeriesFilter,
                            onSeriesFilterChange = { catalogSeriesFilter = it },
                            selectedBearing = selectedCatalogBearing,
                            onSelectBearing = { selectedCatalogBearing = it },
                            onOpenDetail = { detailDialogBearing = it },
                            onToggleFavorite = { b ->
                                coroutineScope.launch {
                                    favoriteRepository?.toggleBearingFavorite(b)?.onSuccess { nowFav ->
                                        Toast.makeText(
                                            context,
                                            if (nowFav) "${b.code} favorilere eklendi" else "${b.code} favorilerden çıkarıldı",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            onProceedToCalculate = { b ->
                                applyBearingToCalculator(b)
                                activeView = BearingScreenView.CALCULATOR
                            }
                        )

                        BearingScreenView.CALCULATOR -> BearingCalculatorContent(
                            activeTab = activeCalcTab,
                            onTabChange = { activeCalcTab = it },
                            selectedCategory = selectedCategory,
                            onCategoryChange = { selectedCategory = it; isCalculationSaved = false },
                            bearingCode = selectedBearingCode,
                            catalogSource = activeBearingEntity?.catalogSource,
                            dynC = dynCapacityC,
                            onDynCChange = { dynCapacityC = it; isCalculationSaved = false },
                            statC0 = statCapacityC0,
                            onStatC0Change = { statCapacityC0 = it; isCalculationSaved = false },
                            equivP = equivLoadPInput,
                            onEquivPChange = { equivLoadPInput = it; isCalculationSaved = false },
                            fr = frLoadKn,
                            onFrChange = { frLoadKn = it; isCalculationSaved = false },
                            fa = faLoadKn,
                            onFaChange = { faLoadKn = it; isCalculationSaved = false },
                            rpm = rpmInput,
                            onRpmChange = { rpmInput = it; isCalculationSaved = false },
                            targetHours = targetHoursInput,
                            onTargetHoursChange = { targetHoursInput = it; isCalculationSaved = false },
                            reliability = reliabilityPercent,
                            onReliabilityChange = { reliabilityPercent = it; isCalculationSaved = false },
                            operatingCondition = operatingCondition,
                            onOperatingConditionChange = { operatingCondition = it; isCalculationSaved = false },
                            isAdvanced = isAdvancedMode,
                            onAdvancedToggle = { isAdvancedMode = !isAdvancedMode },
                            customX = customX,
                            onCustomXChange = { customX = it; isCalculationSaved = false },
                            customY = customY,
                            onCustomYChange = { customY = it; isCalculationSaved = false },
                            result = calcResult,
                            a1Factor = a1Factor,
                            aIsoFactor = aIsoFactor,
                            lnmhHours = lnmhHours,
                            lnmRevsMillions = lnmRevsMillions,
                            loadRatioCp = loadRatioCp,
                            dMm = activeBearingEntity?.innerDiameterMm ?: (catalogFilterD.toDoubleOrNull() ?: 25.0),
                            outerDMm = activeBearingEntity?.outerDiameterMm ?: (catalogFilterOuterD.toDoubleOrNull() ?: 52.0),
                            bMm = activeBearingEntity?.widthMm ?: (catalogFilterB.toDoubleOrNull() ?: 15.0),
                            isFavorited = isCalcFavorited,
                            onOpenCatalogPicker = {
                                if (onOpenDimensionFinder != null) onOpenDimensionFinder()
                                else activeView = BearingScreenView.CATALOG
                            },
                            onSaveFavorite = { saveAndFavoriteCalculation() },
                            onShare = { shareCalculation() },
                            onGeneratePdf = { exportPdfReport() }
                        )
                    }
                }
            }
        }
    }

    // ==========================================
    // REAL ROOM-BACKED DIALOGS
    // ==========================================
    detailDialogBearing?.let { b ->
        val isFav = FavoriteKeyBuilder.forBearing(b.manufacturer, b.code) in favoriteKeys
        BearingDetailDialog(
            bearing = b,
            isFavorite = isFav,
            onToggleFavorite = {
                coroutineScope.launch {
                    favoriteRepository?.toggleBearingFavorite(b)
                }
            },
            onDismiss = { detailDialogBearing = null },
            onUseInCalculation = {
                detailDialogBearing = null
                applyBearingToCalculator(b)
                activeView = BearingScreenView.CALCULATOR
            }
        )
    }

    if (showComparisonDialog) {
        BearingRoomComparisonPickerDialog(
            allCatalogBearings = allCatalogBearings,
            onDismiss = { showComparisonDialog = false },
            onSelectForCalculation = { chosen ->
                applyBearingToCalculator(chosen)
                activeView = BearingScreenView.CALCULATOR
            }
        )
    }

    if (showEquivalentDialog) {
        BearingRoomEquivalentFinderDialog(
            allCatalogBearings = allCatalogBearings,
            initialBearingCode = selectedBearingCode,
            onDismiss = { showEquivalentDialog = false },
            onSelectBearing = { chosen ->
                applyBearingToCalculator(chosen)
                activeView = BearingScreenView.CALCULATOR
            }
        )
    }

    if (showFailureAnalysisDialog) {
        BearingFailureAnalysisDialog(onDismiss = { showFailureAnalysisDialog = false })
    }

    if (showMaintenanceGuideDialog) {
        BearingMaintenanceGuideDialog(
            outerDMm = activeBearingEntity?.outerDiameterMm ?: (catalogFilterOuterD.toDoubleOrNull() ?: 52.0),
            widthBMm = activeBearingEntity?.widthMm ?: (catalogFilterB.toDoubleOrNull() ?: 15.0),
            onDismiss = { showMaintenanceGuideDialog = false }
        )
    }

    if (showStandardsDialog) {
        BearingStandardsDialog(onDismiss = { showStandardsDialog = false })
    }
}

// =========================================================================
// SCREEN 1: RULMAN ANA EKRANI (HUB)
// =========================================================================

@Composable
private fun BearingHubContent(
    onOpenSelection: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenBrandSearch: () -> Unit,
    onOpenComparison: () -> Unit,
    onOpenEquivalent: () -> Unit,
    onOpenFailureAnalysis: () -> Unit,
    onOpenMaintenance: () -> Unit,
    onOpenStandards: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F))))
                    .border(
                        BorderStroke(1.5.dp, Brush.linearGradient(listOf(KaplanOrangePrimary, Color(0xFFFF8C00), KaplanOrangePrimary))),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(14.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ChromeBallBearingIcon(modifier = Modifier.size(66.dp))
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rulman Seçimi ve Hesaplama",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Rulman kataloğu, seçim, ömür ve yük analizi hesaplamaları",
                            color = Color(0xFF9CA3AF),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // 5 Hızlı Erişim Sekmesi: [Hesaplama] [Katalog] [Markalar] [Standartlar] [Kılavuz]
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BearingQuickTabPill(Icons.Default.Calculate, "Hesaplama", isActive = true, onClick = onOpenCalculator, modifier = Modifier.weight(1f))
                BearingQuickTabPill(Icons.AutoMirrored.Filled.MenuBook, "Katalog", isActive = false, onClick = onOpenCatalog, modifier = Modifier.weight(1f))
                BearingQuickTabPill(Icons.Default.Layers, "Markalar", isActive = false, onClick = onOpenBrandSearch, modifier = Modifier.weight(1f))
                BearingQuickTabPill(Icons.Default.Tune, "Standartlar", isActive = false, onClick = onOpenStandards, modifier = Modifier.weight(1f))
                BearingQuickTabPill(Icons.Default.Build, "Kılavuz", isActive = false, onClick = onOpenMaintenance, modifier = Modifier.weight(1f))
            }
        }

        // 8 Menü Seçeneği
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BearingMenuRowCard(
                    icon = { ChromeBallBearingIcon(modifier = Modifier.size(38.dp)) },
                    title = "Rulman Seçimi",
                    subtitle = "Yük, devir ve ömür değerlerine göre uygun rulman seçin",
                    testTag = "menu_bearing_selection",
                    onClick = onOpenSelection
                )
                BearingMenuRowCard(
                    icon = {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF23262E)),
                            contentAlignment = Alignment.Center
                        ) { Text("Σ", color = KaplanOrangePrimary, fontSize = 22.sp, fontWeight = FontWeight.Black) }
                    },
                    title = "Rulman Hesaplama",
                    subtitle = "Dinamik, statik yük ve ISO 281 / ISO 76 ömür hesabı",
                    testTag = "menu_bearing_calculator",
                    onClick = onOpenCalculator
                )
                BearingMenuRowCard(
                    icon = {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF23262E)),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(22.dp)) }
                    },
                    title = "Rulman Kataloğu",
                    subtitle = "Tüm rulman serileri, ölçüleri ve Room katalog kayıtları",
                    testTag = "menu_bearing_catalog",
                    onClick = onOpenCatalog
                )
                BearingMenuRowCard(
                    icon = {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2D3139)),
                            contentAlignment = Alignment.Center
                        ) { Text("SKF", color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.Black) }
                    },
                    title = "Markalara Göre Arama",
                    subtitle = "SKF, FAG, NSK, NTN, TIMKEN, JTEKT KOYO",
                    testTag = "menu_bearing_brands",
                    onClick = onOpenBrandSearch
                )
                BearingMenuRowCard(
                    icon = {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF23262E)),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.Compare, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(22.dp)) }
                    },
                    title = "Rulman Karşılaştırma",
                    subtitle = "Birden fazla rulmanı teknik olarak karşılaştırın",
                    testTag = "menu_bearing_comparison",
                    onClick = onOpenComparison
                )
                BearingMenuRowCard(
                    icon = {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF23262E)),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(22.dp)) }
                    },
                    title = "Eşdeğer Rulman Bul",
                    subtitle = "Farklı markalar arasında doğrulanmış eşdeğer bulma",
                    testTag = "menu_bearing_equivalent",
                    onClick = onOpenEquivalent
                )
                BearingMenuRowCard(
                    icon = {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF23262E)),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.Warning, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(22.dp)) }
                    },
                    title = "Rulman Arıza Analizi",
                    subtitle = "ISO 15243 arıza nedenleri ve çözüm önerileri",
                    testTag = "menu_bearing_failure",
                    onClick = onOpenFailureAnalysis
                )
                BearingMenuRowCard(
                    icon = {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF23262E)),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.Build, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(22.dp)) }
                    },
                    title = "Montaj ve Bakım Rehberi",
                    subtitle = "Doğru montaj, yağlama ve bakım önerileri",
                    testTag = "menu_bearing_maintenance",
                    onClick = onOpenMaintenance
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

// =========================================================================
// RULMAN SEÇİMİ (Yük, Devir ve Ömre Göre Room Veritabanından Seçim)
// =========================================================================

@Composable
private fun BearingSelectionByLoadContent(
    allBearings: List<BearingCatalogEntity>,
    onSelectBearing: (BearingCatalogEntity) -> Unit
) {
    var frInput by remember { mutableStateOf("4.5") }
    var faInput by remember { mutableStateOf("1.2") }
    var rpmInput by remember { mutableStateOf("1500") }
    var targetHoursInput by remember { mutableStateOf("20000") }
    var shaftDInput by remember { mutableStateOf("25") }

    val fr = frInput.replace(",", ".").toDoubleOrNull() ?: 4.5
    val fa = faInput.replace(",", ".").toDoubleOrNull() ?: 1.2
    val rpm = rpmInput.replace(",", ".").toDoubleOrNull() ?: 1500.0
    val targetH = targetHoursInput.replace(",", ".").toDoubleOrNull() ?: 20000.0
    val shaftD = shaftDInput.toDoubleOrNull()

    val recommendedList = remember(allBearings, fr, fa, rpm, targetH, shaftD) {
        allBearings
            .filter { shaftD == null || it.innerDiameterMm == shaftD }
            .map { b ->
                val cat = when {
                    b.category.contains("Açısal", true) || b.category.contains("Eğik", true) -> BearingCategory.ANGULAR_CONTACT_BALL
                    b.category.contains("Silindirik", true) -> BearingCategory.CYLINDRICAL_ROLLER
                    b.category.contains("Konik", true) -> BearingCategory.TAPERED_ROLLER
                    b.category.contains("Oynak", true) -> BearingCategory.SPHERICAL_ROLLER
                    b.category.contains("Eksenel", true) -> BearingCategory.THRUST_BALL
                    else -> BearingCategory.DEEP_GROOVE_BALL
                }
                val res = BearingCalculator.calculateBearingLife(
                    radialLoadFr_kN = fr,
                    axialLoadFa_kN = fa,
                    dynamicRatingC_kN = b.dynamicRatingC_kN,
                    staticRatingC0_kN = b.staticRatingC0_kN,
                    operatingRpm = rpm,
                    targetHours = targetH,
                    category = cat,
                    bearingCode = b.code,
                    speedLimitRpm = b.speedLimitRpm
                )
                Pair(b, res)
            }
            .sortedByDescending { it.second.isLifeSatisfied && it.second.isSpeedSafe && it.second.isStaticSafe }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Yük, Devir ve Ömre Göre Rulman Seçimi", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Mil çapı (d) ve çalışma şartlarını girin; yerel katalogdaki uygun rulmanlar otomatik değerlendirilir.", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                    BearingCleanParameterInputRow("Mil Çapı d (opsiyonel)", shaftDInput, "mm", { shaftDInput = it })
                    BearingCleanParameterInputRow("Radyal Yük (Fr)", frInput, "kN", { frInput = it })
                    BearingCleanParameterInputRow("Eksenel Yük (Fa)", faInput, "kN", { faInput = it })
                    BearingCleanParameterInputRow("Çalışma Devri (n)", rpmInput, "rpm", { rpmInput = it })
                    BearingCleanParameterInputRow("Hedef Ömür (Lh)", targetHoursInput, "saat", { targetHoursInput = it })
                }
            }
        }

        item {
            Text(
                text = "Uygunluk Sıralaması (${recommendedList.size} Kayıt)",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
            )
        }

        items(recommendedList.take(25), key = { it.first.id }) { (b, res) ->
            val ok = res.isLifeSatisfied && res.isSpeedSafe && res.isStaticSafe
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF111317))
                    .border(1.dp, if (ok) KaplanSuccessGreen.copy(alpha = 0.7f) else Color(0xFF2D3139), RoundedCornerShape(12.dp))
                    .clickable { onSelectBearing(b) }
                    .padding(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ChromeBallBearingIcon(modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${b.manufacturer} ${b.code}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text("${b.category} • d=${b.innerDiameterMm.toInt()}×D=${b.outerDiameterMm.toInt()}×B=${b.widthMm.toInt()}", color = Color(0xFF9CA3AF), fontSize = 11.sp)
                        Text(
                            text = "L10h = ${String.format("%,.0f", res.lifeL10hHours)} saat • s0 = ${String.format("%.2f", res.staticSafetyFactorS0)} • ${if (ok) "UYGUN" else "KAPASİTE / DEVİR DİKKAT"}",
                            color = if (ok) KaplanSuccessGreen else KaplanWarningOrange,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text("Seç ›", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

// =========================================================================
// SCREEN 2: RULMAN KATALOĞU (Room-Backed)
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BearingInScreenCatalogContent(
    allBearings: List<BearingCatalogEntity>,
    favoriteKeys: Set<String>,
    tabMode: Int,
    onTabModeChange: (Int) -> Unit,
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    innerD: String,
    outerD: String,
    widthB: String,
    onInnerDChange: (String) -> Unit,
    onOuterDChange: (String) -> Unit,
    onWidthBChange: (String) -> Unit,
    brandFilter: String,
    onBrandFilterChange: (String) -> Unit,
    typeFilter: String,
    onTypeFilterChange: (String) -> Unit,
    seriesFilter: String,
    onSeriesFilterChange: (String) -> Unit,
    selectedBearing: BearingCatalogEntity?,
    onSelectBearing: (BearingCatalogEntity) -> Unit,
    onOpenDetail: (BearingCatalogEntity) -> Unit,
    onToggleFavorite: (BearingCatalogEntity) -> Unit,
    onProceedToCalculate: (BearingCatalogEntity) -> Unit
) {
    val brands = listOf("Tümü", "SKF", "FAG", "NSK", "NTN", "TIMKEN", "JTEKT KOYO")
    val seriesList = listOf("Tümü", "6000", "6200", "6300", "7200", "7300", "30200", "22200", "NU 200")
    val types = listOf("Tümü", "Derin Oluklu", "Açısal", "Silindirik", "Konik", "Oynak")

    val filteredBearings = remember(
        allBearings, tabMode, searchText, innerD, outerD, widthB,
        brandFilter, typeFilter, seriesFilter, favoriteKeys
    ) {
        val dTarget = innerD.replace(",", ".").toDoubleOrNull()
        val dOuterTarget = outerD.replace(",", ".").toDoubleOrNull()
        val bTarget = widthB.replace(",", ".").toDoubleOrNull()
        val cleanQuery = searchText.trim()

        allBearings.filter { b ->
            val brandOk = when (brandFilter) {
                "Tümü" -> true
                "JTEKT KOYO" -> b.manufacturer.contains("KOYO", ignoreCase = true)
                else -> b.manufacturer.equals(brandFilter, ignoreCase = true)
            }
            val typeOk = typeFilter == "Tümü" || b.category.contains(typeFilter, ignoreCase = true)
            val seriesOk = seriesFilter == "Tümü" || b.series.contains(seriesFilter, ignoreCase = true)
            val queryOk = cleanQuery.isEmpty() ||
                b.code.contains(cleanQuery, ignoreCase = true) ||
                b.series.contains(cleanQuery, ignoreCase = true) ||
                b.manufacturer.contains(cleanQuery, ignoreCase = true)
            val dimOk = if (tabMode == 0 && (dTarget != null || dOuterTarget != null || bTarget != null)) {
                val md = dTarget == null || b.innerDiameterMm == dTarget
                val mD = dOuterTarget == null || b.outerDiameterMm == dOuterTarget
                val mB = bTarget == null || b.widthMm == bTarget
                md && mD && mB
            } else true
            val favOk = if (tabMode == 3) {
                FavoriteKeyBuilder.forBearing(b.manufacturer, b.code) in favoriteKeys
            } else true

            brandOk && typeOk && seriesOk && queryOk && dimOk && favOk
        }
    }

    val activeSelected = selectedBearing ?: filteredBearings.firstOrNull() ?: allBearings.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F))))
                    .border(
                        BorderStroke(1.5.dp, Brush.linearGradient(listOf(KaplanOrangePrimary, Color(0xFFFF8C00), KaplanOrangePrimary))),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(14.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ChromeBallBearingIcon(modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rulman Kataloğu", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ölçülere, seriye ve markaya göre rulman arayın (${allBearings.size} Doğrulanmış Kayıt).",
                            color = Color(0xFF9CA3AF),
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }

        // 4 Filter Pills
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BearingQuickTabPill(Icons.Default.Search, "Arama", tabMode == 0, { onTabModeChange(0) }, Modifier.weight(1f), "tab_catalog_mode_DIMENSION")
                BearingQuickTabPill(Icons.Default.Layers, "Seriler", tabMode == 1, { onTabModeChange(1) }, Modifier.weight(1f), "tab_catalog_mode_CODE")
                BearingQuickTabPill(Icons.Default.Tune, "Markalar", tabMode == 2, { onTabModeChange(2) }, Modifier.weight(1f), "tab_catalog_mode_BRAND_AND_TYPE")
                BearingQuickTabPill(Icons.Default.Favorite, "Favoriler", tabMode == 3, { onTabModeChange(3) }, Modifier.weight(1f), "tab_catalog_mode_FAVORITES")
            }
        }

        // Dimension & Code Search Panel
        item {
            KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Code search input
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0B0C0F))
                            .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchText.isEmpty()) {
                                Text("Rulman kodu veya seri ara (örn: 6205, 30205, NU)...", color = Color(0xFF7D8594), fontSize = 12.sp)
                            }
                            BasicTextField(
                                value = searchText,
                                onValueChange = onSearchTextChange,
                                textStyle = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                cursorBrush = SolidColor(KaplanOrangePrimary),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchText.isNotEmpty()) {
                            Icon(Icons.Default.Clear, contentDescription = "Temizle", tint = Color(0xFF9CA3AF), modifier = Modifier.size(18.dp).clickable { onSearchTextChange("") })
                        }
                    }

                    if (tabMode == 0) {
                        BearingDimensionDropdownRow("İç Çap (d)", innerD, listOf("10", "12", "15", "17", "20", "25", "30", "35", "40", "50", "60"), onInnerDChange)
                        BearingDimensionDropdownRow("Dış Çap (D)", outerD, listOf("26", "30", "32", "35", "42", "47", "52", "62", "72", "80", "90", "110"), onOuterDChange)
                        BearingDimensionDropdownRow("Genişlik (B)", widthB, listOf("8", "9", "10", "11", "12", "14", "15", "16", "17", "18", "20", "23"), onWidthBChange)
                    }

                    if (tabMode == 1) {
                        Text("Rulman Serileri:", color = Color(0xFF9CA3AF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(seriesList) { ser ->
                                val isSel = seriesFilter == ser
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) KaplanOrangePrimary else Color(0xFF0B0C0F))
                                        .border(1.dp, if (isSel) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                        .clickable { onSeriesFilterChange(ser) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(ser, color = if (isSel) Color(0xFF060709) else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // 6 Manufacturer Brand Chips
                    Text("Markalar (SKF, FAG, NSK, NTN, TIMKEN, JTEKT KOYO):", color = Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(brands) { br ->
                            val isSel = brandFilter == br
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) KaplanOrangePrimary else Color(0xFF0B0C0F))
                                    .border(1.dp, if (isSel) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                    .clickable { onBrandFilterChange(br) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(br, color = if (isSel) Color(0xFF060709) else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (tabMode == 2) {
                        Text("Rulman Tipi:", color = Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(types) { tp ->
                                val isSel = typeFilter == tp
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) Color(0xFFD4D8DF) else Color(0xFF0B0C0F))
                                        .border(1.dp, if (isSel) Color(0xFFD4D8DF) else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                        .clickable { onTypeFilterChange(tp) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(tp, color = if (isSel) Color(0xFF060709) else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Results header
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = KaplanSuccessGreen, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Arama Sonuçları (${filteredBearings.size} adet)", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        items(filteredBearings, key = { it.id }) { item ->
            val isSelected = activeSelected?.id == item.id
            val isFav = FavoriteKeyBuilder.forBearing(item.manufacturer, item.code) in favoriteKeys
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) Color(0xFF1D2028) else Color(0xFF111317))
                    .border(1.dp, if (isSelected) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(12.dp))
                    .clickable { onSelectBearing(item) }
                    .padding(10.dp)
            ) {
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        ChromeBallBearingIcon(modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.manufacturer} • ${item.code}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            Text(item.category, color = Color(0xFFD4D8DF), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(onClick = { onToggleFavorite(item) }, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "Favori",
                                tint = if (isFav) KaplanOrangePrimary else Color(0xFF9CA3AF)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("d: ${item.innerDiameterMm.toInt()} mm", color = Color(0xFFE5E7EB), fontSize = 11.sp)
                        Text("D: ${item.outerDiameterMm.toInt()} mm", color = Color(0xFFE5E7EB), fontSize = 11.sp)
                        val bStr = if (item.widthMm % 1.0 == 0.0) item.widthMm.toInt().toString() else item.widthMm.toString()
                        Text("B: $bStr mm", color = Color(0xFFE5E7EB), fontSize = 11.sp)
                        Text("C: ${item.dynamicRatingC_kN} kN", color = KaplanSuccessGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("C₀: ${item.staticRatingC0_kN} kN", color = Color(0xFFD4D8DF), fontSize = 11.sp)
                    }
                    Text("Kaynak: ${item.catalogSource}", color = Color(0xFF7D8594), fontSize = 9.5.sp)
                }
            }
        }

        // Bottom Selected Bearing Summary Card
        if (activeSelected != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F))))
                        .border(BorderStroke(1.2.dp, KaplanOrangePrimary.copy(alpha = 0.8f)), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        ChromeBallBearingIcon(modifier = Modifier.size(50.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${activeSelected.manufacturer} ${activeSelected.code}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                            Text(activeSelected.category, color = Color(0xFFD4D8DF), fontSize = 11.sp)
                            Text("C=${activeSelected.dynamicRatingC_kN} kN | C₀=${activeSelected.staticRatingC0_kN} kN", color = KaplanSuccessGreen, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF23262E))
                                    .clickable { onOpenDetail(activeSelected) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) { Text("Detay >", color = Color(0xFFD4D8DF), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(KaplanSuccessGreen)
                                    .clickable { onProceedToCalculate(activeSelected) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) { Text("Hesapla >", color = Color(0xFF064E3B), fontSize = 11.sp, fontWeight = FontWeight.Black) }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

// =========================================================================
// SCREEN 3: RULMAN HESAPLAMA (4 Sekme: Hesaplama, Sonuç, Grafik, Rapor)
// =========================================================================

@Composable
private fun BearingCalculatorContent(
    activeTab: Int,
    onTabChange: (Int) -> Unit,
    selectedCategory: BearingCategory,
    onCategoryChange: (BearingCategory) -> Unit,
    bearingCode: String,
    catalogSource: String?,
    dynC: String,
    onDynCChange: (String) -> Unit,
    statC0: String,
    onStatC0Change: (String) -> Unit,
    equivP: String,
    onEquivPChange: (String) -> Unit,
    fr: String,
    onFrChange: (String) -> Unit,
    fa: String,
    onFaChange: (String) -> Unit,
    rpm: String,
    onRpmChange: (String) -> Unit,
    targetHours: String,
    onTargetHoursChange: (String) -> Unit,
    reliability: String,
    onReliabilityChange: (String) -> Unit,
    operatingCondition: BearingOperatingCondition,
    onOperatingConditionChange: (BearingOperatingCondition) -> Unit,
    isAdvanced: Boolean,
    onAdvancedToggle: () -> Unit,
    customX: String,
    onCustomXChange: (String) -> Unit,
    customY: String,
    onCustomYChange: (String) -> Unit,
    result: BearingCalculationResult,
    a1Factor: Double,
    aIsoFactor: Double,
    lnmhHours: Double,
    lnmRevsMillions: Double,
    loadRatioCp: Double,
    dMm: Double,
    outerDMm: Double,
    bMm: Double,
    isFavorited: Boolean,
    onOpenCatalogPicker: () -> Unit,
    onSaveFavorite: () -> Unit,
    onShare: () -> Unit,
    onGeneratePdf: () -> Unit
) {
    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var condDropdownExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F))))
                    .border(
                        BorderStroke(1.5.dp, Brush.linearGradient(listOf(KaplanOrangePrimary, Color(0xFFFF8C00), KaplanOrangePrimary))),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(14.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ChromeBallBearingIcon(modifier = Modifier.size(60.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rulman Hesaplama • $bearingCode", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Dinamik ve statik yük, ömür ve devir analizi", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                    }
                    Text(
                        text = "Katalog ›",
                        color = Color(0xFFD4D8DF),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clickable { onOpenCatalogPicker() }
                            .padding(horizontal = 6.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // 4 Top Tabs: [Hesaplama] [Sonuç] [Grafik] [Rapor]
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BearingQuickTabPill(Icons.Default.Calculate, "Hesaplama", activeTab == 0, { onTabChange(0) }, Modifier.weight(1f))
                BearingQuickTabPill(Icons.Default.CheckCircle, "Sonuç", activeTab == 1, { onTabChange(1) }, Modifier.weight(1f))
                BearingQuickTabPill(Icons.Default.Layers, "Grafik", activeTab == 2, { onTabChange(2) }, Modifier.weight(1f))
                BearingQuickTabPill(Icons.Default.PictureAsPdf, "Rapor", activeTab == 3, { onTabChange(3) }, Modifier.weight(1f))
            }
        }

        // TAB 0: HESAPLAMA (Screen 3 Visual Design)
        if (activeTab == 0) {
            item {
                KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Tune, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Giriş Parametreleri", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF0B0C0F))
                                    .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(16.dp))
                                    .padding(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (!isAdvanced) KaplanOrangePrimary else Color.Transparent)
                                        .clickable { if (isAdvanced) onAdvancedToggle() }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Temel", color = if (!isAdvanced) Color(0xFF060709) else Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isAdvanced) KaplanOrangePrimary else Color.Transparent)
                                        .clickable { if (!isAdvanced) onAdvancedToggle() }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Gelişmiş", color = if (isAdvanced) Color(0xFF060709) else Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Rulman Tipi Dropdown
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0B0C0F))
                                    .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                    .clickable { categoryDropdownExpanded = true }
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Rulman Tipi", color = Color(0xFFD4D8DF), fontSize = 12.sp)
                                Text("${selectedCategory.label.substringBefore("(").trim()} ▼", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            DropdownMenu(expanded = categoryDropdownExpanded, onDismissRequest = { categoryDropdownExpanded = false }, modifier = Modifier.background(Color(0xFF111317))) {
                                BearingCategory.values().forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat.label, color = Color.White, fontSize = 12.sp) },
                                        onClick = { onCategoryChange(cat); categoryDropdownExpanded = false }
                                    )
                                }
                            }
                        }

                        BearingCleanParameterInputRow("Dinamik Yük (C)", dynC, "kN", onDynCChange, testTag = "input_bearing_c")
                        BearingCleanParameterInputRow("Statik Yük (C₀)", statC0, "kN", onStatC0Change, testTag = "input_bearing_c0")
                        if (!isAdvanced) {
                            BearingCleanParameterInputRow("Eşdeğer Yük (P)", equivP, "kN", onEquivPChange, testTag = "input_bearing_p")
                        } else {
                            BearingCleanParameterInputRow("Radyal Yük (Fr)", fr, "kN", onFrChange, testTag = "input_bearing_fr")
                            BearingCleanParameterInputRow("Eksenel Yük (Fa)", fa, "kN", onFaChange, testTag = "input_bearing_fa")
                            BearingCleanParameterInputRow("Hesaplanan Eşdeğer Yük (P)", String.format("%.3f", result.equivalentDynamicLoadP_kN), "kN", {}, readOnly = true)
                        }
                        BearingCleanParameterInputRow("Devir (n)", rpm, "rpm", onRpmChange, testTag = "input_bearing_rpm")
                        BearingCleanParameterInputRow("Hedef Ömür (Lh)", targetHours, "saat", onTargetHoursChange, testTag = "input_bearing_target_hours")
                        BearingCleanParameterInputRow("Güvenilirlik (R)", reliability, "%", onReliabilityChange, testTag = "input_bearing_reliability")

                        // Çalışma Koşulları (Yağlama / Kirlilik - ISO 281 a_ISO)
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0B0C0F))
                                    .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                    .clickable { condDropdownExpanded = true }
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Çalışma Koşulları", color = Color(0xFFD4D8DF), fontSize = 12.sp)
                                Text("${operatingCondition.label} ▼", color = Color(0xFFD4D8DF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            DropdownMenu(expanded = condDropdownExpanded, onDismissRequest = { condDropdownExpanded = false }, modifier = Modifier.background(Color(0xFF111317))) {
                                BearingOperatingCondition.values().forEach { cond ->
                                    DropdownMenuItem(
                                        text = { Text("${cond.label} (a_ISO=${cond.aIsoFactor})", color = Color.White, fontSize = 12.sp) },
                                        onClick = { onOperatingConditionChange(cond); condDropdownExpanded = false }
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = isAdvanced) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                BearingCleanParameterInputRow("Özel X Faktörü (Boş=ISO)", customX, "", onCustomXChange, testTag = "input_custom_x")
                                BearingCleanParameterInputRow("Özel Y Faktörü (Boş=ISO)", customY, "", onCustomYChange, testTag = "input_custom_y")
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Bright Orange Hesapla Action Button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFFFF9800), KaplanOrangePrimary, Color(0xFFF57C00))))
                                .clickable { onTabChange(1) }
                                .testTag("btn_calculate_bearing"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Calculate, contentDescription = null, tint = Color(0xFF060709), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Hesapla", color = Color(0xFF060709), fontWeight = FontWeight.Black, fontSize = 15.sp)
                            }
                        }
                    }
                }
            }

            // Hesaplama Sonuçları Panel (Matching Screen 3 Visual)
            item {
                val allSafe = result.isLifeSatisfied && result.isSpeedSafe && result.isStaticSafe
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F))))
                        .border(
                            BorderStroke(1.5.dp, Brush.linearGradient(listOf(KaplanOrangePrimary, Color(0xFFFF8C00), KaplanOrangePrimary))),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(14.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = if (allSafe) KaplanSuccessGreen else KaplanWarningOrange, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hesaplama Sonuçları", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = if (allSafe) "UYGUN" else "DİKKAT",
                                color = if (allSafe) KaplanSuccessGreen else KaplanWarningOrange,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                BearingResultMetricRow("Temel Ömür (L₁₀h)", "${String.format("%,.0f", result.lifeL10hHours)} saat")
                                BearingResultMetricRow("Düzeltilmiş Ömür (Lₙₘh)", "${String.format("%,.0f", lnmhHours)} saat")
                                BearingResultMetricRow("Ömür (Milyon Devir)", "${String.format("%.3f", result.lifeL10RevolutionsMillions)} milyon")
                                BearingResultMetricRow("Emniyet Katsayısı (s₀)", String.format("%.2f", result.staticSafetyFactorS0))
                                BearingResultMetricRow("Eşdeğer Dinamik Yük (P)", "${String.format("%.3f", result.equivalentDynamicLoadP_kN)} kN")
                                BearingResultMetricRow("Yükleme Oranı (C/P)", String.format("%.2f", loadRatioCp))
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Column(modifier = Modifier.weight(0.9f), horizontalAlignment = Alignment.CenterHorizontally) {
                                ChromeBallBearingIcon(modifier = Modifier.size(68.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                BearingCadSchematic(
                                    d = dMm,
                                    D = outerDMm,
                                    B = bMm,
                                    modifier = Modifier.fillMaxWidth().height(78.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // TAB 1: DETAYLI SONUÇ & FORMÜLLER
        if (activeTab == 1) {
            item {
                val allSafe = result.isLifeSatisfied && result.isSpeedSafe && result.isStaticSafe
                KaplanMetallicCard(accentColor = if (allSafe) KaplanSuccessGreen else KaplanWarningOrange, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (allSafe) "Uygunluk Değerlendirmesi: GÜVENLİ VE UYGUN" else "Uygunluk Değerlendirmesi: DİKKAT GEREKTİRİYOR",
                            color = if (allSafe) KaplanSuccessGreen else KaplanWarningOrange,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(result.engineeringAdvice, color = Color(0xFFE5E7EB), fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }
            }
            item {
                KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ISO 281 & ISO 76 Ömür ve Emniyet Değerleri", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        BearingResultMetricRow("Temel Nominal Ömür (L₁₀h)", "${String.format("%,.0f", result.lifeL10hHours)} saat")
                        BearingResultMetricRow("Düzeltilmiş Nominal Ömür (Lₙₘh)", "${String.format("%,.0f", lnmhHours)} saat (a₁=$a1Factor, a_ISO=$aIsoFactor)")
                        BearingResultMetricRow("Milyon Devir Ömrü (L₁₀ / Lₙₘ)", "${String.format("%.3f", result.lifeL10RevolutionsMillions)} / ${String.format("%.3f", lnmRevsMillions)} milyon devir")
                        BearingResultMetricRow("Statik Emniyet Faktörü (s₀ = C₀/P₀)", String.format("%.2f", result.staticSafetyFactorS0))
                        BearingResultMetricRow("Eşdeğer Dinamik Yük (P)", "${String.format("%.3f", result.equivalentDynamicLoadP_kN)} kN (X=${String.format("%.2f", result.xFactor)}, Y=${String.format("%.2f", result.yFactor)})")
                        BearingResultMetricRow("Yükleme Oranı (C/P)", String.format("%.2f", loadRatioCp))
                        BearingResultMetricRow("Hedef İçin Gerekli Min. C (C_req)", "${String.format("%.2f", result.requiredDynamicRatingC_kN)} kN", Color(0xFFD4D8DF))
                    }
                }
            }
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Kullanılan Formüller ve Varsayımlar", color = KaplanOrangePrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = """
                                • ISO 281 Temel Ömür: L₁₀ = (C / P)^p  (Bilyalı: p = 3, Makaralı: p = 10/3)
                                • Saat Cinsinden Ömür: L₁₀h = (10⁶ / (60 · n)) · L₁₀
                                • Düzeltilmiş Ömür: Lₙₘ = a₁ · a_ISO · L₁₀ (Güvenilirlik a₁ = $a1Factor, Çalışma koşulu a_ISO = $aIsoFactor)
                                • Eşdeğer Dinamik Yük: P = X · Fr + Y · Fa
                                • ISO 76 Statik Emniyet: s₀ = C₀ / P₀ (Genel sanayi s₀ ≥ 1.50)
                                • Varsayım Notu: Doğrulanmış üretici verisi dışında özel üretici ömür katsayısı varsayılmamıştır; seçilen çalışma koşulu a_ISO değeri genel yağlama/kirlilik seviyesine dayanır.
                            """.trimIndent(),
                            color = Color(0xFFD4D8DF),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // TAB 2: GRAFİK (Yük-Ömür ve Devir-Ömür Eğrileri)
        if (activeTab == 2) {
            item {
                BearingLifeCurveCharts(
                    result = result,
                    a1Factor = a1Factor,
                    aIsoFactor = aIsoFactor
                )
            }
        }

        // TAB 3: TEKNİK GÖRSEL VE RAPOR ÖNİZLEME
        if (activeTab == 3) {
            item {
                KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Teknik Görsel ve Hesaplama Raporu", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                            ChromeBallBearingIcon(modifier = Modifier.size(84.dp))
                            BearingCadSchematic(d = dMm, D = outerDMm, B = bMm, modifier = Modifier.width(160.dp).height(96.dp))
                        }
                        Text("Rulman Kesit & Ölçülendirme: d=${dMm.toInt()} mm, D=${outerDMm.toInt()} mm, B=${bMm.toInt()} mm", color = Color(0xFFD4D8DF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Text("Adım Adım Hesaplama:", color = KaplanOrangePrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        Text(result.formulaSteps, color = Color(0xFFD4D8DF), fontSize = 11.5.sp, lineHeight = 16.sp)
                        Text(
                            text = "Kaynak & Standartlar: ISO 281, ISO 76, ISO 15 | ${catalogSource ?: "KAPLAN Mekanik Yerel Doğrulanmış Katalog"}",
                            color = Color(0xFF9CA3AF),
                            fontSize = 10.5.sp
                        )
                    }
                }
            }
        }

        // Bottom 3 Action Buttons: [Favorilere Ekle] [Paylaş] [PDF Rapor]
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF111317))
                        .border(1.dp, KaplanOrangePrimary.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .clickable { onSaveFavorite() }
                        .testTag("btn_bearing_favorite"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Icon(
                            imageVector = if (isFavorited) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = KaplanOrangePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isFavorited) "Favoride" else "Favorilere Ekle", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF111317))
                        .border(1.dp, KaplanOrangePrimary.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .clickable { onShare() }
                        .testTag("btn_bearing_share"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Paylaş", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF111317))
                        .border(1.dp, KaplanOrangePrimary.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .clickable { onGeneratePdf() }
                        .testTag("btn_bearing_pdf"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF Rapor", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun BearingEmblemBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFB74D), KaplanOrangePrimary, Color(0xFFB45309)), center = Offset(cx, cy), radius = w * 0.48f),
            radius = w * 0.48f,
            center = Offset(cx, cy)
        )
        drawCircle(color = Color(0xFF0B0C0F), radius = w * 0.38f, center = Offset(cx, cy))
        val p = Path().apply {
            moveTo(cx - w * 0.20f, cy - h * 0.08f)
            lineTo(cx, cy - h * 0.24f)
            lineTo(cx + w * 0.20f, cy - h * 0.08f)
            lineTo(cx, cy + h * 0.24f)
            close()
        }
        drawPath(p, color = KaplanOrangePrimary)
    }
}
