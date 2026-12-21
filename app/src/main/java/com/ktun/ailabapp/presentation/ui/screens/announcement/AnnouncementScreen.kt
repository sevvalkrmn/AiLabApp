package com.ktun.ailabapp.presentation.ui.screens.announcement

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.ktun.ailabapp.data.model.Announcement
import com.ktun.ailabapp.data.model.AnnouncementFilter
import com.ktun.ailabapp.data.model.AnnouncementType
import com.ktun.ailabapp.presentation.ui.components.BottomNavigationBar
import com.ktun.ailabapp.presentation.ui.components.DebugButton
import com.ktun.ailabapp.presentation.ui.components.FeedbackDialog
import com.ktun.ailabapp.presentation.ui.components.ShimmerBox
import com.ktun.ailabapp.presentation.ui.components.StaggeredAnimatedItem
import com.ktun.ailabapp.presentation.ui.components.buttons.AiLabButton
import com.ktun.ailabapp.presentation.ui.components.buttons.AiLabButtonVariant
import com.ktun.ailabapp.presentation.ui.components.navigation.AiLabTopBar
import com.ktun.ailabapp.ui.theme.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.ktun.ailabapp.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnnouncementScreen(
    viewModel: AnnouncementViewModel,
    onNavigateToHome: () -> Unit = {},
    onNavigateToProjects: () -> Unit = {},
    onNavigateToChat: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    announcementViewModel: AnnouncementViewModel,
    initialAnnouncementId: String? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isLoading) {
        if (!uiState.isLoading) {
            isRefreshing = false
        }
    }

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val screenWidth = configuration.screenWidthDp.dp

    var showFeedbackDialog by remember { mutableStateOf(false) }

    val unreadCount = remember(uiState.announcements) {
        uiState.announcements.count { !it.isRead }
    }

    if (showFeedbackDialog) {
        FeedbackDialog(
            pageInfo = "announcements-screen",
            onDismiss = { showFeedbackDialog = false },
            onSubmit = { feedback ->
                android.widget.Toast.makeText(context, "Geri bildiriminiz alındı!", android.widget.Toast.LENGTH_SHORT).show()
                showFeedbackDialog = false
            }
        )
    }

    val filteredAnnouncements = remember(uiState.selectedFilter, uiState.announcements) {
        viewModel.getFilteredAnnouncements()
    }

    var selectedAnnouncement by remember { mutableStateOf<Announcement?>(null) }

    // Bildirimden gelindiyse ilgili duyurunun detayını bir kez aç (liste yüklenince)
    var initialHandled by rememberSaveable(initialAnnouncementId) { mutableStateOf(false) }
    LaunchedEffect(initialAnnouncementId, uiState.announcements, uiState.isLoading) {
        if (initialHandled || initialAnnouncementId.isNullOrBlank()) return@LaunchedEffect
        val target = uiState.announcements.find { it.id == initialAnnouncementId }
        if (target != null) {
            selectedAnnouncement = target
            initialHandled = true
        } else if (!uiState.isLoading && uiState.announcements.isNotEmpty()) {
            // Liste yüklendi ama duyuru yok (silinmiş olabilir): sadece listeyi göster
            initialHandled = true
        }
    }

    // Detay yüklendikçe listedeki güncel kopya gösterilsin (seçilen kopya önizleme olabilir)
    selectedAnnouncement?.let { selected ->
        val announcement = uiState.announcements.find { it.id == selected.id } ?: selected
        LaunchedEffect(announcement.id) {
            viewModel.loadAnnouncementDetail(announcement.id)
        }

        AnnouncementDetailDialog(
            announcement = announcement,
            onDismiss = {
                viewModel.markAsRead(announcement.id)
                selectedAnnouncement = null
            },
            screenWidth = screenWidth,
            screenHeight = screenHeight
        )
    }

    Scaffold(
        bottomBar = {
            BottomNavigationBar(
                selectedItem = 2,
                onHomeClick = onNavigateToHome,
                onProjectsClick = onNavigateToProjects,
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
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            AiLabTopBar(
                title = "Duyurular",
                actions = { DebugButton(onClick = { showFeedbackDialog = true }) }
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    // .clip(...) <-- Artık Header kıvrımlı, buna gerek yok
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(screenWidth * 0.04f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(screenWidth * 0.02f)
                    ) {
                        AnnouncementFilterChip(
                            text = "Tümü",
                            isSelected = uiState.selectedFilter == AnnouncementFilter.ALL,
                            onClick = { viewModel.setFilter(AnnouncementFilter.ALL) },
                            modifier = Modifier.weight(1f),
                            screenWidth = screenWidth,
                            screenHeight = screenHeight
                        )
                        AnnouncementFilterChip(
                            text = "Genel",
                            isSelected = uiState.selectedFilter == AnnouncementFilter.GENERAL,
                            onClick = { viewModel.setFilter(AnnouncementFilter.GENERAL) },
                            modifier = Modifier.weight(1f),
                            screenWidth = screenWidth,
                            screenHeight = screenHeight
                        )
                        AnnouncementFilterChip(
                            text = "Takım",
                            isSelected = uiState.selectedFilter == AnnouncementFilter.TEAM,
                            onClick = { viewModel.setFilter(AnnouncementFilter.TEAM) },
                            modifier = Modifier.weight(1f),
                            screenWidth = screenWidth,
                            screenHeight = screenHeight
                        )
                        AnnouncementFilterChip(
                            text = "Kişisel",
                            isSelected = uiState.selectedFilter == AnnouncementFilter.PERSONAL,
                            onClick = { viewModel.setFilter(AnnouncementFilter.PERSONAL) },
                            modifier = Modifier.weight(1f),
                            screenWidth = screenWidth,
                            screenHeight = screenHeight
                        )
                    }

                    Spacer(modifier = Modifier.height(screenHeight * 0.02f))

                    // Duyuru Listesi veya Skeleton
                    if (uiState.isLoading && uiState.announcements.isEmpty() && !isRefreshing) {
                        AnnouncementScreenSkeleton(screenWidth, screenHeight)
                    } else {
                        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                            isRefreshing = isRefreshing,
                            onRefresh = {
                                isRefreshing = true
                                viewModel.loadAnnouncements(forceReload = true)
                            },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (filteredAnnouncements.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(screenHeight * 0.015f)
                                    ) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(id = R.drawable.ic_info),
                                            contentDescription = null,
                                            tint = AiLabTheme.headlineColor.copy(alpha = 0.3f),
                                            modifier = Modifier.size(screenWidth * 0.18f)
                                        )
                                        Text(
                                            text = "Henüz duyuru yok",
                                            fontSize = (screenWidth.value * 0.045f).sp,
                                            fontWeight = FontWeight.Medium,
                                            color = AiLabTheme.headlineColor.copy(alpha = 0.5f)
                                        )
                                    }
                                }
                            } else {
                                val shouldAnimate = remember { !viewModel.hasAnimated }
                                LaunchedEffect(filteredAnnouncements.isNotEmpty()) {
                                    if (filteredAnnouncements.isNotEmpty()) viewModel.markAnimated()
                                }
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(screenHeight * 0.015f)
                                ) {
                                    items(
                                        count = filteredAnnouncements.size,
                                        key = { index -> filteredAnnouncements[index].id }
                                    ) { index ->
                                        StaggeredAnimatedItem(index = index, shouldAnimate = shouldAnimate) {
                                            AnnouncementCard(
                                                announcement = filteredAnnouncements[index],
                                                onClick = { selectedAnnouncement = filteredAnnouncements[index] },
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
    }
}

@Composable
fun AnnouncementScreenSkeleton(screenWidth: androidx.compose.ui.unit.Dp, screenHeight: androidx.compose.ui.unit.Dp) {
    Column(
        verticalArrangement = Arrangement.spacedBy(screenHeight * 0.015f)
    ) {
        repeat(6) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(screenHeight * 0.12f),
                shape = RoundedCornerShape(screenWidth * 0.04f)
            )
        }
    }
}

@Composable
fun AnnouncementFilterChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    screenWidth: androidx.compose.ui.unit.Dp,
    screenHeight: androidx.compose.ui.unit.Dp
) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = {
            Text(
                text = text,
                fontSize = (screenWidth.value * 0.03f).sp,
                fontWeight = FontWeight.Black
            )
        },
        modifier = modifier.height(screenHeight * 0.05f)
    )
}

