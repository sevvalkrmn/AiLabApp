package com.ktun.ailabapp.presentation.ui.screens.projects

import com.ktun.ailabapp.presentation.ui.screens.admin.AdminTextButton
import android.app.DatePickerDialog
import android.widget.DatePicker
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.ktun.ailabapp.data.remote.dto.response.ProjectDetailResponse
import com.ktun.ailabapp.data.remote.dto.response.ProjectMember
import com.ktun.ailabapp.data.remote.dto.response.TaskResponse
import com.ktun.ailabapp.data.remote.dto.response.TaskStatistics
import com.ktun.ailabapp.util.formatDate
import com.ktun.ailabapp.ui.theme.*
import java.util.Calendar
import kotlin.math.roundToInt

import com.ktun.ailabapp.presentation.ui.components.TaskDetailDialog
import com.ktun.ailabapp.presentation.ui.components.buttons.AiLabButton
import com.ktun.ailabapp.presentation.ui.components.buttons.AiLabButtonSize
import com.ktun.ailabapp.presentation.ui.components.buttons.AiLabButtonVariant
import com.ktun.ailabapp.presentation.ui.components.navigation.AiLabTopBar
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.ktun.ailabapp.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailScreen(
    projectId: String,
    onNavigateBack: () -> Unit = {},
    viewModel: ProjectDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isRefreshing by remember { mutableStateOf(false) }
    // ViewModel paylaşımlı olduğu için önceki projenin verisi ilk karede görünmesin.
    val currentProject = uiState.project?.takeIf { it.id == projectId }

    LaunchedEffect(projectId) {
        viewModel.loadProjectDetail(projectId)
    }

    LaunchedEffect(uiState.isLoading) {
        if (!uiState.isLoading) {
            isRefreshing = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars,
        floatingActionButton = {
            // Görev ekleme kaptana ve admine açık (sözleşme: Captain / Admin); başlıktaki "+" ikonu yerine FAB.
            if ((uiState.isCaptain || uiState.isAdmin) && currentProject != null) {
                FloatingActionButton(
                    onClick = { viewModel.showCreateTaskDialog() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        ImageVector.vectorResource(id = R.drawable.ic_add),
                        contentDescription = "Görev Ekle"
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            AiLabTopBar(
                title = currentProject?.name ?: "Proje Detayı",
                onBackClick = onNavigateBack,
                actions = {
                    if (uiState.isCaptain) {
                        IconButton(onClick = { viewModel.showSendAnnouncementDialog() }) {
                            Icon(
                                ImageVector.vectorResource(id = R.drawable.ic_mail),
                                contentDescription = "Mesaj Gönder",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            )

            val project = currentProject
            when {
                uiState.isLoading && project == null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AiLabTheme.headlineColor)
                    }
                }

                uiState.errorMessage != null && project == null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                ImageVector.vectorResource(id = R.drawable.ic_warning),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(AppSpacing.lg))
                            Text(
                                text = uiState.errorMessage ?: "Hata oluştu",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(AppSpacing.lg))
                            AiLabButton(
                                text = "Tekrar Dene",
                                onClick = { viewModel.refreshProject() },
                                fillWidth = false
                            )
                        }
                    }
                }

                project != null -> {
                    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = {
                            isRefreshing = true
                            viewModel.refreshProject()
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        ProjectDetailContent(
                            project = project,
                            tasks = uiState.tasks,
                            onTaskClick = { task -> viewModel.loadTaskDetail(task.id) },
                            onStatusChange = { task, newStatus ->
                                viewModel.updateTaskStatus(task.id, newStatus)
                            }
                        )
                    }
                }
            }
        }
    }

    if (uiState.isTaskDetailLoading) {
        Box(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Color.White)
        }
    } else if (uiState.selectedTask != null) {
        val canManageTask = uiState.isAdmin || uiState.isCaptain
        TaskDetailDialog(
            task = uiState.selectedTask!!,
            onDismiss = { viewModel.clearSelectedTask() },
            onEdit = if (canManageTask) ({ viewModel.showEditTaskDialog() }) else null,
            onDelete = if (canManageTask) ({ viewModel.showDeleteTaskDialog() }) else null
        )
    }

    if (uiState.showEditTaskDialog && uiState.selectedTask != null) {
        CreateTaskDialog(
            members = (uiState.project?.captains.orEmpty() + uiState.project?.members.orEmpty()),
            initialTask = uiState.selectedTask,
            onDismiss = { viewModel.hideEditTaskDialog() },
            onConfirm = { title, description, assigneeId, dueDate ->
                viewModel.updateTask(title, description, assigneeId, dueDate)
            }
        )
    }

    if (uiState.showDeleteTaskDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.hideDeleteTaskDialog() },
            title = { Text("Görevi sil") },
            text = { Text("\"${uiState.selectedTask?.title.orEmpty()}\" görevi silinecek. Bu işlem geri alınamaz.") },
            confirmButton = {
                AdminTextButton(onClick = { viewModel.deleteSelectedTask() }) {
                    Text("Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { AdminTextButton(onClick = { viewModel.hideDeleteTaskDialog() }) { Text("Vazgeç") } }
        )
    }

    if (uiState.showCreateTaskDialog) {
        CreateTaskDialog(
            members = (uiState.project?.captains.orEmpty() + uiState.project?.members.orEmpty()),
            onDismiss = { viewModel.hideCreateTaskDialog() },
            onConfirm = { title, description, assigneeId, dueDate ->
                viewModel.createTask(title, description, assigneeId, dueDate)
            }
        )
    }

    if (uiState.showSendAnnouncementDialog && uiState.project != null) {
        SendAnnouncementDialog(
            members = uiState.project!!.captains + uiState.project!!.members,
            isSending = uiState.isAnnouncementSending,
            onDismiss = { viewModel.hideSendAnnouncementDialog() },
            onSendToTeam = { title, content ->
                viewModel.sendTeamAnnouncement(title, content)
            },
            onSendToUser = { title, content, userId ->
                viewModel.sendPersonalAnnouncement(title, content, userId)
            }
        )
    }

    val context = LocalContext.current
    // Sayfa yüklüyken oluşan hatalar (durum güncelleme, görev detayı vb.) sayfayı
    // hata ekranıyla değiştirmez; kısa bir mesaj olarak gösterilir.
    LaunchedEffect(uiState.errorMessage, uiState.project) {
        val message = uiState.errorMessage
        if (message != null && uiState.project != null) {
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    LaunchedEffect(uiState.announcementMessage) {
        uiState.announcementMessage?.let { message ->
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
            viewModel.clearAnnouncementMessage()
        }
    }
}

// ---------------------------------------------------------------------------
//  Sayfa içeriği: açıklama + özet, ilerleme, görevler, üyeler (tek akış)
// ---------------------------------------------------------------------------

@Composable
private fun ProjectDetailContent(
    project: ProjectDetailResponse,
    tasks: List<TaskResponse>,
    onTaskClick: (TaskResponse) -> Unit,
    onStatusChange: (TaskResponse, String) -> Unit
) {
    val members = remember(project) { project.captains + project.members }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = AppSpacing.xl,
            end = AppSpacing.xl,
            top = AppSpacing.xl,
            bottom = 96.dp // FAB'ın son satırı kapatmaması için
        )
    ) {
        item {
            ProjectHeader(project = project, memberCount = members.size)
        }

        if (project.taskStatistics.total > 0) {
            item {
                Box(modifier = Modifier.padding(top = AppSpacing.xl)) {
                    ProgressSummary(stats = project.taskStatistics)
                }
            }
        }

        item { SectionTitle(text = "Görevler") }

        if (tasks.isEmpty()) {
            item {
                Text(
                    text = "Henüz görev yok",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = AppSpacing.lg)
                )
            }
        } else {
            items(tasks.size) { index ->
                Column {
                    TaskRow(
                        task = tasks[index],
                        onClick = { onTaskClick(tasks[index]) },
                        onStatusChange = { newStatus -> onStatusChange(tasks[index], newStatus) }
                    )
                    if (index < tasks.lastIndex) RowDivider()
                }
            }
        }

        item { SectionTitle(text = "Üyeler") }

        items(members.size) { index ->
            Column {
                MemberRow(member = members[index])
                if (index < members.lastIndex) RowDivider()
            }
        }
    }
}

