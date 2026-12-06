package com.tideng.schedule.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * 最薄的一层 HTTP，只用 JDK 自带的东西，不引第三方库。
 *
 * 两件事必须自己干：
 *   1. 不自动跟随 302 —— 学校用 302 表达「成功去首页」「失败去登录页」「超时去 OutTime」，
 *      让它自己跳就把这些信息全吞了
 *   2. 手动收 Set-Cookie —— 整条链靠它串起来
 */
public class Http {

    public static final String UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/120.0 Safari/537.36";

    public static class Response {
        public int status;
        public String location = "";
        public String body = "";
        public byte[] bytes;

        public boolean isRedirect() {
            return status >= 300 && status < 400;
        }
    }

    public static Response get(String url, CookieJar jar, String referer) throws IOException {
        return send("GET", url, null, jar, referer, null);
    }

    public static Response postForm(String url, String formBody, CookieJar jar, String referer)
            throws IOException {
        return send("POST", url, formBody, jar, referer,
                "application/x-www-form-urlencoded");
    }

    /** 取二进制（验证码图） */
    public static byte[] getBytes(String url, CookieJar jar, String referer) throws IOException {
        Response r = send("GET", url, null, jar, referer, null);
        return r.bytes != null ? r.bytes : r.body.getBytes(StandardCharsets.ISO_8859_1);
    }

    private static Response send(String method, String url, String body, CookieJar jar,
                                 String referer, String contentType) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        try {
            conn.setRequestMethod(method);
            conn.setInstanceFollowRedirects(false);   // 301/302 自己判断，别让它跳
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(25000);
            conn.setRequestProperty("User-Agent", UA);
            conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
            conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9");
            if (referer != null && !referer.isEmpty()) {
                conn.setRequestProperty("Referer", referer);
            }
            if (jar != null && !jar.header().isEmpty()) {
                conn.setRequestProperty("Cookie", jar.header());
            }
            if (body != null) {
                byte[] raw = body.getBytes(StandardCharsets.UTF_8);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type",
                        contentType == null ? "application/x-www-form-urlencoded" : contentType);
                conn.setRequestProperty("Content-Length", String.valueOf(raw.length));
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(raw);
                }
            }

            Response r = new Response();
            r.status = conn.getResponseCode();
            r.location = conn.getHeaderField("Location") == null ? "" : conn.getHeaderField("Location");

            if (jar != null) {
                // HttpURLConnection 拿多条 Set-Cookie 只能走 headerFields
                for (java.util.Map.Entry<String, java.util.List<String>> e
                        : conn.getHeaderFields().entrySet()) {
                    if (e.getKey() != null && "Set-Cookie".equalsIgnoreCase(e.getKey())) {
                        jar.putAll(e.getValue());
                    }
                }
            }

            InputStream is = r.status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            if (is != null) {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
                is.close();
                r.bytes = bos.toByteArray();
                String ct = conn.getContentType();
                // 图片和解码不要混在一起，只有网页才当文本解
                boolean isImage = ct != null && ct.toLowerCase().startsWith("image/");
                r.body = isImage ? "" : new String(r.bytes, StandardCharsets.UTF_8);
            } else {
                r.bytes = new byte[0];
            }
            return r;
        } finally {
            conn.disconnect();
        }
    }
}
