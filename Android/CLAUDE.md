# 潮汐 TidengSchedule 项目规范

> 这是本项目的交接说明书，也是后续 Agent 的硬约束。动代码前先读完。
> 本文件位于 `Android/`；文中未加 `../` 的路径都相对 `Android/`。共享图标在 `../design`，共享术语在 `../docs`，设计 skill 在 `../_skill`。
> 纯 Java 协议层已移到 `../shared/src/main/java/com/tideng/schedule/core/`；后文写 `core/` 时都指这个共享目录，Android 和 WindowsDesktop 共用，不要复制。
> 学校接口部分全部来自上一版原型的实测，不要重新探索、不要猜测、不要「顺手优化」地址和字段。

## 0. 当前状态

- 当前版本 **2.1.0**（versionCode 20100），release 签名配置在 `local.properties` 的 `TIDE_*` 字段里，签名文件在仓库外。
- 共享 `core/` 现有协议类：`Http`、`CookieJar`、`RsaUtil`、`AicClient`、`TimetableParser`、`TimetablePage`；模型 `Course`、`Timetable`；跨端常量 `ProjectLinks`、`SchoolSchedule`、`TimetableTerms`。位于 `../shared/src/main/java/com/tideng/schedule/core/`。
- `MainActivity.kt` 已替换 Java 占位界面，单 Activity + Compose；旧的 Java 界面和 `activity_main.xml` 已移出源码。
- `app/build.gradle.kts` 已切到 Kotlin + Compose（AGP 9 内置 Kotlin 2.2.10，Compose BOM 2025.12.01），`viewBinding` 已移除，已开启 `buildConfig` 以读取版本号。
- 当前阶段：2.1.0 整段高亮完成（同一天、同一半天内节次连续且课程名相同的课合并为一段，取第一个下课时间晚于现在的段，每 30 秒重算）。2.0.0 安全修复（学期预抓请求改为每轮 1.5–3 秒随机间隔，单周失败记录后继续）已完成；1.3.6 的 5 列视图、周次卡片压缩和更新日志手风琴已完成；1.1.0 的登录、切周、缓存、主题、作息表、更新面板和关于页已在 MuMu 真账号会话下实测；1.2.2 新增 Android / Windows 平台切换、Windows 安装包下载和 Windows 豆包提示词，解析器与更新检查单测通过。真实登录后的账号自动记录和软键盘遮挡仍需用户真机确认。
- 应用图标已接入：`../design/app-icon.jpg` → mipmap + adaptive icon；登录页、加载态和关于页使用 `BrandMark`（`drawable-nodpi/app_icon_ui.png`），旧矢量波浪 `WaveMark` 已删除。
- 前端支持浅色 / 深色 / 跟随系统（默认跟随系统）和液态玻璃（默认开启）；课表网格按 1-2 / 3-4 / 5-6 / 7-8 / 9-10 五个节次格排，空白格和课程块同高；今日列有浅色高亮。
- 课表顶部有 2 列 / 5 列 / 7 列切换，偏好存 `SettingsStore`；开关是周次卡片内可点击 / 拖动的胶囊，指示块用 `spring(dampingRatio ≈ 0.55, stiffness ≈ 300)` 滑动，带轻微回弹，不能有底部阴影。2 列保持 112dp 列宽和横向滚动，保留完整老师 / 教室信息；5 列严格按「可用宽度 / 5」等分，7 列严格按「可用宽度 / 7」等分，**不要设最小列宽**，否则会出现 5 列只显示 4 列、7 列只显示 5 列的问题。5 列课程块显示课名（13sp）、老师（11sp）、四位教室号（10sp，带「室」）；7 列显示课名（12sp，最多 3 行）、老师（11sp）、纯数字教室号（10sp，不带「室」）以节省宽度。周六、周日日期也必须显示。
- 主题选择也是三段胶囊（浅色 / 深色 / 跟随系统），复用同一个 `PillSegmentedControl`，可点击或拖动；切换时 `Theme.kt` 用 360ms 颜色插值，Manifest 必须保留 `android:configChanges="uiMode"`，否则系统深色切换会重建 Activity 导致硬切。
- 设置页有「反馈」入口，可选 Bug / 建议 / 新功能，支持打开 GitHub Issue；邮件反馈可复制 `tideschedule@163.com`，或打开网页版 QQ 邮箱；反馈页顶部提供「金数据问卷（低门槛）」入口。
- 课程块不再显示「第 X-X 节」；节次只在底部详情和「今天」概览中显示。
- 课程块信息顺序固定为：课名、老师、教室；2 列视图的四节课程块教室信息在教室号前强制换行，楼栋、教室号、教室备注各占一行，保证教室号完整可见；1-2 / 3-4 / 9-10 两节课程（单格课程块）在课名、老师后加一行紧凑教室信息，教室号和备注优先、楼栋靠后，保证窄列也能看到教室号。
- 课表底部有「第 X 周概览」卡片：课程数、上课天数，并根据课表日期判断本周 / 下周 / 已结束。`schoolWeek` 是学校下拉当前选中项，周末可能已经是下周，不能把 `selectedWeek == schoolWeek` 当成「今天在本周」；必须用课表里的课程日期推导周一，再和 `LocalDate.now()` 比较。下周课表要明确写出「今天是 X 月 X 日 周 X，属于第 Y 周；第 Z 周从 X 月 X 日开始」，不能显示「今天没有课」。
- 周次状态徽标按日期关系显示「本周 / 下周 / 已结束」，返回按钮写「回到第 X 周」，不要笼统写「回到本周」。
- 点击右上角设置按钮进入设置页时有滑入 + 淡出过渡（`AnimatedContent`），关闭时反向退出。
- 登录页验证码与输入框横排，键盘弹出时通过 `imePadding + bringIntoView` 把输入框滚进可视区。
- 登录页品牌区是左侧玻璃圆徽标（小图标嵌在圆形玻璃里）+「潮汐」/学校说明 +「欢迎回来」，不再把大图标居中摆放。
- 切换账号会先弹确认框，确认后才退出到登录页；不会点一下就直接退出。
- 设置页新增当前账号卡片、切换账号、账号管理、检查更新和关于；检查更新会从底部弹出 `UpdateSheet`，顶部可在 Android / Windows 之间切换，分别提供安装包下载和可复制的豆包提示词；Windows 下载地址与提示词来自 shared 的 `ProjectLinks`，不要在两端的 UI 里各写一份。
- 所有 `AlertDialog` 使用品牌 `surface` 色；`Theme.kt` 已补齐 `surfaceContainer*`，避免 Material 默认的粉调弹窗。

