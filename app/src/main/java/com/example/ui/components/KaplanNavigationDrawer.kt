package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppScreen
import com.example.R
import com.example.domain.platform.EngineeringDiscipline
import com.example.ui.screens.MembershipUiState
import com.example.ui.screens.SocialMediaHelper
import com.example.ui.theme.KaplanDashboardSubtitle
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangeGlow
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSteelBorder

private data class DrawerCategoryEntry(
    val title: String,
    val icon: ImageVector,
    val ringColor: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun KaplanNavigationDrawerSheet(
    currentScreen: AppScreen,
    homeSelectedTab: Int,
    membershipState: MembershipUiState,
    onSelectHomeTab: (Int) -> Unit,
    onOpenDiscipline: (EngineeringDiscipline) -> Unit,
    onOpenScreen: (AppScreen) -> Unit,
    onOpenMaterialsTab: (Int) -> Unit,
    onOpenAssistant: () -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val layoutInfo = LocalKaplanLayoutInfo.current
    var categoriesExpanded by rememberSaveable { mutableStateOf(true) }

    val userDisplayName = remember(membershipState) {
        if (membershipState.isSignedIn) {
            membershipState.profile?.displayName
                ?.takeIf { it.isNotBlank() }
                ?: membershipState.authDisplayName.takeIf { it.isNotBlank() }
                ?: membershipState.authEmail.takeIf { it.isNotBlank() }
                ?: "KAPLAN Üyesi"
        } else {
            "Misafir Mühendis"
        }
    }
    val userSubtext = remember(membershipState) {
        if (membershipState.isSignedIn) {
            membershipState.profile?.profession?.takeIf { it.isNotBlank() }
                ?: membershipState.authEmail.takeIf { it.isNotBlank() }
                ?: "Mühendislik Araçları"
        } else {
            "Giriş yap • Mühendislik Araçları"
        }
    }

    val drawerCategories = remember(onCloseDrawer, onOpenDiscipline, onOpenScreen) {
        listOf(
            DrawerCategoryEntry(
                title = "Makine ve Mekanik Sistemler",
                icon = Icons.Default.Settings,
                ringColor = KaplanOrangePrimary,
                testTag = "drawer_disc_${EngineeringDiscipline.MECHANICAL.id}",
                onClick = {
                    onCloseDrawer()
                    onOpenDiscipline(EngineeringDiscipline.MECHANICAL)
                }
            ),
            DrawerCategoryEntry(
                title = "Hidrolik ve Pnömatik",
                icon = Icons.Default.Speed,
                ringColor = KaplanOrangeGlow,
                testTag = "drawer_disc_${EngineeringDiscipline.HYDRAULIC_PNEUMATIC.id}",
                onClick = {
                    onCloseDrawer()
                    onOpenDiscipline(EngineeringDiscipline.HYDRAULIC_PNEUMATIC)
                }
            ),
            DrawerCategoryEntry(
                title = "Akışkan Sistemleri",
                icon = Icons.Default.WaterDrop,
                ringColor = KaplanMetallicSilver,
                testTag = "drawer_disc_fluid_systems",
                onClick = {
                    onCloseDrawer()
                    onOpenScreen(AppScreen.PIPE)
                }
            ),
            DrawerCategoryEntry(
                title = "İmalat ve Üretim",
                icon = Icons.Default.Build,
                ringColor = KaplanOrangePrimary,
                testTag = "drawer_disc_${EngineeringDiscipline.MANUFACTURING_PRODUCTION.id}",
                onClick = {
                    onCloseDrawer()
                    onOpenDiscipline(EngineeringDiscipline.MANUFACTURING_PRODUCTION)
                }
            ),
            DrawerCategoryEntry(
                title = "Bakım ve Güvenilirlik",
                icon = Icons.Default.Engineering,
                ringColor = Color(0xFFD1D5DB),
                testTag = "drawer_disc_${EngineeringDiscipline.MAINTENANCE_RELIABILITY.id}",
                onClick = {
                    onCloseDrawer()
                    onOpenDiscipline(EngineeringDiscipline.MAINTENANCE_RELIABILITY)
                }
            ),
            DrawerCategoryEntry(
                title = "İnşaat ve Yapı Mühendisliği",
                icon = Icons.Default.Architecture,
                ringColor = KaplanOrangeGlow,
                testTag = "drawer_disc_${EngineeringDiscipline.CIVIL_STRUCTURAL.id}",
                onClick = {
                    onCloseDrawer()
                    onOpenDiscipline(EngineeringDiscipline.CIVIL_STRUCTURAL)
                }
            ),
            DrawerCategoryEntry(
                title = "Elektrik ve Otomasyon",
                icon = Icons.Default.Bolt,
                ringColor = Color(0xFFB4BCC8),
                testTag = "drawer_disc_${EngineeringDiscipline.ELECTRICAL_ELECTRONICS.id}",
                onClick = {
                    onCloseDrawer()
                    onOpenDiscipline(EngineeringDiscipline.ELECTRICAL_ELECTRONICS)
                }
            ),
            DrawerCategoryEntry(
                title = "Ortak Mühendislik Araçları",
                icon = Icons.Default.Build,
                ringColor = KaplanMetallicSilver,
                testTag = "drawer_disc_${EngineeringDiscipline.SHARED_ENGINEERING_TOOLS.id}",
                onClick = {
                    onCloseDrawer()
                    onOpenDiscipline(EngineeringDiscipline.SHARED_ENGINEERING_TOOLS)
                }
            )
        )
    }

    ModalDrawerSheet(
        drawerContainerColor = Color(0xFF060709),
        drawerContentColor = Color.White,
        modifier = modifier
            .fillMaxWidth(if (layoutInfo.isExpanded || layoutInfo.isMedium) 0.56f else 0.90f)
            .widthIn(min = 304.dp, max = 382.dp)
            .fillMaxHeight()
            .testTag("kaplan_navigation_drawer_sheet")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF060709))
        ) {
            // Layer 1: Full industrial background (carbon fiber left + gears, bearings, caliper & blueprints right)
            Image(
                painter = painterResource(id = R.drawable.img_drawer_industrial_bg),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .testTag("drawer_industrial_background")
            )

            // Layer 2: Fine diagonal carbon-fiber weave texture across the left menu zone
            Canvas(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.77f)
            ) {
                val stripeGap = 9.dp.toPx()
                val weaveColor = Color.White.copy(alpha = 0.028f)
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = weaveColor,
                        start = Offset(x, 0f),
                        end = Offset(x + size.height * 0.45f, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    x += stripeGap
                }
            }

            // Layer 3: Deep obsidian carbon readability mask over menu area, leaving right 23% mechanical strip vivid
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xFF050608).copy(alpha = 0.90f),
                            0.72f to Color(0xFF07080B).copy(alpha = 0.82f),
                            0.77f to Color(0xFF07080B).copy(alpha = 0.48f),
                            0.81f to Color.Transparent,
                            1.0f to Color.Transparent
                        )
                    )
            )

            // Layer 4: Outer metallic-orange edge along the drawer right boundary
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .align(Alignment.CenterEnd)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                KaplanOrangePrimary.copy(alpha = 0.75f),
                                KaplanSteelBorder.copy(alpha = 0.55f),
                                KaplanOrangePrimary.copy(alpha = 0.75f)
                            )
                        )
                    )
            )

            // Foreground Content Column
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Left Menu Zone (77% width so gears/bearings/caliper/blueprints remain brightly framed on the right)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(0.77f)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // 1. Header Branding: Tiger Head + Gear Logo + KAPLAN (silver) MEKANİK PRO (orange) + Neon Flare
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 10.dp, top = 6.dp, bottom = 5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    KaplanOrangePrimary.copy(alpha = 0.30f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                        .testTag("drawer_reduced_logo"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_kaplan_emblem),
                                        contentDescription = "KAPLAN MEKANİK PRO Küçültülmüş Logo",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                KaplanBrandWordmark(
                                    primaryFontSize = 21.sp,
                                    secondaryFontSize = 11.2.sp,
                                    stacked = true
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.8.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                KaplanOrangePrimary,
                                                KaplanOrangeGlow,
                                                KaplanOrangePrimary.copy(alpha = 0.5f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }

                        // 2. Dark Metallic Pill User Profile Card (Real signed-in account info)
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color(0xFF0D0E12).copy(alpha = 0.92f),
                            border = BorderStroke(1.1.dp, kaplanMetallicBorderBrush(0.95f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    onCloseDrawer()
                                    onOpenScreen(AppScreen.MEMBERSHIP)
                                }
                                .testTag("drawer_user_profile")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0xFF1A1C23).copy(alpha = 0.88f),
                                                Color(0xFF0B0C0F).copy(alpha = 0.96f)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF121418))
                                        .border(1.2.dp, Color.White.copy(alpha = 0.72f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = "Kullanıcı Profili",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(9.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = userDisplayName,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = userSubtext,
                                        color = KaplanDashboardSubtitle,
                                        fontSize = 9.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = KaplanOrangePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // 3. Scrollable Menu List (Exact Order 2..22)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            // 2. Ana Sayfa
                            DrawerMenuRow(
                                label = "Ana Sayfa",
                                icon = Icons.Default.Home,
                                selected = currentScreen == AppScreen.HOME && homeSelectedTab == 0,
                                testTag = "drawer_nav_home",
                                onClick = {
                                    onCloseDrawer()
                                    onSelectHomeTab(0)
                                }
                            )

                            // 3. Tüm Hesaplama Araçları
                            DrawerMenuRow(
                                label = "Tüm Hesaplama Araçları",
                                icon = Icons.Default.GridView,
                                selected = currentScreen == AppScreen.HOME && homeSelectedTab == 1,
                                testTag = "drawer_nav_all_tools",
                                onClick = {
                                    onCloseDrawer()
                                    onSelectHomeTab(1)
                                }
                            )
                            DrawerDividerLine()

                            // 4. Mühendislik Kategorileri (Expandable / Collapsible)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { categoriesExpanded = !categoriesExpanded }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("drawer_nav_categories_toggle"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = KaplanMetallicSilver,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Mühendislik Kategorileri",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (categoriesExpanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                    contentDescription = if (categoriesExpanded) "Daralt" else "Genişlet",
                                    tint = KaplanOrangePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // 5..12 Sub-categories inside Metallic Rounded Panel
                            AnimatedVisibility(visible = categoriesExpanded) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF090A0D).copy(alpha = 0.90f),
                                    border = BorderStroke(0.9.dp, Color(0xFF3E434F).copy(alpha = 0.72f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 4.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 7.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(0.5.dp)
                                    ) {
                                        drawerCategories.forEachIndexed { idx, entry ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 25.dp)
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .clickable(onClick = entry.onClick)
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                                    .testTag(entry.testTag),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(entry.ringColor.copy(alpha = 0.16f))
                                                        .border(1.1.dp, entry.ringColor, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = entry.icon,
                                                        contentDescription = null,
                                                        tint = entry.ringColor,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = entry.title,
                                                    color = Color(0xFFE5E7EB),
                                                    fontSize = 10.7.sp,
                                                    letterSpacing = (-0.15).sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (idx < drawerCategories.lastIndex) {
                                                DrawerDividerLine()
                                            }
                                        }
                                    }
                                }
                            }

                            // 13. KAPLAN AI Asistanı
                            DrawerMenuRow(
                                label = "KAPLAN AI Asistanı",
                                icon = Icons.Default.Settings,
                                selected = currentScreen == AppScreen.ASSISTANT,
                                accentTint = KaplanOrangePrimary,
                                isAiBadge = true,
                                testTag = "drawer_nav_ai",
                                onClick = {
                                    onCloseDrawer()
                                    onOpenAssistant()
                                }
                            )
                            DrawerDividerLine()

                            // 14. Not Defterim
                            DrawerMenuRow(
                                label = "Not Defterim",
                                icon = Icons.Default.EditNote,
                                selected = currentScreen == AppScreen.NOTES || (currentScreen == AppScreen.HOME && homeSelectedTab == 5),
                                testTag = "drawer_nav_notes",
                                onClick = {
                                    onCloseDrawer()
                                    onSelectHomeTab(5)
                                }
                            )
                            DrawerDividerLine()

                            // 15. Favoriler
                            DrawerMenuRow(
                                label = "Favoriler",
                                icon = Icons.Default.Favorite,
                                selected = currentScreen == AppScreen.HOME && homeSelectedTab == 2,
                                testTag = "drawer_nav_favorites",
                                onClick = {
                                    onCloseDrawer()
                                    onSelectHomeTab(2)
                                }
                            )
                            DrawerDividerLine()

                            // 16. Hesaplama Geçmişi
                            DrawerMenuRow(
                                label = "Hesaplama Geçmişi",
                                icon = Icons.Default.History,
                                selected = currentScreen == AppScreen.HISTORY,
                                testTag = "drawer_nav_history",
                                onClick = {
                                    onCloseDrawer()
                                    onOpenScreen(AppScreen.HISTORY)
                                }
                            )
                            DrawerDividerLine()

                            // 17. Raporlar (PDF)
                            DrawerMenuRow(
                                label = "Raporlar (PDF)",
                                icon = Icons.Default.PictureAsPdf,
                                selected = currentScreen == AppScreen.HOME && homeSelectedTab == 3,
                                testTag = "drawer_nav_reports",
                                onClick = {
                                    onCloseDrawer()
                                    onSelectHomeTab(3)
                                }
                            )
                            DrawerDividerLine()

                            // 18. Standart Kütüphanesi
                            DrawerMenuRow(
                                label = "Standart Kütüphanesi",
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                selected = false,
                                testTag = "drawer_nav_standards",
                                onClick = {
                                    onCloseDrawer()
                                    onOpenMaterialsTab(1)
                                }
                            )
                            DrawerDividerLine()

                            // 19. Malzeme Kütüphanesi
                            DrawerMenuRow(
                                label = "Malzeme Kütüphanesi",
                                icon = Icons.Default.Layers,
                                selected = false,
                                testTag = "drawer_nav_materials",
                                onClick = {
                                    onCloseDrawer()
                                    onOpenMaterialsTab(0)
                                }
                            )
                            DrawerDividerLine()

                            // 20. Birim Dönüştürücü
                            DrawerMenuRow(
                                label = "Birim Dönüştürücü",
                                icon = Icons.Default.SwapHoriz,
                                selected = currentScreen == AppScreen.UNIT_CONVERTER,
                                testTag = "drawer_nav_unit_converter",
                                onClick = {
                                    onCloseDrawer()
                                    onOpenScreen(AppScreen.UNIT_CONVERTER)
                                }
                            )
                            DrawerDividerLine()

                            // 21. Ayarlar
                            DrawerMenuRow(
                                label = "Ayarlar",
                                icon = Icons.Default.Settings,
                                selected = currentScreen == AppScreen.HOME && homeSelectedTab == 4,
                                testTag = "drawer_nav_settings",
                                onClick = {
                                    onCloseDrawer()
                                    onSelectHomeTab(4)
                                }
                            )
                            DrawerDividerLine()

                            // 22. Hakkında
                            DrawerMenuRow(
                                label = "Hakkında",
                                icon = Icons.Default.Info,
                                selected = currentScreen == AppScreen.ABOUT,
                                testTag = "drawer_nav_about",
                                onClick = {
                                    onCloseDrawer()
                                    onOpenScreen(AppScreen.ABOUT)
                                }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }

                    // Thin metallic vertical edge separating menu column from right mechanical showcase
                    Box(
                        modifier = Modifier
                            .width(0.9.dp)
                            .fillMaxHeight()
                            .align(Alignment.CenterEnd)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        KaplanOrangePrimary.copy(alpha = 0.65f),
                                        KaplanSteelBorder.copy(alpha = 0.75f),
                                        KaplanMetallicSilver.copy(alpha = 0.45f),
                                        KaplanOrangePrimary.copy(alpha = 0.65f)
                                    )
                                )
                            )
                    )
                }

                // Bottom Metallic Pill Footer inside Left Column: Instagram + Sefikking | Developer
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.77f)
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF0A0B0E).copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, kaplanMetallicBorderBrush(0.90f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                onCloseDrawer()
                                SocialMediaHelper.openInstagram(context, "sefikking")
                            }
                            .testTag("drawer_footer_sefikking")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 40.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFF191B22).copy(alpha = 0.92f),
                                            Color(0xFF090A0D).copy(alpha = 0.96f),
                                            Color(0xFF15171D).copy(alpha = 0.92f)
                                        )
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_instagram),
                                    contentDescription = "Instagram",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Sefikking",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(14.dp)
                                        .background(Color.White.copy(alpha = 0.25f))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Developer",
                                    color = KaplanOrangePrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerDividerLine() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .height(0.6.dp)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color(0xFF525866).copy(alpha = 0.22f),
                        Color.Transparent
                    )
                )
            )
    )
}

