# E2E Test Infra: Memento

**Authoritative Requirements**: `c:\Projects\memento\.agents\teamwork\ORIGINAL_REQUEST.md`  
**Project Architecture & Interface Contracts**: `c:\Projects\memento\PROJECT.md`  
**E2E Track Scope**: `c:\Projects\memento\.agents\teamwork\sub_orch_e2e\SCOPE.md`  
**Complete 188-Case Catalog**: `c:\Projects\memento\.agents\teamwork\sub_orch_e2e\E2E_TEST_CATALOG.md`  
**Concept Image Reference**: `C:/Users/patel/.gemini/antigravity/brain/34b2079b-6615-4129-b7c2-8d39feaf28d9/.user_uploaded/media_1795862611202_160a822d.png`

---

## Test Philosophy

1. **Opaque-Box, Requirement-Driven Verification**:
   - Every E2E test in `com.memento.e2e.*` is derived strictly from user-visible requirements (`ORIGINAL_REQUEST.md` R1–R5 & Acceptance Criteria) and public contract boundaries (`PROJECT.md § Feature Inventory`, `PROJECT.md § Interface Contracts`, `SCOPE.md` `testTag`s, AndroidManifest declarations, and public Android components).
   - E2E tests have **zero dependency** on internal implementation structure, helper algorithms, Room schema/DAO layout, or internal Compose/service classes. If Memento's internal implementation is refactored while preserving public contracts and user behavior, 100% of E2E tests remain valid.

2. **Four-Tier Complementary Testing Methodology**:
   - **Tier 1 — Feature Coverage (Category-Partition Happy Path, 77 cases)**: Systematically partitions each feature `F1..F15` into representative functional equivalence classes (`>= 5` cases per feature) and verifies expected behavior under nominal conditions.
   - **Tier 2 — Boundary, Corner & Negative Cases (BVA & Failure Injection, 82 cases)**: Exercises exact boundary triples (`just inside`, `at limit`, `just outside`), missing/revoked permissions, media exclusions (`0`-byte, `IS_PENDING=1`, `is_trashed=1`, videos, Camera/Downloads/WhatsApp), burst window boundaries (`5000ms` vs `5001ms`), drag snapback (`0.84f` vs `0.85f` & micro-touches), overdue-on-boot warning-first grace invariant, missing external files, unwritable paths, duplicate idempotency, empty states, extreme presets (`15m` vs `7d`), and large storage stats (`0.0 MB` vs multi-GiB) (`>= 5` cases per feature).
   - **Tier 3 — Cross-Feature Pairwise Combination Tests (20 cases)**: Covers high-risk control/data/state-sharing intersections across all 15 features (`F1..F15`), ensuring every feature participates in at least one cross-feature interaction pair.
   - **Tier 4 — Real-World Application Scenarios (Workload Testing, 9 scenarios)**: Simulates multi-step, stateful end-to-end user journeys combining 5–10+ features across capture, burst, overlay gestures, settings changes, app kills/reboots, notifications, Trash recovery/purge, stats, and visual/offline release gates.

3. **Progressive Testability Rule**:
   - Each Tier 1 and Tier 2 test uses the **simplest sufficient public verification channel** for its target feature—never launching `MainActivity` or `ScreenshotMonitorService` when manifest XML DOM, `AppContainer` repositories, or headless receivers suffice, and isolating Compose screens cleanly. Complex multi-component orchestration is reserved for Tier 3 and Tier 4.

4. **Strict Negative Coupling List (BANNED Imports in `com.memento.e2e.*`)**:
   - E2E tests MUST NEVER import, instantiate, cast to, or reflect on internal implementation classes or packages beyond `PROJECT.md § Interface Contracts`. Specifically banned:
     - **Banned `domain.detection` internals**: `ScreenshotClassifier`, `SeenDetectionCache`, `BurstSessionManager`, `DetectorConfig`, and any internal detection helper. *(Allowed boundary only: `BurstSession`, `ScreenshotDetectionSink`.)*
     - **Banned `domain.timer` internals**: `TimerPolicy`, `ExpirationCoordinator`, or any internal policy/coordinator class.
     - **Banned `data.db` internals**: `MementoDatabase`, `TemporaryScreenshotDao`, `TrashedScreenshotDao`, `ExcludedScreenshotDao`, `StorageStatsDao`, `TemporaryScreenshotEntity`, `TrashedScreenshotEntity`, `ExcludedScreenshotEntity`, `StorageStatsEntity`. *(E2E tests use `core.model.TemporaryScreenshot`, `core.model.TrashedScreenshot`, `core.model.ScreenshotCandidate`, and `ScreenshotQueueRepository` / `StatsRepository`.)*
     - **Banned `data.repository` / `data.settings` concrete classes**: `DefaultScreenshotQueueRepository`, concrete Room/DataStore repository implementations. *(Use `SettingsRepository`, `ScreenshotQueueRepository`, `StatsRepository` interfaces from `AppContainer`.)*
     - **Banned `platform.*` concrete classes**: `SilentFileDeleter`, `MediaStoreScreenshotDataSource`, `AndroidFileOperations`, `AndroidMediaScannerBridge`, `ExpirationCheckWorker` (inspect via `WorkManager` `WorkInfo` / `TestDriver`), `MementoNotificationChannels`, concrete `TimerScheduler` / `NotificationDispatcher` / `PermissionChecker` implementations.
     - **Banned `service` internals**: `MediaStoreScreenshotObserver`, `ScreenshotDetectionCoordinator`. *(Trigger detection via `ScreenshotMonitorService` + `MediaStore` `ContentResolver` or `AppContainer` public sink/contracts.)*
     - **Banned `ui.overlay` internals**: `FloatingPillOverlayController`, `OverlayTouchWrapperView`, `OverlayViewTreeOwner`, `AndroidHapticPerformer`, internal Canvas streak helpers. *(Use `OverlayController`, `OverlayCallbacks`, `HapticPerformer`, Compose `testTag`s/semantics, and `WindowManager` / `MotionEvent.ACTION_OUTSIDE`.)*

