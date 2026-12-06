package com.tideng.schedule.core.model;

/**
 * 一节课。
 * 数据都是从学校课表页的格子文字里抠出来的，比如：
 * 「校区:汉南校区,课室:1号教学楼1405室(项目实训室)
 *   上课日期:2026-12-07,时段:第1-4节
 *   任课教师:示例教师,卡号:00000000
 *   课程:直播销售」
 */
public class Course {

    /** 星期几，1=周一 … 7=周日 */
    public int weekday;
    /** 格子在第几行：0/1=上午，2=下午，3=晚上 */
    public int rowIndex;
    /** 格子所在行的大标签，原样保留「上午 / 下午 / 晚上」 */
    public String periodLabel;
    /** 节次原文，如「第1-4节」 */
    public String periodText;
    /** 起始节、结束节，解析不出来时是 -1 */
    public int from = -1;
    public int to = -1;

    public String courseName;
    public String teacher;
    public String teacherNo;
    public String room;
    public String campus;
    /** 上课日期原文，如 2026-12-07 */
    public String date;

    public Course() {
    }

    /** 给界面用的一行简介：周二 第1-4节 直播销售 */
    public String brief() {
        StringBuilder sb = new StringBuilder();
        sb.append(weekdayName(weekday)).append(' ');
        if (periodText != null && !periodText.isEmpty()) {
            sb.append(periodText).append(' ');
        }
        sb.append(courseName == null ? "?" : courseName);
        return sb.toString();
    }

    public static String weekdayName(int w) {
        switch (w) {
            case 1: return "周一";
            case 2: return "周二";
            case 3: return "周三";
            case 4: return "周四";
            case 5: return "周五";
            case 6: return "周六";
            case 7: return "周日";
            default: return "周?";
        }
    }
}
