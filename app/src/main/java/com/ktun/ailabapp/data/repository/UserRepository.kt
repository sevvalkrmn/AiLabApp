package com.ktun.ailabapp.data.repository

import com.ktun.ailabapp.data.model.User
import com.ktun.ailabapp.data.remote.api.UsersApi
import com.ktun.ailabapp.data.remote.dto.response.toUser
import com.ktun.ailabapp.domain.repository.IUserRepository
import com.ktun.ailabapp.util.Logger
import com.ktun.ailabapp.util.NetworkResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(
    private val usersApi: UsersApi,
    private val projectRepository: ProjectRepository
) : IUserRepository {

    private companion object {
        const val ALL_USERS_PAGE_SIZE = 50
        const val MAX_PAGES = 100
    }

    override suspend fun getAllUsers(
        pageNumber: Int,
        pageSize: Int
    ): NetworkResult<List<User>> = withContext(Dispatchers.IO) {
        try {
            val response = usersApi.getAllUsers(pageNumber, pageSize)

            when {
                response.code() == 401 -> {
                    NetworkResult.Error("Oturum süresi doldu")
                }
                response.isSuccessful && response.body() != null -> {
                    val users = response.body()!!.items.map { it.toUser() }
                    NetworkResult.Success(users)
                }
                else -> {
                    NetworkResult.Error("Kullanıcılar yüklenemedi: ${response.code()}")
                }
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.message ?: "Bilinmeyen hata")
        }
    }

    override suspend fun getAllUsersAllPages(): NetworkResult<List<User>> = withContext(Dispatchers.IO) {
        try {
            val users = mutableListOf<User>()
            var page = 1

            while (page <= MAX_PAGES) {
                val response = usersApi.getAllUsers(page, ALL_USERS_PAGE_SIZE)

                if (response.code() == 401) return@withContext NetworkResult.Error("Oturum süresi doldu")
                val body = response.body()
                if (!response.isSuccessful || body == null) {
                    return@withContext NetworkResult.Error("Kullanıcılar yüklenemedi: ${response.code()}")
                }

                users += body.items.map { it.toUser() }

                val hasMore = when {
                    body.items.isEmpty() -> false
                    body.totalPages > 0 -> page < body.totalPages
                    body.totalCount > 0 -> users.size < body.totalCount
                    else -> body.items.size >= ALL_USERS_PAGE_SIZE
                }
                if (!hasMore) break
                page++
            }

            NetworkResult.Success(users)
        } catch (e: Exception) {
            NetworkResult.Error(e.message ?: "Bilinmeyen hata")
        }
    }

    override suspend fun getUserById(userId: String): NetworkResult<User> = withContext(Dispatchers.IO) {
        try {
            Logger.d("Fetching user: $userId", tag = "UserRepository")

            val response = usersApi.getUserById(userId)

            when {
                response.code() == 401 -> {
                    NetworkResult.Error("Oturum süresi doldu")
                }
                response.code() == 403 -> {
                    NetworkResult.Error("Bu kullanıcıyı görme yetkiniz yok")
                }
                response.code() == 404 -> {
                    NetworkResult.Error("Kullanıcı bulunamadı")
                }
                response.isSuccessful && response.body() != null -> {
                    var user = response.body()!!.toUser().copy(id = userId)

                    when (val projectsResult = projectRepository.getUserProjects(userId)) {
                        is NetworkResult.Success -> {
                            user = user.copy(projects = projectsResult.data)
                        }
                        else -> {}
                    }

                    NetworkResult.Success(user)
                }
                else -> {
                    NetworkResult.Error("Kullanıcı yüklenemedi: ${response.code()}")
                }
            }
        } catch (e: Exception) {
            Logger.e("Error: ${e.message}", throwable = e, tag = "UserRepository")
            NetworkResult.Error(e.message ?: "Bilinmeyen hata")
        }
    }

    override suspend fun updateUserProfileImage(
        userId: String,
        imageUrl: String
    ): NetworkResult<String> = withContext(Dispatchers.IO) {
        try {
            val request = com.ktun.ailabapp.data.remote.dto.request.UpdateProfileImageRequest(imageUrl)
            val response = usersApi.updateUserProfileImage(userId, request)

            if (response.isSuccessful && response.body() != null) {
                NetworkResult.Success(response.body()!!.url)
            } else {
                NetworkResult.Error("Fotoğraf güncellenemedi: ${response.code()}")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.message ?: "Bilinmeyen hata")
        }
    }

    override suspend fun deleteUser(userId: String): NetworkResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = usersApi.deleteUser(userId)
            if (response.isSuccessful) {
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error("Kullanıcı silinemedi: ${response.code()}")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.message ?: "Bilinmeyen hata")
        }
    }
}
