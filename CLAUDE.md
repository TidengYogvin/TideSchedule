# 潮汐 TidengSchedule 项目规范

> 这是本项目的交接说明书，也是后续 Agent 的硬约束。动代码前先读完。
> 学校接口部分全部来自上一版原型的实测，不要重新探索、不要猜测、不要「顺手优化」地址和字段。

## 0. 当前状态

- `core/` 现有六个类：`Http`、`CookieJar`、`RsaUtil`、`AicClient`、`TimetableParser`、`TimetablePage`；模型 `Course`、`Timetable`。
- `MainActivity.kt` 已替换 Java 占位界面，单 Activity + Compose；旧的 Java 界面和 `activity_main.xml` 已移出源码。
- `app/build.gradle.kts` 已切到 Kotlin + Compose（AGP 9 内置 Kotlin 2.2.10，Compose BOM 2025.12.01），`viewBinding` 已移除。
- 当前阶段：一期功能已实现并在 MuMu 真账号会话下实测：8 条课、14→13→回到 14 的切周、缓存重开、主题持久化、作息时间表；构建和单测通过。登录表单提交仍建议用户再走一遍。
- 应用图标已接入：`design/app-icon.jpg` → mipmap + adaptive icon；旧矢量波浪已替换。
- 前端支持浅色 / 深色 / 跟随系统（默认跟随系统）和液态玻璃（默认开启）；课表按 1-2 / 3-4 / 5-6 / 7-8 / 9-10 节次格排，白格和蓝色课块同高。

## 1. 项目定位

「潮汐」是一个安卓课表 App，给湖北国土资源职业学院学生用。学校学生端是 AIC 智能校园系统（IIS + ASP.NET WebForms）。

唯一主线：

> 学号 + 密码 + 手填验证码 → 登录学校系统 → 抓课表 HTML → 解析并本地缓存 → 用自己的 Compose 界面展示。

一期新增：课表页可以切换周次；进入时默认停在**学校网站课表的当前周**（解析页面 `ddl_周数` 的选中值），不是设备日历算出来的周次。

一期只做这条主线。不要加二期功能，不要提前抽象。

## 2. 目录结构

当前骨架：

```
TidengSchedule/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── gradle/libs.versions.toml
├── gradle/wrapper/...
├── gradlew / gradlew.bat
├── local.properties            # sdk.dir=D:\Android\Sdk，不进版本库
├── design/app-icon.jpg          # 应用图标源图，下一版构建接 mipmap
├── _skill/                     # 设计 skill 缓存，只读
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/tideng/schedule/
        │   ├── MainActivity.kt          # 单 Activity，Compose
        │   ├── MainViewModel.kt         # 登录 / 加载 / 课表 / 切周状态
        │   ├── data/                    # 会话、按周缓存、设置、仓库
        │   │   ├── AppRepository.kt
        │   │   ├── AppSettings.kt
        │   │   ├── SessionStore.kt
        │   │   ├── SettingsStore.kt
        │   │   ├── TimetableCache.kt
        │   │   └── TimetableJson.kt
        │   ├── ui/                      # theme / components / login / timetable / settings
        │   └── core/                    # ★ 纯 Java，学校协议层
        │       ├── Http.java
        │       ├── CookieJar.java
        │       ├── RsaUtil.java
        │       ├── AicClient.java
        │       ├── TimetableParser.java
        │       ├── TimetablePage.java      # 课表页表单状态 + 周次切换
        │       └── model/
        │           ├── Course.java
        │           └── Timetable.java
        └── res/
            ├── values/{colors,strings,themes}.xml
            ├── drawable/ic_launcher_foreground.xml
            └── mipmap-anydpi-v26/ic_launcher{,_round}.xml
```

ui 包内部结构（按页面拆，可微调；`core/` 保持不动）：

```
app/src/main/java/com/tideng/schedule/
├── MainActivity.kt          # 单 Activity，setContent { TideTheme { ... } }
├── ui/
│   ├── theme/               # Color / Type / Shape / Theme
│   ├── components/          # WaveMark / GlassSurface / LiquidBackground / 状态组件
│   ├── login/               # 登录页 + 验证码
│   ├── timetable/           # 课表网格 + 周次切换 + 课程详情
│   └── settings/            # 外观 / 清缓存 / 退出登录
├── data/                    # 会话、缓存、设置（SharedPreferences + 内部文件）
└── core/                    # 纯 Java，不许 import android.*
```

