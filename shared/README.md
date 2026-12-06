# shared

两端共用的纯 Java 17 学校协议层。

- `src/main/java/com/tideng/schedule/core/`：AIC 登录、Cookie、RSA、课表 HTML 解析、`Course` / `Timetable` 模型。
- `ProjectLinks`：GitHub / Releases / 反馈邮箱 / 金数据 / Windows 下载地址 / 豆包提示词。
- `SchoolSchedule`：学校作息时间表；`TimetableTerms`：反馈页课表术语。
- Android：`Android/app/build.gradle.kts` 用 `sourceSets` 引用本目录。
- Windows：`WindowsDesktop/build.gradle.kts` 用 `sourceSets` 引用本目录。
- 不要在这里 `import android.*`，也不要加 `org.json`；序列化留在各平台的 data 层。
- 学校接口地址、字段名和 postback 规则以 `../Android/CLAUDE.md` 的实测记录为准。
- 修改后至少跑：`cd ../Android && ./gradlew testDebugUnitTest` 和 `cd ../WindowsDesktop && ./gradlew compileJava compileKotlin`。
