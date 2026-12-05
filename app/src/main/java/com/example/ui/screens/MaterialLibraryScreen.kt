package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.db.NoteEntity
import java.util.Locale
import java.util.UUID
import com.example.data.model.EngineeringMaterial
import com.example.data.model.MaterialCategory
import com.example.data.model.MaterialP8Group
import com.example.data.repository.MaterialRepository
import com.example.data.repository.NoteRepository
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.PlatformModuleRegistry
import com.example.domain.platform.StandardBody
import com.example.domain.platform.StandardVerificationStatus
import com.example.domain.platform.TechnicalStandardReference
import com.example.domain.platform.TechnicalStandardsRegistry
import com.example.ui.components.DisclaimerCard
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveHorizontalScrollBox
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.components.responsiveGridItems
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaterialLibraryScreen(
    onNavigateBack: () -> Unit,
    noteRepository: NoteRepository? = null,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layoutInfo = LocalKaplanLayoutInfo.current

    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    // Materials tab state
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<MaterialP8Group?>(null) }
    var selectedCopperSubCategory by remember { mutableStateOf<MaterialCategory?>(null) }
    var expandedMaterialId by remember { mutableStateOf<String?>(null) }
    var isCompareMode by remember { mutableStateOf(false) }
    var selectedForCompare by remember { mutableStateOf<List<EngineeringMaterial>>(emptyList()) }
    var showCompareModal by remember { mutableStateOf(false) }

    // Standards tab state
    var stdSearchQuery by remember { mutableStateOf("") }
    var selectedStdBody by remember { mutableStateOf<StandardBody?>(null) }
    var selectedStdDiscipline by remember { mutableStateOf<EngineeringDiscipline?>(null) }

    val totalMaterials = MaterialRepository.materials.size
    val totalStandards = TechnicalStandardsRegistry.references.size

    val filteredMaterials = remember(searchQuery, selectedGroup, selectedCopperSubCategory) {
        MaterialRepository.searchByGroup(
            query = searchQuery,
            group = selectedGroup,
            category = if (selectedGroup == MaterialP8Group.COPPER_ALLOYS) selectedCopperSubCategory else null
        )
    }

    val filteredStandards = remember(stdSearchQuery, selectedStdBody, selectedStdDiscipline) {
        TechnicalStandardsRegistry.filterStandards(
            query = stdSearchQuery,
            discipline = selectedStdDiscipline,
            body = selectedStdBody
        )
    }

    KaplanCarbonBackdrop(
        modifier = modifier
            .fillMaxSize()
            .testTag("materials_and_standards_screen")
    ) {
    Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = "Malzeme & Standartlar",
            subtitle = "$totalMaterials MALZEME • $totalStandards REFERANS STANDART",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        // Top Segmented Tabs: Malzemeler | Standartlar
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = layoutInfo.wideContentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = layoutInfo.horizontalPadding, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (activeTab == 0) KaplanOrangePrimary else Color(0xFF17191F))
                        .border(
                            1.dp,
                            if (activeTab == 0) KaplanOrangePrimary else KaplanBorderGray,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { activeTab = 0 }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("tab_materials_library"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Malzemeler ($totalMaterials)",
                        color = if (activeTab == 0) Color(0xFF060709) else Color(0xFF9CA3AF),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (activeTab == 1) KaplanOrangePrimary else Color(0xFF17191F))
                        .border(
                            1.dp,
                            if (activeTab == 1) KaplanOrangePrimary else KaplanBorderGray,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            activeTab = 1
                            showCompareModal = false
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("tab_standards_library"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Standartlar ($totalStandards)",
                        color = if (activeTab == 1) Color(0xFF060709) else Color(0xFF9CA3AF),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }

        if (activeTab == 0) {
            // ==================== TAB 0: MALZEME KÜTÜPHANESİ ====================
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.wideContentMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = layoutInfo.horizontalPadding, vertical = 6.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "Malzeme adı, DIN / EN / AISI normu veya kaynak ara...",
                                color = Color(0xFF7D8594),
                                fontSize = 12.5.sp
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = "Ara", tint = KaplanOrangePrimary)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.Clear, contentDescription = "Temizle", tint = Color.White)
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_bar_material")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${filteredMaterials.size} Malzeme Listelendi",
                            color = Color(0xFF9CA3AF),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Row(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isCompareMode) KaplanOrangePrimary else Color(0xFF17191F))
                                .border(
                                    1.dp,
                                    if (isCompareMode) KaplanOrangePrimary else KaplanBorderGray,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    isCompareMode = !isCompareMode
                                    if (!isCompareMode) selectedForCompare = emptyList()
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Compare,
                                contentDescription = "Karşılaştır",
                                tint = if (isCompareMode) Color(0xFF060709) else Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isCompareMode) "Karşılaştırma (${selectedForCompare.size}/2)" else "Karşılaştır",
                                color = if (isCompareMode) Color(0xFF060709) else Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 9 P8 Material Groups + Specialty Filter Row
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyRow(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.wideContentMaxWidth)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = layoutInfo.horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        CategoryChip(
                            label = "Tümü ($totalMaterials)",
                            isSelected = selectedGroup == null,
                            onClick = {
                                selectedGroup = null
                                selectedCopperSubCategory = null
                            },
                            modifier = Modifier.testTag("material_group_chip_ALL")
                        )
                    }
                    items(MaterialP8Group.entries) { grp ->
                        CategoryChip(
                            label = grp.titleTr,
                            isSelected = selectedGroup == grp,
                            onClick = {
                                selectedGroup = grp
                                if (grp != MaterialP8Group.COPPER_ALLOYS) {
                                    selectedCopperSubCategory = null
                                }
                            },
                            modifier = Modifier.testTag("material_group_chip_${grp.name}")
                        )
                    }
                }
            }

            if (selectedGroup == MaterialP8Group.COPPER_ALLOYS) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyRow(
                        modifier = Modifier
                            .widthIn(max = layoutInfo.wideContentMaxWidth)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = layoutInfo.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            CategoryChip(
                                label = "Tüm Bakır & Alaşımları",
                                isSelected = selectedCopperSubCategory == null,
                                onClick = { selectedCopperSubCategory = null },
                                modifier = Modifier.testTag("copper_sub_chip_ALL")
                            )
                        }
                        items(
                            listOf(
                                MaterialCategory.COPPER to "Saf Bakır",
                                MaterialCategory.BRASS to "Pirinç",
                                MaterialCategory.BRONZE to "Bronz"
                            )
                        ) { (cat, title) ->
                            CategoryChip(
                                label = title,
                                isSelected = selectedCopperSubCategory == cat,
                                onClick = { selectedCopperSubCategory = cat },
                                modifier = Modifier.testTag("copper_sub_chip_${cat.name}")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (isCompareMode && selectedForCompare.size == 2) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = layoutInfo.wideContentMaxWidth)
                            .fillMaxWidth()
                            .padding(horizontal = layoutInfo.horizontalPadding, vertical = 4.dp)
                    ) {
                        KaplanOrangeActionButton(
                            text = "Seçilen 2 Malzemeyi Yan Yana Karşılaştır",
                            onClick = { showCompareModal = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_show_comparison")
                        )
                    }
                }
            }

            if (showCompareModal && selectedForCompare.size == 2) {
                MaterialComparisonView(
                    mat1 = selectedForCompare[0],
                    mat2 = selectedForCompare[1],
                    onClose = { showCompareModal = false }
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = layoutInfo.wideContentMaxWidth)
                            .fillMaxSize()
                            .padding(horizontal = layoutInfo.horizontalPadding),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        responsiveGridItems(
                            items = filteredMaterials,
                            columns = layoutInfo.cardGridColumns,
                            key = { it.id }
                        ) { mat ->
                            val isExpanded = expandedMaterialId == mat.id
                            val isChecked = selectedForCompare.contains(mat)

                            MaterialItemCard(
                                material = mat,
                                isExpanded = isExpanded,
                                isCompareMode = isCompareMode,
                                isChecked = isChecked,
                                onToggleExpand = {
                                    expandedMaterialId = if (isExpanded) null else mat.id
                                },
                                onToggleCompare = {
                                    if (isChecked) {
                                        selectedForCompare = selectedForCompare.filter { it.id != mat.id }
                                    } else if (selectedForCompare.size < 2) {
                                        selectedForCompare = selectedForCompare + mat
                                    }
                                },
                                onSendToNote = if (noteRepository != null) {
                                    {
                                        scope.launch {
                                            val now = System.currentTimeMillis()
                                            noteRepository.saveOrUpdateNote(
                                                id = null,
                                                noteUuid = UUID.randomUUID().toString(),
                                                title = "Malzeme Referansı: ${mat.name}",
                                                content = buildString {
                                                    appendLine("Standart / Alaşım Kodu: ${mat.standardNorm}")
                                                    appendLine("Grup: ${MaterialRepository.groupOf(mat).titleTr} (${mat.category.titleTr})")
                                                    appendLine("Yoğunluk: ${mat.verifiedDensityOrNull()?.let { "$it kg/m³" } ?: "—"}")
                                                    appendLine("Elastisite Modülü (E): ${mat.verifiedElasticModulusOrNull()?.let { "$it GPa" } ?: "—"}")
                                                    appendLine("Kayma Modülü (G): ${mat.verifiedShearModulusOrNull()?.let { "$it GPa" } ?: "—"}")
                                                    appendLine("Akma Dayanımı: ${mat.verifiedYieldStrengthOrNull()?.let { "$it MPa" } ?: "Standart veri yok (boş)"}")
                                                    appendLine("Çekme Dayanımı: ${mat.verifiedTensileStrengthOrNull()?.let { "$it MPa" } ?: "—"}")
                                                    appendLine("Sertlik: ${mat.verifiedHardnessOrNull() ?: "—"}")
                                                    appendLine("Isıl Genleşme (α): ${mat.verifiedThermalExpansionOrNull()?.let { "$it ×10⁻⁶/K" } ?: "—"}")
                                                    appendLine("Isıl İletkenlik (k): ${mat.verifiedThermalConductivityOrNull()?.let { "$it W/(m·K)" } ?: "—"}")
                                                    appendLine("Veri Kaynağı: ${MaterialRepository.resolvedDataSource(mat)}")
                                                }.trim(),
                                                category = "Malzeme Bilgileri",
                                                tagsCsv = "malzeme,${mat.id}",
                                                isPinned = false,
                                                createdAt = now
                                            )
                                            Toast.makeText(context, "Not Defterim'e eklendi", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                } else {
                                    null
                                }
                            )
                        }

                        item {
                            DisclaimerCard()
                        }
                    }
                }
            }
        } else {
            // ==================== TAB 1: STANDARTLAR KÜTÜPHANESİ ====================
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.wideContentMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = layoutInfo.horizontalPadding, vertical = 6.dp)
                ) {
                    OutlinedTextField(
                        value = stdSearchQuery,
                        onValueChange = { stdSearchQuery = it },
                        placeholder = {
                            Text(
                                "Standart no veya başlık ara (ör. ISO 286, DIN 6885, ASTM A36, TS 500)...",
                                color = Color(0xFF7D8594),
                                fontSize = 12.sp
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = "Standart Ara", tint = KaplanOrangePrimary)
                        },
                        trailingIcon = {
                            if (stdSearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { stdSearchQuery = "" },
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.Clear, contentDescription = "Temizle", tint = Color.White)
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_bar_standards")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "${filteredStandards.size} Standart Referansı Listelendi",
                        color = Color(0xFF9CA3AF),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Standard Body Chips (ISO, DIN, EN, TS, IEC, ASTM)
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyRow(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.wideContentMaxWidth)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = layoutInfo.horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        CategoryChip(
                            label = "Tüm Kurumlar",
                            isSelected = selectedStdBody == null,
                            onClick = { selectedStdBody = null },
                            modifier = Modifier.testTag("std_body_chip_ALL")
                        )
                    }
                    items(StandardBody.entries) { body ->
                        CategoryChip(
                            label = body.code,
                            isSelected = selectedStdBody == body,
                            onClick = { selectedStdBody = body },
                            modifier = Modifier.testTag("std_body_chip_${body.code}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Engineering Discipline Filter Chips
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyRow(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.wideContentMaxWidth)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = layoutInfo.horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        CategoryChip(
                            label = "Tüm Disiplinler",
                            isSelected = selectedStdDiscipline == null,
                            onClick = { selectedStdDiscipline = null },
                            modifier = Modifier.testTag("std_disc_chip_ALL")
                        )
                    }
                    items(PlatformModuleRegistry.disciplinesOrdered()) { disc ->
                        CategoryChip(
                            label = "${disc.orderNumber}. ${disc.shortTitleTr}",
                            isSelected = selectedStdDiscipline == disc,
                            onClick = { selectedStdDiscipline = disc },
                            modifier = Modifier.testTag("std_disc_chip_${disc.id}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.wideContentMaxWidth)
                        .fillMaxSize()
                        .padding(horizontal = layoutInfo.horizontalPadding),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        KaplanMetallicCard(
                            accentColor = KaplanOrangePrimary,
                            cornerRadius = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Telif Bilgilendirmesi",
                                    tint = KaplanOrangePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = TechnicalStandardsRegistry.COPYRIGHT_TRANSPARENCY_NOTICE_TR,
                                    color = Color(0xFFD4D8DF),
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    responsiveGridItems(
                        items = filteredStandards,
                        columns = layoutInfo.cardGridColumns,
                        key = { it.id }
                    ) { stdRef ->
                        StandardLibraryItemCard(standard = stdRef)
                    }

                    item {
                        DisclaimerCard()
                    }
                }
            }
        }
    }
    }
}

@Composable
fun CategoryChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) KaplanOrangePrimary else Color(0xFF17191F))
            .border(
                1.dp,
                if (isSelected) KaplanOrangePrimary else KaplanBorderGray,
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) Color(0xFF060709) else Color(0xFF9CA3AF),
            fontSize = 11.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

