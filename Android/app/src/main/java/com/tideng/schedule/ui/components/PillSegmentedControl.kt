package com.tideng.schedule.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

data class SegmentOption<T>(
    val value: T,
    val label: String
)

/**
 * 可点击、可拖动的胶囊分段控件。
 * 指示块用弹簧吸附，拖动时轻微放大，不使用阴影。
 */
@Composable
fun <T> PillSegmentedControl(
    options: List<SegmentOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp
) {
    if (options.size < 2) return

    val colors = MaterialTheme.colorScheme
    val selectedIndex = options.indexOfFirst { it.value == selected }.coerceAtLeast(0)
    val position = remember { Animatable(selectedIndex.toFloat()) }
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    val settleSpec = spring<Float>(
        dampingRatio = 0.55f,
        stiffness = 300f
    )

    LaunchedEffect(selectedIndex) {
        if (abs(position.value - selectedIndex) > 0.001f) {
            position.animateTo(selectedIndex.toFloat(), settleSpec)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(colors.surfaceVariant.copy(alpha = 0.45f))
            .border(
                width = 1.dp,
                color = colors.outlineVariant.copy(alpha = 0.8f),
                shape = CircleShape
            )
            .padding(2.dp)
    ) {
        val segmentWidth = maxWidth / options.size
        val segmentWidthPx = with(LocalDensity.current) { segmentWidth.toPx() }

        Box(
            modifier = Modifier
                .offset(x = segmentWidth * position.value)
                .width(segmentWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    val press = if (dragging) 1.04f else 1f
                    scaleX = press
                    scaleY = press
                }
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            colors.primary,
                            colors.primary.copy(alpha = 0.86f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.30f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(options.size, segmentWidthPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val next = (position.value + dragAmount / segmentWidthPx)
                                .coerceIn(0f, (options.size - 1).toFloat())
                            scope.launch { position.snapTo(next) }
                        },
                        onDragEnd = {
                            dragging = false
                            val target = position.value
                                .roundToInt()
                                .coerceIn(0, options.size - 1)
                            onSelect(options[target].value)
                        },
                        onDragCancel = {
                            dragging = false
                            scope.launch {
                                position.animateTo(selectedIndex.toFloat(), settleSpec)
                            }
                        }
                    )
                }
        ) {
            options.forEachIndexed { index, option ->
                val active = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(option.value) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) colors.onPrimary else colors.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