- `core/` 是「学校协议」的实现，跟界面无关。整包拷到电脑上或 Spring Boot 里应当能直接编译。
- `_skill/` 是设计 skill 的缓存副本，只读，不要改。
- 不建空包、不为目录好看分层；页面少时可以先放少量文件，变多了再拆。

## 3. 技术栈与版本（已定，不要改）

| 项 | 选型 |
|---|---|
| UI | Jetpack Compose，Material 3，单 Activity |
| Kotlin | 2.2.10（AGP 9.4.0 内置；只应用 `org.jetbrains.kotlin.plugin.compose`） |
| Compose | Compose BOM 2025.12.01 |
| 协议层 | 纯 Java 17，位于 `core/`，只吃 JDK |
| 构建 | Gradle 9.6.0（wrapper）+ AGP 9.4.0 |
| SDK | minSdk 26（Android 8.0），targetSdk 36，compileSdk 36 |
| JDK | 本机 JDK 21；`sourceCompatibility` / `targetCompatibility` 用 17 |
| 网络 | JDK `HttpURLConnection` |
| 加密 | JDK `javax.crypto`（RSA 1024 / PKCS#1 v1.5） |
| JSON | Android 自带 `org.json`，只在 app 层用；`core/` 不依赖它 |
| 本地存储 | `SharedPreferences` + 内部文件 |
| 明文流量 | 禁止；`android:usesCleartextTraffic="false"`，只走 https |

硬禁止：

- 不引 OkHttp、Retrofit、BouncyCastle、Gson、Moshi、Room。
- 不引任何第三方网络库、加密库、JSON 库、ORM。
- 不擅自升级 / 降级 Gradle、AGP、compileSdk、minSdk。要改先问用户。
- 不引 Material You 动态取色；品牌色是固定的（见第 7 节）。

说明：Kotlin / Compose 版本统一在 `libs.versions.toml` 管理。AGP 9.0+ 内置 Kotlin，**不要**再应用 `org.jetbrains.kotlin.android`；只应用 `org.jetbrains.kotlin.plugin.compose`，版本与 AGP 内置 Kotlin 对齐（当前 2.2.10）。

## 4. 学校 AIC 接口（实测，禁止重新探索）

### 4.1 站点

- 域名：`https://aic.hbgt.com.cn`
- 80 端口被过滤，只能用 https。
- IIS 10 + ASP.NET WebForms；会话靠 `ASP.NET_SessionId` cookie 串起来。

### 4.2 四个关键地址（一个字母都不能错）

| 用途 | 地址 | 说明 |
|---|---|---|
| 登录真表单页 | `/xsgl/xs/login/login.aspx` | GET 取隐藏字段和验证码；POST 也发这里 |
| 旧登录入口 | `/xsgl/xs/login.aspx` | 302 到 OutTime，禁止使用 |
| 登录成功落地 | `/xsgl/xs/default/Default.aspx` | 302 往这去 = 成功 |
| 课表页 | `/xsgl/xs/index/kcb2.aspx` | 注意在 `index` 目录下 |

课表页地址少了 `/index` 这一层，就会 302 到 `OutTime.htm`。看起来像没权限，实际上是地址不存在。原型为此白试了三次。

### 4.3 登录六步

1. **GET** `https://aic.hbgt.com.cn/xsgl/xs/login/login.aspx`
   - 取出 `__VIEWSTATE`
   - 取出 `__VIEWSTATEGENERATOR`
   - 取出验证码图（见 4.4）

2. **加密**
   - RSA 1024 位，PKCS#1 v1.5 填充。
   - 学号、密码各自单独加密。
   - 结果 base64，固定 172 字符。
   - 公钥在 `RsaUtil.java` 里，跟学校 `JsEncryptHelper.js` 同一把；不要改。

3. **POST** 同一个地址 `login.aspx`，提交 7 个字段：

