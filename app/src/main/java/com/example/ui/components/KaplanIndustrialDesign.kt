package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.platform.EngineeringDiscipline
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanObsidianBg
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSteelBorder
import com.example.ui.theme.LocalKaplanThemePalette

fun kaplanMetallicBorderBrush(highlightAlpha: Float = 0.7f): Brush = Brush.linearGradient(
    colors = listOf(
        Color(0xFFE5E7EB).copy(alpha = highlightAlpha * 0.78f),
        KaplanSteelBorder,
        KaplanMetallicSilver.copy(alpha = highlightAlpha * 0.56f),
        Color(0xFF343842)
    )
)

fun kaplanOrangeAccentBorderBrush(alpha: Float = 0.95f): Brush = Brush.linearGradient(
    colors = listOf(
        Color(0xFFFFE082).copy(alpha = alpha),
        Color(0xFFFF9800).copy(alpha = alpha),
        Color(0xFFFF6D00).copy(alpha = alpha * 0.92f),
        Color(0xFFFFB74D).copy(alpha = alpha)
    )
)

fun kaplanBlueMetallicBorderBrush(alpha: Float = 0.95f): Brush = Brush.linearGradient(
    colors = listOf(
        Color(0xFFF3F4F6).copy(alpha = alpha * 0.85f),
        Color(0xFFB8C0CC).copy(alpha = alpha),
        Color(0xFF4B5563).copy(alpha = alpha * 0.85f),
        Color(0xFFD1D5DB).copy(alpha = alpha)
    )
)

fun kaplanBronzeMetallicBorderBrush(alpha: Float = 0.9f): Brush = Brush.linearGradient(
    colors = listOf(
        Color(0xFFFFCC66).copy(alpha = alpha * 0.9f),
        Color(0xFF6B7280),
        Color(0xFFFF8A00).copy(alpha = alpha * 0.85f),
        Color(0xFF373B42)
    )
)

fun kaplanEmbossedSteelGradient(): Brush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF23262E),
        Color(0xFF15171D),
        Color(0xFF0B0C0F),
        Color(0xFF13151A)
    )
)

fun kaplanGlowingCategoryBorder(accent: Color): Brush {
    val hotSpecular = lerp(accent, Color.White, 0.52f)
    val midHighlight = lerp(accent, Color.White, 0.22f)
    return Brush.linearGradient(
        colors = listOf(
            hotSpecular,
            accent,
            midHighlight,
            accent,
            hotSpecular.copy(alpha = 0.92f)
        )
    )
}

fun kaplanCardMetalGradient(accent: Color = KaplanOrangePrimary): Brush = Brush.verticalGradient(
    0.0f to accent.copy(alpha = 0.24f),
    0.34f to Color(0xFF111317),
    0.70f to Color(0xFF0B0C0F),
    1.0f to accent.copy(alpha = 0.34f)
)

/**
 * Shared P13 Carbon Fiber + Brushed Steel Industrial Screen Backdrop.
 * Provides consistent obsidian carbon texture and subtle warm neon corner aura across all sub-screens.
 */
@Composable
fun KaplanCarbonBackdrop(
    modifier: Modifier = Modifier,
    showCornerGlow: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalKaplanThemePalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.carbonBgTop,
                        palette.carbonBgMid,
                        palette.carbonBgBottom
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val step = 11.dp.toPx()
            val weave = Color.White.copy(alpha = 0.024f)
            val counterWeave = Color(0xFF9CA3AF).copy(alpha = 0.016f)
            var x = -size.height
            while (x < size.width + size.height) {
                drawLine(
                    color = weave,
                    start = Offset(x, 0f),
                    end = Offset(x + size.height * 0.55f, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = counterWeave,
                    start = Offset(x + step * 0.5f, size.height),
                    end = Offset(x + size.height * 0.55f + step * 0.5f, 0f),
                    strokeWidth = 0.8.dp.toPx()
                )
                x += step
            }
        }
        if (showCornerGlow) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                KaplanOrangePrimary.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(120f, 90f),
                            radius = 520f
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.accentSecondary.copy(alpha = 0.05f),
                                Color.Transparent
                            ),
                            center = Offset(980f, 1200f),
                            radius = 600f
                        )
                    )
            )
        }
        content()
    }
}

/**
 * Shared P13 Brushed Metal Card with metallic/neon bevel border and top chrome specular highlight.
 */
@Composable
fun KaplanMetallicCard(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    cornerRadius: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalKaplanThemePalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (accentColor != null) {
        kaplanGlowingCategoryBorder(accentColor)
    } else {
        kaplanMetallicBorderBrush(0.95f)
    }
    val clickModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = palette.cardContainer),
        border = BorderStroke(if (accentColor != null) 1.35.dp else 1.15.dp, borderBrush),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = modifier
            .clip(shape)
            .then(clickModifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.cardTop,
                            palette.cardMid,
                            palette.cardBottom
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                (accentColor ?: Color.White).copy(alpha = 0.50f),
                                Color.White.copy(alpha = 0.45f),
                                (accentColor ?: Color.White).copy(alpha = 0.50f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

/**
 * Shared P13 Glossy Orange Primary CTA Button ("Hesapla", "Kaydet", "Paylaş").
 */
@Composable
fun KaplanOrangeActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
) {
    val shape = RoundedCornerShape(11.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.2.dp,
            brush = if (enabled) kaplanOrangeAccentBorderBrush(1f) else kaplanMetallicBorderBrush(0.4f)
        ),
        shadowElevation = if (enabled) 6.dp else 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (enabled) {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFFB74D),
                                Color(0xFFFF8C00),
                                Color(0xFFE66000)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF2D3139),
                                Color(0xFF1C1F26)
                            )
                        )
                    }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(1.5.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (enabled) 0.72f else 0.2f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) Color(0xFF060709) else Color(0xFF9CA3AF),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = if (enabled) Color(0xFF060709) else Color(0xFF9CA3AF),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun kaplanOutlinedFieldColors(focusColor: Color = KaplanOrangePrimary): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color(0xFF0E1014),
        unfocusedContainerColor = Color(0xFF0A0B0E),
        focusedBorderColor = focusColor,
        unfocusedBorderColor = Color(0xFF3A3F4A),
        focusedLabelColor = focusColor,
        unfocusedLabelColor = Color(0xFF9CA3AF),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        cursorColor = KaplanOrangePrimary
    )

