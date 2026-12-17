// data/remote/dto/response/ProjectDetailResponse.kt

package com.ktun.ailabapp.data.remote.dto.response

import com.google.gson.annotations.SerializedName
import com.ktun.ailabapp.data.model.UserProject

data class MyProjectsResponse(
    @SerializedName("id")
    val id: String = "",

    @SerializedName("name")
    val name: String = "",

    @SerializedName("description")
    val description: String? = null,

    @SerializedName("createdAt")
    val createdAt: String = "",

    @SerializedName("createdBy")
    val createdBy: String = "",

    @SerializedName("createdByName")
    val createdByName: String = "",

    // ✅ YENİ - Backend döndürüyor
    @SerializedName("memberCount")
    val memberCount: Int = 0,

    @SerializedName("taskCount")
    val taskCount: Int = 0,

    @SerializedName("captainNames")
    val captainNames: List<String> = emptyList(),

    @SerializedName("responsible")
    val responsible: String? = null,

    @SerializedName("responsibleName")
    val responsibleName: String? = null,

    // Sunucu döndürmez: ProjectRepository.getMyProjects, roleFilter=Captain çağrısıyla doldurur
    @SerializedName("userRole")
    val userRole: String? = null

)
// GET /api/projects/{id} için detaylı proje
data class ProjectDetailResponse(
    @SerializedName("id")
    val id: String = "",

    @SerializedName("name")
    val name: String = "",

    @SerializedName("description")
    val description: String? = null,

    @SerializedName("createdAt")
    val createdAt: String = "",

    @SerializedName("updatedAt")
    val updatedAt: String? = null,

    @SerializedName("createdBy")
    val createdBy: String? = null,

    @SerializedName("createdByName")
    val createdByName: String? = null,

    @SerializedName("responsible")
    val responsible: String? = null,

    @SerializedName("responsibleName")
    val responsibleName: String? = null,

    @SerializedName("memberCount")
    val memberCount: Int = 0,

    // Sözleşme (GET /api/projects/{id}): görev sayıları düz alanlar olarak gelir
    @SerializedName("taskCount")
    val taskCount: Int = 0,

    @SerializedName("todoTaskCount")
    val todoTaskCount: Int = 0,

    @SerializedName("inProgressTaskCount")
    val inProgressTaskCount: Int = 0,

    @SerializedName("doneTaskCount")
    val doneTaskCount: Int = 0,

    @SerializedName("cancelledTaskCount")
    val cancelledTaskCount: Int = 0,

    // Düz alanlardan [withTaskStatistics] ile doldurulur
    @SerializedName("taskStatistics")
    val taskStatistics: TaskStatistics = TaskStatistics(),

    @SerializedName("captains")
    val captains: List<ProjectMember> = emptyList(),

    @SerializedName("members")
    val members: List<ProjectMember> = emptyList(),

    @SerializedName("captainNames")
    val captainNames: List<String> = emptyList()
)

data class TaskStatistics(
    @SerializedName("total")
    val total: Int = 0,

    @SerializedName("todo")
    val todo: Int = 0,

    @SerializedName("inProgress")
    val inProgress: Int = 0,

    @SerializedName("done")
    val done: Int = 0
)

data class ProjectMember(
    @SerializedName("userId")
    val userId: String = "",
    @SerializedName("userName")
    val userName: String? = null,
    @SerializedName("surname")
    val surname: String? = null,
    @SerializedName("addedAt")
    val addedAt: String? = null,

    @SerializedName("fullName")
    val fullName: String = "İsimsiz",

    @SerializedName("email")
    val email: String = "",

    @SerializedName("avatarUrl")
    val avatarUrl: String? = null,

    @SerializedName("role")
    val role: String = "Member"
)

/**
 * Sözleşmedeki düz görev sayılarını (taskCount, todoTaskCount, ...) [TaskStatistics]'e çevirir.
 * Eski biçimde (iç içe taskStatistics) gelen yanıtlara dokunmaz.
 */
fun ProjectDetailResponse.withTaskStatistics(): ProjectDetailResponse {
    if (taskStatistics.total > 0 || taskCount == 0) return this
    return copy(
        taskStatistics = TaskStatistics(
            total = taskCount,
            todo = todoTaskCount,
            inProgress = inProgressTaskCount,
            done = doneTaskCount
        )
    )
}

// ✅ MAPPING FONKSIYONLARI

/**
 * ProjectDetailResponse → UserProject mapping
 * Kullanıcının bu projedeki rolünü belirler
 */
fun ProjectDetailResponse.toUserProject(userId: String): UserProject {
    // Kullanıcı captain'lar listesinde mi?
    val isCaptain = captains.any { it.userId == userId }

    // Kullanıcı members listesinde mi?
    val isMember = members.any { it.userId == userId }

    val role = when {
        isCaptain -> "Captain"
        isMember -> "Member"
        else -> null
    }

    return UserProject(
        id = id,
        name = name,
        role = role
    )
}

/**
 * MyProjectsResponse → UserProject mapping
 * userRole sunucudan gelmez, ProjectRepository doldurur
 */
fun MyProjectsResponse.toUserProject(): UserProject {
    return UserProject(
        id = id,
        name = name,
        role = userRole
    )
}