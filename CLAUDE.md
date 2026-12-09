# 潮汐 TideSchedule · 仓库规范

本仓库同时维护 Android 和 Windows 桌面端。两个平台有各自的 Gradle 工程和 `CLAUDE.md`；本文件只规定仓库级边界，具体实现以平台文档为准。

## 1. 目录

```
TidengSchedule/
├── Android/              # Android 工程（主平台）
│   ├── app/
│   ├── gradle/
│   ├── CLAUDE.md         # Android 详细规范，动 Android 前必读
│   └── README.md
├── WindowsDesktop/       # Compose Desktop 工程
│   ├── src/main/kotlin/
│   ├── CLAUDE.md         # Windows 详细规范
│   └── README.md
├── shared/               # 两端共用的纯 Java 17 协议层（sourceSets 直接引用）
├── design/               # 共享图标源图
├── docs/课表术语.md       # 共享课表术语
├── _skill/               # 本地设计 skill 缓存，不进版本库
└── .gitignore
```

不要在两个平台之间复制粘贴登录、解析、缓存代码；共享部分应抽成 JVM 模块。

## 2. 平台定位

- **Android 是主平台**：功能完整，发版优先，当前 `2.0.0`。
- **Windows 是桌面端薄客户端**：版本 `2.0.0`（与 Android 同步的安全修复版），已实现登录、7 列整周课表、周次切换、缓存、反馈、关于、检查更新和作息时间表（设置页 + 课表页顶部下拉抽屉）；桌面端不提供 2 列视图，也不追求 UI 逐项对齐。
- iOS 暂不做；不要用 Windows 工程冒充跨平台移动端。

各平台只读自己的规范：

- Android：`Android/CLAUDE.md`
- Windows：`WindowsDesktop/CLAUDE.md`

## 3. 共享 core

学校协议层位于：

`shared/src/main/java/com/tideng/schedule/core/`

它是纯 Java 17，包含 `AicClient`、`CookieJar`、`RsaUtil`、`Http`、`TimetableParser`、`TimetablePage`、`Course`、`Timetable`，以及跨端常量 `ProjectLinks`、`SchoolSchedule`、`TimetableTerms`。

规则：

- Android 的 `Android/app/build.gradle.kts` 和 Windows 的 `WindowsDesktop/build.gradle.kts` 都通过 `sourceSets` 引用这一份源码。
- **禁止**把 core 复制到 Android 或 WindowsDesktop 再改一份。
- 以后代码量变大时可以把 `shared/` 升级成独立 Gradle 模块；升级前不要在两个工程里各写一套。
- 学校接口的 URL、字段、postback 规则以 `Android/CLAUDE.md` 的实测记录为准；不要重新探索。
- `docs/课表术语.md` 是两端共享术语；新增课表概念先更新它。

## 4. 版本策略

两个平台**独立版本号**：

| 平台 | 当前版本 | 说明 |
|---|---|---|
| Android | 2.0.0（20000） | 主平台，继续 2.x |
| Windows | 2.0.0（20000） | 桌面端，2.0.0 与 Android 同步 |

原因：平台成熟度和功能范围不同，强行同号会让用户误以为 Windows 已具备 Android 的全部功能。若以后需要统一营销版本，再引入平台后缀，而不是现在锁步。

## 5. 改动同步与 Token 成本

- **必须同步**：`core/`、学校接口、数据模型、缓存格式、`ProjectLinks`、`SchoolSchedule`、`TimetableTerms`、共享术语、账号/课表安全规则。
- **不必同步**：Android 的液态玻璃、动画时长、反馈页文案、设置页布局、更新面板、2 列 / 5 列 / 7 列切换；Windows 可以有更简单的桌面 UI，且固定 7 列整周。
- Android 是主平台；Android-only 的 UI 改动不需要动 Windows。
- Windows 的需求按阶段做，不因为 Android 改了一个动画就重做桌面端；Windows 可以使用更高级的液态玻璃。
- 如果 Windows 用户量不大，停在“登录 + 课表 + 缓存”的薄客户端即可；全功能双端维护成本很高。

## 6. 构建与验证

```bash
# Android
cd Android
./gradlew testDebugUnitTest assembleDebug

# Windows
cd WindowsDesktop
./gradlew compileKotlin
./gradlew run
```

- Android 需要 JDK 21 + Android SDK 36；`Android/local.properties` 不进版本库。
- Windows 需要 JDK 21；首次构建会下载 Compose Desktop 依赖。
- 提交前至少跑对应平台的编译；Android 还要跑解析器/更新检查单测。

## 7. 安全与 Git

- 不提交 `local.properties`、keystore、密码、Token、学校账号、课表缓存或个人信息。
- 金数据、GitHub 等 Token 只放项目外的本地配置，不写进 App / 安装包 / 仓库。
- 不保存密码；验证码必须手填；只走 HTTPS。
- 不要 `git commit` / `git push`，除非用户明确要求。
- 发布 Android 时按 `Android/CLAUDE.md` 的签名和 GitHub Release 流程走；Windows 发布流程后续单独补。
