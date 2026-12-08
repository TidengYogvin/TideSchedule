# 潮汐 TideSchedule · Windows 桌面端规范

> 本文件位于 `WindowsDesktop/`，只约束 Windows 桌面端。Android 端见 `../Android/CLAUDE.md`。
> 共享术语见 `../docs/课表术语.md`；共享图标源图见 `../design/app-icon.jpg`。

## 0. 当前状态

- 版本 **1.3.1**，独立于 Android `1.3.6`。
- 已实现：登录 + 手动验证码、7 列整周课表、周次切换、课程详情、本地账号 / 会话 / 按周课表缓存、整学期静默缓存、深浅色与高级液态玻璃、设置、反馈、关于、检查更新和作息时间表；课表页顶部可直接展开作息时间表下拉抽屉。
- Windows 安装包通过 GitHub Releases 提供，资产命名规则为 `Windows_X64_<版本>.exe`；两端都按此前缀动态解析最新版本，代码里不写死版本号。
- 安装包使用 jpackage EXE：`dirChooser = false` + `perUserInstall = true`，已安装用户再次运行会原地升级，不再重复选择目录；UpgradeCode 由 `vendor + packageName` 推导，**不要改这两个值**，否则老版本无法被识别为同一个应用。
- **仅支持 64 位 Windows（x86_64）**：JDK 21 没有 Windows 32 位发行版，jpackage 捆绑的运行时为 x64；ARM64 Windows 只能通过系统 x64 模拟层运行。
- 还没有：安装包代码签名。
- 桌面端**固定 7 列整周**，不提供 2 列切换；不要为了和 Android 对齐而重新加回 2 列。
- Android 是主平台，Windows 是桌面端 / 薄客户端。

## 1. 技术边界

- Kotlin JVM + Compose Multiplatform Desktop，JDK 21，Gradle Wrapper 9.6.0。
- 不使用 Android API：`Context`、`SharedPreferences`、`Intent`、`Toast`、`BuildConfig`、`Activity` 都不能出现在桌面源码里。
- 桌面平台能力通过自己的 `platform/` 封装：
  - 文件存储：`java.nio.file`，默认放 `%APPDATA%\TideSchedule`；
  - 剪贴板、外链、窗口、系统主题、设备信息分别封装；
  - 不要为了复用 Android 代码而引入 Android 依赖。
- 网络只走 HTTPS；不保存密码；验证码必须手填；不做自动登录、批量登录或绕过学校限制。

## 2. 共享 core（硬约束）

学校的协议层是纯 Java 17，位于：

`../shared/src/main/java/com/tideng/schedule/core/`

包含 `AicClient`、`CookieJar`、`RsaUtil`、`Http`、`TimetableParser`、`TimetablePage`、`Course`、`Timetable`，以及跨端常量 `ProjectLinks`、`SchoolSchedule`、`TimetableTerms`。

规则：

- **禁止**把 core 复制到 WindowsDesktop 再改一份。
- 当前 `WindowsDesktop/build.gradle.kts` 已经通过 `sourceSets` 引用 `../shared/src/main/java`；Android 也引用同一份。
- 以后代码量变大时，可以把 `shared/` 升级成独立 Gradle 模块；升级前不要在两处各写一套。
- 学校接口的 URL、字段名、postback 规则以 `../Android/CLAUDE.md` 的实测记录为准，不要重新探索或猜测。
- 共享数据模型/解析器改动必须同时回归 Android 和 Windows；只改一端会在下一版埋坑。
- 链接、反馈邮箱、金数据地址、Windows 下载地址和豆包提示词只能写 `ProjectLinks`；作息表和反馈术语只能写 `SchoolSchedule` / `TimetableTerms`。禁止在 Windows UI 里再复制一份。

## 3. 功能范围

当前已完成：

1. 登录：学号、密码、手动验证码；
2. 周课表：解析、周次切换、7 列整周、课程详情；桌面端不做 2 列视图；课表页顶部「时间表」按钮用下拉抽屉展开作息时间表；
3. 本地缓存：账号、会话、按周课表、设置；
4. 错误态：网络不通、验证码失效、会话过期；
5. 设置：主题、高级液态玻璃、账号备注、清缓存、退出登录；
6. 反馈：金数据、GitHub Issue、复制邮箱、网页 QQ 邮箱、反馈术语；
7. 关于：版本、GitHub / Releases 链接、检查更新、Windows 豆包提示词；
8. 学校：作息时间表（设置页入口 + 课表页顶部下拉抽屉）。

