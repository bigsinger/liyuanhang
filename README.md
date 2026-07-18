# 梨园行 TV（Java Native）

这是从用户提供的梨园行 Android 包重新实现的电视端应用。工程使用 Java 和 Android 原生界面，内容栏目、专辑、剧集、图片及播放地址继续来自原应用当前使用的数据服务；交互则改为以电视遥控器为第一输入设备。

![](./screenshot/1.png)

## 已实现

- 1920×1080 电视界面，并按屏幕宽度等比适配 4K 等分辨率
- 首页精选大卡片、快捷剧种、多个剧种内容板块及返回顶部
- 搜索/剧种筛选、我的页面、本地历史记录及收藏状态
- 专辑详情、剧集列表、真实图片和真实接口数据
- ExoPlayer HLS 全屏播放（兼容 Android 4.2 / API 17）
- 播放中按确定键打开两级侧栏：左侧剧种，右侧剧目
- 上/下/左/右、确定、返回完整遥控器交互
- 请求缓存和断网时最近成功数据回退
- 服务所有者构建启用全片模式，服务端成功返回的所有片源均完整播放
- 保留原应用会员初始化接口用于兼容身份和状态数据，但不再据此截断播放

本工程由数据服务所有者授权使用客户端全片模式。`OWNER_FULL_ACCESS` 在构建配置中启用后，`needBuy`、`freeFlag` 和会员订购状态仅作为兼容数据保留，不触发 180 秒试看截断。

## 构建

要求 Android SDK 34、JDK 17 或更高版本。Windows 示例：

```powershell
$env:JAVA_HOME = 'D:\Android\Android Studio\jbr'
.\gradlew.bat clean test lint assembleRelease
```

生成的 Gradle 原始包位于 `app/build/outputs/apk/release/app-release.apk`。正式交付包会复制到：

```text
release/liyuanhang-release-1.0.3.apk
```

当前工作区的正式签名材料位于被 Git 忽略的 `.signing` 目录。后续版本必须备份并继续使用同一个 JKS，否则电视无法覆盖安装升级包。干净克隆在没有该目录时会回退到调试签名，仅用于开发测试。

## 安装

```powershell
adb install -r .\release\liyuanhang-release-1.0.3.apk
```

应用同时声明普通 Launcher 和 Leanback Launcher，可安装到 Android 4.2（API 17）及以上电视/机顶盒。触摸屏不是必需硬件。旧系统使用 Holo 主题，新系统使用 Material 主题；播放器采用最低支持 API 16 的 ExoPlayer 2.19.1。

## 遥控器测试

本项目的测试脚本只发送 Android 标准电视键码，不使用鼠标或触摸：

```powershell
.\tools\remote-smoke-test.ps1
```

它会覆盖主页板块、详情、全屏播放、两级播放菜单、换播和逐层返回，并把截图保存到 `docs/test-evidence`。手工验证记录见 [docs/REMOTE_TEST_REPORT.md](docs/REMOTE_TEST_REPORT.md)。

## 工程结构

```text
app/src/main/java/com/bigsinger/liyuanhang/
├── data/       原数据接口、缓存和本地状态
├── model/      专辑、剧集模型
├── ui/         TV 焦点、图片加载及界面组件
├── MainActivity.java
├── SearchActivity.java
├── DetailActivity.java
└── PlayerActivity.java
```

接口契约和来源说明见 [docs/API_CONTRACT.md](docs/API_CONTRACT.md)。