| 字段名 | 值 |
|---|---|
| `__VIEWSTATE` | 第 1 步拿到的原值 |
| `__VIEWSTATEGENERATOR` | 第 1 步拿到的原值 |
| `signupInputUserName` | 学号明文（学校脚本没清空它，浏览器照原样提交） |
| `HideUserName` | 学号密文 |
| `signupInputPassword` | 密码密文（覆盖原密码栏） |
| `loginCodeInput` | 验证码明文 |
| `login_new` | `" 登　录"` |

`login_new` 的字面量以现有 `AicClient` 里验证过的为准：前导一个半角空格 +「登」+ U+3000 全角空格 +「录」。不要自己加空格、不要把全角改成半角、不要改字段名。

4. **判定**

| 响应 | 判定 |
|---|---|
| 302，且 `Location` 不含 `login.aspx` | 登录成功 |
| 302，且 `Location` 含 `login.aspx` | 被弹回，失败 |
| 200 原地 | 失败，原因在 `alert` 里（见 4.5） |

只看响应头 `Location`。**绝对不要用请求 URL 判断**，也不要把请求地址拼进判定条件（详见第 5 节第 4 条）。

5. **GET** `/xsgl/xs/default/Default.aspx`
   - 走一趟首页，让服务器把会话状态补齐。
   - 少走这一趟，课表页会被踢到 OutTime。

6. **GET** `/xsgl/xs/index/kcb2.aspx`
   - `Referer` 带 `Default.aspx`。
   - 拿到 HTML → 交给 `TimetableParser.parse()`。

整条链路必须使用同一个 `CookieJar`。

### 4.4 验证码

- 学校把验证码图直接内嵌在登录页 HTML 里，形如：
  `data:image/png;base64,iVBORw0KGgo......`
- 大约 1000 字节，148×31。
- 取图不需要第二个请求（`<img src>` 的旧分支仅作兜底，不要依赖）。
- 验证码跟 `ASP.NET_SessionId` 绑定：同一个会话反复取，图不变；换会话就变。
- 所以取图和提交必须在同一个 `CookieJar` 里。
- 图上是 4 位数字，颜色随机，人眼很好认。
- 一期方案：用户自己看图填。自动识别（打码平台或本地模型）二期再考虑，不要在第一版里加。

### 4.5 失败提示藏在哪

登录失败时学校返回 200 + 原登录页，原因写在页面尾部：

```html
<script type='text/javascript'>alert('验证码错误');history.go(-1);</script>
```

用正则抠出来：

```regex
/alert\(\s*['"]([^'"]{1,60})['"]\s*\)/
```

可能的值：`验证码错误`、`用户名或密码错误`、账号锁定之类。

页面正文里没有任何提示文字。不要翻正文找「错误」两个字，否则会得出「没有报错 = 成功了」的错误结论。

### 4.6 课表页结构

- 表 `id="simple-table"`，8 列 4 行。
- 表头是 `input`，不是文字：

  ```html
  <th><input type="submit" name="Button1" value="时段" .../></th>
  <th><input type="submit" name="Button2" value="星期一" .../></th>
  ```

  星期几在 `value` 属性上。按 `<th>` 的文字取，8 列全是空。

- 4 行的标签依次是：上午、上午、下午、晚上。前两行都叫「上午」，只能靠节次区分，不能拿行号当前后文依赖。
- 每格是一串 `<br/>` 分隔的纯文本，例如：

  ```
  校区:汉南校区,课室:1号教学楼1405室(项目实训室)
  上课日期:2026-12-07,时段:第1-4节
  任课教师:示例教师,卡号:00000000
  课程:直播销售
  ```

- 空课格是空的 `<td></td>`。
- 页面上还有两个下拉：`ddl_学年学期`（如 `2026-2027学年第一学期`）、`ddl_周数`（如 `14`），`onchange` 都是整页回发。
- **验证样本（第 14 周，共 8 条课）：**

| 星期 | 节次 | 课程 |
|---|---|---|
| 周一 | 1-4 | 直播销售 |
| 周二 | 1-4 | 直播销售 |
| 周二 | 5-8 | 零售基础 |
| 周二 | 9-10 | 形势与政策 |
| 周三 | 1-4 | 直播销售 |
| 周四 | 1-4 | 商务沟通 |
| 周五 | 1-2 | 财税基础 |
| 周五 | 3-4 | 创新创业教育基础 |

