<p align="center">
  <img src="../design/app-icon.jpg" width="160" alt="潮汐 TideSchedule 图标">
</p>

<h1 align="center">潮汐 TideSchedule</h1>

<p align="center">湖北国土资源职业学院 · 安卓课表 App</p>

<p align="center">
  <a href="https://github.com/tidengsijiunian/TideSchedule/releases/latest">下载 APK</a>
</p>

## 简介

潮汐是一个轻量的安卓课表 App，面向湖北国土资源职业学院学生。它通过学校 AIC 智能校园系统登录，抓取并解析课表，在本地缓存后用 Compose 界面展示。

- 中文名：潮汐
- 英文名：TideSchedule
- 当前版本：**1.3.3**（versionCode 13003）

## 功能

- 学号 / 密码 / 手动验证码登录，不保存密码。
- 登录页提示：首次登录必须确认学校 AIC 服务器已开启；服务器关闭时请等学校开启，登录成功并缓存课表后，日常查看课表无需 AIC 在线。
- 本地账号：登录成功后记住学号，下次可以直接在登录页选择账号；支持备注、账号管理和切换账号。
- 每个账号的课表缓存分开保存，切换账号不会串课表。
- 抓取当周课表，本地缓存；杀掉进程重开仍能看到课表。
- 周次切换：默认显示学校当前周，可切到其他周，按周缓存。进入课表后会在后台静默补齐整个学期：先补前一周、后一周，再补之后所有周，最后补之前所有周；已缓存的周不重复请求。
- 课表网格按 1-2 / 3-4 / 5-6 / 7-8 / 9-10 节次格排版；两节课程（1-2、3-4、5-6、7-8、9-10）占一个节次格，四节课程（1-4、5-8）跨两个相邻节次格。
- 2 列 / 5 列 / 7 列切换：周次卡片内有一个可点击、可拖动的胶囊开关，指示块弹簧滑动并带轻微回弹，没有底部阴影；2 列保留老师与完整教室信息；5 列严格五等分，课程块显示课名、老师、四位教室号；7 列严格七等分，一次显示周一到周日。
- 主题选择也是胶囊式：浅色 / 深色 / 跟随系统三段，可点击或拖动切换。
- 5 列字号 13/11/10sp，7 列字号 12/11/10sp；7 列教室号只显示数字，不再显示「室」以节省宽度。
- 周六、周日也会显示日期，不再留空。
- 课程块不显示「第 X-X 节」，节次只在底部详情和「今天」概览中显示。
- 课程块直接显示老师与完整教室：四节课程块的楼栋、教室号、教室备注分三行，教室号不会被截掉；两节课程块也会显示一行紧凑教室信息，教室号优先。
- 课表底部提供课表概览：课程数、上课天数，并按课表日期区分「本周 / 下周 / 已结束」。第 14 周是下周时，会明确说明今天是第 13 周的周日，不会把下周课表误报成「今天没有课」。
- 课程详情：课程名、节次、教室、校区、老师、日期。
- 作息时间表：设置 → 学校，或课表右上角时钟图标直接打开。
- 浅色 / 深色 / 跟随系统主题，默认跟随系统；切换时颜色平滑过渡。
- 设置里可以反馈 Bug、建议或新功能：支持在 GitHub 提 Issue；邮件反馈可以复制 `tideschedule@163.com`，或直接打开网页版 QQ 邮箱；也可以在反馈页点「金数据问卷」，不用邮箱或 GitHub，微信里两步填完，版本和机型会自动带上。
- 液态玻璃开关，默认开启；关闭后回退为实色界面。
- 设置页支持清除当前账号的课表缓存、退出登录。
- 检查更新：底部面板可以在 Android / Windows 之间切换，分别提供安装包下载和豆包提示词。
- 关于页：版本信息、GitHub 链接、Windows 安装包入口和隐私说明。

## 更新与下载

在「设置 → 检查更新」里先选择平台：

1. **Android**：网络顺畅时，直接前往 GitHub 下载最新 APK；打不开 GitHub 时复制豆包提示词，提示词里只有仓库地址，不带学号、密码或课表。
2. **Windows**：从 Releases 下载最新的 Windows 安装包（文件名以 `Windows_X64_` 开头），或在 GitHub 打不开时复制 Windows 专用豆包提示词。Windows 版与 Android 版使用独立版本号，账号和课表不跨平台同步。

Windows 安装包和 Android APK 在同一个 GitHub Releases 发布页。

## 技术栈

- Kotlin + Jetpack Compose + Material 3，单 Activity。
- 共享 core（`../shared/src/main/java/com/tideng/schedule/core/`）为纯 Java 17 学校协议层，只依赖 JDK；Android 和 Windows 共用。仓库链接、Windows 下载地址、豆包提示词、作息时间表和反馈术语也在 shared 中统一维护。
- 网络：`HttpURLConnection`，不引第三方网络库。
- 加密：`javax.crypto`，RSA 1024 / PKCS#1 v1.5。
- JSON：Android 自带 `org.json`，仅在 app 层使用。
- 本地存储：`SharedPreferences` + 应用内部文件，不引 Room。
- 界面玻璃与动效为项目内 Compose 实现；参考了 Kyant0/Backdrop 与 skydoves/Cloudy 的思路，但因两者发布包使用 Kotlin 2.4 metadata，当前项目 Kotlin 2.2.10 无法直接消费，暂不引入二进制依赖。

## 构建

环境要求：

- JDK 21
- Android SDK 36
- Gradle Wrapper 9.6.0（仓库已包含）

```bash
git clone https://github.com/tidengsijiunian/TideSchedule.git
cd TideSchedule/Android

# 创建 local.properties，写入自己的 SDK 路径
# sdk.dir=D:\\Android\\Sdk

./gradlew assembleDebug
# 产出：app/build/outputs/apk/debug/app-debug.apk

./gradlew assembleRelease
# 产出：app/build/outputs/apk/release/app-release.apk
```

Release 签名通过 `local.properties` 中的 `TIDE_STORE_FILE`、`TIDE_STORE_PASSWORD`、`TIDE_KEY_ALIAS`、`TIDE_KEY_PASSWORD` 配置。keystore、密码和 `local.properties` 都不进版本库。

## 隐私与安全

- 不保存密码。
- 本机保存学号、备注、登录会话和课表缓存；学号在界面上打码显示。
- 金数据问卷只自动附带 App 版本、Android 版本和机型，不包含学号、密码或课表内容。
- 可以在账号管理里移除账号及其课表缓存，也可以单独清除当前账号的课表缓存。
- 所有请求走 https；App 禁止明文流量。
- 不包含验证码自动识别、批量登录或绕过学校限制的功能。

## 已知限制

- Windows 桌面版已提供：登录、7 列整周课表、本地缓存、反馈、关于、检查更新和作息时间表。iOS 暂时无法上线。
- 仅适配湖北国土资源职业学院 AIC 学生端。
- 验证码需要手动输入。
- 一期不做学期切换、上课提醒、桌面小组件和网页端。
- 检查更新依赖 GitHub API；网络不通时请使用豆包提示词方式。

## 免责声明

本项目是个人学习项目，与湖北国土资源职业学院及 AIC 系统官方无关。请遵守学校相关规定，仅使用本人账号，不要用于批量操作或绕过学校限制。使用本项目产生的风险由使用者自行承担。

## 许可证

本仓库暂未添加开源许可证；如需复用代码，请先联系作者。
