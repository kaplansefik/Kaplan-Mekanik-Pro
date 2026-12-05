package com.example.ui.screens.civil

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.CalculationRepository
import com.example.data.repository.NoteRepository
import com.example.domain.civil.CivilConcreteCalculator
import com.example.domain.civil.CivilConcreteClass
import com.example.domain.civil.CivilRcSubMode
import com.example.domain.civil.CivilRebarGrade
import com.example.domain.civil.CivilSlabContinuity
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair

private val REBAR_DIAMETERS = listOf(8, 10, 12, 14, 16, 18, 20, 22, 25, 28, 32)

@Composable
fun CivilConcreteContent(
    repository: CalculationRepository,
    noteRepository: NoteRepository? = null,
    onOpenUnitConverter: () -> Unit = {},
    onAskKaplanAi: (String) -> Unit = {}
) {
    var mode by remember { mutableStateOf(CivilRcSubMode.BEAM) }
    var concreteClass by remember { mutableStateOf(CivilConcreteClass.C30) }
    var rebarGrade by remember { mutableStateOf(CivilRebarGrade.B420C) }
    var barDiaMm by remember { mutableIntStateOf(16) }

    // Beam inputs
    var beamSpanStr by remember { mutableStateOf("5.0") }
    var beamMomentStr by remember { mutableStateOf("110") }
    var beamBwStr by remember { mutableStateOf("300") }
    var beamHStr by remember { mutableStateOf("") }
    var beamCoverStr by remember { mutableStateOf("30") }

    // Column inputs
    var colNdStr by remember { mutableStateOf("1250") }
    var colBStr by remember { mutableStateOf("400") }
    var colHStr by remember { mutableStateOf("500") }
    var colHeightStr by remember { mutableStateOf("3.2") }

    // Slab inputs
    var slabShortStr by remember { mutableStateOf("4.2") }
    var slabLongStr by remember { mutableStateOf("5.4") }
    var slabContinuity by remember { mutableStateOf(CivilSlabContinuity.TWO_WAY_SLAB) }
    var slabMomentStr by remember { mutableStateOf("14.5") }

    // Rebar metraj inputs
    var metrajBarCountStr by remember { mutableStateOf("8") }
    var metrajBarLenStr by remember { mutableStateOf("6.0") }
    var metrajConcVolStr by remember { mutableStateOf("1.25") }
    var metrajDistWidthStr by remember { mutableStateOf("") }

    var result by remember {
        mutableStateOf(
            CivilConcreteCalculator.calculateBeamSizingAndRebar(
                spanMeters = 5.0,
                designMomentKnM = 110.0,
                beamWidthMm = 300.0,
                beamHeightMm = null,
                coverMm = 30.0,
                concreteClass = CivilConcreteClass.C30,
                rebarGrade = CivilRebarGrade.B420C,
                preferredBarDiameterMm = 16
            )
        )
    }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun recompute() {
        result = when (mode) {
            CivilRcSubMode.BEAM -> CivilConcreteCalculator.calculateBeamSizingAndRebar(
                spanMeters = parseCivilDouble(beamSpanStr),
                designMomentKnM = parseCivilDouble(beamMomentStr),
                beamWidthMm = parseCivilDoubleOrNull(beamBwStr),
                beamHeightMm = parseCivilDoubleOrNull(beamHStr),
                coverMm = parseCivilDouble(beamCoverStr, 30.0),
                concreteClass = concreteClass,
                rebarGrade = rebarGrade,
                preferredBarDiameterMm = barDiaMm
            )
            CivilRcSubMode.COLUMN -> CivilConcreteCalculator.calculateColumnSection(
                axialLoadNdKn = parseCivilDouble(colNdStr),
                columnWidthMm = parseCivilDouble(colBStr),
                columnDepthMm = parseCivilDouble(colHStr),
                columnHeightMeters = parseCivilDouble(colHeightStr),
                concreteClass = concreteClass,
                rebarGrade = rebarGrade,
                rebarDiameterMm = barDiaMm
            )
            CivilRcSubMode.SLAB -> CivilConcreteCalculator.calculateSlabThicknessAndRebar(
                shortSpanMeters = parseCivilDouble(slabShortStr),
                longSpanMeters = parseCivilDouble(slabLongStr),
                continuity = slabContinuity,
                momentPerMeterKnM = parseCivilDouble(slabMomentStr),
                concreteClass = concreteClass,
                rebarGrade = rebarGrade,
                rebarDiameterMm = barDiaMm
            )
            CivilRcSubMode.REBAR_METRAJ -> CivilConcreteCalculator.calculateRebarAndConcreteQuantity(
                barDiameterMm = barDiaMm,
                barCount = metrajBarCountStr.trim().toIntOrNull() ?: -1,
                barLengthMeters = parseCivilDouble(metrajBarLenStr),
                concreteVolumeM3 = parseCivilDouble(metrajConcVolStr, 0.0),
                distributionWidthMeters = parseCivilDoubleOrNull(metrajDistWidthStr)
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
                            text = "Betonarme Hesaplamaları (TS 500 & TBDY 2018)",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        CivilOptionRow(
                            title = "Hesap Modülü",
                            options = CivilRcSubMode.entries.map { it.name to it.labelTr },
                            selectedKey = mode.name,
                            onSelect = {
                                mode = CivilRcSubMode.valueOf(it)
                                if (mode == CivilRcSubMode.SLAB && barDiaMm > 14) {
                                    barDiaMm = 10
                                } else if (mode == CivilRcSubMode.BEAM && barDiaMm < 12) {
                                    barDiaMm = 16
                                }
                                recompute()
                            },
                            testTagPrefix = "civil_rc_mode"
                        )

                        if (mode != CivilRcSubMode.REBAR_METRAJ) {
                            CivilOptionRow(
                                title = "Beton Sınıfı",
                                options = CivilConcreteClass.entries.map { it.name to it.code },
                                selectedKey = concreteClass.name,
                                onSelect = {
                                    concreteClass = CivilConcreteClass.valueOf(it)
                                    isDirty = true
                                },
                                testTagPrefix = "civil_conc_class"
                            )
                            CivilOptionRow(
                                title = "Donatı Çeliği Sınıfı",
                                options = CivilRebarGrade.entries.map { it.name to it.code },
                                selectedKey = rebarGrade.name,
                                onSelect = {
                                    rebarGrade = CivilRebarGrade.valueOf(it)
                                    isDirty = true
                                },
                                testTagPrefix = "civil_rebar_grade"
                            )
                        }

                        CivilOptionRow(
                            title = "Donatı Çapı (Ø mm)",
                            options = REBAR_DIAMETERS.map { it.toString() to "Ø$it" },
                            selectedKey = barDiaMm.toString(),
                            onSelect = {
                                barDiaMm = it.toIntOrNull() ?: 16
                                isDirty = true
                            },
                            testTagPrefix = "civil_rebar_dia"
                        )

                        when (mode) {
                            CivilRcSubMode.BEAM -> {
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = beamSpanStr,
                                            onValueChange = { beamSpanStr = it; isDirty = true },
                                            label = "Kiriş Açıklığı (L)",
                                            unitSuffix = "m",
                                            testTag = "input_rc_beam_span",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = beamMomentStr,
                                            onValueChange = { beamMomentStr = it; isDirty = true },
                                            label = "Tasarım Momenti (M_d)",
                                            unitSuffix = "kN·m",
                                            testTag = "input_rc_beam_md",
                                            modifier = mod
                                        )
                                    }
                                )
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = beamBwStr,
                                            onValueChange = { beamBwStr = it; isDirty = true },
                                            label = "Gövde Genişliği (b_w)",
                                            unitSuffix = "mm",
                                            testTag = "input_rc_beam_bw",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = beamHStr,
                                            onValueChange = { beamHStr = it; isDirty = true },
                                            label = "Yükseklik h (boş=oto L/11)",
                                            unitSuffix = "mm",
                                            testTag = "input_rc_beam_h",
                                            modifier = mod
                                        )
                                    }
                                )
                                KaplanNumberField(
                                    value = beamCoverStr,
                                    onValueChange = { beamCoverStr = it; isDirty = true },
                                    label = "Net Paspayı (c)",
                                    unitSuffix = "mm",
                                    testTag = "input_rc_beam_cover"
                                )
                            }

                            CivilRcSubMode.COLUMN -> {
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = colNdStr,
                                            onValueChange = { colNdStr = it; isDirty = true },
                                            label = "Eksenel Yük (N_d)",
                                            unitSuffix = "kN",
                                            testTag = "input_rc_col_nd",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = colHeightStr,
                                            onValueChange = { colHeightStr = it; isDirty = true },
                                            label = "Kolon Boyu (H)",
                                            unitSuffix = "m",
                                            testTag = "input_rc_col_height",
                                            modifier = mod
                                        )
                                    }
                                )
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = colBStr,
                                            onValueChange = { colBStr = it; isDirty = true },
                                            label = "Kolon Genişliği (b)",
                                            unitSuffix = "mm",
                                            testTag = "input_rc_col_b",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = colHStr,
                                            onValueChange = { colHStr = it; isDirty = true },
                                            label = "Kolon Derinliği (h)",
                                            unitSuffix = "mm",
                                            testTag = "input_rc_col_h",
                                            modifier = mod
                                        )
                                    }
                                )
                            }

                            CivilRcSubMode.SLAB -> {
                                CivilOptionRow(
                                    title = "Döşeme Çalışma Durumu",
                                    options = CivilSlabContinuity.entries.map { it.name to it.labelTr },
                                    selectedKey = slabContinuity.name,
                                    onSelect = {
                                        slabContinuity = CivilSlabContinuity.valueOf(it)
                                        isDirty = true
                                    },
                                    testTagPrefix = "civil_slab_cont"
                                )
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = slabShortStr,
                                            onValueChange = { slabShortStr = it; isDirty = true },
                                            label = "Kısa Açıklık (L_n)",
                                            unitSuffix = "m",
                                            testTag = "input_rc_slab_ln",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = slabLongStr,
                                            onValueChange = { slabLongStr = it; isDirty = true },
                                            label = "Uzun Açıklık (L_u)",
                                            unitSuffix = "m",
                                            testTag = "input_rc_slab_lu",
                                            modifier = mod
                                        )
                                    }
                                )
                                KaplanNumberField(
                                    value = slabMomentStr,
                                    onValueChange = { slabMomentStr = it; isDirty = true },
                                    label = "1 m Şerit Tasarım Momenti (m_d)",
                                    unitSuffix = "kN·m/m",
                                    testTag = "input_rc_slab_md"
                                )
                            }

                            CivilRcSubMode.REBAR_METRAJ -> {
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = metrajBarCountStr,
                                            onValueChange = { metrajBarCountStr = it; isDirty = true },
                                            label = "Donatı Adedi",
                                            unitSuffix = "adet",
                                            testTag = "input_rc_metraj_count",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = metrajBarLenStr,
                                            onValueChange = { metrajBarLenStr = it; isDirty = true },
                                            label = "Tekil Çubuk Boyu",
                                            unitSuffix = "m",
                                            testTag = "input_rc_metraj_len",
                                            modifier = mod
                                        )
                                    }
                                )
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = metrajConcVolStr,
                                            onValueChange = { metrajConcVolStr = it; isDirty = true },
                                            label = "Beton Hacmi (oran için)",
                                            unitSuffix = "m³",
                                            testTag = "input_rc_metraj_vol",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = metrajDistWidthStr,
                                            onValueChange = { metrajDistWidthStr = it; isDirty = true },
                                            label = "Dağıtım Genişliği (ops.)",
                                            unitSuffix = "m",
                                            helperText = "Girilirse s (cm) aralık hesaplar",
                                            testTag = "input_rc_metraj_dist_width",
                                            modifier = mod
                                        )
                                    }
                                )
                            }
                        }

                        CivilCalculateButton(
                            isDirty = isDirty,
                            label = "Betonarme Hesapla",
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
