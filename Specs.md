# Habits Tracker: Specifications

**Status:** v0.1, requirements agreed with the product owner
**Platform:** Android, phone only
**Minimum version:** Android 16 (API 36) and above
**Language:** English only

## 1. Overview
Habits Tracker lets a user define habits, record completions, get reminders, and see streaks and stats. It runs fully offline. All data stays on the device, with no account, server or cloud sync.

## 2. Scope
**In scope (all MUST for v1):** habit creation and management, frequency, reminders, completion tracking, streaks with grace, stats and heatmap, archive/delete, theme, manual export/import.

**Out of scope:** cloud sync, accounts, tablet/foldable/wearable layouts, social features, other languages, Android below 16.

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
- Reminders may arrive a few minutes late. Exact-alarm permission is not required.
- Reminders survive device reboot, app restart, and time-zone or daylight-saving changes.
- The app asks for notification permission at runtime. It still works if denied, and shows a visible hint that reminders are off.

### FR-7 Stats (per habit)
- **Completion rate** = (completed periods + grace-covered periods) ÷ periods that have fully ended since the start date. The current period is excluded until it ends.
- Current streak and best streak.
- **Calendar heatmap** from the habit's start date to today. Completed days have one color, and grace-covered periods have a distinct shade.

### FR-8 Archive and delete
- Archiving hides the habit from the main list, stops its reminders, keeps its history, and can be undone.
- **Permanent delete** is available after a confirmation and removes the habit and its history.

### FR-9 Theme
- Choices: **System, Light, Dark**. The default is System.

### FR-10 Export / import
- **Export** writes all habits and history to a **JSON** file in a location the user picks. The file includes a `version` field.
- **Import** reads that JSON file and **replaces all current data** after a clear warning and confirmation. Reminders are rescheduled afterward.
- The app uses Android's system file picker, so no storage permission is needed.
- Invalid or incompatible files are rejected with a clear message, and current data is left untouched.

## 4. Non-functional requirements
| ID | Requirement |
|----|-------------|
| NFR-1 | Fully offline. No INTERNET permission. |
| NFR-2 | Local-only data. No cloud sync, analytics or telemetry. Android Auto Backup is disabled so nothing is copied to Google Drive. |
| NFR-3 | minSdk 36, phone only. |
| NFR-4 | Reminders fire within a few minutes of the chosen time. |
| NFR-5 | Day, week and month boundaries use the phone's local time zone. |

## 5. Recommended tech stack
- **Language/UI:** Kotlin, Jetpack Compose, Material 3
- **Architecture:** MVVM (ViewModel + StateFlow), Navigation Compose
- **Storage:** Room (habits and completions), DataStore (theme)
- **Async:** Coroutines and Flow
- **Reminders:** AlarmManager (inexact), a boot receiver, NotificationManager
- **Heatmap:** Vico or custom Compose Canvas (Android has no built-in chart)
- **Streak and grace engine:** a pure-Kotlin module with unit tests, because it is the riskiest logic
- **Testing:** JUnit, Room in-memory tests, Compose UI tests
- **SDK:** minSdk 36, targetSdk/compileSdk = latest stable

## 6. Technical risks
- Battery optimization and some phone brands can delay or kill reminders. The "few minutes late" tolerance helps, but it is not a guarantee.
- Alarms are cleared on reboot, so the app must reschedule them.
- Data is lost on uninstall or phone change unless the user exports a backup. The app should say so.
- Android 16 is the minimum, so only recent phones can install the app.
- Replaying history for streaks and grace is fine at personal-app scale.