解析器跑出这个数，才算对。改了解析器必须拿这个样本回归。

### 4.7 周次切换（一期新增）

课表页有两个下拉：`ddl_学年学期`、`ddl_周数`，`onchange` 都是整页回发。一期只切周次，不切学期。

#### 默认周次

- 登录后第一次 GET `kcb2.aspx`，页面会带一个默认选中的 `ddl_周数`（通常就是学校当前教学周）。
- 解析这个选中项，把它作为进入课表页时停留的周次。
- **不要用设备日期推算周次**。学校的教学周和设备日历可能差一周，尤其是开学前、假期、调休。
- 缓存里单独记一个 `schoolWeek`，表示「学校页面当前周」；用户手动切到别的周次时不要覆盖它。

#### 切换周次

切换不是重新 GET，而是模拟下拉的整页回发：

1. 从当前课表 HTML 里解析出：
   - 表单 `action`（通常就是 `kcb2.aspx`；没有就回退到 4.2 的课表地址）
   - 所有 hidden 字段：`__VIEWSTATE`、`__VIEWSTATEGENERATOR`、`__EVENTVALIDATION`（有就带）
   - `ddl_学年学期` 和 `ddl_周数` 的 `name`、当前选中值、全部 option
   - `ddl_周数` 的 `onchange` 是 `__doPostBack(...)` 还是 `this.form.submit()`
2. 构造 POST body：
   - 带上表单里所有非 submit 控件（hidden、text、select 的当前值）
   - 把 `ddl_周数` 改成目标周次
   - `ddl_学年学期` 保持当前值不变
   - 如果 `onchange` 是 `__doPostBack`：`__EVENTTARGET` = `ddl_周数` 的 name，`__EVENTARGUMENT` 为空
   - 如果是 `this.form.submit()`：不要硬塞 `__EVENTTARGET`，保持它原来的空值
   - **不要提交表头的 `Button1` ~ `Button8`**：它们是 submit 按钮，浏览器通过下拉回发时不会带上
3. POST 到表单 `action`，`Referer` 用 `kcb2.aspx`，Cookie 用同一个 `CookieJar`。
4. 响应是新的课表 HTML → 用同一个 `TimetableParser` 解析。
5. 如果响应 302 到 `OutTime.htm` / `login.aspx`，按「会话过期」处理，不要继续解析。

注意：每次 postback 后 `__VIEWSTATE` 会变，必须用响应里的新表单状态替换旧状态，否则下一次切换会失败。

#### 缓存

- 至少缓存「学校当前周」的课表；按周缓存更好（切换过的周可以离线再看）。
- 缓存里同时保存周次选项（`ddl_周数` 的 value/label）、学期名、`schoolWeek`。
- 进入 App 时先读缓存立即显示；有会话再后台刷新学校当前周。刷新失败保留缓存，并提示「登录已过期 / 网络不通」。
- 用户手动切周后，下次进入仍然默认回 `schoolWeek`，不要停在用户上次看的周次。

#### UI

- 顶部显示「第 X 周」和学期名；周次可点开选择器切换。
- 选择器优先用底部弹层或下拉，不要把十几个周次挤成一排 pill。
- 当前选中的周次高亮；如果当前周次不是 `schoolWeek`，给一个「回到本周」入口。

## 5. 踩过的坑（重点，不许重蹈）

1. **提交按钮选错**
   页面有两个 submit：`login_hide` 带 `disabled`，浏览器根本不提交它；真正被点的是 `login_new`。按 `login_hide` 提交，学校静默不处理，返回 200 原地，看起来像「什么都没发生」。

2. **课表地址少一层目录**
   真正的地址是 `/xsgl/xs/index/kcb2.aspx`，不存在的是 `/xsgl/xs/kcb2.aspx`。前者错一步都 302 到 OutTime。

3. **OutTime 不是报错页**
   `OutTime.htm` 内容是「登录超时 / login timeout」，是 ASP.NET 的全局异常页。看到它别以为是密码错了，八成是会话没带过去或者地址不对。

