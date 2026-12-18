package com.ktun.ailabapp.presentation.ui.screens.admin.users

import com.ktun.ailabapp.presentation.ui.screens.admin.adminFieldColors
import com.ktun.ailabapp.presentation.ui.screens.admin.AdminTextButton
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ktun.ailabapp.data.model.User
import com.ktun.ailabapp.util.str

private val statusOptions = listOf(0 to "Aktif", 1 to "Pasif", 2 to "Askıda", 3 to "Onay bekliyor")

private fun toast(context: android.content.Context, text: String) =
    Toast.makeText(context, text, Toast.LENGTH_LONG).show()

/** PUT /api/users/{id}: telefon (zorunlu) ve soyad. */
@Composable
fun EditUserInfoDialog(
    user: User,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    viewModel: UserAdminViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var phone by remember { mutableStateOf(user.phoneNumber.orEmpty()) }
    var surname by remember { mutableStateOf(user.surname.orEmpty()) }

    AlertDialog(
        onDismissRequest = { if (!state.isBusy) onDismiss() },
        title = { Text("Bilgileri Düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
        colors = adminFieldColors(),
                    value = phone, onValueChange = { phone = it }, label = { Text("Telefon") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
        colors = adminFieldColors(),
                    value = surname, onValueChange = { surname = it }, label = { Text("Soyad") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            AdminTextButton(
                enabled = phone.isNotBlank() && !state.isBusy,
                onClick = {
                    viewModel.updateUser(user.id, phone, surname) { ok, message ->
                        toast(context, message)
                        if (ok) { onSaved(); onDismiss() }
                    }
                }
            ) { Text(if (state.isBusy) "Kaydediliyor…" else "Kaydet") }
        },
        dismissButton = { AdminTextButton(onClick = onDismiss, enabled = !state.isBusy) { Text("Vazgeç") } }
    )
}

/** PUT /api/users/{id}/status: Aktif / Pasif / Askıda / Onay bekliyor. */
@Composable
fun UserStatusDialog(
    user: User,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    viewModel: UserAdminViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selected by remember { mutableIntStateOf(user.status ?: 0) }

    AlertDialog(
        onDismissRequest = { if (!state.isBusy) onDismiss() },
        title = { Text("Hesap Durumu") },
        text = {
            Column {
                Text(
                    "Pasif veya askıdaki kullanıcının oturumu bir sonraki istekte düşer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                statusOptions.forEach { (value, label) ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected == value,
                            onClick = { selected = value },
                            colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.onSurface)
                        )
                        Text(label, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        },
        confirmButton = {
            AdminTextButton(
                enabled = !state.isBusy && selected != (user.status ?: 0),
                onClick = {
                    viewModel.updateStatus(user.id, selected) { ok, message ->
                        toast(context, message)
                        if (ok) { onSaved(); onDismiss() }
                    }
                }
            ) { Text(if (state.isBusy) "Kaydediliyor…" else "Kaydet") }
        },
        dismissButton = { AdminTextButton(onClick = onDismiss, enabled = !state.isBusy) { Text("Vazgeç") } }
    )
}

/** POST /api/rooms/register-card: kart UID'sini elle girerek kullanıcıya tanımlar. */
@Composable
fun RegisterCardDialog(
    user: User,
    onDismiss: () -> Unit,
    viewModel: UserAdminViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var uid by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!state.isBusy) onDismiss() },
        title = { Text("Kartı Elle Tanımla") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${user.fullName} için kart UID değerini girin (en fazla 50 karakter).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
        colors = adminFieldColors(),
                    value = uid, onValueChange = { if (it.length <= 50) uid = it },
                    label = { Text("Kart UID") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            AdminTextButton(
                enabled = uid.isNotBlank() && !state.isBusy,
                onClick = {
                    viewModel.registerCard(user.id, uid) { ok, message ->
                        toast(context, message)
                        if (ok) onDismiss()
                    }
                }
            ) { Text(if (state.isBusy) "Kaydediliyor…" else "Kaydet") }
        },
        dismissButton = { AdminTextButton(onClick = onDismiss, enabled = !state.isBusy) { Text("Vazgeç") } }
    )
}

/** GET /api/rooms/stats/user/{userId}: toplam süre ve son giriş. */
@Composable
fun UserLabStatsDialog(
    user: User,
    onDismiss: () -> Unit,
    viewModel: UserAdminViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(user.id) { viewModel.loadStats(user.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lab İstatistiği") },
        text = {
            when {
                state.statsLoading -> CircularProgressIndicator()
                state.statsError != null -> Text(state.statsError!!, color = MaterialTheme.colorScheme.error)
                state.stats != null -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(user.fullName, color = MaterialTheme.colorScheme.onSurface)
                    Text("Toplam süre: ${state.stats!!.str("totalTimeSpent") ?: "-"}", color = MaterialTheme.colorScheme.onSurface)
                    Text("Son giriş: ${state.stats!!.str("lastEntryDate") ?: "Henüz giriş yok"}", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        },
        confirmButton = { AdminTextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}

/** Sistem rollerini (Admin, Member...) kullanıcıya atar veya kaldırır. */
@Composable
fun UserRolesDialog(
    user: User,
    onDismiss: () -> Unit,
    onChanged: () -> Unit,
    viewModel: UserAdminViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(user.id) { viewModel.loadRoles(user.roles) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sistem Rolleri") },
        text = {
            when {
                state.rolesLoading -> CircularProgressIndicator()
                state.rolesError != null -> Text(state.rolesError!!, color = MaterialTheme.colorScheme.error)
                else -> Column {
                    Text(
                        "${user.fullName} için rolleri işaretleyin. Değişiklik anında uygulanır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    state.allRoles.forEach { role ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = role in state.userRoles,
                                enabled = !state.isBusy,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = MaterialTheme.colorScheme.onSurface,
                                    checkmarkColor = MaterialTheme.colorScheme.surface
                                ),
                                onCheckedChange = { checked ->
                                    viewModel.setRole(user.id, role, checked) { ok, message ->
                                        toast(context, message)
                                        if (ok) onChanged()
                                    }
                                }
                            )
                            Text(role, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        },
        confirmButton = { AdminTextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}
