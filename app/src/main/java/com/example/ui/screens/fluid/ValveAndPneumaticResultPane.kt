package com.example.ui.screens.fluid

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
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import com.example.domain.fluid.PneumaticCylinderBreakdown
import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringParameterValue
import com.example.domain.platform.TechnicalStandardsRegistry
import com.example.domain.platform.UnifiedEngineeringReport
import androidx.compose.foundation.border
import com.example.ui.components.DisclaimerCard
import com.example.ui.components.FormulaExplanationCard
import com.example.ui.components.KaplanMetallicCard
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
import java.util.Locale
import java.util.UUID

@Composable
internal fun FluidOptionChipRow(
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FluidStructuredResultPane(
    isValid: Boolean,
    titleTr: String,
    categoryTr: String,
    primaryLabel: String,
    primaryValue: String,
    primaryUnit: String,
    statusBadgeTr: String,
    honestyNoticeTr: String,
    inputs: List<EngineeringParameterValue>,
    results: List<EngineeringParameterValue>,
    formulas: List<EngineeringFormulaInfo>,
    steps: List<String>,
    assumptionsAndWarnings: List<String>,
    validationErrors: List<String>,
    standardReferenceIds: List<String>,
    cylinderBreakdowns: List<PneumaticCylinderBreakdown> = emptyList(),
    unifiedReportProvider: () -> UnifiedEngineeringReport,
    repository: CalculationRepository,
    noteRepository: NoteRepository? = null,
    isSaved: Boolean,
    onSavedStateChange: (Boolean) -> Unit,
    onOpenUnitConverter: () -> Unit,
    onAskKaplanAi: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val standards = remember(standardReferenceIds) {
        standardReferenceIds.mapNotNull { TechnicalStandardsRegistry.findById(it) }
    }

    if (!isValid) {
        KaplanMetallicCard(
            accentColor = KaplanErrorRed,
            cornerRadius = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fluid_validation_error_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = "Geçersiz Girdi",
                        tint = KaplanErrorRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = primaryValue.ifBlank { "Geçersiz veya Eksik Girdi" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    )
                }
                validationErrors.forEach { err ->
                    Text(text = "• $err", color = Color(0xFFFCA5A5), fontSize = 12.5.sp, lineHeight = 17.sp)
                }
                if (honestyNoticeTr.isNotBlank()) {
                    Text(text = honestyNoticeTr, color = Color(0xFFD4D8DF), fontSize = 11.5.sp, lineHeight = 16.sp)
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

    val badgeColor = when {
        statusBadgeTr.contains("KRİTİK", ignoreCase = true) -> KaplanWarningOrange
        statusBadgeTr.contains("DOĞRULANMIŞ", ignoreCase = true) -> KaplanSuccessGreen
        else -> KaplanWarningAmber
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(badgeColor.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("fluid_status_badge"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Verified,
            contentDescription = statusBadgeTr,
            tint = badgeColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Durum: $statusBadgeTr",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    if (honestyNoticeTr.isNotBlank()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(KaplanWarningAmber.copy(alpha = 0.14f))
                .padding(10.dp)
                .testTag("fluid_honesty_banner"),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Mühendislik Doğrulama Uyarısı",
                tint = KaplanWarningAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Ön Boyutlandırma ve Katalog Sınırı",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = honestyNoticeTr,
                    color = Color(0xFFE5E7EB),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    // Separate Inputs Summary Card (Prompt Requirement: inputs, formulas & results shown separately)
    if (inputs.isNotEmpty()) {
        KaplanMetallicCard(
            accentColor = KaplanMetallicSilver,
            cornerRadius = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fluid_inputs_summary_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Girilen Parametreler",
                    color = KaplanMetallicSilver,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
                inputs.forEach { param ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = param.labelTr,
                            color = Color(0xFF9CA3AF),
                            fontSize = 11.5.sp,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Text(
                            text = param.formattedWithUnit(),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    if (cylinderBreakdowns.isNotEmpty()) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
            border = BorderStroke(1.dp, KaplanBorderGray),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pneumatic_breakdown_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Silindir Bazlı Hava Tüketimi Dökümü (${cylinderBreakdowns.size} Grup)",
                    color = KaplanMetallicSilver,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
                cylinderBreakdowns.forEach { b ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF17191F))
                            .padding(8.dp)
                    ) {
                        val acting = if (b.isDoubleActing) "Çift Etkili" else "Tek Etkili"
                        Text(
                            text = "${b.label} (${b.quantity}× $acting)",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Çevrim: ${String.format(Locale.US, "%.2f", b.airPerCycleNl)} Nl/çevrim • Toplam: ${String.format(Locale.US, "%.2f", b.totalNlPerMin)} Nl/min (${String.format(Locale.US, "%.3f", b.totalNm3PerHour)} Nm³/h)",
                            color = Color(0xFFD4D8DF),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    val resultPairs = remember(results) { results.map { it.labelTr to it.formattedWithUnit() } }
    val formulaText = remember(formulas, steps) {
        buildString {
            formulas.forEach { appendLine("${it.nameTr}: ${it.equation}") }
            if (steps.isNotEmpty()) {
                appendLine()
                steps.forEach { appendLine(it) }
            }
        }.trim()
    }
    val calcEntity = remember(titleTr, categoryTr, inputs, primaryLabel, primaryValue, primaryUnit, formulas, steps) {
        CalculationEntity(
            title = titleTr,
            category = categoryTr,
            inputSummary = inputs.joinToString(", ") { "${it.labelTr}: ${it.formattedWithUnit()}" },
            resultSummary = "$primaryLabel: $primaryValue $primaryUnit".trim(),
            formulaUsed = formulas.joinToString(" | ") { "${it.nameTr}: ${it.equation}" },
            calculationSteps = steps.joinToString("\n")
        )
    }

    ResultCard(
        title = titleTr,
        primaryResultLabel = primaryLabel,
        primaryResultValue = "$primaryValue $primaryUnit".trim(),
        items = resultPairs,
        formulaSteps = formulaText,
        isSaved = isSaved,
        favoriteCategory = "hyd_valve_orifice_sizing",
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
            unifiedReportProvider().exportPdf(context, share = true)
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
                            title = titleTr,
                            content = buildString {
                                appendLine("$primaryLabel: $primaryValue $primaryUnit")
                                appendLine()
                                appendLine("Girdiler:")
                                inputs.forEach { appendLine("- ${it.labelTr}: ${it.formattedWithUnit()}") }
                                appendLine()
                                appendLine("Sonuçlar:")
                                results.forEach { appendLine("- ${it.labelTr}: ${it.formattedWithUnit()}") }
                            }.trim(),
                            category = "Hidrolik ve Pnömatik",
                            tagsCsv = "akiskan,hyd_valve_orifice_sizing",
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
                    .testTag("btn_fluid_save_note")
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
            onClick = {
                onAskKaplanAi(
                    "$titleTr için teknik analiz yap:\n" +
                        "Girdiler: ${inputs.joinToString(", ") { "${it.labelTr}=${it.formattedWithUnit()}" }}\n" +
                        "Ana Sonuç: $primaryLabel = $primaryValue $primaryUnit"
                )
            },
            border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.6f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("btn_fluid_ask_ai")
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
                .testTag("btn_fluid_unit_converter")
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
    FormulaExplanationCard(
        formulas = formulas,
        modifier = Modifier.testTag("fluid_formulas_card")
    )

    if (assumptionsAndWarnings.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
            border = BorderStroke(1.dp, KaplanBorderGray),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fluid_assumptions_card")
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
                        text = "Varsayımlar, Sınır Koşulları ve Uyarılar",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                assumptionsAndWarnings.forEach { warn ->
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
