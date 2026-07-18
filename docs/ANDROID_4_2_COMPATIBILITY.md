# Android 4.2 兼容说明

梨园行 TV 1.0.3 在 Manifest、依赖和代码层声明的最低系统版本为 Android 4.2（API 17）。当前完整运行回归只在 API 28 完成，API 17 真机安装、TLS、HLS/MediaCodec 和遥控器矩阵仍待验收。

## 已完成的兼容调整

- `minSdk` 从 23 降至 17，APK 清单实测输出 `sdkVersion:'17'`。
- 播放器由 Media3 1.4.1 切换到最低支持 API 16 的 ExoPlayer 2.19.1，保留 HLS、缓冲、快进快退和播放错误处理。
- API 17—20 使用系统 Holo 无标题全屏主题，API 21 及以上继续使用 Material 主题。
- `IMMERSIVE_STICKY` 只在 API 19 及以上启用；Android 4.2 使用兼容的全屏及隐藏导航栏标志。
- UTF-8 编解码不再调用 API 19 才提供的 `StandardCharsets`。
- 颜色资源读取不再调用 API 23 才提供的 `Activity.getColor()`。
- API 17—20 启动时主动启用系统已实现但默认可能关闭的 TLS 1.2，避免旧电视访问 HTTPS 数据接口失败。

## 验证

- `test`、`lint`、`assembleRelease` 均通过，Lint 没有 `NewApi` 问题。
- release APK 为 `versionCode=4`、`versionName=1.0.3`、`minSdk=17`、`targetSdk=34`。
- APK 同时具有 v1/v2 签名；生产证书 SHA-256 为 `5b053634fb5e5bd44456f0eb85625c8b9e91c667c7d6289d40c75fc89a1bc0d9`，与 1.0.2 一致，可覆盖升级。
- 当前本机只有 API 28 运行设备，因此完整遥控器与播放回归在 API 28 模拟器完成；API 17 由构建清单、依赖最低版本和静态 API 检查验证。