## 0.1 课表术语（统一叫法）

完整术语表见 `../docs/课表术语.md`；讨论、文档、代码和反馈都用这一套。

- **课程块**：课表里有颜色的整个框（`CourseBlock`）；**课程信息**是框里的课名、老师、教室。
- **两节课程**：占 1 个节次格（1-2 / 3-4 / 5-6 / 7-8 / 9-10）；布局上叫「单格课程块」。
- **四节课程**：跨 2 个相邻节次格（1-4 / 5-8）；布局上叫「双格课程块」。
- **节次格**：1-2、3-4 这样的一行；没有课程的格子叫**空白格**；上午 / 下午 / 晚上叫**时段**（代码 `TimeSection`）。
- 不再用「单节块 / 多节块 / 白格 / 课块」；「几节」只指上课节数，「几格」只指占几个节次格。

## 1. 项目定位

「潮汐」是一个安卓课表 App，给湖北国土资源职业学院学生用。学校学生端是 AIC 智能校园系统（IIS + ASP.NET WebForms）。

唯一主线：

> 学号 + 密码 + 手填验证码 → 登录学校系统 → 抓课表 HTML → 解析并本地缓存 → 用自己的 Compose 界面展示。

一期新增：课表页可以切换周次；进入时默认停在**学校网站课表的当前周**（解析页面 `ddl_周数` 的选中值），不是设备日历算出来的周次。

一期只做这条主线。不要加二期功能，不要提前抽象。

## 2. 目录结构

当前骨架：

