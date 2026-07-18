# 从源 APK 到梨园行 Java Native TV 复刻 APK 的完整过程记录

## 1. 文档目的

本文记录梨园行项目从源 APK 识别、逆向分析、第一阶段 Smali 遥控器改造，到最终独立 Java Native TV 应用 1.0.3 的完整工程过程。

它重点回答四个问题：

1. 哪个 APK 才是实际业务基包，如何确认；
2. 为什么先改原 APK，后来又转向 Java Native 复刻；
3. 原应用的数据、页面和播放链路如何落到新工程；
4. 每个版本解决了什么问题，如何验证并形成当前产物。

本文是记录性文档。当前实现的规范以 [LIYUANHANG_TV_SPEC.md](LIYUANHANG_TV_SPEC.md) 为准。

## 2. 最终结果摘要

| 项目 | 最终结果 |
|---|---|
| 工程目录 | `F:\bigsinger\liyuanhang` |
| 技术方案 | Java + Android 原生 View + ExoPlayer |
| 包名 | `com.bigsinger.liyuanhang` |
| 版本 | 1.0.3 / versionCode 4 |
| 最低系统 | Android 4.2 / API 17 |
| APK | `release/liyuanhang-release-1.0.3.apk` |
| APK 大小 | 4,278,074 bytes |
| APK SHA-256 | `E42A170DFEE0D51E5473ADFD1EB424BA898C894979C7A21D82AB4A5F0E4E52DF` |
| 遥控器 | 上下左右、确定、返回完整闭环 |
| 播放 | 实时 HLS、全屏、快退快进、两级侧栏换播 |
| 数据 | 继续使用原 ROP/UBP/图片/视频服务 |
| 播放策略 | 服务所有者 Release 启用完整播放 |

## 3. 输入材料与产物谱系

整个过程出现过三类 APK，含义不同。

### 3.1 原始外壳 APK

| 项目 | 值 |
|---|---|
| 文件 | `E:\APPs\xiqu\com.liyuanxing.xiqu.apk` |
| 大小 | 36,553,538 bytes |
| SHA-256 | `0E9DF28CDEBEF5B9944D11FB3B177CFD785A12988591F8392F0B21C6781FDD30` |
| 包名 | `com.liyuanxing.xiqu` |
| 版本 | 1.0.2 / versionCode 102 |
| min/target SDK | 16 / 30 |

该文件不是便于直接维护的普通业务 APK。分析发现它包含 Link Section 壳、多个 DEX、`libSignatureKiller.so`，并在 `assets/SignatureKiller/origin.apk` 中携带真实业务 APK。

### 3.2 原始业务 APK

| 项目 | 值 |
|---|---|
| 文件 | `E:\APPs\xiqu\com.liyuanxing.xiqu_origin.apk` |
| 大小 | 18,252,156 bytes |
| SHA-256 | `79D71AF65091E65EFB1C516CFE3387E43B5B0EAE290B9679C3A74D8C9079C7C2` |
| 包名/版本 | 与外壳相同 |

确认依据：

1. 模拟器原已安装 APK 与外壳候选文件哈希一致；
2. 外壳中的 `assets/SignatureKiller/origin.apk` 与独立 `com.liyuanxing.xiqu_origin.apk` 哈希一致；
3. 解包后的 Manifest、Activity、资源和业务 DEX 均位于 origin APK；
4. origin APK 已声明 Leanback、TV 硬件、横屏及非必需触摸屏能力。

因此后续逆向和第一阶段 Smali 改造以 origin APK 为业务基包，而不是直接修改加载壳。

### 3.3 第一阶段 Smali TV 改造包

| 项目 | 值 |
|---|---|
| 文件 | `E:\APPs\xiqu\梨园行戏曲-TV版.apk` |
| 大小 | 18,211,489 bytes |
| SHA-256 | `52BE7269B56F79EBC629A090FC41DFB7AAA4F581AA3D5B160079B8B554DD4822` |
| 包名 | `com.liyuanxing.xiqu` |
| 版本 | 1.0.2 / versionCode 102 |
| 签名 | 本地 TV 测试证书，v1/v2/v3 |

