package com.ktun.ailabapp.data.repository

import com.ktun.ailabapp.data.remote.api.ReportApi
import com.ktun.ailabapp.data.remote.dto.request.CreateReportRequestBody
import com.ktun.ailabapp.data.remote.dto.request.ReviewReportRequest
import com.ktun.ailabapp.data.remote.dto.response.ReportRequestResponse
import com.ktun.ailabapp.data.remote.dto.response.ReportResponse
import com.ktun.ailabapp.domain.repository.IReportRepository
import com.ktun.ailabapp.util.NetworkResult
import com.ktun.ailabapp.util.httpStatusMessage
import com.ktun.ailabapp.util.serverMessageOrNull
import com.ktun.ailabapp.util.toUserMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportRepository @Inject constructor(
    private val reportApi: ReportApi
) : IReportRepository {

    private companion object {
        const val PAGE_SIZE = 50
        const val MAX_PAGES = 10
    }

    override suspend fun getMyReportRequests(): NetworkResult<List<ReportRequestResponse>> =
        loadAllPages { page -> reportApi.getMyReportRequests(page, PAGE_SIZE) }

    override suspend fun getAdminReportRequests(): NetworkResult<List<ReportRequestResponse>> =
        loadAllPages { page -> reportApi.getAdminReportRequests(page, PAGE_SIZE) }

    private suspend fun loadAllPages(
        fetch: suspend (Int) -> Response<com.ktun.ailabapp.data.remote.dto.response.PaginatedResponse<ReportRequestResponse>>
    ): NetworkResult<List<ReportRequestResponse>> = withContext(Dispatchers.IO) {
        try {
            val all = mutableListOf<ReportRequestResponse>()
            var page = 1
            while (page <= MAX_PAGES) {
                val response = fetch(page)
                if (!response.isSuccessful) {
                    return@withContext NetworkResult.Error(errorMessage(response, "Rapor istekleri yüklenemedi"))
                }
                val body = response.body() ?: break
                all += body.items
                if (!body.hasNext) break
                page++
            }
            NetworkResult.Success(all)
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }

    override suspend fun createReportRequest(
        request: CreateReportRequestBody
    ): NetworkResult<ReportRequestResponse> = withContext(Dispatchers.IO) {
        try {
            val response = reportApi.createReportRequest(request)
            val body = response.body()
            if (response.isSuccessful && body != null) NetworkResult.Success(body)
            else NetworkResult.Error(errorMessage(response, "Rapor isteği oluşturulamadı"))
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }

    override suspend fun uploadReport(
        requestId: String,
        title: String,
        description: String?,
        fileName: String,
        pdfBytes: ByteArray
    ): NetworkResult<ReportResponse> = withContext(Dispatchers.IO) {
        try {
            val text = "text/plain".toMediaType()
            val file = MultipartBody.Part.createFormData(
                "pdfFile", fileName, pdfBytes.toRequestBody("application/pdf".toMediaType())
            )
            val response = reportApi.uploadReport(
                requestId = requestId.toRequestBody(text),
                title = title.toRequestBody(text),
                description = description?.takeIf { it.isNotBlank() }?.toRequestBody(text),
                pdfFile = file,
                periodType = null,
                periodStart = null,
                periodEnd = null
            )
            val body = response.body()
            if (response.isSuccessful && body != null) NetworkResult.Success(body)
            else NetworkResult.Error(
                when (response.code()) {
                    403 -> "Rapor yüklemek için bu projenin kaptanı olmanız gerekiyor."
                    413 -> "Dosya çok büyük (en fazla 10 MB)."
                    else -> errorMessage(response, "Rapor yüklenemedi")
                }
            )
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }

    override suspend fun reviewReport(
        reportId: String,
        approve: Boolean,
        reason: String?
    ): NetworkResult<ReportResponse> = withContext(Dispatchers.IO) {
        try {
            val request = ReviewReportRequest(
                status = if (approve) 3 else 4,
                reason = if (approve) null else reason?.trim()
            )
            val response = reportApi.reviewReport(reportId, request)
            val body = response.body()
            if (response.isSuccessful && body != null) NetworkResult.Success(body)
            else NetworkResult.Error(errorMessage(response, "Rapor değerlendirilemedi"))
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }

    override suspend fun getDownloadUrl(reportId: String): NetworkResult<String> = withContext(Dispatchers.IO) {
        try {
            val response = reportApi.getDownloadUrl(reportId)
            val url = response.body()?.url
            if (response.isSuccessful && !url.isNullOrBlank()) NetworkResult.Success(url)
            else NetworkResult.Error(errorMessage(response, "İndirme bağlantısı alınamadı"))
        } catch (e: Exception) {
            NetworkResult.Error(e.toUserMessage())
        }
    }

    /** Sözleşmedeki { "message" } varsa onu, yoksa duruma göre genel mesajı döner. */
    private fun errorMessage(response: Response<*>, fallback: String): String {
        val serverMessage = serverMessageOrNull(response.errorBody()?.string())
        return serverMessage ?: when (response.code()) {
            400, 404 -> fallback
            else -> httpStatusMessage(response.code())
        }
    }
}
