package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringModuleDescriptor
import com.example.domain.platform.StandardVerificationStatus
import com.example.domain.platform.TechnicalStandardReference
import com.example.domain.platform.TechnicalStandardsRegistry
import com.example.ui.theme.KaplanDashboardAccentPrimary
import com.example.ui.theme.KaplanDashboardBg
import com.example.ui.theme.KaplanDashboardCard
import com.example.ui.theme.KaplanDashboardCardBorder
import com.example.ui.theme.KaplanDashboardSubtitle
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber

/**
 * Ortak Çok Disiplinli Mühendislik Modül Şablonu.
 * Telefon & tablet responsive genişlik sınırını, koyu endüstriyel renkleri ve erişilebilirlik
 * hedeflerini standartlaştırır.
 */
@Composable
fun EngineeringModuleScaffold(
    title: String,
    subtitle: String = "",
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    topContent: (@Composable ColumnScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val palette = com.example.ui.theme.LocalKaplanThemePalette.current
    Scaffold(
        containerColor = palette.carbonBgBottom,
        topBar = {
            KaplanTopAppBar(
                title = title,
                subtitle = subtitle,
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        KaplanCarbonBackdrop(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = layoutInfo.horizontalPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (topContent != null) {
                    item {
                        Column(
                            modifier = Modifier.kaplanCenteredContent(layoutInfo.wideContentMaxWidth),
                            content = topContent
                        )
                    }
                }
                content()
            }
        }
    }
}

@Composable
fun PlatformStatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    textModifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 2,
            modifier = Modifier
                .padding(horizontal = 7.dp, vertical = 3.dp)
                .then(textModifier)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivePlatformModuleCard(
    descriptor: EngineeringModuleDescriptor,
    accessBadge: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = KaplanDashboardAccentPrimary
    val accessColor = when (accessBadge) {
        "ASKIDA" -> KaplanErrorRed
        "BAKIMDA" -> KaplanWarningAmber
        else -> KaplanSuccessGreen
    }
    val standardLabel = if (descriptor.standardIds.isNotEmpty()) {
        descriptor.standardIds
            .map { id -> TechnicalStandardsRegistry.findById(id)?.standardNumber ?: id.replace("_", " ") }
            .distinct()
            .joinToString(" • ")
    } else if (descriptor.discipline == EngineeringDiscipline.KAPLAN_AI) {
        "KAPLAN AI Altyapısı"
    } else {
        "KAPLAN Teknik Referansı"
    }
    KaplanMetallicCard(
        accentColor = accent,
        onClick = onOpen,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .testTag("platform_active_module_${descriptor.moduleKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = descriptor.titleTr,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = descriptor.titleTr,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = descriptor.subtitleTr,
                        color = KaplanDashboardSubtitle,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PlatformStatusPill(
                            text = accessBadge,
                            color = accessColor,
                            textModifier = Modifier.testTag("module_access_badge_${descriptor.moduleKey}")
                        )
                        PlatformStatusPill(
                            text = standardLabel,
                            color = KaplanMetallicSilver
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Modülü Aç",
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlannedModuleRoadmapCard(
    descriptor: EngineeringModuleDescriptor,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111317)),
        border = BorderStroke(1.dp, KaplanDashboardCardBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("platform_planned_module_${descriptor.moduleKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(KaplanWarningAmber.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.HourglassTop,
                    contentDescription = "Geliştirme Planında",
                    tint = KaplanWarningAmber,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = descriptor.titleTr,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = descriptor.subtitleTr,
                    color = KaplanDashboardSubtitle,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PlatformStatusPill(
                        text = "PLANLANDI • ${descriptor.targetPhase.code}",
                        color = KaplanWarningAmber
                    )
                    PlatformStatusPill(
                        text = "ÜCRETSİZ AÇILACAK",
                        color = KaplanDashboardAccentPrimary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StandardReferenceCard(
    standard: TechnicalStandardReference,
    modifier: Modifier = Modifier
) {
    val isVerified = standard.verificationStatus == StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
    val badgeColor = if (isVerified) KaplanSuccessGreen else KaplanWarningAmber
    KaplanMetallicCard(
        accentColor = badgeColor,
        cornerRadius = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("standard_ref_card_${standard.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = standard.standardNumber,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                PlatformStatusPill(
                    text = if (isVerified) "DOĞRULANMIŞ" else "FAZ PLANI",
                    color = badgeColor
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = standard.titleTr,
                color = Color(0xFFE5E7EB),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Sürüm: ${standard.versionOrRevision} • Tarih: ${standard.dataDate} • Kaynak: ${standard.source}",
                color = KaplanDashboardAccentPrimary,
                fontSize = 10.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Kapsam: ${standard.scopeTr}",
                color = KaplanDashboardSubtitle,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
fun FormulaExplanationCard(
    formulas: List<EngineeringFormulaInfo>,
    modifier: Modifier = Modifier
) {
    if (formulas.isEmpty()) return
    KaplanMetallicCard(
        accentColor = KaplanDashboardAccentPrimary,
        cornerRadius = 12.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Functions,
                    contentDescription = null,
                    tint = KaplanDashboardAccentPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Mühendislik Formül & Standart Özeti",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            formulas.forEach { f ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0E1014))
                        .padding(10.dp)
                ) {
                    Text(text = f.nameTr, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = f.equation, color = KaplanDashboardAccentPrimary, fontSize = 11.5.sp)
                    if (f.descriptionTr.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = f.descriptionTr, color = KaplanDashboardSubtitle, fontSize = 10.5.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisciplineFreeBannerCard(
    discipline: EngineeringDiscipline,
    activeCount: Int,
    plannedCount: Int,
    modifier: Modifier = Modifier
) {
    KaplanMetallicCard(
        accentColor = KaplanDashboardAccentPrimary,
        modifier = modifier
            .fillMaxWidth()
            .testTag("discipline_hub_banner_${discipline.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LockOpen,
                        contentDescription = "Ücretsiz Erişim",
                        tint = KaplanSuccessGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${discipline.orderNumber}. ${discipline.titleTr}",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        lineHeight = 20.sp
                    )
                }
                PlatformStatusPill(
                    text = "${discipline.targetPhase.code} • ÜCRETSİZ",
                    color = KaplanDashboardAccentPrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = discipline.descriptionTr,
                color = KaplanDashboardSubtitle,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Birim Kapsamı: ${discipline.unitScopeTr}",
                color = KaplanDashboardAccentPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Aktif Modül: $activeCount • Planlanan Modül (${discipline.targetPhase.code}): $plannedCount",
                color = Color(0xFFD4D8DF),
                fontSize = 11.sp
            )
        }
    }
}