该包证明“直接修改原业务 APK”可以完成遥控器适配，但维护成本仍然较高。

### 3.4 最终 Java Native 复刻包

最终包改用独立包名 `com.bigsinger.liyuanhang`，不再加载原 APK、Smali 或原厂第三方 SDK。它只保留业务所需的数据契约、视觉语义、内容分类和播放能力。

## 4. 阶段一：源 APK 逆向分析

### 4.1 分析时间与工具

初始系统分析记录日期为 2026-06-22，主要材料保存在：

- `E:\APPs\xiqu\analysis_report.md`
- `E:\APPs\xiqu\work\origin_apktool`
- `E:\APPs\xiqu\work\origin_jadx`

使用的工具和用途：

| 工具 | 用途 |
|---|---|
| 哈希工具 | 比对候选 APK、嵌套 origin 和设备安装包。 |
| Apktool 3.0.2 | 解码 Manifest、资源和 Smali；重编译第一阶段 TV 包。 |
| JADX | 阅读反编译 Java 结构、定位 API 与页面业务。 |
| ADB | 安装、启动、发送遥控键、抓 UI hierarchy、截图和 Logcat。 |
| aapt/aapt2 | 读取包名、版本、SDK 和 Launcher 信息。 |
| zipalign | 对齐重编译 APK。 |
| apksigner | 签名、最低 SDK 验证和证书检查。 |

### 4.2 原应用结构发现

原业务包具有典型 OTT 应用结构：

- `SplashActivity`：启动和协议流程；
- `MainActivity`：首页和分类；
- `AlbumDetailsActivity`：专辑详情；
- `VideoActivity`：视频播放；
- `SearchActivity`：搜索；
- `PersonCenterActivity`：个人中心；
- 登录、订单、微信、支付宝和厂商账户相关页面。

同时包含 Leanback、OkHttp、微信、支付宝、天猫精灵、工具库等大量依赖。这些依赖中只有内容访问、TV 页面语义和播放链路属于复刻必需范围。

### 4.3 数据服务发现

通过反编译常量、请求构造代码和运行时验证，确认四类服务：

| 服务 | 地址 | 用途 |
|---|---|---|
| 内容 API | `https://fly.daoran.tv/API_ROP/` | 页面、推荐、专辑、剧集、播放地址。 |
| 用户 API | `https://fly.daoran.tv/API_UBP/` | 身份和会员状态。 |
| 图片服务 | `https://ottphoto.daoran.tv/HD/` | 专辑和页面图片。 |
| 视频 CDN | `http://flytx.daoran.tv/` | m3u8 与 TS 分片。 |

关键固定标识为：

- `project=lyhxcx`
- `item=y8`
- `nodeCode=001000`
- `platform=2`
- `resolution=2`
- `stbType=ad`

### 4.4 播放链路验证

确认的业务链路为：

```mermaid
flowchart LR
    A["search/album/list"] --> B["album/res/list"]
    B --> C["play/get/playurl"]
    C --> D["短期 m3u8 URL"]
    D --> E["HTTP TS 分片"]
```

运行验证结果：

- m3u8 可访问；
- TS 分片返回 HTTP 200；
- 样本分辨率为 1920 × 1080；
- 播放地址包含短期 `auth_key/t/us/sign` 一类参数；
- 播放 URL 必须按资源实时请求，不适合静态保存；
- 服务端即使对部分 `needBuy=1` 内容也会返回 URL，客户端原逻辑仍可另外执行试看限制。

这些结果决定了 Native 版只需复刻请求契约和播放策略，无需移植原播放器 UI 或支付 SDK。

## 5. 阶段二：直接修改原 APK 的 TV 适配

### 5.1 选择该方案的原因

