package com.tideng.schedule.core;

import com.tideng.schedule.core.model.Course;
import com.tideng.schedule.core.model.Timetable;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 课表页 HTML → Timetable。
 *
 * 这个页面的坑不少，写在这儿免得以后忘：
 *   · 表头「星期几」不在文字里，在 <input type="submit" value="星期一"> 的 value 属性上
 *   · 前两行的大标签都叫「上午」，得靠节次区分，不能拿行号当参考
 *   · 一格里的内容是 <br/> 分隔的纯文本：校区/课室/上课日期/时段/任课教师/卡号/课程
 *   · 空格子是空的 <td></td>
 */
public final class TimetableParser {

    private static final Pattern P_TABLE =
            Pattern.compile("<table[^>]*id=\"simple-table\"[^>]*>([\\s\\S]*?)</table>", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_INPUT_VALUE =
            Pattern.compile("<input[^>]*value=\"([^\"]*)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_TH =
            Pattern.compile("<th[^>]*>([\\s\\S]*?)</th>", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_TR =
            Pattern.compile("<tr[^>]*>([\\s\\S]*?)</tr>", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_TD =
            Pattern.compile("<td[^>]*>([\\s\\S]*?)</td>", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_BR = Pattern.compile("<br\\s*/?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern P_PERIOD =
            Pattern.compile("第\\s*(\\d+)\\s*(?:-\\s*(\\d+))?\\s*节");
    private static final Pattern P_TERM =
            Pattern.compile("<option[^>]*selected[^>]*>([^<]*(?:学年|学期)[^<]*)</option>", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_WEEK =
            Pattern.compile("<select[^>]*ddl_周数[\\s\\S]{0,800}?<option[^>]*selected[^>]*>\\s*(\\d+)\\s*</option>",
                    Pattern.CASE_INSENSITIVE);
    private static final Pattern P_FORM =
            Pattern.compile("<form\\b([^>]*)>([\\s\\S]*?)</form>", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_INPUT =
            Pattern.compile("<input\\b([^>]*)>", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_SELECT =
            Pattern.compile("<select\\b([^>]*)>([\\s\\S]*?)</select>", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_OPTION =
            Pattern.compile("<option\\b([^>]*)>([\\s\\S]*?)</option>", Pattern.CASE_INSENSITIVE);

    private TimetableParser() {
    }

    /** 解析整页 HTML；找不到表就抛 IllegalArgumentException */
    public static Timetable parse(String html) {
        if (html == null) throw new IllegalArgumentException("课表页是空的");

        Matcher mt = P_TABLE.matcher(html);
        if (!mt.find()) throw new IllegalArgumentException("页面里没有 id=simple-table 的课表，可能没登录成功");

        String table = mt.group(1);
        Timetable tt = new Timetable();

        // 学年学期、周数：抓不到就算了，不耽误课表
        Matcher mTerm = P_TERM.matcher(html);
        if (mTerm.find()) tt.term = unescape(mTerm.group(1)).trim();
        Matcher mWeek = P_WEEK.matcher(html);
        if (mWeek.find()) tt.week = mWeek.group(1).trim();

        // 表头：优先 input 的 value，退回文字
        Matcher mTh = P_TH.matcher(table);
        int col = 0;
        while (mTh.find()) {
            String cell = mTh.group(1);
            String name;
            Matcher mv = P_INPUT_VALUE.matcher(cell);
            if (mv.find()) {
                name = unescape(mv.group(1)).trim();
            } else {
                name = textOf(cell);
            }
            tt.headers.add(name);
            col++;
        }
        if (col == 0) throw new IllegalArgumentException("课表页没有表头，结构对不上");

        // 行：跳过第一行（表头已在 th 里），剩下的是上午/上午/下午/晚上
        Matcher mTr = P_TR.matcher(table);
        int rowIdx = 0;
        int weekdayCol = -1;
        int labelCol = -1;
        while (mTr.find()) {
            String row = mTr.group(1);
            Matcher mTd = P_TD.matcher(row);
            List<String> cells = new ArrayList<>();
            while (mTd.find()) cells.add(mTd.group(1));
            if (cells.isEmpty()) continue;   // 表头那行是 th，没有 td

            if (weekdayCol < 0) {
                // 根据表头算出各列的角色：第一列是「时段」，后面是周一…周日
                labelCol = 0;
                weekdayCol = 1;
            }
            if (cells.size() <= weekdayCol) continue;

            String label = textOf(cells.get(labelCol));
            for (int c = weekdayCol; c < cells.size(); c++) {
                String raw = cells.get(c);
                if (raw == null || raw.trim().isEmpty()) continue;
                Course course = parseCell(raw, label, rowIdx);
                if (course == null) continue;
                course.weekday = c - weekdayCol + 1;   // 1=周一
                tt.items.add(course);
            }
            rowIdx++;
        }
        return tt;
    }

    /**
     * 解析整页，连带表单状态；切周要用。
     * 找不到 form 也不影响看课表，只是切周会失败。
     */
    public static TimetablePage parsePage(String html) {
        Timetable tt = parse(html);
        TimetablePage page = new TimetablePage();
        page.html = html;
        page.timetable = tt;
        page.url = AicClient.KB_URL;
        page.formAction = AicClient.KB_URL;
        page.weekSelectedValue = tt.week == null ? "" : tt.week;

        Matcher mf = P_FORM.matcher(html);
        String formAttrs = null;
        String formBody = null;
        while (mf.find()) {
            if (formBody == null) {
                formAttrs = mf.group(1);
                formBody = mf.group(2);
            }
            if (mf.group(2).contains("ddl_周数") || mf.group(2).contains("simple-table")) {
                formAttrs = mf.group(1);
                formBody = mf.group(2);
                break;
            }
        }
        if (formBody == null) return page;

        String action = attr(formAttrs, "action");
        if (action != null && !action.isEmpty() && !action.startsWith("#")
                && !action.toLowerCase().startsWith("javascript:")) {
            page.formAction = resolve(AicClient.KB_URL, action);
        }

        Matcher mi = P_INPUT.matcher(formBody);
        while (mi.find()) {
            String attrs = mi.group(1);
            String type = attr(attrs, "type");
            if (type == null || type.isEmpty()) type = "text";
            type = type.toLowerCase();
            if (type.equals("submit") || type.equals("button") || type.equals("image")
                    || type.equals("reset") || type.equals("file")) continue;
            if (hasAttr(attrs, "disabled")) continue;
            String name = attr(attrs, "name");
            if (name == null || name.isEmpty()) continue;
            if ((type.equals("checkbox") || type.equals("radio")) && !hasAttr(attrs, "checked")) continue;
            String value = attr(attrs, "value");
            if (value == null) value = (type.equals("checkbox") || type.equals("radio")) ? "on" : "";
            page.formFields.put(name, value);
        }

        Matcher ms = P_SELECT.matcher(formBody);
        while (ms.find()) {
            String attrs = ms.group(1);
            if (hasAttr(attrs, "disabled")) continue;
            String name = attr(attrs, "name");
            if (name == null || name.isEmpty()) continue;

            String selectedValue = null;
            List<Timetable.Option> options = new ArrayList<>();
            Matcher mo = P_OPTION.matcher(ms.group(2));
            while (mo.find()) {
                String oattrs = mo.group(1);
                String label = textOf(mo.group(2));
                String value = attr(oattrs, "value");
                if (value == null) value = label;
                options.add(new Timetable.Option(value, label));
                if (selectedValue == null && hasAttr(oattrs, "selected")) {
                    selectedValue = value;
                }
            }
            if (selectedValue == null && !options.isEmpty()) selectedValue = options.get(0).value;
            page.formFields.put(name, selectedValue == null ? "" : selectedValue);

            if (isWeekSelect(name)) {
                page.weekSelectName = name;
                page.weekSelectedValue = selectedValue == null ? "" : selectedValue;
                page.weekUsesDoPostBack = !isPlainFormSubmit(attr(attrs, "onchange"));
                tt.weekOptions.clear();
                tt.weekOptions.addAll(options);
            } else if (isTermSelect(name)) {
                page.termSelectName = name;
                page.termSelectedValue = selectedValue == null ? "" : selectedValue;
                tt.termOptions.clear();
                tt.termOptions.addAll(options);
                for (Timetable.Option o : options) {
                    if (o.value.equals(selectedValue)) {
                        tt.term = o.label;
                        break;
                    }
                }
            }
        }

        if (!page.weekSelectedValue.isEmpty()) tt.week = page.weekSelectedValue;
        return page;
    }

    private static boolean isWeekSelect(String name) {
        return name.contains("周") || name.toLowerCase().contains("week");
    }

    private static boolean isTermSelect(String name) {
        String lower = name.toLowerCase();
        return name.contains("学年") || name.contains("学期")
                || lower.contains("term") || lower.contains("xueqi");
    }

    /** onchange 里如果是 form.submit()，就不要硬塞 __EVENTTARGET */
    private static boolean isPlainFormSubmit(String onchange) {
        if (onchange == null || onchange.isEmpty()) return false;
        return onchange.contains("form.submit") || onchange.contains(".submit(");
    }

    static String attr(String attrs, String name) {
        Pattern p = Pattern.compile("(?i)(?:^|\\s)" + Pattern.quote(name)
                + "\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))");
        Matcher m = p.matcher(attrs == null ? "" : attrs);
        if (!m.find()) return null;
        String v = m.group(1) != null ? m.group(1) : (m.group(2) != null ? m.group(2) : m.group(3));
        return unescape(v).trim();
    }

    static boolean hasAttr(String attrs, String name) {
        Pattern p = Pattern.compile("(?i)(?:^|\\s)" + Pattern.quote(name) + "(?:\\s*=|\\s|/|$)");
        return p.matcher(attrs == null ? "" : attrs).find();
    }

    static String resolve(String base, String ref) {
        try {
            return new URL(new URL(base), ref).toString();
        } catch (Exception e) {
            return base;
        }
    }

    /**
     * 一个格子的原始 HTML → Course。
     * 例：「校区:汉南校区,课室:1号教学楼1405室(项目实训室)<br/>上课日期:2026-12-07,时段:第1-4节」
     */
    static Course parseCell(String raw, String label, int rowIdx) {
        String[] lines = P_BR.split(raw);
        Course c = new Course();
        c.periodLabel = label == null ? "" : label;
        c.rowIndex = rowIdx;
        boolean any = false;

        for (String line : lines) {
            String text = textOf(line);
            if (text.isEmpty()) continue;
            // 一行里可能有两段「,」隔开的 key:value
            for (String piece : text.split("[,，]")) {
                String p = piece.trim();
                if (p.isEmpty()) continue;
                int colon = p.indexOf(':');
                if (colon < 0) colon = p.indexOf('：');
                if (colon <= 0) continue;
                String key = p.substring(0, colon).trim();
                String value = p.substring(colon + 1).trim();
                if (value.isEmpty()) continue;
                any = true;
                switch (key) {
                    case "课程": c.courseName = value; break;
                    case "任课教师": c.teacher = value; break;
                    case "卡号": c.teacherNo = value; break;
                    case "课室": c.room = value; break;
                    case "校区": c.campus = value; break;
                    case "上课日期": c.date = value; break;
                    case "时段":
                        c.periodText = value;
                        Matcher m = P_PERIOD.matcher(value);
                        if (m.find()) {
                            c.from = Integer.parseInt(m.group(1));
                            c.to = m.group(2) == null ? c.from : Integer.parseInt(m.group(2));
                        }
                        break;
                    default: break;
                }
            }
        }
        if (!any || c.courseName == null) return null;
        return c;
    }

    /** 去掉标签、解实体、压空白 */
    static String textOf(String html) {
        if (html == null) return "";
        String t = P_TAG.matcher(html).replaceAll(" ");
        t = unescape(t);
        return t.replaceAll("\\s+", " ").trim();
    }

    static String unescape(String s) {
        if (s == null) return "";
        return s.replace("&nbsp;", " ")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&amp;", "&");
    }
}
