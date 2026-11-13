# Pixel CarPlay 接收端

将 Pixel 作为显示与触控终端，接收 iPhone 的 CarPlay；车辆原有音响可通过 AUX 有线输入播放声音。

基于开源 [DiPlay 0.2.22](https://github.com/shihabal3amri/DiPlay/releases/tag/v0.2.22) 制作了 Pixel 9 Pro 定制实验版。应用名 **Pixel CarPlay**，包名 `com.shihab.diplay.pixeltest`，与原版 `com.shihab.diplay` 并存。完整修改源码在 `upstream/DiPlay-0.2.22/`；原始 APK 和源码压缩包在 `downloads/`。

## 本次设备与状态

2026-11-13 已连接 Pixel 9 Pro（Android 17 / API 37 / arm64），安装 `com.shihab.diplay` 0.2.22（versionCode 41）成功，中文界面可启动。已授予附近设备、附近 Wi-Fi、局域网、麦克风和通知权限。系统 USB 音频自动路由禁用值为 `0`，允许识别兼容 USB DAC 后自动路由。

已完成 iPhone 无线 CarPlay 连接，Pixel 实际显示了 CarPlay 壁纸设置等界面。首次成功会话的日志确认认证通过、`sessionActive=true`，通过 Wi-Fi Direct 接收 H.264 视频，并渲染第一帧。iPhone 报告型号为 `iPhone15,2`、iOS 27.2.1。

定制版固定为可正反横放的横屏，在系统报告的摄像头安全边距基础上，将内容居中放入矩形视口。本机两侧各留 204 px，画面和触控层共用 `2448×1280` 范围，摄像头与物理圆角不会遮住 Dock。默认以 60% 分辨率协商约 `1470×768` 的 H.264 视频，报告 180 mm 宽度以适配图标大小，并使用 SurfaceView 直接输出。全尺寸及较小窗口的 1.3 倍字体截图与触控对齐测试通过。

当前采用 **60 fps 方案**，源码、设置与协商数据均限制在 60 fps 以内；旧版保存的 90/120 也会被限制到 60。此前 120 fps 试验会出现严重卡顿，用户还报告 iPhone 的 CarPlay 设置卡住，因此已撤回该选项。

针对顺滑度，默认启用 SurfaceView、独立的主画面解码输出线程和按发送时间戳显示的自适应缓冲。Pixel 初始视频缓冲为 50 ms，随后由实际解码时序调整；稳态采样约 40–60 ms。Surface 声明 60 fps 固定内容，并向系统请求匹配刷新率。连续手势测试中，画面提交间隔 P90 从约 33.3 ms 降到约 16.7 ms；恢复临时暂停的后台扫描后，另一轮有效采样 P90 为约 16.7 ms。用户反馈明显顺畅。该指标不等于所有场景持续收到 60 个不同画面：静止时 iPhone 会减少视频帧，手势间歇与网络停顿也会降低平均帧率。[Android 帧率接口](https://developer.android.com/media/optimize/performance/frame-rate)

当前默认连接方案为 **5 GHz Wi-Fi Direct，首选信道 149，1000 ms 无线音乐缓冲**。Pixel 的无线启动握手等待从 5 分钟缩短为 60 秒，实际渲染后继续使用已有的活跃会话续期机制。重新配对后的实机记录中，首次连接约 9 秒进入 AirPlay 会话，随后通过硬件 H.264 解码器输出 `1470×768 / operatingRate=60 / outputThread=true`。

此前原版 2.4 GHz Wi-Fi Direct 的基线最长音频接收间隔约 1236 ms，22 个统计窗口出现 11 次缓冲耗尽。原生 5 GHz 热点曾在约 60 秒真实音乐样本中取得 0 次缓冲耗尽、0 次重新缓冲，最长间隔 414 ms，用户反馈明显改善；但本轮多次重连停在无线切换阶段，因此保留为实验性备选，当前不作为默认。其代码保留 Android 17 `LOCAL_NETWORK` 上游网络识别修复，以及公开接口的 5 GHz/149 信道请求；实际网络凭据和频段仍读取系统返回值。不带配置的热点请求在本机曾回落到 2.4 GHz，已拒绝使用。

最终启用自动 Wi-Fi 隔离后的 12 个音频统计窗口（约 60 秒）取得 **0 次缓冲耗尽、0 次重新缓冲、0 次解码丢包**，最长接收间隔约 420 ms；期间连接未失败。两轮正常重连、普通 Wi-Fi 暂停及退出恢复均已通过实机验证。车辆 AUX、驾驶途中、长时间运行、导航、Siri 和通话仍需实际验证。**Pixel 扬声器的结果不代表车辆音响已联调成功。**

车机照片显示版本号 `VW1.09 20151013`；照片没有提供确定型号或 AUX/USB 音频能力。用户将稍后检查音源菜单与接口。

## 无线连接

1. iPhone 与 Pixel 均开启蓝牙和 Wi-Fi，在系统蓝牙设置完成配对。需要时同时确认两端的配对提示，并允许 iPhone 使用 CarPlay。
2. 打开 **Pixel CarPlay**，选择已配对的 iPhone 并连接。此机默认使用 **Wi-Fi Direct / 5 GHz / 信道 149**。
3. 保留 H.264、60 fps、60% 分辨率、1000 ms 无线音乐缓冲和“平滑视频”。诊断 FPS 浮层默认关闭。
4. Pixel 5 GHz 原生热点仍是实验性备选，当前重连不够可靠；本机 36/44 信道的热点请求曾被拒绝，已实测的 5 GHz 信道是 149。
5. CarPlay 设置冻结后，曾需要在 iPhone 忽略 DiPlay 并重新进行蓝牙配对；普通重连无需重复此步骤。90/120 fps 已从界面和协商上限中移除。

详见上游 [安装与连接](https://github.com/shihabal3amri/DiPlay/blob/v0.2.22/docs/INSTALL.md)及[兼容性](https://github.com/shihabal3amri/DiPlay/blob/v0.2.22/docs/COMPATIBILITY.md)。

## 本机连接优化与重启后恢复

实测 Pixel 一边连接家庭 5 GHz Wi-Fi、一边运行 5 GHz Wi-Fi Direct，会出现音频缓冲耗尽及 iAP 隧道断开。本机专用优化通过已授权的本机 ADB，在 CarPlay 期间暂停其他 Wi-Fi 的自动连接，并释放当前普通 Wi-Fi 连接；CarPlay 断开后恢复自动连接。操作仅针对 Pixel 9 Pro，Wi-Fi Direct 与保存的网络凭据均保留。现有持久恢复标记用于处理异常退出。

用户已明确授权开启 Pixel 的 ADB TCP 5555。调试入口仍使用 RSA 密钥认证，应用仅连接本机 `127.0.0.1`；本机应用密钥已通过系统授权。重启 Pixel 后网络 ADB 可能关闭，此时通过 USB 连接 Mac 后运行：

```bash
bash scripts/enable-pixel-local-adb.sh
```

若 Pixel 出现调试授权提示，勾选“一律允许”并点“允许”，再打开 CarPlay。该脚本只接受已安装本定制版的 Pixel 9 Pro。关闭网络 ADB 时，先在应用主页点“断开连接”、等待 Wi-Fi 恢复，再通过 USB 运行 `adb -d usb`。网络 ADB 关闭期间，使用 CarPlay 前需要手动断开其他普通 Wi-Fi。

## 向车辆音响输出有线音频

建议拓扑：

```text
iPhone ──无线 CarPlay──> Pixel 9 Pro
                            │ USB-C 数字音频
                        带 DAC 的转接器
                            │ 3.5 mm 音频线
                         车机 AUX IN ──> 车辆音响
```

需要确认车机存在 **AUX IN / 外接音源 / AV IN 的音频输入**。若是 3.5 mm AUX 输入，使用带 DAC 的 USB-C → 3.5 mm 转接器与双公头音频线；若是 RCA 左右声道输入，则使用相应的 3.5 mm → 双 RCA 音频线。Pixel 官方要求 USB-C 音频配件支持数字音频，普通无 DAC 的被动转接线不适用。[Pixel 官方说明](https://support.google.com/pixelphone/answer/7539047?hl=en)

接线后在车机选择 AUX 音源，Pixel 保留 USB 音频自动路由，并确认媒体输出指向 USB 音频设备。DiPlay 的媒体与导航使用常规 Android 音频通道；不要将本方案误设为“iPhone 直连车辆蓝牙音频”。音乐、导航、Siri、通话可能使用不同路由，必须逐项验证。

**普通 USB 充电/读 U 盘口不能据此认定能接收 Pixel 的实时音频。** 在没有车机协议/型号证据前，不承诺一根 USB 数据线直连就能播放。有线音频也不会把 CarPlay 画面传到原车屏幕：当前画面显示在 Pixel。

需要边充电边播放时，可选兼容 Pixel、同时支持 USB 数字音频与 PD 供电的扩展器；需验证实际充电和音频是否同时工作。音频外设识别和路由可参照 [Android USB 音频文档](https://source.android.com/docs/core/audio/usb)。

## 复用命令

Mac 已有 `adb`。Pixel 使用 USB 调试连接电脑并允许授权后，在本目录运行：

```bash
bash scripts/pixel-carplay.sh status
bash scripts/pixel-carplay.sh install
bash scripts/pixel-carplay.sh open
bash scripts/pixel-carplay.sh audio
bash scripts/pixel-carplay.sh logs
```

默认使用唯一的 USB Pixel；有多台设备时设置 `ANDROID_SERIAL`。脚本只面向主用户，会检查设备型号。`install` 校验固定版本 SHA-256，使用覆盖安装保留应用配置，签名不匹配会由 Android 拒绝，不会主动卸载。

`artifacts/` 只保存本地诊断且不进入 Git。更完整的应用报告可在 DiPlay → 设置 → 诊断 → 保存诊断报告中生成。

## 最终验证记录（2026-11-13）

- 单元测试 3,550 项，0 失败、0 错误；上游要求的三个模块 lint 和构建全部通过。
- 连续两轮正常断开与重连：启动后暂停其他 Wi-Fi 自动连接并释放普通 Wi-Fi；正常断开后恢复原有 Wi-Fi；再次连接约 6 秒进入 CarPlay。
- 60 fps、60% 分辨率、平滑视频、自适应视频缓冲、1000 ms 无线音乐缓冲均已在实机确认。设备 APK 与交付文件 SHA-256 一致，签名及 16 KB 对齐校验通过。
- 视频顺滑度由用户实际滑动确认；最终约 60 秒真实音乐样本：12 个统计窗口、2934 个接收包、0 次缓冲耗尽、0 次重新缓冲、0 次解码丢包，最长接收间隔 420 ms。期间无连接失败，普通 Wi-Fi 按会话暂停。详细结果见本地 `artifacts/pixel60-final-60second-music-summary.json`。
- 临时“接线保持亮屏”已恢复原值；使用时由 CarPlay 窗口保持亮屏。ADB 端口按用户授权保留，Wi-Fi 暂停与恢复随 CarPlay 会话处理。

当前 APK SHA-256：`c39d8b5f6e776ac73436d4cc60388f8c4e5dbc83cab3e241fdbd848749eaebd9`。

## 编译定制版

首次克隆后，请从 [DiPlay 0.2.22 官方发布页](https://github.com/shihabal3amri/DiPlay/releases/tag/v0.2.22) 下载原版 APK，保存为 `downloads/DiPlay-0.2.22.apk`，并准备 Android SDK 与 JDK。安装包、日志、本地工具链和运行身份资产不随 Git 仓库分发；构建脚本会校验原版 APK 的固定 SHA-256。

```bash
bash scripts/build-pixel.sh checks
# 仅生成安装包：
bash scripts/build-pixel.sh apk
```

本地 SDK 位于 `.toolchains/android-sdk`，也可通过 `ANDROID_HOME` 指向已有 SDK；需要兼容 Gradle 9.5 的 JDK。脚本执行上游 AGENTS.md 要求的单元测试、三个模块的 lint 与构建，并生成独立运行的调试 APK：`downloads/Pixel-CarPlay-0.2.22-pixel.apk`。包名 `com.shihab.diplay.pixeltest`，版本 `0.2.22-pixel60-v1` / code 42，安装时使用 `adb install -r` 保留配对和设置。

脚本仅从通过校验的原版 APK 提取两项运行所需身份资产到忽略目录 `.private/`，不会将密钥写入源码或补丁。`patches/diplay-pixel.patch` 记录相对原始源码压缩包的修改；测试、截图和设备日志保存在忽略目录 `artifacts/`，其中可能包含个人信息，分享前需检查。

## 官方文件与来源

`downloads/` 保存原始 APK 与相同版本源码压缩包，未修改上游。源码快照对应提交 `28d6002ba00320f0ba745212160b08759e4f60b9`。

| 文件 | SHA-256 |
| --- | --- |
| `DiPlay-0.2.22.apk` | `7d04db263834f22010a86847766928113d3503a273e4d2d3440d21552e173139` |
| `DiPlay-0.2.22-source.zip` | `81ba65e045dade0bd8d47ba0798851030233a8724aeaf27f490a8f984feeeb38` |

APK v2 签名验证通过，证书 SHA-256：`87b38b12788dcb202a961215f2572e30ec2dc9d8ef4bc070d05f77e49291a363`；16 KB ZIP 对齐检查通过。

上游主体代码以 [GPL-3.0](LICENSE) 发布，DiAuto 派生界面另有 [AGPL-3.0 许可](upstream/DiPlay-0.2.22/docs/licenses/DiAuto-AGPL-3.0.txt)，其他组件的许可证与署名亦保留在源码内。上游公开预览版未获 Apple 认证，所含实验性配件身份的长期 iOS 兼容性未获保证。官方 APK 包含接收所需配置，普通源码构建不自动拥有同等配置，详见 [上游 README](https://github.com/shihabal3amri/DiPlay/tree/v0.2.22) 与 [构建说明](https://github.com/shihabal3amri/DiPlay/blob/v0.2.22/docs/BUILD.md)。
