package com.zoewave.probase.zoebrew.data.cdn

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Streaming
import retrofit2.http.Url

interface ZoeBrewCdnApi {
    @GET
    suspend fun getManifestRaw(@Url url: String): ResponseBody

    @Streaming
    @GET
    suspend fun downloadPackageBinary(@Url url: String): ResponseBody
}
