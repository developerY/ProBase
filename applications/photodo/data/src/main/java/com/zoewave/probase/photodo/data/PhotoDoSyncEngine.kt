package com.zoewave.probase.photodo.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.zoewave.probase.applications.photodo.db.entity.ProjectDetails
import com.zoewave.probase.applications.photodo.db.repo.PhotoDoRepo
import com.zoewave.probase.photodo.data.util.toTinyGrayscaleAsset
import com.zoewave.probase.photodo.model.sync.SyncCategory
import com.zoewave.probase.photodo.model.sync.SyncProject
import com.zoewave.probase.photodo.model.sync.SyncTask
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.debounce
import java.security.MessageDigest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "PhotoDoSync"

/**
 * Sync engine that observes the Phone's Room database and broadcasts the full state to Wear OS.
 * Decoupled from [com.zoewave.probase.applications.photodo.db.sync.TaskSyncEngine] to avoid dependency cycles.
 */

/**
 * Hard limit of 100 KB payload size for Wear OS DataClient.
 * We cap the number of projects and tasks mapped to ensure we never hit this.
 */
private const val MAX_SYNC_PROJECTS = 15
private const val MAX_SYNC_TASKS_PER_PROJECT = 10
private const val MAX_TOTAL_PHOTOS = 10
private const val MAX_METADATA_BYTES = 80 * 1024 // 80 KB


