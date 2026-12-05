package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.data.repository.BeltCatalogData
import com.example.data.repository.BeltCategory
import com.example.data.repository.BeltProfileSpec
import com.example.data.repository.DailyDutyHours
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.LoadShockLevel
import com.example.data.repository.LocalFavoriteRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import com.example.domain.calculations.BeltDriveLayout
import com.example.domain.calculations.BeltSelectionCandidate
import com.example.domain.calculations.PulleyBeltCalculator
import com.example.domain.calculations.PulleyBeltUnitConverter
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.ResultCard
import com.example.ui.theme.KaplanDashboardAccentPrimary
import com.example.ui.theme.KaplanDashboardAccentSecondary
import com.example.ui.theme.KaplanDashboardCard
import com.example.ui.theme.KaplanDashboardCardBorder
import com.example.ui.theme.KaplanDashboardSubtitle
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

@Composable
fun PulleySectionCard(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    KaplanMetallicCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = KaplanDashboardSubtitle, fontSize = 11.5.sp)
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
fun PulleyErrorBanner(message: String) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = KaplanErrorRed.copy(alpha = 0.14f)),
        border = BorderStroke(1.dp, KaplanErrorRed.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = KaplanErrorRed, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(message, color = Color.White, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
fun PulleyWarningBanner(messages: List<String>) {
    if (messages.isEmpty()) return
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = KaplanWarningAmber.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, KaplanWarningAmber.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            messages.forEach { msg ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = KaplanWarningAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(msg, color = Color(0xFFFDE68A), fontSize = 11.5.sp, lineHeight = 15.sp)
                }
            }
        }
    }
}

