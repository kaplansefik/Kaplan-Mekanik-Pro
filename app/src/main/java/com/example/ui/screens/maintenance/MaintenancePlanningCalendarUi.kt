package com.example.ui.screens.maintenance

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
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
import com.example.data.db.MaintenancePlanEntity
import com.example.data.db.MaintenanceWorkOrderEntity
import com.example.data.repository.MaintenanceRepository
import com.example.data.repository.NoteRepository
import com.example.domain.maintenance.MaintenanceNotificationHelper
import com.example.domain.maintenance.MaintenancePeriodType
import com.example.domain.maintenance.MaintenanceScheduleCalculator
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
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.TimeUnit

@Composable
fun MaintPlanningCalendarContent(
    maintenanceRepository: MaintenanceRepository?,
    ownerUid: String? = null,
    noteRepository: NoteRepository? = null,
    onAskKaplanAi: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var periodType by remember { mutableStateOf(MaintenancePeriodType.WEEKLY) }
    var planTitleStr by remember { mutableStateOf("Haftalık Rulman ve Kayış Kontrolü") }
    var selectedEquipId by remember { mutableLongStateOf(0L) }
    var equipNameStr by remember { mutableStateOf("Ana Fan / Pompa Grubu") }
    var intervalDaysStr by remember { mutableStateOf("7") }
    var intervalValidationError by remember { mutableStateOf<String?>(null) }
    var checklistRawStr by remember {
        mutableStateOf(
            MaintenanceRepository.serializeChecklist(
                MaintenanceRepository.defaultChecklistForPeriod(MaintenancePeriodType.WEEKLY)
            ).replace("[ ] ", "")
        )
    }
    var reminderEnabled by remember { mutableStateOf(true) }
    var hasNotifPermission by remember {
        mutableStateOf(MaintenanceNotificationHelper.hasNotificationPermission(context))
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || MaintenanceNotificationHelper.hasNotificationPermission(context)
        Toast.makeText(
            context,
            if (hasNotifPermission) "Bildirim izni etkinleştirildi" else "Bildirim izni verilmedi",
            Toast.LENGTH_SHORT
        ).show()
    }

    val plansFlow = remember(maintenanceRepository, ownerUid) {
        maintenanceRepository?.observePlans(ownerUid) ?: flowOf(emptyList())
    }
    val plans by plansFlow.collectAsState(initial = emptyList())

    val equipFlow = remember(maintenanceRepository, ownerUid) {
        maintenanceRepository?.observeEquipment(ownerUid) ?: flowOf(emptyList())
    }
    val equipmentList by equipFlow.collectAsState(initial = emptyList())

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                MaintenanceOptionRow(
                    title = "Bakım Periyodu",
                    options = MaintenancePeriodType.entries.map { it.name to it.labelTr },
                    selectedKey = periodType.name,
                    onSelect = { key ->
                        val next = MaintenancePeriodType.valueOf(key)
                        periodType = next
                        intervalDaysStr = next.defaultDays.toString()
                        intervalValidationError = null
                        planTitleStr = "${next.labelTr} — ${equipNameStr.ifBlank { "Ekipman" }}"
                        checklistRawStr = MaintenanceRepository.defaultChecklistForPeriod(next)
                            .joinToString("\n") { it.text }
                    },
                    testTagPrefix = "maint_plan_period"
                )
            }
            item {
                MaintenanceTextInputField(
                    value = planTitleStr,
                    onValueChange = { planTitleStr = it },
                    label = "Bakım Planı Başlığı",
                    unitSuffix = "",
                    testTag = "input_maint_plan_title"
                )
            }
            item {
                ResponsiveTwoColumnPair(
                    first = {
                        MaintenanceTextInputField(
                            value = equipNameStr,
                            onValueChange = { equipNameStr = it; selectedEquipId = 0L },
                            label = "Ekipman / Makine Adı",
                            unitSuffix = "",
                            testTag = "input_maint_plan_equip"
                        )
                    },
                    second = {
                        KaplanNumberField(
                            value = intervalDaysStr,
                            onValueChange = {
                                intervalDaysStr = it
                                intervalValidationError = null
                            },
                            label = "Tekrar Periyodu",
                            unitSuffix = "gün",
                            testTag = "input_maint_plan_days"
                        )
                    }
                )
            }
            if (intervalValidationError != null) {
                item {
                    MaintenanceHonestyBanner(
                        title = "Geçersiz Periyot Aralığı",
                        message = intervalValidationError!!,
                        accentColor = KaplanErrorRed,
                        testTag = "maint_plan_interval_error"
                    )
                }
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
                        testTagPrefix = "maint_plan_quick_eq"
                    )
                }
            }
            item {
                MaintenanceTextInputField(
                    value = checklistRawStr,
                    onValueChange = { checklistRawStr = it },
                    label = "Kontrol Listesi Maddeleri (Her satıra 1 madde)",
                    unitSuffix = "",
                    testTag = "input_maint_plan_checklist",
                    singleLine = false,
                    minLines = 4
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { reminderEnabled = !reminderEnabled },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        colors = CheckboxDefaults.colors(checkedColor = KaplanOrangePrimary)
                    )
                    Text(
                        text = "Android Bakım Hatırlatma Bildirimi Kur",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                    OutlinedButton(
                        onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        border = BorderStroke(1.dp, KaplanWarningAmber),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_maint_request_notif_perm")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Bildirim İzni İste",
                            tint = KaplanWarningAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bildirim İznini Etkinleştir (Android 13+)", color = Color.White, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
            item {
                KaplanOrangeActionButton(
                    text = "Bakım Planını Kaydet ve Takvime Ekle",
                    icon = Icons.Default.CalendarMonth,
                    onClick = {
                        if (maintenanceRepository == null) return@KaplanOrangeActionButton
                        if (planTitleStr.isBlank()) {
                            Toast.makeText(context, "Plan başlığı giriniz", Toast.LENGTH_SHORT).show()
                            return@KaplanOrangeActionButton
                        }
                        val days = MaintenanceScheduleCalculator.validateIntervalDays(intervalDaysStr)
                        if (days == null) {
                            intervalValidationError = "Tekrar periyodu 1 ile 3650 gün arasında pozitif tam sayı olmalıdır (0 veya negatif olamaz)."
                            Toast.makeText(context, "Geçerli gün sayısı giriniz (1–3650)", Toast.LENGTH_SHORT).show()
                            return@KaplanOrangeActionButton
                        }
                        intervalValidationError = null
                        val now = System.currentTimeMillis()
                        val sched = MaintenanceScheduleCalculator.computeNextDueTimestamp(
                            baseMillis = now,
                            periodType = periodType,
                            customIntervalDays = days
                        )
                        if (!sched.isValid) {
                            intervalValidationError = sched.errorMessageTr
                            return@KaplanOrangeActionButton
                        }
                        val dueAt = sched.nextDueTimestamp
                        val checklistItems = checklistRawStr.lines()
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .map { line -> com.example.data.repository.MaintenanceChecklistItem(line, false) }
                            .ifEmpty { MaintenanceRepository.defaultChecklistForPeriod(periodType) }
                        val notifId = 6100 + ((planTitleStr.hashCode() and 0x7FFF) % 3000)

                        coroutineScope.launch {
                            maintenanceRepository.savePlan(
                                ownerUid,
                                MaintenancePlanEntity(
                                    ownerUid = "",
                                    equipmentId = selectedEquipId,
                                    equipmentName = equipNameStr.ifBlank { "Genel Ekipman" },
                                    title = planTitleStr.trim(),
                                    periodType = periodType.name,
                                    intervalDays = days,
                                    nextDueTimestamp = dueAt,
                                    checklistSerialized = MaintenanceRepository.serializeChecklist(checklistItems),
                                    reminderEnabled = reminderEnabled,
                                    notificationId = notifId
                                )
                            )
                            if (reminderEnabled) {
                                MaintenanceNotificationHelper.schedulePlanReminder(
                                    context = context,
                                    notificationId = notifId,
                                    title = "Bakım Zamanı: ${planTitleStr.trim()}",
                                    body = "${equipNameStr.ifBlank { "Ekipman" }} için ${periodType.labelTr} kontrol listesi planlandı.",
                                    triggerAtMillis = dueAt
                                )
                            }
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, "Bakım planı ve hatırlatma kaydedildi", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_maint_save_plan")
                )

                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        val shown = MaintenanceNotificationHelper.showReminderNotification(
                            context = context,
                            notificationId = 6999,
                            title = "KAPLAN Bakım Hatırlatma Testi",
                            body = "${equipNameStr.ifBlank { "Ekipman" }} • ${planTitleStr.ifBlank { "Bakım Planı" }}"
                        )
                        Toast.makeText(
                            context,
                            if (shown) "Test bildirimi gönderildi" else "Bildirim izni bekleniyor",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    border = BorderStroke(1.dp, KaplanBorderGray),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_maint_test_notification")
                ) {
                    Text("Anlık Hatırlatma Bildirimi Gönder", color = KaplanMetallicSilver, fontSize = 12.sp)
                }
            }
        },
        rightContent = {
            item {
                KaplanMetallicCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("maint_plans_calendar_card")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Periyodik Bakım Takvimi ve Kontrol Listeleri (${plans.size})",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        if (plans.isEmpty()) {
                            Text(
                                text = "Henüz kayıtlı bakım planı bulunmuyor. Günlük, haftalık, aylık, yıllık veya çalışma saati bazlı plan ekleyebilirsiniz.",
                                color = Color(0xFF9CA3AF),
                                fontSize = 12.sp
                            )
                        } else {
                            val now = System.currentTimeMillis()
                            plans.forEach { plan ->
                                val dueEval = MaintenanceScheduleCalculator.evaluateDueStatus(plan.nextDueTimestamp, now)
                                val isOverdue = dueEval.isOverdue
                                val periodLabel = MaintenancePeriodType.entries.firstOrNull { it.name == plan.periodType }?.labelTr ?: plan.periodType
                                val items = MaintenanceRepository.parseChecklist(plan.checklistSerialized)
                                val checkedCount = items.count { it.checked }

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
                                                text = plan.title,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                            Text(
                                                text = "${plan.equipmentName} • $periodLabel (Her ${plan.intervalDays} gün)",
                                                color = KaplanMetallicSilver,
                                                fontSize = 11.sp
                                            )
                                            Text(
                                                text = "${dueEval.statusLabelTr} • ${formatMaintTimestamp(plan.nextDueTimestamp)}",
                                                color = if (isOverdue) KaplanErrorRed else KaplanSuccessGreen,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Kontrol Listesi: $checkedCount / ${items.size} madde tamamlandı",
                                                color = if (checkedCount == items.size && items.isNotEmpty()) KaplanSuccessGreen else KaplanWarningAmber,
                                                fontSize = 10.5.sp
                                            )
                                            plan.lastCompletedTimestamp?.let { lastTs ->
                                                Text(
                                                    text = "Son Tamamlanma: ${formatMaintTimestamp(lastTs)}",
                                                    color = Color(0xFF9CA3AF),
                                                    fontSize = 10.5.sp
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    MaintenanceNotificationHelper.cancelPlanReminder(context, plan.notificationId)
                                                    maintenanceRepository?.deletePlan(ownerUid, plan.id)
                                                }
                                            },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Planı Sil",
                                                tint = KaplanErrorRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    items.forEachIndexed { idx, item ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clickable {
                                                    coroutineScope.launch {
                                                        maintenanceRepository?.togglePlanChecklistItem(ownerUid, plan, idx)
                                                    }
                                                },
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = item.checked,
                                                onCheckedChange = {
                                                    coroutineScope.launch {
                                                        maintenanceRepository?.togglePlanChecklistItem(ownerUid, plan, idx)
                                                    }
                                                },
                                                colors = CheckboxDefaults.colors(checkedColor = KaplanSuccessGreen)
                                            )
                                            Text(
                                                text = item.text,
                                                color = if (item.checked) Color(0xFF9CA3AF) else Color.White,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                coroutineScope.launch {
                                                    val rolled = maintenanceRepository?.completePlanAndRollNextDue(ownerUid, plan)
                                                    if (rolled != null) {
                                                        // Record completed maintenance into history work orders
                                                        maintenanceRepository.saveWorkOrder(
                                                            ownerUid,
                                                            MaintenanceWorkOrderEntity(
                                                                ownerUid = "",
                                                                equipmentId = plan.equipmentId,
                                                                equipmentName = plan.equipmentName,
                                                                reportType = "PREVENTIVE_ORDER",
                                                                title = "Tamamlandı: ${plan.title}",
                                                                description = "Kontrol listesi maddeleri (${items.count { it.checked }}/${items.size} onaylı) tamamlandı.",
                                                                downtimeHours = 0.0,
                                                                priority = "MEDIUM",
                                                                status = "COMPLETED",
                                                                completedAt = System.currentTimeMillis()
                                                            )
                                                        )
                                                        if (rolled.reminderEnabled) {
                                                            MaintenanceNotificationHelper.schedulePlanReminder(
                                                                context = context,
                                                                notificationId = rolled.notificationId,
                                                                title = "Bakım Zamanı: ${rolled.title}",
                                                                body = "${rolled.equipmentName} sonraki periyodik bakım tarihi geldi.",
                                                                triggerAtMillis = rolled.nextDueTimestamp
                                                            )
                                                        }
                                                    }
                                                    withContext(Dispatchers.Main) {
                                                        Toast.makeText(context, "Bakım tamamlandı, takvim sonraki periyoda alındı", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = KaplanSuccessGreen),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("btn_maint_complete_plan_${plan.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircleOutline,
                                                contentDescription = "Bakımı Tamamla",
                                                tint = Color(0xFF060709),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Tamamla & İlerlet", color = Color(0xFF060709), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                PdfReportGenerator.generateAndShareReport(
                                                    context = context,
                                                    calculationTitle = "Bakım Kontrol Listesi — ${plan.title}",
                                                    category = "Periyodik Bakım Planlama",
                                                    inputs = listOf(
                                                        "Ekipman" to plan.equipmentName,
                                                        "Periyot" to "$periodLabel (${plan.intervalDays} gün)",
                                                        "Planlanan Tarih" to formatMaintTimestamp(plan.nextDueTimestamp)
                                                    ),
                                                    formulas = listOf("Periyodik Önleyici Bakım (PM) Kontrol Listesi"),
                                                    steps = items.mapIndexed { idx, it ->
                                                        "${idx + 1}. [${if (it.checked) "YAPILDI" else "BEKLİYOR"}] ${it.text}"
                                                    },
                                                    results = listOf(
                                                        "Tamamlanan Madde" to "${items.count { it.checked }} / ${items.size}"
                                                    ),
                                                    technicalNotes = "KAPLAN MEKANİK PRO Bakım Planlama ve Kontrol Listesi modülünden dışa aktarıldı."
                                                )
                                            },
                                            border = BorderStroke(1.dp, KaplanBorderGray),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PictureAsPdf,
                                                contentDescription = "Kontrol Listesi PDF",
                                                tint = KaplanMetallicSilver,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (noteRepository != null && plans.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    coroutineScope.launch {
                                        val now = System.currentTimeMillis()
                                        noteRepository.saveOrUpdateNote(
                                            id = null,
                                            noteUuid = UUID.randomUUID().toString(),
                                            title = "Bakım Takvimi Özeti (${plans.size} Plan)",
                                            content = plans.joinToString("\n") {
                                                "• ${it.title} (${it.equipmentName}) -> ${formatMaintTimestamp(it.nextDueTimestamp)}"
                                            },
                                            category = "Ölçüler ve Teknik Bilgiler",
                                            tagsCsv = "bakim,planlama",
                                            isPinned = false,
                                            createdAt = now,
                                            nowMillis = now
                                        )
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(context, "Takvim Not Defterim'e eklendi", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                border = BorderStroke(1.dp, KaplanBorderGray),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Bakım Takvimini Not Defterim'e Kaydet", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    )
}
