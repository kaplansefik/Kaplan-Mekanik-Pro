package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import com.example.domain.calculations.MotorCalculator
import com.example.domain.history.HistoryPrefillBus
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.ResultCard
import com.example.ui.theme.KaplanOrangePrimary
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MotorScreen(
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val historyPrefill = remember { HistoryPrefillBus.consumeForRoute("motor") }
    val pMap = historyPrefill?.params.orEmpty()

    var powerKw by remember { mutableStateOf(pMap["p"] ?: "11") }
    var rpm by remember { mutableStateOf(pMap["n"] ?: "1450") }
    var poleCount by remember { mutableIntStateOf(4) }
    var voltageVolts by remember { mutableStateOf(pMap["v"] ?: "400") }
    var cosPhi by remember { mutableStateOf("0.85") }
    var efficiencyPercent by remember { mutableStateOf("91") }

    var gearboxRatio by remember { mutableStateOf(pMap["i"] ?: "15") }
    var gearboxEff by remember { mutableStateOf("95") }

    var isSaved by remember { mutableStateOf(false) }

    val p = powerKw.toDoubleOrNull() ?: 11.0
    val n = rpm.toDoubleOrNull() ?: 1450.0
    val v = voltageVolts.toDoubleOrNull() ?: 400.0
    val pf = cosPhi.toDoubleOrNull() ?: 0.85
    val eff = efficiencyPercent.toDoubleOrNull() ?: 91.0
    val i = gearboxRatio.toDoubleOrNull() ?: 15.0
    val gEff = gearboxEff.toDoubleOrNull() ?: 95.0

    val res = remember(p, n, poleCount, v, pf, eff, i, gEff) {
        MotorCalculator.calculateMotor(
            powerKw = p,
            ratedRpm = n,
            poleCount = poleCount,
            voltageVolts = v,
            powerFactorCosPhi = pf,
            motorEfficiencyPercent = eff,
            gearboxRatio = i,
            gearboxEfficiencyPercent = gEff
        )
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = "Motor & Redüktör",
            subtitle = "TORK, DEVİR, 3-FAZ AKIM VE ÇIKIŞ TORKU",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        ResponsiveCalculatorLayout(
            leftContent = {
                item {
                KaplanMetallicCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Elektrik Motoru Parametreleri", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Spacer(modifier = Modifier.height(6.dp))

                        KaplanNumberField(
                            value = powerKw,
                            onValueChange = { powerKw = it; isSaved = false },
                            label = "Motor Anma Gücü (P)",
                            unitSuffix = "kW",
                            testTag = "input_motor_power"
                        )
                        KaplanNumberField(
                            value = rpm,
                            onValueChange = { rpm = it; isSaved = false },
                            label = "Anma Devri (n)",
                            unitSuffix = "d/dk",
                            testTag = "input_motor_rpm"
                        )

                        Text("Kutup Sayısı (2p)", color = Color(0xFF9CA3AF), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(2, 4, 6, 8).forEach { poles ->
                                val isSel = poleCount == poles
                                val sync = 3000 / (poles / 2)
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) KaplanOrangePrimary else Color(0xFF17191F))
                                        .clickable { poleCount = poles; isSaved = false }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$poles Kutup ($sync d/dk)",
                                        color = if (isSel) Color(0xFF060709) else Color(0xFF9CA3AF),
                                        fontSize = 11.sp,
                                        fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Normal
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = voltageVolts,
                                    onValueChange = { voltageVolts = it; isSaved = false },
                                    label = "Gerilim (V)",
                                    unitSuffix = "V",
                                    testTag = "input_motor_volt",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = cosPhi,
                                    onValueChange = { cosPhi = it; isSaved = false },
                                    label = "Güç Faktörü (cosφ)",
                                    unitSuffix = "",
                                    testTag = "input_motor_cosphi",
                                    modifier = mod
                                )
                            }
                        )

                        KaplanNumberField(
                            value = efficiencyPercent,
                            onValueChange = { efficiencyPercent = it; isSaved = false },
                            label = "Motor Verimi (η)",
                            unitSuffix = "%",
                            testTag = "input_motor_efficiency"
                        )
                    }
                }
            }

            // Gearbox Section
            item {
                KaplanMetallicCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Redüktör (Dişli Kutusu) Parametreleri", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Spacer(modifier = Modifier.height(6.dp))

                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = gearboxRatio,
                                    onValueChange = { gearboxRatio = it; isSaved = false },
                                    label = "Tahvil Oranı (i)",
                                    unitSuffix = "",
                                    testTag = "input_gearbox_ratio",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = gearboxEff,
                                    onValueChange = { gearboxEff = it; isSaved = false },
                                    label = "Redüktör Verimi",
                                    unitSuffix = "%",
                                    testTag = "input_gearbox_eff",
                                    modifier = mod
                                )
                            }
                        )
                    }
                }
                }
            },
            rightContent = {
                // Results Card
                item {
                val items = listOf(
                    Pair("Motor Anma Torku (T = P/ω)", "${String.format("%.2f", res.motorTorqueNm)} N·m (${String.format("%.2f", res.motorTorqueNm / 9.81)} kgf·m)"),
                    Pair("Senkron Devir (n_s)", "${res.syncRpm.toInt()} d/dk"),
                    Pair("Rotor Kayması (s)", "%${String.format("%.2f", res.slipPercent)}"),
                    Pair("Çekilen 3-Faz Tam Yük Akımı (I)", "${String.format("%.2f", res.currentAmps)} Amper"),
                    Pair("Elektriksel Giriş Gücü (P_elek)", "${String.format("%.2f", res.electricalActivePowerKw)} kW"),
                    Pair("Redüktör Çıkış Devri (n_çıkış = n/i)", "${String.format("%.1f", res.outputRpm)} d/dk"),
                    Pair("Redüktör Çıkış Torku (T_çıkış)", "${String.format("%.1f", res.outputTorqueNm)} N·m (${String.format("%.1f", res.outputTorqueNm / 9.81)} kgf·m)")
                )

                ResultCard(
                    title = "Motor & Redüktör Sonuçları",
                    primaryResultLabel = "Redüktör Çıkış Torku (T_çıkış)",
                    primaryResultValue = "${String.format("%.1f", res.outputTorqueNm)} N·m",
                    items = items,
                    formulaSteps = res.formulaSteps,
                    isSaved = isSaved,
                    onSaveToHistory = {
                        coroutineScope.launch {
                            repository.save(
                                CalculationEntity(
                                    title = "Motor & Redüktör: $p kW, i=$i",
                                    category = "Motor",
                                    inputSummary = "P=$p kW, n=$n d/dk, i=$i, V=$v V",
                                    resultSummary = "T_çıkış = ${String.format("%.1f", res.outputTorqueNm)} N·m, I = ${String.format("%.1f", res.currentAmps)} A",
                                    formulaUsed = "T = 9550·P/n, P_elek = √3·V·I·cosφ, T_çıkış = T·i·η",
                                    calculationSteps = res.formulaSteps
                                )
                            )
                            isSaved = true
                            Toast.makeText(context, "Kaydedildi", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onGeneratePdf = {
                        PdfReportGenerator.generateAndShareReport(
                            context = context,
                            calculationTitle = "Elektrik Motoru ve Redüktör Raporu",
                            category = "Motor Hesaplamaları",
                            inputs = listOf(
                                Pair("Motor Gücü (P)", "$p kW (${String.format("%.1f", res.mechanicalPowerHp)} HP)"),
                                Pair("Devir (n)", "$n d/dk"),
                                Pair("Kutup Sayısı", "$poleCount Kutup"),
                                Pair("Gerilim ve Akım", "$v V, cosφ = $pf"),
                                Pair("Redüktör Oranı", "i = $i (η = %$gEff)")
                            ),
                            formulas = listOf(
                                "T = 9550 × P(kW) / n(d/dk)",
                                "P_elek = √3 × V × I × cosφ",
                                "I = P_elek / (√3 × V × cosφ)",
                                "n_çıkış = n / i",
                                "T_çıkış = T × i × η_red"
                            ),
                            steps = res.formulaSteps.lines(),
                            results = items,
                            technicalNotes = "Direkt kalkışta motor anma akımının 5-7 katı kalkış akımı çeker. Ağır yüklerde yumuşak yol verici (Soft starter) veya frekans konvertörü (VFD) tavsiye edilir."
                        )
                    }
                )
            }
            }
        )
        }
    }
}
