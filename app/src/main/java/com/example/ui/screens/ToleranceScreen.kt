package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculationEntity
import com.example.data.model.FitType
import com.example.data.repository.CalculationRepository
import com.example.domain.calculations.ToleranceCalculator
import com.example.domain.history.HistoryPrefillBus
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResultCard
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import kotlinx.coroutines.launch

@Composable
fun ToleranceScreen(
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val historyPrefill = remember { HistoryPrefillBus.consumeForRoute("tolerance") }
    val pMap = historyPrefill?.params.orEmpty()

    var diameterInput by rememberSaveable { mutableStateOf(pMap["d"] ?: pMap["diameter_hint"] ?: "50") }
    var selectedHoleClass by rememberSaveable { mutableStateOf("H7") }
    var selectedShaftClass by rememberSaveable { mutableStateOf("g6") }
    var holeExpanded by remember { mutableStateOf(false) }
    var shaftExpanded by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    val holeOptions = ToleranceClassCatalog.holeOptions
    val shaftOptions = ToleranceClassCatalog.shaftOptions

    val diameter = diameterInput.toDoubleOrNull() ?: 50.0
    val result = remember(diameter, selectedHoleClass, selectedShaftClass) {
        ToleranceCalculator.calculateFit(diameter, selectedHoleClass, selectedShaftClass)
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = "ISO 286 Tolerans & Geçme",
            subtitle = "DELİK VE MİL GEÇME HESAPLAYICI",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        ResponsiveCalculatorLayout(
            leftWeight = 1f,
            rightWeight = 1.05f,
            leftContent = {
                // Nominal Diameter Input
                item(key = "nominal_diameter") {
                    KaplanMetallicCard {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Nominal Çap (Ø)",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            KaplanNumberField(
                                value = diameterInput,
                                onValueChange = {
                                    diameterInput = it
                                    isSaved = false
                                },
                                label = "Nominal Çap Değeri",
                                unitSuffix = "mm",
                                testTag = "input_nominal_diameter",
                                helperText = "ISO 286 standart aralığı: 1 - 500 mm"
                            )
                        }
                    }
                }

                // Hole Class Selector (ExposedDropdownMenuBox)
                item(key = "hole_tolerance") {
                    ToleranceClassDropdownCard(
                        title = "Delik Tolerans Sınıfı",
                        selectedCode = selectedHoleClass,
                        options = holeOptions,
                        expanded = holeExpanded,
                        onExpandedChange = { isOpen ->
                            holeExpanded = isOpen
                            if (isOpen) shaftExpanded = false
                        },
                        isHole = true,
                        nominalDiameter = result.nominalDiameter,
                        upperDeviationMicrons = result.holeEsMicrons,
                        lowerDeviationMicrons = result.holeEiMicrons,
                        minLimitMm = result.holeMinMm,
                        maxLimitMm = result.holeMaxMm,
                        accentColor = KaplanOrangePrimary,
                        dropdownTestTag = "dropdown_hole_tolerance",
                        optionTagPrefix = "hole_option_",
                        descriptionTestTag = "hole_tolerance_description",
                        onOptionSelected = { option ->
                            selectedHoleClass = option.code
                            holeExpanded = false
                            isSaved = false
                        }
                    )
                }

                // Shaft Class Selector (ExposedDropdownMenuBox)
                item(key = "shaft_tolerance") {
                    ToleranceClassDropdownCard(
                        title = "Mil Tolerans Sınıfı",
                        selectedCode = selectedShaftClass,
                        options = shaftOptions,
                        expanded = shaftExpanded,
                        onExpandedChange = { isOpen ->
                            shaftExpanded = isOpen
                            if (isOpen) holeExpanded = false
                        },
                        isHole = false,
                        nominalDiameter = result.nominalDiameter,
                        upperDeviationMicrons = result.shaftEsMicrons,
                        lowerDeviationMicrons = result.shaftEiMicrons,
                        minLimitMm = result.shaftMinMm,
                        maxLimitMm = result.shaftMaxMm,
                        accentColor = KaplanMetallicSilver,
                        dropdownTestTag = "dropdown_shaft_tolerance",
                        optionTagPrefix = "shaft_option_",
                        descriptionTestTag = "shaft_tolerance_description",
                        onOptionSelected = { option ->
                            selectedShaftClass = option.code
                            shaftExpanded = false
                            isSaved = false
                        }
                    )
                }
            },
            rightContent = {

            // Visual Tolerance Band Canvas Diagram
            item(key = "tolerance_diagram") {
                KaplanMetallicCard(accentColor = KaplanOrangePrimary) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Tolerans Alanı Dağılımı (Diyagram)",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Turuncu: Delik (${result.holeClass}), Gümüş: Mil (${result.shaftClass}), Kesikli: Sıfır Hattı (Ø${result.nominalDiameter})",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = KaplanMetallicGray,
                                fontSize = 11.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        ToleranceBandCanvas(
                            holeEs = result.holeEsMicrons,
                            holeEi = result.holeEiMicrons,
                            shaftEs = result.shaftEsMicrons,
                            shaftEi = result.shaftEiMicrons,
                            fitType = result.fitType
                        )
                    }
                }
            }

            // Results Card
            item {
                val fitColor = when (result.fitType) {
                    FitType.CLEARANCE -> "Boşluklu Geçme"
                    FitType.TRANSITION -> "Ara Geçme"
                    FitType.INTERFERENCE -> "Sıkı Geçme"
                }

                val primaryLabel = when (result.fitType) {
                    FitType.CLEARANCE -> "Maksimum Boşluk"
                    FitType.TRANSITION -> "Maks Boşluk / Sıkılık"
                    FitType.INTERFERENCE -> "Maksimum Sıkılık"
                }

                val primaryValue = when (result.fitType) {
                    FitType.CLEARANCE -> "${result.maxClearanceMicrons?.toInt() ?: 0} µm"
                    FitType.TRANSITION -> "${result.maxClearanceMicrons?.toInt() ?: 0} / ${result.maxInterferenceMicrons?.toInt() ?: 0} µm"
                    FitType.INTERFERENCE -> "${result.maxInterferenceMicrons?.toInt() ?: 0} µm"
                }

                val resultItems = listOf(
                    Pair("Geçme Sınıfı", "Ø${result.nominalDiameter} ${result.holeClass}/${result.shaftClass}"),
                    Pair("Geçme Türü", result.fitType.titleTr),
                    Pair("Delik Sapmaları (ES / EI)", "+${result.holeEsMicrons.toInt()} / ${if (result.holeEiMicrons >= 0) "+${result.holeEiMicrons.toInt()}" else result.holeEiMicrons.toInt()} µm"),
                    Pair("Delik Limitleri", "${String.format("%.3f", result.holeMinMm)} ... ${String.format("%.3f", result.holeMaxMm)} mm"),
                    Pair("Mil Sapmaları (es / ei)", "${if (result.shaftEsMicrons >= 0) "+${result.shaftEsMicrons.toInt()}" else result.shaftEsMicrons.toInt()} / ${result.shaftEiMicrons.toInt()} µm"),
                    Pair("Mil Limitleri", "${String.format("%.3f", result.shaftMinMm)} ... ${String.format("%.3f", result.shaftMaxMm)} mm"),
                    if (result.minClearanceMicrons != null && result.minClearanceMicrons >= 0)
                        Pair("Minimum Boşluk", "${result.minClearanceMicrons.toInt()} µm")
                    else
                        Pair("Minimum Sıkılık", "${result.minInterferenceMicrons?.toInt() ?: 0} µm")
                )

                val steps = buildString {
                    appendLine("1. Standart: ISO 286-1 ve ISO 286-2")
                    appendLine("2. Nominal Çap: D = ${result.nominalDiameter} mm")
                    appendLine("3. Delik (${result.holeClass}): Üst Sapma ES = +${result.holeEsMicrons} µm, Alt Sapma EI = +${result.holeEiMicrons} µm")
                    appendLine("   Delik Ölçüleri: D_min = ${String.format("%.3f", result.holeMinMm)} mm, D_max = ${String.format("%.3f", result.holeMaxMm)} mm")
                    appendLine("4. Mil (${result.shaftClass}): Üst Sapma es = ${result.shaftEsMicrons} µm, Alt Sapma ei = ${result.shaftEiMicrons} µm")
                    appendLine("   Mil Ölçüleri: d_min = ${String.format("%.3f", result.shaftMinMm)} mm, d_max = ${String.format("%.3f", result.shaftMaxMm)} mm")
                    appendLine("5. Geçme Değerlendirmesi: ${result.explanation}")
                }

                ResultCard(
                    title = "ISO 286 Geçme Sonuçları",
                    primaryResultLabel = primaryLabel,
                    primaryResultValue = primaryValue,
                    items = resultItems,
                    formulaSteps = steps,
                    isSaved = isSaved,
                    onSaveToHistory = {
                        coroutineScope.launch {
                            repository.save(
                                CalculationEntity(
                                    title = "ISO 286: Ø${result.nominalDiameter} ${result.holeClass}/${result.shaftClass}",
                                    category = "Tolerans",
                                    inputSummary = "Ø = ${result.nominalDiameter} mm, Delik = ${result.holeClass}, Mil = ${result.shaftClass}",
                                    resultSummary = "${result.fitType.titleTr}: $primaryValue",
                                    formulaUsed = "ES=${result.holeEsMicrons}µm, EI=${result.holeEiMicrons}µm, es=${result.shaftEsMicrons}µm, ei=${result.shaftEiMicrons}µm",
                                    calculationSteps = steps
                                )
                            )
                            isSaved = true
                            Toast.makeText(context, "Hesaplama geçmişe kaydedildi", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onGeneratePdf = {
                        PdfReportGenerator.generateAndShareReport(
                            context = context,
                            calculationTitle = "ISO 286 Tolerans: Ø${result.nominalDiameter} ${result.holeClass}/${result.shaftClass}",
                            category = "Tolerans ve Montaj",
                            inputs = listOf(
                                Pair("Nominal Çap (Ø)", "${result.nominalDiameter} mm"),
                                Pair("Delik Tolerans Sınıfı", result.holeClass),
                                Pair("Mil Tolerans Sınıfı", result.shaftClass)
                            ),
                            formulas = listOf(
                                "ISO 286 Standart Tolerans Ünitesi: i = 0.45 · D^(1/3) + 0.001 · D (µm)",
                                "Boşluk = Delik - Mil (Maks Boşluk = ES - ei, Min Boşluk = EI - es)",
                                "Sıkılık = Mil - Delik (Maks Sıkılık = es - EI, Min Sıkılık = ei - ES)"
                            ),
                            steps = steps.lines(),
                            results = resultItems,
                            technicalNotes = result.explanation
                        )
                    }
                )
            }
        }
        )
        }
    }
}

