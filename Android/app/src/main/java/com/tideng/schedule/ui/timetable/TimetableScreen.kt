@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.tideng.schedule.ui.timetable

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tideng.schedule.UiState
import com.tideng.schedule.core.ScheduleHighlight
import com.tideng.schedule.core.model.Course
import com.tideng.schedule.core.model.Timetable
import com.tideng.schedule.data.ColumnMode
import com.tideng.schedule.ui.components.BrandMark
import com.tideng.schedule.ui.components.EmptyWeek
import com.tideng.schedule.ui.components.GlassSurface
import com.tideng.schedule.ui.components.NoticeBanner
import com.tideng.schedule.ui.components.PillSegmentedControl
import com.tideng.schedule.ui.components.SegmentOption
import com.tideng.schedule.ui.settings.SchoolScheduleSheet
import com.tideng.schedule.ui.theme.LocalLiquidGlass
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

@Composable
fun TimetableScreen(
    state: UiState,
    columnMode: ColumnMode,
    onColumnModeChange: (ColumnMode) -> Unit,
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

    // 每 30 秒重算一次，保证下课那一刻能及时换段，跨天/跨零点也能正确重算
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = LocalDateTime.now()
        }
    }

    val timetable = state.timetable
    val today = now.toLocalDate()
    val weekStart = remember(timetable) { timetable?.let { weekStartDate(it) } }
    val weekRelation = remember(weekStart, today) { relationOf(weekStart, today) }
    val highlightedSegment = remember(timetable, weekStart, now) {
        timetable?.let { ScheduleHighlight.highlightedSegment(it, weekStart, now) }
    }
    val weekText = timetable?.weekText().orEmpty().ifBlank {
        weekLabel(state.weekOptions, state.selectedWeek)
    }
    val backLabel = if (state.schoolWeek.isNotBlank()) {
        "回到第${state.schoolWeek}周"
    } else {
        "回到学校周"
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
            weekBadge = weekBadgeText(weekRelation),
            backLabel = backLabel,
            canBackToCurrent = canBackToCurrent,
            columnMode = columnMode,
            onColumnModeChange = onColumnModeChange,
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
            else -> {
                TimetableGrid(
                    timetable = timetable,
                    columnMode = columnMode,
                    weekStart = weekStart,
                    today = today,
                    highlightedSegment = highlightedSegment,
                    onCourseClick = { selectedCourse = it }
                )
                Spacer(Modifier.height(16.dp))
                TimetableSummary(
                    timetable = timetable,
                    weekText = weekText,
                    selectedWeek = state.selectedWeek,
                    schoolWeek = state.schoolWeek,
                    weekStart = weekStart,
                    today = today,
                    weekRelation = weekRelation,
                    backLabel = backLabel,
                    onBackToCurrent = onBackToCurrent
                )
            }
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
    weekBadge: String,
    backLabel: String,
    canBackToCurrent: Boolean,
    columnMode: ColumnMode,
    onColumnModeChange: (ColumnMode) -> Unit,
    onOpenPicker: () -> Unit,
    onBackToCurrent: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onOpenPicker,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp),
                                tint = colors.primary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = weekText,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface
                                )
                                Spacer(Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = term,
                                style = MaterialTheme.typography.labelSmall,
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
                            text = backLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary
                        )
                    }
                } else {
                    WeekBadge(weekBadge)
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when (columnMode) {
                        ColumnMode.SEVEN -> "7列总览，点课程看详情"
                        ColumnMode.FIVE -> "5列工作日，可滑到周末"
                        ColumnMode.TWO -> "左右滑动查看整周"
                    },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onBackground.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                PillSegmentedControl(
                    options = listOf(
                        SegmentOption(ColumnMode.TWO, "2列"),
                        SegmentOption(ColumnMode.FIVE, "5列"),
                        SegmentOption(ColumnMode.SEVEN, "7列")
                    ),
                    selected = columnMode,
                    onSelect = onColumnModeChange,
                    modifier = Modifier.width(180.dp),
                    height = 38.dp
                )
            }
        }
    }
}

