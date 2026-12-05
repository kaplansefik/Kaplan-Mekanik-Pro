package com.example.ui.screens.maintenance

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.data.db.MaintenanceEquipmentEntity
import com.example.data.repository.CalculationRepository
import com.example.data.repository.MaintenanceRepository
import com.example.data.repository.NoteRepository
import com.example.domain.maintenance.ContaminationCondition
import com.example.domain.maintenance.LubricationBearingType
import com.example.domain.maintenance.LubricationEquipmentCalculator
import com.example.domain.maintenance.MaintenanceSparePartItem
import com.example.domain.maintenance.MaintenanceSparePartsCodec
import com.example.domain.maintenance.fmtMaint
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSteelBorder
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MaintLubricationEquipmentContent(
    repository: CalculationRepository,
    maintenanceRepository: MaintenanceRepository? = null,
    ownerUid: String? = null,
    noteRepository: NoteRepository? = null,
    onOpenUnitConverter: () -> Unit = {},
    onAskKaplanAi: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Lubrication Calculator Inputs
    var equipNameStr by remember { mutableStateOf("Konveyör Tahrik Ünitesi") }
    var dInnerStr by remember { mutableStateOf("50") }
    var dOuterStr by remember { mutableStateOf("90") }
    var widthBStr by remember { mutableStateOf("20") }
    var rpmStr by remember { mutableStateOf("1480") }
    var tempStr by remember { mutableStateOf("70") }
    var bearingType by remember { mutableStateOf(LubricationBearingType.DEEP_GROOVE_BALL) }
    var contamination by remember { mutableStateOf(ContaminationCondition.MODERATE) }
    var sideRelub by remember { mutableStateOf(false) }
    var specStr by remember { mutableStateOf("ISO VG 46 / Lityum Kompleks NLGI 2") }
    var currentHoursStr by remember { mutableStateOf("1420") }
    var lastServiceHoursStr by remember { mutableStateOf("1000") }

    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    // Equipment Identity Card Form Inputs
    var editingEquipId by remember { mutableLongStateOf(0L) }
    var assetCodeStr by remember { mutableStateOf("MK-101") }
    var cardEquipNameStr by remember { mutableStateOf("CNC İşleme Merkezi #1") }
    var locationStr by remember { mutableStateOf("Talaşlı İmalat Hol B") }
    var modelSerialStr by remember { mutableStateOf("VMC-850 / SN-2024-88") }
    var cardHoursStr by remember { mutableStateOf("1420") }
    var cardLastHoursStr by remember { mutableStateOf("1000") }
    var cardLubricantStr by remember { mutableStateOf("ISO VG 68 Kızak Yağı / NLGI 2") }
    var cardIntervalStr by remember { mutableStateOf("500") }
    var sparePartsItems by remember {
        mutableStateOf(
            listOf(
                MaintenanceSparePartItem("6210-2Z", "Sabit Bilyalı Rulman", 2, 1, "adet"),
                MaintenanceSparePartItem("KC-4565", "45x65x10 Keçe", 1, 1, "adet")
            )
        )
    }
    var spareCodeInput by remember { mutableStateOf("H700-V") }
    var spareNameInput by remember { mutableStateOf("Tahrik V-Kayışı") }
    var spareQtyInput by remember { mutableStateOf("2") }
    var spareMinInput by remember { mutableStateOf("1") }
    var equipNotesStr by remember { mutableStateOf("Ana mil yatakları 500 saatte bir kontrol edilir.") }

    val equipFlow = remember(maintenanceRepository, ownerUid) {
        maintenanceRepository?.observeEquipment(ownerUid) ?: flowOf(emptyList())
    }
    val equipmentList by equipFlow.collectAsState(initial = emptyList())

    val plansFlow = remember(maintenanceRepository, ownerUid) {
        maintenanceRepository?.observePlans(ownerUid) ?: flowOf(emptyList())
    }
    val plansList by plansFlow.collectAsState(initial = emptyList())

    val ordersFlow = remember(maintenanceRepository, ownerUid) {
        maintenanceRepository?.observeWorkOrders(ownerUid) ?: flowOf(emptyList())
    }
    val workOrdersList by ordersFlow.collectAsState(initial = emptyList())

    fun computeCurrent() = LubricationEquipmentCalculator.calculateLubrication(
        LubricationEquipmentCalculator.LubricationRequest(
            equipmentName = equipNameStr,
            boreDiameterDMm = parseMaintDouble(dInnerStr),
            outerDiameterDMm = parseMaintDouble(dOuterStr),
            widthBMm = parseMaintDouble(widthBStr),
            speedRpm = parseMaintDouble(rpmStr),
            operatingTempCelsius = parseMaintDouble(tempStr),
            bearingType = bearingType,
            contamination = contamination,
            sideRelubrication = sideRelub,
            preferredGreaseOrOilSpec = specStr,
            currentOperatingHours = parseMaintDouble(currentHoursStr),
            lastServiceOperatingHours = parseMaintDouble(lastServiceHoursStr)
        )
    )

    var currentResult by remember { mutableStateOf(computeCurrent()) }
    val recalculate = {
        currentResult = computeCurrent()
        isDirty = false
        isSaved = false
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                MaintenanceHonestyBanner(
                    title = "Üretici Yağ / Gres Katalog Bildirimi",
                    message = LubricationEquipmentCalculator.MANUFACTURER_LUBRICANT_NOTICE,
                    accentColor = KaplanWarningAmber,
                    testTag = "maint_lubricant_catalog_notice"
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            item {
                MaintenanceTextInputField(
                    value = equipNameStr,
                    onValueChange = { equipNameStr = it; isDirty = true },
                    label = "Ekipman / Yatak Tanımı",
                    unitSuffix = "",
                    testTag = "input_maint_lub_equip"
                )
            }
            item {
                ResponsiveTwoColumnPair(
                    first = {
                        KaplanNumberField(
                            value = dInnerStr,
                            onValueChange = { dInnerStr = it; isDirty = true },
                            label = "İç Çap (d)",
                            unitSuffix = "mm",
                            testTag = "input_maint_lub_d"
                        )
                    },
                    second = {
                        KaplanNumberField(
                            value = dOuterStr,
                            onValueChange = { dOuterStr = it; isDirty = true },
                            label = "Dış Çap (D)",
                            unitSuffix = "mm",
                            testTag = "input_maint_lub_outer_d"
                        )
                    }
                )
            }
            item {
                ResponsiveTwoColumnPair(
                    first = {
                        KaplanNumberField(
                            value = widthBStr,
                            onValueChange = { widthBStr = it; isDirty = true },
                            label = "Genişlik (B)",
                            unitSuffix = "mm",
                            testTag = "input_maint_lub_b"
                        )
                    },
                    second = {
                        KaplanNumberField(
                            value = rpmStr,
                            onValueChange = { rpmStr = it; isDirty = true },
                            label = "Çalışma Devri (n)",
                            unitSuffix = "rpm",
                            testTag = "input_maint_lub_rpm"
                        )
                    }
                )
            }
            item {
                MaintenanceOptionRow(
                    title = "Rulman Tipi (k_b)",
                    options = LubricationBearingType.entries.map { it.name to it.labelTr },
                    selectedKey = bearingType.name,
                    onSelect = { bearingType = LubricationBearingType.valueOf(it); recalculate() },
                    testTagPrefix = "maint_lub_type"
                )
            }
            item {
                MaintenanceOptionRow(
                    title = "Ortam Kirlilik / Nem Koşulu (f_c)",
                    options = ContaminationCondition.entries.map { it.name to it.labelTr },
                    selectedKey = contamination.name,
                    onSelect = { contamination = ContaminationCondition.valueOf(it); recalculate() },
                    testTagPrefix = "maint_lub_contam"
                )
            }
            item {
                ResponsiveTwoColumnPair(
                    first = {
                        KaplanNumberField(
                            value = tempStr,
                            onValueChange = { tempStr = it; isDirty = true },
                            label = "Yatak Sıcaklığı",
                            unitSuffix = "°C",
                            testTag = "input_maint_lub_temp"
                        )
                    },
                    second = {
                        MaintenanceTextInputField(
                            value = specStr,
                            onValueChange = { specStr = it; isDirty = true },
                            label = "Yağ / Gres Sınıfı",
                            unitSuffix = "",
                            testTag = "input_maint_lub_spec"
                        )
                    }
                )
            }
            item {
                ResponsiveTwoColumnPair(
                    first = {
                        KaplanNumberField(
                            value = currentHoursStr,
                            onValueChange = { currentHoursStr = it; isDirty = true },
                            label = "Mevcut Çalışma Saati",
                            unitSuffix = "saat",
                            testTag = "input_maint_lub_cur_hours"
                        )
                    },
                    second = {
                        KaplanNumberField(
                            value = lastServiceHoursStr,
                            onValueChange = { lastServiceHoursStr = it; isDirty = true },
                            label = "Son Yağlama Saati",
                            unitSuffix = "saat",
                            testTag = "input_maint_lub_last_hours"
                        )
                    }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { sideRelub = !sideRelub; isDirty = true },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = sideRelub,
                        onCheckedChange = { sideRelub = it; isDirty = true },
                        colors = CheckboxDefaults.colors(checkedColor = KaplanOrangePrimary)
                    )
                    Text(
                        text = "Yan/düşük dozaj relubrikasyon (G = 0.002·D·B)",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }
            }
            item {
                MaintenanceCalculateButton(
                    isDirty = isDirty,
                    onClick = recalculate
                )
            }

            if (maintenanceRepository != null) {
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    KaplanMetallicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("maint_equipment_form_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Build,
                                    contentDescription = "Ekipman Kimlik Kartı",
                                    tint = KaplanMetallicSilver,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (editingEquipId > 0L) "Ekipman Kimlik Kartını Güncelle" else "Yeni Ekipman Kimlik Kartı & Yedek Parça",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                            }
                            ResponsiveTwoColumnPair(
                                first = {
                                    MaintenanceTextInputField(
                                        value = assetCodeStr,
                                        onValueChange = { assetCodeStr = it },
                                        label = "Ekipman Kodu",
                                        unitSuffix = "",
                                        testTag = "input_maint_eq_code"
                                    )
                                },
                                second = {
                                    MaintenanceTextInputField(
                                        value = cardEquipNameStr,
                                        onValueChange = { cardEquipNameStr = it },
                                        label = "Makine / Ekipman Adı",
                                        unitSuffix = "",
                                        testTag = "input_maint_eq_name"
                                    )
                                }
                            )
                            ResponsiveTwoColumnPair(
                                first = {
                                    MaintenanceTextInputField(
                                        value = locationStr,
                                        onValueChange = { locationStr = it },
                                        label = "Hat / Konum",
                                        unitSuffix = "",
                                        testTag = "input_maint_eq_location"
                                    )
                                },
                                second = {
                                    MaintenanceTextInputField(
                                        value = modelSerialStr,
                                        onValueChange = { modelSerialStr = it },
                                        label = "Model / Seri No",
                                        unitSuffix = "",
                                        testTag = "input_maint_eq_serial"
                                    )
                                }
                            )
                            ResponsiveTwoColumnPair(
                                first = {
                                    KaplanNumberField(
                                        value = cardHoursStr,
                                        onValueChange = { cardHoursStr = it },
                                        label = "Çalışma Saati",
                                        unitSuffix = "saat",
                                        testTag = "input_maint_eq_hours"
                                    )
                                },
                                second = {
                                    KaplanNumberField(
                                        value = cardIntervalStr,
                                        onValueChange = { cardIntervalStr = it },
                                        label = "Bakım Aralığı",
                                        unitSuffix = "saat",
                                        testTag = "input_maint_eq_interval"
                                    )
                                }
                            )
                            ResponsiveTwoColumnPair(
                                first = {
                                    KaplanNumberField(
                                        value = cardLastHoursStr,
                                        onValueChange = { cardLastHoursStr = it },
                                        label = "Son Bakım Saati",
                                        unitSuffix = "saat",
                                        testTag = "input_maint_eq_last_hours"
                                    )
                                },
                                second = {
                                    MaintenanceTextInputField(
                                        value = cardLubricantStr,
                                        onValueChange = { cardLubricantStr = it },
                                        label = "Kullanılan Yağ / Gres",
                                        unitSuffix = "",
                                        testTag = "input_maint_eq_lubricant"
                                    )
                                }
                            )
                            Text(
                                text = "Yedek Parça Stok Listesi (${sparePartsItems.size} Kalem)",
                                color = KaplanMetallicSilver,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                            ResponsiveTwoColumnPair(
                                first = {
                                    MaintenanceTextInputField(
                                        value = spareCodeInput,
                                        onValueChange = { spareCodeInput = it },
                                        label = "Parça Kodu",
                                        unitSuffix = "",
                                        testTag = "input_maint_spare_code"
                                    )
                                },
                                second = {
                                    MaintenanceTextInputField(
                                        value = spareNameInput,
                                        onValueChange = { spareNameInput = it },
                                        label = "Yedek Parça Adı",
                                        unitSuffix = "",
                                        testTag = "input_maint_spare_name"
                                    )
                                }
                            )
                            ResponsiveTwoColumnPair(
                                first = {
                                    KaplanNumberField(
                                        value = spareQtyInput,
                                        onValueChange = { spareQtyInput = it },
                                        label = "Mevcut Stok",
                                        unitSuffix = "adet",
                                        testTag = "input_maint_spare_qty"
                                    )
                                },
                                second = {
                                    KaplanNumberField(
                                        value = spareMinInput,
                                        onValueChange = { spareMinInput = it },
                                        label = "Kritik Alt Sınır",
                                        unitSuffix = "adet",
                                        testTag = "input_maint_spare_min"
                                    )
                                }
                            )
                            OutlinedButton(
                                onClick = {
                                    if (spareNameInput.isBlank()) {
                                        Toast.makeText(context, "Parça adı boş olamaz", Toast.LENGTH_SHORT).show()
                                        return@OutlinedButton
                                    }
                                    val qty = spareQtyInput.trim().toIntOrNull()?.coerceAtLeast(0) ?: 1
                                    val minQty = spareMinInput.trim().toIntOrNull()?.coerceAtLeast(0) ?: 1
                                    sparePartsItems = sparePartsItems + MaintenanceSparePartItem(
                                        code = spareCodeInput.trim(),
                                        name = spareNameInput.trim(),
                                        stockQuantity = qty,
                                        minStockThreshold = minQty,
                                        unit = "adet"
                                    )
                                    spareCodeInput = ""
                                    spareNameInput = ""
                                },
                                border = BorderStroke(1.dp, KaplanBorderGray),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btn_maint_add_spare_part")
                            ) {
                                Text("+ Yedek Parçayı Listeye Ekle", color = KaplanMetallicSilver, fontSize = 12.sp)
                            }
                            if (sparePartsItems.isNotEmpty()) {
                                sparePartsItems.forEachIndexed { idx, part ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF17191F))
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${part.displaySummary()}${if (part.isLowStock) " • KRİTİK" else ""}",
                                            color = if (part.isLowStock) KaplanWarningAmber else Color.White,
                                            fontSize = 11.5.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                sparePartsItems = sparePartsItems.filterIndexed { i, _ -> i != idx }
                                            },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Parçayı Kaldır",
                                                tint = KaplanErrorRed,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            MaintenanceTextInputField(
                                value = equipNotesStr,
                                onValueChange = { equipNotesStr = it },
                                label = "Teknik Notlar",
                                unitSuffix = "",
                                testTag = "input_maint_eq_notes"
                            )
                            Button(
                                onClick = {
                                    if (cardEquipNameStr.isBlank()) {
                                        Toast.makeText(context, "Ekipman adı boş olamaz", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    coroutineScope.launch {
                                        maintenanceRepository.saveEquipment(
                                            ownerUid,
                                            MaintenanceEquipmentEntity(
                                                id = editingEquipId,
                                                ownerUid = "",
                                                assetCode = assetCodeStr.ifBlank { "EQ-01" },
                                                name = cardEquipNameStr.trim(),
                                                location = locationStr.trim(),
                                                modelSerial = modelSerialStr.trim(),
                                                operatingHours = parseMaintDouble(cardHoursStr, 0.0).coerceAtLeast(0.0),
                                                lubricantSpec = cardLubricantStr.trim(),
                                                greaseIntervalHours = parseMaintDouble(cardIntervalStr, 500.0).coerceAtLeast(1.0),
                                                lastServiceHours = parseMaintDouble(cardLastHoursStr, 0.0).coerceAtLeast(0.0),
                                                sparePartsCsv = MaintenanceSparePartsCodec.serialize(sparePartsItems),
                                                notes = equipNotesStr.trim()
                                            )
                                        )
                                        editingEquipId = 0L
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(context, "Ekipman kimlik kartı kaydedildi", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = KaplanSuccessGreen),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btn_maint_save_equipment")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddCircleOutline,
                                    contentDescription = "Ekipmanı Kaydet",
                                    tint = Color(0xFF060709),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (editingEquipId > 0L) "Ekipmanı Güncelle" else "Ekipman Kimlik Kartını Kaydet",
                                    color = Color(0xFF060709),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        rightContent = {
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
            item {
                Spacer(modifier = Modifier.height(10.dp))
                KaplanMetallicCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("maint_equipment_list_card")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Kayıtlı Ekipmanlar ve Yedek Parçalar (${equipmentList.size})",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                        if (equipmentList.isEmpty()) {
                            Text(
                                text = "Henüz kayıtlı ekipman kartı yok. Sol formdan makine/ekipman ekleyerek çalışma saati, yağlama aralığı ve kritik yedek parça takibini başlatabilirsiniz.",
                                color = Color(0xFF9CA3AF),
                                fontSize = 11.5.sp
                            )
                        } else {
                            equipmentList.forEach { eq ->
                                val remaining = (eq.lastServiceHours + eq.greaseIntervalHours) - eq.operatingHours
                                val dueColor = if (remaining <= 0.0) KaplanErrorRed else if (remaining <= eq.greaseIntervalHours * 0.15) KaplanWarningAmber else KaplanSuccessGreen
                                val spareItems = MaintenanceSparePartsCodec.parse(eq.sparePartsCsv)
                                val linkedPlans = plansList.filter { it.equipmentId == eq.id || it.equipmentName.equals(eq.name, ignoreCase = true) }
                                val linkedOrders = workOrdersList.filter { it.equipmentId == eq.id || it.equipmentName.equals(eq.name, ignoreCase = true) }
                                val linkedFailures = linkedOrders.filter { it.reportType == "FAILURE_REPORT" }
                                val totalDownH = linkedFailures.sumOf { it.downtimeHours }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF17191F))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "[${eq.assetCode}] ${eq.name}",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp
                                            )
                                            Text(
                                                text = "${eq.location} • ${eq.modelSerial}",
                                                color = Color(0xFF9CA3AF),
                                                fontSize = 11.sp
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    maintenanceRepository?.deleteEquipment(ownerUid, eq.id)
                                                }
                                            },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Ekipmanı Sil",
                                                tint = KaplanErrorRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Saat: ${fmtMaint(eq.operatingHours, 0)} h | Kalan Bakım: ${fmtMaint(remaining, 0)} h • Yağ: ${eq.lubricantSpec}",
                                        color = dueColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Bakım Geçmişi: ${linkedPlans.size} Plan • ${linkedOrders.size} İş Emri (${linkedFailures.size} Arıza, ${fmtMaint(totalDownH, 1)} h duruş)",
                                        color = Color(0xFFD4D8DF),
                                        fontSize = 10.5.sp
                                    )

                                    if (spareItems.isNotEmpty()) {
                                        Text(
                                            text = "Yedek Parça Stok Takibi:",
                                            color = KaplanMetallicSilver,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        spareItems.forEachIndexed { idx, part ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFF23262E))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = part.displaySummary(),
                                                        color = if (part.isLowStock) KaplanWarningAmber else Color.White,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    if (part.isLowStock) {
                                                        Text(
                                                            text = "KRİTİK STOK (Min: ${part.minStockThreshold} ${part.unit})",
                                                            color = KaplanErrorRed,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        coroutineScope.launch {
                                                            maintenanceRepository?.adjustEquipmentSparePartStock(ownerUid, eq, idx, -1)
                                                        }
                                                    },
                                                    border = BorderStroke(1.dp, KaplanBorderGray),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                        .testTag("btn_maint_spare_dec_${eq.id}_$idx")
                                                ) {
                                                    Text("-1", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        coroutineScope.launch {
                                                            maintenanceRepository?.adjustEquipmentSparePartStock(ownerUid, eq, idx, +1)
                                                        }
                                                    },
                                                    border = BorderStroke(1.dp, KaplanSteelBorder),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                        .testTag("btn_maint_spare_inc_${eq.id}_$idx")
                                                ) {
                                                    Text("+1", color = KaplanMetallicSilver, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    maintenanceRepository?.saveEquipment(
                                                        ownerUid,
                                                        eq.copy(operatingHours = eq.operatingHours + 100.0)
                                                    )
                                                }
                                            },
                                            border = BorderStroke(1.dp, KaplanBorderGray),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("btn_maint_eq_add_100h_${eq.id}")
                                        ) {
                                            Text("+100 h Sayaç", color = KaplanMetallicSilver, fontSize = 11.sp)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    maintenanceRepository?.saveEquipment(
                                                        ownerUid,
                                                        eq.copy(lastServiceHours = eq.operatingHours)
                                                    )
                                                }
                                            },
                                            border = BorderStroke(1.dp, KaplanSuccessGreen),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("btn_maint_eq_serviced_${eq.id}")
                                        ) {
                                            Text("Bakım Yapıldı", color = KaplanSuccessGreen, fontSize = 11.sp)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            editingEquipId = eq.id
                                            assetCodeStr = eq.assetCode
                                            cardEquipNameStr = eq.name
                                            locationStr = eq.location
                                            modelSerialStr = eq.modelSerial
                                            cardHoursStr = fmtMaint(eq.operatingHours, 0)
                                            cardLastHoursStr = fmtMaint(eq.lastServiceHours, 0)
                                            cardLubricantStr = eq.lubricantSpec
                                            cardIntervalStr = fmtMaint(eq.greaseIntervalHours, 0)
                                            sparePartsItems = MaintenanceSparePartsCodec.parse(eq.sparePartsCsv)
                                            equipNotesStr = eq.notes
                                            equipNameStr = eq.name
                                            specStr = eq.lubricantSpec
                                            currentHoursStr = fmtMaint(eq.operatingHours, 0)
                                            lastServiceHoursStr = fmtMaint(eq.lastServiceHours, 0)
                                            recalculate()
                                        },
                                        border = BorderStroke(1.dp, KaplanBorderGray),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text("Forma & Yağlama Hesabına Yükle", color = Color.White, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    )
}
