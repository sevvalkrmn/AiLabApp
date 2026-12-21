package com.ktun.ailabapp.util

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.resume
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthManager @Inject constructor() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    // Cached token — IdTokenListener tarafından güncellenir, interceptor senkron okur
    @Volatile
    private var cachedToken: String? = null

    init {
        auth.addIdTokenListener(FirebaseAuth.IdTokenListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null) {
                user.getIdToken(false).addOnSuccessListener { result ->
                    cachedToken = result.token
                }
            } else {
                cachedToken = null
            }
        })
    }

    /** OkHttp interceptor için non-blocking token erişimi */
    fun getTokenSync(): String? = cachedToken

    private val refreshLock = Any()

    /**
     * Firebase kullanıcısını sunucudan tazeler (e-posta doğrulandı mı, e-posta değişti mi).
     * Çevrimdışıysa hata yutulur ve eldeki kullanıcı döner.
     */
    suspend fun reloadCurrentUser(): FirebaseUser? {
        val user = auth.currentUser ?: return null
        try {
            user.reload().await()
        } catch (e: Exception) {
            Logger.e("Firebase kullanıcısı tazelenemedi: ${e.message}", e, "FirebaseAuthManager")
        }
        return auth.currentUser
    }

    /** ID token'ı zorla yeniler (yeni e-posta / email_verified claim'leri için). */
    suspend fun forceRefreshIdToken(): String? {
        return try {
            auth.currentUser?.getIdToken(true)?.await()?.token?.also { cachedToken = it }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 401 sonrası token'ı zorla yeniler (API-Contract.md §3: getIdToken(forceRefresh=true)).
     * Tek seferde yalnızca bir yenileme çalışır; paralel isteklerden biri token'ı yenilediyse
     * diğerleri yeni token'ı kullanır. OkHttp iş parçacığından çağrılmalıdır (bloklar).
     *
     * @param failedToken 401 alan isteğin kullandığı token
     * @return yeni token, yenilenemediyse null
     */
    fun refreshTokenBlocking(failedToken: String?): String? = synchronized(refreshLock) {
        val current = cachedToken
        if (!current.isNullOrEmpty() && current != failedToken) return current

        val user = auth.currentUser ?: return null
        return try {
            val token = Tasks.await(user.getIdToken(true), 10, TimeUnit.SECONDS).token
            if (!token.isNullOrEmpty()) cachedToken = token
            token
        } catch (e: Exception) {
            null
        }
    }

    /** Firebase Auth hazır olana kadar bekler, ardından mevcut kullanıcıyı döner */
    suspend fun awaitCurrentUser(): FirebaseUser? = suspendCancellableCoroutine { cont ->
        val listener = object : FirebaseAuth.AuthStateListener {
            override fun onAuthStateChanged(firebaseAuth: FirebaseAuth) {
                firebaseAuth.removeAuthStateListener(this)
                cont.resume(firebaseAuth.currentUser)
            }
        }
        auth.addAuthStateListener(listener)
        cont.invokeOnCancellation {
            auth.removeAuthStateListener(listener)
        }
    }

    // Şu anki kullanıcı
    val currentUser: FirebaseUser?
        get() = auth.currentUser

    // Token değişikliklerini dinleyen Flow (Refresh Token için)
    val idTokenFlow: Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.IdTokenListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null) {
                user.getIdToken(false).addOnSuccessListener { result ->
                    trySend(result.token)
                }
            } else {
                trySend(null)
            }
        }
        auth.addIdTokenListener(listener)
        awaitClose { auth.removeIdTokenListener(listener) }
    }

    // Geçerli Token'ı al (Suspend)
    suspend fun getIdToken(): String? {
        return try {
            auth.currentUser?.getIdToken(false)?.await()?.token
        } catch (e: Exception) {
            null
        }
    }

    // Login
    suspend fun signIn(email: String, pass: String): Result<String> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, pass).await()
            val token = result.user?.getIdToken(false)?.await()?.token
            if (token != null) {
                cachedToken = token
                Result.success(token)
            } else Result.failure(Exception("Token alınamadı"))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("E-posta veya şifre hatalı"))
        } catch (e: FirebaseAuthException) {
            val message = when (e.errorCode) {
                "ERROR_USER_NOT_FOUND" -> "Bu e-posta adresine ait hesap bulunamadı"
                "ERROR_USER_DISABLED" -> "Bu hesap devre dışı bırakılmış"
                "ERROR_INVALID_EMAIL" -> "Geçersiz e-posta adresi"
                "ERROR_WRONG_PASSWORD" -> "E-posta veya şifre hatalı"
                "ERROR_TOO_MANY_REQUESTS" -> "Çok fazla başarısız deneme. Lütfen daha sonra tekrar deneyin"
                "ERROR_INVALID_CREDENTIAL" -> "E-posta veya şifre hatalı"
                else -> "Giriş hatası: ${e.localizedMessage}"
            }
            Result.failure(Exception(message))
        } catch (e: Exception) {
            Result.failure(Exception("Bağlantı hatası. Lütfen internet bağlantınızı kontrol edin."))
        }
    }

    // Register
    suspend fun signUp(email: String, pass: String): Result<String> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, pass).await()
            val token = result.user?.getIdToken(false)?.await()?.token
            if (token != null) {
                cachedToken = token
                Result.success(token)
            } else Result.failure(Exception("Token alınamadı"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Logout
    fun signOut() {
        auth.signOut()
    }

    // Re-authenticate
    suspend fun reauthenticate(password: String): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(Exception("Kullanıcı oturumu yok"))
            
            user.reload().await() // Kullanıcıyı tazele

            val credential = EmailAuthProvider.getCredential(user.email!!, password)
            user.reauthenticate(credential).await()
            Result.success(Unit)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Re-auth: Mevcut şifre hatalı"))
        } catch (e: FirebaseAuthException) {
            if (e.errorCode == "ERROR_OPERATION_NOT_ALLOWED" || e.errorCode == "operation-not-allowed") {
                Result.failure(Exception("Re-auth: Firebase konsolunda işlem kısıtlı"))
            } else {
                Result.failure(Exception("Re-auth Firebase: ${e.errorCode}"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Re-auth Hata: ${e.message}"))
        }
    }

    // Update Email: yeni adrese doğrulama e-postası gönderir. E-posta, kullanıcı
    // bağlantıya tıklayana kadar değişmez.
    suspend fun verifyBeforeUpdateEmail(newEmail: String): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(Exception("Kullanıcı oturumu yok"))
            user.verifyBeforeUpdateEmail(newEmail).await()
            Result.success(Unit)
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.failure(Exception("Update: Bu e-posta adresi zaten kullanımda"))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Update: Geçersiz e-posta formatı"))
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            Result.failure(Exception("Update: Güvenlik gereği tekrar giriş yapmanız gerekiyor"))
        } catch (e: FirebaseAuthException) {
             if (e.errorCode == "ERROR_OPERATION_NOT_ALLOWED" || e.errorCode == "operation-not-allowed") {
                Result.failure(Exception("Update: E-posta güncelleme izni yok. (Firebase Konsolu -> Authentication -> Settings -> User actions -> 'Email enumeration protection' kapatmayı deneyin)"))
            } else {
                Result.failure(Exception("Update Firebase: ${e.errorCode}"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Update Hata: ${e.message}"))
        }
    }

    // Şifre Sıfırlama E-postası Gönder
    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Şifre Güncelleme
    suspend fun updatePassword(newPassword: String): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(Exception("Kullanıcı oturumu yok"))
            user.updatePassword(newPassword).await()
            Result.success(Unit)
        } catch (e: FirebaseAuthWeakPasswordException) {
            Result.failure(Exception("Şifre çok zayıf. Lütfen en az 6 karakterli daha güçlü bir şifre seçin."))
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            Result.failure(Exception("Güvenlik gereği tekrar giriş yapmanız gerekiyor."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
