package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.BearingCatalogEntity
import com.example.data.db.SealCatalogEntity
import com.example.domain.recognition.ConfidenceLevel
import com.example.domain.recognition.DimensionFieldKey
import com.example.domain.recognition.MechanicalPartTaxonomy
import com.example.domain.recognition.PartCatalogIntegrationResult
import com.example.domain.recognition.PartDimensionsInput
import com.example.domain.recognition.PartVisualAnalysisResult
import com.example.domain.recognition.SelectedPartPhoto
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanAnthracite
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartRecognitionResultView(
    photos: List<SelectedPartPhoto>,
    analysis: PartVisualAnalysisResult,
    catalogIntegration: PartCatalogIntegrationResult,
    dimensionsInput: PartDimensionsInput,
    onDimensionsChanged: (PartDimensionsInput) -> Unit,
    onApplyDimensions: () -> Unit,
    onOpenTargetModule: (String) -> Unit,
    onExportPdf: () -> Unit,
    onAskInChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val confidenceColor = when (analysis.confidenceLevel) {
        ConfidenceLevel.YUKSEK -> KaplanSuccessGreen
        ConfidenceLevel.ORTA -> Color(0xFFD4D8DF)
        ConfidenceLevel.DUSUK -> KaplanWarningAmber
        ConfidenceLevel.BELIRSIZ -> KaplanErrorRed
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("p4_result_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Primary Recognition Summary Card
        KaplanMetallicCard(
            accentColor = confidenceColor,
            cornerRadius = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GÖRSEL YAPAY ZEKÂ TANIMA SONUCU",
                            color = KaplanOrangePrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = analysis.partName,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${analysis.categoryGroup} • ${analysis.partType}",
                            color = KaplanMetallicGray,
                            fontSize = 12.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(confidenceColor.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${analysis.confidenceLevel.label}\n%${(analysis.confidenceScore * 100).toInt()}",
                            color = confidenceColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (photos.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        photos.forEachIndexed { index, photo ->
                            Image(
                                bitmap = photo.bitmap.asImageBitmap(),
                                contentDescription = "Analiz edilen fotoğraf ${index + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }

                if (analysis.isBlurryOrAmbiguous || analysis.confidenceLevel == ConfidenceLevel.BELIRSIZ || analysis.confidenceLevel == ConfidenceLevel.DUSUK) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(KaplanWarningAmber.copy(alpha = 0.14f))
                            .padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Görsel belirsizlik uyarısı",
                            tint = KaplanWarningAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Belirsizlik / Görsel Netliği Uyarısı: ${analysis.imageQualityNote}",
                            color = Color(0xFFFDE68A),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                HorizontalDivider(color = KaplanBorderGray)

                // Key Metadata Rows
                MetaLineRow(label = "Marka / Model", value = analysis.brandAndModel)
                MetaLineRow(
                    label = "Okunan Ürün Kodları",
                    value = if (analysis.productCodes.isEmpty()) "Okunamadı (Asla tahmin edilmedi)" else analysis.productCodes.joinToString(", "),
                    valueColor = if (analysis.productCodes.isEmpty()) KaplanMetallicGray else KaplanSuccessGreen
                )

                if (analysis.physicalFeatures.isNotEmpty()) {
                    Text(
                        text = "Tespit Edilen Fiziksel Özellikler",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    analysis.physicalFeatures.forEach { feat ->
                        Text(
                            text = "• $feat",
                            color = Color(0xFFD4D8DF),
                            fontSize = 11.5.sp
                        )
                    }
                }

                if (analysis.probableApplications.isNotEmpty()) {
                    Text(
                        text = "Muhtemel Kullanım Alanları",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        analysis.probableApplications.forEach { app ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(KaplanAnthracite)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(text = app, color = Color(0xFFD4D8DF), fontSize = 11.sp)
                            }
                        }
                    }
                }

                if (analysis.undeterminedDetails.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF17191F))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Görselden Kesin Belirlenemeyen Hususlar",
                            color = KaplanWarningAmber,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        analysis.undeterminedDetails.forEach { item ->
                            Text(
                                text = "• $item",
                                color = Color(0xFFD4D8DF),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // 2. Alternative Possibilities (if present)
        if (analysis.alternatives.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
                border = BorderStroke(0.8.dp, KaplanBorderGray),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Alternatif Parça İhtimalleri",
                        color = KaplanWarningAmber,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    analysis.alternatives.forEach { alt ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(KaplanAnthracite)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "${alt.name} (${alt.category})",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = alt.reason,
                                color = KaplanMetallicGray,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // 3. Context-Aware Caliper Dimension Prompt & Entry Card
        val fields = MechanicalPartTaxonomy.dimensionFieldsForTarget(analysis.moduleTarget)
        KaplanMetallicCard(
            accentColor = KaplanOrangePrimary,
            cornerRadius = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Straighten,
                        contentDescription = null,
                        tint = KaplanOrangePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Kumpas Ölçüleri ile Doğrulama",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = analysis.recommendedDimensionsPrompt,
                    color = KaplanMetallicGray,
                    fontSize = 11.5.sp
                )

                val chunkedFields = fields.chunked(2)
                chunkedFields.forEach { pair ->
                    if (pair.size == 2) {
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                DimensionFieldInput(
                                    config = pair[0],
                                    value = readDimensionValue(dimensionsInput, pair[0].key),
                                    onValueChange = { onDimensionsChanged(writeDimensionValue(dimensionsInput, pair[0].key, it)) },
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                DimensionFieldInput(
                                    config = pair[1],
                                    value = readDimensionValue(dimensionsInput, pair[1].key),
                                    onValueChange = { onDimensionsChanged(writeDimensionValue(dimensionsInput, pair[1].key, it)) },
                                    modifier = mod
                                )
                            }
                        )
                    } else {
                        DimensionFieldInput(
                            config = pair[0],
                            value = readDimensionValue(dimensionsInput, pair[0].key),
                            onValueChange = { onDimensionsChanged(writeDimensionValue(dimensionsInput, pair[0].key, it)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                KaplanOrangeActionButton(
                    text = "Ölçü ile Katalogda Ara / Doğrula",
                    onClick = onApplyDimensions,
                    icon = Icons.Default.Search,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_p4_match_catalog")
                )
            }
        }

        // 4. Separate Catalog & Module Matching Card
        KaplanMetallicCard(
            accentColor = KaplanOrangePrimary,
            cornerRadius = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("p4_catalog_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "KATALOG VE MODÜL DOĞRULAMASI",
                    color = KaplanOrangePrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = catalogIntegration.checkedCatalogName.ifBlank { analysis.moduleTarget.displayLabel },
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )

                // Disclaimer separating visual guess from catalog verification
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(KaplanAnthracite)
                        .padding(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = Color(0xFFD4D8DF),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = catalogIntegration.isVisualOnlyNotice,
                        color = Color(0xFFD4D8DF),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }

                if (catalogIntegration.moduleGuidance.isNotBlank()) {
                    Text(
                        text = catalogIntegration.moduleGuidance,
                        color = Color(0xFFE5E7EB),
                        fontSize = 11.5.sp
                    )
                }

                if (catalogIntegration.bearingCodeMatches.isNotEmpty()) {
                    Text(
                        text = "Okunan Koddan Rulman Eşleşmeleri (${catalogIntegration.bearingCodeMatches.size})",
                        color = KaplanSuccessGreen,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    catalogIntegration.bearingCodeMatches.take(4).forEach { b ->
                        BearingMatchRow(bearing = b, badgeText = "Kod Eşleşmesi")
                    }
                }

                if (catalogIntegration.bearingExactMatches.isNotEmpty()) {
                    Text(
                        text = "Ölçüden Rulman Tam Eşleşmeleri (${catalogIntegration.bearingExactMatches.size})",
                        color = KaplanSuccessGreen,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    catalogIntegration.bearingExactMatches.take(5).forEach { item ->
                        BearingMatchRow(bearing = item.bearing, badgeText = item.dimensionMatchLabel)
                    }
                }

                if (catalogIntegration.bearingNearMatches.isNotEmpty()) {
                    Text(
                        text = "Yakın Ölçülü Rulman Adayları (Tam Eşleşme Değil)",
                        color = KaplanWarningAmber,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    catalogIntegration.bearingNearMatches.take(3).forEach { item ->
                        BearingMatchRow(bearing = item.bearing, badgeText = item.dimensionMatchLabel)
                    }
                }

                if (catalogIntegration.sealCodeMatches.isNotEmpty()) {
                    Text(
                        text = "Okunan Koddan Keçe Eşleşmeleri (${catalogIntegration.sealCodeMatches.size})",
                        color = KaplanSuccessGreen,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    catalogIntegration.sealCodeMatches.take(4).forEach { s ->
                        SealMatchRow(seal = s, badgeText = "Kod Eşleşmesi")
                    }
                }

                if (catalogIntegration.sealExactMatches.isNotEmpty()) {
                    Text(
                        text = "Ölçüden Keçe Tam Eşleşmeleri (${catalogIntegration.sealExactMatches.size})",
                        color = KaplanSuccessGreen,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    catalogIntegration.sealExactMatches.take(5).forEach { item ->
                        SealMatchRow(seal = item.seal, badgeText = item.dimensionMatchLabel)
                    }
                }

                if (catalogIntegration.sealNearMatches.isNotEmpty()) {
                    Text(
                        text = "Yakın Ölçülü Keçe Adayları (Tam Eşleşme Değil)",
                        color = KaplanWarningAmber,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    catalogIntegration.sealNearMatches.take(3).forEach { item ->
                        SealMatchRow(seal = item.seal, badgeText = item.dimensionMatchLabel)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Action Buttons
                if (!catalogIntegration.targetModuleRoute.isNullOrBlank()) {
                    Button(
                        onClick = { onOpenTargetModule(catalogIntegration.targetModuleRoute) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KaplanOrangePrimary,
                            contentColor = Color(0xFF060709)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_p4_open_module")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = catalogIntegration.targetModuleLabel.ifBlank { "İlgili Hesaplama / Katalog Modülüne Git" },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                ResponsiveTwoColumnPair(
                    first = { mod ->
                        OutlinedButton(
                            onClick = onExportPdf,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.65f)),
                            modifier = mod
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_p4_export_pdf")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = KaplanOrangePrimary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PDF Kaydet",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    },
                    second = { mod ->
                        OutlinedButton(
                            onClick = onAskInChat,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, KaplanSuccessGreen.copy(alpha = 0.6f)),
                            modifier = mod
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_p4_ask_in_chat")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Forum,
                                contentDescription = null,
                                tint = KaplanSuccessGreen,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sohbette Sor",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MetaLineRow(
    label: String,
    value: String,
    valueColor: Color = Color.White
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = KaplanMetallicGray,
            fontSize = 11.5.sp,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun BearingMatchRow(
    bearing: BearingCatalogEntity,
    badgeText: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(KaplanAnthracite)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${bearing.manufacturer} ${bearing.code}",
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = badgeText,
                color = KaplanOrangePrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = "Ölçü: ${bearing.innerDiameterMm} × ${bearing.outerDiameterMm} × ${bearing.widthMm} mm • ${bearing.category}",
            color = Color(0xFFD4D8DF),
            fontSize = 11.sp
        )
        Text(
            text = "C: ${bearing.dynamicRatingC_kN} kN | C0: ${bearing.staticRatingC0_kN} kN | Devir: ${bearing.speedLimitRpm.toInt()} rpm",
            color = KaplanMetallicGray,
            fontSize = 10.5.sp
        )
        Text(
            text = "Kaynak: ${bearing.catalogSource}",
            color = KaplanMetallicGray,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun SealMatchRow(
    seal: SealCatalogEntity,
    badgeText: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(KaplanAnthracite)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${seal.manufacturer} ${seal.code}",
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = badgeText,
                color = KaplanOrangePrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = "Ölçü: ${seal.innerDiameterMm} × ${seal.outerDiameterMm} × ${seal.widthMm} mm • ${seal.material}",
            color = Color(0xFFD4D8DF),
            fontSize = 11.sp
        )
        Text(
            text = "${seal.sealType} • ${seal.lipType}",
            color = KaplanMetallicGray,
            fontSize = 10.5.sp
        )
        Text(
            text = "Kaynak: ${seal.catalogSource}",
            color = KaplanMetallicGray,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun DimensionFieldInput(
    config: com.example.domain.recognition.PartDimensionFieldConfig,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tag = when (config.key) {
        DimensionFieldKey.INNER_DIAMETER -> "p4_input_d"
        DimensionFieldKey.OUTER_DIAMETER -> "p4_input_outer_d"
        DimensionFieldKey.WIDTH -> "p4_input_width"
        DimensionFieldKey.LENGTH -> "p4_input_length"
        DimensionFieldKey.THICKNESS -> "p4_input_thickness"
        DimensionFieldKey.EXTRA_SPEC -> "p4_input_extra"
    }
    val keyboardType = if (config.key == DimensionFieldKey.EXTRA_SPEC) {
        KeyboardType.Text
    } else {
        KeyboardType.Decimal
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(
                text = if (config.unit.isNotBlank()) "${config.label} (${config.unit})" else config.label,
                fontSize = 11.5.sp
            )
        },
        placeholder = { Text(config.helper, fontSize = 11.sp, color = Color(0xFF7D8594)) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
        modifier = modifier.testTag(tag)
    )
}

private fun readDimensionValue(input: PartDimensionsInput, key: DimensionFieldKey): String {
    return when (key) {
        DimensionFieldKey.INNER_DIAMETER -> input.innerDiameterMm
        DimensionFieldKey.OUTER_DIAMETER -> input.outerDiameterMm
        DimensionFieldKey.WIDTH -> input.widthMm
        DimensionFieldKey.LENGTH -> input.lengthMm
        DimensionFieldKey.THICKNESS -> input.thicknessMm
        DimensionFieldKey.EXTRA_SPEC -> input.extraSpec
    }
}

private fun writeDimensionValue(
    input: PartDimensionsInput,
    key: DimensionFieldKey,
    value: String
): PartDimensionsInput {
    return when (key) {
        DimensionFieldKey.INNER_DIAMETER -> input.copy(innerDiameterMm = value)
        DimensionFieldKey.OUTER_DIAMETER -> input.copy(outerDiameterMm = value)
        DimensionFieldKey.WIDTH -> input.copy(widthMm = value)
        DimensionFieldKey.LENGTH -> input.copy(lengthMm = value)
        DimensionFieldKey.THICKNESS -> input.copy(thicknessMm = value)
        DimensionFieldKey.EXTRA_SPEC -> input.copy(extraSpec = value)
    }
}
