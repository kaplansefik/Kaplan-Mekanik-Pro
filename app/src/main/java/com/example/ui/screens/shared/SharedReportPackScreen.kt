package com.example.ui.screens.shared

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.CalculationRepository
import com.example.data.repository.NoteRepository
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.DisclaimerCard
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedReportPackScreen(
    repository: CalculationRepository,
    noteRepository: NoteRepository? = null,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layoutInfo = LocalKaplanLayoutInfo.current

    val allCalculations by repository.allCalculations.collectAsState(initial = emptyList())
    var bundleTitle by remember { mutableStateOf("Mühendislik Proje Paketi") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tümü") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val categories = remember(allCalculations) {
        listOf("Tümü") + allCalculations.map { it.category.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filteredRecords = remember(allCalculations, searchQuery, selectedCategory) {
        allCalculations.filter { rec ->
            val catOk = selectedCategory == "Tümü" || rec.category.equals(selectedCategory, ignoreCase = true)
            val qOk = searchQuery.isBlank() ||
                rec.title.contains(searchQuery, ignoreCase = true) ||
                rec.category.contains(searchQuery, ignoreCase = true) ||
                rec.inputSummary.contains(searchQuery, ignoreCase = true) ||
                rec.resultSummary.contains(searchQuery, ignoreCase = true)
            catOk && qOk
        }
    }

    val selectedRecords = remember(allCalculations, selectedIds) {
        if (selectedIds.isEmpty()) emptyList() else allCalculations.filter { it.id in selectedIds }
    }
    val formulaDocumentedCount = remember(selectedRecords) {
        selectedRecords.count { it.formulaUsed.isNotBlank() }
    }

    KaplanCarbonBackdrop(
        modifier = modifier.testTag("shared_report_pack_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            KaplanTopAppBar(
                title = "Proje Paketleri & Çoklu PDF",
                subtitle = "ÇOK DİSİPLİNLİ RAPOR BİRLEŞTİRME VE FORMÜL DENETİMİ",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.singleColumnMaxWidth)
                        .fillMaxSize()
                        .padding(horizontal = layoutInfo.horizontalPadding),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = bundleTitle,
                                    onValueChange = { bundleTitle = it },
                                    label = { Text("Proje / Rapor Paketi Başlığı") },
                                    singleLine = true,
                                    colors = kaplanOutlinedFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_pack_title")
                                )

                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Kayıtlı hesaplama ara...", color = Color(0xFF7D8594), fontSize = 13.sp) },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = KaplanOrangePrimary) },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(
                                                onClick = { searchQuery = "" },
                                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            ) {
                                                Icon(Icons.Default.Clear, contentDescription = "Temizle", tint = KaplanMetallicGray)
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    colors = kaplanOutlinedFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("search_pack_records")
                                )

                                if (categories.size > 1) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        categories.forEach { cat ->
                                            FilterChip(
                                                selected = selectedCategory == cat,
                                                onClick = { selectedCategory = cat },
                                                label = { Text(cat, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = KaplanOrangePrimary,
                                                    selectedLabelColor = Color(0xFF060709),
                                                    containerColor = Color(0xFF17191F),
                                                    labelColor = KaplanMetallicSilver
                                                )
                                            )
                                        }
                                    }
                                }

                            // Audit summary & batch actions
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Seçilen: ${selectedRecords.size} / ${filteredRecords.size} | Formüllü: $formulaDocumentedCount",
                                    color = KaplanMetallicSilver,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                OutlinedButton(
                                    onClick = {
                                        val filteredIdSet = filteredRecords.map { it.id }.toSet()
                                        selectedIds = if (filteredIdSet.isNotEmpty() && filteredIdSet.all { it in selectedIds }) {
                                            selectedIds - filteredIdSet
                                        } else {
                                            selectedIds + filteredIdSet
                                        }
                                    },
                                    border = BorderStroke(1.dp, KaplanBorderGray),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_pack_toggle_all")
                                ) {
                                    Icon(Icons.Default.SelectAll, contentDescription = null, tint = KaplanMetallicSilver, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tümünü Seç / Bırak", color = KaplanMetallicSilver, fontSize = 11.5.sp)
                                }
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KaplanOrangeActionButton(
                                    text = "Birleşik A4 PDF Oluştur (${selectedRecords.size})",
                                    onClick = {
                                        if (selectedRecords.isEmpty()) {
                                            Toast.makeText(context, "Önce listeden en az 1 hesaplama seçin", Toast.LENGTH_SHORT).show()
                                            return@KaplanOrangeActionButton
                                        }
                                        val file = PdfReportGenerator.createMultiCalculationBundlePdf(
                                            context = context,
                                            bundleTitle = bundleTitle.ifBlank { "Proje Paketi" },
                                            records = selectedRecords,
                                            share = true
                                        )
                                        Toast.makeText(
                                            context,
                                            if (file != null) "Çoklu A4 PDF paketi oluşturuldu" else "PDF oluşturulamadı",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    icon = Icons.Default.PictureAsPdf,
                                    enabled = selectedRecords.isNotEmpty(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("btn_pack_export_pdf")
                                )

                                if (noteRepository != null) {
                                    OutlinedButton(
                                        onClick = {
                                            if (selectedRecords.isEmpty()) {
                                                Toast.makeText(context, "Not oluşturmak için en az 1 kayıt seçin", Toast.LENGTH_SHORT).show()
                                                return@OutlinedButton
                                            }
                                            scope.launch {
                                                val body = buildString {
                                                    appendLine("Proje Paketi: ${bundleTitle.ifBlank { "Mühendislik Paketi" }}")
                                                    appendLine("Kayıt Sayısı: ${selectedRecords.size}")
                                                    appendLine("--------------------------------")
                                                    selectedRecords.forEachIndexed { i, rec ->
                                                        appendLine("${i + 1}. [${rec.category}] ${rec.title}")
                                                        if (rec.inputSummary.isNotBlank()) appendLine("   Girdi: ${rec.inputSummary}")
                                                        if (rec.resultSummary.isNotBlank()) appendLine("   Sonuç: ${rec.resultSummary}")
                                                    }
                                                }
                                                noteRepository.saveOrUpdateNote(
                                                    id = null,
                                                    noteUuid = UUID.randomUUID().toString(),
                                                    title = "Proje Paketi: ${bundleTitle.ifBlank { "Rapor Özeti" }}",
                                                    content = body.trim(),
                                                    category = "İş ve Proje Notları",
                                                    tagsCsv = "ProjePaketi, CokluRapor, P8",
                                                    isPinned = false,
                                                    createdAt = System.currentTimeMillis()
                                                )
                                                Toast.makeText(context, "Proje özeti Not Defterim'e aktarıldı", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        enabled = selectedRecords.isNotEmpty(),
                                        border = BorderStroke(1.dp, KaplanWarningAmber.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("btn_pack_save_note")
                                    ) {
                                        Icon(Icons.Default.EditNote, contentDescription = null, tint = KaplanWarningAmber, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Not Defterime Aktar", color = KaplanWarningAmber, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredRecords.isEmpty()) {
                    item {
                        KaplanMetallicCard(
                            modifier = Modifier.fillMaxWidth().testTag("pack_empty_state")
                        ) {
                            Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Kayıtlı Hesaplama Bulunamadı", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Herhangi bir mühendislik hesaplama ekranından 'Geçmişe Kaydet' yaptığınızda burada çoklu A4 PDF paketinde birleştirebilirsiniz.",
                                    color = KaplanMetallicGray,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                } else {
                    items(filteredRecords, key = { it.id }) { calc ->
                        val isSelected = calc.id in selectedIds
                        val dateText = remember(calc.timestamp) {
                            SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(calc.timestamp))
                        }
                        KaplanMetallicCard(
                            accentColor = if (isSelected) KaplanOrangePrimary else null,
                            cornerRadius = 10.dp,
                            onClick = {
                                selectedIds = if (isSelected) selectedIds - calc.id else selectedIds + calc.id
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 64.dp)
                                .testTag("pack_select_calc_${calc.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                    contentDescription = if (isSelected) "Seçili" else "Seç",
                                    tint = if (isSelected) KaplanOrangePrimary else KaplanMetallicGray,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${calc.category} • $dateText",
                                        color = KaplanOrangePrimary,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = calc.title,
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (calc.resultSummary.isNotBlank()) {
                                        Text(
                                            text = calc.resultSummary,
                                            color = KaplanSuccessGreen,
                                            fontSize = 12.sp
                                        )
                                    }
                                    if (calc.formulaUsed.isNotBlank()) {
                                        Text(
                                            text = "Formül: ${calc.formulaUsed}",
                                            color = KaplanMetallicGray,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    DisclaimerCard()
                }
            }
        }
        }
    }
}