---

## Feature Inventory

All 15 features from `PROJECT.md § Feature Inventory` (`F1..F15`) are mapped below with exact E2E coverage across Tiers 1–4.

| # | Feature | Requirement Source | Tier 1 Count & IDs | Tier 2 Count & IDs | Tier 3 Coverage (`>=15` total) | Tier 4 Coverage (`>=8` total) |
|---|---|---|---|---|---|---|
| **F1** | Android 13+ Native Compose Project & Debug APK | `ORIGINAL_REQUEST` R1, Acceptance; `PROJECT.md` F1 | **5** (`E2E-T1-F01-01`..`05`) | **5** (`E2E-T2-F01-01`..`05`) | ✅ (`E2E-T3-16`) | ✅ (`E2E-T4-09`) |
| **F2** | Zero-Network Manifest & Offline Compliance | `ORIGINAL_REQUEST` R1, Acceptance; `PROJECT.md` F2 | **5** (`E2E-T1-F02-01`..`05`) | **5** (`E2E-T2-F02-01`..`05`) | ✅ (`E2E-T3-15`) | ✅ (`E2E-T4-04`, `E2E-T4-09`) |
| **F3** | Required Permissions & Onboarding Deep Links | `ORIGINAL_REQUEST` R1, R5; `PROJECT.md` F3 | **5** (`E2E-T1-F03-01`..`05`) | **6** (`E2E-T2-F03-01`..`06`) | ✅ (`E2E-T3-12`, `E2E-T3-13`, `E2E-T3-20`) | ✅ (`E2E-T4-01`, `E2E-T4-06`) |
| **F4** | Still Screenshot Detection & Non-Screenshot Exclusion | `ORIGINAL_REQUEST` R2, Acceptance; `PROJECT.md` F4 | **5** (`E2E-T1-F04-01`..`05`) | **8** (`E2E-T2-F04-01`..`08`) | ✅ (`E2E-T3-01`, `E2E-T3-17`) | ✅ (`E2E-T4-01`, `E2E-T4-02`, `E2E-T4-03`, `E2E-T4-05`, `E2E-T4-08`) |
| **F5** | Burst Grouping & Deduplication | `ORIGINAL_REQUEST` R2, Acceptance; `PROJECT.md` F5 | **5** (`E2E-T1-F05-01`..`05`) | **5** (`E2E-T2-F05-01`..`05`) | ✅ (`E2E-T3-01`, `E2E-T3-02`, `E2E-T3-18`) | ✅ (`E2E-T4-01`, `E2E-T4-02`, `E2E-T4-03`, `E2E-T4-08`) |
| **F6** | Concept Floating Pill Visual Design | `ORIGINAL_REQUEST` R3, Acceptance; `PROJECT.md` F6 | **5** (`E2E-T1-F06-01`..`05`) | **5** (`E2E-T2-F06-01`..`05`) | ✅ (`E2E-T3-02`, `E2E-T3-03`, `E2E-T3-19`) | ✅ (`E2E-T4-01`, `E2E-T4-02`, `E2E-T4-09`) |
| **F7** | Overlay Gestures, Haptics & Accessibility Fallback | `ORIGINAL_REQUEST` R3, Acceptance; `PROJECT.md` F7 | **6** (`E2E-T1-F07-01`..`06`) | **6** (`E2E-T2-F07-01`..`06`) | ✅ (`E2E-T3-03`, `E2E-T3-04`, `E2E-T3-05`, `E2E-T3-17`) | ✅ (`E2E-T4-01`, `E2E-T4-02`, `E2E-T4-03`, `E2E-T4-05`, `E2E-T4-08`) |
| **F8** | WindowManager Overlay Hosting & Pill Positioning | `ORIGINAL_REQUEST` R3, R5; `PROJECT.md` F8 | **5** (`E2E-T1-F08-01`..`05`) | **5** (`E2E-T2-F08-01`..`05`) | ✅ (`E2E-T3-04`, `E2E-T3-06`, `E2E-T3-20`) | ✅ (`E2E-T4-01`, `E2E-T4-03`, `E2E-T4-06`, `E2E-T4-08`, `E2E-T4-09`) |
| **F9** | Fixed Timer, Room Persistence & Reboot Survival | `ORIGINAL_REQUEST` R4, Acceptance; `PROJECT.md` F9 | **5** (`E2E-T1-F09-01`..`05`) | **6** (`E2E-T2-F09-01`..`06`) | ✅ (`E2E-T3-05`, `E2E-T3-07`, `E2E-T3-08`, `E2E-T3-15`) | ✅ (`E2E-T4-01`, `E2E-T4-02`, `E2E-T4-03`, `E2E-T4-04`, `E2E-T4-05`, `E2E-T4-07`) |
| **F10** | Gallery-Action Non-Cancellation | `ORIGINAL_REQUEST` R4, Acceptance; `PROJECT.md` F10 | **5** (`E2E-T1-F10-01`..`05`) | **5** (`E2E-T2-F10-01`..`05`) | ✅ (`E2E-T3-07`, `E2E-T3-11`) | ✅ (`E2E-T4-03`, `E2E-T4-05`) |
| **F11** | Pre-Delete Warning Notification | `ORIGINAL_REQUEST` R4, Acceptance; `PROJECT.md` F11 | **5** (`E2E-T1-F11-01`..`05`) | **5** (`E2E-T2-F11-01`..`05`) | ✅ (`E2E-T3-08`, `E2E-T3-09`, `E2E-T3-12`) | ✅ (`E2E-T4-01`, `E2E-T4-04`, `E2E-T4-05`, `E2E-T4-07`) |
| **F12** | Silent Deletion: Permanent & App-Managed Trash | `ORIGINAL_REQUEST` R4, Acceptance; `PROJECT.md` F12 | **6** (`E2E-T1-F12-01`..`06`) | **6** (`E2E-T2-F12-01`..`06`) | ✅ (`E2E-T3-09`, `E2E-T3-10`, `E2E-T3-11`, `E2E-T3-13`) | ✅ (`E2E-T4-01`, `E2E-T4-02`, `E2E-T4-04`, `E2E-T4-05`, `E2E-T4-07`) |
| **F13** | Minimal Dashboard, Stats & Queue Actions | `ORIGINAL_REQUEST` R5, Acceptance; `PROJECT.md` F13 | **5** (`E2E-T1-F13-01`..`05`) | **5** (`E2E-T2-F13-01`..`05`) | ✅ (`E2E-T3-10`, `E2E-T3-14`, `E2E-T3-18`) | ✅ (`E2E-T4-01`..`E2E-T4-07`, `E2E-T4-09`) |
| **F14** | Settings Screen & Persistence | `ORIGINAL_REQUEST` R5, Acceptance; `PROJECT.md` F14 | **5** (`E2E-T1-F14-01`..`05`) | **5** (`E2E-T2-F14-01`..`05`) | ✅ (`E2E-T3-06`, `E2E-T3-14`, `E2E-T3-19`) | ✅ (`E2E-T4-05`, `E2E-T4-06`, `E2E-T4-07`, `E2E-T4-08`, `E2E-T4-09`) |
| **F15** | E2E Verification, Visual Judge Review & Hardening | `ORIGINAL_REQUEST` Acceptance; `PROJECT.md` F15 | **5** (`E2E-T1-F15-01`..`05`) | **5** (`E2E-T2-F15-01`..`05`) | ✅ (`E2E-T3-16`) | ✅ (`E2E-T4-09`) |
| **Total** | **15 Features** | **R1–R5 & Acceptance** | **77** | **82** | **20** | **9** |

