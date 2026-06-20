package com.houstd.app.data.remote

import android.util.Log
import com.google.gson.GsonBuilder
import com.houstd.app.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    val gson = GsonBuilder().serializeNulls().setLenient().create()

    private val httpClient: OkHttpClient by lazy {
        val loggingInterceptor = HttpLoggingInterceptor { message ->
            Log.d("OkHttp", message)
        }.apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .addInterceptor(AuthInterceptor())
            .addInterceptor { chain ->

                val request = chain.request()

                Log.e(
                    "REQUEST_DEBUG",
                    """
                METHOD = ${request.method}
                URL = ${request.url}
                HEADERS = ${request.headers}
                """.trimIndent()
                )

                val response = chain.proceed(request)

                Log.e(
                    "RESPONSE_DEBUG",
                    """
                CODE = ${response.code}
                MESSAGE = ${response.message}
                URL = ${response.request.url}
                """.trimIndent()
                )

                response
            }
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()

    }

    val api: HoustdApiService by lazy { retrofit.create(HoustdApiService::class.java) }
}
