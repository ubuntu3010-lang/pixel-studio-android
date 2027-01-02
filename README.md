<p align="center"><a href="https://ubuntu3010-lang.github.io/pixel-studio-android/"><img width="100%" src="docs/site/banner.png" alt="Pixel Studio · Bluetooth LED panels for Android"></a></p>

<div align="center">

**English** · [简体中文](README.zh.md) · [Français](README.fr.md)

**[↓ Download Pixel Studio · 1.0 Alpha 25](https://github.com/ubuntu3010-lang/pixel-studio-android/releases/download/v1.0-alpha.25/PixelStudio-1.0-alpha.25.apk)**　·　**[▶ Try the interactive demo](https://ubuntu3010-lang.github.io/pixel-studio-android/)**

Android 7+　·　Bluetooth　·　[SHA-256](SHA256SUMS)　·　[GitHub Releases](https://github.com/ubuntu3010-lang/pixel-studio-android/releases/tag/v1.0-alpha.25)

[Offline demo (ZIP)](https://github.com/ubuntu3010-lang/pixel-studio-android/raw/refs/heads/main/downloads/Pixel-Studio-Demo.zip) · Extract the file and open the HTML page in a browser. No installation required.

</div>

# Pixel Studio

Pixel Studio is a free, independent **alternative to iPixel Color for Android**. [Check compatibility and learn how to switch](#ipixel-color).

Control Bluetooth LED panels from an Android phone, even when the phone is locked. Run a countdown on a classroom display while a second panel follows a daily schedule. Each panel keeps its own mode, brightness, and notification settings.

- **Live** lets you show a clock, start a timer or stopwatch, keep score, send a message, or draw pixel art.
- **Schedule** automates weather forecasts, timetables, reminders, and a dim night clock. Choose which Android or iPhone alerts to display.

| [Timer](https://ubuntu3010-lang.github.io/pixel-studio-android/?mode=timer) | [Score](https://ubuntu3010-lang.github.io/pixel-studio-android/?mode=score) | [Weather](https://ubuntu3010-lang.github.io/pixel-studio-android/?mode=weather) |
| :---: | :---: | :---: |
| [![Timer](docs/site/timer.png)](https://ubuntu3010-lang.github.io/pixel-studio-android/?mode=timer) | [![Score](docs/site/score.png)](https://ubuntu3010-lang.github.io/pixel-studio-android/?mode=score) | [![Weather](docs/site/weather.png)](https://ubuntu3010-lang.github.io/pixel-studio-android/?mode=weather) |

Pixel Studio works without a PC or an account and offers ten interface languages. The clock and schedule run locally. Weather forecasts require internet access.

Optional · Install [Pixel Relay](https://github.com/ubuntu3010-lang/pixel-studio-android/releases/download/v1.0-alpha.23/PixelRelay-1.0-alpha.23.apk) only on a second Android phone to share its notifications. This experimental feature still needs testing between two physical devices.

## What’s new in Alpha 25

After a long interruption, Pixel Studio looks for your saved panel when Bluetooth returns. No need to reopen the app. Diagnostics shows how long your last reconnection took. Failed display attempts are spaced out.

[Free GIFs for your panel](https://ubuntu3010-lang.github.io/pixel-studio-android/#gifs) · 64 × 16 · One color

Live → Pixel art → Image or GIF → Import → Preview → Send animation

### Also available

- **Animate a drawing.** Start with six built-in motifs or import an image or GIF. Edit up to 16 frames and choose 0.5, 1 or 2 seconds per frame. Keep the controller within Bluetooth range during playback.
- **Send a rainbow message** on iPixel or choose a slower or faster scroll. The clock returns after 30 seconds in Live.
- **Run a Pomodoro.** Four 25-minute sessions alternate with three 5-minute breaks. The digits change color and the clock returns eight seconds after the last countdown.
- **Add the Android widget** for quick access to the timer, drawing editor and messages. In Schedule it opens settings and leaves your routine running.
- **Reconnect after a restart.** Pixel Studio looks for your saved panel before starting the automatic iPhone connection. Recovery from Bluetooth errors 133 and 22 was observed on Android 7 with an ACT1033.

[Compare with iPixel Color](https://ubuntu3010-lang.github.io/pixel-studio-android/compare.html) · [Send private feedback](https://ubuntu3010-lang.github.io/pixel-studio-android/#feedback) · [Alpha 25 guide (French)](docs/alpha25.fr.md)

<a id="ipixel-color"></a>

## How do I switch from iPixel Color?

Power the panel and close iPixel Color so it releases the Bluetooth connection. Install Pixel Studio on Android 7 or later, open Panels, scan and select your display. On Android 12 or later, allow nearby devices. On Android 7–11, enable location services for scanning.

| Panel | Support |
| --- | --- |
| iPixel Color ACT1033 · 64 × 16 | Hardware tested on Android 7 |
| iDotMatrix | Experimental · 32 × 32 |
| CoolLEDX | Experimental · 16 rows, 32–248 columns in steps of 8 |

### [Report a bug](https://github.com/ubuntu3010-lang/pixel-studio-android/issues/new?template=bug.yml)　·　[Suggest a feature](https://github.com/ubuntu3010-lang/pixel-studio-android/issues/new?template=idea.yml)

GitHub feedback is public. Write in any language. Omit personal details, notification text, device addresses and backups.

<details>
<summary>Alpha 23</summary>

- In **Settings → Android → Another phone**, tap **Link an Android phone**. You can pause and resume the connection without repeating setup. This feature is experimental.
- New installations can choose a language, a mode and a panel, or try the preview without hardware.
- In **Live**, pin tools to the front of the list and save text or drawings in a local library for each panel. Notifications are never added to it.
- During the last 30 seconds, the timer digits turn red and pulse faster. Pausing stops the pulse. Add 30 seconds while running or paused. A visual end signal appears for eight seconds before the clock returns.
- In **Settings → LED display → Clock**, choose a typeface, a color and a 12- or 24-hour format.
- After five minutes without a connection, Pixel Studio shows a warning in the service notification and diagnostics. On battery, it spaces out retries. A confirmed display update clears the warning.
- Categories show scheduled times. Open one to override individual weekdays. Set the weather time for holidays in **Planning → Holidays**. If two requests fail, the panel uses a labeled reading from today less than three hours old or falls back to the clock.
- **Settings → Diagnostics** groups the connection, scrolling, night and weather tests. Visual tests require the daytime clock.
- In Live, select a timer duration and tap **Start**. **Score** shows 0–0 from the clock. Use **Show 0–0** to replace a timer or stopwatch.

</details>

# Setup and technical guide

## Android permissions in Alpha 25

Alpha 25 targets Android 15 (API 35) and supports Android 7 (API 24) and later. Open **Settings → Permissions** on the controller.

- On Android 12 and later, allow nearby devices to find a panel. Linking an iPhone also needs Bluetooth advertising. Android 7–11 requires location access for scanning. Pixel Studio does not request background location.
- **Pixel Studio notifications** displays the app’s own notices on the phone. This permission is optional for LED output. Access to notifications from other apps stays separate and off by default.
- In Schedule mode on Android 12 and later, allow **Exact alarms** for time-sensitive reminders. Without this permission Android can delay or skip short display periods. Return to the app after changing permissions to check the panel state.

In Alpha 25, reading and bedtime prompts last up to 30 seconds. When a temporary message expires, the panel resumes the current clock, scheduled content or live tool. The forecast keeps its two-minute slot. Custom messages keep their configured durations. If Bluetooth disconnects, the panel can retain its last frame until the link recovers.

## Control each panel independently

The first tab shows **Live** or **Schedule**. Switch under **Settings → Active mode**. Switching preserves the schedule, scores and drawings. Timers and stopwatches pause when you leave Live. Return to Live and tap Resume to continue.

In **Panels**, tap the panel you want to control. A check mark identifies your selection. Tap it again to rename it or manage its connection. Each panel keeps its own mode, timers, drawings, schedule, brightness, notifications and power state. For instance, a timer can run on one panel while another follows its schedule. Additional panels start in Live. The controller shares its language, theme and phone pairings. Simultaneous connections depend on the phone. Multi-panel tests used simulated devices.

## Compatible Bluetooth panels

Use **Panels → Preview panel sizes** to compare clocks, messages and scores on ten formats without affecting the active panel. Numbers resize, seconds move below the time on narrow tall displays, and short phrases can wrap across two lines before scrolling. The drawing grid follows the usable panel resolution. The 64 × 20 model accepts 16 content rows. Legacy 64 × 16 drawings retain their proportions and remain unchanged until edited.

- iPixel Color uses the size reported during synchronization. Only the ACT1033 64 × 16 has been tested on hardware.
- [iDotMatrix](https://github.com/arfipod/open-idotmatrix/blob/main/docs/PROTOCOL.md) is experimental. Select an `IDM-` device and confirm the 32 × 32 model. The BLE name alone cannot establish its dimensions. The brightness command has a 5% minimum.
- [CoolLEDX](https://github.com/UpDryTwist/coolledx-driver) is experimental. The manufacturer data must report 16 rows and 32–248 columns in multiples of eight. Each RGB channel is binary, so the palette and night dimming differ. The driver requires FFF1 acknowledged writes and sufficient negotiated MTU for each encoded packet.

Both adapters support fixed and scrolling rasters, power and brightness. Reference packets and simulated displays were tested. GATT write success does not confirm the physical display. Close other controller apps before pairing.

## Backups and reconnection

Choose **Settings → Backup → Export** and pick a private folder. The app reads the JSON file back to verify it. It contains the schedule, holidays, custom text, priorities, city and coordinates, language, appearance, panel settings, drawing draft, notification preferences and app filters. The file is unencrypted. It covers the selected panel. Language and appearance apply to the entire app. Keep it out of public bug reports.

**Import** checks the file and rebuilds the schedule before showing a preview. Export the current settings before choosing **Restore** to replace them. Bluetooth pairings, permissions, active sources, received alerts, mode and running timers do not transfer. Reconnect devices and enable sources separately on a new phone.

The saved panel gets up to 15 seconds to connect before automatic iPhone reconnection starts.

Starting with 1.0-alpha.19, if Bluetooth connects but panel identification fails twice, Pixel Studio asks Android to reconnect that panel in the background. If Android cannot establish the link within 35 seconds, direct retries resume. Bluetooth stays on for other devices. A manually paused panel stays paused until you reconnect it from **Panels**.

## Android notifications and reminders

The **Settings** menu stays the same in Live and Schedule. Under **Phones**, select **Android** or **iPhone** to connect. Open **Notifications** to choose apps and fields for both modes. The **Live notifications** switch only controls display in Live and is off by default for each panel. An alert appears for up to 30 seconds. Timers and stopwatches keep running. A countdown reaching zero and manual messages take priority.

No iPhone is required. Open **Settings → Android → This phone**. Choose notifications, reminders or both. Both switches default to off. Open Android settings and grant Pixel Studio notification access only if you want to use this feature. Android grants broad read access. To revoke it, return to that system screen.

**Another phone** (experimental). Install **Pixel Relay** on the other Android phone and pair the phones over Bluetooth. In Pixel Studio, open **Settings → Android → Another phone → Link an Android phone**. Choose the phone and alert types, then confirm. In Pixel Relay, select the controller, grant notification access and tap **Share alerts**. Titles and messages are optional. Reminders include their titles. In Pixel Studio, **Stop** pauses reconnection and **Forget this Android phone** removes the saved link. The physical two-phone link still needs testing.

After building Pixel Studio, run `bash relay/build.sh` to create `build/PixelRelay.apk`. The relay has no internet permission and stores no notification history.

Only new alerts are processed. A reminder needs a notification with a title. Silent task lists are not imported. The app uses the Android category and some common calendar and task app names to recognize reminders. Unrecognized alerts use the normal notification rules. Under **Settings → Notifications**, choose the visible fields and allowed apps. Android and iPhone have separate app lists. Text appears publicly on the panel for up to 30 seconds. No alert history is saved.

## What you need

| Component | Requirements and limits |
| --- | --- |
| Android phone | The original setup was tested on Android 7. Keep the phone plugged in and within Bluetooth range for a clock that updates every second. Permissions were tested on an Android 15 emulator. Physical Bluetooth testing on that version is pending. |
| LED panel | The ACT1033, a 64 × 16 iPixel Color panel, was tested on hardware. Other [recognized sizes](src/fr/pixelstudio/community/PanelProfile.java) have only been simulated. See [Compatible Bluetooth panels](#compatible-bluetooth-panels) for driver details. |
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

After building, run `python3 tests/test-release.py build/PixelStudio.apk` to check the packaged assets and sample data. To verify two simulated panels on a connected Android 7 test phone, run `bash tests/test-profiles.sh SERIAL`. It installs and then removes a separate test app without Bluetooth or network access.

For the optional interface tests, run `npm install --no-save --package-lock=false jsdom@24` and `node tests/test-ui.cjs`. They exercise the WebView interface using mock phone and panel APIs. The development build uses a different signing key from the download.

## First run

1. **Try the simulator.** Choose **Settings → Active mode → Schedule**. In **Studio → Simulation**, choose a date and move the time slider. You can preview the routine without a panel. Simulation does not send its preview to the LEDs.
2. **Set your schedule.** In **Settings → Schedule**, replace the sample timetable and enter holiday periods. Use `Art (A) / Music (B)` for alternating subjects. Weeks change on Monday, counting the week of January 3, 2000 as B.
3. **Choose what appears.** Open **Settings → Categories** to set times or add a custom message. **Priorities** decides which item wins when events overlap. **LED display** controls color, day and night brightness, and scrolling speed.
4. **Connect the panel.** Close other apps controlling the panel. Open **Panels**, scan and select your device. On Android 7, enable location services and grant the location permission for BLE discovery.
5. **Connect an iPhone if desired.** Open **Settings → iPhone**. If Android still has the bond and Pixel Studio lost its pairing, choose **Use the paired iPhone**. This option appears when a single paired Bluetooth Low Energy device is identified as an iPhone. For first-time setup, follow the **Pairing guide**. Under **Settings → Notifications**, select the allowed apps and fields.

### Change the weather location

Enter a city name and decimal latitude and longitude, e.g. Beijing, 39.90, 116.40. Use city-level coordinates. Open-Meteo receives the coordinates and returns temperatures in °C for the local forecast day. This setting does not change the phone clock.

## Privacy and troubleshooting

The phone stores the timetable, paired device information and preferences locally. Weather requests send the configured coordinates to Open-Meteo. The optional iPhone link uses [Apple Notification Center Service](https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleNotificationCenterServiceSpecification/Specification/Specification.html) without an iCloud login in Pixel Studio. It displays incoming reminder alerts, not a synced list of tasks.

By default, ordinary notifications show only the app name. Allowed reminders show their title. You can opt in to showing a notification title or message. The title may contain a sender, group name or other text. Hidden iOS previews can limit what is available. Anyone near the panel can read the selected fields, and the last frame may remain visible if the connection drops.

If the clock stops, check power, Bluetooth range and competing controller apps. Check the connection status in **Panels**. If reporting an issue, include the panel model, resolution, Android version and steps to reproduce it. Remove device addresses, private schedules and notification text.

## Credits and usage

The original code is public for inspection. No general reuse license is granted. Third-party components retain their own terms.

- [Lato](assets/Lato-LICENSE.txt) by Łukasz Dziedzic, distributed under the SIL Open Font License 1.1.
- [ISRG Root X1](https://letsencrypt.org/certificates/) public root certificate for weather requests on older devices.
- Protocol references include [ble-led-panel](https://github.com/akandr/ble-led-panel), [go-ipxl](https://github.com/yyewolf/go-ipxl) and [pypixelcolor](https://github.com/lucagoc/pypixelcolor).
