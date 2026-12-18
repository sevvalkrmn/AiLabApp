package com.ktun.ailabapp.data.remote.dto.request

import com.google.gson.annotations.SerializedName

data class CreateFirebaseUserRequest(
    @SerializedName("email") val email: String,
    @SerializedName("temporaryPassword") val temporaryPassword: String
)

data class UpdateUserRequest(
    @SerializedName("phone") val phone: String,
    @SerializedName("surname") val surname: String? = null
)

/** 0 = Aktif, 1 = Pasif, 2 = Askıda, 3 = Onay bekliyor. */
data class UpdateUserStatusRequest(
    @SerializedName("status") val status: Int
)

data class CreateRoleRequest(
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String? = null
)

data class UpdateRoleRequest(
    @SerializedName("description") val description: String? = null
)

data class RegisterCardRequest(
    @SerializedName("userId") val userId: String,
    @SerializedName("cardUid") val cardUid: String
)