### Tier 3 Pairwise Feature Coverage Matrix (`E2E-T3-01`..`E2E-T3-20`)

Every feature `F1..F15` participates in one or more high-risk pairwise combinations:

| Test ID | Feature Pair | Participating Focus |
|---|---|---|
| `E2E-T3-01` | `F4 × F5` | Mixed media filtering (`DCIM/Camera`, `video/mp4`) inside active `5s` burst window + deduplication |
| `E2E-T3-02` | `F5 × F6` | Live `"×N"` burst badge update during mid-drag (`0.50f`) Concept Pill state with zero thumbnail |
| `E2E-T3-03` | `F6 × F7` | Incomplete drag snapback (`0.45f`) followed by accessible thumb tap fallback (`performClick`) |
| `E2E-T3-04` | `F7 × F8` | `MotionEvent.ACTION_OUTSIDE` WindowManager tap-outside dismissal & lifecycle cleanup |
| `E2E-T3-05` | `F7 × F9` | Slide-right burst queueing & slide-down exclusion persisted across simulated process restart |
| `E2E-T3-06` | `F8 × F14` | Settings overlay position (`CENTER_EDGE`), haptics `OFF`, and `5s` burst-resetting auto-hide into `WindowManager` |
| `E2E-T3-07` | `F9 × F10` | Reboot survival (`BOOT_COMPLETED`) combined with external gallery edit & external pre-expiry file delete |
| `E2E-T3-08` | `F9 × F11` | Overdue reboot (`warningSent == false`) warning-first invariant & grace window before deletion |
| `E2E-T3-09` | `F11 × F12` | Pre-delete warning notification quick actions (`Keep Forever` / `Delete Now`) driving Trash & keep state |
| `E2E-T3-10` | `F12 × F13` | Trash move, Restore with scan-exclusion guard, Purge, and Dashboard `stats_deleted_count` / `stats_mb_freed` consistency |
| `E2E-T3-11` | `F10 × F12` | External gallery metadata edit does not block or cancel silent `PERMANENT` deletion at expiry |
| `E2E-T3-12` | `F3 × F11` | Runtime `MANAGE_EXTERNAL_STORAGE` revocation preserves queue row and posts permission-needed warning notification |
| `E2E-T3-13` | `F3 × F12` | Partial media access (`READ_MEDIA_VISUAL_USER_SELECTED`) onboarding warning alongside manual Trash/Delete execution |
| `E2E-T3-14` | `F13 × F14` | Settings duration (`1h`) and mode (`PERMANENT`) changes applied to subsequent Dashboard **Extend** & **Delete Now** actions |
| `E2E-T3-15` | `F2 × F9` | Zero-network manifest compliance paired with `WorkManager` `Constraints.NONE` execution across queueing & reboot |
| `E2E-T3-16` | `F1 × F15` | API 33+ manifest/target compliance + `@GraphicsMode(NATIVE)` PNG snapshot generation & structural contrast audit |
| `E2E-T3-17` | `F4 × F7` | `IS_PENDING=1 -> 0` backoff detection -> stay-visible default idle -> swipe-left dismiss-keep without duplicate re-pop |
| `E2E-T3-18` | `F5 × F13` | Single slide-right on `"×4"` burst followed by per-item Dashboard **Keep Forever**, **Extend**, and **Delete Now** actions |
| `E2E-T3-19` | `F6 × F14` | `DARK` / `LIGHT` theme switch & `6h` duration preset reflected in Dashboard luminance and Concept Pill `"6h"` reveal |
| `E2E-T3-20` | `F3 × F8` | Missing `SYSTEM_ALERT_WINDOW` guard (zero `BadTokenException`) + deep-link Grant + `ON_RESUME` recovery to `TYPE_APPLICATION_OVERLAY` |

