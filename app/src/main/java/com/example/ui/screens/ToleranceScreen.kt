package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.ui.components.DisclaimerCard
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.ResultCard
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private fun parseStrictToleranceDouble(raw: String): Double? {
    val normalized = raw.trim().replace(',', '.')
    if (normalized.isEmpty()) return null
    val parsed = normalized.toDoubleOrNull() ?: return null
    return if (parsed.isNaN() || parsed.isInfinite()) null else parsed
}

private fun formatMicronNumber(value: Double): String {
    val rounded = (value * 10.0).roundToLong() / 10.0
    return if (abs(rounded % 1.0) < 1e-6) {
        "${rounded.toLong()} µm"
    } else {
        "${String.format(Locale.US, "%.1f", rounded)} µm"
    }
}

private fun formatMicronSignedValue(value: Double): String {
    val rounded = (value * 10.0).roundToLong() / 10.0
    if (abs(rounded) < 1e-6) return "0 µm"
    val magnitude = formatMicronNumber(abs(rounded))
    return if (rounded > 0.0) "+$magnitude" else "-$magnitude"
}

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
    var useCustomClasses by rememberSaveable { mutableStateOf(false) }
    var customHoleInput by rememberSaveable { mutableStateOf("H7") }
    var customShaftInput by rememberSaveable { mutableStateOf("g6") }

    var holeExpanded by remember { mutableStateOf(false) }
    var shaftExpanded by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    val holeOptions = ToleranceClassCatalog.holeOptions
    val shaftOptions = ToleranceClassCatalog.shaftOptions

    val activeHoleClass = if (useCustomClasses) customHoleInput else selectedHoleClass
    val activeShaftClass = if (useCustomClasses) customShaftInput else selectedShaftClass

    val parsedDiameter = parseStrictToleranceDouble(diameterInput)
    val diameterInvalid = parsedDiameter == null || parsedDiameter <= 0.0 || parsedDiameter > ToleranceCalculator.MAX_DIAMETER_INCLUSIVE_MM
    val customHoleInvalid = useCustomClasses && ToleranceCalculator.parseHoleClassStrict(customHoleInput) == null
    val customShaftInvalid = useCustomClasses && ToleranceCalculator.parseShaftClassStrict(customShaftInput) == null

    val uiErrors = buildList {
        if (parsedDiameter == null) {
            add("Nominal çap (Ø) geçerli bir sayı olmalıdır (virgül veya nokta kullanabilirsiniz).")
        } else if (parsedDiameter <= 0.0) {
            add("Nominal çap (Ø) sıfırdan büyük olmalıdır.")
        } else if (parsedDiameter > ToleranceCalculator.MAX_DIAMETER_INCLUSIVE_MM) {
            add("Nominal çap (Ø${String.format(Locale.US, "%.2f", parsedDiameter)} mm) doğrulanan ISO 286-1/2 tablo aralığı (0 < Ø ≤ 500 mm) dışındadır.")
        }
    }

    val calcResult = remember(parsedDiameter, activeHoleClass, activeShaftClass, uiErrors) {
        if (parsedDiameter == null || uiErrors.isNotEmpty()) {
            null
        } else {
            ToleranceCalculator.calculateFit(parsedDiameter, activeHoleClass, activeShaftClass)
        }
    }

    val allErrors = if (calcResult != null && !calcResult.isValid) {
        (uiErrors + calcResult.validationErrors).distinct()
    } else {
        uiErrors
    }
    val validResult = calcResult?.takeIf { it.isValid && allErrors.isEmpty() }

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
                                    isError = diameterInvalid,
                                    testTag = "input_nominal_diameter",
                                    helperText = "ISO 286-1/2 doğrulanan aralık: 0 < Ø ≤ 500 mm"
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Özel ISO 286 Sınıfı Gir (A–U / a–u, IT01–IT18)",
                                        color = Color(0xFFD1D5DB),
                                        fontSize = 11.5.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = useCustomClasses,
                                        onCheckedChange = { enabled ->
                                            useCustomClasses = enabled
                                            if (enabled) {
                                                customHoleInput = selectedHoleClass
                                                customShaftInput = selectedShaftClass
                                            }
                                            isSaved = false
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.Black,
                                            checkedTrackColor = KaplanOrangePrimary
                                        ),
                                        modifier = Modifier.testTag("switch_custom_tolerance_class")
                                    )
                                }
                                if (useCustomClasses) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    ResponsiveTwoColumnPair(
                                        first = { mod ->
                                            OutlinedTextField(
                                                value = customHoleInput,
                                                onValueChange = { customHoleInput = it; isSaved = false },
                                                label = { Text("Delik (Büyük Harf: ör. H7, A11, P6)", fontSize = 11.sp) },
                                                singleLine = true,
                                                isError = customHoleInvalid,
                                                colors = kaplanOutlinedFieldColors(KaplanOrangePrimary),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = mod
                                                    .fillMaxWidth()
                                                    .testTag("input_custom_hole_class")
                                            )
                                        },
                                        second = { mod ->
                                            OutlinedTextField(
                                                value = customShaftInput,
                                                onValueChange = { customShaftInput = it; isSaved = false },
                                                label = { Text("Mil (Küçük Harf: ör. g6, c11, u7)", fontSize = 11.sp) },
                                                singleLine = true,
                                                isError = customShaftInvalid,
                                                colors = kaplanOutlinedFieldColors(KaplanMetallicSilver),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = mod
                                                    .fillMaxWidth()
                                                    .testTag("input_custom_shaft_class")
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Hole Class Selector (ExposedDropdownMenuBox)
                    if (!useCustomClasses) {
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
                                nominalDiameter = validResult?.nominalDiameter ?: 0.0,
                                upperDeviationMicrons = validResult?.holeEsMicrons ?: 0.0,
                                lowerDeviationMicrons = validResult?.holeEiMicrons ?: 0.0,
                                minLimitMm = validResult?.holeMinMm ?: 0.0,
                                maxLimitMm = validResult?.holeMaxMm ?: 0.0,
                                accentColor = KaplanOrangePrimary,
                                dropdownTestTag = "dropdown_hole_tolerance",
                                optionTagPrefix = "hole_option_",
                                descriptionTestTag = "hole_tolerance_description",
                                isCalculationValid = validResult != null,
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
                                nominalDiameter = validResult?.nominalDiameter ?: 0.0,
                                upperDeviationMicrons = validResult?.shaftEsMicrons ?: 0.0,
                                lowerDeviationMicrons = validResult?.shaftEiMicrons ?: 0.0,
                                minLimitMm = validResult?.shaftMinMm ?: 0.0,
                                maxLimitMm = validResult?.shaftMaxMm ?: 0.0,
                                accentColor = KaplanMetallicSilver,
                                dropdownTestTag = "dropdown_shaft_tolerance",
                                optionTagPrefix = "shaft_option_",
                                descriptionTestTag = "shaft_tolerance_description",
                                isCalculationValid = validResult != null,
                                onOptionSelected = { option ->
                                    selectedShaftClass = option.code
                                    shaftExpanded = false
                                    isSaved = false
                                }
                            )
                        }
                    }
                },
                rightContent = {
                    if (allErrors.isNotEmpty() || validResult == null) {
                        item(key = "tolerance_validation_error") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF261010),
                                border = BorderStroke(1.2.dp, KaplanErrorRed),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .testTag("tolerance_validation_error_card")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Error,
                                            contentDescription = "Giriş Hatası",
                                            tint = KaplanErrorRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Geçersiz Girdi — Geçme Hesabı Durduruldu",
                                            color = Color(0xFFFCA5A5),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    allErrors.forEach { err ->
                                        Text(
                                            text = "• $err",
                                            color = Color(0xFFFECACA),
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        if (validResult.warnings.isNotEmpty()) {
                            item(key = "tolerance_warnings") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF241B0A),
                                    border = BorderStroke(1.dp, KaplanWarningAmber),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                        .testTag("tolerance_warning_card")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = "Mühendislik Uyarısı",
                                                tint = KaplanWarningAmber,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Mühendislik Uyarıları",
                                                color = KaplanWarningAmber,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        validResult.warnings.forEach { warn ->
                                            Text(
                                                text = "• $warn",
                                                color = Color(0xFFFDE68A),
                                                fontSize = 11.5.sp,
                                                modifier = Modifier.padding(vertical = 1.5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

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
                                        text = "Turuncu: Delik (${validResult.holeClass}), Gümüş: Mil (${validResult.shaftClass}), Kesikli: Sıfır Hattı (Ø${validResult.nominalDiameter})",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = KaplanMetallicGray,
                                            fontSize = 11.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))

                                    ToleranceBandCanvas(
                                        holeEs = validResult.holeEsMicrons,
                                        holeEi = validResult.holeEiMicrons,
                                        shaftEs = validResult.shaftEsMicrons,
                                        shaftEi = validResult.shaftEiMicrons,
                                        fitType = validResult.fitType
                                    )
                                }
                            }
                        }

                        // Results Card
                        item(key = "tolerance_result_card") {
                            val primaryLabel = when (validResult.fitType) {
                                FitType.CLEARANCE -> "Maksimum Boşluk"
                                FitType.TRANSITION -> "Maks Boşluk / Sıkılık"
                                FitType.INTERFERENCE -> "Maksimum Sıkılık"
                            }

                            val primaryValue = when (validResult.fitType) {
                                FitType.CLEARANCE -> formatMicronNumber(validResult.maxClearanceMicrons ?: 0.0)
                                FitType.TRANSITION -> "${formatMicronNumber(validResult.maxClearanceMicrons ?: 0.0).removeSuffix(" µm")} / ${formatMicronNumber(validResult.maxInterferenceMicrons ?: 0.0)}"
                                FitType.INTERFERENCE -> formatMicronNumber(validResult.maxInterferenceMicrons ?: 0.0)
                            }

                            val resultItems = listOf(
                                Pair("Geçme Sınıfı", "Ø${validResult.nominalDiameter} ${validResult.holeClass}/${validResult.shaftClass}"),
                                Pair("Geçme Türü", validResult.fitType.titleTr),
                                Pair("Delik Tolerans Genişliği", "${validResult.holeGradeLabel} = ${formatMicronNumber(validResult.holeToleranceMicrons)}"),
                                Pair("Delik Sapmaları (ES / EI)", "${formatMicronSignedValue(validResult.holeEsMicrons)} / ${formatMicronSignedValue(validResult.holeEiMicrons)}"),
                                Pair("Delik Limitleri (Min / Maks)", "${String.format(Locale.US, "%.4f", validResult.holeMinMm)} ... ${String.format(Locale.US, "%.4f", validResult.holeMaxMm)} mm"),
                                Pair("Mil Tolerans Genişliği", "${validResult.shaftGradeLabel} = ${formatMicronNumber(validResult.shaftToleranceMicrons)}"),
                                Pair("Mil Sapmaları (es / ei)", "${formatMicronSignedValue(validResult.shaftEsMicrons)} / ${formatMicronSignedValue(validResult.shaftEiMicrons)}"),
                                Pair("Mil Limitleri (Min / Maks)", "${String.format(Locale.US, "%.4f", validResult.shaftMinMm)} ... ${String.format(Locale.US, "%.4f", validResult.shaftMaxMm)} mm"),
                                Pair("Minimum Boşluk", validResult.minClearanceMicrons?.let { formatMicronNumber(it) } ?: "—"),
                                Pair("Maksimum Boşluk", validResult.maxClearanceMicrons?.let { formatMicronNumber(it) } ?: "—"),
                                Pair("Minimum Sıkılık", validResult.minInterferenceMicrons?.let { formatMicronNumber(it) } ?: "—"),
                                Pair("Maksimum Sıkılık", validResult.maxInterferenceMicrons?.let { formatMicronNumber(it) } ?: "—"),
                                Pair("ISO Tablo & Ölçü Aralığı", validResult.standardReference)
                            )

                            val steps = buildString {
                                appendLine("1. Standart: ${validResult.standardReference}")
                                appendLine("2. Nominal Çap: D = ${validResult.nominalDiameter} mm")
                                appendLine("3. Delik (${validResult.holeClass}, ${validResult.holeGradeLabel} = ${formatMicronNumber(validResult.holeToleranceMicrons)}): ES = ${formatMicronSignedValue(validResult.holeEsMicrons)}, EI = ${formatMicronSignedValue(validResult.holeEiMicrons)}")
                                appendLine("   Delik Ölçüleri: D_min = ${String.format(Locale.US, "%.4f", validResult.holeMinMm)} mm, D_max = ${String.format(Locale.US, "%.4f", validResult.holeMaxMm)} mm")
                                appendLine("4. Mil (${validResult.shaftClass}, ${validResult.shaftGradeLabel} = ${formatMicronNumber(validResult.shaftToleranceMicrons)}): es = ${formatMicronSignedValue(validResult.shaftEsMicrons)}, ei = ${formatMicronSignedValue(validResult.shaftEiMicrons)}")
                                appendLine("   Mil Ölçüleri: d_min = ${String.format(Locale.US, "%.4f", validResult.shaftMinMm)} mm, d_max = ${String.format(Locale.US, "%.4f", validResult.shaftMaxMm)} mm")
                                appendLine("5. Geçme Değerlendirmesi: ${validResult.explanation}")
                            }

                            ResultCard(
                                title = "ISO 286 Geçme Sonuçları",
                                primaryResultLabel = primaryLabel,
                                primaryResultValue = primaryValue,
                                items = resultItems,
                                formulaSteps = steps,
                                isSaved = isSaved,
                                favoriteCategory = "Tolerans",
                                onSaveToHistory = {
                                    coroutineScope.launch {
                                        repository.save(
                                            CalculationEntity(
                                                title = "ISO 286: Ø${validResult.nominalDiameter} ${validResult.holeClass}/${validResult.shaftClass}",
                                                category = "Tolerans",
                                                inputSummary = "Ø = ${validResult.nominalDiameter} mm, Delik = ${validResult.holeClass}, Mil = ${validResult.shaftClass}",
                                                resultSummary = "${validResult.fitType.titleTr}: $primaryValue",
                                                formulaUsed = "ES=${validResult.holeEsMicrons}µm, EI=${validResult.holeEiMicrons}µm, es=${validResult.shaftEsMicrons}µm, ei=${validResult.shaftEiMicrons}µm",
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
                                        calculationTitle = "ISO 286 Tolerans: Ø${validResult.nominalDiameter} ${validResult.holeClass}/${validResult.shaftClass}",
                                        category = "Tolerans ve Montaj",
                                        inputs = listOf(
                                            Pair("Nominal Çap (Ø)", "${validResult.nominalDiameter} mm"),
                                            Pair("Delik Tolerans Sınıfı", validResult.holeClass),
                                            Pair("Mil Tolerans Sınıfı", validResult.shaftClass),
                                            Pair("ISO Ölçü Aralığı", validResult.diameterRangeLabel)
                                        ),
                                        formulas = listOf(
                                            "ISO 286-1:2010 Tablo 1 (IT01..IT18) ve Tablo 2/3 (Temel Sapmalar)",
                                            "Boşluk = Delik - Mil (Maks Boşluk = ES - ei, Min Boşluk = EI - es)",
                                            "Sıkılık = Mil - Delik (Maks Sıkılık = es - EI, Min Sıkılık = ei - ES)"
                                        ),
                                        steps = steps.lines(),
                                        results = resultItems,
                                        technicalNotes = validResult.explanation
                                    )
                                }
                            )
                        }

                        item(key = "tolerance_disclaimer") {
                            DisclaimerCard()
                        }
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
            abs(holeEs),
            abs(holeEi),
            abs(shaftEs),
            abs(shaftEi),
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
            size = Size(bandWidth, abs(holeTopY - holeBottomY).coerceAtLeast(4f)),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Shaft Band (Right column)
        val shaftTopY = centerY - (shaftEs.toFloat() * scale)
        val shaftBottomY = centerY - (shaftEi.toFloat() * scale)
        val shaftX = width * 0.65f

        drawRoundRect(
            color = Color(0xFFD4D8DF),
            topLeft = Offset(shaftX - (bandWidth / 2f), minOf(shaftTopY, shaftBottomY)),
            size = Size(bandWidth, abs(shaftTopY - shaftBottomY).coerceAtLeast(4f)),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}