@Composable
fun KaplanBrandWordmark(
    primaryFontSize: TextUnit = 20.sp,
    secondaryFontSize: TextUnit = 11.5.sp,
    stacked: Boolean = true,
    modifier: Modifier = Modifier
) {
    val silverBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFFFFFFF),
            Color(0xFFE5E7EB),
            Color(0xFF9CA3AF)
        )
    )
    val orangeBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFFFDC82),
            KaplanOrangePrimary,
            Color(0xFFE06600)
        )
    )

    if (stacked) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "KAPLAN",
                style = TextStyle(
                    brush = silverBrush,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    fontSize = primaryFontSize,
                    lineHeight = primaryFontSize * 0.95f,
                    letterSpacing = 1.6.sp
                )
            )
            Text(
                text = "MEKANİK PRO",
                style = TextStyle(
                    brush = orangeBrush,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    fontSize = secondaryFontSize,
                    lineHeight = secondaryFontSize * 1.05f,
                    letterSpacing = 1.2.sp
                ),
                modifier = Modifier.padding(top = 0.dp)
            )
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Text(
                text = "KAPLAN",
                style = TextStyle(
                    brush = silverBrush,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    fontSize = primaryFontSize,
                    letterSpacing = 1.sp
                )
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "MEKANİK PRO",
                style = TextStyle(
                    brush = orangeBrush,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    fontSize = secondaryFontSize,
                    letterSpacing = 0.6.sp
                )
            )
        }
    }
}

@DrawableRes
fun disciplineArtworkRes(discipline: EngineeringDiscipline): Int = when (discipline) {
    EngineeringDiscipline.MECHANICAL -> R.drawable.img_cat_mechanical
    EngineeringDiscipline.ELECTRICAL_ELECTRONICS -> R.drawable.img_cat_electrical
    EngineeringDiscipline.CIVIL_STRUCTURAL -> R.drawable.img_cat_civil
    EngineeringDiscipline.AUTOMATION_CONTROL -> R.drawable.img_cat_automation
    EngineeringDiscipline.HYDRAULIC_PNEUMATIC -> R.drawable.img_cat_hydraulic
    EngineeringDiscipline.MANUFACTURING_PRODUCTION -> R.drawable.img_cat_manufacturing
    EngineeringDiscipline.MAINTENANCE_RELIABILITY -> R.drawable.img_cat_maintenance
    EngineeringDiscipline.SHARED_ENGINEERING_TOOLS -> R.drawable.img_cat_shared
    EngineeringDiscipline.KAPLAN_AI -> R.drawable.img_cat_ai
}

/**
 * Vivid 3D metallic industrial artwork for each of the 9 engineering categories,
 * boosted in saturation and wrapped with radiant neon aura matching the reference layout.
 */
@Composable
fun DisciplineCategoryArtwork(
    discipline: EngineeringDiscipline,
    modifier: Modifier = Modifier
) {
    val accent = discipline.accentColor
    val artRes = disciplineArtworkRes(discipline)
    val vividFilter = remember(discipline) {
        if (discipline == EngineeringDiscipline.CIVIL_STRUCTURAL) {
            // Warm golden-amber sunset matrix with high contrast for crane silhouette
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.55f, 0.25f, 0f, 0f, 34f,
                        0.15f, 1.10f, 0f, 0f, 12f,
                        0f, 0f, 0.45f, 0f, -14f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        } else {
            ColorFilter.colorMatrix(
                ColorMatrix().apply { setToSaturation(1.32f) }
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B0E)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = artRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = vividFilter,
            modifier = Modifier.fillMaxSize()
        )
        // Warm golden sunset horizon flare specifically for Civil card (matches reference Card 7)
        if (discipline == EngineeringDiscipline.CIVIL_STRUCTURAL) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFF8C00).copy(alpha = 0.16f),
                                Color(0xFFFFB700).copy(alpha = 0.22f),
                                Color(0xFF451A03).copy(alpha = 0.28f)
                            )
                        )
                    )
            )
        }
        // Radiant neon aura + crisp top rim glow + deep seamless blend into card body
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.28f),
                            accent.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to accent.copy(alpha = 0.24f),
                        0.28f to Color.Transparent,
                        0.56f to Color(0xFF0A0B0E).copy(alpha = 0.16f),
                        0.82f to Color(0xFF0A0B0E).copy(alpha = 0.72f),
                        1.0f to Color(0xFF0A0B0E)
                    )
                )
        )
    }
}
