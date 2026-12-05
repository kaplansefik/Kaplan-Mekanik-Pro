package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.db.BearingCatalogEntity
import com.example.domain.calculations.BearingCalculator
import com.example.domain.calculations.BearingDimensionMatchItem
import com.example.domain.calculations.BearingDimensionMatcher
import com.example.domain.calculations.BearingMatchTier
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import com.example.ui.theme.KaplanWarningOrange
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun bearingBrandColor(manufacturer: String): Color = when {
    manufacturer.startsWith("SKF", ignoreCase = true) -> Color(0xFFC2410C)
    manufacturer.startsWith("FAG", ignoreCase = true) -> Color(0xFF047857)
    manufacturer.startsWith("NSK", ignoreCase = true) -> Color(0xFFE11D48)
    manufacturer.startsWith("NTN", ignoreCase = true) -> Color(0xFF10B981)
    manufacturer.startsWith("TIMKEN", ignoreCase = true) -> Color(0xFFD97706)
    manufacturer.startsWith("KOYO", ignoreCase = true) -> Color(0xFF6D28D9)
    else -> Color(0xFF525866)
}

fun bearingBrandDisplayName(manufacturer: String): String = when {
    manufacturer.equals("FAG", ignoreCase = true) -> "FAG / Schaeffler"
    manufacturer.startsWith("KOYO", ignoreCase = true) -> "KOYO / JTEKT"
    else -> manufacturer
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BearingResultCard(
    bearing: BearingCatalogEntity,
    isCompared: Boolean,
    isFavorite: Boolean = false,
    matchInfo: BearingDimensionMatchItem? = null,
    onFavoriteToggle: (() -> Unit)? = null,
    onCompareToggle: () -> Unit,
    onOpenDetails: () -> Unit,
    onSelectForCalculation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val brandColor = bearingBrandColor(bearing.manufacturer)
    val isExactMatch = matchInfo?.tier == BearingMatchTier.EXACT_3D ||
            matchInfo?.tier == BearingMatchTier.EXACT_2D_NO_WIDTH ||
            matchInfo?.tier == BearingMatchTier.EXACT_PARTIAL

    val cardAccent: Color? = when {
        isCompared -> KaplanOrangePrimary
        isExactMatch -> KaplanSuccessGreen
        matchInfo != null -> KaplanWarningAmber
        else -> null
    }

    KaplanMetallicCard(
        accentColor = cardAccent,
        cornerRadius = 14.dp,
        onClick = onOpenDetails,
        modifier = modifier
            .fillMaxWidth()
            .testTag("bearing_card_${bearing.code}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Top Header: Brand + Code + Series + Favorite & Compare
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(brandColor)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = bearingBrandDisplayName(bearing.manufacturer),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.5.sp
                        )
                    }

                    Text(
                        text = bearing.code,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        lineHeight = 18.sp
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF17191F))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Seri ${bearing.series}",
                            color = Color(0xFF9CA3AF),
                            fontSize = 9.5.sp
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onFavoriteToggle != null) {
                        IconButton(
                            onClick = onFavoriteToggle,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("btn_favorite_bearing_${bearing.code}")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = if (isFavorite) "Favorilerden Çıkar" else "Favoriye Ekle",
                                tint = if (isFavorite) Color(0xFFFFB700) else Color(0xFF9CA3AF),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable(onClick = onCompareToggle)
                            .padding(start = 2.dp)
                    ) {
                        Checkbox(
                            checked = isCompared,
                            onCheckedChange = { onCompareToggle() },
                            colors = CheckboxDefaults.colors(
                                checkedColor = KaplanOrangePrimary,
                                checkmarkColor = Color(0xFF060709)
                            ),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Kıyasla",
                            color = if (isCompared) KaplanOrangePrimary else Color(0xFF9CA3AF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = bearing.category,
                color = Color(0xFFD4D8DF),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )

            // Match Fit vs Operating Suitability Badges (Decoupled!)
            if (matchInfo != null) {
                Spacer(modifier = Modifier.height(6.dp))
                val matchAccent = when (matchInfo.tier) {
                    BearingMatchTier.EXACT_3D -> KaplanSuccessGreen
                    BearingMatchTier.EXACT_2D_NO_WIDTH, BearingMatchTier.EXACT_PARTIAL -> KaplanOrangePrimary
                    BearingMatchTier.WITHIN_TOLERANCE -> Color(0xFFD4D8DF)
                    BearingMatchTier.NEAR_DIMENSION -> KaplanWarningAmber
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(matchAccent.copy(alpha = 0.14f))
                        .border(1.dp, matchAccent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ölçü Uyumu: ${matchInfo.dimensionMatchLabel}",
                            color = matchAccent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "%${matchInfo.matchScorePercent.toInt()}",
                            color = matchAccent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                val op = matchInfo.operatingSuitability
                val opAccent = when {
                    !op.isEvaluated -> Color(0xFF9CA3AF)
                    op.isSuitable -> KaplanSuccessGreen
                    else -> KaplanErrorRed
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (op.isEvaluated) opAccent.copy(alpha = 0.14f) else Color(0xFF17191F))
                        .border(1.dp, opAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (op.isEvaluated) op.summaryText else "Çalışma Uygunluğu: ${op.summaryText}",
                        color = if (op.isEvaluated && !op.isSuitable) Color(0xFFFCA5A5) else opAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Visuals (Product Photo/Render + 2D Cross Section) + Key Metrics Grid
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF17191F))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    BearingProductVisual(
                        isRoller = bearing.isRoller,
                        brandColor = brandColor,
                        modifier = Modifier.size(44.dp)
                    )
                    BearingMiniCrossSection(
                        d = bearing.innerDiameterMm,
                        D = bearing.outerDiameterMm,
                        B = bearing.widthMm,
                        isRoller = bearing.isRoller,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("d × D × B", color = Color(0xFF7D8594), fontSize = 9.5.sp)
                    val bStr = if (bearing.widthMm % 1.0 == 0.0) bearing.widthMm.toInt().toString() else bearing.widthMm.toString()
                    Text(
                        text = "${bearing.innerDiameterMm.toInt()}×${bearing.outerDiameterMm.toInt()}×$bStr mm",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Dinamik C", color = Color(0xFF7D8594), fontSize = 9.5.sp)
                    Text(
                        text = "${bearing.dynamicRatingC_kN} kN",
                        color = KaplanOrangePrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Statik C₀", color = Color(0xFF7D8594), fontSize = 9.5.sp)
                    Text(
                        text = "${bearing.staticRatingC0_kN} kN",
                        color = Color(0xFFE5E7EB),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Limit Devir", color = Color(0xFF7D8594), fontSize = 9.5.sp)
                    Text(
                        text = "${bearing.speedLimitRpm.toInt()} RPM",
                        color = Color(0xFFD4D8DF),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Catalog Source & Version Date
            Text(
                text = "Kaynak: ${bearing.catalogSource} (${bearing.catalogVersionDate})",
                color = Color(0xFF7D8594),
                fontSize = 10.sp,
                lineHeight = 14.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Action Buttons (>= 48dp accessible touch target height)
            ResponsiveTwoColumnPair(
                horizontalSpacing = 8.dp,
                verticalSpacing = 8.dp,
                forceStack = layoutInfo.isNarrowPhone && layoutInfo.isLargeFont,
                leftWeight = 1f,
                rightWeight = 1.1f,
                first = { mod ->
                    OutlinedButton(
                        onClick = onOpenDetails,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF525866)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE5E7EB)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = mod
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_details_${bearing.code}")
                    ) {
                        Icon(Icons.Default.Info, contentDescription = "Detaylar", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Detay & Çizim", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                },
                second = { mod ->
                    KaplanOrangeActionButton(
                        text = "Hesaplamada Kullan",
                        onClick = onSelectForCalculation,
                        icon = Icons.Default.PlayArrow,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = mod.testTag("btn_use_for_calc_${bearing.code}")
                    )
                }
            )
        }
    }
}

@Composable
fun BearingDetailDialog(
    bearing: BearingCatalogEntity,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onUseInCalculation: () -> Unit
) {
    val brandColor = bearingBrandColor(bearing.manufacturer)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .widthIn(max = 680.dp),
        containerColor = KaplanDarkSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(brandColor)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = bearingBrandDisplayName(bearing.manufacturer),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = bearing.code,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        lineHeight = 20.sp
                    )
                }

                if (onToggleFavorite != null) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("btn_favorite_bearing_detail")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = if (isFavorite) "Favorilerden Çıkar" else "Favoriye Ekle",
                            tint = if (isFavorite) Color(0xFFFFB700) else Color(0xFF9CA3AF)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF17191F))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Doğrulanmış",
                            color = KaplanSuccessGreen,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = "Ürün Görseli & 2D Teknik Boyutlandırma Kesit Çizimi:",
                        color = Color(0xFF9CA3AF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val detailLayoutInfo = LocalKaplanLayoutInfo.current
                    if (detailLayoutInfo.isNarrowPhone || detailLayoutInfo.isLargeFont) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF17191F)),
                                contentAlignment = Alignment.Center
                            ) {
                                BearingProductVisual(
                                    isRoller = bearing.isRoller,
                                    brandColor = brandColor,
                                    modifier = Modifier.size(80.dp)
                                )
                            }
                            BearingParametricCadDrawing(
                                bearing = bearing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(155.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF08090C))
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(110.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF17191F)),
                                contentAlignment = Alignment.Center
                            ) {
                                BearingProductVisual(
                                    isRoller = bearing.isRoller,
                                    brandColor = brandColor,
                                    modifier = Modifier.size(92.dp)
                                )
                            }
                            BearingParametricCadDrawing(
                                bearing = bearing,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(155.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF08090C))
                            )
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF17191F)),
                        border = BorderStroke(1.dp, KaplanBorderGray),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            DetailSpecRow(label = "Üretici Marka", value = bearingBrandDisplayName(bearing.manufacturer))
                            DetailSpecRow(label = "Rulman Kodu", value = bearing.code)
                            DetailSpecRow(label = "Standart Serisi", value = bearing.series)
                            DetailSpecRow(label = "Rulman Tipi", value = bearing.category)
                            DetailSpecRow(label = "İç Çap (d)", value = "${bearing.innerDiameterMm} mm")
                            DetailSpecRow(label = "Dış Çap (D)", value = "${bearing.outerDiameterMm} mm")
                            DetailSpecRow(label = "Genişlik (B)", value = "${bearing.widthMm} mm")
                            DetailSpecRow(label = "Dinamik Yük Kapasitesi (C)", value = "${bearing.dynamicRatingC_kN} kN")
                            DetailSpecRow(label = "Statik Yük Kapasitesi (C₀)", value = "${bearing.staticRatingC0_kN} kN")
                            DetailSpecRow(label = "Devir Sınırı (Limit)", value = "${bearing.speedLimitRpm.toInt()} RPM")
                            DetailSpecRow(label = "Referans Devir", value = "${bearing.referenceSpeedRpm.toInt()} RPM")
                            DetailSpecRow(label = "Yuvarlanma Elemanı", value = if (bearing.isRoller) "Makaralı (p=10/3)" else "Hassas Bilyalı (p=3)")
                            DetailSpecRow(label = "Katalog Veri Kaynağı", value = bearing.catalogSource)
                            DetailSpecRow(label = "Katalog Güncelleme", value = "${bearing.catalogVersionDate} • Çevrimdışı Kayıtlı")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUseInCalculation,
                colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFF060709), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Hesaplamada Kullan", color = Color(0xFF060709), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Kapat", color = Color.White, fontSize = 12.sp)
            }
        }
    )
}

