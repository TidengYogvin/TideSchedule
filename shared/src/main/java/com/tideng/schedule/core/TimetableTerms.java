package com.tideng.schedule.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** 反馈页使用的课表术语，和 docs/课表术语.md 保持同一套说法。 */
public final class TimetableTerms {

    private TimetableTerms() {
    }

    public static final class Term {
        public final String term;
        public final String description;

        public Term(String term, String description) {
            this.term = term;
            this.description = description;
        }
    }

    public static final List<Term> TERMS = Collections.unmodifiableList(Arrays.asList(
            new Term("课程块", "课表里有颜色的整个框"),
            new Term("课程信息", "框里的课名、老师、教室"),
            new Term("两节课程", "1-2、3-4 这种占一行的课"),
            new Term("四节课程", "1-4、5-8 这种跨两行的课"),
            new Term("节次格", "1-2、3-4 这样的一行"),
            new Term("空白格", "课表里没有课程的格子")
    ));
}
