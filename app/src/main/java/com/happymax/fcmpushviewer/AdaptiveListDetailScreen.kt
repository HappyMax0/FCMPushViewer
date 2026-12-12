package com.happymax.fcmpushviewer

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

enum class SplitPaneMode {
    PURE_LIST,
    SPLIT,
    PURE_DETAIL,
}

private const val DEFAULT_SPLIT_FRACTION = 0.46f
private const val PURE_DETAIL_THRESHOLD = 0.28f
private const val PURE_LIST_THRESHOLD = 0.72f
private const val FLING_DELTA_THRESHOLD_PX = 16f

@Composable
fun AdaptiveMainScreen(
    viewModel: AppListViewModel,
    onNavigateToDetail: (String) -> Unit,
    onFloatButtonClick: () -> Unit,
    onSearchClick: () -> Unit,
    onHelpItemClick: () -> Unit,
) {
    val fullAppList by viewModel.appList.collectAsStateWithLifecycle()
    val selectedPackageName by viewModel.selectedPackageName.collectAsStateWithLifecycle()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLargeScreen = maxWidth >= 600.dp

        if (!isLargeScreen) {
            AppListScreen(
                onItemClick = { packageName ->
                    viewModel.selectPackage(packageName)
                    onNavigateToDetail(packageName)
                },
                onFloatButtonClick = onFloatButtonClick,
                onSearchClick = onSearchClick,
                onHelpItemClick = onHelpItemClick,
                viewModel = viewModel,
            )
        } else {
            val coroutineScope = rememberCoroutineScope()
            val haptic = LocalHapticFeedback.current
            val density = LocalDensity.current

            var paneMode by rememberSaveable { mutableStateOf(SplitPaneMode.SPLIT) }
            var savedSplitFraction by rememberSaveable { mutableFloatStateOf(DEFAULT_SPLIT_FRACTION) }
            val leftFractionAnim = remember {
                Animatable(
                    when (paneMode) {
                        SplitPaneMode.PURE_LIST -> 1f
                        SplitPaneMode.SPLIT -> savedSplitFraction
                        SplitPaneMode.PURE_DETAIL -> 0f
                    },
                )
            }
            var isDragging by remember { mutableStateOf(false) }
            var isPredictiveBackActive by remember { mutableStateOf(false) }
            var lastDeltaPx by remember { mutableFloatStateOf(0f) }
            var dragTargetMode by remember { mutableStateOf(paneMode) }

            val springSpec = remember {
                spring<Float>(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                )
            }

            fun animateToMode(targetMode: SplitPaneMode, customSplit: Float? = null) {
                paneMode = targetMode
                val targetFraction = when (targetMode) {
                    SplitPaneMode.PURE_LIST -> 1f
                    SplitPaneMode.PURE_DETAIL -> 0f
                    SplitPaneMode.SPLIT -> {
                        val split = (customSplit ?: savedSplitFraction).coerceIn(0.34f, 0.66f)
                        savedSplitFraction = split
                        split
                    }
                }
                coroutineScope.launch {
                    leftFractionAnim.animateTo(targetFraction, animationSpec = springSpec)
                }
            }

            // Keep animatable synced if paneMode restored after configuration change
            LaunchedEffect(paneMode) {
                if (!isDragging && !isPredictiveBackActive) {
                    val expected = when (paneMode) {
                        SplitPaneMode.PURE_LIST -> 1f
                        SplitPaneMode.SPLIT -> savedSplitFraction
                        SplitPaneMode.PURE_DETAIL -> 0f
                    }
                    if (kotlin.math.abs(leftFractionAnim.value - expected) > 0.005f) {
                        leftFractionAnim.animateTo(expected, animationSpec = springSpec)
                    }
                }
            }

            // 折叠屏纯详情模式下的预见式返回动画（Android 14+ 跟手实时预览列表滑入，Android 8-13 平滑回退分屏）
            PredictiveBackHandler(enabled = paneMode == SplitPaneMode.PURE_DETAIL) { progress ->
                isPredictiveBackActive = true
                try {
                    val targetSplit = savedSplitFraction.coerceIn(0.34f, 0.66f)
                    progress.collect { backEvent ->
                        leftFractionAnim.snapTo((targetSplit * backEvent.progress).coerceIn(0f, targetSplit))
                    }
                    isPredictiveBackActive = false
                    animateToMode(SplitPaneMode.SPLIT)
                } catch (e: CancellationException) {
                    isPredictiveBackActive = false
                    coroutineScope.launch {
                        leftFractionAnim.animateTo(0f, animationSpec = springSpec)
                    }
                }
            }

            val handleWidthDp by animateDpAsState(
                targetValue = if (paneMode == SplitPaneMode.SPLIT || isDragging) 24.dp else 18.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "handleWidth",
            )
            val availableWidthDp = (maxWidth - handleWidthDp).coerceAtLeast(1.dp)
            val availableWidthPx = with(density) { availableWidthDp.toPx() }.coerceAtLeast(1f)

            val currentFraction = leftFractionAnim.value.coerceIn(0f, 1f)
            val leftWidthDp = availableWidthDp * currentFraction
            val rightWidthDp = availableWidthDp * (1f - currentFraction)

            val selectedAppInfo = remember(fullAppList, selectedPackageName) {
                selectedPackageName?.let { pkg -> fullAppList.find { it.packageName == pkg } }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Left Pane: App List
                    if (currentFraction > 0.005f) {
                        Box(
                            modifier = Modifier
                                .width(leftWidthDp)
                                .fillMaxHeight()
                                .clipToBounds()
                                .graphicsLayer {
                                    alpha = (currentFraction / 0.16f).coerceIn(0f, 1f)
                                },
                        ) {
                            AppListScreen(
                                onItemClick = { packageName ->
                                    viewModel.selectPackage(packageName)
                                    if (paneMode == SplitPaneMode.PURE_LIST) {
                                        animateToMode(SplitPaneMode.SPLIT)
                                    }
                                },
                                onFloatButtonClick = onFloatButtonClick,
                                onSearchClick = onSearchClick,
                                onHelpItemClick = onHelpItemClick,
                                viewModel = viewModel,
                                selectedPackageName = if (paneMode == SplitPaneMode.SPLIT) {
                                    selectedPackageName
                                } else {
                                    null
                                },
                            )
                        }
                    }

                    // Center / Edge Draggable Pill Handle (Google Play style)
                    PaneDragHandle(
                        width = handleWidthDp,
                        isDragging = isDragging,
                        paneMode = paneMode,
                        onTap = {
                            if (paneMode != SplitPaneMode.SPLIT) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                animateToMode(SplitPaneMode.SPLIT)
                            }
                        },
                        onDragStart = {
                            isDragging = true
                            lastDeltaPx = 0f
                            dragTargetMode = paneMode
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDragDelta = { dragAmountPx ->
                            lastDeltaPx = dragAmountPx
                            val nextFraction = (leftFractionAnim.value + dragAmountPx / availableWidthPx)
                                .coerceIn(0f, 1f)
                            coroutineScope.launch {
                                leftFractionAnim.snapTo(nextFraction)
                            }
                            val previewMode = when {
                                nextFraction >= PURE_LIST_THRESHOLD -> SplitPaneMode.PURE_LIST
                                nextFraction <= PURE_DETAIL_THRESHOLD -> SplitPaneMode.PURE_DETAIL
                                else -> SplitPaneMode.SPLIT
                            }
                            if (previewMode != dragTargetMode) {
                                dragTargetMode = previewMode
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = {
                            val current = leftFractionAnim.value
                            val targetMode = when {
                                current >= PURE_LIST_THRESHOLD -> SplitPaneMode.PURE_LIST
                                current <= PURE_DETAIL_THRESHOLD -> SplitPaneMode.PURE_DETAIL
                                lastDeltaPx > FLING_DELTA_THRESHOLD_PX && current > 0.48f -> SplitPaneMode.PURE_LIST
                                lastDeltaPx < -FLING_DELTA_THRESHOLD_PX && current < 0.52f -> SplitPaneMode.PURE_DETAIL
                                else -> SplitPaneMode.SPLIT
                            }
                            isDragging = false
                            val snappedSplit = if (targetMode == SplitPaneMode.SPLIT) {
                                if (current in 0.42f..0.52f) DEFAULT_SPLIT_FRACTION else current.coerceIn(0.34f, 0.66f)
                            } else {
                                null
                            }
                            animateToMode(targetMode, customSplit = snappedSplit)
                        },
                    )

                    // Right Pane: App Detail
                    if (currentFraction < 0.995f) {
                        Box(
                            modifier = Modifier
                                .width(rightWidthDp)
                                .fillMaxHeight()
                                .clipToBounds()
                                .graphicsLayer {
                                    alpha = ((1f - currentFraction) / 0.16f).coerceIn(0f, 1f)
                                },
                        ) {
                            val activePkg = selectedPackageName
                            if (activePkg != null) {
                                AppDetailScreen(
                                    packageName = activePkg,
                                    initialAppInfo = selectedAppInfo,
                                    showBackButton = paneMode == SplitPaneMode.PURE_DETAIL,
                                    onBackBtnPressed = { animateToMode(SplitPaneMode.SPLIT) },
                                )
                            } else {
                                AppDetailEmptyPlaceholder(
                                    showBackButton = paneMode == SplitPaneMode.PURE_DETAIL,
                                    onBackBtnPressed = { animateToMode(SplitPaneMode.SPLIT) },
                                )
                            }
                        }
                    }
                }

                // Floating Material You mode preview badge while dragging the handle
                AnimatedVisibility(
                    visible = isDragging,
                    enter = fadeIn() + scaleIn(initialScale = 0.85f),
                    exit = fadeOut() + scaleOut(targetScale = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 84.dp),
                ) {
                    val modeLabel = when (dragTargetMode) {
                        SplitPaneMode.PURE_LIST -> stringResource(R.string.pane_mode_list)
                        SplitPaneMode.SPLIT -> stringResource(R.string.pane_mode_split)
                        SplitPaneMode.PURE_DETAIL -> stringResource(R.string.pane_mode_detail)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.inverseSurface,
                        tonalElevation = 6.dp,
                        shadowElevation = 6.dp,
                    ) {
                        Text(
                            text = modeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaneDragHandle(
    width: androidx.compose.ui.unit.Dp,
    isDragging: Boolean,
    paneMode: SplitPaneMode,
    onTap: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    val handleDesc = stringResource(R.string.pane_drag_handle_desc)
    val pillWidth by animateDpAsState(
        targetValue = if (isDragging) 6.dp else 4.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "pillWidth",
    )
    val pillHeight by animateDpAsState(
        targetValue = if (isDragging) 64.dp else 48.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "pillHeight",
    )
    val pillColor by animateColorAsState(
        targetValue = if (isDragging) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        },
        label = "pillColor",
    )
    val trackColor by animateColorAsState(
        targetValue = if (isDragging) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else if (paneMode == SplitPaneMode.SPLIT) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f)
        },
        label = "trackColor",
    )

    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(trackColor)
            .semantics { contentDescription = handleDesc }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap,
            )
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { onDragStart() },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(pillWidth)
                .height(pillHeight)
                .clip(RoundedCornerShape(50))
                .background(pillColor),
        )
    }
}