@Composable
fun AnnouncementCard(
    announcement: Announcement,
    onClick: () -> Unit,
    screenWidth: androidx.compose.ui.unit.Dp,
    screenHeight: androidx.compose.ui.unit.Dp
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (announcement.isRead)
                MaterialTheme.colorScheme.surfaceVariant
            else
                MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(screenWidth * 0.04f),
        border = if (!announcement.isRead)
            BorderStroke(screenWidth * 0.00125f, MaterialTheme.colorScheme.primary)
        else
            null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(screenWidth * 0.03f),
            horizontalArrangement = Arrangement.spacedBy(screenWidth * 0.03f)
        ) {
            if (announcement.type == AnnouncementType.PERSONAL && announcement.senderImage != null) {
                AsyncImage(
                    model = announcement.senderImage,
                    contentDescription = "Profil",
                    modifier = Modifier
                        .size(screenWidth * 0.12f)
                        .clip(CircleShape)
                        .border(screenWidth * 0.005f, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(screenWidth * 0.12f)
                        .background(
                            MaterialTheme.colorScheme.primary,
                            RoundedCornerShape(screenWidth * 0.03f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(id = com.ktun.ailabapp.R.drawable.ailablogo),
                        contentDescription = "AiLab Logo",
                        modifier = Modifier.size(screenWidth * 0.08f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = screenHeight * 0.0025f)
            ) {
                Text(
                    text = announcement.title,
                    fontSize = (screenWidth.value * 0.04f).sp,
                    fontWeight = FontWeight.Bold,
                    color = AiLabTheme.headlineColor
                )

                Spacer(modifier = Modifier.height(screenHeight * 0.0075f))

                Text(
                    text = announcement.content,
                    fontSize = (screenWidth.value * 0.032f).sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    lineHeight = (screenWidth.value * 0.045f).sp
                )
            }
        }
    }
}

@Composable
fun AnnouncementDetailDialog(
    announcement: Announcement,
    onDismiss: () -> Unit,
    screenWidth: androidx.compose.ui.unit.Dp,
    screenHeight: androidx.compose.ui.unit.Dp
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(screenWidth * 0.03f)
            ) {
                if (announcement.type == AnnouncementType.PERSONAL && announcement.senderImage != null) {
                    AsyncImage(
                        model = announcement.senderImage,
                        contentDescription = "Profil",
                        modifier = Modifier
                            .size(screenWidth * 0.12f)
                            .clip(CircleShape)
                            .border(screenWidth * 0.005f, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(screenWidth * 0.12f)
                            .background(
                                MaterialTheme.colorScheme.primary,
                                RoundedCornerShape(screenWidth * 0.03f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.ktun.ailabapp.R.drawable.ailablogo),
                            contentDescription = "AiLab Logo",
                            modifier = Modifier.size(screenWidth * 0.08f)
                        )
                    }
                }

                Column {
                    Text(
                        text = announcement.title,
                        fontSize = (screenWidth.value * 0.045f).sp,
                        fontWeight = FontWeight.Bold,
                        color = AiLabTheme.headlineColor
                    )
                    Spacer(modifier = Modifier.height(screenHeight * 0.0025f))
                    Text(
                        text = announcement.timestamp,
                        fontSize = (screenWidth.value * 0.03f).sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Surface(
                    color = when (announcement.type) {
                        AnnouncementType.ALL -> MaterialTheme.colorScheme.secondaryContainer
                        AnnouncementType.TEAM -> AiLabTheme.extendedColors.warningContainer
                        AnnouncementType.PERSONAL -> AiLabTheme.extendedColors.successContainer
                    },
                    shape = RoundedCornerShape(screenWidth * 0.03f)
                ) {
                    Text(
                        text = when (announcement.type) {
                            AnnouncementType.ALL -> "Genel Duyuru"
                            AnnouncementType.TEAM -> "Takım Duyurusu"
                            AnnouncementType.PERSONAL -> "Kişisel Mesaj"
                        },
                        fontSize = (screenWidth.value * 0.027f).sp,
                        fontWeight = FontWeight.Medium,
                        color = when (announcement.type) {
                            AnnouncementType.ALL -> MaterialTheme.colorScheme.onSecondaryContainer
                            AnnouncementType.TEAM -> AiLabTheme.extendedColors.onWarningContainer
                            AnnouncementType.PERSONAL -> AiLabTheme.extendedColors.onSuccessContainer
                        },
                        modifier = Modifier.padding(
                            horizontal = screenWidth * 0.03f,
                            vertical = screenHeight * 0.0075f
                        )
                    )
                }

                Spacer(modifier = Modifier.height(screenHeight * 0.02f))

                Text(
                    text = announcement.content,
                    fontSize = (screenWidth.value * 0.035f).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = (screenWidth.value * 0.05f).sp
                )
            }
        },
        confirmButton = {
            AiLabButton(
                text = "Kapat",
                onClick = onDismiss,
                variant = AiLabButtonVariant.Ghost,
                fillWidth = false
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(screenWidth * 0.05f)
    )
}
