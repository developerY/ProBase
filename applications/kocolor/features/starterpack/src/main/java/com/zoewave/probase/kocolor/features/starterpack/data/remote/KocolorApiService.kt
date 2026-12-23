package com.zoewave.probase.kocolor.features.starterpack.data.remote

import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.ProductEditorialNotes
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.SignedPayloadEnvelope
import kotlinx.serialization.json.JsonElement
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Streaming
import retrofit2.http.Url

interface KocolorApiService {
    @GET
    suspend fun getManifestRaw(@Url url: String): ResponseBody

    @GET("manifest.json")
    suspend fun getManifest(): SignedPayloadEnvelope<JsonElement>

    @GET("{endpoint}")
    suspend fun getPack(@Path("endpoint") endpoint: String): SignedPayloadEnvelope<JsonElement>

    @GET
    suspend fun getSearchIndexRaw(@Url url: String): Map<String, List<String>>

    @GET
    suspend fun getProductNotesRaw(@Url url: String): ProductEditorialNotes

    @GET("notes/{id}.notes.json")
    suspend fun getProductNotes(@Path("id") id: String): ProductEditorialNotes

    @GET("packs/{packId}.json")
    suspend fun getPackItems(@Path("packId") packId: String): SignedPayloadEnvelope<JsonElement>

    @Streaming
    @GET
    suspend fun downloadPackageBinary(@Url url: String): ResponseBody

    companion object {
        const val BASE_URL = "https://kocolor-fashion-cdn.pages.dev/inventory/dist/"
    }
}