```
Android/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── gradle/libs.versions.toml
├── gradle/wrapper/...
├── gradlew / gradlew.bat
├── local.properties            # sdk.dir=D:\Android\Sdk，不进版本库
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/tideng/schedule/
        │   ├── MainActivity.kt          # 单 Activity，Compose
        │   ├── MainViewModel.kt         # 登录 / 课表 / 切周 / 账号 / 更新状态
        │   ├── data/                    # 会话、账号、按周缓存、设置、仓库、更新检查
        │   │   ├── AccountStore.kt
        │   │   ├── AppRepository.kt
        │   │   ├── AppSettings.kt
        │   │   ├── SessionStore.kt
        │   │   ├── SettingsStore.kt
        │   │   ├── TimetableCache.kt
        │   │   ├── TimetableJson.kt
        │   │   └── UpdateChecker.kt
        │   └── ui/                      # theme / components / login / timetable / settings
        └── res/
            ├── values/{colors,strings,themes}.xml
            ├── drawable-nodpi/{app_icon_ui.png,ic_launcher_foreground.png}
            └── mipmap-anydpi-v26/ic_launcher{,_round}.xml
```

共享 core（不在 app 内）：

```
../shared/src/main/java/com/tideng/schedule/core/
├── Http.java
├── CookieJar.java
├── RsaUtil.java
├── AicClient.java
├── TimetableParser.java
├── TimetablePage.java      # 课表页表单状态 + 周次切换
└── model/
    ├── Course.java
    └── Timetable.java
```

ui 包内部结构（按页面拆，可微调；共享 `core/` 保持不动）：

```
app/src/main/java/com/tideng/schedule/
├── MainActivity.kt          # 单 Activity，setContent { TideTheme { ... } }
├── ui/
│   ├── theme/               # Color / Type / Shape / Theme
│   ├── components/          # BrandMark / GlassSurface / LiquidBackground / 状态组件
│   ├── login/               # 登录页 + 账号快捷选择 + 验证码
│   ├── timetable/           # 课表网格 + 周次切换 + 课程详情
│   └── settings/            # 外观 / 账号 / 更新面板 / 关于 / 清缓存 / 退出登录
├── data/                    # 会话、缓存、设置（SharedPreferences + 内部文件）
```

- 共享 `core/` 是「学校协议」的实现，跟界面无关。整包拷到电脑上或 Spring Boot 里应当能直接编译。
- `../_skill/` 是设计 skill 的缓存副本，只读，不要改。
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

已加载的 `android-liquid-glass`（Kyant0/Backdrop）和 `cloudy-compose`（skydoves/Cloudy）只作 `../_skill/` 源码参考，不作为 Gradle 依赖：它们的发布包使用 Kotlin 2.4 metadata，当前编译器 2.2.10 读不了；需要先升级 Kotlin/AGP 并做完整回归。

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

