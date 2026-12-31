# Habits Tracker: Specifications

**Status:** v0.3, requirements closed (all gaps found in the v0.2 review are decided)
**Platform:** Android, phone only
**Android versions:** minSdk 29 (Android 10+), targetSdk 35
**Distribution:** personal use only (no Google Play requirements)
**Language:** English only

## 1. Overview
Habits Tracker lets a user define habits, record completions, get reminders, and see streaks and stats. It runs fully offline. All data stays on the device, with no account, server or cloud sync.

## 2. Scope
**In scope (all MUST for v1):** habit creation and management, frequency, reminders, completion tracking, streaks with grace, stats and heatmap, archive/delete, theme, manual export/import.

**Out of scope:** cloud sync, accounts, tablet/foldable/wearable layouts, social features and sharing, other languages, Android below 10, database encryption, home-screen widgets, reminder snooze, habit notes or categories, multiple reminders per habit, manual reordering of habits, onboarding or sample data, an overall dashboard across habits, Material You dynamic color.

## 3. Functional requirements

### FR-1 Habit creation and editing
- A habit has a name, a frequency, an icon, a color, a start date, an optional reminder time, and a grace limit.
- **Name:** required, trimmed, up to 50 characters. Duplicate names are allowed.
- **Icon and color:** chosen from a curated set of about 40 Material extended icons and about 12 colors. A default of each is pre-selected.
- **Start date:** defaults to today. It can be moved earlier. It can be moved later only as far as the earliest existing completion. To go past that, the user must first un-mark those completions.
- **Editing:** all fields can be edited. A changed frequency rule applies to the whole history. After a frequency change, a period counts as complete if it has at least one completion. The "one per period" block (FR-3) applies only to new marks.
- **Lowering the grace limit** below the amount already used is allowed. The edit screen warns that past streaks may change.

### FR-2 Frequency
- Options: **daily, weekly, monthly**. The target is exactly **one completion per period**.
- A period is a calendar day, a calendar week (**Monday to Sunday**), or a calendar month.
- The period that contains the start date is a **full period**. The user can complete it on any day from the start date to the end of that period.

### FR-3 Completion tracking
- A completion is stored as a **date only**, with no time of day.
- The user can mark a habit done for any date from the start date up to today. Future dates are not allowed.
- For weekly and monthly habits, the user picks the day the habit was done on.
- Only one completion is allowed per period. A second attempt in the same period is **blocked** with a message, and the user must un-mark the existing one first.
- The user can edit or un-mark any past completion.
- **Home list:** the check button toggles the habit for the current period, with an Undo message. For a daily habit it marks or un-marks today. For a weekly or monthly habit that is already done in the current period, tapping it un-marks that period's completion, whatever day it was on. Choosing another date is only possible on the habit detail screen.
- **Detail screen:** tapping a heatmap day toggles that date's completion. In a period that already has a completion, tapping a different day is blocked with a message.
- If the device's date moves back so that a saved completion lies in the future, the completion is left as is.

### FR-4 Grace
- Each habit has a **lifetime grace budget**. The default is **3**. The user can set any whole number from **1 to 99**.
- When a period ends with no completion, grace is used **automatically** and that period counts as completed.
- Grace covers missed periods in chronological order, **including misses before the first completion**. There is no special rule for them.
- Once the budget is used up, the next missed period breaks the streak.
- Grace is **computed by replaying history**, not stored as a counter. Marking a past missed period as done gives the grace back automatically. Changing the grace limit recalculates everything.
- The current, unfinished period is never "missed" until it ends.
- The habit detail screen shows **"Grace left: X of Y"**. There is no notification when grace is used.

### FR-5 Streaks
- Each habit shows its **current streak** and **best streak**, counted in consecutive periods (days, weeks or months).
- **Current streak:** the count of consecutive completed or grace-covered periods ending at the latest ended period, **plus 1 if the current period is already done**. It never drops to 0 while the current period is still open.
- A completed period and a grace-covered period each add +1. A missed period with no grace left resets the streak to 0.
- Skipped periods (see FR-8) neither add to the streak nor break it.
- **Best streak** is the highest streak ever reached, under the same rules.

### FR-6 Reminders
- Each habit has at most **one optional reminder time**, delivered as a **local notification**. No server is involved.
- The reminder fires **each day at that time until the period's target is met**, then stays silent for the rest of that week or month. It does not fire if the habit is already done today.
- **Content:** the title is the habit name, with one short line below it that depends on the frequency. The small icon is the app icon. Tapping the notification opens that habit's detail screen.
- The notification has a **"Mark done"** action that completes the habit (today) without opening the app.
- Habits with the same reminder time get **separate notifications**.
- Marking a habit done inside the app **clears** its pending notification.
- If the phone was off at the reminder time, that reminder is **skipped until the next day**.
- There is one notification channel, "Habit reminders", at default importance. The user can adjust it in system settings. There is no snooze.
- Reminders use **inexact alarms** (`AlarmManager`) and may arrive a few minutes late. No exact-alarm permission is needed.
- A boot receiver reschedules reminders after reboot. Reminders also survive app restart and time-zone or daylight-saving changes.
- **Notification permission:** on Android 13+ the app asks for it at runtime. On Android 10-12 notifications are on by default, so there is nothing to ask. If it is denied, the app still works and shows a visible hint that reminders are off.

