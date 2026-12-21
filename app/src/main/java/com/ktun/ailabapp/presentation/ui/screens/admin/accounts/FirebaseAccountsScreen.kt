package com.ktun.ailabapp.presentation.ui.screens.admin.accounts

import com.ktun.ailabapp.presentation.ui.screens.admin.adminFieldColors
import com.ktun.ailabapp.presentation.ui.screens.admin.AdminTextButton
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.gson.JsonObject
import com.ktun.ailabapp.presentation.ui.components.navigation.AiLabTopBar
import com.ktun.ailabapp.presentation.ui.screens.admin.AdminMessageToast
import com.ktun.ailabapp.util.asDisplayText
import com.ktun.ailabapp.util.str

@Composable
fun FirebaseAccountsScreen(
    onNavigateBack: () -> Unit,
    viewModel: FirebaseAccountsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    AdminMessageToast(state.message, viewModel::clearMessage)

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            AiLabTopBar(title = "Firebase Hesapları", onBackClick = onNavigateBack)

            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // --- Geçiş durumu ---
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Geçiş Durumu", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        when {
                            state.isLoading -> CircularProgressIndicator()
                            state.migration != null -> MigrationInfo(state.migration!!)
                            state.errorMessage != null -> {
                                Text(state.errorMessage!!, color = MaterialTheme.colorScheme.error)
                                AdminTextButton(onClick = viewModel::loadMigration) { Text("Tekrar Dene") }
                            }
                        }
                    }
                }

                // --- Firebase kullanıcısı oluştur ---
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Firebase Kullanıcısı Oluştur", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "Eski (Legacy) hesabı olan bir kullanıcı için Firebase hesabı açar ve şifre sıfırlama bağlantısı üretir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
        colors = adminFieldColors(),
                            value = email, onValueChange = { email = it },
                            label = { Text("E-posta") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
        colors = adminFieldColors(),
                            value = password, onValueChange = { password = it },
                            label = { Text("Geçici şifre (en az 6 karakter)") }, singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { viewModel.createUser(email, password) },
                            enabled = !state.isCreating,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (state.isCreating) "Oluşturuluyor…" else "Oluştur") }
                    }
                }
            }
        }
    }

    state.created?.let { created ->
        val link = created.str("passwordResetLink")
        AlertDialog(
            onDismissRequest = { viewModel.clearCreated(); password = ""; email = "" },
            title = { Text("Hesap oluşturuldu") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    created.str("message")?.let { Text(it) }
                    created.str("instructions")?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    link?.let { Text("Şifre sıfırlama bağlantısı:\n$it", style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                AdminTextButton(onClick = { viewModel.clearCreated(); password = ""; email = "" }) { Text("Tamam") }
            },
            dismissButton = link?.let {
                {
                    AdminTextButton(onClick = { copyToClipboard(context, it) }) { Text("Bağlantıyı Kopyala") }
                }
            }
        )
    }
}

@Composable
private fun MigrationInfo(data: JsonObject) {
    listOf(
        "Toplam kullanıcı" to data.str("total"),
        "Firebase'e geçen" to data.str("migrated"),
        "Henüz eski hesapta" to data.str("legacy")
    ).forEach { (label, value) ->
        value?.let { Text("$label: $it", color = MaterialTheme.colorScheme.onSurface) }
    }
    val legacy = data.getAsJsonArray("legacyUserEmails")
    if (legacy != null && legacy.size() > 0) {
        Text("Eski hesapta kalanlar:", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        legacy.forEach { entry ->
            val line = if (entry.isJsonObject) {
                val o = entry.asJsonObject
                listOfNotNull(o.str("userName"), o.str("email")).joinToString(" · ")
            } else entry.asDisplayText()
            Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Şifre sıfırlama bağlantısı", text))
    Toast.makeText(context, "Bağlantı kopyalandı", Toast.LENGTH_SHORT).show()
}
