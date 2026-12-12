package com.zoewave.probase.photodo.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "PhotoDoSync_Watch"

/**
 * Utility to load a Wearable Asset from the Data Layer as a Bitmap.
 */
suspend fun loadAssetAsBitmap(context: Context, path: String, assetKey: String): Bitmap? = withContext(Dispatchers.IO) {
    try {
        val dataClient = Wearable.getDataClient(context)
        
        val uri = Uri.Builder()
            .scheme("wear")
            .path(path)
            .build()
            
        val dataItemBuffer = dataClient.getDataItems(uri).await()
        val dataItem = if (dataItemBuffer.count > 0) dataItemBuffer.get(0) else null
        
        if (dataItem == null) {
            Log.w(TAG, "DataItem not found for path: $path")
            dataItemBuffer.release()
            return@withContext null
        }

        val asset = DataMapItem.fromDataItem(dataItem).dataMap.getAsset(assetKey)
        dataItemBuffer.release()

        if (asset == null) {
            Log.w(TAG, "Asset not found for key: $assetKey in DataItem: $path")
            return@withContext null
        }
            
        val fdResponse = dataClient.getFdForAsset(asset).await()
        if (fdResponse == null) {
            Log.w(TAG, "Failed to get FileDescriptor for asset: $assetKey")
            return@withContext null
        }

        try {
            fdResponse.inputStream.use { inputStream ->
                val bitmap = BitmapFactory.decodeStream(inputStream)
                if (bitmap == null) {
                    Log.w(TAG, "Failed to decode bitmap for asset: $assetKey")
                }
                bitmap
            }
        } finally {
            fdResponse.release()
        }
    } catch (e: Exception) {
        Log.e(TAG, "Error loading asset: $assetKey", e)
        null
    }
}