@Composable
private fun WeekBadge(text: String) {
    val colors = MaterialTheme.colorScheme
    val color = when (text) {
        "本周", "下周" -> colors.primary
        else -> colors.onSurfaceVariant
    }
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.12f)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

private val periodRowHeight = 80.dp

private val dayNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
private val monthDayFormatter = DateTimeFormatter.ofPattern("M/d")
private val chineseDateFormatter = DateTimeFormatter.ofPattern("M月d日")

private enum class WeekRelation {
    CURRENT,
    NEXT,
    PAST,
    UNKNOWN
}

private fun weekStartDate(timetable: Timetable): LocalDate? {
    val dates = timetable.items.mapNotNull { course ->
        course.date?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { LocalDate.parse(raw) }.getOrNull()
        }
    }
    val earliest = dates.minOrNull() ?: return null
    return earliest.minusDays((earliest.dayOfWeek.value - 1).toLong())
}

private fun relationOf(weekStart: LocalDate?, today: LocalDate): WeekRelation {
    if (weekStart == null) return WeekRelation.UNKNOWN
    val weekEnd = weekStart.plusDays(6)
    return when {
        today.isBefore(weekStart) -> WeekRelation.NEXT
        today.isAfter(weekEnd) -> WeekRelation.PAST
        else -> WeekRelation.CURRENT
    }
}

private fun weekBadgeText(relation: WeekRelation): String = when (relation) {
    WeekRelation.CURRENT -> "本周"
    WeekRelation.NEXT -> "下周"
    WeekRelation.PAST -> "已结束"
    WeekRelation.UNKNOWN -> "学校周"
}

private fun dateTextForDay(weekStart: LocalDate?, timetable: Timetable, weekday: Int): String {
    if (weekStart != null) {
        return weekStart.plusDays((weekday - 1).toLong()).format(monthDayFormatter)
    }
    return dateOf(timetable, weekday)
}

private fun fullDateText(date: LocalDate): String {
    val weekday = dayNames.getOrElse(date.dayOfWeek.value - 1) { "" }
    return "${date.format(chineseDateFormatter)} $weekday"
}

private data class TimeSection(
    val label: String,
    val subtitle: String,
    val rowCount: Int
)