4. **判定 302 别用请求 URL**
   判断「是不是被弹回登录页」只能看响应的 `Location` 头。原型里曾经写成 `loc 含 login.aspx` 或者 `请求地址 含 login.aspx`，后一项永远成立，把「成功 302 到首页」判成了失败。

5. **失败提示在 alert 里**
   见 4.5。页面正文没有报错文字。

6. **必须手动处理 302 和 Set-Cookie**
   用 `HttpURLConnection` 时要 `setInstanceFollowRedirects(false)`，并手动收集所有 `Set-Cookie`。交给它自动跳，成功 / 失败 / 超时三种情况全被吞掉。

7. **取验证码和登录必须同一会话**
   两个独立的 `CookieJar` 会导致验证码永远不对。

8. **加密方式别自己发挥**
   学校的 `JsEncryptHelper.js` 用 jsencrypt，对每个字段单独加密。不要加噪、不要拼接、不要换填充方式。

9. **同名「上午」两行**
   渲染或判断「第几节」时不要依赖行号，用格子里的 `时段` 字段。

10. **会话有时效**
    抓课表失败先看是不是登录过期，别急着改解析器。

## 6. 代码规范

- `core/` 层：不许出现 `import android.*`，只吃 JDK（`java.*`、`javax.crypto`）。
- `core/` 不依赖 `org.json`；缓存 / JSON 序列化放 app 层，用 Android 自带 `org.json`。
- 不引第三方网络库、加密库、JSON 库、ORM。
- 注释用中文，解释「为什么」，不解释「是什么」。不要写多段式注释。
- 出错信息要能让用户看懂：「取不到验证码」而不是 `IOException`；技术细节留在日志 / 异常 cause 里。
- 密码、学号不落盘明文；会话 cookie 可以存 `SharedPreferences`，但要能一键清掉。
- 每次改完 `core/` 层，跑一遍编译和解析器自测（见第 8 节）。
- `core/` 下现有的六个类可以看、可以改结构，但 4.2 里的四个地址和 4.3 里的七个字段名不许动。
- 旧的 Java `MainActivity` 和 `activity_main.xml` 已删除；只维护 `MainActivity.kt`，不要再引入第二套 View UI。
- 周次切换的 postback 字段必须从页面解析，不要写死 `__EVENTTARGET`；页面可能是 `__doPostBack`，也可能是 `this.form.submit()`。
- UI 颜色一律从 `MaterialTheme.colorScheme` 取，不要在 Composable 里硬编码浅色 / 深色；新增卡片优先用 `GlassSurface`，玻璃关闭时它会自动退化为实色。
- 主题模式、液态玻璃开关存 `SettingsStore`（SharedPreferences `tide_settings`）；默认 `SYSTEM` + 玻璃开启。
- 课表格子按 1-2 / 3-4 / 5-6 / 7-8 / 9-10 五个节次格排；课程块按 `时段` 跨格，白格和课块必须同高，不要恢复成「大行包小课块」。
- 设置页是 Compose 内部页面，系统返回键必须用 `BackHandler` 先 `closeSettings()` 回课表，不能直接退出 App。
- 应用图标从 `design/app-icon.jpg` 生成 mipmap / adaptive icon；不要改回旧的矢量波浪。
- `core/` 的 API 保持同步阻塞、可测试；线程切换由 UI / data 层负责，`core/` 里不要出现 Handler、Looper、协程。
- 不要为了「可扩展」提前拆接口、加工厂、加依赖注入；一期只需要一条链路。
- 不要 `git commit` / `git push`，除非用户明确要求。
- 不提交 `local.properties`、签名文件、抓包样本里的个人信息。

## 7. 前端设计要求（必须好看）

### 7.1 设计 skill 阅读记录

做界面之前已阅读 `_skill/` 下的 7 份文档（`app-ui-design`、`apple-design` 逐条读；其余按移动端相关章节取用）：

- `_skill/app-ui-design/SKILL.md`（重点）
- `_skill/apple-design/SKILL.md`（重点）
- `_skill/design-taste-frontend/SKILL.md`
- `_skill/high-end-visual-design/SKILL.md`
- `_skill/gpt-taste/SKILL.md`
- `_skill/imagegen-frontend-mobile/SKILL.md`
- `_skill/desktop-app-design/SKILL.md`

