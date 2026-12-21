package com.ktun.ailabapp.presentation.ui.screens.projects

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ktun.ailabapp.presentation.ui.components.navigation.AiLabTopBar
import com.ktun.ailabapp.ui.theme.AiLabTheme
import com.ktun.ailabapp.ui.theme.AppDimensions
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ktun.ailabapp.data.remote.dto.response.MyProjectsResponse
import com.ktun.ailabapp.presentation.ui.components.BottomNavigationBar
import com.ktun.ailabapp.presentation.ui.components.DebugButton
import com.ktun.ailabapp.presentation.ui.components.FeedbackDialog
import com.ktun.ailabapp.presentation.ui.components.ShimmerBox
import com.ktun.ailabapp.presentation.ui.components.StaggeredAnimatedItem
import com.ktun.ailabapp.presentation.ui.components.buttons.AiLabButton
import com.ktun.ailabapp.presentation.ui.screens.announcement.AnnouncementViewModel
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.ktun.ailabapp.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(
    onNavigateToHome: () -> Unit = {},
    onNavigateToProjects: () -> Unit = {},
    onNavigateToChat: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToProjectDetail: (String) -> Unit = {},
    viewModel: ProjectsViewModel = hiltViewModel(),
    announcementViewModel: AnnouncementViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val announcementUiState by announcementViewModel.uiState.collectAsState()
    val context = LocalContext.current

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val screenWidth = configuration.screenWidthDp.dp

    var showFeedbackDialog by remember { mutableStateOf(false) }

    val unreadCount = remember(announcementUiState.announcements) {
        announcementUiState.announcements.count { !it.isRead }
    }

    if (showFeedbackDialog) {
        FeedbackDialog(
            pageInfo = "projects-screen",
            onDismiss = { showFeedbackDialog = false },
            onSubmit = { feedback ->
                android.widget.Toast.makeText(context, "Geri bildiriminiz alındı!", android.widget.Toast.LENGTH_SHORT).show()
                showFeedbackDialog = false
            }
        )
    }

    Scaffold(
        bottomBar = {
            BottomNavigationBar(
                selectedItem = 1,
                onHomeClick = onNavigateToHome,
                onProjectsClick = {  },
                onChatClick = onNavigateToChat,
                onProfileClick = onNavigateToProfile,
                unreadAnnouncementCount = unreadCount
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding()) // ✅ Sadece alt boşluk
        ) {
            AiLabTopBar(
                title = "Projelerim",
                actions = { DebugButton(onClick = { showFeedbackDialog = true }) }
            )

            // CONTENT
            androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { viewModel.refreshProjects() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    uiState.isLoading && !uiState.isRefreshing -> {
                        ProjectsScreenSkeleton(screenWidth, screenHeight)
                    }
                    uiState.errorMessage != null -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            item {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        ImageVector.vectorResource(id = R.drawable.ic_warning),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(screenWidth * 0.15f)
                                    )
                                    Spacer(modifier = Modifier.height(screenHeight * 0.02f))
                                    Text(
                                        text = uiState.errorMessage ?: "Hata oluştu",
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = (screenWidth.value * 0.04f).sp
                                    )
                                    Spacer(modifier = Modifier.height(screenHeight * 0.02f))
                                    AiLabButton(
                                        text = "Tekrar Dene",
                                        onClick = { viewModel.refreshProjects() },
                                        fillWidth = false
                                    )
                                }
                            }
                        }
                    }
                    uiState.projects.isEmpty() -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            item {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        ImageVector.vectorResource(id = R.drawable.ic_folder_open),
                                        contentDescription = null,
                                        tint = AiLabTheme.headlineColor.copy(alpha = 0.5f),
                                        modifier = Modifier.size(screenWidth * 0.2f)
                                    )
                                    Spacer(modifier = Modifier.height(screenHeight * 0.02f))
                                    Text(
                                        text = "Henüz proje yok",
                                        color = AiLabTheme.headlineColor,
                                        fontSize = (screenWidth.value * 0.045f).sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        val shouldAnimate = remember { !viewModel.hasAnimated }
                        LaunchedEffect(uiState.projects.isNotEmpty()) {
                            if (uiState.projects.isNotEmpty()) viewModel.markAnimated()
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(screenWidth * 0.04f),
                            verticalArrangement = Arrangement.spacedBy(screenHeight * 0.015f)
                        ) {
                            items(uiState.projects.size) { index ->
                                StaggeredAnimatedItem(index = index, shouldAnimate = shouldAnimate) {
                                    ProjectCard(
                                        project = uiState.projects[index],
                                        currentUserFullName = uiState.currentUserFullName,
                                        onClick = { onNavigateToProjectDetail(uiState.projects[index].id) },
                                        screenWidth = screenWidth,
                                        screenHeight = screenHeight
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProjectsScreenSkeleton(screenWidth: androidx.compose.ui.unit.Dp, screenHeight: androidx.compose.ui.unit.Dp) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(screenWidth * 0.04f),
        verticalArrangement = Arrangement.spacedBy(screenHeight * 0.015f)
    ) {
        repeat(6) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(screenHeight * 0.1f),
                shape = RoundedCornerShape(screenWidth * 0.03f)
            )
        }
    }
}

@Composable
fun ProjectCard(
    project: MyProjectsResponse,
    currentUserFullName: String = "",
    onClick: () -> Unit,
    screenWidth: androidx.compose.ui.unit.Dp,
    screenHeight: androidx.compose.ui.unit.Dp
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(screenWidth * 0.03f),
        elevation = CardDefaults.cardElevation(AppDimensions.cardElevation)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(screenWidth * 0.04f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(screenWidth * 0.12f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id = com.ktun.ailabapp.R.drawable.ailablogo),
                    contentDescription = "AiLab Logo",
                    modifier = Modifier.size(screenWidth * 0.08f)
                )
            }

            Spacer(modifier = Modifier.width(screenWidth * 0.03f))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name.ifEmpty { "İsimsiz Proje" },
                    fontSize = (screenWidth.value * 0.04f).sp,
                    fontWeight = FontWeight.Bold,
                    color = AiLabTheme.headlineColor,
                    maxLines = 1
                )

                if (!project.description.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(screenHeight * 0.003f))
                    Text(
                        text = project.description,
                        fontSize = (screenWidth.value * 0.032f).sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(screenHeight * 0.005f))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        ImageVector.vectorResource(id = R.drawable.ic_calendar_today),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(screenWidth * 0.035f)
                    )
                    Spacer(modifier = Modifier.width(screenWidth * 0.01f))
                    Text(
                        text = formatDate(project.createdAt),
                        fontSize = (screenWidth.value * 0.028f).sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // userRole ProjectRepository'de roleFilter=Captain çağrısından hesaplanır; yalnızca
            // hesaplanamadıysa (null) isim eşleştirmesine düşülür.
            val isCaptain = project.userRole?.let { it == "Captain" }
                ?: (currentUserFullName.isNotEmpty() &&
                    project.captainNames.any { captainEntry ->
                        captainEntry.equals(currentUserFullName, ignoreCase = true) ||
                        currentUserFullName.startsWith(captainEntry.trim(), ignoreCase = true) ||
                        captainEntry.trim().startsWith(currentUserFullName, ignoreCase = true)
                    })

            Surface(
                color = if (isCaptain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(screenWidth * 0.02f)
            ) {
                Text(
                    text = if (isCaptain) "Kaptan" else "Üye",
                    color = if (isCaptain) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = (screenWidth.value * 0.03f).sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(
                        horizontal = screenWidth * 0.025f,
                        vertical = screenHeight * 0.006f
                    )
                )
            }
        }
    }
}

fun formatDate(dateString: String): String {
    return try {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val date = inputFormat.parse(dateString)
        outputFormat.format(date ?: Date())
    } catch (e: Exception) {
        dateString
    }
}