@Singleton
class PhotoDoSyncEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val photoDoRepo: PhotoDoRepo
) {

    private val dataClient = Wearable.getDataClient(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var isWearableApiAvailable = true

    fun startSyncing() {
        if (!isWearableApiAvailable) return
        scope.launch {

            // Combine categories/projects/tasks with project details (for photo counts)
            combine(
                photoDoRepo.getCategoriesWithProjectsAndTasks(),
                photoDoRepo.getAllProjectDetails()
            ) { hierarchy, details ->
                mapToSyncModels(hierarchy, details)
            }.debounce(1000L).collectLatest { syncData ->
                broadcast(syncData)
            }
        }
    }

    /**
     * Manually triggers a one-shot sync broadcast of the current state.
     * Useful for responding to "request sync" pings from the watch.
     */
    fun triggerSync() {
        if (!isWearableApiAvailable) return
        scope.launch {
            try {

                val hierarchy = photoDoRepo.getCategoriesWithProjectsAndTasks().first()
                val details = photoDoRepo.getAllProjectDetails().first()
                val syncData = mapToSyncModels(hierarchy, details)
                broadcast(syncData, forceSync = true)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to perform manual sync trigger", e)
            }
        }
    }

    private var lastSentPayloadHash: String? = null

    private suspend fun broadcast(syncData: List<SyncCategory>, forceSync: Boolean = false) = withContext(Dispatchers.IO) {
        if (!isWearableApiAvailable) return@withContext
        try {
            val jsonPayload = Json.encodeToString(syncData)
            val md = MessageDigest.getInstance("SHA-256")
            val hashBytes = md.digest(jsonPayload.toByteArray(Charsets.UTF_8))
            val payloadHash = hashBytes.joinToString("") { "%02x".format(it) }

            if (!forceSync && payloadHash == lastSentPayloadHash) {
                return@withContext // Skip redundant sync
            }
            lastSentPayloadHash = payloadHash

            val request = PutDataMapRequest.create("/photodo/sync_state").apply {
                dataMap.putString("payload", jsonPayload)
                dataMap.putLong("timestamp", System.currentTimeMillis())

                
                // --- ATTACH PHOTO ASSETS ---
                // We need the project details again to get the actual URIs
                val allDetails = photoDoRepo.getAllProjectDetails().first()
                syncData.forEach { category ->
                    // 1. Attach Category Photo
                    if (category.hasPhoto) {
                        try {
                            val dbCategory = photoDoRepo.getCategoryById(category.id).first()
                            val categoryPhotoUri = dbCategory?.imageUri
                            if (categoryPhotoUri != null) {
                                // Decouple decoding and transformation to Default dispatcher
                                val bitmap = withContext(Dispatchers.Default) {
                                    loadBitmapFromUri(categoryPhotoUri)
                                }
                                if (bitmap != null) {
                                    val asset = withContext(Dispatchers.Default) {
                                        bitmap.toTinyGrayscaleAsset()
                                    }
                                    dataMap.putAsset("category_${category.id}", asset)

                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to attach category asset ${category.id}", e)
                        }
                    }

                    // 2. Attach Project Photos globally capped
                    var attachedPhotos = 0
                    category.projects.forEach { project ->
                        if (project.hasPhoto && attachedPhotos < MAX_TOTAL_PHOTOS) {
                            val details = allDetails.find { it.project.projectId == project.id }
                            val projectPhotos = details?.photos?.sortedByDescending { it.timestamp }?.take(MAX_TOTAL_PHOTOS - attachedPhotos) ?: emptyList()
                            
                            projectPhotos.forEachIndexed { index, photoEntity ->
                                try {
                                    val bitmap = withContext(Dispatchers.Default) {
                                        loadBitmapFromUri(photoEntity.photoUri)
                                    }
                                    if (bitmap != null) {
                                        val asset = withContext(Dispatchers.Default) {
                                            bitmap.toTinyGrayscaleAsset()
                                        }
                                        val assetKey = "photo_${project.id}_$index"
                                        dataMap.putAsset(assetKey, asset)
                                        attachedPhotos++
                                    }
                                } catch (e: Exception) {
                                    Log.e(TAG, "Failed to attach project asset ${project.id} index $index", e)
                                }
                            }
                        }
                    }
                }
            }.asPutDataRequest().setUrgent()

            dataClient.putDataItem(request).await()

        } catch (e: ApiException) {
            if (e.statusCode == 17) { // API_UNAVAILABLE
                Log.w(TAG, "Wearable API is not available on this device. Sync disabled.")
                isWearableApiAvailable = false
            } else {
                Log.e(TAG, "Failed to broadcast sync state (API Error: ${e.statusCode})", e)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to broadcast sync state", e)
        }
    }

    private fun loadBitmapFromUri(uriString: String): android.graphics.Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            BitmapFactory.decodeStream(inputStream)
        } catch (e: Exception) {
            Log.e(TAG, "Error loading bitmap from URI: $uriString", e)
            null
        }
    }

    private fun mapToSyncModels(
        hierarchy: List<com.zoewave.probase.applications.photodo.db.entity.CategoryWithProjectsAndTasks>,
        allDetails: List<ProjectDetails>
    ): List<SyncCategory> {
        val photoCounts = allDetails.associate { it.project.projectId to it.photos.size }
        val hasPhotos = allDetails.associate { it.project.projectId to it.photos.isNotEmpty() }

        var currentBytes = 0
        val cappedCategories = mutableListOf<SyncCategory>()
        
        for (categoryWithProjects in hierarchy) {
            val cappedProjects = mutableListOf<SyncProject>()
            for (projectWithTasks in categoryWithProjects.projects.take(MAX_SYNC_PROJECTS)) {
                val project = SyncProject(
                    id = projectWithTasks.project.projectId,
                    name = projectWithTasks.project.name,
                    totalBudget = projectWithTasks.project.projectBudget,
                    spentAmount = projectWithTasks.project.currentSpend,
                    tasks = projectWithTasks.tasks
                        .take(MAX_SYNC_TASKS_PER_PROJECT)
                        .map { task ->
                            SyncTask(
                                id = task.taskId,
                                title = task.text,
                                isCompleted = task.isChecked
                            )
                        },
                    photoCount = photoCounts[projectWithTasks.project.projectId] ?: 0,
                    hasPhoto = hasPhotos[projectWithTasks.project.projectId] ?: false
                )
                cappedProjects.add(project)
            }
            val syncCat = SyncCategory(
                id = categoryWithProjects.category.categoryId,
                name = categoryWithProjects.category.name,
                hasPhoto = categoryWithProjects.category.imageUri != null,
                projects = cappedProjects
            )
            val jsonEstimate = Json.encodeToString(syncCat).toByteArray(Charsets.UTF_8).size
            if (currentBytes + jsonEstimate > MAX_METADATA_BYTES) {
                break
            }
            currentBytes += jsonEstimate
            cappedCategories.add(syncCat)
        }
        return cappedCategories
    }
}