最初目标是尽量保留原页面和功能，只增加遥控器能力。直接在 origin 的 Smali 和布局上修改，理论上能最快保留所有原业务。

### 5.2 第一轮焦点策略

在公共 `BaseActivity` 增加遥控器兜底：

- 不完全依赖 OEM `FocusFinder`；
- 通过可见矩形中心判断方向；
- 横向要求纵向重叠、纵向要求横向重叠；
- 到边界后消费按键并保持原位；
- 确定键向上寻找可点击父容器并执行点击；
- 允许滚动区域中已布局但尚未进入屏幕的控件成为目标。

初始隐私弹窗也被专门处理：同意按钮为默认焦点，左右只在两个操作按钮间切换，上下不进入长文本。

### 5.3 首页和分类焦点修复

原界面在模拟器鼠标或部分键盘路径下看似可用，但遥控器会出现：

- 顶部分类与内容断链；
- 推荐大卡到右侧两行跳转不稳定；
- 同行右边界斜跳到下一行；
- 长页面下方板块无法到达；
- 从内容向上不能回到当前分类。

修改后覆盖了推荐矩阵、剧种多行、广告、本地剧目、名家和返回顶部，并加入约 1.05 倍的聚焦放大。

### 5.4 原播放器两级菜单改造

播放器侧栏不能依靠通用页面导航，需要独立状态机：

- 全屏确定键打开一级菜单；
- 一级上下移动；
- 右键或确定进入二级；
- 二级上下移动；
- 左键/返回回一级；
- 一级返回关闭侧栏；
- 全屏返回退出播放器；
- 侧栏显示时阻止原播放器延迟自动隐藏消息。

菜单行只允许根布局聚焦，子标题不抢焦点。该设计后来直接影响 Native 版 `PlayerActivity` 的 `column/leftIndex/rightIndex` 模型。

两阶段的 Back 语义并不完全相同：

| 场景 | Smali TV 改造包 | 当前 Java Native 版 |
|---|---|---|
| 二级菜单按 Back | 回到一级菜单 | 直接关闭整个侧栏，回到全屏播放 |
| 一级菜单按 Back | 关闭侧栏 | 关闭侧栏 |
| 全屏播放按 Back | 退出播放器 | 退出播放器 |

Native 行为以当前 `PlayerActivity.dispatchKeyEvent()` 和 SPEC 为准；这是复刻时的交互简化，不是同一实现的描述矛盾。

### 5.5 安装错误 -103

第一批重编译包在真实电视安装时出现错误码 `-103`。定位到两个发布问题：

1. v1/JAR 签名使用 API 16—17 不兼容的 SHA-256 组合；
2. APK 未通过目标设备要求的 zipalign 检查。

修复发布顺序：

```text
未签名 APK → zipalign（含 16 KiB 页面对齐检查）→ apksigner（指定最低 API 16）
```

最终验证：

- `apksigner verify --min-sdk-version 16` 通过；
- v1/v2/v3 均为 true；
- `zipalign -c -P 16 4` 通过；
- 模拟器覆盖安装成功；
- 最终文件、ASCII 安装副本和设备 base.apk 哈希一致。

### 5.6 模拟器与真实电视差异

真实电视反馈证明，仅凭“模拟器页面能点”不足以验收遥控器适配。后续测试改为严格使用：

```text
adb shell input keyevent <标准电视键码>
```

不再使用鼠标、触摸或坐标点击。第一阶段最终测试脚本位于：

```text
E:\APPs\xiqu\tests\manual\remote-tv\Test-RemoteNavigation.ps1
```

脚本覆盖首页完整焦点矩阵、播放器两级菜单、12 秒菜单保持、逐层返回、Logcat 崩溃检查。2026-07-18 最终执行退出码为 0。

## 6. 架构转折：从 Smali 修改转向 Java Native 复刻

### 6.1 转向原因

虽然 Smali 版本达到可用状态，但继续维护存在明显成本：

