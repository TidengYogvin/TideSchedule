package com.tideng.schedule.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 一个会话的 cookie 盒子。
 * 学校整条链路靠 ASP.NET_SessionId 串起来，取验证码、提交登录、抓课表必须同一个盒子，
 * 换盒子验证码就对不上了。
 */
public class CookieJar {

    private final Map<String, String> store = new HashMap<>();

    public void put(String setCookie) {
        if (setCookie == null) return;
        int semi = setCookie.indexOf(';');
        String pair = semi >= 0 ? setCookie.substring(0, semi) : setCookie;
        int eq = pair.indexOf('=');
        if (eq <= 0) return;
        store.put(pair.substring(0, eq).trim(), pair.substring(eq + 1).trim());
    }

    /** 从持久化里恢复单个 cookie；app 层存 SharedPreferences 时用 */
    public void put(String name, String value) {
        if (name == null || name.isEmpty()) return;
        store.put(name, value == null ? "" : value);
    }

    /** 导出快照，给 app 层做持久化；不要直接暴露内部 map */
    public Map<String, String> asMap() {
        return new HashMap<>(store);
    }

    public void putAll(List<String> setCookies) {
        if (setCookies == null) return;
        for (String s : setCookies) put(s);
    }

    public String header() {
        if (store.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : store.entrySet()) {
            if (sb.length() > 0) sb.append("; ");
            sb.append(e.getKey()).append('=').append(e.getValue());
        }
        return sb.toString();
    }

    public String get(String name) {
        return store.get(name);
    }

    public void clear() {
        store.clear();
    }
}