优先级：**app-ui-design > apple-design > 其余**。这是手机 App，不照搬网页 / 桌面规则；冲突时以 app-ui-design 和 apple-design 为准。

不采用：网页的 GSAP / ScrollTrigger、bento 网格、hover 物理、多窗口、键盘优先、桌面数据表密度。这些与手机 App 无关。

从中采用的具体规则：

1. **Material 3 + Android 原生模式**（app-ui-design）：用 M3 组件、系统返回手势、状态栏 / 导航栏安全区；不做 iOS 风格的悬浮 Tab Bar。
2. **8pt 网格**（app-ui-design）：间距只用 4 / 8 / 12 / 16 / 24 / 32 / 48dp；屏幕左右边距 16dp；卡片内边距 16dp；区块之间 24–32dp。
3. **触控目标 ≥ 48×48dp**，相邻可点元素间距 ≥ 8dp（app-ui-design）。
4. **对比度**（app-ui-design）：正文 ≥ 4.5:1。`#4A90D9` 上放白字只适合大号 / 粗体；小字和按钮文字用 `#2F6FB0` 或更深，保证可读。
5. **完整状态**（design-taste-frontend + desktop-app-design 的空态）：加载用骨架屏，不用裸转圈；空态有说明和下一步行动；错误就地提示并可重试。
6. **即时按压反馈**（apple-design）：按下就缩放 / 变色，不等松手；默认 spring 阻尼 1.0，只有手势带速度时才轻微回弹。
7. **动效只动 transform / opacity**，200–500ms，支持系统「减少动态效果」（app-ui-design + apple-design）。
8. **排版**（apple-design）：用系统字体；正文 ≥ 14sp（优先 16sp）；行高 1.4–1.6；支持系统字体缩放；大标题收紧字距，正文不收紧。
9. **一个强调色锁定** `#4A90D9`（design-taste-frontend + imagegen-frontend-mobile）：不加大紫渐变、霓虹、动态取色；形状系统统一——卡片 16dp、输入框 12dp、按钮胶囊。
10. **首屏克制**（imagegen-frontend-mobile）：登录页一个焦点（品牌 + 表单 + 主按钮），不堆统计卡 / 标签 / 装饰；课表页保证课程名可读，宁可横向滚动也不把 7 天挤成看不清。
11. **少用嵌套卡片 / 玻璃拟态 / 到处浮层**（imagegen-frontend-mobile）：用留白和层级分组，避免 box-in-box；`high-end-visual-design` 的 double-bezel 是网页手法，与本条冲突时不用。
12. **图标统一线宽 / 风格，不用 emoji**（gpt-taste + imagegen-frontend-mobile）；界面文案全中文，不用 `SECTION 01` 这类元标签，不用 em dash（design-taste-frontend）。

本轮二次校准（2026-12-06）：按 `app-ui-design` 的 8pt 网格 / 48dp 触摸目标 / 对比度，`apple-design` 的材质、深度与克制，`imagegen-frontend-mobile` 的「避免大盒套小盒 / 首屏克制」，`design-taste-frontend` 的单一强调色 / 形状一致，重排课表节次格并增强液态玻璃。

### 7.2 配色（固定，不要推翻）

| Token | 色值 | 用途 |
|---|---|---|
| Background | `#F4F8FC` | 页面底色 |
| Surface | `#FFFFFF` | 卡片、输入框、弹层 |
| Primary | `#4A90D9` | 主色、选中态、装饰 |
| Primary Deep | `#2F6FB0` | 小字、按钮文字、需要对比度的蓝 |
| Course Block | `#E8F2FC` | 课程块底色 |
| Text Primary | `#1F2A37` | 主文字 |
| Text Secondary | `#6B7785` | 次要文字 |

