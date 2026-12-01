# Memento
*Smart Auto-Delete Screenshot Manager for Android*

<div align="center">
  <img src="app/src/main/res/drawable/ic_launcher_foreground_img.png" alt="Memento Logo" width="160"/>
  
  <br/>
  
  [![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF.svg?style=flat&logo=kotlin)](https://kotlinlang.org)
  [![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20M3-4285F4.svg?style=flat&logo=jetpackcompose)](https://developer.android.com/jetpack/compose)
  [![Min SDK](https://img.shields.io/badge/Min%20SDK-33%20%28Android%2013%29-3DDC84.svg?style=flat&logo=android)](https://developer.android.com)
  [![Target SDK](https://img.shields.io/badge/Target%20SDK-34%20%28Android%2014%29-34A853.svg?style=flat&logo=android)](https://developer.android.com)
  [![Privacy](https://img.shields.io/badge/Privacy-100%25%20Offline%20%2F%20Zero%20Network-000000.svg?style=flat&logo=shield)](README.md)
</div>

<br/>

## Showcase

<div align="center">
  <table>
    <tr>
      <td align="center" width="33%">
        <b>Floating Pill Overlay</b><br/><br/>
        <img src="live_capture_overlay.png" alt="Floating Pill Overlay" width="260"/>
      </td>
      <td align="center" width="33%">
        <b>Marked for Deletion Grid</b><br/><br/>
        <img src="memento_active_queue.png" alt="Marked for Deletion Grid" width="260"/>
      </td>
      <td align="center" width="33%">
        <b>WYSIWYG Display Calibration</b><br/><br/>
        <img src="emulator_screenshot.png" alt="Display Calibration" width="260"/>
      </td>
    </tr>
  </table>
</div>

---

## What is Memento?

We all capture temporary screenshots—receipts, Wi-Fi passwords, memes, or flight itineraries. The problem is that we rarely remember to go back and delete them. Over time, these temporary images clog cloud backups, consume gigabytes of storage, and make finding meaningful photos frustrating.

**Memento** transforms this habit into a self-cleaning workflow. When you take a screenshot, Memento presents an interactive **Floating Pill Overlay**. With a single gesture, you can schedule an auto-delete timer (e.g., 15 minutes, 24 hours, 7 days), keep the photo forever, or trash it immediately. Memento operates silently in the background, automatically purging expired screenshots.

---

## Key Features

### 🌟 Physics-Based Floating Pill Overlay
- **Fluid Gestures**: Slide the thumb to schedule auto-deletion, swipe vertically to dismiss, or tap for instant action.
- **Royal Blue Gradient & Particles**: Custom canvas-rendered particle engine with royal blue glow effects matching brand colors.
- **Dynamic Positioning & Calibration**: Customize overlay width, vertical margin, and alignment with live preview calibration.

### ⚡ Zero-Battery Multi-Layer Detection Engine
Memento detects screenshots instantaneously across all Android OEMs (Samsung One UI, Pixel, Xiaomi, OnePlus) without draining battery:
1. **Linux Kernel `FileObserver` (`inotify`)**: Direct kernel syscall observer watching `/Pictures/Screenshots` and `/DCIM/Screenshots` at 0ms latency with 0% CPU overhead.
2. **MediaStore `ContentObserver`**: Standard framework push event listener.
3. **Android 14+ `ScreenCaptureCallback` API**: Native hardware-level callback (`API 34+`).
4. **Device Unlock Scanner**: Multi-stage scan (`0s` & `1.5s`) upon device unlock (`USER_PRESENT`) to catch screenshots taken while asleep.
5. **WorkManager Periodic Heartbeat**: 15-minute background check for Doze mode recovery.

### 🖼️ "Marked for Deletion" Grid & Fullscreen Swipable Gallery
- **$N \times N$ Thumbnail Grid**: View all scheduled screenshots in a clean 3-column grid with live expiration badges.
- **Fullscreen Swipable Gallery**: Tap any thumbnail to enter a fullscreen `HorizontalPager` viewer to view full-resolution screenshots, swipe between items, reset timers, or delete immediately.

### 🛡️ 100% Offline & Strict Zero-Network Privacy
- **Zero Internet Permissions**: `android.permission.INTERNET` is completely removed from the manifest. Your photos and metadata never leave your local device.
- **Gated Onboarding**: Minimal setup screen with clear disclosures explaining why each permission is required before entering the app.

### 📱 Samsung One UI Touch Compatibility
- Provides a 1-tap shortcut to Samsung's native **"Show toolbar after capturing"** setting (`CAPTURE_SCREEN_SETTINGS`) to eliminate Samsung's native touch barrier.
- Includes an optional, policy-compliant **Accessibility Overlay Mode** (`TYPE_ACCESSIBILITY_OVERLAY`) with zero screen-content retrieval (`canRetrieveWindowContent = false`).

---

## Tech Stack & Architecture

- **Language**: 100% Idiomatic [Kotlin](https://kotlinlang.org)
- **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose) (Material 3, Custom Physics Animations, Canvas Graphics)
- **Architecture**: Modern Android MVVM / Clean Architecture with Repository Pattern & Dependency Injection (`AppContainer`)
- **Database & Storage**: [Room Database](https://developer.android.com/training/data-storage/room) & [DataStore Preferences](https://developer.android.com/topic/libraries/architecture/datastore)
- **Concurrency**: [Kotlin Coroutines](https://kotlinlang.org/docs/coroutines-overview.html) & `Flow`
- **Background Tasks**: [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager)
- **System Integration**: `WindowManager` (Custom Floating Overlays) & Android `MediaStore` API

---

## Getting Started & Building

### Prerequisites
- Android Studio Ladybug or newer
- JDK 17
- Android SDK 34 (Target) / SDK 33 (Minimum)

### Build Commands
Clone the repository and build the debug APK:

```bash
git clone https://github.com/harshilpatel05/Memento.git
cd Memento
./gradlew assembleDebug
```

---

## License

Copyright © 2026 Harshil Patel. Released under the MIT License.
