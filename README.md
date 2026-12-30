# Flash Trigger For FT232

**语言 / Language：** [简体中文](#zh-cn) | [English](#english-guide)

> 基于 FT232（FT232RL）USB 转串口的安卓引闪触发 App，按毫秒级时序控制闪光灯与手机快门。
>
> An Android flash-trigger app driven by an FT232 (FT232RL) USB-to-serial chip, firing the flash and shutter on millisecond-precise timers.

## 下载 APK / Download APK

[![Download APK](https://img.shields.io/badge/Download-APK-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/zxygho/flash-trigger-for-ft232/releases/latest/download/flash_trigger_v17.apk)

- **中文**：点击上方绿色按钮直接下载最新版 APK（也可前往 [Releases 发布页](https://github.com/zxygho/flash-trigger-for-ft232/releases) 查看版本说明与全部附件）。包名 `com.zy.flashtrigger.v17`，可与旧版本并存安装，支持 Android 6.0（API 23）及以上。
- **English**: Click the green button above to download the latest APK directly (or visit [Releases](https://github.com/zxygho/flash-trigger-for-ft232/releases) for release notes and all assets). Package name `com.zy.flashtrigger.v17`, coexists with older versions; requires Android 6.0 (API 23) or later.

---

<a id="zh-cn"></a>

## 功能特性

- **三段触发时序**：拍照延迟（按下→点快门）、闪光延迟（按下→引闪）、闪光通电时长（脉冲宽度），均以毫秒为单位可调。
- **悬浮窗双按钮**：触发按钮 + 相机标定按钮；相机按钮以箭头方向（上→右→下→左）锚定点按落点，可设外移偏移。
- **时序方案库（10 组）**：保存 / 另存 / 编辑 / 覆盖确认；选中方案后主页参数自动同步，方案名可记录快门、ISO、光圈（如 `1/125,ISO100,f4`）。
- **多语言界面**：English / 简体中文 / 繁體中文，应用内可切换。
- **无障碍点按**：无障碍服务在相机界面按标定位置执行点按快门；悬浮前台服务常驻。
- **按钮外观可调**：直径、颜色、字号、文字、自定义图片均可配置，悬浮层即时生效。

## 硬件链路

- FT232 的 `DTR#` 低电平有效，经 MOS / 光耦 / 继电器隔离后驱动闪光灯触发端。
- 闪光灯侧独立供电，与 USB 侧共地；App 只输出控制信号，**不接触闪光灯高压触点**。
- 接线：FT232 `DTR` → MOS 板 `TRIG`，两者 `GND` 共地；若实测输出方向相反，可在界面勾选「反相输出」。

## 构建环境

| 项 | 版本 |
| --- | --- |
| JDK | 17 |
| Android Gradle Plugin | 8.5.0 |
| Gradle | 8.7 |
| compileSdk / targetSdk | 34 |
| minSdk | 23 |

## 快速开始

1. Clone 本仓库。
2. **还原启动图标**：仓库未直接存放二进制 PNG（推送通道限制），图标以 base64 分片存放在 `tools/icons/` 目录中，先执行：

   ```bash
   python3 tools/restore_icons.py
   ```

   脚本会解码生成五档 `app/src/main/res/mipmap-*/ic_launcher.png`。
3. 用 Android Studio 打开，或命令行构建调试包：

   ```bash
   gradle assembleDebug
   ```

## 目录结构

```
app/                      # 主应用模块
  src/main/java/com/zy/flashtrigger/
    MainActivity          # 主界面、参数与权限引导
    OverlayService        # 悬浮窗双按钮前台服务
    FlashAccessibilityService  # 无障碍点按快门
    TriggerOrchestrator   # 三段时序编排
    Ft232Controller       # FT232 串口电平控制
    PresetStore / SettingsStore  # 方案库与参数持久化
    LocaleHelper          # 应用内语言包装
  src/main/res/           # 布局、四套语言文案、图标资源声明
libraries/usbserial/      # 第三方 USB 串口驱动（见下方说明）
tools/restore_icons.py     # 从 base64 分片还原五档启动图标
```

## 用到的权限

- 悬浮窗 `SYSTEM_ALERT_WINDOW`、前台服务 `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE`、通知 `POST_NOTIFICATIONS`；
- 无障碍服务（用于跨界面点按快门）；
- USB Host（OTG 识别 FT232 设备）。

## 第三方代码

- `libraries/usbserial` 源自 [mik3y/usb-serial-for-android](https://github.com/mik3y/usb-serial-for-android)，许可证为 Apache-2.0；原作者版权声明保留在各驱动源码头部。

## 许可证

本项目采用 **GPL-3.0** 许可证，详见 [LICENSE](LICENSE)。

## 免责声明

本项目涉及闪光灯、继电器等外设，接线、隔离与供电请自行核验并符合相关安全规范；作者不对由此造成的硬件损坏或人身安全问题承担责任。

---

<a id="english-guide"></a>

## English Guide

### Features

- **Three-stage trigger timing**: Shutter delay (button press → shutter tap), flash delay (button press → flash trigger), and flash pulse duration (on-time). All values are adjustable in milliseconds.
- **Dual floating buttons**: A trigger button plus a camera-marker button. The camera button acts as a directional arrow marker (up → right → down → left) that anchors the actual tap point, with a configurable outward offset.
- **Timing preset library (10 slots)**: Save, Save As, edit, and overwrite confirmation. Selecting a preset automatically syncs the parameters on the main screen. Preset names can record shutter speed, ISO, and aperture (e.g., `1/125,ISO100,f4`).
- **Multilingual UI**: English, Simplified Chinese (简体中文), and Traditional Chinese (繁體中文), switchable inside the app.
- **Accessibility tap**: An accessibility service taps the calibrated shutter position in the camera app; a foreground overlay service keeps the floating buttons available.
- **Customizable button appearance**: Diameter, color, font size, label text, and custom image can all be configured and applied to the overlay immediately.

### Hardware Wiring

- The FT232 `DTR#` line is active-low. It drives the flash trigger input through an isolated MOSFET / optocoupler / relay stage.
- The flash unit is powered independently and shares GND with the USB side. The app only outputs logic control signals and **never touches the high-voltage contacts of the flash**.
- Wiring: FT232 `DTR` → MOSFET board `TRIG`, with `GND` connected together. If the measured output polarity is inverted, enable **"Invert output"** (「反相输出」) in the app.

### Build Environment

| Item | Version |
| --- | --- |
| JDK | 17 |
| Android Gradle Plugin | 8.5.0 |
| Gradle | 8.7 |
| compileSdk / targetSdk | 34 |
| minSdk | 23 |

### Quick Start

1. Clone this repository.
2. **Restore the launcher icons**: Binary PNGs are not stored directly in the repository (upload-channel limitation). Instead, they are stored as base64 fragments in `tools/icons/`. Run:

   ```bash
   python3 tools/restore_icons.py
   ```

   This decodes and generates all five densities at `app/src/main/res/mipmap-*/ic_launcher.png`.
3. Open the project in Android Studio, or build a debug APK from the command line:

   ```bash
   gradle assembleDebug
   ```

### Project Structure

```
app/                      # Main application module
  src/main/java/com/zy/flashtrigger/
    MainActivity          # Main UI, parameters, and permission onboarding
    OverlayService        # Foreground service for the dual floating buttons
    FlashAccessibilityService  # Accessibility-based shutter tapping
    TriggerOrchestrator   # Three-stage timing orchestration
    Ft232Controller       # FT232 serial line-level control
    PresetStore / SettingsStore  # Persistence for presets and settings
    LocaleHelper          # In-app language wrapper
  src/main/res/           # Layouts, four locale string sets, icon resource declarations
libraries/usbserial/      # Third-party USB serial driver (see below)
tools/restore_icons.py     # Restores the five launcher icons from base64 fragments
```

### Permissions

- Overlay `SYSTEM_ALERT_WINDOW`, foreground service `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE`, and notifications `POST_NOTIFICATIONS`;
- Accessibility service (used to tap the camera shutter across apps);
- USB Host (to detect the FT232 device over OTG).

### Third-party Code

- `libraries/usbserial` comes from [mik3y/usb-serial-for-android](https://github.com/mik3y/usb-serial-for-android), licensed under Apache-2.0. Original copyright notices are preserved at the top of each driver source file.

### License

This project is licensed under **GPL-3.0**. See [LICENSE](LICENSE) for details.

### Disclaimer

This project involves external hardware such as camera flashes and relays. You are responsible for verifying wiring, isolation, and power supply arrangements in compliance with applicable safety standards. The author assumes no liability for hardware damage or personal injury resulting from its use.

---

## 请我喝杯咖啡 / Buy me a coffee

如果这个项目对你有帮助，欢迎请我喝杯咖啡 ☕；你的支持是持续维护和迭代的动力。

> If this project helped you, feel free to buy me a coffee ☕. Your support keeps it maintained.

| 微信支付 WeChat Pay | 支付宝 Alipay |
| :---: | :---: |
| ![微信收款码](docs/donate/wechat.webp) | ![支付宝收款码](docs/donate/alipay.webp) |

---

## 新用户领红包 / New User Red Packet

**🧧 支付宝扫码领红包（新用户/天天优惠）**：用支付宝 App 扫描下方二维码即可领取消费红包，金额与规则以支付宝活动页面展示为准。你领红包的同时，作者也会获得一份平台奖励（不额外花你的钱），也是支持本项目的一种方式。

> **🧧 Claim an Alipay Red Packet (new users / daily offers)**: Scan the QR code below in the Alipay app to claim a red packet. Amounts and terms follow Alipay's campaign page. Scanning it also gives the author a small platform reward at no extra cost to you — another easy way to support this project.

<p align="center"><img src="docs/donate/alipay_redpacket.webp" alt="支付宝扫码领红包 / Alipay Red Packet" width="260"></p>