private val timeSections = listOf(
    TimeSection("上午", "1-4节", 2),
    TimeSection("下午", "5-8节", 2),
    TimeSection("晚上", "9-10节", 1)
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
    columnMode: ColumnMode,
    weekStart: LocalDate?,
    today: LocalDate,
    highlightedSegment: ScheduleHighlight.Segment?,
    onCourseClick: (Course) -> Unit
) {
    val headerHeight = 48.dp
    val compactMode = columnMode != ColumnMode.TWO
    val highlightToday = weekStart != null &&
            !today.isBefore(weekStart) &&
            !today.isAfter(weekStart.plusDays(6))
    val scrollState = rememberScrollState()
    val coursesByDay = remember(timetable) {
        val map = HashMap<Int, MutableList<Course>>()
        for (course in timetable.items) {
            map.getOrPut(course.weekday) { mutableListOf() }.add(course)
        }
        map
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val targetTimeRail = if (compactMode) 34.dp else 56.dp
        val availableForDays = (maxWidth - targetTimeRail).coerceAtLeast(0.dp)
        val targetColumnWidth = when (columnMode) {
            ColumnMode.TWO -> maxOf(112.dp, availableForDays / 7)
            ColumnMode.FIVE -> availableForDays / 5
            ColumnMode.SEVEN -> availableForDays / 7
        }
        val timeRailWidth by animateDpAsState(
            targetValue = targetTimeRail,
            animationSpec = tween(durationMillis = 320),
            label = "time-rail-width"
        )
        val columnWidth by animateDpAsState(
            targetValue = targetColumnWidth,
            animationSpec = tween(durationMillis = 320),
            label = "day-column-width"
        )

        LaunchedEffect(columnMode) {
            if (compactMode) scrollState.scrollTo(0)
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.width(timeRailWidth)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(headerHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "时段",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (compactMode) 10.sp else 11.sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                    )
                }
                timeSections.forEach { section ->
                    GroupLabel(
                        label = section.label,
                        subtitle = section.subtitle,
                        width = timeRailWidth,
                        height = periodRowHeight * section.rowCount,
                        compactRail = compactMode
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
                            date = dateTextForDay(weekStart, timetable, day),
                            width = columnWidth,
                            height = headerHeight,
                            isToday = highlightToday && day == today.dayOfWeek.value
                        )
                    }
                }
                Row {
                    for (day in 1..7) {
                        DayColumn(
                            courses = coursesByDay[day].orEmpty(),
                            width = columnWidth,
                            isToday = highlightToday && day == today.dayOfWeek.value,
                            columnMode = columnMode,
                            highlightedSegment = highlightedSegment,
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
            .clip(
                RoundedCornerShape(
                    topStart = 12.dp,
                    topEnd = 12.dp
                )
            )
            .background(if (isToday) colors.primary.copy(alpha = 0.08f) else Color.Transparent)
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp
            ),
            color = if (isToday) {
                colors.primary
            } else {
                colors.onBackground.copy(alpha = 0.82f)
            },
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
        if (date.isNotBlank()) {
            Text(
                text = date,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                ),
                color = if (isToday) {
                    colors.primary.copy(alpha = 0.82f)
                } else {
                    colors.onBackground.copy(alpha = 0.65f)
                },
                maxLines = 1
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
private fun GroupLabel(
    label: String,
    subtitle: String,
    width: Dp,
    height: Dp,
    compactRail: Boolean
) {
    Column(
        modifier = Modifier
            .width(width)
            .height(height)
            .padding(vertical = if (compactRail) 4.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compactRail) 10.sp else 12.sp
            ),
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f),
            maxLines = 1
        )
        if (!compactRail) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DayColumn(
    courses: List<Course>,
    width: Dp,
    isToday: Boolean,
    columnMode: ColumnMode,
    highlightedSegment: ScheduleHighlight.Segment?,
    onCourseClick: (Course) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val compactMode = columnMode != ColumnMode.TWO
    val cellPadding = if (compactMode) 2.dp else 4.dp
    val corner = if (compactMode) 8.dp else 12.dp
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
                shape = RoundedCornerShape(bottomStart = corner, bottomEnd = corner)
            )
    ) {
        Column {
            repeat(5) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(periodRowHeight)
                        .padding(cellPadding),
                    shape = RoundedCornerShape(corner),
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
                    .padding(cellPadding)
            ) {
                CourseBlock(
                    course = course,
                    compact = height < 96.dp,
                    columnMode = columnMode,
                    isHighlighted = highlightedSegment?.contains(course) == true,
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
    columnMode: ColumnMode,
    isHighlighted: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val compactMode = columnMode != ColumnMode.TWO
    val corner = if (compactMode) 8.dp else 12.dp
    val shape = RoundedCornerShape(corner)
    val dark = colors.background.luminance() < 0.5f
    val contentColor = colors.onPrimaryContainer
    val highlightFill = if (dark) {
        Brush.verticalGradient(
            listOf(
                colors.primary.copy(alpha = 0.32f),
                colors.primary.copy(alpha = 0.18f),
                colors.primaryContainer.copy(alpha = 0.90f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFFE3F2FF).copy(alpha = 0.98f),
                Color(0xFFC2E0FF).copy(alpha = 0.95f),
                Color(0xFFA3CDF5).copy(alpha = 0.92f)
            )
        )
    }
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isHighlighted) {
                    Modifier.shadow(
                        elevation = 12.dp,
                        shape = shape,
                        ambientColor = colors.primary.copy(alpha = 0.32f),
                        spotColor = colors.primary.copy(alpha = 0.36f)
                    )
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = if (isHighlighted) Color.Transparent else colors.primaryContainer,
        border = if (isHighlighted) {
            BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        colors.primary.copy(alpha = 0.70f),
                        colors.secondary.copy(alpha = 0.45f)
                    )
                )
            )
        } else {
            BorderStroke(1.dp, colors.primary.copy(alpha = 0.20f))
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isHighlighted) {
                        highlightFill
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (compactMode) 0.12f else 0.16f),
                                Color.Transparent,
                                colors.primary.copy(alpha = 0.05f)
                            )
                        )
                    }
                )
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .width(
                            if (isHighlighted) {
                                if (compactMode) 4.dp else 5.dp
                            } else {
                                if (compactMode) 2.dp else 3.dp
                            }
                        )
                        .fillMaxHeight()
                        .background(
                            Brush.verticalGradient(
                                if (isHighlighted) {
                                    listOf(colors.primary, colors.secondary)
                                } else {
                                    listOf(colors.secondary, colors.primary)
                                }
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (compactMode) 4.dp else 9.dp,
                            vertical = if (compactMode) 4.dp else 8.dp
                        )
                ) {
                    val titleStyle = when (columnMode) {
                        ColumnMode.SEVEN -> MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        ColumnMode.FIVE -> MaterialTheme.typography.labelSmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        ColumnMode.TWO -> MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    val titleMaxLines = when (columnMode) {
                        ColumnMode.SEVEN -> if (compact) 3 else 5
                        ColumnMode.FIVE -> if (compact) 2 else 4
                        ColumnMode.TWO -> if (compact) 1 else 2
                    }
                    Text(
                        text = course.courseName?.ifBlank { "未命名课程" } ?: "未命名课程",
                        style = titleStyle,
                        color = contentColor,
                        maxLines = titleMaxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!course.teacher.isNullOrBlank()) {
                        Spacer(Modifier.height(if (compactMode) 1.dp else 2.dp))
                        Text(
                            text = course.teacher,
                            style = when (columnMode) {
                                ColumnMode.SEVEN -> MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp
                                )
                                ColumnMode.FIVE -> MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp
                                )
                                ColumnMode.TWO -> MaterialTheme.typography.labelSmall
                            },
                            color = contentColor.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (compactMode) {
                        val room = shortRoomText(
                            course.room,
                            withSuffix = columnMode == ColumnMode.FIVE
                        )
                        if (room != null) {
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = room,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp
                                ),
                                color = contentColor.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (!course.room.isNullOrBlank()) {
                        Spacer(Modifier.height(if (compact) 1.dp else 2.dp))
                        if (compact) {
                            Text(
                                text = compactRoomText(course.room),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp
                                ),
                                color = contentColor.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = splitRoomForBlock(course.room),
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor.copy(alpha = 0.72f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun shortRoomText(room: String?, withSuffix: Boolean): String? {
    val raw = room?.trim().orEmpty()
    if (raw.isEmpty()) return null
    val match = Regex("""[A-Za-z]?\d{3,4}""").find(raw) ?: return null
    return if (withSuffix) "${match.value}室" else match.value
}

/**
 * 双列视图的单格课程块只有一行教室空间：
 * 教室号和备注优先，楼栋放最后，保证窄列里也能看到教室号。
 */
private fun compactRoomText(room: String?): String {
    val raw = room?.trim().orEmpty()
    if (raw.isEmpty()) return ""
    val match = Regex("""[A-Za-z]?\d{2,4}室""").find(raw) ?: return raw
    val building = raw.substring(0, match.range.first).trimEnd()
    val roomAndNote = raw.substring(match.range.first).trim()
    return if (building.isBlank()) roomAndNote else "$roomAndNote · $building"
}

private fun splitRoomForBlock(room: String): String {
    val raw = room.trim()
    val match = Regex("""[A-Za-z]?\d{2,4}室""").find(raw) ?: return raw
    if (match.range.first <= 0) return raw
    val building = raw.substring(0, match.range.first).trimEnd()
    val classroomPart = raw.substring(match.range.first)
    val noteIndex = classroomPart.indexOf('(')
    val classroom = if (noteIndex > 0) {
        classroomPart.substring(0, noteIndex).trimEnd()
    } else {
        classroomPart
    }
    val note = if (noteIndex > 0) classroomPart.substring(noteIndex) else ""
    return buildString {
        if (building.isNotBlank()) {
            append(building)
            append('\n')
        }
        append(classroom)
        if (note.isNotBlank()) {
            append('\n')
            append(note)
        }
    }
}

@Composable
private fun TimetableSummary(
    timetable: Timetable,
    weekText: String,
    selectedWeek: String,
    schoolWeek: String,
    weekStart: LocalDate?,
    today: LocalDate,
    weekRelation: WeekRelation,
    backLabel: String,
    onBackToCurrent: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isSchoolWeek = selectedWeek.isNotBlank() && selectedWeek == schoolWeek
    val todayCourses = if (weekRelation == WeekRelation.CURRENT) {
        timetable.of(today.dayOfWeek.value)
    } else {
        emptyList()
    }
    val courseCount = timetable.items.size
    val dayCount = timetable.items.map { it.weekday }.distinct().size
    val weekNumber = weekText.filter(Char::isDigit).toIntOrNull()
    val previousWeekNumber = if (
        weekRelation == WeekRelation.NEXT &&
        weekNumber != null &&
        weekNumber > 1 &&
        weekStart != null &&
        !today.isBefore(weekStart.minusDays(7))
    ) {
        weekNumber - 1
    } else {
        null
    }
    val title = weekText.trim().let { if (it.isBlank()) "课表概览" else "${it}概览" }

    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                if (weekRelation == WeekRelation.NEXT || weekRelation == WeekRelation.PAST) {
                    Spacer(Modifier.width(6.dp))
                    WeekBadge(weekBadgeText(weekRelation))
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "$courseCount 条课程 · $dayCount 天有课",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(
                thickness = 1.dp,
                color = colors.outlineVariant.copy(alpha = 0.55f)
            )
            Spacer(Modifier.height(12.dp))

            when (weekRelation) {
                WeekRelation.CURRENT -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "今天 · ${dayNames.getOrElse(today.dayOfWeek.value - 1) { "今天" }}",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = if (todayCourses.isEmpty()) "没有课" else "${todayCourses.size} 节课",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (todayCourses.isEmpty()) colors.onSurfaceVariant else colors.primary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    if (todayCourses.isEmpty()) {
                        Text(
                            text = "今天没有课，享受一下空闲吧。",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    } else {
                        todayCourses.sortedBy { it.from }.forEach { course ->
                            TodayCourseRow(course)
                        }
                    }
                }

                WeekRelation.NEXT -> {
                    Text(
                        text = "这是下周的课表",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "今天是 ${fullDateText(today)}" +
                                if (previousWeekNumber != null) {
                                    "，属于第 $previousWeekNumber 周。"
                                } else {
                                    "，不在这一周内。"
                                },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    if (weekStart != null) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (weekNumber != null) {
                                "第 $weekNumber 周从 ${fullDateText(weekStart)}开始。"
                            } else {
                                "这一周从 ${fullDateText(weekStart)}开始。"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                WeekRelation.PAST -> {
                    Text(
                        text = "这一周已经结束",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "今天是 ${fullDateText(today)}，不在这一周内。",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                WeekRelation.UNKNOWN -> {
                    Text(
                        text = "课表日期还没读出来，暂时无法判断今天是否在这一周。",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            if (!isSchoolWeek) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(
                    thickness = 1.dp,
                    color = colors.outlineVariant.copy(alpha = 0.55f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (schoolWeek.isNotBlank()) {
                            "学校当前选择第 $schoolWeek 周"
                        } else {
                            "学校当前周次未知"
                        },
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    if (schoolWeek.isNotBlank()) {
                        TextButton(onClick = onBackToCurrent) {
                            Text(backLabel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayCourseRow(course: Course) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = CircleShape,
            color = colors.primary.copy(alpha = 0.12f)
        ) {
            Text(
                text = course.periodText?.ifBlank { "课程" } ?: "课程",
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary,
                maxLines = 1
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = course.courseName?.ifBlank { "未命名课程" } ?: "未命名课程",
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = listOfNotNull(
                course.teacher?.takeIf { it.isNotBlank() },
                course.room?.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
