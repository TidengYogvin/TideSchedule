package com.tideng.schedule.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

/** 白底 / 深色底上的蓝色潮汐线，登录页和空态共用 */
@Composable
fun WaveMark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondary,
    secondary: Color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = h * 0.12f

        val main = Path().apply {
            moveTo(w * 0.04f, h * 0.46f)
            cubicTo(w * 0.22f, h * 0.12f, w * 0.32f, h * 0.80f, w * 0.50f, h * 0.46f)
            cubicTo(w * 0.68f, h * 0.12f, w * 0.78f, h * 0.80f, w * 0.96f, h * 0.46f)
        }
        drawPath(main, color, style = Stroke(width = stroke, cap = StrokeCap.Round))

        val second = Path().apply {
            moveTo(w * 0.14f, h * 0.74f)
            cubicTo(w * 0.28f, h * 0.54f, w * 0.38f, h * 0.92f, w * 0.52f, h * 0.74f)
            cubicTo(w * 0.66f, h * 0.54f, w * 0.76f, h * 0.92f, w * 0.88f, h * 0.74f)
        }
        drawPath(
            second,
            secondary,
            style = Stroke(width = stroke * 0.72f, cap = StrokeCap.Round)
        )
    }
}
