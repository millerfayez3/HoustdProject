package com.houstd.app.data.remote

import com.houstd.app.HoustdApp
import com.houstd.app.util.PrefsManager
import okhttp3.Interceptor
import okhttp3.Response


class AuthInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {

        val token = PrefsManager.getAuthToken(HoustdApp.app)

        val request = chain.request().newBuilder()
            .addHeader("Accept", "application/json")
            .addHeader("Content-Type", "application/json")
            .apply {
                if (!token.isNullOrEmpty()) {
                    addHeader("Authorization", "Bearer $token")
                }
            }
            .build()

        return chain.proceed(request)
    }
}
//class AuthInterceptor : Interceptor {
//    override fun intercept(chain: Interceptor.Chain): Response {
//        val token = PrefsManager.getAuthToken(HoustdApp.app) ?: return chain.proceed(chain.request())
//        val request = chain.request().newBuilder()
//            .addHeader("Authorization", "Bearer $token")
//            .addHeader("Accept", "application/json")
//            .build()
//        return chain.proceed(request)
//    }
//}