---

## Test Architecture

### Test Runner, Toolchain & Pass/Fail Semantics

- **Pinned JDK**: `JAVA_HOME = C:\Program Files\Android\Android Studio\jbr` (OpenJDK `21.0.10`, mirrored via `org.gradle.java.home` in `gradle.properties` to prevent host `PATH` JDK `24.0.1` ASM/KSP failures).
- **Android SDK Targets**: `minSdk = 33`, `compileSdk = 36`, `targetSdk = 34` (using installed `android-34..36.1` platforms and `build-tools/36.0.0`).
- **UI & Graphics Runtime**: Robolectric **`4.18.1`** (authoritative over `survey_3` draft `4.14.1` per `PROJECT.md`) with `@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")` and `@GraphicsMode(GraphicsMode.Mode.NATIVE)` (`isIncludeAndroidResources = true`) so Compose UI, Canvas speed-streaks, and PNG snapshots execute deterministically on Windows JVM without a physical ADB device.
- **Primary Unit-Test-Only E2E Execution Commands (`E2E-2`..`E2E-4` iterative runs)**:
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
  .\gradlew.bat compileDebugUnitTestKotlin
  .\gradlew.bat testDebugUnitTest --tests "com.memento.e2e.*"
  ```
  - *Precondition & APK Handling*: `testDebugUnitTest` automatically runs `processDebugManifest`, so merged `AndroidManifest.xml` is audited **unconditionally** in every unit-test run. `app/build/outputs/apk/debug/app-debug.apk` (`aapt2 dump permissions`/`badging` & `classes.dex` checks) is verified **whenever `app-debug.apk` is present on disk**.
- **Full Release-Gate Verification Commands (MANDATORY for `M5`, `M6`, and `E2E-5` final verification)**:
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
  .\gradlew.bat assembleDebug
  .\gradlew.bat testDebugUnitTest --tests "com.memento.e2e.*"
  # Optional standalone CLI check (ManifestAuditHelper resolves aapt2 via ANDROID_HOME -> ANDROID_SDK_ROOT -> local.properties sdk.dir):
  $sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { ((Get-Content local.properties | Where-Object { $_ -match '^sdk\.dir=' }) -replace '^sdk\.dir=','').Replace('\:',':').Replace('\\','\') }
  & "$sdk\build-tools\36.0.0\aapt2.exe" dump permissions app\build\outputs\apk\debug\app-debug.apk
  ```
  - *Release-Gate Precondition*: `.\gradlew.bat assembleDebug` **MUST precede** `.\gradlew.bat testDebugUnitTest --tests "com.memento.e2e.*"` in `M5`/`M6`/`E2E-5` so `app/build/outputs/apk/debug/app-debug.apk` exists on disk and `ManifestAuditHelper` executes the `aapt2` APK audit during the test run (`E2E-T1-F01-02`, `E2E-T1-F02-04`, `E2E-T1-F15-04`, `E2E-T2-F01-05`).
