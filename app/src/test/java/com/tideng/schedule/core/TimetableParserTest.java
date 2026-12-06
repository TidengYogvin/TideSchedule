package com.tideng.schedule.core;

import com.tideng.schedule.core.model.Course;
import com.tideng.schedule.core.model.Timetable;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 用第 14 周的样本页做离线回归。
 *
 * 注意：样本里的课是按「一格一门课」摆的；周五 1-2 和 3-4 分别放在
 * 两个「上午」行里，这也是 8 条课能对上的前提。
 */
public class TimetableParserTest {

    @Test
    public void parsesWeek14Sample() {
        TimetablePage page = TimetableParser.parsePage(samplePage("__doPostBack('ddl_周数','')"));
        Timetable tt = page.timetable;

        assertEquals("14", tt.week);
        assertEquals("2026-2027学年第一学期", tt.term);
        assertEquals(8, tt.items.size());
        assertEquals(3, tt.weekOptions.size());
        assertEquals(1, tt.termOptions.size());

        assertCourse(tt, 1, "第1-4节", "直播销售");
        assertCourse(tt, 2, "第1-4节", "直播销售");
        assertCourse(tt, 2, "第5-8节", "零售基础");
        assertCourse(tt, 2, "第9-10节", "形势与政策");
        assertCourse(tt, 3, "第1-4节", "直播销售");
        assertCourse(tt, 4, "第1-4节", "商务沟通");
        assertCourse(tt, 5, "第1-2节", "财税基础");
        assertCourse(tt, 5, "第3-4节", "创新创业教育基础");
    }

    @Test
    public void parsesFormStateAndBuildsPostBody() {
        TimetablePage page = TimetableParser.parsePage(samplePage("__doPostBack('ddl_周数','')"));

        assertNotNull(page);
        assertNotNull(page.timetable);
        assertEquals("ddl_周数", page.weekSelectName);
        assertEquals("14", page.weekSelectedValue);
        assertEquals("ddl_学年学期", page.termSelectName);
        assertEquals("2026-2027-1", page.termSelectedValue);
        assertTrue(page.weekUsesDoPostBack);
        assertTrue(page.formAction.endsWith("/xsgl/xs/index/kcb2.aspx"));
        assertEquals("VS1", page.formFields.get("__VIEWSTATE"));
        assertEquals("VG1", page.formFields.get("__VIEWSTATEGENERATOR"));
        assertEquals("EV1", page.formFields.get("__EVENTVALIDATION"));
        assertFalse(page.formFields.containsKey("Button1"));
        assertFalse(page.formFields.containsKey("Button8"));

        String body = page.formBody("15");
        assertTrue(body.contains("__VIEWSTATE=VS1"));
        assertTrue(body.contains("__EVENTTARGET=ddl_%E5%91%A8%E6%95%B0"));
        assertTrue(body.contains("ddl_%E5%91%A8%E6%95%B0=15"));
        assertTrue(body.contains("ddl_%E5%AD%A6%E5%B9%B4%E5%AD%A6%E6%9C%9F=2026-2027-1"));
    }

    @Test
    public void plainFormSubmitDoesNotForceEventTarget() {
        TimetablePage page = TimetableParser.parsePage(samplePage("this.form.submit();"));
        assertFalse(page.weekUsesDoPostBack);

        String body = page.formBody("15");
        assertFalse(body.contains("__EVENTTARGET="));
        assertTrue(body.contains("ddl_%E5%91%A8%E6%95%B0=15"));
    }

    private static void assertCourse(Timetable tt, int weekday, String period, String name) {
        List<Course> list = tt.of(weekday);
        for (Course c : list) {
            if (period.equals(c.periodText) && name.equals(c.courseName)) return;
        }
        throw new AssertionError("找不到课程：周" + weekday + " " + period + " " + name);
    }

    private static String samplePage(String weekOnChange) {
        return "<html><body><form action=\"kcb2.aspx\" method=\"post\">"
                + "<input type=\"hidden\" name=\"__VIEWSTATE\" value=\"VS1\" />"
                + "<input type=\"hidden\" name=\"__VIEWSTATEGENERATOR\" value=\"VG1\" />"
                + "<input type=\"hidden\" name=\"__EVENTVALIDATION\" value=\"EV1\" />"
                + "<select name=\"ddl_学年学期\" onchange=\"__doPostBack('ddl_学年学期','')\">"
                + "<option value=\"2026-2027-1\" selected=\"selected\">2026-2027学年第一学期</option>"
                + "</select>"
                + "<select name=\"ddl_周数\" onchange=\"" + weekOnChange + "\">"
                + "<option value=\"13\">13</option>"
                + "<option value=\"14\" selected=\"selected\">14</option>"
                + "<option value=\"15\">15</option>"
                + "</select>"
                + "<table id=\"simple-table\">"
                + "<tr>"
                + header("Button1", "时段")
                + header("Button2", "星期一")
                + header("Button3", "星期二")
                + header("Button4", "星期三")
                + header("Button5", "星期四")
                + header("Button6", "星期五")
                + header("Button7", "星期六")
                + header("Button8", "星期日")
                + "</tr>"
                + row("上午",
                        cell("直播销售", "1-4", "2026-12-07", "示例教师", "1号教学楼1405室"),
                        cell("直播销售", "1-4", "2026-12-08", "示例教师", "1号教学楼1405室"),
                        cell("直播销售", "1-4", "2026-12-09", "示例教师", "1号教学楼1405室"),
                        cell("商务沟通", "1-4", "2026-12-10", "示例教师", "1号教学楼1302室"),
                        cell("财税基础", "1-2", "2026-12-11", "示例教师", "1号教学楼1201室"),
                        empty(), empty())
                + row("上午",
                        empty(),
                        cell("零售基础", "5-8", "2026-12-08", "示例教师", "1号教学楼1406室"),
                        empty(), empty(),
                        cell("创新创业教育基础", "3-4", "2026-12-11", "示例教师", "1号教学楼1202室"),
                        empty(), empty())
                + row("下午",
                        empty(),
                        cell("形势与政策", "9-10", "2026-12-08", "示例教师", "1号教学楼1101室"),
                        empty(), empty(), empty(), empty(), empty())
                + row("晚上",
                        empty(), empty(), empty(), empty(), empty(), empty(), empty())
                + "</table></form></body></html>";
    }

    private static String header(String name, String value) {
        return "<th><input type=\"submit\" name=\"" + name + "\" value=\"" + value + "\" /></th>";
    }

    private static String row(String label, String... cells) {
        StringBuilder sb = new StringBuilder("<tr><td>").append(label).append("</td>");
        for (String c : cells) sb.append(c);
        return sb.append("</tr>").toString();
    }

    private static String empty() {
        return "<td></td>";
    }

    private static String cell(String name, String period, String date, String teacher, String room) {
        return "<td>校区:汉南校区,课室:" + room
                + "<br/>上课日期:" + date + ",时段:第" + period + "节"
                + "<br/>任课教师:" + teacher + ",卡号:00000000"
                + "<br/>课程:" + name + "</td>";
    }
}