### FR-7 Stats (per habit)
- **Completion rate** = (completed periods + grace-covered periods) / periods that have fully ended since the start date, excluding skipped periods. The current period is excluded until it ends. With no ended period yet, it shows "—".
- Current streak and best streak.
- **Calendar heatmap** from the habit's start date to today, built in Jetpack Compose with no chart library. It is a month-by-month calendar grid:
  - completed days use the habit's color
  - a grace-covered period uses a lighter shade of that color, over every day of that week or month
  - missed days are empty
  - today has a ring
  - days before the start date, and skipped periods, are dimmed
- Each home-list card shows the **current streak**. All other stats are on the detail screen. There is no overall dashboard across habits.

### FR-8 Archive and delete
- Archiving hides the habit from the main list, stops its reminders, and keeps its history. Archived habits are listed under Settings, are read-only until restored, and can be restored.
- Archiving **pauses** the habit. Periods in the archived time are **skipped**: they are neither completed nor missed, use no grace, and are left out of the completion rate. The app stores each archived interval.
- A period that overlaps an archived interval and has **no completion** is skipped. If it has a completion, it counts as completed.
- **Permanent delete** is available after a confirmation, from the habit detail screen menu and from the archived list. It removes the habit and its history.

### FR-9 Theme
- Choices: **System, Light, Dark**. The default is System. The choice is saved in **SharedPreferences**.
- The app uses a **fixed app palette**, so it looks the same on Android 10 to 16.

### FR-10 Export / import
- **Export** writes all habits and completions to a **JSON** file in a location the user picks. Habits include their archived intervals, reminder time and grace limit. The theme setting is not included. The file includes a `version` field. The default file name is `habits-tracker-backup-YYYY-MM-DD.json`.
- **Import** reads that JSON file and **replaces all current data** after a clear warning and confirmation. Reminders are rescheduled afterward.
- A file from a newer app version than the installed one is rejected. Invalid or incompatible files are rejected with a clear message, and current data is left untouched.
- The app uses Android's system file picker, so no storage permission is needed.
- JSON is read and written with Android's built-in `org.json`, so no extra library is needed.
- The exported file is **plain text and not encrypted**, since the database is not encrypted either. The export screen says so.

## 4. Screens
- **Home:** the habit list showing today's status, with a quick mark-done. Each card has a **check button** that toggles done (FR-3) and shows the current streak. Tapping the rest of the card opens the habit detail screen. Habits are ordered by creation date, and archived habits are hidden. On first launch with no habits, it shows an empty screen with an "Add habit" prompt.
- **Habit detail:** stats, the heatmap, and completion editing. The menu has edit, archive and delete.
- **Add/Edit habit:** the form from FR-1.
- **Settings:** theme, export/import, and the archived-habits list.

## 5. Non-functional requirements
| ID | Requirement |
|----|-------------|
| NFR-1 | Fully offline. No INTERNET permission. |
| NFR-2 | Local-only data. No cloud sync, analytics or telemetry. Android Auto Backup is disabled so nothing is copied to Google Drive. |
| NFR-3 | minSdk 29 (Android 10+), targetSdk 35, phone only. |
| NFR-4 | Reminders fire within a few minutes of the chosen time. |
| NFR-5 | Day, week and month boundaries use the phone's local time zone. |
| NFR-6 | Backup disabled: `allowBackup=false`, with both the backup rules (Android 10-11) and the data-extraction rules (Android 12+) set to exclude everything. |
| NFR-7 | Portrait orientation only. |
| NFR-8 | Basic accessibility: screen-reader labels, font scaling, readable contrast. There is no formal audit. |
| NFR-9 | The launcher icon is a simple default. |

## 6. Tech stack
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

## 7. Technical risks
- **Reminder delays:** battery optimization and some phone brands can delay or kill reminders. Inexact alarms in deep Doze can be later than "a few minutes" on some devices. This is the main risk to NFR-4.
- **Different Android versions:** minSdk 29 means notification and alarm behavior differs between Android 10 and 16. Test reminders on at least one older and one newer version.
- **No encryption:** the database and the export file are readable if someone gets the files.
- **Data loss:** data is lost on uninstall or phone change unless the user exports a backup. The app should say so.
- **Old library versions:** the pinned versions are from early 2024. They worked in the earlier project. Upgrading later is possible but is not part of v1.
- **Grace edge cases (accepted):** a new habit's first misses use grace, and an abandoned habit's streak can grow by up to the grace limit before it resets. This is deliberate.
- Replaying history for streaks and grace is fine at personal-app scale.
