package com.example.ui.screens.civil

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.domain.civil.CivilMaterialsQuantityCalculator
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanMetallicSilver

@Composable
fun CivilMaterialsQuantityContent(
    repository: CalculationRepository,
    noteRepository: NoteRepository? = null,
    onOpenUnitConverter: () -> Unit = {},
    onAskKaplanAi: (String) -> Unit = {}
) {
    var concNetStr by remember { mutableStateOf("45.0") }
    var formNetStr by remember { mutableStateOf("280.0") }
    var rebarNetStr by remember { mutableStateOf("4800") }
    var wallGrossStr by remember { mutableStateOf("180.0") }
    var openingsStr by remember { mutableStateOf("28.0") }
    var plasterStr by remember { mutableStateOf("304.0") }
    var paintStr by remember { mutableStateOf("304.0") }
    var screedAreaStr by remember { mutableStateOf("120.0") }
    var screedThickStr by remember { mutableStateOf("5.0") }
    var wasteStr by remember { mutableStateOf("5.0") }

    var concPriceStr by remember { mutableStateOf("2950") }
    var formPriceStr by remember { mutableStateOf("420") }
    var rebarPriceStr by remember { mutableStateOf("26.5") }
    var wallPriceStr by remember { mutableStateOf("480") }
    var plasterPaintPriceStr by remember { mutableStateOf("210") }
    var screedPriceStr by remember { mutableStateOf("2400") }
    var ceramicAreaStr by remember { mutableStateOf("65.0") }
    var ceramicPriceStr by remember { mutableStateOf("650") }

    var result by remember {
        mutableStateOf(
            CivilMaterialsQuantityCalculator.calculateProjectQuantityAndCost(
                concreteNetM3 = 45.0,
                formworkNetM2 = 280.0,
                rebarNetKg = 4800.0,
                wallGrossM2 = 180.0,
                openingsM2 = 28.0,
                plasterCoatsAreaM2 = 304.0,
                paintAreaM2 = 304.0,
                screedFloorAreaM2 = 120.0,
                screedThicknessCm = 5.0,
                wastePercent = 5.0,
                concreteUnitPrice = 2950.0,
                formworkUnitPrice = 420.0,
                rebarUnitPricePerKg = 26.5,
                wallUnitPricePerM2 = 480.0,
                plasterPaintUnitPricePerM2 = 210.0,
                screedUnitPricePerM3 = 2400.0,
                ceramicCladdingAreaM2 = 65.0,
                ceramicUnitPricePerM2 = 650.0
            )
        )
    }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun recompute() {
        result = CivilMaterialsQuantityCalculator.calculateProjectQuantityAndCost(
            concreteNetM3 = parseCivilDouble(concNetStr, 0.0),
            formworkNetM2 = parseCivilDouble(formNetStr, 0.0),
            rebarNetKg = parseCivilDouble(rebarNetStr, 0.0),
            wallGrossM2 = parseCivilDouble(wallGrossStr, 0.0),
            openingsM2 = parseCivilDouble(openingsStr, 0.0),
            plasterCoatsAreaM2 = parseCivilDouble(plasterStr, 0.0),
            paintAreaM2 = parseCivilDouble(paintStr, 0.0),
            screedFloorAreaM2 = parseCivilDouble(screedAreaStr, 0.0),
            screedThicknessCm = parseCivilDouble(screedThickStr, 0.0),
            wastePercent = parseCivilDouble(wasteStr, 0.0),
            concreteUnitPrice = parseCivilDouble(concPriceStr, 0.0),
            formworkUnitPrice = parseCivilDouble(formPriceStr, 0.0),
            rebarUnitPricePerKg = parseCivilDouble(rebarPriceStr, 0.0),
            wallUnitPricePerM2 = parseCivilDouble(wallPriceStr, 0.0),
            plasterPaintUnitPricePerM2 = parseCivilDouble(plasterPaintPriceStr, 0.0),
            screedUnitPricePerM3 = parseCivilDouble(screedPriceStr, 0.0),
            ceramicCladdingAreaM2 = parseCivilDouble(ceramicAreaStr, 0.0),
            ceramicUnitPricePerM2 = parseCivilDouble(ceramicPriceStr, 0.0)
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
                            text = "Yapı Malzemesi & Metraj Hesaplama",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Kaba & İnce Yapı Net Miktarları",
                            color = KaplanMetallicSilver,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = concNetStr,
                                    onValueChange = { concNetStr = it; isDirty = true },
                                    label = "Beton Metrajı",
                                    unitSuffix = "m³",
                                    testTag = "input_metraj_conc",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = formNetStr,
                                    onValueChange = { formNetStr = it; isDirty = true },
                                    label = "Kalıp Alanı",
                                    unitSuffix = "m²",
                                    testTag = "input_metraj_form",
                                    modifier = mod
                                )
                            }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = rebarNetStr,
                                    onValueChange = { rebarNetStr = it; isDirty = true },
                                    label = "Donatı Ağırlığı",
                                    unitSuffix = "kg",
                                    testTag = "input_metraj_rebar",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = wasteStr,
                                    onValueChange = { wasteStr = it; isDirty = true },
                                    label = "Genel Fire Oranı",
                                    unitSuffix = "%",
                                    testTag = "input_metraj_waste",
                                    modifier = mod
                                )
                            }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = wallGrossStr,
                                    onValueChange = { wallGrossStr = it; isDirty = true },
                                    label = "Brüt Duvar Alanı",
                                    unitSuffix = "m²",
                                    testTag = "input_metraj_wall_gross",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = openingsStr,
                                    onValueChange = { openingsStr = it; isDirty = true },
                                    label = "Boşluklar (Kapı/Pencere)",
                                    unitSuffix = "m²",
                                    testTag = "input_metraj_openings",
                                    modifier = mod
                                )
                            }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = plasterStr,
                                    onValueChange = { plasterStr = it; isDirty = true },
                                    label = "Sıva Alanı",
                                    unitSuffix = "m²",
                                    testTag = "input_metraj_plaster",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = paintStr,
                                    onValueChange = { paintStr = it; isDirty = true },
                                    label = "Boya Alanı",
                                    unitSuffix = "m²",
                                    testTag = "input_metraj_paint",
                                    modifier = mod
                                )
                            }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = screedAreaStr,
                                    onValueChange = { screedAreaStr = it; isDirty = true },
                                    label = "Şap / Döşeme Alanı",
                                    unitSuffix = "m²",
                                    testTag = "input_metraj_screed_area",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = screedThickStr,
                                    onValueChange = { screedThickStr = it; isDirty = true },
                                    label = "Şap Kalınlığı",
                                    unitSuffix = "cm",
                                    testTag = "input_metraj_screed_thick",
                                    modifier = mod
                                )
                            }
                        )
                        KaplanNumberField(
                            value = ceramicAreaStr,
                            onValueChange = { ceramicAreaStr = it; isDirty = true },
                            label = "Seramik / Kaplama Alanı",
                            unitSuffix = "m²",
                            testTag = "input_metraj_ceramic_area"
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Birim Fiyatlar (Maliyet Tahmini İçin)",
                            color = KaplanMetallicSilver,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = concPriceStr,
                                    onValueChange = { concPriceStr = it; isDirty = true },
                                    label = "Beton Birim Fiyatı",
                                    unitSuffix = "TL/m³",
                                    testTag = "input_metraj_p_conc",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = formPriceStr,
                                    onValueChange = { formPriceStr = it; isDirty = true },
                                    label = "Kalıp Birim Fiyatı",
                                    unitSuffix = "TL/m²",
                                    testTag = "input_metraj_p_form",
                                    modifier = mod
                                )
                            }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = rebarPriceStr,
                                    onValueChange = { rebarPriceStr = it; isDirty = true },
                                    label = "Donatı Birim Fiyatı",
                                    unitSuffix = "TL/kg",
                                    testTag = "input_metraj_p_rebar",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = wallPriceStr,
                                    onValueChange = { wallPriceStr = it; isDirty = true },
                                    label = "Duvar Birim Fiyatı",
                                    unitSuffix = "TL/m²",
                                    testTag = "input_metraj_p_wall",
                                    modifier = mod
                                )
                            }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = plasterPaintPriceStr,
                                    onValueChange = { plasterPaintPriceStr = it; isDirty = true },
                                    label = "Sıva+Boya Birim",
                                    unitSuffix = "TL/m²",
                                    testTag = "input_metraj_p_pp",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = screedPriceStr,
                                    onValueChange = { screedPriceStr = it; isDirty = true },
                                    label = "Şap Birim Fiyatı",
                                    unitSuffix = "TL/m³",
                                    testTag = "input_metraj_p_screed",
                                    modifier = mod
                                )
                            }
                        )
                        KaplanNumberField(
                            value = ceramicPriceStr,
                            onValueChange = { ceramicPriceStr = it; isDirty = true },
                            label = "Seramik / Kaplama Birim Fiyatı",
                            unitSuffix = "TL/m²",
                            testTag = "input_metraj_p_ceramic"
                        )

                        CivilCalculateButton(
                            isDirty = isDirty,
                            label = "Metraj & Maliyet Hesapla",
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
