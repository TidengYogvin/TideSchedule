@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.tideng.schedule.ui.timetable

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tideng.schedule.UiState
import com.tideng.schedule.core.model.Course
import com.tideng.schedule.core.model.Timetable
import com.tideng.schedule.ui.components.BrandMark
import com.tideng.schedule.ui.components.EmptyWeek
import com.tideng.schedule.ui.components.GlassSurface
import com.tideng.schedule.ui.components.NoticeBanner
import com.tideng.schedule.ui.settings.SchoolScheduleSheet
import com.tideng.schedule.ui.theme.LocalLiquidGlass
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TimetableScreen(
    state: UiState,
    onRefresh: () -> Unit,
    onSelectWeek: (String) -> Unit,
    onBackToCurrent: () -> Unit,
    onOpenSettings: () -> Unit,
    onRelogin: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showWeekSheet by remember { mutableStateOf(false) }
    var showSchedule by remember { mutableStateOf(false) }
    var selectedCourse by remember { mutableStateOf<Course?>(null) }

    val timetable = state.timetable
    val weekText = timetable?.weekText().orEmpty().ifBlank {
        weekLabel(state.weekOptions, state.selectedWeek)
    }
    val canBackToCurrent = state.schoolWeek.isNotBlank() &&
            state.selectedWeek.isNotBlank() &&
            state.selectedWeek != state.schoolWeek

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        TimetableHeader(
            loading = state.scheduleLoading,
            onRefresh = onRefresh,
            onOpenSchedule = { showSchedule = true },
            onOpenSettings = onOpenSettings
        )

        if (state.sessionExpired) {
            Spacer(Modifier.height(12.dp))
            NoticeBanner(
                message = "登录已过期，当前显示的是上次缓存的课表",
                actionText = "重新登录",
                onAction = onRelogin
            )
        } else if (state.scheduleError != null) {
            Spacer(Modifier.height(12.dp))
            NoticeBanner(
                message = state.scheduleError.orEmpty(),
                actionText = "重试",
                onAction = onRetry,
                error = true
            )
        }

        Spacer(Modifier.height(16.dp))

        WeekSelector(
            weekText = weekText.ifBlank { "选择周次" },
            term = state.term.ifBlank { "学校课表" },
            canBackToCurrent = canBackToCurrent,
            onOpenPicker = { showWeekSheet = true },
            onBackToCurrent = onBackToCurrent
        )

        if (state.scheduleLoading) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            )
        }

        Spacer(Modifier.height(16.dp))

        when {
            timetable == null && state.scheduleLoading -> SkeletonTimetable()
            timetable == null -> TimetableErrorState(
                message = state.scheduleError,
                onRetry = onRetry
            )
            timetable.items.isEmpty() -> EmptyWeek(
                weekText = weekText,
                term = state.term,
                onPickWeek = { showWeekSheet = true }
            )
            else -> TimetableGrid(
                timetable = timetable,
                selectedWeek = state.selectedWeek,
                schoolWeek = state.schoolWeek,
                onCourseClick = { selectedCourse = it }
            )
        }

        Spacer(Modifier.height(28.dp))
    }

    if (showWeekSheet) {
        WeekPickerSheet(
            options = state.weekOptions,
            selectedWeek = state.selectedWeek,
            schoolWeek = state.schoolWeek,
            term = state.term,
            onSelect = {
                showWeekSheet = false
                onSelectWeek(it)
            },
            onDismiss = { showWeekSheet = false }
        )
    }

    selectedCourse?.let { course ->
        CourseDetailSheet(course = course, onDismiss = { selectedCourse = null })
    }

    if (showSchedule) {
        SchoolScheduleSheet(onDismiss = { showSchedule = false })
    }
}

@Composable
private fun TimetableHeader(
    loading: Boolean,
    onRefresh: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "潮汐",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "课表按时涨落",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f)
            )
        }
        IconButton(
            onClick = onRefresh,
            modifier = Modifier.size(48.dp),
            enabled = !loading
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.secondary
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "刷新课表",
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f)
                )
            }
        }
        IconButton(
            onClick = onOpenSchedule,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = "作息时间表",
                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f)
            )
        }
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = "设置",
                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun WeekSelector(
    weekText: String,
    term: String,
    canBackToCurrent: Boolean,
    onOpenPicker: () -> Unit,
    onBackToCurrent: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onOpenPicker,
                modifier = Modifier
                    .weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = colors.primary
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = weekText,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.onSurface
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = term,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (canBackToCurrent) {
                TextButton(onClick = onBackToCurrent) {
                    Text(
                        text = "回到本周",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary
                    )
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = colors.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "本周",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary
                    )
                }
            }
        }
    }
}

