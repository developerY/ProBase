# PhotoDo: UI and UX Flow for Foldable Devices

This document outlines the user interface (UI) and user experience (UX) flow for the PhotoDo application, with a specific focus on its adaptive behavior for foldable devices.

## Data Structure

The app's data is organized in a clear hierarchy:

1.  **Categories**: High-level groupings of related projects (e.g., Home, Transportation, Work).
2.  **Projects**: Individual projects or collections of tasks within a category (e.g., Grocery List, Car Maintenance).
3.  **Tasks & Photos**: The individual actionable items (Tasks) and visual references (Photos) within a project.

---

## Main Screen (Home Tab)

This is the first screen the user sees when they open the app. It's designed to provide a quick overview of their categories and projects.

### Folded State (Compact)

* **Layout**: The screen displays a grid or list of Categories and/or Projects depending on the selected view.
* **Interaction**:
    * The user can select a category to view the projects within it.
    * Tapping on a project navigates the user to the **Project Detail Screen**.

### Unfolded State (Expanded)

* **Layout**: The screen adaptively divides into two panes:
    * **Master Pane**: A list of all the categories or projects.
    * **Detail Pane**: Shows the details of the selected project (tasks and photos) alongside the master list.
* **Interaction**:
    * The user can select a project in the master pane, updating the detail pane seamlessly without navigating to a new screen.

---

## Workspace Screen (Tasks Tab)

This screen manages the individual tasks and photos within a specific project.

### Folded State (Compact)

* **Layout**: The screen displays all tasks and photos belonging to the selected project.
* **Interaction**:
    * The user can check off tasks or view photos.
    * Tapping a specific photo can open a full-screen image viewer.

### Unfolded State (Expanded)

* **Layout**: The screen is divided into two panes showing project context alongside actionable details or visual layout.

---

## Creating Content

### Main Screen (Home Tab)

* **Add Category**: Opens a dialog or sheet to enter a new category name.
* **Add Project**: Opens a flow to create a new project under a selected category.

### Project Details & Workspace

* **Add Task**: Simple text entry field to quickly append actionable items to the project.
* **Add Photo**: Triggers a Camera flow to capture an image and append it to the project context, optionally passing through Smart Capture for AI evaluation.

---

## The Detail Components

The detail view provides a comprehensive look at a single project:

* **Photos**: A grid or list of images. 
* **Tasks**: Checklists representing the remaining work.
* **Project Metadata**: Text fields for the project's title, notes, budget, and priority.
* **Progress**: A visual indicator reflecting the project's task completion.
