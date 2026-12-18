package com.ktun.ailabapp.presentation.ui.screens.admin.registrations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonObject
import com.ktun.ailabapp.domain.repository.IAdminRepository
import com.ktun.ailabapp.util.NetworkResult
import com.ktun.ailabapp.util.str
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PendingRegistrationsUiState(
    val items: List<JsonObject> = emptyList(),
    val isLoading: Boolean = false,
    val busyUserId: String? = null,
    val errorMessage: String? = null,
    val message: String? = null
)

/** Kayıt kimliği: sözleşmede alan adı belirtilmediği için id/userId ikisini de dener. */
fun JsonObject.registrationId(): String? = str("id", "userId")

@HiltViewModel
class PendingRegistrationsViewModel @Inject constructor(
    private val adminRepository: IAdminRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PendingRegistrationsUiState())
    val uiState: StateFlow<PendingRegistrationsUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = adminRepository.getPendingRegistrations()) {
                is NetworkResult.Success ->
                    _uiState.update { it.copy(items = result.data ?: emptyList(), isLoading = false) }
                is NetworkResult.Error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun approve(userId: String) = act(userId) { adminRepository.approveRegistration(userId) }

    fun reject(userId: String) = act(userId) { adminRepository.rejectRegistration(userId) }

    private fun act(userId: String, call: suspend () -> NetworkResult<String>) {
        if (_uiState.value.busyUserId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyUserId = userId) }
            when (val result = call()) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            busyUserId = null,
                            message = result.data,
                            items = it.items.filterNot { item -> item.registrationId() == userId }
                        )
                    }
                }
                is NetworkResult.Error ->
                    _uiState.update { it.copy(busyUserId = null, message = result.message) }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun clearMessage() = _uiState.update { it.copy(message = null) }
}
