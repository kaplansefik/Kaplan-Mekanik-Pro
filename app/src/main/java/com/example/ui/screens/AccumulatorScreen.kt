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
import com.example.domain.calculations.HydraulicCalculator
import com.example.domain.history.HistoryPrefillBus
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResultCard
import com.example.ui.theme.KaplanOrangePrimary
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccumulatorScreen(
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val historyPrefill = remember { HistoryPrefillBus.consumeForRoute("accumulator") }
    val pMap = historyPrefill?.params.orEmpty()

    var p0Bar by remember { mutableStateOf(pMap["p0"] ?: "90") }
    var p1Bar by remember { mutableStateOf(pMap["p1"] ?: "100") }
    var p2Bar by remember { mutableStateOf(pMap["p2"] ?: "200") }
    var deltaVLiters by remember { mutableStateOf(pMap["dv"] ?: pMap["δv"] ?: "10") }
    var isAdiabatic by remember { mutableStateOf(true) }
    var isSaved by remember { mutableStateOf(false) }

    val p0 = p0Bar.toDoubleOrNull() ?: 90.0
    val p1 = p1Bar.toDoubleOrNull() ?: 100.0
    val p2 = p2Bar.toDoubleOrNull() ?: 200.0
    val dv = deltaVLiters.toDoubleOrNull() ?: 10.0

    val res = remember(p0, p1, p2, dv, isAdiabatic) {
        HydraulicCalculator.calculateAccumulator(p0, p1, p2, dv, isAdiabatic)
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = "Akümülatör Hesaplamaları",
            subtitle = "GAZ HACMİ, BASINÇ VE ENERJİ KAPASİTESİ",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        ResponsiveCalculatorLayout(
            leftContent = {
                item {
                KaplanMetallicCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Çalışma Durumu Seçimi", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Pair("Adyabatik Hızlı Çevrim (n = 1.4)", true),
                                Pair("İzotermik Yavaş Çevrim (n = 1.0)", false)
                            ).forEach { (label, adia) ->
                                val isSel = isAdiabatic == adia
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) KaplanOrangePrimary else Color(0xFF17191F))
                                        .clickable {
                                            isAdiabatic = adia
                                            isSaved = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSel) Color(0xFF060709) else Color(0xFF9CA3AF),
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                KaplanMetallicCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Basınç ve Yağ Hacmi Parametreleri", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Spacer(modifier = Modifier.height(6.dp))

                        KaplanNumberField(
                            value = p0Bar,
                            onValueChange = { p0Bar = it; isSaved = false },
                            label = "Ön Dolum Gaz Basıncı (P₀)",
                            unitSuffix = "bar",
                            testTag = "input_acc_p0",
                            helperText = "Öneri: P₀ ≈ 0.9 × P₁"
                        )
                        KaplanNumberField(
                            value = p1Bar,
                            onValueChange = { p1Bar = it; isSaved = false },
                            label = "Minimum Çalışma Basıncı (P₁)",
                            unitSuffix = "bar",
                            testTag = "input_acc_p1"
                        )
                        KaplanNumberField(
                            value = p2Bar,
                            onValueChange = { p2Bar = it; isSaved = false },
                            label = "Maksimum Çalışma Basıncı (P₂)",
                            unitSuffix = "bar",
                            testTag = "input_acc_p2"
                        )
                        KaplanNumberField(
                            value = deltaVLiters,
                            onValueChange = { deltaVLiters = it; isSaved = false },
                            label = "Gerekli Efektif Yağ Hacmi (ΔV)",
                            unitSuffix = "Litre",
                            testTag = "input_acc_deltav"
                        )
                    }
                }
                }
            },
            rightContent = {
                item {
                val items = listOf(
                    Pair("Gerekli Anma Gaz Hacmi (V₀)", "${String.format("%.2f", res.nominalGasVolumeV0Liters)} Litre"),
                    Pair("Standart Akümülatör Tavsiyesi", "${String.format("%.0f", kotlin.math.ceil(res.nominalGasVolumeV0Liters))} Litre Nominal Kap"),
                    Pair("P₁ Basıncındaki Gaz Hacmi (V₁)", "${String.format("%.2f", res.gasVolumeAtP1Liters)} Litre"),
                    Pair("P₂ Basıncındaki Gaz Hacmi (V₂)", "${String.format("%.2f", res.gasVolumeAtP2Liters)} Litre"),
                    Pair("Efektif Kullanılabilir Yağ (ΔV)", "${res.deltaVolumeLiters} Litre"),
                    Pair("Teorik Depolanan Enerji", "${String.format("%.2f", res.storedEnergyKj)} kJ")
                )

                ResultCard(
                    title = "Akümülatör Boyutlandırma Sonuçları",
                    primaryResultLabel = "Gerekli Nominal Akümülatör Hacmi (V₀)",
                    primaryResultValue = "${String.format("%.2f", res.nominalGasVolumeV0Liters)} Litre",
                    items = items,
                    formulaSteps = res.formulaSteps,
                    isSaved = isSaved,
                    onSaveToHistory = {
                        coroutineScope.launch {
                            repository.save(
                                CalculationEntity(
                                    title = "Akümülatör: V0 = ${String.format("%.1f", res.nominalGasVolumeV0Liters)} L",
                                    category = "Akümülatör",
                                    inputSummary = "P0=$p0 bar, P1=$p1 bar, P2=$p2 bar, ΔV=$dv L",
                                    resultSummary = "V0 = ${String.format("%.2f", res.nominalGasVolumeV0Liters)} L (${if (isAdiabatic) "Adyabatik" else "İzotermik"})",
                                    formulaUsed = "V0 = ΔV / [ (P0/P1)^(1/n) - (P0/P2)^(1/n) ]",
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
                            calculationTitle = "Hidrolik Akümülatör Boyutlandırma Raporu",
                            category = "Akümülatör Hesaplamaları",
                            inputs = listOf(
                                Pair("Ön Dolum Basıncı (P₀)", "$p0 bar"),
                                Pair("Minimum Basınç (P₁)", "$p1 bar"),
                                Pair("Maksimum Basınç (P₂)", "$p2 bar"),
                                Pair("Gerekli Yağ Hacmi (ΔV)", "$dv Litre"),
                                Pair("Politropik Katsayı (n)", if (isAdiabatic) "1.4 (Adyabatik Hızlı)" else "1.0 (İzotermik Yavaş)")
                            ),
                            formulas = listOf(
                                "P₀·V₀ⁿ = P₁·V₁ⁿ = P₂·V₂ⁿ",
                                "V₀ = ΔV / [ (P₀/P₁)^(1/n) - (P₀/P₂)^(1/n) ]",
                                "E = (P₁·V₁ - P₂·V₂) / (n - 1)"
                            ),
                            steps = res.formulaSteps.lines(),
                            results = items,
                            technicalNotes = "DIN 24552 standardına göre azot ön dolum basıncı P₀, minimum çalışma basıncı P₁'in %90'ını aşmamalıdır."
                        )
                    }
                )
            }
            }
        )
        }
    }
}
