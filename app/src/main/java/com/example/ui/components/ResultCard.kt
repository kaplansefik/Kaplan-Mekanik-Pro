package com.example.ui.components

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculationEntity
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.LocalFavoriteRepository
import com.example.ui.theme.KaplanDashboardAccentPrimary
import com.example.ui.theme.KaplanDashboardAccentSecondary
import com.example.ui.theme.KaplanDashboardBg
import com.example.ui.theme.KaplanDashboardCard
import com.example.ui.theme.KaplanDashboardCardBorder
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private fun showToastOnMain(context: Context, message: String) {
    if (Looper.myLooper() == Looper.getMainLooper()) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    } else {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultCard(
    title: String,
    primaryResultValue: String,
    primaryResultLabel: String,
    items: List<Pair<String, String>>,
    formulaSteps: String? = null,
    onGeneratePdf: (() -> Unit)? = null,
    onSaveToHistory: (() -> Unit)? = null,
    isSaved: Boolean = false,
    isFavorite: Boolean? = null,
    onToggleFavorite: (() -> Unit)? = null,
    favoriteCategory: String? = null,
    favoriteCalculation: CalculationEntity? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val layoutInfo = LocalKaplanLayoutInfo.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val favoriteRepo = LocalFavoriteRepository.current
    var showSteps by remember { mutableStateOf(false) }

    val favoriteKeys by remember(favoriteRepo) {
        favoriteRepo?.favoriteUniqueKeys ?: flowOf(emptySet())
    }.collectAsState(initial = emptySet())

    val autoCalcEntity = remember(title, primaryResultValue, primaryResultLabel, items, formulaSteps, favoriteCategory, favoriteCalculation) {
        favoriteCalculation ?: CalculationEntity(
            title = title,
            category = favoriteCategory ?: title,
            inputSummary = "$primaryResultLabel: $primaryResultValue",
            resultSummary = items.take(3).joinToString(", ") { "${it.first}: ${it.second}" }.ifBlank { primaryResultValue },
            formulaUsed = "",
            calculationSteps = formulaSteps.orEmpty()
        )
    }

    val autoModuleKey = remember(autoCalcEntity, favoriteCategory) {
        FavoriteKeyBuilder.inferModuleKey(
            title = autoCalcEntity.title,
            category = favoriteCategory ?: autoCalcEntity.category
        )
    }
    val autoUniqueKey = remember(autoModuleKey, autoCalcEntity) {
        FavoriteKeyBuilder.forCalculation(
            moduleKey = autoModuleKey,
            title = autoCalcEntity.title,
            inputSummary = autoCalcEntity.inputSummary
        )
    }

    val effectiveIsFavorite = isFavorite ?: (autoUniqueKey in favoriteKeys)
    val canFavorite = onToggleFavorite != null || (favoriteRepo != null && (onSaveToHistory != null || favoriteCalculation != null))

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D0E12)),
        border = BorderStroke(1.4.dp, kaplanGlowingCategoryBorder(KaplanDashboardAccentPrimary)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("result_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF181A20),
                            Color(0xFF101216),
                            Color(0xFF0A0B0E)
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.8.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                KaplanDashboardAccentPrimary,
                                Color.White.copy(alpha = 0.7f),
                                KaplanDashboardAccentPrimary,
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(modifier = Modifier.padding(16.dp)) {
                // Header Row (wraps cleanly on narrow phones or large fonts)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = KaplanDashboardAccentPrimary,
                            fontSize = 15.sp
                        ),
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .padding(end = 8.dp)
                    )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val allText = buildString {
                                appendLine("$title Sonuçları:")
                                appendLine("$primaryResultLabel: $primaryResultValue")
                                items.forEach { appendLine("${it.first}: ${it.second}") }
                                if (formulaSteps != null) {
                                    appendLine("\nİşlem Adımları:")
                                    appendLine(formulaSteps)
                                }
                            }
                            clipboardManager.setText(AnnotatedString(allText))
                            showToastOnMain(context, "Sonuç panoya kopyalandı")
                        },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("btn_copy_result")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Kopyala",
                            tint = Color(0xFF9CA3AF),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (canFavorite) {
                        IconButton(
                            onClick = {
                                if (onToggleFavorite != null) {
                                    onToggleFavorite()
                                } else if (favoriteRepo != null) {
                                    coroutineScope.launch {
                                        favoriteRepo.toggleCalculationFavorite(
                                            calculation = autoCalcEntity,
                                            explicitModuleKey = autoModuleKey
                                        ).onSuccess { nowFav ->
                                            showToastOnMain(
                                                context,
                                                if (nowFav) "Favorilere eklendi" else "Favorilerden çıkarıldı"
                                            )
                                        }.onFailure { err ->
                                            showToastOnMain(
                                                context,
                                                "Favori güncellenemedi: ${err.localizedMessage ?: "Veritabanı hatası"}"
                                            )
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("btn_favorite_result")
                        ) {
                            Icon(
                                imageVector = if (effectiveIsFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (effectiveIsFavorite) "Favorilerden Çıkar" else "Favoriye Ekle",
                                tint = if (effectiveIsFavorite) KaplanWarningAmber else Color(0xFF9CA3AF),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (onSaveToHistory != null) {
                        IconButton(
                            onClick = onSaveToHistory,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("btn_save_result")
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Geçmişe Kaydet",
                                tint = if (isSaved) KaplanSuccessGreen else Color(0xFF9CA3AF),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Primary Highlight Box (Carbon Black + Pass Green focus)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF07080A),
                                Color(0xFF0C120E),
                                Color(0xFF0E2015)
                            )
                        )
                    )
                    .padding(1.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF080A0C))
                        .padding(14.dp)
                ) {
                    Column {
                        Text(
                            text = primaryResultLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFFB0B6C2),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = primaryResultValue,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = Color(0xFF22E666),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (layoutInfo.isUltraNarrowPhone) 21.sp else 24.sp,
                                lineHeight = if (layoutInfo.isUltraNarrowPhone) 26.sp else 30.sp
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Details List
            val stackDetails = layoutInfo.isUltraNarrowPhone ||
                (layoutInfo.isNarrowPhone && layoutInfo.isLargeFont) ||
                layoutInfo.fontScale >= 1.35f
            items.forEach { (label, value) ->
                if (stackDetails) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color(0xFFD1D5DB),
                                fontSize = 13.sp
                            )
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = KaplanMetallicSilver,
                                fontSize = 13.sp
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            ),
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.9f, fill = false)
                        )
                    }
                }
            }

            // Steps toggle
            if (formulaSteps != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(KaplanDashboardCardBorder.copy(alpha = 0.5f))
                        .clickable { showSteps = !showSteps }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Formüller ve İşlem Adımları",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = KaplanMetallicSilver,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { showSteps = !showSteps },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("btn_toggle_steps")
                    ) {
                        Icon(
                            imageVector = if (showSteps) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Detay",
                            tint = KaplanDashboardAccentPrimary
                        )
                    }
                }

                AnimatedVisibility(visible = showSteps) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(KaplanDashboardBg)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = formulaSteps,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFFB0B6C2),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )
                        )
                    }
                }
            }

            // Actions row (PDF Export)
            if (onGeneratePdf != null) {
                Spacer(modifier = Modifier.height(14.dp))
                KaplanOrangeActionButton(
                    text = "PDF Raporu Oluştur & Paylaş",
                    icon = Icons.Default.PictureAsPdf,
                    onClick = onGeneratePdf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_export_pdf")
                )
            }
            }
        }
    }
}
