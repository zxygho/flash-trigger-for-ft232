# Flash Trigger For FT232

> 基于 FT232（FT232RL）USB 转串口的安卓引闪触发 App，按毫秒级时序控制闪光灯与手机快门。
>
> An Android flash-trigger app driven by an FT232 (FT232RL) USB-to-serial chip, firing the flash and shutter on millisecond-precise timers.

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
2. **还原启动图标**：仓库未直接存放二进制 PNG（推送通道限制），图标以 base64 内嵌在脚本中，先执行：

   ```bash
   python3 tools/restore_icons.py
   ```

   脚本会解码生成五档 `app/src/main/res/mipmap-*/ic_launcher.png`。
3. **还原收款码图片**（仅 README 展示用，不参与构建）：

   ```bash
   python3 tools/restore_donate.py
   ```

   脚本会解码生成 `docs/donate/wechat.webp`、`docs/donate/alipay.webp`。
4. 用 Android Studio 打开，或命令行构建调试包：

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
tools/restore_icons.py     # 从内嵌 base64 还原五档启动图标
tools/restore_donate.py    # 从内嵌 base64 还原微信 / 支付宝收款码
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

## 请我喝杯咖啡 / Buy me a coffee

如果这个项目对你有帮助，欢迎请我喝杯咖啡 ☕；你的支持是持续维护和迭代的动力。

> If this project helped you, feel free to buy me a coffee ☕. Your support keeps it maintained.

| 微信支付 WeChat Pay | 支付宝 Alipay |
| :---: | :---: |
| ![微信收款码](docs/donate/wechat.webp) | ![支付宝收款码](docs/donate/alipay.webp) |
