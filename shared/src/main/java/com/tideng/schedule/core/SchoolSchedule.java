package com.tideng.schedule.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** 学校作息时间表的唯一数据源，Android 和 Windows 共用。 */
public final class SchoolSchedule {

    private SchoolSchedule() {
    }

    public enum Kind {
        PREP,
        CLASS,
        BREAK,
        CURFEW
    }

    public static final class Row {
        public final String time;
        public final String label;
        public final Kind kind;

        public Row(String time, String label, Kind kind) {
            this.time = time;
            this.label = label;
            this.kind = kind;
        }
    }

    public static final List<Row> ROWS = Collections.unmodifiableList(Arrays.asList(
            new Row("08:20", "预备铃", Kind.PREP),
            new Row("08:30–09:15", "第一节课", Kind.CLASS),
            new Row("09:20–10:05", "第二节课", Kind.CLASS),
            new Row("10:05–10:25", "课间操", Kind.BREAK),
            new Row("10:25–11:10", "第三节课", Kind.CLASS),
            new Row("11:15–12:00", "第四节课", Kind.CLASS),
            new Row("13:50", "预备铃", Kind.PREP),
            new Row("14:00–14:45", "第五节课", Kind.CLASS),
            new Row("14:50–15:35", "第六节课", Kind.CLASS),
            new Row("15:45–16:30", "第七节课", Kind.CLASS),
            new Row("16:35–17:20", "第八节课", Kind.CLASS),
            new Row("19:00–19:45", "第九节课", Kind.CLASS),
            new Row("19:50–20:35", "第十节课", Kind.CLASS),
            new Row("22:00", "归寝时间", Kind.CURFEW)
    ));

    public static final String NOTE =
            "坐班人员上下班时间：上午 08:30–12:00，下午 14:00–17:00";
}
