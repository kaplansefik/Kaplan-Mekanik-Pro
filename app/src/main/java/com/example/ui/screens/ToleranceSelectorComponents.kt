package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.theme.KaplanAnthracite
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanDarkSurfaceVariant
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanMetallicLight
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class ToleranceClassOption(
    val code: String,
    val elementType: String,
    val menuSummary: String,
    val letterExplanation: String,
    val itGradeNumber: Int,
    val itGradeExplanation: String
) {
    val menuLabel: String
        get() = "$code – $menuSummary"

    val cardHeader: String
        get() = "$code – $elementType"
}

object ToleranceClassCatalog {
    val holeOptions: List<ToleranceClassOption> = listOf(
        ToleranceClassOption(
            code = "H6",
            elementType = "Delik toleransı",
            menuSummary = "Delik esaslı temel konum, alt sapma sıfır (IT6)",
            letterExplanation = "H konumu (Delik): Delik esaslı sistemde temel delik konumudur. Alt sapma sıfırdır (EI = 0); tolerans bölgesi sıfır çizgisinin üstündedir.",
            itGradeNumber = 6,
            itGradeExplanation = "IT6: Tolerans kalite sınıfı 6'dır. Çok dar tolerans bandı sunar; hassas taşlanmış delikler ve rulman yataklamaları için uygundur."
        ),
        ToleranceClassOption(
            code = "H7",
            elementType = "Delik toleransı",
            menuSummary = "Temel referans delik, alt sapma sıfır (IT7)",
            letterExplanation = "H konumu (Delik): Alt sapma sıfırdır (EI = 0) ve tolerans bölgesi sıfır çizgisinin üstünde yer alır; temel delik sisteminin en yaygın referans deliğidir.",
            itGradeNumber = 7,
            itGradeExplanation = "IT7: Tolerans kalite sınıfı 7'dir. Standart raybalı delikler ve hassas CNC işleme için endüstriyel referans kalitedir."
        ),
        ToleranceClassOption(
            code = "H8",
            elementType = "Delik toleransı",
            menuSummary = "Genel makine deliği, alt sapma sıfır (IT8)",
            letterExplanation = "H konumu (Delik): Alt sapma sıfırdır (EI = 0); tolerans bölgesi sıfır çizgisinin üstünde yer alarak pozitif delik payı verir.",
            itGradeNumber = 8,
            itGradeExplanation = "IT8: Tolerans kalite sınıfı 8'dir. Orta hassasiyette torna/freze işleme ve genel makine gövdeleri için uygundur."
        ),
        ToleranceClassOption(
            code = "H9",
            elementType = "Delik toleransı",
            menuSummary = "Orta-geniş delik, alt sapma sıfır (IT9)",
            letterExplanation = "H konumu (Delik): Alt sapma sıfırdır (EI = 0); sıfır çizgisinin üstünde daha geniş imalat toleransı gerektiren deliklerde kullanılır.",
            itGradeNumber = 9,
            itGradeExplanation = "IT9: Tolerans kalite sınıfı 9'dur. Kama kanalları, standart burç yuvaları ve genel imalat parçaları için orta-geniş kalitedir."
        ),
        ToleranceClassOption(
            code = "H11",
            elementType = "Delik toleransı",
            menuSummary = "Geniş toleranslı delik, alt sapma sıfır (IT11)",
            letterExplanation = "H konumu (Delik): Alt sapma sıfırdır (EI = 0); sıfır çizgisinin üstünde yüksek boşluklu ve ekonomik işleme paylı delikler için seçilir.",
            itGradeNumber = 11,
            itGradeExplanation = "IT11: Tolerans kalite sınıfı 11'dir. Kaba talaşlı imalat, döküm ve kaynak sonrası genel delik toleransıdır."
        ),
        ToleranceClassOption(
            code = "F7",
            elementType = "Delik toleransı",
            menuSummary = "Sıfır çizgisinin üstünde, büyük boşluklu delik (IT7)",
            letterExplanation = "F konumu (Delik): ISO 286'ya göre büyük harf F delik tolerans bölgesi sıfır çizgisinin belirgin şekilde üstündedir (EI > 0, ES > 0); büyük çalışma boşluğu sağlar.",
            itGradeNumber = 7,
            itGradeExplanation = "IT7: Tolerans kalite sınıfı 7'dir. Yüksek hassasiyetli ancak geniş boşluk ve yağ filmi gerektiren kaymalı yatak deliklerinde kullanılır."
        ),
        ToleranceClassOption(
            code = "F8",
            elementType = "Delik toleransı",
            menuSummary = "Sıfır çizgisinin üstünde, geniş kayma boşluklu delik (IT8)",
            letterExplanation = "F konumu (Delik): ISO 286'ya göre delik tolerans bölgesi sıfır çizgisinin üstündedir (EI > 0, ES > 0); ısıl genleşmeye veya uzun yataklamaya izin veren boşluk üretir.",
            itGradeNumber = 8,
            itGradeExplanation = "IT8: Tolerans kalite sınıfı 8'dir. Orta hassasiyetli eksenel hareketli burçlar ve geniş boşluklu kılavuz delikler içindir."
        ),
        ToleranceClassOption(
            code = "G7",
            elementType = "Delik toleransı",
            menuSummary = "Sıfır çizgisinin hemen üstünde, hassas boşluklu delik (IT7)",
            letterExplanation = "G konumu (Delik): ISO 286'ya göre delik tolerans bölgesi sıfır çizgisinin hafifçe üstünde konumlanır (EI > 0, ES > 0); minimum boşlukla hassas kayma sağlar.",
            itGradeNumber = 7,
            itGradeExplanation = "IT7: Tolerans kalite sınıfı 7'dir. h6/h7 millerle sıkışmadan çalışan yüksek doğruluklu merkezleme ve kılavuz deliklerinde kullanılır."
        ),
        ToleranceClassOption(
            code = "JS7",
            elementType = "Delik toleransı",
            menuSummary = "Sıfır çizgisine simetrik delik (±IT7/2)",
            letterExplanation = "JS konumu (Delik): Delik tolerans bölgesi sıfır çizgisinin iki tarafına simetrik yerleşir (ES = +IT7/2, EI = -IT7/2); hafif ara geçme davranışı verir.",
            itGradeNumber = 7,
            itGradeExplanation = "IT7: Tolerans kalite sınıfı 7'dir. Sökülüp takılabilen hassas merkezleme delikleri ve rulman dış bilezik yuvalarında tercih edilir."
        ),
        ToleranceClassOption(
            code = "P7",
            elementType = "Delik toleransı",
            menuSummary = "Sıfır çizgisinin altında, sıkı geçme deliği (IT7)",
            letterExplanation = "P konumu (Delik): ISO 286'ya göre büyük harf P delik tolerans bölgesi sıfır çizgisinin altında konumlanır (ES < 0, EI < 0; delik çapı nominalden küçüktür).",
            itGradeNumber = 7,
            itGradeExplanation = "IT7: Tolerans kalite sınıfı 7'dir. Temel mil (h6) veya g6 millerle hassas sıkı/pres geçme bağlantıları oluşturmak için kullanılır."
        )
    )

