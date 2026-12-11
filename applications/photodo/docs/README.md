# PhotoDo Documentation

Welcome to the documentation for the PhotoDo application! This folder serves as the single source of truth for understanding the app's architecture, design decisions, and data flows.

## Core Documents

* **`Overview.md`**: Start here. Provides a high-level summary of the app's features, the multi-form-factor module structure (Mobile & Wear OS), and the key technologies used (Compose, Hilt, Room, Navigation 3).
* **`ARCH.md`**: Details the specific architectural patterns employed, heavily focused on Modern Android Development (MAD) guidelines. Explains our flavor of MVI (Model-View-Intent) and state management strategies.
* **`Nav3.md`**: Explains our custom adaptive routing implementation on top of the Jetpack Navigation 3 library, dynamically selecting single-pane or multi-pane composables based on window size.
* **`UI_UX_flow.md`**: Outlines the user experience and interface considerations, especially regarding how the app behaves when folded vs. unfolded on foldable devices.
* **`file_structure_layout.md`**: A directory map of the `applications/photodo` project, clarifying where specific apps, features, and core libraries reside.

## Legal and Policy

* **`PrivacyPolicy.md`**: The application's privacy policy.
* **`DataDeletion.md`**: Instructions regarding user data deletion requests.
* **`EULA.md`**: The End User License Agreement.

## Packages
* **`Packages.md`**: Describes the layout of the overall ProBase monorepo packages.
