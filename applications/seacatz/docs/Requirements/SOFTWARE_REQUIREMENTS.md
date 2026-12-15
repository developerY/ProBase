# SeaCatz Software Requirements Specification

## 1. Product Vision
SeaCatz is a mobile Android application designed to provide deterministic, safety-first ocean-conditions intelligence for water sports enthusiasts (e.g., Wing Foiling, Surfing, Sailing).

## 2. Supported Platforms
* **OS**: Android (minSdk 26, targetSdk 34)
* **Form Factor**: Mobile (Phone). Future scalability to Tablet/WearOS is supported via the multi-module Compose architecture.

## 3. Core Features & Destinations

### 3.1 Home (Ocean Dashboard)
* Must display an Active Warning banner (Hierarchy Level 1).
* Must provide 7-sport selector chips (Wing Foiling, Surfing, Kitesurfing, Windsurfing, Parawing, SUP, Sailing).
* Must display the SeaCatz Brain summary card.
* Must feature 6 tappable current-condition cards that reveal Source & Provenance detail bottom sheets.

### 3.2 Ocean Map (Explore)
* Must allow searching by coast, spot, or coordinates.
* Must display an interactive Canvas coastal map.
* Must render verified spots vs. unverified custom pins, alongside AEMET warning boundaries.
* Foreground location is an explicit, opt-in feature via rationale dialog.

### 3.3 Forecast (Timelines)
* Must provide 24-hour, 3-day, and 7-day forecast horizons.
* Must render Wind & Tide dual Canvas charts.
* Must display distinct confidence disclosures for long-term forecasts.

### 3.4 Brain (Activity Assessment)
* Must implement a strict Warning Gate banner that is never overridden by favorable condition scores.
* Must display all 7 per-system contribution rows.
* Must list positive drivers and limiting/missing drivers for the selected sport.

### 3.5 Safety (Warnings & Prep)
* Must parse and display official warnings with issuer, severity, validity, and source link.
* Must display an explicit "No warning feed supplied" state when data is unavailable (never assume "All clear").
* Must include offline-ready local hazard listings and Room-persisted prep checklists.