- 页面行为分散在混淆类、Smali、资源和第三方 SDK 中；
- 每次焦点修改需要反编译、重编译、对齐、重签名；
- 原应用包大，携带支付、登录、厂商适配等复刻不需要的能力；
- OEM 焦点行为与原复杂 View 层级耦合，回归路径长；
- 不容易建立清晰的单元测试和版本化发布流程；
- 未来 Android 兼容、字体修复和播放器替换风险较高。

因此采用用户提出的方案：建立纯 Java Android TV 工程，视觉和业务功能按原应用重建，数据继续使用已验证的原服务。

### 6.2 Native 方案的约束

转向不是“重新设计另一个产品”，而是受以下边界约束的复刻：

- 页面分类和数据源不变；
- 首页仍呈现精选、剧种入口和多板块内容；
- 详情、剧集和播放链路保持；
- 播放确定键仍打开左侧两级菜单；
- 视觉继续使用梨园行 Logo、深蓝戏曲纹理背景和青色焦点；
- 第三方支付/登录不进入新工程；
- 所有操作以遥控器为第一输入。

## 7. 阶段三：创建 Java Native 工程

### 7.1 工程初始化

新工程创建于：

```text
F:\bigsinger\liyuanhang
```

使用 Git 管理，初始提交后形成标准 Gradle Android Application：

- 独立包名 `com.bigsinger.liyuanhang`；
- compile/target SDK 34；
- Java 11 源码；
- JDK 17、Gradle 8.7、Android Gradle Plugin 8.5.2；
- Launcher + Leanback Launcher；
- 横屏、全屏、保持屏幕常亮；
- 只保留网络权限。

独立包名意味着它可与原 `com.liyuanxing.xiqu` 并存，同时避免原包签名不一致导致的升级冲突。Native 版自己的 1.0.x 升级必须持续使用同一个生产证书。

### 7.2 代码分层

工程把原复杂业务缩减为五组职责：

| 模块 | 复刻结果 |
|---|---|
| Activity | 首页、搜索、详情、播放器四个页面。 |
| Repository | 原接口请求编排、响应解析、本地状态。 |
| Model | Album、Episode、详情聚合和播放策略。 |
| UI | 画布缩放、卡片、图片加载和焦点框。 |
| Navigation | 普通页面行模型 + 播放器两列状态机。 |

所有页面用 Java 运行时创建 View，没有引入 Compose、Data Binding 或复杂 DI 框架，以减少旧 Android 兼容面。

## 8. 阶段四：数据契约复刻

### 8.1 最小接口集合

Native 首版没有复制原应用全部端点，只接入用户主流程所需接口：

1. `recommand/album`：首页推荐；
2. `search/album/list`：剧种列表；
3. `album/res/list`：详情和剧集；
4. `play/get/playurl`：实时播放地址；
5. `user/login/init`：授权状态兼容。

原应用的页面配置、艺术家、订单、支付、远端收藏、进度上报等接口不属于当前范围。

### 8.2 网络客户端

为减少依赖，`RopApi` 直接使用 `HttpURLConnection`：

- POST JSON；
- 保留原客户端兼容请求头；
- 10 秒连接、20 秒读取超时；
- 四线程后台执行；
- Handler 回主线程；
- 业务成功码 `10000000`；
- 所有成功响应当前都会写入 JSON 磁盘缓存；
- 推荐、分类、详情失败时允许读取缓存回退；
- 播放和授权失败时不读取缓存，但其成功响应仍会落盘，这是当前实现的已知问题。

### 8.3 数据兼容处理

Album 图片字段在不同接口并不完全一致，因此建立优先级：

- 横图：`imgs.wh169 → imgs.hd → img`；
- 竖图：`imgs.wh34 → imgsec → 横图`。

播放 URL 同样兼容两种响应：

- 首选 `playUrls.hd`；
- 回退 `playres.playurl`。

这些兼容分支来自真实响应验证，而非文档猜测。

## 9. 阶段五：UI 与遥控器复刻

### 9.1 首页

Native 首页重建了：

