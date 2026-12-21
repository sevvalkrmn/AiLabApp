package com.ktun.ailabapp.data.remote.dto.request

import com.google.gson.annotations.SerializedName

// PUT /api/profile/update-phone: sözleşmede alan adı "phone" (zorunlu), "surname" isteğe bağlı
data class UpdatePhoneRequest(
    @SerializedName("phone") val phoneNumber: String,
    @SerializedName("surname") val surname: String? = null
)
