# 梨园行 Android TV Java Native 版开发规格说明书（SPEC）

## 1. 文档控制

| 项目 | 内容 |
|---|---|
| 文档状态 | 已实现基线（As-Built Specification） |
| 生成日期 | 2026-07-18 |
| 产品名称 | 梨园行 TV |
| 当前版本 | 1.0.3（versionCode 4） |
| 应用包名 | `com.bigsinger.liyuanhang` |
| 代码基线 | 源码基线 `5d7297f`；功能基线提交 `2dd0db9` |
| 最低系统 | Android 4.2 / API 17 |
| 目标系统 | Android API 34 |
| 开发语言 | Java |
| UI 技术 | Android 原生 View，运行时以 Java 构建布局 |
| 播放技术 | ExoPlayer 2.19.1，HLS |
| 主设计画布 | 1920 × 1080，横屏 |
| 主要输入设备 | 电视遥控器方向键、确定键、返回键 |
| Release 产物 | `release/liyuanhang-release-1.0.3.apk` |

本文不是未来设想，而是对当前 1.0.3 源码、构建配置、接口行为和已完成验收的完整记录。后续修改若改变功能、接口、遥控器行为、兼容范围或发布方式，应同步更新本文。

## 2. 产品目标与范围

### 2.1 核心目标

梨园行 TV 是原梨园行戏曲应用的独立 Java Native 电视端复刻。它保留原数据服务、内容分类、专辑、剧集、图片和播放地址，重新实现适合电视距离观看及实体遥控器操作的用户界面。

必须满足以下目标：

1. 页面不依赖触摸操作，所有主流程均可用标准遥控器完成。
2. 上、下、左、右按键确定性移动焦点；确定键激活当前项目；返回键按页面层级回退。
3. 首页、分类、搜索、个人内容、专辑详情、播放和播放侧栏形成完整闭环。
4. 继续使用原服务端数据契约，不改变服务端栏目和内容组织。
5. 服务所有者构建对服务端成功返回的播放地址执行完整播放。
6. Manifest、依赖和代码声明兼容 Android 4.2 / API 17 及以上电视或机顶盒；API 17 真机运行仍需设备验收。
7. 1920 × 1080 下保持原视觉比例，并能随屏幕宽度等比适配其他电视分辨率。

### 2.2 非目标

当前版本不包含以下能力：

- 不复刻微信、支付宝、厂商账户或支付 SDK。
- 不实现真实手机号、微信或第三方账号登录。
- 不实现服务端收藏、跨设备历史记录或播放进度同步。
- 不实现后台播放、画中画、下载、投屏或直播 EPG。
- 不提供触摸优先的手机竖屏界面。
- 不修改内容服务的数据结构、分类编码或服务端权限状态。
- 不将短期 HLS 播放地址持久化或打包进 APK。

### 2.3 关键术语

| 术语 | 定义 |
|---|---|
| 专辑（Album） | 一部戏曲节目或剧集集合，是列表和详情页的主要内容单位。 |
| 剧集（Episode） | 专辑下可播放的单个资源，以 `resCode` 请求播放地址。 |
| 剧种（Sect） | 内容分类编码，例如 `yuju`、`jingju`、`hmx`。 |
| 导航行（Navigation Row） | `DpadNavigator` 中按视觉横向排列的一组可聚焦 View。 |
| 所有者全片模式 | `BuildConfig.OWNER_FULL_ACCESS=true` 时，对服务端成功返回的 URL 不执行本地试看截断。 |
| 一级菜单 | 播放页侧栏左列的“历史/剧种”列表。 |
| 二级菜单 | 播放页侧栏右列的专辑列表。 |

## 3. 功能需求

### 3.1 功能需求总表

