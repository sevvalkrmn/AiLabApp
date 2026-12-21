package com.ktun.ailabapp.presentation.ui.screens.admin.roles

import com.ktun.ailabapp.presentation.ui.screens.admin.adminFieldColors
import com.ktun.ailabapp.presentation.ui.screens.admin.AdminTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.gson.JsonObject
import com.ktun.ailabapp.presentation.ui.components.navigation.AiLabTopBar
import com.ktun.ailabapp.presentation.ui.screens.admin.AdminMessageToast
import com.ktun.ailabapp.presentation.ui.screens.admin.AdminStateBox
import com.ktun.ailabapp.util.int
import com.ktun.ailabapp.util.str

@Composable
fun RolesAdminScreen(
    onNavigateBack: () -> Unit,
    viewModel: RolesAdminViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<JsonObject?>(null) }
    var deleteTarget by remember { mutableStateOf<JsonObject?>(null) }

    AdminMessageToast(state.message, viewModel::clearMessage)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreate = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) { Text("Yeni Rol") }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            AiLabTopBar(title = "Roller", onBackClick = onNavigateBack)

            AdminStateBox(
                isLoading = state.isLoading,
                errorMessage = state.errorMessage,
                isEmpty = state.roles.isEmpty(),
                emptyText = "Tanımlı rol yok.",
                onRetry = viewModel::load
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.roles, key = { it.str("id") ?: it.hashCode() }) { role ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(role.str("name") ?: "-", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                role.str("description")?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                role.str("permissions")?.let {
                                    Text("Yetkiler: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "Kullanıcı sayısı: ${role.int("userCount") ?: 0}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AdminTextButton(onClick = { editTarget = role }, enabled = !state.isBusy) { Text("Düzenle") }
                                    AdminTextButton(onClick = { deleteTarget = role }, enabled = !state.isBusy) {
                                        Text("Sil", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        RoleFormDialog(
            title = "Yeni Rol",
            initialName = "",
            nameEditable = true,
            initialDescription = "",
            onDismiss = { showCreate = false },
            onConfirm = { name, description -> viewModel.create(name, description); showCreate = false }
        )
    }

    editTarget?.let { role ->
        RoleFormDialog(
            title = "Rolü Düzenle",
            initialName = role.str("name") ?: "",
            nameEditable = false,
            initialDescription = role.str("description") ?: "",
            onDismiss = { editTarget = null },
            onConfirm = { _, description ->
                role.str("id")?.let { viewModel.update(it, description) }
                editTarget = null
            }
        )
    }

    deleteTarget?.let { role ->
        val users = role.int("userCount") ?: 0
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Rolü sil") },
            text = {
                Text(
                    if (users > 0) "\"${role.str("name")}\" rolü $users kullanıcıya atanmış; sunucu silmeye izin vermeyecektir. Yine de denensin mi?"
                    else "\"${role.str("name")}\" rolü silinecek."
                )
            },
            confirmButton = {
                AdminTextButton(onClick = {
                    role.str("id")?.let(viewModel::delete)
                    deleteTarget = null
                }) { Text("Sil", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { AdminTextButton(onClick = { deleteTarget = null }) { Text("Vazgeç") } }
        )
    }
}

@Composable
private fun RoleFormDialog(
    title: String,
    initialName: String,
    nameEditable: Boolean,
    initialDescription: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
        colors = adminFieldColors(),
                    value = name, onValueChange = { name = it }, label = { Text("Rol adı") },
                    singleLine = true, enabled = nameEditable, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
        colors = adminFieldColors(),
                    value = description, onValueChange = { description = it },
                    label = { Text("Açıklama") }, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            AdminTextButton(onClick = { onConfirm(name, description) }, enabled = name.isNotBlank()) { Text("Kaydet") }
        },
        dismissButton = { AdminTextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}
