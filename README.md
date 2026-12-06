<p align="center">
  <img src="design/app-icon.jpg" width="160" alt="潮汐 TideSchedule 图标">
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
- 当前版本：**1.0.0**（versionCode 10000）

## 功能

- 学号 / 密码 / 手动验证码登录，不保存学号和密码明文。
- 抓取当周课表，本地缓存；杀掉进程重开仍能看到课表。
- 周次切换：默认显示学校当前周，可切到其他周，按周缓存。
- 课表按 1-2 / 3-4 / 5-6 / 7-8 / 9-10 节次格排版，1-2、3-4 等两节课的课程只占一个节次格。
- 课程详情：课程名、节次、教室、校区、老师、日期。
- 作息时间表：设置 → 学校，或课表右上角时钟图标直接打开。
- 浅色 / 深色 / 跟随系统主题，默认跟随系统。
- 液态玻璃开关，默认开启；关闭后回退为实色界面。
- 设置页支持清除课表缓存、退出登录。

## 技术栈

- Kotlin + Jetpack Compose + Material 3，单 Activity。
- `core/` 为纯 Java 17 学校协议层，只依赖 JDK。
- 网络：`HttpURLConnection`，不引第三方网络库。
- 加密：`javax.crypto`，RSA 1024 / PKCS#1 v1.5。
- JSON：Android 自带 `org.json`，仅在 app 层使用。
- 本地存储：`SharedPreferences` + 应用内部文件，不引 Room。

## 构建

环境要求：

- JDK 21
- Android SDK 36
- Gradle Wrapper 9.6.0（仓库已包含）

```bash
git clone https://github.com/tidengsijiunian/TideSchedule.git
cd TideSchedule

# 创建 local.properties，写入自己的 SDK 路径
# sdk.dir=D:\\Android\\Sdk

./gradlew assembleDebug
# 产出：app/build/outputs/apk/debug/app-debug.apk

./gradlew assembleRelease
# 产出：app/build/outputs/apk/release/app-release.apk
```

Release 签名通过 `local.properties` 中的 `TIDE_STORE_FILE`、`TIDE_STORE_PASSWORD`、`TIDE_KEY_ALIAS`、`TIDE_KEY_PASSWORD` 配置。keystore、密码和 `local.properties` 都不进版本库。

## 隐私与安全

- 不保存学号、密码明文；登录信息只在内存中使用。
- 只持久化会话 cookie 和课表缓存；设置页可一键清除缓存、退出登录。
- 所有请求走 https；App 禁止明文流量。
- 不包含验证码自动识别、批量登录或绕过学校限制的功能。

## 已知限制

- 仅适配湖北国土资源职业学院 AIC 学生端。
- 验证码需要手动输入。
- 一期不做学期切换、上课提醒、桌面小组件、桌面端或网页端。

## 免责声明

本项目是个人学习项目，与湖北国土资源职业学院及 AIC 系统官方无关。请遵守学校相关规定，仅使用本人账号，不要用于批量操作或绕过学校限制。使用本项目产生的风险由使用者自行承担。

## 许可证

本仓库暂未添加开源许可证；如需复用代码，请先联系作者。
