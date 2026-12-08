@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.tideng.schedule.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tideng.schedule.core.SchoolSchedule
import java.time.LocalTime
import kotlinx.coroutines.delay

@Composable
fun SchoolScheduleSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = LocalTime.now()
        }
    }
    val highlightedRow = highlightedRowAt(now)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        shape = sheetShape
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sheetShape)
                .background(
                    Brush.verticalGradient(
                        colors = if (dark) {
                            listOf(
                                colors.surface,
                                colors.surface,
                                colors.primary.copy(alpha = 0.12f)
                            )
                        } else {
                            listOf(
                                Color(0xFFF9FCFF),
                                Color(0xFFEAF4FF),
                                Color(0xFFDDEEFF)
                            )
                        }
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp)
            ) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "作息时间表",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "湖北国土资源职业学院",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SchoolSchedule.ROWS.forEach { row ->
                        ScheduleItem(row = row, highlighted = row === highlightedRow)
                    }
                }

                Spacer(Modifier.height(16.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = SchoolSchedule.NOTE,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleItem(row: SchoolSchedule.Row, highlighted: Boolean) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    val background = when {
        highlighted -> colors.primaryContainer.copy(alpha = 0.82f)
        row.kind == SchoolSchedule.Kind.BREAK -> Color.Transparent
        row.kind == SchoolSchedule.Kind.PREP || row.kind == SchoolSchedule.Kind.CURFEW ->
            colors.surfaceVariant.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val timeColor = if (highlighted) colors.onPrimaryContainer else colors.onSurfaceVariant
    val labelColor = if (highlighted) {
        colors.onPrimaryContainer
    } else {
        when (row.kind) {
            SchoolSchedule.Kind.CLASS, SchoolSchedule.Kind.BREAK -> colors.onSurface
            else -> colors.onSurfaceVariant
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (highlighted) {
                    Modifier.shadow(
                        elevation = 6.dp,
                        shape = shape,
                        ambientColor = colors.primary.copy(alpha = 0.35f),
                        spotColor = colors.primary.copy(alpha = 0.35f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(background)
            .then(
                if (highlighted) {
                    Modifier.border(
                        width = 1.5.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.95f),
                                colors.primary.copy(alpha = 0.70f)
                            )
                        ),
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = row.time,
            modifier = Modifier.width(108.dp),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            color = timeColor
        )
        Text(
            text = row.label,
            style = if (row.kind == SchoolSchedule.Kind.CLASS) {
                MaterialTheme.typography.titleSmall
            } else {
                MaterialTheme.typography.bodyMedium
            },
            fontWeight = if (row.kind == SchoolSchedule.Kind.CLASS) FontWeight.Medium else FontWeight.Normal,
            color = labelColor
        )
    }
}

private fun parseTimeRange(text: String): Pair<LocalTime, LocalTime>? {
    val parts = text.split('–')
    if (parts.size != 2) return null
    return try {
        val start = LocalTime.parse(parts[0].trim())
        val end = LocalTime.parse(parts[1].trim())
        start to end
    } catch (_: Exception) {
        null
    }
}

private fun highlightedRowAt(now: LocalTime): SchoolSchedule.Row? {
    var next: SchoolSchedule.Row? = null
    var nextStart: LocalTime? = null
    for (row in SchoolSchedule.ROWS) {
        if (row.kind != SchoolSchedule.Kind.CLASS) continue
        val range = parseTimeRange(row.time) ?: continue
        val start = range.first
        val end = range.second
        if (!now.isBefore(start) && now.isBefore(end)) return row
        if (now.isBefore(start) && (nextStart == null || start.isBefore(nextStart))) {
            next = row
            nextStart = start
        }
    }
    return next
}
