package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class KaplanWindowWidthClass {
    Compact,   // < 600.dp (phones, folded foldables)
    Medium,    // 600.dp .. 839.dp (7-8" tablets, unfolded foldables, landscape)
    Expanded   // >= 840.dp (10-13" tablets)
}

@Immutable
data class KaplanLayoutInfo(
    val availableWidth: Dp = 393.dp,
    val availableHeight: Dp = 800.dp,
    val widthClass: KaplanWindowWidthClass = KaplanWindowWidthClass.Compact,
    val fontScale: Float = 1f
) {
    val isLandscape: Boolean get() = availableWidth > availableHeight
    val isCompact: Boolean get() = widthClass == KaplanWindowWidthClass.Compact
    val isMedium: Boolean get() = widthClass == KaplanWindowWidthClass.Medium
    val isExpanded: Boolean get() = widthClass == KaplanWindowWidthClass.Expanded
    val isUltraNarrowPhone: Boolean get() = availableWidth < 350.dp
    val isNarrowPhone: Boolean get() = availableWidth < 380.dp
    val isLargeFont: Boolean get() = fontScale >= 1.25f
    val useNavigationRail: Boolean get() = widthClass != KaplanWindowWidthClass.Compact
    val isTwoPane: Boolean get() = availableWidth >= 680.dp
    val horizontalPadding: Dp
        get() = when {
            availableWidth < 350.dp -> 10.dp
            availableWidth < 380.dp -> 12.dp
            widthClass == KaplanWindowWidthClass.Compact -> 16.dp
            widthClass == KaplanWindowWidthClass.Medium -> 20.dp
            else -> 24.dp
        }
    val singleColumnMaxWidth: Dp
        get() = when (widthClass) {
            KaplanWindowWidthClass.Compact -> availableWidth
            KaplanWindowWidthClass.Medium -> 720.dp
            KaplanWindowWidthClass.Expanded -> 860.dp
        }
    val wideContentMaxWidth: Dp
        get() = when (widthClass) {
            KaplanWindowWidthClass.Compact -> availableWidth
            KaplanWindowWidthClass.Medium -> 840.dp
            KaplanWindowWidthClass.Expanded -> 1160.dp
        }
    val cardGridColumns: Int
        get() = when {
            availableWidth >= 960.dp && !isLargeFont -> 3
            availableWidth >= 600.dp -> 2
            else -> 1
        }
    val categoryGridColumns: Int
        get() = when {
            availableWidth >= 920.dp && !isLargeFont -> 4
            availableWidth >= 620.dp && !isLargeFont -> 3
            availableWidth >= 355.dp && fontScale < 1.35f -> 2
            else -> 1
        }
    val viewportHeight: Dp
        get() = when {
            isLandscape && availableHeight < 480.dp -> (availableHeight * 0.56f).coerceIn(190.dp, 260.dp)
            isExpanded -> 400.dp
            isMedium -> 340.dp
            isUltraNarrowPhone -> 230.dp
            isNarrowPhone -> 260.dp
            else -> 300.dp
        }
}

val LocalKaplanLayoutInfo = staticCompositionLocalOf { KaplanLayoutInfo() }

@Composable
fun ProvideKaplanLayoutInfo(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthClass = when {
            maxWidth >= 840.dp -> KaplanWindowWidthClass.Expanded
            maxWidth >= 600.dp -> KaplanWindowWidthClass.Medium
            else -> KaplanWindowWidthClass.Compact
        }
        val info = KaplanLayoutInfo(
            availableWidth = maxWidth,
            availableHeight = maxHeight,
            widthClass = widthClass,
            fontScale = fontScale
        )
        CompositionLocalProvider(LocalKaplanLayoutInfo provides info) {
            content()
        }
    }
}

/**
 * Centers content on tablets and large screens with an ergonomic max width,
 * while spanning full width on phones.
 */
fun Modifier.kaplanCenteredContent(maxWidth: Dp? = null): Modifier = composed {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val targetMax = maxWidth ?: layoutInfo.wideContentMaxWidth
    this
        .fillMaxWidth()
        .widthIn(max = targetMax)
}

/**
 * Places two elements side-by-side in a Row on standard/wide screens,
 * or stacks them vertically on very narrow phones or large font scale.
 */
@Composable
fun ResponsiveTwoColumnPair(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 8.dp,
    forceStack: Boolean = false,
    leftWeight: Float = 1f,
    rightWeight: Float = 1f,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val shouldStack = forceStack ||
        layoutInfo.isUltraNarrowPhone ||
        (layoutInfo.isNarrowPhone && layoutInfo.isLargeFont) ||
        layoutInfo.fontScale >= 1.35f
    if (shouldStack) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing)
        ) {
            first(Modifier.fillMaxWidth())
            second(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
            verticalAlignment = Alignment.Top
        ) {
            first(Modifier.weight(leftWeight))
            second(Modifier.weight(rightWeight))
        }
    }
}

/**
 * Adaptive two-pane container for engineering calculators:
 * - On phones (<680dp): single unified vertical LazyColumn.
 * - On tablets & wide foldables (>=680dp): left pane (inputs) & right pane (results/visuals) side-by-side.
 */
@Composable
fun ResponsiveCalculatorLayout(
    modifier: Modifier = Modifier,
    leftWeight: Float = 1f,
    rightWeight: Float = 1f,
    leftContent: LazyListScope.() -> Unit,
    rightContent: LazyListScope.() -> Unit
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val hPad = layoutInfo.horizontalPadding

    if (layoutInfo.isTwoPane) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = layoutInfo.wideContentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = hPad, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(leftWeight)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    content = leftContent
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(rightWeight)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    content = rightContent
                )
            }
        }
    } else {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = layoutInfo.singleColumnMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = hPad),
                contentPadding = PaddingValues(top = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                leftContent()
                rightContent()
            }
        }
    }
}

/**
 * Adaptive grid helper inside LazyListScope: renders items as 1, 2, or 3 columns depending on available width.
 */
fun <T> LazyListScope.responsiveGridItems(
    items: List<T>,
    columns: Int,
    horizontalSpacing: Dp = 12.dp,
    key: ((T) -> Any)? = null,
    itemContent: @Composable (T) -> Unit
) {
    if (columns <= 1) {
        items(
            count = items.size,
            key = if (key != null) { idx -> key(items[idx]) } else null
        ) { idx ->
            itemContent(items[idx])
        }
    } else {
        val rows = items.chunked(columns)
        items(
            count = rows.size,
            key = if (key != null) { rowIdx -> rows[rowIdx].joinToString("|") { key(it).toString() } } else null
        ) { rowIdx ->
            val rowItems = rows[rowIdx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(horizontalSpacing)
            ) {
                rowItems.forEach { item ->
                    Box(modifier = Modifier.weight(1f)) {
                        itemContent(item)
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun ResponsiveHorizontalScrollBox(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val scrollState = rememberScrollState()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
    ) {
        Column(content = content)
    }
}
