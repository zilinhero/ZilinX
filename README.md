# ZilinX

A lightweight modern Xposed module that makes 2× the default video playback speed in X (Twitter), while preserving native manual speed controls.

## Features

- Timeline and video viewer default to 2×.
- Choose other speeds, including 1×, using X’s native playback menu.
- No settings screen, network permission, background service, or module-side data collection.

## Compatibility

- Target: `com.twitter.android`
- Tested X version (0.3.0): `12.46.1-prod.01` (312461001)
- Tested device/framework (0.3.0): Pixel 9 Pro, Android 17, Vector
- Requires a framework supporting modern libxposed API 102.
- Package: `io.github.zilinhero.zilinx`

Other X versions are not guaranteed to work. Obfuscated hook targets can change after X updates. The 1.0.0 public package retains the validated hook logic, but must be built and retested before publication.

## Installation

Install the signed APK, enable ZilinX in Vector, select only X as its scope, disable conflicting speed modules, and force-stop and reopen X. To restore default X behavior, disable ZilinX and restart X.

---

## 中文说明

ZilinX 是一个轻量级现代 Xposed 模块，将 X（Twitter）首页和独立视频页面的默认播放速度设为 2 倍，同时保留 X 原生手动调速功能。不强制锁定倍速，不提供额外设置界面，不申请网络权限，不运行后台服务，不收集用户数据。

已验证环境（0.3.0）：Pixel 9 Pro / Android 17 / Vector / X 12.46.1-prod.01。需要支持 libxposed API 102 的框架。1.0.0 公开版保留原有 Hook 逻辑，发布前需重新编译、真机复测。其他 X 版本不保证兼容，宿主更新后可能需要重新适配。

安装 APK，在 Vector 中启用模块，仅勾选 X，禁用其他调速模块，强行停止并重新打开 X。停用模块并重启 X 即可恢复原生行为。

## Build / 构建

- Java 17 source compatibility; AGP 9.4.0; compileSdk 37; minSdk 32; targetSdk 36.
- Copy the known-working Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/`) from the previous project; it is not included in this source archive.
- Open the project in Android Studio, sync and generate a signed release APK. Keep your signing key and passwords private.
- `versionCode=4`, `versionName=1.0.0`; release tag `4-1.0.0`.

## Implementation

The module changes default values at three X configuration/state initialization points; it does not intercept native manual speed changes. It uses version-specific reflective hooks and logs initialization failures.
