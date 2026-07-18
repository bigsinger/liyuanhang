# 遥控器适配验证报告

验证日期：2026-07-18

设备：本机 Android 模拟器 `emulator-5554`，Android 9 / API 28，1920×1080

输入方式：仅 `adb shell input keyevent`，未使用触摸或鼠标

## 验证结果

| 场景 | 键序列/动作 | 结果 |
|---|---|---|
| 主页顶部到导航 | DOWN, RIGHT | 焦点按预期从头部进入搜索/我的/精选 |
| 精选首屏矩阵 | DOWN, LEFT/RIGHT | 可在大卡片与右侧四张卡片之间移动 |
| 下方页面板块 | DOWN 连续操作 | 可进入常看剧种和动态专辑行，页面自动滚动 |
| 专辑打开 | CENTER | 进入真实专辑详情并加载剧集 |
| 详情操作 | DOWN, CENTER | 可在播放、收藏、剧集之间移动并打开播放器 |
| 播放准备 | CENTER 进入播放器前链路 | 成功取得临时 HLS，Media3 解码并实际出帧 |
| 播放一级菜单 | 播放中 CENTER | 左侧“历史与剧种”出现，焦点位于历史 |
| 播放二级菜单 | DOWN×2, CENTER | 选择京剧后右列加载 20 个真实专辑，焦点进入第一项 |
| 二级菜单移动 | DOWN/UP | 右侧项目逐项移动并保持可见 |
| 换播 | CENTER | 重新读取专辑第一集、关闭侧栏并切换视频 |
| 服务端授权状态 | 启动时请求 `user/login/init` | 模拟器匿名设备返回 `order=0`，界面显示未订购 |
| 免费标志 | 侧栏选择 `freeFlag=1` 剧目 | 标为“完整”；快进到 210 秒后继续播放，连续截图画面不同 |
| 未授权会员剧目 | 侧栏选择 `needBuy=1/freeFlag=0` 剧目 | 标为“试看”；快进后日志确认在 186038ms 暂停 |
| 返回隐藏菜单 | BACK | 只隐藏侧栏，不退出播放器 |
| 逐层返回 | BACK | 播放器 → 详情 → 主页 |

## 证据文件

- `test-evidence-release/01-home.png`：release 包首页布局与焦点
- `test-evidence-release/02-detail.png`：遥控器进入的详情页
- `test-evidence-release/03-player.png`：release 包真实 HLS 解码出帧
- `test-evidence-release/04-player-level1.png`：播放器一级剧种菜单
- `test-evidence-release/05-player-level2.png`：播放器二级真实专辑菜单
- `test-evidence-release/06-player-after-switch.png`：确定键换播后的播放器
- `test-evidence-release/07-access-menu.png`：同一侧栏中的“完整/试看”分类
- `test-evidence-release/08-paid-preview-guard.png`：未授权会员剧目试看边界
- `test-evidence-release/09-full-after-210s-a.png`、`09-full-after-210s-b.png`：免费剧目快进超过 180 秒后仍继续出帧

自动化脚本为 `tools/remote-smoke-test.ps1`。脚本末尾检查应用进程崩溃日志；本次走查未发现 `FATAL EXCEPTION`。
