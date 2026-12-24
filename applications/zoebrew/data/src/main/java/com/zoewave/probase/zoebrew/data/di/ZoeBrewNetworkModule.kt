package com.zoewave.probase.zoebrew.data.di

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.zoewave.probase.zoebrew.data.cdn.ZoeBrewCdnApi
import com.zoewave.probase.zoebrew.data.cdn.ZoeBrewSecurityConstants
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ZoeBrewCdnClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ZoeBrewJson

@Module
@InstallIn(SingletonComponent::class)
object ZoeBrewNetworkModule {

    @Provides
    @Singleton
    @ZoeBrewJson
    fun provideZoeBrewJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    /**
     * Hardened CDN HTTP client modeled after KoColor's `StarterPackModule.buildHardenedCdnHttpClient`:
     * disables redirects and enforces HTTPS + trusted CDN host pinning.
     */
    fun buildHardenedCdnHttpClient(
        allowedHosts: Set<String> = ZoeBrewSecurityConstants.TRUSTED_CDN_HOSTS
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .addInterceptor { chain ->
            val request = chain.request()
            if (!request.url.isHttps) {
                throw IOException("Insecure scheme rejected for ZoeBrew CDN request: ${request.url.scheme}")
            }
            if (request.url.host !in allowedHosts) {
                throw IOException("Untrusted ZoeBrew CDN host rejected: ${request.url.host}")
            }
            chain.proceed(request)
        }
        .build()

    @Provides
    @Singleton
    @ZoeBrewCdnClient
    fun provideZoeBrewCdnOkHttpClient(): OkHttpClient = buildHardenedCdnHttpClient()

    @Provides
    @Singleton
    fun provideZoeBrewCdnApi(
        @ZoeBrewJson json: Json,
        @ZoeBrewCdnClient client: OkHttpClient
    ): ZoeBrewCdnApi {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(ZoeBrewSecurityConstants.PRIMARY_CDN_ENDPOINT)
            .client(client)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(ZoeBrewCdnApi::class.java)
    }
}
