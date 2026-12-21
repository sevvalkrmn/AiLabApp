package com.ktun.ailabapp.data.remote.dto.request

import com.google.gson.annotations.SerializedName

// API-Contract.md §7.6 — Rapor istekleri (yalnızca Admin)

/** POST /api/reports/requests: targetAllProjects false ise targetProjectIds zorunlu */
data class CreateReportRequestBody(
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("dueDate") val dueDate: String? = null,
    @SerializedName("periodType") val periodType: Int? = null,
    @SerializedName("periodStart") val periodStart: String? = null,
    @SerializedName("periodEnd") val periodEnd: String? = null,
    @SerializedName("targetAllProjects") val targetAllProjects: Boolean = false,
    @SerializedName("targetProjectIds") val targetProjectIds: List<String>? = null
)

/** PUT /api/reports/{id}/review: status 3 (Approved) veya 4 (Rejected); 4 ise reason zorunlu */
data class ReviewReportRequest(
    @SerializedName("status") val status: Int,
    @SerializedName("reason") val reason: String? = null
)
