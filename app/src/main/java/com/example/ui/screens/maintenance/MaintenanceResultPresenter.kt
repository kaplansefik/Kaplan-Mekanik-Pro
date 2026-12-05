package com.example.ui.screens.maintenance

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.repository.NoteRepository
import com.example.domain.maintenance.MaintenanceCalculationResult
import com.example.domain.platform.TechnicalStandardsRegistry
import androidx.compose.foundation.border
import com.example.ui.components.DisclaimerCard
import com.example.ui.components.FormulaExplanationCard
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.ResultCard
import com.example.ui.components.StandardReferenceCard
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangeGlow
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSteelBorder
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import com.example.ui.theme.KaplanWarningOrange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun MaintenanceOptionRow(
    title: String,
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    testTagPrefix: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(text = title, color = KaplanMetallicSilver, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (key, label) ->
                val isSelected = key == selectedKey
                val shape = RoundedCornerShape(9.dp)
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(shape)
                        .background(if (isSelected) KaplanOrangePrimary else Color(0xFF17191F))
                        .border(
                            width = if (isSelected) 1.3.dp else 1.dp,
                            color = if (isSelected) KaplanOrangeGlow else KaplanSteelBorder,
                            shape = shape
                        )
                        .clickable { onSelect(key) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("${testTagPrefix}_$key"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color(0xFF060709) else KaplanMetallicSilver,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun MaintenanceCalculateButton(
    isDirty: Boolean,
    label: String = "Hesapla",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(10.dp))
        KaplanOrangeActionButton(
            text = if (isDirty) "Değişiklikleri $label" else label,
            icon = Icons.Default.Calculate,
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("btn_maint_calculate")
        )
        if (isDirty) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Girdi değiştirildi — güncel sonuç için Hesapla butonuna dokunun.",
                color = KaplanWarningAmber,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun MaintenanceHonestyBanner(
    title: String,
    message: String,
    accentColor: Color = KaplanWarningAmber,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(accentColor.copy(alpha = 0.14f))
            .padding(10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = message,
                color = Color(0xFFE5E7EB),
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaintenanceResultPane(
    result: MaintenanceCalculationResult,
    repository: CalculationRepository,
    noteRepository: NoteRepository? = null,
    isSaved: Boolean,
    onSavedStateChange: (Boolean) -> Unit,
    onOpenUnitConverter: () -> Unit = {},
    onAskKaplanAi: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val standards = remember(result.standardReferences) {
        result.standardReferences.mapNotNull { TechnicalStandardsRegistry.findById(it) }
    }

    if (!result.isValid) {
        KaplanMetallicCard(
            accentColor = KaplanErrorRed,
            cornerRadius = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("maint_validation_error_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = "Girdi Hatası",
                        tint = KaplanErrorRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Geçersiz veya Eksik Girdi",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    )
                }
                result.validationErrors.forEach { err ->
                    Text(text = "• $err", color = Color(0xFFFCA5A5), fontSize = 12.5.sp, lineHeight = 17.sp)
                }
                result.assumptionsAndWarnings.forEach { warn ->
                    Text(text = warn, color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        standards.forEach { std ->
            StandardReferenceCard(standard = std)
            Spacer(modifier = Modifier.height(8.dp))
        }
        DisclaimerCard()
        return
    }

    val inputPairs = remember(result) { result.inputs.map { it.labelTr to it.formattedWithUnit() } }
    val resultPairs = remember(result) { result.results.map { it.labelTr to it.formattedWithUnit() } }
    val allDisplayItems = remember(inputPairs, resultPairs) {
        resultPairs + listOf("--- GİRDİ ÖZETİ ---" to "") + inputPairs
    }

    val calcEntity = remember(result) {
        CalculationEntity(
            title = result.titleTr,
            category = result.calculationCategoryTr,
            inputSummary = result.inputs.joinToString(", ") { "${it.labelTr}: ${it.formattedWithUnit()}" },
            resultSummary = "${result.primaryLabel}: ${result.primaryValue} ${result.primaryUnit}".trim(),
            formulaUsed = result.formulas.joinToString(" | ") { "${it.nameTr}: ${it.equation}" },
            calculationSteps = result.steps.joinToString("\n")
        )
    }

    result.zoneStatusLabelTr?.let { status ->
        val zoneColor = when {
            status.contains("KRİTİK", ignoreCase = true) ||
                status.contains("Tehlikeli", ignoreCase = true) ||
                status.contains("SÜRESİ DOLDU", ignoreCase = true) ||
                status.contains("Düşük Verim", ignoreCase = true) -> KaplanErrorRed
            status.contains("Bölge C", ignoreCase = true) ||
                status.contains("UYARI", ignoreCase = true) ||
                status.contains("YAKLAŞIYOR", ignoreCase = true) ||
                status.contains("Gerekli", ignoreCase = true) -> KaplanWarningOrange
            else -> KaplanSuccessGreen
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(zoneColor.copy(alpha = 0.14f))
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("maint_zone_status_badge"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Verified,
                contentDescription = status,
                tint = zoneColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Durum / Bölge: $status",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    result.safetyOrHonestyNoticeTr?.let { notice ->
        MaintenanceHonestyBanner(
            title = "Sensör ve Veri Şeffaflık Bildirimi",
            message = notice,
            accentColor = KaplanWarningAmber,
            testTag = "maint_result_honesty_banner"
        )
        Spacer(modifier = Modifier.height(8.dp))
    }

    ResultCard(
        title = result.titleTr,
        primaryResultLabel = result.primaryLabel,
        primaryResultValue = "${result.primaryValue} ${result.primaryUnit}".trim(),
        items = allDisplayItems,
        formulaSteps = buildString {
            result.formulas.forEach { f -> appendLine("${f.nameTr}: ${f.equation}") }
            if (result.steps.isNotEmpty()) {
                appendLine()
                result.steps.forEach { appendLine(it) }
            }
            if (result.technicalExplanationTr.isNotBlank()) {
                appendLine()
                appendLine("Teknik Açıklama: ${result.technicalExplanationTr}")
            }
        }.trim(),
        isSaved = isSaved,
        favoriteCategory = result.moduleKey,
        favoriteCalculation = calcEntity,
        onSaveToHistory = {
            coroutineScope.launch {
                repository.save(calcEntity)
                withContext(Dispatchers.Main) {
                    onSavedStateChange(true)
                    Toast.makeText(context, "Hesaplama geçmişe kaydedildi", Toast.LENGTH_SHORT).show()
                }
            }
        },
        onGeneratePdf = {
            result.toUnifiedReport().exportPdf(context, share = true)
        }
    )

    Spacer(modifier = Modifier.height(8.dp))
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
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
                            title = result.toNoteTitle(),
                            content = result.toNoteBody(),
                            category = "Ölçüler ve Teknik Bilgiler",
                            tagsCsv = "bakim,${result.moduleKey}",
                            isPinned = false,
                            createdAt = now,
                            nowMillis = now
                        )
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Not Defterim'e kaydedildi", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                border = BorderStroke(1.dp, KaplanBorderGray),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_maint_save_note")
            ) {
                Icon(
                    imageVector = Icons.Default.EditNote,
                    contentDescription = "Not Defterim'e Ekle",
                    tint = KaplanWarningAmber,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Not Defterim'e Ekle", color = Color.White, fontSize = 12.sp)
            }
        }

        OutlinedButton(
            onClick = { onAskKaplanAi(result.toKaplanAiPrompt()) },
            border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.6f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("btn_maint_ask_ai")
        ) {
            Icon(
                imageVector = Icons.Default.Psychology,
                contentDescription = "KAPLAN AI Teknik Destek",
                tint = Color(0xFFC084FC),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("KAPLAN AI'ya Sor", color = Color.White, fontSize = 12.sp)
        }

        OutlinedButton(
            onClick = onOpenUnitConverter,
            border = BorderStroke(1.dp, KaplanBorderGray),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("btn_maint_unit_converter")
        ) {
            Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = "Birim Dönüştürücü",
                tint = KaplanMetallicSilver,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Birim Dönüştürücü", color = Color.White, fontSize = 12.sp)
        }
    }

    Spacer(modifier = Modifier.height(8.dp))
    FormulaExplanationCard(formulas = result.formulas)

    if (result.assumptionsAndWarnings.isNotEmpty() || result.technicalExplanationTr.isNotBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
            border = BorderStroke(1.dp, KaplanBorderGray),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("maint_assumptions_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = "Varsayımlar ve Uyarılar",
                        tint = KaplanWarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Teknik Açıklama, Varsayımlar ve Uyarılar",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                if (result.technicalExplanationTr.isNotBlank()) {
                    Text(
                        text = result.technicalExplanationTr,
                        color = KaplanMetallicSilver,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
                result.assumptionsAndWarnings.forEach { warn ->
                    Text(
                        text = "• $warn",
                        color = Color(0xFFD4D8DF),
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }

    if (standards.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        standards.forEach { std ->
            StandardReferenceCard(standard = std)
            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    Spacer(modifier = Modifier.height(4.dp))
    DisclaimerCard()
}

internal fun parseMaintDouble(raw: String, fallback: Double = -1.0): Double =
    raw.trim().replace(',', '.').toDoubleOrNull() ?: fallback

internal fun parseMaintDoubleOrNull(raw: String): Double? =
    raw.trim().takeIf { it.isNotEmpty() }?.replace(',', '.')?.toDoubleOrNull()

internal fun formatMaintTimestamp(timestampMillis: Long): String {
    val fmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
    return fmt.format(Date(timestampMillis))
}

@Composable
internal fun MaintenanceTextInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    unitSuffix: String,
    testTag: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    Column(modifier = modifier.padding(vertical = 4.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(text = label, fontSize = 12.sp, maxLines = 2) },
            trailingIcon = if (unitSuffix.isNotBlank()) {
                {
                    Text(
                        text = unitSuffix,
                        color = KaplanMetallicSilver,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            } else null,
            singleLine = singleLine,
            minLines = minLines,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = KaplanDarkSurface,
                unfocusedContainerColor = KaplanDarkSurface,
                focusedBorderColor = KaplanOrangePrimary,
                unfocusedBorderColor = KaplanBorderGray,
                focusedLabelColor = KaplanOrangePrimary,
                unfocusedLabelColor = Color(0xFF9CA3AF),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}