| 编号 | 需求 | 验收标准 |
|---|---|---|
| FR-001 | 应用可从 Launcher 和 Leanback Launcher 启动 | 两种启动类别均在 Manifest 声明，启动进入首页。 |
| FR-002 | 首页展示真实推荐内容 | 调用推荐接口，成功后展示主卡片及四张副卡片。 |
| FR-003 | 首页展示剧种快捷入口和多个内容板块 | 快捷剧种及动态专辑行可加载、聚焦和进入详情。 |
| FR-004 | 顶部导航支持搜索、我的、精选及剧种分类 | 确定键激活栏目，页面内容随栏目切换。 |
| FR-005 | 页面刷新后保留被激活栏目的焦点 | “我的”“精心策划”“豫剧”等重建页面后焦点不重置。 |
| FR-006 | 搜索不依赖电视输入法 | 用户通过遥控器选择预定义剧种并查看结果。 |
| FR-007 | 详情页展示专辑元数据和剧集 | 图片、名称、剧种、艺术家、评分、描述和剧集列表可见。 |
| FR-008 | 本地收藏可切换 | 收藏状态写入 SharedPreferences，重新进入仍保持。 |
| FR-009 | 本地历史记录可查看 | 播放时记录最后专辑和剧集，“我的”和播放菜单可读取。 |
| FR-010 | 播放页使用实时播放地址播放 HLS | 每次播放/换播重新请求 URL，成功后解码出帧。 |
| FR-011 | 播放全屏支持快退/快进 | 左/右各移动 30 秒，并限制快退不小于 0。 |
| FR-012 | 确定键打开两级播放菜单 | 一级可上下选择，右移/确定进入二级，二级可上下移动和换播。 |
| FR-013 | 返回键按层级回退 | 菜单显示时先关闭菜单；全屏时退出播放器；普通页面返回上一 Activity。 |
| FR-014 | 网络失败时给出可理解状态 | 页面显示加载失败信息；允许缓存的请求优先回退最近成功 JSON。 |
| FR-015 | 所有者构建完整播放 | `OWNER_FULL_ACCESS=true` 时不因 `needBuy/freeFlag/order` 在 180 秒暂停。 |
| FR-016 | 声明 Android 4.2 兼容 | Release Manifest 的 `minSdk` 为 17，依赖和代码通过 Lint API 检查；API 17 真机安装/播放列为待验。 |

### 3.2 非功能需求

| 编号 | 需求 | 设计约束 |
|---|---|---|
| NFR-001 | 遥控器确定性 | 主页、搜索、详情使用显式行模型；播放器使用独立状态机。 |
| NFR-002 | 远距离可读性 | 文字、焦点描边和色彩对比按电视画布设计。 |
| NFR-003 | 多密度一致性 | 布局与字体都按屏幕宽度相对 1920 等比缩放，不混用系统 SP 比例。 |
| NFR-004 | 启动稳定性 | 网络请求异步执行，主线程只更新 UI；无网络时不得崩溃。 |
| NFR-005 | 内存约束 | 图片使用 32 MiB LRU 内存缓存；应用声明 `largeHeap`。 |
| NFR-006 | 升级能力 | 正式包必须持续使用同一生产证书，可覆盖安装上一版本。 |
| NFR-007 | 安全边界 | 仅允许视频 CDN 明文 HTTP；其他网络默认要求 HTTPS。 |
| NFR-008 | 可维护性 | 页面、数据、模型、焦点和 UI 工具分层，播放策略集中管理。 |

## 4. 系统架构

### 4.1 上下文关系

```mermaid
flowchart LR
    Remote["电视遥控器"] --> Activities["原生 Activity / View UI"]
    Activities --> Navigator["DpadNavigator / 播放菜单状态机"]
    Activities --> Repository["Repository"]
    Repository --> ROP["内容 API_ROP"]
    Repository --> UBP["授权 API_UBP"]
    Activities --> Images["ImageLoader"]
    Images --> Photo["图片 CDN"]
    Activities --> Player["ExoPlayer"]
    Player --> Video["HLS 视频 CDN"]
    Repository --> Local["SharedPreferences / JSON Cache"]
```

### 4.2 分层职责

| 层 | 主要类 | 职责 |
|---|---|---|
| 页面层 | `MainActivity`、`SearchActivity`、`DetailActivity`、`PlayerActivity` | 构建页面、处理生命周期、调用仓库、展示状态。 |
| TV 交互层 | `BaseTvActivity`、`DpadNavigator`、`FocusFrame` | 全屏、旧系统 TLS、方向键导航、焦点视觉。 |
| UI 工具层 | `Ui`、`ImageLoader` | 尺寸/文字缩放、复用控件、卡片、图片异步加载。 |
| 数据编排层 | `Repository` | 组织请求参数、解析响应、授权状态、本地收藏和历史。 |
| 网络层 | `RopApi` | POST JSON、请求头、超时、成功码、缓存和主线程回调。 |
| 模型层 | `Album`、`Episode`、`AlbumDetail`、`PlaybackAccess` | 数据对象、兼容字段解析和播放策略。 |
| 播放层 | ExoPlayer 2.19.1 | HLS 准备、缓冲、播放、暂停、Seek、错误回调。 |

### 4.3 Activity 导航

```mermaid
flowchart TD
    Main["MainActivity 首页/分类/我的"] --> Search["SearchActivity 剧种搜索"]
    Main --> Detail["DetailActivity 专辑详情"]
    Search --> Detail
    Detail --> Player["PlayerActivity 全屏播放"]
    Player -->|Back| Detail
    Detail -->|Back| Main
    Search -->|Back| Main
```