@Composable
fun DetailSpecRow(label: String, value: String) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    if (layoutInfo.isUltraNarrowPhone || (layoutInfo.isNarrowPhone && layoutInfo.isLargeFont)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
        ) {
            Text(text = label, color = Color(0xFF9CA3AF), fontSize = 11.sp)
            Text(
                text = value,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(text = label, color = Color(0xFF9CA3AF), fontSize = 11.sp, modifier = Modifier.weight(0.48f))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = value,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.52f)
            )
        }
    }
}

/**
 * Metallic 3D-shaded bearing product illustration canvas.
 */
@Composable
fun BearingProductVisual(
    isRoller: Boolean,
    brandColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f)
        val outerR = w * 0.46f
        val innerR = w * 0.21f
        val cageOuterR = w * 0.38f
        val cageInnerR = w * 0.28f

        // Outer metallic ring
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFD4D8DF), Color(0xFF7D8594), Color(0xFF3C414D)),
                center = center,
                radius = outerR
            ),
            radius = outerR,
            center = center
        )
        drawCircle(
            color = Color(0xFF111317),
            radius = cageOuterR,
            center = center
        )

        // Cage / Seal accent ring
        drawCircle(
            color = brandColor.copy(alpha = 0.72f),
            radius = (cageOuterR + cageInnerR) / 2f,
            center = center,
            style = Stroke(width = (cageOuterR - cageInnerR) * 0.55f)
        )

        // Rolling balls / rollers
        val elemCount = if (isRoller) 10 else 8
        val elemR = (cageOuterR - cageInnerR) * 0.48f
        val pitchR = (cageOuterR + cageInnerR) / 2f
        for (i in 0 until elemCount) {
            val angle = (2.0 * PI * i) / elemCount
            val ex = center.x + (pitchR * cos(angle)).toFloat()
            val ey = center.y + (pitchR * sin(angle)).toFloat()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFF9CA3AF), Color(0xFF525866)),
                    center = Offset(ex - elemR * 0.25f, ey - elemR * 0.25f),
                    radius = elemR * 1.4f
                ),
                center = Offset(ex, ey),
                radius = elemR
            )
        }

        // Inner metallic ring
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE5E7EB), Color(0xFF7D8594)),
                center = center,
                radius = cageInnerR
            ),
            radius = cageInnerR,
            center = center
        )
        // Shaft bore hole
        drawCircle(
            color = Color(0xFF08090C),
            radius = innerR,
            center = center
        )
        drawCircle(
            color = KaplanOrangePrimary.copy(alpha = 0.6f),
            radius = innerR,
            center = center,
            style = Stroke(width = 1.2f)
        )
    }
}

