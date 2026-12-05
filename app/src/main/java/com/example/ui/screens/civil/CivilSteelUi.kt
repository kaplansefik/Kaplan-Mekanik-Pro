package com.example.ui.screens.civil

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.CalculationRepository
import com.example.data.repository.NoteRepository
import com.example.domain.civil.CivilBoltDiameter
import com.example.domain.civil.CivilBoltGrade
import com.example.domain.civil.CivilSteelCalculator
import com.example.domain.civil.CivilSteelComparisonMetric
import com.example.domain.civil.CivilSteelFamily
import com.example.domain.civil.CivilSteelGrade
import com.example.domain.civil.CivilSteelSectionsCatalog
import com.example.domain.civil.SteelSectionProfile
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveHorizontalScrollBox
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSteelBorder
import com.example.ui.theme.KaplanWarningAmber

private enum class SteelSubMode(val labelTr: String) {
    PROFILE_BUCKLING("Profil Kesit & Burkulma"),
    COMPARISON("Profil Karşılaştırması"),
    CONNECTION("Basit Bulon & Kaynak")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CivilSteelContent(
    repository: CalculationRepository,
    noteRepository: NoteRepository? = null,
    onOpenUnitConverter: () -> Unit = {},
    onAskKaplanAi: (String) -> Unit = {}
) {
    var subMode by remember { mutableStateOf(SteelSubMode.PROFILE_BUCKLING) }

    // Profile inputs (A & B for comparison)
    var family by remember { mutableStateOf(CivilSteelFamily.IPE) }
    val familyProfiles = remember(family) { CivilSteelSectionsCatalog.profilesForFamily(family) }
    var selectedDesignation by remember { mutableStateOf("IPE 240") }
    var profileMenuExpanded by remember { mutableStateOf(false) }

    var familyB by remember { mutableStateOf(CivilSteelFamily.HEA) }
    val familyProfilesB = remember(familyB) { CivilSteelSectionsCatalog.profilesForFamily(familyB) }
    var selectedDesignationB by remember { mutableStateOf("HEA 200") }
    var profileMenuBExpanded by remember { mutableStateOf(false) }

    var steelGrade by remember { mutableStateOf(CivilSteelGrade.S275) }
    var isCompression by remember { mutableStateOf(true) }
    var axialKnStr by remember { mutableStateOf("180") }
    var momentKnMStr by remember { mutableStateOf("42") }
    var bucklingLenStr by remember { mutableStateOf("4.5") }
    var elementLenStr by remember { mutableStateOf("6.0") }

    // Connection inputs
    var connShearKnStr by remember { mutableStateOf("140") }
    var boltDiameter by remember { mutableStateOf(CivilBoltDiameter.M20) }
    var boltGrade by remember { mutableStateOf(CivilBoltGrade.B8_8) }
    var boltCountStr by remember { mutableStateOf("4") }
    var shearPlanesStr by remember { mutableStateOf("1") }
    var plateThickStr by remember { mutableStateOf("12") }
    var plateSteelGrade by remember { mutableStateOf(CivilSteelGrade.S275) }
    var weldThroatStr by remember { mutableStateOf("5") }
    var weldLenStr by remember { mutableStateOf("240") }

    val selectedProfile = remember(selectedDesignation) {
        CivilSteelSectionsCatalog.findByDesignation(selectedDesignation)
    }

    var result by remember {
        mutableStateOf(
            CivilSteelCalculator.calculateProfileStrengthAndBuckling(
                designation = "IPE 240",
                steelGrade = CivilSteelGrade.S275,
                axialForceKn = 180.0,
                isCompression = true,
                bendingMomentYKnM = 42.0,
                bucklingLengthMeters = 4.5,
                elementLengthMeters = 6.0
            )
        )
    }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun recompute() {
        result = when (subMode) {
            SteelSubMode.PROFILE_BUCKLING -> CivilSteelCalculator.calculateProfileStrengthAndBuckling(
                designation = selectedDesignation,
                steelGrade = steelGrade,
                axialForceKn = parseCivilDouble(axialKnStr),
                isCompression = isCompression,
                bendingMomentYKnM = parseCivilDouble(momentKnMStr, 0.0),
                bucklingLengthMeters = parseCivilDouble(bucklingLenStr),
                elementLengthMeters = parseCivilDouble(elementLenStr)
            )
            SteelSubMode.COMPARISON -> CivilSteelCalculator.compareProfiles(
                designationA = selectedDesignation,
                designationB = selectedDesignationB,
                steelGrade = steelGrade,
                axialForceKn = parseCivilDouble(axialKnStr),
                isCompression = isCompression,
                bendingMomentYKnM = parseCivilDouble(momentKnMStr, 0.0),
                bucklingLengthMeters = parseCivilDouble(bucklingLenStr),
                elementLengthMeters = parseCivilDouble(elementLenStr)
            )
            SteelSubMode.CONNECTION -> CivilSteelCalculator.calculateSimpleBoltAndWeldConnection(
                shearForceVEdKn = parseCivilDouble(connShearKnStr),
                boltDiameter = boltDiameter,
                boltGrade = boltGrade,
                boltCount = boltCountStr.trim().toIntOrNull() ?: -1,
                shearPlanes = shearPlanesStr.trim().toIntOrNull() ?: -1,
                plateThicknessMm = parseCivilDouble(plateThickStr),
                plateSteelGrade = plateSteelGrade,
                weldThroatAMm = parseCivilDouble(weldThroatStr),
                weldTotalLengthMm = parseCivilDouble(weldLenStr)
            )
        }
        isDirty = false
        isSaved = false
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Çelik Konstrüksiyon (TS EN 1993 / DIN 1025-1026)",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        CivilOptionRow(
                            title = "Analiz Modu",
                            options = SteelSubMode.entries.map { it.name to it.labelTr },
                            selectedKey = subMode.name,
                            onSelect = {
                                subMode = SteelSubMode.valueOf(it)
                                recompute()
                            },
                            testTagPrefix = "civil_steel_mode"
                        )

                        if (subMode == SteelSubMode.PROFILE_BUCKLING || subMode == SteelSubMode.COMPARISON) {
                            CivilOptionRow(
                                title = if (subMode == SteelSubMode.COMPARISON) "Profil A Ailesi" else "Standart Profil Ailesi",
                                options = CivilSteelFamily.entries.map { it.name to it.labelTr },
                                selectedKey = family.name,
                                onSelect = { newFam ->
                                    family = CivilSteelFamily.valueOf(newFam)
                                    val defaultFirst = CivilSteelSectionsCatalog.profilesForFamily(family)
                                        .getOrNull(6)?.designation
                                        ?: CivilSteelSectionsCatalog.profilesForFamily(family).first().designation
                                    selectedDesignation = defaultFirst
                                    isDirty = true
                                },
                                testTagPrefix = "civil_steel_family"
                            )

                            ExposedDropdownMenuBox(
                                expanded = profileMenuExpanded,
                                onExpandedChange = { profileMenuExpanded = !profileMenuExpanded },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                OutlinedTextField(
                                    value = selectedDesignation,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = {
                                        Text(
                                            if (subMode == SteelSubMode.COMPARISON) "Profil A Seçimi" else "Doğrulanmış Profil Kesiti Seçimi",
                                            fontSize = 12.sp
                                        )
                                    },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = profileMenuExpanded) },
                                    colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                        .testTag("dropdown_civil_steel_profile")
                                )
                                ExposedDropdownMenu(
                                    expanded = profileMenuExpanded,
                                    onDismissRequest = { profileMenuExpanded = false }
                                ) {
                                    familyProfiles.forEach { prof ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "${prof.designation} (${prof.massKgPerM} kg/m • W_y=${prof.wyElCm3} cm³)",
                                                    fontSize = 12.5.sp
                                                )
                                            },
                                            onClick = {
                                                selectedDesignation = prof.designation
                                                profileMenuExpanded = false
                                                isDirty = true
                                            },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }
                            }

                            if (subMode == SteelSubMode.COMPARISON) {
                                CivilOptionRow(
                                    title = "Karşılaştırma Profili B Ailesi",
                                    options = CivilSteelFamily.entries.map { it.name to it.labelTr },
                                    selectedKey = familyB.name,
                                    onSelect = { newFam ->
                                        familyB = CivilSteelFamily.valueOf(newFam)
                                        val defaultFirst = CivilSteelSectionsCatalog.profilesForFamily(familyB)
                                            .getOrNull(5)?.designation
                                            ?: CivilSteelSectionsCatalog.profilesForFamily(familyB).first().designation
                                        selectedDesignationB = defaultFirst
                                        isDirty = true
                                    },
                                    testTagPrefix = "civil_steel_family_b"
                                )
                                ExposedDropdownMenuBox(
                                    expanded = profileMenuBExpanded,
                                    onExpandedChange = { profileMenuBExpanded = !profileMenuBExpanded },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    OutlinedTextField(
                                        value = selectedDesignationB,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Profil B Seçimi", fontSize = 12.sp) },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = profileMenuBExpanded) },
                                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                                        modifier = Modifier
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                            .fillMaxWidth()
                                            .testTag("dropdown_civil_steel_profile_b")
                                    )
                                    ExposedDropdownMenu(
                                        expanded = profileMenuBExpanded,
                                        onDismissRequest = { profileMenuBExpanded = false }
                                    ) {
                                        familyProfilesB.forEach { prof ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        "${prof.designation} (${prof.massKgPerM} kg/m • W_y=${prof.wyElCm3} cm³)",
                                                        fontSize = 12.5.sp
                                                    )
                                                },
                                                onClick = {
                                                    selectedDesignationB = prof.designation
                                                    profileMenuBExpanded = false
                                                    isDirty = true
                                                },
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            CivilOptionRow(
                                title = "Çelik Kalitesi",
                                options = CivilSteelGrade.entries.map { it.name to "${it.code} (${it.fyMpa.toInt()} MPa)" },
                                selectedKey = steelGrade.name,
                                onSelect = {
                                    steelGrade = CivilSteelGrade.valueOf(it)
                                    isDirty = true
                                },
                                testTagPrefix = "civil_steel_grade"
                            )

                            CivilOptionRow(
                                title = "Eksenel Kuvvet Yönü",
                                options = listOf("COMP" to "Basınç + Burkulma", "TENS" to "Çekme"),
                                selectedKey = if (isCompression) "COMP" else "TENS",
                                onSelect = {
                                    isCompression = (it == "COMP")
                                    isDirty = true
                                },
                                testTagPrefix = "civil_steel_dir"
                            )

                            ResponsiveTwoColumnPair(
                                first = { mod ->
                                    KaplanNumberField(
                                        value = axialKnStr,
                                        onValueChange = { axialKnStr = it; isDirty = true },
                                        label = "Eksenel Kuvvet (N_Ed)",
                                        unitSuffix = "kN",
                                        testTag = "input_steel_axial",
                                        modifier = mod
                                    )
                                },
                                second = { mod ->
                                    KaplanNumberField(
                                        value = momentKnMStr,
                                        onValueChange = { momentKnMStr = it; isDirty = true },
                                        label = "Eğilme Momenti (M_y,Ed)",
                                        unitSuffix = "kN·m",
                                        testTag = "input_steel_moment",
                                        modifier = mod
                                    )
                                }
                            )
                            ResponsiveTwoColumnPair(
                                first = { mod ->
                                    KaplanNumberField(
                                        value = bucklingLenStr,
                                        onValueChange = { bucklingLenStr = it; isDirty = true },
                                        label = "Burkulma Boyu (L_cr)",
                                        unitSuffix = "m",
                                        testTag = "input_steel_lcr",
                                        modifier = mod
                                    )
                                },
                                second = { mod ->
                                    KaplanNumberField(
                                        value = elementLenStr,
                                        onValueChange = { elementLenStr = it; isDirty = true },
                                        label = "Eleman Boyu (L)",
                                        unitSuffix = "m",
                                        testTag = "input_steel_len",
                                        modifier = mod
                                    )
                                }
                            )
                        } else {
                            KaplanNumberField(
                                value = connShearKnStr,
                                onValueChange = { connShearKnStr = it; isDirty = true },
                                label = "Bağlantı Kesme Kuvveti (V_Ed)",
                                unitSuffix = "kN",
                                testTag = "input_conn_ved"
                            )
                            CivilOptionRow(
                                title = "Bulon Çapı",
                                options = CivilBoltDiameter.entries.map { it.name to it.label },
                                selectedKey = boltDiameter.name,
                                onSelect = {
                                    boltDiameter = CivilBoltDiameter.valueOf(it)
                                    isDirty = true
                                },
                                testTagPrefix = "civil_bolt_dia"
                            )
                            CivilOptionRow(
                                title = "Bulon Kalitesi",
                                options = CivilBoltGrade.entries.map { it.name to it.code },
                                selectedKey = boltGrade.name,
                                onSelect = {
                                    boltGrade = CivilBoltGrade.valueOf(it)
                                    isDirty = true
                                },
                                testTagPrefix = "civil_bolt_grade"
                            )
                            ResponsiveTwoColumnPair(
                                first = { mod ->
                                    KaplanNumberField(
                                        value = boltCountStr,
                                        onValueChange = { boltCountStr = it; isDirty = true },
                                        label = "Bulon Adedi",
                                        unitSuffix = "adet",
                                        testTag = "input_conn_bolts",
                                        modifier = mod
                                    )
                                },
                                second = { mod ->
                                    KaplanNumberField(
                                        value = shearPlanesStr,
                                        onValueChange = { shearPlanesStr = it; isDirty = true },
                                        label = "Kesme Düzlemi (1 veya 2)",
                                        unitSuffix = "düzlem",
                                        testTag = "input_conn_planes",
                                        modifier = mod
                                    )
                                }
                            )
                            CivilOptionRow(
                                title = "Bağlantı Levhası Çelik Kalitesi",
                                options = CivilSteelGrade.entries.map { it.name to it.code },
                                selectedKey = plateSteelGrade.name,
                                onSelect = {
                                    plateSteelGrade = CivilSteelGrade.valueOf(it)
                                    isDirty = true
                                },
                                testTagPrefix = "civil_plate_grade"
                            )
                            ResponsiveTwoColumnPair(
                                first = { mod ->
                                    KaplanNumberField(
                                        value = plateThickStr,
                                        onValueChange = { plateThickStr = it; isDirty = true },
                                        label = "Levha Kalınlığı (t_p)",
                                        unitSuffix = "mm",
                                        testTag = "input_conn_tp",
                                        modifier = mod
                                    )
                                },
                                second = { mod ->
                                    KaplanNumberField(
                                        value = weldThroatStr,
                                        onValueChange = { weldThroatStr = it; isDirty = true },
                                        label = "Köşe Kaynak Boğazı (a)",
                                        unitSuffix = "mm",
                                        testTag = "input_conn_weld_a",
                                        modifier = mod
                                    )
                                }
                            )
                            KaplanNumberField(
                                value = weldLenStr,
                                onValueChange = { weldLenStr = it; isDirty = true },
                                label = "Toplam Etkin Kaynak Boyu (L_w)",
                                unitSuffix = "mm",
                                testTag = "input_conn_weld_lw"
                            )
                        }

                        CivilCalculateButton(
                            isDirty = isDirty,
                            label = "Çelik Konstrüksiyon Hesapla",
                            onClick = { recompute() }
                        )
                    }
                }
            }
        },
        rightContent = {
            item {
                CivilResultPane(
                    result = result,
                    repository = repository,
                    noteRepository = noteRepository,
                    isSaved = isSaved,
                    onSavedStateChange = { isSaved = it },
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi,
                    extraVisualContent = {
                        if (subMode == SteelSubMode.PROFILE_BUCKLING && selectedProfile != null) {
                            SteelProfileCatalogTableCard(profile = selectedProfile)
                            Spacer(modifier = Modifier.height(8.dp))
                        } else if (subMode == SteelSubMode.COMPARISON && result.comparisonMetrics.isNotEmpty()) {
                            SteelProfileComparisonCard(
                                designationA = selectedDesignation,
                                designationB = selectedDesignationB,
                                metrics = result.comparisonMetrics
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                )
            }
        }
    )
}

@Composable
private fun SteelProfileCatalogTableCard(profile: SteelSectionProfile) {
    KaplanMetallicCard(
        accentColor = KaplanSteelBorder,
        cornerRadius = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("civil_steel_catalog_table")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Doğrulanmış Kesit Tablosu • ${profile.designation}",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            ResponsiveHorizontalScrollBox {
                Row(
                    modifier = Modifier
                        .background(Color(0xFF17191F), RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TableCell("h (mm)", "${profile.heightMm.toInt()}")
                    TableCell("b (mm)", "${profile.widthMm.toInt()}")
                    TableCell("tw/tf (mm)", "${profile.webThicknessMm}/${profile.flangeThicknessMm}")
                    TableCell("G (kg/m)", "${profile.massKgPerM}")
                    TableCell("A (cm²)", "${profile.areaCm2}")
                    TableCell("Iy (cm⁴)", "${profile.iyCm4}")
                    TableCell("Wy (cm³)", "${profile.wyElCm3}")
                    TableCell("Iz (cm⁴)", "${profile.izCm4}")
                    TableCell("Wz (cm³)", "${profile.wzElCm3}")
                }
            }
        }
    }
}