页面间通过显式 `Intent` 跳转。`Album` 和 `Episode` 实现 `Serializable`，作为 Intent Extra 传递。若详情页或播放页缺少必要 Extra，应立即 `finish()`，不得进入半初始化状态。

## 5. 工程与构建规格

### 5.1 工程结构

```text
F:\bigsinger\liyuanhang
├── app/
│   ├── build.gradle
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/bigsinger/liyuanhang/
│       │   │   ├── data/
│       │   │   ├── model/
│       │   │   ├── ui/
│       │   │   └── *Activity.java
│       │   └── res/
│       └── test/
├── docs/
├── release/
├── tools/remote-smoke-test.ps1
└── gradlew.bat
```

### 5.2 构建参数

| 参数 | 当前值 |
|---|---|
| Android Gradle Plugin | 8.5.2 |
| Gradle Wrapper | 8.7 |
| compileSdk | 34 |
| minSdk | 17 |
| targetSdk | 34 |
| Java source/target | 11 |
| 构建运行 JDK | JDK 17（当前已验证版本） |
| versionCode | 4 |
| versionName | 1.0.3 |
| minifyEnabled | false |
| AndroidX | 启用 |

### 5.3 依赖

生产依赖仅保留播放所需模块：

- `com.google.android.exoplayer:exoplayer-core:2.19.1`
- `com.google.android.exoplayer:exoplayer-hls:2.19.1`
- `com.google.android.exoplayer:exoplayer-ui:2.19.1`

测试依赖为 `junit:junit:4.13.2`。不得在没有兼容性评估的情况下迁移到提高最低 API 的 Media3 版本。

## 6. 平台兼容规格

### 6.1 Android 4.2—4.4

- API 17—20 使用 `Theme.Holo.Light.NoActionBar.Fullscreen`。
- API 21 及以上通过 `values-v21/styles.xml` 使用 Material 主题。
- `IMMERSIVE_STICKY` 仅在 API 19 及以上加入系统 UI 标志。
- API 17—20 启动时尝试以 `SSLContext("TLSv1.2")` 设置默认 HTTPS Socket Factory；厂商 ROM 不支持时保留系统默认。
- UTF-8 使用 `Charset.forName("UTF-8")`，不调用 API 19 的 `StandardCharsets`。
- 颜色读取使用 `Resources.getColor()`，不调用 API 23 的 `Activity.getColor()`。
- 播放器依赖最低 API 低于应用的 API 17 基线。

### 6.2 Manifest 能力

- 同时声明普通 Launcher 与 Leanback Launcher。
- `android.software.leanback`、`android.hardware.type.television` 均为非必需，允许更多机顶盒安装。
- 触摸屏明确声明非必需。
- 所有 Activity 强制横屏。
- 权限仅包含 `INTERNET` 与 `ACCESS_NETWORK_STATE`。
- 应用全屏、保持屏幕常亮、启用硬件加速。

### 6.3 网络安全配置

`network_security_config.xml` 默认禁止明文流量，仅对 `flytx.daoran.tv` 及子域允许 HTTP，以兼容服务端返回的 HLS 地址。不得扩展为全局允许明文流量。

## 7. 数据模型规格

### 7.1 Album

| 字段 | 类型 | 来源/规则 |
|---|---|---|
| `code` | String | 专辑唯一编码。 |
| `name` | String | 缺失时为“未命名剧目”。 |
| `image` | String | 优先 `imgs.wh169`，其次 `imgs.hd`、`img`。 |
| `portraitImage` | String | 优先 `imgs.wh34`，其次 `imgsec`、横图。 |
| `description` | String | `des`。 |
| `artists` | String | `artistName`。 |
| `sect` | String | 剧种编码。 |
| `total` | int | `totalNum`，默认 1。 |
| `needBuy` | int | 兼容付费标志。 |
| `freeFlag` | int | 兼容免费标志。 |
| `score` | double | 专辑评分。 |

### 7.2 Episode

| 字段 | 类型 | 来源/规则 |
|---|---|---|
| `albumCode` | String | 所属专辑编码。 |
| `code` | String | 播放资源编码 `resCode`。 |
| `name` | String | 剧集名称。 |
| `artists` | String | `artistName`。 |
| `image` | String | 剧集图片。 |
| `durationSeconds` | int | `allTime`。 |
| `index` | int | `sort`。 |
| `freeFlag` | int | 剧集免费标志。 |

### 7.3 本地持久化

SharedPreferences 文件名为 `user`：

| Key | 用途 |
|---|---|
| `anonymous_id` | 首次启动生成的无连字符 UUID，作为匿名 `userId/memberId`。 |
| `favorite_<albumCode>` | 本机收藏布尔值。 |
| `last_album_code/name/image` | 最后播放专辑。 |
| `last_episode_code/name` | 最后播放剧集。 |