- 登录后第一次 GET `kcb2.aspx`，页面会带一个默认选中的 `ddl_周数`（通常就是学校当前教学周，但周末或调休时也可能是下周）。
- 解析这个选中项，把它作为进入课表页时停留的周次。
- **不要用设备日期推算周次**。学校的教学周和设备日历可能差一周，尤其是开学前、假期、调休。
- 缓存里单独记一个 `schoolWeek`，表示「学校页面下拉当前选中的周」；用户手动切到别的周次时不要覆盖它。
- `schoolWeek` 不等于「今天在本周」：周末学校可能已经切到下周。判断今天是否在某一周，必须用课表课程日期推导周一，再和 `LocalDate.now()` 比较；不能直接看 `selectedWeek == schoolWeek`。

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
- 登录成功或刷新拿到学校当前周后，后台静默补齐全学期：当前周 → 前一周 → 后一周 → 之后所有周 → 之前所有周；已缓存的周跳过。
- 补缓存与手动切周共用同一把锁，避免 `__VIEWSTATE` 相互覆盖；补缓存完成后再切回学校当前周，避免学校会话停在第 1 周。
- 缓存里同时保存周次选项（`ddl_周数` 的 value/label）、学期名、`schoolWeek`。
- 进入 App 时先读缓存立即显示；有会话再后台刷新学校当前周。刷新失败保留缓存，并提示「登录已过期 / 网络不通」。
- 用户手动切周后，下次进入仍然默认回 `schoolWeek`，不要停在用户上次看的周次。
- 登录页固定提示：首次登录必须确认学校 AIC 服务器已开启；服务器关闭时等学校开启；登录成功、课表缓存到本机后，日常查看课表无需 AIC 在线。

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
- 密码永远不落盘；学号只保存在本机账号列表（`AccountStore`），用于登录页快捷选择和备注，界面上必须打码；会话 cookie 可以存 `SharedPreferences`，但要能一键清掉。
- 账号列表只存学号、备注、最后登录时间；不存密码。课表缓存按账号隔离，文件名用学号 SHA-256 前缀。
- 登录页验证码输入框必须和验证码图片横排，并保留 `imePadding` + `bringIntoView`；不要删掉键盘适配，否则真机输入验证码会被键盘挡住。
- 登录页品牌区用玻璃圆徽标 + 左对齐文字，不要把应用图标做成居中的大图；图标要小、嵌在玻璃圆里，和背景有融合。
- 所有 `AlertDialog` 必须显式 `containerColor = MaterialTheme.colorScheme.surface`，并保持 `Theme.kt` 里的 `surfaceContainer*` 是品牌蓝白色；不要退回 Material 默认的粉调容器。
- 检查更新只走 GitHub Releases API，失败时必须给「豆包提示词」兜底；提示词按 Android / Windows 区分，统一放在 `ProjectLinks`，只放仓库地址、文件名和下载要求，不带学号、密码、课表。
- 更新入口统一打开 `UpdateSheet`（`ModalBottomSheet`），不要改回 `AlertDialog`；Android / Windows 两个平台都要保留「下载安装包 + 复制提示词」两条路。
- 切换账号、退出登录保留已保存账号和课表缓存；清除课表缓存只清当前账号。
- 每次改完 `core/` 层，跑一遍编译和解析器自测（见第 8 节）。
- `core/` 下现有的六个类可以看、可以改结构，但 4.2 里的四个地址和 4.3 里的七个字段名不许动。
- 旧的 Java `MainActivity` 和 `activity_main.xml` 已删除；只维护 `MainActivity.kt`，不要再引入第二套 View UI。
- 周次切换的 postback 字段必须从页面解析，不要写死 `__EVENTTARGET`；页面可能是 `__doPostBack`，也可能是 `this.form.submit()`。
- UI 颜色一律从 `MaterialTheme.colorScheme` 取，不要在 Composable 里硬编码浅色 / 深色；新增卡片优先用 `GlassSurface`，玻璃关闭时它会自动退化为实色。
- 主题模式、液态玻璃开关、2 列 / 5 列 / 7 列偏好存 `SettingsStore`（SharedPreferences `tide_settings`）；默认 `SYSTEM` + 玻璃开启 + 2 列。
- 系统深浅色切换不能硬切：`MainActivity` 必须声明 `android:configChanges="uiMode"`，`Theme.kt` 用 360ms 颜色插值；不要恢复整棵界面 `Crossfade`，否则会丢本地 UI 状态。
- 课表网格按 1-2 / 3-4 / 5-6 / 7-8 / 9-10 五个节次格排；课程块按节次范围跨格，空白格和课程块必须同高，不要恢复成「节次格套小课程块」。
- 设置页是 Compose 内部页面，系统返回键必须用 `BackHandler` 先 `closeSettings()` 回课表，不能直接退出 App。
- 反馈页的金数据入口只打开公开问卷链接；金数据 API Token 绝不写进 App 或仓库，只在项目外用于读取回答。
- 「用微信填写」走系统分享（`ACTION_SEND`）把链接发到微信，再由用户在微信里点开；不要使用 `weixin://dl/businessWebview/link?url=`，微信服务端会重定向到 noaccess 错误页；分享失败时复制链接兜底。
- 应用图标从 `../design/app-icon.jpg` 生成 mipmap / adaptive icon；不要改回旧的矢量波浪。
- `core/` 的 API 保持同步阻塞、可测试；线程切换由 UI / data 层负责，`core/` 里不要出现 Handler、Looper、协程。
- 不要为了「可扩展」提前拆接口、加工厂、加依赖注入；一期只需要一条链路。
- 不要 `git commit` / `git push`，除非用户明确要求。
- 不提交 `local.properties`、签名文件、抓包样本里的个人信息。

## 7. 前端设计要求（必须好看）

### 7.1 设计 skill 阅读记录

