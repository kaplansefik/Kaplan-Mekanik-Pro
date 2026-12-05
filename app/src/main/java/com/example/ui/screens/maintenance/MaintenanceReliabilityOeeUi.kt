package com.example.ui.screens.maintenance

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.MaintenanceMeasurementEntity
import com.example.data.repository.CalculationRepository
import com.example.data.repository.MaintenanceRepository
import com.example.data.repository.NoteRepository
import com.example.domain.maintenance.MaintenanceCalculationResult
import com.example.domain.maintenance.ReliabilityMode
import com.example.domain.maintenance.ReliabilityWeibullOeeCalculator
import com.example.domain.maintenance.WeibullParameterMode
import com.example.domain.maintenance.fmtMaint
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.exp
import kotlin.math.pow

@Composable
fun MaintReliabilityOeeContent(
    repository: CalculationRepository,
    maintenanceRepository: MaintenanceRepository? = null,
    ownerUid: String? = null,
    noteRepository: NoteRepository? = null,
    onOpenUnitConverter: () -> Unit = {},
    onAskKaplanAi: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(ReliabilityMode.RELIABILITY_AND_WEIBULL) }
    var weibullMode by remember { mutableStateOf(WeibullParameterMode.MANUAL_PARAMS) }

    // Reliability & Weibull Inputs
    var opHoursStr by remember { mutableStateOf("2400") }
    var failuresStr by remember { mutableStateOf("4") }
    var repairHoursStr by remember { mutableStateOf("12") }
    var plannedHoursStr by remember { mutableStateOf("2460") }
    var missionTimeStr by remember { mutableStateOf("500") }
    var betaStr by remember { mutableStateOf("1.8") }
    var etaStr by remember { mutableStateOf("1200") }
    var failureTimesCsvStr by remember { mutableStateOf("420, 780, 950, 1340, 1820") }
    var nonRepairUnitsStr by remember { mutableStateOf("") }
    var nonRepairHoursStr by remember { mutableStateOf("") }

    // OEE Shift Inputs
    var shiftLabelStr by remember { mutableStateOf("Vardiya 1 (Gündüz)") }
    var oeePlanMinStr by remember { mutableStateOf("480") }
    var oeePlannedDownStr by remember { mutableStateOf("30") }
    var oeeUnplannedDownStr by remember { mutableStateOf("45") }
    var idealCycleSecStr by remember { mutableStateOf("24") }
    var totalUnitsStr by remember { mutableStateOf("920") }
    var defectUnitsStr by remember { mutableStateOf("18") }

    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun computeCurrent(): MaintenanceCalculationResult {
        return when (mode) {
            ReliabilityMode.RELIABILITY_AND_WEIBULL -> {
                ReliabilityWeibullOeeCalculator.calculateReliabilityAndWeibull(
                    ReliabilityWeibullOeeCalculator.ReliabilityRequest(
                        operatingHours = parseMaintDouble(opHoursStr),
                        failureCount = failuresStr.trim().toIntOrNull() ?: -1,
                        totalRepairHours = parseMaintDouble(repairHoursStr),
                        plannedProductionHours = parseMaintDouble(plannedHoursStr),
                        nonRepairableUnitsCount = nonRepairUnitsStr.trim().takeIf { it.isNotEmpty() }?.toIntOrNull(),
                        nonRepairableTotalHours = parseMaintDoubleOrNull(nonRepairHoursStr),
                        missionTimeHours = parseMaintDouble(missionTimeStr),
                        weibullBeta = parseMaintDouble(betaStr),
                        weibullEtaHours = parseMaintDouble(etaStr),
                        weibullMode = weibullMode,
                        failureTimesCsv = failureTimesCsvStr
                    )
                )
            }
            ReliabilityMode.OEE_PRODUCTION -> {
                ReliabilityWeibullOeeCalculator.calculateOee(
                    ReliabilityWeibullOeeCalculator.OeeRequest(
                        shiftLabel = shiftLabelStr,
                        plannedProductionMinutes = parseMaintDouble(oeePlanMinStr),
                        scheduledPlannedDowntimeMinutes = parseMaintDouble(oeePlannedDownStr),
                        unplannedDowntimeMinutes = parseMaintDouble(oeeUnplannedDownStr),
                        idealCycleTimeSecPerUnit = parseMaintDouble(idealCycleSecStr),
                        totalProducedUnits = totalUnitsStr.trim().toIntOrNull() ?: -1,
                        defectiveUnits = defectUnitsStr.trim().toIntOrNull() ?: -1
                    )
                )
            }
        }
    }

    var currentResult by remember { mutableStateOf(computeCurrent()) }
    val recalculate = {
        currentResult = computeCurrent()
        isDirty = false
        isSaved = false
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                MaintenanceOptionRow(
                    title = "Analiz Modu",
                    options = ReliabilityMode.entries.map { it.name to it.labelTr },
                    selectedKey = mode.name,
                    onSelect = { key ->
                        mode = ReliabilityMode.valueOf(key)
                        recalculate()
                    },
                    testTagPrefix = "maint_rel_mode"
                )
            }

            if (mode == ReliabilityMode.RELIABILITY_AND_WEIBULL) {
                item {
                    MaintenanceHonestyBanner(
                        title = "Girdi ve İstatistiksel Varsayım Bilgisi",
                        message = "Üstel güvenilirlik R_exp(t) sabit arıza oranı (λ) varsayar. Ayrı onarılamaz birim verisi girilmezse MTTF = 1 / λ olarak hesaplanır; Weibull β < 1 erken, β ≈ 1 rastgele, β > 1 aşınma dönemini gösterir.",
                        accentColor = KaplanMetallicSilver,
                        testTag = "maint_rel_assumptions_banner"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                item {
                    ResponsiveTwoColumnPair(
                        first = {
                            KaplanNumberField(
                                value = opHoursStr,
                                onValueChange = { opHoursStr = it; isDirty = true },
                                label = "Net Çalışma Süresi (T_op)",
                                unitSuffix = "saat",
                                testTag = "input_maint_op_hours"
                            )
                        },
                        second = {
                            KaplanNumberField(
                                value = failuresStr,
                                onValueChange = { failuresStr = it; isDirty = true },
                                label = "Arıza Sayısı (N)",
                                unitSuffix = "adet",
                                testTag = "input_maint_failures"
                            )
                        }
                    )
                }
                item {
                    ResponsiveTwoColumnPair(
                        first = {
                            KaplanNumberField(
                                value = repairHoursStr,
                                onValueChange = { repairHoursStr = it; isDirty = true },
                                label = "Toplam Onarım Süresi",
                                unitSuffix = "saat",
                                testTag = "input_maint_repair_hours"
                            )
                        },
                        second = {
                            KaplanNumberField(
                                value = plannedHoursStr,
                                onValueChange = { plannedHoursStr = it; isDirty = true },
                                label = "Planlanan Süre (T_plan)",
                                unitSuffix = "saat",
                                testTag = "input_maint_planned_hours"
                            )
                        }
                    )
                }
                item {
                    MaintenanceOptionRow(
                        title = "Weibull Parametre Yöntemi",
                        options = WeibullParameterMode.entries.map { it.name to it.labelTr },
                        selectedKey = weibullMode.name,
                        onSelect = { key ->
                            weibullMode = WeibullParameterMode.valueOf(key)
                            recalculate()
                        },
                        testTagPrefix = "maint_weibull_mode"
                    )
                }
                if (weibullMode == WeibullParameterMode.MANUAL_PARAMS) {
                    item {
                        ResponsiveTwoColumnPair(
                            first = {
                                KaplanNumberField(
                                    value = missionTimeStr,
                                    onValueChange = { missionTimeStr = it; isDirty = true },
                                    label = "Görev Süresi (t)",
                                    unitSuffix = "saat",
                                    testTag = "input_maint_mission_t"
                                )
                            },
                            second = {
                                KaplanNumberField(
                                    value = betaStr,
                                    onValueChange = { betaStr = it; isDirty = true },
                                    label = "Weibull Şekil (β)",
                                    unitSuffix = "",
                                    testTag = "input_maint_beta"
                                )
                            }
                        )
                    }
                    item {
                        ResponsiveTwoColumnPair(
                            first = {
                                KaplanNumberField(
                                    value = etaStr,
                                    onValueChange = { etaStr = it; isDirty = true },
                                    label = "Weibull Karakt. Ömür (η)",
                                    unitSuffix = "saat",
                                    testTag = "input_maint_eta"
                                )
                            },
                            second = {
                                KaplanNumberField(
                                    value = nonRepairUnitsStr,
                                    onValueChange = { nonRepairUnitsStr = it; isDirty = true },
                                    label = "MTTF Birim Sayısı (Opsiyonel)",
                                    unitSuffix = "adet",
                                    testTag = "input_maint_mttf_units"
                                )
                            }
                        )
                    }
                } else {
                    item {
                        MaintenanceTextInputField(
                            value = failureTimesCsvStr,
                            onValueChange = { failureTimesCsvStr = it; isDirty = true },
                            label = "Gözlenen Arıza Süreleri (saat, virgülle min 3 nokta)",
                            unitSuffix = "saat",
                            testTag = "input_maint_weibull_failures_csv",
                            singleLine = false,
                            minLines = 2
                        )
                    }
                    item {
                        ResponsiveTwoColumnPair(
                            first = {
                                KaplanNumberField(
                                    value = missionTimeStr,
                                    onValueChange = { missionTimeStr = it; isDirty = true },
                                    label = "Görev Süresi (t)",
                                    unitSuffix = "saat",
                                    testTag = "input_maint_mission_t"
                                )
                            },
                            second = {
                                KaplanNumberField(
                                    value = nonRepairUnitsStr,
                                    onValueChange = { nonRepairUnitsStr = it; isDirty = true },
                                    label = "MTTF Birim Sayısı (Opsiyonel)",
                                    unitSuffix = "adet",
                                    testTag = "input_maint_mttf_units"
                                )
                            }
                        )
                    }
                }
                item {
                    KaplanNumberField(
                        value = nonRepairHoursStr,
                        onValueChange = { nonRepairHoursStr = it; isDirty = true },
                        label = "Onarılamaz Birim Toplam Test Saati (Opsiyonel)",
                        unitSuffix = "saat",
                        testTag = "input_maint_mttf_hours"
                    )
                }
            } else {
                item {
                    MaintenanceTextInputField(
                        value = shiftLabelStr,
                        onValueChange = { shiftLabelStr = it; isDirty = true },
                        label = "Vardiya / Hat Adı",
                        unitSuffix = "Vardiya",
                        testTag = "input_maint_shift_label"
                    )
                }
                item {
                    ResponsiveTwoColumnPair(
                        first = {
                            KaplanNumberField(
                                value = oeePlanMinStr,
                                onValueChange = { oeePlanMinStr = it; isDirty = true },
                                label = "Planlanan Üretim Süresi",
                                unitSuffix = "dak",
                                testTag = "input_maint_oee_plan_min"
                            )
                        },
                        second = {
                            KaplanNumberField(
                                value = oeePlannedDownStr,
                                onValueChange = { oeePlannedDownStr = it; isDirty = true },
                                label = "Planlı Duruş (Vardiya Dışı)",
                                unitSuffix = "dak",
                                testTag = "input_maint_oee_planned_down"
                            )
                        }
                    )
                }
                item {
                    ResponsiveTwoColumnPair(
                        first = {
                            KaplanNumberField(
                                value = oeeUnplannedDownStr,
                                onValueChange = { oeeUnplannedDownStr = it; isDirty = true },
                                label = "Plansız Duruş (Arıza/Ayar)",
                                unitSuffix = "dak",
                                testTag = "input_maint_oee_unplanned_down"
                            )
                        },
                        second = {
                            KaplanNumberField(
                                value = idealCycleSecStr,
                                onValueChange = { idealCycleSecStr = it; isDirty = true },
                                label = "İdeal Çevrim Süresi",
                                unitSuffix = "sn/adet",
                                testTag = "input_maint_oee_cycle_sec"
                            )
                        }
                    )
                }
                item {
                    ResponsiveTwoColumnPair(
                        first = {
                            KaplanNumberField(
                                value = totalUnitsStr,
                                onValueChange = { totalUnitsStr = it; isDirty = true },
                                label = "Toplam Üretim Adedi",
                                unitSuffix = "adet",
                                testTag = "input_maint_oee_total"
                            )
                        },
                        second = {
                            KaplanNumberField(
                                value = defectUnitsStr,
                                onValueChange = { defectUnitsStr = it; isDirty = true },
                                label = "Hatalı / Hurda Adedi",
                                unitSuffix = "adet",
                                testTag = "input_maint_oee_defect"
                            )
                        }
                    )
                }
            }

            item {
                MaintenanceCalculateButton(
                    isDirty = isDirty,
                    onClick = recalculate
                )
            }
        },
        rightContent = {
            if (currentResult.isValid) {
                item {
                    if (mode == ReliabilityMode.RELIABILITY_AND_WEIBULL) {
                        val effectiveBeta = currentResult.inputs.firstOrNull { it.key == "beta" }?.numericValue
                            ?: parseMaintDouble(betaStr, 1.8)
                        val effectiveEta = currentResult.inputs.firstOrNull { it.key == "eta" }?.numericValue
                            ?: parseMaintDouble(etaStr, 1200.0)
                        val missionT = parseMaintDouble(missionTimeStr, 500.0).coerceAtLeast(0.0)
                        WeibullReliabilityCurveCard(
                            beta = effectiveBeta.coerceAtLeast(0.1),
                            etaHours = effectiveEta.coerceAtLeast(1.0),
                            highlightHours = missionT
                        )
                    } else {
                        val avail = currentResult.results.firstOrNull { it.key == "avail" }?.numericValue ?: 0.0
                        val perf = currentResult.results.firstOrNull { it.key == "perf" }?.numericValue ?: 0.0
                        val qual = currentResult.results.firstOrNull { it.key == "qual" }?.numericValue ?: 0.0
                        val oee = currentResult.results.firstOrNull { it.key == "oee" }?.numericValue ?: 0.0
                        val planMin = currentResult.inputs.firstOrNull { it.key == "t_plan" }?.numericValue ?: 480.0
                        val netValueMin = currentResult.results.firstOrNull { it.key == "net_value_min" }?.numericValue ?: 0.0
                        val lossDownMin = currentResult.results.firstOrNull { it.key == "loss_downtime_min" }?.numericValue ?: 0.0
                        val lossSpeedMin = currentResult.results.firstOrNull { it.key == "loss_speed_min" }?.numericValue ?: 0.0
                        val lossQualMin = currentResult.results.firstOrNull { it.key == "loss_quality_min" }?.numericValue ?: 0.0
                        OeeBreakdownChartCard(
                            availabilityPct = avail,
                            performancePct = perf,
                            qualityPct = qual,
                            oeePct = oee,
                            plannedMinutes = planMin,
                            netValueMinutes = netValueMin,
                            downtimeLossMinutes = lossDownMin,
                            speedLossMinutes = lossSpeedMin,
                            qualityLossMinutes = lossQualMin
                        )
                        if (maintenanceRepository != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    coroutineScope.launch {
                                        maintenanceRepository.recordMeasurement(
                                            ownerUid,
                                            MaintenanceMeasurementEntity(
                                                ownerUid = "",
                                                equipmentName = shiftLabelStr.ifBlank { "Genel Vardiya" },
                                                measurementType = "OEE_SHIFT",
                                                primaryValue = oee,
                                                secondaryValue = avail,
                                                tertiaryValue = perf,
                                                unit = "%",
                                                zoneOrStatus = currentResult.zoneStatusLabelTr ?: "OEE Kaydı",
                                                notes = "Kalite: %${fmtMaint(qual, 1)}"
                                            )
                                        )
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(context, "Vardiya OEE verisi kaydedildi", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                border = BorderStroke(1.dp, KaplanBorderGray),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btn_maint_save_oee_record")
                            ) {
                                Text("Vardiya OEE Kaydını Ekipman Geçmişine Ekle", color = KaplanMetallicSilver, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            item {
                MaintenanceResultPane(
                    result = currentResult,
                    repository = repository,
                    noteRepository = noteRepository,
                    isSaved = isSaved,
                    onSavedStateChange = { isSaved = it },
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
            }
        }
    )
}

@Composable
private fun WeibullReliabilityCurveCard(
    beta: Double,
    etaHours: Double,
    highlightHours: Double
) {
    KaplanMetallicCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("maint_weibull_curve_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Weibull Güvenilirlik Eğrisi R(t) = exp(-(t/η)^β)",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Text(
                text = "0 → ${fmtMaint(etaHours * 2.0, 0)} saat | İşaretli t = ${fmtMaint(highlightHours, 0)} h",
                color = Color(0xFF9CA3AF),
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val maxT = (etaHours * 2.0).coerceAtLeast(highlightHours * 1.15).coerceAtLeast(10.0)
                val padX = 18f
                val padY = 14f
                val plotW = (size.width - 2f * padX).coerceAtLeast(10f)
                val plotH = (size.height - 2f * padY).coerceAtLeast(10f)

                // Grid lines (0%, 50%, 100%)
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = padY + plotH * frac
                    drawLine(
                        color = Color(0xFF2D3139),
                        start = Offset(padX, y),
                        end = Offset(padX + plotW, y),
                        strokeWidth = 1.5f
                    )
                }

                val path = Path()
                val steps = 40
                for (i in 0..steps) {
                    val t = maxT * (i.toDouble() / steps.toDouble())
                    val r = exp(-(t / etaHours).pow(beta)).coerceIn(0.0, 1.0)
                    val x = padX + (t / maxT).toFloat() * plotW
                    val y = padY + (1f - r.toFloat()) * plotH
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path = path, color = KaplanMetallicSilver, style = Stroke(width = 4f))

                // Highlight point at t = missionTime
                val hx = padX + (highlightHours / maxT).toFloat().coerceIn(0f, 1f) * plotW
                val hr = exp(-(highlightHours / etaHours).pow(beta)).coerceIn(0.0, 1.0)
                val hy = padY + (1f - hr.toFloat()) * plotH
                drawLine(
                    color = KaplanWarningAmber.copy(alpha = 0.6f),
                    start = Offset(hx, padY),
                    end = Offset(hx, padY + plotH),
                    strokeWidth = 2f
                )
                drawCircle(color = KaplanWarningAmber, radius = 7f, center = Offset(hx, hy))
            }
        }
    }
}

@Composable
private fun OeeBreakdownChartCard(
    availabilityPct: Double,
    performancePct: Double,
    qualityPct: Double,
    oeePct: Double,
    plannedMinutes: Double,
    netValueMinutes: Double,
    downtimeLossMinutes: Double,
    speedLossMinutes: Double,
    qualityLossMinutes: Double
) {
    KaplanMetallicCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("maint_oee_chart_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "OEE Bileşen Dağılımı (ISO 22400-2)",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            val bars = listOf(
                Triple("Kullanılabilirlik (A)", availabilityPct, KaplanOrangePrimary),
                Triple("Performans (P)", performancePct, KaplanMetallicSilver),
                Triple("Kalite (Q)", qualityPct, KaplanSuccessGreen),
                Triple("Genel OEE", oeePct, if (oeePct >= 85.0) KaplanSuccessGreen else if (oeePct >= 65.0) KaplanWarningAmber else KaplanErrorRed)
            )
            bars.forEach { (label, pct, barColor) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = label, color = Color(0xFFD4D8DF), fontSize = 11.5.sp)
                    Text(text = "%${fmtMaint(pct, 1)}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                ) {
                    drawRect(color = Color(0xFF17191F), size = size)
                    val filledW = ((pct / 100.0).coerceIn(0.0, 1.0) * size.width.toDouble()).toFloat()
                    drawRect(color = barColor, size = Size(filledW, size.height))
                }
            }

            if (plannedMinutes > 0.0) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Kayıp Zaman Analizi (T_plan = ${fmtMaint(plannedMinutes, 0)} dak)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
                val timeBars = listOf(
                    Triple("Katma Değerli Net Süre", netValueMinutes, KaplanSuccessGreen),
                    Triple("Duruş Kaybı (Plansız)", downtimeLossMinutes, KaplanErrorRed),
                    Triple("Hız / Performans Kaybı", speedLossMinutes, KaplanWarningAmber),
                    Triple("Kalite / Hurda Kaybı", qualityLossMinutes, Color(0xFFA855F7))
                )
                timeBars.forEach { (label, mins, barColor) ->
                    val sharePct = ((mins / plannedMinutes) * 100.0).coerceIn(0.0, 100.0)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = label, color = Color(0xFFD4D8DF), fontSize = 11.sp)
                        Text(
                            text = "${fmtMaint(mins, 1)} dak (%${fmtMaint(sharePct, 1)})",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    ) {
                        drawRect(color = Color(0xFF17191F), size = size)
                        val filledW = ((sharePct / 100.0).coerceIn(0.0, 1.0) * size.width.toDouble()).toFloat()
                        drawRect(color = barColor, size = Size(filledW, size.height))
                    }
                }
            }
        }
    }
}
