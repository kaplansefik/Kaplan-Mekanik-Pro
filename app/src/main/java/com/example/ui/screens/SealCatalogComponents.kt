package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.db.SealCatalogEntity
import com.example.domain.calculations.SealDimensionMatchItem
import com.example.domain.calculations.SealMatchTier
import com.example.domain.calculations.SealOperatingSuitability
import com.example.domain.calculations.SealSuitabilityLevel
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.SealProductVisualCanvas
import com.example.ui.components.SealTechnicalCrossSectionCanvas
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber

fun sealBrandColor(manufacturer: String): Color = when {
    manufacturer.startsWith("SKF", ignoreCase = true) -> Color(0xFFEA580C)
    manufacturer.startsWith("Freudenberg", ignoreCase = true) -> Color(0xFF525866)
    manufacturer.startsWith("NOK", ignoreCase = true) -> Color(0xFFE11D48)
    manufacturer.startsWith("Trelleborg", ignoreCase = true) -> Color(0xFFD97706)
    manufacturer.startsWith("Corteco", ignoreCase = true) -> Color(0xFF10B981)
    manufacturer.startsWith("Dichtomatik", ignoreCase = true) -> Color(0xFFF59E0B)
    else -> Color(0xFF7D8594)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SealResultCard(
    seal: SealCatalogEntity,
    isCompared: Boolean,
    matchInfo: SealDimensionMatchItem? = null,
    operatingSuitabilityOverride: SealOperatingSuitability? = null,
    onFavoriteToggle: () -> Unit,
    onCompareToggle: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val brandColor = sealBrandColor(seal.manufacturer)
    val isExact = matchInfo?.tier == SealMatchTier.EXACT_3D ||
        matchInfo?.tier == SealMatchTier.EXACT_2D_NO_WIDTH ||
        matchInfo?.tier == SealMatchTier.EXACT_PARTIAL
    val op = operatingSuitabilityOverride ?: matchInfo?.operatingSuitability

    val sealAccent: Color? = when {
        isCompared -> KaplanOrangePrimary
        isExact -> KaplanSuccessGreen
        matchInfo != null -> KaplanWarningAmber
        else -> null
    }

    KaplanMetallicCard(
        accentColor = sealAccent,
        cornerRadius = 14.dp,
        onClick = onOpenDetails,
        modifier = modifier
            .fillMaxWidth()
            .testTag("seal_card_${seal.code}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header row: Brand badge, Series, Favorite & Compare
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
                            text = seal.manufacturer,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF17191F))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Seri ${seal.series}",
                            color = Color(0xFF9CA3AF),
                            fontSize = 9.5.sp
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onFavoriteToggle,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("seal_fav_${seal.code}")
                    ) {
                        Icon(
                            imageVector = if (seal.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = if (seal.isFavorite) "Favorilerden Çıkar" else "Favoriye Ekle",
                            tint = if (seal.isFavorite) Color(0xFFFFB700) else Color(0xFF9CA3AF),
                            modifier = Modifier.size(21.dp)
                        )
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
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Kıyasla",
                            color = if (isCompared) KaplanOrangePrimary else Color(0xFF9CA3AF),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = seal.code,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.5.sp,
                lineHeight = 18.sp
            )

            Text(
                text = "${seal.sealType} • ${seal.housingType}",
                color = Color(0xFFD4D8DF),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 15.sp
            )

            // Decoupled Dimension Match Banner
            if (matchInfo != null) {
                Spacer(modifier = Modifier.height(6.dp))
                val matchAccent = when (matchInfo.tier) {
                    SealMatchTier.EXACT_3D -> KaplanSuccessGreen
                    SealMatchTier.EXACT_2D_NO_WIDTH, SealMatchTier.EXACT_PARTIAL -> Color(0xFFD4D8DF)
                    SealMatchTier.WITHIN_TOLERANCE -> KaplanOrangePrimary
                    SealMatchTier.NEAR_DIMENSION -> KaplanWarningAmber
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
                            fontSize = 10.sp,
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
            }

            // Decoupled Operating Suitability Banner
            if (op != null && op.isEvaluated) {
                Spacer(modifier = Modifier.height(4.dp))
                val opAccent = when (op.level) {
                    SealSuitabilityLevel.SUITABLE -> KaplanSuccessGreen
                    SealSuitabilityLevel.SUITABLE_WITH_NOTES -> KaplanWarningAmber
                    SealSuitabilityLevel.UNVERIFIED_DATA -> Color(0xFFD4D8DF)
                    SealSuitabilityLevel.NOT_SUITABLE -> KaplanErrorRed
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(opAccent.copy(alpha = 0.14f))
                        .border(1.dp, opAccent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = op.summaryText,
                        color = opAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Spec metrics strip
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF17191F))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SealMiniMetric("Ölçü (d×D×b)", "${fmtSeal(seal.innerDiameterMm)}×${fmtSeal(seal.outerDiameterMm)}×${fmtSeal(seal.widthMm)} mm")
                SealMiniMetric("Malzeme", seal.material)
                SealMiniMetric(
                    "Sıcaklık",
                    if (seal.minTempC != null && seal.maxTempC != null) {
                        "${seal.minTempC.toInt()}..+${seal.maxTempC.toInt()}°C"
                    } else "Veri doğrulanmadı"
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Dudak: ${seal.lipType}",
                    color = Color(0xFF9CA3AF),
                    fontSize = 10.sp,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = seal.standards,
                    color = Color(0xFFD4D8DF),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            ResponsiveTwoColumnPair(
                horizontalSpacing = 8.dp,
                verticalSpacing = 8.dp,
                forceStack = layoutInfo.isNarrowPhone && layoutInfo.isLargeFont,
                leftWeight = 1.15f,
                rightWeight = 0.85f,
                first = { mod ->
                    OutlinedButton(
                        onClick = onOpenDetails,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = mod.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Detay & Kesit", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                },
                second = { mod ->
                    OutlinedButton(
                        onClick = onCompareToggle,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isCompared) KaplanSuccessGreen else KaplanBorderGray),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = mod.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            Icons.Default.Compare,
                            contentDescription = null,
                            tint = if (isCompared) KaplanSuccessGreen else Color(0xFF9CA3AF),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isCompared) "Listede" else "Kıyasla",
                            color = if (isCompared) KaplanSuccessGreen else Color(0xFFD4D8DF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun SealMiniMetric(label: String, value: String) {
    Column {
        Text(text = label, color = Color(0xFF7D8594), fontSize = 9.sp)
        Text(text = value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SealDetailDialog(
    seal: SealCatalogEntity,
    onToggleFavorite: () -> Unit,
    onAddToCompare: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tempText = if (seal.minTempC != null && seal.maxTempC != null) {
        "${seal.minTempC.toInt()} °C ile +${seal.maxTempC.toInt()} °C"
    } else {
        "Üretici verisi doğrulanmadı"
    }
    val pressureText = seal.maxPressureBar?.let { "Maks. ${fmtSeal(it)} bar" }
        ?: "Üretici verisi doğrulanmadı (p×v diyagramına bağlı)"
    val speedText = seal.maxSpeedMps?.let { "Maks. ${fmtSeal(it)} m/s" }
        ?: "Üretici verisi doğrulanmadı (p×v diyagramına bağlı)"

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .widthIn(max = 680.dp),
        containerColor = Color(0xFF111317),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${seal.manufacturer} • ${seal.code}",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "${seal.sealType} (${seal.material})",
                        color = KaplanOrangePrimary,
                        fontSize = 11.sp
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = if (seal.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "Favori",
                        tint = if (seal.isFavorite) Color(0xFFFFB700) else Color(0xFF9CA3AF)
                    )
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    SealProductVisualCanvas(seal = seal)
                }
                item {
                    SealTechnicalCrossSectionCanvas(seal = seal)
                }
                item {
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
                        border = BorderStroke(1.dp, KaplanBorderGray),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text("TEKNİK KATALOG VERİLERİ", color = KaplanOrangePrimary, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                            SealDetailRow("Ürün Kodu", seal.code)
                            SealDetailRow("Üretici Marka", seal.manufacturer)
                            SealDetailRow("Seri / Profil", seal.series)
                            SealDetailRow("Keçe Türü", seal.sealType)
                            SealDetailRow("Ölçüler (d × D × b)", "${fmtSeal(seal.innerDiameterMm)} × ${fmtSeal(seal.outerDiameterMm)} × ${fmtSeal(seal.widthMm)} mm")
                            SealDetailRow("Malzeme", "${seal.material} (${seal.materialCompoundCode})")
                            SealDetailRow("Dudak Yapısı", seal.lipType)
                            SealDetailRow("Gövde Tipi", seal.housingType)
                            SealDetailRow("Sıcaklık Aralığı", tempText)
                            SealDetailRow("Basınç Sınırı", pressureText)
                            SealDetailRow("Çevre Hızı Sınırı", speedText)
                            HorizontalDivider(color = KaplanBorderGray, modifier = Modifier.padding(vertical = 3.dp))
                            SealDetailRow("İlgili Standartlar", seal.standards)
                            Text(
                                text = "Standart Kapsamı: ${seal.standardComplianceScope}",
                                color = Color(0xFF9CA3AF),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "Akışkan Uyumu: ${seal.fluidCompatibilitySummary}",
                                color = Color(0xFFD4D8DF),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "Mil Yüzey Şartı: ${seal.shaftSurfaceRequirement}",
                                color = Color(0xFFD4D8DF),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "Mühendislik Notu: ${seal.operatingNotes}",
                                color = Color(0xFF9CA3AF),
                                fontSize = 10.sp
                            )
                            HorizontalDivider(color = KaplanBorderGray, modifier = Modifier.padding(vertical = 3.dp))
                            SealDetailRow("Teknik Doküman", seal.technicalDocumentName)
                            SealDetailRow("Veri Kaynağı", seal.catalogSource)
                            SealDetailRow("Katalog Güncelleme", seal.catalogUpdateDate)
                        }
                    }
                }
            }
        },
        confirmButton = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        PdfReportGenerator.generateAndShareReport(
                            context = context,
                            calculationTitle = "Keçe Teknik Föyü: ${seal.manufacturer} ${seal.code}",
                            category = "Keçe Kataloğu (DIN 3760 / ISO 6194)",
                            inputs = listOf(
                                "Üretici & Kod" to "${seal.manufacturer} — ${seal.code}",
                                "Ölçüler (d × D × b)" to "${fmtSeal(seal.innerDiameterMm)} × ${fmtSeal(seal.outerDiameterMm)} × ${fmtSeal(seal.widthMm)} mm",
                                "Malzeme & Hamur" to "${seal.material} (${seal.materialCompoundCode})",
                                "Dudak & Gövde" to "${seal.lipType} / ${seal.housingType}"
                            ),
                            formulas = listOf("Çevre Hızı: v = (π × d × n) / 60.000 [m/s]"),
                            steps = listOf(
                                "Standart: ${seal.standards}",
                                "Standart Kapsamı: ${seal.standardComplianceScope}",
                                "Akışkan Uyumu: ${seal.fluidCompatibilitySummary}",
                                "Mil Yüzeyi: ${seal.shaftSurfaceRequirement}",
                                "Doküman: ${seal.technicalDocumentName}"
                            ),
                            results = listOf(
                                "Sıcaklık Aralığı" to tempText,
                                "Basınç Sınırı" to pressureText,
                                "Çevre Hızı Sınırı" to speedText,
                                "Veri Kaynağı" to seal.catalogSource,
                                "Katalog Tarihi" to seal.catalogUpdateDate
                            ),
                            technicalNotes = seal.operatingNotes
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFD4D8DF)),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color(0xFFD4D8DF), modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF", color = Color(0xFFD4D8DF), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }

                Button(
                    onClick = onAddToCompare,
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Kıyasla", color = Color(0xFF060709), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, KaplanBorderGray),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Kapat", color = Color.White, fontSize = 11.sp)
            }
        }
    )
}

@Composable
private fun SealDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = Color(0xFF9CA3AF),
            fontSize = 10.5.sp,
            modifier = Modifier.weight(0.42f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            color = Color.White,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
fun SealComparisonDialog(
    seals: List<SealCatalogEntity>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .widthIn(max = 720.dp),
        containerColor = Color(0xFF111317),
        title = {
            Text(
                text = "Keçe Karşılaştırma (${seals.size} Ürün)",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp
            )
        },
        text = {
            val hScroll = rememberScrollState()
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier.horizontalScroll(hScroll),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SealCompareRow("Üretici / Kod", seals.map { "${it.manufacturer}\n${it.code}" }, isHeader = true)
                        SealCompareRow("Ölçü (d×D×b)", seals.map { "${fmtSeal(it.innerDiameterMm)}×${fmtSeal(it.outerDiameterMm)}×${fmtSeal(it.widthMm)} mm" })
                        SealCompareRow("Malzeme", seals.map { "${it.material}\n(${it.materialCompoundCode})" })
                        SealCompareRow("Keçe Tipi", seals.map { it.sealType })
                        SealCompareRow("Dudak Yapısı", seals.map { it.lipType })
                        SealCompareRow("Gövde Tipi", seals.map { it.housingType })
                        SealCompareRow("Standart", seals.map { it.standards })
                        SealCompareRow(
                            "Sıcaklık Sınırı",
                            seals.map {
                                if (it.minTempC != null && it.maxTempC != null) "${it.minTempC.toInt()}..+${it.maxTempC.toInt()} °C"
                                else "Üretici verisi doğrulanmadı"
                            }
                        )
                        SealCompareRow(
                            "Maks. Basınç",
                            seals.map { it.maxPressureBar?.let { p -> "${fmtSeal(p)} bar" } ?: "Üretici verisi doğrulanmadı" }
                        )
                        SealCompareRow(
                            "Maks. Çevre Hızı",
                            seals.map { it.maxSpeedMps?.let { v -> "${fmtSeal(v)} m/s" } ?: "Üretici verisi doğrulanmadı" }
                        )
                        SealCompareRow("Teknik Doküman", seals.map { it.technicalDocumentName })
                        SealCompareRow("Güncelleme", seals.map { it.catalogUpdateDate })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Kapat", color = Color(0xFF060709), fontWeight = FontWeight.ExtraBold)
            }
        }
    )
}

@Composable
private fun SealCompareRow(
    attribute: String,
    values: List<String>,
    isHeader: Boolean = false
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isHeader) Color(0xFF1D2028) else KaplanDarkSurface)
            .border(1.dp, KaplanBorderGray, RoundedCornerShape(6.dp))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = attribute,
            color = KaplanOrangePrimary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(110.dp)
        )
        values.forEach { v ->
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = v,
                color = Color.White,
                fontSize = 10.5.sp,
                fontWeight = if (isHeader) FontWeight.ExtraBold else FontWeight.Normal,
                modifier = Modifier.width(140.dp)
            )
        }
    }
}

fun fmtSeal(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else String.format("%.2f", value)
}
