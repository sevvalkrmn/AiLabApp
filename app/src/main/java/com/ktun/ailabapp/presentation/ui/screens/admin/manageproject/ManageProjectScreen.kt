package com.ktun.ailabapp.presentation.ui.screens.admin.manageproject

import com.ktun.ailabapp.presentation.ui.screens.admin.adminFieldColors
import com.ktun.ailabapp.presentation.ui.screens.admin.AdminTextButton
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ktun.ailabapp.R
import com.ktun.ailabapp.data.model.User
import com.ktun.ailabapp.data.remote.dto.response.ProjectMember
import com.ktun.ailabapp.presentation.ui.components.buttons.AiLabButton
import com.ktun.ailabapp.presentation.ui.components.buttons.AiLabButtonSize
import com.ktun.ailabapp.presentation.ui.components.buttons.AiLabButtonVariant
import com.ktun.ailabapp.presentation.ui.components.navigation.AiLabTopBar
import com.ktun.ailabapp.ui.theme.AiLabTheme
import com.ktun.ailabapp.ui.theme.AppSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageProjectScreen(
    onNavigateBack: () -> Unit,
    viewModel: ManageProjectViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.isDeleted) {
        if (state.isDeleted) onNavigateBack()
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            AiLabTopBar(
                title = state.project?.name ?: "Proje Yönetimi",
                onBackClick = onNavigateBack
            )

            val project = state.project
            when {
                state.isLoading && project == null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AiLabTheme.headlineColor)
                    }
                }

                state.error != null && project == null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                ImageVector.vectorResource(id = R.drawable.ic_warning),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(AppSpacing.lg))
                            Text(
                                text = state.error ?: "Hata oluştu",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.height(AppSpacing.lg))
                            AiLabButton(
                                text = "Tekrar Dene",
                                onClick = { viewModel.loadProject() },
                                fillWidth = false
                            )
                        }
                    }
                }

                project != null -> {
                    val members = project.captains + project.members
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = AppSpacing.xl,
                            end = AppSpacing.xl,
                            top = AppSpacing.xl,
                            bottom = AppSpacing.xxxl
                        )
                    ) {
                        if (!project.description.isNullOrBlank()) {
                            item {
                                Text(
                                    text = project.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        item {
                            Spacer(Modifier.height(AppSpacing.lg))
                            if (!project.responsibleName.isNullOrBlank()) {
                                Text(
                                    text = "Sorumlu: ${project.responsibleName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(AppSpacing.xs))
                            }
                            AiLabButton(
                                text = "Projeyi Düzenle",
                                onClick = { viewModel.showEditDialog() },
                                variant = AiLabButtonVariant.Secondary,
                                size = AiLabButtonSize.Small,
                                fillWidth = false
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = AppSpacing.xl),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Üyeler",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AiLabTheme.headlineColor,
                                    modifier = Modifier.weight(1f)
                                )
                                AiLabButton(
                                    text = "Üye Ekle",
                                    onClick = { viewModel.showAddMemberDialog() },
                                    size = AiLabButtonSize.Small,
                                    fillWidth = false,
                                    leadingIcon = {
                                        Icon(
                                            ImageVector.vectorResource(id = R.drawable.ic_person_add),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                            }
                            Spacer(Modifier.height(AppSpacing.xs))
                        }

                        items(members.size) { index ->
                            Column {
                                MemberManageRow(
                                    member = members[index],
                                    onRemove = { viewModel.askRemoveMember(members[index]) },
                                    onChangeRole = { viewModel.askChangeRole(members[index]) }
                                )
                                if (index < members.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }

                        item { DangerZone(onDelete = { viewModel.showDeleteDialog() }) }
                    }
                }
            }
        }
    }

    if (state.showAddMemberDialog) {
        AddMemberDialog(
            availableUsers = state.availableUsers,
            isProcessing = state.isProcessing,
            onDismiss = { viewModel.hideAddMemberDialog() },
            onConfirm = { userId, role -> viewModel.addMember(userId, role) }
        )
    }

    state.memberToRemove?.let { member ->
        ConfirmDialog(
            title = "Üyeyi Çıkar",
            message = "\"${member.fullName}\" adlı üyeyi projeden çıkarmak istediğinize emin misiniz?",
            confirmText = "Çıkar",
            isProcessing = state.isProcessing,
            onDismiss = { viewModel.cancelRemoveMember() },
            onConfirm = { viewModel.confirmRemoveMember() }
        )
    }

    if (state.showEditDialog) {
        state.project?.let { project ->
            EditProjectDialog(
                project = project,
                users = state.allUsers,
                isProcessing = state.isProcessing,
                onDismiss = { viewModel.hideEditDialog() },
                onConfirm = { name, description, responsibleId -> viewModel.saveProject(name, description, responsibleId) }
            )
        }
    }

    state.memberToChangeRole?.let { member ->
        val toCaptain = member.role != "Captain"
        AlertDialog(
            onDismissRequest = { if (!state.isProcessing) viewModel.cancelChangeRole() },
            title = { Text("Proje rolünü değiştir") },
            text = {
                Text(
                    if (toCaptain) "\"${member.fullName}\" kaptan yapılacak. Projede en fazla bir kaptan olabilir; mevcut kaptan varsa sunucu işlemi reddeder (bunun yerine kaptan değişimini kullanın)."
                    else "\"${member.fullName}\" kaptanlıktan çıkarılıp üye yapılacak."
                )
            },
            confirmButton = {
                AdminTextButton(onClick = { viewModel.confirmChangeRole() }, enabled = !state.isProcessing) { Text("Onayla") }
            },
            dismissButton = {
                AdminTextButton(onClick = { viewModel.cancelChangeRole() }, enabled = !state.isProcessing) { Text("Vazgeç") }
            }
        )
    }

    if (state.showDeleteDialog) {
        ConfirmDialog(
            title = "Projeyi Sil",
            message = "\"${state.project?.name.orEmpty()}\" projesini silmek istediğinize emin misiniz? Bu işlem geri alınamaz. Aktif görevler varsa silme işlemi engellenir.",
            confirmText = "Sil",
            isProcessing = state.isProcessing,
            onDismiss = { viewModel.hideDeleteDialog() },
            onConfirm = { viewModel.confirmDeleteProject() }
        )
    }
}

@Composable
private fun MemberManageRow(member: ProjectMember, onRemove: () -> Unit, onChangeRole: () -> Unit) {
    val isCaptain = member.role == "Captain"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(vertical = AppSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = member.fullName,
                style = MaterialTheme.typography.bodyLarge,
                color = AiLabTheme.headlineColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = member.email,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        AdminTextButton(onClick = onChangeRole) {
            Text(if (isCaptain) "Üye yap" else "Kaptan yap")
        }

        if (isCaptain) {
            // Kaptan projeden çıkarılamaz.
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "Kaptan",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.xxs)
                )
            }
        } else {
            IconButton(onClick = onRemove) {
                Icon(
                    ImageVector.vectorResource(id = R.drawable.ic_person_remove),
                    contentDescription = "Üyeyi çıkar",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun DangerZone(onDelete: () -> Unit) {
    Column(modifier = Modifier.padding(top = AppSpacing.xxxl)) {
        Text(
            text = "Tehlikeli Bölge",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error
        )
        Spacer(Modifier.height(AppSpacing.xs))
        Text(
            text = "Proje silindiğinde geri alınamaz. Tamamlanmamış görevi olan projeler silinemez.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(AppSpacing.lg))
        AiLabButton(
            text = "Projeyi Sil",
            onClick = onDelete,
            variant = AiLabButtonVariant.Danger,
            leadingIcon = {
                Icon(
                    ImageVector.vectorResource(id = R.drawable.ic_delete),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        )
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            AiLabButton(
                text = confirmText,
                onClick = onConfirm,
                variant = AiLabButtonVariant.Danger,
                size = AiLabButtonSize.Medium,
                isLoading = isProcessing,
                fillWidth = false
            )
        },
        dismissButton = {
            AiLabButton(
                text = "İptal",
                onClick = onDismiss,
                variant = AiLabButtonVariant.Ghost,
                size = AiLabButtonSize.Medium,
                enabled = !isProcessing,
                fillWidth = false
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMemberDialog(
    availableUsers: List<User>,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (userId: String, role: String) -> Unit
) {
    var selectedUser by remember { mutableStateOf<User?>(null) }
    var selectedRole by remember { mutableStateOf("Member") }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        title = { Text("Üye Ekle") },
        text = {
            Column {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
        colors = adminFieldColors(),
                        value = selectedUser?.fullName ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kullanıcı Seç") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        if (availableUsers.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Eklenebilecek kullanıcı yok") },
                                onClick = {},
                                enabled = false
                            )
                        } else {
                            availableUsers.forEach { user ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(user.fullName, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                user.email,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        selectedUser = user
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(AppSpacing.lg))

                Text(
                    text = "Rol",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(AppSpacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    FilterChip(
                        selected = selectedRole == "Member",
                        onClick = { selectedRole = "Member" },
                        label = { Text("Üye") }
                    )
                    FilterChip(
                        selected = selectedRole == "Captain",
                        onClick = { selectedRole = "Captain" },
                        label = { Text("Kaptan") }
                    )
                }

                if (selectedRole == "Captain") {
                    Spacer(Modifier.height(AppSpacing.sm))
                    Text(
                        text = "Projede zaten bir kaptan varsa eklenemez.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            AiLabButton(
                text = "Ekle",
                onClick = { selectedUser?.let { onConfirm(it.id, selectedRole) } },
                enabled = selectedUser != null,
                isLoading = isProcessing,
                size = AiLabButtonSize.Medium,
                fillWidth = false
            )
        },
        dismissButton = {
            AiLabButton(
                text = "İptal",
                onClick = onDismiss,
                variant = AiLabButtonVariant.Ghost,
                size = AiLabButtonSize.Medium,
                enabled = !isProcessing,
                fillWidth = false
            )
        }
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProjectDialog(
    project: com.ktun.ailabapp.data.remote.dto.response.ProjectDetailResponse,
    users: List<User>,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, responsibleId: String?) -> Unit
) {
    var name by remember { mutableStateOf(project.name) }
    var description by remember { mutableStateOf(project.description.orEmpty()) }
    var responsibleId by remember { mutableStateOf(project.responsible) }
    var expanded by remember { mutableStateOf(false) }
    val responsibleLabel = users.firstOrNull { it.id == responsibleId }?.fullName
        ?: project.responsibleName.takeIf { responsibleId != null && responsibleId == project.responsible }
        ?: "Sorumlu yok"

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        title = { Text("Projeyi Düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
        colors = adminFieldColors(),
                    value = name, onValueChange = { if (it.length <= 200) name = it },
                    label = { Text("Proje adı") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
        colors = adminFieldColors(),
                    value = description, onValueChange = { if (it.length <= 1000) description = it },
                    label = { Text("Açıklama") }, maxLines = 4, modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
        colors = adminFieldColors(),
                        value = responsibleLabel, onValueChange = {}, readOnly = true,
                        label = { Text("Sorumlu") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Sorumlu yok") },
                            onClick = { responsibleId = null; expanded = false }
                        )
                        users.forEach { user ->
                            DropdownMenuItem(
                                text = { Text(user.fullName) },
                                onClick = { responsibleId = user.id; expanded = false }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            AdminTextButton(onClick = { onConfirm(name, description, responsibleId) }, enabled = name.isNotBlank() && !isProcessing) {
                Text(if (isProcessing) "Kaydediliyor…" else "Kaydet")
            }
        },
        dismissButton = { AdminTextButton(onClick = onDismiss, enabled = !isProcessing) { Text("Vazgeç") } }
    )
}
