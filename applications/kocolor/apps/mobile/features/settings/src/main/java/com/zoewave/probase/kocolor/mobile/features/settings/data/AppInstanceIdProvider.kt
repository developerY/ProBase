package com.zoewave.probase.kocolor.mobile.features.settings.data

import android.content.Context
import com.google.firebase.analytics.FirebaseAnalytics
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** Reads the anonymous Firebase Analytics App Instance ID, which users quote in data deletion requests. */
class AppInstanceIdProvider @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    /** Returns null when Analytics has no ID, for example when collection is disabled. */
    suspend fun getAppInstanceId(): String? =
        FirebaseAnalytics.getInstance(context).appInstanceId.await()
}