@Composable
fun BearingParametricCadDrawing(
    bearing: BearingCatalogEntity,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val d = bearing.innerDiameterMm
        val D = bearing.outerDiameterMm
        val B = bearing.widthMm

        val cx = w / 2f
        val cy = h / 2f

        val maxDim = (D * 1.35).toFloat()
        val scale = (h * 0.72f) / maxDim

        val halfD = (D.toFloat() / 2f) * scale
        val halfd = (d.toFloat() / 2f) * scale
        val halfB = (B.toFloat() / 2f) * scale.coerceIn(10f, 28f)

        val outerYTop = cy - halfD
        val outerYBottom = cy - (halfd + (halfD - halfd) * 0.72f)
        val innerYTop = cy - (halfd + (halfD - halfd) * 0.28f)
        val innerYBottom = cy - halfd

        val lowerInnerTop = cy + halfd
        val lowerOuterBottom = cy + halfD

        drawLine(
            color = Color(0xFF9CA3AF).copy(alpha = 0.45f),
            start = Offset(cx - halfB * 2.2f, cy),
            end = Offset(cx + halfB * 2.2f, cy),
            strokeWidth = 1.2f
        )

        val ringColor = Color(0xFF2D3139)
        val ringBorderColor = Color(0xFFD4D8DF)

        drawRect(color = ringColor, topLeft = Offset(cx - halfB, outerYTop), size = Size(halfB * 2, outerYBottom - outerYTop))
        drawRect(color = ringBorderColor, topLeft = Offset(cx - halfB, outerYTop), size = Size(halfB * 2, outerYBottom - outerYTop), style = Stroke(width = 1.5f))

        drawRect(color = ringColor, topLeft = Offset(cx - halfB, innerYTop), size = Size(halfB * 2, innerYBottom - innerYTop))
        drawRect(color = ringBorderColor, topLeft = Offset(cx - halfB, innerYTop), size = Size(halfB * 2, innerYBottom - innerYTop), style = Stroke(width = 1.5f))

        val rollingYUpper = (outerYBottom + innerYTop) / 2f
        val rollingRadius = (innerYTop - outerYBottom) * 0.46f

        if (bearing.isRoller) {
            drawRect(color = Color(0xFFE5E7EB), topLeft = Offset(cx - rollingRadius * 0.85f, rollingYUpper - rollingRadius), size = Size(rollingRadius * 1.7f, rollingRadius * 2f))
            drawRect(color = KaplanOrangePrimary, topLeft = Offset(cx - rollingRadius * 0.85f, rollingYUpper - rollingRadius), size = Size(rollingRadius * 1.7f, rollingRadius * 2f), style = Stroke(width = 1.2f))
        } else {
            drawCircle(color = Color(0xFFE5E7EB), center = Offset(cx, rollingYUpper), radius = rollingRadius)
            drawCircle(color = KaplanOrangePrimary, center = Offset(cx, rollingYUpper), radius = rollingRadius, style = Stroke(width = 1.2f))
        }

        val dimY = outerYTop - 10f
        drawLine(Color(0xFFF59E0B), Offset(cx - halfB, dimY), Offset(cx + halfB, dimY), strokeWidth = 1.2f)
        val dimXRight = cx + halfB + 14f
        drawLine(KaplanOrangePrimary, Offset(dimXRight, outerYTop), Offset(dimXRight, lowerOuterBottom), strokeWidth = 1.2f)
        val dimXLeft = cx - halfB - 14f
        drawLine(Color(0xFFD4D8DF), Offset(dimXLeft, innerYBottom), Offset(dimXLeft, lowerInnerTop), strokeWidth = 1.2f)

        val textPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 18f
            isAntiAlias = true
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        val bStr = if (B % 1.0 == 0.0) B.toInt().toString() else B.toString()
        drawContext.canvas.nativeCanvas.drawText("B=$bStr", cx - 22f, dimY - 4f, textPaint)
        drawContext.canvas.nativeCanvas.drawText("ØD=${D.toInt()}", dimXRight + 5f, cy, textPaint)
        drawContext.canvas.nativeCanvas.drawText("Ød=${d.toInt()}", dimXLeft - 56f, cy, textPaint)
    }
}

