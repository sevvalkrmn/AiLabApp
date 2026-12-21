// data/remote/dto/response/ProfileResponse.kt

package com.ktun.ailabapp.data.remote.dto.response

import com.google.gson.annotations.SerializedName

data class ProfileResponse(
    val id: String,
    val email: String,
    @SerializedName("schoolNumber")
    val schoolNumber: String? = null,
    @SerializedName("fullName")
    val fullName: String,
    @SerializedName("surname")
    val surname: String = "",
    val phone: String? = null,
    @SerializedName("profileImageUrl")
    val profileImageUrl: String?,
    @SerializedName("totalScore")
    val totalScore: Double,
    val status: Int? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    @SerializedName("roles") // ✅ YENİ FIELD EKLE
    val roles: List<String> = emptyList()
)