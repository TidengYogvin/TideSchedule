<p align="center">
  <img src="design/app-icon.jpg" width="150" alt="潮汐 TideSchedule 图标">
</p>

<h1 align="center">潮汐 TideSchedule</h1>

<p align="center">湖北国土资源职业学院 · 课表 App</p>

## 平台

| 平台 | 版本 | 状态 |
|---|---|---|
| Android | **1.3.2**（versionCode 13002） | 主平台，提供 Android / Windows 下载入口；课表支持 2 / 5 / 7 列 |
| Windows | **1.2.2** | Compose Desktop 桌面端：登录、7 列整周课表、时间表抽屉、缓存、反馈、更新 |

Android 通过学校 AIC 登录、抓取并解析课表，本地按周缓存。Windows 桌面端复用同一套纯 Java 协议层，但 UI 和本地存储按平台实现；桌面端固定 7 列整周，并使用更高级的液态玻璃效果。两端的 GitHub、反馈邮箱、金数据和 Windows 下载地址统一放在 `shared/`。

## 目录

```
TidengSchedule/
├── Android/              # Android 工程（Gradle 根目录）
├── WindowsDesktop/       # Compose Desktop 工程（独立 Gradle 工程）
├── shared/               # 两端共用的纯 Java 17 协议层与跨端常量
├── design/               # 共享图标源图
├── docs/                 # 共享文档，课表术语规范
├── _skill/               # 本地设计 skill 缓存，不进版本库
├── README.md
└── CLAUDE.md
```

各平台的详细规范和构建方式见：

- [Android/README.md](Android/README.md)
- [WindowsDesktop/README.md](WindowsDesktop/README.md)
- [docs/课表术语.md](docs/课表术语.md)

## 构建

Android：

```bash
cd TideSchedule/Android
./gradlew testDebugUnitTest assembleDebug
```

Windows：

```bash
cd TideSchedule/WindowsDesktop
./gradlew run
```

环境要求：JDK 21；Android 需要 Android SDK 36。Android 的 `local.properties`、签名文件和 Token 都不进版本库。

## 版本策略

两个平台使用独立版本号。Windows 从 `1.1.0` 起独立演进（当前 `1.2.2`）；Android 继续 `1.3.x`（当前 `1.3.2`）。不强行和 Android 同号，避免让用户误以为功能已经一致。

## 下载

- Android APK：[GitHub Releases](https://github.com/tidengsijiunian/TideSchedule/releases/latest)
- Windows 安装包：[GitHub Releases](https://github.com/tidengsijiunian/TideSchedule/releases/latest)（文件名以 `Windows_X64_` 开头）

> Windows 安装包仅支持 **64 位 Windows（x86_64）**，不支持 32 位系统；Windows ARM64 设备可通过系统 x64 模拟运行。

## 免责声明

本项目是个人学习项目，与湖北国土资源职业学院及 AIC 系统官方无关。请遵守学校相关规定，仅使用本人账号，不要用于批量操作或绕过学校限制。
