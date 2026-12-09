package com.tideng.schedule.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.tideng.schedule.core.model.Course;
import com.tideng.schedule.core.model.Timetable;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

/**
 * 整段高亮验收用例。显示周固定为 2026-12-07（周一）这一周。
 */
public class ScheduleHighlightTest {

    private static final LocalDate WEEK_START = LocalDate.of(2026, 12, 7);

    @Test
    public void weekStartIsMonday() {
        assertEquals(DayOfWeek.MONDAY, WEEK_START.getDayOfWeek());
    }

    @Test
    public void classTimeFollowsSchoolSchedule() {
        assertEquals(LocalTime.of(8, 30), ScheduleHighlight.classStart(1));
        assertEquals(LocalTime.of(10, 5), ScheduleHighlight.classEnd(2));
        assertEquals(LocalTime.of(19, 50), ScheduleHighlight.classStart(10));
        assertEquals(LocalTime.of(20, 35), ScheduleHighlight.classEnd(10));
    }

    @Test
    public void highlightsCurrentCourseSegment() {
        // 周三上午 1-2 节 A、3-4 节 B，时间在 A 上课中
        Timetable week = week(
                course(3, 1, 2, "A"),
                course(3, 3, 4, "B"));
        ScheduleHighlight.Segment segment = at(week, "2026-12-09T08:40");

        assertNotNull(segment);
        assertEquals(1, segment.from);
        assertEquals(2, segment.to);
        assertEquals("A", segment.courseName);
    }

    @Test
    public void highlightsNextSegmentDuringBreak() {
        // A 已下课、B 未上课，课间应指向 B
        Timetable week = week(
                course(3, 1, 2, "A"),
                course(3, 3, 4, "B"));
        ScheduleHighlight.Segment segment = at(week, "2026-12-09T10:10");

        assertNotNull(segment);
        assertEquals(3, segment.from);
        assertEquals(4, segment.to);
        assertEquals("B", segment.courseName);
    }

    @Test
    public void mergesContinuousSameCourseIntoOneSegment() {
        // 周三上午 1-4 节全是 C，课间也保持整段亮
        Timetable week = week(
                course(3, 1, 2, "C"),
                course(3, 3, 4, "C"));
        ScheduleHighlight.Segment segment = at(week, "2026-12-09T10:10");

        assertNotNull(segment);
        assertEquals(1, segment.from);
        assertEquals(4, segment.to);
        assertEquals(2, segment.courses.size());
    }

    @Test
    public void highlightsOnlyFirstSegmentOfAfternoon() {
        // 下午 5-6 一门、7-8 另一门，只亮 5-6
        Timetable week = week(
                course(3, 1, 2, "A"),
                course(3, 5, 6, "D"),
                course(3, 7, 8, "E"));
        ScheduleHighlight.Segment segment = at(week, "2026-12-09T13:00");

        assertNotNull(segment);
        assertEquals(5, segment.from);
        assertEquals(6, segment.to);
        assertEquals("D", segment.courseName);
    }

    @Test
    public void fallsBackToNextDayAfterTodayFinished() {
        // 周三 21:00 当天课全上完，亮周四上午第一段
        Timetable week = week(
                course(3, 1, 2, "A"),
                course(4, 1, 2, "B"));
        ScheduleHighlight.Segment segment = at(week, "2026-12-09T21:00");

        assertNotNull(segment);
        assertEquals(4, segment.weekday);
        assertEquals(1, segment.from);
        assertEquals(2, segment.to);
        assertEquals("B", segment.courseName);
    }

    @Test
    public void keepsWholeFourPeriodSegmentOnNextDay() {
        // 周四上午 1-4 节全是 C，周三 21:00 应亮整段
        Timetable week = week(
                course(4, 1, 2, "C"),
                course(4, 3, 4, "C"));
        ScheduleHighlight.Segment segment = at(week, "2026-12-09T21:00");

        assertNotNull(segment);
        assertEquals(4, segment.weekday);
        assertEquals(1, segment.from);
        assertEquals(4, segment.to);
    }

    @Test
    public void skipsEmptyMorningOnNextDay() {
        // 周四下午有课、上午无课，周三 21:00 亮周四下午第一段
        Timetable week = week(
                course(4, 5, 6, "D"),
                course(4, 7, 8, "E"));
        ScheduleHighlight.Segment segment = at(week, "2026-12-09T21:00");

        assertNotNull(segment);
        assertEquals(4, segment.weekday);
        assertEquals(5, segment.from);
        assertEquals(6, segment.to);
        assertEquals("D", segment.courseName);
    }

