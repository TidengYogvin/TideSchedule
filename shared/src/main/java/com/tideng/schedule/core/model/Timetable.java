package com.tideng.schedule.core.model;

import java.util.ArrayList;
import java.util.List;

/**
 * 一周的课表。
 * headers 是表头原样（时段 / 星期一 … 星期日），items 是所有课。
 */
public class Timetable {

    public final List<String> headers = new ArrayList<>();
    public final List<Course> items = new ArrayList<>();
    /** 学年学期，如「2026-2027学年第一学期」，抓不到就是空 */
    public String term = "";
    /** 第几周，如「14」 */
    public String week = "";
    /** 课表页 ddl_周数 的全部选项；切周 UI 用 */
    public final List<Option> weekOptions = new ArrayList<>();
    /** 课表页 ddl_学年学期 的全部选项；一期只展示，不切学期 */
    public final List<Option> termOptions = new ArrayList<>();

    /** 下拉框的一个 option：value 交给学校，label 给人看 */
    public static class Option {
        public final String value;
        public final String label;

        public Option(String value, String label) {
            this.value = value == null ? "" : value;
            this.label = label == null ? "" : label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** 给界面显示的周次文案；label 没有「周」时补一个 */
    public String weekText() {
        if (week == null || week.isEmpty()) return "";
        for (Option o : weekOptions) {
            if (week.equals(o.value)) {
                String l = o.label.trim();
                if (l.isEmpty()) break;
                return l.contains("周") ? l : "第 " + l + " 周";
            }
        }
        return "第 " + week + " 周";
    }

    /** 某一列的课（weekday=1..7） */
    public List<Course> of(int weekday) {
        List<Course> out = new ArrayList<>();
        for (Course c : items) {
            if (c.weekday == weekday) out.add(c);
        }
        return out;
    }
}
