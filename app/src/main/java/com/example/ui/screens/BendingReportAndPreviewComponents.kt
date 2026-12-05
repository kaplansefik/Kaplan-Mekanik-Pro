package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.domain.calculations.MechanicsCalculator.BendingDesignResult
import com.example.domain.calculations.MechanicsCalculator.BendingLoadType
import com.example.domain.calculations.MechanicsCalculator.BendingValidationResult
import com.example.domain.pdf.PdfReportGenerator.BendingEngineeringPdfConfig
import com.example.domain.pdf.PdfReportGenerator.GeneratedEngineeringPdf
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BendingReportTabContent(
    result: BendingDesignResult?,
    validation: BendingValidationResult,
    isCalculationStale: Boolean,
    isFavorited: Boolean,
    config: BendingEngineeringPdfConfig,
    onConfigChange: (BendingEngineeringPdfConfig) -> Unit,
    generatedPdf: GeneratedEngineeringPdf?,
    onRefreshReportNumber: () -> Unit,
    onRecalculateClick: () -> Unit,
    onPreviewPdf: () -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onSaveFavorite: () -> Unit,
    onBackToInputs: () -> Unit
) {
    if (!validation.isValid) {
        KaplanMetallicCard(
            accentColor = KaplanWarningAmber,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p48_report_invalid")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Rapor Oluşturulamıyor", color = KaplanWarningAmber, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text(
                    validation.errors.firstOrNull() ?: "Rapor için geçerli hesap parametreleri gereklidir.",
                    color = Color(0xFFE5E7EB),
                    fontSize = 12.sp
                )
                KaplanOrangeActionButton(
                    text = "Giriş Verilerini Düzelt",
                    icon = Icons.Default.Info,
                    onClick = onBackToInputs
                )
            }
        }
        return
    }

    if (isCalculationStale || result == null) {
        BendingStaleWarningCard(onRecalculateClick = onRecalculateClick)
        return
    }

    val statusColor = if (result.isSuitable) KaplanSuccessGreen else KaplanErrorRed
    val hasAnySection = config.sections.anySelected()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. RAPOR OLUŞTURMA
        KaplanMetallicCard(
            accentColor = KaplanOrangePrimary,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p48_report_config")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Default.Assignment, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                    Text("Rapor Oluşturma", color = KaplanOrangePrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }

                BendingReportMetaField(
                    label = "Rapor Başlığı",
                    value = config.reportTitle,
                    testTag = "input_p48_report_title",
                    onValueChange = { onConfigChange(config.copy(reportTitle = it)) }
                )

                BendingReportMetaField(
                    label = "Rapor No",
                    value = config.reportNumber,
                    testTag = "input_p48_report_no",
                    onValueChange = { onConfigChange(config.copy(reportNumber = it)) },
                    trailingIcon = {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF17191F))
                                .border(0.9.dp, KaplanOrangePrimary.copy(alpha = 0.65f), RoundedCornerShape(7.dp))
                                .clickable(onClick = onRefreshReportNumber)
                                .testTag("btn_p48_refresh_report_no"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Rapor Numarası Yenile",
                                tint = KaplanOrangePrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                )

                BendingReportMetaField(
                    label = "Tarih / Saat",
                    value = config.dateTimeText,
                    testTag = "input_p48_report_datetime",
                    onValueChange = { onConfigChange(config.copy(dateTimeText = it)) }
                )

                BendingReportMetaField(
                    label = "Hazırlayan",
                    value = config.preparedBy,
                    testTag = "input_p48_report_author",
                    onValueChange = { onConfigChange(config.copy(preparedBy = it)) }
                )

                BendingReportMetaField(
                    label = "Proje / Firma",
                    value = config.projectCompany,
                    testTag = "input_p48_report_project",
                    onValueChange = { onConfigChange(config.copy(projectCompany = it)) }
                )

                BendingReportMetaField(
                    label = "Açıklama",
                    value = config.description,
                    placeholder = "${result.input.supportType.labelTr} altında eğilme ve sehim analizi.",
                    singleLine = false,
                    testTag = "input_p48_report_desc",
                    onValueChange = { onConfigChange(config.copy(description = it)) }
                )
            }
        }

        // 2. RAPOR İÇERİĞİ
        KaplanMetallicCard(
            accentColor = KaplanOrangePrimary,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p48_report_sections")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Default.Assignment, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                    Text("Rapor İçeriği (Seçili Bölümler)", color = KaplanOrangePrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val sideBySide = maxWidth >= 330.dp
                    val sec = config.sections
                    val sectionList: @Composable (Modifier) -> Unit = { listMod ->
                        Column(modifier = listMod, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BendingSectionCheckRow("Kapak Sayfası", sec.includeCover, "chk_p48_sec_cover") {
                                onConfigChange(config.copy(sections = sec.copy(includeCover = it)))
                            }
                            BendingSectionCheckRow("Giriş Verileri", sec.includeInputs, "chk_p48_sec_inputs") {
                                onConfigChange(config.copy(sections = sec.copy(includeInputs = it)))
                            }
                            BendingSectionCheckRow("Teknik Çizim & M(x)/δ(x)", sec.includeDrawing, "chk_p48_sec_drawing") {
                                onConfigChange(config.copy(sections = sec.copy(includeDrawing = it)))
                            }
                            BendingSectionCheckRow("Hesaplama Sonuçları", sec.includeResults, "chk_p48_sec_results") {
                                onConfigChange(config.copy(sections = sec.copy(includeResults = it)))
                            }
                            BendingSectionCheckRow("Formüller ve Adımlar", sec.includeFormulas, "chk_p48_sec_formulas") {
                                onConfigChange(config.copy(sections = sec.copy(includeFormulas = it)))
                            }
                            BendingSectionCheckRow("Doğrulama Tablosu", sec.includeVerification, "chk_p48_sec_verification") {
                                onConfigChange(config.copy(sections = sec.copy(includeVerification = it)))
                            }
                            BendingSectionCheckRow("Varsayımlar ve Sonuç", sec.includeAssumptions, "chk_p48_sec_assumptions") {
                                onConfigChange(config.copy(sections = sec.copy(includeAssumptions = it)))
                            }
                        }
                    }

                    val coverThumbnail: @Composable (Modifier) -> Unit = { thumbMod ->
                        Column(
                            modifier = thumbMod
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF17191F), Color(0xFF0B0C0F), Color(0xFF101216))
                                    )
                                )
                                .border(1.2.dp, KaplanOrangePrimary.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_kaplan_logo),
                                contentDescription = "KAPLAN MEKANİK PRO Logosu",
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                contentScale = ContentScale.Fit
                            )
                            Text("KAPLAN", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            Text("MEKANİK PRO", color = KaplanOrangePrimary, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                            HorizontalDivider(color = KaplanOrangePrimary.copy(alpha = 0.45f), thickness = 0.8.dp)
                            Text("Eğilme Hesaplama", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text("(P4.8) ${result.input.supportType.shortLabelTr}", color = Color(0xFFD4D8DF), fontSize = 8.sp, textAlign = TextAlign.Center)
                            Text(config.reportNumber, color = Color(0xFFA1A7B3), fontSize = 7.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(statusColor.copy(alpha = 0.18f))
                                    .border(0.8.dp, statusColor, RoundedCornerShape(5.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(result.suitabilityText, color = statusColor, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    if (sideBySide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            sectionList(Modifier.weight(1.35f))
                            coverThumbnail(Modifier.weight(0.9f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            sectionList(Modifier.fillMaxWidth())
                            coverThumbnail(Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }

        // 3. AKTİF RAPOR ÖZETİ
        KaplanMetallicCard(
            accentColor = statusColor,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p48_report_summary")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Aktif Rapor Verileri (P4.8)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            text = "${result.input.supportType.shortLabelTr} • ${result.materialName}",
                            color = Color(0xFFD4D8DF),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(statusColor.copy(alpha = 0.16f))
                            .border(1.dp, statusColor, RoundedCornerShape(7.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = result.suitabilityText,
                            color = statusColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("text_p48_report_suitability")
                        )
                    }
                }
                HorizontalDivider(color = Color(0xFF23262E), thickness = 0.7.dp)
                BendingReportMetricRow("Maks. Eğilme Momenti (M_max)", "${p48FmtGrouped(result.maxMomentNmm)} N·mm (${p48Fmt2(result.maxMomentNm)} N·m)")
                BendingReportMetricRow("Eğilme Gerilmesi (σ) / σ_em", "${p48Fmt2(result.maxBendingStressMpa)} / ${p48Fmt2(result.allowableBendingStressMpa)} MPa", valueColor = statusColor)
                BendingReportMetricRow("Maks. Sehim (δ) / L/500", "${p48Fmt4(result.maxDeflectionMm)} / ${p48Fmt3(result.allowableDeflectionMm)} mm", valueColor = if (result.isDeflectionSafe) KaplanSuccessGreen else KaplanErrorRed)
                BendingReportMetricRow("Gerekli Min. Çap (d_min)", "${p48Fmt2(result.requiredMinDiameterMm)} mm (Seçilen Ø${p48FmtClean(result.governingDiameterMm)} mm)")
                BendingReportMetricRow("Emniyet Katsayısı (S_hesap)", "${p48Fmt2(result.calculatedSafetyFactor)} (Hedef ${p48Fmt2(result.targetSafetyFactor)})", valueColor = statusColor)
            }
        }

        // 4. AKSİYON BUTONLARI
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onPreviewPdf,
                enabled = hasAnySection,
                colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary, contentColor = Color(0xFF080B10)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_p48_report_preview")
            ) {
                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("PDF Önizle", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
            }

            OutlinedButton(
                onClick = onSavePdf,
                enabled = hasAnySection,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.1.dp, KaplanOrangePrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_p48_report_pdf")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("PDF Kaydet", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onSharePdf,
                enabled = hasAnySection,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.1.dp, Color(0xFFD4D8DF)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_p48_report_share")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = Color(0xFFD4D8DF), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Paylaş", color = Color(0xFFD4D8DF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onPrintPdf,
                enabled = hasAnySection,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.1.dp, Color(0xFFA1A7B3)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_p48_report_print")
            ) {
                Icon(Icons.Default.Print, contentDescription = null, tint = Color(0xFFE5E7EB), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Yazdır", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onSaveFavorite,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isFavorited) KaplanSuccessGreen else Color(0xFF525866)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_p48_report_save")
            ) {
                Icon(
                    imageVector = Icons.Default.Bookmark,
                    contentDescription = null,
                    tint = if (isFavorited) KaplanSuccessGreen else KaplanOrangePrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (isFavorited) "Favoride Kayıtlı" else "Geçmişe Kaydet",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (!hasAnySection) {
            Text(
                text = "PDF oluşturmak için en az bir rapor bölümü seçiniz.",
                color = KaplanWarningAmber,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (generatedPdf != null) {
            val sizeLabel = if (generatedPdf.sizeBytes >= 1024L * 1024L) {
                String.format(Locale.US, "%.2f MB", generatedPdf.sizeBytes / (1024.0 * 1024.0))
            } else {
                "${(generatedPdf.sizeBytes / 1024L).coerceAtLeast(1L)} KB"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(KaplanSuccessGreen.copy(alpha = 0.14f))
                    .border(1.1.dp, KaplanSuccessGreen, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("card_p48_pdf_status")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = KaplanSuccessGreen, modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rapor başarıyla oluşturuldu. (${generatedPdf.pageCount} Sayfa, $sizeLabel)",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("text_p48_pdf_page_count")
                        )
                        Text(
                            text = generatedPdf.file.name,
                            color = Color(0xFFBBF7D0),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BendingReportMetaField(
    label: String,
    value: String,
    placeholder: String = "",
    singleLine: Boolean = true,
    testTag: String,
    onValueChange: (String) -> Unit,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, color = Color(0xFFE5E7EB), fontSize = 11.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(88.dp))
        Row(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A0B0E))
                .border(0.9.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        color = Color(0xFF7D8594),
                        fontSize = 11.sp,
                        maxLines = if (singleLine) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    textStyle = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    cursorBrush = SolidColor(KaplanOrangePrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(testTag)
                )
            }
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(6.dp))
                trailingIcon()
            }
        }
    }
}

@Composable
private fun BendingSectionCheckRow(
    title: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(7.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (checked) KaplanOrangePrimary else Color(0xFF0A0B0E))
                .border(
                    width = 1.dp,
                    color = if (checked) KaplanOrangePrimary else Color(0xFF525866),
                    shape = RoundedCornerShape(4.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(Icons.Default.Check, contentDescription = "$title seçili", tint = Color(0xFF08090C), modifier = Modifier.size(13.dp))
            }
        }
        Text(
            text = title,
            color = if (checked) Color.White else Color(0xFFA1A7B3),
            fontSize = 11.5.sp,
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BendingReportMetricRow(
    label: String,
    value: String,
    valueColor: Color = Color.White
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color(0xFFA1A7B3), fontSize = 11.2.sp, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(8.dp))
        Text(value, color = valueColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BendingPdfPreviewDialog(
    result: BendingDesignResult,
    config: BendingEngineeringPdfConfig,
    generatedPdf: GeneratedEngineeringPdf,
    onDismiss: () -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onPrintPdf: () -> Unit
) {
    val totalPages = generatedPdf.pageCount.coerceAtLeast(1)
    var currentPage by remember(generatedPdf.file.absolutePath) { mutableIntStateOf(1) }
    var zoomPercent by remember { mutableIntStateOf(100) }
    val zoomFactor = zoomPercent / 100f

    val pageSections = generatedPdf.pageSectionTitles.getOrElse(currentPage - 1) { emptyList() }
    val statusColor = if (result.isSuitable) Color(0xFF15803D) else Color(0xFFB91C1C)
    val inp = result.input

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dialog_p48_pdf_preview")
        ) {
            KaplanCarbonBackdrop {}

            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = Color(0xFF0A0B0E),
                    border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("btn_p48_preview_close")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Önizlemeyi Kapat", tint = Color.White)
                            }
                            Text(
                                text = generatedPdf.file.name,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF23262E))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "$currentPage / $totalPages",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("text_p48_preview_page_indicator")
                                )
                            }
                            IconButton(
                                onClick = { zoomPercent = (zoomPercent - 15).coerceAtLeast(75) },
                                modifier = Modifier.testTag("btn_p48_preview_zoom_out")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Uzaklaştır", tint = Color(0xFFD4D8DF))
                            }
                            Text("${zoomPercent}%", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            IconButton(
                                onClick = { zoomPercent = (zoomPercent + 15).coerceAtMost(145) },
                                modifier = Modifier.testTag("btn_p48_preview_zoom_in")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Yakınlaştır", tint = Color(0xFFD4D8DF))
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .widthIn(max = (540 * zoomFactor).dp)
                            .fillMaxWidth()
                            .testTag("card_p48_preview_a4_page")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding((14 * zoomFactor).dp),
                            verticalArrangement = Arrangement.spacedBy((10 * zoomFactor).dp)
                        ) {
                            // A4 Header Banner
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF080B10))
                                    .padding((10 * zoomFactor).dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_kaplan_logo),
                                        contentDescription = "KAPLAN MEKANİK PRO Logosu",
                                        modifier = Modifier
                                            .size((36 * zoomFactor).dp)
                                            .clip(RoundedCornerShape(6.dp)),
                                        contentScale = ContentScale.Fit
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text("KAPLAN", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (13 * zoomFactor).sp)
                                        Text("MEKANİK PRO", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = (10 * zoomFactor).sp)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Eğilme Hesap Raporu (P4.8)", color = Color(0xFFD4D8DF), fontSize = (8.5 * zoomFactor).sp)
                                    Text("Rapor No: ${config.reportNumber}", color = Color(0xFFE5E7EB), fontSize = (8.5 * zoomFactor).sp, fontWeight = FontWeight.Bold)
                                    Text("Tarih: ${config.dateTimeText}", color = Color(0xFFA1A7B3), fontSize = (8 * zoomFactor).sp)
                                }
                            }

                            val showCover = pageSections.any { it.contains("Kapak", ignoreCase = true) }
                            val showInputs = pageSections.any { it.contains("GİRİŞ", ignoreCase = true) }
                            val showDrawing = pageSections.any { it.contains("TEKNİK ÇİZİM", ignoreCase = true) || it.contains("Teknik Çizim", ignoreCase = true) }
                            val showResults = pageSections.any { it.contains("SONUÇLARI", ignoreCase = true) }
                            val showFormulas = pageSections.any { it.contains("FORMÜL", ignoreCase = true) }
                            val showVerification = pageSections.any { it.contains("Doğrulama", ignoreCase = true) || it.contains("DOĞRULAMA", ignoreCase = true) }
                            val showAssumptions = pageSections.any { it.contains("Varsayım", ignoreCase = true) || it.contains("VARSAYIM", ignoreCase = true) }

                            if (showCover) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFF3F4F6))
                                        .border(1.dp, KaplanOrangePrimary, RoundedCornerShape(6.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = config.reportTitle.ifBlank { "Eğilme Hesaplama Mühendislik Raporu" },
                                            color = Color(0xFF111317),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = (12.5 * zoomFactor).sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(statusColor)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(result.suitabilityText, color = Color.White, fontSize = (9 * zoomFactor).sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    BendingPreviewKV("Rapor Numarası", config.reportNumber, zoomFactor)
                                    BendingPreviewKV("Hazırlayan", config.preparedBy, zoomFactor)
                                    BendingPreviewKV("Proje / Firma", config.projectCompany, zoomFactor)
                                    BendingPreviewKV("Mil & Mesnet", "${inp.supportType.labelTr} • ${result.materialName}", zoomFactor)
                                }
                            }

                            if (showInputs) {
                                BendingPreviewBand("2. Giriş Verileri ve Yükleme Koşulları", zoomFactor)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.8.dp, Color(0xFFD4D8DF), RoundedCornerShape(6.dp))
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    BendingPreviewKV("Mil Yapısı / Boy", "${if (inp.isStepped) "Kademeli (${inp.sections.size})" else "Sabit Ø${p48FmtClean(inp.uniformDiameterMm)} mm"} / ${p48FmtClean(result.totalLengthMm)} mm", zoomFactor)
                                    BendingPreviewKV("Mesnet / Açıklık", "${inp.supportType.shortLabelTr} (L_m=${p48FmtClean(result.bearingSpanMm)} mm)", zoomFactor)
                                    BendingPreviewKV(
                                        "Yükleme",
                                        "${inp.loadType.shortLabelTr}: F=${p48FmtClean(inp.forceN)} N" +
                                            if (inp.loadType == BendingLoadType.POINT) " @ x=${p48FmtClean(inp.loadPositionMm)} mm" else " (q=${p48Fmt2(result.loadIntensityNPerMm)} N/mm)",
                                        zoomFactor
                                    )
                                    BendingPreviewKV("Malzeme / E Modülü", "${result.materialName} • E = ${p48Fmt1(result.elasticModulusGpa)} GPa", zoomFactor)
                                    BendingPreviewKV("Hedef Emniyet (S) / σ_em", "${p48Fmt2(result.targetSafetyFactor)} / ${p48Fmt2(result.allowableBendingStressMpa)} MPa", zoomFactor)
                                }
                            }

                            if (showDrawing) {
                                BendingPreviewBand("3. Teknik Çizim, M(x) ve Sehim Eğrisi", zoomFactor)
                                BendingShaftTechnicalCanvas(
                                    draftInput = inp,
                                    result = result,
                                    showDiagrams = true,
                                    modifier = Modifier.testTag("canvas_p48_preview_a4")
                                )
                            }

                            if (showResults) {
                                BendingPreviewBand("4. Hesaplama Sonuçları", zoomFactor)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFF3F4F6))
                                        .border(1.dp, KaplanOrangePrimary, RoundedCornerShape(6.dp))
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    BendingPreviewKV("Maks. Eğilme Momenti (M_max)", "${p48FmtGrouped(result.maxMomentNmm)} N·mm (${p48Fmt2(result.maxMomentNm)} N·m)", zoomFactor)
                                    BendingPreviewKV("Maks. Eğilme Gerilmesi (σ)", "${p48Fmt2(result.maxBendingStressMpa)} MPa", zoomFactor)
                                    BendingPreviewKV("Maksimum Sehim (δ_maks)", "${p48Fmt4(result.maxDeflectionMm)} mm (Sınır ${p48Fmt3(result.allowableDeflectionMm)} mm)", zoomFactor)
                                    BendingPreviewKV("Eğilme Açısı (θ_maks)", "${p48Fmt4(result.maxSlopeDeg)}° (${p48Fmt5(result.maxSlopeRad)} rad)", zoomFactor)
                                    BendingPreviewKV("Kesit Modülü (W) / I", "${p48FmtGrouped(result.sectionModulusMm3)} mm³ / ${p48FmtGrouped(result.momentOfInertiaMm4)} mm⁴", zoomFactor)
                                    BendingPreviewKV("Gerekli Min. Çap (d_min)", "${p48Fmt2(result.requiredMinDiameterMm)} mm", zoomFactor)
                                    BendingPreviewKV("Emniyet Katsayısı (S_hesap)", p48Fmt2(result.calculatedSafetyFactor), zoomFactor)
                                    BendingPreviewKV("Uygunluk Durumu", result.suitabilityText, zoomFactor, valueColor = statusColor)
                                }
                            }

                            if (showFormulas) {
                                BendingPreviewBand("5. Mühendislik Formülleri ve Adımlar", zoomFactor)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.8.dp, Color(0xFFD4D8DF), RoundedCornerShape(6.dp))
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    result.formulaSteps.forEach { step ->
                                        Text(
                                            text = step,
                                            color = Color(0xFF111317),
                                            fontSize = (9.0 * zoomFactor).sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }

                            if (showVerification) {
                                BendingPreviewBand("6. Mühendislik Doğrulama Tablosu", zoomFactor)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.8.dp, Color(0xFFD4D8DF), RoundedCornerShape(6.dp))
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    listOf(
                                        Triple("Eğilme Gerilmesi (σ)", "${p48Fmt2(result.maxBendingStressMpa)} / ≤ ${p48Fmt2(result.allowableBendingStressMpa)} MPa", result.isStressSafe),
                                        Triple("Maksimum Sehim (δ)", "${p48Fmt4(result.maxDeflectionMm)} / ≤ ${p48Fmt3(result.allowableDeflectionMm)} mm", result.isDeflectionSafe),
                                        Triple("Emniyet Katsayısı (S)", "${p48Fmt2(result.calculatedSafetyFactor)} / ≥ ${p48Fmt2(result.targetSafetyFactor)}", result.isSafetyFactorSafe),
                                        Triple("Minimum Çap (d_min)", "${p48Fmt2(result.requiredMinDiameterMm)} mm (Seçilen Ø${p48FmtClean(result.governingDiameterMm)} mm)", result.isDiameterSafe),
                                        Triple("Genel Uygunluk", result.suitabilityText, result.isSuitable)
                                    ).forEach { (label, valText, ok) ->
                                        BendingPreviewKV(
                                            label = label,
                                            value = "$valText [${if (ok) "UYGUN" else "YETERSİZ"}]",
                                            zoomFactor = zoomFactor,
                                            valueColor = if (ok) Color(0xFF15803D) else Color(0xFFB91C1C)
                                        )
                                    }
                                }
                            }

                            if (showAssumptions) {
                                BendingPreviewBand("7. Varsayımlar ve Sonuç", zoomFactor)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (result.isSuitable) Color(0xFFF0FDF4) else Color(0xFFFEF2F2))
                                        .border(1.dp, statusColor, RoundedCornerShape(6.dp))
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = if (result.isSuitable) "SONUÇ (UYGUN): ${result.suitabilityReason}"
                                        else "UYARI (YETERSİZ): ${result.suitabilityReason}",
                                        color = Color(0xFF111317),
                                        fontSize = (9.5 * zoomFactor).sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            HorizontalDivider(color = Color(0xFFD4D8DF), thickness = 1.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("KAPLAN MEKANİK PRO • ${config.reportNumber}", color = Color(0xFF6B7280), fontSize = (8 * zoomFactor).sp)
                                Text(
                                    text = "Sayfa $currentPage / $totalPages",
                                    color = Color(0xFF111317),
                                    fontSize = (8.5 * zoomFactor).sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("text_p48_preview_footer_page")
                                )
                            }
                        }
                    }
                }

                // Bottom Page Switcher & Actions
                Surface(
                    color = Color(0xFF08090C),
                    border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { if (currentPage > 1) currentPage-- },
                                enabled = currentPage > 1,
                                modifier = Modifier.testTag("btn_p48_preview_prev_page")
                            ) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Önceki Sayfa", tint = if (currentPage > 1) Color.White else Color(0xFF525866))
                            }
                            for (p in 1..totalPages) {
                                val selected = p == currentPage
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .defaultMinSize(minWidth = 42.dp, minHeight = 38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) KaplanOrangePrimary else Color(0xFF17191F))
                                        .border(1.dp, if (selected) Color(0xFFFFE082) else Color(0xFF3C414D), RoundedCornerShape(8.dp))
                                        .clickable { currentPage = p }
                                        .testTag("btn_p48_preview_page_$p"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$p", color = if (selected) Color(0xFF08090C) else Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                }
                            }
                            IconButton(
                                onClick = { if (currentPage < totalPages) currentPage++ },
                                enabled = currentPage < totalPages,
                                modifier = Modifier.testTag("btn_p48_preview_next_page")
                            ) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Sonraki Sayfa", tint = if (currentPage < totalPages) Color.White else Color(0xFF525866))
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = onSavePdf,
                                colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary, contentColor = Color(0xFF08090C)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .testTag("btn_p48_preview_save")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Kaydet", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onSharePdf,
                                border = BorderStroke(1.dp, Color(0xFFD4D8DF)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .testTag("btn_p48_preview_share")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = Color(0xFFD4D8DF), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Paylaş", color = Color(0xFFD4D8DF), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onPrintPdf,
                                border = BorderStroke(1.dp, Color(0xFFD4D8DF)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .testTag("btn_p48_preview_print")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Yazdır", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BendingPreviewBand(title: String, zoomFactor: Float) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFFFFF7ED))
            .border(0.8.dp, Color(0xFFFB923C), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color(0xFFC2410C), fontSize = (10.5 * zoomFactor).sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun BendingPreviewKV(
    label: String,
    value: String,
    zoomFactor: Float,
    valueColor: Color = Color(0xFF111317)
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, color = Color(0xFF525866), fontSize = (9.3 * zoomFactor).sp, modifier = Modifier.weight(0.46f))
        Text(value, color = valueColor, fontSize = (9.3 * zoomFactor).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.54f))
    }
}