收藏和历史均为本地能力，不承诺与服务端同步。卸载应用或清除数据后会丢失。

## 8. 数据服务规格

详细原始契约见 [API_CONTRACT.md](API_CONTRACT.md)。本节规定当前客户端实际调用范围。

### 8.1 固定配置

| 配置 | 值 |
|---|---|
| 内容根地址 | `https://fly.daoran.tv/API_ROP/` |
| 授权根地址 | `https://fly.daoran.tv/API_UBP/` |
| 图片根地址 | `https://ottphoto.daoran.tv/HD/` |
| project | `lyhxcx` |
| item | `y8` |
| nodeCode | `001000` |
| 分辨率参数 px | 2 |
| 成功业务码 | `10000000` |

服务要求一个沿用原客户端的固定兼容请求头，值保留在 `RopApi` 源码中。文档、日志和错误消息不得输出真实用户凭据或短期播放签名。

### 8.2 当前调用接口

#### `recommand/album`

- 用途：首页精选。
- 请求：基础字段加 `count`、`cur=1`、`pageSize=0`。
- 响应：根对象 `data[]` 映射为 Album。
- 缓存：允许。

#### `search/album/list`

- 用途：分类页、搜索页、播放侧栏剧种专辑列表。
- 请求：`cur`、`free=0`、`item`、`pageSize`、单元素 `sect[]`。
- 响应：`pb.dataList[]`。
- 缓存：允许。

#### `album/res/list`

- 用途：详情页剧集列表、侧栏选中专辑后的第一集换播。
- 请求：基础字段加 `albumCode`、`cur=1`、`pageSize=100`。
- 响应：`album` 与 `pb.dataList[]`。
- 缓存：允许。

#### `play/get/playurl`

- 用途：获取即时 HLS URL。
- 请求：基础字段加 `item`、`nodeCode`、`px=2`、`resCode`。
- 响应 URL 优先级：`playUrls.hd`，其次 `playres.playurl`。
- 失败回退：禁止。每次播放与换播都重新请求；但当前 `RopApi` 仍会把成功响应写入通用磁盘缓存，这是已知安全/清理问题。

#### `user/login/init`

- 用途：读取服务端会员状态并保持原数据兼容。
- 请求：渠道、版本、设备型号、平台、项目、分辨率、设备类型及匿名身份。
- 响应：读取 `statusMap.lyhxcx.order > 0` 作为 `memberAuthorized`。
- 失败回退：禁止；当前成功响应仍会被通用逻辑写入磁盘缓存。

### 8.3 网络执行与错误策略

`RopApi` 使用四线程 Executor：

1. 构造 POST JSON，请求超时 10 秒，读取超时 20 秒。
2. HTTP 2xx 后解析 JSON；业务码不是 `10000000` 时视为失败。
3. 当前实现对所有成功响应写入 `cache/rop/<SHA-256>.json`，包括播放和授权响应。
4. `allowCache` 只控制失败时能否读取缓存：推荐、分类、详情允许回退；播放和授权不读取缓存。
5. 最终结果通过主线程 Handler 回调页面。

缓存没有显式 TTL，是“最后成功结果”回退。播放和授权虽然不会从缓存回退，但其成功响应目前仍落盘；后续应把 `writeCache()` 也置于 `allowCache` 条件内，并增加“不产生播放/授权缓存文件”的测试。

## 9. 播放访问策略

播放决策集中在 `PlaybackAccess`，不得在不同页面复制判断逻辑。

### 9.1 决策顺序

1. `OWNER_FULL_ACCESS=true`：完整播放。
2. 服务端会员已授权：完整播放。
3. 专辑 `needBuy==0`：完整播放。
4. 专辑 `freeFlag==1`：完整播放。
5. 当前剧集 `freeFlag==1`：完整播放。
6. 其他情况：本地试看上限 180 秒。

当前 Release 的 `OWNER_FULL_ACCESS` 为 `true`，因此只要服务端返回有效播放 URL 就完整播放；其他标志仍解析和测试，以便未来关闭所有者模式。

### 9.2 试看守卫

播放器每秒检查一次当前进度。仅当策略判断无完整权限且进度达到 `180000ms` 时暂停并显示提示。切换剧集和销毁播放器时必须移除旧回调，避免重复守卫或 Activity 泄漏。

## 10. 全局 UI 规格

### 10.1 画布与尺寸

所有 UI 尺寸以 1920 宽画布为作者坐标：

```text
实际像素 = round(设计值 × 屏幕宽度 / 1920)
```

`Ui.dp()` 名称沿用 Android 习惯，但其语义是“设计画布像素缩放”，不是系统 density dp。

