package com.tideng.schedule.core;

import com.tideng.schedule.core.model.Timetable;

import java.io.IOException;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 学校 AIC 学生端的那套流程，全在这一个类里。
 *
 * 整条链路（都是实测出来的，别再瞎猜地址）：
 *   1. GET  https://aic.hbgt.com.cn/xsgl/xs/login/login.aspx   拿 __VIEWSTATE 和验证码图
 *   2. POST 同一个地址                                          学号/密码 RSA 加密后提交
 *        成功 → 302 到 /xsgl/xs/default/Default.aspx
 *        失败 → 200 原地，正文里有 <script>alert('验证码错误')</script>
 *   3. GET  /xsgl/xs/default/Default.aspx                       走一趟首页，把会话状态补齐
 *   4. GET  /xsgl/xs/index/kcb2.aspx                            课表页（注意是 index 目录下）
 *
 * 这一段是纯 Java，不碰安卓 API。
 */
public class AicClient {

    public static final String BASE = "https://aic.hbgt.com.cn";
    /** 真表单页；旧的 /xsgl/xs/login.aspx 会 302 到 OutTime，别往那发 */
    public static final String LOGIN_URL = BASE + "/xsgl/xs/login/login.aspx";
    /** 登录成功后落到这 */
    public static final String INDEX_URL = BASE + "/xsgl/xs/default/Default.aspx";
    /** 课表页真身 */
    public static final String KB_URL = BASE + "/xsgl/xs/index/kcb2.aspx";