    @Test
    public void nextWeekViewHighlightsMondayFirstSegment() {
        // 周五课全上完、周末无课；视图切到下周时亮下周一上午第一段
        Timetable nextWeek = week(
                course(1, 1, 2, "A"),
                course(3, 1, 4, "B"));
        ScheduleHighlight.Segment segment = ScheduleHighlight.highlightedSegment(
                nextWeek,
                LocalDate.of(2026, 12, 14),
                LocalDateTime.parse("2026-12-11T18:00"));

        assertNotNull(segment);
        assertEquals(1, segment.weekday);
        assertEquals(1, segment.from);
        assertEquals(2, segment.to);
        assertEquals("A", segment.courseName);
    }

    @Test
    public void emptyWeekHasNoSegment() {
        Timetable empty = week();
        assertNull(at(empty, "2026-12-09T10:00"));
    }

    @Test
    public void splitsWhenCourseChanges() {
        Timetable week = week(
                course(3, 1, 2, "A"),
                course(3, 3, 4, "B"));
        List<ScheduleHighlight.Segment> segments = ScheduleHighlight.segments(week);

        assertEquals(2, segments.size());
        assertEquals("A", segments.get(0).courseName);
        assertEquals("B", segments.get(1).courseName);
    }

    @Test
    public void splitsAcrossHalfDay() {
        // 上午和下午即使同名也不能连成一段
        Timetable week = week(
                course(3, 1, 2, "A"),
                course(3, 5, 6, "A"));
        List<ScheduleHighlight.Segment> segments = ScheduleHighlight.segments(week);

        assertEquals(2, segments.size());
    }

    @Test
    public void splitsWhenPeriodsAreNotContinuous() {
        // 中间空一节，不算连续
        Timetable week = week(
                course(3, 1, 2, "A"),
                course(3, 4, 5, "A"));
        List<ScheduleHighlight.Segment> segments = ScheduleHighlight.segments(week);

        assertEquals(2, segments.size());
    }

    @Test
    public void doesNotMergeBlankCourseNames() {
        Timetable week = week(
                course(3, 1, 2, ""),
                course(3, 3, 4, ""));
        List<ScheduleHighlight.Segment> segments = ScheduleHighlight.segments(week);

        assertEquals(2, segments.size());
    }

    @Test
    public void ignoresCourseWithoutValidPeriods() {
        Course invalid = course(3, -1, -1, "A");
        Timetable week = week(invalid, course(3, 3, 4, "B"));
        List<ScheduleHighlight.Segment> segments = ScheduleHighlight.segments(week);

        assertEquals(1, segments.size());
        assertEquals("B", segments.get(0).courseName);
    }

    @Test
    public void pastWeekHasNoSegment() {
        Timetable week = week(course(3, 1, 2, "A"));
        ScheduleHighlight.Segment segment = ScheduleHighlight.highlightedSegment(
                week, WEEK_START, LocalDateTime.parse("2026-12-21T10:00"));

        assertNull(segment);
    }

    @Test
    public void segmentContainsOnlyItsOwnCourses() {
        Course first = course(3, 1, 2, "C");
        Course second = course(3, 3, 4, "C");
        Course other = course(3, 5, 6, "D");
        Timetable week = week(first, second, other);

        ScheduleHighlight.Segment segment = ScheduleHighlight.highlightedSegment(
                week, WEEK_START, LocalDateTime.parse("2026-12-09T08:40"));

        assertNotNull(segment);
        assertTrue(segment.contains(first));
        assertTrue(segment.contains(second));
        assertTrue(!segment.contains(other));
    }

    private static ScheduleHighlight.Segment at(Timetable timetable, String now) {
        return ScheduleHighlight.highlightedSegment(
                timetable, WEEK_START, LocalDateTime.parse(now));
    }

    private static Timetable week(Course... courses) {
        Timetable timetable = new Timetable();
        Collections.addAll(timetable.items, courses);
        return timetable;
    }

    private static Course course(int weekday, int from, int to, String name) {
        Course course = new Course();
        course.weekday = weekday;
        course.from = from;
        course.to = to;
        course.courseName = name;
        course.periodText = "第" + from + "-" + to + "节";
        return course;
    }
}