- **Pass/Fail Semantics**:
  1. `testDebugUnitTest --tests "com.memento.e2e.*"` MUST exit with code `0` and 100% passing test cases across Tiers 1–4 (preceded by `assembleDebug` in the `M5`/`M6`/`E2E-5` release gate).
  2. Static import audit across `app/src/test/java/com/memento/e2e/**/*.kt` MUST yield **0 occurrences** of any symbol on the Strict Negative Coupling List.
  3. Merged `AndroidManifest.xml` (unconditional) AND `app-debug.apk` via `aapt2 dump permissions` (whenever built, mandatory in release gate) MUST contain **0** network permissions (`INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `CHANGE_NETWORK_STATE`, `CHANGE_WIFI_STATE`).
  4. Visual PNG snapshots in `app/build/outputs/visual-snapshots/` MUST exist as valid non-blank PNGs for agent-as-judge verification against `media_1795862611202_160a822d.png`.

### Test Setup, Public Entry Points & Contract Reconciliation

- **Contract Reconciliation (`PROJECT.md § Interface Contracts` vs `survey_2`)**:
  - `PROJECT.md` elevates `DeleteOutcome.MovedToTrash(val trashedItem: TrashedScreenshot)` and `NotificationDispatcher.showPreDeleteWarning(items: List<TemporaryScreenshot>, ...)` to pure `core.model.*` types. All E2E tests and harness doubles bind strictly to `core.model.TemporaryScreenshot`, `core.model.TrashedScreenshot`, and `core.model.ScreenshotCandidate`, never Room `*Entity` types.
- **Allowed Public Entry Points**:
  1. **Manifest & APK**: Merged debug `AndroidManifest.xml` resolved across both `app/` and repo-root working directories (`build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml`, `build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml`, and `app/build/intermediates/...` equivalents) parsed via `DocumentBuilderFactory`; `app/build/outputs/apk/debug/app-debug.apk` (also checked at `build/outputs/apk/debug/app-debug.apk`) verified via `aapt2` / `PackageManager` when present (mandatory after `assembleDebug`).
  2. **`MementoApplication` & `AppContainer` Public Contracts**:
     - `core.model.*`: `DeletionMode`, `PillPosition`, `AppThemeMode`, `ExclusionReason`, `UserSettings`, `StorageStats`, `ScreenshotCandidate`, `TemporaryScreenshot`, `TrashedScreenshot`.
     - `core.time.*` & `core.dispatchers.*`: `Clock`, `DurationFormatter`, `DispatcherProvider`.
     - `domain.detection` boundary: `BurstSession`, `ScreenshotDetectionSink`.
     - `data.*`: `SettingsRepository`, `ScreenshotQueueRepository`, `StatsRepository`.
     - `platform.*`: `PermissionStatus`, `PermissionChecker`, `FileOperations`, `MediaScannerBridge`, `DeleteOutcome`, `TimerScheduler`, `NotificationDispatcher`.
     - `ui.overlay.*`: `HapticPerformer`, `OverlayController`, `OverlayCallbacks`.
  3. **Public Android Components (resolved via `Intent` / `ComponentName` / `PackageManager` / Robolectric controllers)**:
     - `com.memento.MainActivity`
     - `com.memento.service.ScreenshotMonitorService`
     - `com.memento.platform.scheduler.BootRescheduleReceiver` (`ACTION_BOOT_COMPLETED`, `ACTION_MY_PACKAGE_REPLACED`, `AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`)
     - `com.memento.platform.scheduler.TimerAlarmReceiver`
     - `com.memento.platform.notifications.NotificationActionReceiver`
  4. **Jetpack Compose `testTag`s & Semantics (`SCOPE.md`)**:
     - Overlay: `floating_pill_root` (`contentDescription`, `stateDescription`, `CustomAccessibilityAction`s), `floating_pill_thumb` (`Role.Button`, `onClick` tap fallback), timer label (`"24h"`, `"6h"`, etc.), burst badge (`"×2"`, `"×3"`, etc.).
     - Navigation & Dashboard: `nav_dashboard`, `nav_settings`, `stats_card`, `stats_deleted_count`, `stats_mb_freed`, `tab_active_queue`, `tab_trash`, `queue_item_<id>`, `action_keep_<id>`, `action_extend_<id>`, `action_delete_<id>`, `trash_item_<id>`, `action_restore_<id>`, `action_purge_<id>`, `action_empty_trash`.
     - Settings & Onboarding (Resilient Semantics Matchers for Controls Without `SCOPE.md` `testTag`s):
       - **Settings (`settings_screen`, `setting_duration_<label>` for `15m`, `1h`, `6h`, `24h`, `3d`, `7d`)**: Material 3 text/role semantics for Deletion Mode (`"Trash"`, `"Permanent"`), Auto-Hide Delay (`"Never"`, `"5s"`, `"10s"`, `"15s"`, `"30s"`), Theme (`"System"`, `"Dark"`, `"Light"`), Pill Position (`"Bottom"`, `"Top"`, `"Center-Edge"`), plus:
         - **Haptics Switch**: Match via `SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)` (or `isToggleable()`) scoped to the Haptics setting row/label (`"Haptic"` substring) — e.g., `onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch) and (hasText("Haptic", substring = true, ignoreCase = true) or hasAnySibling(hasText("Haptic", substring = true, ignoreCase = true))))`, falling back to `E2eTestHarness.findToggleNearText(composeRule, "Haptic")` (vertical `boundsInRoot.center.y` proximity) if `Switch` and `Text` sit in nested wrappers.
         - **Test Pill Button**: Match via `onNode(hasText("Test Pill", substring = true, ignoreCase = true) and hasClickAction())`.
       - **Multi-Card Permission `"Grant"` Buttons (`F3`)**: Never use bare `onNodeWithText("Grant")` when multiple permission cards are visible simultaneously. Use `E2eTestHarness.clickPermissionGrantFor(composeRule, cardKeyword)` matching `onAllNodes(hasText("Grant", ignoreCase = true) and hasClickAction())` scoped to the card whose title (`"Overlay"` / `"Display Over Other Apps"`, `"All Files"`, `"Media"` / `"Photos"`, `"Notifications"`) shares the same enclosing card node or closest vertical `boundsInRoot.center.y` band (avoiding screen-root `hasAnyAncestor(hasAnyDescendant(...))` ambiguity).
  5. **Real Subsystems in Tests**:
     - **Real Room SQLite & DataStore**: File-backed `.db` and `.preferences_pb` persisted across `E2eTestHarness.simulateAppRestart()` (closing and re-creating `AppContainer` via public test hooks without touching DAOs).
     - **Real `WorkManager`**: `WorkManagerTestInitHelper.initializeTestWorkManager(context)` + `WorkManager` `WorkInfo` constraint inspection (`Constraints.NONE`) + `TestDriver.setInitialDelayMet(id)`.
     - **Real Local Filesystem**: JUnit `@Rule TemporaryFolder` for external screenshot/non-screenshot storage and real `context.filesDir/memento_trash` for atomic trash/restore/purge/empty verification.
     - **Real Robolectric MediaStore `ContentProvider`**: Registered by `E2eTestHarness` under `MediaStore.AUTHORITY` (`"media"`) so `ScreenshotMonitorService` observes and queries genuine `ContentResolver` rows opaque-box.

### Directory Layout (`app/src/test/java/com/memento/e2e/`)

```text
app/src/test/java/com/memento/e2e/
├── harness/
│   ├── E2eTestHarness.kt                 # Central JUnit Rule/fixture, SpyOverlayController, TestDispatcherProvider, AppContainer overrides, restart & drivers
│   ├── FakeE2eClock.kt                   # Deterministic Clock (nowEpochMs / advanceBy / setEpochMs)
│   ├── FakePermissionChecker.kt          # Mutable PermissionChecker + Robolectric ShadowApplication permission sync
│   ├── SpyMediaScannerBridge.kt          # Records MediaScannerConnection scanFile & deleteMediaStoreRowIfPresent calls
│   ├── SpyHapticPerformer.kt             # Records DRAG_TICK, COMPLETION_THUD, DISMISS_TICK events & counts
│   ├── ManifestAuditHelper.kt            # XML DOM + PackageManager + aapt2 zero-network & component/SDK auditor
│   ├── TempScreenshotFactory.kt          # TemporaryFolder real image/video files + MediaStore ContentProvider rows
│   └── VisualSnapshotAuditHelper.kt      # @GraphicsMode(NATIVE) ComposeView.draw(Canvas) PNG exporter & pixel assertions
├── tier1/
│   ├── F01BuildAndComponentTests.kt      # E2E-T1-F01-01..05 (5)
│   ├── F02ZeroNetworkComplianceTests.kt  # E2E-T1-F02-01..05 (5)
│   ├── F03PermissionsOnboardingTests.kt  # E2E-T1-F03-01..05 (5)
│   ├── F04ScreenshotDetectionTests.kt    # E2E-T1-F04-01..05 (5)
│   ├── F05BurstGroupingTests.kt          # E2E-T1-F05-01..05 (5)
│   ├── F06ConceptPillVisualTests.kt      # E2E-T1-F06-01..05 (5)
│   ├── F07OverlayGesturesHapticsTests.kt # E2E-T1-F07-01..06 (6)
│   ├── F08WindowManagerOverlayTests.kt   # E2E-T1-F08-01..05 (5)
│   ├── F09TimerPersistenceRebootTests.kt # E2E-T1-F09-01..05 (5)
│   ├── F10GalleryNonCancellationTests.kt # E2E-T1-F10-01..05 (5)
│   ├── F11PreDeleteWarningTests.kt       # E2E-T1-F11-01..05 (5)
│   ├── F12SilentDeletionTrashTests.kt    # E2E-T1-F12-01..06 (6)
│   ├── F13DashboardStatsQueueTests.kt    # E2E-T1-F13-01..05 (5)
│   ├── F14SettingsPersistenceTests.kt    # E2E-T1-F14-01..05 (5)
│   └── F15VisualAuditComplianceTests.kt  # E2E-T1-F15-01..05 (5)
├── tier2/
│   ├── F01BuildSdkBoundaryTests.kt       # E2E-T2-F01-01..05 (5)
│   ├── F02OfflineStrictModeEdgeTests.kt  # E2E-T2-F02-01..05 (5)
│   ├── F03PermissionEdgeNegativeTests.kt # E2E-T2-F03-01..06 (6)
│   ├── F04DetectionExclusionEdgeTests.kt # E2E-T2-F04-01..08 (8)
│   ├── F05BurstWindowBoundaryTests.kt    # E2E-T2-F05-01..05 (5)
│   ├── F06ConceptPillVisualEdgeTests.kt  # E2E-T2-F06-01..05 (5)
│   ├── F07OverlayGestureBoundaryTests.kt # E2E-T2-F07-01..06 (6)
│   ├── F08OverlayHostingEdgeTests.kt     # E2E-T2-F08-01..05 (5)
│   ├── F09TimerRebootFailureEdgeTests.kt # E2E-T2-F09-01..06 (6)
│   ├── F10GalleryEdgeNegativeTests.kt    # E2E-T2-F10-01..05 (5)
│   ├── F11OverdueWarningEdgeTests.kt     # E2E-T2-F11-01..05 (5)
│   ├── F12TrashPermanentEdgeTests.kt     # E2E-T2-F12-01..06 (6)
│   ├── F13DashboardStatsBoundaryTests.kt # E2E-T2-F13-01..05 (5)
│   ├── F14SettingsBoundaryTests.kt       # E2E-T2-F14-01..05 (5)
│   └── F15VisualAuditNegativeTests.kt    # E2E-T2-F15-01..05 (5)
├── tier3/
│   ├── PairwiseDetectionOverlayTest.kt    # E2E-T3-01..04, E2E-T3-17 (5)
│   ├── PairwiseTimerDeletionTest.kt       # E2E-T3-05, E2E-T3-07..11 (6)
│   ├── PairwisePermissionsSettingsTest.kt # E2E-T3-06, E2E-T3-12..14, E2E-T3-18..20 (7)
│   └── PairwiseComplianceVisualTest.kt    # E2E-T3-15, E2E-T3-16 (2)
└── tier4/
    ├── RealWorldDailyFlowsTest.kt        # E2E-T4-01..03 (3)
    ├── RealWorldLifecycleRecoveryTest.kt # E2E-T4-04..07 (4)
    └── RealWorldReleaseGateTest.kt       # E2E-T4-08..09 (2)