    private static final Pattern P_VIEWSTATE =
            Pattern.compile("<input[^>]*name=\"__VIEWSTATE\"[^>]*value=\"([^\"]*)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_VIEWGEN =
            Pattern.compile("<input[^>]*name=\"__VIEWSTATEGENERATOR\"[^>]*value=\"([^\"]*)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_IMG_SRC =
            Pattern.compile("src=\"([^\"]*(?:validateCode|captcha|code)[^\"]*)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_B64_IMG =
            Pattern.compile("data:image/(?:png|jpeg|gif|jpg);base64,([A-Za-z0-9+/=]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_ALERT =
            Pattern.compile("alert\\(\\s*['\"]([^'\"]{1,60})['\"]\\s*\\)");

    /** 一次登录需要的现场：会话、隐藏字段、验证码图 */
    public static class LoginPage {
        public CookieJar jar = new CookieJar();
        public String viewState = "";
        public String viewStateGenerator = "";
        /** 直接能画的 data:image/... 串；拿不到就是空 */
        public String captchaDataUrl = "";
        /** 验证码图片地址（有些页面是 <img src>，不是 base64） */
        public String captchaUrl = "";
    }

    /** 登录结果 */
    public static class LoginResult {
        public boolean ok;
        public String message = "";
        public String location = "";
    }

    /** 会话过期；界面据此提示重新登录，不要当成解析失败 */
    public static class SessionExpiredException extends IOException {
        public SessionExpiredException(String message) {
            super(message);
        }
    }

    /** 第一步：打开登录页，把现场收好 */
    public LoginPage openLoginPage() throws IOException {
        LoginPage page = new LoginPage();
        Http.Response r = Http.get(LOGIN_URL, page.jar, null);
        String html = r.body;

        Matcher m = P_VIEWSTATE.matcher(html);
        if (m.find()) page.viewState = m.group(1);

        m = P_VIEWGEN.matcher(html);
        if (m.find()) page.viewStateGenerator = m.group(1);

        m = P_B64_IMG.matcher(html);
        if (m.find()) {
            page.captchaDataUrl = "data:image/png;base64," + m.group(1);
        } else {
            m = P_IMG_SRC.matcher(html);
            if (m.find()) page.captchaUrl = absolute(m.group(1));
        }
        return page;
    }

    /** 取验证码图（图片地址那种情况用），返回 PNG 字节 */
    public byte[] loadCaptchaImage(LoginPage page) throws IOException {
        if (page.captchaUrl == null || page.captchaUrl.isEmpty()) return null;
        return Http.getBytes(page.captchaUrl, page.jar, LOGIN_URL);
    }

    /**
     * 第二步：提交登录。
     * 字段照学校 clock() 那个脚本还原：
     *   学号明文留着（浏览器不清空）、HideUserName 存学号密文、密码栏被密文覆盖、
     *   真正被点的是 login_new（login_hide 带 disabled，浏览器根本不提交它）。
     */
    public LoginResult login(LoginPage page, String username, String password, String code)
            throws IOException {
        StringBuilder form = new StringBuilder();
        append(form, "__VIEWSTATE", page.viewState);
        append(form, "__VIEWSTATEGENERATOR", page.viewStateGenerator);
        append(form, "signupInputUserName", username);
        append(form, "HideUserName", RsaUtil.encrypt(username));
        append(form, "signupInputPassword", RsaUtil.encrypt(password));
        append(form, "loginCodeInput", code);
        append(form, "login_new", " 登　录");

        Http.Response r = Http.postForm(LOGIN_URL, form.toString(), page.jar, LOGIN_URL);

        LoginResult out = new LoginResult();
        out.location = r.location;

        if (r.isRedirect()) {
            // 302 到 login.aspx 才算被弹回；302 到别处（Default.aspx）是登录成功
            boolean backToLogin = r.location.toLowerCase().contains("login.aspx");
            out.ok = !backToLogin;
            if (!out.ok) out.message = "回到登录页了：" + r.location;
            return out;
        }

        // 200 原地：学校把话说在 alert 里
        Matcher m = P_ALERT.matcher(r.body);
        if (m.find()) {
            out.message = m.group(1).trim();
        } else {
            out.message = "学校没给提示，登录页原地返回";
        }
        out.ok = false;
        return out;
    }

    /** 第三步 + 第四步：抓课表页，连同表单状态（切周用） */
    public TimetablePage fetchTimetablePage(CookieJar jar) throws IOException {
        // 先走一趟首页，把会话状态补齐；跳着直接进里屋会被踢到 OutTime
        Http.Response home = Http.get(INDEX_URL, jar, null);
        if (home.isRedirect()) {
            throw new SessionExpiredException("登录已过期，请重新登录");
        }
        Http.Response r = Http.get(KB_URL, jar, INDEX_URL);
        r = followRedirects(jar, r, INDEX_URL);
        ensureTimetablePage(r);
        TimetablePage page = TimetableParser.parsePage(r.body);
        page.url = KB_URL;
        page.html = r.body;
        return page;
    }

    /** 抓课表 HTML（保留旧接口） */
    public String fetchTimetableHtml(CookieJar jar) throws IOException {
        return fetchTimetablePage(jar).html;
    }

    /** 切周：模拟 ddl_周数 的整页回发 */
    public TimetablePage switchWeek(CookieJar jar, TimetablePage page, String weekValue)
            throws IOException {
        if (page == null || page.timetable == null) {
            throw new IOException("课表页还没准备好，请先刷新课表");
        }
        if (weekValue == null || weekValue.isEmpty()) {
            throw new IOException("请选择周次");
        }
        String body = page.formBody(weekValue);
        Http.Response r = Http.postForm(page.formAction, body, jar, KB_URL);
        r = followRedirects(jar, r, KB_URL);
        ensureTimetablePage(r);
        TimetablePage next = TimetableParser.parsePage(r.body);
        next.url = KB_URL;
        next.html = r.body;
        return next;
    }

    private Http.Response followRedirects(CookieJar jar, Http.Response r, String referer)
            throws IOException {
        int hops = 0;
        while (r.isRedirect() && hops < 2) {
            String loc = r.location == null ? "" : r.location.toLowerCase();
            if (loc.contains("login.aspx") || loc.contains("outtime") || loc.isEmpty()) {
                throw new SessionExpiredException("登录已过期，请重新登录");
            }
            r = Http.get(resolveUrl(KB_URL, r.location), jar, referer);
            hops++;
        }
        if (r.isRedirect()) {
            throw new IOException("学校页面跳转次数太多，暂时打不开课表");
        }
        return r;
    }

    private void ensureTimetablePage(Http.Response r) throws IOException {
        if (r.body == null || !r.body.contains("simple-table")) {
            String lower = r.body == null ? "" : r.body.toLowerCase();
            if (lower.contains("outtime") || lower.contains("login timeout")
                    || (r.body != null && r.body.contains("登录超时"))) {
                throw new SessionExpiredException("登录已过期，请重新登录");
            }
            throw new IOException("课表页里没有 simple-table，可能没登录成功");
        }
    }

    private static String resolveUrl(String base, String ref) {
        try {
            return new URL(new URL(base), ref).toString();
        } catch (Exception e) {
            return base;
        }
    }

    /** 一步到位：开页 → 登录 → 抓课表 */
    public Timetable loginAndFetch(LoginPage page, String username, String password, String code)
            throws IOException {
        LoginResult lr = login(page, username, password, code);
        if (!lr.ok) {
            throw new IOException("登录没成功：" + lr.message);
        }
        return fetchTimetablePage(page.jar).timetable;
    }

    // ---------- 小工具 ----------

    private static void append(StringBuilder sb, String key, String value) {
        if (value == null) value = "";
        if (sb.length() > 0) sb.append('&');
        try {
            sb.append(java.net.URLEncoder.encode(key, "UTF-8"))
              .append('=')
              .append(java.net.URLEncoder.encode(value, "UTF-8"));
        } catch (java.io.UnsupportedEncodingException ignored) {
            // UTF-8 永远在，不会走到这儿
        }
    }

    private static String absolute(String src) {
        if (src.startsWith("http")) return src;
        if (src.startsWith("//")) return "https:" + src;
        if (src.startsWith("/")) return BASE + src;
        return BASE + "/xsgl/xs/login/" + src;
    }
}
