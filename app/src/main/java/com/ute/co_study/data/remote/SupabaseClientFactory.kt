package com.ute.co_study.data.remote

import com.ute.co_study.BuildConfig
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object SupabaseClientFactory {

    fun createOkHttpClient(config: SupabaseConfig): OkHttpClient {
        val authInterceptor = Interceptor { chain ->
            val original = chain.request()
            val builder = original.newBuilder()
                .header("apikey", config.apiKey)
            // Khóa mới dạng sb_publishable_ không phải JWT: API Gateway tự dịch qua header apikey.
            // Khóa legacy anon (JWT eyJ...) cần cả Authorization: Bearer.
            if (!config.apiKey.startsWith("sb_")) {
                builder.header("Authorization", "Bearer ${config.apiKey}")
            }
            if (original.header("Accept") == null) {
                builder.header("Accept", "application/json")
            }
            chain.proceed(builder.build())
        }

        val builder = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
                redactHeader("apikey")
                redactHeader("Authorization")
            }
            builder.addInterceptor(logging)
        }

        return builder.build()
    }

    fun createApiService(config: SupabaseConfig, okHttpClient: OkHttpClient): SupabaseApiService {
        return Retrofit.Builder()
            .baseUrl(config.retrofitBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseApiService::class.java)
    }
}
