package com.zoewave.probase.gotmind.data.cdn

import com.zoewave.probase.gotmind.model.learn.LearnBundleManifest
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Streaming
import retrofit2.http.Url

interface LearnCdnApi {
    @GET("v1/manifest.json")
    suspend fun getManifest(): LearnBundleManifest

    @Streaming
    @GET
    suspend fun downloadBundle(@Url bundleUrl: String): ResponseBody
}