@Composable
fun ToleranceBandCanvas(
    holeEs: Double,
    holeEi: Double,
    shaftEs: Double,
    shaftEi: Double,
    fitType: FitType,
    modifier: Modifier = Modifier
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val bandHeight = (layoutInfo.viewportHeight * 0.42f).coerceIn(100.dp, 160.dp)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(bandHeight)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0D0F13))
            .padding(8.dp)
            .testTag("tolerance_band_canvas")
    ) {
        val width = size.width
        val height = size.height
        val centerY = height / 2f

        // Draw Zero Line (Reference Nominal Diameter)
        drawLine(
            color = Color(0xFF7D8594),
            start = Offset(20f, centerY),
            end = Offset(width - 20f, centerY),
            strokeWidth = 1.5f
        )

        // Find max range in microns to scale graph
        val maxMicron = maxOf(
            kotlin.math.abs(holeEs),
            kotlin.math.abs(holeEi),
            kotlin.math.abs(shaftEs),
            kotlin.math.abs(shaftEi),
            30.0
        )
        val scale = (centerY * 0.75f) / maxMicron.toFloat()

        // Hole Band (Left column)
        val holeTopY = centerY - (holeEs.toFloat() * scale)
        val holeBottomY = centerY - (holeEi.toFloat() * scale)
        val holeX = width * 0.25f
        val bandWidth = 55f

        drawRoundRect(
            color = Color(0xFFFF8A00),
            topLeft = Offset(holeX - (bandWidth / 2f), minOf(holeTopY, holeBottomY)),
            size = Size(bandWidth, kotlin.math.abs(holeTopY - holeBottomY).coerceAtLeast(4f)),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Shaft Band (Right column)
        val shaftTopY = centerY - (shaftEs.toFloat() * scale)
        val shaftBottomY = centerY - (shaftEi.toFloat() * scale)
        val shaftX = width * 0.65f

        drawRoundRect(
            color = Color(0xFFD4D8DF),
            topLeft = Offset(shaftX - (bandWidth / 2f), minOf(shaftTopY, shaftBottomY)),
            size = Size(bandWidth, kotlin.math.abs(shaftTopY - shaftBottomY).coerceAtLeast(4f)),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}