@Composable
private fun DrawerMenuRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentTint: Color = KaplanOrangePrimary,
    isAiBadge: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    val pillShape = RoundedCornerShape(50)
    val bgBrush = if (selected) {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF7A3500).copy(alpha = 0.65f),
                Color(0xFF3A1A02).copy(alpha = 0.85f),
                Color(0xFF140D08).copy(alpha = 0.90f)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.Transparent
            )
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 31.dp)
            .clip(pillShape)
            .background(bgBrush)
            .then(
                if (selected) {
                    Modifier.border(
                        width = 1.5.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                KaplanOrangePrimary,
                                Color(0xFFFFD56B),
                                KaplanOrangePrimary,
                                Color(0xFFCC5500)
                            )
                        ),
                        shape = pillShape
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 3.5.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isAiBadge) {
            Box(
                modifier = Modifier
                    .size(19.dp)
                    .clip(CircleShape)
                    .background(KaplanOrangePrimary.copy(alpha = 0.16f))
                    .border(1.2.dp, KaplanOrangePrimary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "AI",
                    color = KaplanOrangePrimary,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black
                )
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) KaplanOrangePrimary else if (accentTint == KaplanOrangePrimary) Color(0xFFE5E7EB) else accentTint,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            color = Color.White,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.7.sp,
            letterSpacing = (-0.1).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
