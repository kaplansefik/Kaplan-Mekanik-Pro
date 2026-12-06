package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.domain.calculations.SealApplicationType
import com.example.domain.calculations.SealEnvironment
import com.example.domain.calculations.SealFluidType
import com.example.domain.calculations.SealSearchEngine
import com.example.domain.calculations.SealShaftSurface
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanWarningAmber

@Composable
fun SealOperatingConditionsFormCard(
    rpmInput: String,
    onRpmChange: (String) -> Unit,
    tempInput: String,
    onTempChange: (String) -> Unit,
    pressureInput: String,
    onPressureChange: (String) -> Unit,
    selectedFluid: SealFluidType,
    onFluidChange: (SealFluidType) -> Unit,
    selectedSurface: SealShaftSurface,
    onSurfaceChange: (SealShaftSurface) -> Unit,
    selectedEnvironment: SealEnvironment,
    onEnvironmentChange: (SealEnvironment) -> Unit,
    onlySuitable: Boolean,
    onOnlySuitableChange: (Boolean) -> Unit,
    optionalDInput: String,
    onOptionalDChange: (String) -> Unit,
    optionalOuterDInput: String,
    onOptionalOuterDChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    selectedApplicationType: SealApplicationType = SealApplicationType.ROTARY_SHAFT,
    onApplicationTypeChange: (SealApplicationType) -> Unit = {}
) {
    val rpmParsed = SealSearchEngine.parseNumericInput(rpmInput)
    val tempParsed = SealSearchEngine.parseNumericInput(tempInput)
    val pressureParsed = SealSearchEngine.parseNumericInput(pressureInput)
    val optDParsed = SealSearchEngine.parseNumericInput(optionalDInput)
    val optOuterDParsed = SealSearchEngine.parseNumericInput(optionalOuterDInput)

    val rpmInvalid = rpmInput.isNotBlank() && (rpmParsed == null || rpmParsed < 0.0)
    val tempInvalid = tempInput.isNotBlank() && tempParsed == null
    val pressureInvalid = pressureInput.isNotBlank() && (pressureParsed == null || pressureParsed < 0.0)
    val optDInvalid = optionalDInput.isNotBlank() && (optDParsed == null || optDParsed <= 0.0)
    val optOuterDInvalid = optionalOuterDInput.isNotBlank() && (optOuterDParsed == null || optOuterDParsed <= 0.0)
    KaplanMetallicCard(
        accentColor = KaplanOrangePrimary,
        cornerRadius = 14.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Çalışma Koşullarına Göre Keçe Değerlendirmesi",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Text(
                text = "Çevre hızı (v = π·d·n/60.000), sıcaklık, basınç, akışkan, mil yüzeyi ve ortam şartlarına göre katalog doğrulaması yapılır.",
                color = Color(0xFF9CA3AF),
                fontSize = 10.5.sp
            )

            val layoutInfo = LocalKaplanLayoutInfo.current
            if (!layoutInfo.isCompact && !layoutInfo.isLargeFont) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KaplanNumberField(
                        value = rpmInput,
                        onValueChange = onRpmChange,
                        label = "Mil Devri",
                        unitSuffix = "RPM",
                        isError = rpmInvalid,
                        testTag = "seal_op_rpm",
                        modifier = Modifier.weight(1f)
                    )
                    KaplanNumberField(
                        value = tempInput,
                        onValueChange = onTempChange,
                        label = "Sıcaklık",
                        unitSuffix = "°C",
                        isError = tempInvalid,
                        testTag = "seal_op_temp",
                        modifier = Modifier.weight(1f)
                    )
                    KaplanNumberField(
                        value = pressureInput,
                        onValueChange = onPressureChange,
                        label = "Basınç",
                        unitSuffix = "bar",
                        isError = pressureInvalid,
                        testTag = "seal_op_pressure",
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                ResponsiveTwoColumnPair(
                    first = { mod ->
                        KaplanNumberField(
                            value = rpmInput,
                            onValueChange = onRpmChange,
                            label = "Mil Devri",
                            unitSuffix = "RPM",
                            isError = rpmInvalid,
                            testTag = "seal_op_rpm",
                            modifier = mod
                        )
                    },
                    second = { mod ->
                        KaplanNumberField(
                            value = tempInput,
                            onValueChange = onTempChange,
                            label = "Sıcaklık",
                            unitSuffix = "°C",
                            isError = tempInvalid,
                            testTag = "seal_op_temp",
                            modifier = mod
                        )
                    }
                )
                KaplanNumberField(
                    value = pressureInput,
                    onValueChange = onPressureChange,
                    label = "Basınç",
                    unitSuffix = "bar",
                    isError = pressureInvalid,
                    testTag = "seal_op_pressure",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ResponsiveTwoColumnPair(
                first = { mod ->
                    KaplanNumberField(
                        value = optionalDInput,
                        onValueChange = onOptionalDChange,
                        label = "Opsiyonel d",
                        unitSuffix = "mm",
                        isError = optDInvalid,
                        testTag = "seal_op_d",
                        modifier = mod
                    )
                },
                second = { mod ->
                    KaplanNumberField(
                        value = optionalOuterDInput,
                        onValueChange = onOptionalOuterDChange,
                        label = "Opsiyonel D",
                        unitSuffix = "mm",
                        isError = optOuterDInvalid,
                        testTag = "seal_op_outer_d",
                        modifier = mod
                    )
                }
            )

            // Application type selector
            Text("Uygulama Tipi:", color = Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(SealApplicationType.values()) { appType ->
                    val sel = selectedApplicationType == appType
                    FilterChip(
                        selected = sel,
                        onClick = { onApplicationTypeChange(appType) },
                        label = { Text(appType.label, fontSize = 10.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanOrangePrimary,
                            selectedLabelColor = Color(0xFF060709),
                            containerColor = Color(0xFF17191F),
                            labelColor = Color(0xFFD4D8DF)
                        ),
                        modifier = Modifier.testTag("seal_app_${appType.name}")
                    )
                }
            }

            // Fluid selector
            Text("Çalışma Akışkanı:", color = Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(SealFluidType.values()) { fluid ->
                    val sel = selectedFluid == fluid
                    FilterChip(
                        selected = sel,
                        onClick = { onFluidChange(fluid) },
                        label = { Text(fluid.label, fontSize = 10.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanOrangePrimary,
                            selectedLabelColor = Color(0xFF060709),
                            containerColor = Color(0xFF17191F),
                            labelColor = Color(0xFFD4D8DF)
                        ),
                        modifier = Modifier.testTag("seal_fluid_${fluid.name}")
                    )
                }
            }

            // Shaft Surface selector
            Text("Mil Yüzey Durumu:", color = Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(SealShaftSurface.values()) { surf ->
                    val sel = selectedSurface == surf
                    FilterChip(
                        selected = sel,
                        onClick = { onSurfaceChange(surf) },
                        label = { Text(surf.label, fontSize = 10.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanOrangePrimary,
                            selectedLabelColor = Color(0xFF060709),
                            containerColor = Color(0xFF17191F),
                            labelColor = Color(0xFFD4D8DF)
                        )
                    )
                }
            }

            // Operating Environment selector
            Text("Çalışma Ortamı:", color = Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(SealEnvironment.values()) { env ->
                    val sel = selectedEnvironment == env
                    FilterChip(
                        selected = sel,
                        onClick = { onEnvironmentChange(env) },
                        label = { Text(env.label, fontSize = 10.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanOrangePrimary,
                            selectedLabelColor = Color(0xFF060709),
                            containerColor = Color(0xFF17191F),
                            labelColor = Color(0xFFD4D8DF)
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Yalnızca Uygun / Şartlı Uygun Keçeleri Göster",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = onlySuitable,
                    onCheckedChange = onOnlySuitableChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF060709),
                        checkedTrackColor = KaplanOrangePrimary,
                        uncheckedThumbColor = Color(0xFFD4D8DF),
                        uncheckedTrackColor = Color(0xFF23262E)
                    )
                )
            }
        }
    }
}

@Composable
fun SealMaterialReferenceDrawer(modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }

    KaplanMetallicCard(
        cornerRadius = 14.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Layers, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Keçe Malzeme Teknik Rehberi (NBR, FKM, ACM, VMQ, EPDM, PTFE)",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Üretici dokümanlarına dayalı sıcaklık, akışkan ve hız sınırları",
                            color = Color(0xFF9CA3AF),
                            fontSize = 10.sp
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Daralt" else "Genişlet",
                    tint = KaplanOrangePrimary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SealSearchEngine.materialReferences.forEach { ref ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(KaplanDarkSurface)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(text = ref.title, color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(text = "Sıcaklık: ${ref.tempRangeText}", color = Color.White, fontSize = 10.5.sp)
                            Text(text = "Tipik Hız: ${ref.typicalMaxSpeedText}", color = Color(0xFFD4D8DF), fontSize = 10.5.sp)
                            Text(text = "Uygun Akışkan: ${ref.compatibleMedia}", color = Color(0xFFD4D8DF), fontSize = 10.sp)
                            Text(text = "Uyumsuz: ${ref.incompatibleMedia}", color = KaplanWarningAmber, fontSize = 10.sp)
                            Text(text = "Kaynak: ${ref.sourceReference}", color = Color(0xFF7D8594), fontSize = 9.5.sp)
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1F180D))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "PU (Poliüretan) — Üretici verisi doğrulanmadı",
                            color = KaplanWarningAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        )
                        Text(
                            text = "Bağımsız PU keçe ürünü şu an doğrulanmış katalogda yer almamaktadır (yalnızca Corteco Combi SF kaset toz dudağında AU/Poliüretan yardımcı katmanı bulunur). Doğrulanmamış değer üretilmez.",
                            color = Color(0xFFD4D8DF),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}
