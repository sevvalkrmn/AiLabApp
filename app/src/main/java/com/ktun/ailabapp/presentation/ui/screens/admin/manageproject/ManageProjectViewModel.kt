package com.ktun.ailabapp.presentation.ui.screens.admin.manageproject

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ktun.ailabapp.data.model.User
import com.ktun.ailabapp.data.remote.dto.request.AddMemberRequest
import com.ktun.ailabapp.data.remote.dto.response.ProjectDetailResponse
import com.ktun.ailabapp.data.remote.dto.response.ProjectMember
import com.ktun.ailabapp.domain.repository.IProjectRepository
import com.ktun.ailabapp.domain.repository.IUserRepository
import com.ktun.ailabapp.util.NetworkResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ManageProjectState(
    val project: ProjectDetailResponse? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
    val availableUsers: List<User> = emptyList(),
    val showAddMemberDialog: Boolean = false,
    val memberToRemove: ProjectMember? = null,
    val showDeleteDialog: Boolean = false,
    val isProcessing: Boolean = false,
    val message: String? = null,
    val isDeleted: Boolean = false
)

@HiltViewModel
class ManageProjectViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val projectRepository: IProjectRepository,
    private val userRepository: IUserRepository
) : ViewModel() {

    private val projectId: String = savedStateHandle["projectId"] ?: ""

    private val _state = MutableStateFlow(ManageProjectState())
    val state: StateFlow<ManageProjectState> = _state.asStateFlow()

    init {
        loadProject()
    }

    fun loadProject() {
        viewModelScope.launch {
            // Proje zaten ekrandaysa (yenileme) içerik yerinde kalır, spinner çıkmaz.
            _state.update { it.copy(isLoading = it.project == null, error = null) }
            when (val result = projectRepository.getProjectDetail(projectId)) {
                is NetworkResult.Success -> _state.update {
                    it.copy(project = result.data, isLoading = false)
                }
                is NetworkResult.Error -> _state.update {
                    it.copy(isLoading = false, error = result.message)
                }
                else -> {}
            }
        }
    }

    private fun reloadFromServer() {
        projectRepository.invalidateProjectDetail(projectId)
        loadProject()
    }

    // --- Üye ekleme -------------------------------------------------------

    fun showAddMemberDialog() {
        _state.update { it.copy(showAddMemberDialog = true) }
        loadAvailableUsers()
    }

    fun hideAddMemberDialog() {
        _state.update { it.copy(showAddMemberDialog = false) }
    }

    private fun loadAvailableUsers() {
        viewModelScope.launch {
            when (val result = userRepository.getAllUsersAllPages()) {
                is NetworkResult.Success -> {
                    val memberIds = _state.value.project
                        ?.let { p -> (p.captains + p.members).map { it.userId }.toSet() }
                        .orEmpty()
                    _state.update {
                        it.copy(availableUsers = result.data.orEmpty().filter { user -> user.id !in memberIds })
                    }
                }
                is NetworkResult.Error -> _state.update { it.copy(message = result.message) }
                else -> {}
            }
        }
    }

    fun addMember(userId: String, role: String) {
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            when (val result = projectRepository.addMember(projectId, AddMemberRequest(userId, role))) {
                is NetworkResult.Success -> {
                    _state.update {
                        it.copy(isProcessing = false, showAddMemberDialog = false, message = "Üye eklendi")
                    }
                    reloadFromServer()
                }
                is NetworkResult.Error -> _state.update {
                    it.copy(isProcessing = false, message = result.message)
                }
                else -> _state.update { it.copy(isProcessing = false) }
            }
        }
    }

    // --- Üye çıkarma ------------------------------------------------------

    fun askRemoveMember(member: ProjectMember) {
        _state.update { it.copy(memberToRemove = member) }
    }

    fun cancelRemoveMember() {
        _state.update { it.copy(memberToRemove = null) }
    }

    fun confirmRemoveMember() {
        val member = _state.value.memberToRemove ?: return
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            when (val result = projectRepository.removeMember(projectId, member.userId)) {
                is NetworkResult.Success -> {
                    _state.update {
                        it.copy(isProcessing = false, memberToRemove = null, message = "Üye çıkarıldı")
                    }
                    reloadFromServer()
                }
                is NetworkResult.Error -> _state.update {
                    it.copy(isProcessing = false, memberToRemove = null, message = result.message)
                }
                else -> _state.update { it.copy(isProcessing = false) }
            }
        }
    }

    // --- Proje silme ------------------------------------------------------

    fun showDeleteDialog() {
        _state.update { it.copy(showDeleteDialog = true) }
    }

    fun hideDeleteDialog() {
        _state.update { it.copy(showDeleteDialog = false) }
    }

    fun confirmDeleteProject() {
        val stats = _state.value.project?.taskStatistics
        if (stats != null && stats.todo + stats.inProgress > 0) {
            _state.update {
                it.copy(
                    showDeleteDialog = false,
                    message = "Projeyi silemezsiniz: Tamamlanmamış (aktif) görevler var. Önce görevleri tamamlayın veya iptal edin."
                )
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            when (val result = projectRepository.deleteProject(projectId)) {
                is NetworkResult.Success -> {
                    projectRepository.invalidateProjectDetail(projectId)
                    _state.update { it.copy(isProcessing = false, showDeleteDialog = false, isDeleted = true) }
                }
                is NetworkResult.Error -> _state.update {
                    it.copy(isProcessing = false, showDeleteDialog = false, message = result.message)
                }
                else -> _state.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }
}