做界面之前已阅读 `../_skill/` 下的 9 份文档（`app-ui-design`、`apple-design` 逐条读；其余按移动端相关章节取用）：

- `../_skill/app-ui-design/SKILL.md`（重点）
- `../_skill/apple-design/SKILL.md`（重点）
- `../_skill/design-taste-frontend/SKILL.md`
- `../_skill/high-end-visual-design/SKILL.md`
- `../_skill/gpt-taste/SKILL.md`
- `../_skill/imagegen-frontend-mobile/SKILL.md`
- `../_skill/desktop-app-design/SKILL.md`
- `../_skill/android-liquid-glass/SKILL.md`（Kyant0/Backdrop，参考交互和玻璃材质）
- `../_skill/cloudy-compose/SKILL.md`（skydoves/Cloudy，参考模糊和液态玻璃思路）

> 这两个 GitHub 项目已作为完整源码加载到 `../_skill/`，但它们的发布包使用 Kotlin 2.4 metadata；项目当前 AGP 9.4 内置 Kotlin 2.2.10，编译器最高只能读 2.3 metadata，直接加依赖会报 `kotlin.Unit` 元数据不兼容。除非用户同意先升级 Kotlin/AGP 并单独回归，否则不要把它们加进 Gradle 依赖；用它们的交互/材质思路在 Compose 里复刻。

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

