package com.ktun.ailabapp.util

sealed class NetworkResult<out T>(
    val data: T? = null,
    val message: String? = null
) {
    class Success<T>(data: T) : NetworkResult<T>(data)
    open class Error(message: String) : NetworkResult<Nothing>(null, message)  // ✅ Generic yok

    /** Giriş yapılamadı çünkü hesap aktif değil (onay bekliyor / devre dışı / yetkisiz). */
    class AccountBlocked(val reason: BlockedReason, message: String) : Error(message)
    class Loading<T> : NetworkResult<T>()
}

enum class BlockedReason { PENDING, INACTIVE, FORBIDDEN }
