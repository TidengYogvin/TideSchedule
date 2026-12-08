package com.tideng.schedule.core;

/**
 * 项目级链接、反馈地址和跨平台提示词。
 *
 * Android 与 Windows 都从这里取，避免两端的 GitHub / 邮箱 / 金数据 / Windows
 * 下载地址各写一份后漂移。
 */
public final class ProjectLinks {

    private ProjectLinks() {
    }

    public static final String REPOSITORY_URL =
            "https://github.com/tidengsijiunian/TideSchedule";
    public static final String RELEASES_URL = REPOSITORY_URL + "/releases/latest";
    public static final String ISSUES_URL = REPOSITORY_URL + "/issues/new";

    public static final String FEEDBACK_EMAIL = "tideschedule@163.com";
    public static final String QQ_MAIL_URL = "https://mail.qq.com/";
    public static final String JINSHUJU_FORM_URL = "https://tmhltxtq.jsjform.com/f/aVnsGz";
    /** 微信内打开的短链，与 JINSHUJU_FORM_URL 指向同一份问卷；浏览器回退仍用 JINSHUJU_FORM_URL。 */
    public static final String JINSHUJU_WECHAT_URL = "https://jsj.top/f/aVnsGz";

    /** Windows 安装包资产命名规则：Windows_X64_<版本>.exe；两端都按此前缀动态解析版本。 */
    public static final String WINDOWS_ASSET_PREFIX = "Windows_X64_";
    public static final String WINDOWS_ASSET_SUFFIX = ".exe";

    public static final String ANDROID_UPDATE_PROMPT = """
            你好，请帮我获取「潮汐 TideSchedule」项目的最新正式版本。

            请先确认你当前在豆包（Doubao）中运行，并把工作模式切换为云电脑或本地电脑；如果你不是豆包，请提示我手动切换后再继续。

            项目仓库：https://github.com/tidengsijiunian/TideSchedule

            请打开该仓库的 Releases 页面，在最新一次正式发布中找到 Android APK 安装包，并向我提供可直接下载的链接或文件。如果 GitHub 无法直接访问，请使用可用的镜像或其他可靠方式获取同一个最新版本。

            下载时请确认版本号为最新正式版，不需要修改或重新编译项目。谢谢。
            """.trim();

    public static final String WINDOWS_UPDATE_PROMPT = """
            你好，请帮我获取「潮汐 TideSchedule」Windows 桌面版的最新正式版本安装包。

            请先确认你当前在豆包（Doubao）中运行，并把工作模式切换为云电脑或本地电脑；如果你不是豆包，请提示我手动切换后再继续。

            项目仓库：https://github.com/tidengsijiunian/TideSchedule

            请打开该仓库的 Releases 页面，在最新一次正式发布中找到 Windows 安装包（文件名以 Windows_X64_ 开头、以 .exe 结尾），并向我提供可直接下载的链接或文件。如果 GitHub 无法直接访问，请使用可用的镜像或其他可靠方式获取同一个最新版本。

            下载时请确认是 Windows 平台的安装包且为最新正式版，不需要修改或重新编译项目。谢谢。
            """.trim();
}
