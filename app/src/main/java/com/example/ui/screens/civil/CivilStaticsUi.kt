package com.example.ui.screens.civil

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.CalculationRepository
import com.example.data.repository.NoteRepository
import com.example.domain.civil.CivilBeamSupportType
import com.example.domain.civil.CivilDiagramPoint
import com.example.domain.civil.CivilLoadType
import com.example.domain.civil.CivilSectionShape
import com.example.domain.civil.CivilStaticsCalculator
import com.example.domain.civil.fmtCivil
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanSteelBorder
import com.example.ui.theme.KaplanWarningAmber
import kotlin.math.abs
import kotlin.math.max

@Composable
fun CivilStaticsContent(
    repository: CalculationRepository,
    noteRepository: NoteRepository? = null,
    onOpenUnitConverter: () -> Unit = {},
    onAskKaplanAi: (String) -> Unit = {}
) {
    var supportType by remember { mutableStateOf(CivilBeamSupportType.SIMPLY_SUPPORTED) }
    var loadType by remember { mutableStateOf(CivilLoadType.COMBINED) }
    var spanStr by remember { mutableStateOf("6.0") }
    var udlStr by remember { mutableStateOf("18.0") }
    var pointLoadStr by remember { mutableStateOf("35.0") }
    var pointDistStr by remember { mutableStateOf("3.0") }
    var axialStr by remember { mutableStateOf("0") }
    var sectionShape by remember { mutableStateOf(CivilSectionShape.RECTANGULAR) }
    var dim1Str by remember { mutableStateOf("300") }
    var dim2Str by remember { mutableStateOf("500") }
    var dim3Str by remember { mutableStateOf("12") }
    var dim4Str by remember { mutableStateOf("450") }
    var eGpaStr by remember { mutableStateOf("32") }
    var sigmaAllowStr by remember { mutableStateOf("") }

    var result by remember {
        mutableStateOf(
            CivilStaticsCalculator.calculateBeamAndStrength(
                supportType = CivilBeamSupportType.SIMPLY_SUPPORTED,
                loadType = CivilLoadType.COMBINED,
                spanMeters = 6.0,
                udlKnPerM = 18.0,
                pointLoadKn = 35.0,
                pointLoadDistanceMeters = 3.0,
                axialForceKn = 0.0,
                sectionShape = CivilSectionShape.RECTANGULAR,
                dim1Mm = 300.0,
                dim2Mm = 500.0,
                elasticModulusGpa = 32.0
            )
        )
    }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun recompute() {
        result = CivilStaticsCalculator.calculateBeamAndStrength(
            supportType = supportType,
            loadType = loadType,
            spanMeters = parseCivilDouble(spanStr),
            udlKnPerM = if (loadType == CivilLoadType.POINT_LOAD) 0.0 else parseCivilDouble(udlStr),
            pointLoadKn = if (loadType == CivilLoadType.UNIFORM_UDL) 0.0 else parseCivilDouble(pointLoadStr),
            pointLoadDistanceMeters = if (loadType == CivilLoadType.UNIFORM_UDL) 0.0 else parseCivilDouble(pointDistStr),
            axialForceKn = parseCivilDouble(axialStr, 0.0),
            sectionShape = sectionShape,
            dim1Mm = parseCivilDouble(dim1Str),
            dim2Mm = parseCivilDouble(dim2Str, 0.0),
            dim3Mm = parseCivilDouble(dim3Str, 0.0),
            dim4Mm = parseCivilDouble(dim4Str, 0.0),
            elasticModulusGpa = parseCivilDouble(eGpaStr),
            allowableStressMpa = parseCivilDoubleOrNull(sigmaAllowStr)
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
                            text = "Kiriş Statik & Kesit Mukavemeti",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        CivilOptionRow(
                            title = "Mesnet Koşulu",
                            options = CivilBeamSupportType.entries.map { it.name to it.labelTr },
                            selectedKey = supportType.name,
                            onSelect = {
                                supportType = CivilBeamSupportType.valueOf(it)
                                isDirty = true
                            },
                            testTagPrefix = "civil_support"
                        )
                        CivilOptionRow(
                            title = "Yükleme Tipi",
                            options = CivilLoadType.entries.map { it.name to it.labelTr },
                            selectedKey = loadType.name,
                            onSelect = {
                                loadType = CivilLoadType.valueOf(it)
                                isDirty = true
                            },
                            testTagPrefix = "civil_load"
                        )

                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = spanStr,
                                    onValueChange = { spanStr = it; isDirty = true },
                                    label = "Açıklık (L)",
                                    unitSuffix = "m",
                                    testTag = "input_civil_span",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = axialStr,
                                    onValueChange = { axialStr = it; isDirty = true },
                                    label = "Normal Kuvvet (N)",
                                    unitSuffix = "kN",
                                    testTag = "input_civil_axial",
                                    modifier = mod
                                )
                            }
                        )

                        if (loadType != CivilLoadType.POINT_LOAD) {
                            KaplanNumberField(
                                value = udlStr,
                                onValueChange = { udlStr = it; isDirty = true },
                                label = "Yayılı Yük (q)",
                                unitSuffix = "kN/m",
                                testTag = "input_civil_udl"
                            )
                        }

                        if (loadType != CivilLoadType.UNIFORM_UDL) {
                            ResponsiveTwoColumnPair(
                                first = { mod ->
                                    KaplanNumberField(
                                        value = pointLoadStr,
                                        onValueChange = { pointLoadStr = it; isDirty = true },
                                        label = "Tekil Yük (P)",
                                        unitSuffix = "kN",
                                        testTag = "input_civil_point_p",
                                        modifier = mod
                                    )
                                },
                                second = { mod ->
                                    KaplanNumberField(
                                        value = pointDistStr,
                                        onValueChange = { pointDistStr = it; isDirty = true },
                                        label = "Sol Mesnetten Mesafe (a)",
                                        unitSuffix = "m",
                                        testTag = "input_civil_point_a",
                                        modifier = mod
                                    )
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        CivilOptionRow(
                            title = "Kesit Geometrisi (Atalet Momenti I_y & Kesit Modülü W_y)",
                            options = CivilSectionShape.entries.map { it.name to it.labelTr },
                            selectedKey = sectionShape.name,
                            onSelect = {
                                sectionShape = CivilSectionShape.valueOf(it)
                                isDirty = true
                            },
                            testTagPrefix = "civil_section"
                        )

                        when (sectionShape) {
                            CivilSectionShape.RECTANGULAR -> ResponsiveTwoColumnPair(
                                first = { mod ->
                                    KaplanNumberField(
                                        value = dim1Str,
                                        onValueChange = { dim1Str = it; isDirty = true },
                                        label = "Genişlik (b)",
                                        unitSuffix = "mm",
                                        testTag = "input_civil_sec_d1",
                                        modifier = mod
                                    )
                                },
                                second = { mod ->
                                    KaplanNumberField(
                                        value = dim2Str,
                                        onValueChange = { dim2Str = it; isDirty = true },
                                        label = "Yükseklik (h)",
                                        unitSuffix = "mm",
                                        testTag = "input_civil_sec_d2",
                                        modifier = mod
                                    )
                                }
                            )
                            CivilSectionShape.CIRCULAR -> KaplanNumberField(
                                value = dim1Str,
                                onValueChange = { dim1Str = it; isDirty = true },
                                label = "Kesit Çapı (D)",
                                unitSuffix = "mm",
                                testTag = "input_civil_sec_d1"
                            )
                            CivilSectionShape.HOLLOW_BOX -> {
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = dim1Str,
                                            onValueChange = { dim1Str = it; isDirty = true },
                                            label = "Dış Genişlik (B)",
                                            unitSuffix = "mm",
                                            testTag = "input_civil_sec_d1",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = dim2Str,
                                            onValueChange = { dim2Str = it; isDirty = true },
                                            label = "Dış Yükseklik (H)",
                                            unitSuffix = "mm",
                                            testTag = "input_civil_sec_d2",
                                            modifier = mod
                                        )
                                    }
                                )
                                KaplanNumberField(
                                    value = dim3Str,
                                    onValueChange = { dim3Str = it; isDirty = true },
                                    label = "Et Kalınlığı (t)",
                                    unitSuffix = "mm",
                                    testTag = "input_civil_sec_d3"
                                )
                            }
                            CivilSectionShape.T_SECTION -> {
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = dim1Str,
                                            onValueChange = { dim1Str = it; isDirty = true },
                                            label = "Başlık Genişliği (b_f)",
                                            unitSuffix = "mm",
                                            testTag = "input_civil_sec_d1",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = dim2Str,
                                            onValueChange = { dim2Str = it; isDirty = true },
                                            label = "Başlık Kalınlığı (t_f)",
                                            unitSuffix = "mm",
                                            testTag = "input_civil_sec_d2",
                                            modifier = mod
                                        )
                                    }
                                )
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = dim3Str,
                                            onValueChange = { dim3Str = it; isDirty = true },
                                            label = "Gövde Genişliği (b_w)",
                                            unitSuffix = "mm",
                                            testTag = "input_civil_sec_d3",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = dim4Str,
                                            onValueChange = { dim4Str = it; isDirty = true },
                                            label = "Toplam Yükseklik (h)",
                                            unitSuffix = "mm",
                                            testTag = "input_civil_sec_d4",
                                            modifier = mod
                                        )
                                    }
                                )
                            }
                        }

                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = eGpaStr,
                                    onValueChange = { eGpaStr = it; isDirty = true },
                                    label = "Elastisite Modülü (E)",
                                    unitSuffix = "GPa",
                                    helperText = "Beton ~30-34, Çelik 210 GPa",
                                    testTag = "input_civil_e_gpa",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                     value = sigmaAllowStr,
                                     onValueChange = { sigmaAllowStr = it; isDirty = true },
                                     label = "Emniyet Gerilmesi σ_em (SF)",
                                     unitSuffix = "MPa",
                                     helperText = "Opsiyonel — SF = σ_em / σ_max hesabı",
                                     testTag = "input_civil_sigma_allow",
                                     modifier = mod
                                 )
                            }
                        )

                        CivilCalculateButton(
                            isDirty = isDirty,
                            label = "Statik & Mukavemet Hesapla",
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
                        if (result.diagramPoints.isNotEmpty() && result.spanMeters > 0.0) {
                            CivilBeamDiagramsCard(
                                points = result.diagramPoints,
                                spanMeters = result.spanMeters
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                )
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CivilBeamDiagramsCard(
    points: List<CivilDiagramPoint>,
    spanMeters: Double
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val diagramHeight = if (layoutInfo.isUltraNarrowPhone) 115.dp else 135.dp

    val maxShearAbs = remember(points) {
        points.maxOfOrNull { abs(it.shearKn) }?.coerceAtLeast(1e-6) ?: 1.0
    }
    val maxMomentAbs = remember(points) {
        points.maxOfOrNull { abs(it.momentKnM) }?.coerceAtLeast(1e-6) ?: 1.0
    }

    KaplanMetallicCard(
        accentColor = KaplanSteelBorder,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("civil_sfd_bmd_diagram_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Kesme (V) ve Eğilme Momenti (M) Diyagramı",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
                Text(
                    text = "L = ${fmtCivil(spanMeters, 2)} m",
                    color = KaplanMetallicSilver,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Kesme Kuvveti V(x)  •  |V_max| = ${fmtCivil(maxShearAbs, 2)} kN",
                color = KaplanMetallicSilver,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            DiagramCanvasPanel(
                values = points.map { it.xMeters to it.shearKn },
                spanMeters = spanMeters,
                maxAbsValue = maxShearAbs,
                lineColor = KaplanMetallicSilver,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(diagramHeight)
                    .testTag("civil_shear_canvas")
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Eğilme Momenti M(x)  •  |M_max| = ${fmtCivil(maxMomentAbs, 2)} kN·m",
                color = KaplanWarningAmber,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            DiagramCanvasPanel(
                values = points.map { it.xMeters to it.momentKnM },
                spanMeters = spanMeters,
                maxAbsValue = maxMomentAbs,
                lineColor = KaplanWarningAmber,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(diagramHeight)
                    .testTag("civil_moment_canvas")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("x = 0 m", color = Color(0xFF9CA3AF), fontSize = 10.sp)
                Text("x = ${fmtCivil(spanMeters / 2.0, 2)} m", color = Color(0xFF9CA3AF), fontSize = 10.sp)
                Text("x = ${fmtCivil(spanMeters, 2)} m", color = Color(0xFF9CA3AF), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun DiagramCanvasPanel(
    values: List<Pair<Double, Double>>,
    spanMeters: Double,
    maxAbsValue: Double,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color(0xFF0B0C0F), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val w = size.width
            val h = size.height
            val midY = h / 2f
            val scaleY = (h * 0.42f) / max(1e-6, maxAbsValue).toFloat()

            // Zero axis
            drawLine(
                color = Color(0xFF525866),
                start = Offset(0f, midY),
                end = Offset(w, midY),
                strokeWidth = 2f
            )
            // Vertical ends
            drawLine(color = Color(0xFF2D3139), start = Offset(0f, 0f), end = Offset(0f, h), strokeWidth = 1.5f)
            drawLine(color = Color(0xFF2D3139), start = Offset(w, 0f), end = Offset(w, h), strokeWidth = 1.5f)

            if (values.size >= 2 && spanMeters > 0.0) {
                val strokePath = Path()
                val fillPath = Path()
                values.forEachIndexed { idx, (xMeters, yVal) ->
                    val px = ((xMeters / spanMeters) * w).toFloat().coerceIn(0f, w)
                    val py = (midY - yVal.toFloat() * scaleY).coerceIn(4f, h - 4f)
                    if (idx == 0) {
                        strokePath.moveTo(px, py)
                        fillPath.moveTo(px, midY)
                        fillPath.lineTo(px, py)
                    } else {
                        strokePath.lineTo(px, py)
                        fillPath.lineTo(px, py)
                    }
                }
                val lastX = ((values.last().first / spanMeters) * w).toFloat().coerceIn(0f, w)
                fillPath.lineTo(lastX, midY)
                fillPath.close()

                drawPath(path = fillPath, color = lineColor.copy(alpha = 0.22f))
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }
        }
    }
}
