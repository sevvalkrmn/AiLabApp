package com.ktun.ailabapp.presentation.ui.screens.reports

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ktun.ailabapp.R
import com.ktun.ailabapp.data.remote.dto.response.ReportRequestResponse
import com.ktun.ailabapp.presentation.ui.components.navigation.AiLabTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    isAdmin: Boolean,
    onNavigateBack: () -> Unit,
    viewModel: ReportsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) }
    var uploadTarget by remember { mutableStateOf<ReportRequestResponse?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isAdmin) { viewModel.load(isAdmin) }
    LaunchedEffect(uiState.openUrl) {
        uiState.openUrl?.let { url ->
            // İmzalı bağlantı yalnızca https olmalı; başka şema açılmaz.
            if (url.startsWith("https://")) {
                runCatching {
                    context.startActivity(
                        android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(url))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }.onFailure { Toast.makeText(context, "PDF açılamadı.", Toast.LENGTH_LONG).show() }
            } else {
                Toast.makeText(context, "Geçersiz indirme bağlantısı.", Toast.LENGTH_LONG).show()
            }
            viewModel.consumeOpenUrl()
        }
    }
    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.consumeMessage()
        }
    }

    uploadTarget?.let { target ->
        UploadReportDialog(
            request = target,
            isSubmitting = uiState.isSubmitting,
            onDismiss = { uploadTarget = null },
            onError = viewModel::showMessage,
            onSubmit = { title, description, fileName, bytes ->
                viewModel.uploadReport(target.id, title, description, fileName, bytes, isAdmin)
                uploadTarget = null
            }
        )
    }

    if (showCreateDialog) {
        LaunchedEffect(Unit) { viewModel.loadProjectOptions() }
        CreateRequestDialog(
            projects = uiState.projectOptions,
            onDismiss = { showCreateDialog = false },
            onSubmit = { title, description, dueDate, allProjects, ids ->
                viewModel.createRequest(title, description, dueDate, allProjects, ids)
                showCreateDialog = false
            }
        )
    }

    Scaffold(
        topBar = { AiLabTopBar(title = "Raporlar", onBackClick = onNavigateBack) },
        floatingActionButton = {
            if (isAdmin && selectedTab == 1) {
                FloatingActionButton(onClick = { showCreateDialog = true }) {
                    Icon(ImageVector.vectorResource(R.drawable.ic_add), contentDescription = "Rapor isteği oluştur")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (isAdmin) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    indicator = { positions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        selectedContentColor = MaterialTheme.colorScheme.onSurface,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        text = { Text("Gelen İstekler") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        selectedContentColor = MaterialTheme.colorScheme.onSurface,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        text = { Text("Oluşturduklarım") }
                    )
                }
            }

            val requests = if (isAdmin && selectedTab == 1) uiState.adminRequests else uiState.myRequests
            val canUpload = !(isAdmin && selectedTab == 1)

            when {
                uiState.isLoading && requests.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) { CircularProgressIndicator() }
                }
                requests.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = uiState.error ?: "Henüz rapor isteği yok.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (uiState.error != null) {
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(colors = reportOutlinedButtonColors(), onClick = { viewModel.load(isAdmin) }) { Text("Tekrar Dene") }
                        }
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(requests, key = { it.id }) { request ->
                        ReportRequestCard(
                            request = request,
                            showUpload = canUpload,
                            onUpload = { uploadTarget = request },
                            canReview = isAdmin && !canUpload,
                            busy = uiState.isSubmitting,
                            onOpenPdf = viewModel::openReportPdf,
                            onReview = viewModel::reviewReport
                        )
                    }
                }
            }
        }
    }
}

private fun requestStatusLabel(status: Int) = when (status) {
    0 -> "Bekliyor"
    1 -> "Gönderildi"
    2 -> "İncelemede"
    3 -> "Onaylandı"
    4 -> "Reddedildi"
    else -> "Bilinmiyor"
}

/** "2026-12-05T23:59:00" -> "05.12.2026" */
private fun formatDate(iso: String?): String? {
    if (iso == null || iso.length < 10) return null
    val parts = iso.substring(0, 10).split("-")
    return if (parts.size == 3) "${parts[2]}.${parts[1]}.${parts[0]}" else null
}

