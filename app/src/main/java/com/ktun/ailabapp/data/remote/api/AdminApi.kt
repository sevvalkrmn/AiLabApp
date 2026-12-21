package com.ktun.ailabapp.data.remote.api

import com.ktun.ailabapp.data.remote.dto.request.CreateFirebaseUserRequest
import com.ktun.ailabapp.data.remote.dto.request.CreateRoleRequest
import com.ktun.ailabapp.data.remote.dto.request.RegisterCardRequest
import com.ktun.ailabapp.data.remote.dto.request.UpdateRoleRequest
import com.ktun.ailabapp.data.remote.dto.request.UpdateUserRequest
import com.ktun.ailabapp.data.remote.dto.request.UpdateUserStatusRequest
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * API-Contract.md bölüm 8 (Admin Management Endpoints).
 * Yanıtlar bilerek ResponseBody: sözleşmede bazı DTO alanları kesin tanımlı değil,
 * bu yüzden JSON'u repository içinde toleranslı biçimde okuyoruz.
 */
interface AdminApi {

    // 8.1 Kayıt onayları ve Firebase hesapları
    @GET("api/auth/admin/pending-registrations")
    suspend fun getPendingRegistrations(
        @Query("pageNumber") pageNumber: Int,
        @Query("pageSize") pageSize: Int
    ): Response<ResponseBody>

    @POST("api/auth/admin/registrations/{userId}/approve")
    suspend fun approveRegistration(@Path("userId") userId: String): Response<ResponseBody>

    @POST("api/auth/admin/registrations/{userId}/reject")
    suspend fun rejectRegistration(@Path("userId") userId: String): Response<ResponseBody>

    @POST("api/auth/admin/create-firebase-user")
    suspend fun createFirebaseUser(@Body request: CreateFirebaseUserRequest): Response<ResponseBody>

    @GET("api/auth/admin/migration-status")
    suspend fun getMigrationStatus(): Response<ResponseBody>

    // 8.2 Kullanıcılar
    @PUT("api/users/{id}")
    suspend fun updateUser(
        @Path("id") userId: String,
        @Body request: UpdateUserRequest
    ): Response<ResponseBody>

    @PUT("api/users/{id}/status")
    suspend fun updateUserStatus(
        @Path("id") userId: String,
        @Body request: UpdateUserStatusRequest
    ): Response<ResponseBody>

    // 8.3 Roller
    @GET("api/roles")
    suspend fun getRoles(): Response<ResponseBody>

    @POST("api/roles")
    suspend fun createRole(@Body request: CreateRoleRequest): Response<ResponseBody>

    @PUT("api/roles/{id}")
    suspend fun updateRole(
        @Path("id") roleId: String,
        @Body request: UpdateRoleRequest
    ): Response<ResponseBody>

    @DELETE("api/roles/{id}")
    suspend fun deleteRole(@Path("id") roleId: String): Response<ResponseBody>

    // 8.5 Oda kontrolleri
    @POST("api/rooms/register-card")
    suspend fun registerCard(@Body request: RegisterCardRequest): Response<ResponseBody>

    @GET("api/rooms/stats/user/{userId}")
    suspend fun getUserRoomStats(@Path("userId") userId: String): Response<ResponseBody>

    // 8.6 Öğrenci başvuruları
    @GET("api/applications")
    suspend fun getApplications(
        @Query("pageNumber") pageNumber: Int,
        @Query("pageSize") pageSize: Int
    ): Response<ResponseBody>

    @GET("api/applications/{id}")
    suspend fun getApplication(@Path("id") id: String): Response<ResponseBody>

    /** Gövde elle kurulur: açıkça `null` gönderilen alan sunucuda temizleniyor, Gson null'ı atlardı. */
    @PATCH("api/applications/{id}")
    suspend fun patchApplication(
        @Path("id") id: String,
        @Body body: RequestBody
    ): Response<ResponseBody>
}
