package com.ktun.ailabapp.data.remote.dto.response

import com.google.gson.annotations.SerializedName

// API-Contract.md §7.6 — Raporlar

/** PeriodType: 0=Daily, 1=Weekly, 2=Monthly, 3=Quarterly, 4=Annual, 5=Custom */
/** ReportRequestStatus: 0=Pending, 1=Submitted, 2=UnderReview, 3=Approved, 4=Rejected */
data class ReportRequestResponse(
    @SerializedName("id") val id: String = "",
    @SerializedName("createdBy") val createdBy: String? = null,
    @SerializedName("createdByName") val createdByName: String? = null,
    @SerializedName("title") val title: String = "",
    @SerializedName("description") val description: String? = null,
    @SerializedName("requestedAt") val requestedAt: String? = null,
    @SerializedName("dueDate") val dueDate: String? = null,
    @SerializedName("periodType") val periodType: Int? = null,
    @SerializedName("periodStart") val periodStart: String? = null,
    @SerializedName("periodEnd") val periodEnd: String? = null,
    @SerializedName("status") val status: Int = 0,
    @SerializedName("targetProjects") val targetProjects: List<ReportTargetProject> = emptyList()
)

data class ReportTargetProject(
    @SerializedName("projectId") val projectId: String = "",
    @SerializedName("projectName") val projectName: String = "",
    @SerializedName("penaltyApplied") val penaltyApplied: Boolean = false,
    @SerializedName("hasSubmitted") val hasSubmitted: Boolean = false,
    /**
     * Sözleşme bu projenin aktif rapor id'sini belgelemiyor. Sunucu gönderirse onay/red ve PDF
     * açma butonları görünür; göndermezse bu alan null kalır ve butonlar gizlenir.
     */
    @SerializedName(value = "reportId", alternate = ["submittedReportId", "activeReportId", "latestReportId"])
    val reportId: String? = null
)

/** ReportStatus: 0=Draft, 1=Submitted, 2=UnderReview, 3=Approved, 4=Rejected, 5=Expired */
data class ReportResponse(
    @SerializedName("id") val id: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("description") val description: String? = null,
    @SerializedName("filePath") val filePath: String? = null,
    @SerializedName("periodType") val periodType: Int? = null,
    @SerializedName("periodStart") val periodStart: String? = null,
    @SerializedName("periodEnd") val periodEnd: String? = null,
    @SerializedName("submittedAt") val submittedAt: String? = null,
    @SerializedName("status") val status: Int = 0,
    @SerializedName("isActive") val isActive: Boolean = true,
    @SerializedName("projectId") val projectId: String? = null,
    @SerializedName("projectName") val projectName: String? = null,
    @SerializedName("requestId") val requestId: String? = null,
    @SerializedName("submittedBy") val submittedBy: String? = null,
    @SerializedName("submittedByName") val submittedByName: String? = null,
    @SerializedName("reviewedBy") val reviewedBy: String? = null,
    @SerializedName("reviewedByName") val reviewedByName: String? = null,
    @SerializedName("reviewedAt") val reviewedAt: String? = null,
    @SerializedName("reviewNotes") val reviewNotes: String? = null
)

data class ReportDownloadUrlResponse(
    @SerializedName("url") val url: String = ""
)