// =========================================================================
// TAB 1: DEVİR VE KASNAK ÇAPI HESABI
// =========================================================================
@Composable
fun PulleySpeedDiameterTab(
    d1Str: String,
    onD1Change: (String) -> Unit,
    d2Str: String,
    onD2Change: (String) -> Unit,
    n1Str: String,
    onN1Change: (String) -> Unit,
    slipStr: String,
    onSlipChange: (String) -> Unit,
    isSynchronous: Boolean,
    onSyncToggle: (Boolean) -> Unit,
    onSaveHistory: (title: String, inputs: String, results: String, formula: String, steps: String) -> Unit
) {
    val context = LocalContext.current
    var targetN2Str by remember { mutableStateOf("") }
    var isSaved by remember { mutableStateOf(false) }

    val result = remember(d1Str, d2Str, n1Str, slipStr, isSynchronous) {
        PulleyBeltCalculator.calculateSpeedAndDiameter(
            driverDiameterMm = d1Str.toDoubleOrNull(),
            drivenDiameterMm = d2Str.toDoubleOrNull(),
            inputRpm = n1Str.toDoubleOrNull(),
            slipPercent = slipStr.toDoubleOrNull() ?: 0.0,
            isSynchronousBelt = isSynchronous
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PulleySectionCard(
            title = "1. Devir ve Kasnak Çapı Parametreleri",
            subtitle = "Temel bağıntı: n1 × D1 = n2 × D2 (+ isteğe bağlı kayış kayması)"
        ) {
            KaplanNumberField(
                value = d1Str,
                onValueChange = { onD1Change(it); isSaved = false },
                label = "Sürücü Kasnak Çapı (D1)",
                unitSuffix = "mm",
                testTag = "pulley_input_d1",
                helperText = d1Str.toDoubleOrNull()?.let { "≈ ${String.format("%.2f", PulleyBeltUnitConverter.mmToInch(it))} inç" }
            )
            KaplanNumberField(
                value = d2Str,
                onValueChange = { onD2Change(it); isSaved = false },
                label = "Sürülen Kasnak Çapı (D2)",
                unitSuffix = "mm",
                testTag = "pulley_input_d2",
                helperText = d2Str.toDoubleOrNull()?.let { "≈ ${String.format("%.2f", PulleyBeltUnitConverter.mmToInch(it))} inç" }
            )
            KaplanNumberField(
                value = n1Str,
                onValueChange = { onN1Change(it); isSaved = false },
                label = "Giriş Devri (n1)",
                unitSuffix = "d/dk",
                testTag = "pulley_input_n1"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Senkron / Triger Kayış (Kaymasız)", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Açık ise kayma fiziksel olarak %0 alınır", color = KaplanDashboardSubtitle, fontSize = 11.sp)
                }
                Switch(
                    checked = isSynchronous,
                    onCheckedChange = { onSyncToggle(it); isSaved = false },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = KaplanDashboardAccentPrimary
                    ),
                    modifier = Modifier.testTag("switch_pulley_sync_no_slip")
                )
            }

            if (!isSynchronous) {
                KaplanNumberField(
                    value = slipStr,
                    onValueChange = { onSlipChange(it); isSaved = false },
                    label = "Kayış Kayma Oranı (İsteğe Bağlı)",
                    unitSuffix = "%",
                    testTag = "pulley_input_slip",
                    helperText = "Tipik V/düz kayış kayması: %0.5 – %2.0 (yoksa 0 bırakın)"
                )
            }

            HorizontalDivider(color = KaplanDashboardCardBorder, modifier = Modifier.padding(vertical = 8.dp))
            Text("İstenen Çıkış Devrinden D2 Çöz:", color = KaplanDashboardAccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            ResponsiveTwoColumnPair(
                leftWeight = 1.15f,
                rightWeight = 0.85f,
                first = { mod ->
                    KaplanNumberField(
                        value = targetN2Str,
                        onValueChange = { targetN2Str = it },
                        label = "Hedef n2",
                        unitSuffix = "d/dk",
                        testTag = "pulley_input_target_n2",
                        modifier = mod
                    )
                },
                second = { mod ->
                    KaplanOrangeActionButton(
                        text = "D2 Hesapla",
                        onClick = {
                            val d1 = d1Str.toDoubleOrNull()
                            val n1 = n1Str.toDoubleOrNull()
                            val tN2 = targetN2Str.toDoubleOrNull()
                            val slip = if (isSynchronous) 0.0 else (slipStr.toDoubleOrNull() ?: 0.0)
                            val solvedD2 = if (d1 != null && n1 != null && tN2 != null) {
                                PulleyBeltCalculator.solveDrivenDiameterMm(d1, n1, tN2, slip)
                            } else null
                            if (solvedD2 != null) {
                                onD2Change(String.format(Locale.US, "%.1f", solvedD2))
                                isSaved = false
                            } else {
                                Toast.makeText(context, "D1, n1 ve geçerli hedef n2 giriniz", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = mod.testTag("btn_solve_d2")
                    )
                }
            )
        }

        if (!result.isValid) {
            PulleyErrorBanner(result.errorMessage ?: "Geçersiz parametre girişi.")
        } else {
            PulleyWarningBanner(result.warnings)
            val resultItems = buildList {
                add("İdeal Çıkış Devri (n2,ideal)" to "${fmt(result.idealOutputRpm, 2)} d/dk")
                if (result.slipPercent > 0.0) {
                    add("Kayma Kaynaklı Devir Farkı (Δn)" to "-${fmt(result.slipRpmDifference, 2)} d/dk (%${fmt(result.slipPercent, 2)})")
                }
                add("Aktarım Oranı (i = D2/D1)" to fmt(result.transmissionRatio, 4))
                add("Sürücü Çevre Hızı (v1)" to "${fmt(result.driverSpeedMps, 2)} m/s (${fmt(PulleyBeltUnitConverter.mpsToFpm(result.driverSpeedMps), 0)} ft/dk)")
                add("Sürülen Çevre Hızı (v2)" to "${fmt(result.drivenSpeedMps, 2)} m/s")
            }

            val speedCalc = CalculationEntity(
                title = "Kasnak Devir & Çap (${d1Str}/${d2Str} mm)",
                category = "Kasnak & Kayış",
                inputSummary = "D1=${d1Str} mm, D2=${d2Str} mm, n1=${n1Str} d/dk, Kayma=%${fmt(result.slipPercent, 2)}",
                resultSummary = "n2=${fmt(result.actualOutputRpm, 1)} d/dk, i=${fmt(result.transmissionRatio, 3)}, v=${fmt(result.driverSpeedMps, 2)} m/s",
                formulaUsed = result.formulas.joinToString("\n"),
                calculationSteps = result.steps.joinToString("\n")
            )

            ResultCard(
                title = "Devir ve Çap Analizi Sonucu",
                primaryResultValue = "${fmt(result.actualOutputRpm, 1)} d/dk",
                primaryResultLabel = if (result.slipPercent > 0.0) "Gerçek Çıkış Devri (Kaymalı)" else "Çıkış Devri (n2)",
                items = resultItems,
                formulaSteps = (result.formulas + "" + result.steps).joinToString("\n"),
                isSaved = isSaved,
                favoriteCategory = "Kasnak & Kayış",
                favoriteCalculation = speedCalc,
                onGeneratePdf = {
                    PdfReportGenerator.generateAndShareReport(
                        context = context,
                        calculationTitle = "Kasnak Devir ve Çap Hesabı",
                        category = "Kasnak & Kayış",
                        inputs = listOf(
                            "D1" to "${d1Str} mm",
                            "D2" to "${d2Str} mm",
                            "n1" to "${n1Str} d/dk",
                            "Kayma" to "%${fmt(result.slipPercent, 2)}"
                        ),
                        formulas = result.formulas,
                        steps = result.steps,
                        results = resultItems + ("Çıkış Devri n2" to "${fmt(result.actualOutputRpm, 2)} d/dk"),
                        technicalNotes = "Temel kinematik oran n1×D1 = n2×D2 esas alınmıştır."
                    )
                },
                onSaveToHistory = {
                    onSaveHistory(
                        speedCalc.title,
                        speedCalc.inputSummary,
                        speedCalc.resultSummary,
                        speedCalc.formulaUsed,
                        speedCalc.calculationSteps
                    )
                    isSaved = true
                }
            )
        }
    }
}

// =========================================================================
// TAB 2: KAYIŞ UZUNLUĞU HESABI (AÇIK & ÇAPRAZ KAYIŞ)
// =========================================================================
@Composable
fun PulleyBeltLengthTab(
    d1Str: String,
    d2Str: String,
    cStr: String,
    onCStrChange: (String) -> Unit,
    layout: BeltDriveLayout,
    onLayoutChange: (BeltDriveLayout) -> Unit,
    selectedProfile: BeltProfileSpec,
    onProfileChange: (BeltProfileSpec) -> Unit,
    onSaveHistory: (title: String, inputs: String, results: String, formula: String, steps: String) -> Unit
) {
    val context = LocalContext.current
    var isSaved by remember { mutableStateOf(false) }

    val d1 = d1Str.toDoubleOrNull()
    val d2 = d2Str.toDoubleOrNull()
    val cMm = cStr.toDoubleOrNull()

    val result = remember(d1, d2, cMm, layout, selectedProfile) {
        PulleyBeltCalculator.calculateBeltLength(
            largeDiameterMm = if (d1 != null && d2 != null) max(d1, d2) else d2,
            smallDiameterMm = if (d1 != null && d2 != null) min(d1, d2) else d1,
            centerDistanceMm = cMm,
            layout = layout,
            profile = selectedProfile
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PulleySectionCard(
            title = "2. Kayış Uzunluğu ve Standart Katalog Seçimi",
            subtitle = "Açık kayış: L = 2C + π(D+d)/2 + (D-d)²/(4C) • Çapraz kayış: L = 2C·cosα + (D+d)(π+2α)/2"
        ) {
            val layoutModes = BeltDriveLayout.values()
            ResponsiveTwoColumnPair(
                first = { mod ->
                    val mode = layoutModes[0]
                    FilterChip(
                        selected = layout == mode,
                        onClick = { onLayoutChange(mode); isSaved = false },
                        label = { Text(mode.label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanDashboardAccentPrimary.copy(alpha = 0.22f),
                            selectedLabelColor = KaplanDashboardAccentPrimary,
                            containerColor = KaplanDashboardCard,
                            labelColor = KaplanDashboardSubtitle
                        ),
                        modifier = mod.defaultMinSize(minHeight = 48.dp)
                    )
                },
                second = { mod ->
                    val mode = layoutModes[1]
                    FilterChip(
                        selected = layout == mode,
                        onClick = { onLayoutChange(mode); isSaved = false },
                        label = { Text(mode.label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanDashboardAccentPrimary.copy(alpha = 0.22f),
                            selectedLabelColor = KaplanDashboardAccentPrimary,
                            containerColor = KaplanDashboardCard,
                            labelColor = KaplanDashboardSubtitle
                        ),
                        modifier = mod.defaultMinSize(minHeight = 48.dp)
                    )
                }
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Aktif Çaplar: Büyük D = ${d1?.let { d2?.let { b -> fmt(max(it, b), 1) } } ?: "-"} mm • Küçük d = ${d1?.let { d2?.let { b -> fmt(min(it, b), 1) } } ?: "-"} mm (Tab 1'den senkron)",
                color = KaplanDashboardAccentPrimary,
                fontSize = 11.5.sp
            )

            KaplanNumberField(
                value = cStr,
                onValueChange = { onCStrChange(it); isSaved = false },
                label = "Mil Merkezleri Arası Mesafe (C)",
                unitSuffix = "mm",
                testTag = "pulley_input_center_distance"
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text("Standart Uzunluk İçin Kayış Profili:", color = KaplanDashboardSubtitle, fontSize = 11.5.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(BeltCatalogData.profiles) { prof ->
                    FilterChip(
                        selected = selectedProfile.code == prof.code,
                        onClick = { onProfileChange(prof); isSaved = false },
                        label = { Text(prof.code, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanDashboardAccentSecondary.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White,
                            containerColor = KaplanDashboardCard,
                            labelColor = KaplanDashboardSubtitle
                        )
                    )
                }
            }
        }

        if (!result.isValid) {
            PulleyErrorBanner(result.errorMessage ?: "Geçersiz uzunluk parametreleri.")
        } else {
            PulleyWarningBanner(result.warnings)
            val stdStr = result.standardCommercialLengthMm?.let { "$it mm" } ?: "Katalogda yok"
            val adjCStr = result.adjustedCenterDistanceMm?.let {
                val delta = result.centerDistanceDeltaMm ?: 0.0
                "${fmt(it, 2)} mm (${if (delta >= 0) "+" else ""}${fmt(delta, 2)} mm)"
            } ?: "-"

            val items = listOf(
                "Tam Geometrik Uzunluk" to "${fmt(result.exactGeometricLengthMm, 2)} mm",
                "Yaklaşık Formül Uzunluğu" to "${fmt(result.approxLengthMm, 2)} mm",
                "Standart Ticari Uzunluk (${result.selectedProfileCode})" to stdStr,
                "Önerilen Alt / Üst Standart" to "${result.nearestSmallerStandardMm ?: "-"} mm / ${result.nearestLargerStandardMm ?: "-"} mm",
                "Güncellenmiş Merkez Mesafesi (C_yeni)" to adjCStr,
                "Küçük Kasnak Sarma Açısı (θ1)" to "${fmt(result.smallPulleyWrapAngleDeg, 1)}°",
                "Katalog Kaynağı" to result.catalogReference
            )

            val lengthCalc = CalculationEntity(
                title = "Kayış Uzunluğu (${result.selectedProfileCode} ${result.layout.label})",
                category = "Kasnak & Kayış",
                inputSummary = "D=${fmt(result.largeDiameterMm, 1)}, d=${fmt(result.smallDiameterMm, 1)}, C=${fmt(result.centerDistanceMm, 1)} mm",
                resultSummary = "L_teorik=${fmt(result.exactGeometricLengthMm, 1)} mm, L_std=$stdStr, C_yeni=$adjCStr",
                formulaUsed = result.formulas.joinToString("\n"),
                calculationSteps = result.steps.joinToString("\n")
            )

            ResultCard(
                title = "${result.layout.label} Uzunluk Sonucu",
                primaryResultValue = stdStr,
                primaryResultLabel = "Önerilen Ticari Standart Kayış Uzunluğu",
                items = items,
                formulaSteps = (result.formulas + "" + result.steps).joinToString("\n"),
                isSaved = isSaved,
                favoriteCategory = "Kasnak & Kayış",
                favoriteCalculation = lengthCalc,
                onGeneratePdf = {
                    PdfReportGenerator.generateAndShareReport(
                        context = context,
                        calculationTitle = "Kayış Uzunluğu ve Merkez Mesafesi",
                        category = "Kasnak & Kayış",
                        inputs = listOf(
                            "Düzen" to result.layout.label,
                            "D / d" to "${fmt(result.largeDiameterMm, 1)} / ${fmt(result.smallDiameterMm, 1)} mm",
                            "Merkez C" to "${fmt(result.centerDistanceMm, 1)} mm",
                            "Profil" to result.selectedProfileCode
                        ),
                        formulas = result.formulas,
                        steps = result.steps,
                        results = items,
                        technicalNotes = result.catalogReference
                    )
                },
                onSaveToHistory = {
                    onSaveHistory(
                        lengthCalc.title,
                        lengthCalc.inputSummary,
                        lengthCalc.resultSummary,
                        lengthCalc.formulaUsed,
                        lengthCalc.calculationSteps
                    )
                    isSaved = true
                }
            )
        }
    }
}

// =========================================================================
// TAB 3: GÜÇ VE TORK HESABI
// =========================================================================
@Composable
fun PulleyPowerTorqueTab(
    powerKwStr: String,
    onPowerChange: (String) -> Unit,
    n1Str: String,
    n2Double: Double,
    dutyHours: DailyDutyHours,
    onDutyHoursChange: (DailyDutyHours) -> Unit,
    shockLevel: LoadShockLevel,
    onShockChange: (LoadShockLevel) -> Unit,
    manualKaStr: String,
    onManualKaChange: (String) -> Unit,
    efficiencyPercentStr: String,
    onEfficiencyChange: (String) -> Unit,
    onSaveHistory: (title: String, inputs: String, results: String, formula: String, steps: String) -> Unit
) {
    val context = LocalContext.current
    var isSaved by remember { mutableStateOf(false) }

    val result = remember(powerKwStr, n1Str, n2Double, manualKaStr, efficiencyPercentStr) {
        PulleyBeltCalculator.calculatePowerAndTorque(
            motorPowerKw = powerKwStr.toDoubleOrNull(),
            inputRpm = n1Str.toDoubleOrNull(),
            outputRpm = n2Double,
            serviceFactorKa = manualKaStr.toDoubleOrNull(),
            efficiency = (efficiencyPercentStr.toDoubleOrNull() ?: 95.0) / 100.0
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PulleySectionCard(
            title = "3. Güç, Tork, Servis Faktörü ve Verim",
            subtitle = "Bağıntı: T = 9550 × P / n  •  Servis faktörü K_A ve verim η ayrı hesaplanır"
        ) {
            KaplanNumberField(
                value = powerKwStr,
                onValueChange = { onPowerChange(it); isSaved = false },
                label = "Motor Gücü (P)",
                unitSuffix = "kW",
                testTag = "pulley_input_power_kw",
                helperText = powerKwStr.toDoubleOrNull()?.let {
                    "≈ ${fmt(PulleyBeltUnitConverter.kwToMetricHp(it), 2)} PS (Metrik HP) • ${fmt(PulleyBeltUnitConverter.kwToMechanicalHp(it), 2)} hp"
                }
            )

            ResponsiveTwoColumnPair(
                first = { mod ->
                    KaplanNumberField(
                        value = manualKaStr,
                        onValueChange = { onManualKaChange(it); isSaved = false },
                        label = "Servis Faktörü (K_A)",
                        unitSuffix = "×",
                        testTag = "pulley_input_ka",
                        modifier = mod
                    )
                },
                second = { mod ->
                    KaplanNumberField(
                        value = efficiencyPercentStr,
                        onValueChange = { onEfficiencyChange(it); isSaved = false },
                        label = "Tahmini Verim (η)",
                        unitSuffix = "%",
                        testTag = "pulley_input_efficiency",
                        modifier = mod
                    )
                }
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text("Çalışma Süresine Göre Otomatik K_A Önerisi:", color = KaplanDashboardSubtitle, fontSize = 11.5.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(DailyDutyHours.values().toList()) { h ->
                    FilterChip(
                        selected = dutyHours == h,
                        onClick = {
                            onDutyHoursChange(h)
                            onManualKaChange(String.format(Locale.US, "%.2f", BeltCatalogData.getServiceFactor(h, shockLevel)))
                            isSaved = false
                        },
                        label = { Text(h.label, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanDashboardAccentPrimary.copy(alpha = 0.22f),
                            selectedLabelColor = KaplanDashboardAccentPrimary,
                            containerColor = KaplanDashboardCard,
                            labelColor = KaplanDashboardSubtitle
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(LoadShockLevel.values().toList()) { s ->
                    FilterChip(
                        selected = shockLevel == s,
                        onClick = {
                            onShockChange(s)
                            onManualKaChange(String.format(Locale.US, "%.2f", BeltCatalogData.getServiceFactor(dutyHours, s)))
                            isSaved = false
                        },
                        label = { Text(s.label, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanDashboardAccentSecondary.copy(alpha = 0.25f),
                            selectedLabelColor = Color.White,
                            containerColor = KaplanDashboardCard,
                            labelColor = KaplanDashboardSubtitle
                        )
                    )
                }
            }
        }

        if (!result.isValid) {
            PulleyErrorBanner(result.errorMessage ?: "Geçersiz güç/tork girişi.")
        } else {
            val items = listOf(
                "Giriş Torku (T1)" to "${fmt(result.inputTorqueNm, 2)} Nm (${fmt(PulleyBeltUnitConverter.nmToLbFt(result.inputTorqueNm), 1)} lb·ft)",
                "Çıkış Torku (T2 - Verimli)" to "${fmt(result.outputTorqueNm, 2)} Nm (Kayıpsız: ${fmt(result.idealOutputTorqueNm, 2)} Nm)",
                "Tasarım Gücü (Pd = P × K_A)" to "${fmt(result.designPowerKw, 2)} kW",
                "Servis Faktörü (K_A)" to fmt(result.serviceFactorKa, 2),
                "Tahmini Aktarım Verimi (η)" to "%${fmt(result.estimatedEfficiency * 100.0, 1)}",
                "Aktarım Oranı (i = n1/n2)" to fmt(result.transmissionRatio, 3)
            )
            val powerCalc = CalculationEntity(
                title = "Güç & Tork (${fmt(result.motorPowerKw, 1)} kW)",
                category = "Kasnak & Kayış",
                inputSummary = "P=${fmt(result.motorPowerKw, 2)} kW, n1=${fmt(result.inputRpm, 0)}, n2=${fmt(result.outputRpm, 1)}, KA=${fmt(result.serviceFactorKa, 2)}, η=%${fmt(result.estimatedEfficiency * 100, 1)}",
                resultSummary = "T1=${fmt(result.inputTorqueNm, 1)} Nm, T2=${fmt(result.outputTorqueNm, 1)} Nm, Pd=${fmt(result.designPowerKw, 2)} kW",
                formulaUsed = result.formulas.joinToString("\n"),
                calculationSteps = result.steps.joinToString("\n")
            )
            ResultCard(
                title = "Güç ve Tork Sonuçları",
                primaryResultValue = "${fmt(result.outputTorqueNm, 1)} Nm",
                primaryResultLabel = "Net Çıkış Torku (T2) • Giriş T1 = ${fmt(result.inputTorqueNm, 1)} Nm",
                items = items,
                formulaSteps = (result.formulas + "" + result.steps).joinToString("\n"),
                isSaved = isSaved,
                favoriteCategory = "Kasnak & Kayış",
                favoriteCalculation = powerCalc,
                onGeneratePdf = {
                    PdfReportGenerator.generateAndShareReport(
                        context = context,
                        calculationTitle = "Kasnak Güç ve Tork Analizi",
                        category = "Kasnak & Kayış",
                        inputs = listOf(
                            "Motor Gücü" to "${fmt(result.motorPowerKw, 2)} kW",
                            "n1 / n2" to "${fmt(result.inputRpm, 0)} / ${fmt(result.outputRpm, 1)} d/dk",
                            "Servis Faktörü K_A" to fmt(result.serviceFactorKa, 2),
                            "Verim η" to "%${fmt(result.estimatedEfficiency * 100.0, 1)}"
                        ),
                        formulas = result.formulas,
                        steps = result.steps,
                        results = items,
                        technicalNotes = "T = 9550 × P / n bağıntısı; kayış seçiminde Pd = P × K_A, mil torkunda verim η esas alınmıştır."
                    )
                },
                onSaveToHistory = {
                    onSaveHistory(
                        powerCalc.title,
                        powerCalc.inputSummary,
                        powerCalc.resultSummary,
                        powerCalc.formulaUsed,
                        powerCalc.calculationSteps
                    )
                    isSaved = true
                }
            )
        }
    }
}

// =========================================================================
// TAB 4: KAYIŞ SEÇİM ASİSTANI (DOĞRULANMIŞ KATALOG TABLOLARI)
// =========================================================================
@Composable
fun PulleyBeltSelectionTab(
    powerKwStr: String,
    onPowerChange: (String) -> Unit,
    n1Str: String,
    onN1Change: (String) -> Unit,
    targetN2Str: String,
    onTargetN2Change: (String) -> Unit,
    d1Str: String,
    onD1Change: (String) -> Unit,
    cStr: String,
    onCStrChange: (String) -> Unit,
    dutyHours: DailyDutyHours,
    loadShock: LoadShockLevel,
    onApplySelectedCandidate: (BeltSelectionCandidate, Double) -> Unit,
    onSaveHistory: (title: String, inputs: String, results: String, formula: String, steps: String) -> Unit
) {
    val context = LocalContext.current
    var preferredCategory by remember { mutableStateOf<BeltCategory?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    val selectionResult = remember(
        powerKwStr, n1Str, targetN2Str, d1Str, cStr, dutyHours, loadShock, preferredCategory
    ) {
        PulleyBeltCalculator.selectBeltAndCount(
            motorPowerKw = powerKwStr.toDoubleOrNull(),
            inputRpm = n1Str.toDoubleOrNull(),
            outputRpm = targetN2Str.toDoubleOrNull(),
            smallPulleyDiaMm = d1Str.toDoubleOrNull(),
            centerDistanceMm = cStr.toDoubleOrNull(),
            dailyHours = dutyHours,
            loadShock = loadShock,
            preferredCategory = preferredCategory
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PulleySectionCard(
            title = "4. Akıllı Kayış Seçim Asistanı",
            subtitle = "Doğrulanmış Optibelt, Gates, Continental, SKF, Megadyne güç tabloları"
        ) {
            ResponsiveTwoColumnPair(
                first = { mod ->
                    KaplanNumberField(
                        value = powerKwStr,
                        onValueChange = { onPowerChange(it); isSaved = false },
                        label = "Motor Gücü",
                        unitSuffix = "kW",
                        testTag = "sel_input_power",
                        modifier = mod
                    )
                },
                second = { mod ->
                    KaplanNumberField(
                        value = d1Str,
                        onValueChange = { onD1Change(it); isSaved = false },
                        label = "Küçük Çap (d1)",
                        unitSuffix = "mm",
                        testTag = "sel_input_d1",
                        modifier = mod
                    )
                }
            )
            ResponsiveTwoColumnPair(
                first = { mod ->
                    KaplanNumberField(
                        value = n1Str,
                        onValueChange = { onN1Change(it); isSaved = false },
                        label = "Motor Devri",
                        unitSuffix = "d/dk",
                        testTag = "sel_input_n1",
                        modifier = mod
                    )
                },
                second = { mod ->
                    KaplanNumberField(
                        value = targetN2Str,
                        onValueChange = { onTargetN2Change(it); isSaved = false },
                        label = "Çıkış Devri",
                        unitSuffix = "d/dk",
                        testTag = "sel_input_n2",
                        modifier = mod
                    )
                }
            )
            KaplanNumberField(
                value = cStr,
                onValueChange = { onCStrChange(it); isSaved = false },
                label = "Mil Merkez Mesafesi (C)",
                unitSuffix = "mm",
                testTag = "sel_input_c"
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text("Kategori Filtresi:", color = KaplanDashboardSubtitle, fontSize = 11.5.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = preferredCategory == null,
                        onClick = { preferredCategory = null },
                        label = { Text("Tümü (Otomatik)", fontSize = 11.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanDashboardAccentPrimary.copy(alpha = 0.22f),
                            selectedLabelColor = KaplanDashboardAccentPrimary,
                            containerColor = KaplanDashboardCard,
                            labelColor = KaplanDashboardSubtitle
                        )
                    )
                }
                items(BeltCategory.values().toList()) { cat ->
                    FilterChip(
                        selected = preferredCategory == cat,
                        onClick = { preferredCategory = cat },
                        label = { Text(cat.shortLabel, fontSize = 11.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanDashboardAccentSecondary.copy(alpha = 0.25f),
                            selectedLabelColor = Color.White,
                            containerColor = KaplanDashboardCard,
                            labelColor = KaplanDashboardSubtitle
                        )
                    )
                }
            }
        }

        // Status / Preliminary Warning Banner
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (selectionResult.isPreliminaryOnly) KaplanWarningAmber.copy(alpha = 0.14f) else KaplanSuccessGreen.copy(alpha = 0.14f)
            ),
            border = BorderStroke(1.dp, if (selectionResult.isPreliminaryOnly) KaplanWarningAmber else KaplanSuccessGreen),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = if (selectionResult.isPreliminaryOnly) Icons.Default.Warning else Icons.Default.Verified,
                    contentDescription = null,
                    tint = if (selectionResult.isPreliminaryOnly) KaplanWarningAmber else KaplanSuccessGreen,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (selectionResult.isPreliminaryOnly) "ÖN HESAPLAMA / EKSİK KATALOG VERİSİ" else "DOĞRULANMIŞ KATALOG ÖNERİSİ",
                        color = if (selectionResult.isPreliminaryOnly) KaplanWarningAmber else KaplanSuccessGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                    Text(selectionResult.statusMessage, color = Color.White, fontSize = 12.sp, lineHeight = 16.sp)
                }
            }
        }

        if (selectionResult.isValidInput) {
            // Candidates list
            selectionResult.candidates.forEach { cand ->
                val borderCol = when {
                    cand == selectionResult.bestCandidate -> KaplanSuccessGreen
                    cand.isCatalogVerified -> KaplanDashboardAccentSecondary.copy(alpha = 0.7f)
                    else -> KaplanDashboardCardBorder
                }
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = KaplanDashboardCard),
                    border = BorderStroke(if (cand == selectionResult.bestCandidate) 1.5.dp else 1.dp, borderCol),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = cand.profile.displayName,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (cand.isRecommended) "ÖNERİLEN" else if (cand.isCatalogVerified) "UYGUN" else "SINIR DIŞI",
                                color = when {
                                    cand == selectionResult.bestCandidate -> KaplanSuccessGreen
                                    cand.isCatalogVerified -> KaplanDashboardAccentPrimary
                                    else -> KaplanWarningAmber
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            )
                        }
                        Text(
                            text = "Çözüm: ${cand.beltCountOrWidthText}  •  Std Uzunluk: ${cand.standardLengthMm?.let { "$it mm" } ?: "-"}",
                            color = KaplanDashboardAccentPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        )
                        if (cand.unitRatedPowerKw != null && cand.effectiveUnitPowerKw != null) {
                            Text(
                                text = "Birim Kapasite: ${fmt(cand.unitRatedPowerKw, 2)} kW → Düzeltilmiş: ${fmt(cand.effectiveUnitPowerKw, 2)} kW (C1=${fmt(cand.wrapFactorC1, 2)}, CL=${fmt(cand.lengthFactorCL, 2)})",
                                color = KaplanDashboardSubtitle,
                                fontSize = 11.sp
                            )
                        }
                        cand.notes.forEach { n ->
                            Text("• $n", color = KaplanDashboardSubtitle, fontSize = 11.sp)
                        }
                        Text(
                            text = "Kaynak: ${cand.profile.manufacturer} • ${cand.profile.catalogDocument} (${cand.profile.updateDate})",
                            color = Color(0xFF9CA3AF),
                            fontSize = 10.5.sp
                        )

                        if (cand.isCatalogVerified) {
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = {
                                    onApplySelectedCandidate(cand, selectionResult.drivenDiameterMm)
                                    Toast.makeText(context, "${cand.profile.code} tüm sekmelere aktarıldı", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.dp, KaplanDashboardAccentPrimary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp)
                            ) {
                                Text("Bu Kayışı Çizime ve Hesaba Aktar", color = KaplanDashboardAccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (selectionResult.bestCandidate != null) {
                val best = selectionResult.bestCandidate
                val selCalc = CalculationEntity(
                    title = "Kayış Seçimi (${best.profile.code} • ${best.beltCountOrWidthText})",
                    category = "Kasnak & Kayış",
                    inputSummary = "P=${powerKwStr} kW, d1=${d1Str} mm, n1=${n1Str}, n2=${targetN2Str}, C=${cStr} mm, KA=${fmt(selectionResult.serviceFactorKa, 2)}",
                    resultSummary = "${best.profile.code}: ${best.beltCountOrWidthText}, L_std=${best.standardLengthMm ?: "-"} mm, D2=${fmt(selectionResult.drivenDiameterMm, 1)} mm",
                    formulaUsed = selectionResult.formulas.joinToString("\n"),
                    calculationSteps = selectionResult.steps.joinToString("\n")
                )
                val favRepo = LocalFavoriteRepository.current
                val scope = rememberCoroutineScope()
                val favKeys by remember(favRepo) {
                    favRepo?.favoriteUniqueKeys ?: flowOf(emptySet())
                }.collectAsState(initial = emptySet())
                val isSelectionFav = FavoriteKeyBuilder.forCalculation(
                    moduleKey = "pulley_belt",
                    title = selCalc.title,
                    inputSummary = selCalc.inputSummary
                ) in favKeys

                if (favRepo != null) {
                    ResponsiveTwoColumnPair(
                        leftWeight = 1.2f,
                        rightWeight = 1f,
                        first = { mod ->
                            Button(
                                onClick = {
                                    onSaveHistory(
                                        selCalc.title,
                                        selCalc.inputSummary,
                                        selCalc.resultSummary,
                                        selCalc.formulaUsed,
                                        selCalc.calculationSteps
                                    )
                                    isSaved = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF23262E)),
                                border = BorderStroke(1.dp, KaplanDashboardAccentSecondary.copy(alpha = 0.78f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = mod.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(if (isSaved) Icons.Default.CheckCircle else Icons.Default.Bookmark, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isSaved) "Geçmişe Kaydedildi" else "Geçmişe Kaydet", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        },
                        second = { mod ->
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        favRepo.toggleCalculationFavorite(
                                            calculation = selCalc,
                                            explicitModuleKey = "pulley_belt",
                                            explicitItemType = "Kasnak ve Kayış Hesaplama"
                                        ).onSuccess { nowFav ->
                                            Toast.makeText(
                                                context,
                                                if (nowFav) "Kayış seçimi favorilere eklendi" else "Favorilerden çıkarıldı",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }.onFailure { err ->
                                            Toast.makeText(context, "Favori hatası: ${err.localizedMessage}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                border = BorderStroke(1.dp, if (isSelectionFav) KaplanWarningAmber else Color(0xFF525866)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = mod.defaultMinSize(minHeight = 48.dp).testTag("btn_pulley_selection_favorite")
                            ) {
                                Icon(
                                    imageVector = if (isSelectionFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = if (isSelectionFav) "Favorilerden Çıkar" else "Favoriye Ekle",
                                    tint = if (isSelectionFav) KaplanWarningAmber else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isSelectionFav) "Favoride" else "Favori", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    )
                } else {
                    Button(
                        onClick = {
                            onSaveHistory(
                                selCalc.title,
                                selCalc.inputSummary,
                                selCalc.resultSummary,
                                selCalc.formulaUsed,
                                selCalc.calculationSteps
                            )
                            isSaved = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF23262E)),
                        border = BorderStroke(1.dp, KaplanDashboardAccentSecondary.copy(alpha = 0.78f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(if (isSaved) Icons.Default.CheckCircle else Icons.Default.Bookmark, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSaved) "Geçmişe Kaydedildi" else "Geçmişe Kaydet", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        // Verified Manufacturer Catalog Sources Card
        PulleySectionCard(
            title = "Doğrulanmış Üretici Katalog Kaynakları",
            subtitle = "Tüm tablolar ve standart uzunluklar aşağıdaki teknik dokümanlara dayanır"
        ) {
            BeltCatalogData.manufacturers.forEach { m ->
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text("${m.name} — ${m.standardReference}", color = KaplanDashboardAccentPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("${m.catalogTitle} • Güncelleme: ${m.updateDate}", color = KaplanDashboardSubtitle, fontSize = 11.sp)
                }
            }
        }
    }
}

// =========================================================================
// TAB 5: GERGİNLİK VE KUVVET HESABI
// =========================================================================
@Composable
fun PulleyTensionForceTab(
    powerKwStr: String,
    calculatedBeltSpeedMps: Double,
    wrapAngleDeg: Double,
    selectedProfile: BeltProfileSpec,
    beltCountOrRibs: Int,
    onBeltCountChange: (Int) -> Unit,
    onSaveHistory: (title: String, inputs: String, results: String, formula: String, steps: String) -> Unit
) {
    val context = LocalContext.current
    var countText by remember(beltCountOrRibs) { mutableStateOf(beltCountOrRibs.toString()) }
    var customSpeedText by remember(calculatedBeltSpeedMps) { mutableStateOf(String.format(Locale.US, "%.2f", calculatedBeltSpeedMps)) }
    var isSaved by remember { mutableStateOf(false) }

    val speedVal = customSpeedText.toDoubleOrNull()
    val countVal = countText.toIntOrNull()?.coerceAtLeast(1) ?: 1

    val result = remember(powerKwStr, speedVal, wrapAngleDeg, countVal, selectedProfile) {
        PulleyBeltCalculator.calculateTensionsAndForces(
            transmittedPowerKw = powerKwStr.toDoubleOrNull(),
            beltSpeedMps = speedVal,
            wrapAngleDeg = wrapAngleDeg,
            beltCountOrRibs = countVal,
            profile = selectedProfile
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PulleySectionCard(
            title = "5. Kayış Gerginliği ve Mil Kuvvetleri",
            subtitle = "Aktif Profil: ${selectedProfile.displayName} (μ=${selectedProfile.frictionCoeffMu}, β=${selectedProfile.grooveAngleDeg.toInt()}°)"
        ) {
            ResponsiveTwoColumnPair(
                first = { mod ->
                    KaplanNumberField(
                        value = customSpeedText,
                        onValueChange = { customSpeedText = it; isSaved = false },
                        label = "Kayış Hızı (v)",
                        unitSuffix = "m/s",
                        testTag = "tension_input_speed",
                        modifier = mod
                    )
                },
                second = { mod ->
                    KaplanNumberField(
                        value = countText,
                        onValueChange = {
                            countText = it
                            it.toIntOrNull()?.takeIf { n -> n > 0 }?.let(onBeltCountChange)
                            isSaved = false
                        },
                        label = when (selectedProfile.category) {
                            BeltCategory.POLY_V -> "Yiv Sayısı"
                            BeltCategory.FLAT -> "Birim Genişlik (×10mm)"
                            else -> "Kayış Adedi"
                        },
                        unitSuffix = "ad",
                        testTag = "tension_input_count",
                        modifier = mod
                    )
                }
            )
            Text(
                text = "Sarma Açısı θ1 = ${fmt(wrapAngleDeg, 1)}° • Aktarılan Güç P = ${powerKwStr} kW",
                color = KaplanDashboardAccentPrimary,
                fontSize = 11.5.sp
            )
        }

        if (!result.isValid) {
            PulleyErrorBanner(result.errorMessage ?: "Geçersiz kuvvet girişleri.")
        } else {
            PulleyWarningBanner(result.notes)
            val items = listOf(
                "Sıkı Taraf Kuvveti (F1)" to "${fmt(result.tightSideForceF1N, 1)} N (${fmt(PulleyBeltUnitConverter.newtonToLbf(result.tightSideForceF1N), 1)} lbf)",
                "Gevşek Taraf Kuvveti (F2)" to "${fmt(result.slackSideForceF2N, 1)} N",
                "Çevresel Kuvvet (Fu = F1 - F2)" to "${fmt(result.peripheralForceN, 1)} N",
                "Santrifüj Kuvveti (Fc)" to "${fmt(result.centrifugalForceN, 1)} N",
                "Statik Ön Gerilme (Fv / kol)" to "${fmt(result.staticPretensionFvN, 1)} N (Toplam aks: ${fmt(result.staticPretensionFvN * 2.0, 1)} N)",
                "Kasnak Miline Gelen Radyal Yük (Fr)" to "${fmt(result.shaftRadialLoadFrN, 1)} N (${fmt(result.shaftRadialLoadFrN / 1000.0, 2)} kN)"
            )

            val tensionCalc = CalculationEntity(
                title = "Kayış Gerginlik & Mil Yükü (${result.profileCode})",
                category = "Kasnak & Kayış",
                inputSummary = "P=${powerKwStr} kW, v=${fmt(result.beltSpeedMps, 2)} m/s, θ1=${fmt(result.wrapAngleDeg, 1)}°, z=$countVal",
                resultSummary = "F1=${fmt(result.tightSideForceF1N, 1)} N, F2=${fmt(result.slackSideForceF2N, 1)} N, Fu=${fmt(result.peripheralForceN, 1)} N, Fr=${fmt(result.shaftRadialLoadFrN, 1)} N",
                formulaUsed = result.formulas.joinToString("\n"),
                calculationSteps = result.steps.joinToString("\n")
            )

            ResultCard(
                title = "Gerginlik ve Radyal Mil Yükü (${result.profileCode})",
                primaryResultValue = "${fmt(result.shaftRadialLoadFrN, 0)} N",
                primaryResultLabel = "Kasnak Mili Radyal Yükü (Fr) • F1 = ${fmt(result.tightSideForceF1N, 0)} N",
                items = items,
                formulaSteps = (result.formulas + "" + result.steps).joinToString("\n"),
                isSaved = isSaved,
                favoriteCategory = "Kasnak & Kayış",
                favoriteCalculation = tensionCalc,
                onGeneratePdf = {
                    PdfReportGenerator.generateAndShareReport(
                        context = context,
                        calculationTitle = "Kayış Gerginlik ve Kuvvet Analizi (${result.profileCode})",
                        category = "Kasnak & Kayış",
                        inputs = listOf(
                            "Profil" to result.profileCode,
                            "Güç P" to "${powerKwStr} kW",
                            "Hız v" to "${fmt(result.beltSpeedMps, 2)} m/s",
                            "Sarma Açısı θ1" to "${fmt(result.wrapAngleDeg, 1)}°"
                        ),
                        formulas = result.formulas,
                        steps = result.steps,
                        results = items,
                        technicalNotes = result.notes.joinToString(" ")
                    )
                },
                onSaveToHistory = {
                    onSaveHistory(
                        tensionCalc.title,
                        tensionCalc.inputSummary,
                        tensionCalc.resultSummary,
                        tensionCalc.formulaUsed,
                        tensionCalc.calculationSteps
                    )
                    isSaved = true
                }
            )
        }
    }
}

// =========================================================================
// TAB 7: GEÇMİŞ HESAPLAMALAR
// =========================================================================
@Composable
fun PulleyBeltHistoryTab(
    historyList: List<CalculationEntity>,
    onToggleFavorite: (Long, Boolean) -> Unit,
    onDelete: (Long) -> Unit
) {
    val context = LocalContext.current
    val sdf = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PulleySectionCard(
            title = "7. Kasnak ve Kayış Hesaplama Geçmişi",
            subtitle = "Kaydedilen tüm devir, uzunluk, güç ve gerginlik analizleri"
        ) {
            if (historyList.isEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.History, contentDescription = null, tint = KaplanDashboardSubtitle)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Henüz kaydedilmiş kasnak & kayış hesabı yok.", color = KaplanDashboardSubtitle, fontSize = 12.5.sp)
                }
            } else {
                Text("${historyList.size} kayıtlı hesaplama", color = KaplanDashboardAccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        historyList.forEach { calc ->
            KaplanMetallicCard(
                cornerRadius = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(calc.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text(sdf.format(Date(calc.timestamp)), color = KaplanDashboardSubtitle, fontSize = 11.sp)
                        }
                        Row {
                            IconButton(
                                onClick = { onToggleFavorite(calc.id, !calc.isFavorite) },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = if (calc.isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "Favori",
                                    tint = if (calc.isFavorite) KaplanDashboardAccentPrimary else KaplanDashboardSubtitle
                                )
                            }
                            IconButton(
                                onClick = { onDelete(calc.id) },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Sil", tint = KaplanErrorRed)
                            }
                        }
                    }

                    Text("Giriş: ${calc.inputSummary}", color = KaplanDashboardSubtitle, fontSize = 11.5.sp)
                    Text("Sonuç: ${calc.resultSummary}", color = KaplanDashboardAccentPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)

                    OutlinedButton(
                        onClick = {
                            PdfReportGenerator.generateAndShareReport(
                                context = context,
                                calculationTitle = calc.title,
                                category = calc.category,
                                inputs = listOf("Özet Girişler" to calc.inputSummary),
                                formulas = calc.formulaUsed.lines().filter { it.isNotBlank() },
                                steps = calc.calculationSteps.lines().filter { it.isNotBlank() },
                                results = listOf("Özet Sonuçlar" to calc.resultSummary),
                                technicalNotes = "Kayıtlı geçmiş raporu dışa aktarımı."
                            )
                        },
                        border = BorderStroke(1.dp, KaplanDashboardAccentSecondary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF Raporu Paylaş", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun fmt(value: Double, decimals: Int): String = String.format("%.${decimals}f", value)
