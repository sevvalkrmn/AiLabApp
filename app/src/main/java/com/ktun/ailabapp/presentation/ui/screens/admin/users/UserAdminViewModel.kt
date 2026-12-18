package com.ktun.ailabapp.presentation.ui.screens.admin.users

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

data class UserAdminUiState(
    val isBusy: Boolean = false,
    val stats: JsonObject? = null,
    val statsLoading: Boolean = false,
    val statsError: String? = null
)

/** Kullanıcı detay panelindeki yönetici işlemleri (API-Contract 8.2 ve 8.5). */
@HiltViewModel
class UserAdminViewModel @Inject constructor(
    private val adminRepository: IAdminRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(UserAdminUiState())
    val uiState: StateFlow<UserAdminUiState> = _uiState.asStateFlow()

    fun updateUser(userId: String, phone: String, surname: String?, onResult: (Boolean, String) -> Unit) =
        run(onResult) { adminRepository.updateUser(userId, phone, surname) }

    fun updateStatus(userId: String, status: Int, onResult: (Boolean, String) -> Unit) =
        run(onResult) { adminRepository.updateUserStatus(userId, status) }

    fun registerCard(userId: String, cardUid: String, onResult: (Boolean, String) -> Unit) =
        run(onResult) { adminRepository.registerCard(userId, cardUid) }

    private fun run(onResult: (Boolean, String) -> Unit, call: suspend () -> NetworkResult<String>) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = call()
            _uiState.update { it.copy(isBusy = false) }
            onResult(result is NetworkResult.Success, result.data ?: result.message ?: "")
        }
    }

    fun loadStats(userId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(statsLoading = true, statsError = null, stats = null) }
            when (val result = adminRepository.getUserRoomStats(userId)) {
                is NetworkResult.Success ->
                    _uiState.update { it.copy(statsLoading = false, stats = result.data) }
                is NetworkResult.Error ->
                    _uiState.update { it.copy(statsLoading = false, statsError = result.message) }
                is NetworkResult.Loading -> {}
            }
        }
    }
}