- 顶部用户/权限/设置工具行；
- 搜索、我的、精选、策划、4K 和主要剧种导航；
- 一张推荐大卡和两行四张副卡；
- 六个彩色常看剧种入口；
- 六类动态专辑行；
- 分类全部剧目和返回顶部；
- 本地历史、收藏说明和匿名账号页面。

### 9.2 普通页面行导航

第一阶段 Smali 的空间算法已证明 OEM `FocusFinder` 不稳定。Native 版进一步简化为显式“行”模型：

- 页面构建时把同一视觉行的可聚焦项登记到 `DpadNavigator`；
- 左右按数组索引移动；
- 上下进入相邻行，并选中心 X 最近者；
- 边界保持原位；
- 页面异步追加内容后重建导航索引。

这使首页、搜索和详情的遥控器行为不再依赖电视厂商的默认焦点搜索。

### 9.3 播放菜单状态机

Native 版保留两列状态机，但不再依赖原布局：

- `menuVisible` 控制全屏/菜单；
- `column` 控制左列/右列；
- `leftIndex/rightIndex` 控制当前焦点；
- `activeLeftIndex` 保留已确认剧种的 selected 状态；
- 异步加载成功后自动进入右列第一项；
- 确定专辑后读取详情并播放第一集。

### 9.4 半自动遥控器路径与截图取证

Native 工程新增 `tools/remote-smoke-test.ps1`：

- 安装 Release；
- 冷启动首页；
- 仅发送 DPAD/CENTER/BACK；
- 进入详情和播放器；
- 打开一级菜单；
- 选择黄梅戏并加载二级列表；
- 换播；
- 按层级返回；
- 检查当前 Activity 和 `FATAL EXCEPTION`。

该脚本比触摸测试更接近真实遥控器输入路径，但它不是完整断言式 E2E：当前只显式检查最近 Logcat 中的应用崩溃，并输出当前 Activity；每一步焦点、页面、菜单、出帧和换播仍通过截图及人工观察确认。后续应增加 UI hierarchy/Activity/关键文本断言，并对每个原生命令的退出码设置失败门禁。

## 10. Native 版本演进

### 10.1 1.0.0：首个 Java Native 可用版

| 项目 | 内容 |
|---|---|
| Git 提交 | `3cd0478` |
| 时间 | 2026-07-18 08:34:12 +0800 |
| 版本 | 1.0.0 / versionCode 1 |
| minSdk | 23 |
| 播放器 | Media3 1.4.1 |

完成内容：

- 四个核心 Activity；
- ROP 数据接入与模型解析；
- 1920 TV 页面；
- 普通页面 DpadNavigator；
- 播放器两级菜单；
- 本地收藏和历史；
- JSON/图片缓存；
- Release 构建和模拟器遥控器测试。

首版对会员标记内容保留固定三分钟试看，是当时为避免误判权限采用的保守策略。

### 10.2 1.0.1：按真实 entitlement 和内容标志判断

| 项目 | 内容 |
|---|---|
| Git 提交 | `cb33779` |
| 时间 | 2026-07-18 09:32:50 +0800 |
| 版本 | 1.0.1 / versionCode 2 |

用户反馈“播放为什么是试看”后，重新核对原 APK 字段和授权接口，新增：

- `user/login/init` 授权初始化；
- `needBuy`、专辑 `freeFlag`、剧集 `freeFlag` 解析；
- `PlaybackAccess` 集中策略；
- 详情按钮和侧栏的完整/试看标识；
- 免费、单集免费、会员授权等单元测试。

该版本仍对未订购的付费标记内容执行 180 秒限制。

### 10.3 1.0.2：服务所有者完整播放模式

| 项目 | 内容 |
|---|---|
| Git 提交 | `5dd71b1` |
| 时间 | 2026-07-18 10:44:37 +0800 |
| 版本 | 1.0.2 / versionCode 3 |