private fun formatModulus(gpa: Double): String {
    return if (gpa >= 10.0) "${gpa.toInt()} GPa"
    else if (gpa >= 1.0) "${String.format(Locale.US, "%.1f", gpa)} GPa"
    else "${String.format(Locale.US, "%.3f", gpa)} GPa"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaterialItemCard(
    material: EngineeringMaterial,
    isExpanded: Boolean,
    isCompareMode: Boolean,
    isChecked: Boolean,
    onToggleExpand: () -> Unit,
    onToggleCompare: () -> Unit,
    onSendToNote: (() -> Unit)? = null
) {
    val group = MaterialRepository.groupOf(material)
    val dataSource = MaterialRepository.resolvedDataSource(material)
    val verifiedYield = material.verifiedYieldStrengthOrNull()
    val verifiedTensile = material.verifiedTensileStrengthOrNull()
    val verifiedDensity = material.verifiedDensityOrNull()
    val verifiedE = material.verifiedElasticModulusOrNull()
    val verifiedG = material.verifiedShearModulusOrNull()
    val verifiedHardness = material.verifiedHardnessOrNull()
    val verifiedAlpha = material.verifiedThermalExpansionOrNull()
    val verifiedK = material.verifiedThermalConductivityOrNull()
    val verifiedMelting = material.verifiedMeltingPointOrNull()
    val verifiedFatigue = material.verifiedFatigueLimitOrNull()

    KaplanMetallicCard(
        accentColor = if (isChecked) KaplanOrangePrimary else null,
        cornerRadius = 12.dp,
        onClick = if (isCompareMode) onToggleCompare else onToggleExpand,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("material_card_${material.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isCompareMode) {
                    Icon(
                        imageVector = if (isChecked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = "Seç",
                        tint = if (isChecked) KaplanOrangePrimary else Color(0xFF7D8594),
                        modifier = Modifier
                            .size(24.dp)
                            .padding(end = 8.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = material.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        )
                    )
                    Text(
                        text = "${material.standardNorm} • ${group.titleTr}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = KaplanOrangePrimary,
                            fontSize = 11.sp
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF17191F))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = verifiedTensile?.let { "${it.toInt()} MPa" } ?: "—",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickPropPill("Akma: ${verifiedYield?.let { "${it.toInt()} MPa" } ?: "— (Veri Yok)"}")
                QuickPropPill("Yoğunluk: ${verifiedDensity?.let { "${it.toInt()} kg/m³" } ?: "—"}")
                QuickPropPill("E: ${verifiedE?.let { formatModulus(it) } ?: "—"}")
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF17191F))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Mühendislik Mekanik & Isıl Özellikler:",
                        color = KaplanOrangePrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val props = listOf(
                        Pair("1. Yoğunluk (ρ)", verifiedDensity?.let { "$it kg/m³" } ?: "— (Veri doğrulanmadı)"),
                        Pair("2. Elastisite Modülü (E)", verifiedE?.let { "$it GPa" } ?: "— (Veri doğrulanmadı)"),
                        Pair("3. Kayma Modülü (G)", verifiedG?.let { "$it GPa" } ?: "— (Veri doğrulanmadı)"),
                        Pair("4. Poisson Oranı (ν)", material.poissonRatio.toString()),
                        Pair("5. Akma Dayanımı (Re / Rp0.2)", verifiedYield?.let { "$it MPa" } ?: "— (Standart veri yok)"),
                        Pair("6. Çekme Dayanımı (Rm)", verifiedTensile?.let { "$it MPa" } ?: "— (Veri doğrulanmadı)"),
                        Pair("7. Sertlik", verifiedHardness ?: "— (Veri doğrulanmadı)"),
                        Pair("8. Kopma Uzaması (A)", "%${material.elongationPercent}"),
                        Pair("9. Isıl İletkenlik (k)", verifiedK?.let { "$it W/(m·K)" } ?: "— (Veri doğrulanmadı)"),
                        Pair("10. Özgül Isı (Cp)", "${material.specificHeat} J/(kg·K)"),
                        Pair("11. Erime Noktası", verifiedMelting?.let { "$it °C" } ?: "— (Erime noktası yok / bozunur)"),
                        Pair("12. Isıl Genleşme (α)", verifiedAlpha?.let { "$it × 10⁻⁶ / K" } ?: "— (Veri doğrulanmadı)"),
                        Pair("13. Yorulma Dayanımı (σ_w)", verifiedFatigue?.let { "$it MPa" } ?: "— (Standart veri yok)"),
                        Pair("14. Kesme Dayanımı (τ_B)", "${material.shearStrength} MPa"),
                        Pair("15. Kimyasal Bileşim", material.chemicalComposition),
                        Pair("Isıl İşlem / Durum", material.heatTreatmentCondition),
                        Pair("Kullanım Alanı", material.standardSource),
                        Pair("Veri Kaynağı & Norm", dataSource)
                    )

                    props.forEach { (title, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(title, color = Color(0xFF9CA3AF), fontSize = 11.sp, modifier = Modifier.weight(1.2f))
                            Text(value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.8f))
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Not: Değerler oda sıcaklığı (20 °C) tipik referans aralığıdır; kesit kalınlığı ve üretici sertifikası esas alınmalıdır.",
                        color = Color(0xFF9CA3AF),
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )

                    if (onSendToNote != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onSendToNote,
                            border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_material_note_${material.id}")
                        ) {
                            Icon(Icons.Default.EditNote, contentDescription = "Not Defterim", tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Not Defterime Aktar", color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StandardLibraryItemCard(standard: TechnicalStandardReference) {
    val isVerified = standard.verificationStatus == StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
    val badgeColor = if (isVerified) KaplanSuccessGreen else KaplanWarningAmber
    val bodies = remember(standard.id) { TechnicalStandardsRegistry.resolveBodies(standard) }

    KaplanMetallicCard(
        accentColor = badgeColor,
        cornerRadius = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("std_card_${standard.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = standard.standardNumber,
                    color = KaplanOrangePrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (isVerified) Icons.Default.Verified else Icons.Default.WarningAmber,
                        contentDescription = standard.verificationStatus.labelTr,
                        tint = badgeColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isVerified) "Doğrulanmış" else "Kapsam / Eksik",
                        color = badgeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = standard.titleTr,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = standard.scopeTr,
                color = Color(0xFFD4D8DF),
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                bodies.forEach { b ->
                    QuickPropPill("Kurum: ${b.code}")
                }
                QuickPropPill("Sürüm: ${standard.versionOrRevision}")
                QuickPropPill("Tarih: ${standard.dataDate}")
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Kaynak: ${standard.source} • Durum: ${standard.verificationStatus.labelTr}",
                color = Color(0xFF9CA3AF),
                fontSize = 10.5.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                standard.disciplines.sortedBy { it.orderNumber }.forEach { disc ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(disc.accentColor.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${disc.orderNumber}. ${disc.shortTitleTr}",
                            color = disc.accentColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuickPropPill(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF1D2028))
            .padding(vertical = 3.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color(0xFFD4D8DF),
            fontSize = 10.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2
        )
    }
}

@Composable
fun MaterialComparisonView(
    mat1: EngineeringMaterial,
    mat2: EngineeringMaterial,
    onClose: () -> Unit
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = layoutInfo.wideContentMaxWidth)
                .fillMaxSize()
                .padding(horizontal = layoutInfo.horizontalPadding),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Malzeme Karşılaştırma",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D3139)),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Kapat", color = Color.White, fontSize = 12.sp)
                    }
                }
            }

            item {
                KaplanMetallicCard(
                    accentColor = KaplanOrangePrimary,
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ResponsiveHorizontalScrollBox(modifier = Modifier.padding(14.dp)) {
                        Column(modifier = Modifier.widthIn(min = 420.dp)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text("Özellik", color = Color(0xFF9CA3AF), fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(120.dp))
                                Text(mat1.name, color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, modifier = Modifier.width(150.dp).padding(horizontal = 4.dp))
                                Text(mat2.name, color = Color(0xFFD4D8DF), fontWeight = FontWeight.Bold, fontSize = 11.5.sp, modifier = Modifier.width(150.dp).padding(horizontal = 4.dp))
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            val compareRows = listOf(
                                Triple("Akma Dayanımı", mat1.verifiedYieldStrengthOrNull()?.let { "$it MPa" } ?: "—", mat2.verifiedYieldStrengthOrNull()?.let { "$it MPa" } ?: "—"),
                                Triple("Çekme Dayanımı", mat1.verifiedTensileStrengthOrNull()?.let { "$it MPa" } ?: "—", mat2.verifiedTensileStrengthOrNull()?.let { "$it MPa" } ?: "—"),
                                Triple("Yoğunluk", mat1.verifiedDensityOrNull()?.let { "$it kg/m³" } ?: "—", mat2.verifiedDensityOrNull()?.let { "$it kg/m³" } ?: "—"),
                                Triple("Elastisite (E)", mat1.verifiedElasticModulusOrNull()?.let { "$it GPa" } ?: "—", mat2.verifiedElasticModulusOrNull()?.let { "$it GPa" } ?: "—"),
                                Triple("Kayma Modülü (G)", mat1.verifiedShearModulusOrNull()?.let { "$it GPa" } ?: "—", mat2.verifiedShearModulusOrNull()?.let { "$it GPa" } ?: "—"),
                                Triple("Sertlik", mat1.verifiedHardnessOrNull() ?: "—", mat2.verifiedHardnessOrNull() ?: "—"),
                                Triple("Uzama %", "%${mat1.elongationPercent}", "%${mat2.elongationPercent}"),
                                Triple("Isıl İletkenlik", mat1.verifiedThermalConductivityOrNull()?.let { "$it W/mK" } ?: "—", mat2.verifiedThermalConductivityOrNull()?.let { "$it W/mK" } ?: "—"),
                                Triple("Genleşme (α)", mat1.verifiedThermalExpansionOrNull()?.toString() ?: "—", mat2.verifiedThermalExpansionOrNull()?.toString() ?: "—"),
                                Triple("Yorulma Limiti", mat1.verifiedFatigueLimitOrNull()?.let { "$it MPa" } ?: "—", mat2.verifiedFatigueLimitOrNull()?.let { "$it MPa" } ?: "—"),
                                Triple("Erime Noktası", mat1.verifiedMeltingPointOrNull()?.let { "$it °C" } ?: "—", mat2.verifiedMeltingPointOrNull()?.let { "$it °C" } ?: "—")
                            )

                            compareRows.forEach { (title, val1, val2) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(title, color = Color(0xFF9CA3AF), fontSize = 11.sp, modifier = Modifier.width(120.dp))
                                    Text(val1, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, modifier = Modifier.width(150.dp).padding(horizontal = 4.dp))
                                    Text(val2, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, modifier = Modifier.width(150.dp).padding(horizontal = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