- **登录页**：品牌区改成左侧玻璃圆徽标（真实图标缩小嵌在圆形玻璃里）+「潮汐」/学校说明，下面是「欢迎回来」和一句亲和说明，不要再放居中大图标；有已保存账号时，表单顶部显示「常用账号」横排卡片（备注 + 打码学号），点一下自动填学号，密码仍需手输；验证码图片与输入框横排；键盘弹出时用 `imePadding` + `bringIntoView` 把验证码框滚进可视区；错误就地显示，保留已填学号，失败后自动换验证码。
- **课表页**：按节次格排，不按学校原始表格的 4 行硬套。左侧三个时段：上午（1-4）、下午（5-8）、晚上（9-10）。内部是 1-2、3-4、5-6、7-8、9-10 五个 80dp 节次格；课程块按节次范围跨对应节次格：两节课程占 1 个节次格，四节课程跨 2 个相邻节次格；空白格和课程块必须同高，不要出现节次格套小课程块。3-4 属于上午时段，9-10 属于晚上时段；不要再出现第二个「下午」标签。顶部有 2 列 / 7 列切换：2 列保持 112dp 列宽和横向滚动，7 列压缩为七天全显；窄屏 7 列是总览模式，只显示课名、老师和四位教室号，点课程看详情；切换用 `animateDpAsState` 做列宽过渡。课程块不显示「第 X-X 节」；四节课程块的信息顺序是课名、老师、教室，教室信息在教室号前强制换行，楼栋、教室号、教室备注各占一行，保证教室号完整可见；两节课程块再加一行紧凑教室信息，教室号和备注优先、楼栋靠后，保证窄列也能看到教室号。顶部显示周次 / 学期，周次可切换；进入时默认停在学校的当前周，不是设备日历周；当前周次不是学校当前周时给「回到本周」；周次选择器用底部弹层或下拉，不要把十几个周次挤成一排 pill。课表底部放「第 X 周概览」卡片，显示课程数、上课天数和今天的课程或休息提示，别让底部空着。
- **设置页**：顶部是当前账号卡片（备注、打码学号、编辑备注）；账号区提供切换账号、账号管理和退出登录，切换账号先弹确认，确认后才退出到登录页；账号管理可修改备注、移除账号及对应缓存。外观区用三段胶囊选择浅色 / 深色 / 跟随系统（默认跟随系统），并提供液态玻璃开关（默认开启）；主题胶囊和 2/7 列胶囊共用 `PillSegmentedControl`，支持点击和拖动。学校区提供「作息时间表」，点开是 14 行上课 / 课间操 / 归寝 / 坐班时间。数据区只清当前账号的课表缓存。反馈区提供 Bug / 建议 / 新功能三类反馈，可打开 GitHub Issue；邮件反馈提供「复制邮箱地址」和「打开网页版 QQ 邮箱」两个选项，后者会先自动复制地址再打开 `https://mail.qq.com/`；反馈面板底部有可展开的「反馈用词」说明，内容与 `../docs/课表术语.md` 对齐。反馈页顶部是「金数据问卷（低门槛）」：点击后通过系统分享（`ACTION_SEND`）把公开问卷短链 `https://jsj.top/f/aVnsGz` 发到微信（文件传输助手或好友），在微信里点开填写；浏览器填写入口用 `https://tmhltxtq.jsjform.com/f/aVnsGz`；URL 自动带 `x_field_1=潮汐版本|Android 版本|机型`，用户只需在问卷里选类型、写一句话。关于区提供检查更新和关于潮汐。清缓存、退出登录仍要确认。
- **更新面板**：点「检查更新」从底部弹出 `UpdateSheet`。顶部先选 Android / Windows；Android 显示检查状态和 GitHub APK 下载，Windows 显示从最新 Release 动态解析的 Windows 版本和安装包下载（资产名 `Windows_X64_<版本>.exe`），不要硬编码版本号。有新版本时面板里显示「新版本更新日志」手风琴（300ms、`CubicBezier(0.16, 1.0, 0.3, 1.0)`，箭头与内容同曲线同时长）。下半部分是方式二「让豆包帮忙」，用深色等宽代码块展示对应平台的提示词，右上角复制按钮，复制后显示「已复制」。提示词来自 `ProjectLinks`，只包含仓库地址和下载要求、不写死版本号；周围说明保持亲和，不使用开发者式的生硬语气。
- **启动更新提示**：冷启动先渲染本地缓存；首帧后在后台静默检查 GitHub（8 秒超时，失败不提示、不重试、不重复请求）。发现新版本时弹自绘 toast（10 秒倒计时、可关闭、外部点击关闭、稍后/前往/本次忽略此版本）；忽略的版本存在全局 `tide_update` 里，换账号仍生效，只有更新的版本才会再次提醒。「前往」打开根级 `UpdateSheet`。
- **液态玻璃**：用 `GlassSurface`（半透明蓝调渐变 + 顶缘高光 + 蓝色边缘 + 柔和阴影 + 9 秒移动流光）和 `LiquidBackground`（低饱和蓝 / 青流动光晕）；只用在卡片 / 顶部 / 弹层，不要给课表网格大面积加模糊。关闭时回退实色，保证可读性和旧设备性能。
- **加载 / 空 / 错误**：三态都要设计。缓存存在时先显示缓存，不要白屏等网络。
- **动效**：页面进入用轻微 fade + slide；按压缩放 0.97；不要弹跳式过度动画；不要为了动而动。
- **导航**：一期只有课表和设置两个去处，优先顶栏入口，不要为了「像 App」硬加 2 个 tab 的底部导航。层级要让人随时知道「我在哪、怎么回去」。
- **不要**：紫蓝渐变、随机玻璃卡、无意义光斑、满屏悬浮小组件、超大圆角、过多 pill / badge、假数据统计卡、英文装饰字。

### 7.4 文案与品牌

- 界面语言全中文。
- App 名字「潮汐」；界面里不要出现 `TidengSchedule` 字样。
- 应用图标已接入：源图 `../design/app-icon.jpg`（蓝色潮汐波浪 + 月亮 + 课表色块，1280×1306）。已生成 `mipmap-mdpi~xxxhdpi/ic_launcher.png`、`drawable-nodpi/ic_launcher_foreground.png` 和 adaptive icon，替换旧的矢量波浪。登录页、加载态和关于页用 `BrandMark` 读取 `drawable-nodpi/app_icon_ui.png`；源图保留，后续改图标从它重新生成。不要改回旧的矢量波浪。
- 不写空话（「解锁你的潜力」「一站式智慧校园」之类）；按钮文案直接说动作：「登录」「刷新课表」「清除缓存」「退出登录」。
- 不用 emoji。

## 8. 构建与验证

### 8.1 环境

- 项目目录：`D:\Develop\TidengSchedule\Android`（仓库根目录：`D:\Develop\TidengSchedule`）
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