在用户于 2026-07-18 的项目任务中明确说明其为数据服务所有者并授权本项目所有者 Release 使用客户端全片模式后，增加构建字段：

```text
BuildConfig.OWNER_FULL_ACCESS=true
```

策略变为：服务端成功返回 URL 即完整播放，不再由本地 `needBuy/freeFlag/order` 截断。兼容字段和会员初始化继续保留，便于未来切换模式。

验证使用原会员标记长剧目并快进超过 210 秒：画面继续变化、播放器未暂停、无试看结束日志。

### 10.4 1.0.3：字体、焦点体验与 Android 4.2

| 项目 | 内容 |
|---|---|
| Git 提交 | `2dd0db9` |
| 时间 | 2026-07-18 11:33:20 +0800 |
| 版本 | 1.0.3 / versionCode 4 |
| minSdk | 17 |
| 播放器 | ExoPlayer 2.19.1 |

该版本解决四类问题。

#### 字体裁切

根因是布局尺寸按 1920 画布像素缩放，文字却按系统 SP/density 缩放。不同电视 density 下两套坐标失配，固定高度按钮和卡片文字会只显示大半截。

修复：文字同样按 `屏幕宽度/1920` 计算，并以 PX 设置；卡片名称和元数据高度略增。详情、侧栏和首页截图确认文字完整。

#### 导航焦点重置

首页切换栏目会 `removeAllViews()` 并创建新 Tab，旧焦点 View 已脱离页面，但 `getCurrentFocus()` 短时间仍非空，导致导航器误以为不需要恢复焦点。

修复：记录要恢复的新 Tab 到 `focusAfterRebuild`，重建后显式请求焦点并滚回顶部；异步追加内容时只要现有焦点仍附着就不重置。实测“我的”“精心策划”“豫剧”均保持焦点。

#### 其他交互

- ScrollView 不可聚焦；
- 页面减少焦点描边裁切；
- 卡片焦点缩放从 1.055 调整到 1.04；
- 播放一级已选剧种在右列聚焦时仍保持 selected；
- 搜索新请求清空旧结果；
- `searchRequestId` 防止旧回调污染新结果。

#### Android 4.2

- minSdk 从 23 降至 17；
- Media3 替换为最低 API 更低的 ExoPlayer 2.19.1；
- API 17—20 使用 Holo，API 21+ 使用 Material；
- `IMMERSIVE_STICKY` 只在 API 19+ 使用；
- 替换 `StandardCharsets` 和 `Activity.getColor()` 新 API；
- API 17—20 主动启用 TLS 1.2；
- Lint 无 `NewApi` 错误；
- APK Manifest 实测 `sdkVersion:'17'`。

### 10.5 后续仓库清理

在功能提交后，仓库出现两个消息为 `1` 的用户提交：

- `70f49d5`：移除 1.0.0—1.0.2 旧 Release，并加入当前界面截图；
- `5d7297f`：移除历史测试证据图片。

这些提交没有修改 1.0.3 源码。历史产物和截图可从 Git 历史恢复，但当前 HEAD 只保留 1.0.3 APK。文档引用测试结论时应注明历史证据已被清理，避免把不存在的当前路径当作有效文件。

## 11. 1.0.3 最终验证

### 11.1 构建

执行：

```powershell
$env:JAVA_HOME='D:\Android\Android Studio\jbr'
.\gradlew.bat clean test lint assembleRelease
```

结果：`BUILD SUCCESSFUL`。

### 11.2 APK 元数据

| 检查项 | 结果 |
|---|---|
| package | `com.bigsinger.liyuanhang` |
| versionCode | 4 |
| versionName | 1.0.3 |
| minSdk | 17 |
| targetSdk | 34 |
| Leanback Launcher | `MainActivity` |
| v1 签名 | true |
| v2 签名 | true |
| 与 1.0.2 Native 证书一致 | 是 |
| 生产证书 SHA-256 | `5b053634fb5e5bd44456f0eb85625c8b9e91c667c7d6289d40c75fc89a1bc0d9` |

