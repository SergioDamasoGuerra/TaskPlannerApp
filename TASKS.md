
# Development roadmap

## Phase 1 - Foundation

- [x] Configure dependencies
- [x] Define package structure
- [x] Configure navigation
- [x] Create application theme

## Phase 2 - Data

- [x] Define Task and Project models
- [x] Implement Room database
- [x] Implement DAOs
- [x] Implement repositories

## Phase 3 - Core features

- [x] Task list
- [x] Create task
- [x] Edit task
- [x] Delete task
- [x] Complete task
- [x] Project management

## Phase 4 - Additional features

- [x] Dashboard
- [x] Calendar
- [x] Search and filters
- [x] Notifications

## Phase 5 - Validation

- [x] Unit tests

    - [x] Add tests for uncovered critical logic where necessary.
    - [x] Execute all existing unit tests.
    - [x] Execute instrumented tests on an emulator or device.

    Validation on 2026-12-12

    - `.\gradlew.bat assembleDebug` built the debug APK successfully.
    - `.\gradlew.bat testDebugUnitTest --rerun` passed 23 unit tests.
    - `.\gradlew.bat connectedDebugAndroidTest` passed all 13 instrumented tests on the Pixel 6 emulator with Android 17. The first run ended early when the instrumentation process stopped. The full retry passed.
    - Added coverage for reminder settings after reopening Room, rejecting stale project assignments without partial writes, and independent Android alarm identities when replacing or cancelling a reminder.

- [x] UI improvements

    - [x] Review visual consistency and spacing.
    - [x] Improve empty states, feedback and form usability.
    - [x] Verify the interface on the target device.

    Arranged Dashboard shortcuts in two columns and made its counts more prominent. Standardized empty states, error feedback and delete actions across the relevant screens. Kept the task editor save action in a fixed footer, brought the invalid title into view, and improved the project dialog's scroll behavior. Improved calendar weekday labels and the Settings switch target.

    The debug build and 23 unit tests passed. All 13 instrumented tests passed on the Pixel 6 emulator with Android 17 after an interrupted run. Reviewed the five main screens, the filters dialog, task title validation and the project form on that emulator. Gboard used floating mode during the visual check. The full functional walkthrough belongs to Manual testing.

- [x] Manual testing

    - [x] Validate the complete task and project workflow.
    - [x] Check dashboard, calendar, search and filters.
    - [x] Verify notifications, persistence and relevant edge cases.
    - [x] Document test cases and results.

  Validation on 2026-12-12

  - Device: Pixel 6 emulator (Android 17).
  - Task and project CRUD: PASS.
  - Dashboard and calendar: PASS.
  - Search and filters: PASS.
  - Notifications and reminders: PASS.
  - Data persistence: PASS.
  - Empty states and navigation: PASS.
  - Issues found: None.

- [ ] Final documentation

  - [x] Update README.md with final features, architecture and setup instructions.
  - [x] Document automated test results and known limitations.
  - [x] Document the development process and use of Codex.
  - [x] Add application screenshots. (Manual)
  - [x] Complete the academic report (PDF). (Manual)
  - [x] Create the final Git tag or release. (Manual)

