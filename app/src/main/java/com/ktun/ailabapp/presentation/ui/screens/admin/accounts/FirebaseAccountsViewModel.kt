package com.ktun.ailabapp.presentation.ui.screens.admin.accounts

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

data class FirebaseAccountsUiState(
    val migration: JsonObject? = null,
    val isLoading: Boolean = false,
    val isCreating: Boolean = false,
    val created: JsonObject? = null,
    val errorMessage: String? = null,
    val message: String? = null
)

@HiltViewModel
class FirebaseAccountsViewModel @Inject constructor(
    private val adminRepository: IAdminRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FirebaseAccountsUiState())
    val uiState: StateFlow<FirebaseAccountsUiState> = _uiState.asStateFlow()

    init { loadMigration() }

    fun loadMigration() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = adminRepository.getMigrationStatus()) {
                is NetworkResult.Success ->
                    _uiState.update { it.copy(migration = result.data, isLoading = false) }
                is NetworkResult.Error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun createUser(email: String, temporaryPassword: String) {
        if (_uiState.value.isCreating) return
        if (email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            _uiState.update { it.copy(message = "Geçerli bir e-posta girin.") }
            return
        }
        if (temporaryPassword.length < 6) {
            _uiState.update { it.copy(message = "Geçici şifre en az 6 karakter olmalı.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCreating = true, created = null) }
            when (val result = adminRepository.createFirebaseUser(email, temporaryPassword)) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(isCreating = false, created = result.data) }
                    loadMigration()
                }
                is NetworkResult.Error ->
                    _uiState.update { it.copy(isCreating = false, message = result.message) }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun clearMessage() = _uiState.update { it.copy(message = null) }
    fun clearCreated() = _uiState.update { it.copy(created = null) }
}
