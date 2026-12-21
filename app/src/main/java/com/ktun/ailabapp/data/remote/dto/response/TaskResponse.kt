package com.ktun.ailabapp.data.remote.dto.response

import com.google.gson.annotations.SerializedName

data class TaskResponse(
    @SerializedName("id")
    val id: String = "",

    @SerializedName("title")
    val title: String = "İsimsiz Görev",

    @SerializedName("description")
    val description: String? = null,

    @SerializedName("status")
    public val _status: Int = 0,  // ← Backend'den 0..3 geliyor (0=Todo, 1=InProgress, 2=Done, 3=Cancelled)

    @SerializedName("projectId")
    val projectId: String? = null,

    @SerializedName("projectName")
    val projectName: String = "Proje",

    @SerializedName("assignedTo")
    val assignedTo: AssignedUser? = null,

    @SerializedName("assigneeId")
    val assigneeId: String? = null,
    @SerializedName("assigneeName")
    val assigneeName: String? = null,
    @SerializedName("createdBy")
    val createdBy: String? = null,
    @SerializedName("createdByName")
    val createdByName: String? = null,
    @SerializedName("completedAt")
    val completedAt: String? = null,

    @SerializedName("dueDate")
    val dueDate: String? = null,

    @SerializedName("createdAt")
    val createdAt: String? = null,

    @SerializedName("updatedAt")
    val updatedAt: String? = null,

    @SerializedName("score")
    val score: Double? = null // ✅ YENİ: Görev puanı
) {
    // Status'u String'e çevir
    val status: String
        get() = when (_status) {
            0 -> "Todo"
            1 -> "InProgress"
            2 -> "Done"
            3 -> "Cancelled"
            else -> "Todo"
        }

}

data class AssignedUser(
    @SerializedName("userId")
    val userId: String = "",

    @SerializedName("fullName")
    val fullName: String = "İsimsiz",

    @SerializedName("avatarUrl")
    val avatarUrl: String? = null
)