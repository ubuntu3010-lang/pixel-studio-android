# Pixel Studio

**English** · [简体中文](README.zh.md) · [Français](README.fr.md)

**[Download the signed Android APK · 0.31](https://github.com/ubuntu3010-lang/pixel-studio-android/raw/refs/heads/main/downloads/PixelStudio-0.31.apk)** · [SHA-256](SHA256SUMS)

Preview build for Android 7 and compatible iPixel panels. Newer Android versions may restrict scanning and background tasks. Install the APK on the controller phone and open Pixel Studio Community once. No account is needed.

Turn a spare Android phone into a controller for an iPixel LED panel. The phone keeps the schedule, sends updates over Bluetooth Low Energy (BLE) and can run with its screen locked. Once the app is installed, you can turn off your computer.

![Two clock layouts showing the smaller seconds and separator on a 64 by 16 LED grid](docs/horloge.png)

## What you need

| Component | Requirements and limits |
| --- | --- |
| Android phone | The original setup was tested on Android 7. Keep the phone plugged in and within Bluetooth range for a clock that updates every second. Newer Android versions have not been verified. |
| LED panel | The ACT1033, a 64 × 16 iPixel Color panel, was tested on hardware. Other [recognized sizes](src/fr/pixelstudio/community/PanelProfile.java) have only been simulated. Other Bluetooth protocols are unsupported. |
| Power | Power the panel and phone independently of the computer. The panel uses USB for power and Bluetooth for commands. |
| Internet | Required for [Open-Meteo](https://open-meteo.com/) forecasts. The clock and schedule run locally. |
| iPhone, optional | Needed only to mirror iPhone notifications and Apple Reminders alerts. The Android phone needs BLE advertising support for this feature. |

## Language and region

The app follows the phone language, with English as fallback. Choose **Settings → Language** to override it. The globe icon opens the list.

English · 简体中文 · Français · Deutsch · Español · Italiano · 日本語 · 한국어 · Português · Русский

The sample schedule is fictional and starts without holiday periods. Alarms and the clock use the Android time zone. The example weather city is Paris. Change it in **Settings → Weather location**. Text you enter stays in its original language. Non-Latin LED text uses Android system fonts. Glyph coverage depends on the device. Some low-level diagnostics may appear in French.

## How a day works

The morning weather report runs for two minutes. On school days, the panel then shows the day's subjects in order, accounting for alternating A/B weeks. It turns off during class hours. Use **I'm home** if you get home early. During holidays, the clock takes over after the forecast.

Schedule your own messages by weekday, start time and duration. Reading and bedtime reminders can run in the evening. At night, the clock dims and notifications stay hidden. You can also switch the display off manually without changing your schedule.

## Build and install

This repository contains source code. To build the Android app, use Linux with Bash, Node.js 20, a recent JDK, zip, Android SDK Platform 35 and Build Tools 35.0.0. Set `ANDROID_HOME` if your SDK is not in `$HOME/Android/Sdk`.

From the repository root, run

```sh
bash test.sh
bash build.sh
```

The build produces `build/PixelStudio.apk` and generates a local development signing key in `build/`. Keep the key if you want to install future updates over the same test app. Do not use the development key for production releases.

To install on an authorized USB debugging device with Android Platform Tools, run

```sh
adb install -r build/PixelStudio.apk
```

The Android package is `fr.pixelstudio.community`. This public build has been compiled and tested locally. The automated tests cover a year of schedule transitions, priorities, notification parsing, LED rendering and Bluetooth packet encoding. They do not test a physical Bluetooth connection.

For the optional interface tests, run `npm install --no-save --package-lock=false jsdom@24` and `node tests/test-ui.cjs`. They exercise the WebView interface using mock phone and panel APIs. The development build uses a different signing key from the download.

## First run

1. **Try the simulator.** In **Studio → Simulation**, choose a date and move the time slider. You can preview the routine without a panel. Simulation does not send its preview to the LEDs.
2. **Set your schedule.** In **Schedule → Edit**, replace the sample timetable and enter holiday periods. Use `Art (A) / Music (B)` for alternating subjects. Weeks change on Monday, counting the week of January 3, 2000 as B.
3. **Choose what appears.** Open **Settings → Categories** to set times or add a custom message. **Priorities** decides which item wins when events overlap. **LED display** controls color, day and night brightness, and scrolling speed.
4. **Connect the panel.** Close other apps controlling the panel. Open **Settings → LED panel**, scan and select your device. On Android 7, enable location services and grant the location permission for BLE discovery.
5. **Connect an iPhone if desired.** Follow **Settings → iPhone → Pairing guide**. Under **Settings → Notifications**, select the allowed apps and the fields to display.

### Change the weather location

Enter a city name and decimal latitude and longitude, e.g. Beijing, 39.90, 116.40. Use city-level coordinates. Open-Meteo receives the coordinates and returns temperatures in °C for the local forecast day. This setting does not change the phone clock.

## Privacy and troubleshooting

The phone stores the timetable, paired device information and preferences locally. Weather requests send the configured coordinates to Open-Meteo. The optional iPhone link uses [Apple Notification Center Service](https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleNotificationCenterServiceSpecification/Specification/Specification.html) without an iCloud login in Pixel Studio. It displays incoming reminder alerts, not a synced list of tasks.

By default, ordinary notifications show only the app name. Allowed reminders show their title. You can opt in to showing a notification title or message. The title may contain a sender, group name or other text. Hidden iOS previews can limit what is available. Anyone near the panel can read the selected fields, and the last frame may remain visible if the connection drops.

If the clock stops, check power, Bluetooth range and competing controller apps. Check the connection status in **Settings → LED panel**. If reporting an issue, include the panel model, resolution, Android version and steps to reproduce it. Remove device addresses, private schedules and notification text.

## Credits and usage

The original code is public for inspection. No general reuse license is granted. Third-party components retain their own terms.

- [Lato](assets/Lato-LICENSE.txt) by Łukasz Dziedzic, distributed under the SIL Open Font License 1.1.
- [ISRG Root X1](https://letsencrypt.org/certificates/) public root certificate for weather requests on older devices.
- Protocol references include [ble-led-panel](https://github.com/akandr/ble-led-panel), [go-ipxl](https://github.com/yyewolf/go-ipxl) and [pypixelcolor](https://github.com/lucagoc/pypixelcolor).
