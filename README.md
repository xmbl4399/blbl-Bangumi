# blbl-Bangumi

一个第三方哔哩哔哩安卓 App，支持触摸、遥控，以及安卓5，适用于平板、TV、车机等设备。

本仓库是基于 [cat3399/blbl](https://github.com/cat3399/blbl) 的**追番向二改版**，Fork 仓库：[github.com/xmbl4399/blbl-Bangumi](https://github.com/xmbl4399/blbl-Bangumi)。

## 二改说明：相对上游究竟改了什么

### 基线

| 项 | 值 |
|---|---|
| 上游 | `cat3399/blbl` main 分支提交 `cd09bd9`（“update CHANGELOG”，版本 v0.1.29） |
| 本仓库 | v0.1.29.6（versionCode 1296） |
| 提交数 | 上游基线之后 **46 个提交**，全部为本仓库作者提交 |
| 代码量 | **46 个文件改动，+2232 / −65 行**，其中新增文件 14 个 |
| 与上游同步状态 | 上游 main 至今没有新提交，本仓库 **0 落后** |

以上数字可自行核对：

```
git log  --oneline cd09bd9..HEAD
git diff --stat     cd09bd9..HEAD
```

### 一句话概括

上游是一个**通用 B 站客户端**（推荐 / 热门 / 番剧 / 影视 / 动态 / 直播 / 我的），番剧只有 B 站自己的 PGC 内容。
本版本把它变成**追番客户端**：新增一套与 B 站 PGC 完全无关的 **bangumi.tv 数据层**（首页周历新番表 + 7 个分类 tab × 年份流式加载 × 全页评分排序 × 点卡片直达搜索），并顺手修掉上游在 TV / 大屏 / 低配设备上的几个真实体验问题（Android 15 状态栏压内容、切分类主线程卡顿、封面按原图解码吃内存），最后补上系统媒体会话（车机方向盘 / 蓝牙耳机控制）；界面缩放改为按屏幕长边自适应（与 newBV 同口径）。

> 全量清单，**没有省略项**。每一节都标了「类型」：⭐核心二改 / 体验优化 / 系统适配 / 性能 / 默认值（作者偏好） / 工程。

---

### 一、⭐核心二改：新增 bangumi.tv 新番表（上游没有的功能）

**动机**：上游只能看 B 站自己的番剧区。日常追番的实际需求是按年浏览全量番剧、看 bgm 评分、按流派筛，而 B 站新番表既不全也不给评分——所以直接换了数据源。

数据层与 UI 层全部为新增文件，不修改上游任何既有逻辑：

| 新增文件 | 行数 | 职责 |
|---|---|---|
| `core/api/BangumiApi.kt` | 347 | bgm.tv 数据层：按月分页、缓存、tag 解析、错误回退 |
| `feature/home/BangumiCalendarFragment.kt` | 640 | 新番表页面：双顶栏、流式加载、焦点恢复、下拉刷新 |
| `feature/home/BangumiCalendarAdapter.kt` | 198 | 卡片渲染：封面 / tag / 评分徽章 / 话数 |
| `core/model/BangumiCalendar.kt` | 52 | 数据模型 |
| `core/ui/DividedTabLayout.kt` | 138 | 年份栏（带弱感知分隔的 TabLayout） |
| `fragment_bangumi_calendar.xml`、`item_bangumi_calendar_header.xml`、`bg_bangumi_tag.xml`、`bg_score_badge_*.xml` | — | 布局与 drawable |

**7 个分类 tab（`BangumiCalendarMode`）**

| Tab | bgm 数据（type / cat） | 备注 |
|---|---|---|
| TV动画 | `2 / 1` | 纯 TV 番剧，全页唯一显示「已播进度」的 tab |
| 其他动画 | `2 / 5 ∪ 2 ∪ 3` | WEB + OVA + 剧场版三分类合并、按评分归并去重 |
| 日剧 | `6 / 1` | |
| 欧美剧 | `6 / 2` | |
| 华语剧 | `6 / 3` | |
| 韩剧 | `6 / 6001` | bgm 无「韩剧」分类，从电视剧里按 `meta_tags` 含「韩国」过滤 |
| 电影 | `6 / 6002` | |

**行为细节**

- **年份流式加载**：年份栏 2006 起（更早的年份意义不大），当前年份从当前月往前逐月追加；不再是季度切换栏（季度栏占空间、切换慢，已放弃，见第七节）。首屏拿到当月数据即停转圈，后续月份静默追加。
- **全页统一评分排序**：`score` 降序，无评分条目按日期垫底。**不用 bgm 的 `sort=rank`**——服务端会截断（实测 2026-08 cat=3：不带 sort 返 11 条，带 `sort=rank` 只返 3 条）。
- **零二次请求**：不拉 `/v0/episodes`，卡片只显示总话数（除 TV动画 的进度），一个月份 = 一次列表请求。
- **缓存**：`browse_{type}_{cat}_{year}_{month}_v6.json`，当年 12 小时 / 历史年份 30 天（省 12 倍请求）；网络失败自动回退到过期缓存；「隐藏无评分」开关联动清空全部缓存。
- **独立网络栈**：bgm 与 B 站风控体系无关，用独立 `OkHttpClient`（不带 B站 UA / Referer / Origin 拦截器），connect 12s / read 60s；封面 CDN（`lain.bgm.tv`）走另一个不带 B站 头的客户端。
- **流派 tag 双层白名单**：Tier1 题材 27 词（奇幻/战斗/恋爱/日常/校园/科幻/喜剧/玄幻/冒险/悬疑/百合/穿越/运动/音乐/历史/剧情/后宫/武侠/推理/职场/机战/美食/萌系/BL/恐怖/惊悚/耽美）+ Tier2 来源·受众 12 词（漫画改/原创/小说改/游戏改/少年向/青年向/子供向/女性向/少女向/同人/影视改/乙女）。词表取自 bgm 列表接口的真实受控词表（四年 937 条去重仅 53 词），原 46 词单层表里 39 词在列表数据零命中。覆盖率实测 2023=90.3% / 2024=90.0% / 2025=90.5% / 2026=94.6%。三次元 tab 不显示 tag。
- **候选池构造**：`tags`（按票数降序，内容词主力）在前，`meta_tags` 并集去重在后——`meta_tags` 会塞平台/地区词挤掉题材词，且服务端有重复 bug（60 条里 21 条重复）。
- **卡片视觉**：流派 tag 纵向两行、深底加描边；评分徽章 ≥7 金色并加描边（遥控距离下可辨）。
- **封面精度**：按设置选 bgm 图片变体（small 200px / medium common-400 / large 800px），缓存存原始 JSON 而非解析结果。
- **交互**：点卡片 → 带着番名跳 B 站站内搜索（优先 `name_cn`，否则 `name`）；**搜索页按返回会回到新番表并恢复被打开的那个卡片的焦点**（`MainActivity.navigateToSearch` + `SearchFragment.searchKeyword`，含 fragment 未初始化时的关键词缓存）。长按卡片复制完整原始标题（不受标题截断影响）。
- **空态**：「暂无数据，下拉刷新重试」；下拉刷新强制重拉当月。

### 二、⭐核心二改：主页 tab 结构重排（新增「新番表」周历，排在 TV动画 前）

| | 上游 | 本版本 |
|---|---|---|
| tab | 推荐 / 热门 / 番剧 / 影视（4 个，均为 B 站 PGC 或推荐流） | 推荐 / 热门 / **新番表** / **TV动画** / **日剧** / **欧美剧** / **华语剧** / **韩剧** / **电影** / **其他动画**（10 个，后 8 个是 bgm 数据；其他动画在最右侧） |

- **新番表（周历）**：首页「新番表」tab 位于 **TV动画** 之前，数据来自 `GET https://api.bgm.tv/calendar`。复用 `feature/home/BangumiCalendarFragment` 的网格 / D-pad 焦点 / 搜索返回恢复体系（`newWeeklyInstance()`，隐藏年份栏）：按「今天 → 往前回溯」展示 7 天分组，今天分组标题用强调色加粗高亮，组内保留接口原序（不按评分重排）；日历接口不返回 tag / 集数，卡片只显示封面、标题、评分。原始 JSON 落盘缓存 1 小时，下拉刷新 / 刷新键 / 重选 tab 走 `force=true` 强制重拉，失败回退过期缓存；「隐藏无评分」在解析时过滤（切回设置后立即重新过滤，无需重拉网络）；点卡片仍跳站内搜索并支持返回焦点恢复。
- **其他动画位置**：`HomeTabs.all` 顺序调整为「… 韩剧 → 电影 → 其他动画」，默认列表同步；已保存过主页 tab 的用户由 `HomeTabs.all` 统一决定显示顺序，其他动画同样排到最右侧电影之后。
- **默认每行卡片数**：新番表 / TV动画 / 其他动画等番剧·电视剧页默认 **6 列**（与 newBV 默认一致，1~9 可调；已手动改过列数的用户保留自己的设置）。
- **老用户迁移**：旧版本已自定义过主页 tab 的用户，首次读取时一次性把 `bangumi_weekly` 插到 `bangumi_calendar`（TV动画）前面；手动保存过设置后不再迁移（取消勾选后不会被重新加回）。
- 上游的「番剧」「影视」两个 tab **保留但默认隐藏**，可在设置里勾回（`HomeTabs` 里标注为「源 app 官方页」）。
- 默认顺序与新 tab 的默认可见性写在 `AppPrefs.DEFAULT_HOME_VISIBLE_TABS`，用户改过就以用户设置为准。
- 相关文件：`HomePagerAdapter.kt`、`BangumiCalendarFragment.kt`、`BangumiCalendarAdapter.kt`、`BangumiApi.kt`（`weeklyCalendar` / `parseWeeklyCalendar`）、`BangumiCalendar.kt`（`BangumiWeekday`）、`AppPrefs.kt`、`SettingsInteractionHandler.kt`、`fragment_home.xml`。

### 二点五、体验优化：界面缩放按屏幕分辨率自适应（与 newBV 同口径）

- `UiDensity` 原按**短边**（1080p@1.5 基准）归一化，现改为与 newBV-Bangumi 一致的**长边**自适应：`720P=1.0 / 1080P=1.5 / 1440P=2.0 / 4K=3.0`，逻辑宽度恒定约 1280dp；平板 / 折叠屏 / 非 16:9 手机不再因宽高比不同而显得过大或过小，横竖屏切换缩放一致。
- 每次 Activity 创建（含首次启动）自动生效，**不需要首次启动的模式/缩放选择页**；`UiScale.factor` 仍是「设置 → 页面设置 → 界面大小」里的手动倍率（0.70x~1.40x），叠加在自动适配之上，手动改过不会被覆盖。

### 三、⭐新增功能：系统媒体会话（车机 / 蓝牙耳机 / 通知栏媒体卡片）

**动机**：上游只在 `PlayerActivity.dispatchKeyEvent` 里处理遥控器按键，**没有 MediaSession**——所以车机方向盘、蓝牙耳机、系统语音助手的播放/暂停/上一集/下一集全部无效。

- 新增 `feature/player/PlayerMediaSession.kt`（60 行）：`MediaSession` + `ForwardingPlayer`，绑定 ExoPlayer，`setSessionActivity` 指向播放页（点媒体卡片回播放页）。
- `PlayerActivity` +19 行：引擎就绪时创建会话、`onDestroy` 释放；播放状态、标题、进度同步到系统。
- `app/build.gradle.kts` +1：`androidx.media3:media3-session`。
- 按键语义**复用既有连播逻辑**：媒体键「下一集」= 用户主动切集（走 `playNextByPlaybackMode`），「上一集」= 3 秒内忽略、超过 3 秒回开头。
- 已知边界：IJK 引擎（第三方插件）不走 media3，此时无会话——预期行为；TV 遥控器按键本来就走 Activity，行为不变，所以**纯电视场景感知为 0**，价值在车机/耳机/平板。
- 已在 Android 11 模拟器实测：`dumpsys media_session` 可见 `blbl.cat3399` 会话、`state=3`（播放中）、`actions` 含 SKIP_TO_NEXT/PREVIOUS，注入 `KEYCODE_MEDIA_NEXT` 确实切到下一集并继续播放。

### 四、系统适配：Android 15 强制 edge-to-edge

- targetSdk=36 起系统强制 edge-to-edge，上游 `setDecorFitsSystemWindows(true)` 失效 → **非全屏时状态栏/导航栏压住内容**（顶部 tab 被状态栏遮一半）。
- 修法：`BaseActivity.applySystemBarInsetsPadding()` 手动给 `android.R.id.content` 加 `systemBars` insets padding（全屏时 padding 0，等效“App 整体变矮”），全屏开关切换时由 `WindowDisplayPolicy.requestApplyInsets` 触发重算。
- 涉及：`BaseActivity.kt`(+29)、`themes.xml`、`styles.xml`、`colors.xml`。

### 五、性能与内存（三处实测修复）

| 问题 | 上游行为 | 本版本 |
|---|---|---|
| 切分类卡顿（P0-2） | 主线程同步读缓存 JSON，实测 `Skipped 51~155 frames`（0.85~2.6s） | 缓存读盘移入 `Dispatchers.IO`，解析在 `Dispatchers.Default`；切换已无掉帧 |
| 封面内存（P0-1） | 从不采样，任何源图按原尺寸解码 | 按控件实测尺寸算 `inSampleSize` 解码（r/400 封面 400×566=0.92MB → 7 列控件 162×230=0.14MB）；内存缓存键带尺寸档位，避免 5 列/7 列复用错档位位图；等一次 layout 拿真实宽高（`onBind` 时 width=0 会导致整批新建 item 失效） |
| 首屏等待 | 当季进度阻塞首屏约 10s、分批串行拉取 | 进度先显缓存后台刷新；月份流式追加；首批数据即停转圈 |

- 涉及：`ImageLoader.kt`(+203)、`BangumiApi.kt`、`BangumiCalendarFragment.kt`。

### 六、交互与遥控细节

- **跨列 header 的 D-pad 上行**：新番表首行是「分类栏 / 年份栏」跨整行的 header，上游 `DpadGridController` 只把 `spanGroup 0` 当顶部行，导致卡片行按「上」键出不去。新增配置项 `topHeaderGroups`，header 后的第一个卡片组也视为顶部行。
- 双顶栏紧凑化：分类栏与年份栏各自**居中密排**（不再左右铺满留白）；年份之间用 `DividedTabLayout` 加弱感知分隔，选中态更明显。
- 登录、弹幕、动态、直播、搜索、播放器内核等页面**未改动**。

### 七、默认值与行为差异（作者偏好，可自行改回）

| 项 | 上游默认 | 本版本默认 | 性质 |
|---|---|---|---|
| 强调色 | 紫 | B站蓝提亮版 `#00ADE8` | 作者偏好 |
| 播放前打开详情页 | 开 | **关**（点卡片直接进播放，少一步） | 作者偏好 |
| 启动全屏 | 开 | **关**（默认非全屏，配合第四节 insets 适配） | 作者偏好 |
| 每行卡片数 | 页面 4 / 动态页 3 / 番剧·电视剧 6（上限 6） | 页面 **5** / 动态页 **4** / 番剧·电视剧 **6**（含新番表，与 newBV 默认一致；上限 9） | 作者偏好 |
| 隐藏无评分条目 | 无此设置 | **默认开启**，且**全局生效**（含动画页），切换时清空全部页面缓存 | 体验优化 |
| 卡片标题截断 | 完整 `name` | `name_cn` 为空且 `name` 含 `" - "` 时只显示主标题（复制/搜索仍用完整标题） | 体验优化 |

### 八、工程与发行渠道（独立发行必需）

| 改动 | 说明 |
|---|---|
| 检查更新地址 | 从 `cat3399.top/blbl/*.apk` 切到本仓库 GitHub Releases（`blbl-android-<版本>-<debug\|release>.apk`），CHANGELOG 走 `raw.githubusercontent.com` |
| 下载镜像 fallback | 直连失败按序降级 `ghproxy.net` → `gh-proxy.com`（国内直连 github.com 常超时） |
| 仓库改名 | `blbl` → `blbl-Bangumi` 全链路同步（README、更新地址、Actions） |
| 版本号 | 对齐上游 v0.1.29 起点，二改用迭代后缀 `0.1.29.1 → .2 → .3 → .4 → .5-bgm → .6`（versionCode 1291→1296），避免与上游版本混淆；**开发期中间版本**在 CHANGELOG 里另有 0.1.30 / 0.1.31 / 0.1.32 条目 |
| Gradle JVM 堆 | `-Xmx2g` → `-Xmx3g`（本机 release 的 R8 + 资源压缩内存峰值高） |

### 九、曾实现后放弃（作者决策，不要再提）

- **已播集数进度（全部 tab）**：早期用 `/v0/episodes` 按 `airdate ≤ 今天` 算「8/12 集」，为守住「零二次请求」全删；现在只有 TV动画 的进度缓存，其余 tab 只显示总话数。
- **季度切换栏（80+ 季度）**：改用年份流式更直观，季度栏占空间且切换慢。
- **三次元 tag 白名单**：日剧/电影早期共用动画词表常为空，回归「仅动画显示 tag」。
- **bangumi token（NSFW / 未公开条目）**：实测价值低，设置项、缓存、请求头已整体清理。

### 十、明确没动的部分

播放器内核（Media3 ExoPlayer / Ijkplayer 插件）、登录与鉴权、弹幕、评论区、动态、直播、搜索页本体、B 站 PGC 页面（番剧/影视 tab 原样保留，只是默认隐藏）。所有 B 站接口、风控、PCDN 相关逻辑均未修改。

---

## 界面预览

**推荐页**
![推荐页](./example-pic/推荐页.png)

**分类页**
![分类页](./example-pic/分类页.png)

**动态页**
![动态页](./example-pic/动态页.png)

**直播页**
![直播页](./example-pic/直播页.png)

**我的页**
![我的页](./example-pic/我的页.png)

**搜索页**
![搜索页](./example-pic/搜索页.png)

**追番**
![追番](./example-pic/追番.png)

**TV动画（⭐二改，主页 tab 全貌；截图为加入新番表前的 9 tab）**
![TV动画](./example-pic/TV动画.png)

**日剧（⭐二改）**
![日剧](./example-pic/日剧.png)

**欧美剧（⭐二改）**
![欧美剧](./example-pic/欧美剧.png)

**视频播放页**
![视频播放页](./example-pic/视频播放页.png)

## 功能概览

- 侧边栏导航：搜索 / 推荐 / 分类 / 动态 / 直播 / 我的
- **首页 10 tab**：推荐 / 热门 / **新番表** / TV动画 / 日剧 / 欧美剧 / 华语剧 / 韩剧 / 电影 / 其他动画（番剧 / 影视默认隐藏可勾回；默认每行 6 列）
- **bgm.tv 周历新番表**：「今天 → 往前回溯」7 天分组、今天标题高亮、1 小时缓存
- **bgm.tv 分类新番表**：7 分类 × 年份流式、评分排序、流派 tag、点卡片直达站内搜索
- **界面自适应缩放**：按屏幕长边自适应（720P=1.0 基准，逻辑宽度约 1280dp），手动倍率可叠加
- 扫码登录入口
- 视频播放：Media3(ExoPlayer)，支持分辨率 / 编码 / 倍速 / 字幕 / 弹幕等设置
- **系统媒体会话**：车机方向盘 / 蓝牙耳机 / 通知栏媒体卡片的播放、上一集、下一集
- 设置页：播放与弹幕偏好、主页显示页面、每行卡片数、**隐藏无评分条目**等

## 技术栈

- Kotlin + AndroidX + ViewBinding
- Media3(ExoPlayer) / [Ijkplayer](https://github.com/cat3399/ijkplayer) / **Media3 Session**
- OkHttp（bgm.tv 数据层使用独立客户端）
- Protobuf-lite
- Material / RecyclerView / ViewPager2

## 构建

环境要求：JDK 17，Android SDK（compileSdk 36）。

调试包：

```
./gradlew assembleDebug
```

发布包（已开启 R8 混淆 + 资源压缩）：

```
./gradlew assembleRelease
```

可选版本参数（本地或 CI）：

```
./gradlew assembleRelease -PversionName=0.1.1 -PversionCode=2
```

## 临时更新方案
**目前在代码中内置了国内环境可直接访问的直链,用于在测试阶段方便的覆盖更新,待后续稳定之后将会移除**,介意者请从release中下载action编译的安装包

## GitHub Actions

仓库包含两套手动触发的工作流：

- Android Debug：手动输入 `version_name`
- Android Release：同上，额外需要签名 Secrets

需要在仓库 Secrets 中配置：

- `RELEASE_KEYSTORE_BASE64`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

## 感谢

- https://github.com/SocialSisterYi/bilibili-API-collect B站API收集整理
- https://github.com/bangumi/api bangumi.tv（bgm.tv）开放 API 与数据
- https://github.com/xiaye13579/BBLL 优秀的页面设计和操作逻辑，本项目绝大部分页面和操作逻辑都是抄袭BBLL🥰
- https://github.com/bggRGjQaUbCoE/PiliPlus 部分关键功能参考了Piliplus的逻辑
- https://github.com/debugly/ijkplayer 感谢debugly大佬移植的ijkplayer
- https://github.com/cat3399/blbl 上游项目
- 开源第三方B站客户端
- 群友们的详细测试与反馈

## 免责声明

> 不得利用本项目进行任何非法活动。 不得干扰B站的正常运营。 不得传播恶意软件或病毒。 此外，为降低法律风险

1. 🚫禁止在官方平台（b站）及官方账号区域（如b站微博评论区）宣传本项目
2. 🚫禁止在微信公众号平台宣传本项目
3. 🚫禁止利用本项目牟利，本项目无任何盈利行为，第三方盈利与本项目无关

代码都是codex写的，如有问题请联系https://openai.com/ 😤
