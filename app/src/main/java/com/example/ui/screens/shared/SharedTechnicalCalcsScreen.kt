package com.example.ui.screens.shared

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculationEntity
import com.example.data.repository.CalculationRepository
import com.example.data.repository.MaterialRepository
import com.example.data.repository.NoteRepository
import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringParameterValue
import com.example.domain.shared.CommonCalcOutcome
import com.example.domain.shared.CommonEngineeringCalculators
import com.example.domain.shared.Geometric2DShape
import com.example.domain.shared.Geometric3DShape
import com.example.domain.shared.WeightedValueEntry
import com.example.ui.components.DisclaimerCard
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.ResultCard
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import com.example.ui.theme.KaplanWarningOrange
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

enum class SharedCalcTab(
    val key: String,
    val titleTr: String,
    val fullTitleTr: String
) {
    INTERPOLATION("interpolation", "Enterpolasyon", "Doğrusal Enterpolasyon"),
    RATIO_PERCENT("ratio_percent", "Oran & Yüzde", "İki Nokta Oranı, Eğim ve Yüzde"),
    MEANS("means", "Ortalama", "Aritmetik & Ağırlıklı Ortalama"),
    UNIT_WEIGHT("unit_weight", "Birim Ağırlık", "Birim Ağırlık, Kütle & Kuvvet"),
    GEOMETRY_2D("geometry_2d", "2D Geometri", "Geometrik Alan, Çevre & Atalet"),
    GEOMETRY_3D("geometry_3d", "3D Hacim", "3D Hacim, Yüzey Alanı & Kütle"),
    TOLERANCE_BRIDGE("tolerance_bridge", "Tolerans Farkı", "Tolerans Bandı & ISO 286 Köprüsü"),
    SAFETY_THERMAL("safety_thermal", "Emniyet & Isıl", "Emniyet Katsayısı (FOS) & Isıl Köprü")
}

