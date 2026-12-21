package com.ktun.ailabapp.presentation.ui.screens.admin.roles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonObject
import com.ktun.ailabapp.domain.repository.IAdminRepository
import com.ktun.ailabapp.util.NetworkResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RolesAdminUiState(
    val roles: List<JsonObject> = emptyList(),
    val isLoading: Boolean = false,
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val message: String? = null
)

@HiltViewModel
class RolesAdminViewModel @Inject constructor(
    private val adminRepository: IAdminRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RolesAdminUiState())
    val uiState: StateFlow<RolesAdminUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = adminRepository.getRoles()) {
                is NetworkResult.Success ->
                    _uiState.update { it.copy(roles = result.data ?: emptyList(), isLoading = false) }
                is NetworkResult.Error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun create(name: String, description: String) {
        if (name.isBlank()) { _uiState.update { it.copy(message = "Rol adı boş olamaz.") }; return }
        mutate { adminRepository.createRole(name, description) }
    }

    fun update(roleId: String, description: String) = mutate { adminRepository.updateRole(roleId, description) }

    fun delete(roleId: String) = mutate { adminRepository.deleteRole(roleId) }

    private fun mutate(call: suspend () -> NetworkResult<String>) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = call()
            _uiState.update { it.copy(isBusy = false, message = result.data ?: result.message) }
            if (result is NetworkResult.Success) load()
        }
    }

    fun clearMessage() = _uiState.update { it.copy(message = null) }
}