@Composable
fun BearingMiniCrossSection(
    d: Double,
    D: Double,
    B: Double,
    isRoller: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val outerRadius = w * 0.46f
        val innerRadius = w * 0.22f
        val center = Offset(w / 2f, h / 2f)

        drawCircle(color = Color(0xFF2D3139), center = center, radius = outerRadius)
        drawCircle(color = Color(0xFFD4D8DF), center = center, radius = outerRadius, style = Stroke(width = 1.5f))

        drawCircle(color = Color(0xFF0B0C0F), center = center, radius = innerRadius)
        drawCircle(color = KaplanOrangePrimary, center = center, radius = innerRadius, style = Stroke(width = 1.5f))

        val elementR = (outerRadius - innerRadius) * 0.28f
        val pitchR = (outerRadius + innerRadius) / 2f
        val angles = listOf(0.0, PI / 2, PI, 3 * PI / 2)

        for (a in angles) {
            val ex = center.x + (pitchR * cos(a)).toFloat()
            val ey = center.y + (pitchR * sin(a)).toFloat()
            if (isRoller) {
                drawRect(color = Color(0xFFE5E7EB), topLeft = Offset(ex - elementR * 0.8f, ey - elementR * 0.8f), size = Size(elementR * 1.6f, elementR * 1.6f))
            } else {
                drawCircle(color = Color(0xFFE5E7EB), center = Offset(ex, ey), radius = elementR)
            }
        }
    }
}

