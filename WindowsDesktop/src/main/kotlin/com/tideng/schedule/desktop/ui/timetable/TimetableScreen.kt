package com.tideng.schedule.desktop.ui.timetable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.rotate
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
import com.tideng.schedule.core.ScheduleHighlight
import com.tideng.schedule.core.model.Course
import com.tideng.schedule.core.model.Timetable
import com.tideng.schedule.desktop.BuildInfo
import com.tideng.schedule.desktop.UiState
import com.tideng.schedule.desktop.data.maskStudentId
import com.tideng.schedule.desktop.ui.components.BrandMark
import com.tideng.schedule.desktop.ui.components.EmptyWeek
import com.tideng.schedule.desktop.ui.components.GlassSurface
import com.tideng.schedule.desktop.ui.components.NoticeBanner
import com.tideng.schedule.desktop.ui.components.ScheduleTable
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

@Composable
fun TimetableScreen(
    state: UiState,
    onRefresh: () -> Unit,
    onSelectWeek: (String) -> Unit,
    onBackToCurrent: () -> Unit,
    onOpenSettings: () -> Unit,
    onRelogin: () -> Unit,
    onSwitchAccount: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCourse by remember { mutableStateOf<Course?>(null) }
    var showSchedule by remember { mutableStateOf(false) }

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

    Row(modifier = modifier.fillMaxSize()) {
        TimetableSidebar(
            state = state,
            weekText = weekText.ifBlank { "选择周次" },
            onRefresh = onRefresh,
            onSelectWeek = onSelectWeek,
            onRelogin = onRelogin,
            onSwitchAccount = onSwitchAccount,
            modifier = Modifier
                .width(286.dp)
                .fillMaxHeight()
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            val contentScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(contentScroll)
                    .padding(horizontal = 28.dp, vertical = 22.dp)
            ) {
                TimetableHeader(
                    state = state,
                    weekText = weekText.ifBlank { "选择周次" },
                    weekRelation = weekRelation,
                    scheduleOpen = showSchedule,
                    onToggleSchedule = { showSchedule = !showSchedule },
                    onRefresh = onRefresh,
                    onOpenSettings = onOpenSettings
                )

                AnimatedVisibility(
                    visible = showSchedule,
                    enter = expandVertically(
                        animationSpec = tween(durationMillis = 300, easing = DropdownEasing),
                        expandFrom = Alignment.Top
                    ) + fadeIn(
                        animationSpec = tween(durationMillis = 220, easing = DropdownEasing)
                    ),
                    exit = shrinkVertically(
                        animationSpec = tween(durationMillis = 300, easing = DropdownEasing),
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(
                        animationSpec = tween(durationMillis = 180, easing = DropdownEasing)
                    )
                ) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                        GlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "作息时间表",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = "湖北国土资源职业学院",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                ScheduleTable()
                            }
                        }
                    }
                }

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

                if (state.scheduleLoading) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    )
                }

                Spacer(Modifier.height(18.dp))

                when {
                    timetable == null && state.scheduleLoading -> SkeletonTimetable()
                    timetable == null -> TimetableErrorState(
                        message = state.scheduleError,
                        onRetry = onRetry
                    )
                    timetable.items.isEmpty() -> EmptyWeek(
                        weekText = weekText,
                        term = state.term
                    )
                    else -> {
                        GlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Box(modifier = Modifier.padding(14.dp)) {
                                TimetableGrid(
                                    timetable = timetable,
                                    weekStart = weekStart,
                                    today = today,
                                    highlightedSegment = highlightedSegment,
                                    onCourseClick = { selectedCourse = it }
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))
                        TimetableSummary(
                            timetable = timetable,
                            weekText = weekText,
                            selectedWeek = state.selectedWeek,
                            schoolWeek = state.schoolWeek,
                            weekStart = weekStart,
                            today = today,
                            weekRelation = weekRelation,
                            cacheWeeks = state.cacheWeeks,
                            isFromCache = state.isFromCache,
                            onBackToCurrent = onBackToCurrent
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
            }

            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(contentScroll),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(vertical = 12.dp, horizontal = 4.dp)
            )

            selectedCourse?.let { course ->
                CourseDetailOverlay(course = course, onDismiss = { selectedCourse = null })
            }
        }
    }
}