private data class SharedPresentedResult(
    val title: String,
    val primaryLabel: String,
    val primaryValue: String,
    val primaryUnit: String,
    val inputs: List<Pair<String, String>>,
    val items: List<Pair<String, String>>,
    val formulas: List<EngineeringFormulaInfo>,
    val steps: List<String>,
    val aiPrompt: String,
    val noteBody: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedTechnicalCalcsScreen(
    repository: CalculationRepository,
    noteRepository: NoteRepository? = null,
    onOpenTolerance: () -> Unit = {},
    onOpenThermalExpansion: () -> Unit = {},
    onOpenUnitConverter: () -> Unit = {},
    onAskKaplanAi: (String) -> Unit = {},
    onNavigateBack: () -> Unit,
    initialTab: SharedCalcTab = SharedCalcTab.INTERPOLATION,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layoutInfo = LocalKaplanLayoutInfo.current

    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var isSaved by remember { mutableStateOf(false) }

    // 1. Interpolation state
    var x1Str by remember { mutableStateOf("10") }
    var y1Str by remember { mutableStateOf("25") }
    var x2Str by remember { mutableStateOf("50") }
    var y2Str by remember { mutableStateOf("105") }
    var xTargetStr by remember { mutableStateOf("35") }

    // 2. Ratio & Percent state
    var rx1Str by remember { mutableStateOf("0") }
    var ry1Str by remember { mutableStateOf("0") }
    var rx2Str by remember { mutableStateOf("100") }
    var ry2Str by remember { mutableStateOf("25") }
    var pctBaseStr by remember { mutableStateOf("200") }
    var pctNewStr by remember { mutableStateOf("245") }
    var pctTargetDeltaStr by remember { mutableStateOf("15") }

    // 3. Means state
    var meanValuesStr by remember { mutableStateOf("120, 135, 140, 155") }
    var meanWeightsStr by remember { mutableStateOf("1, 2, 2, 3") }

    // 4. Unit weight state
    val presetMaterials = remember {
        val all = MaterialRepository.materials
        listOf("s355j2", "4140", "aisi304", "al6061t6", "al7075t6", "cuetp", "cuzn39pb3", "cusn8", "gg25", "pomc")
            .mapNotNull { id -> all.firstOrNull { it.id == id } }
    }
    var selectedMatName by remember { mutableStateOf("S355J2 Yapı Çeliği") }
    var densityStr by remember { mutableStateOf("7850") }
    var volumeCm3Str by remember { mutableStateOf("250") }
    var areaMm2Str by remember { mutableStateOf("1000") }

    // 5. 2D Geometry state
    var shape2D by remember { mutableStateOf(Geometric2DShape.RECTANGLE) }
    var g2dA by remember { mutableStateOf("120") }
    var g2dB by remember { mutableStateOf("80") }
    var g2dC by remember { mutableStateOf("50") }
    var g2dSides by remember { mutableIntStateOf(6) }

    // 6. 3D Geometry state
    var shape3D by remember { mutableStateOf(Geometric3DShape.CYLINDER) }
    var g3dA by remember { mutableStateOf("80") }
    var g3dB by remember { mutableStateOf("150") }
    var g3dC by remember { mutableStateOf("200") }
    var g3dDensity by remember { mutableStateOf("7850") }

    // 7. Tolerance Band state
    var tolNomStr by remember { mutableStateOf("50") }
    var tolUpperStr by remember { mutableStateOf("0.025") }
    var tolLowerStr by remember { mutableStateOf("0.000") }
    var tolMateUpperStr by remember { mutableStateOf("-0.009") }
    var tolMateLowerStr by remember { mutableStateOf("-0.025") }

    // 8. Safety Factor state
    var fosLimitStr by remember { mutableStateOf("355") }
    var fosWorkingStr by remember { mutableStateOf("165") }
    var fosUnitStr by remember { mutableStateOf("MPa") }

    val outcome: CommonCalcOutcome<SharedPresentedResult> = remember(
        selectedTab,
        x1Str, y1Str, x2Str, y2Str, xTargetStr,
        rx1Str, ry1Str, rx2Str, ry2Str, pctBaseStr, pctNewStr, pctTargetDeltaStr,
        meanValuesStr, meanWeightsStr,
        selectedMatName, densityStr, volumeCm3Str, areaMm2Str,
        shape2D, g2dA, g2dB, g2dC, g2dSides,
        shape3D, g3dA, g3dB, g3dC, g3dDensity,
        tolNomStr, tolUpperStr, tolLowerStr, tolMateUpperStr, tolMateLowerStr,
        fosLimitStr, fosWorkingStr, fosUnitStr
    ) {
        when (selectedTab) {
            SharedCalcTab.INTERPOLATION -> {
                val x1 = x1Str.replace(',', '.').toDoubleOrNull()
                val y1 = y1Str.replace(',', '.').toDoubleOrNull()
                val x2 = x2Str.replace(',', '.').toDoubleOrNull()
                val y2 = y2Str.replace(',', '.').toDoubleOrNull()
                val xt = xTargetStr.replace(',', '.').toDoubleOrNull()
                if (x1 == null || y1 == null || x2 == null || y2 == null || xt == null) {
                    CommonCalcOutcome.ValidationError("Lütfen x₁, y₁, x₂, y₂ ve hedef x için geçerli sayılar girin.")
                } else {
                    when (val res = CommonEngineeringCalculators.calculateLinearInterpolation(x1, y1, x2, y2, xt)) {
                        is CommonCalcOutcome.ValidationError -> res
                        is CommonCalcOutcome.Success -> {
                            val d = res.data
                            val yStr = String.format(Locale.US, "%.4f", d.yResult)
                            CommonCalcOutcome.Success(
                                SharedPresentedResult(
                                    title = "Doğrusal Enterpolasyon",
                                    primaryLabel = "Hesaplanan Değer y(x)",
                                    primaryValue = yStr,
                                    primaryUnit = "",
                                    inputs = listOf(
                                        "Nokta 1 (x₁, y₁)" to "($x1, $y1)",
                                        "Nokta 2 (x₂, y₂)" to "($x2, $y2)",
                                        "Hedef x" to "$xt"
                                    ),
                                    items = listOf(
                                        "Boyutsuz Oran t" to String.format(Locale.US, "%.4f", d.ratioT),
                                        "Doğru Eğimi m" to String.format(Locale.US, "%.5f", d.slope),
                                        "Mod" to if (d.isExtrapolation) "Ekstrapolasyon (Aralık Dışı)" else "İç Enterpolasyon"
                                    ),
                                    formulas = listOf(
                                        EngineeringFormulaInfo(
                                            nameTr = "Doğrusal Enterpolasyon",
                                            equation = "y = y₁ + ((x - x₁) / (x₂ - x₁)) · (y₂ - y₁)",
                                            standardReferenceId = "ISO_80000"
                                        )
                                    ),
                                    steps = d.formulaSteps,
                                    aiPrompt = "Doğrusal enterpolasyonda (x1=$x1, y1=$y1) ve (x2=$x2, y2=$y2) arasında x=$xt için y=$yStr çıktı. Mühendislik doğruluğu ve fiziksel anlamı nedir?",
                                    noteBody = "Doğrusal Enterpolasyon\nP1($x1,$y1) - P2($x2,$y2)\nx=$xt => y=$yStr (Eğim=${String.format(Locale.US, "%.4f", d.slope)})"
                                )
                            )
                        }
                    }
                }
            }

            SharedCalcTab.RATIO_PERCENT -> {
                val x1 = rx1Str.replace(',', '.').toDoubleOrNull()
                val y1 = ry1Str.replace(',', '.').toDoubleOrNull()
                val x2 = rx2Str.replace(',', '.').toDoubleOrNull()
                val y2 = ry2Str.replace(',', '.').toDoubleOrNull()
                val pb = pctBaseStr.replace(',', '.').toDoubleOrNull()
                val pn = pctNewStr.replace(',', '.').toDoubleOrNull()
                if (x1 == null || y1 == null || x2 == null || y2 == null || pb == null || pn == null) {
                    CommonCalcOutcome.ValidationError("Koordinat ve yüzde değişim alanlarına geçerli sayılar girin.")
                } else {
                    val ratioRes = CommonEngineeringCalculators.calculateTwoPointRatio(x1, y1, x2, y2)
                    val pctRes = CommonEngineeringCalculators.calculatePercentageChange(pb, pn)
                    if (ratioRes is CommonCalcOutcome.ValidationError) {
                        ratioRes
                    } else if (pctRes is CommonCalcOutcome.ValidationError) {
                        pctRes
                    } else {
                        val r = (ratioRes as CommonCalcOutcome.Success).data
                        val p = (pctRes as CommonCalcOutcome.Success).data
                        val targetPct = pctTargetDeltaStr.replace(',', '.').toDoubleOrNull()
                        val targetVal = targetPct?.let { CommonEngineeringCalculators.calculatePercentageTarget(pb, it) }
                        val slopeText = r.slope?.let { String.format(Locale.US, "%.4f", it) } ?: "Düşey (∞)"
                        val pctText = String.format(Locale.US, "%+.2f%%", p.percentChange)
                        val targetText = if (targetPct != null && targetVal != null) {
                            "${String.format(Locale.US, "%.3f", targetVal)} (%${String.format(Locale.US, "%+.1f", targetPct)})"
                        } else {
                            "—"
                        }
                        CommonCalcOutcome.Success(
                            SharedPresentedResult(
                                title = "İki Nokta Oranı, Eğim & Yüzde",
                                primaryLabel = "Yüzde Değişim & Eğim",
                                primaryValue = "$pctText | m=$slopeText",
                                primaryUnit = "",
                                inputs = listOf(
                                    "Noktalar" to "($x1,$y1) → ($x2,$y2)",
                                    "Yüzde Değişim" to "$pb → $pn",
                                    "Hedef Oran (%Δ)" to (targetPct?.let { "%${String.format(Locale.US, "%+.1f", it)}" } ?: "—")
                                ),
                                items = listOf(
                                    "Δx / Δy" to "${String.format(Locale.US, "%.3f", r.deltaX)} / ${String.format(Locale.US, "%.3f", r.deltaY)}",
                                    "Öklid Mesafesi d" to String.format(Locale.US, "%.4f", r.euclideanDistance),
                                    "Açı θ" to "${String.format(Locale.US, "%.2f", r.angleDegrees)}°",
                                    "Mutlak Fark ΔV" to String.format(Locale.US, "%+.3f (%s)", p.difference, p.directionLabelTr),
                                    "Hedef Değer V₁·(1+%Δ)" to targetText
                                ),
                                formulas = listOf(
                                    EngineeringFormulaInfo("Eğim ve Mesafe", "m = Δy / Δx, d = √(Δx² + Δy²)", standardReferenceId = "ISO_80000"),
                                    EngineeringFormulaInfo("Yüzde Değişim & Hedef", "%Δ = ((V₂ - V₁) / |V₁|) × 100 | V_hedef = V₁·(1 + %Δ/100)")
                                ),
                                steps = r.formulaSteps + p.formulaSteps + listOfNotNull(
                                    if (targetPct != null && targetVal != null) {
                                        "Hedef Değer: ${String.format(Locale.US, "%.3f", pb)} × (1 + ${String.format(Locale.US, "%.2f", targetPct)}/100) = ${String.format(Locale.US, "%.4f", targetVal)}"
                                    } else null
                                ),
                                aiPrompt = "İki nokta eğimi m=$slopeText (θ=${String.format(Locale.US, "%.2f", r.angleDegrees)}°) ve yüzde değişim $pctText hesaplandı. Özetler misin?",
                                noteBody = "Oran & Yüzde\n($x1,$y1)->($x2,$y2): Eğim=$slopeText, Mesafe=${String.format(Locale.US, "%.3f", r.euclideanDistance)}\nYüzde: $pb -> $pn ($pctText) | Hedef: $targetText"
                            )
                        )
                    }
                }
            }

            SharedCalcTab.MEANS -> {
                val values = meanValuesStr.split(",", ";", " ")
                    .mapNotNull { it.trim().replace(',', '.').toDoubleOrNull() }
                val weights = meanWeightsStr.split(",", ";", " ")
                    .mapNotNull { it.trim().replace(',', '.').toDoubleOrNull() }
                if (values.isEmpty()) {
                    CommonCalcOutcome.ValidationError("Değer listesi boş; virgülle ayrılmış sayılar girin (örn: 120, 135, 140).")
                } else {
                    val entries = values.mapIndexed { idx, v ->
                        WeightedValueEntry(value = v, weight = weights.getOrElse(idx) { 1.0 })
                    }
                    when (val res = CommonEngineeringCalculators.calculateMeans(entries)) {
                        is CommonCalcOutcome.ValidationError -> res
                        is CommonCalcOutcome.Success -> {
                            val d = res.data
                            CommonCalcOutcome.Success(
                                SharedPresentedResult(
                                    title = "Ortalama & İstatistik Analizi",
                                    primaryLabel = "Ağırlıklı Ortalama (x̄w)",
                                    primaryValue = String.format(Locale.US, "%.4f", d.weightedMean),
                                    primaryUnit = "",
                                    inputs = listOf(
                                        "Değerler (n=${d.count})" to meanValuesStr,
                                        "Ağırlıklar" to meanWeightsStr.ifBlank { "Eşit (1)" }
                                    ),
                                    items = listOf(
                                        "Aritmetik Ortalama (x̄)" to String.format(Locale.US, "%.4f", d.arithmeticMean),
                                        "Medyan (Ortanca)" to String.format(Locale.US, "%.4f", d.medianValue),
                                        "Min / Maks / Aralık" to "${String.format(Locale.US, "%.3f", d.minValue)} / ${String.format(Locale.US, "%.3f", d.maxValue)} (Δ=${String.format(Locale.US, "%.3f", d.rangeValue)})",
                                        "Örneklem Std. Sapma (s) / s²" to (if (d.sampleStdDev != null && d.sampleVariance != null) "${String.format(Locale.US, "%.4f", d.sampleStdDev)} | s²=${String.format(Locale.US, "%.3f", d.sampleVariance)}" else "— (n < 2)"),
                                        "Popülasyon Std. Sapma (σ) / CV%" to "${d.populationStdDev?.let { String.format(Locale.US, "%.4f", it) } ?: "—"} | ${d.coefficientOfVariationPercent?.let { "%${String.format(Locale.US, "%.2f", it)}" } ?: "—"}"
                                    ),
                                    formulas = listOf(
                                        EngineeringFormulaInfo("Ağırlıklı Ortalama", "x̄w = Σ(wᵢ·xᵢ) / Σwᵢ", standardReferenceId = "ISO_80000")
                                    ),
                                    steps = d.formulaSteps,
                                    aiPrompt = "Veri seti [$meanValuesStr], ağırlıklar [$meanWeightsStr] için aritmetik=${String.format(Locale.US, "%.3f", d.arithmeticMean)}, ağırlıklı=${String.format(Locale.US, "%.3f", d.weightedMean)} bulundu.",
                                    noteBody = "Ortalama Analizi (n=${d.count})\nAritmetik=${String.format(Locale.US, "%.4f", d.arithmeticMean)} | Ağırlıklı=${String.format(Locale.US, "%.4f", d.weightedMean)}"
                                )
                            )
                        }
                    }
                }
            }

            SharedCalcTab.UNIT_WEIGHT -> {
                val dens = densityStr.replace(',', '.').toDoubleOrNull()
                val vol = volumeCm3Str.replace(',', '.').toDoubleOrNull()
                val area = areaMm2Str.replace(',', '.').toDoubleOrNull()
                if (dens == null || vol == null) {
                    CommonCalcOutcome.ValidationError("Yoğunluk (kg/m³) ve hacim (cm³) pozitif sayı olmalıdır.")
                } else {
                    when (val res = CommonEngineeringCalculators.calculateUnitWeight(vol, dens, selectedMatName, area)) {
                        is CommonCalcOutcome.ValidationError -> res
                        is CommonCalcOutcome.Success -> {
                            val d = res.data
                            CommonCalcOutcome.Success(
                                SharedPresentedResult(
                                    title = "Birim Ağırlık ve Kütle",
                                    primaryLabel = "Hesaplanan Kütle (m)",
                                    primaryValue = String.format(Locale.US, "%.4f kg", d.massKg),
                                    primaryUnit = "kg",
                                    inputs = listOf(
                                        "Malzeme" to d.materialName,
                                        "Yoğunluk (ρ)" to "${String.format(Locale.US, "%.1f", d.densityKgPerM3)} kg/m³",
                                        "Hacim (V)" to "${String.format(Locale.US, "%.2f", d.volumeCm3)} cm³"
                                    ),
                                    items = listOf(
                                        "Gram Karşılığı" to "${String.format(Locale.US, "%.2f", d.massGrams)} g",
                                        "Ağırlık Kuvveti (G)" to "${String.format(Locale.US, "%.2f", d.weightForceNewton)} N (${String.format(Locale.US, "%.4f", d.weightForceKiloNewton)} kN)",
                                        "Birim Boy Kütlesi" to (d.linearMassKgPerM?.let { "${String.format(Locale.US, "%.3f", it)} kg/m" } ?: "—")
                                    ),
                                    formulas = listOf(
                                        EngineeringFormulaInfo("Kütle ve Ağırlık", "m = ρ · V | G = m · 9.80665", standardReferenceId = "ISO_80000")
                                    ),
                                    steps = d.formulaSteps,
                                    aiPrompt = "${d.materialName} (ρ=${d.densityKgPerM3} kg/m³) ve V=${d.volumeCm3} cm³ için kütle ${String.format(Locale.US, "%.4f", d.massKg)} kg bulundu.",
                                    noteBody = "Birim Ağırlık (${d.materialName})\nV=${d.volumeCm3} cm³, ρ=${d.densityKgPerM3} kg/m³ => m=${String.format(Locale.US, "%.4f", d.massKg)} kg (${String.format(Locale.US, "%.2f", d.weightForceNewton)} N)"
                                )
                            )
                        }
                    }
                }
            }

            SharedCalcTab.GEOMETRY_2D -> {
                val a = g2dA.replace(',', '.').toDoubleOrNull()
                val b = g2dB.replace(',', '.').toDoubleOrNull() ?: 0.0
                val c = g2dC.replace(',', '.').toDoubleOrNull() ?: 0.0
                if (a == null) {
                    CommonCalcOutcome.ValidationError("Ana ölçü pozitif bir sayı olmalıdır.")
                } else {
                    when (val res = CommonEngineeringCalculators.calculateGeometric2D(shape2D, a, b, c, g2dSides)) {
                        is CommonCalcOutcome.ValidationError -> res
                        is CommonCalcOutcome.Success -> {
                            val d = res.data
                            CommonCalcOutcome.Success(
                                SharedPresentedResult(
                                    title = "2D Geometri (${d.shape.titleTr})",
                                    primaryLabel = "Kesit Alanı (A)",
                                    primaryValue = "${String.format(Locale.US, "%.2f", d.areaMm2)} mm²",
                                    primaryUnit = "mm²",
                                    inputs = listOf(
                                        "Şekil" to d.shape.titleTr,
                                        "Ölçüler" to "a=$a, b=$b, c=$c"
                                    ),
                                    items = listOf(
                                        "Alan (cm² / m²)" to "${String.format(Locale.US, "%.3f", d.areaCm2)} cm² | ${String.format(Locale.US, "%.5f", d.areaM2)} m²",
                                        "Çevre (Ç)" to (d.perimeterMm?.let { "${String.format(Locale.US, "%.2f", it)} mm" } ?: "—"),
                                        "Atalet Momenti (Ix)" to (d.momentOfInertiaIxCm4?.let { "${String.format(Locale.US, "%.3f", it)} cm⁴" } ?: "—")
                                    ),
                                    formulas = listOf(
                                        EngineeringFormulaInfo(d.shape.titleTr, d.shape.formulaSummary, standardReferenceId = "ISO_80000")
                                    ),
                                    steps = d.formulaSteps,
                                    aiPrompt = "${d.shape.titleTr} kesiti için Alan=${String.format(Locale.US, "%.2f", d.areaMm2)} mm² hesaplandı.",
                                    noteBody = "2D Geometri (${d.shape.titleTr})\nAlan=${String.format(Locale.US, "%.2f", d.areaMm2)} mm² (${String.format(Locale.US, "%.3f", d.areaCm2)} cm²)"
                                )
                            )
                        }
                    }
                }
            }

            SharedCalcTab.GEOMETRY_3D -> {
                val a = g3dA.replace(',', '.').toDoubleOrNull()
                val b = g3dB.replace(',', '.').toDoubleOrNull() ?: 0.0
                val c = g3dC.replace(',', '.').toDoubleOrNull() ?: 0.0
                val dens = g3dDensity.replace(',', '.').toDoubleOrNull()
                if (a == null) {
                    CommonCalcOutcome.ValidationError("Ana boyut pozitif bir sayı olmalıdır.")
                } else {
                    when (val res = CommonEngineeringCalculators.calculateGeometric3D(shape3D, a, b, c, dens)) {
                        is CommonCalcOutcome.ValidationError -> res
                        is CommonCalcOutcome.Success -> {
                            val d = res.data
                            CommonCalcOutcome.Success(
                                SharedPresentedResult(
                                    title = "3D Hacim (${d.shape.titleTr})",
                                    primaryLabel = "Hacim (V)",
                                    primaryValue = "${String.format(Locale.US, "%.2f", d.volumeCm3)} cm³",
                                    primaryUnit = "cm³",
                                    inputs = listOf(
                                        "Cisim" to d.shape.titleTr,
                                        "Boyutlar (mm)" to "a=$a, b=$b, c=$c"
                                    ),
                                    items = listOf(
                                        "Litre / m³" to "${String.format(Locale.US, "%.4f", d.volumeLiters)} L | ${String.format(Locale.US, "%.6f", d.volumeM3)} m³",
                                        "Yüzey Alanı" to (d.surfaceAreaCm2?.let { "${String.format(Locale.US, "%.2f", it)} cm²" } ?: "—"),
                                        "Tahmini Kütle" to (d.estimatedMassKg?.let { "${String.format(Locale.US, "%.3f", it)} kg" } ?: "Yoğunluk girilmedi")
                                    ),
                                    formulas = listOf(
                                        EngineeringFormulaInfo(d.shape.titleTr, d.shape.formulaSummary, standardReferenceId = "ISO_80000")
                                    ),
                                    steps = d.formulaSteps,
                                    aiPrompt = "${d.shape.titleTr} için V=${String.format(Locale.US, "%.2f", d.volumeCm3)} cm³ hesaplandı.",
                                    noteBody = "3D Hacim (${d.shape.titleTr})\nV=${String.format(Locale.US, "%.2f", d.volumeCm3)} cm³ (${String.format(Locale.US, "%.4f", d.volumeLiters)} L)"
                                )
                            )
                        }
                    }
                }
            }

            SharedCalcTab.TOLERANCE_BRIDGE -> {
                val nom = tolNomStr.replace(',', '.').toDoubleOrNull()
                val up = tolUpperStr.replace(',', '.').toDoubleOrNull()
                val low = tolLowerStr.replace(',', '.').toDoubleOrNull()
                val mUp = tolMateUpperStr.replace(',', '.').toDoubleOrNull()
                val mLow = tolMateLowerStr.replace(',', '.').toDoubleOrNull()
                if (nom == null || up == null || low == null) {
                    CommonCalcOutcome.ValidationError("Nominal ölçü ve üst/alt sapmaları girin.")
                } else {
                    when (val res = CommonEngineeringCalculators.calculateToleranceBand(nom, up, low, mUp, mLow)) {
                        is CommonCalcOutcome.ValidationError -> res
                        is CommonCalcOutcome.Success -> {
                            val d = res.data
                            CommonCalcOutcome.Success(
                                SharedPresentedResult(
                                    title = "Tolerans Farkı & Sınır Hesabı",
                                    primaryLabel = "Tolerans Bandı (T)",
                                    primaryValue = "${String.format(Locale.US, "%.4f", d.toleranceWidthMm)} mm",
                                    primaryUnit = "mm",
                                    inputs = listOf(
                                        "Nominal" to "$nom mm (+$up / $low)",
                                        "Karşı Parça" to if (mUp != null && mLow != null) "+$mUp / $mLow mm" else "Girilmedi"
                                    ),
                                    items = listOf(
                                        "Maks / Min Sınır" to "${String.format(Locale.US, "%.4f", d.maxLimitMm)} / ${String.format(Locale.US, "%.4f", d.minLimitMm)} mm",
                                        "Orta Ölçü" to "${String.format(Locale.US, "%.4f", d.midPointMm)} mm",
                                        "Maks / Min Geçme Farkı" to if (d.pairMaxClearanceOrGapMm != null && d.pairMinClearanceOrGapMm != null) {
                                            "${String.format(Locale.US, "%+.4f", d.pairMaxClearanceOrGapMm)} / ${String.format(Locale.US, "%+.4f", d.pairMinClearanceOrGapMm)} mm"
                                        } else "—"
                                    ),
                                    formulas = listOf(
                                        EngineeringFormulaInfo("Tolerans Farkı", "T = ES - EI | Maks Boşluk = D_max - d_min", standardReferenceId = "ISO_286_1")
                                    ),
                                    steps = d.formulaSteps,
                                    aiPrompt = "Nominal $nom mm (+$up / $low) için tolerans bandı T=${String.format(Locale.US, "%.4f", d.toleranceWidthMm)} mm hesaplandı.",
                                    noteBody = "Tolerans Bandı\nNominal $nom (+$up/$low) => T=${String.format(Locale.US, "%.4f", d.toleranceWidthMm)} mm"
                                )
                            )
                        }
                    }
                }
            }

            SharedCalcTab.SAFETY_THERMAL -> {
                val lim = fosLimitStr.replace(',', '.').toDoubleOrNull()
                val work = fosWorkingStr.replace(',', '.').toDoubleOrNull()
                if (lim == null || work == null) {
                    CommonCalcOutcome.ValidationError("Sınır dayanım ve çalışma yükü pozitif sayı olmalıdır.")
                } else {
                    when (val res = CommonEngineeringCalculators.calculateSafetyFactor(lim, work, fosUnitStr.ifBlank { "MPa" })) {
                        is CommonCalcOutcome.ValidationError -> res
                        is CommonCalcOutcome.Success -> {
                            val d = res.data
                            CommonCalcOutcome.Success(
                                SharedPresentedResult(
                                    title = "Emniyet Katsayısı (FOS) Hesabı",
                                    primaryLabel = "Emniyet Katsayısı (S)",
                                    primaryValue = String.format(Locale.US, "%.3f", d.safetyFactor),
                                    primaryUnit = "",
                                    inputs = listOf(
                                        "Sınır Değer (Rp0.2 / F_kr)" to "$lim $fosUnitStr",
                                        "Çalışma Değeri" to "$work $fosUnitStr"
                                    ),
                                    items = listOf(
                                        "Kapasite Kullanımı" to "%${String.format(Locale.US, "%.1f", d.utilizationPercent)}",
                                        "Emniyet Payı" to "%${String.format(Locale.US, "%.1f", d.marginPercent)}",
                                        "Değerlendirme" to d.assessmentTr
                                    ),
                                    formulas = listOf(
                                        EngineeringFormulaInfo("Emniyet Katsayısı", "S = Sınır Dayanım / Çalışma Gerilmesi", standardReferenceId = "EN_1990")
                                    ),
                                    steps = d.formulaSteps,
                                    aiPrompt = "Sınır=$lim $fosUnitStr, çalışma=$work $fosUnitStr için Emniyet Katsayısı S=${String.format(Locale.US, "%.3f", d.safetyFactor)} (${d.assessmentTr}) çıktı. Yorumlar mısın?",
                                    noteBody = "Emniyet Katsayısı\nSınır=$lim $fosUnitStr, Çalışma=$work $fosUnitStr => FOS=${String.format(Locale.US, "%.3f", d.safetyFactor)} (${d.assessmentTr})"
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    KaplanCarbonBackdrop(
        modifier = modifier.testTag("shared_technical_calcs_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            KaplanTopAppBar(
                title = "Ortak Teknik Hesaplamalar",
                subtitle = selectedTab.fullTitleTr.uppercase(),
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0B0D11))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SharedCalcTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) KaplanOrangePrimary else Color(0xFF17191F))
                            .clickable { selectedTab = tab; isSaved = false }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("shared_calc_tab_${tab.key}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.titleTr,
                            color = if (isSelected) Color(0xFF060709) else KaplanMetallicSilver,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            ResponsiveCalculatorLayout(
                leftContent = {
                    item {
                        KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                            Text(
                                text = selectedTab.fullTitleTr,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )

                            when (selectedTab) {
                                SharedCalcTab.INTERPOLATION -> {
                                    ResponsiveTwoColumnPair(
                                        first = { m -> KaplanNumberField(x1Str, { x1Str = it; isSaved = false }, "x₁", testTag = "input_interp_x1", modifier = m) },
                                        second = { m -> KaplanNumberField(y1Str, { y1Str = it; isSaved = false }, "y₁", testTag = "input_interp_y1", modifier = m) }
                                    )
                                    ResponsiveTwoColumnPair(
                                        first = { m -> KaplanNumberField(x2Str, { x2Str = it; isSaved = false }, "x₂", testTag = "input_interp_x2", modifier = m) },
                                        second = { m -> KaplanNumberField(y2Str, { y2Str = it; isSaved = false }, "y₂", testTag = "input_interp_y2", modifier = m) }
                                    )
                                    KaplanNumberField(xTargetStr, { xTargetStr = it; isSaved = false }, "Hedef x Değeri", testTag = "input_interp_x_target")
                                }

                                SharedCalcTab.RATIO_PERCENT -> {
                                    Text("İki Nokta Eğim & Mesafe", color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    ResponsiveTwoColumnPair(
                                        first = { m -> KaplanNumberField(rx1Str, { rx1Str = it; isSaved = false }, "x₁", testTag = "input_ratio_x1", modifier = m) },
                                        second = { m -> KaplanNumberField(ry1Str, { ry1Str = it; isSaved = false }, "y₁", testTag = "input_ratio_y1", modifier = m) }
                                    )
                                    ResponsiveTwoColumnPair(
                                        first = { m -> KaplanNumberField(rx2Str, { rx2Str = it; isSaved = false }, "x₂", testTag = "input_ratio_x2", modifier = m) },
                                        second = { m -> KaplanNumberField(ry2Str, { ry2Str = it; isSaved = false }, "y₂", testTag = "input_ratio_y2", modifier = m) }
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Yüzde Artış / Azalış", color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    ResponsiveTwoColumnPair(
                                        first = { m -> KaplanNumberField(pctBaseStr, { pctBaseStr = it; isSaved = false }, "Başlangıç (V₁)", testTag = "input_pct_base", modifier = m) },
                                        second = { m -> KaplanNumberField(pctNewStr, { pctNewStr = it; isSaved = false }, "Yeni Değer (V₂)", testTag = "input_pct_new", modifier = m) }
                                    )
                                    KaplanNumberField(pctTargetDeltaStr, { pctTargetDeltaStr = it; isSaved = false }, "Hedef Yüzde (%Δ, opsiyonel)", "%", "input_pct_target_delta")
                                }

                                SharedCalcTab.MEANS -> {
                                    OutlinedTextField(
                                        value = meanValuesStr,
                                        onValueChange = { meanValuesStr = it; isSaved = false },
                                        label = { Text("Değerler (virgülle ayırın)") },
                                        colors = kaplanOutlinedFieldColors(),
                                        modifier = Modifier.fillMaxWidth().testTag("input_mean_values")
                                    )
                                    OutlinedTextField(
                                        value = meanWeightsStr,
                                        onValueChange = { meanWeightsStr = it; isSaved = false },
                                        label = { Text("Ağırlıklar (opsiyonel, virgülle ayırın)") },
                                        colors = kaplanOutlinedFieldColors(),
                                        modifier = Modifier.fillMaxWidth().testTag("input_mean_weights")
                                    )
                                }

                                SharedCalcTab.UNIT_WEIGHT -> {
                                    Text("Hızlı Malzeme Yoğunluğu Seç (Kütüphaneden)", color = KaplanMetallicGray, fontSize = 11.5.sp)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        presetMaterials.forEach { mat ->
                                            FilterChip(
                                                selected = selectedMatName.startsWith(mat.name),
                                                onClick = {
                                                    selectedMatName = mat.name
                                                    densityStr = mat.density.toInt().toString()
                                                    isSaved = false
                                                },
                                                label = { Text("${mat.name} (${mat.density.toInt()})", fontSize = 11.sp) },
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("unit_weight_mat_${mat.id}"),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = KaplanOrangePrimary,
                                                    selectedLabelColor = Color(0xFF060709),
                                                    containerColor = Color(0xFF17191F),
                                                    labelColor = KaplanMetallicSilver
                                                )
                                            )
                                        }
                                    }
                                    KaplanNumberField(densityStr, { densityStr = it; selectedMatName = "Özel Malzeme"; isSaved = false }, "Yoğunluk (ρ)", "kg/m³", "input_uw_density")
                                    KaplanNumberField(volumeCm3Str, { volumeCm3Str = it; isSaved = false }, "Hacim (V)", "cm³", "input_uw_volume")
                                    KaplanNumberField(areaMm2Str, { areaMm2Str = it; isSaved = false }, "Kesit Alanı (Opsiyonel: kg/m için)", "mm²", "input_uw_area")
                                }

                                SharedCalcTab.GEOMETRY_2D -> {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Geometric2DShape.entries.forEach { s ->
                                            FilterChip(
                                                selected = shape2D == s,
                                                onClick = { shape2D = s; isSaved = false },
                                                label = { Text(s.titleTr, fontSize = 11.sp) },
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("geom2d_chip_${s.name.lowercase()}"),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = KaplanOrangePrimary,
                                                    selectedLabelColor = Color(0xFF060709),
                                                    containerColor = Color(0xFF17191F),
                                                    labelColor = KaplanMetallicSilver
                                                )
                                            )
                                        }
                                    }
                                    when (shape2D) {
                                        Geometric2DShape.RECTANGLE, Geometric2DShape.TRIANGLE -> {
                                            KaplanNumberField(g2dA, { g2dA = it; isSaved = false }, "Genişlik / Taban (b)", "mm", "input_g2d_a")
                                            KaplanNumberField(g2dB, { g2dB = it; isSaved = false }, "Yükseklik (h)", "mm", "input_g2d_b")
                                        }
                                        Geometric2DShape.TRAPEZOID -> {
                                            KaplanNumberField(g2dA, { g2dA = it; isSaved = false }, "Alt Taban (a)", "mm", "input_g2d_a")
                                            KaplanNumberField(g2dB, { g2dB = it; isSaved = false }, "Üst Taban (b)", "mm", "input_g2d_b")
                                            KaplanNumberField(g2dC, { g2dC = it; isSaved = false }, "Yükseklik (h)", "mm", "input_g2d_c")
                                        }
                                        Geometric2DShape.CIRCLE -> {
                                            KaplanNumberField(g2dA, { g2dA = it; isSaved = false }, "Çap (D)", "mm", "input_g2d_a")
                                        }
                                        Geometric2DShape.ANNULUS -> {
                                            KaplanNumberField(g2dA, { g2dA = it; isSaved = false }, "Dış Çap (D)", "mm", "input_g2d_a")
                                            KaplanNumberField(g2dB, { g2dB = it; isSaved = false }, "İç Çap (d)", "mm", "input_g2d_b")
                                        }
                                        Geometric2DShape.ELLIPSE -> {
                                            KaplanNumberField(g2dA, { g2dA = it; isSaved = false }, "Yarı Eksen a", "mm", "input_g2d_a")
                                            KaplanNumberField(g2dB, { g2dB = it; isSaved = false }, "Yarı Eksen b", "mm", "input_g2d_b")
                                        }
                                        Geometric2DShape.REGULAR_POLYGON -> {
                                            KaplanNumberField(g2dA, { g2dA = it; isSaved = false }, "Kenar Uzunluğu (s)", "mm", "input_g2d_a")
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                listOf(5, 6, 8, 12).forEach { n ->
                                                    FilterChip(
                                                        selected = g2dSides == n,
                                                        onClick = { g2dSides = n; isSaved = false },
                                                        label = { Text("$n-gen", fontSize = 11.sp) },
                                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                SharedCalcTab.GEOMETRY_3D -> {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Geometric3DShape.entries.forEach { s ->
                                            FilterChip(
                                                selected = shape3D == s,
                                                onClick = { shape3D = s; isSaved = false },
                                                label = { Text(s.titleTr, fontSize = 11.sp) },
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("geom3d_chip_${s.name.lowercase()}"),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = KaplanOrangePrimary,
                                                    selectedLabelColor = Color(0xFF060709),
                                                    containerColor = Color(0xFF17191F),
                                                    labelColor = KaplanMetallicSilver
                                                )
                                            )
                                        }
                                    }
                                    when (shape3D) {
                                        Geometric3DShape.RECTANGULAR_PRISM -> {
                                            KaplanNumberField(g3dA, { g3dA = it; isSaved = false }, "En (a)", "mm", "input_g3d_a")
                                            KaplanNumberField(g3dB, { g3dB = it; isSaved = false }, "Boy (b)", "mm", "input_g3d_b")
                                            KaplanNumberField(g3dC, { g3dC = it; isSaved = false }, "Yükseklik (h)", "mm", "input_g3d_c")
                                        }
                                        Geometric3DShape.CYLINDER, Geometric3DShape.CONE -> {
                                            KaplanNumberField(g3dA, { g3dA = it; isSaved = false }, "Çap (D)", "mm", "input_g3d_a")
                                            KaplanNumberField(g3dB, { g3dB = it; isSaved = false }, "Yükseklik (h)", "mm", "input_g3d_b")
                                        }
                                        Geometric3DShape.HOLLOW_CYLINDER -> {
                                            KaplanNumberField(g3dA, { g3dA = it; isSaved = false }, "Dış Çap (D)", "mm", "input_g3d_a")
                                            KaplanNumberField(g3dB, { g3dB = it; isSaved = false }, "İç Çap (d)", "mm", "input_g3d_b")
                                            KaplanNumberField(g3dC, { g3dC = it; isSaved = false }, "Uzunluk (L)", "mm", "input_g3d_c")
                                        }
                                        Geometric3DShape.FRUSTUM_CONE -> {
                                            KaplanNumberField(g3dA, { g3dA = it; isSaved = false }, "Büyük Çap (D)", "mm", "input_g3d_a")
                                            KaplanNumberField(g3dB, { g3dB = it; isSaved = false }, "Küçük Çap (d)", "mm", "input_g3d_b")
                                            KaplanNumberField(g3dC, { g3dC = it; isSaved = false }, "Yükseklik (h)", "mm", "input_g3d_c")
                                        }
                                        Geometric3DShape.SPHERE -> {
                                            KaplanNumberField(g3dA, { g3dA = it; isSaved = false }, "Çap (D)", "mm", "input_g3d_a")
                                        }
                                    }
                                    KaplanNumberField(g3dDensity, { g3dDensity = it; isSaved = false }, "Malzeme Yoğunluğu (Opsiyonel)", "kg/m³", "input_g3d_density")
                                }

                                SharedCalcTab.TOLERANCE_BRIDGE -> {
                                    KaplanNumberField(tolNomStr, { tolNomStr = it; isSaved = false }, "Nominal Ölçü", "mm", "input_tol_nom")
                                    ResponsiveTwoColumnPair(
                                        first = { m -> KaplanNumberField(tolUpperStr, { tolUpperStr = it; isSaved = false }, "Üst Sapma (ES)", "mm", "input_tol_up", modifier = m) },
                                        second = { m -> KaplanNumberField(tolLowerStr, { tolLowerStr = it; isSaved = false }, "Alt Sapma (EI)", "mm", "input_tol_low", modifier = m) }
                                    )
                                    ResponsiveTwoColumnPair(
                                        first = { m -> KaplanNumberField(tolMateUpperStr, { tolMateUpperStr = it; isSaved = false }, "Karşı Parça Üst (es)", "mm", "input_tol_m_up", modifier = m) },
                                        second = { m -> KaplanNumberField(tolMateLowerStr, { tolMateLowerStr = it; isSaved = false }, "Karşı Parça Alt (ei)", "mm", "input_tol_m_low", modifier = m) }
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    KaplanOrangeActionButton(
                                        text = "ISO 286 Delik / Mil Modülünü Aç",
                                        onClick = onOpenTolerance,
                                        icon = Icons.Default.Straighten,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("btn_open_iso286_tolerance")
                                    )
                                }

                                SharedCalcTab.SAFETY_THERMAL -> {
                                    KaplanNumberField(fosLimitStr, { fosLimitStr = it; isSaved = false }, "Sınır Dayanım (Rp0.2 / Kritik Yük)", fosUnitStr, "input_fos_limit")
                                    KaplanNumberField(fosWorkingStr, { fosWorkingStr = it; isSaved = false }, "Çalışma Gerilmesi / Yükü", fosUnitStr, "input_fos_working")
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("MPa", "kN", "Nm").forEach { unit ->
                                            FilterChip(
                                                selected = fosUnitStr == unit,
                                                onClick = { fosUnitStr = unit; isSaved = false },
                                                label = { Text(unit, fontSize = 11.sp) },
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Card(
                                        shape = RoundedCornerShape(10.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF17191F)),
                                        border = BorderStroke(1.dp, KaplanWarningOrange.copy(alpha = 0.5f))
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "Doğrusal Isıl Genleşme (ΔL = α · L₀ · ΔT)",
                                                color = KaplanWarningOrange,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp
                                            )
                                            Text(
                                                text = "Mükerrer motor oluşturmadan mevcut Sıcaklık ve Isı modülündeki Isıl Genleşme sekmesine doğrudan geçin.",
                                                color = KaplanMetallicGray,
                                                fontSize = 11.sp
                                            )
                                            OutlinedButton(
                                                onClick = onOpenThermalExpansion,
                                                border = BorderStroke(1.dp, KaplanWarningOrange),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("btn_open_thermal_expansion")
                                            ) {
                                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = KaplanWarningOrange, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Isıl Genleşme (ΔL) Modülünü Aç", color = KaplanWarningOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = KaplanWarningOrange, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            rightContent = {
                when (outcome) {
                    is CommonCalcOutcome.ValidationError -> item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF281216)),
                            border = BorderStroke(1.dp, KaplanErrorRed),
                            modifier = Modifier.fillMaxWidth().testTag("shared_calc_error_card")
                        ) {
                            Text(
                                text = outcome.messageTr,
                                color = KaplanErrorRed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    is CommonCalcOutcome.Success -> {
                        val res = outcome.data
                        item {
                            val calcEntity = remember(res) {
                                CalculationEntity(
                                    title = "${res.title}: ${res.primaryValue}",
                                    category = "Ortak Teknik Hesaplamalar",
                                    inputSummary = res.inputs.joinToString(", ") { "${it.first}: ${it.second}" },
                                    resultSummary = res.items.take(3).joinToString(" | ") { "${it.first}: ${it.second}" },
                                    formulaUsed = res.formulas.joinToString("; ") { it.equation },
                                    calculationSteps = res.steps.joinToString("\n")
                                )
                            }

                            ResultCard(
                                title = res.title,
                                primaryResultLabel = res.primaryLabel,
                                primaryResultValue = res.primaryValue,
                                items = res.items,
                                formulaSteps = res.steps.joinToString("\n"),
                                isSaved = isSaved,
                                favoriteCategory = "Ortak Teknik Hesaplamalar",
                                favoriteCalculation = calcEntity,
                                onSaveToHistory = {
                                    scope.launch {
                                        repository.save(calcEntity)
                                        isSaved = true
                                        Toast.makeText(context, "Hesaplama geçmişe kaydedildi", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onGeneratePdf = {
                                    val report = CommonEngineeringCalculators.buildUnifiedReport(
                                        title = res.title,
                                        inputs = res.inputs,
                                        formulas = res.formulas,
                                        steps = res.steps,
                                        primaryLabel = res.primaryLabel,
                                        primaryValue = res.primaryValue,
                                        primaryUnit = res.primaryUnit,
                                        extraItems = res.items.mapIndexed { idx, (k, v) ->
                                            EngineeringParameterValue("res_$idx", k, displayValue = v)
                                        }
                                    )
                                    val file = report.exportPdf(context, share = true)
                                    if (file == null) {
                                        Toast.makeText(context, "PDF oluşturulamadı", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }

                        item {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (noteRepository != null) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                noteRepository.saveOrUpdateNote(
                                                    id = null,
                                                    noteUuid = UUID.randomUUID().toString(),
                                                    title = res.title,
                                                    content = res.noteBody,
                                                    category = "Ölçüler ve Teknik Bilgiler",
                                                    tagsCsv = "OrtakHesap, P8",
                                                    isPinned = false,
                                                    createdAt = System.currentTimeMillis()
                                                )
                                                Toast.makeText(context, "Not Defterim'e aktarıldı", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        border = BorderStroke(1.dp, KaplanWarningAmber.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("btn_shared_save_note")
                                    ) {
                                        Icon(Icons.Default.EditNote, contentDescription = null, tint = KaplanWarningAmber, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Not Defterime Aktar", color = KaplanWarningAmber, fontSize = 12.sp)
                                    }
                                }

                                OutlinedButton(
                                    onClick = onOpenUnitConverter,
                                    border = BorderStroke(1.dp, KaplanBorderGray),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_shared_open_unit_converter")
                                ) {
                                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = KaplanMetallicSilver, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Birim Dönüştürücü", color = KaplanMetallicSilver, fontSize = 12.sp)
                                }

                                OutlinedButton(
                                    onClick = { onAskKaplanAi(res.aiPrompt) },
                                    border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_shared_ask_ai")
                                ) {
                                    Icon(Icons.Default.Psychology, contentDescription = null, tint = Color(0xFFC084FC), modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("KAPLAN AI'a Sor", color = Color(0xFFC084FC), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                item {
                    DisclaimerCard()
                }
            }
        )
        }
    }
}
