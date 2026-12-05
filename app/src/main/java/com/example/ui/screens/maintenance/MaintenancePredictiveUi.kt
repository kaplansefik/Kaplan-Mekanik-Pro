package com.example.ui.screens.maintenance

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddChart
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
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
import com.example.domain.maintenance.IsoMachineGroup
import com.example.domain.maintenance.MachineSupportType
import com.example.domain.maintenance.MaintenanceCalculationResult
import com.example.domain.maintenance.PredictiveMaintenanceCalculator
import com.example.domain.maintenance.PredictiveMode
import com.example.domain.maintenance.fmtMaint
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanSteelBorder
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun MaintPredictiveContent(
    repository: CalculationRepository,
    maintenanceRepository: MaintenanceRepository? = null,
    ownerUid: String? = null,
    noteRepository: NoteRepository? = null,
    onOpenUnitConverter: () -> Unit = {},
    onAskKaplanAi: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(PredictiveMode.ISO_10816_VIBRATION) }

    // ISO 10816 + Crest Factor Inputs
    var equipNameStr by remember { mutableStateOf("Ana Fan / Pompa Grubu") }
    var machineGroup by remember { mutableStateOf(IsoMachineGroup.GROUP_2_MEDIUM_15_300KW) }
    var supportType by remember { mutableStateOf(MachineSupportType.RIGID) }
    var rmsStr by remember { mutableStateOf("2.1") }
    var peakStr by remember { mutableStateOf("6.8") }
    var vibRpmStr by remember { mutableStateOf("1480") }

    // Bearing Fault Frequencies Inputs
    var bfRpmStr by remember { mutableStateOf("1480") }
    var nbStr by remember { mutableStateOf("9") }
    var bdStr by remember { mutableStateOf("7.938") }
    var pdStr by remember { mutableStateOf("39.04") }
    var contactAngleStr by remember { mutableStateOf("0") }

    // FFT User-Sample Inputs (NO automatic fabricated sensor reading!)
    var fsHzStr by remember { mutableStateOf("2560") }
    var rawSamplesStr by remember { mutableStateOf("") }
    var fftRpmStr by remember { mutableStateOf("1480") }
    var targetBpfoStr by remember { mutableStateOf("") }
    var targetBpfiStr by remember { mutableStateOf("") }
    var isFftSimulated by remember { mutableStateOf(false) }

    // Temperature & Oil Analysis Inputs
    var bearingTempStr by remember { mutableStateOf("64") }
    var ambientTempStr by remember { mutableStateOf("24") }
    var alarmTempStr by remember { mutableStateOf("80") }
    var tripTempStr by remember { mutableStateOf("95") }
    var measuredViscStr by remember { mutableStateOf("46.5") }
    var nominalIsoVgStr by remember { mutableStateOf("46") }
    var waterPpmStr by remember { mutableStateOf("120") }
    var wearDebrisNormal by remember { mutableStateOf(true) }

    var selectedEquipId by remember { mutableStateOf(0L) }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    val measurementsFlow = remember(maintenanceRepository, ownerUid) {
        maintenanceRepository?.observeMeasurements(ownerUid) ?: flowOf(emptyList())
    }
    val savedMeasurements by measurementsFlow.collectAsState(initial = emptyList())

    val equipFlow = remember(maintenanceRepository, ownerUid) {
        maintenanceRepository?.observeEquipment(ownerUid) ?: flowOf(emptyList())
    }
    val equipmentList by equipFlow.collectAsState(initial = emptyList())

    fun evaluateFft(): PredictiveMaintenanceCalculator.FftEvaluationOutput =
        PredictiveMaintenanceCalculator.evaluateFftSamples(
            PredictiveMaintenanceCalculator.FftAnalysisRequest(
                samplingRateHz = parseMaintDouble(fsHzStr),
                rawSamplesCsv = rawSamplesStr,
                shaftRpm = parseMaintDoubleOrNull(fftRpmStr),
                targetBpfoHz = parseMaintDoubleOrNull(targetBpfoStr),
                targetBpfiHz = parseMaintDoubleOrNull(targetBpfiStr),
                isSimulatedInput = isFftSimulated
            )
        )

    fun computeCurrent(): Pair<MaintenanceCalculationResult, PredictiveMaintenanceCalculator.FftEvaluationOutput?> {
        return when (mode) {
            PredictiveMode.ISO_10816_VIBRATION -> PredictiveMaintenanceCalculator.evaluateVibrationSeverity(
                PredictiveMaintenanceCalculator.VibrationSeverityRequest(
                    equipmentName = equipNameStr,
                    machineGroup = machineGroup,
                    supportType = supportType,
                    rmsVelocityMmS = parseMaintDouble(rmsStr),
                    peakValue = parseMaintDoubleOrNull(peakStr),
                    speedRpm = parseMaintDouble(vibRpmStr)
                )
            ) to null
            PredictiveMode.BEARING_FAULT_FREQ -> PredictiveMaintenanceCalculator.calculateBearingFaultFrequencies(
                PredictiveMaintenanceCalculator.BearingFaultFrequencyRequest(
                    shaftRpm = parseMaintDouble(bfRpmStr),
                    rollingElementCountNb = nbStr.trim().toIntOrNull() ?: -1,
                    ballDiameterBdMm = parseMaintDouble(bdStr),
                    pitchDiameterPdMm = parseMaintDouble(pdStr),
                    contactAngleDeg = parseMaintDouble(contactAngleStr)
                )
            ) to null
            PredictiveMode.FFT_SPECTRUM -> {
                val fftOut = evaluateFft()
                fftOut.calculationResult to fftOut
            }
            PredictiveMode.TEMP_AND_OIL -> PredictiveMaintenanceCalculator.evaluateTemperatureAndOil(
                PredictiveMaintenanceCalculator.TempAndOilRequest(
                    bearingTempCelsius = parseMaintDouble(bearingTempStr),
                    ambientTempCelsius = parseMaintDouble(ambientTempStr),
                    alarmTempCelsius = parseMaintDouble(alarmTempStr),
                    tripTempCelsius = parseMaintDouble(tripTempStr),
                    measuredViscosityCst40 = parseMaintDouble(measuredViscStr),
                    nominalIsoVg = parseMaintDouble(nominalIsoVgStr),
                    waterContentPpm = parseMaintDouble(waterPpmStr),
                    wearDebrisNormal = wearDebrisNormal
                )
            ) to null
        }
    }

    var statePair by remember { mutableStateOf(computeCurrent()) }
    val recalculate = {
        statePair = computeCurrent()
        isDirty = false
        isSaved = false
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                MaintenanceHonestyBanner(
                    title = "Sensör ve Donanım Şeffaflık Bildirimi",
                    message = PredictiveMaintenanceCalculator.SENSOR_HONESTY_DISCLOSURE,
                    accentColor = KaplanWarningAmber,
                    testTag = "maint_predictive_sensor_disclosure"
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            item {
                MaintenanceOptionRow(
                    title = "Kestirimci Bakım Modu",
                    options = PredictiveMode.entries.map { it.name to it.labelTr },
                    selectedKey = mode.name,
                    onSelect = {
                        mode = PredictiveMode.valueOf(it)
                        recalculate()
                    },
                    testTagPrefix = "maint_pred_mode"
                )
            }

            when (mode) {
                PredictiveMode.ISO_10816_VIBRATION -> {
                    if (equipmentList.isNotEmpty()) {
                        item {
                            MaintenanceOptionRow(
                                title = "Kayıtlı Ekipmandan Hızlı Seç",
                                options = equipmentList.take(6).map { it.id.toString() to "[${it.assetCode}] ${it.name}" },
                                selectedKey = selectedEquipId.toString(),
                                onSelect = { idStr ->
                                    val eq = equipmentList.firstOrNull { it.id.toString() == idStr }
                                    if (eq != null) {
                                        selectedEquipId = eq.id
                                        equipNameStr = eq.name
                                        isDirty = true
                                    }
                                },
                                testTagPrefix = "maint_pred_quick_eq"
                            )
                        }
                    }
                    item {
                        MaintenanceTextInputField(
                            value = equipNameStr,
                            onValueChange = { equipNameStr = it; selectedEquipId = 0L; isDirty = true },
                            label = "Ölçülen Ekipman Adı",
                            unitSuffix = "",
                            testTag = "input_maint_vib_equip"
                        )
                    }
                    item {
                        MaintenanceOptionRow(
                            title = "ISO 10816-3 Makine Sınıfı",
                            options = IsoMachineGroup.entries.map { it.name to it.labelTr },
                            selectedKey = machineGroup.name,
                            onSelect = {
                                machineGroup = IsoMachineGroup.valueOf(it)
                                recalculate()
                            },
                            testTagPrefix = "maint_iso_grp"
                        )
                    }
                    item {
                        MaintenanceOptionRow(
                            title = "Temel / Mesnet Rijitliği",
                            options = MachineSupportType.entries.map { it.name to it.labelTr },
                            selectedKey = supportType.name,
                            onSelect = {
                                supportType = MachineSupportType.valueOf(it)
                                recalculate()
                            },
                            testTagPrefix = "maint_iso_sup"
                        )
                    }
                    item {
                        ResponsiveTwoColumnPair(
                            first = {
                                KaplanNumberField(
                                    value = rmsStr,
                                    onValueChange = { rmsStr = it; isDirty = true },
                                    label = "Ölçülen RMS Hız",
                                    unitSuffix = "mm/s",
                                    testTag = "input_maint_vib_rms"
                                )
                            },
                            second = {
                                KaplanNumberField(
                                    value = peakStr,
                                    onValueChange = { peakStr = it; isDirty = true },
                                    label = "Tepe Değer (Opsiyonel)",
                                    unitSuffix = "mm/s",
                                    testTag = "input_maint_vib_peak"
                                )
                            }
                        )
                    }
                    item {
                        KaplanNumberField(
                            value = vibRpmStr,
                            onValueChange = { vibRpmStr = it; isDirty = true },
                            label = "Mil Devri (1X Frekans için)",
                            unitSuffix = "rpm",
                            testTag = "input_maint_vib_rpm"
                        )
                    }
                }

                PredictiveMode.BEARING_FAULT_FREQ -> {
                    item {
                        ResponsiveTwoColumnPair(
                            first = {
                                KaplanNumberField(
                                    value = bfRpmStr,
                                    onValueChange = { bfRpmStr = it; isDirty = true },
                                    label = "Mil Devri (n)",
                                    unitSuffix = "rpm",
                                    testTag = "input_maint_bf_rpm"
                                )
                            },
                            second = {
                                KaplanNumberField(
                                    value = nbStr,
                                    onValueChange = { nbStr = it; isDirty = true },
                                    label = "Yuvarlanma Elemanı (N_b)",
                                    unitSuffix = "adet",
                                    testTag = "input_maint_bf_nb"
                                )
                            }
                        )
                    }
                    item {
                        ResponsiveTwoColumnPair(
                            first = {
                                KaplanNumberField(
                                    value = bdStr,
                                    onValueChange = { bdStr = it; isDirty = true },
                                    label = "Eleman Çapı (B_d)",
                                    unitSuffix = "mm",
                                    testTag = "input_maint_bf_bd"
                                )
                            },
                            second = {
                                KaplanNumberField(
                                    value = pdStr,
                                    onValueChange = { pdStr = it; isDirty = true },
                                    label = "Taksimat Çapı (P_d)",
                                    unitSuffix = "mm",
                                    testTag = "input_maint_bf_pd"
                                )
                            }
                        )
                    }
                    item {
                        KaplanNumberField(
                            value = contactAngleStr,
                            onValueChange = { contactAngleStr = it; isDirty = true },
                            label = "Temas Açısı (α)",
                            unitSuffix = "°",
                            testTag = "input_maint_bf_alpha"
                        )
                    }
                }

                PredictiveMode.FFT_SPECTRUM -> {
                    item {
                        KaplanNumberField(
                            value = fsHzStr,
                            onValueChange = { fsHzStr = it; isDirty = true },
                            label = "Örnekleme Frekansı (f_s)",
                            unitSuffix = "Hz",
                            testTag = "input_maint_fft_fs"
                        )
                    }
                    item {
                        MaintenanceTextInputField(
                            value = rawSamplesStr,
                            onValueChange = { rawSamplesStr = it; isFftSimulated = false; isDirty = true },
                            label = "Ölçüm Örnekleri (virgül/boşluk ayrılmış, min 8 nokta)",
                            unitSuffix = "vektör",
                            testTag = "input_maint_fft_samples",
                            singleLine = false,
                            minLines = 3
                        )
                        OutlinedButton(
                            onClick = {
                                val fs = 256.0
                                val synthetic = (0 until 64).joinToString(", ") { k ->
                                    val t = k / fs
                                    val y = 2.0 * sin(2.0 * PI * 24.0 * t) + 0.9 * sin(2.0 * PI * 80.0 * t)
                                    fmtMaint(y, 3)
                                }
                                fsHzStr = "256"
                                fftRpmStr = "1440"
                                targetBpfoStr = "80"
                                rawSamplesStr = synthetic
                                isFftSimulated = true
                                recalculate()
                            },
                            border = BorderStroke(1.dp, KaplanBorderGray),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_maint_fft_fill_educational")
                        ) {
                            Text(
                                text = "Simülasyon Örnek Sinyali Doldur (24 Hz + 80 Hz — Gerçek Sensör Değil)",
                                color = KaplanMetallicSilver,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    item {
                        ResponsiveTwoColumnPair(
                            first = {
                                KaplanNumberField(
                                    value = fftRpmStr,
                                    onValueChange = { fftRpmStr = it; isDirty = true },
                                    label = "Referans Mil Devri (Opsiyonel)",
                                    unitSuffix = "rpm",
                                    testTag = "input_maint_fft_rpm"
                                )
                            },
                            second = {
                                KaplanNumberField(
                                    value = targetBpfoStr,
                                    onValueChange = { targetBpfoStr = it; isDirty = true },
                                    label = "Hedef BPFO (Opsiyonel)",
                                    unitSuffix = "Hz",
                                    testTag = "input_maint_fft_bpfo"
                                )
                            }
                        )
                    }
                    item {
                        KaplanNumberField(
                            value = targetBpfiStr,
                            onValueChange = { targetBpfiStr = it; isDirty = true },
                            label = "Hedef BPFI (Opsiyonel)",
                            unitSuffix = "Hz",
                            testTag = "input_maint_fft_bpfi"
                        )
                    }
                }

                PredictiveMode.TEMP_AND_OIL -> {
                    if (equipmentList.isNotEmpty()) {
                        item {
                            MaintenanceOptionRow(
                                title = "Kayıtlı Ekipmandan Hızlı Seç",
                                options = equipmentList.take(6).map { it.id.toString() to "[${it.assetCode}] ${it.name}" },
                                selectedKey = selectedEquipId.toString(),
                                onSelect = { idStr ->
                                    val eq = equipmentList.firstOrNull { it.id.toString() == idStr }
                                    if (eq != null) {
                                        selectedEquipId = eq.id
                                        equipNameStr = eq.name
                                        isDirty = true
                                    }
                                },
                                testTagPrefix = "maint_oil_quick_eq"
                            )
                        }
                    }
                    item {
                        MaintenanceTextInputField(
                            value = equipNameStr,
                            onValueChange = { equipNameStr = it; selectedEquipId = 0L; isDirty = true },
                            label = "Ekipman Adı",
                            unitSuffix = "",
                            testTag = "input_maint_oil_equip"
                        )
                    }
                    item {
                        ResponsiveTwoColumnPair(
                            first = {
                                KaplanNumberField(
                                    value = bearingTempStr,
                                    onValueChange = { bearingTempStr = it; isDirty = true },
                                    label = "Yatak Sıcaklığı",
                                    unitSuffix = "°C",
                                    testTag = "input_maint_temp_bearing"
                                )
                            },
                            second = {
                                KaplanNumberField(
                                    value = ambientTempStr,
                                    onValueChange = { ambientTempStr = it; isDirty = true },
                                    label = "Ortam Sıcaklığı",
                                    unitSuffix = "°C",
                                    testTag = "input_maint_temp_ambient"
                                )
                            }
                        )
                    }
                    item {
                        ResponsiveTwoColumnPair(
                            first = {
                                KaplanNumberField(
                                    value = alarmTempStr,
                                    onValueChange = { alarmTempStr = it; isDirty = true },
                                    label = "Alarm Sınırı",
                                    unitSuffix = "°C",
                                    testTag = "input_maint_temp_alarm"
                                )
                            },
                            second = {
                                KaplanNumberField(
                                    value = tripTempStr,
                                    onValueChange = { tripTempStr = it; isDirty = true },
                                    label = "Durdurma (Trip) Sınırı",
                                    unitSuffix = "°C",
                                    testTag = "input_maint_temp_trip"
                                )
                            }
                        )
                    }
                    item {
                        ResponsiveTwoColumnPair(
                            first = {
                                KaplanNumberField(
                                    value = measuredViscStr,
                                    onValueChange = { measuredViscStr = it; isDirty = true },
                                    label = "Ölçülen Viskozite (40°C)",
                                    unitSuffix = "cSt",
                                    testTag = "input_maint_oil_visc"
                                )
                            },
                            second = {
                                KaplanNumberField(
                                    value = nominalIsoVgStr,
                                    onValueChange = { nominalIsoVgStr = it; isDirty = true },
                                    label = "Nominal ISO VG",
                                    unitSuffix = "cSt",
                                    testTag = "input_maint_oil_isovg"
                                )
                            }
                        )
                    }
                    item {
                        KaplanNumberField(
                            value = waterPpmStr,
                            onValueChange = { waterPpmStr = it; isDirty = true },
                            label = "Yağ Su İçeriği",
                            unitSuffix = "ppm",
                            testTag = "input_maint_oil_water"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { wearDebrisNormal = !wearDebrisNormal; isDirty = true }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = wearDebrisNormal,
                                onCheckedChange = { wearDebrisNormal = it; isDirty = true },
                                colors = CheckboxDefaults.colors(checkedColor = KaplanSuccessGreen)
                            )
                            Text(
                                text = "Aşınma partikül / metal analizi normal aralıkta",
                                color = Color.White,
                                fontSize = 12.sp
                            )
                        }
                    }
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
            val calcResult = statePair.first
            val fftOut = statePair.second

            if (fftOut != null && fftOut.spectrumBinsHzAndAmp.isNotEmpty()) {
                item {
                    FftSpectrumChartCard(
                        bins = fftOut.spectrumBinsHzAndAmp,
                        isSimulated = isFftSimulated
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            if (maintenanceRepository != null && calcResult.isValid &&
                (mode == PredictiveMode.ISO_10816_VIBRATION || mode == PredictiveMode.TEMP_AND_OIL ||
                    (mode == PredictiveMode.FFT_SPECTRUM && fftOut?.topPeaks?.isNotEmpty() == true))
            ) {
                item {
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                val entity = when (mode) {
                                    PredictiveMode.ISO_10816_VIBRATION -> MaintenanceMeasurementEntity(
                                        ownerUid = "",
                                        equipmentId = selectedEquipId,
                                        equipmentName = equipNameStr.ifBlank { "Döner Ekipman" },
                                        measurementType = "VIBRATION_RMS",
                                        primaryValue = parseMaintDouble(rmsStr, 0.0),
                                        secondaryValue = parseMaintDoubleOrNull(peakStr),
                                        unit = "mm/s",
                                        zoneOrStatus = calcResult.zoneStatusLabelTr ?: "Ölçüm",
                                        notes = "[MANUEL ÖLÇÜM GİRİŞİ] ${machineGroup.labelTr} • ${vibRpmStr} rpm"
                                    )
                                    PredictiveMode.FFT_SPECTRUM -> {
                                        val top = fftOut?.topPeaks?.firstOrNull()
                                        val sourceTag = if (isFftSimulated) "[SİMÜLASYON ÖRNEK VERİSİ]" else "[MANUEL ÖLÇÜM GİRİŞİ]"
                                        MaintenanceMeasurementEntity(
                                            ownerUid = "",
                                            equipmentId = selectedEquipId,
                                            equipmentName = equipNameStr.ifBlank { "FFT Analizi" },
                                            measurementType = "FFT_PEAK",
                                            primaryValue = top?.frequencyHz ?: 0.0,
                                            secondaryValue = top?.amplitude,
                                            unit = "Hz",
                                            zoneOrStatus = top?.matchLabel ?: "Baskın Tepe",
                                            notes = "$sourceTag fs=${fsHzStr} Hz | Tepe=${fmtMaint(top?.amplitude ?: 0.0, 3)}"
                                        )
                                    }
                                    else -> MaintenanceMeasurementEntity(
                                        ownerUid = "",
                                        equipmentId = selectedEquipId,
                                        equipmentName = equipNameStr.ifBlank { "Ekipman" },
                                        measurementType = "TEMPERATURE_OIL",
                                        primaryValue = parseMaintDouble(bearingTempStr, 0.0),
                                        secondaryValue = parseMaintDoubleOrNull(measuredViscStr),
                                        tertiaryValue = parseMaintDoubleOrNull(waterPpmStr),
                                        unit = "°C / cSt",
                                        zoneOrStatus = calcResult.zoneStatusLabelTr ?: "Ölçüm",
                                        notes = "[MANUEL ÖLÇÜM GİRİŞİ] ISO VG $nominalIsoVgStr, Su $waterPpmStr ppm"
                                    )
                                }
                                maintenanceRepository.recordMeasurement(ownerUid, entity)
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "Ölçüm trend geçmişine kaydedildi", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        border = BorderStroke(1.dp, KaplanSteelBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_maint_log_measurement")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddChart,
                            contentDescription = "Ölçümü Trend Geçmişine Kaydet",
                            tint = KaplanMetallicSilver,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ölçümü Geçmişe & Trend Grafiğine Kaydet", color = Color.White, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            item {
                MaintenanceResultPane(
                    result = calcResult,
                    repository = repository,
                    noteRepository = noteRepository,
                    isSaved = isSaved,
                    onSavedStateChange = { isSaved = it },
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
            }

            if (savedMeasurements.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    PredictiveMeasurementHistoryAndTrendCard(
                        measurements = savedMeasurements,
                        onDelete = { id ->
                            coroutineScope.launch {
                                maintenanceRepository?.deleteMeasurement(ownerUid, id)
                            }
                        }
                    )
                }
            }
        }
    )
}

@Composable
private fun FftSpectrumChartCard(
    bins: List<Pair<Double, Double>>,
    isSimulated: Boolean
) {
    KaplanMetallicCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("maint_fft_spectrum_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "FFT Genlik Spektrumu (${bins.size} Frekans Kutusu)",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Text(
                text = if (isSimulated) {
                    "Veri Kaynağı: SİMÜLASYON ÖRNEK SİNYALİ (Gerçek sensör ölçümü değildir)"
                } else {
                    "Veri Kaynağı: MANUEL ÖLÇÜM GİRİŞİ"
                },
                color = if (isSimulated) KaplanWarningAmber else KaplanSuccessGreen,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )
            Text(
                text = "Aralık: ${fmtMaint(bins.first().first, 1)} Hz – ${fmtMaint(bins.last().first, 1)} Hz",
                color = Color(0xFF9CA3AF),
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val maxAmp = (bins.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1e-6)
                val maxFreq = (bins.maxOfOrNull { it.first } ?: 1.0).coerceAtLeast(1.0)
                val padX = 16f
                val padY = 12f
                val plotW = (size.width - 2f * padX).coerceAtLeast(10f)
                val plotH = (size.height - 2f * padY).coerceAtLeast(10f)

                drawLine(
                    color = Color(0xFF2D3139),
                    start = Offset(padX, padY + plotH),
                    end = Offset(padX + plotW, padY + plotH),
                    strokeWidth = 2f
                )
                bins.forEach { (freq, amp) ->
                    val x = padX + (freq / maxFreq).toFloat() * plotW
                    val barH = (amp / maxAmp).toFloat() * plotH
                    drawLine(
                        color = if (isSimulated) KaplanWarningAmber else KaplanMetallicSilver,
                        start = Offset(x, padY + plotH),
                        end = Offset(x, padY + plotH - barH),
                        strokeWidth = (plotW / bins.size.coerceAtLeast(1) * 0.65f).coerceIn(2f, 14f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PredictiveMeasurementHistoryAndTrendCard(
    measurements: List<MaintenanceMeasurementEntity>,
    onDelete: (Long) -> Unit
) {
    var activeFilter by remember { mutableStateOf("ALL") }

    val vibSeries = remember(measurements) {
        measurements.filter { it.measurementType == "VIBRATION_RMS" }.reversed()
    }
    val tempSeries = remember(measurements) {
        measurements.filter { it.measurementType == "TEMPERATURE_OIL" }.reversed()
    }
    val oilViscSeries = remember(tempSeries) {
        tempSeries.filter { it.secondaryValue != null }
    }
    val filteredMeasurements = remember(measurements, activeFilter) {
        if (activeFilter == "ALL") measurements else measurements.filter { it.measurementType == activeFilter }
    }

    KaplanMetallicCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("maint_measurement_trend_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Ölçüm Geçmişi ve Trend Grafiği (${measurements.size} Kayıt)",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
            )
            MaintenanceOptionRow(
                title = "Kayıt Türü Filtresi",
                options = listOf(
                    "ALL" to "Tümü",
                    "VIBRATION_RMS" to "Titreşim",
                    "TEMPERATURE_OIL" to "Sıcaklık & Yağ",
                    "FFT_PEAK" to "FFT",
                    "OEE_SHIFT" to "OEE"
                ),
                selectedKey = activeFilter,
                onSelect = { activeFilter = it },
                testTagPrefix = "maint_meas_filter"
            )
            if (vibSeries.size >= 2 && (activeFilter == "ALL" || activeFilter == "VIBRATION_RMS")) {
                TrendSeriesMiniChart(
                    title = "RMS Titreşim Trendi (mm/s)",
                    values = vibSeries.map { it.primaryValue },
                    lineColor = KaplanMetallicSilver,
                    testTag = "maint_trend_vib_chart"
                )
            }
            if (tempSeries.size >= 2 && (activeFilter == "ALL" || activeFilter == "TEMPERATURE_OIL")) {
                TrendSeriesMiniChart(
                    title = "Yatak Sıcaklığı Trendi (°C)",
                    values = tempSeries.map { it.primaryValue },
                    lineColor = KaplanWarningAmber,
                    testTag = "maint_trend_temp_chart"
                )
            }
            if (oilViscSeries.size >= 2 && (activeFilter == "ALL" || activeFilter == "TEMPERATURE_OIL")) {
                TrendSeriesMiniChart(
                    title = "Yağ Viskozite Trendi (cSt @40°C)",
                    values = oilViscSeries.mapNotNull { it.secondaryValue },
                    lineColor = KaplanSuccessGreen,
                    testTag = "maint_trend_oil_chart"
                )
            }
            if (filteredMeasurements.isEmpty()) {
                Text(
                    text = "Seçilen filtrede kayıt bulunamadı.",
                    color = Color(0xFF9CA3AF),
                    fontSize = 11.5.sp
                )
            } else {
                filteredMeasurements.take(10).forEach { m ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF17191F))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${m.equipmentName} • ${fmtMaint(m.primaryValue, 2)} ${m.unit}",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "${m.zoneOrStatus} • ${formatMaintTimestamp(m.recordedAt)}",
                                color = Color(0xFF9CA3AF),
                                fontSize = 10.5.sp
                            )
                            if (m.notes.isNotBlank()) {
                                Text(
                                    text = m.notes,
                                    color = KaplanMetallicSilver,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        IconButton(
                            onClick = { onDelete(m.id) },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Ölçümü Sil",
                                tint = KaplanErrorRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendSeriesMiniChart(
    title: String,
    values: List<Double>,
    lineColor: Color,
    testTag: String
) {
    Column(modifier = Modifier.fillMaxWidth().testTag(testTag)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = title, color = lineColor, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = "Son: ${fmtMaint(values.last(), 2)}",
                color = Color(0xFFD4D8DF),
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
        ) {
            val minV = (values.minOrNull() ?: 0.0) * 0.9
            val maxV = (values.maxOrNull() ?: 1.0).coerceAtLeast(minV + 0.5)
            val span = (maxV - minV).coerceAtLeast(1e-3)
            val path = Path()
            values.forEachIndexed { idx, value ->
                val x = if (values.size == 1) size.width / 2f else (idx.toFloat() / (values.size - 1)) * (size.width - 24f) + 12f
                val y = size.height - 12f - (((value - minV) / span).toFloat() * (size.height - 24f))
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                drawCircle(color = KaplanWarningAmber, radius = 5f, center = Offset(x, y))
            }
            drawPath(path = path, color = lineColor, style = Stroke(width = 3f))
        }
    }
}
