package com.happymax.fcmpushviewer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class AlphabetSection(
    val letter: String,
    val firstIndex: Int,
)

private const val AUTO_HIDE_DELAY_MS = 1200L

@Composable
fun AlphabetFastScrollbar(
    items: List<AppInfo>,
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
) {
    val sections = remember(items) {
        val result = ArrayList<AlphabetSection>()
        var lastLetter: String? = null
        items.forEachIndexed { index, app ->
            if (app.initialLetter != lastLetter) {
                result.add(AlphabetSection(letter = app.initialLetter, firstIndex = index))
                lastLetter = app.initialLetter
            }
        }
        result
    }

    if (sections.isEmpty()) return

    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var isDragging by remember { mutableStateOf(false) }
    var isVisible by remember { mutableStateOf(false) }
    var activeDragSectionIndex by remember { mutableIntStateOf(-1) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var trackHeightPx by remember { mutableIntStateOf(1) }

    val isListScrolling = gridState.isScrollInProgress

    // Auto-show on scroll or edge drag, auto-hide after idle (Pixel / One UI app drawer behavior)
    LaunchedEffect(isListScrolling, isDragging) {
        if (isListScrolling || isDragging) {
            isVisible = true
        } else if (isVisible) {
            delay(AUTO_HIDE_DELAY_MS)
            isVisible = false
        }
    }

    val currentVisibleLetter by remember(items, gridState) {
        derivedStateOf {
            val idx = gridState.firstVisibleItemIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
            items.getOrNull(idx)?.initialLetter ?: ""
        }
    }

    val scrollProgress by remember(items, gridState) {
        derivedStateOf {
            val total = gridState.layoutInfo.totalItemsCount
            val visible = gridState.layoutInfo.visibleItemsInfo.size
            val maxFirstIndex = (total - visible).coerceAtLeast(1)
            if (total <= visible) 0f
            else (gridState.firstVisibleItemIndex.toFloat() / maxFirstIndex.toFloat()).coerceIn(0f, 1f)
        }
    }

    val targetThumbFraction = if (isDragging) dragFraction else scrollProgress
    val animatedThumbFraction by animateFloatAsState(
        targetValue = targetThumbFraction,
        animationSpec = if (isDragging) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "fastScrollThumbFraction",
    )

    val activeLetter = if (isDragging && activeDragSectionIndex in sections.indices) {
        sections[activeDragSectionIndex].letter
    } else {
        currentVisibleLetter
    }

    fun scrubToPointerY(yPx: Float) {
        if (sections.isEmpty() || trackHeightPx <= 0) return
        val fraction = (yPx / trackHeightPx.toFloat()).coerceIn(0f, 1f)
        dragFraction = fraction
        val sectionIdx = (fraction * (sections.size - 1)).roundToInt().coerceIn(0, sections.lastIndex)
        if (sectionIdx != activeDragSectionIndex) {
            activeDragSectionIndex = sectionIdx
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val targetItemIndex = sections[sectionIdx].firstIndex
            coroutineScope.launch {
                gridState.scrollToItem(targetItemIndex)
            }
        }
    }

    val fastScrollDesc = stringResource(R.string.fast_scroll_desc)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .padding(top = 12.dp, bottom = 84.dp, end = 4.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        val bubbleSize = 60.dp
        val bubbleSizePx = with(density) { bubbleSize.toPx() }
        val thumbHeightDp by animateDpAsState(
            targetValue = if (isDragging) 56.dp else 44.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "thumbHeight",
        )
        val thumbWidthDp by animateDpAsState(
            targetValue = if (isDragging) 8.dp else 5.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "thumbWidth",
        )
        val thumbColor by animateColorAsState(
            targetValue = if (isDragging) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
            },
            label = "thumbColor",
        )

        val thumbHeightPx = with(density) { thumbHeightDp.toPx() }
        val maxThumbOffsetPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(0f)
        val thumbOffsetYPx = maxThumbOffsetPx * animatedThumbFraction

        val bubbleOffsetYPx = (thumbOffsetYPx + thumbHeightPx / 2f - bubbleSizePx / 2f)
            .coerceIn(0f, (trackHeightPx - bubbleSizePx).coerceAtLeast(0f))

        Row(
            modifier = Modifier.fillMaxHeight(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.End,
        ) {
            // Material You teardrop floating letter preview bubble (Pixel / One UI style)
            AnimatedVisibility(
                visible = isDragging && activeLetter.isNotEmpty(),
                enter = fadeIn(tween(120)) + scaleIn(
                    initialScale = 0.7f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                ),
                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.75f),
                modifier = Modifier
                    .padding(end = 12.dp)
                    .offset { IntOffset(0, bubbleOffsetYPx.roundToInt()) },
            ) {
                Surface(
                    modifier = Modifier.size(bubbleSize),
                    shape = RoundedCornerShape(
                        topStart = 30.dp,
                        topEnd = 30.dp,
                        bottomStart = 30.dp,
                        bottomEnd = 6.dp,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = activeLetter,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }

            // Right-edge touch zone (single awaitEachGesture handles both tap & drag without cancelling each other)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(36.dp)
                    .semantics { contentDescription = fastScrollDesc }
                    .onSizeChanged { size ->
                        if (size.height > 0) trackHeightPx = size.height
                    }
                    .pointerInput(sections) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            isDragging = true
                            isVisible = true
                            activeDragSectionIndex = -1
                            scrubToPointerY(down.position.y)
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) {
                                        break
                                    }
                                    change.consume()
                                    scrubToPointerY(change.position.y)
                                }
                            } finally {
                                isDragging = false
                                activeDragSectionIndex = -1
                            }
                        }
                    },
                contentAlignment = Alignment.TopEnd,
            ) {
                // While actively dragging, show sleek Samsung/Pixel-style mini alphabet rail alongside thumb
                androidx.compose.animation.AnimatedVisibility(
                    visible = isDragging,
                    enter = fadeIn(tween(150)) + slideInHorizontally(tween(150)) { it / 2 },
                    exit = fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 2 },
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(end = 2.dp),
                ) {
                    val maxSlots = ((trackHeightPx - with(density) { 16.dp.toPx() }) /
                        with(density) { 15.dp.toPx() })
                        .toInt()
                        .coerceAtLeast(6)
                    val step = if (sections.size <= maxSlots) 1
                    else ((sections.size + maxSlots - 1) / maxSlots).coerceAtLeast(1)

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            sections.forEachIndexed { index, section ->
                                val isSelected = section.letter == activeLetter
                                if (step == 1 || index == 0 || index == sections.lastIndex || index % step == 0 || isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = section.letter,
                                            fontSize = 9.sp,
                                            lineHeight = 9.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Auto-hiding Material You fast-scroll pill thumb (appears during normal scroll, hides when idle)
                androidx.compose.animation.AnimatedVisibility(
                    visible = isVisible && !isDragging,
                    enter = fadeIn(tween(160)) + slideInHorizontally(tween(160)) { it },
                    exit = fadeOut(tween(260)) + slideOutHorizontally(tween(260)) { it },
                    modifier = Modifier
                        .padding(end = 2.dp)
                        .offset { IntOffset(0, thumbOffsetYPx.roundToInt()) },
                ) {
                    Surface(
                        modifier = Modifier
                            .width(thumbWidthDp)
                            .height(thumbHeightDp),
                        shape = RoundedCornerShape(50),
                        color = thumbColor,
                        tonalElevation = 2.dp,
                        shadowElevation = 2.dp,
                    ) {}
                }
            }
        }
    }
}
