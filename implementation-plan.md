# Implementation Plan: Habits Tracker

> **Source of truth:** `Specs_v3.md`.
> Tasks are ordered so that the most important and most independent work comes first. Each task lists what it depends on, so a task can start as soon as its dependencies are done.

## How we work (read first)

- **The app is built only on GitHub Actions.** The loop is: write code, push, CI compiles and runs unit tests, download the APK from the run, install it on the physical phone. There is no local build and no emulator.
- Every push must keep CI green. A compile error costs a full CI round trip, so tasks are small and each one should be pushed on its own.
- **Verify column:** `CI` means the build and unit tests pass in GitHub Actions. `Phone` means the installed APK is checked by hand on your phone.
- You handle git (commit, push, secrets). Tasks marked **USER** are things only you can do.
- Package name is `com.personal.habitstracker` (confirmed).

| Mark | Meaning |
|------|---------|
| `[ ]` | Not started |
| `[~]` | In progress |
| `[x]` | Complete |

## Locked build configuration

| Item | Value |
|------|-------|
| Android Gradle Plugin | 8.3.2 |
| Gradle | 8.6 (the wrapper JAR is regenerated in CI) |
| JDK | 17 (Temurin) |
| Kotlin | 1.9.22, KSP 1.9.22-1.0.17 |
| Compose compiler extension | 1.5.10 (the version that pairs with Kotlin 1.9.22) |
| compileSdk / targetSdk / minSdk | 35 / 35 / 29 |
| Compose BOM | 2024.02.00 (Material 3 and extended icons come from it) |
| Other libraries | core-ktx 1.12.0, lifecycle-runtime-ktx / viewmodel-ktx / viewmodel-compose 2.7.0, activity-compose 1.8.2, navigation-compose 2.7.7, coroutines-android 1.7.3, room-runtime / room-ktx / room-compiler (KSP) 2.6.1 |
| Unit tests | JUnit 4.13.2, MockK 1.13.9, kotlinx-coroutines-test 1.7.3 |
| Deliberately not used | SQLCipher, Hilt, DataStore, Vico, Espresso, Room testing, instrumented-test dependencies |

## Milestones (each ends with a CI-built APK you can install)

| Milestone | After phase | What you can do on the phone |
|-----------|-------------|------------------------------|
| M0 | 0 | Install a signed empty app. Proves the CI pipeline. |
| M1 | 1 | Nothing new on the phone. The streak/grace engine is proven by unit tests in CI. |
| M2 | 3 | App opens with navigation and a theme. |
| M3 | 4 | Create habits, mark them done, see streaks. **The app is usable.** |
| M4 | 6 | Stats, heatmap, history editing, archive and delete. |
| M5 | 7 | Reminders work with the "Mark done" button. |
| M6 | 8 | Theme setting and export/import. |
| M7 | 9 | Polished v1.0. |

---

## Phase 0: Project skeleton and CI

> Everything depends on this. Do it first and prove it with a green build and an installed APK.