private val periodRowHeight = 80.dp

private data class PeriodGroup(
    val label: String,
    val subtitle: String,
    val rowCount: Int
)

private val periodGroups = listOf(
    PeriodGroup("上午", "1-4节", 2),
    PeriodGroup("下午", "5-8节", 2),
    PeriodGroup("晚上", "9-10节", 1)
)

private fun courseRowRange(course: Course): IntRange {
    val from = course.from
    val to = course.to
    if (from in 1..10 && to in from..10) {
        return ((from - 1) / 2)..((to - 1) / 2)
    }
    return when (course.rowIndex) {
        0 -> 0..1
        1 -> 1..1
        2 -> 2..2
        3 -> 4..4
        else -> 0..0
    }
}

@Composable
private fun TimetableGrid(
    timetable: Timetable,
    selectedWeek: String,
    schoolWeek: String,
    onCourseClick: (Course) -> Unit
) {
    val headerHeight = 48.dp
    val dayNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
    val today = remember { LocalDate.now().dayOfWeek.value }
    val highlightToday = selectedWeek.isNotBlank() && selectedWeek == schoolWeek
    val scrollState = rememberScrollState()
    val coursesByDay = remember(timetable) {
        val map = HashMap<Int, MutableList<Course>>()
        for (course in timetable.items) {
            map.getOrPut(course.weekday) { mutableListOf() }.add(course)
        }
        map
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columnWidth = maxOf(112.dp, (maxWidth - 56.dp) / 7)
        Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.width(56.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(headerHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "时段",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                    )
                }
                periodGroups.forEach { group ->
                    GroupLabel(
                        label = group.label,
                        subtitle = group.subtitle,
                        height = periodRowHeight * group.rowCount
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState)
            ) {
                Row {
                    for (day in 1..7) {
                        DayHeader(
                            name = dayNames[day - 1],
                            date = dateOf(timetable, day),
                            width = columnWidth,
                            height = headerHeight,
                            isToday = highlightToday && day == today
                        )
                    }
                }
                Row {
                    for (day in 1..7) {
                        DayColumn(
                            courses = coursesByDay[day].orEmpty(),
                            width = columnWidth,
                            isToday = highlightToday && day == today,
                            onCourseClick = onCourseClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayHeader(
    name: String,
    date: String,
    width: Dp,
    height: Dp,
    isToday: Boolean
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            .background(if (isToday) colors.primary.copy(alpha = 0.08f) else Color.Transparent)
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            color = if (isToday) {
                colors.primary
            } else {
                colors.onBackground.copy(alpha = 0.82f)
            },
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
        )
        if (date.isNotBlank()) {
            Text(
                text = date,
                style = MaterialTheme.typography.labelSmall,
                color = if (isToday) {
                    colors.primary.copy(alpha = 0.82f)
                } else {
                    colors.onBackground.copy(alpha = 0.65f)
                }
            )
        }
        if (isToday) {
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .background(colors.primary, CircleShape)
            )
        }
    }
}

@Composable
private fun GroupLabel(label: String, subtitle: String, height: Dp) {
    Column(
        modifier = Modifier
            .width(56.dp)
            .height(height)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DayColumn(
    courses: List<Course>,
    width: Dp,
    isToday: Boolean,
    onCourseClick: (Course) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .width(width)
            .height(periodRowHeight * 5)
            .background(
                color = if (isToday) {
                    colors.primary.copy(alpha = 0.045f)
                } else {
                    Color.Transparent
                },
                shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
            )
    ) {
        Column {
            repeat(5) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(periodRowHeight)
                        .padding(4.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isToday) {
                        colors.primaryContainer.copy(alpha = 0.30f)
                    } else {
                        colors.surface.copy(alpha = 0.18f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isToday) {
                            colors.primary.copy(alpha = 0.22f)
                        } else {
                            colors.outlineVariant.copy(alpha = 0.45f)
                        }
                    )
                ) {}
            }
        }

        for (course in courses.sortedBy { it.from }) {
            val range = courseRowRange(course)
            val top = periodRowHeight * range.first
            val height = periodRowHeight * (range.last - range.first + 1)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
                    .offset(y = top)
                    .padding(4.dp)
            ) {
                CourseBlock(
                    course = course,
                    compact = height < 96.dp,
                    onClick = { onCourseClick(course) }
                )
            }
        }
    }
}

@Composable
private fun CourseBlock(
    course: Course,
    compact: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(12.dp),
        color = colors.primaryContainer,
        border = BorderStroke(
            1.dp,
            colors.primary.copy(alpha = 0.20f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent,
                            colors.primary.copy(alpha = 0.05f)
                        )
                    )
                )
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(colors.secondary, colors.primary)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 9.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = course.courseName?.ifBlank { "未命名课程" } ?: "未命名课程",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.onPrimaryContainer,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!course.periodText.isNullOrBlank()) {
                        Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
                        Text(
                            text = course.periodText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer.copy(alpha = 0.88f)
                        )
                    }
                    if (!compact && !course.room.isNullOrBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Place,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = colors.onPrimaryContainer.copy(alpha = 0.68f)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = course.room,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (!compact && !course.teacher.isNullOrBlank()) {
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = course.teacher,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkeletonTimetable() {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton-alpha"
    )
    val groupHeights = listOf(160.dp, 160.dp, 80.dp)
    val scrollState = rememberScrollState()

    Row(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.width(56.dp)) {
            Spacer(Modifier.height(48.dp))
            for (height in groupHeights) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height)
                        .padding(8.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = alpha * 0.45f),
                            RoundedCornerShape(8.dp)
                        )
                )
            }
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scrollState)
        ) {
            for (day in 0 until 7) {
                Column(modifier = Modifier.width(112.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(8.dp)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = alpha * 0.35f),
                                RoundedCornerShape(8.dp)
                            )
                    )
                    repeat(5) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(periodRowHeight)
                                .padding(4.dp)
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = alpha),
                                    RoundedCornerShape(12.dp)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimetableErrorState(message: String?, onRetry: () -> Unit) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandMark(size = 64.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                text = "课表没加载出来",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message ?: "请检查网络后重试",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onRetry,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("重试")
            }
        }
    }
}

