
# AGENTS.md

## Project

Native Android application for task and work management.
The functional requirements are described in README.md.
Development progress is tracked in TASKS.md.

## Technology stack

- Kotlin
- Jetpack Compose
- Material 3
- Room
- Navigation Compose
- ViewModel
- Coroutines and StateFlow
- Gradle Kotlin DSL

## Architecture

Use a lightweight MVVM architecture.

Separate responsibilities into:
- data: entities, DAOs and repositories.
- domain: business models and logic when necessary.
- ui: screens, components and ViewModels.
- navigation: application navigation.

Keep business logic outside composable functions.
Use repositories to abstract data access.
Avoid unnecessary architectural complexity.

## Coding conventions

- Use English for class, function and variable names.
- Use Spanish for user-facing text.
- Prefer small, reusable components.
- Avoid duplicated code.
- Do not introduce unnecessary dependencies.
- Reuse existing components and conventions.

## Development workflow

- Implement one feature at a time.
- Respect the requirements in README.md.
- Update TASKS.md after completing a task.
- Do not modify unrelated functionality.
- Ask before making major architectural changes.
- Do not commit or push without explicit approval.


## Validation

After implementing a feature:

1. Compile the application.
2. Run relevant tests if they exist.
3. Fix compilation errors and failing tests caused by the changes.
4. Summarize the modified files and implemented functionality.
5. Explain how to manually test the feature.
6. Update TASKS.md to reflect the progress.

### Build commands (Windows)

Compile the application:

    .\gradlew.bat assembleDebug

Run unit tests (if applicable):

    .\gradlew.bat testDebugUnitTest

### Rules

- Compilation must succeed before marking a task as completed.
- Run existing relevant tests when available.
- Do not require tests for every feature unless explicitly requested.
- Do not create unnecessary tests just to satisfy validation.
- Report any validation that could not be performed.
- Never claim that a feature was tested if it was not.

### Testing strategy

- Add focused tests for new business logic and data operations.
- Prefer unit tests for ViewModels and validation logic.
- Use instrumented tests for Room database behavior.
- Do not create UI tests for every composable.
- Avoid testing implementation details.
- Keep tests simple, deterministic and maintainable.
- Run relevant tests after implementing each feature.
- Report which tests passed and which could not be executed.