| # | Status | Task | Depends on | Verify |
|---|--------|------|-----------|--------|
| 0.1 | [x] | Create the Gradle setup: `settings.gradle.kts` (`rootProject.name = "HabitsTracker"`, `include(":app")`), root `build.gradle.kts` with the locked plugin versions, `gradle.properties` (`org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8`, `org.gradle.parallel=true`, `android.useAndroidX=true`, `android.enableJetifier=false`, `kotlin.code.style=official`), `gradle/wrapper/gradle-wrapper.properties` (Gradle 8.6), `gradlew` and `gradlew.bat`, `.gitignore` (APK and AAB files, `build/`, `.gradle/`, `local.properties`, `keystore.properties`, `*.jks`, `*.keystore`, `.idea/`, `*.iml`, `.DS_Store`) | none | CI |
| 0.2 | [x] | Create `app/build.gradle.kts`: namespace and `applicationId = com.personal.habitstracker`, the SDK levels above, Compose enabled, the release signing block (reads `storeFile`, `storePassword`, `keyAlias` and `keyPassword` from `keystore.properties`, or from the environment variables `RELEASE_KEYSTORE_PATH`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD`; the signing config is applied only when all four values are present and the keystore file exists), a release build type that is not debuggable and not minified, Java and Kotlin target 1.8, the dependency list above, and an empty `proguard-rules.pro` so the proguard reference resolves | 0.1 | CI |
| 0.3 | [x] | Create `AndroidManifest.xml`: `allowBackup="false"`, `fullBackupContent` and `dataExtractionRules` pointing to two XML files that exclude everything (root, file, database, shared preferences and external storage) from cloud backup and device transfer (NFR-2, NFR-6), activity locked to portrait (NFR-7), **no INTERNET permission** (NFR-1) | 0.2 | CI |
| 0.4 | [x] | Minimal app: `HabitsTrackerApp` (Application), `MainActivity` showing a placeholder Compose screen, `strings.xml`, `themes.xml`, simple default adaptive launcher icon (NFR-9) | 0.3 | CI |
| 0.5 | [x] | Create `.github/workflows/build.yml`, triggered on every push and pull request. Job `build`: JDK 17 (Temurin), setup-gradle with Gradle 8.6, regenerate the wrapper JAR with `gradle wrapper --gradle-version 8.6`, make `gradlew` executable, decode the keystore secret to a temporary file and set `RELEASE_KEYSTORE_PATH` (if the secrets are missing, warn and build an unsigned release APK), `./gradlew assembleRelease --no-daemon`, upload the APK as `app-release-apk` (or `app-release-unsigned-apk`) with 7-day retention, also `./gradlew assembleDebug` uploaded as `app-debug-apk` (default debug key, see Risks), and always delete the decoded keystore at the end. Job `test`: same setup, then `./gradlew test --no-daemon`, and upload the unit test report as an artifact when tests fail so failures are readable without a local build | 0.1–0.4 | CI |
| 0.6 | [ ] | **USER:** create a release keystore once and add four repository secrets: `RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`. Keep the keystore file safe and **always sign with the same one** (see Risks) | 0.5 | n/a |
| 0.7 | [ ] | Push, confirm both CI jobs are green, download `app-release-apk`, install it on the phone and confirm it opens. **Milestone M0** | 0.6 | CI + Phone |

---

## Phase 1: Streak and grace engine (pure Kotlin)

> The riskiest logic and the most independent code: no Android classes, only `java.time`. It is fully proven by unit tests in CI before any screen exists. The engine takes `today` as a parameter and never reads the system clock, so tests are deterministic.

| # | Status | Task | Depends on | Verify |
|---|--------|------|-----------|--------|
| 1.1 | [x] | Domain models in `domain/`: `Frequency` (DAILY, WEEKLY, MONTHLY), `Habit` (name, frequency, icon key, color key, start date, optional reminder time, grace limit, archived flag), `Completion` (habit id, date), `ArchiveInterval` (from, optional to) | 0.4 | CI |
| 1.2 | [x] | `PeriodCalculator`: the period containing a date for each frequency (calendar day, Monday-to-Sunday week, calendar month); list all periods from the one containing the start date up to the current one. The first period is a full period (FR-2) | 1.1 | CI |
| 1.3 | [x] | Skipped-period rule: a period that overlaps an archive interval and has no completion is skipped; with a completion it counts as completed (FR-8) | 1.2 | CI |
| 1.4 | [x] | `StreakEngine`: replay history and produce a status per period (completed, grace-covered, missed, skipped, open), grace used and left, current streak, best streak and completion rate. Rules: grace is spent on misses in chronological order including misses before the first completion; a grace period adds +1; a miss with no grace left resets to 0; the open period adds +1 only if already done and never resets the streak; a period with one or more completions counts as complete; skipped periods neither add nor break; completion rate excludes skipped and open periods and returns "no value" when no period has ended (FR-4, FR-5, FR-7) | 1.2, 1.3 | CI |
| 1.5 | [x] | `HabitRules` validators: name (required, trimmed, up to 50 characters); grace limit 1–99; can-mark-date (start date to today, one per period); start-date change (not later than today, not later than the earliest completion); icon and color keys | 1.1, 1.2 | CI |
| 1.6 | [x] | Unit tests for 1.2–1.5. Cover at least: daily with no misses; misses covered by grace; grace exhausted then reset; leading misses using grace; abandoned habit growing by grace then resetting; current period open (done and not done); weekly with Monday start and week crossing a month and a year end; monthly with 28, 30, 31 days and a leap February; first partial period; frequency change leaving several completions in one period; archive pause with and without a completion in an overlapping period; grace given back after back-filling a missed period; lowering the grace limit; best streak; completion rate with no ended period; blocked second mark in a period | 1.4, 1.5 | CI |

---

## Phase 2: Data layer

> Depends on the domain models only, so it can run in parallel with Phase 1. There are no database tests (per the spec). Room checks its SQL queries at compile time, and everything else is checked on the phone.

| # | Status | Task | Depends on | Verify |
|---|--------|------|-----------|--------|
| 2.1 | [x] | Room entities: `HabitEntity`, `CompletionEntity` (unique on habit id + date, foreign key with cascade delete), `ArchiveIntervalEntity` (foreign key with cascade delete). Dates are stored as date-only values (epoch day), per FR-3 | 1.1 | CI |
| 2.2 | [x] | `Converters` for enums, `LocalTime` and any date type used | 2.1 | CI |
| 2.3 | [x] | DAOs: habits (active list, archived list, by id), completions (by habit, insert, delete by habit + date, earliest date for a habit), archive intervals (insert, close the open one), and one transaction that wipes and reloads everything for import | 2.1, 2.2 | CI |
| 2.4 | [x] | `HabitsDatabase`, schema version 1, **schema export on, no `fallbackToDestructiveMigration`** (a wiped database would mean lost streaks, so future schema changes need real migrations) | 2.3 | CI |
| 2.5 | [x] | `HabitRepository` interface and implementation: habit CRUD, mark and un-mark a completion, archive and restore (writes the intervals), delete, and a function that returns habits with their completions and intervals for the engine; entity-to-domain mapping | 2.4, 1.1 | CI |

---

## Phase 3: App shell

> Manual wiring, no Hilt. Theme, navigation and shared components come before any screen.

| # | Status | Task | Depends on | Verify |
|---|--------|------|-----------|--------|
| 3.1 | [x] | `AppContainer` (creates the database and repository once), `HabitsTrackerApp` holds it, and a ViewModel factory that hands dependencies to ViewModels | 2.5 | CI + Phone |
| 3.2 | [x] | Theme: fixed light and dark palettes, typography, `HabitsTrackerTheme`; a `ThemePreference` class on SharedPreferences (System, Light, Dark, default System) applied at the top of the app (FR-9) | 0.4 | CI + Phone |
| 3.3 | [x] | Navigation: route definitions (Home, HabitDetail(id), AddHabit, EditHabit(id), Settings, ArchivedHabits) and the nav graph with placeholder screens | 3.2 | CI + Phone |
| 3.4 | [x] | Shared components: empty state, confirm dialog, color palette (about 12 colors), icon registry (about 40 curated Material extended icons keyed by name), icon picker, color picker, frequency selector, time picker field, date picker field. **Milestone M2** | 3.2 | CI + Phone |

---

## Phase 4: Core habit screens (first usable app)

| # | Status | Task | Depends on | Verify |
|---|--------|------|-----------|--------|
| 4.1 | [x] | Add/Edit habit screen and ViewModel: all FR-1 fields, validation messages from `HabitRules`, start date picker with the "not later than the earliest completion" rule, a warning when the new grace limit is lower than the grace already used, frequency change applied to the whole history | 3.4, 1.5, 1.4 | CI + Phone |
| 4.2 | [x] | Mark-done use case used by every screen: toggle for the current period, un-mark the period's completion whatever its day, block a second mark in the same period with a message (FR-3) | 2.5, 1.5 | CI |
| 4.3 | [x] | Home screen and ViewModel: habit list in creation order, a card per habit with check button, current streak and today's status, tapping the card body opens the detail screen, Undo snackbar after a toggle, empty state with "Add habit" prompt. The ViewModel combines repository data with the engine and refreshes when the date changes (on resume and across midnight) | 4.1, 4.2, 1.4 | CI + Phone |
| 4.4 | [x] | ViewModel unit tests (home and add/edit) with fake repositories, MockK and coroutines-test. **Milestone M3** | 4.3 | CI |

---

## Phase 5: Habit detail, stats and heatmap

| # | Status | Task | Depends on | Verify |
|---|--------|------|-----------|--------|
| 5.1 | [x] | Detail screen and ViewModel: habit header, current streak, best streak, completion rate ("—" when none), "Grace left: X of Y" | 4.3, 1.4 | CI + Phone |
| 5.2 | [x] | Heatmap composable (custom Compose, no chart library): month-by-month grid from the start date to today; completed days in the habit's color; grace-covered periods as a lighter shade over every day of the period; missed days empty; today ringed; days before the start and skipped periods dimmed | 5.1 | CI + Phone |
| 5.3 | [x] | Heatmap history editing: tapping a day toggles that date's completion; in a period that already has a completion, tapping another day is blocked with a message; dates outside start-to-today are not tappable | 5.2, 4.2 | CI + Phone |
| 5.4 | [x] | ViewModel unit tests for the detail screen | 5.1 | CI |

---

## Phase 6: Archive and delete

| # | Status | Task | Depends on | Verify |
|---|--------|------|-----------|--------|
| 6.1 | [x] | Archive and restore use cases: archive opens an interval and hides the habit; restore closes it. The engine already treats archived time as skipped (1.3) | 2.5, 1.3 | CI |
| 6.2 | [x] | Detail screen menu: edit, archive and delete; permanent delete with a confirmation dialog | 5.1, 6.1 | CI + Phone |
| 6.3 | [x] | Archived-habits screen (under Settings): list, restore, delete with confirmation; archived habits are read-only, so no marking or editing. **Milestone M4** | 6.1, 3.3 | CI + Phone |

---

## Phase 7: Reminders

> The most platform-sensitive feature, so it comes after the screens and is tested on your phone. Reminder code is split into small pure functions so the decision logic can be unit tested.

| # | Status | Task | Depends on | Verify |
|---|--------|------|-----------|--------|
| 7.1 | [x] | Notification channel "Habit reminders" (default importance) created in `HabitsTrackerApp.onCreate`; monochrome vector icon for the small icon | 3.1 | CI + Phone |
| 7.2 | [x] | Pure functions: next trigger time for a reminder time in the system zone (safe across daylight-saving changes), and the should-fire decision (skip if the period's target is met, if the habit is archived or deleted, or if it has no reminder). Unit tests | 1.2, 1.4 | CI |
| 7.3 | [x] | `ReminderScheduler` on `AlarmManager` with inexact alarms (`setAndAllowWhileIdle`): one `PendingIntent` per habit (immutable flag), schedule, reschedule and cancel | 7.2 | CI + Phone |
| 7.4 | [x] | `ReminderReceiver`: on fire, run the should-fire decision, post the notification (title is the habit name, a short line by frequency, tap opens that habit's detail screen, "Mark done" action), then schedule the next day. Database work runs through `goAsync()` | 7.3, 2.5 | CI + Phone |
| 7.5 | [x] | `MarkDoneReceiver` for the notification action: marks today through the mark-done use case, does nothing if already done, and dismisses the notification | 7.4, 4.2 | CI + Phone |
| 7.6 | [x] | `BootReceiver`, plus time-zone and time-change receivers, rescheduling all reminders. Declare `android:exported` explicitly on every receiver (required when targeting 31+). Behavior after reboot and after changing the time zone must be checked on the phone | 7.3 | CI + Phone |
| 7.7 | [x] | Permissions: declare `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED`; on Android 13+ ask for notification permission when the user first sets a reminder; show a visible hint when notifications are off. No prompt on Android 10–12 | 7.1 | Phone |
| 7.8 | [x] | Wire the scheduler into create, edit (time or frequency change), archive, restore, delete and import; clear a habit's pending notification when it is marked done inside the app | 7.3, 4.1, 6.1 | Phone |
| 7.9 | [ ] | Phone test pass for reminders: fires within a few minutes, silent after the period is done, "Mark done" works with the app closed, survives reboot, survives time-zone change, and still fires with battery saver on. **Milestone M5** | 7.1–7.8 | Phone |

---

## Phase 8: Settings and export/import

| # | Status | Task | Depends on | Verify |
|---|--------|------|-----------|--------|
| 8.1 | [x] | Settings screen: theme choice (System, Light, Dark) saved immediately, links to export/import and the archived-habits list | 3.2, 6.3 | CI + Phone |
| 8.2 | [x] | JSON serializer and parser using Android's built-in `org.json`, with a `version` field, ISO-8601 dates, habits with their archive intervals, reminder time and grace limit, and all completions. The theme is not included. Reject a newer file version and any invalid file before changing data | 2.5 | CI |
| 8.3 | [x] | Export: system file picker (`CreateDocument`), default name `habits-tracker-backup-YYYY-MM-DD.json`, with a note on the screen that the file is not encrypted | 8.2, 8.1 | CI + Phone |
| 8.4 | [x] | Import: system file picker (`OpenDocument`), validate the whole file first, show a replace-all warning, replace everything in a single transaction, then reschedule all reminders. Any failure leaves current data untouched. **Milestone M6** | 8.2, 2.3, 7.3 | CI + Phone |

---

## Phase 9: Polish, hardening and release

| # | Status | Task | Depends on | Verify |
|---|--------|------|-----------|--------|
| 9.1 | [x] | Accessibility pass (NFR-8): content descriptions on icons and check buttons, text works at large font sizes, readable contrast in light and dark | Phase 4–8 | Phone |
| 9.2 | [x] | Edge-to-edge check: targetSdk 35 enforces it on Android 15+, so all screens must handle system bar insets (Scaffold padding) | Phase 4–8 | Phone |
| 9.3 | [ ] | Day-rollover and time-zone check: leave the app open across midnight, change the phone's time zone, and confirm streaks, "today" and reminders stay correct | Phase 4–7 | Phone |
| 9.4 | [x] | Input and error states: validation messages, blocked-action messages, failed import message, "reminders off" hint | Phase 4–8 | Phone |
| 9.5 | [x] | Release hardening: `versionCode` and `versionName`, confirm release signing in CI, confirm the manifest has no INTERNET permission and backup is off | 0.6 | CI |
| 9.6 | [ ] | Full manual test pass on the phone against every FR and NFR in the coverage table below. **Milestone M7 (v1.0)** | 9.1–9.5 | Phone |

---

## Spec coverage

| Spec item | Covered by tasks |
|-----------|------------------|
| FR-1 Habit creation and editing | 1.5, 4.1 |
| FR-2 Frequency | 1.2, 1.4 |
| FR-3 Completion tracking | 1.5, 4.2, 4.3, 5.3 |
| FR-4 Grace | 1.4, 4.1, 5.1 |
| FR-5 Streaks | 1.4, 4.3, 5.1 |
| FR-6 Reminders | 7.1–7.9 |
| FR-7 Stats and heatmap | 1.4, 5.1, 5.2, 5.3 |
| FR-8 Archive and delete | 1.3, 6.1–6.3 |
| FR-9 Theme | 3.2, 8.1 |
| FR-10 Export / import | 8.2–8.4 |
| NFR-1 Offline, no INTERNET | 0.3, 9.5 |
| NFR-2, NFR-6 Local-only, backup off | 0.3, 9.5 |
| NFR-3 minSdk 29, targetSdk 35 | 0.2 |
| NFR-4 Reminder timing | 7.3, 7.9 |
| NFR-5 Local time zone | 1.2, 7.2, 9.3 |
| NFR-7 Portrait only | 0.3 |
| NFR-8 Accessibility | 9.1 |
| NFR-9 Default launcher icon | 0.4 |

## Risks to plan around

- **CI-only feedback.** There is no local build, so compile errors only appear after a push. Keep pushes small, and treat a red CI run as the normal way to find mistakes.
- **Signing key consistency.** The data lives only on the phone. An APK signed with a different key than the installed one cannot update it, and installing it means uninstalling first, which erases all habits. Use the same release keystore for every build, and keep a backup copy of it. Use the app's export feature before any reinstall.
- **Unsigned APKs cannot be installed.** If the four signing secrets are missing, the workflow produces an unsigned APK. Finish task 0.6 before relying on any APK.
- **Debug APK signing.** GitHub's runners start empty every run, so each debug APK is signed with a freshly generated debug key. Installing it over any other build then requires uninstalling first, which erases the habits. Treat debug APKs as throwaway, and install only the release APK when your data matters.
- **Reminders on real phones.** Battery optimization and brand-specific task killers can delay or drop reminders. Task 7.9 tests this on your phone.
- **AGP 8.3.2 with compileSdk 35.** If CI prints a warning that this AGP version has not been tested with compileSdk 35, it is a warning and not an error. It can be silenced with `android.suppressUnsupportedCompileSdk=35` in `gradle.properties` if it gets noisy.

## Decisions made
- Package name `com.personal.habitstracker` is confirmed.
- CI builds and uploads a debug APK in addition to the release APK.
- No tests for the JSON export/import format. Test scope stays at the engine, the reminder decision functions and the ViewModels.
- Debug APK signing is left at the default debug key (no decision was made to change it). See Risks.

## Open items
None.