@Composable
private fun WeekPickerSheet(
    options: List<Timetable.Option>,
    selectedWeek: String,
    schoolWeek: String,
    term: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                text = "选择周次",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (term.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = listOf(
                        term,
                        schoolWeek.takeIf { it.isNotBlank() }?.let { "学校当前第 $it 周" }
                    ).filterNotNull().joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(16.dp))

            if (options.isEmpty()) {
                Text(
                    text = "周次列表还没加载出来，先刷新一次课表",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (chunk in options.chunked(5)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (option in chunk) {
                                WeekPickCell(
                                    option = option,
                                    selected = option.value == selectedWeek,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onSelect(option.value) }
                                )
                            }
                            repeat(5 - chunk.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun WeekPickCell(
    option: Timetable.Option,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = if (selected) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = weekNumber(option),
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun CourseDetailSheet(course: Course, onDismiss: () -> Unit) {
    val glass = LocalLiquidGlass.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                text = course.courseName?.ifBlank { "未命名课程" } ?: "未命名课程",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            if (!course.periodText.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = course.periodText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(Modifier.height(24.dp))

            DetailRow("教室", course.room)
            DetailRow("校区", course.campus)
            DetailRow("老师", course.teacher)
            DetailRow("日期", course.date)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String?) {
    if (value.isNullOrBlank()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.width(64.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun weekLabel(options: List<Timetable.Option>, week: String): String {
    if (week.isBlank()) return ""
    val opt = options.firstOrNull { it.value == week }
    val label = opt?.label?.trim().orEmpty()
    return if (label.isBlank()) {
        "第 $week 周"
    } else if (label.contains("周")) {
        label
    } else {
        "第 $label 周"
    }
}

private fun weekNumber(option: Timetable.Option): String {
    val digits = option.value.filter(Char::isDigit)
    if (digits.isNotBlank()) return digits
    val labelDigits = option.label.filter(Char::isDigit)
    return labelDigits.ifBlank { option.label.ifBlank { option.value } }
}

private fun dateOf(timetable: Timetable, weekday: Int): String {
    val raw = timetable.of(weekday).firstOrNull { !it.date.isNullOrBlank() }?.date ?: return ""
    return try {
        LocalDate.parse(raw).format(DateTimeFormatter.ofPattern("M/d"))
    } catch (_: Exception) {
        raw
    }
}
