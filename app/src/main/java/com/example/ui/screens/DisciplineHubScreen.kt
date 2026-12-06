package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.membership.FreeAccessRegistry
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.KaplanAiDisciplineContext
import com.example.domain.platform.PlatformModuleRegistry
import com.example.domain.platform.TechnicalStandardsRegistry
import com.example.ui.components.ActivePlatformModuleCard
import com.example.ui.components.DisciplineFreeBannerCard
import com.example.ui.components.EngineeringModuleScaffold
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.PlannedModuleRoadmapCard
import com.example.ui.components.StandardReferenceCard
import com.example.ui.components.kaplanCenteredContent
import com.example.ui.theme.KaplanDashboardAccentPrimary
import com.example.ui.theme.KaplanDashboardSubtitle

/**
 * 9 Ana Disiplin için Modüler Disiplin Merkezi Ekranı (P1 Altyapısı).
 * - Aktif mevcut modülleri doğrudan kendi hesaplama ekranlarına bağlar.
 * - P2-P8 fazında geliştirilecek modülleri asla "tamamlandı" gibi göstermeden,
 *   şeffaf biçimde "Geliştirme Planında (Faz Pn)" etiketiyle listeler.
 * - İlgili disiplin standartlarını, birim kapsamını ve KAPLAN AI bağlam bilgisini sunar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisciplineHubScreen(
    discipline: EngineeringDiscipline,
    membershipState: MembershipUiState = MembershipUiState(),
    favoriteRepository: com.example.data.repository.FavoriteRepository? = com.example.data.repository.LocalFavoriteRepository.current,
    calculationRepository: com.example.data.repository.CalculationRepository? = null,
    onNavigateBack: () -> Unit,
    onOpenRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    if (discipline == EngineeringDiscipline.MECHANICAL) {
        MechanicalCategoryDetailScreen(
            favoriteRepository = favoriteRepository,
            calculationRepository = calculationRepository,
            onNavigateBack = onNavigateBack,
            onOpenRoute = onOpenRoute,
            modifier = modifier
        )
        return
    }

    val layoutInfo = LocalKaplanLayoutInfo.current
    val activeModules = remember(discipline) {
        PlatformModuleRegistry.activeModulesForDiscipline(discipline)
    }
    val plannedModules = remember(discipline) {
        PlatformModuleRegistry.plannedModulesForDiscipline(discipline)
    }
    val isDirectMechanicalToolsView = false
    val disciplineStandards = remember(discipline) {
        TechnicalStandardsRegistry.findForDiscipline(discipline)
    }
    val aiContextSummary = remember(discipline) {
        KaplanAiDisciplineContext.profileFor(discipline)
    }

    EngineeringModuleScaffold(
        title = "${discipline.orderNumber}. ${discipline.titleTr}",
        subtitle = if (isDirectMechanicalToolsView) {
            "${activeModules.size} Mühendislik Aracı"
        } else {
            "${discipline.targetPhase.code} • Çok Disiplinli Mühendislik Altyapısı"
        },
        onNavigateBack = onNavigateBack,
        modifier = modifier.testTag("discipline_hub_screen_${discipline.id}")
    ) {
        if (!isDirectMechanicalToolsView) {
            item {
                Column(modifier = Modifier.kaplanCenteredContent(layoutInfo.wideContentMaxWidth)) {
                    DisciplineFreeBannerCard(
                        discipline = discipline,
                        activeCount = activeModules.size,
                        plannedCount = plannedModules.size
                    )
                }
            }
        }

        if (activeModules.isNotEmpty()) {
            if (!isDirectMechanicalToolsView) {
                item {
                    Column(modifier = Modifier.kaplanCenteredContent(layoutInfo.wideContentMaxWidth)) {
                        Text(
                            text = "Aktif ve Kullanıma Hazır Modüller (${activeModules.size})",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
            items(activeModules.size, key = { activeModules[it].moduleKey }) { idx ->
                val mod = activeModules[idx]
                val badge = FreeAccessRegistry.resolveAccessBadge(
                    moduleKey = mod.moduleKey,
                    isSuspended = membershipState.isSuspended,
                    aiServiceEnabled = membershipState.aiCapacityConfig.aiServiceEnabled
                )
                Column(modifier = Modifier.kaplanCenteredContent(layoutInfo.wideContentMaxWidth)) {
                    ActivePlatformModuleCard(
                        descriptor = mod,
                        accessBadge = badge,
                        onOpen = { mod.route?.let(onOpenRoute) }
                    )
                }
            }
        }

        if (!isDirectMechanicalToolsView && plannedModules.isNotEmpty()) {
            item {
                Column(modifier = Modifier.kaplanCenteredContent(layoutInfo.wideContentMaxWidth)) {
                    Text(
                        text = "Geliştirme Yol Haritası (${discipline.targetPhase.code}) – Henüz Aktif Değil (${plannedModules.size})",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Bu modüller Faz P1 mimari iskeletinde planlanmıştır; hesaplama motorları sonraki fazlarda eklenecektir.",
                        color = KaplanDashboardSubtitle,
                        fontSize = 11.5.sp
                    )
                }
            }
            items(plannedModules.size, key = { plannedModules[it].moduleKey }) { idx ->
                val planned = plannedModules[idx]
                Column(modifier = Modifier.kaplanCenteredContent(layoutInfo.wideContentMaxWidth)) {
                    PlannedModuleRoadmapCard(descriptor = planned)
                }
            }
        }

        if (disciplineStandards.isNotEmpty()) {
            item {
                Column(modifier = Modifier.kaplanCenteredContent(layoutInfo.wideContentMaxWidth)) {
                    Text(
                        text = "Referans Standartlar ve Teknik Veri Kapsamı (${disciplineStandards.size})",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
            items(disciplineStandards.size, key = { disciplineStandards[it].id }) { idx ->
                Column(modifier = Modifier.kaplanCenteredContent(layoutInfo.wideContentMaxWidth)) {
                    StandardReferenceCard(standard = disciplineStandards[idx])
                }
            }
        }

        if (aiContextSummary != null) {
            item {
                Column(modifier = Modifier.kaplanCenteredContent(layoutInfo.wideContentMaxWidth)) {
                    KaplanMetallicCard(
                        accentColor = KaplanDashboardAccentPrimary,
                        cornerRadius = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "KAPLAN AI Disiplin Bağlamı ve Doğrulama İlkesi",
                                color = KaplanDashboardAccentPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Birimler: ${aiContextSummary.recommendedUnitsTr}\nAI çıktıları yalnızca ön yorum niteliğindedir; kesin tasarım değerleri doğrulanmış yerel hesap motorları ile ayrı etiketlenir.",
                                color = KaplanDashboardSubtitle,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }
        if (discipline != EngineeringDiscipline.SHARED_ENGINEERING_TOOLS) {
            item {
                Column(modifier = Modifier.kaplanCenteredContent(layoutInfo.wideContentMaxWidth)) {
                    KaplanMetallicCard(
                        cornerRadius = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hub_shared_tools_quick_access")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Ortak Mühendislik Araçları Hızlı Erişim",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Birim dönüştürücü, malzeme/standart kütüphanesi, ortak hesaplar ve not defterine tek dokunuşla geçin.",
                                color = KaplanDashboardSubtitle,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "unit_converter" to "Birim Dönüştürücü",
                                    "materials" to "Malzeme & Standartlar",
                                    "shared_technical_calcs" to "Ortak Hesaplar",
                                    "notes" to "Not Defterim"
                                ).forEach { (route, label) ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onOpenRoute(route) },
                                        label = { Text(label, fontSize = 11.5.sp) },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("hub_quick_route_$route"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = Color(0xFF15171D),
                                            labelColor = KaplanDashboardAccentPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
