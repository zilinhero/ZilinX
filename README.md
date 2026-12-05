# ZilinX

![Release](https://img.shields.io/github/v/release/zilinhero/ZilinX)
![License](https://img.shields.io/github/license/zilinhero/ZilinX)
![GitHub Downloads](https://img.shields.io/github/downloads/zilinhero/ZilinX/total?label=GitHub%20Downloads)
[![Xposed Downloads](https://img.shields.io/github/downloads/Xposed-Modules-Repo/io.github.zilinhero.zilinx/total?label=Xposed%20Downloads&color=blue)](https://github.com/Xposed-Modules-Repo/io.github.zilinhero.zilinx/releases)
[![Telegram](https://img.shields.io/badge/Telegram-Join%20Group-26A5E4?logo=telegram&logoColor=white)](https://t.me/+nNqW6cubF4QxYjUx)

A lightweight Vector / LSPosed module that sets the default video playback speed in X (Twitter) to a configurable 1x, 1.25x, 1.5x or 2x (default) while preserving native manual speed controls.

**[Download Latest Release](https://github.com/zilinhero/ZilinX/releases/latest)**

## Features

- Configurable default playback speed for timeline videos.
- Configurable default playback speed in the video viewer.
- Native manual playback speed controls remain functional.
- Settings screen and optional launcher icon (hidden by default).
- No network permissions.
- No background services.
- No module-side data collection.

## Compatibility

| Item | Details |
|---|---|
| Module version | 2.0.0 |
| Target app | X (Twitter) |
| Target package | com.twitter.android |
| Supported X versions | 12.46.1-prod.01 (312461001), 12.48.1-prod.01 (312481001) |
| Tested device | Google Pixel 9 Pro |
| Tested OS | Android 17 |
| Tested framework | Vector |
| Required API | Modern libxposed API 102 |
| Module package | io.github.zilinhero.zilinx |

Requires Vector or an LSPosed framework compatible with modern libxposed API 102.

The X 12.48.1 playback compatibility profile was tested during v1.1.0 development. The previous 12.46.1 profile is retained. The v2.0.0 settings and icon changes require release-build device verification. Profiles are selected by exact constructor signatures, not versionCode. Unmatched or ambiguous signatures are skipped. Other builds and framework configurations are not guaranteed to work.

## Installation

1. Download and install the APK from Releases.
2. Enable ZilinX in Vector or a compatible LSPosed framework.
3. Select X as the module scope.
4. Disable other conflicting playback speed modules.
5. Open ZilinX settings from the module manager, choose a speed, and wait for successful synchronization.
6. Force-stop and reopen X.

The launcher icon is hidden by default. If the manager cannot open settings, use `adb shell am start -n io.github.zilinhero.zilinx/.MainActivity`.

To restore original playback behavior, disable ZilinX and restart X.

## Implementation

ZilinX modifies the default playback speed at three configuration and state initialization points within X.

Unlike modules that continuously override player speed, ZilinX preserves native manual playback speed controls.

## Build

Requirements:

- Java 17 source compatibility
- Android SDK 37
- Android Gradle Plugin 9.4.0
- Gradle 9.6.0

Clone the repository and open it in Android Studio.

Alternatively, build a debug APK using the included Gradle Wrapper.

Windows:

`gradlew.bat assembleDebug`

Linux / macOS:

`./gradlew assembleDebug`

## 中文说明

ZilinX 是一个轻量级 Vector / LSPosed 模块，仅实现一个功能：将 X（Twitter）的视频默认播放速度设置为 1、1.25、1.5 或 2 倍速（默认 2 倍），同时保留原生手动调速功能。

- 首页 Timeline 视频默认倍率可设置。
- 独立视频播放页面默认倍率可设置。
- 支持原生手动调速，包括恢复 1 倍速。
- 新增设置界面，桌面图标默认隐藏；无网络权限、无模块自建后台服务，不收集用户数据。
- 从模块管理器打开设置，修改倍速并同步成功后重启 X。
- 2.0.0 新增自适应应用图标；正式构建的设置功能及图标仍需真机验收。

需要支持现代 libxposed API 102 的框架。

适配 X 12.46.1-prod.01（312461001）及 12.48.1-prod.01（312481001）。新版倍速适配已在 v1.1.0 开发阶段进行真机测试；旧版适配保留，本次未重新真机验证。根据完整构造方法签名选择兼容配置，无匹配或匹配歧义时跳过。其他版本不保证兼容。

## Community & Support

Join our Telegram group for:

- Bug reports and troubleshooting
- Compatibility feedback
- Module updates and announcements
- Feature discussions

**[Join the Telegram Group](https://t.me/+nNqW6cubF4QxYjUx)**

欢迎加入 Telegram 交流群，反馈使用问题、交流兼容性情况及获取模块更新消息。

## License

MIT License.

## Disclaimer

This is an independent third-party module and is not affiliated with X Corp.
