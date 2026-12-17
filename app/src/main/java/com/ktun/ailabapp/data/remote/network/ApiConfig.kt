package com.ktun.ailabapp.data.remote.network

object ApiConfig {

    // API Endpoints
    object Endpoints {
        const val REGISTER = "api/auth/register"
        const val LOGIN = "api/auth/login"
        const val LOGIN_FIREBASE = "api/Auth/login-firebase" // ✅ YENİ
        const val REFRESH_TOKEN = "/api/Auth/refresh-token"
        const val LOGOUT = "api/auth/logout"
        const val GET_PROFILE = "api/user/profile"
        const val UPDATE_PROFILE = "api/user/profile"
        const val CHANGE_PASSWORD = "api/user/change-password"
    }

    // Headers
    const val HEADER_AUTHORIZATION = "Authorization"
    const val HEADER_CONTENT_TYPE = "Content-Type"

    // Bu başlığı taşıyan isteğin 401'i oturum süresi dolmuş sayılmaz (yenileme / çıkış tetiklenmez).
    // AuthInterceptor sunucuya göndermeden önce başlığı siler.
    const val HEADER_SILENT_401 = "X-No-Session-Expiry"
    const val CONTENT_TYPE_JSON = "application/json"
}