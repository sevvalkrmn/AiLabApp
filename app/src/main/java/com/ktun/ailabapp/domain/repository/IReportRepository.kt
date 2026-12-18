package com.ktun.ailabapp.domain.repository

import com.ktun.ailabapp.data.remote.dto.request.CreateReportRequestBody
import com.ktun.ailabapp.data.remote.dto.response.ReportRequestResponse
import com.ktun.ailabapp.data.remote.dto.response.ReportResponse
import com.ktun.ailabapp.util.NetworkResult

interface IReportRepository {
    /** Kullanıcının projeleri için gelen rapor istekleri */
    suspend fun getMyReportRequests(): NetworkResult<List<ReportRequestResponse>>

    /** Admin'in oluşturduğu rapor istekleri */
    suspend fun getAdminReportRequests(): NetworkResult<List<ReportRequestResponse>>

    suspend fun createReportRequest(request: CreateReportRequestBody): NetworkResult<ReportRequestResponse>

    /** PDF rapor yükler (yalnızca proje kaptanı). Boyut/tür kontrolü çağıran tarafta yapılır. */
    suspend fun uploadReport(
        requestId: String,
        title: String,
        description: String?,
        fileName: String,
        pdfBytes: ByteArray
    ): NetworkResult<ReportResponse>

    /** Admin: raporu onaylar (3) ya da reddeder (4, gerekçe zorunlu). */
    suspend fun reviewReport(reportId: String, approve: Boolean, reason: String?): NetworkResult<ReportResponse>

    /** Rapor PDF'i için imzalı indirme bağlantısı */
    suspend fun getDownloadUrl(reportId: String): NetworkResult<String>
}
