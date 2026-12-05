package com.example.ui.screens.civil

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.CalculationRepository
import com.example.data.repository.NoteRepository
import com.example.domain.civil.CIVIL_SOIL_STUDY_REQUIRED_NOTICE
import com.example.domain.civil.CivilConcreteClass
import com.example.domain.civil.CivilFoundationSoilCalculator
import com.example.domain.civil.CivilFoundationType
import com.example.domain.civil.CivilRebarGrade
import com.example.domain.civil.CivilSoilClass
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber

private val FOUNDATION_REBAR_DIAS = listOf(12, 14, 16, 18, 20)

@Composable
fun CivilFoundationContent(
    repository: CalculationRepository,
    noteRepository: NoteRepository? = null,
    onOpenUnitConverter: () -> Unit = {},
    onAskKaplanAi: (String) -> Unit = {}
) {
    var foundationType by remember { mutableStateOf(CivilFoundationType.ISOLATED_PAD) }
    var axialKnStr by remember { mutableStateOf("850") }
    var momentKnMStr by remember { mutableStateOf("65") }
    var qEmKpaStr by remember { mutableStateOf("") }
    var soilReportVerified by remember { mutableStateOf(false) }
    var widthBStr by remember { mutableStateOf("") }
    var lengthLStr by remember { mutableStateOf("") }
    var heightHStr by remember { mutableStateOf("0.55") }
    var excavationDepthStr by remember { mutableStateOf("1.60") }
    var marginStr by remember { mutableStateOf("0.50") }
    var leanConcreteStr by remember { mutableStateOf("0.10") }
    var concreteClass by remember { mutableStateOf(CivilConcreteClass.C30) }
    var rebarDiaMm by remember { mutableIntStateOf(14) }
    var soilClass by remember { mutableStateOf(CivilSoilClass.UNSPECIFIED) }
    var phiDegStr by remember { mutableStateOf("") }
    var cohesionStr by remember { mutableStateOf("") }
    var gammaStr by remember { mutableStateOf("") }
    var groundwaterStr by remember { mutableStateOf("") }

    var result by remember {
        mutableStateOf(
            CivilFoundationSoilCalculator.calculateFoundationAndExcavation(
                foundationType = CivilFoundationType.ISOLATED_PAD,
                axialLoadNKn = 850.0,
                momentMKnm = 65.0,
                soilReportVerified = false,
                allowableBearingKpa = null,
                footingLengthLM = null,
                footingWidthBM = null,
                footingHeightHM = 0.55,
                excavationDepthMeters = 1.60,
                workingMarginMeters = 0.50,
                leanConcreteThicknessMeters = 0.10
            )
        )
    }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun recompute() {
        result = CivilFoundationSoilCalculator.calculateFoundationAndExcavation(
            foundationType = foundationType,
            axialLoadNKn = parseCivilDouble(axialKnStr),
            momentMKnm = parseCivilDouble(momentKnMStr, 0.0),
            soilReportVerified = soilReportVerified,
            allowableBearingKpa = parseCivilDoubleOrNull(qEmKpaStr),
            footingLengthLM = parseCivilDoubleOrNull(lengthLStr),
            footingWidthBM = parseCivilDoubleOrNull(widthBStr),
            footingHeightHM = parseCivilDouble(heightHStr),
            excavationDepthMeters = parseCivilDouble(excavationDepthStr),
            workingMarginMeters = parseCivilDouble(marginStr, 0.50),
            leanConcreteThicknessMeters = parseCivilDouble(leanConcreteStr, 0.10),
            concreteClass = concreteClass,
            rebarGrade = CivilRebarGrade.B420C,
            rebarDiameterMm = rebarDiaMm,
            soilClass = soilClass,
            frictionAngleDeg = parseCivilDoubleOrNull(phiDegStr),
            cohesionKpa = parseCivilDoubleOrNull(cohesionStr),
            groundwaterDepthMeters = parseCivilDoubleOrNull(groundwaterStr),
            soilUnitWeightKnM3 = parseCivilDoubleOrNull(gammaStr)
        )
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
                            text = "Temel, Zemin & Kazı / Dolgu Hesaplamaları",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        CivilHonestyBanner(
                            title = "Zemin Etüdü Dürüstlük Kilidi",
                            message = CIVIL_SOIL_STUDY_REQUIRED_NOTICE,
                            accentColor = KaplanWarningAmber,
                            testTag = "civil_foundation_honesty_banner"
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        CivilOptionRow(
                            title = "Temel Tipi",
                            options = CivilFoundationType.entries.map { it.name to it.labelTr },
                            selectedKey = foundationType.name,
                            onSelect = {
                                foundationType = CivilFoundationType.valueOf(it)
                                isDirty = true
                            },
                            testTagPrefix = "civil_foundation_type"
                        )

                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = axialKnStr,
                                    onValueChange = { axialKnStr = it; isDirty = true },
                                    label = "Üst Yapı Eksenel Yükü (N)",
                                    unitSuffix = "kN",
                                    testTag = "input_found_n",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = momentKnMStr,
                                    onValueChange = { momentKnMStr = it; isDirty = true },
                                    label = "Eğilme Momenti (M)",
                                    unitSuffix = "kN·m",
                                    testTag = "input_found_m",
                                    modifier = mod
                                )
                            }
                        )

                        KaplanNumberField(
                            value = qEmKpaStr,
                            onValueChange = { qEmKpaStr = it; isDirty = true },
                            label = "Zemin Emniyet Gerilmesi (q_em)",
                            unitSuffix = "kPa",
                            helperText = "Zemin etüt raporundaki q_em (kN/m²) değerini girin (boşsa güvenlik hesabı bloklanır).",
                            testTag = "input_found_qem"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (soilReportVerified) KaplanSuccessGreen.copy(alpha = 0.14f)
                                    else KaplanWarningAmber.copy(alpha = 0.12f)
                                )
                                .clickable {
                                    soilReportVerified = !soilReportVerified
                                    isDirty = true
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Zemin Etüt Raporu ile Doğrulandı",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                                Text(
                                    text = if (soilReportVerified)
                                        "Saha raporu verisi teyit edildi."
                                    else
                                        "Doğrulanmadı — yalnızca ön tahmin gösterir.",
                                    color = Color(0xFFD4D8DF),
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = soilReportVerified,
                                onCheckedChange = {
                                    soilReportVerified = it
                                    isDirty = true
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = KaplanSuccessGreen,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = KaplanWarningAmber.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.testTag("switch_civil_soil_verified")
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = widthBStr,
                                    onValueChange = { widthBStr = it; isDirty = true },
                                    label = "Temel Eni B (boş=oto)",
                                    unitSuffix = "m",
                                    testTag = "input_found_b",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = lengthLStr,
                                    onValueChange = { lengthLStr = it; isDirty = true },
                                    label = if (foundationType == CivilFoundationType.STRIP_FOOTING) "Sürekli Boy L (boş=1 m)" else "Temel Boyu L (boş=oto)",
                                    unitSuffix = "m",
                                    testTag = "input_found_l",
                                    modifier = mod
                                )
                            }
                        )

                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = heightHStr,
                                    onValueChange = { heightHStr = it; isDirty = true },
                                    label = "Temel Yüksekliği (h)",
                                    unitSuffix = "m",
                                    testTag = "input_found_h",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = excavationDepthStr,
                                    onValueChange = { excavationDepthStr = it; isDirty = true },
                                    label = "Kazı Derinliği (H_kazı)",
                                    unitSuffix = "m",
                                    testTag = "input_found_exc_depth",
                                    modifier = mod
                                )
                            }
                        )

                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = marginStr,
                                    onValueChange = { marginStr = it; isDirty = true },
                                    label = "Kazı Çalışma Payı (c)",
                                    unitSuffix = "m",
                                    testTag = "input_found_margin",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = leanConcreteStr,
                                    onValueChange = { leanConcreteStr = it; isDirty = true },
                                    label = "Grobeton Kalınlığı",
                                    unitSuffix = "m",
                                    testTag = "input_found_lean",
                                    modifier = mod
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Temel Donatı Metrajı & Jeoteknik Giriş Verileri",
                            color = KaplanMetallicSilver,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                        CivilOptionRow(
                            title = "Temel Betonu",
                            options = CivilConcreteClass.entries.map { it.name to it.code },
                            selectedKey = concreteClass.name,
                            onSelect = {
                                concreteClass = CivilConcreteClass.valueOf(it)
                                isDirty = true
                            },
                            testTagPrefix = "civil_found_conc"
                        )
                        CivilOptionRow(
                            title = "Temel Alt Donatı Çapı (B420C)",
                            options = FOUNDATION_REBAR_DIAS.map { it.toString() to "Ø$it" },
                            selectedKey = rebarDiaMm.toString(),
                            onSelect = {
                                rebarDiaMm = it.toIntOrNull() ?: 14
                                isDirty = true
                            },
                            testTagPrefix = "civil_found_dia"
                        )
                        CivilOptionRow(
                            title = "TBDY 2018 Zemin Sınıfı (ops.)",
                            options = CivilSoilClass.entries.map { it.name to it.code },
                            selectedKey = soilClass.name,
                            onSelect = {
                                soilClass = CivilSoilClass.valueOf(it)
                                isDirty = true
                            },
                            testTagPrefix = "civil_soil_class"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = phiDegStr,
                                    onValueChange = { phiDegStr = it; isDirty = true },
                                    label = "Sürtünme Açısı φ (ops.)",
                                    unitSuffix = "°",
                                    testTag = "input_found_phi",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = cohesionStr,
                                    onValueChange = { cohesionStr = it; isDirty = true },
                                    label = "Kohezyon c (ops.)",
                                    unitSuffix = "kPa",
                                    testTag = "input_found_cohesion",
                                    modifier = mod
                                )
                            }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = gammaStr,
                                    onValueChange = { gammaStr = it; isDirty = true },
                                    label = "Zemin Birim Ağırlığı γ (ops.)",
                                    unitSuffix = "kN/m³",
                                    testTag = "input_found_gamma",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = groundwaterStr,
                                    onValueChange = { groundwaterStr = it; isDirty = true },
                                    label = "Yeraltı Suyu YAS (ops.)",
                                    unitSuffix = "m",
                                    testTag = "input_found_yas",
                                    modifier = mod
                                )
                            }
                        )

                        CivilCalculateButton(
                            isDirty = isDirty,
                            label = "Temel & Kazı Hesapla",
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
                    onAskKaplanAi = onAskKaplanAi
                )
            }
        }
    )
}
