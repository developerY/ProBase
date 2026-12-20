# Android App Implementation Punchdown: GotMind Learn

This document provides a detailed, step-by-step checklist to migrate the Android app from static, hardcoded memory (`LearnCatalog.kt`) to an Offline-First, Server-Driven architecture using Room, Retrofit, and WorkManager.

## Phase 1: Dependencies & Networking Setup

- [ ] **1.1. Update Version Catalog (`libs.versions.toml`):**
  - Add Retrofit: `com.squareup.retrofit2:retrofit`
  - Add Kotlinx Serialization Converter: `com.jakewharton.retrofit:retrofit2-kotlinx-serialization-converter`
  - Add OkHttp Logging Interceptor: `com.squareup.okhttp3:logging-interceptor`
  - Add WorkManager: `androidx.work:work-runtime-ktx`
  - Add Hilt WorkManager: `androidx.hilt:hilt-work`
- [ ] **1.2. Configure `build.gradle.kts`:**
  - Add the new dependencies to `:applications:gotmind:data` and `:applications:gotmind:apps:mobile`.
- [ ] **1.3. Create Network DTOs:**
  - Create `LearnCatalogDto.kt` matching the server JSON structure (e.g., `RemoteLesson`, `RemoteSubject`, `RemoteCrossword`).
  - Use `@Serializable` for parsing.
- [ ] **1.4. Define API Interface:**
  - Create `LearnApi.kt` (Retrofit interface).
  - Define `suspend fun getManifest(): RemoteManifest`
  - Define `suspend fun getCatalog(): RemoteCatalogPayload`
- [ ] **1.5. Provide Network Dependencies:**
  - Create `NetworkModule.kt` in the `:data` module.
  - Provide `OkHttpClient`, `Retrofit` (configured with `https://cdn.gotmind.app/`), and `LearnApi`.

## Phase 2: Database Migration (GotMindDatabase v2)

- [ ] **2.1. Create Room Entities:**
  - Create `LessonEntity.kt` mapping remote fields + local state flags (if needed).
  - Create `SubjectEntity.kt`, `VocabularyEntity.kt`, and `CrosswordEntity.kt`.
- [ ] **2.2. Create Data Access Objects (DAOs):**
  - Create `LearnDao.kt`.
  - Add `@Query("SELECT * FROM learn_lessons") fun getAllLessons(): Flow<List<LessonEntity>>`
  - Add `@Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertLessons(...)`
- [ ] **2.3. Bump Database Version:**
  - In `GotMindDatabase.kt`, change `version = 1` to `version = 2`.
  - Add the new Entities to the `@Database(entities = [...])` array.
- [ ] **2.4. Write Database Migration:**
  - Write `val MIGRATION_1_2 = object : Migration(1, 2) { ... }` executing `CREATE TABLE` scripts for the new entities.
  - Add `.addMigrations(MIGRATION_1_2)` to the Room builder in `DatabaseModule.kt`.

## Phase 3: Repository & Sync Logic

- [ ] **3.1. Create `LearnSyncRepository`:**
  - Inject `LearnApi` and `LearnDao`.
  - Implement a `syncIfNeeded()` method:
    1. Fetch `manifest.json`.
    2. Compare remote version vs local version (stored in DataStore).
    3. If newer, fetch `catalog.json`.
    4. Map DTOs to Entities.
    5. Call `learnDao.upsertLessons(entities)` inside a `@Transaction`.
    6. Update local version in DataStore.
- [ ] **3.2. Expose Offline-First Flows:**
  - In `LearnSyncRepository`, expose `val lessons: Flow<List<LearnLesson>> = learnDao.getAllLessons().map { ... }`.
  - This completely abstracts the network from the UI.

## Phase 4: Background Synchronization (WorkManager)

- [ ] **4.1. Create Worker Class:**
  - Create `LearnSyncWorker(context, params) : CoroutineWorker(context, params)`.
  - Inject `LearnSyncRepository` (requires `@HiltWorker`).
  - Execute `repository.syncIfNeeded()` in `doWork()`.
- [ ] **4.2. Enqueue Periodic Work:**
  - In `MainActivity.kt` (or a dedicated Initializer), setup a `PeriodicWorkRequest`.
  - Set constraints: `NetworkType.UNMETERED`, `requiresBatteryNotLow()`.
  - Interval: Every 24 hours.

## Phase 5: UI & Image Loading Migration

- [ ] **5.1. Refactor ViewModels:**
  - Update `LearnViewModel.kt` to inject `LearnSyncRepository` instead of relying on `LearnCatalog` singletons.
  - Observe `repository.lessons` instead of static lists.
- [ ] **5.2. Implement Coil AsyncImage:**
  - In `DiscoverScreen.kt`, `PathsScreen.kt`, and `LessonDetailScreen.kt`, replace `Image(painter = painterResource(...))` with Coil's `AsyncImage`.
  - Set `model = lesson.imageUrl` (the CDN URL).
  - Add placeholder and crossfade properties for smooth loading.
- [ ] **5.3. Handle Loading States:**
  - Add a loading spinner state in the UI if the database is currently empty (first app launch before sync completes).

## Phase 6: Testing & Cleanup

- [ ] **6.1. Unit Tests:**
  - Write `LearnSyncRepositoryTest.kt` using `mockwebserver` or mocked APIs to verify sync logic and version checks.
  - Update `LearnViewModelTest.kt` to use mocked Flows from the repository.
- [ ] **6.2. E2E Verification:**
  - Run the app offline to ensure Room caching works.
  - Run the app online and verify Coil loads CDN images and WorkManager triggers cleanly.
- [ ] **6.3. Deprecation & Deletion:**
  - Delete `LearnCatalog.kt`.
  - Delete the local `.webp` images from `features/learn/src/main/res/drawable-nodpi/` to instantly shrink the APK size.
  - Update `test_gotmind_e2e.sh` to remove tests for `LearnCatalog.kt`.