```

### Reusable Harness Component Contracts (`app/src/test/java/com/memento/e2e/harness/`)

1. **`E2eTestHarness.kt`**: JUnit `@Rule` / fixture managing `WorkManagerTestInitHelper`, injecting `FakeE2eClock`, `TestDispatcherProvider`, `FakePermissionChecker`, `SpyMediaScannerBridge`, `SpyHapticPerformer`, delegating `SpyOverlayController`, and optional `FileOperations` failure hook into `MementoApplication.setContainerForTesting(...)` / `open class AppContainer`, registering the MediaStore test `ContentProvider`, and providing:
   - **`SpyOverlayController` (nested inside `E2eTestHarness.kt` to preserve the 8-file `harness/` layout)**: Implements `com.memento.ui.overlay.OverlayController` (`PROJECT.md:151`) as a delegating wrapper around the real `AppContainer.overlayController`. Forwards `showOrUpdate(...)`, `hide()`, and `isVisible` to the delegate (preserving real `WindowManager` / `ShadowWindowManager` behavior whenever `canDrawOverlays == true`) while recording `showOrUpdateInvocations: List<ShowOrUpdateCall>`, `hideCount: Int`, `lastShowOrUpdate: ShowOrUpdateCall?`, and `lastCallbacks: OverlayCallbacks?` (with `invokeLastMarkTemporary()`, `invokeLastExclude()`, `invokeLastDismissKeep()`, and `clearHistory()`) for `F04`/`F05` assertions.
   - **`TestDispatcherProvider` (nested inside `E2eTestHarness.kt`) & Looper Control**: Implements `com.memento.core.dispatchers.DispatcherProvider` (`PROJECT.md:129`) backed by a shared `TestCoroutineScheduler` and `StandardTestDispatcher(scheduler)` for `io`, `default`, and `main` (and `Dispatchers.setMain` / `resetMain`). Exposes `advanceDispatchersAndLooper(deltaMs: Long = 0L)`—advancing `FakeE2eClock.advanceBy(deltaMs)`, `scheduler.advanceTimeBy(deltaMs)` + `scheduler.runCurrent()`, and `ShadowLooper.idleMainLooper(deltaMs, TimeUnit.MILLISECONDS)` + `ShadowLooper.idleMainLooper()`—so `IS_PENDING` coroutine backoff (`> 5_000ms`) and `autoHideDelayMs` delays advance deterministically. `advanceClockAndRunDueWork(deltaMs)` invokes `advanceDispatchersAndLooper(deltaMs)` and drives due `WorkManager` tasks via `TestDriver`.
   - **Failure Injection & Opaque-Box Disk Simulation (`FileOperations`)**: Supports simulating `TRASH` directory/move failures opaque-box via `simulateTrashDirBlocked()` (creating a regular file at `File(context.filesDir, "memento_trash")` so `ensureDir`/move fails naturally on disk) AND/OR an optional delegating `FileOperations` wrapper (`setFailNextTrashOperation(Boolean)`) if exposed on `AppContainer`.
   - **Lifecycle, Notification, Window & Semantics Drivers**: `simulateAppRestart()` (re-creating `AppContainer` while preserving Room `.db`, DataStore `.preferences_pb`, and `filesDir/memento_trash`), `dispatchBootCompleted()`, `postedNotifications()`, `triggerNotificationAction(title)`, `activeOverlayLayoutParams()`, `dispatchOverlayActionOutside()`, `clickPermissionGrantFor(composeRule, cardKeyword)`, and `findToggleNearText(composeRule, labelSubstring)`.
2. **`FakeE2eClock.kt`**: Implements `com.memento.core.time.Clock` with `init(initialEpochMs = 1_700_000_000_000L)`, `nowEpochMs()`, `advanceBy(millis)`, and `setEpochMs(epochMs)`.
3. **`FakePermissionChecker.kt`**: Implements `com.memento.platform.permissions.PermissionChecker` with `grantAll()`, `denyAll()`, `setOverlay(Boolean)`, `setAllFilesAccess(Boolean)`, `setMediaAccess(full: Boolean, partialOnly: Boolean = false)`, `setPostNotifications(Boolean)`, and `setExactAlarms(Boolean)`, synchronized with Robolectric `ShadowApplication` runtime permission state.
4. **`SpyMediaScannerBridge.kt`**: Implements `com.memento.platform.storage.MediaScannerBridge`, recording `scannedPaths` (`path`, `mimeType`, `timestampMs`) and `deletedRows` (`mediaStoreId`, `contentUri`) with `clear()`, `assertScanned(path)`, and `assertRowDeleted(mediaStoreId)`.
5. **`SpyHapticPerformer.kt`**: Implements `com.memento.ui.overlay.HapticPerformer`, recording `dragTickCount`, `completionThudCount`, `dismissTickCount`, `totalEvents`, and ordered `eventLog` (`DRAG_TICK`, `COMPLETION_THUD`, `DISMISS_TICK`).
6. **`ManifestAuditHelper.kt`**: Parses merged `AndroidManifest.xml` unconditionally via `DocumentBuilderFactory` (checking `build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml`, `build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml`, and `app/build/intermediates/...` for both `app/` and repo-root working directories), queries `PackageManager`, and verifies `app-debug.apk` (`build/outputs/apk/debug/app-debug.apk` / `app/build/outputs/apk/debug/app-debug.apk`) via `aapt2` (`dump permissions` & `dump badging`) and ZIP `classes.dex` check whenever present on disk (with `requireApkPresent: Boolean` / release-gate mode enforced after `assembleDebug` in `M5`/`M6`/`E2E-5`). Resolves `aapt2(.exe)` in strict fallback order:
   1. `System.getenv("ANDROID_HOME")`
   2. `System.getenv("ANDROID_SDK_ROOT")`
   3. `local.properties` `sdk.dir` parsed via `java.util.Properties` (checking both `File("local.properties")` for repo-root cwd and `File("../local.properties")` for `app/` Gradle test cwd, properly unescaping `C\:\\...`), selecting `build-tools/36.0.0/aapt2.exe` (or highest installed `build-tools/*/aapt2(.exe)`).
   Exposes `assertZeroNetworkPermissions()`, `assertRequiredPermissionsPresent()`, `assertSdkTargets(minSdk = 33, minTargetSdk = 34)`, `assertReceiversAndServicesExportedRules()`, and `assertApkComplianceIfBuilt(requireApk: Boolean = false)`.
7. **`TempScreenshotFactory.kt`**: Uses `@Rule TemporaryFolder` to create real byte-exact image/video files (`Pictures/Screenshots`, `DCIM/Screenshots`, `DCIM/Camera`, `Download`, `WhatsApp/Media/WhatsApp Images`, `.mp4`, `IS_PENDING=1`, `IS_TRASHED=1`, `0`-byte), inserts matching rows into the test MediaStore `ContentProvider`, and simulates external gallery edits (`simulateExternalGalleryEdit`) and external deletes (`simulateExternalDelete`) + `notifyMediaStoreChange`.
8. **`VisualSnapshotAuditHelper.kt`**: Captures `ComposeView` onto `Bitmap` via `composeView.draw(Canvas(bitmap))` under `@GraphicsMode(NATIVE)` (avoiding `PixelCopy` failures), exposes `captureComposeViewToPng(..., outputDir: File = defaultSnapshotDir)` (defaulting to `app/build/outputs/visual-snapshots/`, plus target `File` overload with automatic parent directory creation for test-scoped `TemporaryFolder` isolation in `E2E-T2-F15-01..03`), writes lossless PNGs, and provides structural non-brittle pixel assertions (`assertNonEmpty`, `assertPillHasDarkCenterContrast`, `assertCyanSpeedStreaksPresent`).

### Test Case Format & Deterministic ID Convention

- **Tier 1 IDs**: `E2E-T1-F<NN>-<CC>` (`F01`..`F15`, case `01`..`06`; e.g., `E2E-T1-F04-01`).
- **Tier 2 IDs**: `E2E-T2-F<NN>-<CC>` (`F01`..`F15`, case `01`..`08`; e.g., `E2E-T2-F05-02`).
- **Tier 3 IDs**: `E2E-T3-<CC>` (`01`..`20`; e.g., `E2E-T3-08`).
- **Tier 4 IDs**: `E2E-T4-<CC>` (`01`..`09`; e.g., `E2E-T4-01`).
- Every test case is specified in `E2E_TEST_CATALOG.md` with exact `Test ID`, `Tier`, `Feature(s)`, `Input / Precondition`, `Opaque-Box Entry Point`, `Exact Expected Pass/Fail Assertion`, and `Target Kotlin File`.

---

## Real-World Application Scenarios (Tier 4)

| # | Scenario ID | Scenario | Features Exercised | Complexity |
|---|---|---|---|---|
| 1 | `E2E-T4-01` | Daily Receipt & Boarding Pass Cleanup (Full Happy Path in Trash Mode + Empty Trash) | `F3, F4, F5, F6, F7, F8, F9, F11, F12, F13` | High (10 features, full lifecycle) |
| 2 | `E2E-T4-02` | Burst Meme Sharing Session With Thumb Tap Fallback + Selective Keep Forever & Extend | `F4, F5, F6, F7, F9, F12, F13` | High (7 features, burst + per-item divergence) |
| 3 | `E2E-T4-03` | Accidental Sensitive Banking Screenshot Slide-Down Exclusion & Burst Boundary Isolation | `F4, F5, F7, F8, F9, F10, F13` | Medium-High (7 features, exclusion + restart) |
| 4 | `E2E-T4-04` | Device Reboot Survival + Overdue Warning-First Grace + Trash Restore & Purge | `F2, F9, F11, F12, F13` | High (5 features, process death + overdue invariant) |
| 5 | `E2E-T4-05` | Gallery Edit/Favorite Non-Cancellation + Permanent Deletion + Storage Stats Audit | `F4, F7, F9, F10, F11, F12, F13, F14` | High (8 features, permanent mode + external edits) |
| 6 | `E2E-T4-06` | Partial Media Access (`READ_MEDIA_VISUAL_USER_SELECTED`) & Missing Overlay Onboarding Recovery | `F3, F8, F13, F14` | Medium-High (4 features, deep-link + resume recovery) |
| 7 | `E2E-T4-07` | Mid-Lifecycle Settings Switch (`Trash -> Permanent`, `Top`, `Dark`, `Haptics Off`) + Notification Quick Actions | `F9, F11, F12, F13, F14` | High (5 features, live setting switch + PendingIntents) |
| 8 | `E2E-T4-08` | Stay-Visible Default Idle vs `ACTION_OUTSIDE` Tap-Outside & Swipe-Left Dismissal | `F4, F5, F7, F8, F14` | Medium (5 features, overlay window lifecycle) |
| 9 | `E2E-T4-09` | Zero-Network Manifest, `Constraints.NONE`, `@GraphicsMode(NATIVE)` PNG Export & Release Gate Audit | `F1, F2, F6, F8, F13, F14, F15` | High (7 features, release compliance + visual audit) |

---

## Coverage Thresholds

| Metric | Required Minimum (`SCOPE.md`) | Specified Count (`TEST_INFRA.md` & `E2E_TEST_CATALOG.md`) | Status |
|---|---|---|---|
| **Tier 1 (Feature Coverage)** | `>= 75` (`>= 5` per feature `F1..F15`) | **77** (`5`–`6` per feature across all 15 features) | ✅ Exceeds minimum |
| **Tier 2 (Boundary, Corner & Negative)** | `>= 75` (`>= 5` per feature `F1..F15`) | **82** (`5`–`8` per feature across all 15 features) | ✅ Exceeds minimum |
| **Tier 3 (Cross-Feature Pairwise)** | `>= 15` (all `F1..F15` covered) | **20** (100% `F1..F15` participation) | ✅ Exceeds minimum |
| **Tier 4 (Real-World Scenarios)** | `>= 8` | **9** | ✅ Exceeds minimum |
| **Total E2E Test Cases** | **`>= 173`** | **`188`** (`77 + 82 + 20 + 9`) | ✅ Exceeds minimum (+15) |
| **Banned Internal Coupling Imports** | `0` | `0` (enforced by Negative Coupling List & `E2E-T2-F15-05`) | ✅ Enforced |
