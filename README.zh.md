<p align="center"><a href="https://ubuntu3010-lang.github.io/pixel-studio-android/zh.html"><img width="100%" src="docs/site/banner.png" alt="Pixel Studio · 安卓蓝牙 LED 屏控制器"></a></p>

<div align="center">

[English](README.md) · **简体中文** · [Français](README.fr.md)

**[↓ 下载 Pixel Studio · 1.0 Alpha 25](https://github.com/ubuntu3010-lang/pixel-studio-android/releases/download/v1.0-alpha.25/PixelStudio-1.0-alpha.25.apk)**　·　**[▶ 体验互动演示](https://ubuntu3010-lang.github.io/pixel-studio-android/zh.html)**

Android 7+　·　Bluetooth　·　[SHA-256](SHA256SUMS)　·　[GitHub Releases](https://github.com/ubuntu3010-lang/pixel-studio-android/releases/tag/v1.0-alpha.25)

[离线演示（ZIP）](https://github.com/ubuntu3010-lang/pixel-studio-android/raw/refs/heads/main/downloads/Pixel-Studio-Demo.zip) · 解压后用浏览器打开 HTML 文件，无需安装。

</div>

# Pixel Studio

Pixel Studio 是一款独立的 **安卓版 iPixel Color 免费替代应用**。[查看屏幕兼容性及切换方法](#ipixel-color)。

用一部安卓手机即可控制多个蓝牙 LED 屏，锁屏后也能继续运行。例如，一块屏幕可以显示倒计时，另一块按日程自动切换内容。每块屏幕的模式、亮度和通知设置相互独立。

- **手动** 可显示时钟、倒计时、秒表、比分、文字或像素画。
- **自动日程** 可定时显示天气、课程表、提醒和低亮度夜间时钟。你可以选择显示哪些 Android 或 iPhone 通知。

| [倒计时](https://ubuntu3010-lang.github.io/pixel-studio-android/zh.html?mode=timer) | [比分](https://ubuntu3010-lang.github.io/pixel-studio-android/zh.html?mode=score) | [天气](https://ubuntu3010-lang.github.io/pixel-studio-android/zh.html?mode=weather) |
| :---: | :---: | :---: |
| [![倒计时](docs/site/timer.png)](https://ubuntu3010-lang.github.io/pixel-studio-android/zh.html?mode=timer) | [![比分](docs/site/score.png)](https://ubuntu3010-lang.github.io/pixel-studio-android/zh.html?mode=score) | [![天气](docs/site/weather.png)](https://ubuntu3010-lang.github.io/pixel-studio-android/zh.html?mode=weather) |

Pixel Studio 支持包括简体中文在内的十种界面语言，无需电脑或账号。时钟和日程可离线运行，天气预报需要联网。

可选 · 只需在另一部安卓手机上安装 [Pixel Relay](https://github.com/ubuntu3010-lang/pixel-studio-android/releases/download/v1.0-alpha.23/PixelRelay-1.0-alpha.23.apk) 以共享其通知。该实验功能仍需双机实测。

## Alpha 25 新功能

长时间断开后，蓝牙恢复时 Pixel Studio 会自动查找已保存的屏幕，无需重新打开应用。 诊断页面显示上次重连耗时。显示失败时，应用会延长重试间隔。

[免费 LED 屏动图](https://ubuntu3010-lang.github.io/pixel-studio-android/zh.html#gifs) · 64 × 16 · 单色

手动 → 像素画 → 图片或 GIF → 导入 → 预览 → 发送动画

### 更多功能

- **制作像素动画。** 从六种图案中选择，或导入图片和 GIF。最多可编辑 16 帧，每帧可选 0.5、1 或 2 秒。播放时请让手机保持在蓝牙范围内。
- **在 iPixel 上发送彩虹文字**，或选择慢速或快速滚动。手动模式下，30 秒后自动恢复时钟。
- **启动番茄钟。** 四轮专注，每轮 25 分钟，中间休息三次，每次 5 分钟。数字随阶段变色，最后一轮结束 8 秒后恢复时钟。
- **添加安卓桌面小组件。** 快速打开计时器、绘图或消息。日程模式下会打开设置，日程继续运行。
- **重新连接。** 应用重启后优先查找已保存的屏幕，再自动连接 iPhone。在 Android 7 和 ACT1033 上遇到蓝牙错误 133 和 22 后，连接均已自动恢复。

[与 iPixel Color 对比](https://ubuntu3010-lang.github.io/pixel-studio-android/compare-zh.html) · [私密反馈](https://ubuntu3010-lang.github.io/pixel-studio-android/zh.html#feedback) · [Alpha 25 法语指南](docs/alpha25.fr.md)

<a id="ipixel-color"></a>

## 怎样从 iPixel Color 切换到 Pixel Studio？

接通屏幕电源并关闭 iPixel Color，释放蓝牙连接。在安卓 7 或更高版本的手机上安装 Pixel Studio，打开“屏幕”，搜索并选择设备。安卓 12 及以上需允许访问附近的设备，安卓 7 至 11 需开启定位服务才能搜索。

| 屏幕 | 支持情况 |
| --- | --- |
| iPixel Color ACT1033 · 64 × 16 | 已在 Android 7 上实机测试 |
| iDotMatrix | 实验性 · 32 × 32 |
| CoolLEDX | 实验性 · 16 行，32 至 248 列，列数为 8 的倍数 |

### [报告问题](https://github.com/ubuntu3010-lang/pixel-studio-android/issues/new?template=bug.yml)　·　[提出建议](https://github.com/ubuntu3010-lang/pixel-studio-android/issues/new?template=idea.yml)

GitHub 反馈公开可见，可使用任何语言。请勿提供个人资料、通知内容、设备地址或备份文件。

<details>
<summary>Alpha 23</summary>

- 在 **设置 → Android → 另一部手机** 中轻触 **连接安卓手机**，即可暂停或恢复连接，无需重新配对。此功能仍处于实验阶段。
- 首次启动时可选择语言、模式和 LED 屏，也可以不连接设备，直接试用预览。
- 在**手动**模式下，可将常用工具置顶。每块屏幕都有独立的本地作品库，用于保存文字和像素画，不会保存手机通知。
- 最后 30 秒内，倒计时数字逐渐变红，闪烁速度逐步加快。暂停时停止闪烁。运行或暂停时均可增加 30 秒。结束时，屏幕会显示自定义提示，8 秒后恢复时钟。
- 在**设置 → LED 显示 → 时钟**中选择字体、颜色和 12 或 24 小时制。
- 断开连接 5 分钟后，服务通知和诊断页面会显示警告。使用电池供电时，应用会延长重试间隔。屏幕确认恢复显示后，警告会自动消失。

- 类别列表显示具体时间。可按星期单独调整时间，在日程的假期设置中指定天气时间。天气请求两次失败后，屏幕会显示当天三小时内的最近一次记录并注明时间。没有可用记录时显示时钟。
- 在设置的诊断中心可测试连接、滚动、夜间显示和天气。显示测试需要先切换到日间时钟。
- 在手动模式下，选择倒计时时长后需按开始。时钟模式下点比分即可显示 0–0。若倒计时或秒表正在运行，可按显示 0–0 替换。

</details>

# 安装与技术指南

## Alpha 25 的 Android 权限

Alpha 25 面向 Android 15（API 35），最低支持 Android 7（API 24）。请在控制手机上打开 **设置 → 权限**。

- Android 12 及以上版本需要允许访问附近的设备才能搜索屏幕。连接 iPhone 还需要蓝牙广播权限。Android 7 至 11 扫描时需要定位权限。Pixel Studio 不请求后台定位权限。
- **Pixel Studio 通知** 控制本应用在手机上显示的提醒。关闭它不影响 LED 屏幕。读取其他应用通知是独立的功能，默认关闭。
- 在 Android 12 及以上版本中，使用自动日程时请允许 **精确闹钟**。否则，Android 可能延迟提醒或错过较短的显示时段。更改权限后，请返回应用检查设备连接。

在 Alpha 25 中，阅读和就寝提醒最多显示 30 秒。临时消息结束后，屏幕会恢复当前时钟、日程内容或手动工具。天气预报仍显示两分钟，自定义消息沿用设置的时长。蓝牙断开时，屏幕可能会保留最后的内容，直到重新连接。

## 独立控制每块屏幕

首个标签页显示“手动”或“自动日程”。请在设置中切换模式。切换不会清除日程、比分或绘图。离开手动模式时，计时器和秒表会暂停，可在返回后继续。

在 **屏幕** 中轻点要控制的屏幕，勾号表示当前选择。再次轻点该行可重命名或管理连接。每块屏幕的模式、计时、绘图、日程、亮度、通知和电源状态彼此独立。例如，一块屏幕可以倒计时，另一块按日程显示。新增屏幕默认使用手动模式。语言、主题和手机配对信息共用。同时连接数量取决于手机。多屏测试使用模拟设备。

## 蓝牙屏幕兼容性

在 **屏幕 → 屏幕尺寸预览** 中可以比较十种尺寸的时钟、消息和比分，不会改变实际显示内容。数字大小会自动调整，较窄的高屏会把秒数放在下方。短消息可分两行显示，超出的内容会滚动。绘图网格会根据可用分辨率调整，64 × 20 型号只能传输 16 行内容。原来的 64 × 16 草稿会等比例缩放，在编辑前不会被覆盖。

- iPixel Color 会在同步时报告尺寸。只有 ACT1033（64 × 16）经过实机测试。
- [iDotMatrix](https://github.com/arfipod/open-idotmatrix/blob/main/docs/PROTOCOL.md) 为实验性支持。连接 `IDM-` 设备前请确认屏幕为 32 × 32。硬件亮度最低为 5%。
- [CoolLEDX](https://github.com/UpDryTwist/coolledx-driver) 为实验性支持。广播数据须标明 16 行、32 到 248 列，列数为 8 的倍数。每个颜色通道只有开关两种状态，夜间亮度和颜色有限。需要支持带响应的 FFF1 写入及足够大的蓝牙 MTU。

两种新协议均已通过数据包对比和屏幕模拟测试，尚未实机验证。

## 备份与重新连接

打开 **设置 → 备份 → 导出**，选择私人文件夹。应用会重新读取 JSON 文件进行验证。文件包含日程、假期、自定义文字、优先级、城市及坐标、语言、外观、显示设置、绘图草稿、通知偏好和应用筛选。文件未加密，请勿上传到公开的问题报告中。

**导入** 会验证文件、重新计算日程并显示预览。点击 **恢复** 前，建议先导出当前设置。蓝牙配对、权限、已启用的通知来源、收到的消息、当前模式和运行中的计时器不会转移。在新手机上需要重新连接设备并启用所需的通知来源。

启动时优先连接已保存的 LED 屏，最多等待 15 秒后再自动连接 iPhone。

从 1.0-alpha.19 版开始，如果蓝牙已连接，但屏幕识别连续失败两次，Pixel Studio 会请求 Android 在后台重新连接该屏幕。如果 35 秒内仍未建立连接，应用会恢复直接重试。手机蓝牙会保持开启。手动暂停的屏幕需要在 **屏幕** 中手动恢复连接。

## Android 通知和提醒

手动与自动日程模式共用同一个 **设置** 菜单。在 **手机** 中选择 **Android** 或 **iPhone** 建立连接，然后在 **通知** 中选择允许的应用和显示内容。每块屏幕的 **手动模式通知** 开关默认关闭，仅控制手动模式下的通知显示。通知最多显示 30 秒，倒计时和秒表继续运行。倒计时结束提示和手动消息优先显示。

无需 iPhone。打开 **设置 → Android → 本机**，选择 **通知**、**提醒事项** 或两者。默认全部关闭。点击 **打开 Android 设置** 可授予或撤销 Pixel Studio 的通知使用权。此权限允许应用读取手机上的通知内容。

**另一部手机**（实验性功能）。在另一部安卓手机上安装 **Pixel Relay**，通过蓝牙配对两部手机。在 Pixel Studio 中打开 **设置 → Android → 另一部手机 → 连接安卓手机**，选择手机和通知类型后确认。在 Pixel Relay 中选择控制屏幕的手机，授予通知使用权并轻触 **共享提醒**。标题和消息正文可选，提醒会发送标题。在 Pixel Studio 中，**停止** 可暂停重连，**忘记这部安卓手机** 可删除已保存的连接。尚未使用两部安卓手机进行实机验证。

编译 Pixel Studio 后运行 `bash relay/build.sh` 生成 `build/PixelRelay.apk`。此工具没有联网权限，也不保存通知历史。

仅处理新通知。提醒必须在手机上发出通知，屏幕才会显示其标题。应用根据 Android 通知类别和部分日历、任务应用识别提醒，无法识别的提醒按普通通知处理。在 **设置 → 通知** 中选择显示内容和允许的应用。Android 和 iPhone 的应用列表相互独立。内容在 LED 屏上最多显示 30 秒，周围的人都能看到。应用不保存通知历史。

## 使用前

- 原型在 Android 7 和 iPixel Color ACT1033（64 × 16）上测试。Android 15 的权限已在模拟器上验证。其他尺寸及 Android 15 的实机蓝牙连接仍需验证。
- 手机和屏幕需要独立供电，并保持在蓝牙范围内。天气功能需要能访问 Open-Meteo。时钟和日程可以离线运行。
- 安装后打开 Pixel Studio。应用默认跟随系统语言，也可以在 **设置 → 语言**（地球图标）中选择简体中文。汉字显示取决于手机字体。部分技术诊断仍为法语。

## 快速开始

1. 在 **设置 → 当前模式** 选择 **自动日程**，然后打开 **主页 → 模拟**，选择日期并拖动时间轴。模拟不会改变真实屏幕。
2. **设置 → 日程**，替换示例课程表并填写假期。每行一门课，例如 美术 (A) / 音乐 (B)。每周一切换，2000 年 1 月 3 日为 B 周。
3. **设置 → 天气地点**，填写城市名、纬度和经度。例如北京，39.90，116.40。默认城市为巴黎。天气以摄氏度显示，日程使用手机的时区。
4. **设置 → 类别**，调整天气、课程表、阅读和就寝时间，或添加自定义文字。天气持续两分钟，之后显示课程表，假期则显示时钟。上课时屏幕关闭，提前回家可点 **我到家了**。夜间不显示通知。
5. 先关闭 iPixel Color，再打开 **屏幕**，搜索并选择设备。Android 7 扫描蓝牙时需要开启定位并授权。**设置 → LED 显示** 可调整亮度、颜色和滚动速度。
6. 打开 **设置 → iPhone**。如果 Android 仍保留配对记录，而 Pixel Studio 已丢失连接信息，请轻点 **使用已配对的 iPhone**。只有在已配对的低功耗蓝牙设备中仅识别到一部 iPhone 时才会显示此选项。首次连接请查看 **配对指南**，并核对两台设备的配对码。只显示新收到的提醒，不会同步完整的提醒事项列表。

## 隐私与限制

日程和配对信息保存在手机上。天气查询将城市坐标发送给 Open-Meteo。通知默认只显示应用名，允许的提醒事项会显示标题。选择显示联系人或消息前，请注意周围的人都能看到屏幕，断开连接后画面可能保留。

构建步骤、第三方组件和许可说明见 [英文文档](README.md)。项目代码公开供查看，未授予通用复用许可。
