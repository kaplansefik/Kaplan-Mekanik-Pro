package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanObsidianBg
import com.example.ui.theme.KaplanOrangePrimary

@Composable
fun KaplanTopAppBar(
    title: String,
    subtitle: String = "KAPLAN MEKANİK PRO",
    canNavigateBack: Boolean = false,
    onNavigateBack: () -> Unit = {},
    onMenuClick: (() -> Unit)? = null,
    onHistoryClick: (() -> Unit)? = null,
    onAssistantClick: (() -> Unit)? = null,
    onAboutClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val topSafeInsets = WindowInsets.statusBars.union(
        WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF17191F),
                        Color(0xFF0E1014),
                        Color(0xFF07080A)
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.25f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(topSafeInsets)
                .padding(
                    horizontal = if (layoutInfo.isUltraNarrowPhone) 8.dp else 12.dp,
                    vertical = if (layoutInfo.isUltraNarrowPhone) 6.dp else 8.dp
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canNavigateBack) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("btn_navigate_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = Color(0xFFE5E7EB)
                        )
                    }
                } else {
                    if (onMenuClick != null) {
                        IconButton(
                            onClick = onMenuClick,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("btn_topbar_menu")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Menü",
                                tint = Color(0xFFE5E7EB)
                            )
                        }
                    }
                    val logoBoxSize = if (layoutInfo.isUltraNarrowPhone) 36.dp else 42.dp
                    Surface(
                        shape = CircleShape,
                        color = KaplanObsidianBg,
                        border = BorderStroke(1.4.dp, kaplanOrangeAccentBorderBrush(0.95f)),
                        modifier = Modifier.size(logoBoxSize)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_kaplan_emblem),
                            contentDescription = "KAPLAN MEKANİK PRO Sembolü",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(if (layoutInfo.isUltraNarrowPhone) 8.dp else 10.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            fontSize = when {
                                layoutInfo.isUltraNarrowPhone -> 14.sp
                                layoutInfo.isNarrowPhone -> 15.5.sp
                                else -> 17.sp
                            },
                            lineHeight = 20.sp
                        ),
                        maxLines = 3
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = KaplanOrangePrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (layoutInfo.isUltraNarrowPhone) 10.sp else 11.sp,
                                letterSpacing = 0.5.sp,
                                lineHeight = 14.sp
                            ),
                            maxLines = 3
                        )
                    }
                }

                if (onAssistantClick != null) {
                    IconButton(
                        onClick = onAssistantClick,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("btn_top_assistant")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = "Kaplan Asistan",
                            tint = KaplanOrangePrimary
                        )
                    }
                }

                if (onHistoryClick != null) {
                    IconButton(
                        onClick = onHistoryClick,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("btn_top_history")
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Geçmiş",
                            tint = KaplanMetallicSilver
                        )
                    }
                }

                if (onAboutClick != null) {
                    IconButton(
                        onClick = onAboutClick,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("btn_top_about")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Hakkında",
                            tint = KaplanMetallicSilver
                        )
                    }
                }
            }
        }
        // Blazing industrial orange-to-metallic hairline divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            KaplanMetallicSilver.copy(alpha = 0.55f),
                            KaplanOrangePrimary,
                            Color(0xFFFFD54F),
                            KaplanOrangePrimary,
                            KaplanMetallicSilver.copy(alpha = 0.55f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}
