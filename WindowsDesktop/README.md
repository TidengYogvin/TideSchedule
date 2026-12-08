<p align="center">
  <img src="../design/app-icon.jpg" width="120" alt="潮汐 TideSchedule 图标">
</p>

<h1 align="center">潮汐 TideSchedule · Windows 桌面端</h1>

<p align="center">Compose Desktop 桌面端</p>

## 状态

- 当前版本：**1.2.2**，与 Android 端 `1.3.2` 使用独立版本号。
- 已实现：登录 + 手动验证码、7 列整周课表、周次切换、课程详情、本地账号 / 会话 / 按周课表缓存、整学期静默缓存、深浅色与高级液态玻璃、设置、反馈、关于、检查更新和作息时间表；课表页顶部可直接展开作息时间表下拉抽屉。
- Windows 安装包通过 GitHub Releases 提供，资产命名规则为 `Windows_X64_<版本>.exe`；两端都按此前缀动态解析最新版本。
- 安装包使用 jpackage EXE，关闭目录选择并采用按用户安装：已安装用户再次运行会原地升级，不再重复选择安装目录。
- 尚未实现：安装包代码签名（当前是未签名 EXE）。
- 桌面端固定 7 列整周，不提供 2 列切换；电脑屏幕足够大，整周视图更直接。
- Android 是主平台；Windows 先做薄客户端，不追求逐项复刻 Android UI。

## 技术栈

- Kotlin 2.2.10
- Compose Multiplatform 1.9.3（Compose Desktop，Material 3）
- JDK 21
- Gradle Wrapper 9.6.0
- kotlinx-coroutines-swing 1.10.2、org.json 20240303
- jpackage + WiX 3.11（EXE 安装包）

## 运行

需要 JDK 21，并且 `JAVA_HOME` 指向它。

```bash
cd TideSchedule/WindowsDesktop
./gradlew run
```

## 打包

```bash
./gradlew packageExe
./gradlew createDistributable
```

产物在 `build/compose/binaries/` 下。`packageExe` 生成 `build/compose/binaries/main/exe/TideSchedule-<版本>.exe`；上传 GitHub Release 前复制并重命名为 `Windows_X64_<版本>.exe`。当前只配置 EXE；MSI 需要 WiX Toolset，等需要时再在 `build.gradle.kts` 里加 `TargetFormat.Msi`。正式发布前再补安装包签名和版本说明。Windows 图标在 `icons/app-icon.ico`，由共享的 `../design/app-icon.jpg` 生成；换图标时重新生成即可。

如果 Compose 自动下载 WiX 超时，可以把 WiX 3.11 解压到 `%USERPROFILE%\.gradle\wix311`，然后本地构建：

```bash
WIX_PATH='C:\Users\<你的用户名>\.gradle\wix311' \
  ./gradlew createDistributable -Pcompose.desktop.application.downloadWix=false
```

已生成的 app image 在 `build/compose/binaries/main/app/TideSchedule/TideSchedule.exe`。

## 本机数据

默认目录是 `%APPDATA%\TideSchedule`：

- `accounts.json`：学号、备注、最后登录时间；不保存密码；
- `session.json`：学校会话 cookie；
- `settings.json`：主题、液态玻璃；
- `timetable_cache_<hash>.json`：按账号缓存的整个学期课表。

开发或测试时可以用 `TIDESCHEDULE_DATA_DIR` 环境变量（或 JVM 参数 `-Dtideschedule.dataDir=`）指向别的目录，避免动到真实数据。

## 架构计划

1. **共享 core**：学校的登录、Cookie、RSA、课表解析和模型已经抽到
   `../shared/src/main/java/com/tideng/schedule/core/`，是纯 Java 17 代码。
   Android 和 WindowsDesktop 的 Gradle 工程都通过 `sourceSets` 引用同一份，不再复制。
2. **桌面数据层（已实现）**：账号、会话、按周课表缓存和设置用 `java.nio` 文件存储，
   不使用 Android `SharedPreferences` / `Context`。默认目录是 `%APPDATA%\TideSchedule`，
   缓存文件与 Android 保持同一套 version 1 JSON 结构。
3. **桌面 UI（已实现）**：Compose Desktop 登录、7 列整周课表、周次切换和课程详情；课表页顶部有「时间表」下拉抽屉；
   设置包含主题、高级液态玻璃、账号备注、清除缓存、退出登录、作息时间表、反馈与建议、关于和检查更新。
4. **链接与提示词**：GitHub / Releases / 反馈邮箱 / 金数据 / Windows 下载地址 / 豆包提示词全部来自 `shared/` 的 `ProjectLinks`，不要在两端的 UI 里各写一份。

## 版本策略

Windows 不从 Android 的版本号起步，避免让用户误以为功能已经完全对齐。建议：

- Android 继续 `1.x`；
- Windows `1.1.0` 为桌面端首个正式版；
- 如果以后需要统一营销版本号，再用 `1.x` + 平台标识，而不是现在强行锁步。

## 维护策略

- Android 是主平台，Windows 跟随更新。
- 只强制同步 `core/`、数据模型、协议、`ProjectLinks`、作息表和术语；Android 的 UI 动效、文案、设置页不要求逐项同步。
- Windows 可以有自己的高级液态玻璃和桌面布局，但反馈渠道、下载链接和豆包提示词必须和 Android 共用 shared 常量。
- 发现学校接口变化时，先改共享 core，再各自回归；不要在两个平台各写一套解析。
