package com.ktun.ailabapp.data.remote.api

import com.ktun.ailabapp.data.remote.dto.request.CreateReportRequestBody
import com.ktun.ailabapp.data.remote.dto.request.ReviewReportRequest
import com.ktun.ailabapp.data.remote.dto.response.PaginatedResponse
import com.ktun.ailabapp.data.remote.dto.response.ReportDownloadUrlResponse
import com.ktun.ailabapp.data.remote.dto.response.ReportRequestResponse
import com.ktun.ailabapp.data.remote.dto.response.ReportResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * API-Contract.md §7.6 — Raporlar & PDF yüklemeleri
 */
interface ReportApi {

    /** Kullanıcının projeleri için rapor istekleri */
    @GET("api/reports/requests/me")
    suspend fun getMyReportRequests(
        @Query("pageNumber") pageNumber: Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): Response<PaginatedResponse<ReportRequestResponse>>

    @GET("api/reports/requests/{id}")
    suspend fun getReportRequest(
        @Path("id") id: String
    ): Response<ReportRequestResponse>

    /**
     * PDF rapor yükle (yalnızca Proje Kaptanı).
     * Dosya .pdf, application/pdf ve en çok 10 MB olmalı; istemci tarafında yüklemeden önce kontrol edin.
     */
    @Multipart
    @POST("api/reports/upload")
    suspend fun uploadReport(
        @Part("requestId") requestId: RequestBody,
        @Part("title") title: RequestBody,
        @Part("description") description: RequestBody?,
        @Part pdfFile: MultipartBody.Part,
        @Part("periodType") periodType: RequestBody?,
        @Part("periodStart") periodStart: RequestBody?,
        @Part("periodEnd") periodEnd: RequestBody?
    ): Response<ReportResponse>

    @GET("api/reports/{id}")
    suspend fun getReport(
        @Path("id") id: String
    ): Response<ReportResponse>

    /** İmzalı Firebase Storage indirme bağlantısı */
    @GET("api/reports/{id}/download-url")
    suspend fun getDownloadUrl(
        @Path("id") id: String
    ): Response<ReportDownloadUrlResponse>

    // --- Yalnızca Admin ---

    @POST("api/reports/requests")
    suspend fun createReportRequest(
        @Body request: CreateReportRequestBody
    ): Response<ReportRequestResponse>

    @GET("api/reports/requests/admin")
    suspend fun getAdminReportRequests(
        @Query("pageNumber") pageNumber: Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): Response<PaginatedResponse<ReportRequestResponse>>

    @PUT("api/reports/{id}/review")
    suspend fun reviewReport(
        @Path("id") id: String,
        @Body request: ReviewReportRequest
    ): Response<ReportResponse>
}
