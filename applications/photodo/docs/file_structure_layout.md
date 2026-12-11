# PhotoDo File Structure

This document outlines the file structure of the PhotoDo application, which is built on a modern, modular Android architecture (MAD).
The structure is designed to be scalable, maintainable, and easy to navigate across form factors (mobile and wear).

## Root Directory

```text
.
├── applications
│   ├── photodo
│   │   ├── apps
│   │   │   ├── mobile
│   │   │   └── wear
│   │   ├── build.gradle.kts
│   │   ├── db
│   │   ├── features
│   │   └── docs
│   └── ... (other applications)
├── core
│   ├── ui
│   └── util
└── ... (other root directories)
```

* **`applications/photodo`**: This is the main directory for the PhotoDo application.
* **`core`**: This directory contains shared modules that can be used across multiple applications.
    * **`core/ui`**: A shared module for UI components, themes, and other UI-related utilities.
    * **`core/util`**: A shared module for utility functions and helper classes.

## Application Module: `applications/photodo`

### `apps` Directory

This directory contains the actual applications per form factor.

* **`apps/mobile`**: The Android mobile application.
    * `features/`: The feature modules exclusive to the mobile app (`home`, `settings`, `tasks`).
    * `src/main/java/.../mobile/`: The application's entry point (`MainActivity.kt`) and root navigation graph with Adaptive UI integrations.
* **`apps/wear`**: The Wear OS application.
    * `features/`: The feature modules exclusive to the wear app (`home`, `project`, `task`).
    * `src/main/java/.../wear/`: The Wear OS entry point (`MainActivity.kt`) and root navigation graph.

### `db` Module

This module is responsible for all database-related operations. It encapsulates the Room database, DAOs, and entities.

* **`PhotoDoDatabase.kt`**: Defines the Room database class.
* **`PhotoDoDao.kt`**: Contains the data access objects (DAOs) for interacting with the database.
* **`entity`**: This package contains the data entities that represent the tables in the database (e.g., `CategoryEntity`, `TaskEntity`, `PhotoEntity`).

### `features` Directory

This directory contains shared feature modules that can be used across the different form factors (mobile and wear). Each feature is a self-contained module with its own UI, ViewModel, and business logic.

* **`calendar`**: Calendar integrations and time tracking views.
* **`camera`**: Reusable camera UI, result handling, and photo saving.
* **`smartadvice`**: AI-driven suggestions and advice based on current tasks.
* **`timebudgeting`**: Feature to track time spent on tasks or projects.

## Feature Module Example: `apps/mobile/features/home`

Each feature module follows a consistent structure, which makes it easy to add new features to the application.

```text
apps/mobile/features/home
├── build.gradle.kts
└── src
    └── main
        └── java
            └── com/zoewave/probase/photodo/mobile/features/home/ui
                ├── HomeScreen.kt
                ├── HomeViewModel.kt
                ├── HomeUiState.kt
                └── HomeEvent.kt
```

* **`build.gradle.kts`**: The build configuration for the `home` feature module.
* **`ui`**: This package contains all the UI-related components for the feature.
    * **`HomeScreen.kt`**: The main composable for the home screen, which displays the list of projects or categories.
    * **`HomeViewModel.kt`**: The ViewModel for the home screen, which handles business logic and exposes the `UiState`.
    * **`HomeUiState.kt`**: A data class that represents the state of the home screen.
    * **`HomeEvent.kt`**: A sealed class that defines the events that can be sent from the UI to the ViewModel.
