package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.calculations.UnitConverterEngine
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanWarningAmber
import java.util.Locale
import kotlin.math.abs

private fun formatConvertedValue(value: Double): String {
    if (!value.isFinite()) return "—"
    if (value == 0.0) return "0"
    val absVal = abs(value)
    return when {
        absVal >= 1.0 && absVal <= 1_000_000.0 ->
            String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        absVal >= 0.0001 && absVal < 1.0 ->
            String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
        else ->
            String.format(Locale.US, "%.5e", value)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitConverterScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val layoutInfo = LocalKaplanLayoutInfo.current
    val clipboardManager = LocalClipboardManager.current

    val allCategories = UnitConverterEngine.categories
    var categorySearchQuery by remember { mutableStateOf("") }
    val categories = remember(categorySearchQuery) {
        val q = categorySearchQuery.trim().lowercase()
        if (q.isEmpty()) {
            allCategories
        } else {
            allCategories.filter { cat ->
                cat.nameTr.lowercase().contains(q) ||
                    cat.units.any { it.name.lowercase().contains(q) || it.symbol.lowercase().contains(q) }
            }.ifEmpty { allCategories }
        }
    }
    var selectedCatIndex by remember { mutableIntStateOf(5) } // Basınç default

    val safeSelectedCatIndex = selectedCatIndex.coerceIn(0, (categories.size - 1).coerceAtLeast(0))
    val currentCategory = categories[safeSelectedCatIndex]
    var fromUnitIndex by remember { mutableIntStateOf(0) }
    var toUnitIndex by remember { mutableIntStateOf(if (currentCategory.units.size > 4) 4 else 1) }

    var inputValue by remember { mutableStateOf("10") }

    val fromUnit = currentCategory.units.getOrNull(fromUnitIndex) ?: currentCategory.units.first()
    val toUnit = currentCategory.units.getOrNull(toUnitIndex) ?: currentCategory.units.last()

    val parsedInput = remember(inputValue) {
        inputValue.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
    }
    val isInputInvalid = inputValue.isNotBlank() && parsedInput == null
    val numericInput = parsedInput ?: 0.0
    val convertedResult = remember(numericInput, fromUnit, toUnit) {
        UnitConverterEngine.convert(numericInput, fromUnit, toUnit)
    }
    val kelvinCheck = remember(currentCategory.id, parsedInput, fromUnit) {
        if (currentCategory.id == "temperature" && parsedInput != null) {
            val kUnit = currentCategory.units.firstOrNull { it.symbol == "K" }
            if (kUnit != null) UnitConverterEngine.convert(parsedInput, fromUnit, kUnit) else null
        } else null
    }
    val isBelowAbsoluteZero = kelvinCheck != null && kelvinCheck < -1e-6

    var fromExpanded by remember { mutableStateOf(false) }
    var toExpanded by remember { mutableStateOf(false) }

    KaplanCarbonBackdrop(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = "Birim Dönüştürücü",
            subtitle = "${allCategories.size} MÜHENDİSLİK KATEGORİSİ",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        // Quick Category / Unit Search Filter
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            OutlinedTextField(
                value = categorySearchQuery,
                onValueChange = {
                    categorySearchQuery = it
                    selectedCatIndex = 0
                    fromUnitIndex = 0
                    toUnitIndex = 1
                },
                placeholder = { Text("Kategori veya birim ara (ör. Tork, N·mm, GPa, Wh, Viskozite)...", color = Color(0xFF7D8594), fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Ara", tint = KaplanOrangePrimary) },
                trailingIcon = {
                    if (categorySearchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                categorySearchQuery = ""
                                selectedCatIndex = 5
                                fromUnitIndex = 0
                                toUnitIndex = 4
                            },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = "Temizle", tint = KaplanMetallicGray)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                modifier = Modifier
                    .widthIn(max = layoutInfo.wideContentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = layoutInfo.horizontalPadding, vertical = 6.dp)
                    .testTag("search_bar_unit_converter")
            )
        }

        // Category Horizontal Selector
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyRow(
                modifier = Modifier
                    .widthIn(max = layoutInfo.wideContentMaxWidth)
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                contentPadding = PaddingValues(horizontal = layoutInfo.horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories.indices.toList()) { index ->
                    val cat = categories[index]
                    val isSelected = safeSelectedCatIndex == index
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) KaplanOrangePrimary else Color(0xFF17191F))
                            .border(
                                1.dp,
                                if (isSelected) KaplanOrangePrimary else KaplanBorderGray,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                selectedCatIndex = index
                                fromUnitIndex = 0
                                toUnitIndex = if (cat.units.size > 1) 1 else 0
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("cat_chip_${cat.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cat.nameTr,
                            color = if (isSelected) Color(0xFF060709) else KaplanMetallicGray,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        ResponsiveCalculatorLayout(
            leftWeight = 1f,
            rightWeight = 1f,
            leftContent = {
            // Conversion Box
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "${currentCategory.nameTr} Dönüşümü",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // From Section
                        Text("Dönüştürülecek Değer ve Birim", color = KaplanMetallicGray, fontSize = 11.5.sp)
                        Spacer(modifier = Modifier.height(4.dp))

                        ResponsiveTwoColumnPair(
                            leftWeight = 1.2f,
                            rightWeight = 1.6f,
                            first = { mod ->
                                OutlinedTextField(
                                    value = inputValue,
                                    onValueChange = { inputValue = it },
                                    label = { Text("Giriş", fontSize = 12.sp) },
                                    isError = isInputInvalid,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                                    modifier = mod.testTag("input_converter_value")
                                )
                            },
                            second = { mod ->
                                ExposedDropdownMenuBox(
                                    expanded = fromExpanded,
                                    onExpandedChange = { fromExpanded = !fromExpanded },
                                    modifier = mod
                                ) {
                                    OutlinedTextField(
                                        value = "${fromUnit.name} (${fromUnit.symbol})",
                                        onValueChange = {},
                                        readOnly = true,
                                        singleLine = false,
                                        maxLines = 2,
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fromExpanded) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 52.dp)
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    )
                                    ExposedDropdownMenu(
                                        expanded = fromExpanded,
                                        onDismissRequest = { fromExpanded = false },
                                        modifier = Modifier
                                            .background(Color(0xFF1D2028))
                                    ) {
                                        currentCategory.units.forEachIndexed { i, u ->
                                            DropdownMenuItem(
                                                text = { Text("${u.name} (${u.symbol})", color = Color.White, fontSize = 12.sp) },
                                                onClick = {
                                                    fromUnitIndex = i
                                                    fromExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        )

                        // Swap Button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            IconButton(
                                onClick = {
                                    val temp = fromUnitIndex
                                    fromUnitIndex = toUnitIndex
                                    toUnitIndex = temp
                                },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF17191F))
                                    .border(1.dp, KaplanBorderGray, RoundedCornerShape(8.dp))
                                    .testTag("btn_swap_units")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapVert,
                                    contentDescription = "Değiştir",
                                    tint = KaplanOrangePrimary
                                )
                            }
                        }

                        // To Unit Dropdown
                        Text("Hedef Birim", color = KaplanMetallicGray, fontSize = 11.5.sp)
                        Spacer(modifier = Modifier.height(4.dp))

                        ExposedDropdownMenuBox(
                            expanded = toExpanded,
                            onExpandedChange = { toExpanded = !toExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = "${toUnit.name} (${toUnit.symbol})",
                                onValueChange = {},
                                readOnly = true,
                                singleLine = false,
                                maxLines = 2,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toExpanded) },
                                shape = RoundedCornerShape(10.dp),
                                colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = toExpanded,
                                onDismissRequest = { toExpanded = false },
                                modifier = Modifier.background(Color(0xFF1D2028))
                            ) {
                                currentCategory.units.forEachIndexed { i, u ->
                                    DropdownMenuItem(
                                        text = { Text("${u.name} (${u.symbol})", color = Color.White, fontSize = 12.sp) },
                                        onClick = {
                                            toUnitIndex = i
                                            toExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (isInputInvalid) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF281216))
                                    .padding(12.dp)
                                    .testTag("unit_converter_error_banner")
                            ) {
                                Text(
                                    text = "Geçersiz sayısal giriş. Lütfen geçerli bir sayı girin (ör. 12.5 veya -40).",
                                    color = KaplanErrorRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        } else if (isBelowAbsoluteZero) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF2C1E0F))
                                    .padding(10.dp)
                                    .testTag("unit_converter_abs_zero_warning"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = KaplanWarningAmber, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Fiziksel Uyarı: Mutlak sıfırın (0 K / -273.15 °C) altında sıcaklık değeri girildi.",
                                    color = KaplanWarningAmber,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // Large Output Display
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0B0C0F))
                                .border(1.dp, KaplanBorderGray, RoundedCornerShape(10.dp))
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Dönüştürülen Sonuç",
                                        color = KaplanMetallicGray,
                                        fontSize = 11.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val formattedResult = if (isInputInvalid || inputValue.isBlank()) {
                                        "—"
                                    } else {
                                        formatConvertedValue(convertedResult)
                                    }
                                    Text(
                                        text = if (formattedResult == "—") "—" else "$formattedResult ${toUnit.symbol}",
                                        color = if (isInputInvalid) KaplanErrorRed else KaplanOrangePrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 22.sp,
                                        modifier = Modifier.testTag("unit_converter_primary_result")
                                    )
                                    if (currentCategory.id == "mass" && !isInputInvalid && inputValue.isNotBlank()) {
                                        val kgVal = UnitConverterEngine.convert(
                                            numericInput,
                                            fromUnit,
                                            currentCategory.units.first { it.symbol == "kg" }
                                        )
                                        Text(
                                            text = "Standart Ağırlık Kuvveti (g = 9.80665 m/s²): ${formatConvertedValue(kgVal * 9.80665)} N",
                                            color = KaplanMetallicGray,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        if (!isInputInvalid && inputValue.isNotBlank()) {
                                            clipboardManager.setText(AnnotatedString("${formatConvertedValue(convertedResult)} ${toUnit.symbol}"))
                                            Toast.makeText(context, "Kopyalandı", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("btn_copy_converter_result")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Kopyala",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        if (currentCategory.id == "mass" || currentCategory.id == "force") {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF17191F))
                                    .border(1.dp, KaplanBorderGray, RoundedCornerShape(8.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Not: Kütle (kg) ile ağırlık kuvveti (N, kgf) standart yerçekimi ivmesi g = 9.80665 m/s² ile ilişkilidir (1 kgf = 9.80665 N).",
                                    color = KaplanMetallicGray,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            }
            },
            rightContent = {
            // Quick table of all other units in this category
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Tüm ${currentCategory.nameTr} Birimlerinde Değerler",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        currentCategory.units.forEach { targetUnit ->
                            val valueInUnit = UnitConverterEngine.convert(numericInput, fromUnit, targetUnit)
                            val formattedVal = if (isInputInvalid || inputValue.isBlank()) "—" else formatConvertedValue(valueInUnit)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = targetUnit.name,
                                    color = KaplanMetallicSilver,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Text(
                                    text = if (formattedVal == "—") "—" else "$formattedVal ${targetUnit.symbol}",
                                    color = if (targetUnit == toUnit) KaplanOrangePrimary else Color.White,
                                    fontWeight = if (targetUnit == toUnit) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }
                }
            }
            }
        )
    }
    }
}
