# 原应用数据契约

本文件记录新应用实际使用并已在 2026-07-18 验证成功的内容接口。信息来自用户提供 APK 的反编译结果和运行时请求验证，不包含支付密钥或用户凭据。

## 固定标识

| 项目 | 值 |
|---|---|
| ROP 根地址 | `https://fly.daoran.tv/API_ROP/` |
| UBP 授权根地址 | `https://fly.daoran.tv/API_UBP/` |
| 图片根地址 | `https://ottphoto.daoran.tv/HD/` |
| project | `lyhxcx` |
| item | `y8` |
| nodeCode | `001000` |
| Content-Type | `application/json;charset=utf-8` |

服务要求原客户端内置的 `md5` 兼容请求头。尽管名字为 md5，它实际上是服务端用于识别该公开客户端渠道的固定兼容值。实现位于 `RopApi`，不涉及用户账号。

## 已接入接口

| 接口 | 用途 | 主要请求字段 | 主要响应字段 |
|---|---|---|---|
| `recommand/album` | 首页精选 | count, cur, project, userId | data[] |
| `search/album/list` | 按剧种分页 | cur, pageSize, item, sect[] | pb.dataList[] |
| `album/res/list` | 专辑和剧集 | albumCode, cur, pageSize, project, userId | album, pb.dataList[] |
| `play/get/playurl` | 临时 HLS 地址 | item, nodeCode, project, px, resCode, userId | playUrls.hd / playres.playurl |
| `user/login/init` | 设备身份及会员授权初始化 | userId, memberId, project[], platform, resolution, stbType | statusMap.lyhxcx.order, userVo |

接口成功码为 `10000000`。播放地址包含短期授权参数，所以每次换播都会重新请求，不能持久化或打包到 APK。

## 图片规则

接口中的相对图片路径拼接到图片根地址。应用只在内存中缓存 Bitmap；JSON 响应则写入应用私有缓存目录，用于短时断网回退。

## 访问边界

- 匿名 ID 在首次启动时随机生成并只保存在应用私有 SharedPreferences。
- 不硬编码真实用户、会员或支付凭据。
- `needBuy == 0`、专辑或剧集 `freeFlag == 1` 的内容完整播放。
- `statusMap.lyhxcx.order > 0` 时，服务端确认当前设备具备会员权限，会员内容完整播放。
- 其余 `needBuy == 1` 的会员内容只允许原应用规定的 180 秒试看。
- 原厂支付、会员登录和第三方厂商 SDK 未复制。

运行时核查发现，用户提供的源 APK 中 `UserInfo.isVIP()` 的实际字节码无论 `auth` 值为何都返回 `true`，与同一时刻授权接口返回的 `order=0` 不一致。新实现不复制该客户端绕过，只接受服务端订购状态和内容自身免费标志。
