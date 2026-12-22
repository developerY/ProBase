package com.zoewave.probase.gotmind.data.di

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.zoewave.probase.gotmind.data.BuildConfig
import com.zoewave.probase.gotmind.data.cdn.LearnCdnApi
import com.zoewave.probase.gotmind.data.cdn.LearnSecurityConstants
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
object LearnNetworkModule {

    @Provides
    @Singleton
    @Named("LearnCdnBaseUrl")
    fun provideLearnCdnBaseUrl(): String = LearnSecurityConstants.CDN_BASE_URL

    @Provides
    @Singleton
    @Named("LearnJson")
    fun provideLearnJson(): Json = Json {
        ignoreUnknownKeys = true
    }

    @Provides
    @Singleton
    @Named("LearnOkHttp")
    fun provideLearnOkHttpClient(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor(loggingInterceptor)
            .build()
    }

    @Provides
    @Singleton
    fun provideLearnCdnApi(
        @Named("LearnOkHttp") okHttpClient: OkHttpClient,
        @Named("LearnCdnBaseUrl") baseUrl: String,
        @Named("LearnJson") json: Json
    ): LearnCdnApi {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(LearnCdnApi::class.java)
    }
}
