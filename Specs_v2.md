# Habits Tracker: Specifications

**Status:** v0.2, adds the agreed tech stack and lowers the minimum Android version
**Platform:** Android, phone only
**Android versions:** minSdk 29 (Android 10+), targetSdk 35
**Distribution:** personal use only (no Google Play requirements)
**Language:** English only

## 1. Overview
Habits Tracker lets a user define habits, record completions, get reminders, and see streaks and stats. It runs fully offline. All data stays on the device, with no account, server or cloud sync.

## 2. Scope
**In scope (all MUST for v1):** habit creation and management, frequency, reminders, completion tracking, streaks with grace, stats and heatmap, archive/delete, theme, manual export/import.

**Out of scope:** cloud sync, accounts, tablet/foldable/wearable layouts, social features, other languages, Android below 10, database encryption.

## 3. Functional requirements

### FR-1 Habit creation and editing
- A habit has a name, a frequency, an icon, a color, a start date, an optional reminder time, and a grace limit.
- The start date defaults to today. The user can move it earlier but not later than today.
- Fields can be edited later. A changed frequency rule applies to the whole history.

### FR-2 Frequency
- Options: **daily, weekly, monthly**. The target is exactly **one completion per period**.
- A period is a calendar day, a calendar week (**Monday to Sunday**), or a calendar month.

### FR-3 Completion tracking
- The user can mark a habit done for any date from the start date up to today. Future dates are not allowed.
- For weekly and monthly habits, the user picks the day the habit was done on.
- Only one completion is allowed per period. A second attempt in the same period is **blocked**, and the user must un-mark the existing one first.
- The user can edit or un-mark any past completion.

### FR-4 Grace
- Each habit has a **lifetime grace budget**. The default is **3**. The user can set any whole number from **1 to 99**.
- When a period ends with no completion, grace is used **automatically** and that period counts as completed.
- Once the budget is used up, the next missed period breaks the streak.
- Grace is **computed by replaying history**, not stored as a counter. Marking a past missed period as done gives the grace back automatically. Changing the grace limit recalculates everything.
- The current, unfinished period is never "missed" until it ends.

### FR-5 Streaks
- Each habit shows its **current streak** and **best streak**, counted in consecutive periods (days, weeks or months).
- A completed period and a grace-covered period each add +1. A missed period with no grace left resets the streak to 0.

### FR-6 Reminders
- Each habit has at most **one optional reminder time**, delivered as a **local notification**. No server is involved.
- The reminder fires **each day at that time until the period's target is met**, then stays silent for the rest of that week or month. It does not fire if the habit is already done today.
- The notification has a **"Mark done"** action that completes the habit without opening the app.
- Reminders use **inexact alarms** (`AlarmManager`) and may arrive a few minutes late. No exact-alarm permission is needed.
- A boot receiver reschedules reminders after reboot. Reminders also survive app restart and time-zone or daylight-saving changes.
- **Notification permission:** on Android 13+ the app asks for it at runtime. On Android 10-12 notifications are on by default, so there is nothing to ask. If it is denied, the app still works and shows a visible hint that reminders are off.

### FR-7 Stats (per habit)
- **Completion rate** = (completed periods + grace-covered periods) / periods that have fully ended since the start date. The current period is excluded until it ends.
- Current streak and best streak.
- **Calendar heatmap** from the habit's start date to today, built in Jetpack Compose with no chart library. Completed days have one color, and grace-covered periods have a distinct shade.

### FR-8 Archive and delete
- Archiving hides the habit from the main list, stops its reminders, keeps its history, and can be undone.
- **Permanent delete** is available after a confirmation and removes the habit and its history.

### FR-9 Theme
- Choices: **System, Light, Dark**. The default is System. The choice is saved in **SharedPreferences**.

### FR-10 Export / import
- **Export** writes all habits and history to a **JSON** file in a location the user picks. The file includes a `version` field.
- **Import** reads that JSON file and **replaces all current data** after a clear warning and confirmation. Reminders are rescheduled afterward.
- The app uses Android's system file picker, so no storage permission is needed.
- Invalid or incompatible files are rejected with a clear message, and current data is left untouched.
- JSON is read and written with Android's built-in `org.json`, so no extra library is needed.
- The exported file is **plain text and not encrypted**, since the database is not encrypted either. The export screen says so.

## 4. Non-functional requirements
| ID | Requirement |
|----|-------------|
| NFR-1 | Fully offline. No INTERNET permission. |
| NFR-2 | Local-only data. No cloud sync, analytics or telemetry. Android Auto Backup is disabled so nothing is copied to Google Drive. |
| NFR-3 | minSdk 29 (Android 10+), targetSdk 35, phone only. |
| NFR-4 | Reminders fire within a few minutes of the chosen time. |
| NFR-5 | Day, week and month boundaries use the phone's local time zone. |
| NFR-6 | Backup disabled: `allowBackup=false`, with both the backup rules (Android 10-11) and the data-extraction rules (Android 12+) set to exclude everything. |

## 5. Tech stack
| Area | Choice |
|------|--------|
| Language | Kotlin 1.9.22 |
| UI | Jetpack Compose (BOM 2024.02.00), Material 3 with extended icons (also used for the habit icon picker) |
| Navigation | Navigation Compose 2.7.7 |
| Architecture | MVVM with `lifecycle-viewmodel-ktx` 2.7.0, Kotlin Coroutines 1.7.3 |
| Dependency wiring | Manual, no Hilt. One small class creates the database and repositories once and gives them to ViewModels through a factory. |
| Database | Room 2.6.1 (no encryption) |
| Settings | SharedPreferences |
| JSON | Android's built-in `org.json` |
| Reminders | `AlarmManager` (inexact), boot receiver, `NotificationManager` (platform APIs, not libraries) |
| Heatmap | Custom Compose (no chart library) |
| Build | Gradle with Kotlin DSL, KSP 1.9.22-1.0.17 (for Room) |
| Release | Signing via `keystore.properties` or environment variables |
| Testing | JUnit 4, MockK 1.13.9, kotlinx-coroutines-test (same version as Coroutines, 1.7.3). Tests cover the streak/grace engine and ViewModels. No Espresso, no UI tests, no DB tests. |

**Removed from the earlier project's stack:** SQLCipher, Espresso, Room Testing. **Not added:** Vico, Hilt, DataStore.

## 6. Technical risks
- **Reminder delays:** battery optimization and some phone brands can delay or kill reminders. Inexact alarms in deep Doze can be later than "a few minutes" on some devices. This is the main risk to NFR-4.
- **Different Android versions:** minSdk 29 means notification and alarm behavior differs between Android 10 and 16. Test reminders on at least one older and one newer version.
- **No encryption:** the database and the export file are readable if someone gets the files.
- **Data loss:** data is lost on uninstall or phone change unless the user exports a backup. The app should say so.
- **Old library versions:** the pinned versions are from early 2024. They worked in the earlier project. Upgrading later is possible but is not part of v1.
- Replaying history for streaks and grace is fine at personal-app scale.
