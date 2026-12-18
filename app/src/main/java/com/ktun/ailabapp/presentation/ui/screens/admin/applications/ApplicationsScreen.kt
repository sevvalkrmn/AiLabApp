package com.ktun.ailabapp.presentation.ui.screens.admin.applications

import com.ktun.ailabapp.presentation.ui.screens.admin.adminFieldColors
import com.ktun.ailabapp.presentation.ui.screens.admin.AdminTextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.gson.JsonObject
import com.ktun.ailabapp.presentation.ui.components.navigation.AiLabTopBar
import com.ktun.ailabapp.presentation.ui.screens.admin.AdminMessageToast
import com.ktun.ailabapp.presentation.ui.screens.admin.AdminStateBox
import com.ktun.ailabapp.util.bool
import com.ktun.ailabapp.util.displayFields
import com.ktun.ailabapp.util.str

/** Sunucudan gelen alan adlarının Türkçe karşılıkları; bilinmeyen alan ham adıyla gösterilir. */
private val fieldLabels = mapOf(
    "createdAt" to "Başvuru tarihi",
    "studentId" to "Öğrenci no",
    "phoneNumber" to "Telefon",
    "personalMail" to "E-posta",
    "schoolName" to "Okul",
    "majorName" to "Bölüm",
    "gradeName" to "Sınıf",
    "userGoalName" to "Hedef",
    "projectTeamStatusName" to "Takım durumu"
)

/** Adı zaten başlıkta olan veya kullanıcıya bir şey söylemeyen alanlar. */
private val hiddenFields = setOf("firstName", "lastName", "fullName", "name", "surname", "kvkkValidation")

private fun applicantName(item: JsonObject): String =
    listOfNotNull(item.str("fullName", "name", "firstName"), item.str("surname", "lastName"))
        .joinToString(" ").ifBlank { item.str("email") ?: "Başvuru" }

@Composable
fun ApplicationsScreen(
    onNavigateBack: () -> Unit,
    viewModel: ApplicationsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AdminMessageToast(state.message, viewModel::clearMessage)

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            AiLabTopBar(title = "Öğrenci Başvuruları", onBackClick = onNavigateBack)

            AdminStateBox(
                isLoading = state.isLoading,
                errorMessage = state.errorMessage,
                isEmpty = state.items.isEmpty(),
                emptyText = "Başvuru yok.",
                onRetry = viewModel::load
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.items, key = { it.applicationId() ?: it.hashCode() }) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.open(item) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(applicantName(item), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                listOfNotNull(item.str("schoolName", "school"), item.str("majorName", "major"), item.str("gradeName", "grade")?.let { "$it. sınıf" })
                                    .takeIf { it.isNotEmpty() }
                                    ?.let {
                                        Text(it.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                item.bool("met")?.let {
                                    Text(
                                        if (it) "Görüşüldü" else "Görüşülmedi",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (it) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (it) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    state.selected?.let { selected ->
        ApplicationDetailDialog(
            // Kayıt değişince (liste özeti → tam kayıt) form alanları yeniden kurulur.
            key = selected.hashCode(),
            item = selected,
            isLoading = state.isDetailLoading,
            isSaving = state.isSaving,
            onDismiss = viewModel::close,
            onSave = viewModel::save
        )
    }
}

@Composable
private fun ApplicationDetailDialog(
    key: Int,
    item: JsonObject,
    isLoading: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (met: Boolean, details: String, team: String) -> Unit
) {
    var met by remember(key) { mutableStateOf(item.bool("met") ?: false) }
    var details by remember(key) { mutableStateOf(item.str("details").orEmpty()) }
    var team by remember(key) { mutableStateOf(item.str("team").orEmpty()) }
    val editable = setOf("met", "details", "team")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(applicantName(item)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                item.displayFields()
                    .filterNot { (key, _) ->
                        key in editable || key in hiddenFields || key.endsWith("Id") || key.equals("id", true)
                    }
                    .forEach { (key, value) ->
                        val shown = if (key == "createdAt") value.take(10) else value
                        Text(
                            "${fieldLabels[key] ?: key}: $shown",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Switch(
                        checked = met,
                        onCheckedChange = { met = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.surface,
                            checkedTrackColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text("Görüşüldü", color = MaterialTheme.colorScheme.onSurface)
                }
                OutlinedTextField(
        colors = adminFieldColors(),
                    value = team, onValueChange = { team = it },
                    label = { Text("Takım") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
        colors = adminFieldColors(),
                    value = details, onValueChange = { details = it },
                    label = { Text("Notlar") }, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            AdminTextButton(onClick = { onSave(met, details, team) }, enabled = !isSaving && !isLoading) {
                Text(if (isSaving) "Kaydediliyor…" else "Kaydet")
            }
        },
        dismissButton = { AdminTextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}
