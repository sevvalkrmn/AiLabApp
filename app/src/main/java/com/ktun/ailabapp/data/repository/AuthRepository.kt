package com.ktun.ailabapp.data.repository

import com.ktun.ailabapp.util.toUserMessage
import android.net.Uri
import com.google.gson.Gson
import com.ktun.ailabapp.data.local.datastore.PreferencesManager
import com.ktun.ailabapp.data.remote.api.AuthApi
import com.ktun.ailabapp.data.remote.dto.request.FirebaseLoginRequest
import com.ktun.ailabapp.data.remote.dto.request.UpdateEmailRequest
import com.ktun.ailabapp.data.remote.dto.request.UpdatePhoneRequest
import com.ktun.ailabapp.data.remote.dto.request.UpdateProfileImageRequest
import com.ktun.ailabapp.data.remote.dto.response.AuthResponse
import com.ktun.ailabapp.data.remote.dto.response.LeaderboardUserResponse
import com.ktun.ailabapp.data.remote.dto.response.ProfileResponse
import com.ktun.ailabapp.domain.repository.IAuthRepository
import com.ktun.ailabapp.util.CacheEntry
import com.ktun.ailabapp.util.FirebaseAuthManager
import com.ktun.ailabapp.util.FirebaseStorageHelper
import com.ktun.ailabapp.util.Logger
import com.ktun.ailabapp.util.BlockedReason
import com.ktun.ailabapp.util.NetworkResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val preferencesManager: PreferencesManager,
    private val authManager: FirebaseAuthManager,
    private val notificationRepository: NotificationRepository,
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository
) : IAuthRepository {

    private companion object {
        const val PROFILE_TTL_MS = 5 * 60 * 1000L
        const val LEADERBOARD_TTL_MS = 5 * 60 * 1000L
        const val AVATARS_TTL_MS = 30 * 60 * 1000L
    }

    @Volatile private var profileCache: CacheEntry<ProfileResponse>? = null
    // Uygulama açılışında Home/Projeler/Profil ViewModel'leri aynı anda profil ister;
    // kilit sayesinde yalnızca biri ağa gider, diğerleri önbellekten döner.
    private val profileFetchLock = Mutex()
    @Volatile private var leaderboardCache: CacheEntry<List<LeaderboardUserResponse>>? = null
    @Volatile private var defaultAvatarsCache: CacheEntry<List<String>>? = null

    fun clearCache() {
        profileCache = null
        leaderboardCache = null
        defaultAvatarsCache = null
    }

    override fun invalidateProfileCache() {
        profileCache = null
    }

    override suspend fun completeRegistration(
        idToken: String,
        fullName: String,
        surname: String,
        username: String,
        email: String,
        schoolNumber: String,
        phone: String
    ): NetworkResult<AuthResponse> = withContext(Dispatchers.IO) {
        try {
            val request = FirebaseLoginRequest(
                idToken = idToken,
                fullName = fullName,
                surname = surname,
                userName = username,
                schoolNumber = schoolNumber,
                phoneNumber = phone
            )

            val response = authApi.loginFirebase(request)

            if (response.isSuccessful && response.body() != null) {
                val authResponse = response.body()!!

                val userId = authResponse.actualUserId
                if (userId.isBlank()) {
                    return@withContext NetworkResult.Error("Backend hatası: Kullanıcı ID bulunamadı")
                }

                preferencesManager.saveUserData(
                    userId = userId,
                    email = authResponse.email ?: email,
                    firstName = authResponse.fullName ?: fullName,
                    lastName = authResponse.surname ?: surname,
                    phone = authResponse.phoneNumber ?: phone
                )

                // Kayit basarili — FCM token'i backend'e kaydet
                notificationRepository.registerFcmToken()

                NetworkResult.Success(authResponse)
            } else {
                val errorMessage = when (response.code()) {
                    400 -> "Geçersiz bilgiler"
                    409 -> "Bu email adresi zaten kayıtlı"
                    else -> "Backend Kayıt başarısız: ${response.code()}"
                }
                NetworkResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }

    suspend fun register(
        fullName: String,
        surname: String,
        username: String,
        email: String,
        schoolNumber: String,
        phone: String,
        password: String
    ): NetworkResult<AuthResponse> = withContext(Dispatchers.IO) {
        try {
            val firebaseResult = authManager.signUp(email, password)
            val idToken = firebaseResult.getOrElse {
                return@withContext NetworkResult.Error("Firebase Kayıt Hatası: ${it.message}")
            }

            completeRegistration(idToken, fullName, surname, username, email, schoolNumber, phone)
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }

    override suspend fun logout() {
        // Sunucu çağrıları token hâlâ geçerliyken yapılmalı: önce FCM token'ı sil,
        // sonra sunucu logout, en son Firebase signOut. Biri hata verse de diğerleri çalışır.
        try {
            notificationRepository.unregisterFcmToken()
        } catch (e: Exception) {
            Logger.e("Çıkışta FCM token silinemedi", e, "AuthRepository")
        }
        try {
            authApi.logout()
        } catch (e: Exception) {
            Logger.e("Çıkışta sunucu logout başarısız", e, "AuthRepository")
        }
        try {
            authManager.signOut()
        } finally {
            clearCache()
            projectRepository.clearCache()
            taskRepository.clearCache()
            preferencesManager.clearAllData()
        }
    }

    override suspend fun login(
        email: String,
        password: String,
        rememberMe: Boolean
    ): NetworkResult<AuthResponse> = withContext(Dispatchers.IO) {
        try {
            val firebaseResult = authManager.signIn(email, password)
            val idToken = firebaseResult.getOrElse {
                return@withContext NetworkResult.Error(it.message ?: "Giriş başarısız")
            }

            val request = FirebaseLoginRequest(idToken = idToken)
            val response = authApi.loginFirebase(request)

            // API-Contract.md §10: 202 Accepted ve 403 (Pending/Inactive) "giriş başarılı" değildir.
            blockedLoginResult(response.code(), response.body(), response)?.let { blocked ->
                authManager.signOut()
                return@withContext blocked
            }

            if (response.isSuccessful && response.body() != null) {
                val authResponse = response.body()!!

                val userId = authResponse.actualUserId
                if (userId.isBlank()) {
                    return@withContext NetworkResult.Error("Backend hatası: Kullanıcı ID eksik")
                }

                preferencesManager.saveRememberMe(rememberMe)

                preferencesManager.saveUserData(
                    userId = userId,
                    email = authResponse.email ?: email,
                    firstName = authResponse.fullName ?: "",
                    lastName = authResponse.surname ?: "",
                    phone = authResponse.phoneNumber ?: ""
                )

                // Login basarili — FCM token'i backend'e kaydet
                notificationRepository.registerFcmToken()

                NetworkResult.Success(authResponse)
            } else {
                NetworkResult.Error("Giriş başarısız: ${response.code()}")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }

    /**
     * login-firebase yanıtı hesabın henüz kullanılamadığını söylüyorsa kullanıcıya gösterilecek
     * mesajı döner, normal girişse null.
     */
    private fun blockedLoginResult(
        code: Int,
        body: AuthResponse?,
        response: retrofit2.Response<AuthResponse>
    ): NetworkResult.AccountBlocked? {
        if (code != 202 && code != 403 && body?.requiresApproval != true) return null

        val status = body?.status ?: if (!response.isSuccessful) {
            try {
                Gson().fromJson(response.errorBody()?.string(), AuthResponse::class.java)?.status
            } catch (e: Exception) {
                null
            }
        } else null

        return when {
            code == 202 || body?.requiresApproval == true || status.equals("Pending", ignoreCase = true) ->
                NetworkResult.AccountBlocked(BlockedReason.PENDING, "Hesabınız admin onayı bekliyor. Onaylandığında giriş yapabilirsiniz.")
            status.equals("Inactive", ignoreCase = true) ->
                NetworkResult.AccountBlocked(BlockedReason.INACTIVE, "Hesabınız devre dışı. Lütfen yönetici ile iletişime geçin.")
            else -> NetworkResult.AccountBlocked(BlockedReason.FORBIDDEN, "Bu hesapla giriş yapma yetkiniz yok.")
        }
    }

    override suspend fun updateEmail(password: String, newEmail: String): NetworkResult<Unit> = withContext(Dispatchers.IO) {
        try {
            // 1. Re-authenticate
            val reauthResult = authManager.reauthenticate(password)
            if (reauthResult.isFailure) {
                return@withContext NetworkResult.Error(reauthResult.exceptionOrNull()?.message ?: "Kimlik doğrulama başarısız")
            }

            // 2. Yeni adrese doğrulama e-postası gönder. Firebase e-postayı, kullanıcı
            // bağlantıya tıklayana kadar değiştirmez; backend senkronu bu yüzden burada
            // yapılmaz, profil yüklenirken syncEmailWithFirebase ile yapılır.
            val verifyResult = authManager.verifyBeforeUpdateEmail(newEmail)
            if (verifyResult.isFailure) {
                return@withContext NetworkResult.Error(verifyResult.exceptionOrNull()?.message ?: "Doğrulama e-postası gönderilemedi")
            }

            NetworkResult.Success(Unit)
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }

    // Kullanıcı yeni adresini doğruladıysa Firebase'deki e-posta değişmiştir; backend'i
    // (PUT /api/profile/update-email) buna eşitle. Aynı adres için yalnızca bir kez denenir.
    @Volatile private var emailSyncAttemptedFor: String? = null

    private suspend fun syncEmailWithFirebase(profile: ProfileResponse): ProfileResponse {
        // Önce Firebase kullanıcısını tazele: doğrulama bağlantısına tıklandıysa e-posta ancak
        // reload() sonrası değişmiş görünür.
        val user = authManager.reloadCurrentUser() ?: return profile
        val firebaseEmail = user.email?.takeIf { it.isNotBlank() } ?: return profile
        if (firebaseEmail.equals(profile.email, ignoreCase = true)) return profile
        // Backend, Firebase'de doğrulanmamış e-postayı 401 ile reddeder: hiç denemeden geç.
        if (!user.isEmailVerified) return profile
        // Aynı adres için süreç başına tek deneme: başarısız olursa her profil yüklemesinde tekrarlama.
        if (firebaseEmail == emailSyncAttemptedFor) return profile
        emailSyncAttemptedFor = firebaseEmail

        // Backend e-postayı token'daki claim'lerden doğrular; eski token'da yeni adres yoktur.
        authManager.forceRefreshIdToken()

        return try {
            val response = authApi.updateEmail(UpdateEmailRequest(newEmail = firebaseEmail))
            if (response.isSuccessful) profile.copy(email = firebaseEmail) else profile
        } catch (e: Exception) {
            Logger.e("E-posta senkronizasyonu başarısız", e, "AuthRepository")
            profile
        }
    }

    override suspend fun changePassword(oldPassword: String, newPassword: String): NetworkResult<Unit> = withContext(Dispatchers.IO) {
        try {
            // 1. Eski şifre ile doğrulama (Re-auth)
            val reauthResult = authManager.reauthenticate(oldPassword)
            if (reauthResult.isFailure) {
                return@withContext NetworkResult.Error(reauthResult.exceptionOrNull()?.message ?: "Kimlik doğrulama başarısız")
            }

            // 2. Yeni şifreyi Firebase'de güncelle
            val updateResult = authManager.updatePassword(newPassword)
            if (updateResult.isFailure) {
                return@withContext NetworkResult.Error(updateResult.exceptionOrNull()?.message ?: "Şifre güncelleme hatası")
            }

            NetworkResult.Success(Unit)
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }

    override suspend fun updatePhone(newPhone: String): NetworkResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val request = UpdatePhoneRequest(phoneNumber = newPhone)
            val response = authApi.updatePhone(request)

            if (response.isSuccessful) {
                profileCache = null
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error("Telefon güncelleme hatası: ${response.code()}")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }

    override suspend fun getProfile(): NetworkResult<ProfileResponse> = withContext(Dispatchers.IO) {
        profileCache?.let { if (it.isValid(PROFILE_TTL_MS)) return@withContext NetworkResult.Success(it.data) }

        profileFetchLock.withLock {
            // Kilidi beklerken başka bir çağrı önbelleği doldurmuş olabilir.
            profileCache?.let { if (it.isValid(PROFILE_TTL_MS)) return@withContext NetworkResult.Success(it.data) }

            try {
                val response = authApi.getProfile()

                when {
                    response.code() == 401 -> {
                        NetworkResult.Error("Oturum süresi doldu")
                    }
                    response.isSuccessful && response.body() != null -> {
                        val profile = syncEmailWithFirebase(response.body()!!)
                        profileCache = CacheEntry(profile)
                        NetworkResult.Success(profile)
                    }
                    else -> {
                        NetworkResult.Error("Profil bilgileri alınamadı")
                    }
                }
            } catch (e: Exception) {
                NetworkResult.Error(e.toUserMessage())
            }
        }
    }

    override suspend fun uploadAndUpdateProfileImage(
        userId: String,
        imageUri: Uri
    ): NetworkResult<ProfileResponse> = withContext(Dispatchers.IO) {
        try {
            val uploadResult = FirebaseStorageHelper.uploadProfileImage(userId, imageUri)

            if (uploadResult.isFailure) {
                return@withContext NetworkResult.Error("Fotoğraf yüklenemedi")
            }

            val downloadUrl = uploadResult.getOrNull()!!
            val request = UpdateProfileImageRequest(profileImageUrl = downloadUrl)
            val response = authApi.updateProfileImage(request)

            if (response.isSuccessful && response.body() != null) {
                profileCache = null
                NetworkResult.Success(response.body()!!)
            } else {
                NetworkResult.Error("Profil fotoğrafı güncellenemedi")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }

    override suspend fun selectDefaultAvatar(avatarUrl: String): NetworkResult<ProfileResponse> = withContext(Dispatchers.IO) {
        try {
            val request = UpdateProfileImageRequest(profileImageUrl = avatarUrl)
            val response = authApi.updateProfileImage(request)

            if (response.isSuccessful && response.body() != null) {
                profileCache = null
                NetworkResult.Success(response.body()!!)
            } else {
                NetworkResult.Error("Avatar seçimi başarısız")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }

    override suspend fun getDefaultAvatars(): NetworkResult<List<String>> = withContext(Dispatchers.IO) {
        defaultAvatarsCache?.let { if (it.isValid(AVATARS_TTL_MS)) return@withContext NetworkResult.Success(it.data) }

        try {
            val response = authApi.getDefaultAvatars()
            if (response.isSuccessful && response.body() != null) {
                val avatarUrls = response.body()!!.avatarUrls
                defaultAvatarsCache = CacheEntry(avatarUrls)
                NetworkResult.Success(avatarUrls)
            } else {
                NetworkResult.Error("Avatarlar yüklenemedi")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }

    override suspend fun getLeaderboard(): NetworkResult<List<LeaderboardUserResponse>> = withContext(Dispatchers.IO) {
        leaderboardCache?.let { if (it.isValid(LEADERBOARD_TTL_MS)) return@withContext NetworkResult.Success(it.data) }

        try {
            val response = authApi.getLeaderboard()
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!
                leaderboardCache = CacheEntry(data)
                NetworkResult.Success(data)
            } else {
                NetworkResult.Error("Leaderboard yüklenemedi")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }
}