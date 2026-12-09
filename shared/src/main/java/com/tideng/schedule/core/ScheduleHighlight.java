package com.tideng.schedule.core;

import com.tideng.schedule.core.model.Course;
import com.tideng.schedule.core.model.Timetable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 课表「整段高亮」的共享算法，Android 和 Windows 共用。
 *
 * <p>一段 = 同一天、同一半天（上午 1-4 节 / 下午 5-8 节 / 晚上 9-10 节）内，
 * 节次连续且课程名称相同的若干节。换课、换半天、中间空节都会切开。</p>
 *
 * <p>高亮规则：按真实日期时间往后找第一个「下课时间晚于现在」的段。
 * 正在上课的段自然命中；课间时上一段已经下课，会自动落到下一段。</p>
 */
public final class ScheduleHighlight {

    private ScheduleHighlight() {
    }

    /** 一段连续的同门课。 */
    public static final class Segment {
        public final int weekday;
        public final int from;
        public int to;
        public final String courseName;
        public final List<Course> courses;

        Segment(int weekday, Course first) {
            this.weekday = weekday;
            this.from = first.from;
            this.to = first.to;
            this.courseName = normalizeName(first.courseName);
            this.courses = new ArrayList<>();
            this.courses.add(first);
        }

        void extend(Course course) {
            if (course.to > to) to = course.to;
            courses.add(course);
        }

        /** 判断某个课程块是否属于这一段（按对象身份，不比较内容）。 */
        public boolean contains(Course course) {
            for (Course item : courses) {
                if (item == course) return true;
            }
            return false;
        }

        @Override
        public String toString() {
            return "Segment{weekday=" + weekday + ", " + from + "-" + to
                    + ", " + courseName + "}";
        }
    }

    /** 一天内的半天序号：0=上午(1-4)，1=下午(5-8)，2=晚上(9-10)。 */
    public static int halfDayOf(int period) {
        if (period < 1) return -1;
        return (period - 1) / 4;
    }

    /** 把一周课表切成段，按星期、起始节排序。节次无效的课程不参与分段。 */
    public static List<Segment> segments(Timetable timetable) {
        List<Segment> out = new ArrayList<>();
        if (timetable == null) return out;

        List<Course> valid = new ArrayList<>();
        for (Course course : timetable.items) {
            if (course == null) continue;
            if (course.weekday < 1 || course.weekday > 7) continue;
            if (course.from < 1 || course.from > 10) continue;
            if (course.to < course.from || course.to > 10) continue;
            valid.add(course);
        }
        valid.sort(Comparator
                .comparingInt((Course c) -> c.weekday)
                .thenComparingInt(c -> c.from)
                .thenComparingInt(c -> c.to));

        Segment current = null;
        for (Course course : valid) {
            if (current != null
                    && current.weekday == course.weekday
                    && halfDayOf(current.from) == halfDayOf(course.from)
                    && sameCourseName(current.courseName, course.courseName)
                    && course.from <= current.to + 1) {
                current.extend(course);
            } else {
                current = new Segment(course.weekday, course);
                out.add(current);
            }
        }
        return out;
    }

    /**
     * 返回当前应高亮的段；没有可亮的段（过去的一周、整周无课、缺少日期）时返回 {@code null}。
     *
     * @param weekStart 显示周的周一；为 {@code null} 时不做高亮
     * @param now       当前本地日期时间，用作息表里的真实上下课时刻比较
     */
    public static Segment highlightedSegment(Timetable timetable, LocalDate weekStart,
                                             LocalDateTime now) {
        if (timetable == null || weekStart == null || now == null) return null;
        if (weekStart.plusDays(6).isBefore(now.toLocalDate())) return null;

        Segment best = null;
        LocalDateTime bestStart = null;
        for (Segment segment : segments(timetable)) {
            LocalDate date = weekStart.plusDays(segment.weekday - 1L);
            LocalTime start = classStart(segment.from);
            LocalTime end = classEnd(segment.to);
            if (start == null || end == null) continue;

            LocalDateTime segmentEnd = LocalDateTime.of(date, end);
            if (!segmentEnd.isAfter(now)) continue;

            LocalDateTime segmentStart = LocalDateTime.of(date, start);
            if (best == null || segmentStart.isBefore(bestStart)) {
                best = segment;
                bestStart = segmentStart;
            }
        }
        return best;
    }

    /** 第 period 节的上课时间；找不到返回 null。 */
    public static LocalTime classStart(int period) {
        String[] range = classRange(period);
        return range == null ? null : LocalTime.parse(range[0]);
    }

    /** 第 period 节的下课时间；找不到返回 null。 */
    public static LocalTime classEnd(int period) {
        String[] range = classRange(period);
        return range == null ? null : LocalTime.parse(range[1]);
    }

    private static String[] classRange(int period) {
        if (period < 1) return null;
        int index = 0;
        for (SchoolSchedule.Row row : SchoolSchedule.ROWS) {
            if (row.kind != SchoolSchedule.Kind.CLASS) continue;
            index++;
            if (index != period) continue;
            String[] parts = row.time.split("–");
            if (parts.length != 2) return null;
            return new String[]{parts[0].trim(), parts[1].trim()};
        }
        return null;
    }

    private static String normalizeName(String name) {
        return name == null ? "" : name.trim();
    }

    private static boolean sameCourseName(String a, String b) {
        String left = normalizeName(a);
        String right = normalizeName(b);
        if (left.isEmpty() || right.isEmpty()) return false;
        return left.equals(right);
    }
}