### 10.2 字体

文字大小必须使用与布局相同的画布比例，并通过 `COMPLEX_UNIT_PX` 设置。禁止直接调用默认 `setTextSize(sp)`，否则电视 density 与屏幕像素不匹配时会出现文字只显示半截、上下裁切或按钮溢出。

默认文字行为：

- 白色；
- 垂直居中；
- 单行；
- 超长末尾省略；
- 保留字体 padding；
- 明确需要多行的“我的”卡片和详情描述单独关闭单行限制。

### 10.3 色彩与焦点

| 状态 | 表现 |
|---|---|
| 普通 | 透明按钮背景或深蓝卡片背景。 |
| selected | 青色 `#24B9C0`，表示当前栏目/一级菜单。 |
| focused | 亮青色 `#35C6CB` + 3dp 白色描边。 |
| 卡片 focused | 1.04 倍缩放、白色 5 设计像素圆角描边、110ms 动画。 |
| 次要文字 | `#B8C2D4` 或接近色。 |
| 完整播放状态 | 金色 `#FFD452`。 |

`selected` 与 `focused` 含义不同：selected 表示已激活内容；focused 表示下一次确定键的作用对象。播放二级菜单聚焦右列时，左列仍应保持 selected，帮助用户识别当前剧种。

### 10.4 ScrollView 规则

- ScrollView 自身不可聚焦，焦点只能落在其子项。
- 使用 `FOCUS_AFTER_DESCENDANTS` 的默认子项优先语义。
- 页面与滚动容器关闭 padding 裁切，减少焦点描边被切掉。
- `requestFocus()` 后由系统把目标子项滚入可见区域。

## 11. 页面规格

### 11.1 MainActivity

#### 页面外壳

- 全屏背景：`tv_background`，`CENTER_CROP`。
- 主体：纵向 ScrollView；左右 48、上 20、下 64 设计像素 padding。
- 页面内容可重建，用于精选、分类和“我的”模式。

#### 顶部工具行

从左到右：

1. 剧种编辑：当前显示说明消息，不进入编辑器。
2. 匿名用户：显示缩短后的匿名 ID，确定键进入“我的”。
3. 播放权限状态：所有者模式显示“完整播放已启用”。
4. 设置：显示当前版本和遥控器模式。
5. 弹性空白。
6. 梨园行 Logo。

#### 顶部导航

十项：搜索、我的、精选、精心策划、4K剧院、豫剧、枣梆、黄梅戏、越剧、京剧。

- 搜索启动 SearchActivity，不重建首页。
- 我的重建为本地个人内容。
- 精选/精心策划/4K剧院当前共享精选内容，但分别保留选中状态。
- 剧种项加载对应分类全部剧目。

当确定键触发页面重建时，必须把新建的同索引 Tab 写入 `focusAfterRebuild`。导航重建完成后 `post(requestFocus)` 并滚回顶部。异步追加内容行时，如果当前焦点仍附着在窗口，不得主动重置。

#### 精选模式

加载顺序：

1. 显示加载提示。
2. 请求 12 个推荐专辑。
3. 第一项作为 840 × 410 主卡片。
4. 后四项作为两行、每行两张 410 × 195 副卡片。
5. 添加“我常看的剧种”六个彩色入口。
6. 顺序请求豫剧、京剧、河北梆子、越剧、黄梅戏、锡剧，每类最多五张卡片。
7. 最后添加“返回顶部”。

任何为空的动态板块可跳过，不应产生空焦点行。

#### 分类模式

- 标题格式：`<剧种> · 全部剧目`。
- 请求第一页 20 个专辑。
- 每行五张 330 ×（180 + 70）卡片。
- 每张卡片进入详情。
- 列表尾部有返回顶部按钮。

#### 我的模式

三张等宽大卡：历史播放、我的收藏、匿名用户。

- 历史播放有记录时进入最后专辑详情，无记录时提示。
- 我的收藏当前只说明收藏保存在本机，不展示完整收藏列表。
- 匿名用户显示本地 ID 和授权状态。

### 11.2 SearchActivity

搜索页不调用软键盘，提供八个固定剧种：京剧、豫剧、黄梅戏、越剧、河北梆子、锡剧、评剧、潮剧。

- 每行四个剧种按钮。
- 选择剧种后请求最多十个专辑，每行五张卡。
- 发起新搜索时必须清空旧结果及旧导航行。
- 使用递增 `searchRequestId` 丢弃迟到的旧请求回调，避免快速切换时混入错误结果。
- 返回按钮位于第一导航行。

### 11.3 DetailActivity

详情页结构：

