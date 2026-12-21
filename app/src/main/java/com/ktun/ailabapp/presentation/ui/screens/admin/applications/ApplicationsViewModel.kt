package com.ktun.ailabapp.presentation.ui.screens.admin.applications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonObject
import com.ktun.ailabapp.domain.repository.IAdminRepository
import com.ktun.ailabapp.util.NetworkResult
import com.ktun.ailabapp.util.bool
import com.ktun.ailabapp.util.str
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ApplicationsUiState(
    val items: List<JsonObject> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val selected: JsonObject? = null,
    val isDetailLoading: Boolean = false,
    val isSaving: Boolean = false,
    val message: String? = null
)

fun JsonObject.applicationId(): String? = str("id", "applicationId")

@HiltViewModel
class ApplicationsViewModel @Inject constructor(
    private val adminRepository: IAdminRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ApplicationsUiState())
    val uiState: StateFlow<ApplicationsUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = adminRepository.getApplications()) {
                is NetworkResult.Success ->
                    _uiState.update { it.copy(items = result.data ?: emptyList(), isLoading = false) }
                is NetworkResult.Error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                is NetworkResult.Loading -> {}
            }
        }
    }

    /** Listedeki özet satırı hemen gösterilir, tam kayıt gelince üzerine yazılır. */
    fun open(item: JsonObject) {
        val id = item.applicationId() ?: return
        _uiState.update { it.copy(selected = item, isDetailLoading = true) }
        viewModelScope.launch {
            when (val result = adminRepository.getApplication(id)) {
                is NetworkResult.Success ->
                    _uiState.update { s ->
                        if (s.selected?.applicationId() == id) s.copy(selected = result.data, isDetailLoading = false) else s
                    }
                is NetworkResult.Error ->
                    _uiState.update { it.copy(isDetailLoading = false, message = result.message) }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun close() = _uiState.update { it.copy(selected = null, isDetailLoading = false) }

    /** Yalnızca değişen alanlar gönderilir; boşaltılan alan sunucuda temizlenir. */
    fun save(met: Boolean, details: String, team: String) {
        val current = _uiState.value.selected ?: return
        val id = current.applicationId() ?: return
        if (_uiState.value.isSaving) return

        val oldDetails = current.str("details").orEmpty()
        val oldTeam = current.str("team").orEmpty()
        val clear = buildSet {
            if (details.isBlank() && oldDetails.isNotBlank()) add("details")
            if (team.isBlank() && oldTeam.isNotBlank()) add("team")
        }
        val newMet = met.takeIf { it != (current.bool("met") ?: false) }
        val newDetails = details.trim().takeIf { it.isNotEmpty() && it != oldDetails }
        val newTeam = team.trim().takeIf { it.isNotEmpty() && it != oldTeam }

        if (newMet == null && newDetails == null && newTeam == null && clear.isEmpty()) {
            _uiState.update { it.copy(message = "Değişiklik yok.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            when (val result = adminRepository.updateApplication(id, newMet, newDetails, newTeam, clear)) {
                is NetworkResult.Success -> {
                    val updated = result.data
                    _uiState.update { s ->
                        s.copy(
                            isSaving = false,
                            message = "Başvuru güncellendi.",
                            selected = updated?.takeIf { it.size() > 0 } ?: s.selected,
                            items = s.items.map { if (it.applicationId() == id && updated != null && updated.size() > 0) updated else it }
                        )
                    }
                    load()
                }
                is NetworkResult.Error ->
                    _uiState.update { it.copy(isSaving = false, message = result.message) }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun clearMessage() = _uiState.update { it.copy(message = null) }
}
