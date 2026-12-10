package com.example.data.spotify.remote

import com.example.data.spotify.auth.SpotifyAuthManager
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Factory and builder for creating Spotify Web API Retrofit clients.
 */
object SpotifyRetrofitClient {

    const val BASE_URL = "https://api.spotify.com/v1/"

    val defaultMoshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    /**
     * Builds an OkHttpClient configured with the SpotifyAuthInterceptor and timeouts.
     */
    fun createOkHttpClient(
        authInterceptor: SpotifyAuthInterceptor,
        loggingLevel: HttpLoggingInterceptor.Level = HttpLoggingInterceptor.Level.BASIC
    ): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = loggingLevel
        }

        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .addInterceptor(loggingInterceptor)
            .build()
    }

    /**
     * Builds a Retrofit instance targeting the Spotify Web API.
     */
    fun createRetrofit(
        okHttpClient: OkHttpClient,
        moshi: Moshi = defaultMoshi,
        baseUrl: String = BASE_URL
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    /**
     * Creates a SpotifyRetrofitApi instance powered by the given SpotifyAuthManager.
     */
    fun create(authManager: SpotifyAuthManager): SpotifyRetrofitApi {
        val interceptor = SpotifyAuthInterceptor(authManager)
        val okHttpClient = createOkHttpClient(interceptor)
        val retrofit = createRetrofit(okHttpClient)
        return retrofit.create(SpotifyRetrofitApi::class.java)
    }

    /**
     * Creates a SpotifyRetrofitApi instance using custom token providers.
     */
    fun create(
        tokenProvider: () -> String?,
        onTokenExpired: (() -> String?)? = null
    ): SpotifyRetrofitApi {
        val interceptor = SpotifyAuthInterceptor(tokenProvider, onTokenExpired)
        val okHttpClient = createOkHttpClient(interceptor)
        val retrofit = createRetrofit(okHttpClient)
        return retrofit.create(SpotifyRetrofitApi::class.java)
    }
}
