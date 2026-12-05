package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GdtCategory
import com.example.data.model.GdtCharacteristic
import com.example.data.model.GdtRepository
import com.example.ui.components.DisclaimerCard
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveHorizontalScrollBox
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.components.responsiveGridItems
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary

@Composable
fun GdtScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    val layoutInfo = LocalKaplanLayoutInfo.current
    var selectedCategoryIndex by remember { mutableStateOf(0) }
    var expandedItem by remember { mutableStateOf<GdtCharacteristic?>(null) }

    val categories = listOf(
        "Tümü",
        "Form",
        "Oryantasyon",
        "Konum",
        "Salgı"
    )

    val allItems = GdtRepository.items

    val filteredItems = remember(searchQuery, selectedCategoryIndex) {
        allItems.filter { item ->
            val matchesCategory = when (selectedCategoryIndex) {
                1 -> item.category == GdtCategory.FORM
                2 -> item.category == GdtCategory.ORIENTATION
                3 -> item.category == GdtCategory.LOCATION
                4 -> item.category == GdtCategory.RUNOUT
                else -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                    item.nameTr.contains(searchQuery, ignoreCase = true) ||
                    item.nameEn.contains(searchQuery, ignoreCase = true) ||
                    item.technicalDescription.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = "Geometrik Toleranslar (GD&T)",
            subtitle = "12 STANDART SEMBOL VE ÖLÇÜM REHBERİ",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        // Search Bar
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = layoutInfo.wideContentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = layoutInfo.horizontalPadding, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Tolerans sembolü veya terim ara...", color = Color(0xFF7D8594), fontSize = 13.sp) },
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
                        .testTag("search_bar_gdt")
                )
            }
        }

        // Category Tabs
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0B0D11)),
            contentAlignment = Alignment.TopCenter
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedCategoryIndex,
                containerColor = Color(0xFF0B0D11),
                contentColor = Color.White,
                edgePadding = layoutInfo.horizontalPadding,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedCategoryIndex]),
                        color = KaplanOrangePrimary,
                        height = 2.5.dp
                    )
                },
                modifier = Modifier
                    .widthIn(max = layoutInfo.wideContentMaxWidth)
                    .fillMaxWidth()
            ) {
                categories.forEachIndexed { index, catName ->
                    Tab(
                        selected = selectedCategoryIndex == index,
                        onClick = { selectedCategoryIndex = index },
                        text = {
                            Text(
                                text = catName,
                                fontWeight = if (selectedCategoryIndex == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedCategoryIndex == index) KaplanOrangePrimary else KaplanMetallicGray,
                                fontSize = 13.sp
                            )
                        }
                    )
                }
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = layoutInfo.wideContentMaxWidth)
                    .fillMaxSize()
                    .padding(horizontal = layoutInfo.horizontalPadding),
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                responsiveGridItems(
                    items = filteredItems,
                    columns = layoutInfo.cardGridColumns,
                    key = { it.id }
                ) { item ->
                    val isExpanded = expandedItem?.id == item.id
                    GdtCard(
                        item = item,
                        isExpanded = isExpanded,
                        onToggle = {
                            expandedItem = if (isExpanded) null else item
                        }
                    )
                }

                item {
                    DisclaimerCard()
                }
            }
        }
        }
    }
}

@Composable
fun GdtCard(
    item: GdtCharacteristic,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    KaplanMetallicCard(
        accentColor = if (isExpanded) KaplanOrangePrimary else null,
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gdt_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // GD&T Symbol Box
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF17191F)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.symbolChar,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = KaplanOrangePrimary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.nameTr,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    )
                    Text(
                        text = "${item.nameEn} • ${item.category.titleTr}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = KaplanMetallicGray,
                            fontSize = 11.sp
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1D2028))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (item.datumRequired) "Datum Şart" else "Datumsuz",
                        color = if (item.datumRequired) Color(0xFFF59E0B) else KaplanMetallicSilver,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item.shortSummary,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = KaplanMetallicSilver,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp
                )
            )

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    // Feature Control Frame Example
                    FeatureControlFrame(item = item)

                    Spacer(modifier = Modifier.height(10.dp))

                    DetailRow(title = "Teknik Açıklama", content = item.technicalDescription)
                    DetailRow(title = "Tolerans Bölgesi", content = item.toleranceZone)
                    DetailRow(title = "Atölye Ölçüm Yöntemi", content = item.measurementMethod)
                    DetailRow(title = "Örnek Uygulama", content = item.practicalExample)
                }
            }
        }
    }
}

@Composable
fun FeatureControlFrame(item: GdtCharacteristic) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF17191F))
            .padding(10.dp)
    ) {
        Column {
            Text(
                text = "Teknik Resim Tolerans Kutusu (Feature Control Frame):",
                color = KaplanMetallicGray,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))

            ResponsiveHorizontalScrollBox {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF23262E))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "[ ${item.symbolChar} | 0.05 ${if (item.datumRequired) "| A | B ]" else "]"}",
                        color = KaplanOrangePrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

@Composable
fun DetailRow(title: String, content: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                color = KaplanOrangePrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp
            )
        )
        Text(
            text = content,
            style = MaterialTheme.typography.bodySmall.copy(
                color = Color(0xFFE5E7EB),
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        )
    }
}
