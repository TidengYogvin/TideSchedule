@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.tideng.schedule.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tideng.schedule.ui.theme.LocalLiquidGlass

private enum class ScheduleKind {
    PREP,
    CLASS,
    BREAK,
    CURFEW
}

private data class ScheduleRow(
    val time: String,
    val label: String,
    val kind: ScheduleKind
)

private val schoolSchedule = listOf(
    ScheduleRow("08:20", "预备铃", ScheduleKind.PREP),
    ScheduleRow("08:30–09:15", "第一节课", ScheduleKind.CLASS),
    ScheduleRow("09:20–10:05", "第二节课", ScheduleKind.CLASS),
    ScheduleRow("10:05–10:25", "课间操", ScheduleKind.BREAK),
    ScheduleRow("10:25–11:10", "第三节课", ScheduleKind.CLASS),
    ScheduleRow("11:15–12:00", "第四节课", ScheduleKind.CLASS),
    ScheduleRow("13:50", "预备铃", ScheduleKind.PREP),
    ScheduleRow("14:00–14:45", "第五节课", ScheduleKind.CLASS),
    ScheduleRow("14:50–15:35", "第六节课", ScheduleKind.CLASS),
    ScheduleRow("15:45–16:30", "第七节课", ScheduleKind.CLASS),
    ScheduleRow("16:35–17:20", "第八节课", ScheduleKind.CLASS),
    ScheduleRow("19:00–19:45", "第九节课", ScheduleKind.CLASS),
    ScheduleRow("19:50–20:35", "第十节课", ScheduleKind.CLASS),
    ScheduleRow("22:00", "归寝时间", ScheduleKind.CURFEW)
)

private const val SCHEDULE_NOTE =
    "坐班人员上下班时间：上午 08:30–12:00，下午 14:00–17:00"

@Composable
fun SchoolScheduleSheet(onDismiss: () -> Unit) {
    val glass = LocalLiquidGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (glass) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
        ) {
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
                schoolSchedule.forEach { row ->
                    ScheduleItem(row)
                }
            }

            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Text(
                    text = SCHEDULE_NOTE,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ScheduleItem(row: ScheduleRow) {
    val background = when (row.kind) {
        ScheduleKind.BREAK -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        ScheduleKind.PREP, ScheduleKind.CURFEW ->
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ScheduleKind.CLASS -> Color.Transparent
    }
    val timeColor = when (row.kind) {
        ScheduleKind.CLASS -> MaterialTheme.colorScheme.onSurfaceVariant
        ScheduleKind.BREAK -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val labelColor = when (row.kind) {
        ScheduleKind.CLASS -> MaterialTheme.colorScheme.onSurface
        ScheduleKind.BREAK -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(background)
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
            style = if (row.kind == ScheduleKind.CLASS) {
                MaterialTheme.typography.titleSmall
            } else {
                MaterialTheme.typography.bodyMedium
            },
            fontWeight = if (row.kind == ScheduleKind.CLASS) FontWeight.Medium else FontWeight.Normal,
            color = labelColor
        )
    }
}