### 11.3 模拟器回归

环境：

- `emulator-5554`
- Android 9 / API 28
- 1920 × 1080
- 仅 ADB keyevent

通过项目：

- 首页顶部、导航、精选矩阵、剧种入口和动态专辑行；
- 页面滚动和返回顶部；
- 分类刷新后的焦点保持；
- 搜索、详情、收藏和剧集；
- HLS 解码出帧；
- 播放全屏快退/快进；
- 一级/二级菜单、长列表滚动、换播；
- 菜单和 Activity 逐层返回；
- 完整播放超过 210 秒；
- Logcat 无本应用崩溃。

### 11.4 Android 4.2 验证边界

当前机器没有 API 17 运行镜像，因此没有宣称在本机完成 Android 4.2 真机播放测试。已完成的是：

- minSdk 17 Manifest 构建；
- ExoPlayer 依赖最低版本兼容；
- 旧主题和 API 分支；
- TLS 1.2 兼容初始化；
- Gradle 依赖元数据、编译和 Lint；
- Release 安装和 API 28 完整运行回归。

在真实 Android 4.2 电视上仍需关注厂商 MediaCodec、证书信任链和 HLS 编码支持。

## 12. 关键技术决策与经验

### 12.1 先确定真实基包

面对带壳 APK，文件名和外层 classes.dex 不能代表真实业务。哈希比对“设备 APK → 外壳 → 嵌套 origin → 独立 origin”建立了可验证的产物链，避免修改错误对象。

### 12.2 遥控器测试必须使用真实键码

鼠标点击、触摸和 Android Studio Layout Inspector 不能证明遥控器可用。回归必须发送 DPAD/CENTER/BACK，并检查每一步的焦点文本或 UI hierarchy。

### 12.3 普通页面与播放器需要不同导航模型

普通页面适合显式行模型；播放器菜单有明确的层级和列状态，状态机比通用空间搜索更可靠。强行用一种算法覆盖所有场景会增加边界错误。

### 12.4 视觉尺寸必须使用同一坐标系

电视厂商 density 差异很大。布局按画布像素缩放而文字按 SP 缩放会导致裁切。字体和布局必须采用一致的设计坐标。

### 12.5 降低 minSdk 不是只改一个数字

真正支持 Android 4.2 同时涉及播放器依赖、主题资源目录、系统 UI 标志、Java/Android API、TLS、Manifest 和设备编解码能力。

### 12.6 签名和对齐属于功能交付

真实电视安装错误 -103 说明“构建成功”不等于“可安装”。发布必须验证最低 API 下的签名方案、证书连续性、zipalign 和覆盖安装。

### 12.7 接口返回 URL 与客户端播放策略是两层

服务端返回播放 URL 不自动等于客户端应播放到任意时长。项目先实现了保守试看，再根据真实字段和授权接口细化，最后在服务所有者明确授权后启用构建级全片模式。把策略集中到 `PlaybackAccess` 使每次调整可测试、可审计。

## 13. 可重复的复刻流程

若未来需要对同类 APK 重新执行一次，可按以下顺序：

1. 收集所有候选 APK 和设备已安装 base.apk。
2. 计算 SHA-256，建立候选、嵌套包和设备包对应关系。
3. 用 aapt/apktool 读取包名、版本、SDK、Launcher、TV feature 和权限。
4. 解包资源与 Smali，用 JADX 辅助理解业务结构。
5. 定位 API 根地址、固定项目标识、请求头、成功码和字段映射。
6. 用只读请求验证推荐、分类、详情和播放 URL 链路。
7. 记录页面信息架构、视觉资源和焦点路径。
8. 决定是短期 Smali 修复还是独立 Native 重建。
9. Native 重建时先搭数据/模型层，再搭页面，再实现焦点，最后接播放器。
10. 所有焦点回归使用 ADB keyevent，不使用触摸。
11. 在播放器中单独实现菜单状态机和 Back 层级。
12. 加入网络失败、空数据、缓存、生命周期和旧系统兼容处理。
13. 执行 `clean test lint assembleRelease`。
14. 确认存在生产签名配置后，把 `app/build/outputs/apk/release/app-release.apk` 复制为 `release/liyuanhang-release-<version>.apk`。
15. 用 aapt、apksigner、证书指纹、文件哈希和 `adb install -r` 验证交付包。
16. 保存 SPEC、接口契约、回归结果、Release 和 Git 提交。