1. 顶部返回按钮、页面标题和 Logo。
2. 左侧 410 × 540 封面，优先竖图。
3. 右侧名称（最多两行）、元数据、描述（最多七行）。
4. 完整播放/试看按钮和本地收藏按钮。
5. 剧集状态标题。
6. 每行四个剧集按钮。

初始 Album 来自 Intent，随后调用详情接口，用响应中的完整 Album 覆盖非空数据。播放按钮标签需在授权回调和剧集加载后重新计算。

### 11.4 PlayerActivity

#### 全屏层级

从底到顶：

1. 专辑海报背景。
2. 无控制器的 PlayerView。
3. 顶部当前剧集标题条。
4. 中央缓冲/错误状态。
5. 底部遥控器操作提示。
6. 默认隐藏的左侧两级菜单。

#### 播放过程

1. 保存当前 Album/Episode 到本地历史。
2. 停止并清空旧 MediaItem。
3. 请求新的短期播放 URL。
4. 设置 MediaItem、prepare、play。
5. READY 时隐藏状态；BUFFERING、ENDED、ERROR 显示对应信息。
6. 启动播放策略守卫。

Activity 暂停时暂停正在播放的视频，销毁时释放播放器并移除 Handler 回调。

#### 一级菜单

顺序为：历史、豫剧、京剧、河北梆子、越剧、黄梅戏、锡剧、绍剧、淮剧、评剧。

- 打开菜单时默认 `column=0`。
- 历史使用本地最后专辑，没有历史时回退当前专辑。
- 选择剧种后异步加载最多 20 个专辑。
- 已确认的一级项保持 selected。

#### 二级菜单

- 显示专辑的访问前缀、名称和集数。
- 有结果时选择一级项后自动切到右列第一项。
- 确定专辑后请求详情；有剧集则关闭菜单并播放第一集。
- 空剧集、加载错误均在播放器状态层提示。

## 12. 遥控器交互规格

### 12.1 标准键映射

| 键 | 普通页面 | 播放全屏 | 播放菜单 |
|---|---|---|---|
| DPAD_UP | 上一导航行最接近列 | 消费，不执行 | 当前列索引减一并钳位 |
| DPAD_DOWN | 下一导航行最接近列 | 消费，不执行 | 当前列索引加一并钳位 |
| DPAD_LEFT | 同行前一项 | 快退 30 秒 | 切到左列 |
| DPAD_RIGHT | 同行后一项 | 快进 30 秒 | 右列有数据时切到右列 |
| DPAD_CENTER | 点击当前项 | 打开菜单 | 执行当前列项目 |
| ENTER | 同 DPAD_CENTER | 同 DPAD_CENTER | 同 DPAD_CENTER |
| NUMPAD_ENTER | 同 DPAD_CENTER | 同 DPAD_CENTER | 同 DPAD_CENTER |
| BACK | Activity 返回 | 退出播放器 | 关闭菜单 |

### 12.2 DpadNavigator 算法

主页、搜索和详情把可聚焦项按视觉行登记：

- 横向移动使用当前行索引 ±1，越界时消费按键并保持原位。
- 纵向移动进入相邻非空行。
- 在目标行中计算每个 View 的屏幕中心 X，选择与当前中心 X 距离最小者。
- 每次页面重建前 `clear()`，随后按当前布局顺序重新登记。
- KeyEvent 仅处理 `ACTION_DOWN`，避免同一次按键在 down/up 阶段重复移动。

此行模型优先于系统/OEM 的空间推断，保证不同电视实现下导航路径一致。

### 12.3 播放菜单状态机

```mermaid
stateDiagram-v2
    [*] --> Fullscreen
    Fullscreen --> Level1: OK / ENTER
    Fullscreen --> Detail: BACK
    Level1 --> Level1: UP / DOWN
    Level1 --> Level2: RIGHT（右列有数据）
    Level1 --> Level2: OK（加载完成）
    Level1 --> Fullscreen: BACK
    Level2 --> Level2: UP / DOWN
    Level2 --> Level1: LEFT
    Level2 --> Fullscreen: BACK
    Level2 --> Fullscreen: OK 选择专辑并换播
```

代码用 `menuVisible`、`column`、`leftIndex`、`rightIndex` 和 `activeLeftIndex` 表达状态。所有索引在聚焦前必须钳位，异步结果为空时回到左列。

## 13. 图片规格

- 相对图片路径拼接 `PHOTO_ROOT`；绝对 HTTP/HTTPS 地址原样使用。
- 空字符串和字符串 `null` 不发起请求。
- 空格替换为 `%20`。
- 每个 ImageView 以 URL 作为 Tag，异步回调前验证 Tag，防止复用目标显示错图。
- 下载连接超时 8 秒、读取超时 12 秒、跟随重定向。
- LRU 上限 32 MiB，以 Bitmap 字节数计量。
- 下载失败保留 placeholder，不弹出阻断式错误。

