# ZilinX

![Release](https://img.shields.io/github/v/release/zilinhero/ZilinX)
![License](https://img.shields.io/github/license/zilinhero/ZilinX)
![Downloads](https://img.shields.io/github/downloads/zilinhero/ZilinX/total)
[![Telegram](https://img.shields.io/badge/Telegram-Join%20Group-26A5E4?logo=telegram&logoColor=white)](https://t.me/+nNqW6cubF4QxYjUx)

A lightweight Vector / LSPosed module that sets the default video playback speed in X (Twitter) to 2x while preserving native manual speed controls.

**[Download Latest Release](https://github.com/zilinhero/ZilinX/releases/latest)**

## Features

- Default 2x playback speed for timeline videos.
- Default 2x playback speed in the video viewer.
- Native manual playback speed controls remain functional.
- No settings screen.
- No network permissions.
- No background services.
- No module-side data collection.

## Compatibility

| Item | Details |
|---|---|
| Module version | 1.0.0 |
| Target app | X (Twitter) |
| Target package | com.twitter.android |
| Tested X version | 12.46.1-prod.01 (312461001) |
| Tested device | Google Pixel 9 Pro |
| Tested OS | Android 17 |
| Tested framework | Vector |
| Required API | Modern libxposed API 102 |
| Module package | io.github.zilinhero.zilinx |

Requires Vector or an LSPosed framework compatible with modern libxposed API 102.

Other versions of X and other framework configurations are not guaranteed to work. Updates to X may require module adaptation.

## Installation

1. Download and install the APK from Releases.
2. Enable ZilinX in Vector or a compatible LSPosed framework.
3. Select X as the module scope.
4. Disable other conflicting playback speed modules.
5. Force-stop and reopen X.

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

ZilinX 是一个轻量级 Vector / LSPosed 模块，仅实现一个功能：将 X（Twitter）的视频默认播放速度设置为 2 倍速，同时保留原生手动调速功能。

- 首页 Timeline 视频默认 2 倍速。
- 独立视频播放页面默认 2 倍速。
- 支持原生手动调速，包括恢复 1 倍速。
- 无额外设置界面、无网络权限、无后台服务，不收集用户数据。

需要支持现代 libxposed API 102 的框架。

目前适配 X 12.46.1-prod.01，其他版本不保证兼容。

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