已有 `TimetableParserTest`（3 个用例：第 14 周 8 条课、postback body、`form.submit()` 分支）和 `UpdateCheckerTest`（3 个用例：版本比较、学号打码）。改解析器或更新检查必须跑 `./gradlew testDebugUnitTest`；测试样本不要包含学号、姓名等个人信息。

### 8.3 验证顺序（每次交付都按这个顺序）

1. 编译过。
2. 模拟器或真机打开，能看到验证码图。
3. 用真账号登录，看到 8 条课，且默认周次等于学校页面的 `ddl_周数` 选中值。
4. 切换周次，课表跟着变；再切回学校当前周，数据正确。
5. 杀掉进程重开，课表还在（本地缓存生效），且默认仍停在 `schoolWeek`。
6. 两节课程（1-2 / 3-4 / 5-6 / 7-8 / 9-10）占一个节次格；四节课程（1-4 / 5-8）跨两个相邻节次格；空白格和课程块同高。课程块不显示节次；四节课程块的信息顺序是课名、老师、教室，教室信息在教室号前换行且教室号完整可见；两节课程块也显示教室信息，用一行紧凑写法，教室号和备注优先、楼栋靠后。
7. 设置页切浅色 / 深色 / 跟随系统，界面和系统栏图标跟着变；杀进程重开设置还在。
8. 液态玻璃开 / 关时，卡片和背景在玻璃 / 实色间切换；关闭后文字仍然清晰。
9. 设置 → 学校 → 作息时间表，能看到完整 14 行时间表（含课间操、归寝、坐班时间）。
10. 登录页顶部是真实应用图标；有保存账号时能看到「常用账号」横排卡片，点一下自动填学号，密码仍需手输。
11. 验证码图片和输入框横排；真机点验证码输入框，键盘弹出后输入框仍可见（MuMu 的搜狗输入法窗口可能高度为 0，模拟器截不到软键盘状态，必须再用真机确认）。
12. 设置 → 检查更新，底部弹出更新面板；Android / Windows 切换可用，两个平台都能打开对应下载页；提示词右上角复制后显示「已复制」，内容含仓库地址和对应文件名。
13. 设置 → 账号管理，可以修改备注、移除账号；点「切换账号」先弹出确认框，确认后才回到登录页，已保存账号和课表缓存仍在。
14. 账号备注和切换账号的 AlertDialog 是蓝白品牌 surface，不出现 Material 默认的粉红色调。
15. 课表顶部 2 列 / 5 列 / 7 列胶囊切换可用：指示块弹簧滑动并轻微回弹；2 列保留横向滚动和完整老师 / 教室信息；5 列严格五等分、7 列严格七等分，必须一次看到对应列数，不能因最小列宽缩成 4 列 / 5 列；5 列字号 13/11/10sp，7 列字号 12/11/10sp。
16. 课程块不显示「第 X-X 节」；点击课程后底部详情仍显示节次。周六、周日表头也要显示日期（如 12/12、12/13）。
17. 课表底部「第 X 周概览」显示课程数、上课天数和日期关系；如果第 14 周是下周，要明确写「今天是 X 月 X 日 周 X，属于第 13 周；第 14 周从 X 月 X 日开始」，不能显示「今天没有课」。设置按钮进入设置页有滑入淡出动画。
18. 设置 → 关于 → 平台，能看到 Android 与 Windows 的版本和 Windows 安装包入口；iOS 暂时无法上线。
19. 主题浅色 / 深色 / 跟随系统使用三段胶囊；点击或拖动都能切换，指示块弹簧滑动并轻微回弹，没有底部阴影。
20. 设置 → 反馈与建议，能选 Bug / 建议 / 新功能；「在 GitHub 提 Issue」打开预填标题和正文的 GitHub 新建 Issue 页面；邮件反馈可「复制邮箱地址」，或「打开网页版 QQ 邮箱」并自动复制地址。
21. 跟随系统主题时，从手机控制中心切换深色 / 浅色，界面颜色平滑过渡，不出现硬切或闪白；切换后当前页面状态保留。
22. 反馈 → 金数据问卷：点按钮通过系统分享把问卷链接发到微信，文件传输助手或好友里点开填写；不想走微信时可用浏览器填写；后台导出时扩展属性列能看到潮汐版本、Android 版本和机型。

