# ZilinX


![Release](https://img.shields.io/github/v/release/zilinhero/ZilinX)
![License](https://img.shields.io/github/license/zilinhero/ZilinX)
![GitHub Downloads](https://img.shields.io/github/downloads/zilinhero/ZilinX/total?label=GitHub%20Downloads)
[![Xposed Downloads](https://img.shields.io/github/downloads/Xposed-Modules-Repo/io.github.zilinhero.zilinx/total?label=Xposed%20Downloads&color=blue)](https://github.com/Xposed-Modules-Repo/io.github.zilinhero.zilinx/releases)
[![Telegram](https://img.shields.io/badge/Telegram-Join%20Group-26A5E4?logo=telegram&logoColor=white)](https://t.me/zilinxx)

A lightweight Vector / LSPosed module that sets the default video playback speed in X (Twitter) to a configurable 1x, 1.25x, 1.5x or 2x (default) while preserving native manual speed controls.

**[Download Latest Release](https://github.com/zilinhero/ZilinX/releases/latest)**

## Features

- Configurable default playback speed for timeline videos.
- Configurable default playback speed in the video viewer.
- Native manual playback speed controls remain functional.
- Settings screen and optional launcher icon (hidden by default).
- Dynamic compatibility with a local verified-profile cache and a manual rescan option.
- No network permissions.
- No background services.
- No module-side data collection.

## Compatibility

| Item | Details |
|---|---|
| Module version | 3.1.0 |
| Target app | X (Twitter) |
| Target package | com.twitter.android |
| Compatibility | X 12.51.0-prod.01 (312510001) device-tested in Phases 4 and 5; two preceding supplied builds offline verified |
| Tested device | Google Pixel 9 Pro |
| Tested OS | Android 17 |
| Tested framework | Vector |
| Required API | Modern libxposed API 102 |
| Module package | io.github.zilinhero.zilinx |

Requires Vector or an LSPosed framework compatible with modern libxposed API 102.

ZilinX discovers playback targets using conservative DEX structure and local instruction patterns, then validates runtime types. Version 3.1.0 accepts variable configuration argument counts, derives the mask position from the verified constructor, and discovers viewer state assignment and repository calls without fixed total method lengths. The persistent settings check still depends on a specific layout. Cache schema 2 replaces schema 1. Verified targets are cached locally per APK build and rescan token. Unknown or ambiguous layouts retain native behavior. Future X updates are not guaranteed to work. X 12.46.1 is not verified with the dynamic scanner. The final release build requires a final device smoke test.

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

Unlike modules that continuously override player speed, ZilinX preserves native manual playback speed controls. If compatibility fails, request a rescan in ZilinX settings and restart X. Actual Hook installation status is available via `adb logcat -v time -s ZilinX:I`.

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
- 保留自适应应用图标；新增动态识别、本地缓存及手动重新扫描入口。

需要支持现代 libxposed API 102 的框架。

3.1.0 使用 DEX 结构与局部指令特征动态定位播放入口，并进行反射校验。配置参数数量和 Mask 索引动态确定，视频状态及仓库调用不再依赖固定方法总长度；持久配置仍有固定结构限制。缓存升级至 Schema 2。X 12.51.0-prod.01（312510001）已通过 Phase 4 和 Phase 5 真机验收，前两个提供的构建通过离线验证，尚未重新真机测试。12.46.1 尚未使用动态扫描器验证。未来版本不保证兼容；无可靠匹配时保留原生行为。正式版 APK 仍需最终真机回归测试。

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
