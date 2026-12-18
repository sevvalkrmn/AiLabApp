package com.ktun.ailabapp.presentation.ui.screens.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ktun.ailabapp.data.remote.dto.request.CreateReportRequestBody
import com.ktun.ailabapp.data.remote.dto.response.ReportRequestResponse
import com.ktun.ailabapp.domain.repository.IProjectRepository
import com.ktun.ailabapp.domain.repository.IReportRepository
import com.ktun.ailabapp.util.NetworkResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Rapor listesindeki proje seçimi için (yalnızca Admin, istek oluştururken) */
data class ProjectOption(val id: String, val name: String)

data class ReportsUiState(
    val myRequests: List<ReportRequestResponse> = emptyList(),
    val adminRequests: List<ReportRequestResponse> = emptyList(),
    val projectOptions: List<ProjectOption> = emptyList(),
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: String? = null,
    /** Tek seferlik kullanıcı mesajı (Toast); gösterildikten sonra consumeMessage() çağrılır */
    val message: String? = null,
    /** PDF bağlantısı hazır olunca ekran tarayıcıda açar, sonra temizler. */
    val openUrl: String? = null
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val reportRepository: IReportRepository,
    private val projectRepository: IProjectRepository
) : ViewModel() {

    companion object {
        const val MAX_PDF_BYTES = 10 * 1024 * 1024
    }

    private val _uiState = MutableStateFlow(ReportsUiState())
    val uiState: StateFlow<ReportsUiState> = _uiState.asStateFlow()

    fun load(isAdmin: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            when (val result = reportRepository.getMyReportRequests()) {
                is NetworkResult.Success -> _uiState.update { it.copy(myRequests = result.data.orEmpty()) }
                is NetworkResult.Error -> _uiState.update { it.copy(error = result.message) }
                is NetworkResult.Loading -> {}
            }

            if (isAdmin) {
                when (val result = reportRepository.getAdminReportRequests()) {
                    is NetworkResult.Success -> _uiState.update { it.copy(adminRequests = result.data.orEmpty()) }
                    is NetworkResult.Error -> _uiState.update { it.copy(error = result.message) }
                    is NetworkResult.Loading -> {}
                }
            }

            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun loadProjectOptions() {
        if (_uiState.value.projectOptions.isNotEmpty()) return
        viewModelScope.launch {
            when (val result = projectRepository.getAllProjects()) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(projectOptions = result.data.orEmpty().map { p -> ProjectOption(p.id, p.name) })
                }
                is NetworkResult.Error -> _uiState.update { it.copy(message = result.message) }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun uploadReport(
        requestId: String,
        title: String,
        description: String?,
        fileName: String,
        pdfBytes: ByteArray,
        isAdmin: Boolean
    ) {
        // Sözleşme §10: .pdf, <= 10 MB ve geçerli %PDF- başlığı yüklemeden önce istemcide kontrol edilir
        val error = when {
            !fileName.endsWith(".pdf", ignoreCase = true) -> "Yalnızca PDF dosyası yükleyebilirsiniz."
            pdfBytes.size > MAX_PDF_BYTES -> "Dosya çok büyük (en fazla 10 MB)."
            pdfBytes.size < 5 || String(pdfBytes, 0, 5, Charsets.ISO_8859_1) != "%PDF-" -> "Seçilen dosya geçerli bir PDF değil."
            title.isBlank() -> "Rapor başlığı gerekli."
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(message = error) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = reportRepository.uploadReport(requestId, title.trim(), description, fileName, pdfBytes)) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, message = "Rapor yüklendi.") }
                    load(isAdmin)
                }
                is NetworkResult.Error -> _uiState.update { it.copy(isSubmitting = false, message = result.message) }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun createRequest(
        title: String,
        description: String?,
        dueDate: String?,
        targetAllProjects: Boolean,
        targetProjectIds: List<String>
    ) {
        if (title.isBlank()) {
            _uiState.update { it.copy(message = "Başlık gerekli.") }
            return
        }
        if (!targetAllProjects && targetProjectIds.isEmpty()) {
            _uiState.update { it.copy(message = "En az bir proje seçin ya da tüm projeleri hedefleyin.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val request = CreateReportRequestBody(
                title = title.trim(),
                description = description?.takeIf { it.isNotBlank() },
                dueDate = dueDate,
                targetAllProjects = targetAllProjects,
                targetProjectIds = if (targetAllProjects) null else targetProjectIds
            )
            when (val result = reportRepository.createReportRequest(request)) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, message = "Rapor isteği oluşturuldu.") }
                    load(isAdmin = true)
                }
                is NetworkResult.Error -> _uiState.update { it.copy(isSubmitting = false, message = result.message) }
                is NetworkResult.Loading -> {}
            }
        }
    }

    /** Admin: raporu onaylar/reddeder, ardından listeyi yeniler. */
    fun reviewReport(reportId: String, approve: Boolean, reason: String?) {
        if (!approve && reason.isNullOrBlank()) {
            _uiState.update { it.copy(message = "Reddetmek için gerekçe yazın.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = reportRepository.reviewReport(reportId, approve, reason)) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, message = if (approve) "Rapor onaylandı." else "Rapor reddedildi.") }
                    load(isAdmin = true)
                }
                is NetworkResult.Error -> _uiState.update { it.copy(isSubmitting = false, message = result.message) }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun openReportPdf(reportId: String) {
        viewModelScope.launch {
            when (val result = reportRepository.getDownloadUrl(reportId)) {
                is NetworkResult.Success -> _uiState.update { it.copy(openUrl = result.data) }
                is NetworkResult.Error -> _uiState.update { it.copy(message = result.message) }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun consumeOpenUrl() = _uiState.update { it.copy(openUrl = null) }

    fun showMessage(text: String) = _uiState.update { it.copy(message = text) }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }
}