第 1 步由 Agent 跑；第 2 步有模拟器就先自测；第 3–5 步必须用户拿真账号验证；第 10–13 步涉及账号和更新，至少要在模拟器里走一遍 UI。每完成一个模块（网络层 / 解析层 / 登录页 / 课表页），先告诉用户「要验证什么」，等用户跑完再往下做。

### 8.4 已知构建问题

- 首次 `./gradlew --version` 可能在下载 Gradle 发行版时 SSL 断流。先确认网络；本机已有缓存：
  `C:\Users\TestUser\.gradle\wrapper\dists\gradle-9.6.0-bin`
  不要因为下载失败就改 Gradle 版本或删缓存。
- 不要应用 `org.jetbrains.kotlin.android`：AGP 9 会直接报错「no longer required for Kotlin support」。只用 `org.jetbrains.kotlin.plugin.compose`。
- 本机曾出现 Gradle 依赖缓存里的 POM/AAR 为 NUL 或截断，报「前言中不允许有内容 / Unexpected end of ZLIB input stream」。处理方式：停掉 Gradle 守护进程，清理 `~/.gradle/caches/modules-2` 后重拉；不要改项目里的 AGP / Kotlin / Compose 版本。
- 构建失败时报告完整错误，不要静默降级依赖或跳过检查。

## 9. 一期范围

### 做

- 登录（验证码手填）。登录页提示：首次登录必须确认学校 AIC 服务器已开启；服务器关闭时等待学校开启；登录成功、课表缓存后，日常查看课表无需 AIC 在线。
- 本地账号缓存：登录成功后记住学号，登录页可直接选择账号；支持备注、账号管理和切换账号；密码不保存。
- 课表缓存按账号隔离，切换账号不串课表。
- 抓课表并本地缓存；进入默认显示学校当前周。
- 周次切换：可切到学校 `ddl_周数` 里的其他周，按周缓存；进入后在后台静默补齐全学期，优先前一周、后一周，再之后所有周，最后之前所有周。
- 课表网格按 1-2 / 3-4 / 5-6 / 7-8 / 9-10 节次格绘制；两节课程占 1 个节次格，四节课程跨 2 个相邻节次格；3-4 在上午时段，9-10 在晚上时段。
- 课程块显示课名、老师和完整教室；四节课程块的教室信息从教室号前换行，两节课程块显示一行紧凑教室信息（教室号优先）。
- 课表顶部 2 列 / 5 列 / 7 列切换，带列宽过渡动画；底部本周概览显示课程数、上课天数和今天课程。
- 设置页进入 / 退出有滑入淡出动画。
- 浅色 / 深色 / 跟随系统用三段胶囊切换；设置页提供 GitHub Issue 和邮件反馈，邮件可复制地址或打开网页版 QQ 邮箱。
- 设置页可查看学校作息时间表（上课、课间操、归寝、坐班时间）。
- 设置页能清当前账号缓存、切换账号、退出登录。
- 检查更新底部面板：Android / Windows 平台切换，各带安装包下载 + 豆包提示词复制兜底。
- 关于页：版本、GitHub 链接、隐私说明。
- 浅色 / 深色 / 跟随系统主题，默认跟随系统。
- 液态玻璃开关，默认开启，可关闭。
- 几处要好看：登录页、课表页、设置页、2 列 / 5 列 / 7 列切换、底部概览、更新面板、空态、加载态。

### 不做（二期再说）

- 验证码自动识别。
- 学期切换（周次切换已纳入一期，学期切换仍不做）。
- 上课提醒推送。
- 桌面小组件。
- 网页端暂不做；Windows 桌面版已单独提供；iOS 暂时无法上线。

不要提前做「不做」清单里的东西；不要为了二期先加开关、抽象层或占位页面。

## 10. 协作方式

- 全程中文交流；代码注释用中文。
- 每完成一个模块，先说明「这一版验证什么、怎么验证」，等用户真账号跑完再继续。
- 涉及学校协议（地址、字段名、加密、判定规则）的改动，先问用户；不要凭猜测「修一下试试」。
- 发现文档和代码不一致：先报告，不要静默改协议；以实测代码和本文件第 4、5 节为准。
- 本文件经用户确认后，即可按一期范围开始写功能；大改前先对齐。
