package com.tideng.schedule.core;

import com.tideng.schedule.core.model.Timetable;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 课表页的现场：表单隐藏字段、周次/学期下拉、postback 方式。
 *
 * 切周不能重新 GET，要按浏览器的整页回发重放一遍；每次回发后
 * __VIEWSTATE 会变，所以这一页的状态必须用响应里的新页面替换。
 */
public class TimetablePage {

    public String url = AicClient.KB_URL;
    public String formAction = AicClient.KB_URL;
    public String html = "";

    /** 浏览器会提交的非 submit 控件；submit 按钮（表头 Button1..8）不在这里 */
    public final Map<String, String> formFields = new LinkedHashMap<>();

    public String weekSelectName = "ddl_周数";
    public String weekSelectedValue = "";
    public String termSelectName = "ddl_学年学期";
    public String termSelectedValue = "";
    /** onchange 是 __doPostBack 还是 this.form.submit() */
    public boolean weekUsesDoPostBack = true;

    public Timetable timetable;

    /** 构造切周 POST body：改周次，其他字段保持当前页面状态 */
    public String formBody(String targetWeek) {
        Map<String, String> fields = new LinkedHashMap<>(formFields);
        if (weekUsesDoPostBack) {
            fields.put("__EVENTTARGET", weekSelectName);
            fields.put("__EVENTARGUMENT", "");
        }
        fields.put(weekSelectName, targetWeek == null ? "" : targetWeek);
        if (termSelectName != null && !termSelectName.isEmpty()) {
            fields.put(termSelectName, termSelectedValue == null ? "" : termSelectedValue);
        }

        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : fields.entrySet()) {
            String name = e.getKey();
            if (name == null || name.isEmpty()) continue;
            if (sb.length() > 0) sb.append('&');
            sb.append(enc(name)).append('=').append(enc(e.getValue()));
        }
        return sb.toString();
    }

    private static String enc(String s) {
        try {
            return URLEncoder.encode(s == null ? "" : s, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return s == null ? "" : s;
        }
    }
}
