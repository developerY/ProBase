# PhotoDo Adaptive Navigation (Nav3)

This document details the navigation architecture for the PhotoDo application, built on `androidx.navigation3` concepts but heavily customized to support adaptive layouts based on `WindowSizeClass`.

## The Core Concept

The navigation system is state-driven and adaptive.

1.  **`NavBackStack` (The State):** This is the single source of truth, managed in `PhotoDoMainViewModel.kt`. It's a simple list of `PhotoTodoRoute` objects.
2.  **`NavDisplay` (The Renderer):** In `PhotoDoMainScreen.kt`, we use `NavDisplay` to render the current top of the backstack. It takes the backstack and a provider function.
3.  **`photoTodoNavEntryProvider` (The Router):** This function acts as the routing table. For each `PhotoTodoRoute` key, it provides a `NavEntry` wrapping the appropriate composable.

## Adaptive Layout Strategy

Instead of relying on built-in `androidx.navigation3.adaptive` scene strategies (like `ListDetailSceneStrategy`), PhotoDo implements adaptive layouts explicitly for more fine-grained control:

Within `photoTodoNavEntryProvider.kt`, we check the `WindowSizeClass`:
```kotlin
val isExpanded = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
```

Based on this `isExpanded` boolean, the router returns different composables:
* **Compact (Phones)**: Returns single-pane screens like `HomeScreen` or `TasksListScreen`. Navigating pushes a new route onto the backstack, replacing the current screen.
* **Expanded (Tablets/Foldables)**: Returns a multi-pane layout like `AdaptiveHomeScreen` or `AdaptivePhotoDoScreen`. These adaptive screens handle displaying lists and details side-by-side. 

This approach gives total freedom in determining how the multi-pane layout behaves and integrates seamlessly with `Nav3`'s simple `backStack` state list.

## Passing Data and ViewModels

Because `Nav3` doesn't enforce a global graph structure, we can instantiate or retrieve scoped `ViewModels` right when defining the `NavEntry`:
```kotlin
val viewModel: HomeViewModel = hiltViewModel()
```
This couples perfectly with Hilt to fetch dependencies seamlessly as the user navigates.