## 14. 并发与生命周期

- JSON 请求线程池固定四线程；图片线程池固定五线程。
- UI 修改只能在主线程执行。
- Repository 为双重检查锁的进程级单例，持有 Application Context。
- 授权状态为 `volatile boolean`，供异步回调和 UI 读取。
- 搜索用请求序号处理乱序响应。
- 页面销毁后当前实现没有统一取消普通网络请求；回调依赖 Activity 生命周期较短且 UI 对象仍被闭包引用，这是已知改进点。
- Player 必须在 `onDestroy()` 释放，避免解码器、Surface 和音频资源泄漏。

## 15. 错误与空状态

| 场景 | 用户表现 |
|---|---|
| 推荐加载失败 | 首页加载文本显示失败原因及网络提示。 |
| 分类加载失败 | 分类等待文本显示失败原因。 |
| 搜索失败 | 结果标题显示失败原因。 |
| 详情失败 | 剧集状态显示失败原因。 |
| 无剧集 | 显示“该专辑暂时没有剧集”。 |
| 无播放 URL | 显示“没有可用的播放地址”。 |
| 播放缓冲 | 中央显示“正在缓冲…”。 |
| 播放错误 | 显示 ExoPlayer 错误名称。 |
| 侧栏专辑无剧集 | 显示“这个专辑暂时没有可播放剧集”。 |
| 无历史 | “我的”页提示暂无记录；侧栏历史回退当前专辑。 |
| 图片失败 | 继续显示占位图。 |

错误不得导致焦点落到 ScrollView 或不可点击占位项。

## 16. 安全与隐私

- 应用不请求电话、定位、存储、支付或安装包权限。
- 匿名 ID 随机生成，不读取硬件 MAC、IMEI 或真实账号。
- 不保存会员密码、支付凭据或第三方 Token。
- HLS URL 是短期凭证，不写入 SharedPreferences 或日志；当前网络层会把成功响应写入应用私有 JSON 缓存，属于已知待修问题。
- 正式签名材料位于 Git 忽略的 `.signing` 目录，不得提交 JKS、密码或 `signing.properties`。
- Release 无正式签名材料时会回退调试签名；该包仅供开发，不能作为升级交付物。
- `OWNER_FULL_ACCESS` 是用户以数据服务所有者身份于 2026-07-18 在本项目任务中明确授权的客户端构建策略，当前范围为本项目所有者 Release；所有权、发行渠道或使用主体发生变化时必须重新确认。改变该值需同步更新 UI、测试与文档。
- 当前仓库使用了用户提供 APK 中的品牌视觉资产和服务接口；项目内没有独立的书面版权/商标/内容授权附件，任何对外分发应由项目所有者确认其授权边界。
- 固定兼容请求头不得写入日志、截图或错误上报；如需轮换，应由服务端和客户端同步发布。
- 原 APK 的公开 signer 证书已备份在 `docs/original-apk-signature-backup/`，当前应用没有读取或发送它。未来只有在服务端明确规定证书/指纹字段后才能接入；该备份不含原私钥。

## 17. 构建、签名与发布

### 17.1 标准构建

```powershell
$env:JAVA_HOME = 'D:\Android\Android Studio\jbr'
.\gradlew.bat clean test lint assembleRelease
Copy-Item .\app\build\outputs\apk\release\app-release.apk `
    .\release\liyuanhang-release-1.0.3.apk