- 这是定好的白 + 淡蓝，设计 skill 只指导布局、层级、留白、动效，不推翻配色。
- 深色主题沿用同一套蓝色家族：Background `#0B141D`、Surface `#14212D`、Primary `#82BDF3`、Primary Container `#1B3A54`、Text `#E8F0F8`、Text Secondary `#A9BCCD`、Outline `#3A5064`。
- 支持浅色 / 深色 / 跟随系统，默认跟随系统；切换要持久化。
- 液态玻璃默认开启，可关闭；关闭时回退为实色卡片和纯色背景。
- 不要加第二个强调色；深色也不要引入紫色霓虹；错误色仅用于错误 / 危险操作。

### 7.3 界面与动效

- **登录页**：品牌区只放「潮汐」和一句说明；表单标签在输入框上方，不用 placeholder 代替标签；验证码图可点刷新，旁边有中文提示；主按钮全宽；错误就地显示，保留已填学号，失败后自动换验证码。
- **课表页**：按节次格排，不按学校 4 个大行硬套。左侧三组：上午（1-4）、下午（5-8）、晚上（9-10）。内部是 1-2、3-4、5-6、7-8、9-10 五个 80dp 节次格；课程块按 `时段` 的起止跨对应格子：1-2 / 3-4 / 9-10 占一格，1-4 / 5-8 占两格；白色空格和蓝色课块必须同高，不要出现大格子包小课块。3-4 属于上午组，9-10 属于晚上组；不要再出现第二个「下午」标签。紧凑块只显示课名 + 节次，点开详情看教室 / 老师。顶部显示周次 / 学期，周次可切换；进入时默认停在学校的当前周，不是设备日历周；当前周次不是学校当前周时给「回到本周」；周次选择器用底部弹层或下拉，不要把十几个周次挤成一排 pill。
- **设置页**：外观区提供浅色 / 深色 / 跟随系统（默认跟随系统）和液态玻璃开关（默认开启）；玻璃开关立即生效并持久化。学校区提供「作息时间表」，点开是 14 行上课 / 课间操 / 归寝 / 坐班时间。清缓存、退出登录仍要确认。
- **液态玻璃**：用 `GlassSurface`（半透明蓝调渐变 + 顶缘高光 + 蓝色边缘 + 柔和阴影 + 9 秒移动流光）和 `LiquidBackground`（低饱和蓝 / 青流动光晕）；只用在卡片 / 顶部 / 弹层，不要给课表网格大面积加模糊。关闭时回退实色，保证可读性和旧设备性能。
- **加载 / 空 / 错误**：三态都要设计。缓存存在时先显示缓存，不要白屏等网络。
- **动效**：页面进入用轻微 fade + slide；按压缩放 0.97；不要弹跳式过度动画；不要为了动而动。
- **导航**：一期只有课表和设置两个去处，优先顶栏入口，不要为了「像 App」硬加 2 个 tab 的底部导航。层级要让人随时知道「我在哪、怎么回去」。
- **不要**：紫蓝渐变、随机玻璃卡、无意义光斑、满屏悬浮小组件、超大圆角、过多 pill / badge、假数据统计卡、英文装饰字。

### 7.4 文案与品牌

- 界面语言全中文。
- App 名字「潮汐」；界面里不要出现 `TidengSchedule` 字样。
- 应用图标已接入：源图 `design/app-icon.jpg`（蓝色潮汐波浪 + 月亮 + 课表色块，1280×1306）。已生成 `mipmap-mdpi~xxxhdpi/ic_launcher.png`、`drawable-nodpi/ic_launcher_foreground.png` 和 adaptive icon，替换旧的矢量波浪。源图保留，后续改图标从它重新生成。
- 不写空话（「解锁你的潜力」「一站式智慧校园」之类）；按钮文案直接说动作：「登录」「刷新课表」「清除缓存」「退出登录」。
- 不用 emoji。

## 8. 构建与验证

### 8.1 环境

- 项目目录：`D:\Develop\TidengSchedule`
- JDK 21 已装。
- Android SDK：`D:\Android\Sdk`，`local.properties` 已配好，不进版本库。
- Gradle wrapper 的 jar 和脚本已就位；版本 9.6.0。
- 首次构建需要联网下载依赖。

### 8.2 命令

在项目根目录（Git Bash）：

```bash
./gradlew assembleDebug
# 产出：app/build/outputs/apk/debug/app-debug.apk

./gradlew installDebug
# 装到连着的手机 / 模拟器
```

