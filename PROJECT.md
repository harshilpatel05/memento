# Project: Memento

**Objective**: Build **Memento**, a focused working MVP of a 100% client-side, zero-network native Android app (Kotlin & Jetpack Compose, Android 13+ / API 33+) that detects still screenshots, presents an ultra-minimal floating pill slider overlay matching `C:/Users/patel/.gemini/antigravity/brain/34b2079b-6615-4129-b7c2-8d39feaf28d9/.user_uploaded/media_1795862611202_160a822d.png`, marks screenshots temporary on slide-right, auto-deletes them after a fixed configured duration, and outputs an installable debug APK (`app/build/outputs/apk/debug/app-debug.apk`).

**Authoritative Request**: `c:\Projects\memento\.agents\teamwork\ORIGINAL_REQUEST.md`
**Concept Image**: `C:/Users/patel/.gemini/antigravity/brain/34b2079b-6615-4129-b7c2-8d39feaf28d9/.user_uploaded/media_1795862611202_160a822d.png`

---

## Toolchain & Build Configuration (Verified)
- **JDK**: Pin `org.gradle.java.home=C:/Program Files/Android/Android Studio/jbr` (OpenJDK 21.0.10) in `gradle.properties` (avoids system `PATH` JDK 24 incompatibilities).
- **Android SDK**: `sdk.dir=C\:\\Users\\patel\\AppData\\Local\\Android\\sdk` in `local.properties` (installed platforms: `34`, `35`, `36`, `36.1`; build-tools: `35.0.0`, `36.0.0`; `android-33` is not installed).
- **SDK Targets**: `minSdk = 33`, `compileSdk = 36`, `targetSdk = 34` (enforces Android 14 `specialUse` FGS, `RECEIVER_NOT_EXPORTED`, `FLAG_IMMUTABLE`, `READ_MEDIA_VISUAL_USER_SELECTED`, and `SCHEDULE_EXACT_ALARM` fallback cleanly).
- **Stack**: Gradle `8.14.3` wrapper, AGP `8.13.2`, Kotlin `2.2.21` (`org.jetbrains.kotlin.plugin.compose`), KSP `2.2.21-2.0.5`, Compose BOM `2026.11.01`, Core-KTX `1.19.1`, Activity-Compose `1.13.0`, Lifecycle `2.11.1`, Room `2.8.5`, WorkManager `2.12.0`, DataStore `1.3.0`, JUnit `4.13.2`, Coroutines Test `1.10.2`, Robolectric `4.18.1` (with `@GraphicsMode(GraphicsMode.Mode.NATIVE)` for JVM UI & visual PNG snapshot tests).
- **Zero-Network Manifest Enforcement**: `app/src/main/AndroidManifest.xml` MUST declare `tools:node="remove"` for `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `CHANGE_NETWORK_STATE`, and `CHANGE_WIFI_STATE`. All `WorkManager` requests MUST use `Constraints.NONE`.

---

## Architecture
Unidirectional dependency flow inside a single `:app` Gradle module:
- `core.model`, `core.time`, `core.dispatchers`: Pure Kotlin domain models, `Clock`, duration formatting, dispatchers (no Android deps).
- `domain.detection`: Pure Kotlin `ScreenshotClassifier`, `SeenDetectionCache`, `BurstSessionManager`.
- `domain.timer`: `TimerPolicy` (pre-delete warning lead time & overdue grace) and `ExpirationCoordinator` (warning-first invariant + delete orchestration).
- `data.db`, `data.settings`, `data.repository`: Room database (`MementoDatabase` with `temporary_screenshots`, `trashed_screenshots`, `excluded_screenshots`, `storage_stats`), DataStore `SettingsRepository`, `ScreenshotQueueRepository`, `StatsRepository`.
- `platform.permissions`, `platform.storage`, `platform.scheduler`, `platform.notifications`: Android permission checks/deep links, `MediaStoreScreenshotDataSource`, `SilentFileDeleter` (Permanent + `filesDir/memento_trash` atomic Trash), `TimerScheduler` (`AlarmManager` + `WorkManager` `Constraints.NONE`), `BootRescheduleReceiver`, `NotificationDispatcher` + `NotificationActionReceiver`.
- `service`: `ScreenshotMonitorService` (`foregroundServiceType="specialUse"`), `MediaStoreScreenshotObserver`, `ScreenshotDetectionCoordinator`.
- `ui`: Compose `FloatingPillSlider` + `WindowManager` `FloatingPillOverlayController` (`OverlayTouchWrapperView`, `OverlayViewTreeOwner`, `HapticPerformer`), Material 3 `DashboardScreen` (permission onboarding, storage stats, temporary queue, Trash view) & `SettingsScreen`, `MainActivity`.
- `di`: Manual `AppContainer` wiring all repositories, coordinators, and services cleanly with testability hooks.

---

## Code Layout & Exclusive File Ownership
```
c:\Projects\memento\
├── gradle/libs.versions.toml                     [M1]
├── gradle/wrapper/*                              [M1]
├── gradlew, gradlew.bat                          [M1]
├── gradle.properties, settings.gradle.kts        [M1]
├── build.gradle.kts, local.properties            [M1]
├── app/build.gradle.kts, app/proguard-rules.pro  [M1]
└── app/src/
    ├── main/
    │   ├── AndroidManifest.xml                   [M1 base, M5 final wiring]
    │   ├── res/**                                [M1 base, M4 UI strings/themes]
    │   └── java/com/memento/
    │       ├── core/**                           [M1]
    │       ├── domain/detection/**               [M2] (interfaces in M1)
    │       ├── domain/timer/**                   [M3] (interfaces in M1)
    │       ├── data/**                           [M3] (repository interfaces in M1)
    │       ├── platform/permissions/**           [M3] (interface in M1)
    │       ├── platform/storage/
    │       │   ├── Interfaces.kt                 [M1]
    │       │   ├── MediaStoreScreenshotDataSource.kt [M2]
    │       │   ├── AndroidFileOperations.kt      [M3]
    │       │   ├── AndroidMediaScannerBridge.kt  [M3]
    │       │   └── SilentFileDeleter.kt          [M3]
    │       ├── platform/scheduler/**             [M3] (TimerScheduler.kt in M1)
    │       ├── platform/notifications/**         [M3] (NotificationDispatcher.kt in M1)
    │       ├── service/**                        [M2] (wired to M3/M4 in M5)
    │       ├── ui/**                             [M4] (HapticPerformer/OverlayController interfaces in M1)
    │       ├── MainActivity.kt                   [M4]
    │       ├── di/AppContainer.kt                [M1 skeleton, M5 full wiring]
    │       └── MementoApplication.kt             [M1 skeleton, M5 full wiring]
    └── test/java/com/memento/
        ├── manifest/**                           [M1]
        ├── detection/**                          [M2]
        ├── data/**, timer/**, storage/**         [M3]
        ├── ui/**                                 [M4]
        ├── integration/**                        [M5]
        └── e2e/**                                [E2E Testing Track]
```

---

## Feature Inventory
Every feature from the Survey phase is assigned a milestone and covered by the E2E Testing Track:

| # | Feature | Description | Milestone | Source |
|---|---|---|---|---|
| F1 | Android 13+ Native Compose Project & Debug APK | Kotlin + Jetpack Compose (`minSdk=33`, `compileSdk=36`, `targetSdk=34`), installable `app-debug.apk` | M1, M5 | survey_1, survey_2 |
| F2 | Zero-Network Manifest & Offline Compliance | Strip `INTERNET`, `ACCESS_NETWORK_STATE`, Wi-Fi/network perms via `tools:node="remove"`; `Constraints.NONE` WorkManager | M1, M3, M5 | survey_1, survey_2 |
| F3 | Required Permissions & Onboarding Deep Links | `SYSTEM_ALERT_WINDOW`, `READ_MEDIA_IMAGES` (+ `READ_MEDIA_VISUAL_USER_SELECTED` warning), `MANAGE_EXTERNAL_STORAGE`, `POST_NOTIFICATIONS` | M1, M3, M4 | survey_1, survey_2, survey_3 |
| F4 | Still Screenshot Detection & Non-Screenshot Exclusion | `specialUse` FGS + `MediaStore.Images` `ContentObserver`, `IS_PENDING` backoff, filter still screenshots only, exclude camera/downloads/videos/trash, no OCR/ML | M2 | survey_2 |
| F5 | Burst Grouping & Deduplication | Group captures within 5s burst window, deduplicate repeated `ContentObserver` fires, update single overlay count badge `×N` | M2 | survey_2, survey_3 |
| F6 | Concept Floating Pill Visual Design | Pure black capsule (`332dp×76dp`), no thumbnail, `60dp` `#DCDCDC` circle thumb with `#111315` `→`, Canvas cyan/blue speed-streaks left of thumb intensifying `0f..1f`, timer label reveal, `×N` burst badge | M4 | survey_3 |
| F7 | Overlay Gestures, Haptics & Accessibility Fallback | Slide-right (`>=0.85f`) marks temporary with drag ticks + completion thud; slide-down excludes; slide-left or tap-outside (`ACTION_OUTSIDE`) dismisses/keeps; stays visible by default; TalkBack custom actions + thumb tap fallback | M4, M5 | survey_3 |
| F8 | WindowManager Overlay Hosting & Pill Positioning | `TYPE_APPLICATION_OVERLAY`, `WRAP_CONTENT`, `FLAG_NOT_FOCUSABLE | FLAG_WATCH_OUTSIDE_TOUCH`, `OverlayViewTreeOwner`, configurable `BOTTOM`/`TOP`/`CENTER_EDGE` position | M4, M5 | survey_3 |
| F9 | Fixed Timer, Room Persistence & Reboot Survival | Fixed duration (default 24h), Room DB + dual `AlarmManager` & `WorkManager` (`Constraints.NONE`) + `BOOT_COMPLETED` rescheduling | M3, M5 | survey_2 |
| F10 | Gallery-Action Non-Cancellation | External gallery edits/favorites/deletes never cancel timers or re-trigger pill; missing files cleaned gracefully at expiry | M2, M3 | survey_2 |
| F11 | Pre-Delete Warning Notification | Always notify before deleting (even overdue on boot with grace window); quick actions Keep Forever / Delete Now | M3, M5 | survey_2 |
| F12 | Silent Deletion: Permanent & App-Managed Trash | `PERMANENT` (`File.delete()` + `MediaScannerConnection`) and `TRASH` (atomic move to `filesDir/memento_trash`, Restore with scan-exclusion guard, Purge / Empty Trash) | M3 | survey_2 |
| F13 | Minimal Dashboard, Stats & Queue Actions | Lightweight stats (`deletedCount`, `MB freed`, plus Trash count), active temporary queue with **Keep Forever**, **Extend/Reset**, **Delete Now**, plus Trash tab | M4, M5 | survey_3 |
| F14 | Settings Screen & Persistence | Auto-delete duration (24h default), Trash vs Permanent mode, slider auto-hide delay (Never default), haptic toggle, Dark/Light/System theme, pill position | M3, M4 | survey_2, survey_3 |
| F15 | E2E Verification, Visual Judge Review & Hardening | 4-tier opaque-box E2E test suite (`TEST_READY.md`), Tier 5 white-box adversarial hardening, agent-as-judge PNG comparison vs concept image | M6, E2E | survey_1, survey_2, survey_3 |

---

## Milestones

| # | Name | Scope | Dependencies | Status |
|---|---|---|---|---|
| M1 | Project Scaffold & Core Contracts | Gradle 8.14.3 wrapper, `libs.versions.toml`, `gradle.properties` (JBR 21), `AndroidManifest.xml` zero-network base, `core.*` models/time/dispatchers, shared repository/platform/UI interfaces, `AppContainer` skeleton, Manifest zero-network unit test, `assembleDebug` smoke build | none | IN_PROGRESS (`e7ce26d8-cf6d-463e-a509-571970ab1ea9`) |
| M2 | Detection & Burst Engine | `domain.detection.*` (`ScreenshotClassifier`, `SeenDetectionCache`, `BurstSessionManager`), `MediaStoreScreenshotDataSource`, `ScreenshotMonitorService` (`specialUse` FGS), `MediaStoreScreenshotObserver`, `ScreenshotDetectionCoordinator`, detection/burst unit & Robolectric tests | M1 | PLANNED |
| M3 | Persistence, Timers, Notifications & Silent Deletion | `data.db.*` (Room), `data.settings.*` (DataStore), `data.repository.*`, `domain.timer.*` (`TimerPolicy`, `ExpirationCoordinator`), `platform.permissions.*`, `SilentFileDeleter` (`PERMANENT` & `TRASH`), `TimerScheduler` (`AlarmManager` + `WorkManager`), `BootRescheduleReceiver`, `NotificationDispatcher` + `NotificationActionReceiver`, Robolectric DB/WorkManager/File tests | M1 | PLANNED |
| M4 | Concept Floating Pill Overlay & Dashboard/Settings UI | `ui.theme.*`, `ui.overlay.*` (`FloatingPillSlider`, Canvas streaks, haptics, gestures, semantics/tap fallback, `FloatingPillOverlayController`, `OverlayTouchWrapperView`, `OverlayViewTreeOwner`), `ui.dashboard.*`, `ui.settings.*`, `MainActivity`, Robolectric UI tests & JVM PNG visual snapshot export (`app/build/outputs/visual-snapshots/`) | M1 | PLANNED |
| M5 | Integration Wiring & Debug APK Verification | Full `AppContainer` & `MementoApplication` wiring, complete `AndroidManifest.xml` component registrations, end-to-end service-to-overlay-to-queue wiring, integration tests, full `testDebugUnitTest` + `assembleDebug` + `aapt2 dump permissions` zero-network verification | M2, M3, M4 | PLANNED |
| M6 | Final Milestone: E2E Pass (Phase 1) & Tier 5 Hardening (Phase 2) | Phase 1: wait for `TEST_READY.md`, pass 100% of E2E Tiers 1–4 sequentially. Phase 2: Tier 5 white-box adversarial Challenger -> Worker -> Reviewer hardening + independent agent-as-judge visual review of pill PNGs vs `media_1795862611202_160a822d.png` + final debug APK verification | M5, E2E | PLANNED |
| E2E | E2E Testing Track | Requirement-driven opaque-box 4-tier E2E test suite (`TEST_INFRA.md`, `app/src/test/java/com/memento/e2e/**`, `TEST_READY.md`) | M1 (for Gradle compilation; design starts immediately) | IN_PROGRESS (`437bbc3c-6b21-4c5f-9466-3f511611af5c`) |

---

## Interface Contracts

### `core.model`
- `enum class DeletionMode { TRASH, PERMANENT }`
- `enum class PillPosition { BOTTOM, TOP, CENTER_EDGE }`
- `enum class AppThemeMode { SYSTEM, DARK, LIGHT }`
- `enum class ExclusionReason { SLIDE_DOWN_EXCLUDED, KEPT_FOREVER, RESTORED_FROM_TRASH }`
- `data class UserSettings(val autoDeleteDurationMs: Long = 24 * 60 * 60_000L, val deletionMode: DeletionMode = DeletionMode.TRASH, val autoHideDelayMs: Long? = null, val hapticsEnabled: Boolean = true, val themeMode: AppThemeMode = AppThemeMode.SYSTEM, val pillPosition: PillPosition = PillPosition.BOTTOM)`
- `data class StorageStats(val deletedCount: Int = 0, val totalBytesFreed: Long = 0L, val trashedCount: Int = 0, val totalBytesInTrash: Long = 0L)`
  - **Stats Invariant**: `deletedCount` and `totalBytesFreed` increment when bytes are permanently freed from disk (`DeletionMode.PERMANENT` delete or `purgeFromTrash` / `emptyTrash`). `trashedCount` and `totalBytesInTrash` reflect live rows in `trashed_screenshots`.
- `data class ScreenshotCandidate(val mediaStoreId: Long, val contentUri: String, val filePath: String, val relativePath: String, val displayName: String, val mimeType: String?, val bucketDisplayName: String?, val sizeBytes: Long, val dateAddedEpochMs: Long, val dateModifiedEpochMs: Long, val isPending: Int, val isTrashed: Int)`
- `data class TemporaryScreenshot(val id: Long, val mediaStoreId: Long, val contentUri: String, val filePath: String, val relativePath: String, val displayName: String, val mimeType: String, val sizeBytes: Long, val capturedAtEpochMs: Long, val markedTemporaryAtEpochMs: Long, val warningAtEpochMs: Long, val expiresAtEpochMs: Long, val warningSent: Boolean)`
- `data class TrashedScreenshot(val id: Long, val originalMediaStoreId: Long, val originalFilePath: String, val originalRelativePath: String, val trashFilePath: String, val displayName: String, val mimeType: String, val sizeBytes: Long, val trashedAtEpochMs: Long)`

### `core.time` & `core.dispatchers`
- `interface Clock { fun nowEpochMs(): Long }`
- `object DurationFormatter { fun formatShort(durationMs: Long): String; fun formatRemaining(remainingMs: Long): String; fun formatMbFreed(bytes: Long): String }` (binary MiB: `bytes / (1024.0 * 1024.0)` formatted `%.1f MB` or `0.0 MB`)
- `interface DispatcherProvider { val io: CoroutineDispatcher; val default: CoroutineDispatcher; val main: CoroutineDispatcher }`

### `domain.detection` <-> `service` / `ui.overlay`
- `data class BurstSession(val sessionId: Long, val items: List<ScreenshotCandidate>, val openedAtEpochMs: Long, val lastAddedAtEpochMs: Long)`
- `interface ScreenshotDetectionSink { suspend fun onBurstUpdated(session: BurstSession); suspend fun onSessionClosed() }`

### `platform.permissions`, `platform.storage`, `platform.scheduler`, `platform.notifications`
- `data class PermissionStatus(val canDrawOverlays: Boolean, val hasAllFilesAccess: Boolean, val hasMediaImagesAccess: Boolean, val hasPartialMediaOnly: Boolean, val hasPostNotifications: Boolean, val canScheduleExactAlarms: Boolean)`
- `interface PermissionChecker { fun getStatus(): PermissionStatus; fun canDrawOverlays(): Boolean; fun hasAllFilesAccess(): Boolean; fun hasMediaImagesAccess(): Boolean; fun hasPostNotifications(): Boolean; fun canScheduleExactAlarms(): Boolean }`
- `interface FileOperations { fun exists(path: String): Boolean; fun length(path: String): Long; fun delete(path: String): Boolean; fun copyWithVerify(srcPath: String, destPath: String): Boolean; fun moveAtomicInAppDir(tmpPath: String, finalPath: String): Boolean; fun ensureDir(dirPath: String): Boolean }`
- `interface MediaScannerBridge { suspend fun scanFile(path: String, mimeType: String? = null); suspend fun deleteMediaStoreRowIfPresent(mediaStoreId: Long, contentUri: String) }`
- `sealed interface DeleteOutcome { data class PermanentlyDeleted(val bytesFreed: Long) : DeleteOutcome; data class MovedToTrash(val trashedItem: TrashedScreenshot) : DeleteOutcome; data object AlreadyMissing : DeleteOutcome; data object PermissionMissing : DeleteOutcome; data class Failed(val reason: String) : DeleteOutcome }`
- `interface TimerScheduler { fun scheduleNext(triggerAtEpochMs: Long); fun cancelAll() }`
- `interface NotificationDispatcher { fun ensureChannels(); fun showPreDeleteWarning(items: List<TemporaryScreenshot>, mode: DeletionMode, remainingMs: Long); fun showAllFilesPermissionNeededWarning(pendingCount: Int) }`

### `data.settings` & `data.repository`
- `interface SettingsRepository { val settings: Flow<UserSettings>; suspend fun getCurrent(): UserSettings; suspend fun setAutoDeleteDurationMs(durationMs: Long); suspend fun setDeletionMode(mode: DeletionMode); suspend fun setAutoHideDelayMs(delayMs: Long?); suspend fun setHapticsEnabled(enabled: Boolean); suspend fun setThemeMode(mode: AppThemeMode); suspend fun setPillPosition(position: PillPosition) }`
- `interface ScreenshotQueueRepository { fun observeActiveQueue(): Flow<List<TemporaryScreenshot>>; fun observeTrashedItems(): Flow<List<TrashedScreenshot>>; suspend fun markTemporary(candidates: List<ScreenshotCandidate>): List<TemporaryScreenshot>; suspend fun excludeScreenshots(candidates: List<ScreenshotCandidate>, reason: ExclusionReason); suspend fun keepForever(id: Long); suspend fun resetOrExtendTimer(id: Long); suspend fun deleteNow(id: Long): DeleteOutcome; suspend fun restoreFromTrash(trashId: Long): Boolean; suspend fun purgeFromTrash(trashId: Long): Boolean; suspend fun emptyTrash(): Int }`
- `interface StatsRepository { fun observeStats(): Flow<StorageStats>; suspend fun recordPermanentDeletion(bytesFreed: Long); suspend fun getStats(): StorageStats }`

### `ui.overlay`
- `interface HapticPerformer { fun performDragTick(); fun performCompletionThud(); fun performDismissTick() }`
- `interface OverlayController { fun showOrUpdate(screenshotCount: Int, durationLabel: String, autoHideDelayMs: Long?, hapticsEnabled: Boolean, pillPosition: PillPosition, callbacks: OverlayCallbacks); fun hide(); val isVisible: Boolean }`
- `data class OverlayCallbacks(val onMarkTemporary: () -> Unit, val onExclude: () -> Unit, val onDismissKeep: () -> Unit)`