```

当前已验证组合为 JDK 17、Gradle 8.7、Android Gradle Plugin 8.5.2。必须全部成功后才可复制交付包；缺少 `.signing/signing.properties` 时生成的是调试签名回退包，不得进入 `release`。

### 17.2 Release 命名

```text
release/liyuanhang-release-<versionName>.apk
```

1.0.3 的文件为 `liyuanhang-release-1.0.3.apk`，已记录 SHA-256：

```text
E42A170DFEE0D51E5473ADFD1EB424BA898C894979C7A21D82AB4A5F0E4E52DF
```

### 17.3 发布检查

1. `aapt dump badging`：包名、versionCode、versionName、minSdk、targetSdk 正确。
2. `apksigner verify --verbose --print-certs`：v1/v2 为 true。
3. 新包生产证书 SHA-256 必须为 `5b053634fb5e5bd44456f0eb85625c8b9e91c667c7d6289d40c75fc89a1bc0d9`。
4. `adb install -r` 覆盖安装成功。
5. 冷启动、首页加载和遥控器冒烟通过。
6. Logcat 无本应用 `FATAL EXCEPTION`。
7. 将最终 APK 复制到 release 目录并提交版本记录。

## 18. 测试与验收

### 18.1 单元测试

当前 `RopApiTest` 覆盖：

- 绝对图片 URL 保持不变；
- 相对图片路径拼接；
- 图片路径空格编码；
- 付费、免费、单集免费、会员和所有者模式的播放策略。

### 18.2 静态检查

- Gradle `lint` 必须成功。
- 不允许新增 `NewApi` 错误。
- minSdk 17 构建必须通过 Manifest 合并和依赖元数据检查。

### 18.3 遥控器冒烟

`tools/remote-smoke-test.ps1` 只发送标准 Android keyevent，不使用触摸。它属于“半自动路径驱动与截图取证脚本”，只显式断言最近 Logcat 中没有应用崩溃；当前不会逐步断言焦点文本、页面类、菜单出现、HLS 出帧或换播成功，因此运行结果仍需人工审阅截图和页面状态：

1. 安装 Release。
2. 冷启动首页并等待数据。
3. 从顶部进入导航、精选主卡、详情。
4. 从详情进入播放器。
5. 确定键打开一级菜单。
6. 选择剧种加载二级菜单。
7. 选择专辑换播。
8. 返回键逐层关闭菜单、播放器和详情。
9. 输出当前 Activity，检查最近 Logcat 崩溃；人工核对各截图。

### 18.4 1.0.3 已完成验收

- 设备：`emulator-5554`，Android 9 / API 28，1920 × 1080。
- 输入：仅 `adb shell input keyevent`。
- 首页字体、分类卡片、详情文字和播放菜单无上下裁切。
- “精心策划”“豫剧”“我的”重建后焦点保持原栏目。
- HLS 解码实际出帧。
- 一级/二级菜单移动、换播和返回层级通过。
- 原会员标记长片快进超过 210 秒仍继续播放。
- 当前机器没有 API 17 运行镜像；Android 4.2 以 Manifest、依赖最低版本、构建和 Lint 验证，仍建议在真实旧电视进行最终设备验收。

Android 4.2 验收状态必须按下表理解：

| API 17 检查项 | 状态 |
|---|---|
| Manifest `minSdk=17`、依赖合并、编译、Lint NewApi | 已完成 |
| API 17 真机/模拟器安装与冷启动 | 待验 |
| API 17 HTTPS/TLS 与证书链 | 待验 |
| API 17 HLS/MediaCodec 音视频兼容 | 待验 |
| API 17 遥控器完整矩阵 | 待验 |

## 19. 已知限制与维护注意事项

1. 精选、精心策划和 4K 剧院当前共享同一推荐数据，不代表服务端独立页面配置。
2. 搜索是固定剧种选择，不支持自由文本。
3. 收藏和历史仅保存本机，历史只保留最后一项。
4. 详情页播放按钮在剧集未加载时只提示等待。
5. 普通网络请求未绑定 Activity 取消令牌，极端快速退出可能产生迟到回调。
6. JSON 磁盘缓存没有容量上限或 TTL，长期使用可增加应用缓存占用。
7. 播放与授权成功响应当前也会写入应用私有缓存；虽不用于失败回退，仍应改为条件写入并设计 TTL、容量和清理策略。
8. 图片解码未按目标尺寸采样，超大图片可能增加内存压力。
9. 老旧设备是否支持具体 H.264 Profile、音频编码和 HLS 变体取决于厂商 MediaCodec。
10. `targetSdk 34` 不是当前最新 API 时，Lint 可能给出 OldTargetApi 警告；升级前需同时验证 API 17 兼容和安装行为。
11. 历史测试截图在后续仓库清理提交中被移除；测试结论保留在文档和 Git 历史，新的发布应重新生成证据。
12. 当前遥控器脚本没有逐步 UI 断言和原生命令退出码门禁，不应单独视为全自动验收。

## 20. 变更管理

以下变更必须更新本文并执行完整遥控器回归：

- 调整导航行、卡片数量、页面布局或焦点恢复逻辑；
- 更换播放器或升级 ExoPlayer；
- 修改 minSdk、targetSdk、主题或网络安全配置；
- 修改 API 根地址、请求参数、成功码或播放 URL 解析优先级；
- 修改 `OWNER_FULL_ACCESS` 或试看规则；
- 修改签名证书、包名、versionCode/versionName；
- 新增账号、支付、存储、设备标识或其他敏感权限。

相关文档：

- [原应用数据契约](API_CONTRACT.md)
- [Android 4.2 兼容说明](ANDROID_4_2_COMPATIBILITY.md)
- [遥控器适配验证报告](REMOTE_TEST_REPORT.md)
- [从源 APK 到 Java Native 复刻 APK 的完整过程记录](SOURCE_APK_TO_NATIVE_REPLICA_RECORD.md)
