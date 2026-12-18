package com.ktun.ailabapp.presentation.ui.screens.admin.registrations

import com.ktun.ailabapp.presentation.ui.screens.admin.adminFieldColors
import com.ktun.ailabapp.presentation.ui.screens.admin.AdminTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.ktun.ailabapp.util.str

@Composable
fun PendingRegistrationsScreen(
    onNavigateBack: () -> Unit,
    viewModel: PendingRegistrationsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var rejectTarget by remember { mutableStateOf<JsonObject?>(null) }

    AdminMessageToast(state.message, viewModel::clearMessage)

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            AiLabTopBar(title = "Bekleyen Kayıtlar", onBackClick = onNavigateBack)

            AdminStateBox(
                isLoading = state.isLoading,
                errorMessage = state.errorMessage,
                isEmpty = state.items.isEmpty(),
                emptyText = "Onay bekleyen kayıt yok.",
                onRetry = viewModel::load
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.items, key = { it.registrationId() ?: it.hashCode() }) { item ->
                        val id = item.registrationId()
                        RegistrationCard(
                            item = item,
                            busy = id != null && state.busyUserId == id,
                            enabled = id != null && state.busyUserId == null,
                            onApprove = { id?.let(viewModel::approve) },
                            onReject = { rejectTarget = item }
                        )
                    }
                }
            }
        }
    }

    rejectTarget?.let { target ->
        val name = registrationName(target)
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Kaydı reddet") },
            text = {
                Text("$name adlı kullanıcının kaydı reddedilecek ve hesabı Firebase ile veritabanından kalıcı olarak silinecek. Bu işlem geri alınamaz.")
            },
            confirmButton = {
                AdminTextButton(onClick = {
                    target.registrationId()?.let(viewModel::reject)
                    rejectTarget = null
                }) { Text("Reddet ve Sil", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { AdminTextButton(onClick = { rejectTarget = null }) { Text("Vazgeç") } }
        )
    }
}

private fun registrationName(item: JsonObject): String =
    listOfNotNull(item.str("fullName", "name", "userName"), item.str("surname"))
        .joinToString(" ").ifBlank { item.str("email") ?: "Kullanıcı" }

@Composable
private fun RegistrationCard(
    item: JsonObject,
    busy: Boolean,
    enabled: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(registrationName(item), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            listOf(
                "E-posta" to item.str("email"),
                "Okul no" to item.str("schoolNumber", "studentNumber"),
                "Telefon" to item.str("phone", "phoneNumber"),
                "Kayıt tarihi" to item.str("createdAt", "requestedAt")?.take(10)
            ).forEach { (label, value) ->
                value?.let {
                    Text("$label: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onApprove, enabled = enabled, modifier = Modifier.weight(1f)) {
                    Text(if (busy) "İşleniyor…" else "Onayla")
                }
                OutlinedButton(onClick = onReject, enabled = enabled, modifier = Modifier.weight(1f)) {
                    Text("Reddet", color = if (enabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
