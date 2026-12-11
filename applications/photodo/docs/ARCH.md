# PhotoDo Architecture

This document describes the architectural principles and patterns used in the PhotoDo application. PhotoDo is built heavily adhering to Modern Android Development (MAD) guidelines.

## 1. Clear Separation of Concerns (MVI Pattern)

The application uses an MVI (Model-View-Intent) pattern for its UI layer. Each screen or feature has a distinct separation between UI rendering and business logic:

* **State (`*UiState.kt`)**: Defines *what* the UI can possibly show (a loading spinner, a list of items, or an error). It is usually a Kotlin `data class`.
* **Events (`*Event.kt` or `*SideEffect.kt`)**: Defines *what* the user can do (click an item, request a refresh, etc.) or what the ViewModel wants the UI to do (navigate, show a snackbar).
* **ViewModel (`*ViewModel.kt`)**: This is the "brains." It listens to events, performs business logic (like fetching data via Repositories), and prepares the `UiState` for the view. It doesn't know or care about how the UI is rendered.
* **UI/Screen (`*Screen.kt`)**: This is the "view." It is a stateless composable that simply observes the `UiState` and renders it. It displays what the `ViewModel` tells it to and sends user actions back up as events to the ViewModel.

## 2. Predictable State Management

Because data only flows in one direction (down from the `ViewModel` as `UiState` and up from the Composable as `Events`), the app becomes much more predictable. You can easily trace how and why your UI is in a certain state, which makes debugging significantly easier. The UI is simply a reflection of the current state held in the `ViewModel`.

By keeping the state in the `ViewModel` and using `collectAsStateWithLifecycle()`, it automatically survives configuration changes like screen rotations.

## 3. Navigation System (Navigation 3)

The app uses the experimental Jetpack **Navigation 3** library. Instead of traditional string routes or NavHost architectures, it builds upon `NavDisplay` and `NavEntry`.

### Call Chain Explained

1.  **`PhotoDoMainScreen.kt`**: This is the main UI scaffold. It maintains the `Scaffold` (with a bottom navigation bar) and uses `NavDisplay`. It observes the `PhotoDoMainViewModel` which tracks the `backStack` of `PhotoTodoRoute` objects.

2.  **`photoTodoNavEntryProvider.kt`**: This file contains the `NavEntry` provider function. It acts as the routing table. When the `NavDisplay` needs to render a route (e.g., `PhotoTodoRoute.Home`), the entry provider is called. 
    * It uses `hiltViewModel()` to instantiate or retrieve the feature's `ViewModel`.
    * It sets up `LaunchedEffect` blocks for side effects (like handling a navigation event from the ViewModel).
    * It calls the main screen composable (e.g., `HomeScreen` or `AdaptiveHomeScreen`) for that feature.

3.  **Adaptive Routing**: Within the `photoTodoNavEntryProvider`, we determine if the screen is compact or expanded based on the `WindowSizeClass`. The routing dynamically chooses standard composables for phones (`HomeScreen`) or adaptive composables for tablets/foldables (`AdaptiveHomeScreen`).

## 4. Enhanced Testability

This architecture makes the code much easier to test. You can write unit tests for your ViewModels without needing to run any UI tests. You can simply send it an event and then assert that the `UiState` it emits is correct. This is faster and more reliable than testing through the UI.