@Composable
fun BearingComparisonDialog(
    bearings: List<BearingCatalogEntity>,
    frInput: String,
    faInput: String,
    rpmInput: String,
    onFrChange: (String) -> Unit,
    onFaChange: (String) -> Unit,
    onRpmChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSelectForCalculation: (BearingCatalogEntity) -> Unit
) {
    val context = LocalContext.current
    val fr = frInput.toDoubleOrNull() ?: 5.0
    val fa = faInput.toDoubleOrNull() ?: 1.5
    val n = rpmInput.toDoubleOrNull() ?: 1500.0

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .widthIn(max = 700.dp),
        containerColor = KaplanDarkSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Compare, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Rulman Karşılaştırma (${bearings.size}/4)",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Çalışma Koşullarını Belirleyin:", color = Color(0xFFD4D8DF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                ResponsiveTwoColumnPair(
                    first = { mod ->
                        KaplanNumberField(value = frInput, onValueChange = onFrChange, label = "Radyal Fr", unitSuffix = "kN", testTag = "compare_input_fr", modifier = mod)
                    },
                    second = { mod ->
                        KaplanNumberField(value = faInput, onValueChange = onFaChange, label = "Eksenel Fa", unitSuffix = "kN", testTag = "compare_input_fa", modifier = mod)
                    }
                )
                KaplanNumberField(value = rpmInput, onValueChange = onRpmChange, label = "Devir n", unitSuffix = "RPM", testTag = "compare_input_rpm", modifier = Modifier.fillMaxWidth())

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(bearings) { b ->
                        val cat = BearingDimensionMatcher.mapCategory(b.category)
                        val lifeRes = BearingCalculator.calculateBearingLife(
                            radialLoadFr_kN = fr,
                            axialLoadFa_kN = fa,
                            dynamicRatingC_kN = b.dynamicRatingC_kN,
                            staticRatingC0_kN = b.staticRatingC0_kN,
                            operatingRpm = n,
                            category = cat,
                            speedLimitRpm = b.speedLimitRpm
                        )

                        Card(
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF17191F)),
                            border = BorderStroke(1.dp, KaplanBorderGray),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${bearingBrandDisplayName(b.manufacturer)} ${b.code}",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "${b.innerDiameterMm.toInt()}×${b.outerDiameterMm.toInt()}×${b.widthMm} mm",
                                        color = KaplanOrangePrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("C: ${b.dynamicRatingC_kN} kN | C₀: ${b.staticRatingC0_kN} kN", color = Color(0xFF9CA3AF), fontSize = 11.sp)
                                    Text("Limit: ${b.speedLimitRpm.toInt()} RPM", color = Color(0xFF9CA3AF), fontSize = 11.sp)
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "L₁₀h Ömrü: ${lifeRes.lifeL10hHours.toInt()} saat",
                                            color = if (lifeRes.isLifeSatisfied) KaplanSuccessGreen else KaplanWarningOrange,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            text = "Statik s₀: ${String.format("%.2f", lifeRes.staticSafetyFactorS0)} (${if (lifeRes.isStaticSafe) "Emniyetli" else "Düşük"})",
                                            color = if (lifeRes.isStaticSafe) Color.White else KaplanWarningOrange,
                                            fontSize = 10.5.sp
                                        )
                                    }

                                    Button(
                                        onClick = { onSelectForCalculation(b) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                                    ) {
                                        Text("Seç", color = Color(0xFF060709), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rows = bearings.map { b ->
                        val cat = BearingDimensionMatcher.mapCategory(b.category)
                        val lifeRes = BearingCalculator.calculateBearingLife(
                            radialLoadFr_kN = fr,
                            axialLoadFa_kN = fa,
                            dynamicRatingC_kN = b.dynamicRatingC_kN,
                            staticRatingC0_kN = b.staticRatingC0_kN,
                            operatingRpm = n,
                            category = cat,
                            speedLimitRpm = b.speedLimitRpm
                        )
                        listOf(
                            "${bearingBrandDisplayName(b.manufacturer)} ${b.code}",
                            b.category,
                            "${b.innerDiameterMm.toInt()}×${b.outerDiameterMm.toInt()}×${b.widthMm}",
                            "${b.dynamicRatingC_kN}",
                            "${b.staticRatingC0_kN}",
                            "${b.speedLimitRpm.toInt()} RPM",
                            "${lifeRes.lifeL10hHours.toInt()} sa",
                            String.format("%.2f", lifeRes.staticSafetyFactorS0),
                            if (lifeRes.isLifeSatisfied && lifeRes.isSpeedSafe) "Uygun" else "Riskli"
                        )
                    }

                    PdfReportGenerator.generateBearingComparisonPdf(
                        context = context,
                        frKn = fr,
                        faKn = fa,
                        operatingRpm = n,
                        comparisonRows = rows
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color(0xFF060709), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("PDF Raporu İndir", color = Color(0xFF060709), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Kapat", color = Color.White, fontSize = 11.5.sp)
            }
        }
    )
}