@Composable
private fun TableCell(header: String, value: String) {
    Column {
        Text(text = header, color = Color(0xFF9CA3AF), fontSize = 10.sp)
        Text(text = value, color = KaplanMetallicSilver, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun SteelProfileComparisonCard(
    designationA: String,
    designationB: String,
    metrics: List<CivilSteelComparisonMetric>
) {
    KaplanMetallicCard(
        accentColor = KaplanSteelBorder,
        cornerRadius = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("civil_steel_comparison_table")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Profil Karşılaştırması • $designationA vs $designationB",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            ResponsiveHorizontalScrollBox {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier
                            .background(Color(0xFF17191F), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Özellik", color = Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(135.dp))
                        Text(designationA, color = KaplanMetallicSilver, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(85.dp))
                        Text(designationB, color = KaplanWarningAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(85.dp))
                        Text("Fark (B − A)", color = Color(0xFFE5E7EB), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(115.dp))
                    }
                    metrics.forEach { m ->
                        Row(
                            modifier = Modifier
                                .background(Color(0xFF111317), RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("${m.labelTr}${if (m.unit.isNotBlank()) " (${m.unit})" else ""}", color = Color(0xFFD4D8DF), fontSize = 11.sp, modifier = Modifier.width(135.dp))
                            Text(m.valueAText, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(85.dp))
                            Text(m.valueBText, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(85.dp))
                            Text(m.deltaText, color = KaplanMetallicSilver, fontSize = 11.sp, modifier = Modifier.width(115.dp))
                        }
                    }
                }
            }
        }
    }
}
