package com.example.ui.screens.maintenance

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.db.MaintenanceWorkOrderEntity
import com.example.data.repository.MaintenanceRepository
import com.example.data.repository.NoteRepository
import com.example.domain.maintenance.MaintenanceReportKind
import com.example.domain.maintenance.fmtMaint
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanOrangeActionButton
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
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaintReportsWorkOrdersContent(
    maintenanceRepository: MaintenanceRepository?,
    ownerUid: String? = null,
    noteRepository: NoteRepository? = null,
    onAskKaplanAi: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var reportType by remember { mutableStateOf("FAILURE_REPORT") }
    var priority by remember { mutableStateOf("HIGH") }
    var selectedEquipId by remember { mutableLongStateOf(0L) }
    var equipNameStr by remember { mutableStateOf("Ana Fan / Pompa Grubu") }
    var titleStr by remember { mutableStateOf("Tahrik Rulmanında Aşırı Isınma ve Titreşim") }
    var descStr by remember { mutableStateOf("Değişim ve kaplin hizalama planlandı.") }
    var downtimeStr by remember { mutableStateOf("2.5") }
    var assignedToStr by remember { mutableStateOf("Mekanik Bakım Ekibi") }
    var activeWoFilter by remember { mutableStateOf("ALL") }

    val ordersFlow = remember(maintenanceRepository, ownerUid) {
        maintenanceRepository?.observeWorkOrders(ownerUid) ?: flowOf(emptyList())
    }
    val workOrders by ordersFlow.collectAsState(initial = emptyList())

    val equipFlow = remember(maintenanceRepository, ownerUid) {
        maintenanceRepository?.observeEquipment(ownerUid) ?: flowOf(emptyList())
    }
    val equipmentList by equipFlow.collectAsState(initial = emptyList())

    val plansFlow = remember(maintenanceRepository, ownerUid) {
        maintenanceRepository?.observePlans(ownerUid) ?: flowOf(emptyList())
    }
    val plans by plansFlow.collectAsState(initial = emptyList())

    val measurementsFlow = remember(maintenanceRepository, ownerUid) {
        maintenanceRepository?.observeMeasurements(ownerUid) ?: flowOf(emptyList())
    }
    val measurements by measurementsFlow.collectAsState(initial = emptyList())

    fun exportReportByKind(kind: MaintenanceReportKind) {
        when (kind) {
            MaintenanceReportKind.FAILURE_REPORT -> {
                val failures = workOrders.filter { it.reportType == "FAILURE_REPORT" }
                val totalDowntime = failures.sumOf { it.downtimeHours }
                PdfReportGenerator.generateAndShareReport(
                    context = context,
                    calculationTitle = "Arıza Raporu Özeti",
                    category = "Bakım & Güvenilirlik",
                    inputs = listOf("Kayıtlı Arıza Sayısı" to "${failures.size}", "Ekipman Sayısı" to "${equipmentList.size}"),
                    formulas = listOf("Toplam Duruş = Σ Arıza Duruş Süreleri"),
                    steps = failures.take(15).mapIndexed { i, f ->
                        "${i + 1}. [${f.priority}] ${f.equipmentName}: ${f.title} (${fmtMaint(f.downtimeHours, 1)} h) [${f.status}]"
                    }.ifEmpty { listOf("Kayıtlı arıza raporu bulunmamaktadır.") },
                    results = listOf(
                        "Toplam Arıza Adedi" to "${failures.size}",
                        "Toplam Arıza Duruşu" to "${fmtMaint(totalDowntime, 2)} saat"
                    ),
                    technicalNotes = "KAPLAN MEKANİK PRO Arıza Raporlama modülü tarafından oluşturuldu."
                )
            }
            MaintenanceReportKind.PREVENTIVE_WORK_ORDER, MaintenanceReportKind.PREDICTIVE_WORK_ORDER -> {
                PdfReportGenerator.generateAndShareReport(
                    context = context,
                    calculationTitle = "Bakım İş Emirleri Raporu",
                    category = "İş Emirleri",
                    inputs = listOf(
                        "Toplam İş Emri" to "${workOrders.size}",
                        "Açık İş Emri" to "${workOrders.count { it.status != "COMPLETED" }}"
                    ),
                    formulas = listOf("Bakım İş Emri Takibi & Önceliklendirme"),
                    steps = workOrders.take(15).mapIndexed { i, o ->
                        "${i + 1}. [${o.reportType}/${o.priority}] ${o.equipmentName} — ${o.title} (${o.status})"
                    }.ifEmpty { listOf("Henüz oluşturulmuş iş emri bulunmamaktadır.") },
                    results = listOf(
                        "Tamamlanan" to "${workOrders.count { it.status == "COMPLETED" }}",
                        "Açık / Devam Eden" to "${workOrders.count { it.status != "COMPLETED" }}"
                    ),
                    technicalNotes = "KAPLAN MEKANİK PRO Bakım İş Emri Yönetimi çıktısı."
                )
            }
            MaintenanceReportKind.CHECKLIST_REPORT -> {
                val steps = plans.flatMap { p ->
                    val items = MaintenanceRepository.parseChecklist(p.checklistSerialized)
                    listOf("PLAN: ${p.title} (${p.equipmentName})") + items.map { "  [${if (it.checked) "x" else " "}] ${it.text}" }
                }.ifEmpty { listOf("Kayıtlı kontrol listesi planı bulunmamaktadır.") }
                PdfReportGenerator.generateAndShareReport(
                    context = context,
                    calculationTitle = "Bakım Kontrol Listesi Raporu",
                    category = "Periyodik Bakım",
                    inputs = listOf("Aktif Plan Sayısı" to "${plans.size}"),
                    formulas = listOf("Periyodik Bakım Kontrol Listesi Doğrulaması"),
                    steps = steps.take(25),
                    results = listOf("Toplam Plan" to "${plans.size}"),
                    technicalNotes = "Kontrol listesi durumu kullanıcı kayıtlarından üretildi."
                )
            }
            MaintenanceReportKind.EQUIPMENT_HISTORY -> {
                val steps = buildList {
                    equipmentList.forEach { eq ->
                        add("EKİPMAN [${eq.assetCode}] ${eq.name} (${eq.location}) — ${fmtMaint(eq.operatingHours, 0)} h, Yağ: ${eq.lubricantSpec}")
                    }
                    workOrders.take(10).forEach { o ->
                        add("İŞ EMRİ: ${o.equipmentName} — ${o.title} (${o.status})")
                    }
                    measurements.take(10).forEach { m ->
                        add("ÖLÇÜM: ${m.equipmentName} ${fmtMaint(m.primaryValue, 2)} ${m.unit} (${m.zoneOrStatus})")
                    }
                }.ifEmpty { listOf("Henüz ekipman geçmişi kaydı bulunmamaktadır.") }
                PdfReportGenerator.generateAndShareReport(
                    context = context,
                    calculationTitle = "Ekipman Bakım Geçmişi Raporu",
                    category = "Ekipman & Varlık Yönetimi",
                    inputs = listOf(
                        "Ekipman Kartları" to "${equipmentList.size}",
                        "İş Emirleri" to "${workOrders.size}",
                        "Ölçüm Kayıtları" to "${measurements.size}"
                    ),
                    formulas = listOf("Varlık Yaşam Döngüsü, Yağlama ve İş Emri Geçmişi"),
                    steps = steps.take(25),
                    results = listOf("Toplam Duruş Kaydı" to "${fmtMaint(workOrders.sumOf { it.downtimeHours }, 1)} saat"),
                    technicalNotes = "KAPLAN MEKANİK PRO Ekipman Geçmişi Raporu."
                )
            }
            MaintenanceReportKind.MTBF_MTTR_REPORT -> {
                val failures = workOrders.filter { it.reportType == "FAILURE_REPORT" }
                val totalRepairH = failures.sumOf { it.downtimeHours }
                val totalOpH = equipmentList.sumOf { it.operatingHours }.coerceAtLeast(totalRepairH)
                val mttrText = if (failures.isNotEmpty()) "${fmtMaint(totalRepairH / failures.size, 2)} saat" else "Arıza kaydı yok"
                val mtbfText = if (failures.isNotEmpty() && totalOpH > 0.0) "${fmtMaint(totalOpH / failures.size, 1)} saat" else "Arıza/Çalışma saati gerekli"
                PdfReportGenerator.generateAndShareReport(
                    context = context,
                    calculationTitle = "MTBF & MTTR Güvenilirlik Özet Raporu",
                    category = "Güvenilirlik Raporu",
                    inputs = listOf(
                        "Ekipman Toplam Saat" to "${fmtMaint(totalOpH, 1)} saat",
                        "Arıza Raporu Adedi" to "${failures.size}",
                        "Toplam Onarım/Duruş" to "${fmtMaint(totalRepairH, 2)} saat"
                    ),
                    formulas = listOf("MTBF = Σ T_op / N_arıza", "MTTR = Σ T_onarım / N_arıza"),
                    steps = failures.take(12).mapIndexed { i, f -> "${i + 1}. ${f.equipmentName}: ${f.title} (${fmtMaint(f.downtimeHours, 2)} h)" },
                    results = listOf("Hesaplanan MTBF" to mtbfText, "Hesaplanan MTTR" to mttrText),
                    technicalNotes = "Kayıtlı ekipman çalışma saatleri ve arıza iş emirleri üzerinden derlenmiştir."
                )
            }
            MaintenanceReportKind.OEE_REPORT -> {
                val oeeLogs = measurements.filter { it.measurementType == "OEE_SHIFT" }
                val avgOee = if (oeeLogs.isNotEmpty()) oeeLogs.map { it.primaryValue }.average() else null
                PdfReportGenerator.generateAndShareReport(
                    context = context,
                    calculationTitle = "OEE Üretim ve Vardiya Performans Raporu",
                    category = "OEE Raporu",
                    inputs = listOf("Kayıtlı Vardiya Sayısı" to "${oeeLogs.size}"),
                    formulas = listOf("OEE = Kullanılabilirlik × Performans × Kalite (ISO 22400-2)"),
                    steps = oeeLogs.take(15).mapIndexed { i, log ->
                        "${i + 1}. ${log.equipmentName}: OEE=%${fmtMaint(log.primaryValue, 1)} | ${log.notes}"
                    }.ifEmpty { listOf("Henüz MTBF/OEE modülünden kaydedilmiş vardiya OEE ölçümü yok.") },
                    results = listOf(
                        "Ortalama Vardiya OEE" to (avgOee?.let { "%${fmtMaint(it, 2)}" } ?: "Kayıt yok")
                    ),
                    technicalNotes = "Kayıtlı vardiya OEE ölçümlerinden oluşturulmuştur."
                )
            }
        }
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                MaintenanceOptionRow(
                    title = "Kayıt / Rapor Türü",
                    options = listOf(
                        "FAILURE_REPORT" to "Arıza Raporu",
                        "PREVENTIVE_ORDER" to "Önleyici İş Emri",
                        "PREDICTIVE_ORDER" to "Kestirimci İş Emri"
                    ),
                    selectedKey = reportType,
                    onSelect = { reportType = it },
                    testTagPrefix = "maint_wo_type"
                )
            }
            item {
                MaintenanceOptionRow(
                    title = "Öncelik Seviyesi",
                    options = listOf(
                        "LOW" to "Düşük",
                        "MEDIUM" to "Orta",
                        "HIGH" to "Yüksek",
                        "CRITICAL" to "Kritik"
                    ),
                    selectedKey = priority,
                    onSelect = { priority = it },
                    testTagPrefix = "maint_wo_prio"
                )
            }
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
                            }
                        },
                        testTagPrefix = "maint_wo_quick_eq"
                    )
                }
            }
            item {
                MaintenanceTextInputField(
                    value = equipNameStr,
                    onValueChange = { equipNameStr = it; selectedEquipId = 0L },
                    label = "İlgili Ekipman / Makine",
                    unitSuffix = "",
                    testTag = "input_maint_wo_equip"
                )
            }
            item {
                MaintenanceTextInputField(
                    value = titleStr,
                    onValueChange = { titleStr = it },
                    label = "İş Emri / Arıza Başlığı",
                    unitSuffix = "",
                    testTag = "input_maint_wo_title"
                )
            }
            item {
                MaintenanceTextInputField(
                    value = descStr,
                    onValueChange = { descStr = it },
                    label = "Kök Neden / Yapılacak İşlem Açıklaması",
                    unitSuffix = "",
                    testTag = "input_maint_wo_desc",
                    singleLine = false,
                    minLines = 3
                )
            }
            item {
                ResponsiveTwoColumnPair(
                    first = {
                        KaplanNumberField(
                            value = downtimeStr,
                            onValueChange = { downtimeStr = it },
                            label = "Duruş / Onarım Süresi",
                            unitSuffix = "saat",
                            testTag = "input_maint_wo_downtime"
                        )
                    },
                    second = {
                        MaintenanceTextInputField(
                            value = assignedToStr,
                            onValueChange = { assignedToStr = it },
                            label = "Sorumlu / Ekip",
                            unitSuffix = "",
                            testTag = "input_maint_wo_assigned"
                        )
                    }
                )
            }
            item {
                Spacer(modifier = Modifier.height(6.dp))
                KaplanOrangeActionButton(
                    text = "İş Emri / Arıza Kaydı Oluştur",
                    icon = Icons.Default.Assignment,
                    onClick = {
                        if (maintenanceRepository == null) return@KaplanOrangeActionButton
                        if (titleStr.isBlank()) {
                            Toast.makeText(context, "Başlık boş olamaz", Toast.LENGTH_SHORT).show()
                            return@KaplanOrangeActionButton
                        }
                        coroutineScope.launch {
                            maintenanceRepository.saveWorkOrder(
                                ownerUid,
                                MaintenanceWorkOrderEntity(
                                    ownerUid = "",
                                    equipmentId = selectedEquipId,
                                    equipmentName = equipNameStr.ifBlank { "Genel Ekipman" },
                                    reportType = reportType,
                                    title = titleStr.trim(),
                                    description = descStr.trim(),
                                    downtimeHours = parseMaintDouble(downtimeStr, 0.0).coerceAtLeast(0.0),
                                    priority = priority,
                                    status = "OPEN",
                                    assignedTo = assignedToStr.trim()
                                )
                            )
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, "İş emri / Arıza kaydı oluşturuldu", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_maint_create_work_order")
                )
            }
        },
        rightContent = {
            item {
                KaplanMetallicCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("maint_pdf_reports_hub_card")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Bakım Raporları ve Tek Dokunuş PDF Dışa Aktarma",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Arıza, iş emri, kontrol listesi, ekipman geçmişi, MTBF/MTTR ve OEE raporlarını A4 PDF olarak üretip paylaşabilirsiniz.",
                            color = Color(0xFF9CA3AF),
                            fontSize = 11.5.sp
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                MaintenanceReportKind.FAILURE_REPORT to "Arıza Raporu PDF",
                                MaintenanceReportKind.PREVENTIVE_WORK_ORDER to "Bakım İş Emri PDF",
                                MaintenanceReportKind.CHECKLIST_REPORT to "Kontrol Listesi PDF",
                                MaintenanceReportKind.EQUIPMENT_HISTORY to "Ekipman Geçmişi PDF",
                                MaintenanceReportKind.MTBF_MTTR_REPORT to "MTBF & MTTR PDF",
                                MaintenanceReportKind.OEE_REPORT to "OEE Raporu PDF"
                            ).forEach { (kind, label) ->
                                OutlinedButton(
                                    onClick = { exportReportByKind(kind) },
                                    border = BorderStroke(1.dp, KaplanBorderGray),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_maint_pdf_${kind.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = label,
                                        tint = KaplanMetallicSilver,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(label, color = Color.White, fontSize = 11.5.sp)
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (noteRepository != null) {
                                OutlinedButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            val now = System.currentTimeMillis()
                                            noteRepository.saveOrUpdateNote(
                                                id = null,
                                                noteUuid = UUID.randomUUID().toString(),
                                                title = "Bakım İş Emirleri Özeti (${workOrders.size} Kayıt)",
                                                content = workOrders.joinToString("\n") {
                                                    "• [${it.status}] ${it.equipmentName}: ${it.title} (${fmtMaint(it.downtimeHours, 1)} h)"
                                                }.ifBlank { "Henüz kayıtlı iş emri yok." },
                                                category = "Ölçüler ve Teknik Bilgiler",
                                                tagsCsv = "bakim,is_emri",
                                                isPinned = false,
                                                createdAt = now,
                                                nowMillis = now
                                            )
                                            withContext(Dispatchers.Main) {
                                                Toast.makeText(context, "Not Defterim'e eklendi", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    border = BorderStroke(1.dp, KaplanBorderGray),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_maint_wo_save_note")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EditNote,
                                        contentDescription = "Not Defterim",
                                        tint = KaplanWarningAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Özeti Not Defterim'e Ekle", color = Color.White, fontSize = 11.5.sp)
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    val openCount = workOrders.count { it.status != "COMPLETED" }
                                    val totalDown = workOrders.sumOf { it.downtimeHours }
                                    onAskKaplanAi(
                                        "KAPLAN MEKANİK PRO Bakım yönetimi özetimi yorumlar mısın? Toplam ${workOrders.size} iş emri ($openCount açık), toplam arıza/bakım duruşu ${fmtMaint(totalDown, 1)} saat, ${equipmentList.size} kayıtlı ekipman var. Önceliklendirme ve kök neden analizi (RCA) adımlarını öner."
                                    )
                                },
                                border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btn_maint_wo_ask_ai")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Psychology,
                                    contentDescription = "KAPLAN AI",
                                    tint = Color(0xFFC084FC),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Bakım Özeti için AI Desteği", color = Color.White, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(10.dp))
                KaplanMetallicCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("maint_work_orders_list_card")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "İş Emirleri ve Arıza Geçmişi (${workOrders.size})",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        val openCount = workOrders.count { it.status == "OPEN" }
                        val inProgressCount = workOrders.count { it.status == "IN_PROGRESS" }
                        val doneCount = workOrders.count { it.status == "COMPLETED" }
                        val failureOrders = workOrders.filter { it.reportType == "FAILURE_REPORT" }
                        val totalFailureDownH = failureOrders.sumOf { it.downtimeHours }
                        val avgMttrText = if (failureOrders.isNotEmpty()) "${fmtMaint(totalFailureDownH / failureOrders.size, 2)} h" else "—"
                        Text(
                            text = "Açık: $openCount • İşlemde: $inProgressCount • Tamamlanan: $doneCount | Arıza: ${failureOrders.size} (${fmtMaint(totalFailureDownH, 1)} h, Ort. MTTR: $avgMttrText)",
                            color = KaplanMetallicSilver,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("maint_wo_kpi_summary")
                        )
                        MaintenanceOptionRow(
                            title = "İş Emri Filtresi",
                            options = listOf(
                                "ALL" to "Tümü",
                                "OPEN" to "Açık",
                                "IN_PROGRESS" to "İşlemde",
                                "COMPLETED" to "Tamamlandı",
                                "FAILURE_REPORT" to "Arızalar"
                            ),
                            selectedKey = activeWoFilter,
                            onSelect = { activeWoFilter = it },
                            testTagPrefix = "maint_wo_filter"
                        )
                        val filteredOrders = remember(workOrders, activeWoFilter) {
                            when (activeWoFilter) {
                                "ALL" -> workOrders
                                "FAILURE_REPORT" -> workOrders.filter { it.reportType == "FAILURE_REPORT" }
                                else -> workOrders.filter { it.status == activeWoFilter }
                            }
                        }
                        if (filteredOrders.isEmpty()) {
                            Text(
                                text = "Seçili filtreye uygun iş emri veya arıza kaydı yok.",
                                color = Color(0xFF9CA3AF),
                                fontSize = 12.sp
                            )
                        } else {
                            filteredOrders.forEach { order ->
                                val completed = order.status == "COMPLETED"
                                val inProgress = order.status == "IN_PROGRESS"
                                val statusLabel = when (order.status) {
                                    "COMPLETED" -> "TAMAMLANDI"
                                    "IN_PROGRESS" -> "İŞLEMDE"
                                    else -> "AÇIK"
                                }
                                val statusColor = when (order.status) {
                                    "COMPLETED" -> KaplanSuccessGreen
                                    "IN_PROGRESS" -> KaplanOrangePrimary
                                    else -> KaplanWarningAmber
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF17191F))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "[${order.priority}] ${order.title}",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp
                                            )
                                            Text(
                                                text = "${order.equipmentName} • Duruş: ${fmtMaint(order.downtimeHours, 1)} h • ${order.assignedTo}",
                                                color = KaplanMetallicSilver,
                                                fontSize = 11.sp
                                            )
                                            Text(
                                                text = "$statusLabel • ${formatMaintTimestamp(order.createdAt)}",
                                                color = statusColor,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    maintenanceRepository?.deleteWorkOrder(ownerUid, order.id)
                                                }
                                            },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "İş Emrini Sil",
                                                tint = KaplanErrorRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (order.description.isNotBlank()) {
                                        Text(text = order.description, color = Color(0xFFD4D8DF), fontSize = 11.5.sp)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (!completed && !inProgress) {
                                            OutlinedButton(
                                                onClick = {
                                                    coroutineScope.launch {
                                                        maintenanceRepository?.saveWorkOrder(
                                                            ownerUid,
                                                            order.copy(status = "IN_PROGRESS")
                                                        )
                                                    }
                                                },
                                                border = BorderStroke(1.dp, KaplanSteelBorder),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("btn_maint_wo_start_${order.id}")
                                            ) {
                                                Text("İşleme Al", color = KaplanMetallicSilver, fontSize = 11.sp)
                                            }
                                        }
                                        if (!completed) {
                                            Button(
                                                onClick = {
                                                    coroutineScope.launch {
                                                        maintenanceRepository?.markWorkOrderCompleted(ownerUid, order)
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = KaplanSuccessGreen),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("btn_maint_wo_complete_${order.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircleOutline,
                                                    contentDescription = "Tamamla",
                                                    tint = Color(0xFF060709),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Tamamlandı İşaretle", color = Color(0xFF060709), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                PdfReportGenerator.generateAndShareReport(
                                                    context = context,
                                                    calculationTitle = "İş Emri — ${order.title}",
                                                    category = order.reportType,
                                                    inputs = listOf(
                                                        "Ekipman" to order.equipmentName,
                                                        "Öncelik" to order.priority,
                                                        "Sorumlu" to order.assignedTo
                                                    ),
                                                    formulas = listOf("Kayıtlı İş Emri / Arıza Raporu"),
                                                    steps = listOf(order.description.ifBlank { "Açıklama girilmedi." }),
                                                    results = listOf(
                                                        "Durum" to order.status,
                                                        "Duruş Süresi" to "${fmtMaint(order.downtimeHours, 1)} saat"
                                                    ),
                                                    technicalNotes = "Oluşturma: ${formatMaintTimestamp(order.createdAt)}"
                                                )
                                            },
                                            border = BorderStroke(1.dp, KaplanBorderGray),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PictureAsPdf,
                                                contentDescription = "PDF Dışa Aktar",
                                                tint = KaplanMetallicSilver,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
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
