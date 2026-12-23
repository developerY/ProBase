package com.zoewave.probase.kocolor.features.starterpack.di

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.zoewave.probase.kocolor.features.starterpack.data.StarterPackRepository
import com.zoewave.probase.kocolor.features.starterpack.data.remote.KocolorApiService
import com.zoewave.probase.kocolor.features.starterpack.data.repository.PackSyncRepository
import com.zoewave.probase.kocolor.features.starterpack.data.repository.PackSyncRepositoryImpl
import com.zoewave.probase.kocolor.features.starterpack.domain.security.KoColorEd25519Verifier
import com.zoewave.probase.kocolor.features.starterpack.domain.security.SignatureVerifier
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.io.IOException
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class StarterPackCdnClient

@Module
@InstallIn(SingletonComponent::class)
abstract class StarterPackModule {

    @Binds
    @Singleton
    abstract fun bindPackSyncRepository(
        impl: PackSyncRepositoryImpl
    ): PackSyncRepository

    @Binds
    @Singleton
    abstract fun bindSignatureVerifier(
        impl: KoColorEd25519Verifier
    ): SignatureVerifier

    companion object {
        @Provides
        @Singleton
        fun provideJson(): Json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        fun buildHardenedCdnHttpClient(
            allowedHosts: Set<String> = StarterPackRepository.TRUSTED_CDN_HOSTS
        ): OkHttpClient = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor { chain ->
                val request = chain.request()
                if (!request.url.isHttps) {
                    throw IOException("Insecure scheme rejected for CDN request: ${request.url.scheme}")
                }
                if (request.url.host !in allowedHosts) {
                    throw IOException("Untrusted CDN host: ${request.url.host}")
                }
                chain.proceed(request)
            }
            .build()

        @Provides
        @Singleton
        @StarterPackCdnClient
        fun provideStarterPackCdnHttpClient(): OkHttpClient = buildHardenedCdnHttpClient()

        @Provides
        @Singleton
        fun provideKocolorApiService(
            json: Json,
            @StarterPackCdnClient client: OkHttpClient
        ): KocolorApiService {
            val contentType = "application/json".toMediaType()
            return Retrofit.Builder()
                .baseUrl(KocolorApiService.BASE_URL)
                .addConverterFactory(json.asConverterFactory(contentType))
                .client(client)
                .build()
                .create(KocolorApiService::class.java)
        }
    }
}