## 14. 当前资料索引

### Native 工程内

- [完整开发 SPEC](LIYUANHANG_TV_SPEC.md)
- [数据契约](API_CONTRACT.md)
- [Android 4.2 兼容说明](ANDROID_4_2_COMPATIBILITY.md)
- [遥控器验证报告](REMOTE_TEST_REPORT.md)
- [原 APK 公开签名证书备份](original-apk-signature-backup/README.md)
- `tools/remote-smoke-test.ps1`
- `release/liyuanhang-release-1.0.3.apk`

### 原分析工作区

- `E:\APPs\xiqu\analysis_report.md`
- `E:\APPs\xiqu\TV_ADAPTATION.md`
- `E:\APPs\xiqu\work\origin_apktool`
- `E:\APPs\xiqu\work\origin_jadx`
- `E:\APPs\xiqu\tests\manual\remote-tv`

### 路径与归档可移植性

本文中的 `E:\APPs\xiqu` 和 `F:\bigsinger\liyuanhang` 是本次工作的原始绝对路径，只保证当前机器成立。跨机器迁移时应以“逻辑文件名 + SHA-256”识别输入 APK，并分别归档：

1. 原外壳 APK；
2. 原 origin APK；
3. Smali TV 最终包及测试证书（如仍需维护该分支）；
4. Native Git 仓库；
5. Native 生产 JKS 的离线备份；
6. 每次 Release 的 APK、哈希、aapt 元数据、证书指纹、测试设备和结果。

历史设备 `base.apk`、截图和部分 Release 已从当前 Git HEAD 清理，因此不能仅依赖当前工作树作为完整审计档案。

### 授权与安全记录边界

- 所有者全片模式的现有依据是用户在 2026-07-18 项目任务中的服务所有者声明，适用于本项目当前所有者 Release。发行主体、服务所有权或渠道变化时应重新确认并记录回滚条件。
- 用户提供了源 APK 并声明拥有服务端；当前资料没有单独存档品牌 Logo、背景、节目内容和其他视觉资产的书面授权。对外发行前由项目所有者负责确认版权、商标和内容许可。
- 固定兼容请求头来自原客户端协议，当前保存在源码中。它不得出现在日志或公开报告；轮换时需服务端与客户端同步升级。
- 当前成功的播放/授权响应会被通用网络层写入应用私有缓存。虽然失败时不会读取这两类缓存，仍应在后续代码中改为条件写入并增加清理/TTL 测试。

### Git 关键提交

| 提交 | 意义 |
|---|---|
| `3cd0478` | Java Native 1.0.0 初版。 |
| `cb33779` | 1.0.1 权限和免费标志。 |
| `5dd71b1` | 1.0.2 所有者完整播放。 |
| `2dd0db9` | 1.0.3 字体、焦点和 Android 4.2。 |
| `70f49d5` | 用户清理旧 Release、加入当前截图。 |
| `5d7297f` | 用户清理历史测试图片。 |

## 15. 结论

项目经历了“识别真实业务 APK → Smali 验证遥控器改造可行性 → 修复真实电视安装和焦点问题 → 提取稳定数据契约 → Java Native 独立复刻 → 权限策略演进 → Android 4.2 与 UI 精修”的完整路径。

第一阶段 Smali 方案解决了短期适配并暴露真实设备问题；第二阶段 Native 方案把这些经验固化为更小、更清晰、可构建、可测试、可签名升级的独立工程。当前 1.0.3 是该过程的稳定交付基线。
