package com.ktun.ailabapp.data.repository

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.ktun.ailabapp.data.remote.api.AdminApi
import com.ktun.ailabapp.data.remote.api.RoleApi
import com.ktun.ailabapp.data.remote.dto.request.AssignRoleRequest
import com.ktun.ailabapp.data.remote.dto.request.RemoveRoleRequest
import com.ktun.ailabapp.data.remote.dto.request.CreateFirebaseUserRequest
import com.ktun.ailabapp.data.remote.dto.request.CreateRoleRequest
import com.ktun.ailabapp.data.remote.dto.request.RegisterCardRequest
import com.ktun.ailabapp.data.remote.dto.request.UpdateRoleRequest
import com.ktun.ailabapp.data.remote.dto.request.UpdateUserRequest
import com.ktun.ailabapp.data.remote.dto.request.UpdateUserStatusRequest
import com.ktun.ailabapp.domain.repository.IAdminRepository
import com.ktun.ailabapp.util.NetworkResult
import com.ktun.ailabapp.util.httpStatusMessage
import com.ktun.ailabapp.util.serverMessageOrNull
import com.ktun.ailabapp.util.str
import com.ktun.ailabapp.util.toUserMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdminRepository @Inject constructor(
    private val adminApi: AdminApi,
    private val roleApi: RoleApi
) : IAdminRepository {

    private companion object {
        const val PAGE_SIZE = 50
        const val MAX_PAGES = 20
    }

    // ---- 8.1 ----

    override suspend fun getPendingRegistrations(): NetworkResult<List<JsonObject>> =
        loadAllPages("Bekleyen kayıtlar yüklenemedi") { page -> adminApi.getPendingRegistrations(page, PAGE_SIZE) }

    override suspend fun approveRegistration(userId: String): NetworkResult<String> =
        messageCall("Kayıt onaylanamadı", "Kayıt onaylandı.") { adminApi.approveRegistration(userId) }

    override suspend fun rejectRegistration(userId: String): NetworkResult<String> =
        messageCall("Kayıt reddedilemedi", "Kayıt reddedildi ve silindi.") { adminApi.rejectRegistration(userId) }

    override suspend fun createFirebaseUser(
        email: String,
        temporaryPassword: String
    ): NetworkResult<JsonObject> = objectCall("Firebase kullanıcısı oluşturulamadı") {
        adminApi.createFirebaseUser(CreateFirebaseUserRequest(email.trim(), temporaryPassword))
    }

    override suspend fun getMigrationStatus(): NetworkResult<JsonObject> =
        objectCall("Geçiş durumu alınamadı") { adminApi.getMigrationStatus() }

    // ---- 8.2 ----

    override suspend fun updateUser(userId: String, phone: String, surname: String?): NetworkResult<String> =
        messageCall("Kullanıcı güncellenemedi", "Kullanıcı bilgileri güncellendi.") {
            adminApi.updateUser(userId, UpdateUserRequest(phone.trim(), surname?.trim()?.takeIf { it.isNotEmpty() }))
        }

    override suspend fun updateUserStatus(userId: String, status: Int): NetworkResult<String> =
        messageCall("Durum güncellenemedi", "Kullanıcı durumu güncellendi.") {
            adminApi.updateUserStatus(userId, UpdateUserStatusRequest(status))
        }

    // ---- 8.3 ----

    override suspend fun getRoles(): NetworkResult<List<JsonObject>> = guarded("Roller yüklenemedi") {
        val response = adminApi.getRoles()
        val body = read(response)
        val json = body.json
        if (response.isSuccessful && json != null && json.isJsonArray) {
            NetworkResult.Success(json.asJsonArray.mapNotNull { it.takeIf { e -> e.isJsonObject }?.asJsonObject })
        } else failure(response, body, "Roller yüklenemedi")
    }

    override suspend fun createRole(name: String, description: String?): NetworkResult<String> =
        messageCall("Rol oluşturulamadı", "Rol oluşturuldu.") {
            adminApi.createRole(CreateRoleRequest(name.trim(), description?.trim()?.takeIf { it.isNotEmpty() }))
        }

    override suspend fun updateRole(roleId: String, description: String?): NetworkResult<String> =
        messageCall("Rol güncellenemedi", "Rol güncellendi.") {
            adminApi.updateRole(roleId, UpdateRoleRequest(description?.trim()))
        }

    override suspend fun deleteRole(roleId: String): NetworkResult<String> =
        messageCall("Rol silinemedi", "Rol silindi.") { adminApi.deleteRole(roleId) }

    override suspend fun assignRole(userId: String, roleName: String): NetworkResult<String> =
        roleCall("Rol atanamadı", "Rol atandı.") { roleApi.assignRole(AssignRoleRequest(userId, roleName)) }

    override suspend fun removeRole(userId: String, roleName: String): NetworkResult<String> =
        roleCall("Rol kaldırılamadı", "Rol kaldırıldı.") { roleApi.removeRole(RemoveRoleRequest(userId, roleName)) }

    private suspend fun roleCall(
        fallback: String,
        successMessage: String,
        call: suspend () -> Response<Unit>
    ): NetworkResult<String> = guarded(fallback) {
        val response = call()
        if (response.isSuccessful) NetworkResult.Success(successMessage)
        else NetworkResult.Error(
            serverMessageOrNull(response.errorBody()?.string()) ?: when (response.code()) {
                400, 404, 409 -> fallback
                else -> httpStatusMessage(response.code())
            }
        )
    }

    // ---- 8.5 ----

    override suspend fun registerCard(userId: String, cardUid: String): NetworkResult<String> =
        messageCall("Kart kaydedilemedi", "Kart kullanıcıya tanımlandı.") {
            adminApi.registerCard(RegisterCardRequest(userId, cardUid.trim()))
        }

    override suspend fun getUserRoomStats(userId: String): NetworkResult<JsonObject> =
        objectCall("Lab istatistiği alınamadı") { adminApi.getUserRoomStats(userId) }

    // ---- 8.6 ----

    override suspend fun getApplications(): NetworkResult<List<JsonObject>> =
        loadAllPages("Başvurular yüklenemedi") { page -> adminApi.getApplications(page, PAGE_SIZE) }

    override suspend fun getApplication(id: String): NetworkResult<JsonObject> =
        objectCall("Başvuru yüklenemedi") { adminApi.getApplication(id) }

    override suspend fun updateApplication(
        id: String,
        met: Boolean?,
        details: String?,
        team: String?,
        clear: Set<String>
    ): NetworkResult<JsonObject> = objectCall("Başvuru güncellenemedi") {
        val body = JSONObject()
        met?.let { body.put("met", it) }
        details?.let { body.put("details", it) }
        team?.let { body.put("team", it) }
        clear.forEach { body.put(it, JSONObject.NULL) }
        adminApi.patchApplication(id, body.toString().toRequestBody("application/json".toMediaType()))
    }

    // ---- yardımcılar ----

    private suspend fun <T> guarded(fallback: String, block: suspend () -> NetworkResult<T>): NetworkResult<T> =
        withContext(Dispatchers.IO) {
            try {
                block()
            } catch (e: Exception) {
                NetworkResult.Error(e.toUserMessage(fallback))
            }
        }

    private suspend fun loadAllPages(
        fallback: String,
        fetch: suspend (Int) -> Response<ResponseBody>
    ): NetworkResult<List<JsonObject>> = guarded(fallback) {
        val all = mutableListOf<JsonObject>()
        var page = 1
        while (page <= MAX_PAGES) {
            val response = fetch(page)
            val body = read(response)
            val json = body.json
            if (!response.isSuccessful || json == null || !json.isJsonObject) {
                return@guarded failure(response, body, fallback)
            }
            val root = json.asJsonObject
            val items = root.getAsJsonArray("items")
            items?.forEach { if (it.isJsonObject) all += it.asJsonObject }
            val hasNext = root.get("hasNext")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false
            if (!hasNext || items == null || items.size() == 0) break
            page++
        }
        NetworkResult.Success(all)
    }

    private suspend fun objectCall(
        fallback: String,
        call: suspend () -> Response<ResponseBody>
    ): NetworkResult<JsonObject> = guarded(fallback) {
        val response = call()
        val body = read(response)
        if (response.isSuccessful) {
            NetworkResult.Success(body.json?.takeIf { it.isJsonObject }?.asJsonObject ?: JsonObject())
        } else failure(response, body, fallback)
    }

    private suspend fun messageCall(
        fallback: String,
        successDefault: String,
        call: suspend () -> Response<ResponseBody>
    ): NetworkResult<String> = guarded(fallback) {
        val response = call()
        val body = read(response)
        if (response.isSuccessful) {
            val message = body.json?.takeIf { it.isJsonObject }?.asJsonObject?.str("message")
            NetworkResult.Success(message ?: successDefault)
        } else failure(response, body, fallback)
    }

    private class Parsed(val text: String?, val json: JsonElement?)

    /** Gövde yalnızca bir kez okunabildiği için başarı/hata gövdesini burada metne ve JSON'a çeviriyoruz. */
    private fun read(response: Response<ResponseBody>): Parsed {
        val text = (if (response.isSuccessful) response.body()?.string() else response.errorBody()?.string())
            ?.takeIf { it.isNotBlank() }
        val json = text?.let { runCatching { JsonParser.parseString(it) }.getOrNull() }
        return Parsed(text, json)
    }

    private fun failure(response: Response<ResponseBody>, body: Parsed, fallback: String): NetworkResult.Error {
        val serverMessage = serverMessageOrNull(body.text)
        return NetworkResult.Error(
            serverMessage ?: when (response.code()) {
                400, 404, 409 -> fallback
                else -> httpStatusMessage(response.code())
            }
        )
    }
}
