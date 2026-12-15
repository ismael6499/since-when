# SinceWhen

An Android (Java) app to remember **when you last did recurring everyday tasks** — like charging an emergency flashlight, replacing a toothbrush, cleaning a dehumidifier, or checking tire pressure.

## Key Features

- **Last Done & Elapsed Time**: See at a glance when each task was last completed and how many days have passed.
- **Default Interval + Next-Date Override**:
  - Set a default recurrence in **days, weeks, months, or years**.
  - Marking a task **Done** (today or on any chosen past date) logs the completion and calculates the next due date from that real completion date.
  - Manually rescheduling the next date updates the schedule and **automatically recalculates the following date** (`next due + default interval`) from that rescheduled date.
- **74 Everyday Vector Icons**: Categorized and searchable icon picker covering *Tech & Batteries*, *Hygiene*, *Health*, *Home*, *Cleaning*, *Vehicle*, *Plants & Pets*, and *Kitchen & Everyday* (including dehumidifier, ears, flashlight, toothbrush, and more), with 8 accent colors.
- **Flexible Reminder Schedules**:
  - **Specific time** (default `13:00`): starts at the chosen hour and **repeats automatically** (default every `1 hour`, configurable `30m / 1h / 2h / 3h`) until you mark the task done or snooze/reschedule it to another day.
  - **All-day** mode: notifies **once per day** at `10:00` (configurable in Settings).
  - **Silent vs. Sound & Vibrate**: Choose per task (or bulk-apply in Settings) between separate Android notification channels (`Silent` by default or `Sound & Vibrate`).
  - Quick notification actions: **Done today** and **+1 day**.
- **Full Completion History & Stats**: Inspect every past completion, elapsed gaps in days between entries, optional notes, and your actual average interval.
- **Local JSON Backup**: Export and restore all tasks and completion logs using Android's Storage Access Framework (merge or replace).
- **Material 3 & Bilingual UI (EN / ES)**: Adaptive light/dark theme in English by default with full Spanish localization (`values-es`).

## Tech Stack

- **Language**: Java (JDK 17, `minSdk 26`, `targetSdk 34`)
- **UI**: Material Components (`Material3.DayNight`), RecyclerView, Material Date & Time Pickers
- **Persistence**: AndroidX Room (`tasks` & `completion_logs`, migrations `1→2→3`) + `java.time.LocalDate`
- **Serialization**: Gson (JSON backup export/import)
- **Notifications**: `AlarmManager` + dual `NotificationChannel`s + action receivers

## Build & Test

```bash
./gradlew test assembleRelease
node test-ui-audit.js
```

## License

This project is licensed under the [MIT License](LICENSE).
