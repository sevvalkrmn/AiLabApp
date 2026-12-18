package com.ktun.ailabapp.domain.repository

import com.google.gson.JsonObject
import com.ktun.ailabapp.util.NetworkResult

/** Yönetici paneli uçları (API-Contract.md bölüm 8). */
interface IAdminRepository {
    // 8.1
    suspend fun getPendingRegistrations(): NetworkResult<List<JsonObject>>
    suspend fun approveRegistration(userId: String): NetworkResult<String>
    suspend fun rejectRegistration(userId: String): NetworkResult<String>
    suspend fun createFirebaseUser(email: String, temporaryPassword: String): NetworkResult<JsonObject>
    suspend fun getMigrationStatus(): NetworkResult<JsonObject>

    // 8.2
    suspend fun updateUser(userId: String, phone: String, surname: String?): NetworkResult<String>
    suspend fun updateUserStatus(userId: String, status: Int): NetworkResult<String>

    // 8.3
    suspend fun getRoles(): NetworkResult<List<JsonObject>>
    suspend fun createRole(name: String, description: String?): NetworkResult<String>
    suspend fun updateRole(roleId: String, description: String?): NetworkResult<String>
    suspend fun deleteRole(roleId: String): NetworkResult<String>

    suspend fun assignRole(userId: String, roleName: String): NetworkResult<String>
    suspend fun removeRole(userId: String, roleName: String): NetworkResult<String>

    // 8.5
    suspend fun registerCard(userId: String, cardUid: String): NetworkResult<String>
    suspend fun getUserRoomStats(userId: String): NetworkResult<JsonObject>

    // 8.6
    suspend fun getApplications(): NetworkResult<List<JsonObject>>
    suspend fun getApplication(id: String): NetworkResult<JsonObject>

    /** null verilen alan dokunulmaz; clear listesindeki alanlar sunucuda temizlenir. */
    suspend fun updateApplication(
        id: String,
        met: Boolean?,
        details: String?,
        team: String?,
        clear: Set<String> = emptySet()
    ): NetworkResult<JsonObject>
}