@Composable
private fun ProjectHeader(project: ProjectDetailResponse, memberCount: Int) {
    Column {
        if (!project.description.isNullOrBlank()) {
            Text(
                text = project.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(AppSpacing.md))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            MetaItem(iconRes = R.drawable.ic_calendar_today, text = formatDate(project.createdAt))
            Text(
                text = "·",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = AppSpacing.sm)
            )
            MetaItem(iconRes = R.drawable.ic_group, text = "$memberCount üye")
        }
    }
}

@Composable
private fun MetaItem(@DrawableRes iconRes: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            ImageVector.vectorResource(id = iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(AppSpacing.xxs))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProgressSummary(stats: TaskStatistics) {
    val ext = AiLabTheme.extendedColors
    val percent = (stats.done * 100f / stats.total).roundToInt()

    Column {
        Text(
            text = "${stats.total} görev · %$percent tamamlandı",
            style = MaterialTheme.typography.titleSmall,
            color = AiLabTheme.headlineColor
        )
        Spacer(modifier = Modifier.height(AppSpacing.sm))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (stats.done > 0) Box(Modifier.weight(stats.done.toFloat()).fillMaxHeight().background(ext.success))
            if (stats.inProgress > 0) Box(Modifier.weight(stats.inProgress.toFloat()).fillMaxHeight().background(ext.info))
            if (stats.todo > 0) Box(Modifier.weight(stats.todo.toFloat()).fillMaxHeight().background(ext.warning))
        }
        Spacer(modifier = Modifier.height(AppSpacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.lg)) {
            LegendItem(color = ext.success, text = "Bitti ${stats.done}")
            LegendItem(color = ext.info, text = "Devam ${stats.inProgress}")
            LegendItem(color = ext.warning, text = "Yapılacak ${stats.todo}")
        }
    }
}

