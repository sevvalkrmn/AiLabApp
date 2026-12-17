package com.ktun.ailabapp.data.remote.interceptor

import com.ktun.ailabapp.data.remote.network.ApiConfig
import com.ktun.ailabapp.util.FirebaseAuthManager
import com.ktun.ailabapp.util.Logger
import com.ktun.ailabapp.util.SessionManager
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    private val authManager: FirebaseAuthManager,
    private val sessionManager: SessionManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val silent401 = chain.request().header(ApiConfig.HEADER_SILENT_401) != null
        val originalRequest = chain.request().newBuilder()
            .removeHeader(ApiConfig.HEADER_SILENT_401)
            .build()

        // Token gerektirmeyen endpoint'ler
        val publicEndpoints = listOf(
            ApiConfig.Endpoints.REGISTER,
            ApiConfig.Endpoints.LOGIN,
            ApiConfig.Endpoints.LOGIN_FIREBASE,
            ApiConfig.Endpoints.REFRESH_TOKEN
        )

        val isPublicEndpoint = publicEndpoints.any {
            originalRequest.url.encodedPath.contains(it)
        }

        if (isPublicEndpoint) {
            return chain.proceed(originalRequest)
        }

        // Cached token'ı senkron oku — runBlocking yok, thread bloke olmaz
        val token = authManager.getTokenSync()

        val newRequest = originalRequest.newBuilder()
            .apply {
                if (!token.isNullOrEmpty()) {
                    addHeader(ApiConfig.HEADER_AUTHORIZATION, "Bearer $token")
                }
                addHeader(ApiConfig.HEADER_CONTENT_TYPE, ApiConfig.CONTENT_TYPE_JSON)
            }
            .build()

        val response = chain.proceed(newRequest)

        // Token yoksa (login öncesi) 401 beklenen davranış, onSessionExpired tetiklenmemeli.
        if (response.code != 401 || token.isNullOrEmpty()) return response

        // İstek 401'i sessizce karşılamak istiyorsa (örn. e-posta senkronu) oturumu bitirme.
        if (silent401) return response

        // Token süresi dolmuş olabilir: Firebase token'ını zorla yenileyip isteği bir kez tekrarla.
        val refreshedToken = authManager.refreshTokenBlocking(token)
        if (!refreshedToken.isNullOrEmpty()) {
            response.close()
            val retryRequest = originalRequest.newBuilder()
                .header(ApiConfig.HEADER_AUTHORIZATION, "Bearer $refreshedToken")
                .header(ApiConfig.HEADER_CONTENT_TYPE, ApiConfig.CONTENT_TYPE_JSON)
                .build()
            val retryResponse = chain.proceed(retryRequest)
            if (retryResponse.code != 401) return retryResponse

            Logger.e("401 Unauthorized - Yenilenen token ile de reddedildi: ${originalRequest.url}", tag = "AuthInterceptor")
            sessionManager.onSessionExpired()
            return retryResponse
        }

        // Yenilenemedi: oturum gerçekten bitmiş
        Logger.e("401 Unauthorized - Oturum süresi doldu: ${originalRequest.url}", tag = "AuthInterceptor")
        sessionManager.onSessionExpired()
        return response
    }
}
