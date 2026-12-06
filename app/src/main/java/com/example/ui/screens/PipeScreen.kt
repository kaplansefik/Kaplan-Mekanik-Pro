package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculationEntity
import com.example.data.repository.CalculationRepository
import com.example.domain.calculations.PipeFlowCalculator
import com.example.domain.history.HistoryPrefillBus
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.ResultCard
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.launch
import java.util.Locale

private fun parseStrictPipeDouble(raw: String): Double? {
    val normalized = raw.trim().replace(',', '.')
    if (normalized.isEmpty()) return null
    val parsed = normalized.toDoubleOrNull() ?: return null
    return if (parsed.isNaN() || parsed.isInfinite()) null else parsed
}

private fun parseStrictPipeInt(raw: String): Int? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    return trimmed.toIntOrNull()
}

@Composable
fun PipeScreen(
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val historyPrefill = remember { HistoryPrefillBus.consumeForRoute("pipe") }
    val pMap = historyPrefill?.params.orEmpty()

    var diameterMm by remember { mutableStateOf(pMap["d"] ?: "50") }
    var lengthM by remember { mutableStateOf(pMap["l"] ?: "100") }
    var flowM3H by remember { mutableStateOf(pMap["q"] ?: "20") }
    var densityKgM3 by remember { mutableStateOf(pMap["ρ"] ?: pMap["rho"] ?: "1000") }
    var viscosityCSt by remember { mutableStateOf("1.0") }
    var roughnessMm by remember { mutableStateOf("0.045") } // Ticari çelik

    var elbow90 by remember { mutableStateOf("4") }
    var elbow45 by remember { mutableStateOf("2") }
    var ballValve by remember { mutableStateOf("2") }
    var gateValve by remember { mutableStateOf("1") }
    var checkValve by remember { mutableStateOf("1") }
    var filterLossBar by remember { mutableStateOf("0.2") }
    var staticHeadM by remember { mutableStateOf("0") }
    var pumpEfficiencyPct by remember { mutableStateOf("75") }

    var isSaved by remember { mutableStateOf(false) }

    val d = parseStrictPipeDouble(diameterMm)
    val l = parseStrictPipeDouble(lengthM)
    val q = parseStrictPipeDouble(flowM3H)
    val rho = parseStrictPipeDouble(densityKgM3)
    val nu = parseStrictPipeDouble(viscosityCSt)
    val eps = parseStrictPipeDouble(roughnessMm)

    val e90 = parseStrictPipeInt(elbow90)
    val e45 = parseStrictPipeInt(elbow45)
    val bv = parseStrictPipeInt(ballValve)
    val gv = parseStrictPipeInt(gateValve)
    val cv = parseStrictPipeInt(checkValve)
    val fl = parseStrictPipeDouble(filterLossBar)
    val hStatic = parseStrictPipeDouble(staticHeadM)
    val pumpEff = parseStrictPipeDouble(pumpEfficiencyPct)

    val dInvalid = d == null || d <= 0.0
    val lInvalid = l == null || l < 0.0
    val qInvalid = q == null || q <= 0.0
    val rhoInvalid = rho == null || rho <= 0.0
    val nuInvalid = nu == null || nu <= 0.0
    val epsInvalid = eps == null || eps < 0.0
    val e90Invalid = e90 == null || e90 < 0
    val e45Invalid = e45 == null || e45 < 0
    val bvInvalid = bv == null || bv < 0
    val gvInvalid = gv == null || gv < 0
    val cvInvalid = cv == null || cv < 0
    val flInvalid = fl == null || fl < 0.0
    val staticInvalid = hStatic == null || hStatic < 0.0
    val pumpEffInvalid = pumpEff == null || pumpEff <= 0.0 || pumpEff > 100.0

    val uiValidationErrors = buildList {
        if (dInvalid) add("Boru iç çapı (d) sıfırdan büyük geçerli bir sayı olmalıdır.")
        if (lInvalid) add("Boru toplam boyu (L) 0 veya pozitif geçerli bir sayı olmalıdır.")
        if (qInvalid) add("Hacimsel debi (Q) sıfırdan büyük geçerli bir sayı olmalıdır.")
        if (rhoInvalid) add("Akışkan yoğunluğu (ρ) sıfırdan büyük geçerli bir sayı olmalıdır.")
        if (nuInvalid) add("Kinematik viskozite (ν) sıfırdan büyük geçerli bir sayı olmalıdır.")
        if (epsInvalid) add("Yüzey pürüzlülüğü (ε) 0 veya pozitif geçerli bir sayı olmalıdır.")
        if (e90Invalid) add("90° dirsek adedi 0 veya pozitif tam sayı olmalıdır.")
        if (e45Invalid) add("45° dirsek adedi 0 veya pozitif tam sayı olmalıdır.")
        if (bvInvalid) add("Küresel vana adedi 0 veya pozitif tam sayı olmalıdır.")
        if (gvInvalid) add("Sürgülü vana adedi 0 veya pozitif tam sayı olmalıdır.")
        if (cvInvalid) add("Çekvalf adedi 0 veya pozitif tam sayı olmalıdır.")
        if (flInvalid) add("Filtre/cihaz ek direnci 0 veya pozitif geçerli bir sayı olmalıdır.")
        if (staticInvalid) add("Statik kot farkı (H_statik) 0 veya pozitif geçerli bir sayı olmalıdır.")
        if (pumpEffInvalid) add("Pompa verimi (η_pompa) %0'dan büyük ve en fazla %100 olmalıdır.")
    }

    val res = remember(d, l, q, rho, nu, eps, e90, e45, bv, gv, cv, fl, hStatic, pumpEff, uiValidationErrors) {
        if (uiValidationErrors.isNotEmpty() ||
            d == null || l == null || q == null || rho == null || nu == null || eps == null ||
            e90 == null || e45 == null || bv == null || gv == null || cv == null || fl == null ||
            hStatic == null || pumpEff == null
        ) {
            null
        } else {
            PipeFlowCalculator.calculatePipeLoss(
                innerDiameterMm = d,
                lengthMeters = l,
                flowRateM3PerHour = q,
                fluidDensityKgM3 = rho,
                kinematicViscosityCSt = nu,
                roughnessMm = eps,
                elbow90Count = e90,
                elbow45Count = e45,
                ballValveCount = bv,
                gateValveCount = gv,
                checkValveCount = cv,
                filterLossBar = fl,
                pumpEfficiencyPercent = pumpEff,
                staticHeadMeters = hStatic
            )
        }
    }

    val allErrors = if (res != null && !res.isValid) {
        (uiValidationErrors + res.validationErrors).distinct()
    } else {
        uiValidationErrors
    }
    val validRes = res?.takeIf { it.isValid && allErrors.isEmpty() }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            KaplanTopAppBar(
                title = "Boru & Basınç Kaybı",
                subtitle = "DARCY-WEISBACH VE YEREL DİRENÇLER",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )

            ResponsiveCalculatorLayout(
                leftContent = {
                    item {
                        KaplanMetallicCard {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Boru ve Akışkan Özellikleri", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Spacer(modifier = Modifier.height(6.dp))

                                KaplanNumberField(
                                    value = diameterMm,
                                    onValueChange = { diameterMm = it; isSaved = false },
                                    label = "Boru İç Çapı (d)",
                                    unitSuffix = "mm",
                                    isError = dInvalid,
                                    testTag = "input_pipe_d"
                                )
                                KaplanNumberField(
                                    value = lengthM,
                                    onValueChange = { lengthM = it; isSaved = false },
                                    label = "Boru Toplam Boyu (L)",
                                    unitSuffix = "metre",
                                    isError = lInvalid,
                                    testTag = "input_pipe_len"
                                )
                                KaplanNumberField(
                                    value = flowM3H,
                                    onValueChange = { flowM3H = it; isSaved = false },
                                    label = "Debi (Q)",
                                    unitSuffix = "m³/h",
                                    isError = qInvalid,
                                    testTag = "input_pipe_flow"
                                )
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = densityKgM3,
                                            onValueChange = { densityKgM3 = it; isSaved = false },
                                            label = "Yoğunluk (ρ)",
                                            unitSuffix = "kg/m³",
                                            isError = rhoInvalid,
                                            testTag = "input_pipe_density",
                                            helperText = "Su: 1000, Yağ: ~870",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = viscosityCSt,
                                            onValueChange = { viscosityCSt = it; isSaved = false },
                                            label = "Viskozite (ν)",
                                            unitSuffix = "cSt",
                                            isError = nuInvalid,
                                            testTag = "input_pipe_viscosity",
                                            helperText = "Su: 1.0, VG46: ~46",
                                            modifier = mod
                                        )
                                    }
                                )
                                KaplanNumberField(
                                    value = roughnessMm,
                                    onValueChange = { roughnessMm = it; isSaved = false },
                                    label = "Boru Yüzey Pürüzlülüğü (ε)",
                                    unitSuffix = "mm",
                                    isError = epsInvalid,
                                    testTag = "input_pipe_roughness",
                                    helperText = "Ticari Çelik: 0.045 mm, Plastik: 0.007 mm"
                                )
                            }
                        }
                    }

                    // Minor Losses (Elbows & Valves) + Pump sizing parameters
                    item {
                        KaplanMetallicCard {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Yerel Kayıp Elemanları & Pompa Koşulları", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Spacer(modifier = Modifier.height(6.dp))

                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = elbow90,
                                            onValueChange = { elbow90 = it; isSaved = false },
                                            label = "90° Dirsek Adedi",
                                            unitSuffix = "adet",
                                            isError = e90Invalid,
                                            testTag = "input_elbow_90",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = elbow45,
                                            onValueChange = { elbow45 = it; isSaved = false },
                                            label = "45° Dirsek Adedi",
                                            unitSuffix = "adet",
                                            isError = e45Invalid,
                                            testTag = "input_elbow_45",
                                            modifier = mod
                                        )
                                    }
                                )

                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = ballValve,
                                            onValueChange = { ballValve = it; isSaved = false },
                                            label = "Küresel Vana",
                                            unitSuffix = "adet",
                                            isError = bvInvalid,
                                            testTag = "input_ball_valve",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = gateValve,
                                            onValueChange = { gateValve = it; isSaved = false },
                                            label = "Sürgülü Vana",
                                            unitSuffix = "adet",
                                            isError = gvInvalid,
                                            testTag = "input_gate_valve",
                                            modifier = mod
                                        )
                                    }
                                )

                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = checkValve,
                                            onValueChange = { checkValve = it; isSaved = false },
                                            label = "Çekvalf Adedi",
                                            unitSuffix = "adet",
                                            isError = cvInvalid,
                                            testTag = "input_check_valve",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = filterLossBar,
                                            onValueChange = { filterLossBar = it; isSaved = false },
                                            label = "Filtre Ek Direnci",
                                            unitSuffix = "bar",
                                            isError = flInvalid,
                                            testTag = "input_filter_loss",
                                            modifier = mod
                                        )
                                    }
                                )

                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = staticHeadM,
                                            onValueChange = { staticHeadM = it; isSaved = false },
                                            label = "Statik Kot Farkı",
                                            unitSuffix = "m",
                                            isError = staticInvalid,
                                            testTag = "input_pipe_static_head",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = pumpEfficiencyPct,
                                            onValueChange = { pumpEfficiencyPct = it; isSaved = false },
                                            label = "Pompa Verimi (η)",
                                            unitSuffix = "%",
                                            isError = pumpEffInvalid,
                                            testTag = "input_pipe_pump_eff",
                                            modifier = mod
                                        )
                                    }
                                )
                            }
                        }
                    }
                },
                rightContent = {
                    if (allErrors.isNotEmpty() || validRes == null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF261010),
                                border = BorderStroke(1.2.dp, KaplanErrorRed),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .testTag("pipe_validation_error_card")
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
                                            text = "Geçersiz Girdi — Hesaplama Durduruldu",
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
                        if (validRes.warnings.isNotEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF241B0A),
                                    border = BorderStroke(1.dp, KaplanWarningAmber),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                        .testTag("pipe_warning_card")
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
                                        validRes.warnings.forEach { warn ->
                                            Text(
                                                text = "• $warn",
                                                color = Color(0xFFFDE68A),
                                                fontSize = 11.5.sp,
                                                lineHeight = 16.sp,
                                                modifier = Modifier.padding(vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            val items = listOf(
                                Pair("Akış Kesit Alanı (A = πd²/4)", "${String.format(Locale.US, "%.2f", validRes.flowAreaCm2)} cm² (${String.format(Locale.US, "%.0f", validRes.flowAreaMm2)} mm²)"),
                                Pair("Ortalama Akış Hızı (v = Q/A)", "${String.format(Locale.US, "%.3f", validRes.flowVelocityMPerSec)} m/s"),
                                Pair("Dinamik Basınç (p_din = ½ρv²)", "${String.format(Locale.US, "%.3f", validRes.dynamicPressureKpa)} kPa (${String.format(Locale.US, "%.0f", validRes.dynamicPressurePa)} Pa)"),
                                Pair("Reynolds Sayısı & Rejim", "${String.format(Locale.US, "%.0f", validRes.reynoldsNumber)} — ${validRes.flowRegime.titleTr}"),
                                Pair("Darcy Sürtünme Faktörü (f)", "${String.format(Locale.US, "%.4f", validRes.frictionFactor)} (ε/d=${String.format(Locale.US, "%.5f", validRes.relativeRoughness)})"),
                                Pair("Doğrusal Boru Kaybı (hf)", "${String.format(Locale.US, "%.2f", validRes.majorLossMeters)} mSS (${String.format(Locale.US, "%.3f", validRes.majorLossBar)} bar)"),
                                Pair("Yerel Armatür Kaybı (hm)", "${String.format(Locale.US, "%.2f", validRes.minorLossMeters)} mSS (ΣK=${String.format(Locale.US, "%.2f", validRes.totalLocalLossCoeffK)})"),
                                Pair("Ek Filtre Kaybı", "${String.format(Locale.US, "%.2f", validRes.filterLossMeters)} mSS (${String.format(Locale.US, "%.3f", validRes.filterLossMeters * validRes.fluidDensityKgM3 * 9.80665 / 100_000.0)} bar)"),
                                Pair("Toplam Basınç Kaybı (ΔP)", "${String.format(Locale.US, "%.2f", validRes.totalLossMeters)} mSS (${String.format(Locale.US, "%.1f", validRes.totalLossKpa)} kPa)"),
                                Pair("Gerekli Pompa Basıncı", "${String.format(Locale.US, "%.3f", validRes.requiredPumpPressureBar)} bar (${String.format(Locale.US, "%.2f", validRes.requiredPumpHeadMeters)} mSS)"),
                                Pair("Gerekli Pompa Gücü (η=%${String.format(Locale.US, "%.0f", validRes.pumpEfficiencyPercent)})", "${String.format(Locale.US, "%.3f", validRes.requiredPumpPowerKw)} kW (Hid: ${String.format(Locale.US, "%.3f", validRes.requiredHydraulicPowerKw)} kW)")
                            )

                            ResultCard(
                                title = "Boru Hattı Basınç Düşüşü",
                                primaryResultLabel = "Toplam Basınç Kaybı (ΔP)",
                                primaryResultValue = "${String.format(Locale.US, "%.3f", validRes.totalLossBar)} bar",
                                items = items,
                                formulaSteps = validRes.formulaSteps,
                                isSaved = isSaved,
                                onSaveToHistory = {
                                    coroutineScope.launch {
                                        repository.save(
                                            CalculationEntity(
                                                title = "Boru Kaybı: Ø${validRes.innerDiameterMm} mm, ${validRes.lengthMeters} m",
                                                category = "Boru",
                                                inputSummary = "d=${validRes.innerDiameterMm} mm, L=${validRes.lengthMeters} m, Q=${validRes.flowRateM3PerHour} m³/h",
                                                resultSummary = "ΔP = ${String.format(Locale.US, "%.3f", validRes.totalLossBar)} bar, v = ${String.format(Locale.US, "%.2f", validRes.flowVelocityMPerSec)} m/s, P_pompa = ${String.format(Locale.US, "%.2f", validRes.requiredPumpPowerKw)} kW",
                                                formulaUsed = "hf = f·(L/d)·(v²/2g), Re = v·d/ν, P_pompa = ΔP·Q/η",
                                                calculationSteps = validRes.formulaSteps
                                            )
                                        )
                                        isSaved = true
                                        Toast.makeText(context, "Kaydedildi", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onGeneratePdf = {
                                    PdfReportGenerator.generateAndShareReport(
                                        context = context,
                                        calculationTitle = "Boru Hattı ve Hidrolik Direnç Raporu",
                                        category = "Boru Hesaplamaları",
                                        inputs = listOf(
                                            Pair("Boru İç Çapı (d)", "${validRes.innerDiameterMm} mm"),
                                            Pair("Boru Boyu (L)", "${validRes.lengthMeters} m"),
                                            Pair("Debi (Q)", "${validRes.flowRateM3PerHour} m³/h"),
                                            Pair("Yoğunluk (ρ) & Viskozite (ν)", "${validRes.fluidDensityKgM3} kg/m³, ${validRes.kinematicViscosityCSt} cSt"),
                                            Pair("Pürüzlülük (ε)", "${validRes.roughnessMm} mm"),
                                            Pair("Armatür ve Vana", "$e90×90°, $e45×45°, $bv×küresel, $gv×sürgülü, $cv×çekvalf"),
                                            Pair("Statik Kot & Pompa Verimi", "${validRes.staticHeadMeters} m, %${validRes.pumpEfficiencyPercent}")
                                        ),
                                        formulas = listOf(
                                            "A = π·d²/4, v = Q/A, p_din = ½·ρ·v²",
                                            "Re = v × d / ν",
                                            "Darcy-Weisbach: hf = f × (L/d) × (v² / 2g)",
                                            "Yerel Kayıplar: hm = ΣK × (v² / 2g)",
                                            "ΔP_toplam = ρ × g × (hf + hm + h_filtre)",
                                            "P_pompa = (ΔP_pompa × Q) / η_pompa"
                                        ),
                                        steps = validRes.formulaSteps.lines(),
                                        results = items,
                                        technicalNotes = "Ekonomik boru çapı için emiş hatlarında v ≤ 1.5 m/s, basma hatlarında v = 2.0 - 4.0 m/s aralığı önerilir."
                                    )
                                }
                            )
                        }

                        if (validRes.assumptions.isNotEmpty()) {
                            item {
                                KaplanMetallicCard {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Info,
                                                contentDescription = "Hesaplama Varsayımları",
                                                tint = KaplanOrangePrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Hesaplama Kabulleri ve Standartlar",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        validRes.assumptions.forEach { note ->
                                            Text(
                                                text = "• $note",
                                                color = Color(0xFFB0B6C2),
                                                fontSize = 11.5.sp,
                                                lineHeight = 16.sp,
                                                modifier = Modifier.padding(vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
    }
}
