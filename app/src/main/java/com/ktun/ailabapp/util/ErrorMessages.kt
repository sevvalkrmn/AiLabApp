package com.ktun.ailabapp.util

import com.google.gson.JsonParser
import java.io.IOException

private const val MAX_SERVER_MESSAGE_LENGTH = 200

/**
 * Kullanıcıya gösterilecek hata metni. İstisnanın kendi mesajı (sunucu adresi, sınıf adı gibi
 * teknik ayrıntılar içerebilir) ekrana yansıtılmaz; ayrıntı yalnızca debug günlüğüne yazılır.
 */
fun Throwable.toUserMessage(fallback: String = "Beklenmeyen bir hata oluştu."): String {
    Logger.e("İstisna: ${this::class.java.simpleName}: ${this.message}", this, "ErrorMessages")
    return when (this) {
        is IOException -> "Bağlantı hatası. İnternet bağlantınızı kontrol edip tekrar deneyin."
        else -> fallback
    }
}

/** HTTP durum koduna göre genel, kullanıcıya gösterilebilir mesaj. */
fun httpStatusMessage(code: Int): String = when (code) {
    400 -> "Geçersiz istek."
    401 -> "Oturum süresi doldu. Lütfen tekrar giriş yapın."
    403 -> "Bu işlem için yetkiniz yok."
    404 -> "Kayıt bulunamadı."
    409 -> "Bu kayıt zaten mevcut."
    429 -> "Çok fazla istek gönderildi. Lütfen biraz sonra tekrar deneyin."
    in 500..599 -> "Sunucu hatası. Lütfen daha sonra tekrar deneyin."
    else -> "İşlem başarısız ($code)."
}

/**
 * Sunucunun hata gövdesindeki `{ "message": "..." }` alanını döner (API-Contract.md §4: Türkçe,
 * kullanıcıya yönelik mesaj). Gövde JSON değilse, `message` yoksa ya da çok uzunsa null döner;
 * ham gövde hiçbir zaman olduğu gibi gösterilmez.
 */
fun serverMessageOrNull(errorBody: String?): String? {
    if (errorBody.isNullOrBlank()) return null
    return try {
        val message = JsonParser.parseString(errorBody).asJsonObject.get("message")
            ?.takeIf { it.isJsonPrimitive }?.asString?.trim()
        message?.takeIf { it.isNotEmpty() && it.length <= MAX_SERVER_MESSAGE_LENGTH }
    } catch (e: Exception) {
        null
    }
}
