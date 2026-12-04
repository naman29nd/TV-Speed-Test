<div align="center">

# TV Speed Test

**A clean, ad-free Internet Speed Tester built for Android TV & Google TV.**  
Soft Sage Green & Cream clay design, operated with just your TV remote.

<br/>

<a href="https://github.com/naman29nd/TV-Speed-Test/releases/latest/download/tv-speed-test.apk">
  <img src="https://img.shields.io/badge/⬇_Download_Latest_APK-v1.1.0_(1.1_MB)-707E55?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest APK" height="48"/>
</a>

<br/>

**[Direct One-Click APK Download (v1.1.0)](https://github.com/naman29nd/TV-Speed-Test/releases/latest/download/tv-speed-test.apk)** · **[All Releases](https://github.com/naman29nd/TV-Speed-Test/releases)** · **[APK File in Repo](apk/tv-speed-test-v1.1.0.apk)**

</div>

---

<p align="center">
  <img src="screenshots/home-complete.png" alt="TV Speed Test Home Screen" width="49%" />
  <img src="screenshots/analytics.png" alt="TV Speed Test Analytics Screen" width="49%" />
</p>

---

## Why Use TV Speed Test?

- **One-button simple**: Open the app and press **OK** on your TV remote. That's it.
- **No ads, no sign-in, no tracking**: Pure native Android TV app (~1.1 MB).
- **Honest real-world speeds**: Uses **Measurement Lab (M-Lab NDT7)** to measure the real single-stream speed reaching your TV (close to what a real 4K/HD video stream gets), rather than inflating numbers.
- **4 easy screens**:
  1. **Home**: Live animated speedometer with Ping, Jitter, Download, and Upload.
  2. **Analytics**: Speed-over-time charts, connection stability score, and plain-English streaming/gaming estimates (HD, 4K, Gaming, Video Calls).
  3. **History**: Saves past tests on your TV automatically so you can compare speeds over time.
  4. **Info & Settings**: Shows Wi-Fi/Ethernet details, lets you switch units (`Mbps`, `Gbps`, `MB/s`), enable Data Saver mode (shorter 5-second tests), or pick a test server.

---

## How to Install on Your TV (4 Easy Ways)

### Option 1: Send from Your Phone over Wi-Fi (Easiest — No Cables or Typing URLs on TV)
1. On your phone, tap the **Download Latest APK** button at the top of this page to download `tv-speed-test.apk` (~1.1 MB).
2. Make sure your **phone and TV are on the same Wi-Fi network**.
3. Open **LocalSend** or **Send Files to TV** on **both** your phone and your TV (both are free on the Google Play Store / App Store).
   - If using **LocalSend**: Go to **Receive** on your TV, then tap **Send -> File** on your phone, select `tv-speed-test.apk`, and tap your TV.
   - If using **Send Files to TV**: Tap **Receive** on your TV, then tap **Send** on your phone, select `tv-speed-test.apk`, and choose your TV.
4. Once received on your TV, open `tv-speed-test.apk` (from the app or your TV's file manager) and select **Install**.  
   *(If Android TV asks for permission to install apps from that app, allow it once and tap **Install**.)*

### Option 2: Using the "Downloader" App on Your TV (No Phone or PC Needed)
1. Open the **Google Play Store** on your Android TV / Google TV and install **Downloader** (by AFTVnews).
2. Open **Downloader** and enter this direct download URL:
   ```text
   https://github.com/naman29nd/TV-Speed-Test/releases/latest/download/tv-speed-test.apk
   ```
3. Press **Go**, wait 2 seconds for the 1.1 MB file to finish, and select **Install**.

### Option 3: Using a USB Flash Drive
1. Click the **Download Latest APK** button at the top of this page on your phone or computer.
2. Copy `tv-speed-test.apk` onto a USB drive and plug it into your TV.
3. Open it using any file manager on your TV (e.g., X-plore or Files) and click **Install**.

### Option 4: Using ADB (For Developers / Power Users)
```bash
adb connect <your-tv-ip>:5555
adb install -r apk/tv-speed-test-v1.1.0.apk
```

---

## Using Your TV Remote

| Remote Button | What It Does |
|---|---|
| **OK / Select** | Starts, cancels, or restarts the speed test (starts focused on **Start Test** automatically) |
| **Left / Right / Up / Down** | Moves between the left sidebar icons, main button, and top-right Settings button |
| **Back** | Closes Settings/popups, returns from any tab to Home, or exits from Home |

---

## Good to Know (Speed & Privacy)

- **Why might speeds differ from phone or multi-connection tests?**  
  This app measures using a **single TCP stream** (M-Lab NDT7), which closely matches what one movie stream on your TV actually receives. Apps that combine 4–8 parallel streams often show higher combined numbers. Your TV's Wi-Fi chip or a 100 Mbps Ethernet port can also cap speeds below your ISP plan.
- **Privacy & Open Data**:  
  History is stored **only on your TV**. There are no accounts, ads, or analytics SDKs. When you run a test, your TV connects to **Measurement Lab (M-Lab)**, an open internet-research platform that publishes anonymized test metrics and IP addresses under [M-Lab's Privacy Policy](https://www.measurementlab.net/privacy/).

---

## Build from Source (Developers)

Requires **JDK 17** and **Android SDK** (`compileSdk 34`, `minSdk 24`).

```bash
git clone https://github.com/naman29nd/TV-Speed-Test.git
cd TV-Speed-Test
./gradlew testDebugUnitTest lintRelease assembleRelease
```

The compiled release APK will be written to `app/build/outputs/apk/release/app-release.apk`.

### Tech Stack
- **Language & UI**: 100% Kotlin + Jetpack Compose (`Canvas` / pre-baked `ImageBitmap` Claymorphism for ~60 FPS rendering on entry-level TV hardware)
- **Networking**: OkHttp 4.12 (`MlabNdt7Provider` implementing modular `SpeedTestProvider`)
- **Storage**: Lightweight local SQLite (`HistoryRepository`) + `SharedPreferences` (`SettingsRepository`)
- **Tests**: JUnit 4 + Kotlin Coroutines + OkHttp `MockWebServer` (`11/11` unit tests passing)

## License
Released under the [MIT License](LICENSE).