@Composable
private fun ReportRequestCard(
    request: ReportRequestResponse,
    showUpload: Boolean,
    onUpload: () -> Unit,
    canReview: Boolean = false,
    busy: Boolean = false,
    onOpenPdf: (String) -> Unit = {},
    onReview: (reportId: String, approve: Boolean, reason: String?) -> Unit = { _, _, _ -> }
) {
    var rejectReportId by remember { mutableStateOf<String?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    rejectReportId?.let { id ->
        AlertDialog(
            onDismissRequest = { rejectReportId = null },
            title = { Text("Raporu reddet") },
            text = {
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { if (it.length <= 1000) rejectReason = it },
                    label = { Text("Gerekçe (zorunlu)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = rejectReason.isNotBlank() && !busy,
                    onClick = { onReview(id, false, rejectReason); rejectReportId = null; rejectReason = "" },
                    colors = reportTextButtonColors()
                ) { Text("Reddet") }
            },
            dismissButton = { TextButton(onClick = { rejectReportId = null }, colors = reportTextButtonColors()) { Text("Vazgeç") } }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = request.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = requestStatusLabel(request.status),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            request.description?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
            formatDate(request.dueDate)?.let {
                Text(
                    "Son tarih: $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            request.createdByName?.let {
                Text(
                    "İsteyen: $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            request.targetProjects.forEach { target ->
                val state = when {
                    target.hasSubmitted -> "Yüklendi"
                    target.penaltyApplied -> "Süre doldu (ceza uygulandı)"
                    else -> "Bekliyor"
                }
                Text("• ${target.projectName}: $state", style = MaterialTheme.typography.bodySmall)
                val reportId = target.reportId
                if (canReview && target.hasSubmitted && !reportId.isNullOrBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { onOpenPdf(reportId) }, colors = reportTextButtonColors()) { Text("PDF'i Aç") }
                        TextButton(onClick = { onReview(reportId, true, null) }, enabled = !busy, colors = reportTextButtonColors()) { Text("Onayla") }
                        TextButton(onClick = { rejectReportId = reportId }, enabled = !busy, colors = reportTextButtonColors()) { Text("Reddet") }
                    }
                }
            }
            if (showUpload) {
                Spacer(Modifier.height(4.dp))
                Button(onClick = onUpload) { Text("PDF Yükle") }
                Text(
                    "Yalnızca proje kaptanı yükleyebilir.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun UploadReportDialog(
    request: ReportRequestResponse,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onError: (String) -> Unit,
    onSubmit: (title: String, description: String?, fileName: String, bytes: ByteArray) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(request.title) }
    var description by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedName by remember { mutableStateOf<String?>(null) }
    var pickedSize by remember { mutableStateOf<Long?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pickedUri = uri
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    pickedName = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                    pickedSize = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else null
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rapor Yükle") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 200) title = it },
                    label = { Text("Başlık") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Açıklama (isteğe bağlı)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(colors = reportOutlinedButtonColors(), onClick = { picker.launch(arrayOf("application/pdf")) }) {
                    Text(pickedName ?: "PDF seç")
                }
                Text(
                    "Yalnızca .pdf, en fazla 10 MB.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(colors = reportTextButtonColors(), 
                enabled = pickedUri != null && !isSubmitting,
                onClick = {
                    val uri = pickedUri ?: return@TextButton
                    val name = pickedName ?: "rapor.pdf"
                    val size = pickedSize
                    if (size != null && size > ReportsViewModel.MAX_PDF_BYTES) {
                        onError("Dosya çok büyük (en fazla 10 MB).")
                        return@TextButton
                    }
                    scope.launch {
                        val bytes = withContext(Dispatchers.IO) {
                            runCatching {
                                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            }.getOrNull()
                        }
                        if (bytes == null) onError("Dosya okunamadı.")
                        else onSubmit(title, description, name, bytes)
                    }
                }
            ) { Text("Yükle") }
        },
        dismissButton = { TextButton(colors = reportTextButtonColors(), onClick = onDismiss) { Text("İptal") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateRequestDialog(
    projects: List<ProjectOption>,
    onDismiss: () -> Unit,
    onSubmit: (title: String, description: String?, dueDate: String?, allProjects: Boolean, ids: List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var allProjects by remember { mutableStateOf(true) }
    val selectedIds = remember { mutableStateListOf<String>() }
    var showDatePicker by remember { mutableStateOf(false) }
    val dateState = rememberDatePickerState()

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = { TextButton(colors = reportTextButtonColors(), onClick = { showDatePicker = false }) { Text("Tamam") } },
            dismissButton = {
                TextButton(colors = reportTextButtonColors(), onClick = { dateState.selectedDateMillis = null; showDatePicker = false }) { Text("Temizle") }
            }
        ) {
            DatePicker(
                state = dateState,
                colors = DatePickerDefaults.colors(
                    todayContentColor = MaterialTheme.colorScheme.onSurface,
                    todayDateBorderColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }

    val dueDateIso = dateState.selectedDateMillis?.let {
        SimpleDateFormat("yyyy-MM-dd'T'23:59:00", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(it)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rapor İsteği Oluştur") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 200) title = it },
                    label = { Text("Başlık") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 1000) description = it },
                    label = { Text("Açıklama (isteğe bağlı)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(colors = reportOutlinedButtonColors(), onClick = { showDatePicker = true }) {
                    Text(formatDate(dueDateIso) ?: "Son tarih seç (isteğe bağlı)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = allProjects, onCheckedChange = { allProjects = it })
                    Spacer(Modifier.padding(horizontal = 6.dp))
                    Text("Tüm projeler")
                }
                if (!allProjects) {
                    if (projects.isEmpty()) {
                        Text("Projeler yükleniyor…", style = MaterialTheme.typography.bodySmall)
                    }
                    projects.forEach { project ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                colors = reportCheckboxColors(),
                                checked = project.id in selectedIds,
                                onCheckedChange = { checked ->
                                    if (checked) selectedIds.add(project.id) else selectedIds.remove(project.id)
                                }
                            )
                            Text(project.name)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(colors = reportTextButtonColors(), onClick = { onSubmit(title, description, dueDateIso, allProjects, selectedIds.toList()) }) {
                Text("Oluştur")
            }
        },
        dismissButton = { TextButton(colors = reportTextButtonColors(), onClick = onDismiss) { Text("İptal") } }
    )
}

// Uygulamanın koyu temasında primary rengi zeminle aynı tonda olduğu için buton yazıları okunmuyordu
@Composable
private fun reportTextButtonColors(): ButtonColors =
    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)

@Composable
private fun reportOutlinedButtonColors(): ButtonColors =
    ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)

@Composable
private fun reportCheckboxColors(): CheckboxColors = CheckboxDefaults.colors(
    checkedColor = MaterialTheme.colorScheme.onSurface,
    checkmarkColor = MaterialTheme.colorScheme.surface
)