改完 `core/` 层额外跑：

```bash
./gradlew testDebugUnitTest
```

已有 `TimetableParserTest`（3 个用例：第 14 周 8 条课、postback body、`form.submit()` 分支）。改解析器必须跑 `./gradlew testDebugUnitTest`；测试样本不要包含学号、姓名等个人信息。

### 8.3 验证顺序（每次交付都按这个顺序）

1. 编译过。
2. 模拟器或真机打开，能看到验证码图。
3. 用真账号登录，看到 8 条课，且默认周次等于学校页面的 `ddl_周数` 选中值。
4. 切换周次，课表跟着变；再切回学校当前周，数据正确。
5. 杀掉进程重开，课表还在（本地缓存生效），且默认仍停在 `schoolWeek`。
6. 1-2 / 3-4 只占一个节次格，1-4 跨两个格；5-6 / 7-8 占下午对应格，5-8 跨两个格；9-10 在晚上组；白色空格和蓝色课块同高。
7. 设置页切浅色 / 深色 / 跟随系统，界面和系统栏图标跟着变；杀进程重开设置还在。
8. 液态玻璃开 / 关时，卡片和背景在玻璃 / 实色间切换；关闭后文字仍然清晰。
9. 设置 → 学校 → 作息时间表，能看到完整 14 行时间表（含课间操、归寝、坐班时间）。

第 1 步由 Agent 跑；第 2 步有模拟器就先自测；第 3–4 步必须用户拿真账号验证。每完成一个模块（网络层 / 解析层 / 登录页 / 课表页），先告诉用户「要验证什么」，等用户跑完再往下做。

### 8.4 已知构建问题

- 首次 `./gradlew --version` 可能在下载 Gradle 发行版时 SSL 断流。先确认网络；本机已有缓存：
  `C:\Users\TestUser\.gradle\wrapper\dists\gradle-9.6.0-bin`
  不要因为下载失败就改 Gradle 版本或删缓存。
- 不要应用 `org.jetbrains.kotlin.android`：AGP 9 会直接报错「no longer required for Kotlin support」。只用 `org.jetbrains.kotlin.plugin.compose`。
- 本机曾出现 Gradle 依赖缓存里的 POM/AAR 为 NUL 或截断，报「前言中不允许有内容 / Unexpected end of ZLIB input stream」。处理方式：停掉 Gradle 守护进程，清理 `~/.gradle/caches/modules-2` 后重拉；不要改项目里的 AGP / Kotlin / Compose 版本。
- 构建失败时报告完整错误，不要静默降级依赖或跳过检查。

## 9. 一期范围

### 做

- 登录（验证码手填）。
- 抓课表并本地缓存；进入默认显示学校当前周。
- 周次切换：可切到学校 `ddl_周数` 里的其他周，按周缓存。
- 课表按 1-2 / 3-4 / 5-6 / 7-8 / 9-10 节次格绘制；1-2 / 3-4 / 9-10 占一格，1-4 / 5-8 跨两格；3-4 在上午组，9-10 在晚上组。
- 设置页可查看学校作息时间表（上课、课间操、归寝、坐班时间）。
- 设置页能清缓存、退出登录。
- 浅色 / 深色 / 跟随系统主题，默认跟随系统。
- 液态玻璃开关，默认开启，可关闭。
- 几处要好看：登录页、课表页、空态、加载态。

### 不做（二期再说）

- 验证码自动识别。
- 学期切换（周次切换已纳入一期，学期切换仍不做）。
- 上课提醒推送。
- 桌面小组件。
- 桌面端 / 网页端。

不要提前做「不做」清单里的东西；不要为了二期先加开关、抽象层或占位页面。

## 10. 协作方式

- 全程中文交流；代码注释用中文。
- 每完成一个模块，先说明「这一版验证什么、怎么验证」，等用户真账号跑完再继续。
- 涉及学校协议（地址、字段名、加密、判定规则）的改动，先问用户；不要凭猜测「修一下试试」。
- 发现文档和代码不一致：先报告，不要静默改协议；以实测代码和本文件第 4、5 节为准。
- 本文件经用户确认后，即可按一期范围开始写功能；大改前先对齐。
