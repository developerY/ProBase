# Migrating GotMind Learn to a Server-Driven Architecture

This document outlines the architectural plan for moving the **GotMind Learn** catalog—currently hardcoded in `LearnCatalog.kt`—to a remote, server-driven architecture. 

By serving Lessons, Daily Words, and Crossword Puzzles as JSON via a free-tier CDN (Cloudflare), we can deliver over-the-air (OTA) content updates without requiring app store releases, while strictly maintaining our **Local-First Privacy** philosophy (fetching data down to the device, rather than sending user data up).

This strategy mirrors the inventory-loading pattern successfully utilized in the **KoColor** application.

---

## 1. Cloudflare CDN & Server Architecture

To keep costs at $0 while serving global static assets rapidly, we will use **Cloudflare Pages** or **Cloudflare R2** combined with their free-tier CDN.

### Directory Structure on the Server
The remote server will host static JSON payloads and compressed WebP images.

```text
https://cdn.gotmind.app/
├── v1/
│   ├── manifest.json            # Version tracking (to know when to sync)
│   ├── learn/
│   │   ├── catalog.json         # All lessons, subjects, and paths
│   │   ├── word_of_the_day.json # Dynamic daily word schedules
│   │   └── crosswords.json      # Crossword puzzle grid/clue JSON definitions
│   └── assets/
│       ├── img_learn_cosmos_path.webp
│       ├── img_learn_ocean_tides.webp
│       └── ...
```

### Example: `crosswords.json` Payload
Crosswords map perfectly to lightweight JSON, enabling dynamic puzzle releases.
```json
{
  "id": "cw_001",
  "title": "Cosmic Wonders",
  "grid": {
    "width": 10,
    "height": 10,
    "cells": ["A1", "A2", "B1", "..."]
  },
  "clues": {
    "across": { "1": "Exploding star", "3": "Galactic center" },
    "down": { "1": "Our star", "2": "Path of a planet" }
  }
}
```

### Cloudflare Caching Strategy
Set aggressive `Cache-Control` headers for assets, and shorter revalidation for the manifest.
- **Images/Assets:** `Cache-Control: public, max-age=31536000, immutable`
- **JSON Manifest:** `Cache-Control: public, max-age=3600` (Check hourly)

---

## 2. Android App Implementation

The Android app will transition from a static memory list (`LearnCatalog.kt`) to a **Sync & Cache** model. We fetch the JSON, parse it, cache it in Room, and serve it to the UI via Kotlin Flows.

### Step 2.1: Networking Layer (Retrofit + Kotlinx Serialization)
Define an API interface to pull the JSON.

```kotlin
interface LearnCatalogApi {
    @GET("v1/learn/catalog.json")
    suspend fun getLearnCatalog(): RemoteLearnCatalog

    @GET("v1/learn/crosswords.json")
    suspend fun getCrosswords(): RemoteCrosswordPayload
}
```

### Step 2.2: Room Database Expansion (GotMindDatabase v2)
We will bump `GotMindDatabase` to `version = 2` and add tables for the Learn content. This ensures the app works 100% offline after the initial sync.

```kotlin
@Entity(tableName = "learn_lessons")
data class LessonEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val title: String,
    val hook: String,
    val readMinutes: Int,
    val remoteImageUrl: String, 
    val contentJson: String // Serialized points & quizzes
)
```

### Step 2.3: The Repository (The Single Source of Truth)
`LearnCatalogRepository` will replace `LearnCatalog`. It will observe the local Room database and trigger background fetches if the data is stale.

```kotlin
@Singleton
class LearnCatalogRepository @Inject constructor(
    private val api: LearnCatalogApi,
    private val lessonDao: LessonDao
) {
    // UI ALWAYS observes the local DB (Offline First)
    val allLessons: Flow<List<LearnLesson>> = lessonDao.getAllLessonsAsFlow()

    suspend fun syncCatalogIfNeeded() {
        try {
            val remoteCatalog = api.getLearnCatalog()
            // Map remote JSON to Room Entities and insert (Transaction)
            lessonDao.insertAll(remoteCatalog.toEntities())
        } catch (e: Exception) {
            // Log to Crashlytics, app continues using local Room cache
        }
    }
}
```

### Step 2.4: Background Sync (WorkManager)
Use Android's `WorkManager` to silently fetch the newest Word of the Day and Crosswords overnight while the device is charging.

```kotlin
class LearnSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            repository.syncCatalogIfNeeded()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
```

### Step 2.5: Image Loading (Coil)
Migrate image loading in `DiscoverScreen` and `LessonDetailScreen` to use network URLs, relying on Coil's robust disk caching.

```kotlin
// Before (Static):
Image(painter = painterResource(id = getLearnLessonDrawableRes(lesson.id)), ...)

// After (Dynamic CDN):
AsyncImage(
    model = lesson.remoteImageUrl, // "https://cdn.gotmind.app/v1/assets/img_ocean.webp"
    contentDescription = lesson.imageContentDescription,
    contentScale = ContentScale.Crop,
    modifier = Modifier.fillMaxWidth().height(164.dp)
)
```

---

## 3. Migration Rollout Plan

1. **Server Phase:** Format `LearnCatalog.kt` into raw JSON files. Upload them along with the WebP assets to a Cloudflare R2 bucket. Expose via a custom subdomain (e.g., `cdn.gotmind.app`).
2. **App Infrastructure Phase:** Introduce Retrofit and Room Entities for Learn. Write the mapping logic.
3. **Dual-Read Phase (Safe Mode):** Ship an app update that downloads the JSON in the background but still falls back to the hardcoded `LearnCatalog.kt` if the DB is empty.
4. **Final Cutover:** Remove `LearnCatalog.kt` entirely. The app is now fully dynamic, reducing the base APK size and enabling instantaneous content rollouts.