@Composable
private fun TimetableSidebar(
    state: UiState,
    weekText: String,
    onRefresh: () -> Unit,
    onSelectWeek: (String) -> Unit,
    onRelogin: () -> Unit,
    onSwitchAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val account = state.savedAccounts.firstOrNull { it.studentId == state.currentAccountId }
    val accountName = account?.displayName
        ?: state.currentAccountId.takeIf { it.isNotBlank() }?.let(::maskStudentId)
        ?: "未登录"
    val listState = rememberLazyListState()

    LaunchedEffect(state.selectedWeek, state.weekOptions) {
        val index = state.weekOptions.indexOfFirst { it.value == state.selectedWeek }
        if (index >= 0) listState.animateScrollToItem(index)
    }

    Box(
        modifier = modifier
            .background(colors.surface.copy(alpha = 0.42f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(size = 38.dp, glow = false)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "潮汐",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.primary
                    )
                    Text(
                        text = "TideSchedule · Windows",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = colors.surfaceVariant.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "当前账号",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = accountName,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (state.currentAccountId.isNotBlank()) {
                        Text(
                            text = maskStudentId(state.currentAccountId),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onRefresh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp),
                        shape = CircleShape,
                        enabled = !state.scheduleLoading,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        )
                    ) {
                        if (state.scheduleLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = colors.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("刷新", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (state.sessionExpired) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = onRelogin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp),
                            shape = CircleShape
                        ) {
                            Text("重新登录", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = colors.primary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "周次",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = state.term.ifBlank { "学校课表" },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(8.dp))

            if (state.weekOptions.isEmpty()) {
                Text(
                    text = "周次列表还没加载出来，先刷新一次课表。",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(state.weekOptions, key = { it.value }) { option ->
                        WeekListItem(
                            option = option,
                            selected = option.value == state.selectedWeek,
                            schoolWeek = option.value == state.schoolWeek,
                            onClick = { onSelectWeek(option.value) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(
                thickness = 1.dp,
                color = colors.outlineVariant.copy(alpha = 0.55f)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "已缓存 ${state.cacheWeeks} 周 · ${if (state.isFromCache) "本机缓存" else "学校 AIC"}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Windows ${BuildInfo.VERSION}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant.copy(alpha = 0.72f)
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(1.dp)
                .background(colors.outlineVariant.copy(alpha = 0.55f))
        )
    }
}

@Composable
private fun WeekListItem(
    option: Timetable.Option,
    selected: Boolean,
    schoolWeek: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) colors.primaryContainer else Color.Transparent,
        border = if (selected) {
            BorderStroke(1.dp, colors.primary.copy(alpha = 0.28f))
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "第 ${weekNumber(option)} 周",
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                maxLines = 1
            )
            Spacer(Modifier.weight(1f))
            if (schoolWeek) {
                Surface(
                    shape = CircleShape,
                    color = colors.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "学校",
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = colors.primary
                    )
                }
            }
            if (selected) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = colors.primary
                )
            }
        }
    }
}

@Composable
private fun TimetableHeader(
    state: UiState,
    weekText: String,
    weekRelation: WeekRelation,
    scheduleOpen: Boolean,
    onToggleSchedule: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = weekText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onBackground
                )
                Spacer(Modifier.width(8.dp))
                WeekBadge(weekBadgeText(weekRelation))
                if (state.isFromCache) {
                    Spacer(Modifier.width(6.dp))
                    WeekBadge("本机缓存")
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = listOf(
                    state.term.ifBlank { "学校课表" },
                    state.schoolWeek.takeIf { it.isNotBlank() }?.let { "学校当前第 $it 周" }
                ).filterNotNull().joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onBackground.copy(alpha = 0.66f)
            )
        }

        val scheduleArrow by animateFloatAsState(
            targetValue = if (scheduleOpen) 180f else 0f,
            animationSpec = tween(durationMillis = 300, easing = DropdownEasing),
            label = "schedule-arrow"
        )
        TextButton(onClick = onToggleSchedule) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text("时间表", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Outlined.ExpandMore,
                contentDescription = if (scheduleOpen) "收起作息时间表" else "展开作息时间表",
                modifier = Modifier
                    .size(18.dp)
                    .rotate(scheduleArrow)
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = "整周 7 列",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onBackground.copy(alpha = 0.52f)
        )
        Spacer(Modifier.width(10.dp))
        IconButton(
            onClick = onRefresh,
            modifier = Modifier.size(40.dp),
            enabled = !state.scheduleLoading
        ) {
            if (state.scheduleLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = colors.secondary
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "刷新课表",
                    tint = colors.onBackground.copy(alpha = 0.72f)
                )
            }
        }
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = "设置",
                tint = colors.onBackground.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun WeekBadge(text: String) {
    val colors = MaterialTheme.colorScheme
    val color = when (text) {
        "本周", "下周" -> colors.primary
        "本机缓存" -> colors.secondary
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

private val periodRowHeight = 92.dp
private val DropdownEasing = CubicBezierEasing(0.16f, 1.0f, 0.3f, 1.0f)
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
    weekStart: LocalDate?,
    today: LocalDate,
    highlightedSegment: ScheduleHighlight.Segment?,
    onCourseClick: (Course) -> Unit
) {
    val headerHeight = 52.dp
    val highlightToday = weekStart != null &&
            !today.isBefore(weekStart) &&
            !today.isAfter(weekStart.plusDays(6))
    val coursesByDay = remember(timetable) {
        val map = HashMap<Int, MutableList<Course>>()
        for (course in timetable.items) {
            map.getOrPut(course.weekday) { mutableListOf() }.add(course)
        }
        map
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val timeRailWidth = 48.dp
        val availableForDays = (maxWidth - timeRailWidth).coerceAtLeast(0.dp)
        val columnWidth = availableForDays / 7
        val dense = columnWidth < 96.dp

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
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                    )
                }
                timeSections.forEach { section ->
                    GroupLabel(
                        label = section.label,
                        subtitle = section.subtitle,
                        width = timeRailWidth,
                        height = periodRowHeight * section.rowCount,
                        compactRail = true
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row {
                    for (day in 1..7) {
                        DayHeader(
                            name = dayNames[day - 1],
                            date = dateTextForDay(weekStart, timetable, day),
                            width = columnWidth,
                            height = headerHeight,
                            isToday = highlightToday && day == today.dayOfWeek.value,
                            dense = dense
                        )
                    }
                }
                Row {
                    for (day in 1..7) {
                        DayColumn(
                            courses = coursesByDay[day].orEmpty(),
                            width = columnWidth,
                            isToday = highlightToday && day == today.dayOfWeek.value,
                            dense = dense,
                            shortRoom = true,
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
    isToday: Boolean,
    dense: Boolean
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(
                RoundedCornerShape(
                    topStart = if (dense) 8.dp else 12.dp,
                    topEnd = if (dense) 8.dp else 12.dp
                )
            )
            .background(if (isToday) colors.primary.copy(alpha = 0.08f) else Color.Transparent)
            .padding(vertical = if (dense) 3.dp else 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = if (dense) 10.sp else 12.sp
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
                    fontSize = if (dense) 8.sp else 11.sp,
                    lineHeight = if (dense) 10.sp else 14.sp
                ),
                color = if (isToday) {
                    colors.primary.copy(alpha = 0.82f)
                } else {
                    colors.onBackground.copy(alpha = 0.65f)
                },
                maxLines = 1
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
            .padding(vertical = if (compactRail) 5.dp else 9.dp),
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
    dense: Boolean,
    shortRoom: Boolean,
    highlightedSegment: ScheduleHighlight.Segment?,
    onCourseClick: (Course) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val cellPadding = if (dense) 3.dp else 5.dp
    val corner = if (dense) 8.dp else 12.dp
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
                    compact = height < 110.dp,
                    dense = dense,
                    shortRoom = shortRoom,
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
    dense: Boolean,
    shortRoom: Boolean,
    isHighlighted: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val corner = if (dense) 8.dp else 12.dp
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
                                Color.White.copy(alpha = if (dense) 0.12f else 0.16f),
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
                                if (dense) 4.dp else 5.dp
                            } else {
                                if (dense) 2.dp else 3.dp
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
                            horizontal = if (dense) 5.dp else 10.dp,
                            vertical = if (dense) 5.dp else 9.dp
                        )
                ) {
                    val titleStyle = if (shortRoom) {
                        MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (dense) 9.sp else 11.sp,
                            lineHeight = if (dense) 11.sp else 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    }
                    val titleMaxLines = when {
                        shortRoom -> if (dense) 2 else if (compact) 1 else 3
                        compact -> 1
                        else -> 2
                    }
                    Text(
                        text = courseName(course),
                        style = titleStyle,
                        color = contentColor,
                        maxLines = titleMaxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!course.teacher.isNullOrBlank()) {
                        Spacer(Modifier.height(if (dense) 1.dp else 3.dp))
                        Text(
                            text = course.teacher,
                            style = if (shortRoom) {
                                MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (dense) 8.sp else 9.sp,
                                    lineHeight = if (dense) 9.sp else 11.sp
                                )
                            } else {
                                MaterialTheme.typography.labelSmall
                            },
                            color = contentColor.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (shortRoom) {
                        val room = shortRoomText(course.room)
                        if (room != null) {
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = room,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (dense) 7.sp else 9.sp,
                                    lineHeight = if (dense) 9.sp else 11.sp
                                ),
                                color = contentColor.copy(alpha = 0.70f),
                                maxLines = if (dense) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (!course.room.isNullOrBlank()) {
                        Spacer(Modifier.height(if (compact) 2.dp else 3.dp))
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

private fun courseName(course: Course): String =
    course.courseName?.ifBlank { "未命名课程" } ?: "未命名课程"

private fun shortRoomText(room: String?): String? {
    val raw = room?.trim().orEmpty()
    if (raw.isEmpty()) return null
    val match = Regex("""[A-Za-z]?\d{2,4}室""").find(raw)
    return match?.value ?: raw.take(12)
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
    cacheWeeks: Int,
    isFromCache: Boolean,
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
    val title = weekText.trim().let { if (it.isBlank()) "课表概览" else "${it}概览" }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GlassSurface(
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "$courseCount 条课程",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.primary
                )
                Text(
                    text = "$dayCount 天有课",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                if (weekStart != null) {
                    Text(
                        text = "这一周从 ${fullDateText(weekStart)}开始",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        GlassSurface(
            modifier = Modifier.weight(1.2f),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = when (weekRelation) {
                            WeekRelation.CURRENT -> "今天"
                            WeekRelation.NEXT -> "下周课表"
                            WeekRelation.PAST -> "这一周已经结束"
                            WeekRelation.UNKNOWN -> "日期未知"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (weekRelation == WeekRelation.CURRENT) {
                            fullDateText(today)
                        } else {
                            weekBadgeText(weekRelation)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                when (weekRelation) {
                    WeekRelation.CURRENT -> {
                        if (todayCourses.isEmpty()) {
                            Text(
                                text = "今天没有课，享受一下空闲吧。",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        } else {
                            todayCourses.sortedBy { it.from }.take(3).forEach { course ->
                                TodayCourseRow(course)
                            }
                            if (todayCourses.size > 3) {
                                Text(
                                    text = "还有 ${todayCourses.size - 3} 节…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }

                    WeekRelation.NEXT -> Text(
                        text = "今天是 ${fullDateText(today)}，这一周还没开始。",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )

                    WeekRelation.PAST -> Text(
                        text = "今天是 ${fullDateText(today)}，不在这一周内。",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )

                    WeekRelation.UNKNOWN -> Text(
                        text = "课表日期还没读出来，暂时无法判断今天是否在这一周。",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        GlassSurface(
            modifier = Modifier.weight(0.95f),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "本机缓存",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "已缓存 $cacheWeeks 周",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isFromCache) "当前显示的是本机缓存" else "课表已同步到本机",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                if (!isSchoolWeek && schoolWeek.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onBackToCurrent) {
                        Text("回到第 $schoolWeek 周")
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
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = colors.primary.copy(alpha = 0.12f)
        ) {
            Text(
                text = course.periodText?.ifBlank { "课程" } ?: "课程",
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = colors.primary,
                maxLines = 1
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = courseName(course),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!course.room.isNullOrBlank()) {
            Text(
                text = course.room,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SkeletonTimetable() {
    val base = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.width(48.dp)) {
            Spacer(Modifier.height(52.dp))
            for (height in listOf(184.dp, 184.dp, 92.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height)
                        .padding(8.dp)
                        .background(base, RoundedCornerShape(8.dp))
                )
            }
        }
        Row(modifier = Modifier.weight(1f)) {
            repeat(7) {
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .padding(8.dp)
                            .background(base.copy(alpha = 0.24f), RoundedCornerShape(8.dp))
                    )
                    repeat(5) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(periodRowHeight)
                                .padding(5.dp)
                                .background(base, RoundedCornerShape(12.dp))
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
private fun CourseDetailOverlay(course: Course, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.36f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .padding(24.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {},
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant),
            shadowElevation = 24.dp
        ) {
            Column(modifier = Modifier.padding(26.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = courseName(course),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "关闭",
                            tint = colors.onSurfaceVariant
                        )
                    }
                }
                if (!course.periodText.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = colors.primaryContainer
                    ) {
                        Text(
                            text = course.periodText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onPrimaryContainer
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                DetailRow("教室", course.room)
                DetailRow("校区", course.campus)
                DetailRow("老师", course.teacher)
                DetailRow("日期", course.date)
                Spacer(Modifier.height(18.dp))
                HorizontalDivider(
                    thickness = 1.dp,
                    color = colors.outlineVariant.copy(alpha = 0.55f)
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = CircleShape
                    ) {
                        Text("关闭")
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String?) {
    if (value.isNullOrBlank()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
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
    val option = options.firstOrNull { it.value == week }
    val label = option?.label?.trim().orEmpty()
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