    val shaftOptions: List<ToleranceClassOption> = listOf(
        ToleranceClassOption(
            code = "g6",
            elementType = "Mil toleransı",
            menuSummary = "Sıfır çizgisinin hemen altında, hafif boşluklu mil (IT6)",
            letterExplanation = "g konumu (Mil): Küçük harf g mil tolerans bölgesi sıfır çizgisinin hemen altında bulunur (es < 0, ei < 0); küçük ve kontrollü boşluk sağlar.",
            itGradeNumber = 6,
            itGradeExplanation = "IT6: Tolerans kalite sınıfı 6'dır. Taşlanmış hassas merkezleme milleri ve H7 delikle kayan geçme için tercih edilir."
        ),
        ToleranceClassOption(
            code = "h6",
            elementType = "Mil toleransı",
            menuSummary = "Mil esaslı temel konum, üst sapma sıfır (IT6)",
            letterExplanation = "h konumu (Mil): Üst sapma sıfırdır (es = 0); tolerans bölgesi tamamen sıfır çizgisinin altında bulunur ve mil esaslı sistemin referans milidir.",
            itGradeNumber = 6,
            itGradeExplanation = "IT6: Tolerans kalite sınıfı 6'dır. H7 deliklerle sürtünmesiz kayar geçme ve rulman iç bileziği montajları için standarttır."
        ),
        ToleranceClassOption(
            code = "k6",
            elementType = "Mil toleransı",
            menuSummary = "Sıfır çizgisi üst tarafında, hafif ara geçme mili (IT6)",
            letterExplanation = "k konumu (Mil): Mil tolerans bölgesi sıfır çizgisine yakın, üst tarafta konumlanır (ei ≥ 0); H7 delikle hafif ara geçme verir.",
            itGradeNumber = 6,
            itGradeExplanation = "IT6: Tolerans kalite sınıfı 6'dır. Rulman muyluları, kaplinler ve darbeli olmayan hassas merkezleme geçmelerinde kullanılır."
        ),
        ToleranceClassOption(
            code = "m6",
            elementType = "Mil toleransı",
            menuSummary = "Sıfır çizgisinin üstünde, orta ara geçme mili (IT6)",
            letterExplanation = "m konumu (Mil): Mil tolerans bölgesi k konumuna göre sıfır çizgisinin daha üst tarafına kaymıştır (ei > 0); orta-sıkı ara geçme sağlar.",
            itGradeNumber = 6,
            itGradeExplanation = "IT6: Tolerans kalite sınıfı 6'dır. Yön değiştiren yükler altında sabit kalması gereken dişli, kasnak ve rulman muyluları için uygundur."
        ),
        ToleranceClassOption(
            code = "n6",
            elementType = "Mil toleransı",
            menuSummary = "Sıfır çizgisinin üstünde, kuvvetli ara/sıkı mil (IT6)",
            letterExplanation = "n konumu (Mil): Mil tolerans bölgesi sıfır çizgisinin üst tarafında m konumuna kıyasla daha fazla pozitif kayma gösterir (ei > 0).",
            itGradeNumber = 6,
            itGradeExplanation = "IT6: Tolerans kalite sınıfı 6'dır. Yüksek moment taşıyan kamalı veya presli göbek bağlantılarında sıkı ara geçme üretir."
        ),
        ToleranceClassOption(
            code = "p6",
            elementType = "Mil toleransı",
            menuSummary = "Sıfır çizgisinin üstünde, hafif pres geçme mili (IT6)",
            letterExplanation = "p konumu (Mil): Mil tolerans bölgesi sıfır çizgisinin belirgin şekilde üst tarafında bulunur (ei > 0); H7 delikle daima sıkı geçme verir.",
            itGradeNumber = 6,
            itGradeExplanation = "IT6: Tolerans kalite sınıfı 6'dır. Çelik göbeklerde kamasız tork iletimi için hafif pres montajlı miller için kullanılır."
        ),
        ToleranceClassOption(
            code = "r6",
            elementType = "Mil toleransı",
            menuSummary = "Sıfır çizgisinin üstünde, orta sıkı/pres mil (IT6)",
            letterExplanation = "r konumu (Mil): Mil tolerans bölgesi sıfır çizgisinin üst tarafında p6'ya göre daha yüksek pozitif sapma gösterir.",
            itGradeNumber = 6,
            itGradeExplanation = "IT6: Tolerans kalite sınıfı 6'dır. Ağır hizmet tipi dişli çarklar ve çelik manşonlarda orta düzeyde pres/ısıtmalı geçme sağlar."
        ),
        ToleranceClassOption(
            code = "s6",
            elementType = "Mil toleransı",
            menuSummary = "Sıfır çizgisinin çok üstünde, yüksek sıkılıklı mil (IT6)",
            letterExplanation = "s konumu (Mil): Mil tolerans bölgesi sıfır çizgisinin üst tarafında en yüksek pozitif sapmalardan birini gösterir; yüksek sıkılık üretir.",
            itGradeNumber = 6,
            itGradeExplanation = "IT6: Tolerans kalite sınıfı 6'dır. Kalıcı yüksek tork iletimli ağır sanayi pres veya termal geçmeler için kullanılır."
        ),
        ToleranceClassOption(
            code = "f7",
            elementType = "Mil toleransı",
            menuSummary = "Sıfır çizgisinin altında, rahat dönme boşluklu mil (IT7)",
            letterExplanation = "f konumu (Mil): Mil tolerans bölgesi sıfır çizgisinin altında konumlanır (es < 0, ei < 0); yağlamalı yataklar için rahat dönme boşluğu verir.",
            itGradeNumber = 7,
            itGradeExplanation = "IT7: Tolerans kalite sınıfı 7'dir. Orta-yüksek devirli kaymalı yataklar ve eksenel hareketli standart miller için uygundur."
        ),
        ToleranceClassOption(
            code = "e8",
            elementType = "Mil toleransı",
            menuSummary = "Sıfır çizgisinin daha altında, geniş boşluklu mil (IT8)",
            letterExplanation = "e konumu (Mil): Mil tolerans bölgesi sıfır çizgisinin altında, f konumuna göre daha düşük negatif konumda bulunur; geniş çalışma boşluğu sağlar.",
            itGradeNumber = 8,
            itGradeExplanation = "IT8: Tolerans kalite sınıfı 8'dir. Uzun yataklı, yüksek sıcaklıklı ve büyük ısıl genleşmeye maruz kalan miller içindir."
        ),
        ToleranceClassOption(
            code = "js6",
            elementType = "Mil toleransı",
            menuSummary = "Sıfır çizgisine simetrik mil (±IT6/2)",
            letterExplanation = "js konumu (Mil): Küçük harf js mil tolerans bölgesi sıfır çizgisinin iki tarafına simetrik yerleşir (es = +IT6/2, ei = -IT6/2).",
            itGradeNumber = 6,
            itGradeExplanation = "IT6: Tolerans kalite sınıfı 6'dır. Kolay sökülüp takılan hassas rulman muyluları ve merkezleme kaplinlerinde ara geçme verir."
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToleranceClassDropdownCard(
    title: String,
    selectedCode: String,
    options: List<ToleranceClassOption>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    isHole: Boolean,
    nominalDiameter: Double,
    upperDeviationMicrons: Double,
    lowerDeviationMicrons: Double,
    minLimitMm: Double,
    maxLimitMm: Double,
    accentColor: Color,
    dropdownTestTag: String,
    optionTagPrefix: String,
    descriptionTestTag: String,
    onOptionSelected: (ToleranceClassOption) -> Unit,
    modifier: Modifier = Modifier,
    isCalculationValid: Boolean = true
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val selectedOption = remember(selectedCode, options) {
        options.firstOrNull { it.code == selectedCode } ?: options.first()
    }

    val upperSymbol = if (isHole) "ES" else "es"
    val lowerSymbol = if (isHole) "EI" else "ei"
    val itWidthMicrons = abs(upperDeviationMicrons - lowerDeviationMicrons)

    KaplanMetallicCard(
        modifier = modifier.fillMaxWidth(),
        accentColor = accentColor
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = selectedOption.code,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { newExpanded ->
                    if (newExpanded) {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                    }
                    onExpandedChange(newExpanded)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedOption.menuLabel,
                    onValueChange = {},
                    readOnly = true,
                    singleLine = false,
                    maxLines = 2,
                    textStyle = TextStyle(
                        color = KaplanMetallicLight,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = KaplanAnthracite,
                        unfocusedContainerColor = KaplanAnthracite,
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = KaplanDarkSurfaceVariant,
                        focusedTextColor = KaplanMetallicLight,
                        unfocusedTextColor = KaplanMetallicLight,
                        focusedTrailingIconColor = accentColor,
                        unfocusedTrailingIconColor = accentColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                        .semantics {
                            contentDescription = "$title: ${selectedOption.menuLabel}"
                        }
                        .testTag(dropdownTestTag)
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { onExpandedChange(false) },
                    containerColor = KaplanDarkSurface,
                    modifier = Modifier.heightIn(max = 340.dp)
                ) {
                    options.forEachIndexed { index, option ->
                        val isSelected = option.code == selectedOption.code
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option.menuLabel,
                                    color = if (isSelected) accentColor else KaplanMetallicLight,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Seçili",
                                        tint = accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                onOptionSelected(option)
                                onExpandedChange(false)
                            },
                            colors = MenuDefaults.itemColors(
                                textColor = KaplanMetallicLight,
                                trailingIconColor = accentColor
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp)
                                .background(
                                    if (isSelected) accentColor.copy(alpha = 0.14f) else Color.Transparent
                                )
                                .testTag("$optionTagPrefix${option.code}")
                        )
                        if (index < options.lastIndex) {
                            HorizontalDivider(
                                color = KaplanBorderGray.copy(alpha = 0.45f),
                                thickness = 0.5.dp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Dedicated technical explanation card below the dropdown
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(descriptionTestTag),
                shape = RoundedCornerShape(10.dp),
                color = KaplanAnthracite.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = selectedOption.cardHeader,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = selectedOption.letterExplanation,
                        color = KaplanMetallicLight,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    Text(
                        text = selectedOption.itGradeExplanation,
                        color = KaplanMetallicGray,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )

                    HorizontalDivider(
                        color = KaplanBorderGray.copy(alpha = 0.55f),
                        thickness = 0.5.dp
                    )

                    if (isCalculationValid) {
                        Text(
                            text = "Nominal çap: ${formatDiameterMm(nominalDiameter)} mm",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Gerçek sapmalar (ISO 286): Üst sapma $upperSymbol = ${formatMicronSigned(upperDeviationMicrons)}, " +
                                "Alt sapma $lowerSymbol = ${formatMicronSigned(lowerDeviationMicrons)} " +
                                "(IT${selectedOption.itGradeNumber} = ${formatMicronValue(itWidthMicrons)})",
                            color = accentColor,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                        Text(
                            text = "Limit ölçüler: ${String.format(Locale.US, "%.4f", minLimitMm)} ... ${String.format(Locale.US, "%.4f", maxLimitMm)} mm",
                            color = KaplanMetallicGray,
                            fontSize = 11.5.sp
                        )
                    } else {
                        Text(
                            text = "Geçersiz nominal çap: 0 < Ø ≤ 500 mm aralığında geçerli bir değer girin.",
                            color = Color(0xFFFCA5A5),
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
    }
}

private fun formatDiameterMm(value: Double): String {
    val rounded = (value * 100.0).roundToLong() / 100.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }
}

private fun formatMicronSigned(value: Double): String {
    val rounded = (value * 10.0).roundToLong() / 10.0
    if (rounded == 0.0) return "0 µm"
    val absFormatted = formatNumericMicron(abs(rounded))
    return if (rounded > 0) "+$absFormatted µm" else "-$absFormatted µm"
}

private fun formatMicronValue(value: Double): String {
    val rounded = (value * 10.0).roundToLong() / 10.0
    return "${formatNumericMicron(rounded)} µm"
}

private fun formatNumericMicron(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