后续只剩安装包签名和正式发布收尾；液态玻璃可以继续在桌面端单独增强，不要求与 Android 一致。

## 4. 版本号

Windows 与 Android **独立版本号**：

- Android：`1.3.6`（versionCode 13006）；
- Windows：`1.3.1`（versionCode 10301）；
- Android 与 Windows 继续独立演进，不强行同号；
- 不要为了让两个平台“看起来一样”而强行同号，否则用户会误以为功能已对齐。

## 5. 维护 / Token 成本

- Android 是主平台；Windows 不做逐项 UI 对齐。
- 必须同步：`core/`、学校接口、数据模型、缓存格式、`ProjectLinks`、`SchoolSchedule`、`TimetableTerms`、`../docs/课表术语.md`。
- 不必同步：Android 的液态玻璃、动画时长、设置页布局、2 列 / 5 列 / 7 列切换；Windows 可以使用更高级的桌面玻璃效果。
- Windows 固定 7 列整周；不要跟随 Android 的 2 列视图。
- Windows 的需求按阶段做，不因为 Android 改了一个动画就重做桌面端。
- 如果 Windows 用户量不大，停在“登录 + 课表 + 缓存”的薄客户端即可；全功能双端维护成本很高。

## 6. 构建与验证

```bash
cd WindowsDesktop
./gradlew compileKotlin
./gradlew run
```

- 首次构建会下载 Compose Desktop 依赖，耗时取决于网络。
- 打包（推荐）：`./gradlew packageInno -Pcompose.desktop.application.downloadWix=false`。它先用 `createDistributable` 生成 jpackage app-image，再调用 Inno Setup 生成 `build/compose/binaries/main/exe/Windows_X64_<version>.exe`。
- Inno Setup 6 编译器路径默认是 `%LOCALAPPDATA%\Programs\Inno Setup 6\ISCC.exe`，可用环境变量 `INNO_SETUP_COMPILER` 覆盖；脚本在 `installer/TideSchedule.iss`，版本号由 Gradle 的 `project.version` 通过 `/DAppVersion` 传入，不写死。
- 旧的 `./gradlew packageExe` 仍保留为 fallback；它生成 `TideSchedule-<版本>.exe`，但无法实现“旧路径作为默认值 / 路径校验 / 安装前停止旧进程 / Uninstall.exe”等引导层逻辑。
- 发布资产：Inno 输出文件名已经是 `Windows_X64_<版本>.exe`，直接上传即可；Windows 检查更新按 `Windows_X64_` 前缀 + `.exe` 后缀动态解析版本。
- 如果 Compose 自动下载 WiX 超时，把 WiX 3.11 解压到 `%USERPROFILE%\.gradle\wix311`，并加 `WIX_PATH` 与 `-Pcompose.desktop.application.downloadWix=false`；本机已按这种方式验证过 app image。
- 提交前至少跑 `compileKotlin`；涉及 UI 时再本地 `run` 看窗口。
- 不要 `git commit` / `git push`，除非用户明确要求。
- 不提交 `local.properties`、Token、签名文件、账号数据或课表缓存。

## 7. 版本与发布

- Windows 安装包使用 Inno Setup 引导层，`packageInno` 生成；正式发布前补代码签名、版本说明和干净机器验证。
- 安装器行为：固定 `AppId` 识别 Inno 旧版；旧 jpackage MSI 通过卸载项稳定 `DisplayName=TideSchedule` + `msiexec` 卸载串识别（不按版本号）；旧安装路径作为默认目录；用户可改路径并做可写校验；安装前停止 `TideSchedule.exe`；跨盘时先静默卸载旧版并清理已知程序目录；用户数据固定在 `%APPDATA%\TideSchedule`，**更新安装始终保留**；卸载时弹窗询问是否同时删除用户数据和课表缓存，默认「否」保留，静默卸载只有传 `/DELETEUSERDATA` 才删除；目标目录生成 `Uninstall.exe` 别名。
- 发布时把 EXE 作为 GitHub Release 资产上传，Asset 名固定 `Windows_X64_<version>.exe`；Android 的更新页和 Windows 的检查更新都依赖这个文件名。
- `icons/app-icon.ico` 已从 `../design/app-icon.jpg` 生成，换图标时重新生成。
- Token / API Key 一律放项目外的本地配置，不写进桌面源码。