@Composable
private fun LegendItem(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(AppSpacing.xs))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = AiLabTheme.headlineColor,
        modifier = Modifier.padding(top = AppSpacing.xxxl, bottom = AppSpacing.xxs)
    )
}

@Composable
private fun RowDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun TaskRow(
    task: TaskResponse,
    onClick: () -> Unit,
    onStatusChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val meta = task.dueDate?.takeIf { it.isNotBlank() }?.let { formatDate(it) }.orEmpty()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = AppSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleSmall,
                color = AiLabTheme.headlineColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(AppSpacing.md))

        Box {
            StatusChip(status = task.status, onClick = { expanded = true })
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                listOf("Todo", "InProgress", "Done").forEach { status ->
                    DropdownMenuItem(
                        text = { Text(getStatusText(status)) },
                        onClick = {
                            onStatusChange(status)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusChip(status: String, onClick: () -> Unit) {
    val ext = AiLabTheme.extendedColors
    val (container, content) = when (status) {
        "Todo" -> ext.warningContainer to ext.onWarningContainer
        "InProgress" -> ext.infoContainer to ext.onInfoContainer
        "Done" -> ext.successContainer to ext.onSuccessContainer
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .clickable(onClick = onClick)
            .padding(start = AppSpacing.md, end = AppSpacing.xs, top = AppSpacing.xs, bottom = AppSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = getStatusText(status),
            style = MaterialTheme.typography.labelMedium,
            color = content
        )
        Icon(
            ImageVector.vectorResource(id = R.drawable.ic_arrow_drop_down),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun MemberRow(member: ProjectMember) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = member.fullName,
            style = MaterialTheme.typography.bodyLarge,
            color = AiLabTheme.headlineColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (member.role == "Captain") {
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
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTaskDialog(
    members: List<ProjectMember>,
    onDismiss: () -> Unit,
    onConfirm: (String, String?, String?, String?) -> Unit,
    /** Doluysa diyalog "Görevi Düzenle" modunda açılır ve alanlar bu görevle doldurulur. */
    initialTask: TaskResponse? = null
) {
    var title by remember { mutableStateOf(initialTask?.title.orEmpty()) }
    var description by remember { mutableStateOf(initialTask?.description.orEmpty()) }
    var selectedAssignee by remember {
        mutableStateOf(initialTask?.assigneeId?.let { id -> members.firstOrNull { it.userId == id } })
    }
    var dueDate by remember { mutableStateOf(initialTask?.dueDate.orEmpty()) }
    var assigneeExpanded by remember { mutableStateOf(false) }

    // Date Picker Logic
    val context = LocalContext.current
    val calendar = Calendar.getInstance()
    
    val datePickerDialog = DatePickerDialog(
        context,
        { _: DatePicker, year: Int, month: Int, dayOfMonth: Int ->
            val formattedDate = String.format("%04d-%02d-%02dT23:59:59Z", year, month + 1, dayOfMonth)
            dueDate = formattedDate
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialTask != null) "Görevi Düzenle" else "Yeni Görev Oluştur") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Başlık") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Açıklama (Opsiyonel)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )

                ExposedDropdownMenuBox(
                    expanded = assigneeExpanded,
                    onExpandedChange = { assigneeExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedAssignee?.fullName ?: "Atanacak Kişi Seç",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kime Atanacak?") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = assigneeExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = assigneeExpanded,
                        onDismissRequest = { assigneeExpanded = false }
                    ) {
                        members.forEach { member ->
                            DropdownMenuItem(
                                text = { Text(member.fullName) },
                                onClick = {
                                    selectedAssignee = member
                                    assigneeExpanded = false
                                }
                            )
                        }
                    }
                }

                AiLabButton(
                    text = if (dueDate.isNotEmpty()) dueDate.take(10) else "Bitiş Tarihi Seç",
                    onClick = { datePickerDialog.show() },
                    variant = AiLabButtonVariant.Secondary,
                    size = AiLabButtonSize.Medium,
                    leadingIcon = { Icon(ImageVector.vectorResource(id = R.drawable.ic_date_range), contentDescription = null) }
                )
            }
        },
        confirmButton = {
            AiLabButton(
                text = if (initialTask != null) "Kaydet" else "Oluştur",
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(title, description.ifBlank { null }, selectedAssignee?.userId, dueDate.ifBlank { null })
                    }
                },
                enabled = title.isNotBlank(),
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
                fillWidth = false
            )
        }
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendAnnouncementDialog(
    members: List<ProjectMember>,
    isSending: Boolean,
    onDismiss: () -> Unit,
    onSendToTeam: (title: String, content: String) -> Unit,
    onSendToUser: (title: String, content: String, userId: String) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var isTeamMode by remember { mutableStateOf(true) }
    var selectedMember by remember { mutableStateOf<ProjectMember?>(null) }
    var memberDropdownExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        title = {
            Text(
                if (step == 1) "Bildirim Gönder" else if (isTeamMode) "Takıma Bildirim" else "Kişiye Özel Bildirim",
                fontWeight = FontWeight.Bold,
                color = AiLabTheme.headlineColor
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (step == 1) {
                    Text(
                        "Bildirimi kime göndermek istiyorsunuz?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    AiLabButton(
                        text = "Tüm Takıma Gönder",
                        onClick = {
                            isTeamMode = true
                            step = 2
                        },
                        leadingIcon = { Icon(ImageVector.vectorResource(id = R.drawable.ic_groups), contentDescription = null) }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    AiLabButton(
                        text = "Kişiye Özel Gönder",
                        onClick = {
                            isTeamMode = false
                            step = 2
                        },
                        variant = AiLabButtonVariant.Secondary,
                        leadingIcon = { Icon(ImageVector.vectorResource(id = R.drawable.ic_person_outline), contentDescription = null) }
                    )
                } else {
                    if (!isTeamMode) {
                        ExposedDropdownMenuBox(
                            expanded = memberDropdownExpanded,
                            onExpandedChange = { memberDropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedMember?.fullName ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Kişi Seç") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberDropdownExpanded)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )

                            ExposedDropdownMenu(
                                expanded = memberDropdownExpanded,
                                onDismissRequest = { memberDropdownExpanded = false }
                            ) {
                                members.forEach { member ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(member.fullName, fontWeight = FontWeight.Medium)
                                                Text(member.email, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        },
                                        onClick = {
                                            selectedMember = member
                                            memberDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Başlık") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("İçerik") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp),
                        maxLines = 5
                    )
                }
            }
        },
        confirmButton = {
            if (step == 2) {
                AiLabButton(
                    text = "Gönder",
                    onClick = {
                        if (isTeamMode) {
                            onSendToTeam(title, content)
                        } else {
                            selectedMember?.let {
                                onSendToUser(title, content, it.userId)
                            }
                        }
                    },
                    fillWidth = false,
                    size = AiLabButtonSize.Medium,
                    isLoading = isSending,
                    enabled = !isSending
                            && title.isNotBlank()
                            && content.isNotBlank()
                            && (isTeamMode || selectedMember != null)
                )
            }
        },
        dismissButton = {
            AdminTextButton(onClick = {
                if (step == 2 && !isSending) {
                    step = 1
                    title = ""
                    content = ""
                    selectedMember = null
                } else if (!isSending) {
                    onDismiss()
                }
            }) {
                Text(if (step == 2) "Geri" else "İptal")
            }
        }
    )
}

fun getStatusText(status: String): String {
    return when (status) {
        "Todo" -> "Yapılacak"
        "InProgress" -> "Devam Ediyor"
        "Done" -> "Tamamlandı"
        "Cancelled" -> "İptal Edildi"
        else -> status
    }
}
